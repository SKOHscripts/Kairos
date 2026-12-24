# CalDAV tasks: the inbox

_Role: link the tasks of Kairos to a CalDAV server (Radicale, Nextcloud, Baikal…) **without two-way synchronisation**,
and so without conflict: each collection has one writer only. This spec holds the rules shared by the two steps, and
step T1, the **inbox**: a task list of the server from which each new task enters Kairos once, in "À traiter". Step T2,
the **mirror**, in which Kairos publishes its Personal tasks, is specified in `caldav-task-mirror.md`. Files covered:
`core/connections/VTodo.kt`, `core/connections/TaskInbox.kt`, `core/connections/CalDav.kt` (`taskLists`, the `VTODO`
query), `core/connections/ConnectionModel.kt` (`TaskConnection`, `Scheduled`), `core/connections/SyncSchedule.kt`,
`core/sync/SyncReconcile.kt` (identities given at birth), `data` (tables `task_connection` and `task_inbox_seen`,
migration `19.sqm`, `KairosRepository.kt`, `KairosStore.kt`, `Mappers.kt`), `ui/app/CalDavClient.kt`,
`ui/app/OnlineGate.kt`, `ui/app/TaskConnectionSync.kt`, `ui/app/ConnectionSync.kt`, `ui/app/OnlineConnections.kt`,
`ui/app/DefaultOnlineConnections.kt`, `ui/settings/OnlineConnectionsCard.kt`, `android/ConnectionScheduler.kt`,
`android/AndroidServices.kt`, `ui/guide/FeatureCatalog.kt` (card `caldav_tasks`). Tests: `VTodoTest.kt`,
`TaskInboxTest.kt`, `CalDavTest.kt`, `SyncScheduleTest.kt`, `SyncReconcileTest.kt`, `TaskConnectionRepositoryTest.kt`,
`TeamIsolationTest.kt`, `CalDavTaskClientTest.kt`, `TaskInboxUiTest.kt`, `FeatureCatalogTest.kt`._

Status: the inbox (T1) implemented on 2026-12-24, for 4.11.0. Ticket: #325.

Origin: [#325](https://github.com/SKOHscripts/Kairos/issues/325), a user's feedback (Radicale, DAVx5 and GNOME
Calendar). Specified on 2026-12-12; owner's decision of the same day: the inbox (T1), **then** the mirror (T2), which
**reopens** principle 4 of `connexions-en-ligne.md` ("nothing leaves through a connection", « rien ne sort par une
connexion ») and the line "tasks and contacts: no" (« tâches et contacts : non ») of its out-of-scope section
(§ Decisions and pitfalls). Rewritten in the common format of the suite, in English, on 2026-12-24, and split by step
on the same day: this spec keeps the shared rules and the inbox, and the mirror (T2) is specified in
`caldav-task-mirror.md`. It replaces the former `taches-caldav.md` (old format, French). The inbox was implemented on
2026-12-24; what the split and the implementation settled is dated 2026-12-24 in § Decisions and pitfalls.

- [x] **T1**: inbox, Android and desktop.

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
  desktop, Kairos offers one more entry, "Task inbox (CalDAV)"; choosing it shows its text before activation
  (§ Interface texts), at every addition, and nothing is requested before "Activate". The web version does not offer
  the entry, as for CalDAV calendars. The entry of the mirror: `caldav-task-mirror.md` R1.
- **R3.** Kairos never uses the same collection as an inbox and as a mirror. The rule is enforced when a mirror is
  added: `caldav-task-mirror.md` R5.
- **R4.** Team tasks never leave and never enter: the inbox and the mirror only touch the Personal space.
- **R5.** When the device is offline, everything works; when a reading or a publication fails, nothing changes and it
  is replayed, by the same rules as the calendars.
- **R6.** Kairos lists the task connections under the connected calendars, each with the name of its list, its kind
  ("Task inbox"), "\<host\> · synced on DD/MM at HH:MM", its error, the switch "Sync", its frequency, "Sync now" and
  "Remove"; "Change the password" joins them while the error is a refused sign-in (R20).
- **R7.** Kairos runs the task connections on the same schedule as the online calendars: the same frequencies and the
  same spacing after a failure, in the background on Android, and while the application is open on the desktop.
- **R8.** The connections and the memory of the inbox stay on the device, outside the export, the backup, the linked
  file and the team packages; the export format does not change, and received tasks are ordinary tasks. The state of
  the mirror follows the same rule: `caldav-task-mirror.md` R14.
