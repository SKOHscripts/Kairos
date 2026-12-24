package com.skohscripts.kairos.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.skohscripts.kairos.core.connections.ConnectionError
import com.skohscripts.kairos.core.connections.RemoteTask
import com.skohscripts.kairos.core.connections.SyncInterval
import com.skohscripts.kairos.core.connections.TaskConnection
import com.skohscripts.kairos.core.connections.TaskConnectionRole
import com.skohscripts.kairos.core.connections.TaskMirror
import com.skohscripts.kairos.core.calendar.IcsParser
import com.skohscripts.kairos.core.model.TaskSpace
import com.skohscripts.kairos.core.model.TaskStatus
import com.skohscripts.kairos.core.sync.RecordKind
import com.skohscripts.kairos.data.db.KairosDatabase
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours

/**
 * Connexions de tâches CalDAV côté dépôt : la boîte de réception (docs/spec/taches-caldav.md) et le miroir
 * (docs/spec/caldav-task-mirror.md). Données inventées.
 */
class TaskConnectionRepositoryTest {
    private val f = ConnectionFixture()
    private val inbox = TaskConnection(0, TaskConnectionRole.INBOX, "To do", "dav.example", "caldav-1")
    private val mirror = TaskConnection(0, TaskConnectionRole.MIRROR, "Kairos", "dav.example", "caldav-1")

    private suspend fun KairosRepository.plan(id: Long) = assertNotNull(mirrorPlan(id, f.today, TimeZone.UTC, f.now))

    private fun remote(uid: String, title: String = "Task $uid", open: Boolean = true) =
        RemoteTask(uid, title, "", due = null, priority = null, open = open)

    /** taches-caldav R15: a received task arrives to process, in the Personal space, with what the server gave and no points. */
    @Test
    fun aReceivedTaskArrivesToProcessInThePersonalSpace() = runTest {
        val repo = f.open()
        val id = repo.addTaskConnection(inbox)
        val plumber = RemoteTask("a", "Call the plumber", "Before noon", LocalDate(2026, 12, 22), priority = 0, open = true)
        assertEquals(2, repo.captureInboxTasks(id, listOf(plumber, remote("b", title = "")), "Untitled", f.now))
        val (first, second) = repo.snapshot.value.tasks
        assertEquals(listOf("Call the plumber", "Before noon"), listOf(first.title, first.description))
        assertEquals(LocalDate(2026, 12, 22), first.deadline)
        assertEquals(0, first.priority)
        assertEquals("Untitled", second.title)
        for (task in listOf(first, second)) {
            assertEquals(TaskSpace.PERSONAL, task.space)
            assertEquals(TaskStatus.TODO, task.status)
            assertNull(task.fibonacciPoints)
            assertNull(task.parentId)
            assertTrue(task.needsProcessing(typeRequired = false))
        }
        val connection = repo.taskConnections.value.single()
        assertEquals(f.now, connection.lastSyncAt)
        assertNull(connection.lastError)
    }

    /** taches-caldav R18: a task is taken once, whatever happens to it afterwards on the server or in Kairos. */
    @Test
    fun aTaskIsTakenOnceEvenChangedOnTheServerOrDeletedInKairos() = runTest {
        val repo = f.open()
        val id = repo.addTaskConnection(inbox)
        assertEquals(1, repo.captureInboxTasks(id, listOf(remote("a", "Call the plumber")), "Untitled", f.now))
        assertEquals(0, repo.captureInboxTasks(id, listOf(remote("a", "Call the electrician")), "Untitled", f.now + 1.hours))
        assertEquals("Call the plumber", repo.snapshot.value.tasks.single().title)
        repo.deleteTask(repo.snapshot.value.tasks.single().id)
        assertEquals(0, repo.captureInboxTasks(id, listOf(remote("a")), "Untitled", f.now + 2.hours))
        assertTrue(repo.snapshot.value.tasks.isEmpty())
        assertEquals(f.now + 2.hours, repo.taskConnections.value.single().lastSyncAt)
    }

