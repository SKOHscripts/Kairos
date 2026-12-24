# CalDAV tasks: the inbox

_Role: link the tasks of Kairos to a CalDAV server (Radicale, Nextcloud, Baikal…) **without two-way synchronisation**,
and so without conflict: each collection has one writer only. This spec holds the rules shared by the two steps, and
step T1, the **inbox**: a task list of the server from which each new task enters Kairos once, in "À traiter". Step T2,
the **mirror**, in which Kairos publishes its Personal tasks, is specified in `caldav-task-mirror.md`. Files covered (at
implementation): `core/connections/VTodo.kt`, `core/connections/TaskInbox.kt`, `core/connections/CalDav.kt` (`VTODO`
requests), `core/connections/SyncSchedule.kt`, `data` (tables `task_connection`, `task_inbox_seen`, migration `19.sqm`,
`KairosRepository`, `KairosStore` (`MARKERS`)),
`ui/app/{CalDavClient,OnlineGate,TaskConnectionSync,ConnectionWatcher}.kt`, `ui/app/Http11.kt`,
`ui/settings/OnlineConnectionsCard.kt`, `androidApp/{AndroidHttp,SyncJobService,ConnectionScheduler}.kt`,
`desktopApp/DesktopHttp.kt`, `FeatureCatalog` (card `caldavTasks`). Tests: `VTodoTest`, `TaskInboxTest`,
`CalDavTaskClientTest`, `TaskConnectionRepositoryTest`, `NetworkIsolationTest`, `TeamIsolationTest`, `ExportCodecTest`,
`FeatureCatalogTest`._

Status: not implemented, planned for 4.11.0 (the generator of the suite skips the citations of such a spec, `wip/docs/spec/code-map.md` R3).

Ticket: [#325](https://github.com/SKOHscripts/Kairos/issues/325) (a user's feedback: Radicale, DAVx5 and GNOME
Calendar). **Specified on 2026-12-12, not implemented.** Owner's decision of the same day: the inbox (T1), **then** the
mirror (T2), which **reopens** principle 4 of `connexions-en-ligne.md` ("nothing leaves through a connection", « rien
ne sort par une connexion ») and the line "tasks and contacts: no" (« tâches et contacts : non ») of its out-of-scope
section (§ Decisions and pitfalls). Rewritten in the common format of the suite, in English, on 2026-12-24, and split
by step on the same day, without any change of behaviour: this spec keeps the shared rules and the inbox, and the
mirror (T2) is specified in `caldav-task-mirror.md`. It replaces the former `taches-caldav.md` (old format, French).
What the split settled is dated 2026-12-24 in § Decisions and pitfalls.

- [ ] **T1**: inbox, Android and desktop.

## 1. Business need

### Problem and goal

Whoever hosts their calendar (Radicale, Nextcloud, Baikal) and synchronises it on their devices (DAVx5, GNOME Calendar,
Thunderbird, tasks.org, jtx Board) already reads their calendars in Kairos since 4.4.0 (#259; the author of #325
confirms that it works on their installation). What they miss is the **tasks**:

- a task noted on the fly on the phone or in GNOME Calendar should arrive in Kairos, without copying it by hand: the
  inbox, this spec;
- the tasks of Kairos should be visible on the devices and in the software that do not have Kairos: the mirror,
  `caldav-task-mirror.md`.

A two-way synchronisation would raise the problems that had writing set aside on 2026-11-21 (`connexions-en-ligne.md`
§ Hors périmètre): identity, conflicts, deletions, bursts of writes. The answer chosen removes them by construction:
**a collection has one writer only**, so there is never anything to merge.

### Users and roles

- **The user of Kairos**, on Android or the desktop, with an account on a CalDAV server of their choice: the only role.
  The web version does not offer the connection (R2), and the Team space takes no part (R4).

### Requirements

Shared by both steps (`caldav-task-mirror.md` cites them instead of repeating them):

- **R1.** While no task connection has been added, Kairos makes no additional request and the export does not change:
  task connections are off by default and added one by one, like the online calendars.
- **R2.** When the user opens "Add a connection" in the "Online connections" card (Settings → Data) on Android or the
  desktop, Kairos offers one more entry, "Task inbox (CalDAV)", with its text before activation (§ Interface texts);
  the web version does not offer it, as for CalDAV calendars. The entry of the mirror: `caldav-task-mirror.md` R1.