- **R9.** "Remove" asks for a confirmation that says what stays ("The tasks already received stay in Kairos. Nothing
  is deleted on the server."), then Kairos deletes the connection with the memory of its inbox and its secrets; the
  password of the account goes with the last connection, calendar or tasks, that uses it. When the data is replaced
  (import "Replace", restoration), Kairos deletes the task connections like those of the calendars, and purges the
  orphan secrets at launch. The state of a mirror goes with its connection: `caldav-task-mirror.md` R15.
- **R10.** The feature has its catalogue card "CalDAV tasks", with `since` = the version of T1, on Android and the
  desktop, its bullet and its line on the Features pages of the site, and its texts in the six languages. The mirror
  joins this card: `caldav-task-mirror.md` R16.

Inbox (T1):

- **R11.** When the user adds an inbox, Kairos asks for the server address, the username and the password, by the same
  rules as CalDAV (`https` only, an app password is advised); a CalDAV account already added on this device, for a
  calendar or for tasks, is chosen in a list ("\<username\> · \<host\>", the first one selected, then "Another
  account"), without typing its password again.
- **R12.** Kairos then lists the **task lists** of the account (the collections that accept tasks); **none is selected
  by default**; an inbox reads one list only, and a list that is already an inbox on this device is shown as such and
  cannot be chosen again, nor a list where this device publishes (`caldav-task-mirror.md` R5). An account without any task list says so (R20).
- **R13.** Kairos then shows a **preview**, "N open tasks in “Name”" ("No open task…", "1 open task…"), with the box
  **"Also take the tasks already there"**, checked, shown when the list has open tasks; when the box is unchecked,
  only the tasks created after the addition will arrive. A preview that fails shows its error and offers no addition.
- **R14.** When the user presses "Add", Kairos makes an automatic backup first, whose failure forbids the addition,
  then does the first reading and says "Task inbox synced.", or the error of that reading.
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
  ligne et erreurs), and is repaired the same way: after a refused sign-in, "Change the password" asks for the new
  one, which then serves every connection of the account, calendars and tasks. One text is the inbox's own: "No task
  list was found on this account." The mirror adds three texts of its own (`caldav-task-mirror.md` § Errors and edge
  cases).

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
| Account offered for an inbox | the first CalDAV account already added on this device, when there is one (R11) |
| Task lists offered for an inbox | none selected; one list per inbox, and a list once per device (R12) |
| "Also take the tasks already there" | checked (R13) |
| Frequency of an inbox | "On opening", which reads again at most every 15 minutes while Kairos is open (R7) |
| Duration of a reading | 60 seconds at most, then the reading counts as failed, offline (R5) |
| Title of a received task | "Untitled" when empty; 200 characters at most (R16) |
| Description of a received task | whole, without the spaces around it (R16) |
| Identity of a received task | 100 characters at most, the limit of identities (`synchronisation.md` § Identité) |

#### Interface texts

English is the fallback language of the application and the reference for the six translations (`i18n.md`); the French
column is the text of the French file. "Online connections", "Add a connection", "Activate", "Connect", "Preview",
"Add", "Sync", "Sync now", "Change the password", "Remove", the three fields of the sign-in, the frequencies, the error
texts and "… · synced on … at …" are texts that Kairos already has (`connexions-en-ligne.md`). The texts of the mirror
are in `caldav-task-mirror.md`.

| Where | Key | English | French |
|---|---|---|---|
| Entry of the menu, title of the dialogs (R2) | `online_inbox` | "Task inbox (CalDAV)" | « Boîte de réception de tâches (CalDAV) » |
| Text before activation (R2) | `online_inbox_activation` | "Kairos will read this task list on your server. Each new open task arrives once in “To process”; changing it on the server afterwards no longer changes the one in Kairos. Kairos writes nothing to the server." | « Kairos lira cette liste de tâches sur votre serveur. Chaque nouvelle tâche ouverte arrive une fois dans « À traiter » ; la modifier ensuite sur le serveur ne change plus celle de Kairos. Kairos n’écrit rien sur le serveur. » |
| Sign-in, after the accounts already added (R11) | `online_inbox_other_account` | "Another account" | « Un autre compte » |
| Title of the choice of the list (R12) | `online_inbox_pick` | "Task list to read" | « Liste de tâches à lire » |
| Help of the choice of the list (R12) | `online_inbox_pick_help` | "Choose the list whose new tasks will arrive in Kairos." | « Choisissez la liste dont les nouvelles tâches arriveront dans Kairos. » |
| A list that is already an inbox (R12) | `online_inbox_used` | "Name (already a task inbox)" | « Nom (déjà une boîte de réception) » |
| Account without a task list (R20) | `online_inbox_none` | "No task list was found on this account." | « Aucune liste de tâches n’a été trouvée sur ce compte. » |
| Preview of an inbox (R13) | `online_inbox_preview_none`, `online_inbox_preview_one`, `online_inbox_preview_many` | "No open task in “Name”.", "1 open task in “Name”.", "N open tasks in “Name”." | « Aucune tâche ouverte dans « Nom ». », « 1 tâche ouverte dans « Nom ». », « N tâches ouvertes dans « Nom ». » |
| Box of the preview (R13) | `online_inbox_take_existing` | "Also take the tasks already there" | « Prendre aussi les tâches déjà présentes » |
| After the addition or "Sync now" (R14) | `online_inbox_sync_done` | "Task inbox synced." | « Boîte de réception synchronisée. » |
| Kind of a task connection (R6) | `online_inbox_kind` | "Task inbox" | « Boîte de réception de tâches » |
| Line of a task connection (R6) | `online_synced`, `online_never_synced` (existing) | "\<host\> · synced on DD/MM at HH:MM", "\<host\> · not synced yet" | « \<hôte\> · synchronisé le JJ/MM à HH:MM », « \<hôte\> · pas encore synchronisé » |
| Confirmation of "Remove" (R9) | `online_inbox_remove_title`, `online_inbox_remove_body` | "Remove the task inbox “Name”?", "The tasks already received stay in Kairos. Nothing is deleted on the server." | « Retirer la boîte de réception « Nom » ? », « Les tâches déjà reçues restent dans Kairos. Rien n’est supprimé sur le serveur. » |
| Section of the Day view (R15) | `inbox_title` (existing) | "To process" | « À traiter » |
| Title of a received task whose title is empty (R16) | `task_untitled` | "Untitled" | « Sans titre » |
| Catalogue card (R10) | `card_caldav_tasks_title`, `card_caldav_tasks_body` | "CalDAV tasks" | « Tâches CalDAV » |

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
- **A list that is already an inbox on this device**: shown as such in the choice, and not selectable (R12).
- **An account without any task list**: "No task list was found on this account." (R20).
- **A preview that fails**: its error is shown, and "Add" is not offered (R13).
- **A reading longer than 60 seconds**: it counts as failed, offline, and is replayed (R5).
- **A refused sign-in**: "Change the password" on the connection; the new password serves the calendars and the task
  connections of the account, which are read again at once (R20).
- **A secret that is gone** (the keystore was emptied, or the data folder was copied without it): the connection says
  that its credentials are missing, without any request (R9, as for the calendars).
- **The connection is removed, or its switch turned off, while a reading is running**: the answer is dropped and
  nothing is written (R1).
