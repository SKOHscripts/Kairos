package com.skohscripts.kairos.desktop

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.runComposeUiTest
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.skohscripts.kairos.core.model.KairosSnapshot
import com.skohscripts.kairos.core.model.TaskSpace
import com.skohscripts.kairos.data.KairosRepository
import com.skohscripts.kairos.data.KairosStore
import com.skohscripts.kairos.ui.KairosApp
import com.skohscripts.kairos.ui.Platform
import com.skohscripts.kairos.ui.app.AppServices
import com.skohscripts.kairos.ui.app.CalDavAccount
import com.skohscripts.kairos.ui.app.CalDavSignIn
import com.skohscripts.kairos.ui.app.DefaultOnlineConnections
import com.skohscripts.kairos.ui.app.FileService
import com.skohscripts.kairos.ui.app.HttpFetcher
import com.skohscripts.kairos.ui.app.HttpRequest
import com.skohscripts.kairos.ui.app.HttpResponse
import com.skohscripts.kairos.ui.app.SecretLevel
import com.skohscripts.kairos.ui.app.SecretStore
import com.skohscripts.kairos.ui.app.TaskListsResult
import com.skohscripts.kairos.ui.navigation.Destination
import com.skohscripts.kairos.ui.navigation.TeamDestination
import com.skohscripts.kairos.ui.settings.SettingsCategory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Boîte de réception de tâches CalDAV, de bout en bout dans la carte « Connexions en ligne » (docs/spec/taches-caldav.md) :
 * l'entrée du menu, le texte avant activation, le compte, la liste, l'aperçu, l'ajout, la ligne et son retrait. Le serveur est
 * simulé : il exige `alice` / `secret` et sert une liste « To do » de deux tâches ouvertes et une terminée. Données inventées.
 */
@OptIn(ExperimentalTestApi::class)
class TaskInboxUiTest {
    private val saved = Locale.getDefault()

    @BeforeTest
    fun english() = Locale.setDefault(Locale.ENGLISH)

    @AfterTest
    fun restore() = Locale.setDefault(saved)

    private class Secrets : SecretStore {
        override val level = SecretLevel.NONE
        val values = mutableMapOf<String, String>()
        override fun get(key: String) = values[key]
        override fun put(key: String, value: String) { values[key] = value }
        override fun delete(key: String) { values.remove(key) }
        override fun keys() = values.keys.toSet()
    }

    private object Dav : HttpFetcher {
        private fun multistatus(inner: String) =
            "<?xml version='1.0' encoding='utf-8'?><multistatus xmlns=\"DAV:\" xmlns:C=\"urn:ietf:params:xml:ns:caldav\">$inner</multistatus>"

        private fun ok(xml: String) = HttpResponse(207, mapOf("content-type" to "text/xml"), xml.encodeToByteArray())

        private fun list(href: String, name: String) =
            "<response><href>$href</href><propstat><prop><resourcetype><C:calendar/><collection/></resourcetype><displayname>$name</displayname>" +
                "<C:supported-calendar-component-set><C:comp name=\"VTODO\"/></C:supported-calendar-component-set></prop><status>HTTP/1.1 200 OK</status></propstat></response>"

        private fun todo(uid: String, title: String, status: String) =
            "<response><href>/alice/cal/todo/$uid.ics</href><propstat><prop><C:calendar-data>BEGIN:VCALENDAR\nVERSION:2.0\nBEGIN:VTODO\nUID:$uid\n" +
                "SUMMARY:$title\nSTATUS:$status\nEND:VTODO\nEND:VCALENDAR</C:calendar-data></prop><status>HTTP/1.1 200 OK</status></propstat></response>"

        override suspend fun fetch(request: HttpRequest): HttpResponse {
            if (request.headers["Authorization"] != CalDavAccount("https://dav.example/", "alice", "secret").authorization) return HttpResponse(401, emptyMap(), byteArrayOf())
            return when (request.method to request.url.removePrefix("https://dav.example")) {
                "PROPFIND" to "/" -> ok(multistatus("<response><href>/</href><propstat><prop><current-user-principal><href>/alice/</href></current-user-principal></prop><status>HTTP/1.1 200 OK</status></propstat></response>"))
                "PROPFIND" to "/alice/" -> ok(multistatus("<response><href>/alice/</href><propstat><prop><C:calendar-home-set><href>/alice/cal/</href></C:calendar-home-set></prop><status>HTTP/1.1 200 OK</status></propstat></response>"))
                "PROPFIND" to "/alice/cal/" -> ok(multistatus(list("/alice/cal/todo/", "To do") + list("/alice/cal/shopping/", "Shopping")))
                "REPORT" to "/alice/cal/todo/" -> ok(multistatus(todo("a", "Call the plumber", "NEEDS-ACTION") + todo("b", "Book the train", "IN-PROCESS") + todo("c", "Pay the rent", "COMPLETED")))
                "REPORT" to "/alice/cal/shopping/" -> ok(multistatus(""))
                else -> HttpResponse(404, emptyMap(), byteArrayOf())
            }
        }
    }

    private class Fixture(val repository: KairosRepository, val online: DefaultOnlineConnections, val secrets: Secrets, val services: AppServices) {
        var backups = 0
    }