- **R3.** Kairos never uses the same collection as an inbox and as a mirror. The rule is enforced when a mirror is
  added: `caldav-task-mirror.md` R5.
- **R4.** Team tasks never leave and never enter: the inbox and the mirror only touch the Personal space.
- **R5.** When the device is offline, everything works; when a reading or a publication fails, nothing changes and it
  is replayed, by the same rules as the calendars.
- **R6.** Kairos lists the task connections under the connected calendars, each with
  "\<host\> · synced on DD/MM at HH:MM", its frequency, its error, "Sync now", the switch and "Remove".
- **R7.** Kairos runs the task connections on the same schedule as the online calendars: the same frequencies and the
  same spacing after a failure, in the background on Android, and while the application is open on the desktop.
- **R8.** The connections and the memory of the inbox stay on the device, outside the export, the backup, the linked
  file and the team packages; the export format does not change, and received tasks are ordinary tasks. The state of
  the mirror follows the same rule: `caldav-task-mirror.md` R14.
- **R9.** When a task connection is removed, Kairos deletes it with the memory of its inbox; when the data is replaced
  (import "Replace", restoration), Kairos deletes the task connections like those of the calendars, and purges the
  orphan secrets at launch. The state of a mirror goes with its connection: `caldav-task-mirror.md` R15.
- **R10.** The feature has its catalogue card "CalDAV tasks", with `since` = the version of T1, on Android and the
  desktop, its bullet and its line on the Features pages of the site, and its texts in the six languages. The mirror
  joins this card: `caldav-task-mirror.md` R16.

Inbox (T1):

- **R11.** When the user adds an inbox, Kairos asks for the server address, the username and the password, by the same
  rules as CalDAV (`https` only, an app password is advised); a CalDAV account already added on this device is chosen
  in a list, without typing its password again.
- **R12.** Kairos then lists the **task lists** of the account (the collections that accept tasks); **none is checked
  by default**; one list only.
- **R13.** Kairos then shows a **preview**, "N open tasks in “Name”", with the box **"Also take the tasks already
  there"**, checked; when the box is unchecked, only the tasks created after the addition will arrive.
- **R14.** When the user presses "Add", Kairos makes an automatic backup first, whose failure forbids the addition,
  then does the first reading.
- **R15.** A received task arrives in "À traiter" of the Day view ("To process" in English), in the Personal space,
  like a captured task: it has no points, so it asks to be qualified (`vue-jour.md`, `methode-gtd.md`).
- **R16.** A received task takes from the server its title ("Untitled" when it is empty, 200 characters at most), its
  description, its deadline (the date of `DUE`, in the local time zone) and its priority when the server gives one (1
  to 4 → P0, 5 → P1, 6 to 9 → P2; 0 or absent: none); it does not take the recurrence, the sub-tasks, the categories,
  the alarms, the attachments, the "in progress" state nor the percentage.
- **R17.** Only **open** tasks arrive: neither completed nor cancelled.
- **R18.** The server writes the inbox and Kairos reads each task **once**; a received task then belongs to Kairos.
  Editing, completing or deleting it in Kairos changes nothing on the server; editing or deleting it on the server
  changes nothing in Kairos; deleting it in Kairos does not make it come back. The server keeps its copy: emptying the
  list is up to the user (§ Out of scope / deferred).
- **R19.** When two devices have the same inbox, they create one task only: it has the same identity on both
  (§ Technical solution), and the linked file brings them together.

Errors:

- **R20.** An error of a task connection shows the same texts as the CalDAV calendars (`connexions-en-ligne.md` § Hors
  ligne et erreurs). The mirror adds three texts of its own (`caldav-task-mirror.md` § Errors and edge cases).

### Business rules and data

#### One writer per collection

| | Inbox (T1, this spec) | Mirror (T2, `caldav-task-mirror.md`) |
|---|---|---|
| Who writes the collection | the server | Kairos |
| What Kairos does | reads, and takes each new open task once | writes, and never reads back |
| A change made elsewhere | no longer changes the task in Kairos: a received task belongs to Kairos | is overwritten at the next publication |

Never the same collection for both (R3).

#### What a received task takes

| From the server | In Kairos |
|---|---|
| Title | the title; "Untitled" when it is empty; 200 characters at most |
| Description | the description |
| `DUE` | the deadline: the date of `DUE`, in the local time zone |
| Priority, when the server gives one | 1 to 4 → P0, 5 → P1, 6 to 9 → P2; 0 or absent: none |
| Recurrence, sub-tasks, categories, alarms, attachments, "in progress" state, percentage | not taken |