- **The same task twice in one reading** (two objects with one identifier): taken once (R18).
- **A task completed before Kairos ever saw it open, then reopened**: it arrives as a new task (R17).
- **A task that repeats**: taken once, as one task without its recurrence; the changed occurrences of the server are
  not tasks of their own (R16).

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

Each test is cited as its file and its test, the form that the generators of the suite read. The transport of the
client tests is a fake CalDAV server; the interface tests run the whole application on the desktop.

- R1: with the connection removed or switched off, no task request leaves
  (`CalDavTaskClientTest.kt::aClosedGateSendsNoTaskRequest`).
- R2, R6, R11 to R15: an inbox is added from the card, from the entry of the menu to the received tasks in "To
  process", then removed (`TaskInboxUiTest.kt::anInboxIsAddedFromTheCardThenRemoved`).
- R4: a received task goes to the Personal space, and nothing of the team changes
  (`TeamIsolationTest.kt::noTeamTaskIsReceived`); no team task is published either, which `caldav-task-mirror.md`
  proves.
- R5: a failed reading changes nothing and is replayed
  (`CalDavTaskClientTest.kt::aFailedReadingChangesNothingAndIsReplayed`).
- R7: a task connection follows the schedule of the calendars
  (`SyncScheduleTest.kt::aTaskConnectionFollowsTheSameSchedule`,
  `CalDavTaskClientTest.kt::theTaskConnectionsFollowTheScheduleOfTheCalendars`), and a failure is recorded on it
  (`TaskConnectionRepositoryTest.kt::aFailureIsRecordedOnTheConnection`).
- R8: a task connection changes neither the export nor the linked file
  (`TaskConnectionRepositoryTest.kt::aTaskConnectionChangesNeitherTheExportNorNotifies`); the migration is additive
  (`TaskConnectionRepositoryTest.kt::theMigrationIsAdditive`); a role written by a later version is ignored
  (`TaskConnectionRepositoryTest.kt::anUnknownRoleIsIgnored`).
- R9: removing a connection purges its memory (`TaskConnectionRepositoryTest.kt::removingAConnectionPurgesItsMemory`);
  replacing the data erases the task connections (`TaskConnectionRepositoryTest.kt::replaceAllErasesTheTaskConnections`);
  missing secrets are reported and orphan ones purged
  (`CalDavTaskClientTest.kt::missingSecretsAreReportedAndOrphansArePurged`).
- R10: the catalogue card "CalDAV tasks", `since` 4.11.0, Android and desktop, with its bullet and its line on the
  Features pages (`FeatureCatalogTest.kt::oneCardPerReadmeFeatureAndOneReadmeFeaturePerCard`,
  `FeatureCatalogTest.kt::readmeTableMatchesCatalog`); its texts in the six languages
  (`StringsParityTest.kt::everyLanguageHasTheSameKeysAsEnglish`).
- R11: an account already added is reused without its password
  (`CalDavTaskClientTest.kt::anAccountAlreadyAddedIsReusedWithoutItsPassword`), and offered first by the card
  (`TaskInboxUiTest.kt::aSavedAccountIsOfferedAndAListIsNotTakenTwice`).
- R12: the task lists of an account are discovered (`CalDavTest.kt::discoversTheTaskLists`,
  `CalDavTaskClientTest.kt::discoversTheTaskLists`); the same list is not added twice
  (`CalDavTaskClientTest.kt::theSameListIsNotAddedTwice`).
- R13: the client reads a list (`CalDavTaskClientTest.kt::readsTheTasksOfAList`); with the box unchecked, the tasks of
  the preview are noted as seen without being taken
  (`TaskInboxTest.kt::withTheBoxUncheckedTheTasksOfThePreviewAreSeenAndNotTaken`,
  `TaskConnectionRepositoryTest.kt::withTheBoxUncheckedOnlyLaterTasksAreTaken`,
  `CalDavTaskClientTest.kt::withTheBoxUncheckedOnlyLaterTasksArrive`).
- R14: the addition backs up, then takes the open tasks
  (`CalDavTaskClientTest.kt::addingAnInboxBacksUpThenTakesTheOpenTasks`); a failed backup forbids it
  (`CalDavTaskClientTest.kt::aFailedBackupForbidsTheAddition`); secrets that cannot be written leave no connection
  (`TaskConnectionRepositoryTest.kt::aFailedSecretCommitWritesNothing`).
- R15: a received task arrives to process, in the Personal space
  (`TaskConnectionRepositoryTest.kt::aReceivedTaskArrivesToProcessInThePersonalSpace`).
- R16: reading a task: title and description (`VTodoTest.kt::readsTitleAndDescription`), an empty or a long title
  (`VTodoTest.kt::anEmptyTitleStaysEmptyAndALongOneIsCut`), `DUE` as a date or as a date and time
  (`VTodoTest.kt::readsDueAsADateOrADateTimeInTheZone`), priorities 0 to 9
  (`VTodoTest.kt::mapsThePrioritiesZeroToNine`), an absent `UID`, ignored (`VTodoTest.kt::aTaskWithoutUidIsIgnored`),
  escaped texts and folded lines (`VTodoTest.kt::readsEscapedTextsAndFoldedLines`), only the tasks of an object
  (`VTodoTest.kt::onlyTheTasksOfAnObjectAreRead`), examples of Radicale, Nextcloud Tasks, tasks.org and GNOME Calendar
  (`VTodoTest.kt::readsTheExamplesOfRadicaleNextcloudTasksTasksOrgAndGnomeCalendar`).
- R17: completed and cancelled tasks are set aside (`VTodoTest.kt::completedAndCancelledTasksAreSetAside`), neither
  taken nor noted (`TaskInboxTest.kt::aTaskThatIsNotOpenIsNeitherTakenNorNoted`); the query asks for every task, with
  no status filter (`CalDavTest.kt::theTaskQueryAsksForEveryTask`).
