package com.skohscripts.kairos.desktop

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.skohscripts.kairos.core.model.KairosSnapshot
import com.skohscripts.kairos.core.model.Task
import com.skohscripts.kairos.core.model.TaskStatus
import com.skohscripts.kairos.core.model.TimeBlock
import com.skohscripts.kairos.core.model.WorkSession
import com.skohscripts.kairos.data.KairosRepository
import com.skohscripts.kairos.data.KairosStore
import com.skohscripts.kairos.ui.KairosApp
import com.skohscripts.kairos.ui.Platform
import com.skohscripts.kairos.ui.app.AppServices
import com.skohscripts.kairos.ui.app.FileService
import com.skohscripts.kairos.ui.navigation.Destination
import com.skohscripts.kairos.ui.navigation.TeamDestination
import com.skohscripts.kairos.ui.recap.PeriodTags
import com.skohscripts.kairos.core.model.Settings
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Mode « Période » du Bilan (docs/spec/bilan.md § Mode « Période ») : 7 et 30 derniers jours, aujourd'hui compris, plage
 * choisie au sélecteur, choix retenu dans les réglages, page à 360 dp. Horloge figée au jeudi 5 novembre 2026.
 */
@OptIn(ExperimentalTestApi::class)
class RecapPeriodUiTest {
    private val now = Instant.parse("2026-11-05T10:00:00Z")
    private val clock = object : Clock {
        override fun now() = now
    }
    private val saved = Locale.getDefault()
    private var copied: String? = null
    private val clipboard = object : ClipboardManager {
        override fun getText(): AnnotatedString? = copied?.let(::AnnotatedString)
        override fun setText(annotatedString: AnnotatedString) {
            copied = annotatedString.text
        }
    }

    @BeforeTest
    fun english() = Locale.setDefault(Locale.ENGLISH)

    @AfterTest
    fun restore() = Locale.setDefault(saved)

    private fun at(text: String) = Instant.parse(text)

    private fun services(recapPeriod: String? = null): AppServices = runBlocking {
        val repository = KairosRepository.open(KairosStore.open(JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)), { KairosSnapshot() }, clock)
        repository.replaceAll(
            KairosSnapshot(
                tasks = listOf(
                    Task(1, "Quarterly report", projectTag = "Finance", status = TaskStatus.DONE, fibonacciPoints = 5, createdAt = now, updatedAt = at("2026-11-03T12:00:00Z")),
                    Task(3, "Old audit", status = TaskStatus.DONE, fibonacciPoints = 2, createdAt = now, updatedAt = at("2026-10-20T12:00:00Z")),
                ),
                workSessions = listOf(WorkSession(1, 1, at("2026-11-03T12:00:00Z"), at("2026-11-03T13:30:00Z"), now)),
                settings = Settings(recapPeriod = recapPeriod),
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

    private fun ComposeUiTest.openPeriod(services: AppServices, width: Int = 1200) {
        setContent {
            CompositionLocalProvider(LocalClipboardManager provides clipboard) {
                Box(Modifier.width(width.dp).height(1600.dp)) { KairosApp(Platform.DESKTOP, Destination.WEEK, TeamDestination.BOARD) { services } }
            }
        }
        waitText("Week recap")
        onNodeWithText("Period").performClick()
        waitText("Period recap")
    }

    @Test
    fun theRollingPeriodsEndTodayAndTheChoiceIsKept() = runComposeUiTest {
        val services = services()
        openPeriod(services)
        onNodeWithTag(PeriodTags.RANGE).assertExists()
        waitText("From Oct 30 to Nov 5")
        waitText("Recap · Last 7 days")
        onNodeWithText("1 · 5 pts").assertExists()
        onNodeWithText("Copy the recap").performClick()
        waitUntil(timeoutMillis = 15_000) { copied != null }
        assertTrue(copied!!.startsWith("Recap · Last 7 days · from Oct 30 to Nov 5\n"), copied)
        // 30 derniers jours : l'audit du 20 octobre entre dans le bilan, et le choix est retenu.
        onNodeWithTag(PeriodTags.MONTH).performClick()
        waitUntil(timeoutMillis = 15_000) { services.repository.snapshot.value.settings.recapPeriod == "30" }
        waitText("From Oct 7 to Nov 5")
        waitText("2 · 7 pts")
        waitText("Recap · Last 30 days")
        // Retour au choix par défaut : rien n'est écrit.
        onNodeWithTag(PeriodTags.WEEK).performClick()
        waitUntil(timeoutMillis = 15_000) { services.repository.snapshot.value.settings.recapPeriod == null }
        waitText("From Oct 30 to Nov 5")
        // Quitter « Période » ouvre la semaine courante.
        onNodeWithText("Week").performClick()
        waitText("Week recap")
    }

    @Test
    fun aCustomRangeIsPickedThenKept() = runComposeUiTest {
        val services = services()
        openPeriod(services)
        onNodeWithTag(PeriodTags.CUSTOM).performClick()
        waitUntil(timeoutMillis = 15_000) { onAllNodesWithTag(PeriodTags.PICKER).fetchSemanticsNodes().isNotEmpty() }
        // « Annuler » garde la période affichée.
        onNodeWithText("Cancel").performClick()
        waitUntil(timeoutMillis = 15_000) { onAllNodesWithTag(PeriodTags.PICKER).fetchSemanticsNodes().isEmpty() }
        assertNull(services.repository.snapshot.value.settings.recapPeriod)
        // Le sélecteur est prérempli de la plage affichée : « OK » la fixe.
        onNodeWithTag(PeriodTags.CUSTOM).performClick()
        waitUntil(timeoutMillis = 15_000) { onAllNodesWithTag(PeriodTags.PICKER).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText("OK").performClick()
        waitUntil(timeoutMillis = 15_000) { services.repository.snapshot.value.settings.recapPeriod == "2026-10-30/2026-11-05" }
        waitText("Recap · from Oct 30 to Nov 5")
    }

    @Test
    fun aPastChosenRangeOpensItsDetails() = runComposeUiTest {
        openPeriod(services("2026-10-01/2026-10-31"))
        waitText("From Oct 1 to Oct 31")
        // Plage passée : le bilan est l'objet, le détail s'ouvre seul.
        waitText("Done (1)")
        onAllNodesWithText("Old audit").onFirst().assertExists()
        assertEquals(0, onAllNodesWithText("Quarterly report").fetchSemanticsNodes().size)
    }

    @Test
    fun thePageFitsAt360dp() = runComposeUiTest {
        openPeriod(services(), 360)
        for (tag in listOf(PeriodTags.WEEK, PeriodTags.MONTH, PeriodTags.CUSTOM, PeriodTags.RANGE)) {
            onAllNodesWithTag(tag).fetchSemanticsNodes().forEach { node ->
                assertTrue(node.boundsInRoot.right <= 360f * density.density + 0.5f, "« $tag » hors de la fenêtre de 360 dp : ${node.boundsInRoot}")
            }
        }
    }
}
