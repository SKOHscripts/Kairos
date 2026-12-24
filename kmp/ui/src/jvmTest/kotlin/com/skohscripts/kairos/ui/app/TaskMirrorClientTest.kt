package com.skohscripts.kairos.ui.app

import com.skohscripts.kairos.core.calendar.IcsParser
import com.skohscripts.kairos.core.connections.CalDavQueries
import com.skohscripts.kairos.core.connections.ConnectionError
import com.skohscripts.kairos.core.connections.SyncInterval
import com.skohscripts.kairos.core.connections.TaskConnectionRole
import com.skohscripts.kairos.core.connections.TaskMirror
import com.skohscripts.kairos.data.TaskEdit
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours

/**
 * Serveur CalDAV simulé pour le miroir (docs/spec/caldav-task-mirror.md) : il exige `alice` / [password], garde ce qu'on y écrit,
 * et sert un dossier avec une liste « To do » qui tient la tâche d'un autre logiciel, une liste « Empty » et un agenda. Les
 * refus se règlent par test. Données inventées.
 */
private class FakeMirrorDav(var password: String = "secret") {
    val home = "/alice/cal/"
    val lists = linkedMapOf(
        "/alice/cal/todo/" to ("To do" to linkedMapOf("groceries.ics" to "BEGIN:VCALENDAR\nBEGIN:VTODO\nUID:g\nSUMMARY:Groceries\nEND:VTODO\nEND:VCALENDAR")),
        "/alice/cal/empty/" to ("Empty" to linkedMapOf<String, String>()),
    )
    var mkcalendarStatus = 201
    var deleteListStatus = 204
    /** État rendu à l'écriture d'un objet, par requête ; nul : le serveur l'accepte. */
    var onPut: (HttpRequest) -> Int? = { null }
    val http = FakeHttp { request -> respond(request) }

    fun requests(method: String) = http.requests.filter { it.method == method }
    fun objects(list: String): Map<String, String> = lists.getValue(list).second
    fun titles(list: String): List<String> = objects(list).values.map { IcsParser.parse(it).children("VTODO").single().first("SUMMARY")!!.value }.sorted()

    private fun multistatus(inner: String) =
        "<?xml version='1.0' encoding='utf-8'?><multistatus xmlns=\"DAV:\" xmlns:C=\"urn:ietf:params:xml:ns:caldav\">$inner</multistatus>"

    private fun ok(xml: String) = HttpResponse(207, mapOf("content-type" to "text/xml"), xml.encodeToByteArray())
    private fun status(code: Int) = HttpResponse(code, emptyMap(), byteArrayOf())

    private fun collection(href: String, name: String, component: String = "VTODO") =
        "<response><href>$href</href><propstat><prop><resourcetype><C:calendar/><collection/></resourcetype><displayname>$name</displayname>" +
            "<C:supported-calendar-component-set><C:comp name=\"$component\"/></C:supported-calendar-component-set></prop><status>HTTP/1.1 200 OK</status></propstat></response>"

    private fun member(href: String) = "<response><href>$href</href><propstat><prop><resourcetype/></prop><status>HTTP/1.1 200 OK</status></propstat></response>"