- RFC 5545: 1 is the highest priority, 9 the lowest, 0 undefined.
- Only open tasks arrive, neither completed nor cancelled (R17).
- A received task is a task of the Personal space with no points (R15).

#### Identity and memory of the inbox

- A received task has an identity computed from the identifier that the server gives it, without the account nor the
  collection: two devices, or two accounts to the same server, that capture the same task give it the same identity,
  and the linked file brings the two tasks together (R19). An identity already present in the database is not created
  again.
- Each inbox remembers, on the device, the tasks it has seen. A seen task is never taken again, even when it was
  deleted in Kairos afterwards (R18). The memory forgets the tasks that are gone from the server.
- With "Also take the tasks already there" unchecked, the tasks of the preview are noted as seen without being taken
  (R13).

#### Defaults and bounds

| Item | Default or bound |
|---|---|
| Task connections | none: each one is added explicitly (R1) |
| Task lists offered for an inbox | none checked; one list only (R12) |
| "Also take the tasks already there" | checked (R13) |
| Title of a received task | "Untitled" when empty; 200 characters at most (R16) |
| Identity of a received task | 100 characters at most, the limit of identities (`synchronisation.md` § Identité) |

#### Interface texts

English is the fallback language of the application and the reference for the six translations; the French column is
the text of the specification of 2026-12-12. "Online connections", "Add a connection", "Add", "Sync now", "Remove" and
"… · synced on … at …" are texts that Kairos already has (`connexions-en-ligne.md`). The texts of the mirror are in
`caldav-task-mirror.md`.

| Where | English | French |
|---|---|---|
| Card and its menu (R2) | "Online connections", "Add a connection" | « Connexions en ligne », « Ajouter une connexion » |
| Entry of the menu (R2) | "Task inbox (CalDAV)" | « Boîte de réception de tâches (CalDAV) » |
| Text before activation (R2) | "Kairos will read this task list on your server. Each new open task arrives once in “To process”; changing it on the server afterwards no longer changes the one in Kairos. Kairos writes nothing to the server." | « Kairos lira cette liste de tâches sur votre serveur. Chaque nouvelle tâche ouverte arrive une fois dans « À traiter » ; la modifier ensuite sur le serveur ne change plus celle de Kairos. Kairos n’écrit rien sur le serveur. » |
| Line of a task connection (R6) | "\<host\> · synced on DD/MM at HH:MM" | « \<hôte\> · synchronisé le JJ/MM à HH:MM » |
| Buttons of a task connection (R6) | "Sync now", "Remove" | « Synchroniser maintenant », « Retirer » |
| Preview of an inbox (R13) | "N open tasks in “Name”" | « N tâches ouvertes dans « Nom » » |
| Box of the preview (R13) | "Also take the tasks already there" | « Prendre aussi les tâches déjà présentes » |
| Button of the addition (R14) | "Add" | « Ajouter » |
| Section of the Day view (R15) | "To process" | « À traiter » |
| Title of a received task whose title is empty (R16) | "Untitled" | « Sans titre » |
| Catalogue card (R10) | "CalDAV tasks" | « Tâches CalDAV » |

### Errors and edge cases

- **Offline, or a reading that fails** (R5): nothing changes, and it is replayed by the rules of the calendars; the
  texts are those of the CalDAV calendars (R20).
- **The automatic backup fails** when an inbox is added (R14): no addition.
- **A task of the server without identifier (`UID`)**: ignored.
- **A task of the server with an empty title**: "Untitled"; **with a long title**: 200 characters at most (R16).
- **A `DUE` with a time**: the deadline is its date in the local time zone (R16).
- **A priority 0 or absent**: no priority (R16).
- **A completed or cancelled task** of the server: it does not arrive (R17).
- **A received task deleted in Kairos**: it does not come back (R18). **A task gone from the server**: the memory of
  the inbox forgets it.
- **The same task captured by two devices**: one task, since the identity is the same (R19). **A second device that
  adds the inbox later**, with "Also take the tasks already there" checked: it takes again a task that was received
  then deleted elsewhere (§ Decisions and pitfalls).
- **The list of the inbox chosen for a mirror**: refused when the mirror is added (R3).

