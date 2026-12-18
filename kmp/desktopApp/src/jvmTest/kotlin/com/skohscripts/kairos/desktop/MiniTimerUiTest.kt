package com.skohscripts.kairos.desktop

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.assertTouchWidthIsEqualTo
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.skohscripts.kairos.core.model.KairosSnapshot
import com.skohscripts.kairos.core.model.Settings
import com.skohscripts.kairos.core.model.Task
import com.skohscripts.kairos.data.KairosRepository
import com.skohscripts.kairos.data.KairosStore
import com.skohscripts.kairos.ui.ExternalAction
import com.skohscripts.kairos.ui.KairosApp
import com.skohscripts.kairos.ui.KairosSettingsTheme
import com.skohscripts.kairos.ui.Platform
import com.skohscripts.kairos.ui.app.AppServices
import com.skohscripts.kairos.ui.app.FileService
import com.skohscripts.kairos.ui.app.MiniTimerService
import com.skohscripts.kairos.ui.chrono.MiniTimer
import com.skohscripts.kairos.ui.chrono.MiniTimerTags
import com.skohscripts.kairos.ui.chrono.ResumeNoteTags
import com.skohscripts.kairos.ui.chrono.rememberMiniTimerTask
import com.skohscripts.kairos.ui.navigation.Destination
import com.skohscripts.kairos.ui.navigation.TeamDestination
import kotlinx.coroutines.runBlocking
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * Chrono visible (docs/spec/chrono-visible.md § Success criteria) : la règle d'affichage de la mini-fenêtre, son contenu
 * (temps vivant, dépassement), la note pour reprendre, ses cinq boutons de 48 dp, « Mini-fenêtre » dans « En ce moment » et « Dérangé » venu de
 * l'extérieur. Horloge figée au mardi 24 novembre 2026, 10 h (UTC).
 */
@OptIn(ExperimentalTestApi::class)
class MiniTimerUiTest {
    private var now = Instant.parse("2026-11-24T10:00:00Z")
    private val clock = object : Clock {
        override fun now() = now
    }
    private val saved = Locale.getDefault()

    @BeforeTest
    fun english() = Locale.setDefault(Locale.ENGLISH)

    @AfterTest
    fun restore() = Locale.setDefault(saved)