    /** taches-caldav R18: the memory keeps the tasks still on the server, completed ones included, and forgets the others. */
    @Test
    fun theMemoryFollowsTheServer() = runTest {
        val repo = f.open()
        val id = repo.addTaskConnection(inbox)
        repo.captureInboxTasks(id, listOf(remote("a"), remote("b"), remote("done", open = false)), "Untitled", f.now)
        assertEquals(setOf("a", "b"), repo.inboxSeen(id))
        repo.captureInboxTasks(id, listOf(remote("a", open = false)), "Untitled", f.now)
        assertEquals(setOf("a"), repo.inboxSeen(id))
        assertEquals(2, repo.snapshot.value.tasks.size)
    }

    /** taches-caldav R13: added without "Also take the tasks already there", the inbox takes only what comes afterwards. */
    @Test
    fun withTheBoxUncheckedOnlyLaterTasksAreTaken() = runTest {
        val repo = f.open()
        val id = repo.addTaskConnection(inbox, seen = setOf("a", "b"))
        assertEquals(1, repo.captureInboxTasks(id, listOf(remote("a"), remote("b"), remote("c")), "Untitled", f.now))
        assertEquals("Task c", repo.snapshot.value.tasks.single().title)
    }

    /** taches-caldav R19: two devices that take the same task give it the same identity, and the linked file keeps one. */
    @Test
    fun twoDevicesThatTakeTheSameTaskKeepOne() = runTest {
        val a = f.open()
        val b = f.open()
        a.enableSync("A")
        b.enableSync("B")
        for (repo in listOf(a, b)) repo.captureInboxTasks(repo.addTaskConnection(inbox), listOf(remote("x", "Call the plumber")), "Untitled", f.now)
        assertEquals("vtodo:x", a.sync.value!!.uidOf(RecordKind.TASK, a.snapshot.value.tasks.single().id))
        b.merge(f.synced(a)) { true }
        assertEquals("Call the plumber", b.snapshot.value.tasks.single().title)
        a.merge(f.synced(b)) { true }
        assertEquals(1, a.snapshot.value.tasks.size)
    }

    /** taches-caldav R19: a task that the linked file already brought is not created again, and never comes back once deleted. */
    @Test
    fun aTaskBroughtByTheLinkedFileIsNotTakenAgain() = runTest {
        val a = f.open()
        val b = f.open()
        a.enableSync("A")
        b.enableSync("B")
        a.captureInboxTasks(a.addTaskConnection(inbox), listOf(remote("x")), "Untitled", f.now)
        b.merge(f.synced(a)) { true }
        val id = b.addTaskConnection(inbox)
        assertEquals(0, b.captureInboxTasks(id, listOf(remote("x")), "Untitled", f.now))
        assertEquals(1, b.snapshot.value.tasks.size)
        assertEquals(setOf("x"), b.inboxSeen(id))
        b.deleteTask(b.snapshot.value.tasks.single().id)
        assertEquals(0, b.captureInboxTasks(id, listOf(remote("x")), "Untitled", f.now))
        assertTrue(b.snapshot.value.tasks.isEmpty())
    }

    /** taches-caldav R8: the state of a task connection stays on the device: the export is the same with and without it. */
    @Test
    fun aTaskConnectionChangesNeitherTheExportNorNotifies() = runTest {
        var notifications = 0
        val repo = f.open { notifications++ }
        repo.createTask("Mine")
        repo.enableSync("Desktop")
        val before = ExportCodec.encode(repo.snapshot.value, "4.11.0", f.now, repo.sync.value)
        notifications = 0
        val id = repo.addTaskConnection(inbox, seen = setOf("a"))
        repo.recordTaskSyncFailure(id, ConnectionError.OFFLINE, f.now + 1.hours, 1, f.now + 2.hours)
        repo.updateTaskConnection(id) { it.copy(syncEnabled = false, interval = SyncInterval.DAILY) }
        repo.captureInboxTasks(id, listOf(remote("a")), "Untitled", f.now + 3.hours)
        repo.load()
        val connection = repo.taskConnections.value.single()
        assertEquals(inbox.copy(id = id, syncEnabled = false, interval = SyncInterval.DAILY, lastAttemptAt = f.now + 3.hours, lastSyncAt = f.now + 3.hours), connection)
        assertEquals(before, ExportCodec.encode(repo.snapshot.value, "4.11.0", f.now, repo.sync.value))
        assertEquals(0, notifications)
    }