- R18: a new open task is taken and noted (`TaskInboxTest.kt::aNewOpenTaskIsTakenAndNoted`); a seen task is never taken
  again, even deleted afterwards in Kairos (`TaskInboxTest.kt::aSeenTaskIsNeverTakenAgainEvenDeletedInKairos`,
  `TaskConnectionRepositoryTest.kt::aTaskIsTakenOnceEvenChangedOnTheServerOrDeletedInKairos`); the same task read
  twice is taken once (`TaskInboxTest.kt::theSameTaskReadTwiceIsTakenOnce`); the memory forgets the `UID`s gone from
  the server (`TaskInboxTest.kt::theMemoryForgetsTheUidsGoneFromTheServer`,
  `TaskConnectionRepositoryTest.kt::theMemoryFollowsTheServer`); a later reading takes only what is new
  (`CalDavTaskClientTest.kt::aLaterReadingTakesOnlyWhatIsNew`).
- R19: the identity is deterministic and bounded (`TaskInboxTest.kt::theIdentityIsDeterministicAndBounded`); an
  identity already present in the database is not created again
  (`TaskInboxTest.kt::anIdentityAlreadyInTheDatabaseIsNotCreatedAgain`,
  `TaskConnectionRepositoryTest.kt::aTaskBroughtByTheLinkedFileIsNotTakenAgain`); a task born with a preset identity
  takes it, unless it is taken (`SyncReconcileTest.kt::aTaskBornWithAPresetIdentityTakesItUnlessItIsTaken`); two
  devices that take the same task keep one (`TaskConnectionRepositoryTest.kt::twoDevicesThatTakeTheSameTaskKeepOne`).
- R20: the errors read like those of the CalDAV calendars
  (`CalDavTaskClientTest.kt::errorsReadLikeThoseOfCalDavCalendars`); changing the password restarts the connections of
  the account (`CalDavTaskClientTest.kt::changingThePasswordRestartsTheConnectionsOfTheAccount`).
- R3: enforced when a mirror is added, so proved in `caldav-task-mirror.md`.
- Real trial of 2026-12-24, by a script that is not kept: the desktop transport and the whole service against a local
  Radicale 3.9.4 over TLS, with one task list, one calendar and one collection for both. It showed the discovery (the
  calendar alone is not offered), the preview, the addition after its backup, the fields of R16 (an escaped comma, a
  line break, a `DUE` as a date and as a UTC time, the priorities 1 and 5, an empty title), a task taken once whether
  it is then completed, deleted or reopened on the server or deleted in Kairos (R18), a refused password then its
  change (R20), the account reused (R11) and the removal (R9).
- Manual, before the release: the background job on Android, which cannot be tested on the JVM (R7), and another
  server than Radicale (Nextcloud, Baikal) if one is at hand.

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

- `VTodo.read(text, zone): List<RemoteTask>` reads the `VTODO` components of one object of the server, on the tree of
  `IcsParser` (already generic: unknown components are kept); a text that is not a calendar gives none, and the changed
  occurrence of a repeating task (`RECURRENCE-ID`) is not a task of its own.
- `VTodo.parse(component, zone): RemoteTask?`; `RemoteTask(uid, title, description, due: LocalDate?, priority: Int?,
  open: Boolean)`. Without `UID`: `null`. The title goes through `CalendarImport.title` (unescaped, trimmed, 200
  characters at most) and stays empty when the server gives none: the translated "Untitled" is not known to `core`.
  The description is unescaped and trimmed, whole. `STATUS:COMPLETED` or `CANCELLED`, or a `COMPLETED` date present →
  `open = false`.
- `DUE`: the day written, for a date, a time without a zone or a time of a named zone (the day its author meant); for a
  UTC time, the day it is then in `zone`.
- `VTodo.priorityOf(ical: Int?): Int?` (1-4 → 0, 5 → 1, 6-9 → 2, otherwise null). `VTodo.icalPriority` and
  `VTodo.write` are those of the mirror (`caldav-task-mirror.md`).
- `TaskInbox.plan(remote, seen, existingUids, takeExisting)` → `InboxPlan(capture, markSeen, forget)`, on **every**
  task of the list, completed ones included, of a complete reading:
  - `markSeen` = the open tasks that are not seen yet, each identifier once;
  - `capture` = those of `markSeen` whose identity (`inboxUid`) does not exist yet, or nothing when `takeExisting` is
    false;
  - `forget` = the seen identifiers that are no longer in the list.
  A task that is not open is neither taken nor noted; a task whose identity already exists is noted without being
  created.
- `TaskInbox.inboxUid(remoteUid)` = `vtodo:<UID>`, bounded by `SyncReconcile.bounded` (`vtodo:#<FNV-1a 64 bits in
  hexadecimal>` when the result exceeds 100 characters, the limit of uids, `synchronisation.md` § Identité).
  Deterministic, without the account nor the collection: two devices (or two accounts to the same server) that capture
  the same task give it the same identity.
- `Scheduled` (`core/connections/ConnectionModel.kt`): what `SyncSchedule.due` and `SyncSchedule.afterFailure` read of
  a connection (switch, frequency, last attempt, next attempt, failures). `CalendarConnection` and `TaskConnection`
  both implement it, so one schedule serves both. `TaskConnection` also carries its role (`TaskConnectionRole.INBOX`),
  the name of the list, the host, the key of its account, the last success and the last error.

#### CalDAV requests (`core/connections/CalDav.kt`, `ui/app/CalDavClient.kt`)

- **Discovery**: the same path as O2 (the CalDAV calendars of `connexions-en-ligne.md`), `CalDavClient.discover(account,
  tasks = true)`; `CalDav.taskLists` keeps the collections whose `supported-calendar-component-set` contains `VTODO`
  (absent: accepted, as for `VEVENT`). An account without such a collection answers `NOT_CALENDAR`, which the card
  words "No task list was found on this account.".
