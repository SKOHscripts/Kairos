package com.skohscripts.kairos.ui.app

import com.skohscripts.kairos.core.connections.CalDavQueries
import com.skohscripts.kairos.core.connections.ConnectionError
import com.skohscripts.kairos.core.connections.SyncInterval
import com.skohscripts.kairos.core.connections.TaskConnectionRole
import com.skohscripts.kairos.core.model.TaskSpace
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours

/**
 * Serveur CalDAV simulé pour les tâches (docs/spec/taches-caldav.md) : il exige `alice` / [password], et sert un dossier avec un
 * agenda sans tâches, une liste de tâches, une collection des deux, et une liste d'un autre hôte, à ignorer. Données inventées.
 */
private class FakeTaskDav(var password: String = "secret") {
    var reportStatus = 207
    var truncate = false
    var withLists = true
    var todos = listOf(todo("a", "Call the plumber"), todo("b", ""), todo("done", "Paid", "STATUS:COMPLETED"))
    val http = FakeHttp { request -> respond(request) }
    val reports get() = http.requests.filter { it.method == "REPORT" }

    fun todo(uid: String, title: String, extra: String = "STATUS:NEEDS-ACTION") =
        "BEGIN:VCALENDAR\nVERSION:2.0\nBEGIN:VTODO\nUID:$uid\nSUMMARY:$title\n$extra\nEND:VTODO\nEND:VCALENDAR"

    private fun multistatus(inner: String) =
        "<?xml version='1.0' encoding='utf-8'?><multistatus xmlns=\"DAV:\" xmlns:C=\"urn:ietf:params:xml:ns:caldav\">$inner</multistatus>"

    private fun ok(xml: String) = HttpResponse(207, mapOf("content-type" to "text/xml"), xml.encodeToByteArray())

    private fun collection(href: String, name: String, vararg components: String) =
        "<response><href>$href</href><propstat><prop><resourcetype><C:calendar/><collection/></resourcetype><displayname>$name</displayname>" +
            "<C:supported-calendar-component-set>${components.joinToString("") { "<C:comp name=\"$it\"/>" }}</C:supported-calendar-component-set>" +
            "</prop><status>HTTP/1.1 200 OK</status></propstat></response>"

    private fun objects(path: String, data: List<String>) = multistatus(data.withIndex().joinToString("") { (index, text) ->
        "<response><href>$path$index.ics</href><propstat><prop><C:calendar-data>$text</C:calendar-data></prop><status>HTTP/1.1 200 OK</status></propstat></response>"
    })

    private fun respond(request: HttpRequest): HttpResponse {
        val expected = CalDavAccount("https://dav.example/", "alice", password).authorization
        if (request.headers["Authorization"] != expected) return HttpResponse(401, emptyMap(), byteArrayOf())
        val path = request.url.removePrefix("https://dav.example")
        return when (request.method to path) {
            "PROPFIND" to "/" -> ok(multistatus("<response><href>/</href><propstat><prop><current-user-principal><href>/alice/</href></current-user-principal></prop><status>HTTP/1.1 200 OK</status></propstat></response>"))
            "PROPFIND" to "/alice/" -> ok(multistatus("<response><href>/alice/</href><propstat><prop><C:calendar-home-set><href>/alice/cal/</href></C:calendar-home-set></prop><status>HTTP/1.1 200 OK</status></propstat></response>"))
            "PROPFIND" to "/alice/cal/" -> ok(multistatus(
                collection("/alice/cal/events/", "Agenda", "VEVENT") +
                    (if (withLists) collection("/alice/cal/todo/", "To do", "VTODO") + collection("/alice/cal/both/", "Both", "VEVENT", "VTODO") else "") +
                    (if (withLists) collection("https://evil.example/x/", "Evil", "VTODO") else ""),
            ))
            "REPORT" to "/alice/cal/todo/", "REPORT" to "/alice/cal/both/" -> {
                if (reportStatus != 207) return HttpResponse(reportStatus, emptyMap(), byteArrayOf())
                val xml = objects(path, if ("todo" in path) todos else emptyList())
                ok(if (truncate) xml.dropLast(30) else xml)
            }
            "REPORT" to "/alice/cal/events/" -> ok(objects(path, listOf(
                "BEGIN:VCALENDAR\nVERSION:2.0\nBEGIN:VEVENT\nUID:review@x\nDTSTART:20261113T090000Z\nDTEND:20261113T100000Z\nSUMMARY:Review\nEND:VEVENT\nEND:VCALENDAR",
            )))
            else -> HttpResponse(404, emptyMap(), byteArrayOf())
        }
    }
}