### Non-functional requirements

- **Permissions and dependencies**: no permission and no dependency more, for both steps. CalDAV is a generic
  protocol: no F-Droid anti-feature.
- **Purity of `core`**: `core` stays pure: reading of iCalendar tasks and plan of capture here, writing and plan of
  publication in `caldav-task-mirror.md`; neither request nor clock.
- **Export format**: unchanged. Received tasks are ordinary tasks; the connections and the memory of the inbox stay on
  the device, outside the export, the backup, the linked file and the team packages (R8).
- **Isolation**: no `team_*` table is read or written, by either step (R4).
- **Privacy**: a task connection is an explicit addition, after its text before activation (R2). The inbox writes
  nothing to the server. The address of a list does not enter the database, since it often holds the username (§ Data
  model and migrations).
- **Platforms**: Android and the desktop; not the web version (R2).
- **i18n**: texts in the six languages (`i18n.md`).

### Success criteria

The tests below are planned: none exists while the status says "not implemented". Their classes are those that the
specification of 2026-12-12 announces; each is cited as its file and its test, the form that the generators of the
suite read.

- R1: with a closed network gate, no request leaves (`NetworkIsolationTest.kt::aClosedGateSendsNoTaskRequest`).
- R1, R8: the export is identical, byte for byte, without a task connection and with one
  (`ExportCodecTest.kt::theExportIsByteIdenticalWithoutAndWithATaskConnection`).
- R4: no team task is received (`TeamIsolationTest.kt::noTeamTaskIsReceived`); none is published either, which
  `caldav-task-mirror.md` proves.
- R8: the migration is additive (`TaskConnectionRepositoryTest.kt::theMigrationIsAdditive`).
- R9: a connection is added then removed, and its memory is purged with it
  (`TaskConnectionRepositoryTest.kt::aConnectionIsAddedThenRemoved`,
  `TaskConnectionRepositoryTest.kt::removingAConnectionPurgesItsMemory`).
- R10: texts in the six languages; the catalogue card "CalDAV tasks", `since` = the version of T1, Android and desktop;
  the bullet and the line of the Features pages of the site
  (`FeatureCatalogTest.kt::oneCardPerReadmeFeatureAndOneReadmeFeaturePerCard`,
  `FeatureCatalogTest.kt::readmeTableMatchesCatalog`, two tests that exist and that the new card must pass).
- R12: the client discovers the task lists (`CalDavTaskClientTest.kt::discoversTheTaskLists`, fake transport).
- R13: the client reads a list (`CalDavTaskClientTest.kt::readsTheTasksOfAList`, fake transport); with "Also take the
  tasks already there" unchecked, the tasks of the preview are noted as seen without being taken
  (`TaskInboxTest.kt::withTheBoxUncheckedTheTasksOfThePreviewAreSeenAndNotTaken`).
- R16: reading a task: title and description (`VTodoTest.kt::readsTitleAndDescription`), `DUE` as a date or as a date
  and time, in the time zone (`VTodoTest.kt::readsDueAsADateOrADateTimeInTheZone`), priorities 0 to 9
  (`VTodoTest.kt::mapsThePrioritiesZeroToNine`), an absent `UID`, ignored (`VTodoTest.kt::aTaskWithoutUidIsIgnored`),
  escaped texts and folded lines (`VTodoTest.kt::readsEscapedTextsAndFoldedLines`), examples of Radicale, Nextcloud
  Tasks, tasks.org and GNOME Calendar
  (`VTodoTest.kt::readsTheExamplesOfRadicaleNextcloudTasksTasksOrgAndGnomeCalendar`).
- R17: completed and cancelled tasks are set aside (`VTodoTest.kt::completedAndCancelledTasksAreSetAside`).
- R18: a seen task is never taken again, even deleted afterwards in Kairos
  (`TaskInboxTest.kt::aSeenTaskIsNeverTakenAgainEvenDeletedInKairos`); the memory forgets the `UID`s gone from the
  server (`TaskInboxTest.kt::theMemoryForgetsTheUidsGoneFromTheServer`).
- R19: an identity already present in the database is not created again
  (`TaskInboxTest.kt::anIdentityAlreadyInTheDatabaseIsNotCreatedAgain`).
- R20: the errors read like those of the CalDAV calendars
  (`CalDavTaskClientTest.kt::errorsReadLikeThoseOfCalDavCalendars`, fake transport).
