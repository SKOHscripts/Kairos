package com.skohscripts.kairos.core.calendar

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/**
 * Écriture iCalendar (RFC 5545), pure (docs/spec/caldav-task-mirror.md § Writing iCalendar) : un `VCALENDAR` d'un seul composant,
 * les textes échappés, les lignes repliées à 75 octets et terminées par `CRLF`. Ce que [IcsParser] relit à l'identique.
 */
object IcsWriter {
    const val PRODID = "-//Kairos//Kairos//EN"

    /** Longueur d'une ligne physique, en octets UTF-8, fin de ligne non comprise (RFC 5545 § 3.1). */
    private const val MAX_OCTETS = 75

    /**
     * Valeur `TEXT` : `\`, `;` et `,` échappés, toute fin de ligne (`LF`, `CRLF`, `CR`) écrite `\n`. Les autres caractères de
     * commande, que le format interdit, sont retirés ; la tabulation reste.
     */
    fun escape(text: String): String {
        val out = StringBuilder(text.length + 8)
        var i = 0
        while (i < text.length) {
            val c = text[i]
            when {
                c == '\\' -> out.append("\\\\")
                c == ';' -> out.append("\\;")
                c == ',' -> out.append("\\,")
                c == '\n' -> out.append("\\n")
                c == '\r' -> {
                    out.append("\\n")
                    if (i + 1 < text.length && text[i + 1] == '\n') i++
                }
                c == '\t' -> out.append(c)
                c < ' ' || c == '\u007F' -> Unit
                else -> out.append(c)
            }
            i++
        }
        return out.toString()
    }

    /**
     * Une ligne logique en lignes physiques d'au plus 75 octets, `CRLF` compris à la fin : chaque suite commence par une espace,
     * qui compte dans ses 75 octets. Un caractère n'est jamais coupé, une paire de substitution non plus.
     */
    fun fold(line: String): String {
        val out = StringBuilder(line.length + 16)
        var octets = 0
        var i = 0
        while (i < line.length) {
            val c = line[i]
            val pair = c.isHighSurrogate() && i + 1 < line.length && line[i + 1].isLowSurrogate()
            val size = when {
                pair -> 4
                c.code < 0x80 -> 1
                c.code < 0x800 -> 2
                else -> 3
            }
            if (octets + size > MAX_OCTETS) {
                out.append("\r\n ")
                octets = 1
            }
            out.append(c)
            if (pair) out.append(line[i + 1])
            octets += size
            i += if (pair) 2 else 1
        }
        return out.append("\r\n").toString()
    }

    /** Un `VCALENDAR` (`VERSION`, `PRODID`) d'un seul composant [component], dont [lines] sont les lignes logiques déjà échappées. */
    fun calendar(component: String, lines: List<String>): String = buildString {
        append(fold("BEGIN:VCALENDAR")).append(fold("VERSION:2.0")).append(fold("PRODID:$PRODID")).append(fold("BEGIN:$component"))
        lines.forEach { append(fold(it)) }
        append(fold("END:$component")).append(fold("END:VCALENDAR"))
    }

    /** Un instant en `DATE-TIME` UTC : `20261224T101530Z`, à la seconde. */
    fun utc(instant: Instant): String {
        val t = instant.toLocalDateTime(TimeZone.UTC)
        return date(t.date) + "T" + two(t.hour) + two(t.minute) + two(t.second) + "Z"
    }

    /** Un jour en `DATE` : `20261224`. */
    fun date(date: LocalDate): String = date.year.toString().padStart(4, '0') + two(date.month.ordinal + 1) + two(date.day)

    private fun two(value: Int): String = value.toString().padStart(2, '0')
}