class CalDavTaskClientTest {
    private val account = CalDavAccount("https://dav.example/", "alice", "secret")
    private val typed = CalDavSignIn.Typed(account)
    private val todoUrl = "https://dav.example/alice/cal/todo/"

    private class Fixture(val dav: FakeTaskDav = FakeTaskDav(), val secrets: SecretStore = MemorySecrets()) {
        var backups = 0
        var failBackup = false
        lateinit var online: DefaultOnlineConnections
        val repository by lazy { runBlocking { onlineRepository() } }
        var now = onlineNow

        fun start(scope: kotlinx.coroutines.CoroutineScope): DefaultOnlineConnections {
            online = DefaultOnlineConnections(
                repository, BackupStore { _, _ -> if (failBackup) error("disk full") else backups++ }, dav.http, secrets, scope, { now },
                untitled = { "Untitled" },
            )
            return online
        }
    }

    private suspend fun Fixture.addInbox(takeExisting: Boolean = true, signIn: CalDavSignIn = CalDavSignIn.Typed(CalDavAccount("https://dav.example/", "alice", "secret"))): Long {
        val found = assertIs<TaskListsResult.Found>(online.discoverTaskLists(signIn))
        val preview = online.previewInbox(signIn, found.host, found.lists.single { it.name == "To do" })
        return assertNotNull(online.addInbox(signIn, found.host, preview, takeExisting))
    }

    /** taches-caldav R12: the account's task lists are the collections that accept tasks, on the server's host only. */
    @Test fun discoversTheTaskLists() = runBlocking {
        val f = Fixture()
        val found = assertIs<TaskListsResult.Found>(f.start(this).discoverTaskLists(typed))
        assertEquals("dav.example", found.host)
        assertEquals(listOf(CalDavCalendar(todoUrl, "To do"), CalDavCalendar("https://dav.example/alice/cal/both/", "Both")), found.lists)
        assertTrue(found.used.isEmpty())
        assertTrue(f.dav.http.requests.all { it.method == "PROPFIND" && it.url.startsWith("https://dav.example/") })
        assertTrue(f.repository.taskConnections.value.isEmpty())
    }

    /** taches-caldav R13: the preview reads the list and counts its open tasks, without writing anything. */
    @Test fun readsTheTasksOfAList() = runBlocking {
        val f = Fixture()
        val online = f.start(this)
        val found = assertIs<TaskListsResult.Found>(online.discoverTaskLists(typed))
        val preview = online.previewInbox(typed, found.host, found.lists.first())
        assertEquals(listOf("a", "b"), preview.open)
        assertNull(preview.error)
        val report = f.dav.reports.single()
        assertEquals(listOf(todoUrl, "1", CalDavQueries.TASKS), listOf(report.url, report.headers["Depth"], report.body!!.decodeToString()))
        assertTrue(f.repository.taskConnections.value.isEmpty() && f.repository.snapshot.value.tasks.isEmpty())
        assertTrue(f.secrets.keys().isEmpty())
    }

    /** taches-caldav R20: the errors of a task connection are those of the CalDAV calendars. */
    @Test fun errorsReadLikeThoseOfCalDavCalendars() = runBlocking {
        val f = Fixture()
        val online = f.start(this)
        val wrong = CalDavSignIn.Typed(account.copy(password = "nope"))
        assertEquals(ConnectionError.AUTH, assertIs<TaskListsResult.Failed>(online.discoverTaskLists(wrong)).error)
        val before = f.dav.http.requests.size
        assertEquals(ConnectionError.UNSUPPORTED, assertIs<TaskListsResult.Failed>(online.discoverTaskLists(CalDavSignIn.Typed(account.copy(server = "http://dav.example/")))).error)
        assertEquals(before, f.dav.http.requests.size)
        val list = CalDavCalendar(todoUrl, "To do")
        f.dav.reportStatus = 503
        assertEquals(ConnectionError.UNAVAILABLE, online.previewInbox(typed, "dav.example", list).error)
        f.dav.reportStatus = 405
        assertEquals(ConnectionError.UNSUPPORTED, online.previewInbox(typed, "dav.example", list).error)
        f.dav.reportStatus = 207
        f.dav.truncate = true
        assertEquals(ConnectionError.TRUNCATED, online.previewInbox(typed, "dav.example", list).error)
        // Un aperçu en échec ne s'ajoute pas.
        assertNull(online.addInbox(typed, "dav.example", online.previewInbox(typed, "dav.example", list), takeExisting = true))
        // Un compte sans liste de tâches : la même erreur qu'une adresse sans calendrier.
        f.dav.withLists = false
        assertEquals(ConnectionError.NOT_CALENDAR, assertIs<TaskListsResult.Failed>(online.discoverTaskLists(typed)).error)
    }

