package com.skohscripts.kairos.desktop

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.skohscripts.kairos.core.model.KairosSnapshot
import com.skohscripts.kairos.core.model.RepeatTrigger
import com.skohscripts.kairos.core.engine.RecurrenceMigration
import com.skohscripts.kairos.core.model.RepeatRule
import com.skohscripts.kairos.core.model.RepeatUnit
import com.skohscripts.kairos.core.model.Settings
import com.skohscripts.kairos.core.model.Task
import com.skohscripts.kairos.core.model.TaskRecurrence
import com.skohscripts.kairos.core.model.repeatRule
import com.skohscripts.kairos.data.KairosRepository
import com.skohscripts.kairos.data.KairosStore
import com.skohscripts.kairos.ui.KairosApp
import com.skohscripts.kairos.ui.Platform
import com.skohscripts.kairos.ui.app.AppServices
import com.skohscripts.kairos.ui.app.FileService
import com.skohscripts.kairos.ui.navigation.Destination
import com.skohscripts.kairos.ui.navigation.TeamDestination
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Éditeur des récurrences (docs/spec/recurrence.md R20-R24) : le menu nomme la date de départ et enregistre la
 * règle qu'il dit ; une série que le menu ne propose plus se lit par son résumé ; « Personnaliser… » ouvre le dialogue, le résumé
 * suit les choix, la règle s'enregistre ; une règle qui a un code d'avant la 4.8 garde ce code ; le dialogue tient à 360 dp avec
 * des cibles de 48 dp. Horloge figée au mercredi 2 décembre 2026.
 */
@OptIn(ExperimentalTestApi::class)
class RecurrencePickerUiTest {
    private val now = Instant.parse("2026-12-02T08:00:00Z")
    private val clock = object : Clock {
        override fun now() = now
    }
    private val saved = Locale.getDefault()

    @BeforeTest
    fun english() = Locale.setDefault(Locale.ENGLISH)

    @AfterTest
    fun restore() = Locale.setDefault(saved)