- R12, R13 and R20: manual too, a real trial of the client against Radicale on the desktop.
- R2, R3, R5, R6, R7, R11, R14 and R15: the specification of 2026-12-12 names no test for them, beyond the texts in the
  six languages (§ Open questions).

### Out of scope / deferred

- **Two-way synchronisation** of one and the same task: no, this is what the rule "one writer only" avoids.
- **Emptying the inbox on the server** after the capture (deleting or completing the received task): set aside for T1,
  which writes nothing; a lead to reopen if the feedback asks for it.
- Recurrences, sub-tasks, categories and alarms received.
- Web version; Microsoft To Do, Google Tasks (their own APIs, not CalDAV).
- What only the mirror sets aside is in `caldav-task-mirror.md` § Out of scope / deferred.

## 2. Technical solution

### Design

#### Reading iCalendar (`core`, pure)

- `VTodo.parse(component: IcsComponent, zone: TimeZone): RemoteTask?` on the tree of `IcsParser` (already generic:
  unknown components are kept). `RemoteTask(uid, title, description, due: LocalDate?, priority: Int?, open: Boolean)`.
  A `DUE` with a time → its date in `zone`; `STATUS:COMPLETED` or `CANCELLED`, or `COMPLETED` present →
  `open = false`.
- `VTodo.priorityOf(ical: Int?): Int?` (1-4 → 0, 5 → 1, 6-9 → 2, otherwise null). `VTodo.icalPriority` and
  `VTodo.write` come with the mirror.
- `TaskInbox.plan(remote, seen, existingUids, takeExisting)` → `InboxPlan(capture: List<RemoteTask>,
  markSeen: Set<String>, forget: Set<String>)`: `capture` = the open tasks, not seen, whose identity (`inboxUid`) does
  not exist yet; `forget` = the seen `UID`s that are no longer on the server.
- `TaskInbox.inboxUid(remoteUid)` = `vtodo:<UID>`, or `vtodo:#<FNV-1a 64 bits in hexadecimal>` when the result exceeds
  100 characters (the limit of uids, `synchronisation.md` § Identité). Deterministic, without the account nor the
  collection: two devices (or two accounts to the same server) that capture the same task give it the same identity.

#### CalDAV requests (`core/connections/CalDav.kt`, `ui/app/CalDavClient.kt`)

- **Discovery**: the same path as O2 (the CalDAV calendars of `connexions-en-ligne.md`); `CalDav.taskLists` keeps the
  collections whose `supported-calendar-component-set` contains `VTODO` (absent: accepted, as for `VEVENT`).
- **Reading the inbox**: `REPORT` `calendar-query`, filter `VTODO` **without** `time-range` (a task often has no
  date), a property filter `STATUS` not equal to `COMPLETED` when the server allows it, otherwise filtered in `VTodo`.
  `CalDavMerge` is not used: each object is read on its own.
- **Transport**: desktop, `java.net.http` (every method); Android, `PROPFIND` and `REPORT` through `Http11`. The
  transport of the writes is in `caldav-task-mirror.md`.
- **Gate**: `OnlineGate.davTask(connectionId, …)`: the same address policy, the same host, a closed gate without a
  connection. Both steps go through it.

#### Synchronisation (`ui/app/TaskConnectionSync.kt`)

- The same schedule as the online calendars: `SyncSchedule.due`, `afterFailure`, `ConnectionWatcher` (`runDue` for the
  tasks too), the background job of Android (`ConnectionScheduler` counts the frequencies of the task connections), the
  desktop while the application is open.
- Inbox: read, `TaskInbox.plan`, `captureInboxTasks`. The pass of a mirror is in `caldav-task-mirror.md`.

#### Interface (`ui/settings/OnlineConnectionsCard.kt`)

- The entry of addition "Task inbox (CalDAV)", its dialog (§ Requirements), and the list of the task connections under
  the connected calendars, with "\<host\> · synced on DD/MM at HH:MM", the frequency, the error, "Sync now", the switch
  and "Remove".
- Texts in the six languages (`i18n.md`).

### Data model and migrations