    private fun respond(request: HttpRequest): HttpResponse {
        if (request.headers["Authorization"] != CalDavAccount("https://dav.example/", "alice", password).authorization) return status(401)
        val path = request.url.removePrefix("https://dav.example")
        val list = lists.keys.firstOrNull { path.startsWith(it) }
        val name = list?.let { path.removePrefix(it) }.orEmpty()
        return when {
            request.method == "PROPFIND" && path == "/" -> ok(multistatus("<response><href>/</href><propstat><prop><current-user-principal><href>/alice/</href></current-user-principal></prop><status>HTTP/1.1 200 OK</status></propstat></response>"))
            request.method == "PROPFIND" && path == "/alice/" -> ok(multistatus("<response><href>/alice/</href><propstat><prop><C:calendar-home-set><href>$home</href></C:calendar-home-set></prop><status>HTTP/1.1 200 OK</status></propstat></response>"))
            request.method == "PROPFIND" && path == home ->
                ok(multistatus(collection("/alice/cal/events/", "Agenda", "VEVENT") + lists.entries.joinToString("") { collection(it.key, it.value.first) }))
            request.method == "PROPFIND" && list != null && name.isEmpty() ->
                ok(multistatus(collection(list, lists.getValue(list).first) + if (request.headers["Depth"] == "1") objects(list).keys.joinToString("") { member(list + it) } else ""))
            request.method == "PROPFIND" -> status(404)
            request.method == "MKCALENDAR" -> {
                if (mkcalendarStatus !in 200..299) return status(mkcalendarStatus)
                if (path in lists) return status(405)
                val display = request.body!!.decodeToString().substringAfter("<D:displayname>").substringBefore("</D:displayname>")
                lists[path] = display to linkedMapOf()
                status(201)
            }
            request.method == "PUT" && list != null && name.isNotEmpty() -> {
                onPut(request)?.let { return status(it) }
                val created = name !in objects(list)
                lists.getValue(list).second[name] = request.body!!.decodeToString()
                status(if (created) 201 else 204)
            }
            request.method == "DELETE" && list != null && name.isEmpty() -> {
                if (deleteListStatus !in 200..299) return status(deleteListStatus)
                lists.remove(list)
                status(204)
            }
            request.method == "DELETE" && list != null -> if (lists.getValue(list).second.remove(name) != null) status(204) else status(404)
            // Une écriture dans une liste qui n'existe plus : 404, ou 409 chez les serveurs qui parlent du dossier parent.
            request.method == "PUT" || request.method == "DELETE" -> status(404)
            request.method == "REPORT" && list != null -> ok(multistatus(objects(list).entries.joinToString("") {
                "<response><href>$list${it.key}</href><propstat><prop><C:calendar-data>${it.value}</C:calendar-data></prop><status>HTTP/1.1 200 OK</status></propstat></response>"
            }))
            else -> status(404)
        }
    }
}

/** Le miroir de tâches par le client et le service, sur un serveur simulé (docs/spec/caldav-task-mirror.md). */
class TaskMirrorClientTest {
    private val typed = CalDavSignIn.Typed(CalDavAccount("https://dav.example/", "alice", "secret"))
    private val created = "/alice/cal/kairos-1a2b3c4d/"

    private class Fixture(val dav: FakeMirrorDav = FakeMirrorDav(), val secrets: SecretStore = MemorySecrets()) {
        var backups = 0
        lateinit var online: DefaultOnlineConnections
        val repository by lazy { runBlocking { onlineRepository() } }
        var now = onlineNow

        fun start(scope: kotlinx.coroutines.CoroutineScope): DefaultOnlineConnections {
            online = DefaultOnlineConnections(
                repository, BackupStore { _, _ -> backups++ }, dav.http, secrets, scope, { now },
                untitled = { "Untitled" }, mirrorListName = { "Kairos" }, mirrorSlug = { "1a2b3c4d" },
            )
            return online
        }

        suspend fun lists(signIn: CalDavSignIn) = assertIs<TaskListsResult.Found>(online.discoverMirrorLists(signIn))
        fun row(id: Long) = repository.taskConnections.value.single { it.id == id }
        fun name(taskId: Long) = TaskMirror.name(TaskMirror.uid(repository.snapshot.value.tasks.single { it.id == taskId }, emptyMap()))
        fun writes() = dav.http.requests.filter { it.method != "PROPFIND" }.map { it.method + " " + it.url.removePrefix("https://dav.example") }
    }

    private suspend fun Fixture.addCreated(descriptions: Boolean = false): Long =
        assertIs<MirrorResult.Done>(online.addMirror(typed, lists(typed), MirrorTarget.Create, descriptions)).id