    /** taches-caldav R14: adding an inbox backs up first, keeps its secrets out of the database, then does the first reading. */
    @Test fun addingAnInboxBacksUpThenTakesTheOpenTasks() = runBlocking {
        val f = Fixture()
        f.start(this)
        val id = f.addInbox()
        assertEquals(1, f.backups)
        val row = f.repository.taskConnections.value.single()
        assertEquals(listOf(id, TaskConnectionRole.INBOX, "To do", "dav.example", SyncInterval.ON_OPEN, onlineNow, null),
            listOf(row.id, row.role, row.name, row.host, row.interval, row.lastSyncAt, row.lastError))
        assertEquals(setOf("account:${row.account}", "remote:task:$id"), f.secrets.keys())
        assertEquals(account, CalDavAccount.fromJson(f.secrets.get("account:${row.account}")))
        assertEquals(todoUrl, f.secrets.get("remote:task:$id"))
        // Ni identifiant, ni mot de passe, ni chemin dans la base : seulement l'hôte et le nom de la liste.
        assertTrue("alice" !in row.toString() && "secret" !in row.toString())
        val tasks = f.repository.snapshot.value.tasks
        assertEquals(listOf("Call the plumber", "Untitled"), tasks.map { it.title })
        assertTrue(tasks.all { it.space == TaskSpace.PERSONAL && it.fibonacciPoints == null })
    }

    /** taches-caldav R14: when the automatic backup fails, nothing is added and nothing is kept. */
    @Test fun aFailedBackupForbidsTheAddition() = runBlocking {
        val f = Fixture()
        val online = f.start(this)
        val found = assertIs<TaskListsResult.Found>(online.discoverTaskLists(typed))
        val preview = online.previewInbox(typed, found.host, found.lists.first())
        f.failBackup = true
        val requests = f.dav.http.requests.size
        assertFailsWith<IllegalStateException> { online.addInbox(typed, found.host, preview, takeExisting = true) }
        assertTrue(f.repository.taskConnections.value.isEmpty() && f.repository.snapshot.value.tasks.isEmpty())
        assertTrue(f.secrets.keys().isEmpty())
        assertEquals(requests, f.dav.http.requests.size)
    }

    /** taches-caldav R13: with "Also take the tasks already there" unchecked, only the tasks created afterwards arrive. */
    @Test fun withTheBoxUncheckedOnlyLaterTasksArrive() = runBlocking {
        val f = Fixture()
        val online = f.start(this)
        val id = f.addInbox(takeExisting = false)
        assertTrue(f.repository.snapshot.value.tasks.isEmpty())
        assertEquals(onlineNow, f.repository.taskConnections.value.single().lastSyncAt)
        f.dav.todos += f.dav.todo("c", "Book the train")
        online.syncTasksNow(id)
        assertEquals(listOf("Book the train"), f.repository.snapshot.value.tasks.map { it.title })
    }

    /** taches-caldav R18: a later reading takes only what is new, and a task deleted in Kairos does not come back. */
    @Test fun aLaterReadingTakesOnlyWhatIsNew() = runBlocking {
        val f = Fixture()
        val online = f.start(this)
        val id = f.addInbox()
        f.repository.deleteTask(f.repository.snapshot.value.tasks.first().id)
        f.dav.todos = listOf(f.dav.todo("a", "Call the electrician"), f.dav.todo("b", ""), f.dav.todo("c", "Book the train"))
        online.syncTasksNow(id)
        assertEquals(listOf("Untitled", "Book the train"), f.repository.snapshot.value.tasks.map { it.title })
        assertTrue(f.dav.reports.all { it.url == todoUrl })
    }

