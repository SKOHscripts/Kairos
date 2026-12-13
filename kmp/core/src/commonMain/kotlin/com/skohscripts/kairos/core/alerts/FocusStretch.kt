package com.skohscripts.kairos.core.alerts

import com.skohscripts.kairos.core.model.Task
import com.skohscripts.kairos.core.model.TaskStatus
import com.skohscripts.kairos.core.model.WorkSession
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * Travail continu (docs/spec/pauses-pomodoro.md § Compte continu) : les sessions de chrono qui se suivent, sur n'importe quelles
 * tâches, forment une séquence tant que l'écart entre deux sessions reste sous [BREAK_GAP]. La fatigue suit le temps travaillé,
 * pas le nombre de tâches ; un arrêt de [BREAK_GAP] ou plus est une vraie pause.
 */
object FocusStretch {
    /** Écart qui fait une pause (choix du propriétaire, 2026-12-13 ; valeur de conception, pas de mesure). */
    val BREAK_GAP: Duration = 5.minutes

    /**
     * Minutes de la séquence **avant** [start] : les sessions closes qui finissent au plus tard à [start], remontées de la plus
     * récente à la plus ancienne tant que chacune finit moins de [BREAK_GAP] avant le début de la suivante. Une session qui
     * finit après le maillon courant (chevauchement) est sautée. Les temps saisis à la main n'ont pas d'heure : ils n'y entrent pas.
     */
    fun minutesBefore(sessions: List<WorkSession>, start: Instant): Int {
        var cursor = start
        var total = Duration.ZERO
        val closed = sessions.filter { it.endedAt != null && it.endedAt <= start }.sortedByDescending { it.endedAt }
        for (s in closed) {
            val end = s.endedAt!!
            if (end > cursor) continue
            if (cursor - end >= BREAK_GAP) break
            if (s.startedAt < end) total += end - s.startedAt
            cursor = minOf(cursor, s.startedAt)
        }
        return total.inWholeMinutes.toInt()
    }

    /**
     * Pause proposée à la coche « Fait » (docs/spec/pauses-pomodoro.md § Pause proposée) : la durée de la séquence qui s'achève
     * avec la session close [sessionId], si sa tâche est faite, le seuil [pomodoroMinutes] non nul et la séquence au seuil ;
     * sinon `null`.
     */
    fun afterDone(sessions: List<WorkSession>, tasks: List<Task>, sessionId: Long, pomodoroMinutes: Int): Int? {
        if (pomodoroMinutes <= 0) return null
        val session = sessions.firstOrNull { it.id == sessionId } ?: return null
        val end = session.endedAt ?: return null
        if (tasks.firstOrNull { it.id == session.taskId }?.status != TaskStatus.DONE) return null
        val stretch = minutesBefore(sessions, session.startedAt) + maxOf(Duration.ZERO, end - session.startedAt).inWholeMinutes.toInt()
        return stretch.takeIf { it >= pomodoroMinutes }
    }
}
