# CalDAV tasks: the mirror

_Role: publish the Personal tasks of Kairos on a CalDAV server (Radicale, Nextcloud, Baikal…), in a collection that
Kairos alone writes and never reads back: step T2 of the CalDAV tasks, the **mirror**, after the inbox. The rules
shared by the two steps (one writer per collection, off by default, team tasks excluded, schedule, connections kept on
the device) are in `taches-caldav.md`, which this spec cites instead of repeating. Files covered (at implementation):
`core/calendar/IcsWriter.kt`, `core/connections/VTodo.kt` (`write`, `icalPriority`), `core/connections/TaskMirror.kt`,
`core/connections/CalDav.kt` (`VTODO` requests of the mirror), `data` (column `with_descriptions`, table
`task_mirror_item`, migration `20.sqm`, `KairosRepository`, `KairosStore` (`MARKERS`)),
`ui/app/{CalDavClient,TaskConnectionSync}.kt`, `ui/app/Http11.kt`, `ui/settings/OnlineConnectionsCard.kt`,
`androidApp/AndroidHttp.kt`, `desktopApp/DesktopHttp.kt`, `FeatureCatalog` (card `caldav_tasks`). Tests: `IcsWriterTest`,
`TaskMirrorTest`, `CalDavTaskClientTest`, `TaskConnectionRepositoryTest`, `TeamIsolationTest`, `ExportCodecTest`,
`FeatureCatalogTest`._

Status: not implemented, planned for 4.11.0 (the generator of the suite skips the citations of such a spec, `wip/docs/spec/code-map.md` R3).

