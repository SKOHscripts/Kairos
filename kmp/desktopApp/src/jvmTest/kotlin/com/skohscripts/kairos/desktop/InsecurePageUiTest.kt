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
import com.skohscripts.kairos.ui.app.LinkedFileState
import com.skohscripts.kairos.ui.app.LinkedStorage
import com.skohscripts.kairos.ui.app.OpenedFile
import com.skohscripts.kairos.ui.navigation.Destination
import com.skohscripts.kairos.ui.settings.SettingsCategory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Version web servie sans stockage privé (docs/spec/export-import.md R19, issue #360). */
@OptIn(ExperimentalTestApi::class)
class InsecurePageUiTest {
    private val saved = Locale.getDefault()

    @BeforeTest
    fun english() = Locale.setDefault(Locale.ENGLISH)

    @AfterTest
    fun restore() = Locale.setDefault(saved)

    /** Le stockage de la version web sur une page en HTTP simple : aucune action ne doit y mener. */
    private class InsecureStorage : LinkedStorage {
        override val state = MutableStateFlow<LinkedFileState>(LinkedFileState.InsecurePage)
        override val browser = true
        override suspend fun createFile() = error("no storage")
        override suspend fun openFile(): OpenedFile? = error("no storage")
        override suspend fun adoptOpened(merge: Boolean) = error("no storage")
        override suspend fun unlink() = error("no storage")
        override suspend fun overwrite() = error("no storage")
        override suspend fun confirmMerge() = error("no storage")
        override suspend fun cancelMerge() = error("no storage")
        override suspend fun mergeNow() = error("no storage")
        override suspend fun retry() = error("no storage")
    }

    private val notKept = "your browser keeps nothing here"

    private fun ComposeUiTest.count(text: String) = onAllNodesWithText(text, substring = true).fetchSemanticsNodes().size

    private fun ComposeUiTest.waitText(text: String) =
        waitUntil(conditionDescription = text, timeoutMillis = 10_000) { count(text) > 0 }

    private fun services() = runBlocking {
        val repo = KairosRepository.open(KairosStore.open(JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)), { KairosSnapshot() })
        val files = object : FileService {
            override suspend fun saveText(suggestedName: String, text: String) = true
            override suspend fun openText(): String? = null
        }
        AppServices(repo, files, BackupStore { _, _ -> error("no storage") }, linkedStorage = InsecureStorage())
    }

    /** export-import R19: the banner shows from startup on Home, then once in the Data card, without the linked-file banner. */
    @Test
    fun aPageWithoutStorageSaysSoAboveEveryScreen() = runComposeUiTest {
        val services = services()
        setContent { KairosApp(Platform.WEB, Destination.HOME) { services } }
        waitText(notKept)
        assertEquals(1, count(notKept))
        openSettings(SettingsCategory.DATA)
        waitText("Export")
        assertEquals(1, count(notKept))
        assertEquals(0, count("Create a file"))
    }

    /** export-import R19: in the Day view, the same banner once, and neither the linked-file banner nor the browser's raw error. */
    @Test
    fun theDayViewShowsTheBannerOnceAndNoRawError() = runComposeUiTest {
        val services = services()
        setContent { KairosApp(Platform.WEB, Destination.DAY) { services } }
        waitText("Capture")
        assertEquals(1, count(notKept))
        assertEquals(0, count("Create a file"))
        assertEquals(0, count("Saving in the browser failed"))
    }
}
