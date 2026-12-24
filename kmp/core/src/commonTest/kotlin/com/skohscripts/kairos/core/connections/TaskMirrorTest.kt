package com.skohscripts.kairos.core.connections

import com.skohscripts.kairos.core.calendar.IcsParser
import com.skohscripts.kairos.core.model.KairosSnapshot
import com.skohscripts.kairos.core.model.Task
import com.skohscripts.kairos.core.model.TaskSpace
import com.skohscripts.kairos.core.model.TaskStatus
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/** Miroir de tâches (docs/spec/caldav-task-mirror.md) : portée, écriture d'une tâche et plan de publication. Données inventées. */
class TaskMirrorTest {
    private val paris = TimeZone.of("Europe/Paris")
    private val created = Instant.parse("2026-11-02T08:00:00Z")
    private val today = LocalDate(2026, 12, 24)
    private val stamp = Instant.parse("2026-12-24T10:15:30Z")

    private fun task(
        id: Long, title: String = "Task $id", status: TaskStatus = TaskStatus.TODO, updatedAt: Instant = created,
        space: TaskSpace = TaskSpace.PERSONAL, origin: String? = null, parentId: Long? = null, description: String = "",
        priority: Int? = null, deadline: LocalDate? = null,
    ) = Task(
        id = id, title = title, description = description, priority = priority, deadline = deadline, status = status, parentId = parentId,
        createdAt = created, updatedAt = updatedAt, space = space, origin = origin,
    )

    private fun plan(tasks: List<Task>, items: Map<String, String> = emptyMap(), descriptions: Boolean = false, uids: Map<Long, String> = emptyMap()) =
        TaskMirror.plan(tasks, uids, items, descriptions, stamp)

    private fun lines(text: String) = IcsParser.parse(text).children("VTODO").single()

    /** caldav-task-mirror R7: the scope keeps the Personal tasks to do, and those done less than 30 days ago. */
    @Test
    fun theScopeKeepsPersonalTasksToDoOrDoneLessThanThirtyDaysAgo() {
        val snapshot = KairosSnapshot(tasks = listOf(
            task(1),
            task(2, status = TaskStatus.DONE, updatedAt = Instant.parse("2026-12-23T22:30:00Z")),
            // Terminée le 25 novembre à Paris : 29 jours avant le 24 décembre, encore publiée.
            task(3, status = TaskStatus.DONE, updatedAt = Instant.parse("2026-11-25T09:00:00Z")),
            // Terminée le 24 novembre : 30 jours, plus publiée.
            task(4, status = TaskStatus.DONE, updatedAt = Instant.parse("2026-11-24T09:00:00Z")),
            // 23 h 30 UTC le 24 novembre, c'est déjà le 25 à Paris : le jour compte dans le fuseau de l'utilisateur.
            task(5, status = TaskStatus.DONE, updatedAt = Instant.parse("2026-11-24T23:30:00Z")),
            task(6, status = TaskStatus.ARCHIVED),
        ))
        assertEquals(listOf(1L, 2L, 3L, 5L), TaskMirror.scope(snapshot, today, paris).map { it.id })
    }

    /** caldav-task-mirror R7: no team task is in the scope, nor a task received from a manager. */
    @Test
    fun theScopeHoldsNoTeamTask() {
        val snapshot = KairosSnapshot(tasks = listOf(
            task(1, space = TaskSpace.TEAM),
            task(2, origin = "team-origin"),
            task(3),
        ))
        assertEquals(listOf(3L), TaskMirror.scope(snapshot, today, paris).map { it.id })
    }

