package com.skohscripts.kairos.core.connections

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Lecture d'une tâche iCalendar (docs/spec/taches-caldav.md). Les objets sont écrits à la façon de tasks.org, de Nextcloud Tasks,
 * de GNOME Agenda (Evolution) et de jtx Board, tels qu'un Radicale les garde ; les données sont inventées.
 */
class VTodoTest {
    private val paris = TimeZone.of("Europe/Paris")

    private fun todo(vararg lines: String) =
        (listOf("BEGIN:VCALENDAR", "VERSION:2.0", "PRODID:-//Test//Kairos//EN", "BEGIN:VTODO") + lines + listOf("END:VTODO", "END:VCALENDAR"))
            .joinToString("\r\n", postfix = "\r\n")

    private fun one(vararg lines: String): RemoteTask = VTodo.read(todo(*lines), paris).single()

    /** taches-caldav R16: the title and the description of a task are read. */
    @Test
    fun readsTitleAndDescription() {
        val task = one("UID:a1", "SUMMARY:Call the plumber", "DESCRIPTION:Before noon")
        assertEquals(RemoteTask("a1", "Call the plumber", "Before noon", due = null, priority = null, open = true), task)
    }

    /** taches-caldav R16: an empty title stays empty for the caller to name, and a long one is cut at 200 characters. */
    @Test
    fun anEmptyTitleStaysEmptyAndALongOneIsCut() {
        assertEquals("", one("UID:a1").title)
        assertEquals("", one("UID:a1", "SUMMARY:   ").title)
        assertEquals(200, one("UID:a1", "SUMMARY:" + "x".repeat(450)).title.length)
        assertEquals("Two words", one("UID:a1", "SUMMARY:  Two\\n   words ").title)
    }

    /** taches-caldav R16: `DUE` is read as a date, whether it is written as a date or as a date and a time. */
    @Test
    fun readsDueAsADateOrADateTimeInTheZone() {
        assertEquals(LocalDate(2026, 12, 30), one("UID:a1", "DUE;VALUE=DATE:20261230").due)
        assertEquals(LocalDate(2026, 12, 30), one("UID:a1", "DUE:20261230").due)
        // Une heure sans fuseau, ou dans un fuseau nommé : le jour écrit, celui que son auteur a voulu.
        assertEquals(LocalDate(2026, 12, 22), one("UID:a1", "DUE:20261222T180000").due)
        assertEquals(LocalDate(2026, 12, 22), one("UID:a1", "DUE;TZID=America/Los_Angeles:20261222T233000").due)
        // Une heure UTC : le jour qu'il est alors sur l'appareil (23 h 30 UTC, c'est déjà le lendemain à Paris).
        assertEquals(LocalDate(2026, 12, 23), one("UID:a1", "DUE:20261222T233000Z").due)
        assertEquals(LocalDate(2026, 12, 22), VTodo.read(todo("UID:a1", "DUE:20261222T233000Z"), TimeZone.UTC).single().due)
        assertNull(one("UID:a1", "DUE:tomorrow").due)
    }

    /** taches-caldav R16: priorities 1 to 4 give P0, 5 gives P1, 6 to 9 give P2, and 0, an absent or unreadable one give none. */
    @Test
    fun mapsThePrioritiesZeroToNine() {
        val expected = listOf(null, 0, 0, 0, 0, 1, 2, 2, 2, 2)
        for (ical in 0..9) assertEquals(expected[ical], one("UID:a1", "PRIORITY:$ical").priority, "PRIORITY:$ical")
        assertNull(one("UID:a1").priority)
        assertNull(one("UID:a1", "PRIORITY:high").priority)
        assertNull(VTodo.priorityOf(10))
        assertNull(VTodo.priorityOf(-1))
    }

    /** taches-caldav R16: a task without `UID` has no identity and is ignored. */
    @Test
    fun aTaskWithoutUidIsIgnored() {
        assertTrue(VTodo.read(todo("SUMMARY:No identity"), paris).isEmpty())
        assertTrue(VTodo.read(todo("UID:   ", "SUMMARY:Blank identity"), paris).isEmpty())
    }

    /** taches-caldav R16: escaped texts and folded lines are read as their author wrote them. */
    @Test
    fun readsEscapedTextsAndFoldedLines() {
        val task = one(
            "UID:a1",
            // Une ligne repliée reprend après le saut de ligne et **une** espace : celle qui sépare les mots est avant le pli.
            "SUMMARY:Book the train\\, window seat\\; second ",
            " class",
            "DESCRIPTION:Paris to Lyon\\nBefore Friday\\\\noon",
        )
        assertEquals("Book the train, window seat; second class", task.title)
        assertEquals("Paris to Lyon\nBefore Friday\\noon", task.description)
    }

