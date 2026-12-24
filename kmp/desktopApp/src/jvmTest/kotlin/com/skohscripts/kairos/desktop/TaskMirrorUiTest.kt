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
import com.skohscripts.kairos.core.connections.ConnectionError
import com.skohscripts.kairos.core.connections.TaskConnectionRole
import com.skohscripts.kairos.core.model.KairosSnapshot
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
import com.skohscripts.kairos.ui.app.MirrorResult
import com.skohscripts.kairos.ui.app.MirrorTarget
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
 * Miroir de tâches CalDAV, de bout en bout dans la carte « Connexions en ligne » (docs/spec/caldav-task-mirror.md) : l'entrée du
 * menu, le texte avant activation, le compte, la liste créée ou choisie, la publication, la ligne et son retrait. Le serveur est
 * simulé : il exige `alice` / `secret`, garde ce qu'on y écrit, et sert une liste « To do » où un autre logiciel a noté une
 * tâche, et une liste « Shopping » de même. Données inventées.
 */
@OptIn(ExperimentalTestApi::class)
class TaskMirrorUiTest {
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

    private class Dav : HttpFetcher {
        // Tables concurrentes : le passage écrit depuis un fil d'arrière-plan pendant que le test lit.
        private fun foreign(title: String) = java.util.concurrent.ConcurrentHashMap(mapOf("note.ics" to "BEGIN:VCALENDAR\nVERSION:2.0\nBEGIN:VTODO\nUID:n\nSUMMARY:$title\nSTATUS:NEEDS-ACTION\nEND:VTODO\nEND:VCALENDAR"))
        val lists = java.util.concurrent.ConcurrentHashMap(mapOf(
            "/alice/cal/todo/" to ("To do" to foreign("Call the plumber")), "/alice/cal/shopping/" to ("Shopping" to foreign("Bread")),
        ))
        /** Titre d'une tâche que le serveur refuse (403), ou nul. */
        @Volatile var refusedTitle: String? = null

        private fun multistatus(inner: String) =
            "<?xml version='1.0' encoding='utf-8'?><multistatus xmlns=\"DAV:\" xmlns:C=\"urn:ietf:params:xml:ns:caldav\">$inner</multistatus>"

        private fun ok(xml: String) = HttpResponse(207, mapOf("content-type" to "text/xml"), xml.encodeToByteArray())
        private fun status(code: Int) = HttpResponse(code, emptyMap(), byteArrayOf())

        private fun list(href: String, name: String) =
            "<response><href>$href</href><propstat><prop><resourcetype><C:calendar/><collection/></resourcetype><displayname>$name</displayname>" +
                "<C:supported-calendar-component-set><C:comp name=\"VTODO\"/></C:supported-calendar-component-set></prop><status>HTTP/1.1 200 OK</status></propstat></response>"

        private fun member(href: String) = "<response><href>$href</href><propstat><prop><resourcetype/></prop><status>HTTP/1.1 200 OK</status></propstat></response>"

        override suspend fun fetch(request: HttpRequest): HttpResponse {
            if (request.headers["Authorization"] != CalDavAccount("https://dav.example/", "alice", "secret").authorization) return status(401)
            val path = request.url.removePrefix("https://dav.example")
            val list = lists.keys.firstOrNull { path.startsWith(it) }
            val name = list?.let { path.removePrefix(it) }.orEmpty()
            return when {
                request.method == "PROPFIND" && path == "/" -> ok(multistatus("<response><href>/</href><propstat><prop><current-user-principal><href>/alice/</href></current-user-principal></prop><status>HTTP/1.1 200 OK</status></propstat></response>"))
                request.method == "PROPFIND" && path == "/alice/" -> ok(multistatus("<response><href>/alice/</href><propstat><prop><C:calendar-home-set><href>/alice/cal/</href></C:calendar-home-set></prop><status>HTTP/1.1 200 OK</status></propstat></response>"))
                request.method == "PROPFIND" && path == "/alice/cal/" -> ok(multistatus(lists.entries.sortedBy { it.key }.joinToString("") { list(it.key, it.value.first) }))
                request.method == "PROPFIND" && list != null && name.isEmpty() ->
                    ok(multistatus(list(list, lists.getValue(list).first) + if (request.headers["Depth"] == "1") lists.getValue(list).second.keys.joinToString("") { member(list + it) } else ""))
                request.method == "MKCALENDAR" && list == null -> {
                    lists[path] = request.body!!.decodeToString().substringAfter("<D:displayname>").substringBefore("</D:displayname>") to java.util.concurrent.ConcurrentHashMap()
                    status(201)
                }
                request.method == "PUT" && list != null && name.isNotEmpty() -> {
                    val text = request.body!!.decodeToString()
                    if (refusedTitle?.let { "SUMMARY:$it" in text } == true) return status(403)
                    lists.getValue(list).second[name] = text
                    status(201)
                }
                request.method == "DELETE" && list != null && name.isEmpty() -> { lists.remove(list); status(204) }
                request.method == "DELETE" && list != null -> if (lists.getValue(list).second.remove(name) != null) status(204) else status(404)
                request.method == "REPORT" && list != null -> ok(multistatus(lists.getValue(list).second.entries.joinToString("") {
                    "<response><href>$list${it.key}</href><propstat><prop><C:calendar-data>${it.value}</C:calendar-data></prop><status>HTTP/1.1 200 OK</status></propstat></response>"
                }))
                else -> status(404)
            }
        }
    }