- Additive migration `19.sqm` (schema 19 → 20):

  ```sql
  task_connection(id INTEGER PRIMARY KEY AUTOINCREMENT, role TEXT NOT NULL /* INBOX | MIRROR */, name TEXT NOT NULL,
      host TEXT NOT NULL, account TEXT NOT NULL, sync_enabled INTEGER NOT NULL DEFAULT 1, interval TEXT NOT NULL,
      last_attempt_at TEXT, last_sync_at TEXT, last_error TEXT, failures INTEGER NOT NULL DEFAULT 0,
      next_attempt_at TEXT, created_at TEXT NOT NULL)
  task_inbox_seen(connection_id INTEGER NOT NULL, remote_uid TEXT NOT NULL,
      PRIMARY KEY (connection_id, remote_uid))
  ```

  The inbox writes `INBOX` in `role`; `MIRROR`, the column `with_descriptions` and the table `task_mirror_item` come
  with the mirror, in its own migration `20.sqm` (`caldav-task-mirror.md` § Data model and migrations; § Decisions and
  pitfalls here). Marker `20L` (table `task_connection`) at the head of `KairosStore.MARKERS`. No `RecordKind`, nothing
  in `SyncScope`, `ExportCodec` or the packages.
- Secrets: `account:<compte>` (the secret of the account, as `connexions-en-ligne.md` names it) is shared with the
  CalDAV calendars of the same account; `remote:task:<id>` = the absolute address of the list. The address of the list
  does not enter the database (it often holds the username).
- `KairosRepository.captureInboxTasks(connectionId, plan, now)`: one transaction (the tasks created with the uid
  `inboxUid`, the memory updated) through the usual `write` path; a created task follows `changed`, then the linked
  file. `recordTaskConnection…` for a success and for a failure, local metadata only. `removeTaskConnection(id)` deletes
  the row and its memory (and, with the mirror, its mirror state: `caldav-task-mirror.md`).
- `replaceAll` (import "Replace", restoration) deletes the task connections like those of the calendars; the orphan
  secrets are purged at launch.

### Interfaces

- **CalDAV server** (external): the requests of § CalDAV requests (`PROPFIND`, `REPORT` `calendar-query`), through
  `OnlineGate.davTask`.
- **iCalendar**: the `VTODO` components of the server, as `VTodo.parse` reads them (§ Reading iCalendar).
- **Kind and choices of a connection**: the columns `role`, `sync_enabled` and `interval` of `task_connection` (§ Data
  model and migrations).
- **Interface texts**: § Interface texts. The specification of 2026-12-12 names no string key.

### Traceability

Planned code and planned tests: nothing below exists while the status says "not implemented".

