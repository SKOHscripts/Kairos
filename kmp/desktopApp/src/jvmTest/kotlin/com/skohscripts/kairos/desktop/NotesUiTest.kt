package com.skohscripts.kairos.desktop

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.skohscripts.kairos.core.model.KairosSnapshot
import com.skohscripts.kairos.core.model.NoteStatus
import com.skohscripts.kairos.data.KairosRepository
import com.skohscripts.kairos.data.KairosStore
import com.skohscripts.kairos.ui.KairosApp
import com.skohscripts.kairos.ui.Platform
import com.skohscripts.kairos.ui.app.AppServices
import com.skohscripts.kairos.ui.app.FileService
import com.skohscripts.kairos.ui.navigation.Destination
import com.skohscripts.kairos.ui.navigation.TeamDestination
import kotlinx.coroutines.runBlocking
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * L'écran Notes de bout en bout (docs/spec/notes-capture.md) : capture, ordre, modification, archivage et retour d'une note
 * archivée, suppression. Base SQLite en mémoire, horloge réglable (mardi 29 septembre 2026, 7 h UTC), interface en anglais.
 */
@OptIn(ExperimentalTestApi::class)
class NotesUiTest {
    private val clock = object : Clock {
        var now = Instant.parse("2026-09-29T07:00:00Z")
        override fun now() = now
    }
    private val saved = Locale.getDefault()

    @BeforeTest
    fun english() = Locale.setDefault(Locale.ENGLISH)

    @AfterTest
    fun restore() = Locale.setDefault(saved)