    /** taches-caldav R11: an account already on this device is chosen without its password, and stays while one connection uses it. */
    @Test fun anAccountAlreadyAddedIsReusedWithoutItsPassword() = runBlocking {
        val f = Fixture()
        val online = f.start(this)
        assertTrue(online.savedCalDavAccounts().isEmpty())
        val calendars = assertIs<CalDavClient.Discovery.Found>(online.discoverCalDav(account))
        val source = online.addCalDav(account, calendars.host, online.previewCalDav(account, calendars.host, calendars.calendars.filter { it.name == "Agenda" }), hideTitles = false).single()
        val saved = online.savedCalDavAccounts().single()
        assertEquals(listOf("alice", "dav.example"), listOf(saved.user, saved.host))
        val id = f.addInbox(signIn = CalDavSignIn.Saved(saved.key))
        assertEquals(saved.key, f.repository.taskConnections.value.single().account)
        assertEquals(setOf("account:${saved.key}", "remote:$source", "remote:task:$id"), f.secrets.keys())
        assertEquals(2, f.repository.snapshot.value.tasks.size)
        // Le même compte n'est proposé qu'une fois, qu'un calendrier ou une boîte de réception le porte.
        assertEquals(listOf(saved), online.savedCalDavAccounts())
        online.remove(source)
        assertEquals(setOf("account:${saved.key}", "remote:task:$id"), f.secrets.keys())
        assertEquals(listOf(saved), online.savedCalDavAccounts())
        online.removeTaskConnection(id)
        assertTrue(f.secrets.keys().isEmpty())
        assertTrue(f.repository.taskConnections.value.isEmpty())
        assertEquals(2, f.repository.snapshot.value.tasks.size)
        // Un compte enregistré qui a disparu : rien ne part.
        val requests = f.dav.http.requests.size
        assertEquals(ConnectionError.NO_SECRET, assertIs<TaskListsResult.Failed>(online.discoverTaskLists(CalDavSignIn.Saved(saved.key))).error)
        assertEquals(requests, f.dav.http.requests.size)
    }

    /** taches-caldav R12: a list that is already an inbox of this device is marked, and is not added twice. */
    @Test fun theSameListIsNotAddedTwice() = runBlocking {
        val f = Fixture()
        val online = f.start(this)
        f.addInbox()
        val found = assertIs<TaskListsResult.Found>(online.discoverTaskLists(typed))
        assertEquals(setOf(todoUrl), found.used)
        val preview = online.previewInbox(typed, found.host, found.lists.first())
        assertNull(online.addInbox(typed, found.host, preview, takeExisting = true))
        assertEquals(1, f.repository.taskConnections.value.size)
        assertEquals(1, f.backups)
        assertEquals(2, f.repository.snapshot.value.tasks.size)
        // L'autre liste du compte s'ajoute, avec son propre compte enregistré.
        assertNotNull(online.addInbox(typed, found.host, online.previewInbox(typed, found.host, found.lists.last()), takeExisting = true))
        assertEquals(listOf("To do", "Both"), f.repository.taskConnections.value.map { it.name })
    }

    /** taches-caldav R1: without a task connection, or with its synchronisation off, no request leaves. */
    @Test fun aClosedGateSendsNoTaskRequest() = runBlocking {
        val f = Fixture()
        val online = f.start(this)
        val gate = OnlineGate(f.dav.http, f.repository)
        assertIs<OnlineGate.Result.GateClosed>(gate.davTask(1, "REPORT", todoUrl, 1, CalDavQueries.TASKS, account.authorization))
        online.sync.runDue(onlineNow + 48.hours)
        assertTrue(f.dav.http.requests.isEmpty())
        val id = f.addInbox()
        // L'adresse d'un autre hôte que celui de la connexion ne part pas non plus.
        assertIs<OnlineGate.Result.GateClosed>(gate.davTask(id, "REPORT", "https://other.example/alice/cal/todo/", 1, CalDavQueries.TASKS, account.authorization))
        online.setTaskSyncEnabled(id, false)
        f.dav.http.requests.clear()
        f.now = onlineNow + 48.hours
        online.syncTasksNow(id)
        online.sync.runDue(f.now)
        assertIs<OnlineGate.Result.GateClosed>(gate.davTask(id, "REPORT", todoUrl, 1, CalDavQueries.TASKS, account.authorization))
        assertTrue(f.dav.http.requests.isEmpty())
        online.removeTaskConnection(id)
        online.syncTasksNow(id)
        assertTrue(f.dav.http.requests.isEmpty())
    }