    /** caldav-task-mirror R3: Kairos creates the list "Kairos" under the calendar home, then publishes into it. */
    @Test fun createsTheList() = runBlocking {
        val f = Fixture()
        f.start(this)
        f.repository.createTask("Call the plumber")
        f.repository.createTask("Book the train")
        val found = f.lists(typed)
        assertEquals(listOf("https://dav.example/alice/cal/", listOf("To do", "Empty")), listOf(found.home, found.lists.map { it.name }))
        assertTrue(f.repository.taskConnections.value.isEmpty() && f.secrets.keys().isEmpty() && f.writes().isEmpty())
        val id = f.addCreated()
        val make = f.dav.requests("MKCALENDAR").single()
        assertEquals("https://dav.example$created", make.url)
        assertEquals(CalDavQueries.mkcalendar("Kairos"), make.body!!.decodeToString())
        assertNull(make.headers["Depth"])
        assertEquals(listOf("Book the train", "Call the plumber"), f.dav.titles(created))
        val row = f.row(id)
        assertEquals(listOf(TaskConnectionRole.MIRROR, "Kairos", "dav.example", SyncInterval.ON_OPEN, false, 0, onlineNow, null),
            listOf(row.role, row.name, row.host, row.interval, row.withDescriptions, row.refused, row.lastSyncAt, row.lastError))
        assertEquals("https://dav.example$created", f.secrets.get(TaskConnectionSync.urlKey(id)))
        assertEquals(CalDavAccount("https://dav.example/", "alice", "secret"), CalDavAccount.fromJson(f.secrets.get("account:${row.account}")))
        // Le miroir ne change rien aux données de Kairos : pas de sauvegarde avant de l'ajouter.
        assertEquals(0, f.backups)
        // Un compte sans aucune liste de tâches est trouvé quand même : Kairos crée la sienne.
        f.dav.lists.clear()
        assertTrue(f.lists(typed).lists.isEmpty())
    }

    /** caldav-task-mirror R4: a list that holds the objects of other software is refused, and nothing is written anywhere. */
    @Test fun aNonEmptyListIsRefused() = runBlocking {
        val f = Fixture()
        f.start(this)
        val task = f.repository.createTask("Mine")!!
        val found = f.lists(typed)
        assertEquals(MirrorResult.NotEmpty, f.online.addMirror(typed, found, MirrorTarget.Existing(found.lists.single { it.name == "To do" }), false))
        assertTrue(f.repository.taskConnections.value.isEmpty() && f.secrets.keys().isEmpty() && f.writes().isEmpty())
        assertEquals(listOf("Groceries"), f.dav.titles("/alice/cal/todo/"))
        // Une liste vide est prise telle quelle.
        val id = assertIs<MirrorResult.Done>(f.online.addMirror(typed, found, MirrorTarget.Existing(found.lists.single { it.name == "Empty" }), false)).id
        assertEquals(listOf("Empty", "https://dav.example/alice/cal/empty/"), listOf(f.row(id).name, f.secrets.get(TaskConnectionSync.urlKey(id))))
        assertEquals(listOf("PUT /alice/cal/empty/${f.name(task)}"), f.writes())
        assertEquals(0, f.dav.requests("MKCALENDAR").size)
    }

    /** caldav-task-mirror R4: a list that holds only what Kairos published is taken over: rewritten, and cleaned of what is no longer to publish. */
    @Test fun aListPublishedByKairosIsTakenOver() = runBlocking {
        val first = Fixture()
        first.start(this)
        val kept = first.repository.createTask("Kept")!!
        val gone = first.repository.createTask("Gone")!!
        val id = first.addCreated()
        first.online.removeMirror(id, deleteList = false)
        assertEquals(listOf("Gone", "Kept"), first.dav.titles(created))
        first.repository.deleteTask(gone)
        first.dav.http.requests.clear()
        val found = first.lists(typed)
        val again = assertIs<MirrorResult.Done>(first.online.addMirror(typed, found, MirrorTarget.Existing(found.lists.single { it.name == "Kairos" }), false)).id
        assertEquals(listOf("PUT $created${first.name(kept)}", "DELETE $created${TaskMirror.name("legacy:task:$gone:${onlineNow.toEpochMilliseconds()}")}"), first.writes())
        assertEquals(listOf("Kept"), first.dav.titles(created))
        assertNull(first.row(again).lastError)
    }

