# CalDAV tasks: the mirror

_Role: publish the Personal tasks of Kairos on a CalDAV server (Radicale, Nextcloud, Baikal…), in a collection that
Kairos alone writes and never reads back: step T2 of the CalDAV tasks, the **mirror**, after the inbox. The rules
shared by the two steps (one writer per collection, off by default, team tasks excluded, schedule, connections kept on
the device) are in `taches-caldav.md`, which this spec cites instead of repeating. Files covered:
`core/calendar/IcsWriter.kt`, `core/connections/VTodo.kt` (`write`, `icalPriority`), `core/connections/TaskMirror.kt`,
`core/connections/CalDav.kt` (the names of the objects of a list, the creation of a list),
`core/connections/ConnectionModel.kt` (the role `MIRROR`, `withDescriptions`, `refused`), `data` (columns
`with_descriptions` and `refused`, table `task_mirror_item`, migration `20.sqm`, `data/KairosRepository.kt`,
`data/KairosStore.kt` (`MARKERS`)), `ui/app/OnlineGate.kt` (the write requests), `ui/app/CalDavClient.kt`,
`ui/app/TaskConnectionSync.kt`, `ui/app/OnlineConnections.kt`, `ui/app/DefaultOnlineConnections.kt`,
`ui/settings/OnlineConnectionsCard.kt`, `FeatureCatalog.kt` (card `caldav_tasks`). Tests: `IcsWriterTest.kt`,
`TaskMirrorTest.kt`, `CalDavTest.kt`, `TaskConnectionRepositoryTest.kt`, `TeamIsolationTest.kt`,
`TaskMirrorClientTest.kt`, `TaskMirrorUiTest.kt`, `FeatureCatalogTest.kt`._

Status: the mirror (T2) implemented on 2026-12-24, for 4.11.0. Ticket: #325.