    /** taches-caldav R7: a failure is recorded on the connection, with the number of failures and the next attempt. */
    @Test
    fun aFailureIsRecordedOnTheConnection() = runTest {
        val repo = f.open()
        val id = repo.addTaskConnection(inbox)
        repo.recordTaskSyncFailure(id, ConnectionError.AUTH, f.now, 3, f.now + 1.hours)
        val connection = repo.taskConnections.value.single()
        assertEquals(listOf(ConnectionError.AUTH, 3, f.now + 1.hours, f.now, null), listOf(connection.lastError, connection.failures, connection.nextAttemptAt, connection.lastAttemptAt, connection.lastSyncAt))
        // Une connexion disparue entre-temps : ni erreur ni ligne recréée.
        repo.recordTaskSyncFailure(id + 1, ConnectionError.AUTH, f.now, 1, null)
        assertEquals(0, repo.captureInboxTasks(id + 1, listOf(remote("a")), "Untitled", f.now))
        assertEquals(1, repo.taskConnections.value.size)
        assertTrue(repo.snapshot.value.tasks.isEmpty())
    }

    /** taches-caldav R9: removing a connection deletes its row and its memory, and keeps the tasks already received. */
    @Test
    fun removingAConnectionPurgesItsMemory() = runTest {
        val repo = f.open()
        val first = repo.addTaskConnection(inbox)
        val second = repo.addTaskConnection(inbox.copy(name = "Shopping"))
        repo.captureInboxTasks(first, listOf(remote("a")), "Untitled", f.now)
        repo.captureInboxTasks(second, listOf(remote("b")), "Untitled", f.now)
        repo.removeTaskConnection(first)
        assertEquals(listOf("Shopping"), repo.taskConnections.value.map { it.name })
        assertTrue(repo.inboxSeen(first).isEmpty())
        assertEquals(setOf("b"), repo.inboxSeen(second))
        assertEquals(2, repo.snapshot.value.tasks.size)
    }

    /** taches-caldav R9: an import that replaces everything deletes the task connections and their memory. */
    @Test
    fun replaceAllErasesTheTaskConnections() = runTest {
        val repo = f.open()
        val id = repo.addTaskConnection(inbox)
        repo.captureInboxTasks(id, listOf(remote("a")), "Untitled", f.now)
        repo.replaceAll(repo.snapshot.value)
        assertTrue(repo.taskConnections.value.isEmpty())
        assertTrue(repo.inboxSeen(id).isEmpty())
        assertEquals(1, repo.snapshot.value.tasks.size)
    }

    /** taches-caldav R14: when the secrets cannot be written, neither the connection nor its memory is. */
    @Test
    fun aFailedSecretCommitWritesNothing() = runTest {
        val repo = f.open()
        assertFailsWith<IllegalStateException> {
            repo.addTaskConnection(inbox, seen = setOf("a")) { error("secret store failed") }
        }
        repo.load()
        assertTrue(repo.taskConnections.value.isEmpty())
        val id = repo.addTaskConnection(inbox)
        assertTrue(repo.inboxSeen(id).isEmpty())
    }

