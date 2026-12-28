# Export, import and the data of the web version

_Role: save or move all of one's data in a file, restore it, keep a linked copy up to date in a file of one's choice,
and keep the data of the web version safe from a browser clean-up. Files covered: `kmp/data/.../ExportCodec.kt`,
`kmp/core/.../core/text/JsonNesting.kt` (depth of a file),
`kmp/ui/.../settings/SettingsScreen.kt` ("Data" card), `kmp/ui/.../team/ExchangeDialogs.kt` (`readImportedFile`), `kmp/ui/.../app/Replace.kt` (`replaceWithBackup`, `fileStamp`),
`kmp/ui/.../app/AppServices.kt`, `kmp/ui/.../app/LinkedStorage.kt`, `kmp/ui/.../app/StorageBanner.kt` (`StorageBanner`,
`InsecurePageBanner`), `kmp/ui/.../app/LinkedFileSync.kt`, `kmp/ui/.../navigation/AppShell.kt` (`InsecurePageBanner` above
every destination), `kmp/ui/.../guide/TipWatcher.kt` (`linkedFile`), `kmp/webApp/src/wasmJsMain/` (`WebServices.kt`,
`WebInterop.kt`, `resources/kairos-web.js`, `resources/kairos-sqljs.worker.js`), `kmp/webApp/webpack.config.d/sqljs.js`,
the file and backup services of the desktop and Android (`DesktopServices.kt`, `AndroidServices.kt`, `MainActivity.kt`),
`kmp/desktopApp/.../DesktopLinkedFile.kt`, `kmp/androidApp/.../AndroidLinkedFile.kt`. Tests: `KairosRepositoryTest`,
`TeamIsolationTest`, `LearnedDurationsRepositoryTest`, `LinkedFileSyncTest`, `DesktopLinkedFileTest`, `LinkedFileUiTest`,
`ImportUiTest`, `InsecurePageUiTest`, `LinkedFileStateTest`, `JsonNestingTest`, `StringsParityTest`,
`kmp/tools/test_web_storage.py`, `packaging/docker/check-image.cjs` (the web version in Chromium)._