    private fun services(miniTimer: MiniTimerService? = null): AppServices = runBlocking {
        val repository = KairosRepository.open(KairosStore.open(JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)), { KairosSnapshot() }, clock)
        repository.replaceAll(
            KairosSnapshot(
                tasks = listOf(Task(1, "Write the report", priority = 0, fibonacciPoints = 3, estimatedMinutes = 30, createdAt = now - 3.days, updatedAt = now - 3.days)),
                settings = Settings(taskTypes = ""),
            ),
        )
        val files = object : FileService {
            override suspend fun saveText(suggestedName: String, text: String) = false
            override suspend fun openText(): String? = null
        }
        AppServices(repository, files, { _, _ -> }, clock = clock, miniTimer = miniTimer)
    }

    private fun ComposeUiTest.waitTag(tag: String) =
        waitUntil(conditionDescription = "repère « $tag »", timeoutMillis = 15_000) { onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }

    /** chrono-visible R1, R6: the mini window shows only while a timer runs and Kairos is minimised, and its transitions. */
    @Test
    fun theWindowShowsOnlyWhileATimerRunsAndKairosIsMinimised() {
        val visible = MiniTimerWindowState.Companion::visible
        assertTrue(visible(true, true, false, false, true), "réduit avec un chrono : ouverture automatique")
        assertFalse(visible(true, true, false, false, false), "ouverture automatique coupée, rien demandé")
        assertTrue(visible(true, true, false, true, false), "demandée par le bouton malgré le réglage coupé")
        assertFalse(visible(false, true, false, true, true), "sans chrono, jamais")
        assertFalse(visible(true, false, false, true, true), "Kairos au premier plan, jamais")
        assertFalse(visible(true, true, true, true, true), "fermée jusqu'à la prochaine réduction")
        val state = MiniTimerWindowState()
        state.requested = true
        state.closed = true
        state.minimized()
        assertFalse(state.closed, "une nouvelle réduction oublie la fermeture")
        assertTrue(state.requested)
        state.restored()
        assertFalse(state.requested, "revenir à Kairos consomme la demande")
    }

    /** chrono-visible R2, R3, R7, R8: live time, estimate, overrun pill, resume note, and the five 48 dp buttons that act. */
    @Test
    fun theCardCountsTheTimeTurnsRedPastTheEstimateAndItsButtonsAct() = runComposeUiTest {
        val services = services()
        runBlocking { services.repository.startTimer(1) }
        now += 20.minutes
        var interruption = 0
        var back = 0
        var closed = 0
        var note = 0
        runBlocking { services.repository.setResumeNote(1, "check figure 3") }
        setContent {
            KairosSettingsTheme(services, Platform.DESKTOP) {
                val task = rememberMiniTimerTask(services)
                if (task != null) {
                    MiniTimer(
                        task,
                        clock,
                        onStop = { runBlocking { services.repository.stopTimer() } },
                        onInterruption = { interruption++ },
                        onBack = { back++ },
                        onClose = { closed++ },
                        onNote = { note++ },
                    )
                }
            }
        }
        waitTag(MiniTimerTags.TIME)
        onNodeWithText("Write the report").assertExists()
        onNodeWithTag(MiniTimerTags.TIME, useUnmergedTree = true).assertTextEquals("20 min")
        assertTrue(onAllNodesWithTag(MiniTimerTags.OVER, useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
        // La note pour reprendre s'affiche sous le titre (docs/spec/pauses-pomodoro.md).
        onNodeWithTag(ResumeNoteTags.SHOWN, useUnmergedTree = true).assertTextEquals("To resume: check figure 3")
        // Cinq boutons, chacun d'au moins 48 dp (docs/spec/accessibilite.md).
        for (label in listOf("Stop the timer", "Interrupted", "Resume note", "Back to Kairos", "Close the mini window")) {
            onNode(hasContentDescription(label) and hasClickAction()).assertTouchWidthIsEqualTo(48.dp).assertTouchHeightIsEqualTo(48.dp)
        }
        onNodeWithContentDescription("Interrupted").performClick()
        onNodeWithContentDescription("Resume note").performClick()
        onNodeWithContentDescription("Back to Kairos").performClick()
        onNodeWithContentDescription("Close the mini window").performClick()
        assertEquals(listOf(1, 1, 1, 1), listOf(interruption, note, back, closed))
        // Au-delà de l'estimation (30 min), le temps passe dans la pastille d'erreur.
        now += 15.minutes
        waitTag(MiniTimerTags.OVER)
        onNodeWithContentDescription("Stop the timer").performClick()
        waitUntil(timeoutMillis = 15_000) { services.repository.snapshot.value.workSessions.all { it.endedAt != null } }
        waitUntil(timeoutMillis = 15_000) { onAllNodesWithTag(MiniTimerTags.TIME, useUnmergedTree = true).fetchSemanticsNodes().isEmpty() }
    }

    /** chrono-visible R5: "Mini window" on the "Right now" card calls the desktop's mini window service. */
    @Test
    fun theNowCardOpensTheMiniWindowOnlyWhereThePlatformHasOne() = runComposeUiTest {
        var opened = 0
        val services = services(MiniTimerService { opened++ })
        runBlocking { services.repository.startTimer(1) }
        setContent { Box(Modifier.width(1200.dp).height(1600.dp)) { KairosApp(Platform.DESKTOP, Destination.DAY, TeamDestination.BOARD) { services } } }
        waitUntil(timeoutMillis = 15_000) { onAllNodesWithText("Mini window").fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText("Mini window").performScrollTo().performClick()
        assertEquals(1, opened)
    }

    /** chrono-visible R5, R17: without a mini window service, neither the button nor the setting shows. */
    @Test
    fun withoutAMiniWindowTheButtonAndTheSettingAreHidden() = runComposeUiTest {
        val services = services()
        runBlocking { services.repository.startTimer(1) }
        setContent { Box(Modifier.width(1200.dp).height(1600.dp)) { KairosApp(Platform.DESKTOP, Destination.DAY, TeamDestination.BOARD) { services } } }
        waitTag("interrupted")
        assertTrue(onAllNodesWithText("Mini window").fetchSemanticsNodes().isEmpty())
        assertTrue(onAllNodesWithContentDescription("Mini window").fetchSemanticsNodes().isEmpty())
    }

    /** chrono-visible R13: "Interrupted" asked from outside opens the Day view with its dialog, once. */
    @Test
    fun interruptedFromOutsideOpensTheDialogOnTheDayView() = runComposeUiTest {
        val services = services()
        runBlocking { services.repository.startTimer(1) }
        var action by mutableStateOf<ExternalAction?>(null)
        setContent {
            Box(Modifier.width(1200.dp).height(1600.dp)) {
                KairosApp(Platform.DESKTOP, Destination.WEEK, TeamDestination.BOARD, externalAction = action, onExternalActionHandled = { action = null }) { services }
            }
        }
        waitUntil(timeoutMillis = 15_000) { onAllNodesWithText("Recap").fetchSemanticsNodes().isNotEmpty() }
        assertTrue(onAllNodesWithTag("interruption-dialog", useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
        action = ExternalAction.INTERRUPTION
        waitTag("interruption-dialog")
        waitUntil(timeoutMillis = 15_000) { action == null }
        onNodeWithTag("interruption-5", useUnmergedTree = true).performClick()
        waitUntil(timeoutMillis = 15_000) { services.repository.snapshot.value.interruptions.singleOrNull()?.minutes == 5 }
    }
}