    /** caldav-task-mirror R13: a second device chooses the list of the first one and writes the same objects, deleting none. */
    @Test fun twoDevicesWriteTheSameObjects() = runBlocking {
        val dav = FakeMirrorDav()
        val first = Fixture(dav)
        first.start(this)
        val task = first.repository.createTask("Shared")!!
        first.addCreated()
        val before = dav.objects(created).keys.toSet()
        // Le second appareil tient la même tâche, de même origine (le fichier lié l'a apportée) : même identité, même nom.
        val second = Fixture(dav)
        second.start(this)
        second.repository.replaceAll(first.repository.snapshot.value)
        dav.http.requests.clear()
        val found = second.lists(typed)
        assertIs<MirrorResult.Done>(second.online.addMirror(typed, found, MirrorTarget.Existing(found.lists.single { it.name == "Kairos" }), false))
        assertEquals(listOf("PUT $created${first.name(task)}"), second.writes())
        assertEquals(before, dav.objects(created).keys)
        // Chacun repasse : plus rien à écrire.
        dav.http.requests.clear()
        first.online.syncTasksNow(first.repository.taskConnections.value.single().id)
        second.online.syncTasksNow(second.repository.taskConnections.value.single().id)
        assertTrue(first.writes().isEmpty())
    }

    /** caldav-task-mirror R5: the list of an inbox is never a mirror, and the list of a mirror is never an inbox. */
    @Test fun theListOfAnInboxIsRefused() = runBlocking {
        val f = Fixture()
        f.start(this)
        val found = f.lists(typed)
        val todo = found.lists.single { it.name == "To do" }
        val inbox = assertIs<Long>(f.online.addInbox(typed, found.host, f.online.previewInbox(typed, found.host, todo), takeExisting = false))
        f.dav.http.requests.clear()
        assertEquals(MirrorResult.Inbox, f.online.addMirror(typed, f.lists(typed), MirrorTarget.Existing(todo), false))
        assertTrue(f.writes().isEmpty())
        assertEquals(listOf(inbox), f.repository.taskConnections.value.map { it.id })
        // Dans l'autre sens : la liste où Kairos publie ne devient pas une boîte de réception, qui relirait ses propres tâches.
        f.repository.createTask("Mine")
        f.addCreated()
        val lists = assertIs<TaskListsResult.Found>(f.online.discoverTaskLists(typed))
        val kairos = lists.lists.single { it.name == "Kairos" }
        assertEquals(setOf(todo.url, kairos.url), lists.used)
        assertEquals(setOf(kairos.url), lists.mirrors)
        assertNull(f.online.addInbox(typed, lists.host, f.online.previewInbox(typed, lists.host, kairos), takeExisting = true))
        assertEquals(1, f.repository.snapshot.value.tasks.size)
    }

    /** caldav-task-mirror R6: a task is written with `PUT`, without condition, and its description only when the box is checked. */
    @Test fun writesATask() = runBlocking {
        val f = Fixture()
        f.start(this)
        val task = f.repository.createTask("Call the plumber")!!
        f.repository.updateTask(task, TaskEdit(title = "Call the plumber", description = "Door code 4521", priority = 0, pinDay = onlineToday))
        val id = f.addCreated()
        val put = f.dav.requests("PUT").single()
        assertEquals("https://dav.example$created${f.name(task)}", put.url)
        assertEquals("text/calendar; charset=utf-8", put.headers["Content-Type"])
        // Kairos fait autorité sur sa liste (R10) : ni `If-Match` ni `If-None-Match`, et pas de `Depth` sur une écriture.
        assertTrue(listOf("If-Match", "If-None-Match", "Depth").none { it in put.headers.keys })
        assertEquals(CalDavAccount("https://dav.example/", "alice", "secret").authorization, put.headers["Authorization"])
        val todo = IcsParser.parse(put.body!!.decodeToString()).children("VTODO").single()
        assertEquals(listOf("Call the plumber", "1", "NEEDS-ACTION", null), listOf("SUMMARY", "PRIORITY", "STATUS", "DESCRIPTION").map { todo.first(it)?.value })
        // La case, changée après coup (R11) : rien ne part avant le passage suivant (R12), qui réécrit la tâche avec sa description.
        f.dav.http.requests.clear()
        f.online.setMirrorDescriptions(id, true)
        assertTrue(f.dav.http.requests.isEmpty())
        f.online.syncTasksNow(id)
        assertTrue("DESCRIPTION:Door code 4521" in f.dav.requests("PUT").single().body!!.decodeToString())
        // Le miroir n'est jamais relu (R10) : aucun `REPORT`, aucun `GET`.
        assertTrue(f.dav.http.requests.none { it.method == "REPORT" || it.method == "GET" })
    }