Ticket: [#325](https://github.com/SKOHscripts/Kairos/issues/325). **Specified on 2026-12-12 in `taches-caldav.md`, not
implemented.** Split out on 2026-12-24, one spec per step, without change of behaviour. The mirror comes after the
inbox (owner's decision of 2026-12-12, `taches-caldav.md` § Decisions and pitfalls) and is the step that reopens
principle 4 of `connexions-en-ligne.md` ("nothing leaves through a connection", « rien ne sort par une connexion »).
What the split settled is dated 2026-12-24 in § Decisions and pitfalls.

- [ ] **T2**: mirror, Android and desktop, after T1.

## 1. Business need

### Problem and goal

Whoever hosts their calendar and synchronises it on their devices (`taches-caldav.md` § Problem and goal) misses their
tasks there: the tasks of Kairos should be visible on the devices and in the software that do not have Kairos. The
inbox brings tasks in; the mirror sends them out.

The rule of the two steps, **a collection has one writer only**, means here that Kairos writes the list and the server
displays it. Kairos never reads the list back, so there is never anything to merge.

### Users and roles

- **The user of Kairos**, on Android or the desktop, with an account on a CalDAV server of their choice: the only role.
  The web version does not offer the connection (R1), and the Team space takes no part.

### Requirements

Shared with the inbox, and not repeated here:

| Shared rule | Requirement |
|---|---|
| Off by default: without a task connection, no request and an unchanged export | `taches-caldav.md` R1 |
| Never the same collection as an inbox and as a mirror | `taches-caldav.md` R3 |
| Team tasks never leave and never enter: the Personal space only | `taches-caldav.md` R4 |
| Offline, everything works; a failed publication changes nothing and is replayed | `taches-caldav.md` R5 |
| The task connections are listed under the connected calendars | `taches-caldav.md` R6 |
| The same schedule as the online calendars | `taches-caldav.md` R7 |
| The connections stay on the device | `taches-caldav.md` R8 |
| A removed connection, and the data replaced | `taches-caldav.md` R9 |

Adding a mirror:

- **R1.** When the user opens "Add a connection" in the "Online connections" card (Settings → Data) on Android or the
  desktop, Kairos offers the entry "Publish my tasks (CalDAV)", with its text before activation (§ Interface texts);
  the web version does not offer it, as for CalDAV calendars.
- **R2.** With the mirror, the opening sentence of the "Online connections" card becomes "Kairos does not connect to
  anything until you add a connection. Calendars are read-only; only the publication of tasks, if you add it, writes
  to your server. Credentials stay on this device." (§ Decisions and pitfalls).
- **R3.** When the user adds a mirror, Kairos asks for the account as for the inbox (`taches-caldav.md` R11), then
  offers to **create a list "Kairos"** on the server (the default choice), or to choose an existing **empty** one.
- **R4.** When the list chosen for the mirror holds objects that Kairos did not write, Kairos refuses it: "Choose an
  empty list: Kairos will replace everything in it." A list that holds only objects named as Kairos names them (a
  mirror already published, from this device or from another) is accepted and taken over: what is no longer to publish
  is deleted from it, the rest is written again.
- **R5.** When the list chosen for the mirror is the list of the inbox, Kairos refuses it: "This list is already your
  inbox."
- **R6.** The addition of a mirror has the box **"Also publish the descriptions"**, unchecked; when the user presses
  "Add", Kairos creates the list if asked, then does the first publication and says "Tasks published.", or its error.

The mirror day to day:

- **R7.** Kairos publishes the Personal tasks **to do** and those **done less than 30 days ago** (so that a client
  shows that they are completed; a task done 30 days ago or more is not published); the archived tasks, the team
  tasks, the tasks received from a manager and the tasks done longer ago disappear from the mirror, and so does a
  deleted task.
- **R8.** For each task, Kairos publishes the title, the deadline, the priority (P0 → 1, P1 → 5, P2 → 9, none when the
  task has none), the state (to do, or completed with its date), the parent task when it is published too (a sub-task
  stays filed under its parent in the clients that show it), and the description if the box is checked.
- **R9.** Kairos republishes only what changed: an unchanged task is never rewritten.
- **R10.** Kairos writes the mirror and the server displays it: a change made elsewhere on a task of the mirror is
  overwritten the next time Kairos publishes that task, that is when the task changes in Kairos, and Kairos never
  reads it back.
- **R11.** A mirror has the frequency and the buttons of a connected calendar ("On opening" by default, "Sync now",
  the switch, "Remove"), its kind ("Published tasks") and the switch "Also publish the descriptions", which can be
  changed at any time. "Remove" offers "Also delete the list on the server", unchecked; when the server does not
  delete the list, the connection stays and the error is shown.
- **R12.** Kairos does not publish at each change: the mirror follows the frequency of its connection (at most every
  15 minutes on opening), which avoids bursts of writes when the schedule moves.
- **R13.** When two devices have a mirror to the same list, they write the same thing (the same identity, the same
  content once the linked file has passed): no conflict, only writes made twice. The second device chooses the list
  that the first one created (R4). The Features page of the site advises publishing from one device only.

On the device and in the catalogue:

- **R14.** The state of the mirror stays on the device, outside the export, the backup, the linked file and the team
  packages, like the connections (`taches-caldav.md` R8).
- **R15.** When a mirror is removed, Kairos deletes the state of the mirror with its connection; the replacement of the
  data (import "Replace", restoration) deletes the mirrors with the other task connections (`taches-caldav.md` R9).
- **R16.** The catalogue card "CalDAV tasks" (`taches-caldav.md` R10) gains the mirror, with its texts in the six
  languages: its text gains the publication.

Errors:

- **R17.** An error of a mirror shows the same texts as the CalDAV calendars (`taches-caldav.md` R20), plus the three
  that follow.
- **R18.** When the server refuses to create the list, Kairos says "The server did not create the list. Create it in
  your calendar application, then choose it."
- **R19.** When the server refuses a task (403, 409, 412, 415; 409 and 412 after a second attempt), Kairos publishes
  the others and says "The server refused N tasks." ("… 1 task."); the refused tasks are tried again at each pass.
- **R20.** When the list of the mirror has disappeared (404, 410), Kairos says "The list “Name” no longer exists on
  the server." with "Recreate it", which creates it again at the same address and publishes everything.

### Business rules and data

#### What the mirror publishes

- The scope: the tasks of the Personal space that are to do, and those done less than 30 days ago; never an archived
  task, never a team task (R7).
- Per task: title, deadline, priority, state (to do, or completed with its date), parent task, and the description
  only if "Also publish the descriptions" is checked (R8).
- A published task carries the identity it has in the synchronisation by linked file, stable from one device to the
  other (R13).
- A task is written only when what Kairos would write for it has changed (R9).
- Kairos writes the list and never reads it back; the server displays it (R10; the rule of one writer per collection is
  in `taches-caldav.md` § One writer per collection).

#### Priorities written

RFC 5545: 1 is the highest priority, 9 the lowest, 0 undefined.

| In Kairos | Written |
|---|---|
| P0 | 1 |
| P1 | 5 |
| P2 | 9 |

#### Defaults and bounds

| Item | Default or bound |
|---|---|
| List of a mirror | create "Kairos" (the default choice), or an existing empty list (R3) |
| "Also publish the descriptions" | unchecked (R6) |
| Done tasks in the mirror | done less than 30 days ago (R7) |
| Frequency of a mirror | "On opening" by default; on opening, at most every 15 minutes (R11, R12) |
| "Also delete the list on the server" | unchecked (R11) |

#### Interface texts

English is the fallback language of the application and the reference for the six translations; the French column is
the text of the specification of 2026-12-12. "On opening", "Sync now" and "Remove" are texts that Kairos already has
(`connexions-en-ligne.md`). The texts shared with the inbox (the card and its menu, the line and the buttons of a task
connection, "Add", the catalogue card) are in `taches-caldav.md` § Interface texts.

| Where | English | French |
|---|---|---|
| Entry of the menu (R1) | "Publish my tasks (CalDAV)" | « Publier mes tâches (CalDAV) » |
| Text before activation (R1) | "Kairos will send this server the title, the deadline, the priority and the state of your Personal tasks (not the team’s), in a list reserved for Kairos. So your tasks leave this device, to this server only. Changes made elsewhere in this list will be replaced." | « Kairos enverra à ce serveur le titre, l’échéance, la priorité et l’état de vos tâches Perso (pas celles de l’équipe), dans une liste réservée à Kairos. Vos tâches quittent donc cet appareil, vers ce serveur seulement. Les modifications faites ailleurs dans cette liste seront remplacées. » |
| Opening sentence of the card (R2) | "Kairos does not connect to anything until you add a connection. Calendars are read-only; only the publication of tasks, if you add it, writes to your server. Credentials stay on this device." | « Kairos ne se connecte à rien tant que vous n’ajoutez pas de connexion. Les calendriers sont en lecture seule ; seule la publication de tâches, si vous l’ajoutez, écrit sur votre serveur. Les identifiants restent sur cet appareil. » |
| List that Kairos offers to create (R3) | "Kairos" | « Kairos » |
| Non-empty list refused (R4) | "Choose an empty list: Kairos will replace everything in it." | « Choisissez une liste vide : Kairos y remplacera tout. » |
| Inbox list refused (R5) | "This list is already your inbox." | « Cette liste est déjà votre boîte de réception. » |
| Box of the addition (R6) | "Also publish the descriptions" | « Publier aussi les descriptions » |
| Default frequency (R11) | "On opening" | « À l’ouverture » |
| Box of "Remove" (R11) | "Also delete the list on the server" | « Effacer aussi la liste sur le serveur » |
| The server refuses to create the list (R18) | "The server did not create the list. Create it in your calendar application, then choose it." | « Le serveur n’a pas créé la liste. Créez-la dans votre agenda, puis choisissez-la. » |
| The server refuses tasks (R19) | "The server refused N tasks." | « Le serveur a refusé N tâches. » |
| The list of the mirror has disappeared (R20) | "The list “Kairos” no longer exists on the server." with "Recreate it" | « La liste « Kairos » n’existe plus sur le serveur. » avec « La recréer » |

### Errors and edge cases

- **Offline, or a publication that fails**: nothing changes, and it is replayed by the rules of the calendars; the
  texts are those of the CalDAV calendars (R17).
- **A list that is not empty, or the list of the inbox,** chosen for a mirror: refused (R4, R5).
- **The server refuses to create the list** (R18), **refuses a task** (403, 409, 415: the others are published, R19),
  or **the list of the mirror has disappeared** (404, 410, R20): the three texts added to those of the calendars.
- **A task archived, deleted, of the team, or done more than 30 days ago**: it disappears from the mirror (R7).
- **A sub-task whose parent is not published**: no link to the parent is written (§ Writing iCalendar).
- **Two mirrors to the same list**: the same writes made twice, no conflict (R13).
- **A change made elsewhere in the list of the mirror**: overwritten at the next publication (R10).
- **A write that the server answers with 412 or 409**: a second attempt, then the error (§ CalDAV requests of the
  mirror). **A write that fails**: replayed at the next pass (§ Synchronisation).

### Non-functional requirements

- **Permissions and dependencies**: none more, as for the inbox (`taches-caldav.md` § Non-functional requirements).
- **Purity of `core`**: `core` stays pure: writing of iCalendar tasks and plan of publication; neither request nor
  clock.
- **Isolation**: no `team_*` table is read or written; the mirror reads the Personal view (`personalSnapshot`) and
  filters the Personal space.
- **Privacy**: the mirror is the connection that writes. It is an explicit addition, after a text that says what leaves
  and where to (R1); it publishes what R7 and R8 list, for the Personal tasks only: no team task, no slot, no schedule,
  and the description only if its box is checked (R6).
- **Few writes**: only what changed is written (R9), at the frequency of the connection (R12).
- **Platforms**: Android and the desktop; not the web version (R1).
- **i18n**: texts in the six languages (`i18n.md`).

### Success criteria

The tests below are planned: none exists while the status says "not implemented". Their classes are those that the
specification of 2026-12-12 announces; each is cited as its file and its test, the form that the generators of the
suite read.

- R3: the client creates the list (`CalDavTaskClientTest.kt::createsTheList`, fake transport).
- R4: a non-empty list is refused (`CalDavTaskClientTest.kt::aNonEmptyListIsRefused`, fake transport).
- R6: descriptions only if the box is checked (`TaskMirrorTest.kt::descriptionsAreWrittenOnlyWhenTheBoxIsChecked`);
  the client writes (`CalDavTaskClientTest.kt::writesATask`, fake transport).
- R7: the tasks kept are Personal, to do or done less than 30 days ago, with no team task
  (`TaskMirrorTest.kt::theScopeKeepsPersonalTasksToDoOrDoneLessThanThirtyDaysAgo`,
  `TaskMirrorTest.kt::theScopeHoldsNoTeamTask`, `TeamIsolationTest.kt::noTeamTaskIsPublished`); a task gone or out of
  the scope gives one deletion (`TaskMirrorTest.kt::aTaskGoneOrOutOfTheScopeGivesOneDeletion`); the client deletes
  (`CalDavTaskClientTest.kt::deletesAnObject`, fake transport).
- R8: iCalendar writing: escaping (`IcsWriterTest.kt::escapesTexts`), folding at 75 octets
  (`IcsWriterTest.kt::foldsLinesAtSeventyFiveOctets`), `CRLF` (`IcsWriterTest.kt::endsLinesWithCrlf`), read back
  identically by `IcsParser` (`IcsWriterTest.kt::whatIsWrittenIsReadBackIdenticallyByIcsParser`).
- R9: an unchanged task gives no write (`TaskMirrorTest.kt::anUnchangedTaskGivesNoWrite`); a changed one gives one
  write (`TaskMirrorTest.kt::aChangedTaskGivesOneWrite`).
- R14: the export is identical, byte for byte, without a mirror and with one
  (`ExportCodecTest.kt::theExportIsByteIdenticalWithoutAndWithAMirror`); the migration is additive
  (`TaskConnectionRepositoryTest.kt::theMirrorMigrationIsAdditive`).
- R15: the state of a mirror is purged with its connection
  (`TaskConnectionRepositoryTest.kt::removingAMirrorPurgesItsState`).
- R16: texts in the six languages; the card, the bullet and the line of the Features pages of the site
  (`FeatureCatalogTest.kt::oneCardPerReadmeFeatureAndOneReadmeFeaturePerCard`,
  `FeatureCatalogTest.kt::readmeTableMatchesCatalog`, two tests that exist and that the card must still pass).
- R17 to R20: the errors of § Errors and edge cases, with a fake transport
  (`CalDavTaskClientTest.kt::writeErrorsReadLikeThoseOfCalDavCalendars`,
  `CalDavTaskClientTest.kt::aRefusedListCreationIsReported`,
  `CalDavTaskClientTest.kt::refusedTasksAreCountedAndTheOthersPublished`,
  `CalDavTaskClientTest.kt::aMirrorListThatIsGoneIsReported`).
- R3, R4, R6, R7 and R17 to R20: manual too, a real trial of the client against Radicale on the desktop.
- R1, R2, R5 and R10 to R13: the specification of 2026-12-12 names no test for them, beyond the texts in the six
  languages; the implementation names them here.

### Out of scope / deferred

- **Reading the "completed" state back from the mirror** (ticking the task in GNOME Calendar completes it in Kairos): a
  lead, noted. Completing is a gesture that is hardly ever undone, and it creates no conflict to merge; but it means
  reading back a collection that Kairos writes (§ Decisions and pitfalls).
- Estimated duration published (no standard property).
- Slots and schedule to a calendar: still no (`connexions-en-ligne.md` § Hors périmètre, decision of 2026-11-21
  unchanged).
- Set aside for both steps in `taches-caldav.md` § Out of scope / deferred: the two-way synchronisation, the web
  version, Microsoft To Do and Google Tasks.

## 2. Technical solution

### Design

#### Writing iCalendar (`core`, pure)

- `IcsWriter` (new, `core/calendar`): a `VCALENDAR` (`VERSION:2.0`, `PRODID:-//Kairos//Kairos//EN`) with one `VTODO`;
  RFC 5545 escaping (`\\`, `\;`, `\,`, `\n`), folding at 75 UTF-8 octets without cutting a character, `CRLF`.
- `VTodo.write(task, parentUid, withDescription, now)`: `UID` = the synchronisation uid of the task, `DTSTAMP` = `now`,
  `LAST-MODIFIED` = `updatedAt`, `SUMMARY`, `DUE;VALUE=DATE`, `PRIORITY`, `STATUS:NEEDS-ACTION` or `COMPLETED` with
  `COMPLETED`, `RELATED-TO;RELTYPE=PARENT` (the uid of the parent if it is published), `DESCRIPTION` according to the
  box. No `X-` property: nothing that Kairos would have to read back.
- `VTodo.icalPriority(p: Int): Int` (0 → 1, 1 → 5, 2 → 9). `VTodo.parse` and `VTodo.priorityOf` are in
  `taches-caldav.md`.
- `TaskMirror.scope(snapshot, today)`: the tasks `PERSONAL`, `TODO`, or `DONE` whose day of completion is less than 30
  days ago; never `ARCHIVED`. `TaskMirror.plan(scope, items, texts)` → `MirrorPlan(put: List<Put>,
  delete: List<String>)`, by fingerprint (FNV-1a 64 bits, like the field fingerprints of `core/sync`) of the text
  written **without** `DTSTAMP` (otherwise everything would change at each pass).

#### CalDAV requests of the mirror (`core/connections/CalDav.kt`, `ui/app/CalDavClient.kt`)

- **Choice of the list**: the discovery of the task lists is that of the inbox (`CalDav.taskLists`,
  `taches-caldav.md`); T2 also reads the number of objects (`PROPFIND` depth 1, `getetag`) to refuse a non-empty list.
- **Writes**: `MKCALENDAR` (name "Kairos", component `VTODO`) on `calendar-home-set/kairos-<8 hexadecimal digits>/`;
  `PUT` `<list>/<fingerprint of the uid>.ics` with `Content-Type: text/calendar; charset=utf-8`, **without** `If-Match`
  (Kairos is the authority, § Decisions and pitfalls); `DELETE` of the objects that left. 412 and 409 on a `PUT`: a
  second attempt without condition, then the error.
- **Transport of the writes**: desktop, `java.net.http` (every method); Android, `PUT` and `DELETE` through
  `HttpURLConnection`, `MKCALENDAR` through `Http11` like `PROPFIND` and `REPORT`. Every request goes through
  `OnlineGate.davTask` (`taches-caldav.md`).

#### Synchronisation (`ui/app/TaskConnectionSync.kt`)

- The schedule is that of the task connections (`taches-caldav.md` R7).
- Mirror: read the Personal view, `TaskMirror.plan`, `PUT` and `DELETE` outside the lock of the database, then record
  `task_mirror_item` (the fingerprint is set only after a `PUT` that succeeded: a failure is replayed at the next
  pass).
- No publication at each change: the mirror follows the frequency of its connection (at most every 15 minutes on
  opening), which avoids bursts of writes when the schedule moves.

#### Interface (`ui/settings/OnlineConnectionsCard.kt`)

- The entry of addition "Publish my tasks (CalDAV)", its dialog (§ Requirements), the new opening sentence of the card
  (R2), and, in the list of the task connections (`taches-caldav.md` R6), the box of "Remove" (R11).
- Texts in the six languages (`i18n.md`).

### Data model and migrations

- Additive migration `20.sqm` (schema 20 → 21), after the `19.sqm` of the inbox (`taches-caldav.md` § Data model and
  migrations). It adds the column `with_descriptions INTEGER NOT NULL DEFAULT 0` to `task_connection`, and creates:

  ```sql
  task_mirror_item(connection_id INTEGER NOT NULL, name TEXT NOT NULL, hash TEXT NOT NULL,
      PRIMARY KEY (connection_id, name))
  ```

  It also adds `refused INTEGER NOT NULL DEFAULT 0` to `task_connection`: the number of tasks that the server refused
  at the last pass (R19).

  A mirror writes `MIRROR` in the column `role` of `task_connection`. `KairosStore.MARKERS` takes one marker per
  migration, so one for schema 21: the table `task_mirror_item`. No `RecordKind`,
  nothing in `SyncScope`, `ExportCodec` or the packages.
- Secrets: those of a task connection (`taches-caldav.md` § Data model and migrations); the address of the list of the
  mirror is its `remote:task:<id>`.
- `KairosRepository`: `removeTaskConnection(id)` deletes the row and its mirror state; `recordTaskConnection…` records
  a success and a failure, as for the inbox; `replaceAll` deletes the task connections, mirrors included.

### Interfaces

- **CalDAV server** (external): the requests of § CalDAV requests of the mirror (`PROPFIND`, `MKCALENDAR`, `PUT`,
  `DELETE`), through `OnlineGate.davTask`.
- **iCalendar**: one `VCALENDAR` with one `VTODO` per published task, as `VTodo.write` and `IcsWriter` write it
  (§ Writing iCalendar).
- **Choices of a mirror**: the column `with_descriptions` of `task_connection`, with `role`, `sync_enabled` and
  `interval` (`taches-caldav.md` § Data model and migrations).
- **Interface texts**: § Interface texts. The specification of 2026-12-12 names no string key.

### Traceability

Planned code and planned tests: nothing below exists while the status says "not implemented".

| Req. | Code | Tests |
|------|------|-------|
| R1, R2 | `ui/settings/OnlineConnectionsCard.kt` | none named |
| R3 | `ui/app/CalDavClient.kt` (`MKCALENDAR`); `ui/settings/OnlineConnectionsCard.kt` | `CalDavTaskClientTest.kt::createsTheList`; manual against Radicale |
| R4 | `ui/app/CalDavClient.kt` (number of objects); `ui/settings/OnlineConnectionsCard.kt` | `CalDavTaskClientTest.kt::aNonEmptyListIsRefused`; manual against Radicale |
| R5 | `ui/settings/OnlineConnectionsCard.kt` | none named |
| R6 | `data` (`with_descriptions`); `core/connections/VTodo.kt` (`write`); `ui/app/TaskConnectionSync.kt` | `TaskMirrorTest.kt::descriptionsAreWrittenOnlyWhenTheBoxIsChecked`, `CalDavTaskClientTest.kt::writesATask`; manual against Radicale |
| R7 | `core/connections/TaskMirror.kt` (`scope`, `plan`); `ui/app/CalDavClient.kt` (`DELETE`) | `TaskMirrorTest.kt::theScopeKeepsPersonalTasksToDoOrDoneLessThanThirtyDaysAgo`, `TaskMirrorTest.kt::theScopeHoldsNoTeamTask`, `TeamIsolationTest.kt::noTeamTaskIsPublished`, `TaskMirrorTest.kt::aTaskGoneOrOutOfTheScopeGivesOneDeletion`, `CalDavTaskClientTest.kt::deletesAnObject`; manual against Radicale |
| R8 | `core/connections/VTodo.kt` (`write`, `icalPriority`); `core/calendar/IcsWriter.kt` | `IcsWriterTest.kt::escapesTexts`, `IcsWriterTest.kt::foldsLinesAtSeventyFiveOctets`, `IcsWriterTest.kt::endsLinesWithCrlf`, `IcsWriterTest.kt::whatIsWrittenIsReadBackIdenticallyByIcsParser` |
| R9 | `core/connections/TaskMirror.kt` (`plan`, fingerprint); `data` (`task_mirror_item`) | `TaskMirrorTest.kt::anUnchangedTaskGivesNoWrite`, `TaskMirrorTest.kt::aChangedTaskGivesOneWrite` |
| R10 | `ui/app/CalDavClient.kt` (`PUT` without `If-Match`); `ui/app/TaskConnectionSync.kt` (the mirror is never read) | none named |
| R11 | `ui/settings/OnlineConnectionsCard.kt`; `ui/app/TaskConnectionSync.kt` | none named |
| R12 | `ui/app/TaskConnectionSync.kt` | none named |
| R13 | `core/connections/VTodo.kt` (`write`: `UID`) | none named |
| R14 | `data` (`20.sqm`; no `RecordKind`, nothing in `SyncScope`, `ExportCodec` or the packages) | `ExportCodecTest.kt::theExportIsByteIdenticalWithoutAndWithAMirror`, `TaskConnectionRepositoryTest.kt::theMirrorMigrationIsAdditive` |
| R15 | `KairosRepository` (`removeTaskConnection`, `replaceAll`) | `TaskConnectionRepositoryTest.kt::removingAMirrorPurgesItsState` |
| R16 | `FeatureCatalog` (card `caldav_tasks`); the Features pages of the site | `FeatureCatalogTest.kt::oneCardPerReadmeFeatureAndOneReadmeFeaturePerCard`, `FeatureCatalogTest.kt::readmeTableMatchesCatalog` |
| R17 | `ui/app/CalDavClient.kt`; `ui/settings/OnlineConnectionsCard.kt` | `CalDavTaskClientTest.kt::writeErrorsReadLikeThoseOfCalDavCalendars`; manual against Radicale |
| R18 | `ui/app/CalDavClient.kt` (`MKCALENDAR`); `ui/settings/OnlineConnectionsCard.kt` | `CalDavTaskClientTest.kt::aRefusedListCreationIsReported`; manual against Radicale |
| R19 | `ui/app/CalDavClient.kt` (`PUT`); `ui/app/TaskConnectionSync.kt` | `CalDavTaskClientTest.kt::refusedTasksAreCountedAndTheOthersPublished`; manual against Radicale |
| R20 | `ui/app/CalDavClient.kt`; `ui/settings/OnlineConnectionsCard.kt` | `CalDavTaskClientTest.kt::aMirrorListThatIsGoneIsReported`; manual against Radicale |

### Decisions and pitfalls

The entries of 2026-12-12 were written with the specification, in `taches-caldav.md`, which keeps those that concern
both steps: reopening principle 4 of `connexions-en-ligne.md` (owner, #325), one writer per collection, the inbox
before the mirror.

- **The mirror is never read back** (2026-12-12): no loop (Kairos reading back what it wrote), no conflict. `PUT`
  without `If-Match`: Kairos is the authority on this list, a change made elsewhere is overwritten, as announced at the
  addition.
- **An empty list, or one created by Kairos** (2026-12-12): publishing in a list that already holds tasks of other
  software would delete or mix their data; rejected.
- **Published `UID` = the synchronisation uid** (2026-12-12): stable from one device to the other; two mirrors to the
  same list write the same object.
- **30 days of done tasks** (2026-12-12): enough to see in another client that a task is completed, without publishing
  the whole history.
- **Priorities written** (2026-12-12): RFC 5545 (1 the highest, 9 the lowest, 0 undefined); P0/P1/P2 → 1/5/9, the
  three values that the common clients display (high, medium, low). The ranges read by the inbox are in
  `taches-caldav.md`.
- **No description by default in the mirror** (2026-12-12): it often holds more than one wants to see on a server; the
  box publishes it.
- **The new opening sentence comes with the mirror** (2026-12-24, a default that the owner may reverse): the
  specification of 2026-12-12 did not say which step brings it. The sentence speaks of publication, which the inbox
  does not do, and the present sentence ("Kairos does not connect to anything until you add a connection. Each
  connection is read-only, and its credentials stay on this device.") stays true with an inbox. Rejected: changing the
  sentence with the inbox.
- **The mirror brings its own migration** (2026-12-24): `20.sqm` adds what only the mirror uses, the column
  `with_descriptions` and the table `task_mirror_item`; the specification of 2026-12-12 had one migration with the
  three tables. The reason is in `taches-caldav.md` § Decisions and pitfalls.
- **Settled before the code** (2026-12-24): the entries that follow answer what the specification of 2026-12-12 left
  open. They are defaults of the implementer, which the owner reviews with the pull request of the mirror.
- **A change made elsewhere lasts until the task changes in Kairos** (2026-12-24): the mirror is never read, and an
  unchanged task is never rewritten (R9), so R10 cannot mean "at the next pass". Rejected: rewriting everything at each
  pass, against R9 and R12.
- **Kairos deletes only what it wrote** (2026-12-24): the state of the mirror lists the objects it put, by name; an
  object that other software adds to the list is neither read nor deleted. The text of R4 still warns that the list
  belongs to Kairos.
- **A list of Kairos is recognised by the names of its objects** (2026-12-24): an object of the mirror is named by 16
  hexadecimal digits (the fingerprint of the identity of its task) and `.ics`. A list that holds only such names is
  taken over: its names enter the state of the mirror with an empty fingerprint, so the first pass rewrites what is to
  publish and deletes the rest. This is what makes R13 possible (a second device), and adding again a mirror that was
  removed without deleting its list. Rejected: refusing every non-empty list (R13 could never happen, and a removed
  mirror could never come back); a marker property on the collection (one more request to read and to write, and
  servers that drop unknown properties).
- **The address of a created list** (2026-12-24): `kairos-` and 8 random hexadecimal digits under the calendar home of
  the account, drawn by the application. Its displayed name is "Kairos".
- **The same collection** (2026-12-24): R5 covers the inboxes of this device; a list that is the inbox of another
  device cannot be known (`taches-caldav.md` § Decisions and pitfalls).
- **Exactly 30 days** (2026-12-24): a task is published while the day it was done is less than 30 days before today;
  the day a task was done is the day of its last change, as everywhere in Kairos (`SpentReview.doneOn`).
- **No priority, no `PRIORITY`** (2026-12-24): a task without priority writes none, which iCalendar reads as undefined.
- **Identity published** (2026-12-24): the identity of the synchronisation by linked file when it is active, otherwise
  the identity that its activation would give (`legacy:task:<id>:<createdAt>`), so activating later renames nothing.
  A task received from a manager is in the Personal space and outside the linked file: it is not published, it is the
  team's work (`taches-caldav.md` R4).
- **412 and 409** (2026-12-24): a `PUT` carries no condition, yet a server may answer 412 or 409 (a lock, an identity
  it already holds under another name). One second attempt, then the task counts as refused (R19).
- **Refused tasks do not fail the pass** (2026-12-24): the pass succeeds, the connection keeps the number of refused
  tasks and shows it; they are tried again at each pass, their fingerprint not being recorded.
- **"Also delete the list on the server"** (2026-12-24): one `DELETE` of the collection before the connection is
  removed. When it fails, nothing is removed and the error is shown: the user tries again or unticks the box.
  Rejected: removing the connection anyway, which would leave a list that Kairos no longer knows.
- **"Recreate it"** (2026-12-24): `MKCALENDAR` at the address the connection holds, the state of the mirror emptied,
  then a publication. The text names the list as the connection does, since an existing list can be chosen.
- **The descriptions can be switched afterwards** (2026-12-24): the fingerprint covers what is written, so the next
  pass rewrites every task that has a description.
- **No backup before adding a mirror** (2026-12-24): the mirror changes nothing in the data of Kairos; the inbox backs
  up because it creates tasks.
- **Where the advice of R13 is** (2026-12-24): on the Features page of the site, with the feature; the text before
  activation is the one of the specification of 2026-12-12 and stays as short.
- **State of the mirror by object name** (2026-12-24): `task_mirror_item(connection_id, name, hash)`. The
  specification of 2026-12-12 keyed it by the identity of the task, with the address beside; the name is a function of
  the identity, and it is the only thing known of an object that is taken over. Marker of schema 21: this table.
  `replaceAll` deletes it with the connections.
- **Version** (2026-12-24): the mirror ships in the version that carries it, 4.11.0 if it is merged before that
  release; the card keeps `since` 4.11.0 and its text gains one sentence.

### Open questions

None is left open (§ Decisions and pitfalls, entries of 2026-12-24).

### Impacts on existing specs

To report when this spec is implemented:

- `connexions-en-ligne.md`: principle 4 ("in one direction only", « dans un seul sens », holds for the calendars;
  reference to this spec), the opening sentence of the card, § Isolation, the list of files.
- `modele-donnees.md`: the column `with_descriptions` of `task_connection` and the table `task_mirror_item`, schema 21.
- `export-import.md`: the state of the mirror outside the export.
- `liste-fonctionnalites.md` and the Features pages of the site (FR, EN): the card "CalDAV tasks" gains the mirror.
- `distribution.md` and the store listings: nothing (no permission, no anti-feature).
