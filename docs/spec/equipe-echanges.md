# Team space: exchanges by file (packages and reports)

_Role: let the work go round between a manager and the members who also have Kairos, with no server and no network: the
manager sends a member a **package** of their tasks; the member works on them in their own Kairos and sends back a
progress **report**, which the manager integrates. Files covered: `kmp/data/.../TeamExchangeCodec.kt` (formats),
`kmp/core/.../core/team/exchange/` (`ExchangeModels.kt`, `PackBuilder.kt`, `PackMerge.kt`, `ReportBuilder.kt`,
`ReportMerge.kt`, `TeamOrigin.kt`, `ExchangeStatus.kt`, all pure), `kmp/core/.../core/model/ExchangeNote.kt`, the
exchange part of `kmp/data/.../KairosRepository.kt`, `kmp/ui/.../team/ExchangeDialogs.kt`,
`kmp/ui/.../team/ExchangeFiles.kt`, `kmp/ui/.../team/ExchangeHub.kt`, the Data card (`SettingsScreen.kt`), the member
sheet (`MemberSheetContent.kt`), the task sheet (`EditTaskDialog.kt`), the mark of a task row (`TaskRow.kt`), and
`kmp/desktopApp/.../ExchangeSeed.kt` (data of the captures). Tests: `PackBuilderTest`, `PackMergeTest`,
`ReportBuilderTest`, `ReportMergeTest`, `ReportedTimeTest`, `ExchangeStatusTest`, `TeamExchangeCodecTest`,
`TeamExchangeTest`, `ExchangeNotesTest`, `ProposalsTest`, `ExchangeMigrationTest`, `FileSlugTest`, `SettingsFormTest`,
`TeamExchangeUiTest`, `M6GuideUiTest`._