    private fun fixture(): Fixture = runBlocking {
        val repository = KairosRepository.open(KairosStore.open(JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)), { KairosSnapshot() })
        val files = object : FileService {
            override suspend fun saveText(suggestedName: String, text: String) = false
            override suspend fun openText(): String? = null
        }
        val secrets = Secrets()
        lateinit var fixture: Fixture
        val online = DefaultOnlineConnections(repository, { _, _ -> fixture.backups++ }, Dav, secrets, CoroutineScope(Dispatchers.Default))
        fixture = Fixture(repository, online, secrets, AppServices(repository, files, { _, _ -> }, online = online))
        fixture
    }

    private fun ComposeUiTest.waitText(text: String, substring: Boolean = false) =
        waitUntil(conditionDescription = "« $text »", timeoutMillis = 15_000) { onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().isNotEmpty() }

    /** Le dernier nœud qui porte ce texte : celui du dialogue ouvert, posé au-dessus de la page. */
    private fun ComposeUiTest.press(text: String) {
        waitText(text)
        onAllNodesWithText(text).onLast().performClick()
    }

    private fun ComposeUiTest.openMenu(f: Fixture) {
        setContent { KairosApp(Platform.DESKTOP, Destination.DAY, TeamDestination.BOARD) { f.services } }
        openSettings(SettingsCategory.DATA)
        waitText("Online connections")
        onNodeWithText("Add a connection").performScrollTo().performClick()
        press("Task inbox (CalDAV)")
        // taches-caldav R2 : le texte avant activation, à chaque ajout.
        waitText("Kairos will read this task list on your server.", substring = true)
        waitText("Kairos writes nothing to the server.", substring = true)
        press("Activate")
    }

    /** taches-caldav R2, R6, R11 to R15: the whole addition of an inbox from the card, then its row and its removal. */
    @Test
    fun anInboxIsAddedFromTheCardThenRemoved() = runComposeUiTest {
        val f = fixture()
        openMenu(f)
        waitText("Server address")
        onNodeWithText("Server address").performTextInput("https://dav.example/")
        onNodeWithText("Username").performTextInput("alice")
        onNodeWithText("Password").performTextInput("secret")
        press("Connect")
        // R12 : les listes de tâches du compte, aucune choisie d'avance.
        waitText("Task list to read")
        onAllNodesWithText("Preview").onLast().assertIsNotEnabled()
        press("To do")
        press("Preview")
        // R13 : l'aperçu compte les tâches ouvertes, et la case est cochée.
        waitText("2 open tasks in “To do”.")
        waitText("Also take the tasks already there")
        assertTrue(f.repository.taskConnections.value.isEmpty())
        press("Add")
        waitUntil(conditionDescription = "les deux tâches reçues", timeoutMillis = 15_000) { f.repository.snapshot.value.tasks.size == 2 }
        // R14 : une sauvegarde automatique d'abord ; R15 : des tâches personnelles sans points, donc à traiter.
        assertEquals(1, f.backups)
        val tasks = f.repository.snapshot.value.tasks
        assertEquals(listOf("Call the plumber", "Book the train"), tasks.map { it.title })
        assertTrue(tasks.all { it.space == TaskSpace.PERSONAL && it.needsProcessing(typeRequired = false) })
        val connection = f.repository.taskConnections.value.single()
        assertEquals(setOf("account:${connection.account}", "remote:task:${connection.id}"), f.secrets.keys())
        // R6 : la ligne de la connexion, sous les calendriers.
        waitText("Task inbox synced.")
        waitText("Task inbox")
        waitText("dav.example · synced on", substring = true)
        onAllNodesWithText("Remove").onLast().performScrollTo().performClick()
        waitText("Remove the task inbox “To do”?")
        waitText("The tasks already received stay in Kairos. Nothing is deleted on the server.")
        press("Remove")
        waitUntil(conditionDescription = "la connexion retirée", timeoutMillis = 15_000) { f.repository.taskConnections.value.isEmpty() }
        assertEquals(2, f.repository.snapshot.value.tasks.size)
        assertTrue(f.secrets.keys().isEmpty())
    }

    /** taches-caldav R11, R12: an account already on the device is chosen without its password, and a list is an inbox once. */
    @Test
    fun aSavedAccountIsOfferedAndAListIsNotTakenTwice() = runComposeUiTest {
        val f = fixture()
        runBlocking {
            val typed = CalDavSignIn.Typed(CalDavAccount("https://dav.example/", "alice", "secret"))
            val found = assertIs<TaskListsResult.Found>(f.online.discoverTaskLists(typed))
            assertNotNull(f.online.addInbox(typed, found.host, f.online.previewInbox(typed, found.host, found.lists.first()), takeExisting = false))
        }
        openMenu(f)
        waitText("alice · dav.example")
        waitText("Another account")
        // Le compte enregistré est choisi d'avance : ni adresse ni mot de passe à saisir.
        assertTrue(onAllNodesWithText("Server address").fetchSemanticsNodes().isEmpty())
        press("Connect")
        waitText("Task list to read")
        waitText("To do (already a task inbox)")
        onNodeWithText("To do (already a task inbox)").assertIsNotEnabled()
        press("Shopping")
        press("Preview")
        waitText("No open task in “Shopping”.")
        assertTrue(onAllNodesWithText("Also take the tasks already there").fetchSemanticsNodes().isEmpty())
        press("Add")
        waitUntil(conditionDescription = "la seconde boîte de réception", timeoutMillis = 15_000) { f.repository.taskConnections.value.size == 2 }
        // Les deux connexions partagent le compte déjà enregistré.
        assertEquals(1, f.repository.taskConnections.value.map { it.account }.toSet().size)
        assertEquals(1, f.secrets.keys().count { it.startsWith("account:") })
    }
}
