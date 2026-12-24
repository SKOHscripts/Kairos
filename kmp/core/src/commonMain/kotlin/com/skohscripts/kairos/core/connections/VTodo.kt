package com.skohscripts.kairos.core.connections

import com.skohscripts.kairos.core.calendar.CalendarImport
import com.skohscripts.kairos.core.calendar.IcsComponent
import com.skohscripts.kairos.core.calendar.IcsParser
import com.skohscripts.kairos.core.calendar.IcsTime
import com.skohscripts.kairos.core.calendar.IcsWriter
import com.skohscripts.kairos.core.model.Task
import com.skohscripts.kairos.core.model.TaskStatus
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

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

/**
 * Lecture et écriture des `VTODO` iCalendar (RFC 5545), pures. Lecture (boîte de réception) : répétitions, sous-tâches,
 * catégories et alarmes ne sont pas lues. Écriture (miroir, docs/spec/caldav-task-mirror.md) : [write].
 */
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

    /** Priorité de Kairos vers iCalendar, les trois valeurs que les clients courants montrent : P0 → 1, P1 → 5, P2 → 9. */
    fun icalPriority(priority: Int): Int = when (priority) {
        0 -> 1
        1 -> 5
        else -> 9
    }

    /**
     * Le `VCALENDAR` d'une tâche publiée par le miroir (docs/spec/caldav-task-mirror.md R8) : `UID` = [uid], le titre, l'échéance
     * en date, la priorité si elle est renseignée, l'état (à faire, ou terminée à l'heure de son dernier changement), le parent
     * [parentUid] s'il est publié, la description si [withDescription] et qu'elle n'est pas vide. Aucune propriété `X-` : rien
     * que Kairos aurait à relire. [stamp] : l'heure du passage, qui écrit `DTSTAMP` et `LAST-MODIFIED` ; `null` pour le texte
     * dont `TaskMirror` prend l'empreinte, où ni l'un ni l'autre ne doit entrer.
     */
    fun write(task: Task, uid: String, parentUid: String?, withDescription: Boolean, stamp: Instant?): String {
        val lines = ArrayList<String>(12)
        lines += "UID:" + IcsWriter.escape(uid)
        if (stamp != null) {
            lines += "DTSTAMP:" + IcsWriter.utc(stamp)
            lines += "LAST-MODIFIED:" + IcsWriter.utc(task.updatedAt)
        }
        lines += "SUMMARY:" + IcsWriter.escape(task.title)
        task.deadline?.let { lines += "DUE;VALUE=DATE:" + IcsWriter.date(it) }
        task.priority?.takeIf { it in 0..2 }?.let { lines += "PRIORITY:" + icalPriority(it) }
        if (task.status == TaskStatus.DONE) {
            lines += "STATUS:COMPLETED"
            lines += "COMPLETED:" + IcsWriter.utc(task.updatedAt)
            // Certains clients ne cochent une tâche que sur son avancement.
            lines += "PERCENT-COMPLETE:100"
        } else {
            lines += "STATUS:NEEDS-ACTION"
        }
        parentUid?.let { lines += "RELATED-TO;RELTYPE=PARENT:" + IcsWriter.escape(it) }
        if (withDescription && task.description.isNotBlank()) lines += "DESCRIPTION:" + IcsWriter.escape(task.description.trim())
        return IcsWriter.calendar("VTODO", lines)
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