| Req. | Code | Tests |
|------|------|-------|
| R1 | `OnlineGate.davTask` (closed gate without a connection) | `NetworkIsolationTest.kt::aClosedGateSendsNoTaskRequest`, `ExportCodecTest.kt::theExportIsByteIdenticalWithoutAndWithATaskConnection` |
| R2 | `ui/settings/OnlineConnectionsCard.kt` | none named |
| R3 | `ui/settings/OnlineConnectionsCard.kt` (the refusal comes with the mirror) | none named |
| R4 | `KairosRepository` (`captureInboxTasks`); no `team_*` table | `TeamIsolationTest.kt::noTeamTaskIsReceived` |
| R5 | `ui/app/TaskConnectionSync.kt`; `KairosRepository` (`recordTaskConnection…`) | none named |
| R6 | `ui/settings/OnlineConnectionsCard.kt` | none named |
| R7 | `ui/app/TaskConnectionSync.kt`; `core/connections/SyncSchedule.kt` (`due`, `afterFailure`); `ConnectionWatcher` (`runDue`); `ConnectionScheduler` and `SyncJobService` (background job of Android) | none named |
| R8 | `data` (`19.sqm`; no `RecordKind`, nothing in `SyncScope`, `ExportCodec` or the packages) | `ExportCodecTest.kt::theExportIsByteIdenticalWithoutAndWithATaskConnection`, `TaskConnectionRepositoryTest.kt::theMigrationIsAdditive` |
| R9 | `KairosRepository` (`removeTaskConnection`, `replaceAll`) | `TaskConnectionRepositoryTest.kt::aConnectionIsAddedThenRemoved`, `TaskConnectionRepositoryTest.kt::removingAConnectionPurgesItsMemory` |
| R10 | `FeatureCatalog` (card `caldavTasks`); the Features pages of the site | `FeatureCatalogTest.kt::oneCardPerReadmeFeatureAndOneReadmeFeaturePerCard`, `FeatureCatalogTest.kt::readmeTableMatchesCatalog` |
| R11 | `ui/settings/OnlineConnectionsCard.kt`; `ui/app/CalDavClient.kt` | none named |
| R12 | `core/connections/CalDav.kt` (`CalDav.taskLists`); `ui/app/CalDavClient.kt` | `CalDavTaskClientTest.kt::discoversTheTaskLists`; manual against Radicale |
| R13 | `ui/app/CalDavClient.kt` (reading); `core/connections/TaskInbox.kt` (`plan`, `takeExisting`) | `CalDavTaskClientTest.kt::readsTheTasksOfAList`, `TaskInboxTest.kt::withTheBoxUncheckedTheTasksOfThePreviewAreSeenAndNotTaken`; manual against Radicale |
| R14 | `ui/settings/OnlineConnectionsCard.kt`; `ui/app/TaskConnectionSync.kt` | none named |
| R15 | `KairosRepository` (`captureInboxTasks`) | none named |
| R16 | `core/connections/VTodo.kt` (`parse`, `priorityOf`) | `VTodoTest.kt::readsTitleAndDescription`, `VTodoTest.kt::readsDueAsADateOrADateTimeInTheZone`, `VTodoTest.kt::mapsThePrioritiesZeroToNine`, `VTodoTest.kt::aTaskWithoutUidIsIgnored`, `VTodoTest.kt::readsEscapedTextsAndFoldedLines`, `VTodoTest.kt::readsTheExamplesOfRadicaleNextcloudTasksTasksOrgAndGnomeCalendar` |
| R17 | `core/connections/VTodo.kt` (`open`); `core/connections/CalDav.kt` (filter `STATUS`) | `VTodoTest.kt::completedAndCancelledTasksAreSetAside` |
| R18 | `core/connections/TaskInbox.kt` (`plan`); `data` (`task_inbox_seen`) | `TaskInboxTest.kt::aSeenTaskIsNeverTakenAgainEvenDeletedInKairos`, `TaskInboxTest.kt::theMemoryForgetsTheUidsGoneFromTheServer` |
| R19 | `core/connections/TaskInbox.kt` (`inboxUid`); `KairosRepository` (`captureInboxTasks`) | `TaskInboxTest.kt::anIdentityAlreadyInTheDatabaseIsNotCreatedAgain` |
| R20 | `ui/app/CalDavClient.kt`; `ui/settings/OnlineConnectionsCard.kt` | `CalDavTaskClientTest.kt::errorsReadLikeThoseOfCalDavCalendars`; manual against Radicale |

### Decisions and pitfalls

The entries of 2026-12-12 were written with the specification; the French text dated the first one only. Those that
concern the mirror alone are in `caldav-task-mirror.md`.