- **Reading the inbox**: `REPORT` `calendar-query` at depth 1 with `CalDavQueries.TASKS`: the filter `VTODO`, **without**
  `time-range` (a task often has no date) and **without** a filter on `STATUS` (§ Decisions and pitfalls). Each
  `calendar-data` is read by `VTodo.read`; `CalDavMerge` is not used. `CalDavClient.previewTasks` reads a list before
  its connection exists, `CalDavClient.readTasks` reads the list of a connection; both answer `TaskRead` (`Success`
  with the tasks, `Failed` with the error of the calendars, `GateClosed`).
- **Transport**: unchanged, that of the CalDAV calendars (desktop, `java.net.http`; Android, `PROPFIND` and `REPORT`
  through `Http11.kt`). The transport of the writes is in `caldav-task-mirror.md`.
- **Gate** (`ui/app/OnlineGate.kt`): `OnlineGate.davTask(connectionId, …)` answers `GateClosed` unless the task
  connection exists, its switch is on and the host of the address is its own; the check is made again when the answer
  arrives. Discovery and preview, which come before the connection, go through `davPreview` like those of the
  calendars. Both steps go through `davTask`.

#### Synchronisation (`ui/app/TaskConnectionSync.kt`)

- `TaskConnectionSync.run(connectionId, force)`: nothing when the switch is off; `NO_SECRET` recorded once, without
  any request, when the address of the list or the account is missing from the secrets; then `SyncSchedule.due`, the
  reading within 60 seconds, and `KairosRepository.captureInboxTasks`. A failure goes through
  `SyncSchedule.afterFailure` and `recordTaskSyncFailure`; a timeout counts as `OFFLINE`, any other breakdown as
  `UNAVAILABLE`.
- `TaskConnectionSync.runDue(now)` runs every task connection that is due. `ConnectionSync.runDue` ends with it, so the
  callers of the calendars run the task connections without knowing them: `ConnectionWatcher.kt` while the application
  is open, the launch, and the background job of Android. Both classes share one lock: one transport at a time.
- Android: `ConnectionScheduler.apply` takes the calendars and the task connections together (`Scheduled`), which
  `AndroidServices.kt` combines: one background job, whose period is that of the most frequent connection.

#### Facade (`ui/app/OnlineConnections.kt`, `ui/app/DefaultOnlineConnections.kt`)

- `OnlineConnections` gains `taskConnections`, `savedCalDavAccounts`, `discoverTaskLists`, `previewInbox`, `addInbox`,
  `syncTasksNow`, `setTaskSyncEnabled`, `setTaskInterval`, `changeTaskPassword` and `removeTaskConnection`. A sign-in is
  `CalDavSignIn.Typed` (the three fields) or `CalDavSignIn.Saved` (the key of an account already added).
- `discoverTaskLists` answers `TaskListsResult.Found` with the lists and those already used as an inbox on this device
  (compared through the `remote:task:<id>` secrets), or `Failed`.
- `addInbox(signIn, host, preview, takeExisting)`: refused (`null`) when the preview failed, when the list is already
  an inbox here or when the saved account is gone; then the automatic backup `avant-import-<ms>.json`, whose failure
  stops everything; the account is reused (`Saved`) or stored under a new key (`Typed`); the row is written with its
  memory (`seen` = the open tasks of the preview when `takeExisting` is false) and its secret in one transaction;
  the first reading follows at once.
- `changeTaskPassword` and `changeCalDavPassword` share one path: the password of the account is replaced, the errors
  of its calendars and of its task connections are reset, and all are read again.
- `removeTaskConnection` deletes the row, its memory and `remote:task:<id>`, then `account:<key>` when no calendar and
  no other task connection uses it. At launch, the purge of the orphan secrets keeps the `remote:task:` and `account:`
  keys of the task connections that exist, and deletes the others.

#### Interface (`ui/settings/OnlineConnectionsCard.kt`)

- The entry "Task inbox (CalDAV)" of "Add a connection", absent in the browser, and its dialogs in sequence: the text
  before activation, the sign-in (radio rows of the saved accounts and "Another account", or the three fields), the
  choice of the list (radio rows, none selected, the lists already used disabled), the preview with its box, then the
  message of the result.
- The task connections under the connected calendars (R6), the confirmation of "Remove" (R9) and the dialog of the new
  password (R20).
- A radio row is 48 dp high and selectable as a whole (`accessibilite.md`). Texts in the six languages (`i18n.md`).

### Data model and migrations

- Additive migration `19.sqm` (schema 19 → 20):

  ```sql
  task_connection(id INTEGER PRIMARY KEY AUTOINCREMENT, role TEXT NOT NULL /* INBOX */, name TEXT NOT NULL,
      host TEXT NOT NULL, account TEXT NOT NULL, sync_enabled INTEGER NOT NULL DEFAULT 1,
      interval TEXT NOT NULL DEFAULT 'ON_OPEN', last_attempt_at TEXT, last_sync_at TEXT, last_error TEXT,
      failures INTEGER NOT NULL DEFAULT 0, next_attempt_at TEXT, created_at TEXT NOT NULL)
  task_inbox_seen(connection_id INTEGER NOT NULL, remote_uid TEXT NOT NULL,
      PRIMARY KEY (connection_id, remote_uid))
  ```

  The inbox writes `INBOX` in `role`; `MIRROR`, the columns `with_descriptions` and `refused` and the table
  `task_mirror_item` are those of the mirror, in its own migration `20.sqm` (`caldav-task-mirror.md` § Data model and migrations; § Decisions and
  pitfalls here). Marker `20L` (table `task_connection`) at the head of `KairosStore.MARKERS` (`KairosStore.kt`). No
  `RecordKind`, nothing in `SyncScope`, `ExportCodec` or the packages. A row whose role this version does not know is
  not loaded (`Mappers.kt`).