    /** caldav-task-mirror R9: the plan of a mirror is what changed since what a pass recorded, and nothing after it. */
    @Test
    fun aMirrorPassIsRecordedAndNotReplayed() = runTest {
        val repo = f.open()
        val first = repo.createTask("First")!!
        repo.createTask("Second")
        val id = repo.addTaskConnection(mirror)
        val plan = repo.plan(id)
        assertEquals(listOf("First", "Second"), plan.put.map { IcsParser.parse(it.text).children("VTODO").single().first("SUMMARY")!!.value })
        assertTrue(plan.delete.isEmpty())
        // Un passage interrompu après la première écriture : l'état avance, la ligne ne note pas de succès.
        repo.recordMirrorPass(id, mapOf(plan.put[0].name to plan.put[0].hash), emptyList(), refused = null, now = f.now)
        assertNull(repo.taskConnections.value.single().lastSyncAt)
        assertEquals(listOf(plan.put[1].name), repo.plan(id).put.map { it.name })
        // Le passage complet, une tâche refusée : elle reste à écrire, et la ligne la compte.
        repo.recordMirrorPass(id, emptyMap(), emptyList(), refused = 1, now = f.now + 1.hours)
        assertEquals(mirror.copy(id = id, lastAttemptAt = f.now + 1.hours, lastSyncAt = f.now + 1.hours, refused = 1), repo.taskConnections.value.single())
        repo.recordMirrorPass(id, mapOf(plan.put[1].name to plan.put[1].hash), emptyList(), refused = 0, now = f.now + 2.hours)
        assertEquals(0, repo.taskConnections.value.single().refused)
        assertTrue(repo.plan(id).let { it.put.isEmpty() && it.delete.isEmpty() })
        // Une tâche supprimée quitte le miroir ; son nom s'efface de l'état une fois effacé du serveur.
        repo.deleteTask(first)
        assertEquals(listOf(plan.put[0].name), repo.plan(id).delete)
        repo.recordMirrorPass(id, emptyMap(), listOf(plan.put[0].name), refused = 0, now = f.now + 3.hours)
        assertEquals(setOf(plan.put[1].name), repo.mirrorItems(id).keys)
        // Le plan d'une boîte de réception, ou d'une connexion disparue, n'existe pas.
        assertNull(repo.mirrorPlan(repo.addTaskConnection(inbox), f.today, TimeZone.UTC, f.now))
        assertNull(repo.mirrorPlan(99, f.today, TimeZone.UTC, f.now))
        repo.recordMirrorPass(99, mapOf("0000000000000000.ics" to "x"), emptyList(), refused = 0, now = f.now)
        assertTrue(repo.mirrorItems(99).isEmpty())
    }

    /** caldav-task-mirror R6: the choice of the descriptions is kept on the connection, and switching it rewrites the tasks that have one. */
    @Test
    fun theChoiceOfTheDescriptionsIsKeptAndRewritesWhatHasOne() = runTest {
        val repo = f.open()
        val described = repo.createTask("With a note")!!
        repo.updateTask(described, TaskEdit(title = "With a note", description = "Door code 4521", pinDay = f.today))
        repo.createTask("Plain")
        val id = repo.addTaskConnection(mirror)
        val plain = repo.plan(id)
        assertTrue(plain.put.none { "DESCRIPTION" in it.text })
        repo.recordMirrorPass(id, plain.put.associate { it.name to it.hash }, emptyList(), refused = 0, now = f.now)
        repo.updateTaskConnection(id) { it.copy(withDescriptions = true) }
        repo.load()
        assertTrue(repo.taskConnections.value.single().withDescriptions)
        val after = repo.plan(id)
        assertEquals(listOf(TaskMirror.name(TaskMirror.uid(repo.snapshot.value.tasks.single { it.id == described }, emptyMap()))), after.put.map { it.name })
        assertTrue("DESCRIPTION:Door code 4521" in after.put.single().text)
        // Un miroir ajouté avec la case cochée la garde.
        val checked = repo.addTaskConnection(mirror.copy(name = "Other", withDescriptions = true))
        assertTrue(repo.taskConnections.value.single { it.id == checked }.withDescriptions)
    }