    /** taches-caldav R7: the task connections follow the schedule of the calendars, in the same pass. */
    @Test fun theTaskConnectionsFollowTheScheduleOfTheCalendars() = runBlocking {
        val f = Fixture()
        val online = f.start(this)
        val id = f.addInbox()
        f.dav.http.requests.clear()
        // « À l'ouverture » : pas avant un quart d'heure, comme un calendrier.
        f.now = onlineNow + 1.hours / 6
        online.sync.runDue(f.now)
        assertTrue(f.dav.http.requests.isEmpty())
        f.now = onlineNow + 1.hours
        f.dav.todos += f.dav.todo("c", "Book the train")
        online.sync.runDue(f.now)
        assertEquals(todoUrl, f.dav.reports.single().url)
        assertEquals(3, f.repository.snapshot.value.tasks.size)
        assertEquals(f.now, f.repository.taskConnections.value.single().lastSyncAt)
        online.setTaskInterval(id, SyncInterval.MANUAL)
        f.now = onlineNow + 72.hours
        online.sync.runDue(f.now)
        assertEquals(1, f.dav.reports.size)
    }

    /** taches-caldav R5: a reading that fails changes nothing, is spaced like a calendar's, and is replayed. */
    @Test fun aFailedReadingChangesNothingAndIsReplayed() = runBlocking {
        val f = Fixture()
        val online = f.start(this)
        val id = f.addInbox()
        val before = f.repository.snapshot.value
        f.dav.todos += f.dav.todo("c", "Book the train")
        f.dav.reportStatus = 503
        f.now = onlineNow + 1.hours
        online.sync.runDue(f.now)
        val failed = f.repository.taskConnections.value.single()
        assertEquals(listOf(ConnectionError.UNAVAILABLE, 1, onlineNow), listOf(failed.lastError, failed.failures, failed.lastSyncAt))
        assertTrue(assertNotNull(failed.nextAttemptAt) > f.now)
        assertEquals(before, f.repository.snapshot.value)
        // Avant la prochaine tentative, rien ne repart ; « Synchroniser maintenant » passe outre.
        val reports = f.dav.reports.size
        online.sync.runDue(f.now)
        assertEquals(reports, f.dav.reports.size)
        f.dav.reportStatus = 207
        online.syncTasksNow(id)
        val done = f.repository.taskConnections.value.single()
        assertEquals(listOf(null, 0, null, f.now), listOf(done.lastError, done.failures, done.nextAttemptAt, done.lastSyncAt))
        assertEquals(3, f.repository.snapshot.value.tasks.size)
    }

    /** taches-caldav R20: a wrong password stops the inbox, and changing it restarts every connection of the account. */
    @Test fun changingThePasswordRestartsTheConnectionsOfTheAccount() = runBlocking {
        val f = Fixture()
        val online = f.start(this)
        val id = f.addInbox()
        f.dav.password = "rotated"
        f.dav.todos += f.dav.todo("c", "Book the train")
        online.syncTasksNow(id)
        assertEquals(ConnectionError.AUTH, f.repository.taskConnections.value.single().lastError)
        assertEquals(2, f.repository.snapshot.value.tasks.size)
        f.dav.password = "secret"
        f.secrets.put("account:${f.repository.taskConnections.value.single().account}", account.copy(password = "rotated").toJson())
        f.dav.password = "rotated2"
        online.changeTaskPassword(id, "rotated2")
        assertNull(f.repository.taskConnections.value.single().lastError)
        assertEquals(3, f.repository.snapshot.value.tasks.size)
    }

    /** taches-caldav R9: a connection whose secrets are gone says so without a request, and the orphan secrets are purged. */
    @Test fun missingSecretsAreReportedAndOrphansArePurged() = runBlocking {
        val f = Fixture()
        val online = f.start(this)
        val id = f.addInbox()
        val key = f.repository.taskConnections.value.single().account
        online.purgeOrphans()
        assertEquals(setOf("account:$key", "remote:task:$id"), f.secrets.keys())
        // Remplacement des données : les connexions disparaissent, leurs secrets sont orphelins au lancement suivant.
        f.repository.replaceAll(f.repository.snapshot.value)
        online.purgeOrphans()
        assertTrue(f.secrets.keys().isEmpty())
        val again = f.addInbox()
        f.secrets.delete("remote:task:$again")
        f.dav.http.requests.clear()
        online.syncTasksNow(again)
        assertEquals(ConnectionError.NO_SECRET, f.repository.taskConnections.value.single().lastError)
        assertTrue(f.dav.http.requests.isEmpty())
    }
}