- Secrets: `account:<key>` (the secret of the account, as `connexions-en-ligne.md` names it) is shared with the CalDAV
  calendars of the same account; `remote:task:<id>` = the absolute address of the list. The address of the list does
  not enter the database (it often holds the username).
- `KairosRepository` (`KairosRepository.kt`), every write through the usual `write` path, as local metadata that
  neither notifies the linked file nor changes the export:
  - `taskConnections`: the rows, as a flow;
  - `addTaskConnection(connection, seen, beforeCommit)`: the row, its first memory and, through `beforeCommit`, its
    secrets, in one transaction: a secret that cannot be written leaves nothing;
  - `inboxSeen(connectionId)`: the memory of an inbox;
  - `captureInboxTasks(connectionId, remote, untitled, now)`: applies one complete and successful reading in one
    transaction. The plan (`TaskInbox.plan`) is computed there, under the write lock, from the memory and from the
    identities of the tasks. Each captured task is created like a captured one (Personal space, no points) with its
    title (`untitled` when empty), description, deadline and priority; its identity `inboxUid` is handed to
    `SyncReconcile.reconcile` (parameter `born`) when the linked file is active. The memory is updated and the row
    notes the success. Returns the number of tasks created; without effect when the connection is gone;
  - `recordTaskSyncFailure`, `updateTaskConnection` (switch, frequency, reset of an error) and
    `removeTaskConnection` (the row and its memory; with the mirror, its mirror state: `caldav-task-mirror.md`).
- `replaceAll` (import "Replace", restoration) deletes `task_connection` and `task_inbox_seen` like the calendar
  connections; the orphan secrets are purged at launch.

### Interfaces

- **CalDAV server** (external): the requests of § CalDAV requests (`PROPFIND`, `REPORT` `calendar-query`), through
  `OnlineGate.davTask` and `davPreview`.
- **iCalendar**: the `VTODO` components of the server, as `VTodo.read` reads them (§ Reading iCalendar).
- **Kind and choices of a connection**: the columns `role`, `sync_enabled` and `interval` of `task_connection` (§ Data
  model and migrations).
- **Secret store**: the keys `remote:task:<id>` and `account:<key>` (§ Data model and migrations).
- **Interface texts**: the keys of § Interface texts, in the six `strings.xml`.
- **Privacy policy** (`site/en/privacy/index.html`, `publication.md`): its entry on the online connections says that a
  task inbox reads the chosen task list, copies each new open task once and writes nothing to the server
  ("Last updated" of 2026-12-24).
- **Features pages and catalogue**: the bullet and the line "CalDAV tasks" of `site/pages/en/features.md` and
  `site/pages/fr/features.md`, the card `caldav_tasks` (`liste-fonctionnalites.md`).

### Traceability