    /** caldav-task-mirror R9: a pass with nothing changed only asks whether the list is there, and a change gives one write. */
    @Test fun anUnchangedTaskIsNotWrittenAgain() = runBlocking {
        val f = Fixture()
        f.start(this)
        val first = f.repository.createTask("First")!!
        f.repository.createTask("Second")
        val id = f.addCreated()
        f.dav.http.requests.clear()
        f.now = onlineNow + 1.hours
        f.online.syncTasksNow(id)
        assertEquals(listOf("PROPFIND" to "0"), f.dav.http.requests.map { it.method to it.headers["Depth"] })
        assertEquals(onlineNow + 1.hours, f.row(id).lastSyncAt)
        // Un changement dans Kairos ne part pas tout seul (R12) ; au passage suivant, une seule écriture.
        f.repository.updateTask(first, TaskEdit(title = "First renamed", pinDay = onlineToday))
        assertEquals(1, f.dav.http.requests.size)
        f.online.syncTasksNow(id)
        assertEquals(listOf("PUT $created${f.name(first)}"), f.writes())
        assertEquals(listOf("First renamed", "Second"), f.dav.titles(created))
    }

    /** caldav-task-mirror R7: a task that leaves the scope is deleted from the list, and an object already gone counts as deleted. */
    @Test fun deletesAnObject() = runBlocking {
        val f = Fixture()
        f.start(this)
        val first = f.repository.createTask("First")!!
        val second = f.repository.createTask("Second")!!
        val names = listOf(f.name(first), f.name(second))
        val id = f.addCreated()
        f.dav.http.requests.clear()
        f.repository.deleteTask(first)
        f.online.syncTasksNow(id)
        assertEquals(listOf("DELETE $created${names[0]}"), f.writes())
        assertNull(f.dav.requests("DELETE").single().body)
        assertEquals(listOf("Second"), f.dav.titles(created))
        // Effacé ailleurs entre-temps : le serveur répond 404, l'état l'oublie quand même.
        f.dav.lists.getValue(created).second.clear()
        f.repository.deleteTask(second)
        f.online.syncTasksNow(id)
        assertNull(f.row(id).lastError)
        assertTrue(f.repository.mirrorItems(id).isEmpty())
    }

    /** caldav-task-mirror R17: the errors of a mirror are those of the CalDAV calendars, and what was written before one is kept. */
    @Test fun writeErrorsReadLikeThoseOfCalDavCalendars() = runBlocking {
        val f = Fixture()
        f.start(this)
        val tasks = (1..3).map { f.repository.createTask("Task $it")!! }
        var puts = 0
        f.dav.onPut = { if (++puts == 2) 503 else null }
        val id = f.addCreated()
        assertEquals(listOf(ConnectionError.UNAVAILABLE, 1, null), f.row(id).let { listOf(it.lastError, it.failures, it.lastSyncAt) })
        assertEquals(setOf(f.name(tasks[0])), f.repository.mirrorItems(id).keys)
        // Le passage suivant n'écrit que ce qui restait.
        f.dav.onPut = { null }
        f.dav.http.requests.clear()
        f.online.syncTasksNow(id)
        assertEquals(tasks.drop(1).map { "PUT $created${f.name(it)}" }, f.writes())
        assertNull(f.row(id).lastError)
        // Le mot de passe refusé : l'erreur des calendriers, et aucune écriture tentée.
        f.dav.password = "changed"
        f.dav.http.requests.clear()
        f.online.syncTasksNow(id)
        assertEquals(ConnectionError.AUTH, f.row(id).lastError)
        assertTrue(f.writes().isEmpty())
        f.dav.password = "secret"
        // Hors ligne : rien ne change, et l'erreur est celle d'un calendrier.
        f.dav.http.respond = { throw HttpTransportException(tls = false, message = "offline") }
        f.online.syncTasksNow(id)
        assertEquals(ConnectionError.OFFLINE, f.row(id).lastError)
    }

