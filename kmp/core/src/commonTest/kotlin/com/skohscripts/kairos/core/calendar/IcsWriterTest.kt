package com.skohscripts.kairos.core.calendar

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Écriture iCalendar (docs/spec/caldav-task-mirror.md § Writing iCalendar). Données inventées. */
class IcsWriterTest {
    private fun logical(text: String): List<String> = IcsParser.unfold(text)

    /** caldav-task-mirror R8: a text value is escaped as RFC 5545 asks, and no control character is written. */
    @Test
    fun escapesTexts() {
        assertEquals("a\\\\b\\;c\\,d", IcsWriter.escape("a\\b;c,d"))
        assertEquals("one\\ntwo\\nthree\\nfour", IcsWriter.escape("one\ntwo\r\nthree\rfour"))
        assertEquals("tab\there", IcsWriter.escape("tab\there"))
        assertEquals("bell", IcsWriter.escape("be\u0007ll\u0000"))
        // Deux-points et guillemets ne s'échappent pas dans une valeur.
        assertEquals("10:30 \"sharp\"", IcsWriter.escape("10:30 \"sharp\""))
    }

    /** caldav-task-mirror R8: a line longer than 75 octets is folded, without cutting a character. */
    @Test
    fun foldsLinesAtSeventyFiveOctets() {
        val title = "Réserver l’hôtel à Besançon 🏨 pour la conférence de février, chambre calme côté cour, deux nuits, " +
            "petit-déjeuner compris 🥐, et demander une facture au nom de l’association des amis du musée"
        val text = IcsWriter.calendar("VTODO", listOf("SUMMARY:" + IcsWriter.escape(title)))
        val physical = text.split("\r\n").filter { it.isNotEmpty() }
        assertTrue(physical.all { it.encodeToByteArray().size <= 75 }, physical.joinToString("\n"))
        val continuation = physical.filter { it.startsWith(" ") }
        assertTrue(continuation.size >= 2)
        // Chaque morceau est un texte UTF-8 complet : aucun caractère coupé, aucune paire de substitution séparée.
        assertTrue(physical.all { it == it.encodeToByteArray().decodeToString() })
        assertEquals(title, IcsParser.text(IcsParser.property(logical(text).single { it.startsWith("SUMMARY") })!!.value))
        // Une ligne de 75 octets exactement n'est pas repliée.
        val exact = "X:" + "a".repeat(73)
        assertEquals(exact + "\r\n", IcsWriter.fold(exact))
        assertEquals("X:" + "a".repeat(73) + "\r\n a\r\n", IcsWriter.fold(exact + "a"))
    }

    /** caldav-task-mirror R8: every line ends with CRLF, the last one included. */
    @Test
    fun endsLinesWithCrlf() {
        val text = IcsWriter.calendar("VTODO", listOf("UID:a", "SUMMARY:b"))
        assertEquals(
            "BEGIN:VCALENDAR\r\nVERSION:2.0\r\nPRODID:-//Kairos//Kairos//EN\r\nBEGIN:VTODO\r\nUID:a\r\nSUMMARY:b\r\nEND:VTODO\r\nEND:VCALENDAR\r\n",
            text,
        )
        assertTrue(text.replace("\r\n", "").none { it == '\r' || it == '\n' })
    }

    /** caldav-task-mirror R8: what is written is read back identically by `IcsParser`. */
    @Test
    fun whatIsWrittenIsReadBackIdenticallyByIcsParser() {
        val values = listOf(
            "Plain",
            "Semi;colon, comma and back\\slash",
            "Two\nlines\n\nand a blank one",
            "Ünïcödé — « guillemets » ’ 日本語 🗓️ " + "long ".repeat(40),
            "Ends with a backslash\\",
            "name:value;param=\"x\"",
        )
        val text = IcsWriter.calendar("VTODO", values.mapIndexed { index, value -> "X-V$index:" + IcsWriter.escape(value) })
        val todo = IcsParser.parse(text).children("VTODO").single()
        assertEquals(values, values.indices.map { IcsParser.text(todo.first("X-V$it")!!.value) })
        assertEquals("2.0", IcsParser.parse(text).first("VERSION")!!.value)
    }
}
