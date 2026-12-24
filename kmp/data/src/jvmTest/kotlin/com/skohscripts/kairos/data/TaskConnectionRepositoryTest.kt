package com.skohscripts.kairos.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.skohscripts.kairos.core.connections.ConnectionError
import com.skohscripts.kairos.core.connections.RemoteTask
import com.skohscripts.kairos.core.connections.SyncInterval
import com.skohscripts.kairos.core.connections.TaskConnection
import com.skohscripts.kairos.core.connections.TaskConnectionRole
import com.skohscripts.kairos.core.model.TaskSpace
import com.skohscripts.kairos.core.model.TaskStatus
import com.skohscripts.kairos.core.sync.RecordKind
import com.skohscripts.kairos.data.db.KairosDatabase
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours

/** Connexions de tâches CalDAV et boîte de réception, côté dépôt (docs/spec/taches-caldav.md). Données inventées. */
class TaskConnectionRepositoryTest {
    private val f = ConnectionFixture()
    private val inbox = TaskConnection(0, TaskConnectionRole.INBOX, "To do", "dav.example", "caldav-1")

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

    /** taches-caldav R8: a database of the previous schema gains two empty tables and keeps its tasks. */
    @Test
    fun theMigrationIsAdditive() = runTest {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        KairosRepository(KairosStore.open(driver).database).apply { load() }.createTask("Kept")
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
