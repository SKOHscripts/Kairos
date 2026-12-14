package com.skohscripts.kairos.core.alerts

import com.skohscripts.kairos.core.model.Task
import com.skohscripts.kairos.core.model.TaskStatus
import com.skohscripts.kairos.core.model.WorkSession
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** Travail continu (docs/spec/pauses-pomodoro.md § Compte continu). */
class FocusStretchTest {
    private val t0 = Instant.parse("2026-12-13T09:00:00Z")

    private fun session(id: Long, task: Long, from: Int, to: Int?) =
        WorkSession(id, task, t0 + from.minutes, to?.let { t0 + it.minutes }, t0)

    @Test
    fun chainedSessionsOnAnyTaskAddUp() {
        // 30 min sur la tâche 1, 2 min d'écart, 25 min sur la tâche 2, 4 min d'écart : la séquence fait 55 min au début de la 3e.
        val sessions = listOf(session(1, 1, 0, 30), session(2, 2, 32, 57))
        assertEquals(55, FocusStretch.minutesBefore(sessions, t0 + 61.minutes))
    }

    @Test
    fun aGapOfFiveMinutesOrMoreIsABreak() {
        val sessions = listOf(session(1, 1, 0, 30), session(2, 2, 35, 50))
        assertEquals(15, FocusStretch.minutesBefore(sessions, t0 + 52.minutes))
        // Cinq minutes pile entre la dernière session et le nouveau chrono : le compte repart de zéro.
        assertEquals(0, FocusStretch.minutesBefore(sessions, t0 + 55.minutes))
    }

    @Test
    fun runningOverlappingAndLaterSessionsAreIgnored() {
        val sessions = listOf(
            session(1, 1, 0, 20),
            session(2, 2, 10, 22), // chevauche la 1 : comptée, puis la 1 finit après le nouveau maillon et est sautée
            session(3, 3, 25, null), // en cours
            session(4, 4, 40, 45), // après le début
        )
        assertEquals(12, FocusStretch.minutesBefore(sessions, t0 + 25.minutes))
    }

    @Test
    fun breakProposedOnDoneOnlyForADoneTaskAndAStretchAtTheThreshold() {
        val now = t0
        val done = Task(id = 2, title = "b", status = TaskStatus.DONE, createdAt = now, updatedAt = now)
        val todo = done.copy(id = 1, status = TaskStatus.TODO)
        val sessions = listOf(session(1, 1, 0, 30), session(2, 2, 32, 55))
        assertEquals(53, FocusStretch.afterDone(sessions, listOf(todo, done), 2, 50))
        assertNull(FocusStretch.afterDone(sessions, listOf(todo, done), 2, 60), "sous le seuil")
        assertNull(FocusStretch.afterDone(sessions, listOf(todo, done), 2, 0), "seuil désactivé")
        assertNull(FocusStretch.afterDone(sessions, listOf(todo, done), 1, 20), "tâche pas faite")
        assertNull(FocusStretch.afterDone(listOf(session(2, 2, 0, null)), listOf(done), 2, 1), "session encore ouverte")
    }
}