    private class Fixture(val repository: KairosRepository, val online: DefaultOnlineConnections, val secrets: Secrets, val services: AppServices, val dav: Dav) {
        var backups = 0
        /** La liste que Kairos a créée, et les titres qu'elle tient. */
        fun created() = dav.lists.entries.singleOrNull { it.key.startsWith("/alice/cal/kairos-") }
        fun published() = created()?.value?.second?.values.orEmpty().map { it.substringAfter("SUMMARY:").substringBefore("\r\n") }.sorted()
    }

    private val typed = CalDavSignIn.Typed(CalDavAccount("https://dav.example/", "alice", "secret"))

    private fun fixture(vararg titles: String): Fixture = runBlocking {
        val repository = KairosRepository.open(KairosStore.open(JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)), { KairosSnapshot() })
        titles.forEach { repository.createTask(it) }
        val files = object : FileService {
            override suspend fun saveText(suggestedName: String, text: String) = false
            override suspend fun openText(): String? = null
        }
        val secrets = Secrets()
        val dav = Dav()
        lateinit var fixture: Fixture
        val online = DefaultOnlineConnections(repository, { _, _ -> fixture.backups++ }, dav, secrets, CoroutineScope(Dispatchers.Default))
        fixture = Fixture(repository, online, secrets, AppServices(repository, files, { _, _ -> }, online = online), dav)
        fixture
    }

    private fun ComposeUiTest.waitText(text: String, substring: Boolean = false) =
        waitUntil(conditionDescription = "« $text »", timeoutMillis = 15_000) { onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().isNotEmpty() }

    /** Le dernier nœud qui porte ce texte : celui du dialogue ouvert, posé au-dessus de la page. */
    private fun ComposeUiTest.press(text: String) {
        waitText(text)
        onAllNodesWithText(text).onLast().performClick()
    }

    private fun ComposeUiTest.openCard(f: Fixture) {
        setContent { KairosApp(Platform.DESKTOP, Destination.DAY, TeamDestination.BOARD) { f.services } }
        openSettings(SettingsCategory.DATA)
        waitText("Online connections")
    }

    private fun ComposeUiTest.openMenu(f: Fixture) {
        openCard(f)
        // caldav-task-mirror R2 : la phrase d'ouverture de la carte dit ce qui écrit.
        waitText("Calendars are read-only; only the publication of tasks, if you add it, writes to your server.", substring = true)
        onNodeWithText("Add a connection").performScrollTo().performClick()
        press("Publish my tasks (CalDAV)")
        // R1 : le texte avant activation, à chaque ajout.
        waitText("So your tasks leave this device, to this server only.", substring = true)
        waitText("Changes made elsewhere in this list will be replaced.", substring = true)
        press("Activate")
    }

    /** caldav-task-mirror R1, R2, R3, R6, R11: the whole addition of a mirror from the card, its row, then its removal with its list. */
    @Test
    fun aMirrorIsAddedFromTheCardThenRemovedWithItsList() = runComposeUiTest {
        val f = fixture("Call the plumber", "Book the train")
        openMenu(f)
        waitText("Server address")
        onNodeWithText("Server address").performTextInput("https://dav.example/")
        onNodeWithText("Username").performTextInput("alice")
        onNodeWithText("Password").performTextInput("secret")
        press("Connect")
        // R3 : créer la liste « Kairos » est le choix par défaut ; R6 : la case des descriptions, décochée.
        waitText("List to publish to")
        waitText("Create the list “Kairos”")
        waitText("Also publish the descriptions")
        assertTrue(f.repository.taskConnections.value.isEmpty() && f.created() == null)
        press("Add")
        waitUntil(conditionDescription = "les deux tâches publiées", timeoutMillis = 15_000) { f.published().size == 2 }
        assertEquals(listOf("Book the train", "Call the plumber"), f.published())
        assertEquals("Kairos", f.created()!!.value.first)
        waitText("Tasks published.")
        val connection = f.repository.taskConnections.value.single()
        assertEquals(listOf(TaskConnectionRole.MIRROR, "Kairos", false), listOf(connection.role, connection.name, connection.withDescriptions))
        assertEquals(setOf("account:${connection.account}", "remote:task:${connection.id}"), f.secrets.keys())
        // Le miroir ne change rien aux données de Kairos : pas de sauvegarde automatique.
        assertEquals(0, f.backups)
        // R11 : la ligne de la connexion, son genre et son interrupteur des descriptions.
        waitText("Published tasks")
        waitText("dav.example · synced on", substring = true)
        onAllNodesWithText("Also publish the descriptions").onLast().performScrollTo().performClick()
        waitUntil(conditionDescription = "les descriptions publiées", timeoutMillis = 15_000) { f.repository.taskConnections.value.single().withDescriptions }
        onAllNodesWithText("Remove").onLast().performScrollTo().performClick()
        waitText("Stop publishing to “Kairos”?")
        waitText("Your tasks stay in Kairos.", substring = true)
        press("Also delete the list on the server")
        press("Remove")
        waitUntil(conditionDescription = "le miroir retiré", timeoutMillis = 15_000) { f.repository.taskConnections.value.isEmpty() }
        assertTrue(f.created() == null && f.secrets.keys().isEmpty())
        assertEquals(2, f.repository.snapshot.value.tasks.size)
    }

    /** caldav-task-mirror R4, R5: a list that holds the tasks of other software, or the list of the inbox, is refused in the card. */
    @Test
    fun aListOfOtherSoftwareOrOfTheInboxIsRefused() = runComposeUiTest {
        val f = fixture("Mine")
        runBlocking {
            val found = assertIs<TaskListsResult.Found>(f.online.discoverTaskLists(typed))
            assertNotNull(f.online.addInbox(typed, found.host, f.online.previewInbox(typed, found.host, found.lists.single { it.name == "To do" }), takeExisting = false))
        }
        openMenu(f)
        // Le compte enregistré est choisi d'avance (R3, comme pour la boîte de réception).
        waitText("alice · dav.example")
        press("Connect")
        waitText("List to publish to")
        press("Shopping")
        press("Add")
        waitText("Choose an empty list: Kairos will replace everything in it.")
        press("To do")
        waitText("This list is already your inbox.")
        onAllNodesWithText("Add").onLast().assertIsNotEnabled()
        assertEquals(listOf(TaskConnectionRole.INBOX), f.repository.taskConnections.value.map { it.role })
        assertEquals(setOf("/alice/cal/shopping/", "/alice/cal/todo/"), f.dav.lists.keys.toSet())
        assertEquals(listOf("Bread"), f.dav.lists.getValue("/alice/cal/shopping/").second.values.map { it.substringAfter("SUMMARY:").substringBefore("\n") })
    }

    /** caldav-task-mirror R19, R20: the row says how many tasks the server refused, and offers to recreate a list that is gone. */
    @Test
    fun theRowReportsRefusedTasksAndRecreatesAListThatIsGone() = runComposeUiTest {
        val f = fixture("Fine", "Refused")
        f.dav.refusedTitle = "Refused"
        val id = runBlocking {
            val found = assertIs<TaskListsResult.Found>(f.online.discoverMirrorLists(typed))
            assertIs<MirrorResult.Done>(f.online.addMirror(typed, found, MirrorTarget.Create, false)).id
        }
        assertEquals(listOf("Fine"), f.published())
        openCard(f)
        waitText("The server refused 1 task.")
        // La liste disparaît du serveur : le passage suivant le dit, et la ligne propose de la recréer.
        f.dav.refusedTitle = null
        f.dav.lists.remove(f.created()!!.key)
        onAllNodesWithText("Sync now").onLast().performScrollTo().performClick()
        waitUntil(conditionDescription = "la liste disparue", timeoutMillis = 15_000) { f.repository.taskConnections.value.single().lastError == ConnectionError.GONE }
        waitText("The list “Kairos” no longer exists on the server.")
        onNodeWithText("Recreate it").performScrollTo().performClick()
        waitUntil(conditionDescription = "la liste recréée", timeoutMillis = 15_000) { f.published().size == 2 }
        assertEquals(listOf("Fine", "Refused"), f.published())
        val row = f.repository.taskConnections.value.single { it.id == id }
        assertEquals(listOf(null, 0), listOf(row.lastError, row.refused))
        waitUntil(conditionDescription = "l'erreur effacée", timeoutMillis = 15_000) { onAllNodesWithText("Recreate it").fetchSemanticsNodes().isEmpty() }
    }
}