    /** caldav-task-mirror R13: the published identity is the one of the linked file once it is active. */
    @Test
    fun aMirrorPublishesTheIdentityOfTheLinkedFile() = runTest {
        val repo = f.open()
        val task = repo.createTask("Mine")!!
        val id = repo.addTaskConnection(mirror)
        val before = repo.plan(id).put.single()
        assertTrue("UID:legacy:task:$task:" in before.text, before.text)
        repo.enableSync("Desktop")
        val uid = repo.sync.value!!.uids.getValue(RecordKind.TASK).getValue(task)
        // Activer le fichier lié ne renomme rien : l'identité de migration est celle que le miroir publiait déjà.
        assertEquals(before.name, repo.plan(id).put.single().name)
        assertTrue("UID:$uid" in repo.plan(id).put.single().text)
        // Une tâche née ensuite porte l'identité que la synchronisation lui donne.
        val later = repo.createTask("Later")!!
        val born = repo.sync.value!!.uids.getValue(RecordKind.TASK).getValue(later)
        assertTrue(repo.plan(id).put.any { it.name == TaskMirror.name(born) && "UID:$born" in it.text })
    }

    /** caldav-task-mirror R4: a list already published is taken over: its objects enter the state, to rewrite or to delete. */
    @Test
    fun aListAlreadyPublishedIsTakenOver() = runTest {
        val repo = f.open()
        val task = repo.createTask("Mine")!!
        val name = TaskMirror.name(TaskMirror.uid(repo.snapshot.value.tasks.single { it.id == task }, emptyMap()))
        val id = repo.addTaskConnection(mirror, items = setOf(name, "00000000000000aa.ics"))
        assertEquals(mapOf("00000000000000aa.ics" to "", name to ""), repo.mirrorItems(id))
        val plan = repo.plan(id)
        assertEquals(listOf(name), plan.put.map { it.name })
        assertEquals(listOf("00000000000000aa.ics"), plan.delete)
    }

    /** caldav-task-mirror R14: the state of a mirror stays on the device: the export is the same, byte for byte, without and with one. */
    @Test
    fun theExportIsByteIdenticalWithoutAndWithAMirror() = runTest {
        var notifications = 0
        val repo = f.open { notifications++ }
        repo.createTask("Mine")
        repo.enableSync("Desktop")
        val before = ExportCodec.encode(repo.snapshot.value, "4.11.0", f.now, repo.sync.value)
        val sync = repo.sync.value
        notifications = 0
        val id = repo.addTaskConnection(mirror.copy(withDescriptions = true), items = setOf("00000000000000aa.ics"))
        val plan = repo.plan(id)
        repo.recordMirrorPass(id, plan.put.associate { it.name to it.hash }, plan.delete, refused = 2, now = f.now + 1.hours)
        repo.resetMirror(id)
        repo.recordMirrorPass(id, plan.put.associate { it.name to it.hash }, emptyList(), refused = null, now = f.now + 2.hours)
        repo.load()
        assertEquals(before, ExportCodec.encode(repo.snapshot.value, "4.11.0", f.now, repo.sync.value))
        assertEquals(sync, repo.sync.value)
        assertEquals(0, notifications)
    }

    /** caldav-task-mirror R15: removing a mirror deletes its state with its row, and replacing the data deletes every mirror. */
    @Test
    fun removingAMirrorPurgesItsState() = runTest {
        val repo = f.open()
        repo.createTask("Mine")
        val first = repo.addTaskConnection(mirror)
        val second = repo.addTaskConnection(mirror.copy(name = "Other"))
        for (id in listOf(first, second)) repo.plan(id).let { repo.recordMirrorPass(id, it.put.associate { put -> put.name to put.hash }, emptyList(), 0, f.now) }
        repo.removeTaskConnection(first)
        assertEquals(listOf("Other"), repo.taskConnections.value.map { it.name })
        assertTrue(repo.mirrorItems(first).isEmpty())
        assertEquals(1, repo.mirrorItems(second).size)
        assertEquals(1, repo.snapshot.value.tasks.size)
        repo.replaceAll(repo.snapshot.value)
        assertTrue(repo.taskConnections.value.isEmpty())
        assertTrue(repo.mirrorItems(second).isEmpty())
        // « La recréer » : l'état repart vide, tout est à publier de nouveau.
        val third = repo.addTaskConnection(mirror)
        repo.plan(third).let { repo.recordMirrorPass(third, it.put.associate { put -> put.name to put.hash }, emptyList(), 0, f.now) }
        assertTrue(repo.plan(third).put.isEmpty())
        repo.resetMirror(third)
        assertEquals(1, repo.plan(third).put.size)
    }