| Req. | Code | Tests |
|------|------|-------|
| R1 | `OnlineGate.kt::davTask`; `TaskConnectionSync.kt::run` | `CalDavTaskClientTest.kt::aClosedGateSendsNoTaskRequest` |
| R2 | `OnlineConnectionsCard.kt::OnlineConnectionsCard` (entry, text before activation) | `TaskInboxUiTest.kt::anInboxIsAddedFromTheCardThenRemoved` |
| R3 | enforced with the mirror (`caldav-task-mirror.md` R5) | in `caldav-task-mirror.md` |
| R4 | `KairosRepository.kt::captureInboxTasks`; no `team_*` table | `TeamIsolationTest.kt::noTeamTaskIsReceived` |
| R5 | `TaskConnectionSync.kt::run`; `KairosRepository.kt::recordTaskSyncFailure` | `CalDavTaskClientTest.kt::aFailedReadingChangesNothingAndIsReplayed` |
| R6 | `OnlineConnectionsCard.kt::TaskConnectionRow` | `TaskInboxUiTest.kt::anInboxIsAddedFromTheCardThenRemoved` |
| R7 | `TaskConnectionSync.kt::runDue`; `ConnectionSync.kt::runDue`; `SyncSchedule.kt::due`, `SyncSchedule.kt::afterFailure`; `ConnectionModel.kt::Scheduled`; `ConnectionScheduler.kt::apply`; `AndroidServices.kt` | `SyncScheduleTest.kt::aTaskConnectionFollowsTheSameSchedule`, `CalDavTaskClientTest.kt::theTaskConnectionsFollowTheScheduleOfTheCalendars`, `TaskConnectionRepositoryTest.kt::aFailureIsRecordedOnTheConnection`; Android: manual |
| R8 | `data` (`19.sqm`; no `RecordKind`, nothing in `SyncScope`, `ExportCodec` or the packages); `KairosStore.kt::MARKERS`; `Mappers.kt` | `TaskConnectionRepositoryTest.kt::aTaskConnectionChangesNeitherTheExportNorNotifies`, `TaskConnectionRepositoryTest.kt::theMigrationIsAdditive`, `TaskConnectionRepositoryTest.kt::anUnknownRoleIsIgnored` |
| R9 | `KairosRepository.kt::removeTaskConnection`, `KairosRepository.kt::replaceAll`; `DefaultOnlineConnections.kt::removeTaskConnection`, `DefaultOnlineConnections.kt::purgeOrphans` | `TaskConnectionRepositoryTest.kt::removingAConnectionPurgesItsMemory`, `TaskConnectionRepositoryTest.kt::replaceAllErasesTheTaskConnections`, `CalDavTaskClientTest.kt::missingSecretsAreReportedAndOrphansArePurged`, `TaskInboxUiTest.kt::anInboxIsAddedFromTheCardThenRemoved` |
| R10 | `FeatureCatalog.kt::FeatureCatalog` (card `caldav_tasks`); the Features pages of the site | `FeatureCatalogTest.kt::oneCardPerReadmeFeatureAndOneReadmeFeaturePerCard`, `FeatureCatalogTest.kt::readmeTableMatchesCatalog`, `StringsParityTest.kt::everyLanguageHasTheSameKeysAsEnglish` |
| R11 | `OnlineConnections.kt::CalDavSignIn`; `DefaultOnlineConnections.kt::savedCalDavAccounts`, `DefaultOnlineConnections.kt::addInbox`; `OnlineConnectionsCard.kt::RadioRow` | `CalDavTaskClientTest.kt::anAccountAlreadyAddedIsReusedWithoutItsPassword`, `TaskInboxUiTest.kt::aSavedAccountIsOfferedAndAListIsNotTakenTwice` |
| R12 | `CalDav.kt::taskLists`; `CalDavClient.kt::discover`; `DefaultOnlineConnections.kt::discoverTaskLists` | `CalDavTest.kt::discoversTheTaskLists`, `CalDavTaskClientTest.kt::discoversTheTaskLists`, `CalDavTaskClientTest.kt::theSameListIsNotAddedTwice`, `TaskInboxUiTest.kt::aSavedAccountIsOfferedAndAListIsNotTakenTwice`; trial against Radicale |
| R13 | `CalDavClient.kt::previewTasks`; `DefaultOnlineConnections.kt::previewInbox`; `TaskInbox.kt::plan` (`takeExisting`); `KairosRepository.kt::addTaskConnection` (`seen`) | `CalDavTaskClientTest.kt::readsTheTasksOfAList`, `TaskInboxTest.kt::withTheBoxUncheckedTheTasksOfThePreviewAreSeenAndNotTaken`, `TaskConnectionRepositoryTest.kt::withTheBoxUncheckedOnlyLaterTasksAreTaken`, `CalDavTaskClientTest.kt::withTheBoxUncheckedOnlyLaterTasksArrive`; trial against Radicale |
| R14 | `DefaultOnlineConnections.kt::addInbox`; `KairosRepository.kt::addTaskConnection` (`beforeCommit`) | `CalDavTaskClientTest.kt::addingAnInboxBacksUpThenTakesTheOpenTasks`, `CalDavTaskClientTest.kt::aFailedBackupForbidsTheAddition`, `TaskConnectionRepositoryTest.kt::aFailedSecretCommitWritesNothing` |
| R15 | `KairosRepository.kt::captureInboxTasks` | `TaskConnectionRepositoryTest.kt::aReceivedTaskArrivesToProcessInThePersonalSpace`, `TaskInboxUiTest.kt::anInboxIsAddedFromTheCardThenRemoved` |
| R16 | `VTodo.kt::read`, `VTodo.kt::parse`, `VTodo.kt::priorityOf`; `KairosRepository.kt::captureInboxTasks` (`untitled`) | `VTodoTest.kt::readsTitleAndDescription`, `VTodoTest.kt::anEmptyTitleStaysEmptyAndALongOneIsCut`, `VTodoTest.kt::readsDueAsADateOrADateTimeInTheZone`, `VTodoTest.kt::mapsThePrioritiesZeroToNine`, `VTodoTest.kt::aTaskWithoutUidIsIgnored`, `VTodoTest.kt::readsEscapedTextsAndFoldedLines`, `VTodoTest.kt::onlyTheTasksOfAnObjectAreRead`, `VTodoTest.kt::readsTheExamplesOfRadicaleNextcloudTasksTasksOrgAndGnomeCalendar` |
| R17 | `VTodo.kt::parse` (`open`); `TaskInbox.kt::plan`; `CalDav.kt::TASKS` | `VTodoTest.kt::completedAndCancelledTasksAreSetAside`, `TaskInboxTest.kt::aTaskThatIsNotOpenIsNeitherTakenNorNoted`, `CalDavTest.kt::theTaskQueryAsksForEveryTask` |
| R18 | `TaskInbox.kt::plan`; `KairosRepository.kt::captureInboxTasks`; `data` (`task_inbox_seen`) | `TaskInboxTest.kt::aNewOpenTaskIsTakenAndNoted`, `TaskInboxTest.kt::aSeenTaskIsNeverTakenAgainEvenDeletedInKairos`, `TaskInboxTest.kt::theSameTaskReadTwiceIsTakenOnce`, `TaskInboxTest.kt::theMemoryForgetsTheUidsGoneFromTheServer`, `TaskConnectionRepositoryTest.kt::aTaskIsTakenOnceEvenChangedOnTheServerOrDeletedInKairos`, `TaskConnectionRepositoryTest.kt::theMemoryFollowsTheServer`, `CalDavTaskClientTest.kt::aLaterReadingTakesOnlyWhatIsNew` |
| R19 | `TaskInbox.kt::inboxUid`; `SyncReconcile.kt::reconcile` (`born`); `KairosRepository.kt::captureInboxTasks` | `TaskInboxTest.kt::theIdentityIsDeterministicAndBounded`, `TaskInboxTest.kt::anIdentityAlreadyInTheDatabaseIsNotCreatedAgain`, `SyncReconcileTest.kt::aTaskBornWithAPresetIdentityTakesItUnlessItIsTaken`, `TaskConnectionRepositoryTest.kt::twoDevicesThatTakeTheSameTaskKeepOne`, `TaskConnectionRepositoryTest.kt::aTaskBroughtByTheLinkedFileIsNotTakenAgain` |
| R20 | `CalDavClient.kt::readTasks`; `DefaultOnlineConnections.kt::changeTaskPassword`; `OnlineConnectionsCard.kt::TaskConnectionRow` | `CalDavTaskClientTest.kt::errorsReadLikeThoseOfCalDavCalendars`, `CalDavTaskClientTest.kt::changingThePasswordRestartsTheConnectionsOfTheAccount`; trial against Radicale |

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
- **No `STATUS` filter on the server** (2026-12-24): the specification of 2026-12-12 asked for one "when the server
  allows it". Rejected: depending on the server, such a filter drops the open tasks written without `STATUS`, and a
  completed task would look gone, so the memory would forget it and take it again once reopened, against R18. Every
  task of the list is read, and `VTodo` sets the closed ones aside.