    /** caldav-task-mirror R8: a task is written with its title, deadline, priority, state and parent. */
    @Test
    fun writesTheFieldsOfATask() {
        val todo = lines(VTodo.write(
            task(7, "Call the plumber; before noon", priority = 0, deadline = LocalDate(2026, 12, 28), updatedAt = Instant.parse("2026-12-20T09:05:07Z")),
            uid = "legacy:task:7:1", parentUid = "legacy:task:3:1", withDescription = false, stamp = stamp,
        ))
        assertEquals("legacy:task:7:1", todo.first("UID")!!.value)
        assertEquals("20261224T101530Z", todo.first("DTSTAMP")!!.value)
        assertEquals("20261220T090507Z", todo.first("LAST-MODIFIED")!!.value)
        assertEquals("Call the plumber; before noon", IcsParser.text(todo.first("SUMMARY")!!.value))
        assertEquals("20261228", todo.first("DUE")!!.value)
        assertEquals("DATE", todo.first("DUE")!!.param("VALUE"))
        assertEquals("1", todo.first("PRIORITY")!!.value)
        assertEquals("NEEDS-ACTION", todo.first("STATUS")!!.value)
        assertNull(todo.first("COMPLETED"))
        assertEquals("legacy:task:3:1", todo.first("RELATED-TO")!!.value)
        assertEquals("PARENT", todo.first("RELATED-TO")!!.param("RELTYPE"))
        assertTrue(todo.properties.none { it.name.startsWith("X-") })
    }

    /** caldav-task-mirror R8: a done task is written completed, with the moment of its last change. */
    @Test
    fun writesADoneTaskAsCompleted() {
        val todo = lines(VTodo.write(task(8, status = TaskStatus.DONE, updatedAt = Instant.parse("2026-12-23T22:30:00Z")), "u8", null, false, stamp))
        assertEquals("COMPLETED", todo.first("STATUS")!!.value)
        assertEquals("20261223T223000Z", todo.first("COMPLETED")!!.value)
        assertEquals("100", todo.first("PERCENT-COMPLETE")!!.value)
        assertNull(todo.first("DUE"))
        assertNull(todo.first("PRIORITY"))
        assertNull(todo.first("RELATED-TO"))
    }

    /** caldav-task-mirror R8: the priorities are written 1, 5 and 9, and a task without priority writes none. */
    @Test
    fun writesThePriorities() {
        assertEquals(listOf(1, 5, 9), listOf(0, 1, 2).map(VTodo::icalPriority))
        assertEquals(listOf(0, 1, 2), listOf(0, 1, 2).map { VTodo.priorityOf(VTodo.icalPriority(it)) })
        assertNull(lines(VTodo.write(task(1), "u", null, false, stamp)).first("PRIORITY"))
    }

    /** caldav-task-mirror R8: what the mirror writes is read back by the reader of the inbox with the same fields. */
    @Test
    fun whatIsWrittenIsReadBackAsTheSameTask() {
        val written = VTodo.write(
            task(9, "Réserver l’hôtel, côté cour ; deux nuits", description = "Ligne 1\nLigne 2, avec une virgule", priority = 1, deadline = LocalDate(2027, 2, 3)),
            "legacy:task:9:1", null, withDescription = true, stamp = stamp,
        )
        assertEquals(
            RemoteTask("legacy:task:9:1", "Réserver l’hôtel, côté cour ; deux nuits", "Ligne 1\nLigne 2, avec une virgule", LocalDate(2027, 2, 3), 1, open = true),
            VTodo.read(written, paris).single(),
        )
        assertFalse(VTodo.read(VTodo.write(task(9, status = TaskStatus.DONE), "u", null, false, stamp), paris).single().open)
    }

    /** caldav-task-mirror R6: the description is written only when the box is checked. */
    @Test
    fun descriptionsAreWrittenOnlyWhenTheBoxIsChecked() {
        val described = task(1, description = "Door code 4521")
        assertNull(lines(plan(listOf(described)).put.single().text).first("DESCRIPTION"))
        assertEquals("Door code 4521", IcsParser.text(lines(plan(listOf(described), descriptions = true).put.single().text).first("DESCRIPTION")!!.value))
        // Une description vide n'écrit pas de propriété, case cochée ou non.
        assertNull(lines(plan(listOf(task(2)), descriptions = true).put.single().text).first("DESCRIPTION"))
    }