    /** taches-caldav R16: objects written like those of tasks.org, Nextcloud Tasks, GNOME Calendar and jtx Board are read. */
    @Test
    fun readsTheExamplesOfRadicaleNextcloudTasksTasksOrgAndGnomeCalendar() {
        val tasksOrg = """
            BEGIN:VCALENDAR
            VERSION:2.0
            PRODID:+//IDN tasks.org//android-130500//EN
            BEGIN:VTODO
            DTSTAMP:20261220T091500Z
            UID:5120348716403228641
            CREATED:20261220T091400Z
            LAST-MODIFIED:20261220T091500Z
            SUMMARY:Call the plumber
            PRIORITY:1
            STATUS:NEEDS-ACTION
            DUE;TZID=Europe/Paris:20261222T180000
            X-APPLE-SORT-ORDER:788001300
            BEGIN:VALARM
            TRIGGER;RELATED=END:PT0S
            ACTION:DISPLAY
            DESCRIPTION:Default Tasks.org description
            END:VALARM
            END:VTODO
            END:VCALENDAR
        """.trimIndent()
        assertEquals(
            RemoteTask("5120348716403228641", "Call the plumber", "", LocalDate(2026, 12, 22), 0, open = true),
            VTodo.read(tasksOrg, paris).single(),
        )
        val nextcloud = """
            BEGIN:VCALENDAR
            VERSION:2.0
            PRODID:-//Nextcloud Tasks v0.16.1
            BEGIN:VTODO
            CREATED:20261218T101500
            DTSTAMP:20261218T101600
            LAST-MODIFIED:20261218T101600
            UID:f3b0c7e2-5d1a-4c1e-9a55-2f1c7a9e0b11
            SUMMARY:Book the train
            DESCRIPTION:Window seat
            PRIORITY:5
            PERCENT-COMPLETE:20
            STATUS:IN-PROCESS
            CATEGORIES:Travel
            DUE;VALUE=DATE:20261230
            END:VTODO
            END:VCALENDAR
        """.trimIndent()
        assertEquals(
            RemoteTask("f3b0c7e2-5d1a-4c1e-9a55-2f1c7a9e0b11", "Book the train", "Window seat", LocalDate(2026, 12, 30), 1, open = true),
            VTodo.read(nextcloud, paris).single(),
        )
        val gnome = """
            BEGIN:VCALENDAR
            CALSCALE:GREGORIAN
            PRODID:-//Ximian//NONSGML Evolution Calendar//EN
            VERSION:2.0
            BEGIN:VTODO
            UID:5c1d2e3f4a5b6c7d8e9f0a1b2c3d4e5f6a7b8c9d
            DTSTAMP:20261219T070000Z
            SUMMARY:Renew the passport
            PRIORITY:9
            CLASS:PUBLIC
            SEQUENCE:2
            CREATED:20261219T070000Z
            LAST-MODIFIED:20261219T070500Z
            END:VTODO
            END:VCALENDAR
        """.trimIndent()
        assertEquals(
            RemoteTask("5c1d2e3f4a5b6c7d8e9f0a1b2c3d4e5f6a7b8c9d", "Renew the passport", "", null, 2, open = true),
            VTodo.read(gnome, paris).single(),
        )
        val jtx = """
            BEGIN:VCALENDAR
            VERSION:2.0
            PRODID:-//TechBee e.U.//jtx Board 2.9.3//EN
            BEGIN:VTODO
            UID:1766224800000-9b1f6f0e-2c5d-4d7a-8a13-0d4f1c2b3a45@at.techbee.jtx
            DTSTAMP:20261221T100000Z
            SUMMARY:Send the report
            STATUS:COMPLETED
            PERCENT-COMPLETE:100
            COMPLETED:20261221T100000Z
            END:VTODO
            END:VCALENDAR
        """.trimIndent()
        assertFalse(VTodo.read(jtx, paris).single().open)
    }

    /** taches-caldav R17: a completed task and a cancelled one are not open, however their author says it. */
    @Test
    fun completedAndCancelledTasksAreSetAside() {
        assertTrue(one("UID:a1").open)
        assertTrue(one("UID:a1", "STATUS:NEEDS-ACTION").open)
        assertTrue(one("UID:a1", "STATUS:IN-PROCESS").open)
        assertFalse(one("UID:a1", "STATUS:COMPLETED").open)
        assertFalse(one("UID:a1", "STATUS:completed").open)
        assertFalse(one("UID:a1", "STATUS:CANCELLED").open)
        // Certains clients ne posent que la date de fin.
        assertFalse(one("UID:a1", "COMPLETED:20261221T100000Z").open)
    }

    /** taches-caldav R16: the changed occurrence of a repeating task is not a task of its own, and events are not tasks. */
    @Test
    fun onlyTheTasksOfAnObjectAreRead() {
        val text = listOf(
            "BEGIN:VCALENDAR", "VERSION:2.0",
            "BEGIN:VEVENT", "UID:e1", "DTSTART:20261222T090000Z", "SUMMARY:Meeting", "END:VEVENT",
            "BEGIN:VTODO", "UID:a1", "SUMMARY:Water the plants", "RRULE:FREQ=WEEKLY", "END:VTODO",
            "BEGIN:VTODO", "UID:a1", "RECURRENCE-ID:20261228T090000Z", "SUMMARY:Water the plants, twice", "END:VTODO",
            "END:VCALENDAR",
        ).joinToString("\n")
        assertEquals(listOf("Water the plants"), VTodo.read(text, paris).map { it.title })
        assertTrue(VTodo.read("not a calendar", paris).isEmpty())
    }
}