Status: export and import implemented at milestone M1; linked file on the desktop and Android, "Unlink" and the guard
against a change made elsewhere in 3.10.0 (#137, owner's choice of 2026-10-25), the guard replaced by the merge in 4.0.0
(`synchronisation.md`); R19 (a page that cannot keep anything says so) implemented on 2026-12-21 for 4.9.0 (#360); R20
(a storage that the browser refuses, as in a private window, says so too) on 2026-12-24 for 4.11.0 (#371); the depth of a
file (R4) on 2026-12-27 (#396). This spec replaces the former `export-import.md` (old format, French).

## 1. Business need

### Problem and goal

Each device has its own data: Kairos has no server and no account (`modele-donnees.md`). The user must still be able to:

- **save** their data in a file and **restore** it;
- **move** it from one device to another (desktop to phone, work computer to personal computer);
- keep an up-to-date copy in a synchronised folder (Syncthing, Nextcloud, Dropbox…), which other devices merge
  (`synchronisation.md`);
- on a **locked-down work computer**, use the web version without losing their data when the browser is cleaned (company
  profile wiped at closing, manual clean-up).

The web version keeps its data in the browser's private storage (OPFS). A browser gives that storage only to a page in a
secure context: served over HTTPS, or from `localhost`. A self-hoster who opens Kairos at `http://<address of the NAS>`
(#360) used to see the raw error "Saving in the browser failed: Non-Kotlin exception TypeError: Cannot read properties of
undefined (reading 'getDirectory')…", which does not say that nothing will be kept, nor what to do.

### Users and roles

- **User**, on Android, the desktop or the web: the only role. The linked file belongs to one device.

### Requirements

Export and import (all platforms):

- **R1.** When the user touches "Export" in Settings → Data → Data, Kairos writes all their data to a file
  `kairos-export-YYYYMMDD-HHMM.json` (the system's save dialog; a download in the browser), says "Export saved.", and
  remembers the date of this export on this device.
- **R2.** When the user touches "Import" and picks a Kairos export, Kairos asks "Replace all data?"; on yes, it saves a
  backup of the current data first, then replaces everything (tasks, slots, notes, settings) and says
  "Import complete: n tasks."; when the backup fails, it says so and imports nothing.
- **R3.** When the file picked by "Import" is a task package or a progress report of the Team space, Kairos opens its
  preview instead, without replacing anything (`equipe-echanges.md`); when it is an iCalendar file, Kairos opens the
  calendar import preview (`connexions-externes.md`).
- **R4.** When the file is not a Kairos export, comes from a newer version, holds an invalid value, or nests objects and
  lists more than 32 levels deep, Kairos refuses it with a message for that reason and changes nothing.
- **R5.** When a database is exported and the file imported, Kairos gives back exactly the same database, identifiers
  and settings included.
- **R6.** When a database holds no team data, its export is the export of 3.0.0, byte for byte apart from `appVersion`
  and `exportedAt`.
- **R7.** When a title is longer than 10,000 characters, Kairos cuts it to 10,000, wherever it comes from: typed
  (capture, task sheet, sub-task, converted note), read in a file (export, linked file, the web version's own copy, task
  package, progress report) or already in the database. It never refuses a file for it, so every export imports again
  and a person who already holds such a title gets their data back.

Web version:

- **R8.** When the data changes in the web version, Kairos saves it in the browser at once; when the page is loaded
  again, the data comes back; an unreadable saved copy gives an error screen, never an empty database that would
  overwrite it.
- **R9.** While the web version's data is not linked to a file, a banner (Day view and Data card) says that it is only
  saved in this browser, with "Create a file" (a new file, kept up to date at each change) and "Open a Kairos file" (an
  export or an existing linked file, merged or replacing the data, R13); once linked, the Data card says "Also saved in the
  file “kairos.json”.", with "Open a Kairos file" and "Unlink".
- **R10.** When the browser has lost its data and a linked file waits for permission, Kairos offers "Allow access" to
  reload it, and writes nothing until then. When that file cannot be read, Kairos gives the reason (R4) and still waits:
  the file stays as it is.
- **R11.** When the browser has withdrawn the permission to write to the linked file, a banner offers to give it back.
- **R12.** When the browser has no linked file (Firefox, Safari), the banner advises to export regularly, or to use Edge
  or Chrome.
- **R19.** When the web version is served where the browser keeps nothing (plain HTTP on an address other than
  `localhost`: no secure context, no OPFS), Kairos shows from startup, above every screen, a banner that says that nothing
  will be kept on this page and that it needs HTTPS or `localhost`; it saves nothing, and never shows the browser's raw
  error.
- **R20.** When the web version is served on a secure page where the browser still refuses to keep anything (a private
  window of Firefox: the storage function exists, its call is refused), Kairos shows the banner of R19 with a text of its
  own, which says that the browser refuses to keep anything on this page, as a private window does, and to open Kairos
  in a normal window; it saves nothing, and never shows the browser's raw error.

Linked file, desktop and Android:

- **R13.** In the Data card only (never in a banner while nothing is linked), Kairos offers to keep a copy of the data in
  a file: "Create a file" (`kairos.json` suggested, written at once, then kept up to date) or "Open a Kairos file"; when
  the device already has data, an opened file offers "Merge" (recommended) or "Replace" (after the backup of R2); a new
  device merges it without asking (`synchronisation.md`). Once linked: "Also saved in the file “kairos.json”." and
  "Unlink" (the file stays as it is, Kairos stops writing to it).
- **R14.** When the data changes, Kairos writes the linked file 2 seconds after the last change (a burst gives one
  write), and at once when the application goes to the background or closes; on the desktop, never a half-written file.
- **R15.** When a write fails (folder gone, access withdrawn, memory card removed), Kairos shows the error banner
  "Kairos can no longer write to “…”; your data is safe in Kairos." with "Retry" and "Unlink", never crashes, and the
  next successful write removes the banner. On the web, a failed save in the browser gives the error banner of
  `web_save_failed`.

Everywhere:

- **R16.** The link belongs to the device: it is neither in the settings nor in the export, and Kairos finds it again at
  startup.
- **R17.** When the linked file was changed by another device, Kairos merges it with the device's data, asking the first
  time (`synchronisation.md` § Expected behaviour); an unreadable file, one from a newer version or too far in the future
  stops the writes, with "Retry", "Overwrite" (not for a newer version) and "Unlink".
- **R18.** In the web version, "Open a Kairos file" followed by "Replace" makes the backup of R2 before replacing the
  data, like "Import".

### Business rules and data

#### Export format (`ExportCodec`)

Indented UTF-8 JSON:

```json
{
  "format": "kairos-export",
  "formatVersion": 2,
  "appVersion": "3.0.0-alpha.2",
  "exportedAt": "2026-09-28T07:00:00Z",
  "settings": { "...": "settings (Settings), every field" },
  "tasks": [ { "id": 1, "title": "…", "priority": 0, "fibonacciPoints": 3, "deadline": "2026-09-30", "status": "todo", "createdAt": "…", "updatedAt": "…" } ],
  "timeBlocks": [ { "id": 1, "title": "…", "start": "2026-09-28T13:00", "end": "2026-09-28T14:00", "kind": "busy", "recurrence": "" } ],
  "dependencies": [ { "id": 1, "taskId": 8, "blockerId": 7, "createdAt": "…" } ],
  "workSessions": [ { "id": 1, "taskId": 1, "startedAt": "…", "endedAt": null, "createdAt": "…" } ],
  "notes": [ { "id": 1, "body": "…", "status": "open", "convertedTaskId": null } ]
}
```

- Task fields: those of the model (`modele-donnees.md`), in camelCase; `null` values omitted; status and recurrence codes
  of the database.
- **Series of a recurring task** (3.4, `durees-apprises.md`): `seriesId` is written only when it is not null, **without
  changing the format version** (one more field, which older readers ignore); a task without a series exports as before.
  Same rule for `settings.learning` and for `settings.recurrence` (3.13.0, memory of the ignored notices of skipped months,
  `recurrence.md`): absent while nothing is ignored, round trip without loss. Same rule for `settings.receivedPacks`, the
  date of the last package received from each team (`equipe-echanges.md` R31).
- **Habit** (4.6.0, `habitudes.md` § Données): `habitSince`, `habitAfter` and `habitScore` are written only when they are
  not at their default, without changing `formatVersion`; on reading, a score outside 1 to 7 is refused.
- **Slots** (3.8.0): `recurrence` can be `monthly_day` or `monthly_weekday` (`recurrence.md`); an older version reads an
  unknown code as `""` (the slot becomes a one-off on its first date). `blockExceptions`
  (`[ { "id", "blockId", "date": "2026-09-29", "skipped": true, "title", "start": "12:30", "end": "13:30", "createdAt" } ]`,
  `skipped` written only when true, title and times only when they replace) is written **only when there are some**,
  without changing the format version nor counting as team data: the export of a database that never had one does not
  change; an older version ignores it. On import: unique identifiers, one exception per `(blockId, date)`, a `blockId` of
  a slot of the file, end after start when both are there; otherwise "unreadable".
- **Interruptions** (4.5.0, `derangements.md` § Stockage): `interruptions` (`[ { "id", "at", "minutes", "source", "taskId",
  "noteId", "createdAt" } ]`), null and so omitted while there are none; a duration outside 1 to 240 refuses the file.
- **Images of notes** (4.6.0, `notes-images.md` § Export): `noteImages` (`[ { "id", "noteId", "createdAt", "mime", "width",
  "height", "data" } ]`, `data` = JPEG in Base64), null and so omitted while there are none, without changing the format
  version; on import, an orphan, unreadable image, or one beyond four per note, is ignored, not refused.
- **Voice notes** (4.6.0, `notes-vocales.md` § Export): `noteAudios` (`[ { "id", "noteId", "createdAt", "mime",
  "durationMs", "data" } ]`, `data` = Ogg Opus in Base64), null and so omitted while there are none, without changing the
  format version; on import, the stream is read again (`OggOpus.read`): an orphan, unreadable voice note, one longer than
  two minutes (plus one second of margin) or beyond four per note is ignored, and the duration kept is the stream's. About
  320 KB per two-minute voice note in the linked file.
- **Imported calendars** (3.10.0, `connexions-externes.md` § Stockage): `calendarSources`
  (`[ { "id", "name", "hideTitles": true, "importedAt", "createdAt" } ]`, `hideTitles` only when true), `dayMarks`
  (`[ { "id", "title", "start": "2026-10-28", "end": "2026-10-30", "sourceId", "sourceUid", "createdAt" } ]`) and, per
  slot, `sourceId` and `sourceUid`, written **only when there are some**: without changing the format version nor counting
  as team data; the export of a database without a calendar does not change. An older version ignores them (imported
  slots read as manual ones, no badge). On import: unique identifiers, non-empty name, a `sourceId` of a calendar of the
  file, whole days in order; otherwise "unreadable".
- **Online connections are not in the export**: neither the connections of the calendars (`connexions-en-ligne.md`) nor
  the task inboxes and their memory (`taches-caldav.md` R8), nor the mirrors of tasks and what they published
  (`caldav-task-mirror.md` R14). A received task is an ordinary task of the export. An
  import "Replace" deletes the connections of the device with the rest (`taches-caldav.md` R9).
- **Version 2** (Team space, `equipe.md` § Export): `members`, `absences` (milestone E2), `teamEvents` (log, E3),
  `teamScenarios` (E5) — an older reader of version 2 ignores the fields it does not know — and, on tasks,
  `progressPercent`, `startedOn`, `teamUid` (E3), `space` (`"team"`, written only for a team task), `assigneeId`,
  `origin`, `originRemoved` (written only when true) and `reportedMinutes` (E6), `teamExcluded` (written only when true,
  `equipe-moi.md`); on members, `lastReportAt` (E6).
- **A database without team data** (`Workspaces.hasTeamData` false: no member, absence, event, team task, assigned task,
  task received from a manager, or personal task excluded from the team) exports as `formatVersion` 1, without any team
  field (R6). For that, the team fields of the JSON are nullable with a `null` default: `encodeDefaults = true` would
  write them otherwise. A non-null `settings.team` (space turned on then emptied) stays written in the settings of an
  export 1; an older version ignores it (unknown field).

#### Reading a file (`ExportCodec.decode`)

In two steps; a UTF-8 byte order mark is ignored (a file from Windows Notepad starts with one; `TeamExchangeCodec.detect`
and the package and report decoders ignore it too, otherwise "Import" refused the file before `ExportCodec` read it):

- not JSON, not an object, another `format`, or no `formatVersion` → `ImportException(NOT_AN_EXPORT)`;
- `formatVersion` above 2 → `TOO_NEW` (1 and 2 are read; an export 1 gives a database without team data);
- a Kairos export with a field of the wrong type or an invalid value → `CORRUPTED`. (A missing list stays empty, `tasks`
  included: the replacement is confirmed and preceded by a backup.) Invalid values: an unreadable date or instant,
  settings refused by `SettingsForm.validate` (the same bounds and rules as the form; **team** settings are first brought
  within their bounds by `TeamSettings.bounded`, an excluded bound or a non-finite number taking the default: a team
  threshold out of bounds is corrected without risk and no longer refuses the whole file, QA of 2026-11-04), an identifier
  twice in a table, a priority outside 0 to 2, points outside the Fibonacci scale, a negative duration, a dependency on a
  missing task or on itself, a slot that ends before it starts;
- a title of more than 10,000 characters (`ExportCodec.MAX_TITLE`) is cut there, never refused (R7);
- unknown fields are ignored, missing fields take their default value (settings included);
- more than 32 levels of objects and lists, unknown fields included → `CORRUPTED`, whatever the `format`: the levels are
  counted on the text (`JsonNesting.isTooDeep`) before anything is parsed. Every reading of an export goes through this
  check: "Import", the linked file, and the copy that the web version reads at its start.

Nothing is ever imported in part. These checks come from the exploratory test of 2026-10-11: a file whose settings were
out of bounds (hour 25) was accepted, then made the Day and Week views crash; identifiers twice made the application quit
on a raw SQLite error; a 2 MB title froze the interface (it is cut since 2026-12-27, R7).

#### Files and backups per platform

| Platform | `FileService` | `BackupStore` |
|---|---|---|
| Desktop | AWT `FileDialog` (save, open) | `<data>/backups/`, the 10 most recent |
| Android | `ActivityResultContracts.CreateDocument` (one per type: JSON, CSV, PNG) and `OpenDocument` (Storage Access Framework, no permission) | `files/backups/`, the 10 most recent |
| Web | download (`Blob` and a link, type from the extension) and `<input type=file>` | OPFS `backups/`, the 10 most recent |

`saveText` takes the type of the file from the extension of its name (`mimeOf`: `.csv` → `text/csv`, `.png` →
`image/png`, otherwise `application/json`). `saveImage` (PNG) serves the export of statistics, distinct from the data
export: it writes a file for reading only, never read back by Kairos (`statistiques.md` § Export).

#### Linked file

- The linked file is a **copy** in the export format: the database stays the reference, and the file opens anywhere with
  "Import".
- A change is detected by a **fingerprint** of the content (`LinkHash.of`: length and 64-bit FNV-1a of the text), compared
  with the one of the last text written or seen.

### Errors and edge cases

- **No backup, no import** (R2): the backup failure is said and the data is unchanged.
- **Unreadable saved copy at the web start** (R8): an error screen; nothing is overwritten.
- **Restoration waiting** (R10): no write at all, so that the examples never overwrite the browser's copy, then the
  file; a file that cannot be read, or comes from a newer version, leaves the restoration waiting.
- **Failed write** (R15): banner, the next write retries; never a crash.
- **Page with no storage** (R19, R20): nothing is saved, and the data and "À revoir" are not even tried; the file of the
  ICS links is still tried at each change and its failure ignored, as on any page; "Import" still asks, then fails on its
  backup (R2) and changes nothing; the Day view and the Data card show no other storage banner (the one of R19 or R20 is
  above them).
- **A browser that refuses its storage for another reason than a private window** (R20): the same banner; its text
  names the private window as the usual case, not as the only one.

### Non-functional requirements

- **Privacy**: the data never leaves the device, except into the files the user chooses; no permission on Android (Storage
  Access Framework).
- **Robustness**: never a half-written linked file on the desktop (R14); never a partial import (R4).
- **i18n**: every text in the six languages (`StringsParityTest`).

### Success criteria

- R1: manual (the dialog of each platform); the date of the last export: `conseils.md`.
- R2: `ImportUiTest::importingBacksUpThenReplacesEverything`, `ImportUiTest::withoutABackupNothingIsImported`.
- R2, R18: `LinkedFileUiTest::replacingWithAnOpenedFileBacksUpFirst`.
- R3: `equipe-echanges.md` and `connexions-externes.md` (their own tests).
- R4: `KairosRepositoryTest::importRejectsWhatIsNotAKairosExport`,
  `KairosRepositoryTest::importRefusesAnExportBreakingTheAppRulesAndAcceptsABom`,
  `KairosRepositoryTest::outOfRangeTeamSettingsAreBoundedOnImport`,
  `KairosRepositoryTest::importRefusesAnExportNestedTooDeep`,
  `LinkedFileSyncTest::aFileNestedTooDeepIsReportedAndNeverWritten`,
  `JsonNestingTest::thirtyTwoLevelsAreReadAndOneMoreIsNot`, `JsonNestingTest::bracketsInsideATextDoNotCount`,
  `JsonNestingTest::aHundredThousandNestedListsDoNotOverflow` (on the JVM and in the browser).
- R5: `KairosRepositoryTest::exportThenImportGivesBackTheSameDatabase`,
  `KairosRepositoryTest::theSkipNoticeSurvivesAnExportAndIsAbsentByDefault`,
  `KairosRepositoryTest::deletingASeriesDeletesItsExceptionsAndExportsRoundTripThem`,
  `LearnedDurationsRepositoryTest::theSeriesSurvivesAnExportAndIsAbsentWhenThereIsNone`.
- R6: `TeamIsolationTest::soloExportIsByteIdentical`.
- R7: `KairosRepositoryTest::aTitleTooLongForTheExportIsCappedAtEntrySoTheExportStillImports`,
  `KairosRepositoryTest::aTitleTooLongAlreadyStoredIsCutAtReading`,
  `SyncCodecTest::aTitleTooLongAlreadyInAFileIsCutAtReading`,
  `LinkedFileSyncTest::aLinkedFileWithATitleTooLongIsMergedCut`; a package and a report: `equipe-echanges.md` R33.
- R8: `packaging/docker/check-image.cjs`, run by `kmp-image.yml` (`container-image.md`): a task typed in the page is
  saved in the browser, and is still there after a reload; the unreadable copy: manual.
- R9 to R12: manual in Chromium (the start and the Data card); the linked file itself goes through the browser's pickers,
  which Playwright does not drive: checked by hand in Edge or Chrome. The reason given for a file that cannot be
  reloaded (R10): `LinkedFileUiTest::anUnreadableFileToReloadSaysWhyAndTheRestorationStillWaits`.
- R13: `LinkedFileUiTest::theDataCardOffersALinkedFileWithoutNaggingInTheDayView`,
  `LinkedFileUiTest::openingAFileOnADeviceWithDataOffersMergeOrReplace`; Android by hand (Syncthing folder and Nextcloud
  document provider).
- R14: `LinkedFileSyncTest::aBurstOfChangesGivesOneWriteAfterTheDelay`,
  `DesktopLinkedFileTest::writesReplaceTheFileInOneMoveAndLeaveNoTemporaryFile`.
- R15: `LinkedFileSyncTest::aFailedWriteIsReportedThenRetried`; Android by hand (access withdrawn → banner).
- R16: `LinkedFileSyncTest::flushWritesAtOnceAndTheLinkIsFoundAgainAtStartup`,
  `DesktopLinkedFileTest::theLinkIsKeptNextToTheDatabaseAndForgotten`.
- R17: `LinkedFileUiTest::aFileWrittenByAnotherDeviceAsksBeforeMergingThenKeepsBothSides`,
  `LinkedFileSyncTest::anUnreadableFileIsRetriedThenReportedAndNeverWritten`,
  `LinkedFileSyncTest::aFileFromANewerVersionStopsAtOnce`.
- R19: `InsecurePageUiTest::aPageWithoutStorageSaysSoAboveEveryScreen`, `InsecurePageUiTest::theDayViewShowsTheBannerOnceAndNoRawError`; manual in Chromium on the built bundle: opened at
  the machine's address over plain HTTP, the banner shows on Home and on the Day view, light and dark, at 360 dp, without
  the browser's error nor the linked-file banner, and a reload starts again from the welcome (nothing kept); opened on
  `localhost`, no banner, and a reload keeps the data (no welcome again) (checked on 2026-12-21). The detection:
  `LinkedFileStateTest::anInsecurePageKeepsNothing`, `LinkedFileStateTest::aPageThatKeepsItsDataHasNoSuchState`,
  `kmp/tools/test_web_storage.py::WebStorageTest::test_plain_http_outside_localhost`,
  `test_web_storage.py::WebStorageTest::test_a_page_that_keeps_its_data`, and `packaging/docker/check-image.cjs`: the page
  opened in Chromium under a name other than `localhost` answers `insecure`, and Kairos does not try to write its data.
- R20: `InsecurePageUiTest::aRefusedStorageSaysSoAboveEveryScreen`,
  `InsecurePageUiTest::theDayViewOfARefusedStorageShowsNoRawError`, `LinkedFileStateTest::aRefusedStorageKeepsNothing`,
  `test_web_storage.py::WebStorageTest::test_a_storage_that_the_browser_refuses`, and `packaging/docker/check-image.cjs`:
  with a storage whose call is refused, the page answers `refused`, and Kairos does not try to write its data; manual in
  Chromium on the built bundle, with that same refused storage: the banner shows on Home and on the Day view, without
  the browser's error (checked on 2026-12-24). Firefox itself is not run: the checks refuse the call as it does.

### Out of scope / deferred

- Merging two databases by "Import": the import replaces; merging is the linked file's (`synchronisation.md`).
- Encrypting exports.
- Keeping data on a page served over plain HTTP (R19): the browser refuses it; a self-hosted Kairos is served over HTTPS
  or on `localhost` (`container-image.md`).

## 2. Technical solution

### Design

#### Data card (`SettingsScreen.DataCard`)

- Header: the text `data_body` reminds that the data stays on the device; on the desktop, the data folder is shown under
  it (`data_location`, from `AppServices.dataLocation`, which only `DesktopServices` fills).
- Export: `ExportCodec.encode(snapshot, version, now)` then `FileService.saveText(name)`; "Export saved." when written;
  a file error → "The file could not be read or written.". After a successful export, the date of the day goes to the
  guide's memory (`lastExport`, local to the device), **after** the file is written: the export holds no trace of it. The
  tip "Keep your data safe" does not come to someone who exported less than 90 days ago (`conseils.md`).
- Import: `FileService.openText()` → `readImportedFile` (`ui/team/ExchangeDialogs.kt`), which routes with `TeamExchangeCodec.detect` (an iCalendar file,
  recognised first by `IcsParser.isCalendar`, opens the calendar import preview with the backup `avant-import-calendrier-…`,
  `connexions-externes.md`): a package or a report opens its preview and targeted merge (`equipe-echanges.md`
  § Interface); an export follows the path below. `decode` (a message for each reason on failure) → `AlertDialog` of
  confirmation → `BackupStore.save("avant-import-YYYYMMDD-HHMM.json", current export)`; if the backup fails, an error
  message and **no import**; otherwise `replaceAll`, then "Import complete: n tasks.". Backup then replacement:
  `replaceWithBackup` (`ui/app/Replace.kt`); time stamp of the names: `fileStamp`. Since 4.0.0, the file is read by
  `decodeSynced` and its synchronisation identities are passed to the replacement: a synchronised database takes them
  over, without duplicates at the next merge (`synchronisation.md` § Précisions (étape 7)); a database that does not
  synchronise ignores them.
- Messages: the shell's snackbar (`LocalMessages`).

#### Web version

- **Database**: SQLite (sql.js 1.14.2, MIT) **in memory** in a worker (`kairos-sqljs.worker.js`, the protocol of
  SQLDelight's worker: `exec`, `begin_transaction`, `end_transaction`, `rollback_transaction`), driven by
  `WebWorkerDriver`. `webpack.config.d/sqljs.js` copies `sql-wasm.js` and `sql-wasm.wasm` next to `kairos.js`; the worker
  loads them by relative path (`importScripts`, `locateFile`).
- **Persistence** (`WebServices`, `WebLinkedStorage`): at each new state of the repository, the JSON export is written to
  the OPFS (`kairos.json`) then, if a file is linked and allowed, to that file (the same pass as the desktop's: the
  fingerprint of the last text written, kept in IndexedDB with the handle, `linkRead` before `linkWrite`), at once, with
  no delay. An OPFS write failure → state `SaveFailed` (error banner); a linked file not allowed →
  `NeedsPermission(restore = false)`. `unlink` forgets the handle (`linkForget`).
- **Start**: `KairosWeb.storageState()` first (R19: `insecure` without `window.isSecureContext` or
  `navigator.storage.getDirectory`; R20: otherwise the function is called, without writing anything, and the answer is
  `refused` when the call fails, `ok` when it succeeds), which `LinkedFileState.ofPage` turns into `InsecurePage`,
  `StorageRefused` or no state; then `navigator.storage.persist()` (limits eviction); reading the OPFS; if empty and the linked file is allowed, reading the
  file; the copy decoded (unreadable → failure to open, error screen); database opened; `replaceAll(copy or examples)`.
  If the OPFS is empty and the linked file waits for permission: state `NeedsPermission(restore = true)` and **no write**
  until the user allows it. Then the online calendar connections (ICS link) come back from their own OPFS file,
  `kairos-connections.json`, outside the copy and the export (`connexions-en-ligne.md` § Web); "À revoir" and the last
  merge from `kairos-sync.json`.
- **Page with no storage** (R19, R20): `WebLinkedStorage.start` given one of those two states sets it and never sets
  `persisting`, so `persist` writes nothing (neither `kairos.json` nor `kairos-sync.json`). `InsecurePageBanner`
  (`StorageBanner.kt`), placed by `AppShell` above the content of every destination with the other shell banners, shows
  `web_insecure_page` for `InsecurePage` and `web_storage_refused` for `StorageRefused`, in the error container with the
  `Warning` icon; `StorageBanner` shows nothing for those states, so the message is never twice on a screen.
- **Linked file** (`kairos-web.js`, File System Access API, Edge and Chrome): handle kept in IndexedDB (database
  `kairos`, store `handles`, key `linked-file`); `readwrite` permission checked (`queryPermission`) or asked
  (`requestPermission`, on a click).
  - `linkCreate`: `showSaveFilePicker` (`kairos.json` suggested), write, handle kept;
  - `linkOpen`: `showOpenFilePicker`, read, handle **pending**; `linkAdopt` keeps it after confirmation (with the write
    permission), then the data of the file replaces or merges with the browser's;
  - `linkAuthorize`: asks for the permission again; for a restoration, reads the file again, decodes it before anything
    is linked or written, and reloads it into the database, taking over its synchronisation identities.

#### Linked file of the desktop and Android

- `LinkedStorage` (`ui/app`) is the contract of the three platforms: `state`, `createFile`, `openFile` / `adoptOpened`,
  `authorize` (web), `unlink`, `overwrite`, `confirmMerge`, `cancelMerge`, `mergeNow`, `retry`; `browser` (true on the
  web: the incentive banner and the browser's texts). The merge pass, its states (`NeedsConfirmation`, `Unreadable`) and
  their triggers: `synchronisation.md` § Fichier lié and § Précisions de l'implémentation (étape 4).
- `LinkedFileSync` (`ui/app`, shared by the desktop and Android) implements `LinkedStorage` on a platform
  `LinkedFileIo` (pick a file to create or open, read, write, displayed name, kept link):
  - `changed(snapshot)` (plugged on the repository's `onChanged`) keeps the last snapshot and schedules the write
    `DEBOUNCE` = 2 s later (a burst = one write); `flush()` writes at once what is waiting (background, closing);
  - before writing, the file is read again: its fingerprint says whether it changed; if it changed, it is merged
    (`synchronisation.md`); a read or write that fails → `WriteFailed` (the next write retries);
  - the link (`SavedLink`: target, name, fingerprint) is kept by the platform at each successful write and read at
    startup.
- Desktop (`DesktopLinkedFile`): `FileDialog`; write into a temporary file of the same folder then
  `Files.move(ATOMIC_MOVE)` (falls back to `REPLACE_EXISTING` when the file system refuses the atomic move); link in
  `linked-file.json` of the data folder; `flush` when the window closes.
- Android (`AndroidLinkedFile`): `CreateDocument` / `OpenDocument` of the Storage Access Framework and
  `takePersistableUriPermission` (read and write): **no permission** in the manifest; write in mode `"wt"` (some providers
  ignore the truncation of `"w"` and leave extra bytes); name from `OpenableColumns.DISPLAY_NAME`; link in the
  application's preferences; `flush` in `onStop`.

#### Banners (`StorageBanner`)

- Data card: always (linked, not linked, to resolve). Day view: on the web, every state but `Linked`; on the desktop and
  Android, only what waits for an answer (`NeedsConfirmation`, `Unreadable`, `WriteFailed`). "Open a Kairos file" then
  "Replace" goes through `replaceWithBackup`.
- A neutral banner (`surfaceContainerHigh`) for a degradation, the error container for a failure (`SaveFailed`,
  `Unreadable`, `WriteFailed`, and `InsecurePage` and `StorageRefused` above every screen), as the charter's § Bannières
  says.
- The tips (`TipWatcher`) count a file as linked for every state but `NotLinked`, `Unsupported` and the two states of a
  page that keeps nothing (`LinkedFileState.keepsNothing`).

### Data model and migrations

None: the export format is described in § Business rules and data; the link is kept outside the database (R16).

### Interfaces

- `LinkedFileState`: `Unsupported` (no API), `NotLinked`, `Linked(name)`, `NeedsPermission(name, restore)`,
  `SaveFailed(detail)`, `WriteFailed(name)`, `NeedsConfirmation(name, summary)`, `Unreadable(name, reason)`,
  `InsecurePage` (R19), `StorageRefused` (R20); `keepsNothing` (true for those two), `LinkedFileState.ofPage(answer)`
  (the state for an answer of `storageState`, or none).
- `KairosWeb` (`kairos-web.js`, bound in `WebInterop.kt`): `opfsRead`, `opfsWrite`, `opfsBackup`, `persist`,
  `storageState` (`ok`, `insecure` or `refused`), `download`, `downloadBase64`, `pickText`, `linkSupported`,
  `linkState`, `linkCreate`, `linkOpen`, `linkAdopt`, `linkAuthorize`, `linkRead`, `linkWrite`, `linkForget`,
  `linkHashGet`, `linkHashSet`.
- Strings: `web_not_linked`, `web_unsupported`, `web_linked`, `web_restore`, `web_reauthorize`, `web_save_failed`,
  `web_insecure_page`, `web_storage_refused`, `web_link_create`, `web_link_open`, `web_authorize`, `linked_intro`,
  `linked_unlink`, `linked_write_failed`, `export_done`, `import_done`, `import_confirm_title`,
  `import_error_not_export`, `import_error_too_new`, `import_error_corrupted`, `file_error`.

### Traceability

| Req. | Code | Tests |
|------|------|-------|
| R1 | `SettingsScreen.kt` (Data card); `FileService` of each platform | manual |
| R2, R18 | `Replace.kt::replaceWithBackup`; `SettingsScreen.kt`; `StorageBanner.kt` | `ImportUiTest::importingBacksUpThenReplacesEverything`, `ImportUiTest::withoutABackupNothingIsImported` (R2); `LinkedFileUiTest::replacingWithAnOpenedFileBacksUpFirst` |
| R3 | `ExchangeDialogs.kt::readImportedFile`; `SettingsScreen.kt` | `equipe-echanges.md`, `connexions-externes.md` |
| R4 | `ExportCodec.kt::decode`; `JsonNesting.kt::isTooDeep` | `KairosRepositoryTest::importRejectsWhatIsNotAKairosExport`, `KairosRepositoryTest::importRefusesAnExportBreakingTheAppRulesAndAcceptsABom`, `KairosRepositoryTest::outOfRangeTeamSettingsAreBoundedOnImport`, `KairosRepositoryTest::importRefusesAnExportNestedTooDeep`, `LinkedFileSyncTest::aFileNestedTooDeepIsReportedAndNeverWritten`, `JsonNestingTest` |
| R5 | `ExportCodec.kt` | `KairosRepositoryTest::exportThenImportGivesBackTheSameDatabase`, `KairosRepositoryTest::theSkipNoticeSurvivesAnExportAndIsAbsentByDefault`, `KairosRepositoryTest::deletingASeriesDeletesItsExceptionsAndExportsRoundTripThem`, `LearnedDurationsRepositoryTest::theSeriesSurvivesAnExportAndIsAbsentWhenThereIsNone` |
| R6 | `ExportCodec.kt` (format 1 without team data) | `TeamIsolationTest::soloExportIsByteIdentical` |
| R7 | `ExportCodec.kt` (`MAX_TITLE`, `TaskJson.toModel`); `TeamExchangeCodec.kt` (`PackFile.toModel`, `ReportFile.toModel`); `Mappers.kt` (the task row); `KairosRepository.kt` (entry) | `KairosRepositoryTest::aTitleTooLongForTheExportIsCappedAtEntrySoTheExportStillImports`, `KairosRepositoryTest::aTitleTooLongAlreadyStoredIsCutAtReading`, `SyncCodecTest::aTitleTooLongAlreadyInAFileIsCutAtReading`, `TeamExchangeCodecTest::aTitleTooLongIsCutAtReading`, `TeamExchangeTest::aReceivedTitleTooLongIsCutSoTheExportStillOpens`, `LinkedFileSyncTest::aLinkedFileWithATitleTooLongIsMergedCut` |
| R8 to R12 | `WebServices.kt`; `kairos-web.js`; `StorageBanner.kt` | `packaging/docker/check-image.cjs` (R8); `LinkedFileUiTest::anUnreadableFileToReloadSaysWhyAndTheRestorationStillWaits` (R10); manual in Chromium, Edge or Chrome |
| R13 | `LinkedFileSync.kt`; `StorageBanner.kt`; `SettingsScreen.kt` | `LinkedFileUiTest::theDataCardOffersALinkedFileWithoutNaggingInTheDayView`, `LinkedFileUiTest::openingAFileOnADeviceWithDataOffersMergeOrReplace` |
| R14 | `LinkedFileSync.kt` (`DEBOUNCE`, `flush`); `DesktopLinkedFile.kt` | `LinkedFileSyncTest::aBurstOfChangesGivesOneWriteAfterTheDelay`, `DesktopLinkedFileTest::writesReplaceTheFileInOneMoveAndLeaveNoTemporaryFile` |
| R15 | `LinkedFileSync.kt`; `WebServices.kt` (`SaveFailed`); `StorageBanner.kt` | `LinkedFileSyncTest::aFailedWriteIsReportedThenRetried` |
| R16 | `SavedLink`; `DesktopLinkedFile.kt`; `AndroidLinkedFile.kt`; `kairos-web.js` (IndexedDB) | `LinkedFileSyncTest::flushWritesAtOnceAndTheLinkIsFoundAgainAtStartup`, `DesktopLinkedFileTest::theLinkIsKeptNextToTheDatabaseAndForgotten` |
| R17 | `LinkedFileSync.kt`; `WebServices.kt` (`pass`) | `LinkedFileUiTest::aFileWrittenByAnotherDeviceAsksBeforeMergingThenKeepsBothSides`, `LinkedFileSyncTest::anUnreadableFileIsRetriedThenReportedAndNeverWritten`, `LinkedFileSyncTest::aFileFromANewerVersionStopsAtOnce` |
| R19 | `kairos-web.js` (`storageState`); `WebInterop.kt`; `WebServices.kt` (`start`); `LinkedStorage.kt` (`InsecurePage`, `ofPage`, `keepsNothing`); `StorageBanner.kt::InsecurePageBanner`; `AppShell.kt`; `TipWatcher.kt` | `InsecurePageUiTest::aPageWithoutStorageSaysSoAboveEveryScreen`, `InsecurePageUiTest::theDayViewShowsTheBannerOnceAndNoRawError`, `LinkedFileStateTest::anInsecurePageKeepsNothing`, `LinkedFileStateTest::aPageThatKeepsItsDataHasNoSuchState`, `kmp/tools/test_web_storage.py::WebStorageTest::test_plain_http_outside_localhost`, `test_web_storage.py::WebStorageTest::test_a_page_that_keeps_its_data`; `packaging/docker/check-image.cjs`; manual in Chromium |
| R20 | `kairos-web.js` (`storageState`); `WebServices.kt` (`start`); `LinkedStorage.kt` (`StorageRefused`, `ofPage`, `keepsNothing`); `StorageBanner.kt::InsecurePageBanner`; the string `web_storage_refused` | `InsecurePageUiTest::aRefusedStorageSaysSoAboveEveryScreen`, `InsecurePageUiTest::theDayViewOfARefusedStorageShowsNoRawError`, `LinkedFileStateTest::aRefusedStorageKeepsNothing`, `test_web_storage.py::WebStorageTest::test_a_storage_that_the_browser_refuses`; `packaging/docker/check-image.cjs`; manual in Chromium |

### Decisions and pitfalls

- **The linked file is a copy in the export format, the database stays the reference** (#137): synchronising a live
  SQLite database (`-wal`, `-shm`) with Syncthing or OneDrive corrupts it or creates copies in conflict; an export written
  in one piece risks nothing.
- **A fingerprint of the content rather than a modification date**: Android's document providers do not give a reliable
  date, and a write of this device must never be taken for a change made elsewhere.
- **Nothing is written over a change made elsewhere** without a choice (owner, 2026-10-25): two devices linked to the same
  file would otherwise overwrite each other silently. Since 4.0.0 the change is merged (`synchronisation.md`).
- **No incentive banner on the desktop or Android** (owner, 2026-10-25): the data is already in a file there.
- **A JSON copy rather than a persistent SQLite in the OPFS**: SQLite's OPFS VFS needs `SharedArrayBuffer`, so COOP/COEP
  headers that GitHub Pages cannot send. The copy reuses the export format: the linked file is a valid export, which also
  opens on the desktop and Android. Cost: rewriting the whole file at each change, negligible for a personal tool.
- **A home-made sql.js worker**: SQLDelight's (`@cashapp/sqldelight-sqljs-worker`) loads `/sql-wasm.wasm` at the root of
  the site, missing under `/Kairos/app/`. Same protocol, relative paths.
- **No write while a restoration waits**: writing the examples into the OPFS would make the restoration impossible at the
  next reload. The file is therefore decoded before it is linked again (2026-12-27, #396): it was linked first, so the
  examples took the place of a file that could not be read, at the first change. Set aside: the state `Unreadable` and
  its "Overwrite", which would write these same examples.
- **The import replaces, never merges** (plan § 5.2).
- **A title too long is cut at reading, never refused** (2026-12-27): the import refused it, while a received package
  wrote it whole; the person's own exports, their linked file and the copy that the web version reads at start were then
  "unreadable", and their data locked. Kairos cuts it in the decoders (export, package, report) and in the mapper of the
  database rows (`Mappers.kt`), so nothing it shows or writes passes the limit, and an older version reads what it
  writes; the row itself is rewritten at the next change of the task. Set aside: refusing the package, which would lose
  the whole of it for one title; a migration, needless since every read of a task goes through the mapper.
- **A page with no storage is said once, above every screen** (2026-12-21, #360): the self-hoster's first visit lands on
  Home, not on the Day view, and whatever they type is lost at the next reload; a banner of the shell reaches every
  screen from startup. In the error container because it is a real failure (nothing is kept), not a degradation. It
  replaces `SaveFailed` for that case: the browser's `TypeError` said nothing useful. Detected by `isSecureContext` and the
  presence of `navigator.storage.getDirectory` rather than by the protocol: `http://localhost` is a secure context and
  keeps its data. Alternative set aside: a dialog at startup, which would pile up with the welcome dialog (a page with no
  storage is a first launch at every load).
- **A refused storage is found by calling it, and has a text of its own** (2026-12-24, #371): in a private window of
  Firefox the page is a secure context and `navigator.storage.getDirectory` exists, so the detection of R19 saw nothing,
  and the first save failed with the browser's `SecurityError` in the `SaveFailed` banner. Only the call tells; it writes
  nothing. The text of R19 would be false there (the page is served over HTTPS), hence a second state and a second text
  rather than one vague sentence for both. `SaveFailed` stays for what fails later (a full disk).
- **The depth of a file is counted on its text, before anything is parsed** (2026-12-27, #396): reading a JSON tree calls
  itself once per level, so a few thousand nested lists, even in a field that Kairos ignores, overflowed the stack. That
  error is not an `Exception`: no caller caught it, and the import stopped without a message. The limit is the one of the
  exchange contract of the suite (SKOHscripts/wip, `docs/spec/exchange-contract.md`): 32 levels, ignored fields included.
  The count is in `core`, so that its test also runs in the browser (`kmp.yml`). Set aside: catching the overflow, which
  leaves the program in an unknown state; taking the reader of the contract now, which comes with the shared exchanges
  (#318).

### Open questions

None.
