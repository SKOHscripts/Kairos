package com.skohscripts.kairos.desktop

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runComposeUiTest
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.skohscripts.kairos.audio.OpusCodec
import com.skohscripts.kairos.core.model.KairosSnapshot
import com.skohscripts.kairos.core.notes.EncodedAudio
import com.skohscripts.kairos.data.KairosRepository
import com.skohscripts.kairos.data.KairosStore
import com.skohscripts.kairos.ui.KairosApp
import com.skohscripts.kairos.ui.Platform
import com.skohscripts.kairos.ui.app.AppServices
import com.skohscripts.kairos.ui.app.FileService
import com.skohscripts.kairos.ui.navigation.Destination
import com.skohscripts.kairos.ui.navigation.TeamDestination
import com.skohscripts.kairos.ui.notes.VoicePlayer
import com.skohscripts.kairos.ui.notes.VoiceRecording
import com.skohscripts.kairos.ui.notes.VoiceService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import java.util.Locale
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Notes vocales à l'écran (docs/spec/notes-vocales.md § Critères de succès) : enregistrement, attente, lecteur, retrait, note
 * faite d'une note vocale seule, lien de la fiche. Micro simulé (un flux Opus réel de 3 s), lecture simulée.
 */
@OptIn(ExperimentalTestApi::class)
class VoiceNotesUiTest {
    private val clock = object : Clock {
        var now = Instant.parse("2026-11-30T07:00:00Z")
        override fun now() = now
    }
    private val saved = Locale.getDefault()

    @BeforeTest
    fun english() = Locale.setDefault(Locale.ENGLISH)

    @AfterTest
    fun restore() = Locale.setDefault(saved)

    private val take: EncodedAudio = checkNotNull(
        OpusCodec.encode(ShortArray(3 * 48_000) { i -> (6_000 * sin(2 * PI * 220 * i / 48_000)).roundToInt().toShort() }),
    )

    /** Un micro qui « enregistre » 12 s et rend [take] ; un lecteur qui ne joue rien mais suit play/pause. */
    private val microphone = object : VoiceService {
        override val canRecord = true
        override suspend fun record(): VoiceRecording = object : VoiceRecording {
            override val elapsedMs = MutableStateFlow(12_000L)
            override val level = MutableStateFlow(0.4f)
            override val ended = MutableStateFlow(false)
            override suspend fun stop() = take
            override fun cancel() = Unit
        }

        override fun player(data: String, durationMs: Long): VoicePlayer = object : VoicePlayer {
            override val durationMs = durationMs
            override val positionMs = MutableStateFlow(0L)
            override val playing = MutableStateFlow(false)
            override fun play() { playing.value = true }
            override fun pause() { playing.value = false }
            override fun seek(ms: Long) { positionMs.value = ms }
            override fun release() = Unit
        }
    }

    private fun services(): AppServices = runBlocking {
        val repository = KairosRepository.open(KairosStore.open(JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)), { KairosSnapshot() }, clock)
        val files = object : FileService {
            override suspend fun saveText(suggestedName: String, text: String) = false
            override suspend fun openText(): String? = null
        }
        AppServices(repository, files, { _, _ -> }, clock = clock, voice = microphone)
    }

    private fun ComposeUiTest.waitText(text: String, substring: Boolean = false) =
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().isNotEmpty() }

    private fun ComposeUiTest.waitDescription(text: String) =
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithContentDescription(text).fetchSemanticsNodes().isNotEmpty() }

    @Test
    fun aRecordingWaitsPlaysAndMakesANoteWithoutText() = runComposeUiTest {
        val services = services()
        val repository = services.repository
        setContent { KairosApp(Platform.DESKTOP, Destination.NOTES, TeamDestination.BOARD) { services } }
        waitText("Nothing waiting.")
        onNodeWithContentDescription("Record a voice note").performClick()
        waitText("0:12 / 2:00")
        // Pendant l'enregistrement, le micro est inactif : un seul à la fois.
        onNodeWithContentDescription("Record a voice note").assertIsNotEnabled()
        onNodeWithText("Stop").performClick()
        waitDescription("Play voice note 1")
        onNodeWithText("0:00 / 0:03").assertExists()
        onNodeWithContentDescription("Play voice note 1").performClick()
        waitDescription("Pause")
        onNodeWithContentDescription("Pause").performClick()
        // Une deuxième, retirée avant de capturer.
        onNodeWithContentDescription("Record a voice note").performClick()
        waitText("Stop")
        onNodeWithText("Stop").performClick()
        waitDescription("Play voice note 2")
        onAllNodesWithContentDescription("Remove the voice note").onFirst().performClick()
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithContentDescription("Play voice note 2").fetchSemanticsNodes().isEmpty() }
        onNodeWithText("Capture").performClick()
        waitUntil(timeoutMillis = 5_000) { repository.snapshot.value.notes.isNotEmpty() }
        val note = repository.snapshot.value.notes.single()
        assertEquals("", note.body)
        assertEquals(listOf(3_000L), repository.snapshot.value.noteAudios.filter { it.noteId == note.id }.map { it.durationMs })
        waitText("Add some text to turn it into a task")
        onNodeWithText("→ Task").assertIsNotEnabled()
        waitDescription("Play voice note 1")
    }

    @Test
    fun cancellingKeepsNothing() = runComposeUiTest {
        val services = services()
        setContent { KairosApp(Platform.DESKTOP, Destination.NOTES, TeamDestination.BOARD) { services } }
        waitText("Nothing waiting.")
        onNodeWithContentDescription("Record a voice note").performClick()
        waitText("0:12 / 2:00")
        onNodeWithText("Cancel").performClick()
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText("0:12 / 2:00").fetchSemanticsNodes().isEmpty() }
        assertEquals(0, onAllNodesWithContentDescription("Play voice note 1").fetchSemanticsNodes().size)
    }

    @Test
    fun theTaskSheetLinksToTheVoiceNotesOfItsNote() = runComposeUiTest {
        val services = services()
        val repository = services.repository
        runBlocking {
            repository.createNote("Call the garage", audios = listOf(take, take))
            val id = checkNotNull(repository.convertNote(repository.snapshot.value.notes.single().id))
            repository.setPriority(id, 2)
            repository.setPoints(id, 3)
            repository.setTaskType(id, "Development")
        }
        setContent { KairosApp(Platform.DESKTOP, Destination.DAY, TeamDestination.BOARD) { services } }
        waitText("Call the garage", substring = true)
        onAllNodesWithContentDescription("Edit").onFirst().performClick()
        waitText("Edit task")
        waitText("Voice notes of the original note (2)")
        onNodeWithText("Voice notes of the original note (2)").performScrollTo().performClick()
        waitDescription("Play voice note 2")
    }
}