    /** caldav-task-mirror R14: a database of the schema of the inbox keeps its connections and gains the state of the mirror. */
    @Test
    fun theMirrorMigrationIsAdditive() = runTest {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        KairosRepository(KairosStore.open(driver).database).apply { load() }.createTask("Kept")
        // La base telle que la version de la boîte de réception la laisse : `task_connection` de 19.sqm, sans table d'état.
        driver.execute(null, "DROP TABLE task_mirror_item", 0).await()
        driver.execute(null, "DROP TABLE task_connection", 0).await()
        driver.execute(null, "CREATE TABLE task_connection (id INTEGER PRIMARY KEY AUTOINCREMENT, role TEXT NOT NULL, name TEXT NOT NULL, host TEXT NOT NULL, " +
            "account TEXT NOT NULL, sync_enabled INTEGER NOT NULL DEFAULT 1, interval TEXT NOT NULL DEFAULT 'ON_OPEN', last_attempt_at TEXT, last_sync_at TEXT, " +
            "last_error TEXT, failures INTEGER NOT NULL DEFAULT 0, next_attempt_at TEXT, created_at TEXT NOT NULL)", 0).await()
        driver.execute(null, "INSERT INTO task_connection (role, name, host, account, interval, created_at) VALUES ('INBOX', 'To do', 'dav.example', 'caldav-1', 'DAILY', '2026-12-24T08:00:00Z')", 0).await()
        driver.execute(null, "INSERT INTO task_inbox_seen VALUES (1, 'a')", 0).await()
        assertEquals(20L, KairosStore.actualVersion(driver))
        val opened = KairosStore.open(driver)
        assertEquals(21L, KairosStore.actualVersion(driver))
        assertEquals(KairosDatabase.Schema.version, KairosStore.actualVersion(driver))
        val repo = KairosRepository(opened.database)
        repo.load()
        assertEquals(listOf(inbox.copy(id = 1, interval = SyncInterval.DAILY)), repo.taskConnections.value)
        assertEquals(setOf("a"), repo.inboxSeen(1))
        assertEquals("Kept", repo.snapshot.value.tasks.single().title)
        val id = repo.addTaskConnection(mirror.copy(withDescriptions = true))
        assertEquals(1, repo.plan(id).put.size)
    }

    /** taches-caldav R8: a database of the previous schema gains two empty tables and keeps its tasks. */
    @Test
    fun theMigrationIsAdditive() = runTest {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        KairosRepository(KairosStore.open(driver).database).apply { load() }.createTask("Kept")
        driver.execute(null, "DROP TABLE task_mirror_item", 0).await()
        driver.execute(null, "DROP TABLE task_inbox_seen", 0).await()
        driver.execute(null, "DROP TABLE task_connection", 0).await()
        assertEquals(19L, KairosStore.actualVersion(driver))
        val opened = KairosStore.open(driver)
        assertEquals(KairosDatabase.Schema.version, KairosStore.actualVersion(driver))
        val repo = KairosRepository(opened.database)
        repo.load()
        assertTrue(repo.taskConnections.value.isEmpty())
        assertEquals("Kept", repo.snapshot.value.tasks.single().title)
        assertEquals(1L, repo.addTaskConnection(inbox))
    }

    /** taches-caldav R8: a row written by a later version, with a role this one does not know, is left alone. */
    @Test
    fun anUnknownRoleIsIgnored() = runTest {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        val opened = KairosStore.open(driver)
        driver.execute(null, "INSERT INTO task_connection (role, name, host, account, interval, created_at) VALUES ('LATER', 'x', 'dav.example', 'k', 'WEEKLY', '2026-12-24T08:00:00Z')", 0).await()
        val repo = KairosRepository(opened.database)
        repo.load()
        assertTrue(repo.taskConnections.value.isEmpty())
        val id = repo.addTaskConnection(inbox)
        assertEquals(listOf(id), repo.taskConnections.value.map { it.id })
    }
}