Ticket: [#325](https://github.com/SKOHscripts/Kairos/issues/325). Specified on 2026-12-12 in `taches-caldav.md`, split
out on 2026-12-24, one spec per step, without change of behaviour, and implemented on the same day. The mirror comes
after the inbox (owner's decision of 2026-12-12, `taches-caldav.md` § Decisions and pitfalls) and is the step that
reopens principle 4 of `connexions-en-ligne.md` ("nothing leaves through a connection", « rien ne sort par une
connexion »). What the split and the implementation settled is dated 2026-12-24 in § Decisions and pitfalls: defaults
of the implementer, which the owner reviews with the pull request.

- [x] **T2**: mirror, Android and desktop, after T1.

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
  offers to **create a list "Kairos"** on the server (the default choice), or to choose an existing **empty** one. An
  account that has no task list yet is accepted, since Kairos can create its own.
- **R4.** When the list chosen for the mirror holds objects that Kairos did not write, Kairos refuses it: "Choose an
  empty list: Kairos will replace everything in it." A list that holds only objects named as Kairos names them (a
  mirror already published, from this device or from another) is accepted and taken over: what is no longer to publish
  is deleted from it, the rest is written again.
- **R5.** When the list chosen for the mirror is the list of an inbox of this device, Kairos refuses it, without
  asking the server: "This list is already your inbox." A list where this device already publishes is shown as
  "Name (already published)" and cannot be chosen, neither for another mirror nor for an inbox.
- **R6.** The addition of a mirror has the box **"Also publish the descriptions"**, unchecked; when the user presses
  "Add", Kairos creates the list if asked, then does the first publication and says "Tasks published.", its error,
  or how many tasks the server refused (R19).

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
  changed at any time. "Remove" asks "Stop publishing to “Name”?" and offers "Also delete the list on the server",
  unchecked; when the server does not delete the list, the connection stays and Kairos says "The server did not delete
  the list. Untick the box to remove the connection only.", or the error of the calendars when the server did not
  answer. The box works even when the synchronisation of the mirror is switched off.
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
- **R19.** When the server refuses a task (400, 403, 413, 415, 422, 423 on its write; 409 and 412 after a second
  attempt), Kairos publishes the others and says "The server refused N tasks." ("… 1 task."), in the message of the
  publication and on the line of the connection while no error stands there; the refused tasks are tried again at each
  pass.
- **R20.** When the list of the mirror has disappeared (404, 410, asked at the start of each pass), Kairos says "The
  list “Name” no longer exists on the server." with "Recreate it", offered while the synchronisation of the mirror is
  on, which creates it again at the same address and publishes everything; when the server refuses to create it and
  the list is still missing, Kairos says the text of R18.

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
the text of the specification of 2026-12-12 for the first rows, and of the implementation for the rows from "Title of
the choice of the list" on. The keys are `online_mirror` and `online_mirror_…` in `strings.xml`; the catalogue card
keeps `card_caldav_tasks_body`. "On opening", "Sync now" and "Remove" are texts that Kairos already has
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
| Title of the choice of the list (R3) | "List to publish to" | « Liste où publier » |
| Choice to create the list (R3) | "Create the list “Kairos”" | « Créer la liste « Kairos » » |
| List where this device already publishes (R5) | "Name (already published)" | « Nom (déjà publiée) » |
| Kind of the connection (R11) | "Published tasks" | « Tâches publiées » |
| Message of a publication (R6) | "Tasks published." | « Tâches publiées. » |
| Title of "Remove" (R11) | "Stop publishing to “Name”?" | « Arrêter de publier dans « Nom » ? » |
| Text of "Remove" (R11) | "Your tasks stay in Kairos. The list and the tasks already published stay on the server, unless you tick the box." | « Vos tâches restent dans Kairos. La liste et les tâches déjà publiées restent sur le serveur, sauf si vous cochez la case. » |
| The server does not delete the list (R11) | "The server did not delete the list. Untick the box to remove the connection only." | « Le serveur n’a pas effacé la liste. Décochez la case pour retirer seulement la connexion. » |
| The server refuses to create the list (R18) | "The server did not create the list. Create it in your calendar application, then choose it." | « Le serveur n’a pas créé la liste. Créez-la dans votre agenda, puis choisissez-la. » |
| The server refuses tasks (R19) | "The server refused N tasks.", "The server refused 1 task." | « Le serveur a refusé N tâches. », « Le serveur a refusé 1 tâche. » |
| The list of the mirror has disappeared (R20) | "The list “Kairos” no longer exists on the server." with "Recreate it" | « La liste « Kairos » n’existe plus sur le serveur. » avec « La recréer » |

### Errors and edge cases

- **Offline, or a publication that fails**: nothing changes, and it is replayed by the rules of the calendars; the
  texts are those of the CalDAV calendars (R17).
- **A list that is not empty, or the list of the inbox,** chosen for a mirror: refused (R4, R5).
- **The server refuses to create the list** (R18), **refuses a task** (the others are published, R19), or **the list
  of the mirror has disappeared** (404, 410, R20): the three texts added to those of the calendars.
- **An object that Kairos wants to delete and that is already gone** (404, 410): it counts as deleted.
- **The synchronisation of the mirror switched off**: no pass and no write; only "Also delete the list on the server"
  still writes, as an explicit gesture (R11).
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

Each test is cited as its file and its test, the form that the generators of the suite read. "Fake transport": a
simulated CalDAV server that keeps what is written to it.

- R1, R2: the entry, its text before activation and the opening sentence of the card, in the interface
  (`TaskMirrorUiTest.kt::aMirrorIsAddedFromTheCardThenRemovedWithItsList`).
- R3: the creation asks for a task list with its name (`CalDavTest.kt::theCreationAsksForATaskListWithItsName`); the
  client creates the list, also for an account that has none (`TaskMirrorClientTest.kt::createsTheList`, fake transport).
- R4: the names of the objects of a list are read (`CalDavTest.kt::readsTheNamesOfTheObjectsOfAList`); a non-empty
  list is refused (`TaskMirrorClientTest.kt::aNonEmptyListIsRefused`, fake transport); a list that Kairos published is taken over
  (`TaskConnectionRepositoryTest.kt::aListAlreadyPublishedIsTakenOver`, `TaskMirrorClientTest.kt::aListPublishedByKairosIsTakenOver`).
- R5: the list of an inbox is refused, and the list of a mirror is not an inbox (`TaskMirrorClientTest.kt::theListOfAnInboxIsRefused`); in
  the interface (`TaskMirrorUiTest.kt::aListOfOtherSoftwareOrOfTheInboxIsRefused`).
- R6: descriptions only if the box is checked (`TaskMirrorTest.kt::descriptionsAreWrittenOnlyWhenTheBoxIsChecked`); the choice is kept
  and rewrites what has a description (`TaskConnectionRepositoryTest.kt::theChoiceOfTheDescriptionsIsKeptAndRewritesWhatHasOne`); the client writes
  (`TaskMirrorClientTest.kt::writesATask`, fake transport).
- R7: the tasks kept are Personal, to do or done less than 30 days ago, with no team task
  (`TaskMirrorTest.kt::theScopeKeepsPersonalTasksToDoOrDoneLessThanThirtyDaysAgo`, `TaskMirrorTest.kt::theScopeHoldsNoTeamTask`,
  `TeamIsolationTest.kt::noTeamTaskIsPublished`); a task gone or out of the scope gives one deletion
  (`TaskMirrorTest.kt::aTaskGoneOrOutOfTheScopeGivesOneDeletion`); the client deletes (`TaskMirrorClientTest.kt::deletesAnObject`, fake transport).
- R8: the fields of a task (`TaskMirrorTest.kt::writesTheFieldsOfATask`, `TaskMirrorTest.kt::writesADoneTaskAsCompleted`, `TaskMirrorTest.kt::writesThePriorities`,
  `TaskMirrorTest.kt::theParentIsWrittenOnlyWhenItIsPublished`), read back as the same task
  (`TaskMirrorTest.kt::whatIsWrittenIsReadBackAsTheSameTask`); iCalendar writing: escaping (`IcsWriterTest.kt::escapesTexts`), folding at 75 octets
  (`IcsWriterTest.kt::foldsLinesAtSeventyFiveOctets`), `CRLF` (`IcsWriterTest.kt::endsLinesWithCrlf`), read back identically by `IcsParser`
  (`IcsWriterTest.kt::whatIsWrittenIsReadBackIdenticallyByIcsParser`).
- R9: an unchanged task gives no write (`TaskMirrorTest.kt::anUnchangedTaskGivesNoWrite`); a changed one gives one write
  (`TaskMirrorTest.kt::aChangedTaskGivesOneWrite`); a pass is recorded and not replayed (`TaskConnectionRepositoryTest.kt::aMirrorPassIsRecordedAndNotReplayed`,
  `TaskMirrorClientTest.kt::anUnchangedTaskIsNotWrittenAgain`).
- R10: only a mirror writes, on its host, while its synchronisation is on (`TaskMirrorClientTest.kt::onlyAnActiveMirrorWrites`); a write
  carries no condition and the list is never read (`TaskMirrorClientTest.kt::writesATask`).
- R11: the row, the switch of the descriptions and the removal with its box, in the interface
  (`TaskMirrorUiTest.kt::aMirrorIsAddedFromTheCardThenRemovedWithItsList`); the list deleted, kept, or not deleted by the server
  (`TaskMirrorClientTest.kt::removingAMirrorCanDeleteItsList`).
- R12: a change in Kairos sends nothing before the next pass (`TaskMirrorClientTest.kt::anUnchangedTaskIsNotWrittenAgain`).
- R13: the identity is the one of the linked file (`TaskMirrorTest.kt::theIdentityIsTheOneOfTheLinkedFile`,
  `TaskConnectionRepositoryTest.kt::aMirrorPublishesTheIdentityOfTheLinkedFile`); two devices write the same objects
  (`TaskMirrorClientTest.kt::twoDevicesWriteTheSameObjects`).
- R14: the export is identical, byte for byte, without a mirror and with one
  (`TaskConnectionRepositoryTest.kt::theExportIsByteIdenticalWithoutAndWithAMirror`); the migration is additive (`TaskConnectionRepositoryTest.kt::theMirrorMigrationIsAdditive`).
- R15: the state of a mirror is purged with its connection (`TaskConnectionRepositoryTest.kt::removingAMirrorPurgesItsState`).
- R16: texts in the six languages (`StringsParityTest.kt`); the card, the bullet and the line of the Features pages of
  the site (`FeatureCatalogTest.kt::oneCardPerReadmeFeatureAndOneReadmeFeaturePerCard`,
  `FeatureCatalogTest.kt::readmeTableMatchesCatalog`).
- R17 to R20: the errors of § Errors and edge cases, with a fake transport
  (`TaskMirrorClientTest.kt::writeErrorsReadLikeThoseOfCalDavCalendars`, `TaskMirrorClientTest.kt::aRefusedListCreationIsReported`,
  `TaskMirrorClientTest.kt::refusedTasksAreCountedAndTheOthersPublished`, `TaskMirrorClientTest.kt::aMirrorListThatIsGoneIsReported`); R19 and R20 in the interface
  (`TaskMirrorUiTest.kt::theRowReportsRefusedTasksAndRecreatesAListThatIsGone`).

Real trial of 2026-12-24, by a temporary script that is not in the repository: the desktop transport and the whole
service against a local Radicale 3.9.4 over TLS. A list of other software refused; the list "Kairos" created, five
tasks published (escaped punctuation, a title folded at 75 octets, a deadline, a priority, a done task, a sub-task
filed under its parent); a second pass without any write; one write for a renamed task, one deletion for a deleted
one; the descriptions switched on rewrite the one task that has one; a title changed on the server stays until the
task changes in Kairos; a mirror removed then added again on its list takes it over; the list deleted on the server is
reported, then recreated and filled; a wrong stored password gives the error of the calendars; "Also delete the list
on the server" leaves nothing there. All as specified, no fix needed.

Manual, before the release: the mirror on Android (its transport is compiled by the continuous integration only), and
another server than Radicale (Nextcloud or Baikal).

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

- `IcsWriter` (`core/calendar/IcsWriter.kt`): `calendar(component, lines)` gives a `VCALENDAR` (`VERSION:2.0`,
  `PRODID:-//Kairos//Kairos//EN`) with one component; `escape` (RFC 5545: `\\`, `\;`, `\,`, `\n`; a tab is kept, the
  other control characters are removed); `fold` (physical lines of 75 UTF-8 octets at most, never cutting a character
  or a surrogate pair, each ended by `CRLF`); `utc` and `date` write an instant and a day.
- `VTodo.write(task, uid, parentUid, withDescription, stamp)`: `UID`; `DTSTAMP` = `stamp` and `LAST-MODIFIED` =
  `updatedAt`, both left out when `stamp` is null (the text that is fingerprinted); `SUMMARY`; `DUE;VALUE=DATE`;
  `PRIORITY` when the task has one; `STATUS:NEEDS-ACTION`, or `STATUS:COMPLETED` with `COMPLETED` (= `updatedAt`) and
  `PERCENT-COMPLETE:100`; `RELATED-TO;RELTYPE=PARENT` when `parentUid` is given; `DESCRIPTION` when asked and not
  blank. No `X-` property: nothing that Kairos would have to read back.
- `VTodo.icalPriority(priority)` (0 → 1, 1 → 5, otherwise 9). `VTodo.parse` and `VTodo.priorityOf` are in
  `taches-caldav.md`.
- `TaskMirror` (`core/connections/TaskMirror.kt`): `scope(snapshot, today, zone)` keeps the tasks `PERSONAL` that no
  manager sent, `TODO`, or `DONE` whose day of completion (`SpentReview.doneOn`) is less than `DONE_DAYS` (30) days
  before today, never `ARCHIVED`, sorted by id. `uid(task, uids)` is the identity of the linked file, otherwise
  `SyncReconcile.legacyUid`. `name(uid)` is 16 hexadecimal digits (`SyncRecords.hash`, FNV-1a 64 bits) and `.ics`;
  `isOwnName(name)` recognises such a name. `plan(tasks, uids, items, withDescriptions, stamp)` → `MirrorPlan(put,
  delete)`: a task is put (`MirrorPut(name, text, hash)`) when the fingerprint of its text written without stamp
  differs from `items[name]`; the names of `items` that no task wants are deleted; when two tasks have the same name,
  the smaller id wins.

#### CalDAV requests of the mirror (`core/connections/CalDav.kt`, `ui/app/CalDavClient.kt`, `ui/app/OnlineGate.kt`)

- **Choice of the list**: `CalDavClient.discover(account, tasks, allowEmpty)` is the discovery of the inbox
  (`taches-caldav.md`); for a mirror it accepts an account without any task list, and `Discovery.Found.home` is the
  folder whose collections were read, where the list is created. `CalDavClient.objectNames` asks the addresses of the
  objects of a list (`PROPFIND` depth 1 with `CalDavQueries.RESOURCES`, the `resourcetype` only), read by
  `CalDav.objectNames` (the last segment of each address that is not a collection); the objects are not read.
- **Writes** (`CalDavClient`): `createList` (`MKCALENDAR` with `CalDavQueries.mkcalendar(name)`: the display name and
  the component `VTODO`, on `<home>/kairos-<8 hexadecimal digits>/`); `checkList` (`PROPFIND` depth 0, at the start of
  a pass); `putTask` (`PUT <list>/<name>` with `Content-Type: text/calendar; charset=utf-8`, **without** `If-Match`;
  409 and 412: a second attempt); `deleteObject` (`DELETE`; 404 and 410 count as done); `recreateList` (`MKCALENDAR`
  at the address that the connection holds); `deleteList` (`DELETE` of the collection; 404 and 410 count as done). A
  write gives `Write.Done`, `Write.Refused(status)` (this object, R19), `Write.Failed` (the list, the account or the
  server: the pass stops) or `Write.GateClosed`.
- **Gate** (`OnlineGate`): `davTaskWrite` lets a write through only for a row whose role is `MIRROR`, to the host of
  that connection, while its synchronisation is on or for an explicit gesture (`deleteList`); `davPreviewWrite` creates
  the list at the explicit addition, before any row exists. A write succeeds on any 2xx, sends no `Depth`, and a
  refusal carries its HTTP status (`Result.Failed.status`). The policy is that of the readings: `https` only,
  credentials sent to the host of the connection only, redirects followed on the same host only.
- **Transport**: unchanged. Desktop, `DesktopHttp.kt` (`java.net.http`) sends every method; Android, `PUT` and `DELETE` through
  `HttpURLConnection`, `MKCALENDAR` through `Http11` like `PROPFIND` and `REPORT` (`AndroidRawHttp`).

#### Synchronisation (`ui/app/TaskConnectionSync.kt`)

- The schedule is that of the task connections (`taches-caldav.md` R7); `run` reads an inbox or publishes a mirror,
  by the role of the connection.
- Mirror pass (`publish`): `checkList`, then `KairosRepository.mirrorPlan` (the Personal view, the identities of the
  linked file and the state of the mirror, read under the lock of the database), then each `PUT` and each `DELETE`,
  one request at a time, outside the lock, each with its own 60 seconds. `KairosRepository.recordMirrorPass` records
  what the server accepted, by batches of 25, then the success with the number of refused tasks. A failure stops the
  pass, keeps what is done and is recorded like a failure of the inbox; the rest is replayed at the next pass.
- No publication at each change: the mirror follows the frequency of its connection (at most every 15 minutes on
  opening), which avoids bursts of writes when the schedule moves.

#### Service (`ui/app/OnlineConnections.kt`, `ui/app/DefaultOnlineConnections.kt`)

- `discoverMirrorLists(signIn)`; `addMirror(signIn, found, target, withDescriptions)`, whose `MirrorTarget` is
  `Create` or `Existing(list)` and whose `MirrorResult` is `Done(id)`, `NotEmpty` (R4), `Inbox` (R5), `NotCreated`
  (R18) or `Failed(error)`; `setMirrorDescriptions`; `recreateMirrorList` (R20); `removeMirror(id, deleteList)`, which
  can answer `NotDeleted` (R11). `TaskListsResult.Found` gains `mirrors` (the lists where this device publishes) and
  `home`.
- Nothing is written, neither secret nor row, when the list is refused. The account and the address of the list are
  the secrets of a task connection (`taches-caldav.md`); no backup is made.
- The name of a created list and the 8 digits of its address are parameters of the service (`mirrorListName`,
  `mirrorSlug`): the application gives its name and random digits, the tests fix them.

#### Interface (`ui/settings/OnlineConnectionsCard.kt`)

- The entry "Publish my tasks (CalDAV)" and its phases: `mirror-activation` (the text of R1, at each addition),
  `mirror-login` (the dialog of the account of the inbox), `mirror-pick` (create or choose, the refusals of R4, R5 and
  R18 under the choices, the box of R6).
- The row of a mirror in `TaskConnectionRow`: its kind, the text of R20 in place of the error, the number of refused
  tasks, the switch of the descriptions, "Recreate it". The dialog of "Remove" with its box and its error (R11).
- The new opening sentence of the card (R2). Texts in the six languages (`i18n.md`).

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
- `KairosRepository` (`data/KairosRepository.kt`): `addTaskConnection(connection, seen, items, beforeCommit)` writes
  `with_descriptions` and enters `items`, the names of a list taken over, with an empty fingerprint; `mirrorItems`,
  `mirrorPlan` (null unless the row is a mirror) and `recordMirrorPass` (what was written and deleted, and, at the end
  of a pass, its success and the number of refused tasks); `resetMirror` empties the state; `updateTaskConnection`
  keeps `withDescriptions` and `refused`; `removeTaskConnection(id)` deletes the row and its mirror state;
  `replaceAll` deletes the task connections, mirrors included. A failure is recorded as for the inbox
  (`recordTaskSyncFailure`).

### Interfaces

- **CalDAV server** (external): the requests of § CalDAV requests of the mirror (`PROPFIND`, `MKCALENDAR`, `PUT`,
  `DELETE`), through `OnlineGate.davTask` for the readings and `OnlineGate.davTaskWrite` for the writes.
- **iCalendar**: one `VCALENDAR` with one `VTODO` per published task, as `VTodo.write` and `IcsWriter` write it
  (§ Writing iCalendar).
- **Choices of a mirror**: the column `with_descriptions` of `task_connection`, with `role`, `sync_enabled` and
  `interval` (`taches-caldav.md` § Data model and migrations).
- **Interface texts**: § Interface texts, keys `online_mirror` and `online_mirror_…`.
- **Site and privacy policy**: the bullet of the feature on the Features pages (`site/pages/en/features.md`,
  `site/pages/fr/features.md`) carries the advice of R13; the entry of the online connections of the privacy policy
  (`site/en/privacy/index.html`, `publication.md`) says what a publication of tasks writes, and where.

### Traceability

| Req. | Code | Tests |
|------|------|-------|
| R1, R2 | `ui/settings/OnlineConnectionsCard.kt` | `TaskMirrorUiTest.kt::aMirrorIsAddedFromTheCardThenRemovedWithItsList` |
| R3 | `core/connections/CalDav.kt` (`CalDavQueries.mkcalendar`); `ui/app/CalDavClient.kt` (`discover`, `createList`); `ui/app/DefaultOnlineConnections.kt` (`addMirror`); `ui/settings/OnlineConnectionsCard.kt` | `CalDavTest.kt::theCreationAsksForATaskListWithItsName`, `TaskMirrorClientTest.kt::createsTheList`; real trial against Radicale |
| R4 | `core/connections/CalDav.kt` (`CalDav.objectNames`); `core/connections/TaskMirror.kt` (`isOwnName`); `ui/app/CalDavClient.kt` (`objectNames`); `ui/app/DefaultOnlineConnections.kt` (`addMirror`); `data/KairosRepository.kt` (`addTaskConnection`) | `CalDavTest.kt::readsTheNamesOfTheObjectsOfAList`, `TaskMirrorClientTest.kt::aNonEmptyListIsRefused`, `TaskMirrorClientTest.kt::aListPublishedByKairosIsTakenOver`, `TaskConnectionRepositoryTest.kt::aListAlreadyPublishedIsTakenOver`, `TaskMirrorUiTest.kt::aListOfOtherSoftwareOrOfTheInboxIsRefused`; real trial against Radicale |
| R5 | `ui/app/DefaultOnlineConnections.kt` (`addMirror`, `addInbox`); `ui/settings/OnlineConnectionsCard.kt` | `TaskMirrorClientTest.kt::theListOfAnInboxIsRefused`, `TaskMirrorUiTest.kt::aListOfOtherSoftwareOrOfTheInboxIsRefused` |
| R6 | `core/connections/VTodo.kt` (`write`); `data/KairosRepository.kt` (`with_descriptions`); `ui/app/TaskConnectionSync.kt` (`publish`); `ui/settings/OnlineConnectionsCard.kt` | `TaskMirrorTest.kt::descriptionsAreWrittenOnlyWhenTheBoxIsChecked`, `TaskConnectionRepositoryTest.kt::theChoiceOfTheDescriptionsIsKeptAndRewritesWhatHasOne`, `TaskMirrorClientTest.kt::writesATask`; real trial against Radicale |
| R7 | `core/connections/TaskMirror.kt` (`scope`, `plan`); `ui/app/CalDavClient.kt` (`deleteObject`) | `TaskMirrorTest.kt::theScopeKeepsPersonalTasksToDoOrDoneLessThanThirtyDaysAgo`, `TaskMirrorTest.kt::theScopeHoldsNoTeamTask`, `TeamIsolationTest.kt::noTeamTaskIsPublished`, `TaskMirrorTest.kt::aTaskGoneOrOutOfTheScopeGivesOneDeletion`, `TaskMirrorClientTest.kt::deletesAnObject`; real trial against Radicale |
| R8 | `core/connections/VTodo.kt` (`write`, `icalPriority`); `core/calendar/IcsWriter.kt` | `TaskMirrorTest.kt::writesTheFieldsOfATask`, `TaskMirrorTest.kt::writesADoneTaskAsCompleted`, `TaskMirrorTest.kt::writesThePriorities`, `TaskMirrorTest.kt::theParentIsWrittenOnlyWhenItIsPublished`, `TaskMirrorTest.kt::whatIsWrittenIsReadBackAsTheSameTask`, `IcsWriterTest.kt::escapesTexts`, `IcsWriterTest.kt::foldsLinesAtSeventyFiveOctets`, `IcsWriterTest.kt::endsLinesWithCrlf`, `IcsWriterTest.kt::whatIsWrittenIsReadBackIdenticallyByIcsParser` |
| R9 | `core/connections/TaskMirror.kt` (`plan`, the fingerprint); `data/KairosRepository.kt` (`mirrorPlan`, `recordMirrorPass`) | `TaskMirrorTest.kt::anUnchangedTaskGivesNoWrite`, `TaskMirrorTest.kt::aChangedTaskGivesOneWrite`, `TaskConnectionRepositoryTest.kt::aMirrorPassIsRecordedAndNotReplayed`, `TaskMirrorClientTest.kt::anUnchangedTaskIsNotWrittenAgain` |
| R10 | `ui/app/OnlineGate.kt` (`davTaskWrite`); `ui/app/CalDavClient.kt` (`putTask`, without `If-Match`); `ui/app/TaskConnectionSync.kt` (the mirror is never read) | `TaskMirrorClientTest.kt::onlyAnActiveMirrorWrites`, `TaskMirrorClientTest.kt::writesATask` |
| R11 | `ui/settings/OnlineConnectionsCard.kt`; `ui/app/DefaultOnlineConnections.kt` (`setMirrorDescriptions`, `removeMirror`); `ui/app/CalDavClient.kt` (`deleteList`) | `TaskMirrorUiTest.kt::aMirrorIsAddedFromTheCardThenRemovedWithItsList`, `TaskMirrorClientTest.kt::removingAMirrorCanDeleteItsList` |
| R12 | `ui/app/TaskConnectionSync.kt` | `TaskMirrorClientTest.kt::anUnchangedTaskIsNotWrittenAgain` |
| R13 | `core/connections/TaskMirror.kt` (`uid`, `name`) | `TaskMirrorTest.kt::theIdentityIsTheOneOfTheLinkedFile`, `TaskConnectionRepositoryTest.kt::aMirrorPublishesTheIdentityOfTheLinkedFile`, `TaskMirrorClientTest.kt::twoDevicesWriteTheSameObjects` |
| R14 | `data` (`20.sqm`; no `RecordKind`, nothing in `SyncScope`, `ExportCodec` or the packages); `data/KairosStore.kt` (`MARKERS`) | `TaskConnectionRepositoryTest.kt::theExportIsByteIdenticalWithoutAndWithAMirror`, `TaskConnectionRepositoryTest.kt::theMirrorMigrationIsAdditive` |
| R15 | `data/KairosRepository.kt` (`removeTaskConnection`, `replaceAll`) | `TaskConnectionRepositoryTest.kt::removingAMirrorPurgesItsState` |
| R16 | `FeatureCatalog.kt` (card `caldav_tasks`); the Features pages of the site | `FeatureCatalogTest.kt::oneCardPerReadmeFeatureAndOneReadmeFeaturePerCard`, `FeatureCatalogTest.kt::readmeTableMatchesCatalog` |
| R17 | `ui/app/CalDavClient.kt`; `ui/app/TaskConnectionSync.kt`; `ui/settings/OnlineConnectionsCard.kt` | `TaskMirrorClientTest.kt::writeErrorsReadLikeThoseOfCalDavCalendars`; real trial against Radicale |
| R18 | `ui/app/CalDavClient.kt` (`createList`); `ui/app/DefaultOnlineConnections.kt` (`addMirror`); `ui/settings/OnlineConnectionsCard.kt` | `TaskMirrorClientTest.kt::aRefusedListCreationIsReported` |
| R19 | `ui/app/CalDavClient.kt` (`putTask`); `ui/app/TaskConnectionSync.kt` (`publish`); `ui/settings/OnlineConnectionsCard.kt` | `TaskMirrorClientTest.kt::refusedTasksAreCountedAndTheOthersPublished`, `TaskMirrorUiTest.kt::theRowReportsRefusedTasksAndRecreatesAListThatIsGone` |
| R20 | `ui/app/CalDavClient.kt` (`checkList`, `recreateList`); `ui/app/DefaultOnlineConnections.kt` (`recreateMirrorList`); `ui/settings/OnlineConnectionsCard.kt` | `TaskMirrorClientTest.kt::aMirrorListThatIsGoneIsReported`, `TaskMirrorUiTest.kt::theRowReportsRefusedTasksAndRecreatesAListThatIsGone`; real trial against Radicale |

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
- **The mirror brings its own migration** (2026-12-24): `20.sqm` adds what only the mirror uses, the columns
  `with_descriptions` and `refused` and the table `task_mirror_item`; the specification of 2026-12-12 had one migration with the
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
  the identity that its activation would give (`legacy:task:<id>:<createdAt>`), so activating later renames nothing
  but the intact example tasks (below).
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
- **Settled with the code** (2026-12-24): the entries that follow were decided while implementing; like the previous
  ones, they are defaults of the implementer for the owner's review.
- **The fingerprint leaves out `DTSTAMP` and `LAST-MODIFIED`** (2026-12-24): both change without anything that the
  mirror publishes changing (a timer started, time spent, a move in the schedule touch `updatedAt`). With them, R9
  would not hold.
- **A done task carries `PERCENT-COMPLETE:100`** (2026-12-24), with `STATUS:COMPLETED` and `COMPLETED`: some clients
  read the percentage. `COMPLETED` is the instant of the last change of the task, as the day it was done is.
- **Each pass first asks whether the list is there** (2026-12-24): one `PROPFIND` of depth 0, which reads no object. A
  pass with nothing to write then still knows that the server answers and that the account is accepted, so "Sync now"
  offline does not say "Tasks published."; and a missing list is known at once (R20), whereas servers answer a write
  into a missing collection with 404 or 409, which reads like a refused task. Rejected: reading the list back.
- **What counts as a refused task** (2026-12-24): on the write of an object, 400, 403, 413, 415, 422 and 423, and 409
  and 412 after the second attempt, speak of that object (invalid data, an identity already taken, a lock, a size);
  401 is the account and stops the pass, like every other failure. A list that refuses every write thus shows the
  number of its refused tasks rather than a failed pass.
- **The number of refused tasks is hidden under an error** (2026-12-24): it is that of the last pass that succeeded.
- **The plan is computed in the repository** (2026-12-24): `mirrorPlan` reads the Personal view, the identities of the
  linked file and the state of the mirror under one lock; `TaskMirror.plan` stays pure. The writes happen outside the
  lock, and the state advances by batches of 25 accepted writes, so a pass cut short replays little.
- **No overall time limit on a pass of a mirror** (2026-12-24): a first publication may count hundreds of writes; each
  request has its own 60 seconds. The inbox keeps its 60 seconds for the whole reading.
- **Writes go through their own door** (2026-12-24): `OnlineGate.davTaskWrite` accepts a mirror only, so no code path
  lets an inbox or a calendar write. "Also delete the list on the server" is the one write allowed while the
  synchronisation is off, because the user asks for it at that moment; "Recreate it" is offered only while it is on,
  since it publishes.
- **"Recreate it" when the server refuses the creation** (2026-12-24): the state is emptied and a pass runs all the
  same, because the list may exist again (recreated from elsewhere); the text of R18 is shown only if it is still
  missing.
- **A list where this device publishes is never an inbox** (2026-12-24): R5 in the other direction; Kairos would
  receive its own tasks. It is not offered for a second mirror either.
- **An object already gone is deleted** (2026-12-24): 404 and 410 on a `DELETE`, of an object or of the list, count as
  done.
- **The export test lives with the connections** (2026-12-24): there is no `ExportCodecTest`; the byte-for-byte
  comparison is `TaskConnectionRepositoryTest.kt::theExportIsByteIdenticalWithoutAndWithAMirror`. The client tests of
  the mirror have their own file, `TaskMirrorClientTest.kt`, beside `CalDavTaskClientTest.kt` of the inbox.
- **Activating the linked file later renames the intact examples** (2026-12-24): the example tasks of a new database
  take the identity `example:<n>` at that activation, so their objects are deleted and written once under a new name;
  every other task keeps its identity (§ Decisions, "Identity published").
- **Texts added by the implementation** (2026-12-24): the title of the choice of the list, "Create the list “Kairos”",
  "(already published)", the kind "Published tasks", "Tasks published.", the title and the text of "Remove", and "The
  server did not delete the list…" (§ Interface texts).
- **Older specs changed in place** (2026-12-24): `connexions-en-ligne.md`, `modele-donnees.md` and `publication.md`,
  in the old format, only gain references to this spec, which carries the behaviour (decision 0004 of SKOHscripts/wip,
  point 6); they are not rewritten.
- **The transport of Android is unchanged** (2026-12-24): `MKCALENDAR` already takes the path of the WebDAV methods,
  and `PUT` and `DELETE` are methods that `HttpURLConnection` sends. It is compiled by the continuous integration
  only, and tried by hand before the release (§ Success criteria).

### Open questions

None is left open (§ Decisions and pitfalls, entries of 2026-12-24).

### Impacts on existing specs

Reported on 2026-12-24, with the implementation:

- `connexions-en-ligne.md`: principle 4 ("in one direction only", « dans un seul sens ») holds for the calendars, with
  a reference to this spec; the opening sentence of the card; the write requests of `OnlineGate`.
- `taches-caldav.md`: the status of the mirror, and the list of a mirror never offered as an inbox.
- `modele-donnees.md`: the columns `with_descriptions` and `refused` of `task_connection` and the table
  `task_mirror_item`, schema 21.
- `export-import.md`: the state of the mirror outside the export.
- The catalogue and the Features pages of the site (FR, EN): the card "CalDAV tasks" gains the mirror, without a new
  card or line (`liste-fonctionnalites.md` names no card: nothing to change there).
- `publication.md`: the entry of the privacy policy.
- `docs/spec/README.md` and `docs/ROADMAP.md`: the mirror implemented.
- `distribution.md` and the store listings: nothing (no permission, no anti-feature).