    private fun services(
        task: Task = Task(1, "Water the plants", priority = 2, fibonacciPoints = 1, createdAt = now, updatedAt = now),
    ): AppServices = runBlocking {
        val repository = KairosRepository.open(KairosStore.open(JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)), { KairosSnapshot() }, clock)
        repository.replaceAll(
            KairosSnapshot(
                tasks = listOf(task),
                settings = Settings(taskTypes = "", holidaysFr = false),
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

    private fun ComposeUiTest.waitGone(text: String) =
        waitUntil(conditionDescription = "disparition de « $text »", timeoutMillis = 15_000) { onAllNodesWithText(text).fetchSemanticsNodes().isEmpty() }

    private fun ComposeUiTest.openMenu() {
        waitUntil(timeoutMillis = 15_000) { onAllNodesWithContentDescription("Edit").fetchSemanticsNodes().isNotEmpty() }
        onAllNodesWithContentDescription("Edit").onFirst().performClick()
        waitText("Edit task")
        openSheetSection("Dates and time")
        onNode(hasText("Repeat") and hasClickAction()).performScrollTo().performClick()
        waitUntil(timeoutMillis = 15_000) { onAllNodesWithTag("recurrence-custom").fetchSemanticsNodes().isNotEmpty() }
    }

    private fun ComposeUiTest.openCustomDialog() {
        openMenu()
        onNodeWithTag("recurrence-custom").performClick()
        waitText("Custom recurrence")
    }

    private fun ComposeUiTest.saveAndWait(services: AppServices, done: (Task) -> Boolean): Task {
        onNodeWithText("Save").performClick()
        waitUntil(timeoutMillis = 15_000) { done(services.repository.snapshot.value.tasks.single()) }
        return services.repository.snapshot.value.tasks.single()
    }

    @Test
    fun theMenuNamesTheStartDateAndEveryMonthIsOnAFixedDate() = runComposeUiTest {
        val services = services()
        setContent { KairosApp(Platform.DESKTOP, Destination.DAY, TeamDestination.BOARD) { services } }
        openMenu()
        // Sans échéance, la date de départ est le jour affiché : mercredi 2 décembre.
        onNodeWithTag("recurrence-preset-NONE").assertTextEquals("None")
        onNodeWithTag("recurrence-preset-WEEKLY").assertTextEquals("Every week (on Wednesday)")
        onNodeWithTag("recurrence-preset-MONTHLY").assertTextEquals("Every month (on day 2)")
        onNodeWithTag("recurrence-preset-YEARLY").assertTextEquals("Every year (on December 2)")
        onNodeWithTag("recurrence-custom").assertTextEquals("Customize…")
        onNodeWithTag("recurrence-preset-MONTHLY").performClick()
        waitText("Every month (on day 2)")
        // « Chaque mois (le 2) » est la règle d'une ancienne « le N du mois » : à date fixe (propriétaire, 2026-12-14).
        val task = saveAndWait(services) { it.recurrence == TaskRecurrence.CUSTOM }
        assertEquals(RecurrenceMigration.dayOfMonthRule(2).canonical(), task.repeatRule!!.copy(start = null).canonical())
    }

    @Test
    fun everyYearIsACustomRuleOnAFixedDate() = runComposeUiTest {
        val services = services()
        setContent { KairosApp(Platform.DESKTOP, Destination.DAY, TeamDestination.BOARD) { services } }
        openMenu()
        onNodeWithTag("recurrence-preset-YEARLY").performClick()
        waitText("Every year (on December 2)")
        val rule = saveAndWait(services) { it.recurrence == TaskRecurrence.CUSTOM }.repeatRule!!
        assertEquals(RepeatUnit.YEARS, rule.unit)
        assertEquals(12, rule.month)
        assertEquals(2, rule.dayOfMonth)
        assertEquals(RepeatTrigger.FIXED_DATE, rule.trigger)
    }

    @Test
    fun aSeriesTheMenuNoLongerOffersIsReadByItsSummaryAndKept() = runComposeUiTest {
        // L'ancienne « mensuelle » (une fois faite), du 15 : le menu ne la propose plus.
        val services = services(
            Task(
                1, "Pay the rent", priority = 2, fibonacciPoints = 1, deadline = LocalDate(2026, 12, 15),
                recurrence = TaskRecurrence.MONTHLY, recurrenceDayOfMonth = 15, createdAt = now, updatedAt = now,
            ),
        )
        setContent { KairosApp(Platform.DESKTOP, Destination.DAY, TeamDestination.BOARD) { services } }
        waitUntil(timeoutMillis = 15_000) { onAllNodesWithContentDescription("Edit").fetchSemanticsNodes().isNotEmpty() }
        onAllNodesWithContentDescription("Edit").onFirst().performClick()
        waitText("Edit task")
        openSheetSection("Dates and time")
        waitText("Every month, on day 15, once this one is done")
        // Enregistrée telle quelle, elle garde sa règle et son jour ; un appareil d'avant la 4.8 la relit « mensuelle » (R21, R29).
        onNodeWithText("Save").performClick()
        waitGone("Edit task")
        val task = services.repository.snapshot.value.tasks.single()
        assertEquals(RepeatRule(RepeatUnit.MONTHS, dayOfMonth = 15, moveBack = false), task.repeatRule!!.copy(start = null).canonical())
        assertEquals(TaskRecurrence.MONTHLY to 15, RecurrenceMigration.legacyTask(task).let { it.recurrence to it.recurrenceDayOfMonth })
    }

    @Test
    fun everyTwoWeeksOnTuesdayAndFridayIsSavedAsACustomRule() = runComposeUiTest {
        val services = services()
        setContent { KairosApp(Platform.DESKTOP, Destination.DAY, TeamDestination.BOARD) { services } }
        openCustomDialog()
        // Sans échéance, la règle part d'aujourd'hui : chaque semaine, le mercredi.
        onNodeWithTag("recurrence-summary").assertTextEquals("Every week, on Wednesday")
        onNodeWithTag("recurrence-interval").performTextReplacement("2")
        onNodeWithTag("recurrence-day-1").performClick()
        onNodeWithTag("recurrence-day-4").performClick()
        onNodeWithTag("recurrence-day-2").performClick()
        onNodeWithTag("recurrence-summary").assertTextEquals("Every 2 weeks, on Tuesday and Friday")
        onNodeWithTag("recurrence-ok").performClick()
        waitText("Every 2 weeks, on Tuesday and Friday")
        onNodeWithText("Save").performClick()
        waitUntil(timeoutMillis = 15_000) { services.repository.snapshot.value.tasks.single().recurrence == TaskRecurrence.CUSTOM }
        assertEquals(
            "rrule:FREQ=WEEKLY;INTERVAL=2;BYDAY=TU,FR;X-KAIROS-FROM=20261202;X-KAIROS-TRIGGER=DONE",
            services.repository.snapshot.value.tasks.single().recurrenceRule,
        )
    }

    @Test
    fun everyDayFromTheDialogIsStoredAsItsRule() = runComposeUiTest {
        val services = services()
        setContent { KairosApp(Platform.DESKTOP, Destination.DAY, TeamDestination.BOARD) { services } }
        openCustomDialog()
        onNodeWithTag("recurrence-unit").performClick()
        waitText("Days")
        onNodeWithText("Days").performClick()
        onNodeWithTag("recurrence-summary").assertTextEquals("Every day")
        onNodeWithTag("recurrence-ok").performClick()
        waitText("Every day")
        onNodeWithText("Save").performClick()
        waitUntil(timeoutMillis = 15_000) { services.repository.snapshot.value.tasks.single().recurrence == TaskRecurrence.CUSTOM }
        assertEquals(RepeatRule(RepeatUnit.DAYS), services.repository.snapshot.value.tasks.single().repeatRule!!.copy(start = null).canonical())
    }

    /**
     * Fenêtre de 360 dp de large (densité 1 ; haute, pour que la ligne de la tâche soit composée sous les cartes du jour) : le
     * dialogue tient dans la fenêtre, puces et lignes font 48 dp.
     */
    @Test
    fun theDialogFitsA360dpWindow() = runDesktopComposeUiTest(360, 2400) {
        val services = services()
        setContent { KairosApp(Platform.DESKTOP, Destination.DAY, TeamDestination.BOARD) { services } }
        openCustomDialog()
        for (tag in listOf("recurrence-interval", "recurrence-unit", "recurrence-summary", "recurrence-ok") + (0..6).map { "recurrence-day-$it" }) {
            val b = onNodeWithTag(tag).getUnclippedBoundsInRoot()
            assertTrue(b.left >= 0.dp && b.right <= 360.dp, "$tag hors de la fenêtre de 360 dp : $b")
        }
        // L'aire tactile compte, pas la hauteur dessinée (docs/spec/accessibilite.md) : une puce de 32 dp se touche sur 48 dp.
        for (day in 0..6) onNodeWithTag("recurrence-day-$day").assertTouchHeightIsEqualTo(48.dp)
        val never = onNode(hasText("Never") and hasClickAction()).getUnclippedBoundsInRoot()
        assertTrue(never.bottom - never.top >= 48.dp, "ligne « Never » : ${never.bottom - never.top}")
    }
}