Status: implemented at milestone E6 (2026-10-01), with the notes (#120) and the proposals (#121) in 3.9.0; the depth of
a file (R30, #396), the date of a package (R31, R32, #397) and the length of a title (R33) on 2026-12-27. This spec
replaces the former `equipe-echanges.md` (old format, French), rewritten on 2026-12-27.

## 1. Business need

### Problem and goal

The manager alone keeps the team in their Kairos (decision 1 of `equipe.md`). Without an exchange, they copy everyone's
progress by hand. With a plain file, carried however they like (email, messaging, USB drive, shared folder), a member
who uses Kairos receives their tasks and sends back the progress, and neither of them loses control of their own data:
the files look like those of `export-import.md`, but they are merged where they belong and never replace everything.

Two things were still lost on the way until 3.9.0. A member who reported 70% could not say "blocked, waiting for the API
key", and the manager could not answer (#120). The tasks that a member finds while working (a bug, a forgotten step) had
to be copied by the manager, who lost detail and time (#121).

### Users and roles

- **Manager**: has the Team space on; sends packages, integrates reports, decides on proposals.
- **Member**: uses Kairos for themselves and needs no Team space; receives packages, sends reports. A member without
  Kairos sends nothing: the manager enters their progress in Tracking (`equipe-backlog-suivi.md`).

### Requirements

Manager, sending:

- **R1.** When the manager chooses "Send their tasks…" in the sheet of a member or in the Exchanges tab, Kairos saves
  `kairos-paquet-<member>-YYYYMMDD-HHMM.json`: the open team tasks of this member and their open subtasks, with what it
  takes to work on them, and the names of the team and of the manager.
- **R2.** When a task of the package is blocked by an open team task that is not in it, the package names that task and
  who holds it, for information only.
- **R3.** When the file is saved, Kairos logs the sending on each of its tasks; when the save dialog is cancelled, it
  logs nothing.
- **R4.** When the member has no open task, Kairos says so and saves nothing; if a package was sent to them before, it
  saves an empty one, which removes the tasks sent earlier.

Member, reception:

- **R5.** When the file picked by "Import" (Settings → Data) is a package, Kairos asks "Receive 7 tasks from Corentin
  (Équipe Plateforme)?" and lists what is new, updated and removed; it writes nothing before "Receive".
- **R6.** When a package is received, its tasks become ordinary personal tasks of the member, marked "from Corentin";
  nothing else changes in their Kairos, and the Team space stays off.
- **R7.** When a later package of the same team is received, the fields of the manager are replaced and those of the
  member are kept (§ Business rules and data).
- **R8.** When the same package is received again, nothing changes and no task is duplicated; the preview says so and
  only offers "Close".
- **R9.** When a task received before is missing from a new package, Kairos never deletes it: it marks it "removed by
  Corentin", and the member deletes it or keeps it as a personal task.
- **R10.** When the package comes from the team managed in this very database, Kairos refuses it.
- **R31.** When a package is older than the last one received from the same team, Kairos refuses it and gives the date
  of both. The date of the last one is kept with the data: in the database, the exports, the backups and the linked
  file.
- **R32.** When a package is dated more than a day in the future, Kairos refuses it and says to check the clock of the
  device that wrote it.
- **R11.** When the member opens the sheet of a received task, it says which fields each new package replaces, and
  offers its progress, from 0 to 100 by steps of 10.

Member, report:

- **R12.** While the data holds tasks received from a manager, the Data card offers "Send back progress…", one button
  per manager; it saves `kairos-rapport-<member>-YYYYMMDD-HHMM.json`: the status, end date, progress, start date and
  total time spent of each of those tasks.
- **R13.** When the member created subtasks under a received task, the report carries them; the manager gets each of
  them once, however many reports follow, and the next package attaches them to the tasks that the member already has.
- **R14.** Nothing else of the member's data leaves in a report, except what they chose to send: their notes (R21) and
  their proposals (R24).

Manager, integration:

- **R15.** When the file picked by "Import" is a report, Kairos asks "Integrate the report from Léa?" and shows its
  date, what changes on each task (from → to), the new subtasks, the ignored lines and why; it writes nothing before
  "Integrate".
- **R16.** When a report is integrated, only the fields of the member change (status, progress, start date, time spent),
  and each change is logged as coming from this member's report.
- **R17.** When a report carries a time spent, this total replaces the one of the previous report: no time counts twice.
- **R18.** When a task was reassigned since the package, its progress is integrated and flagged "Progress received from
  the former assignee"; a task deleted since is ignored and listed; the report of an archived member is integrated with
  a warning.
- **R19.** When a report is addressed to another team, comes from a member whose record was deleted, is not later than
  the last one integrated for this member, or is dated more than a day in the future, Kairos refuses the whole of it and
  says why.

Both sides:

- **R20.** When a file is received or integrated, Kairos makes a backup first; when the backup fails, it says so and
  writes nothing.
- **R21.** When the manager writes a note on a team task, the next package takes it to the member; when the member
  writes one on a received task, the next report takes it to the manager.
- **R22.** When a note arrives, the preview lists it, and the task sheet shows it with its author and its date ("Note
  from Léa, 3 Oct"); an exchange without a note clears the one received before. The history of the manager's task keeps
  the notes sent and received.
- **R23.** When a task has no note and nothing is proposed, the export, the package and the report hold no field for
  them: they stay the files that Kairos wrote before 3.9.0.

Proposals:

- **R24.** When a member who received tasks from a manager turns on "Propose to Corentin (Équipe Plateforme)" in the
  sheet of a personal task, each report to this manager carries the task as a proposal: its title, description,
  estimated duration and type, never its private fields.
- **R25.** When a report carries proposals, the preview lists them apart, each with an editable title and a choice:
  "Later" (by default), "Add" or "Decline". Kairos creates nothing without a choice; an added proposal becomes a team
  task in the backlog, assigned to nobody.
- **R26.** When a proposal already added or declined comes back in a report, Kairos does not offer it again; when the
  manager then sends the added task to this member, it is attached to the task they had proposed.

Exchanges tab (manager):

- **R27.** When the team has at least one member, the Team screen has two tabs, "Members" and "Exchanges". The second
  shows the four steps of sharing, then for each active member but "me" the last package sent, the last report received,
  "Send their tasks…", and "Waiting for their report" when the last package is later than the last report.
- **R28.** When the manager chooses "Receive a report…" in this tab, Kairos opens the same preview as "Import"; it
  applies neither a full backup nor a calendar from there, and says where to import them.

Files:

- **R29.** When a file is not a Kairos file, comes from a newer version or holds an invalid value, Kairos refuses it
  with the message of that reason and changes nothing; an export, a package and a report are never taken for one
  another.
- **R33.** When a title of a package or a report is longer than 10,000 characters, Kairos cuts it there and reads the
  rest: it never refuses the file for it (`export-import.md` R7).
- **R30.** When a file nests objects and lists more than 32 levels deep, in a field that Kairos ignores included, Kairos
  refuses it as unreadable; no file, however deep, stops the application.

### Business rules and data

#### Who owns each field

Each field has **one owner**, so there is never a conflict to settle.

| Owner | Fields of a task |
|---|---|
| Manager | title, description, priority, points, category, deadline, estimated duration, dependencies between the tasks of the package, note for the member |
| Member | status, progress, start date, time spent and sessions, fixed time, scheduled date, project, note for the manager |

#### What a package holds

- The team tasks **to do** that are assigned to the member, and their subtasks to do at every level, whoever holds them
  (a subtask follows its mother). A subtask done on the manager's side leaves the package, so it is marked removed on
  the member's.
- For each task: title, description, priority, points, category, deadline, estimated duration, progress, mother, note.
- The dependencies between two tasks of the package; for a blocker still to do that is not in it, its title and the name
  of who holds it, no name when it is in the backlog.
- The team (identity, name, name of the manager: Settings → Team) and the member it is for. The member sees from it
  where the tasks come from.

#### Receiving a package

- A task is matched by its identity **and** its team of origin.
- Priority, points and duration outside the rules of Kairos are dropped; a task whose title is empty keeps the one it
  had.
- The progress of the package only serves a **new** task; afterwards it belongs to the member.
- Receiving does not touch the modification date of a task: the end date of the member's statistics depends on it.
- Received again, a task marked removed becomes a received task like the others.
- The date of a package is the one at which the manager made it. A package is **older** when its date is before that of
  the last one received, strictly: the same package again is not (R8). The first one opened since this rule exists has
  no date to compare with, so it is accepted. A package that changes nothing is only closed, and closing it keeps its
  date all the same: the older one opened next would win otherwise.
- A subtask that the member created and already reported is **adopted**: it takes the origin; a field that the package
  leaves empty keeps the member's value.
- The dependencies of the package replace the previous ones **between received tasks** of this manager; those that the
  member made with their own tasks are kept. One that would close a loop with them is set aside, and the preview says
  so.
- The blockers held outside the package only show in the preview: the member could neither see them move nor unblock
  them.
- Tasks already received that were meant for another member give a warning: the package may be for someone else.
- "Keep as a personal task", offered on a removed task only, drops the origin and the identity of the task; a later
  package that holds it again would create another one.

#### What a report holds

- The tasks received from this team that are neither removed nor archived.
- For each: done or to do; the end date of a done task, the local day of its last modification (rule of the statistics);
  its progress, 100 when it is done; its start date, failing that the day of its first session, failing that the day of
  the report when a progress is declared; the total time spent, sessions (the open one up to now) plus time entered by
  hand; its note.
- The new subtasks of the member under those tasks, at every level: title, done or not. Each gets a stable identity at
  the first report.
- The tasks proposed to this manager, to do, neither received nor subtasks.

#### Integrating a report

- Status: the member's; a task that the manager archived keeps its own. The end of a done task is dated from the report,
  at local noon and never later than now, so that throughput and lead times do not depend on the day of integration. It
  closes the timer of the task and creates the next occurrence of a recurring one, as when the manager finishes it.
- Progress: the report's, kept between 0 and 100, not rounded; a reopened task without progress goes back to 0. **100%
  does not finish a task**: only its status does.
- Start date: the **earlier** of the two; the member's is often only the day of the report.
- Time spent: the total of the report, which adds to the sessions and the time entered by the manager
  (`temps-reel-chrono.md`). It has no date, so it does not enter the weekly capacity factors of the forecasts.
- A negative time, or more than 600,000 minutes (10,000 h) on one task, makes the report unreadable.
- A new subtask becomes a team task of the assignee of its mother; one already known only follows its status; one
  without a title or whose mother is unknown is ignored and listed.
- The log says who reports, not who holds the task: this is what shows "former assignee".

#### Notes

- One short note on each side, not a thread: 500 characters at most, plain text; a longer one received is cut.
- Its date is the one of the file. A note whose text did not change keeps its first date.
- The field says that the note travels in plain text, in a file that is not encrypted.

#### Exchanges tab

- **Last package**: the latest `sent` event logged for this member; an empty package logs none.
- **Last report**: the date kept on the member's record at each integration.
- **Waiting for their report**: a package was sent, and no report is as late as it.

### Errors and edge cases

| Case | What the person sees |
|---|---|
| Not JSON, or not a Kairos file | "This file is not a Kairos export." |
| File of a newer version | "This export comes from a newer version of Kairos: update the app." |
| Invalid value (date, identity, time spent out of bounds), or more than 32 levels of objects and lists | "This Kairos export is unreadable (invalid value)." |
| Package of the team managed here | "Packet not received", the reason, "Close" |
| Package older than the last one received (R31) | "Packet not received", "This packet, made on Sep 27 09:00, is older than the one of Sep 29 09:00 already received.", "Close" |
| Package dated more than a day in the future (R32) | "Packet not received", "This packet is dated in the future: check the clock of the device that wrote it, then ask for a new one.", "Close" |
| Package that changes nothing visible | "Nothing to change: this packet was already received or contains no task.", "Close", which keeps its date (R31) |
| Report refused (R19) | "Report not integrated", the reason (with the date of the last report when it is not later), "Close" |
| Backup impossible | "The file could not be read or written."; nothing changes |
| Package that cannot be prepared (member archived since) | "The packet could not be prepared." |
| Report asked while no received task is left | "No received task to report on." |
| File impossible to write or read | "The file could not be read or written." |

### Non-functional requirements

- **Privacy**: a report holds only what § What a report holds says. The files are **not encrypted**: the member sheet,
  the Exchanges tab and the note fields say so.
- **No network**: carrying the file is up to the person.
- **Solo mode**: a database that never received or sent anything shows no mark and no button, and its export does not
  change.
- **Accessibility**: a state shows by its shape and its text, never by a colour alone; screen readers get the whole
  sentence ("task received from Corentin"); nothing overflows at 360 dp.
- **Languages**: the six of the application. In French, the member's side says « tu », like the rest of the personal
  space, and the manager's side « vous », like the Team space.

### Success criteria

- R1: `PackBuilderTest::theMembersOpenTeamTasksAndTheirSubtasksAreSent`,
  `PackBuilderTest::dependenciesStayBetweenTheTasksOfThePack`,
  `TeamExchangeTest::exportPackBuildsTheMembersPackAndJournalsEachTask`,
  `TeamExchangeUiTest::sendingTheTasksOfAMemberSavesThePacketAndLogsIt`,
  `FileSlugTest::keepsLettersAndDigitsInLowerCase`
- R2: `PackBuilderTest::aBlockerHeldByAnotherMemberIsAnExternalBlocker`,
  `PackMergeTest::externalBlockersAreReadOnlyInformationOfThePlan`
- R3: `TeamExchangeTest::preparingAPackWritesNothingAndRecordingJournalsTheSentTasks`,
  `TeamExchangeUiTest::cancelingTheSaveDialogLogsNoSentEvent`
- R4: `TeamExchangeTest::anEmptyPackIsPreparedAndMarksEveryReceivedTaskAsRemoved`,
  `TeamExchangeUiTest::aMemberWithoutOpenTasksHasNothingToSend`,
  `TeamExchangeUiTest::aMemberWhoLostAllTasksStillGetsAnEmptyPacketOnceSentBefore`
- R5: `TeamExchangeUiTest::importingAPackShowsAPreviewThenReceivesItAfterABackup`,
  `TeamExchangeUiTest::cancelingThePackPreviewChangesNothing`
- R6: `PackMergeTest::receivingCreatesPersonalTasksMarkedWithTheirOrigin`,
  `TeamExchangeTest::previewWritesNothingAndReceiveCreatesPersonalTasks`,
  `TeamExchangeUiTest::receivedTasksCarryTheManagerMarkAndRemovedOnesSayWho`
- R7: `PackMergeTest::anUpdateOverwritesTheManagersFieldsAndKeepsTheMembers`,
  `PackMergeTest::theDependenciesOfThePackReplaceThoseBetweenReceivedTasksAndKeepTheMembers`,
  `TeamExchangeTest::anUpdateOverwritesTheManagersFieldsAndKeepsTheMembersAndRemovedTasksAreFlagged`
- R8: `PackMergeTest::receivingTheSamePackTwiceChangesNothing`,
  `TeamExchangeTest::receivingTwiceTheSamePackCreatesNoDuplicate`,
  `TeamExchangeUiTest::receivingThePackAgainIsAnnouncedAsAlreadyReceived`
- R9: `PackMergeTest::removedTasksAreFlaggedNotDeleted`,
  `TeamExchangeTest::detachingARemovedTaskMakesItPersonalAndKeepsItsDate`,
  `TeamExchangeUiTest::keepingARemovedTaskAsPersonalDropsTheMark`
- R10: `PackMergeTest::ownTeamPackIsRefused`, `TeamExchangeTest::aPackOfThisVeryBaseIsRefusedAndWritesNothing`,
  `TeamExchangeUiTest::aPackFromTheTeamManagedOnThisDeviceIsRefused`
- R31: `PackMergeTest::aPackOlderThanTheLastOneIsRefused`, `PackMergeTest::onlyAKnownDateOfTheSameTeamRefusesAPack`,
  `TeamExchangeTest::aPackOlderThanTheLastOneChangesNothing`, `TeamExchangeTest::theDateOfTheLastPackIsKeptWithTheData`,
  `TeamExchangeTest::aPackThatChangesNothingStillGivesItsDate`,
  `SettingsFormTest::theFormKeepsTheDatesOfTheReceivedPacks`,
  `TeamExchangeUiTest::aPackOlderThanTheLastOneIsRefusedWithBothDates`,
  `TeamExchangeUiTest::closingAPackThatChangesNothingKeepsItsDate`,
  `TeamExchangeUiTest::receivingAPackKeepsTheUnsavedSettings`
- R32: `PackMergeTest::aPackFromTheFutureIsRefusedSoItNeverBlocksTheRealOnes`,
  `TeamExchangeTest::aPackFromTheFutureDoesNotBlockTheNextOne`,
  `TeamExchangeUiTest::aPackFromTheFutureIsRefusedWithAMessage`
- R11: `TeamExchangeTest::setReceivedProgressOnlyAppliesToOpenReceivedTasks`,
  `TeamExchangeUiTest::theProgressOfAReceivedTaskIsSetInTheEditDialog`
- R12: `ReportBuilderTest::stateProgressAndStartAreTheMembers`,
  `ReportBuilderTest::spentTimeIsTheTotalOfSessionsAndManualTime`,
  `TeamExchangeUiTest::sendingBackTheProgressSavesTheReportOfTheTeam`,
  `TeamExchangeUiTest::severalManagersGetOneSendBackButtonEach`
- R13: `ReportBuilderTest::newSubtasksAreTheMembersOwnUnderAReceivedTask`,
  `ReportMergeTest::aSubtaskReportedTwiceIsNotCreatedTwice`,
  `TeamExchangeTest::subtasksAreReportedOnceAndAdoptedByTheNextPack`
- R14: `ReportBuilderTest::nothingPersonalLeavesTheMembersBase`, `TeamExchangeCodecTest::reportLeaksNothingPersonal`
- R15: `TeamExchangeUiTest::importingAReportShowsWhatChangesThenIntegratesIt`
- R16: `ReportMergeTest::onlyTheMembersFieldsAreApplied`, `TeamExchangeTest::roundTrip` (package, work, report,
  integration: the manager has the member's progress, status and time, and nothing personal changed on the member's
  side)
- R17: `ReportMergeTest::theReportedTimeIsATotalThatReplacesThePreviousOne`,
  `TeamExchangeTest::noTimeIsCountedTwiceAcrossSuccessiveReports`,
  `ReportedTimeTest::aNewReportReplacesTheTotalSoNothingIsCountedTwice`
- R18: `ReportMergeTest::aReassignedTaskIsIntegratedAndFlagged`, `ReportMergeTest::anUnknownTaskIsIgnoredAndListed`,
  `ReportMergeTest::anArchivedMemberIsIntegratedWithAWarning`
- R19: `ReportMergeTest::aReportForAnotherTeamIsRefused`, `ReportMergeTest::anUnknownMemberIsRefused`,
  `ReportMergeTest::anOlderOrEqualReportIsRefused`,
  `ReportMergeTest::aReportFromTheFutureIsRefusedSoItNeverBlocksTheRealOnes`,
  `TeamExchangeUiTest::aReportOlderThanTheLastOneIsRefusedWithItsDate`
- R20: `TeamExchangeUiTest::withoutASuccessfulBackupNothingIsReceived`
- R21, R22: `ExchangeNotesTest::notesGoBothWaysWithAuthorAndDateAndEnterTheJournal`
- R23: `TeamExchangeCodecTest::theFieldsAreExactlyThoseOfTheSpec`,
  `ExchangeNotesTest::aTaskWithoutNotesExportsAsBefore`, `ProposalsTest::aReportWithoutProposalsHasNoProposalsField`
- R24: `TeamExchangeUiTest::aPersonalTaskCanBeProposedToTheManager`
- R25, R26: `ProposalsTest::aProposalReachesTheBacklogOnceAndIsAdoptedByTheNextPackage`
- R27: `ExchangeStatusTest::aPackWithoutReportIsAwaitingOne`, `ExchangeStatusTest::aNewerPackReopensTheWait`,
  `M6GuideUiTest::theTabsOnlyAppearOnceThereIsAMember`,
  `M6GuideUiTest::theExchangesTabListsMembersSendsAPackAndWaitsForTheReport`
- R28: `M6GuideUiTest::receivingAReportFromTheTabIntegratesItAndClearsTheWait`,
  `M6GuideUiTest::aFullBackupIsNotAppliedFromTheExchangesTab`
- R29: `TeamExchangeCodecTest::anExportIsNeverTakenForAPackOrAReportAndConversely`,
  `TeamExchangeCodecTest::aNewerFormatVersionIsTooNew`, `TeamExchangeCodecTest::unreadableValuesAreCorrupted`,
  `TeamExchangeTest::receivePackIsAtomic`, `TeamExchangeUiTest::anUnknownFileKeepsTheUsualErrorMessage`
- R33: `TeamExchangeCodecTest::aTitleTooLongIsCutAtReading`,
  `TeamExchangeTest::aReceivedTitleTooLongIsCutSoTheExportStillOpens`
- R30: `TeamExchangeCodecTest::detectReadsAFileNestedTooDeepWithoutACrash`,
  `TeamExchangeCodecTest::aPackOrAReportNestedTooDeepIsCorrupted`,
  `TeamExchangeUiTest::aFileNestedTooDeepIsRefusedWithAMessage`,
  `M6GuideUiTest::aReportNestedTooDeepIsRefusedFromTheExchangesTab`; the count itself: `export-import.md` R4

### Out of scope / deferred

- Automatic transport (email, watched folder, local network): Kairos never sends anything by itself.
- The Android share sheet: set aside on 2026-09-30, since managing is done mostly on a computer. A file only.
- Encrypting or signing the files, as for the export.
- Accepting a proposal and assigning it to its author at once: it reaches the backlog, and assigning stays a gesture of
  the manager (3.9.0).
- A thread of comments: one note on each side is enough (3.9.0, #120).

## 2. Technical solution

### Design

The files are pure data (`ExchangeModels.kt`: `TeamPack`, `PackTask`, `PackDependency`, `ExternalBlocker`, `TeamReport`,
`ReportTask`, `ReportSubtask`, `ReportProposal`). Pure builders and merges make a plan from them; the repository applies
the plan it computes **inside** one transaction, so an error leaves the database intact; the same plan serves as the
preview.

```
manager: PackBuilder ─► package ─► PackMerge :member
manager: ReportMerge ◄─ report ◄─ ReportBuilder :member
```

#### Formats

`TeamExchangeCodec` (`data`) writes two indented UTF-8 JSON files, told apart from the export by their `format`:

```json
{
  "format": "kairos-team-pack",
  "formatVersion": 1,
  "appVersion": "3.x.y",
  "packId": "uuid",
  "exportedAt": "2026-09-30T07:00:00Z",
  "team": { "uid": "uuid", "name": "Équipe Plateforme", "manager": "Corentin" },
  "member": { "uid": "uuid", "name": "Léa" },
  "tasks": [ { "uid": "uuid", "parentUid": "uuid", "title": "…", "description": "…", "priority": 1, "fibonacciPoints": 5, "taskType": "Développement", "deadline": "2026-10-10", "estimatedMinutes": 480, "progressPercent": 40, "note": "…" } ],
  "dependencies": [ { "taskUid": "uuid", "blockerUid": "uuid" } ],
  "externalBlockers": [ { "taskUid": "uuid", "title": "API v2", "assignee": "Marc" } ]
}
```

```json
{
  "format": "kairos-team-report",
  "formatVersion": 1,
  "appVersion": "3.x.y",
  "reportedAt": "2026-10-03T16:00:00Z",
  "team": { "uid": "uuid" },
  "member": { "uid": "uuid", "name": "Léa" },
  "tasks": [ { "uid": "uuid", "status": "todo", "doneOn": "2026-10-02", "startedOn": "2026-10-01", "progressPercent": 70, "spentMinutes": 360, "note": "…" } ],
  "newSubtasks": [ { "uid": "uuid", "parentUid": "uuid", "title": "…", "status": "done" } ],
  "proposals": [ { "uid": "uuid", "title": "…", "description": "…", "estimatedMinutes": 60, "taskType": "…" } ]
}
```

- A null or empty field is not written; `note` and `proposals` came with 3.9.0, and an older version ignores them (R23).
- **Identities** are stable: `teamUid` of the tasks, `TeamSettings.identity` of the team (`equipe.md` § Modèle), `uid`
  of each member. The repository draws them (`Uuid.random()`), never `core`.
- **Reading**: same errors as `ExportCodec` (`NOT_AN_EXPORT`, `TOO_NEW`, `CORRUPTED`, thrown as `ImportException`);
  unknown fields and a UTF-8 byte order mark are ignored; an unknown status reads as "to do"; an empty identity, an
  unreadable date or a time spent out of bounds (`ReportFile.MAX_SPENT_MINUTES`) is `CORRUPTED`. The depth is counted
  first, on the text (`JsonNesting.isTooDeep`, `export-import.md` § Reading a file). Every title read (task, external
  blocker, new subtask, proposal) is trimmed, then cut at `ExportCodec.MAX_TITLE` (`receivedTitle`, R33).
- **Dispatch** of "Import": `TeamExchangeCodec.detect` reads `format` alone (`EXPORT`, `PACK`, `REPORT`, otherwise
  `NOT_AN_EXPORT`) into a class of one field, whose reading skips the rest without building the tree of the file; then
  the decoder of that format reads the file.

#### Sending

- `PackBuilder.build(snapshot, memberId, packId, exportedAt)` gives the package, or `null` when it cannot exist: Team
  space without an identity, member unknown or archived. A member without an open task has an **empty** package, which
  is valid.
- `KairosRepository.preparePack` prepares it **without writing** (`PreparedPack`: text, `packId`, member, identities
  sent, `previouslySent`). `sendPack` (`ExchangeFiles.kt`) saves the file (`fileSlug`, `fileStamp`) and, only if it was
  written, calls `recordPackSent`: one `sent` event per team task that still carries one of the identities (value:
  `packId`; member: the recipient; source `manual`). `exportPack` does both at once, for the tests and the data of the
  captures.

#### Reception

- `PackMerge.plan(snapshot, pack, now)` gives a `PackMergePlan`: `refusal`, `exportedAt`, `lastPackAt`, `created`,
  `updated`, `removed`, `unchanged`, `dependencyAdds`, `dependencyRemoves`, `skippedDependencies`, `externalBlockers`,
  `memberChanged`. `previewPack` computes it without writing; `receivePack` applies it and returns
  `PackReport(plan, applied)`.
- Refusals, in this order: `OWN_TEAM`, the identity of the package is `TeamSettings.identity` (R10); `FROM_THE_FUTURE`,
  its `exportedAt` is more than `ReportMerge.FUTURE_TOLERANCE`, one day, after the clock of the member (R32); `OLDER`,
  it is before `lastPackAt`, the date that `Settings.receivedPacks` holds for this team (R31).
- `receivePack` writes the `exportedAt` of the package into `Settings.receivedPacks` in the transaction that writes its
  tasks. `keepPackDate` writes it alone, without a backup since nothing else changes, when `ExchangePreviewDialog`
  closes an accepted package that shows no change. `SettingsScreen` leaves it out of the key of its form, so a reception
  does not reset the changes not saved yet.
- A received task has `space = PERSONAL`, the `teamUid` of the package and an `origin`: `TeamOrigin` encoded in five
  fields (identity and name of the team, name of the manager, `uid` and name of the member) separated by U+001F, which
  is taken out of the names. The `uid` of the member addresses the report; reports group by team (`TeamOrigin.key`).
- Removed: `originRemoved = true`, the origin stays. `detachOrigin` ("Keep as a personal task") clears `origin`,
  `teamUid` and `originRemoved`, without touching `updatedAt`.
- `setReceivedProgress` sets the progress of an open received task, rounded to the nearest ten, and `startedOn` when it
  goes above 0. It logs nothing: the log is the manager's.
- `clearTeamData` leaves the received tasks alone; `Workspaces.hasTeamData` counts them (export 2, `export-import.md`).

#### Report

- `ReportBuilder.build(snapshot, originKey, now, timeZone)` gives the report, or `null` when no received task is left
  for this team. `KairosRepository.buildReport` first gives an identity to the new subtasks that have none, without
  touching `updatedAt`.
- `sendReport` (`ExchangeFiles.kt`) saves the file. `KairosRepository.origins` gives one button per team that still has
  a received task.

#### Integration

- `ReportMerge.plan(snapshot, report, timeZone, now)` gives a `ReportMergePlan`: `member`, `memberArchived`,
  `lastReportAt`, `updates` (each a list of `ReportChange`: `Status`, `Progress`, `Started`, `Spent`, `Note`),
  `fromFormerHolder`, `unchanged`, `newSubtasks`, `ignored`, `proposals`, `refusal`. `previewReport` computes it without
  writing; `integrateReport` applies it and returns `ReportIntegration(plan, applied)`.
- Refusals (R19): `WRONG_TEAM`, `UNKNOWN_MEMBER`, `FROM_THE_FUTURE` (more than `ReportMerge.FUTURE_TOLERANCE`, one day,
  after the clock of the manager), `OLDER` (`reportedAt` ≤ `team_member.last_report_at`, set at each integration).
- The reported total is kept apart (`task.reported_minutes`); `TimeTracking.spentMinutesByTask` adds it to the sessions
  and the time entered by hand, the one place that calibration, forecasts and statistics read.
- Log: source `report`, member = who reports; the time has its own `time` event (from → to, in minutes).

#### Notes

- `Task.noteOut`: the text that this side sends. `Task.noteIn`: an `ExchangeNote` (`text`, `at`, `from`), the last one
  received. `ExchangeNote.clean` trims a text and cuts it at `MAX_LENGTH` = 500.
- `PackBuilder` and `ReportBuilder` send `noteOut`; `PackMerge` (`PackField.NOTE`) and `ReportMerge`
  (`ReportChange.Note`) set `noteIn`, dated from the file and signed by the manager or the member, or clear it.
  `PackMergePlan.notes` lists the new ones for the preview.
- Log of the manager: `TeamEventKind.NOTE`, shown "Note from Léa: …" (source `report`) or "Note sent: …"; the same note
  sent twice is logged once.
- `ExchangeNoteSection` (`EditTaskDialog.kt`): the note received, then the field of the one to send.

#### Proposals

- Member: `Task.proposedTo` holds the key of the team (`TeamOrigin.key`). `TaskEdit.proposal` (`ProposalChange`) sets it
  when the sheet is saved, only on a personal task that is neither received nor a subtask, and gives the task a
  `teamUid` if it has none: the identity of the proposal. `ProposalSection` shows one switch per team, one target at a
  time.
- Manager: `ReportMergePlan.proposals` gives each one with its state: `NEW`, `IN_TEAM` (a team task has this identity)
  or `REJECTED` (`TeamSettings.rejectedProposals`). `integrateReport(text, decisions)` applies
  `ProposalDecision.Add(title)` (an empty title falls back on the proposal's; logged `created`, source `report`) and
  `ProposalDecision.Reject`, on the `NEW` ones only.
- The next package that holds the task adopts it like a reported subtask: with an origin, it is no longer a proposal.

#### Interface

- **Previews** (`ExchangeDialogs.kt`): `readImportedFile` recognises the file; `ExchangePreviewDialog` shows the plan;
  `applyExchange` makes the backup (`avant-reception-paquet-….json`, `avant-integration-rapport-….json`), applies, and
  sums up in the snackbar. The title counts the tasks created, updated and unchanged; it becomes "Update the tasks
  received from …?" when the package only removes some. A refused file, or a package without a visible change, only has
  "Close".
- **Exchanges tab** (`ExchangeHub.kt`): `SecondaryTabRow` of `TeamMembersScreen`; the tab chosen is
  `NavState.exchangesTab`, so that the guided tour can open it. `ExchangeStatus.of(members, events)` gives the state of
  each member.
- **Member sheet** (`MemberSheetContent.kt`): section "Exchanges", absent for "me"; the button is absent for an archived
  member; date of the last report integrated.
- **Marks** (`ReceivedMark`, `TaskRow.kt`): neutral badge "from Corentin"; for a removed task, "removed by Corentin"
  outlined, with a warning icon.
- **Sheet of a received task** (`ReceivedTaskSheet`): the mark, a help text, the progress slider, "Keep as a personal
  task" above the row of buttons (four in a row overflowed at 360 dp).
- **Captures**: `ExchangeSeed` (manager Claire, member Alex, two packages and a report) feeds `team-exchange-pack`,
  `team-exchange-report`, `team-exchange-sheet`, `team-exchanges`, `exchange-day` and `exchange-settings` of the
  self-test. `ExchangePreviewCard`, `ExchangePreview`, `ImportedFile` and `readImportedFile` are public for it.

### Data model and migrations

- `5.sqm` (schema 6): `task.origin`, `task.origin_removed` (0 by default), `task.reported_minutes`,
  `team_member.last_report_at`.
- `9.sqm` (schema 10): `task.note_out` (empty by default), `task.note_in` ("instant␟author␟text"), `task.proposed_to`.
- `Settings.receivedPacks` (`Map<String, String>?`, null until the first package): identity of the team → `exportedAt`
  of the last package received, an ISO 8601 instant at full precision; an unreadable one counts as none. No migration:
  it is in the text of the settings. It belongs to the device (`SyncScope.LOCAL_SETTINGS`), like the received tasks, and
  stays outside `TeamSettings`, which a member does not have.
- The export carries them (`export-import.md`), absent while they are empty.

### Interfaces

- Repository: `preparePack`, `recordPackSent`, `exportPack`, `previewPack`, `receivePack`, `keepPackDate`, `origins`,
  `setReceivedProgress`, `detachOrigin`, `buildReport`, `previewReport`, `integrateReport`.
- Files: `kairos-paquet-<member>-YYYYMMDD-HHMM.json`, `kairos-rapport-<member>-YYYYMMDD-HHMM.json`.
- Strings: `exchange_*`, `hub_*`, `received_*`, `proposal_*`, `event_sent`, `event_time`, `event_note_*`.

### Traceability

| Req. | Code | Tests |
|------|------|-------|
| R1, R2 | `PackBuilder.kt::build`; `ExchangeFiles.kt::sendPack` | `PackBuilderTest`, `TeamExchangeTest`, `TeamExchangeUiTest`, `FileSlugTest` |
| R3, R4 | `KairosRepository.kt::preparePack`, `KairosRepository.kt::recordPackSent`; `ExchangeFiles.kt::sendPack` | `TeamExchangeTest`, `TeamExchangeUiTest` |
| R5, R6 | `ExchangeDialogs.kt::readImportedFile`; `PackMerge.kt::plan`; `KairosRepository.kt::receivePack`; `TaskRow.kt::ReceivedMark` | `PackMergeTest`, `TeamExchangeTest`, `TeamExchangeUiTest` |
| R7, R8, R10 | `PackMerge.kt::plan` | `PackMergeTest`, `TeamExchangeTest`, `TeamExchangeUiTest` |
| R31, R32 | `PackMerge.kt::plan`; `KairosRepository.kt::receivePack`, `KairosRepository.kt::keepPackDate`; `ExchangeDialogs.kt::PackBody`, `ExchangeDialogs.kt::ExchangePreviewDialog`; `SettingsScreen.kt` | `PackMergeTest`, `TeamExchangeTest`, `SettingsFormTest`, `TeamExchangeUiTest` |
| R9, R11 | `PackMerge.kt::plan`; `KairosRepository.kt::detachOrigin`, `KairosRepository.kt::setReceivedProgress` | `PackMergeTest`, `TeamExchangeTest`, `TeamExchangeUiTest` |
| R12 to R14 | `ReportBuilder.kt::build`; `KairosRepository.kt::buildReport`; `ExchangeFiles.kt::sendReport` | `ReportBuilderTest`, `TeamExchangeCodecTest`, `TeamExchangeTest`, `TeamExchangeUiTest` |
| R15 to R19 | `ReportMerge.kt::plan`; `KairosRepository.kt::integrateReport`; `TimeTracking.kt::spentMinutesByTask` | `ReportMergeTest`, `ReportedTimeTest`, `TeamExchangeTest`, `TeamExchangeUiTest` |
| R20 | `ExchangeDialogs.kt::applyExchange`; `Replace.kt::saveBackup` | `TeamExchangeUiTest` |
| R21 to R23 | `ExchangeNote.kt`; `PackMerge.kt`; `ReportMerge.kt`; `EditTaskDialog.kt` | `ExchangeNotesTest`, `ProposalsTest`, `TeamExchangeCodecTest` |
| R24 to R26 | `ReportBuilder.kt::proposals`; `ReportMerge.kt`; `KairosRepository.kt::integrateReport`; `EditTaskDialog.kt` | `ProposalsTest`, `TeamExchangeUiTest` |
| R27, R28 | `ExchangeStatus.kt::of`; `ExchangeHub.kt::ExchangeHub`; `TeamMembersScreen.kt` | `ExchangeStatusTest`, `M6GuideUiTest` |
| R29 | `TeamExchangeCodec.kt::detect`; `StorageBanner.kt::importErrorMessage` | `TeamExchangeCodecTest`, `TeamExchangeTest`, `TeamExchangeUiTest` |
| R33 | `TeamExchangeCodec.kt::receivedTitle` | `TeamExchangeCodecTest`, `TeamExchangeTest` |
| R30 | `TeamExchangeCodec.kt::detect`; `JsonNesting.kt::isTooDeep` | `TeamExchangeCodecTest`, `TeamExchangeUiTest`, `M6GuideUiTest` |

### Decisions and pitfalls

Taken with milestone E6 (2026-09-30 to 2026-10-01), unless a date says otherwise.

- **A targeted merge, not a replacement**: a full import replaces everything because a general merge would make
  duplicates that nobody can detect. Here the identities tell each task from one database to the other, and each field
  has one owner.
- **Owners of fields, not "the latest wins"**: the clocks of two devices cannot be compared, and a rule per field is
  foreseeable for both people.
- **Received tasks are personal tasks**: a member does not have to turn a manager's mode on to receive work.
- **The same "Import" button**: no new entry in the solo interface; the file says what it is.
- **A total of time, not the sessions**: the manager does not need the hours of their team, and the report says less
  about the member's day.
- **An older report is refused**: integrated after a recent one, it would take the progress back. One dated in the
  future too: it would put `last_report_at` ahead, and every true report that follows would be refused.
- **A package older than the last one is refused too** (2026-12-27, #397): received after a newer one, it put the former
  titles, deadlines and assignments back without a word, and marked the newer tasks removed. The rule is the one of the
  exchange contract of the suite (SKOHscripts/wip, `docs/spec/exchange-contract.md`: "An old file never wins"). Unlike a
  report, a package of the same date is accepted: receiving it twice must stay without effect (R8), not become an error.
- **The date of the last package stays on the device** (2026-12-27, #397): the synchronisation carries no team data,
  received tasks included (`synchronisation.md` § Portée de la synchronisation), so a merge leaves the date alone. The
  synchronised file holds it with the other settings of the device that writes it, as any export does. Set aside: a
  column on each received task, which forgets the date with the last task deleted.
- **`detect` no longer builds the tree of the file** (2026-12-27, #396): a file unknown to Kairos went through it whole,
  and thousands of nested lists overflowed the stack before any check.
- **An origin of five fields in one text column**, not a table of origins: a received task carries all it takes to show
  it and to address the report, without a join or orphans to clean.
- **Two events of their own (`sent`, `time`)**, not `report` for everything: the log tells the sending, the state and
  the time apart.
- **A tab "Exchanges", not a sixth destination or a setting** (2026-10-01): Material 3 allows five destinations per
  space (`navigation-theme.md`), and sending, receiving and the state of each member read together. The member sheet
  keeps its section, and "Import" stays the member's way in.
- **"Waiting for their report" comes from the log** (2026-10-01): a `last_pack_at` column would have meant a migration
  and an export for what the log already says. Limit: an empty package logs nothing, so it starts no wait.
- **"Receive a report…" never applies a full export** (2026-10-01): replacing all the data stays in Settings → Data,
  with its confirmation.
- **The preview is a `Dialog` with a `Surface`**, not an `AlertDialog`, which does not draw in the off-screen scene of
  the self-test.
- **100% does not mean done** (2026-10-12): a task "in progress at 100%" is a valid state, which the manager sees and
  can finish.
- **One note per side; the one received is overwritten or cleared by each exchange** (3.9.0): kept, it could show an
  instruction that is out of date. Dated from the file: a date of entry would take one more piece of data out.
- **The identity of a proposal is the `teamUid` of the member's task** (3.9.0): one of its own would have needed one
  more attachment. "Later" by default, so nothing is created without a choice; the refusal stays with the manager, since
  telling the member would take a package.

### Open questions

None.