    /** caldav-task-mirror R18: a list that the server refuses to create is reported, and nothing is added. */
    @Test fun aRefusedListCreationIsReported() = runBlocking {
        val f = Fixture()
        f.start(this)
        f.repository.createTask("Mine")
        f.dav.mkcalendarStatus = 403
        assertEquals(MirrorResult.NotCreated, f.online.addMirror(typed, f.lists(typed), MirrorTarget.Create, false))
        assertTrue(f.repository.taskConnections.value.isEmpty() && f.secrets.keys().isEmpty() && f.dav.requests("PUT").isEmpty())
        // Une panne de transport n'est pas un refus du serveur : son texte est celui des calendriers.
        val found = f.lists(typed)
        f.dav.http.respond = { throw HttpTransportException(tls = true, message = "certificate") }
        assertEquals(ConnectionError.TLS, assertIs<MirrorResult.Failed>(f.online.addMirror(typed, found, MirrorTarget.Create, false)).error)
        assertTrue(f.repository.taskConnections.value.isEmpty())
    }

    /** caldav-task-mirror R19: a task that the server refuses is counted and tried again, and the others are published. */
    @Test fun refusedTasksAreCountedAndTheOthersPublished() = runBlocking {
        val f = Fixture()
        f.start(this)
        f.repository.createTask("Fine")
        val refused = f.repository.createTask("Refused")!!
        val locked = f.repository.createTask("Locked once")!!
        val attempts = HashMap<String, Int>()
        f.dav.onPut = { request ->
            val text = request.body!!.decodeToString()
            val attempt = attempts.merge(request.url, 1, Int::plus)!!
            when {
                "SUMMARY:Refused" in text -> 403
                "SUMMARY:Locked once" in text && attempt == 1 -> 412
                else -> null
            }
        }
        val id = f.addCreated()
        assertEquals(listOf("Fine", "Locked once"), f.dav.titles(created))
        assertEquals(listOf(1, null, onlineNow), f.row(id).let { listOf(it.refused, it.lastError, it.lastSyncAt) })
        // 412 : une seconde tentative dans le même passage ; 403 : pas de seconde tentative.
        assertEquals(listOf(2, 1), listOf(locked, refused).map { attempts["https://dav.example$created${f.name(it)}"] })
        // La tâche refusée est retentée à chaque passage, les autres ne sont pas réécrites.
        f.dav.http.requests.clear()
        f.online.syncTasksNow(id)
        assertEquals(listOf("PUT $created${f.name(refused)}"), f.writes())
        assertEquals(1, f.row(id).refused)
        f.dav.onPut = { null }
        f.online.syncTasksNow(id)
        assertEquals(0, f.row(id).refused)
        assertEquals(listOf("Fine", "Locked once", "Refused"), f.dav.titles(created))
        // Un verrou qui ne se lève pas (409 deux fois) : la tâche compte comme refusée.
        f.dav.onPut = { 409 }
        f.repository.updateTask(locked, TaskEdit(title = "Locked twice", pinDay = onlineToday))
        f.dav.http.requests.clear()
        f.online.syncTasksNow(id)
        assertEquals(2, f.dav.requests("PUT").size)
        assertEquals(1, f.row(id).refused)
    }

    /** caldav-task-mirror R20: a list that is gone is reported, and "Recreate it" creates it again at the same address and publishes everything. */
    @Test fun aMirrorListThatIsGoneIsReported() = runBlocking {
        val f = Fixture()
        f.start(this)
        f.repository.createTask("First")
        f.repository.createTask("Second")
        val id = f.addCreated()
        f.dav.lists.remove(created)
        f.dav.http.requests.clear()
        f.online.syncTasksNow(id)
        assertEquals(ConnectionError.GONE, f.row(id).lastError)
        assertTrue(f.writes().isEmpty())
        assertEquals(MirrorResult.Done(id), f.online.recreateMirrorList(id))
        assertEquals("https://dav.example$created", f.dav.requests("MKCALENDAR").single().url)
        assertEquals(listOf("First", "Second"), f.dav.titles(created))
        assertNull(f.row(id).lastError)
        // Le serveur refuse de la recréer et elle n'est toujours pas là : le refus est dit, l'erreur reste.
        f.dav.lists.remove(created)
        f.dav.mkcalendarStatus = 403
        assertEquals(MirrorResult.NotCreated, f.online.recreateMirrorList(id))
        assertEquals(ConnectionError.GONE, f.row(id).lastError)
        // Recréée ailleurs entre-temps, à la même adresse : le serveur refuse la création, Kairos y republie tout.
        f.dav.lists[created] = "Kairos" to linkedMapOf()
        assertEquals(MirrorResult.Done(id), f.online.recreateMirrorList(id))
        assertEquals(listOf("First", "Second"), f.dav.titles(created))
    }