- **Reopening principle 4 and "tasks: no"** (« tâches : non »; owner, 2026-12-12, #325): the need (seeing one's tasks
  outside Kairos, on one's own server) cannot be served without writing. In return: an explicit addition, a text that
  says what leaves and where to, team tasks excluded, no slot and no schedule published. Writing slots to a calendar
  stays abandoned (decision of 2026-11-21 unchanged).
- **One writer per collection, rather than a two-way synchronisation** (2026-12-12): no identity to match, no conflict,
  no deletion to arbitrate. Rejected: a two-way synchronisation with ETag and last writer wins (it loses changes
  silently), and conflicts submitted to the user (one more "À revoir", for tasks).
- **T1 before T2** (owner, 2026-12-12): the inbox writes nothing to the server and only reopens "tasks: no"; the mirror
  then builds on the discovery and the reading of the task lists.
- **Deterministic identity of the received tasks** (`vtodo:<UID>`; 2026-12-12): two devices create the same task, which
  the linked file brings together; rejected: a random identity (duplicates on each device). Limit: a second device that
  adds the inbox later, with "Also take the tasks already there" checked, takes again a task received then deleted
  elsewhere (a deletion leaves no trace, `synchronisation.md`); the preview counts them, and the box can be unchecked
  (« la case se décoche »).
- **A local memory of the seen `UID`s**, rather than emptying the inbox on the server (2026-12-12): T1 writes nothing;
  emptying is set aside for now.
- **Priorities on reading** (2026-12-12): RFC 5545 (1 the highest, 9 the lowest, 0 undefined); on reading, the ranges
  1-4, 5, 6-9. What the mirror writes is in `caldav-task-mirror.md`.
- **One spec per step** (2026-12-24): the inbox is implemented first. The code map check of the suite skips a whole
  spec whose status line says "not implemented", and fails an implemented spec that cites files or tests that do not
  exist. With one spec for both steps, either the citations of the inbox would never be checked, or the planned files
  of the mirror would fail the check. Two specs, each with its own status, solve it.
- **Each step brings its own tables** (2026-12-24): `19.sqm` creates `task_connection` without `with_descriptions`,
  and `task_inbox_seen`; the mirror adds the column `with_descriptions` and the table `task_mirror_item` in its own
  additive migration `20.sqm` (schema 20 → 21). The specification of 2026-12-12 had one migration with the three
  tables. A table that no code reads would otherwise wait empty on every device, and the spec of the inbox would
  describe storage that its code does not use.

### Open questions

What the specification of 2026-12-12 leaves ambiguous or does not say, for the inbox or for both steps. None is
decided here.

- **Text before activation** (R2): whether it is shown at every addition, or only while no connection exists as for the
  calendars (`connexions-en-ligne.md`), is not said.
- **"One list only"** (R12): one list per inbox, or one inbox per device? `task_connection` allows several rows of each
  role.
- **The same collection** (R3): the only refusal specified is that of the mirror added on the list of the inbox. An
  inbox added on a list that is already a mirror, on this device or on another, is not covered.
- **Versions** (R10): the status plans 4.11.0 and the card says `since` = the version of T1; whether 4.11.0 is the
  version of the inbox alone or of both steps is not said.
- **`markSeen`** is not defined: whether closed tasks, or tasks whose identity already exists, are noted as seen. With
  the `STATUS` filter on the server, a completed task looks gone, so `forget` drops it; reopened after it was deleted
  in Kairos, it would be captured again, against R18.
- **« la case se décoche »** (the limit of the deterministic identity): "the box can be unchecked", as written above,
  or "the box unchecks itself".
- **Default frequency**: the specification states one for the mirror only ("On opening"), and the column `interval`
  has no default; that of an inbox is only implied by "like the online calendars" (R1).
- **"Untitled" and the 200 characters** (R16): where they are applied is not said, `VTodo.parse` being pure and the
  text translated. No bound is given for the description.
- **Identity before the synchronisation is activated** (R19): `captureInboxTasks` creates the tasks with the uid
  `inboxUid` and the plan reads `existingUids`, yet no identity is stored before the synchronisation by linked file is
  activated (`synchronisation.md`).
- **Shared secret `account:<compte>`**: what happens when the last calendar of the account is removed while a task
  connection remains, and how the password is changed from a task connection, is not said. The automatic backup of R14
  is not named.
- **`replaceAll`**: the specification says that it deletes the task connections, not what becomes of the rows of
  `task_inbox_seen`.
- **Tests**: `ExportCodecTest` is announced, and no such class exists today; `NetworkIsolationTest` is a source
  analysis today; the texts in the six languages are attributed to `FeatureCatalogTest`, and `StringsParityTest` checks
  them today. No test is named for R2, R3, R5, R6, R7, R11, R14 and R15, nor for parts of others: `replaceAll` and the
  purge of the orphan secrets (R9), "Untitled" and the 200 characters (R16).
- **Files covered**: the header names `ui/app/Http11.kt`, `KairosStore` (`MARKERS`) and
  `core/connections/SyncSchedule.kt` since 2026-12-24; the specification of 2026-12-12 used them without listing them.

### Impacts on existing specs

To report when this spec is implemented:

- `connexions-en-ligne.md`: § Hors périmètre ("tasks and contacts: no" → "contacts: no", « tâches et contacts : non » →
  « contacts : non »; reference to this spec), § Isolation, the list of files. Its principle 4 and the opening sentence
  of the card change with the mirror (`caldav-task-mirror.md`).
- `synchronisation.md` § Identité: the deterministic uid `vtodo:<UID>` of the received tasks.
- `modele-donnees.md`: the tables `task_connection` and `task_inbox_seen`, schema 20.
- `export-import.md`: the task connections outside the export; `replaceAll` deletes them.
- `methode-gtd.md` and `vue-jour.md`: a received task arrives in "À traiter".
- `liste-fonctionnalites.md` and the Features pages of the site (FR, EN): the card "CalDAV tasks".
- `distribution.md` and the store listings: nothing (no permission, no anti-feature).
