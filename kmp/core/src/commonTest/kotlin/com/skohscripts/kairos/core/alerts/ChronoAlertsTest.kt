package com.skohscripts.kairos.core.alerts

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class ChronoAlertsTest {
    private val start = Instant.parse("2026-07-02T09:00:00Z")

    @Test
    fun thresholds_follow_the_reference() {
        val alerts = ChronoAlerts.thresholds(start, baseMinutes = 20, estimateMinutes = 45, idleMinutes = 180, pomodoroMinutes = 50)
        assertEquals(
            listOf(
                ChronoAlert(ChronoAlertKind.OVER, start + 25.minutes, 45),
                ChronoAlert(ChronoAlertKind.IDLE, start + 180.minutes, 180),
                ChronoAlert(ChronoAlertKind.POMODORO, start + 50.minutes, 50),
            ),
            alerts,
        )
    }

    @Test
    fun zero_or_missing_thresholds_are_disabled() {
        assertEquals(emptyList(), ChronoAlerts.thresholds(start, 0, null, 0, 0))
        assertEquals(emptyList(), ChronoAlerts.thresholds(start, 0, 0, 0, 0))
    }

    @Test
    fun only_thresholds_crossed_while_watching_notify() {
        // Déjà au-delà de l'estimé au démarrage : jamais notifié.
        val alerts = ChronoAlerts.thresholds(start, baseMinutes = 60, estimateMinutes = 45, idleMinutes = 0, pomodoroMinutes = 50)
        assertEquals(start, alerts.first().at)
        assertEquals(emptyList(), ChronoAlerts.crossed(alerts, since = start, now = start + 10.minutes))
        assertEquals(listOf(ChronoAlertKind.POMODORO), ChronoAlerts.crossed(alerts, start + 49.minutes, start + 50.minutes).map { it.kind })
        assertEquals(emptyList(), ChronoAlerts.crossed(alerts, start + 50.minutes, start + 51.minutes))
        assertEquals(listOf(ChronoAlertKind.POMODORO), ChronoAlerts.upcoming(alerts, start + 1.minutes).map { it.kind })
    }

    @Test
    fun the_guard_stops_at_start_plus_the_limit_and_drops_later_thresholds() {
        // docs/spec/temps-reel-chrono.md § Garde-fou (issue #220).
        assertEquals(start + 240.minutes, ChronoAlerts.autoStopAt(start, 240))
        assertEquals(null, ChronoAlerts.autoStopAt(start, 0))
        val alerts = ChronoAlerts.thresholds(start, baseMinutes = 0, estimateMinutes = 300, idleMinutes = 180, pomodoroMinutes = 50)
        val stop = ChronoAlerts.autoStopAt(start, 180)
        // Le seuil d'oubli tombe à l'instant d'arrêt : la session est close, il ne sonne pas ; le dépassement (300) non plus.
        assertEquals(listOf(ChronoAlertKind.POMODORO), ChronoAlerts.beforeStop(alerts, stop).map { it.kind })
        assertEquals(alerts, ChronoAlerts.beforeStop(alerts, null))
    }

    @Test
    fun the_break_counts_continuous_work_and_never_rings_twice_for_a_stretch() {
        // docs/spec/pauses-pomodoro.md § Compte continu : 35 min déjà faites avant la session, seuil 50 → 15 min plus tard.
        val alerts = ChronoAlerts.thresholds(start, 0, null, 0, pomodoroMinutes = 50, focusBeforeMinutes = 35)
        assertEquals(listOf(ChronoAlert(ChronoAlertKind.POMODORO, start + 15.minutes, 50)), alerts)
        assertEquals(emptyList(), ChronoAlerts.thresholds(start, 0, null, 0, pomodoroMinutes = 50, focusBeforeMinutes = 50))
    }

    @Test
    fun the_break_waits_for_the_task_end_when_it_is_at_most_fifteen_minutes_later() {
        // 10 min avant la session : pause à +40 ; 20 min déjà passées sur la tâche estimée à 70 : fin prévue à +50. Une seule
        // alerte, le dépassement, qui cite la séquence (10 + 50 = 60 min).
        val merged = ChronoAlerts.thresholds(start, baseMinutes = 20, estimateMinutes = 70, idleMinutes = 0, pomodoroMinutes = 50, focusBeforeMinutes = 10)
        assertEquals(listOf(ChronoAlert(ChronoAlertKind.OVER, start + 50.minutes, 70, breakMinutes = 60)), merged)
        // Pile 15 min plus tard : encore fusionnées.
        val edge = ChronoAlerts.thresholds(start, 0, 65, 0, 50)
        assertEquals(listOf(ChronoAlertKind.OVER), edge.map { it.kind })
        assertEquals(65, edge.single().breakMinutes)
    }

    @Test
    fun the_break_rings_at_the_threshold_when_the_end_is_far_or_already_before() {
        val far = ChronoAlerts.thresholds(start, 0, 66, 0, 50)
        assertEquals(listOf(ChronoAlertKind.OVER to null, ChronoAlertKind.POMODORO to null), far.map { it.kind to it.breakMinutes })
        val before = ChronoAlerts.thresholds(start, 0, 40, 0, 50)
        assertEquals(listOf(start + 40.minutes, start + 50.minutes), before.map { it.at })
        assertEquals(listOf(null, null), before.map { it.breakMinutes })
    }
}
