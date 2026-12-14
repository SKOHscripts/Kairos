package com.skohscripts.kairos.desktop

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.skohscripts.kairos.core.model.KairosSnapshot
import com.skohscripts.kairos.core.model.ResumeNote
import com.skohscripts.kairos.core.model.Settings
import com.skohscripts.kairos.core.model.Task
import com.skohscripts.kairos.core.model.TaskStatus
import com.skohscripts.kairos.core.model.WorkSession
import com.skohscripts.kairos.data.KairosRepository
import com.skohscripts.kairos.data.KairosStore
import com.skohscripts.kairos.ui.KairosApp
import com.skohscripts.kairos.ui.Platform
import com.skohscripts.kairos.ui.app.AppServices
import com.skohscripts.kairos.ui.app.FileService
import com.skohscripts.kairos.ui.chrono.ResumeNoteTags
import com.skohscripts.kairos.ui.navigation.Destination
import com.skohscripts.kairos.ui.navigation.TeamDestination
import com.skohscripts.kairos.ui.settings.SettingsCategory
import kotlinx.coroutines.runBlocking
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * Pauses au bon moment (docs/spec/pauses-pomodoro.md § Critères de succès) : la note « Pour reprendre » s'écrit depuis
 * « En ce moment » et s'y réaffiche ; « Fait » au bout d'une séquence au seuil propose la pause ; « Sources scientifiques »
 * de la carte « Alertes du chrono » ouvre les sources. Horloge figée au mardi 24 novembre 2026, 10 h (UTC).
 */
@OptIn(ExperimentalTestApi::class)
class PomodoroBreaksUiTest {
    private var now = Instant.parse("2026-11-24T10:00:00Z")
    private val clock = object : Clock {
        override fun now() = now
    }
    private val saved = Locale.getDefault()

    @BeforeTest
    fun english() = Locale.setDefault(Locale.ENGLISH)

    @AfterTest
    fun restore() = Locale.setDefault(saved)

    private fun services(sessions: List<WorkSession> = emptyList()): AppServices = runBlocking {
        val repository = KairosRepository.open(KairosStore.open(JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)), { KairosSnapshot() }, clock)
        repository.replaceAll(
            KairosSnapshot(
                tasks = listOf(
                    Task(1, "Write the report", description = "Sections 1 to 4.", priority = 0, fibonacciPoints = 3, estimatedMinutes = 120, createdAt = now - 3.days, updatedAt = now - 3.days),
                    Task(2, "Answer the mail", priority = 1, fibonacciPoints = 1, estimatedMinutes = 15, createdAt = now - 3.days, updatedAt = now - 3.days),
                ),
                workSessions = sessions,
                settings = Settings(taskTypes = "", pomodoroFocusMinutes = 50),
            ),
        )
        val files = object : FileService {
            override suspend fun saveText(suggestedName: String, text: String) = false
            override suspend fun openText(): String? = null
        }
        AppServices(repository, files, { _, _ -> }, clock = clock)
    }

    private fun ComposeUiTest.waitText(text: String) =
        waitUntil(conditionDescription = "texte « $text »", timeoutMillis = 15_000) { onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

    private fun ComposeUiTest.waitTag(tag: String) =
        waitUntil(conditionDescription = "repère « $tag »", timeoutMillis = 15_000) { onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }

    @Test
    fun theResumeNoteIsWrittenFromTheRunningCardAndShownAgain() = runComposeUiTest {
        val services = services()
        runBlocking { services.repository.startTimer(1) }
        setContent { Box(Modifier.width(1200.dp).height(1600.dp)) { KairosApp(Platform.DESKTOP, Destination.DAY, TeamDestination.BOARD) { services } } }
        waitText("Resume note")
        onNodeWithText("Resume note").performScrollTo().performClick()
        waitTag(ResumeNoteTags.FIELD)
        onNodeWithTag(ResumeNoteTags.FIELD).performTextInput("check figure 3")
        onNodeWithTag(ResumeNoteTags.SAVE).performClick()
        // En tête de la description, au-dessus du texte existant ; réaffichée sous le titre de la carte.
        waitUntil(timeoutMillis = 15_000) { services.repository.snapshot.value.tasks.first { it.id == 1L }.description.startsWith(ResumeNote.MARK) }
        assertEquals("↪ check figure 3\n\nSections 1 to 4.", services.repository.snapshot.value.tasks.first { it.id == 1L }.description)
        waitTag(ResumeNoteTags.SHOWN)
        onNodeWithTag(ResumeNoteTags.SHOWN, useUnmergedTree = true).assertTextEquals("To resume: check figure 3")
    }

    @Test
    fun doneAfterALongStretchSuggestsABreakAndClearsTheNote() = runComposeUiTest {
        // 30 min sur « Answer the mail », 2 min d'écart, puis 25 min sur le rapport : 55 min d'affilée, seuil à 50.
        val earlier = WorkSession(1, 2, now - 57.minutes, now - 27.minutes, now - 57.minutes)
        val services = services(listOf(earlier))
        runBlocking {
            services.repository.setResumeNote(1, "check figure 3")
            now -= 25.minutes
            services.repository.startTimer(1)
            now += 25.minutes
        }
        setContent { Box(Modifier.width(1200.dp).height(1600.dp)) { KairosApp(Platform.DESKTOP, Destination.DAY, TeamDestination.BOARD) { services } } }
        // « Fait, suivante » : la session se ferme sur une tâche faite, le chrono passe à la suivante.
        waitTag("done-next")
        onNodeWithTag("done-next").performScrollTo().performClick()
        waitText("Write the report · 55 min in a row: a good moment for a break.")
        val task = services.repository.snapshot.value.tasks.first { it.id == 1L }
        assertEquals(TaskStatus.DONE, task.status)
        // Faite, la tâche n'a plus de note pour reprendre.
        assertEquals("Sections 1 to 4.", task.description)
    }

    @Test
    fun theTimerAlertsCardOpensThePomodoroSources() = runComposeUiTest {
        val services = services()
        setContent { Box(Modifier.width(1200.dp).height(1600.dp)) { KairosApp(Platform.DESKTOP, Destination.DAY, TeamDestination.BOARD) { services } } }
        openSettings(SettingsCategory.TRACKING)
        waitText("Scientific sources")
        onNodeWithText("Scientific sources").performScrollTo().performClick()
        waitTag("pomodoro-sources")
    }
}
