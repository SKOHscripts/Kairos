package com.skohscripts.kairos.desktop

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.runComposeUiTest
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.skohscripts.kairos.core.model.KairosSnapshot
import com.skohscripts.kairos.data.KairosRepository
import com.skohscripts.kairos.data.KairosStore
import com.skohscripts.kairos.ui.KairosApp
import com.skohscripts.kairos.ui.Platform
import com.skohscripts.kairos.ui.app.AppServices
import com.skohscripts.kairos.ui.app.BackupStore
import com.skohscripts.kairos.ui.app.FileService
import com.skohscripts.kairos.ui.navigation.Destination
import com.skohscripts.kairos.ui.settings.SettingsCategory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Le bandeau d'un `.msi` d'avant la 4.12.0 que Kairos n'a pas pu rendre inoffensif (docs/spec/windows-data.md). */
@OptIn(ExperimentalTestApi::class)
class OldInstallerUiTest {
    private val saved = Locale.getDefault()

    @BeforeTest
    fun english() = Locale.setDefault(Locale.ENGLISH)

    @AfterTest
    fun restore() = Locale.setDefault(saved)

    private val warning = "An older Kairos is still installed on this computer: removing it would delete your tasks. " +
        "Before you remove it, install the .msi of version 4.12.0 or later over it."

    private fun ComposeUiTest.count(text: String) = onAllNodesWithText(text).fetchSemanticsNodes().size

    private fun ComposeUiTest.waitText(text: String) =
        waitUntil(conditionDescription = text, timeoutMillis = 10_000) { count(text) > 0 }

    /** windows-data R8: nothing as long as nothing failed, then the banner once above every screen. */
    @Test
    fun aDangerousOldVersionSaysSoAboveEveryScreen() = runComposeUiTest {
        val dangerous = MutableStateFlow(false)
        val services = runBlocking {
            val repo = KairosRepository.open(KairosStore.open(JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)), { KairosSnapshot() })
            val files = object : FileService {
                override suspend fun saveText(suggestedName: String, text: String) = true
                override suspend fun openText(): String? = null
            }
            AppServices(repo, files, BackupStore { _, _ -> }, oldInstaller = dangerous)
        }
        setContent { KairosApp(Platform.DESKTOP, Destination.DAY) { services } }
        waitText("Capture")
        assertEquals(0, count(warning))
        dangerous.value = true
        waitText(warning)
        assertEquals(1, count(warning))
        openSettings(SettingsCategory.DATA)
        waitText("Export")
        assertEquals(1, count(warning))
    }
}