- **What the memory holds** (2026-12-24): the open tasks that were read, taken or not (identity already there, box
  unchecked). A task that is not open is never noted: completed before Kairos saw it open, then reopened, it arrives.
  The memory forgets an identifier only when it is absent from a complete and successful reading.
- **The unchecked box is applied at the addition** (2026-12-24): the open tasks of the preview are written as seen
  with the row, in the same transaction; every later reading takes what is new. Rejected: a flag on the connection
  read at the first pass, which a failed first reading would leave pending.
- **The plan is computed in the repository** (2026-12-24): `captureInboxTasks` receives the tasks read and computes
  `TaskInbox.plan` under the write lock. The specification of 2026-12-12 passed it a plan; a merge of the linked file
  or another reading could then slip between the plan and its writing, and create a task twice.
- **`DUE`** (2026-12-24): the day written, except for a UTC time, read in the zone of the device; the same rule as the
  whole-day events of `CalendarImport`. A time with a named zone keeps the day its author wrote.
- **"Untitled" is given by the caller** (2026-12-24): `core` returns an empty title, and the application passes the
  translated text when it captures. The 200 characters are those of `CalendarImport.title`. No bound on the
  description, as for a task typed in Kairos.
- **Frequency of an inbox** (2026-12-24): "On opening" by default, in the model and in the column, as for a calendar
  added from a link.
- **Identity without the linked file** (2026-12-24): while the synchronisation by linked file is not activated, no
  identity is stored and the memory alone prevents a second capture. Once it is activated, the tasks received before
  get an ordinary `legacy:` identity (`synchronisation.md` § Identité): two devices that captured the same task
  **before** activating keep both until one is deleted. Accepted: the deterministic identity is for devices that are
  already linked.
- **The text before activation is shown at every addition** (2026-12-24): it says what an inbox does, which differs
  from a calendar. The calendars show theirs only while no connection exists; an inbox added after ten calendars would
  otherwise be added without its text.
- **"One list only"** (2026-12-24): one list per inbox, several inboxes allowed, and the same list once per device.
  The comparison goes through the `remote:task:<id>` secrets, the address being nowhere else.
- **An inbox on a list that another device mirrors** is not detected (2026-12-24): a device knows its own connections
  only. Left to the mirror (`caldav-task-mirror.md` R5), which refuses on the device that adds it.
- **One account, calendars and tasks** (2026-12-24): an inbox reuses the `account:<key>` secret of the calendars of the
  same account, which stays while any connection, calendar or tasks, uses it; changing the password from either kind
  serves both. Rejected: one secret per kind, which would ask for the password twice and let the two drift apart.
- **The calendars' callers run the task connections** (2026-12-24): `ConnectionSync.runDue` ends with
  `TaskConnectionSync.runDue`, and both share one lock. The watcher, the launch and the background job of Android
  stay as they were. Rejected: a second watcher and a second Android job, two timers for the same network.
- **A text for "no task list"** (2026-12-24): `NOT_CALENDAR` reads "This address is not a calendar." for a calendar,
  which is wrong for an account that has calendars and no task list.
- **`replaceAll` deletes the memory with the connections** (2026-12-24): a memory without its connection would be read
  by nobody.
- **Pitfall: going back to an older version** (2026-12-24): a version without this spec purges the `remote:task:`
  secrets at launch, as orphans; the inboxes then say that their credentials are missing and must be added again. The
  database is never read again by an older version (`distribution.md` § Cycle des versions).
- **Pitfall: one Android job for both kinds** (2026-12-24): its period is that of the most frequent connection, a
  calendar or an inbox; `ConnectionScheduler` must receive both lists, or an inbox alone would never run in the
  background.
- **Version** (2026-12-24): 4.11.0 carries the inbox; the card says `since` 4.11.0, and the mirror joined it in the
  same version.
- **Tests** (2026-12-24): the classes that the specification of 2026-12-12 announced were adjusted to the code. No
  `ExportCodecTest`: the export is proved with the repository
  (`TaskConnectionRepositoryTest.kt::aTaskConnectionChangesNeitherTheExportNorNotifies`). `NetworkIsolationTest.kt` is
  a source analysis and stays unchanged: the new requests go through `OnlineGate.kt`, which it already allows; the
  closed gate is proved by `CalDavTaskClientTest.kt::aClosedGateSendsNoTaskRequest`.

### Open questions

None is left open. What the specification of 2026-12-12 did not say was settled with the implementation, by default
choices dated 2026-12-24 in § Decisions and pitfalls, which the owner reviews with the pull request of the inbox.

### Impacts on existing specs

Reported on 2026-12-24, in place and in the language of each spec (decision 0004 of SKOHscripts/wip, point 6):

- `connexions-en-ligne.md`: § Hors périmètre ("tasks and contacts: no" → "contacts: no", « tâches et contacts : non » →
  « contacts : non »; reference to this spec), the list of files and the note on the privacy policy. Its principle 4
  and the opening sentence of the card changed with the mirror (`caldav-task-mirror.md`).
- `synchronisation.md` § Identité: the deterministic uid `vtodo:<UID>` of the received tasks.
- `modele-donnees.md`: the tables `task_connection` and `task_inbox_seen`, schema 20.
- `export-import.md`: the task connections outside the export; `replaceAll` deletes them.
- `vue-jour.md`: a received task arrives in "À traiter". `methode-gtd.md`: nothing, the dialog of the method names the
  screens of Kairos and its texts do not change.
- The Features pages of the site (FR, EN) and the catalogue: the card "CalDAV tasks", by the rule of
  `liste-fonctionnalites.md`, which lists no card itself.
- `publication.md`: the entry of the privacy policy.
- `distribution.md` and the store listings: nothing (no permission, no anti-feature).
