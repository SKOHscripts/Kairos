package com.skohscripts.kairos.desktop

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runComposeUiTest
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.skohscripts.kairos.core.KairosBuild
import com.skohscripts.kairos.core.model.KairosSnapshot
import com.skohscripts.kairos.data.ExportCodec
import com.skohscripts.kairos.data.KairosRepository
import com.skohscripts.kairos.data.KairosStore
import com.skohscripts.kairos.ui.KairosApp
import com.skohscripts.kairos.ui.Platform
import com.skohscripts.kairos.ui.app.AppServices
import com.skohscripts.kairos.ui.app.BackupStore
import com.skohscripts.kairos.ui.app.FileService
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
import kotlin.time.Instant

/** « Importer » de la carte Données (docs/spec/export-import.md R2) : la sauvegarde d'abord, et rien sans elle. */
@OptIn(ExperimentalTestApi::class)
class ImportUiTest {
    private val now = Instant.parse("2026-10-25T08:00:00Z")
    private val clock = object : Clock {
        override fun now() = now
    }
    private val saved = Locale.getDefault()

    @BeforeTest
    fun english() = Locale.setDefault(Locale.ENGLISH)

    @AfterTest
    fun restore() = Locale.setDefault(saved)

    private fun repository(vararg titles: String) = runBlocking {
        KairosRepository.open(KairosStore.open(JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)), { KairosSnapshot() }, clock).also { repo ->
            titles.forEach { repo.createTask(it) }
        }
    }

    /** L'export d'un autre appareil, que le sélecteur de fichier rend. */
    private fun export(vararg titles: String) = ExportCodec.encode(repository(*titles).snapshot.value, KairosBuild.VERSION_NAME, now)

    private fun services(repo: KairosRepository, picked: String, backups: BackupStore): AppServices {
        val files = object : FileService {
            override suspend fun saveText(suggestedName: String, text: String) = true
            override suspend fun openText(): String? = picked
        }
        return AppServices(repo, files, backups, clock = clock)
    }

    private fun ComposeUiTest.waitText(text: String) =
        waitUntil(conditionDescription = text, timeoutMillis = 10_000) { onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

    private fun ComposeUiTest.confirmImport() {
        openSettings(SettingsCategory.DATA)
        waitText("Import")
        onNodeWithText("Import").performScrollTo().performClick()
        waitText("Replace all data?")
        onAllNodesWithText("Replace").onLast().performClick()
    }

    /** export-import R2: on yes, the current data is backed up first, then everything is replaced and Kairos says how much. */
    @Test
    fun importingBacksUpThenReplacesEverything() = runComposeUiTest {
        val repo = repository("Kept here")
        val backups = mutableMapOf<String, String>()
        val services = services(repo, export("From elsewhere", "And another"), BackupStore { name, text -> backups[name] = text })
        setContent { KairosApp(Platform.DESKTOP, Destination.DAY, TeamDestination.BOARD) { services } }
        confirmImport()
        waitText("Import complete: 2 tasks.")
        assertEquals(setOf("From elsewhere", "And another"), repo.snapshot.value.tasks.map { it.title }.toSet())
        val backup = backups.entries.single { it.key.startsWith("avant-import-") }.value
        assertEquals(listOf("Kept here"), ExportCodec.decode(backup).tasks.map { it.title })
    }

    /** export-import R2: when the backup fails, Kairos says so and imports nothing. */
    @Test
    fun withoutABackupNothingIsImported() = runComposeUiTest {
        val repo = repository("Kept here")
        val services = services(repo, export("From elsewhere", "And another"), BackupStore { _, _ -> error("disk full") })
        setContent { KairosApp(Platform.DESKTOP, Destination.DAY, TeamDestination.BOARD) { services } }
        confirmImport()
        waitText("The file could not be read or written.")
        assertEquals(listOf("Kept here"), repo.snapshot.value.tasks.map { it.title })
        assertEquals(0, onAllNodesWithText("Import complete", substring = true).fetchSemanticsNodes().size)
    }
}
