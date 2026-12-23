# Notes: free capture before "To process"

_Role: write an idea down without deciding yet whether it is a task, then turn it into a task, edit it, archive it,
bring it back or delete it. Files covered: `kmp/core/src/commonMain/kotlin/com/skohscripts/kairos/core/notes/NoteConversion.kt`,
`kmp/data/src/commonMain/kotlin/com/skohscripts/kairos/data/KairosRepository.kt` (`createNote`, `editNote`,
`convertNote`, `archiveNote`, `unarchiveNote`, `deleteNote`), `Kairos.sq` (`insertNote`, `updateNote`, `deleteNote`),
`kmp/ui/src/commonMain/kotlin/com/skohscripts/kairos/ui/notes/NotesScreen.kt`. The `Note` model is described by
`modele-donnees.md`, the navigation entry by `navigation-theme.md`, the images and the voice notes of a note by
`notes-images.md` and `notes-vocales.md`, the GTD header of the screen by `methode-gtd.md`. Tests:
`NoteConversionTest.kt`, `KairosRepositoryTest.kt`, `M4ScreensUiTest.kt`, `NotesUiTest.kt`._

Status: implemented in milestone M4; bringing an archived note back implemented on 2026-12-23, for 4.10.0. Ticket: #376.

## 1. Business need

### Problem and goal

The capture of the Day view creates a **task**: a title, to qualify later. The first step of GTD is wider: an idea, a
reminder, a "we should…" that is not a task yet. Asking for a task title at that moment forces a decision too early,
and it slows the capture down. Notes take anything, at once, and ask for nothing else.