    private fun services(): AppServices = runBlocking {
        val repository = KairosRepository.open(KairosStore.open(JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)), { KairosSnapshot() }, clock)
        val files = object : FileService {
            override suspend fun saveText(suggestedName: String, text: String) = false
            override suspend fun openText(): String? = null
        }
        AppServices(repository, files, { _, _ -> }, clock = clock)
    }

    /** Une note capturée, une minute après la précédente : l'ordre de la liste suit la date de capture. */
    private fun AppServices.note(body: String): Long = runBlocking {
        // `clock` seul désignerait celle des services, qui ne se règle pas.
        this@NotesUiTest.clock.now += 1.minutes
        repository.createNote(body)
        repository.snapshot.value.notes.single { it.body == body }.id
    }

    private fun ComposeUiTest.waitText(text: String, substring: Boolean = false) =
        waitUntil(conditionDescription = "« $text » à l'écran", timeoutMillis = 15_000) {
            onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().isNotEmpty()
        }

    private fun ComposeUiTest.waitGone(text: String, substring: Boolean = false) =
        waitUntil(conditionDescription = "« $text » disparu", timeoutMillis = 15_000) {
            onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().isEmpty()
        }

    private fun ComposeUiTest.absent(text: String, substring: Boolean = false) =
        assertTrue(onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().isEmpty(), "« $text » ne devrait pas être à l'écran")

    private fun ComposeUiTest.openNotes(services: AppServices) {
        setContent { KairosApp(Platform.DESKTOP, Destination.NOTES, TeamDestination.BOARD) { services } }
        waitText("Capture")
    }

    private fun AppServices.status(id: Long) = repository.snapshot.value.notes.single { it.id == id }.status

    /** notes-capture R1, R2, R3, R4: Notes opens on the capture field, whose hint names the shortcut; a capture empties the field. */
    @Test
    fun theCaptureComesFirstAndNamesItsShortcutOnTheDesktop() = runComposeUiTest {
        val services = services()
        openNotes(services)
        onNodeWithText("Ctrl+Enter captures. Nothing else to decide now: you will process it later.").assertExists()
        onNodeWithText("Notes (0)").assertExists()
        onNodeWithText("Nothing waiting.").assertExists()

        onNode(hasSetTextAction() and hasText("Note")).performTextInput("  Buy stamps  ")
        onNodeWithText("Capture").performClick()
        waitUntil(timeoutMillis = 15_000) { services.repository.snapshot.value.notes.isNotEmpty() }
        assertEquals("Buy stamps", services.repository.snapshot.value.notes.single().body)
        waitText("Notes (1)")
        absent("Nothing waiting.")
        // Le champ est vide : le texte ne reste que dans la ligne de la note.
        assertTrue(onAllNodes(hasSetTextAction() and hasText("Buy stamps", substring = true)).fetchSemanticsNodes().isEmpty())
        onNodeWithText("Buy stamps").assertExists()
    }

    /** notes-capture R3: on Android the hint names no shortcut. */
    @Test
    fun onAndroidTheHintNamesNoShortcut() = runComposeUiTest {
        val services = services()
        setContent { Box(Modifier.width(360.dp).height(1400.dp)) { KairosApp(Platform.ANDROID, Destination.NOTES, TeamDestination.BOARD) { services } } }
        waitText("Capture")
        onNodeWithText("Nothing else to decide now: you will process it later.").assertExists()
        absent("Ctrl+Enter", substring = true)
    }

    /** notes-capture R4: the waiting notes are listed the most recently captured first. */
    @Test
    fun waitingNotesAreListedTheLatestFirst() = runComposeUiTest {
        val services = services()
        services.note("First idea")
        services.note("Second idea")
        openNotes(services)
        waitText("Notes (2)")
        val first = onNodeWithText("First idea").fetchSemanticsNode().boundsInRoot.top
        val second = onNodeWithText("Second idea").fetchSemanticsNode().boundsInRoot.top
        assertTrue(second < first, "la note la plus récente d'abord : $second < $first")
    }

    /** notes-capture R7: "Edit" opens a dialog on the text of the note, and "Save" stores the new text. */
    @Test
    fun aNoteIsEditedInItsDialog() = runComposeUiTest {
        val services = services()
        val id = services.note("Draft")
        openNotes(services)
        onNodeWithText("Edit").performClick()
        waitText("Edit the note")
        onNode(hasSetTextAction() and hasText("Draft")).performTextReplacement("Final text")
        onNodeWithText("Save").performClick()
        waitUntil(timeoutMillis = 15_000) { services.repository.snapshot.value.notes.single().body == "Final text" }
        assertEquals(NoteStatus.OPEN, services.status(id))
        waitText("Final text")
    }

    /** notes-capture R8: "Archive" says so, and "Undo" puts the note back among the waiting notes. */
    @Test
    fun archivingSaysSoAndUndoBringsTheNoteBack() = runComposeUiTest {
        val services = services()
        val id = services.note("Call back the school")
        openNotes(services)
        onNodeWithText("Archive").performClick()
        waitUntil(timeoutMillis = 15_000) { services.status(id) == NoteStatus.ARCHIVED }
        waitText("Note archived.")
        waitText("Notes (0)")
        onNodeWithText("Undo").performClick()
        waitUntil(timeoutMillis = 15_000) { services.status(id) == NoteStatus.OPEN }
        waitText("Notes (1)")
        absent("Processed / archived", substring = true)
    }

    /** notes-capture R10, R12: an archived note sits in the folded section, and "Unarchive" puts it back and says so. */
    @Test
    fun anArchivedNoteIsUnarchivedFromTheFoldedSection() = runComposeUiTest {
        val services = services()
        val id = services.note("Read about spaced repetition")
        runBlocking { services.repository.archiveNote(id) }
        openNotes(services)
        onNodeWithText("Nothing waiting.").assertExists()
        // Repliée : ni la note, ni son bouton.
        onNodeWithText("Processed / archived (1)").assertExists()
        absent("Read about spaced repetition")
        absent("Unarchive")
        onNodeWithText("Processed / archived (1)").performClick()
        waitText("Unarchive")
        onNodeWithText("Read about spaced repetition").assertExists()
        absent("→ see the created task")
        onNodeWithText("Unarchive").performClick()
        waitUntil(timeoutMillis = 15_000) { services.status(id) == NoteStatus.OPEN }
        waitText("Note back in the list.")
        waitText("Notes (1)")
        waitGone("Processed / archived", substring = true)
        onNodeWithText("Archive").assertExists()
    }

    /** notes-capture R11, R12: a note turned into a task keeps its link, and offers "Unarchive" only once the task is deleted. */
    @Test
    fun aConvertedNoteKeepsItsLinkUntilItsTaskIsDeleted() = runComposeUiTest {
        val services = services()
        val id = services.note("Plan the trip\nbook the train")
        val taskId = runBlocking { services.repository.convertNote(id)!! }
        openNotes(services)
        onNodeWithText("Processed / archived (1)").performClick()
        waitText("→ see the created task")
        absent("Unarchive")

        runBlocking { services.repository.deleteTask(taskId) }
        waitText("Unarchive")
        absent("→ see the created task")
        onNodeWithText("Unarchive").performClick()
        waitUntil(timeoutMillis = 15_000) { services.status(id) == NoteStatus.OPEN }
        assertEquals(null, services.repository.snapshot.value.notes.single().convertedTaskId)
        // De nouveau convertible.
        waitText("→ Task")
    }

    /** notes-capture R11: "→ see the created task" opens the Day view, where the task waits in "To process". */
    @Test
    fun theLinkOfAConvertedNoteOpensTheDayView() = runComposeUiTest {
        val services = services()
        val id = services.note("Plan the trip")
        runBlocking { services.repository.convertNote(id) }
        openNotes(services)
        onNodeWithText("Processed / archived (1)").performClick()
        waitText("→ see the created task")
        onNodeWithText("→ see the created task").performClick()
        // La vue Jour a sa propre capture : c'est la section des notes archivées qui prouve qu'on a quitté Notes.
        waitGone("Processed / archived", substring = true)
        waitText("To process", substring = true)
        onNodeWithText("Plan the trip").assertExists()
    }

    /** notes-capture R9: a note is deleted only after "Delete this note?" is confirmed. */
    @Test
    fun aNoteIsDeletedOnlyAfterConfirmation() = runComposeUiTest {
        val services = services()
        services.note("Old idea")
        openNotes(services)
        onNodeWithContentDescription("Delete").performClick()
        waitText("Delete this note?")
        onNodeWithText("Cancel").performClick()
        waitGone("Delete this note?")
        assertEquals(1, services.repository.snapshot.value.notes.size)

        onNodeWithContentDescription("Delete").performClick()
        waitText("Delete this note?")
        onNodeWithText("Delete").performClick()
        waitUntil(timeoutMillis = 15_000) { services.repository.snapshot.value.notes.isEmpty() }
        waitText("Nothing waiting.")
    }
}
