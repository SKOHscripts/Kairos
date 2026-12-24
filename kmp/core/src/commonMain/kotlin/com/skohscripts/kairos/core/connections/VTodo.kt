package com.skohscripts.kairos.core.connections

import com.skohscripts.kairos.core.calendar.CalendarImport
import com.skohscripts.kairos.core.calendar.IcsComponent
import com.skohscripts.kairos.core.calendar.IcsParser
import com.skohscripts.kairos.core.calendar.IcsTime
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/**
 * Une tâche lue sur un serveur CalDAV (docs/spec/taches-caldav.md § Reading iCalendar) : ce que Kairos en reprend, rien de plus.
 * [title] peut être vide (l'appelant le nomme) ; [priority] suit l'échelle de Kairos (0 = P0) ; [open] : ni terminée ni annulée.
 */
data class RemoteTask(
    val uid: String,
    val title: String,
    val description: String,
    val due: LocalDate?,
    val priority: Int?,
    val open: Boolean,
)

/** Lecture des `VTODO` iCalendar (RFC 5545), pure. Répétitions, sous-tâches, catégories et alarmes ne sont pas lues. */
object VTodo {
    /**
     * Les tâches d'un objet du serveur (un `VCALENDAR`), dans l'ordre du texte ; un texte qui n'est pas un calendrier n'en donne
     * aucune. L'occurrence modifiée d'une tâche répétée (`RECURRENCE-ID`) n'est pas une tâche à part.
     */
    fun read(text: String, zone: TimeZone): List<RemoteTask> {
        val calendar = try {
            IcsParser.parse(text)
        } catch (e: IllegalArgumentException) {
            return emptyList()
        }
        return calendar.children("VTODO").filter { it.first("RECURRENCE-ID") == null }.mapNotNull { parse(it, zone) }
    }

    /** Un `VTODO` ; `null` sans `UID` (pas d'identité, donc impossible de ne la prendre qu'une fois). */
    fun parse(component: IcsComponent, zone: TimeZone): RemoteTask? {
        val uid = component.first("UID")?.value?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val status = component.first("STATUS")?.value?.trim()?.uppercase()
        return RemoteTask(
            uid = uid,
            title = component.first("SUMMARY")?.let { CalendarImport.title(it.value) }.orEmpty(),
            description = component.first("DESCRIPTION")?.let { IcsParser.text(it.value).trim() }.orEmpty(),
            due = component.first("DUE")?.let(IcsTime::of)?.let { dateOf(it, zone) },
            priority = priorityOf(component.first("PRIORITY")?.value?.trim()?.toIntOrNull()),
            // Certains clients ne posent que la date de fin, sans `STATUS`.
            open = status != "COMPLETED" && status != "CANCELLED" && component.first("COMPLETED") == null,
        )
    }

    /** Priorité iCalendar (1 la plus haute, 9 la plus basse, 0 indéfinie) vers celle de Kairos : 1-4 → P0, 5 → P1, 6-9 → P2. */
    fun priorityOf(ical: Int?): Int? = when (ical) {
        in 1..4 -> 0
        5 -> 1
        in 6..9 -> 2
        else -> null
    }

    /**
     * Le jour d'une échéance, comme `CalendarImport` lit celui d'une journée : le jour écrit pour une date, une heure sans fuseau
     * ou une heure d'un fuseau nommé (celui que son auteur a voulu) ; pour une heure UTC, le jour qu'il est alors dans [zone].
     */
    private fun dateOf(time: IcsTime, zone: TimeZone): LocalDate = when (time) {
        is IcsTime.Day -> time.date
        is IcsTime.Floating -> time.local.date
        is IcsTime.Zoned -> time.local.date
        is IcsTime.Utc -> time.instant.toLocalDateTime(zone).date
    }
}