A note that was archived could not come back: a tap on the wrong button, or a change of mind, left it out of reach for
good (#376). Since 4.10.0 an archived note returns to the waiting notes, right after the tap or later.

### Users and roles

- **The user of Kairos**, on Android, the desktop and the web: the only role. Notes belong to the personal space; the
  Team space has none (`equipe.md`).

### Requirements

- **R1.** When the user opens Notes, Kairos shows, before the notes, one capture field of several lines and the button
  "Capture", and asks for nothing else: no priority, points, deadline or project.
- **R2.** When the user presses "Capture", or Ctrl+Enter (Cmd+Enter on a Mac) in the field, Kairos stores the text as
  a note, without the blank characters around it, empties the field and keeps the cursor in it. With nothing to
  capture, it stores nothing.
- **R3.** When Kairos runs on the desktop or on the web, the hint next to "Capture" names the shortcut ("Ctrl+Enter
  captures. Nothing else to decide now: you will process it later."); on Android it names no shortcut.
- **R4.** When notes are waiting, Kairos lists them under "Notes (N)", the most recently captured first; when none is,
  it says "Nothing waiting."
- **R5.** When the user presses "→ Task" on a waiting note, Kairos creates a task that lands in "To process" of the
  Day view, archives the note, links it to the task and says "Task created: “<title>”."
- **R6.** When a note becomes a task, the title is its first line that is not blank, without the blank characters
  around it, and the description is everything that follows, as written, less the blank lines at both ends. Nothing is
  lost and nothing is invented.
- **R7.** When the user presses "Edit" on a waiting note, Kairos opens a dialog on the text of the note, with the
  cursor at its end; "Save" stores the new text and keeps the note where it is.
- **R8.** When the user presses "Archive" on a waiting note, Kairos moves it to "Processed / archived" and says "Note
  archived." with the action "Undo", which puts the note back among the waiting notes.
- **R9.** When the user presses the delete button of a waiting note, Kairos asks "Delete this note?"; on "Delete" the
  note is gone for good, with its images and its voice notes; on "Cancel" nothing changes.
- **R10.** When at least one note is archived, Kairos shows the section "Processed / archived (N)" under the waiting
  notes, folded; unfolded, it lists the archived notes, the most recently captured first, in a muted colour.
- **R11.** When an archived note is linked to a task that still exists, its row offers "→ see the created task",
  which opens the Day view on today.
- **R12.** When an archived note has no task, because it was archived without follow-up or because its task has been
  deleted since, its row offers "Unarchive": the note goes back among the waiting notes, at its place by date of
  capture, and Kairos says "Note back in the list."

### Business rules and data

- **A note** is a text, a state (waiting or archived), the task it became if any, the date of its capture and the date
  of its last change. It may also hold up to four images and four voice notes (`notes-images.md`, `notes-vocales.md`),
  and may be made of those alone.
- **A note can wait for ever**: nothing reminds the user of it. Notes also serve as the "someday/maybe" list of GTD
  (`methode-gtd.md`).
- **Title of the task**: 200 characters at most. A longer first line is cut at 200 for the title, and the whole line
  then comes first in the description, followed by an empty line when a description follows.
- **Archived, never deleted on its own**: turning a note into a task archives it, and so does "Archive". Only "Delete"
  removes a note.
- **A note linked to a living task stays archived**: the task now carries its content, and the task sheet shows the
  images and the voice notes of the note through that link (`notes-images.md`). Bringing the note back would break
  the link, or invite a second task for the same idea. To take a conversion back, delete the task, then unarchive the
  note.
- **Unarchiving forgets a dead link**: a note whose task was deleted comes back as a plain waiting note.
- **Other ways in**: text or a link shared from another Android application (`partage-android.md`), "Make it a note"
  of an interruption (`derangements.md`) and the "Voice note" tile (`notes-vocales.md`) create ordinary notes.

### Errors and edge cases

- **Nothing to capture** (no text, image or voice note): "Capture" and the shortcut store nothing; the cursor stays in
  the field.
- **A recording is in progress**: the capture waits for the user to stop it (`notes-vocales.md`).
- **A note without text** (images or voice notes only): "→ Task" is inactive, and the row says "Add some text to turn
  it into a task" (`notes-images.md`).
- **A note of one line**: the task has an empty description.
- **Edit with nothing left** (no text, image or voice note): "Save" is inactive; the note is never saved empty.
- **The note changed elsewhere before the action lands** (another device after a synchronisation, or two quick taps):
  converting a note that is gone or already archived, unarchiving a note that is waiting or whose task exists, and
  "Undo" on a note deleted since all do nothing, without a message.
- **The task of an archived note sits in the Team space**: it still exists, so the note keeps its link.
- **"Unarchive" while "Note archived." is still on screen**: the note comes back at once; the message stays until
  its time is up, its "Undo" then does nothing, and "Note back in the list." follows it, since the shell shows its
  messages one after the other (`navigation-theme.md`).

### Non-functional requirements

- **Accessibility**: every button has a 48 dp target; "→ Task" is read "Turn into a task (it lands in “To
  process”)"; "Notes (N)" and "Processed / archived (N)" are headings, and the second one says whether it is folded
  (`accessibilite.md`).
- **Narrow screens**: the buttons of a row wrap; nothing overflows at 360 dp.
- **Languages**: every text in the six languages (`i18n.md`).
- **Offline**: nothing here uses the network.

### Success criteria

- R1, R3, R4: on the desktop, Notes opens on the capture field with "Capture" and the hint that names Ctrl+Enter, and
  says "Nothing waiting." (`NotesUiTest.kt::theCaptureComesFirstAndNamesItsShortcutOnTheDesktop`); on Android the
  hint names no shortcut (`NotesUiTest.kt::onAndroidTheHintNamesNoShortcut`).
- R2: a blank text is refused, and "  Idée \n\n  - détail  " is stored without the blanks around it
  (`KairosRepositoryTest.kt::notesAreCapturedEditedConvertedArchivedAndDeleted`); "Capture" empties the field
  (`NotesUiTest.kt::theCaptureComesFirstAndNamesItsShortcutOnTheDesktop`).
- R4: two notes captured one after the other are listed the latest first
  (`NotesUiTest.kt::waitingNotesAreListedTheLatestFirst`).
- R5: capturing "Call the plumber / about the leak" then "→ Task" creates the task "Call the plumber", description
  "about the leak", archives the note and links it to the task (`M4ScreensUiTest.kt::noteIsCapturedThenTurnedIntoATask`,
  `KairosRepositoryTest.kt::notesAreCapturedEditedConvertedArchivedAndDeleted`).
- R6: a note of one line gives an empty description; the blank lines at both ends go, the rest is kept as written
  (`NoteConversionTest.kt::first_non_blank_line_is_the_title_rest_is_the_description`); a first line of 250 characters
  gives a title of 200 and comes whole in the description
  (`NoteConversionTest.kt::long_first_line_is_kept_whole_in_the_description`).
- R7: "Edit" shows the text of the note, and "Save" stores the new one (`NotesUiTest.kt::aNoteIsEditedInItsDialog`); a
  blank text keeps the old one (`KairosRepositoryTest.kt::notesAreCapturedEditedConvertedArchivedAndDeleted`).
- R8: "Archive" says "Note archived.", and "Undo" puts the note back among the waiting notes
  (`NotesUiTest.kt::archivingSaysSoAndUndoBringsTheNoteBack`).
- R9: "Cancel" keeps the note, "Delete" removes it (`NotesUiTest.kt::aNoteIsDeletedOnlyAfterConfirmation`).
- R10, R12: an archived note sits in the folded section; unfolded, "Unarchive" puts it back among the waiting notes
  and says so (`NotesUiTest.kt::anArchivedNoteIsUnarchivedFromTheFoldedSection`).
- R11: the link opens the Day view, where the task waits in "To process"
  (`NotesUiTest.kt::theLinkOfAConvertedNoteOpensTheDayView`).
- R11, R12: a note turned into a task offers "→ see the created task" and no "Unarchive"; once the task is deleted,
  it offers "Unarchive" and no link (`NotesUiTest.kt::aConvertedNoteKeepsItsLinkUntilItsTaskIsDeleted`); in the
  store, a note whose task exists stays archived, and a note brought back is waiting, without a link, with a new date
  of change (`KairosRepositoryTest.kt::anArchivedNoteComesBackUnlessItsTaskStillExists`).

### Out of scope / deferred

- Priority, points, deadline or project on a note: set after the conversion, on the task.
- Search, filters, another order than "latest first", a reminder for a note left waiting.
- "Undo" on "Task created": the task may already be qualified or timed by then. Delete the task, then unarchive the
  note.
- Opening the task itself from "→ see the created task": the link opens the Day view, where a new task sits at the
  top, in "To process".

## 2. Technical solution

### Design

- **Rule of the conversion**, `NoteConversion.fields(body)`: a pair of title and description (R6); a blank body gives
  `("", "")`. Pure, in `core`.
- **Store**, `KairosRepository`: `createNote` trims the text and refuses a note with no text, image or voice note;
  `editNote` does the same and keeps state and link; `convertNote` works on a waiting note only, inserts the task
  (`newTask`, "To process") and archives the note with `convertedTaskId` in **one** transaction, and returns the task's
  identifier (`null` when the note is gone, already archived or has no title); `archiveNote`; `unarchiveNote` returns
  whether the note came back, and does nothing unless the note is archived and no task of the store, personal or team,
  has its `convertedTaskId`; `deleteNote` removes the note with its images and voice notes. Every write stamps
  `updated_at`, which the synchronisation reads (`synchronisation.md`).
- **Screen**, `NotesScreen(services, onOpenTasks)`: a `LazyColumn` of 840 dp at most. It reads
  `repository.personalSnapshot` for the notes (the personal view, `equipe.md` § Espaces et filtre central) and
  `repository.snapshot` for the tasks that a link may point to, since a task may have moved to the Team space.
  - Capture in a card (`surfaceContainerLow`), `onPreviewKeyEvent` for Ctrl/Cmd+Enter; hint `notes_capture_hint`, or
    `notes_capture_hint_touch` when `LocalPlatform` is `ANDROID`.
  - A waiting note: "→ Task" as the main button of the row, "Edit" and "Archive" as text buttons, delete as an icon
    button. Messages go to the snackbar of the shell: `LocalMessages` for "Task created" and "Note back in the list",
    `LocalUndoMessages` for "Note archived" with "Undo" (`action_revert`), whose action runs in `LocalShellScope`: the
    snackbar may play it after the user has left Notes.
  - "Processed / archived": a clickable heading with a chevron, whose state is kept (`rememberSaveable`); each row has
    either "→ see the created task" (`onOpenTasks`, the Day view of today) or "Unarchive".

### Data model and migrations

No change in 4.10.0: unarchiving writes the state `open` and an empty `converted_task_id` with `updateNote`, both
already in the table `note` (`modele-donnees.md`). The export and the synchronisation carry them as before.

### Interfaces

- `KairosRepository.unarchiveNote(noteId: Long): Boolean`.
- Strings, in the six languages: `notes_unarchive`, `notes_archived`, `notes_unarchived`; "Undo" is `action_revert`.

### Traceability

| Req. | Code | Tests |
|------|------|-------|
| R1, R3 | `NotesScreen.kt` (`NoteCapture`) | `NotesUiTest.kt::theCaptureComesFirstAndNamesItsShortcutOnTheDesktop`, `NotesUiTest.kt::onAndroidTheHintNamesNoShortcut` |
| R2 | `NotesScreen.kt` (`NoteCapture`); `KairosRepository.kt::createNote` | `KairosRepositoryTest.kt::notesAreCapturedEditedConvertedArchivedAndDeleted`, `NotesUiTest.kt::theCaptureComesFirstAndNamesItsShortcutOnTheDesktop` |
| R4 | `NotesScreen.kt::NotesScreen` | `NotesUiTest.kt::theCaptureComesFirstAndNamesItsShortcutOnTheDesktop`, `NotesUiTest.kt::waitingNotesAreListedTheLatestFirst` |
| R5 | `KairosRepository.kt::convertNote`; `NotesScreen.kt::NotesScreen` | `M4ScreensUiTest.kt::noteIsCapturedThenTurnedIntoATask`, `KairosRepositoryTest.kt::notesAreCapturedEditedConvertedArchivedAndDeleted` |
| R6 | `NoteConversion.kt::NoteConversion` | `NoteConversionTest.kt::first_non_blank_line_is_the_title_rest_is_the_description`, `NoteConversionTest.kt::long_first_line_is_kept_whole_in_the_description` |
| R7 | `KairosRepository.kt::editNote`; `NotesScreen.kt::NotesScreen` | `NotesUiTest.kt::aNoteIsEditedInItsDialog`, `KairosRepositoryTest.kt::notesAreCapturedEditedConvertedArchivedAndDeleted` |
| R8 | `KairosRepository.kt::archiveNote`, `KairosRepository.kt::unarchiveNote`; `NotesScreen.kt::NotesScreen` | `NotesUiTest.kt::archivingSaysSoAndUndoBringsTheNoteBack` |
| R9 | `KairosRepository.kt::deleteNote`; `NotesScreen.kt::NotesScreen` | `NotesUiTest.kt::aNoteIsDeletedOnlyAfterConfirmation` |
| R10 | `NotesScreen.kt::NotesScreen` | `NotesUiTest.kt::anArchivedNoteIsUnarchivedFromTheFoldedSection` |
| R11 | `NotesScreen.kt::NotesScreen` | `NotesUiTest.kt::aConvertedNoteKeepsItsLinkUntilItsTaskIsDeleted`, `NotesUiTest.kt::theLinkOfAConvertedNoteOpensTheDayView` |
| R12 | `KairosRepository.kt::unarchiveNote`; `NotesScreen.kt::NotesScreen` | `NotesUiTest.kt::anArchivedNoteIsUnarchivedFromTheFoldedSection`, `NotesUiTest.kt::aConvertedNoteKeepsItsLinkUntilItsTaskIsDeleted`, `KairosRepositoryTest.kt::anArchivedNoteComesBackUnlessItsTaskStillExists` |

### Decisions and pitfalls

- **An archived note comes back two ways** (2026-12-23, #376, the owner announced it for 4.10): "Undo" in the message
  that follows "Archive", for the tap on the wrong button, and "Unarchive" in "Processed / archived", for the change
  of mind. Rejected: the button alone, which leaves a mistaken tap looking like a deletion, since archiving said
  nothing until then; and "Undo" alone, which is gone after about ten seconds.
- **No "Unarchive" while the task exists** (2026-12-23): see "A note linked to a living task stays archived".
  Rejected: bringing the note back and keeping the link, which leaves a waiting note that "→ Task" would turn into a
  second task; and bringing it back without the link, which takes its images and voice notes away from the task sheet.
- **"→ see the created task" only while the task exists** (2026-12-23): the link used to stay after the task was
  deleted, and opened a Day view without it. The row now offers "Unarchive" instead.
- **The task is looked up in the whole store, not in the personal view** (2026-12-23): a task moved to the Team space
  is absent from the personal view, and its note would have looked free to come back.
- **Back at its place, not on top** (2026-12-23): the waiting notes are ordered by date of capture, which unarchiving
  does not change. A message says where the note went, because the top of the list may be off the screen.
- **A note born from a share on Android** (4.6.0, `partage-android.md`): sharing a text or a link to Kairos creates an
  ordinary note with `createNote`, without opening the application: the title given by the other application, then
  the text.
- **A note born from an interruption** (4.5.0, `derangements.md`): "Make it a note" of the panel creates an ordinary
  note, in the same transaction as the interruption; "Undo" removes it.
- **Neither text nor image when editing: nothing changes** (4.6.0, `notes-images.md`; before, "an empty text keeps
  the old one"). A voice note counts like an image (`notes-vocales.md`). Saving an empty note would leave a blank one
  that cannot become a task; a note made of images alone is allowed, and "→ Task" stays inactive on it until it has
  text.
- **The link opens the Day view**, not the task itself: a new task is in "To process", at the top of the screen.
- **Format** (2026-12-23): this spec was in the older French format; it is rewritten whole in the format of the suite
  with this change, as `CLAUDE.md` asks, and its tests now cite their requirement.

### Open questions

None.