    /** caldav-task-mirror R9: a task that did not change gives no write. */
    @Test
    fun anUnchangedTaskGivesNoWrite() {
        val tasks = listOf(task(1), task(2, priority = 2))
        val first = plan(tasks)
        assertEquals(2, first.put.size)
        val items = first.put.associate { it.name to it.hash }
        // Une autre heure de passage ne change rien : `DTSTAMP` n'entre pas dans l'empreinte.
        val later = TaskMirror.plan(tasks, emptyMap(), items, false, Instant.parse("2026-12-25T07:00:00Z"))
        assertEquals(MirrorPlan(emptyList(), emptyList()), later)
        // Un champ qui n'est pas publié (ici l'heure du dernier changement d'une tâche à faire) ne réécrit rien.
        assertTrue(plan(listOf(task(1, updatedAt = stamp), task(2, priority = 2)), items).put.isEmpty())
    }

    /** caldav-task-mirror R9: a task that changed gives one write, and only that one. */
    @Test
    fun aChangedTaskGivesOneWrite() {
        val items = plan(listOf(task(1), task(2))).put.associate { it.name to it.hash }
        val changed = plan(listOf(task(1), task(2, title = "Renamed")), items)
        assertEquals(listOf(TaskMirror.name(TaskMirror.uid(task(2), emptyMap()))), changed.put.map { it.name })
        assertTrue(changed.delete.isEmpty())
        assertEquals("Renamed", lines(changed.put.single().text).first("SUMMARY")!!.value)
        // Changer le choix des descriptions réécrit les tâches qui en ont une, pas les autres.
        val described = listOf(task(1, description = "Note"), task(2))
        val plain = plan(described).put.associate { it.name to it.hash }
        assertEquals(1, plan(described, plain, descriptions = true).put.size)
    }

    /** caldav-task-mirror R7: a task that is gone or out of the scope gives one deletion. */
    @Test
    fun aTaskGoneOrOutOfTheScopeGivesOneDeletion() {
        val items = plan(listOf(task(1), task(2), task(3))).put.associate { it.name to it.hash }
        val after = plan(listOf(task(1)), items)
        assertTrue(after.put.isEmpty())
        assertEquals(listOf(2L, 3L).map { TaskMirror.name(TaskMirror.uid(task(it), emptyMap())) }.sorted(), after.delete)
        // Un objet repris d'une liste déjà publiée (empreinte vide) est réécrit s'il est à publier, effacé sinon.
        val taken = mapOf(TaskMirror.name(TaskMirror.uid(task(1), emptyMap())) to "", "00000000000000aa.ics" to "")
        val takeOver = plan(listOf(task(1)), taken)
        assertEquals(1, takeOver.put.size)
        assertEquals(listOf("00000000000000aa.ics"), takeOver.delete)
    }

    /** caldav-task-mirror R13: the published identity is the one of the linked file, or the one its activation would give. */
    @Test
    fun theIdentityIsTheOneOfTheLinkedFile() {
        val one = task(1)
        assertEquals("legacy:task:1:${created.toEpochMilliseconds()}", TaskMirror.uid(one, emptyMap()))
        assertEquals("vtodo:abc", TaskMirror.uid(one, mapOf(1L to "vtodo:abc")))
        val put = plan(listOf(one), uids = mapOf(1L to "vtodo:abc")).put.single()
        assertEquals("vtodo:abc", lines(put.text).first("UID")!!.value)
        // Le nom de l'objet : 16 chiffres hexadécimaux, fonction de l'identité seule.
        assertTrue(Regex("[0-9a-f]{16}\\.ics").matches(put.name))
        assertEquals(put.name, TaskMirror.name("vtodo:abc"))
        assertTrue(TaskMirror.isOwnName(put.name))
        assertFalse(TaskMirror.isOwnName("t1.ics"))
        assertFalse(TaskMirror.isOwnName("0123456789ABCDEF.ics"))
    }

    /** caldav-task-mirror R8: the parent is written only when it is published too. */
    @Test
    fun theParentIsWrittenOnlyWhenItIsPublished() {
        val parent = task(1)
        val child = task(2, parentId = 1)
        val both = plan(listOf(parent, child)).put.associateBy { it.name }
        assertEquals(TaskMirror.uid(parent, emptyMap()), lines(both.getValue(TaskMirror.name(TaskMirror.uid(child, emptyMap()))).text).first("RELATED-TO")!!.value)
        assertNull(lines(plan(listOf(child)).put.single().text).first("RELATED-TO"))
    }
}