    /** caldav-task-mirror R11: removing a mirror leaves the list, or deletes it first when asked; a list not deleted keeps the connection. */
    @Test fun removingAMirrorCanDeleteItsList() = runBlocking {
        val f = Fixture()
        f.start(this)
        f.repository.createTask("Mine")
        val kept = f.addCreated()
        f.dav.http.requests.clear()
        assertEquals(MirrorResult.Done(kept), f.online.removeMirror(kept, deleteList = false))
        assertTrue(f.dav.http.requests.isEmpty() && f.repository.taskConnections.value.isEmpty() && f.secrets.keys().isEmpty())
        assertEquals(listOf("Mine"), f.dav.titles(created))
        val found = f.lists(typed)
        val id = assertIs<MirrorResult.Done>(f.online.addMirror(typed, found, MirrorTarget.Existing(found.lists.single { it.name == "Kairos" }), false)).id
        // Le serveur refuse : rien n'est retiré, pour ne pas laisser une liste que Kairos ne connaît plus.
        f.dav.deleteListStatus = 403
        assertEquals(MirrorResult.NotDeleted, f.online.removeMirror(id, deleteList = true))
        assertEquals(listOf(id), f.repository.taskConnections.value.map { it.id })
        // La synchronisation coupée n'empêche pas ce geste explicite.
        f.dav.deleteListStatus = 204
        f.online.setTaskSyncEnabled(id, false)
        f.dav.http.requests.clear()
        assertEquals(MirrorResult.Done(id), f.online.removeMirror(id, deleteList = true))
        assertEquals(listOf("DELETE $created"), f.writes())
        assertNull(f.dav.requests("DELETE").single().headers["Depth"])
        assertTrue(created !in f.dav.lists && f.repository.taskConnections.value.isEmpty() && f.secrets.keys().isEmpty())
        assertEquals(1, f.repository.snapshot.value.tasks.size)
    }

    /** caldav-task-mirror R10: only a mirror writes, and only while its synchronisation is on. */
    @Test fun onlyAnActiveMirrorWrites() = runBlocking {
        val f = Fixture()
        f.start(this)
        f.repository.createTask("Mine")
        val found = f.lists(typed)
        val todo = found.lists.single { it.name == "To do" }
        val inbox = assertIs<Long>(f.online.addInbox(typed, found.host, f.online.previewInbox(typed, found.host, todo), takeExisting = false))
        val mirror = f.addCreated()
        val gate = OnlineGate(f.dav.http, f.repository)
        val authorization = CalDavAccount("https://dav.example/", "alice", "secret").authorization
        f.dav.http.requests.clear()
        suspend fun put(id: Long, url: String, explicit: Boolean = false) = gate.davTaskWrite(id, "PUT", url, "x", "text/calendar; charset=utf-8", authorization, explicit)
        // Une boîte de réception n'écrit jamais, même par un geste explicite ; ni une connexion qui n'existe pas.
        assertEquals(OnlineGate.Result.GateClosed, put(inbox, todo.url + "x.ics"))
        assertEquals(OnlineGate.Result.GateClosed, put(inbox, todo.url + "x.ics", explicit = true))
        assertEquals(OnlineGate.Result.GateClosed, put(99, "https://dav.example${created}x.ics"))
        // Un miroir n'écrit que sur son hôte, et pas quand sa synchronisation est coupée.
        assertEquals(OnlineGate.Result.GateClosed, put(mirror, "https://other.example${created}x.ics"))
        f.online.setTaskSyncEnabled(mirror, false)
        assertEquals(OnlineGate.Result.GateClosed, put(mirror, "https://dav.example${created}x.ics"))
        assertTrue(f.dav.http.requests.isEmpty())
        f.online.syncTasksNow(mirror)
        assertTrue(f.dav.http.requests.isEmpty())
        f.online.setTaskSyncEnabled(mirror, true)
        assertTrue(put(mirror, "https://dav.example${created}x.ics") is OnlineGate.Result.Success)
    }
}
