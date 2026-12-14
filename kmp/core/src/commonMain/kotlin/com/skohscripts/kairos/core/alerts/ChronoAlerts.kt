package com.skohscripts.kairos.core.alerts

import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** Les trois alertes du chrono (docs/spec/temps-reel-chrono.md § Alertes). */
enum class ChronoAlertKind { OVER, IDLE, POMODORO }

/**
 * Une alerte et l'instant où son seuil est franchi. [minutes] est la durée à
 * citer : le total estimé atteint (dépassement), la session en cours (oubli),
 * ou la durée de focus (pause). [breakMinutes] : la pause attend la fin prévue de la tâche et se dit avec le dépassement,
 * qui cite alors la séquence de travail continu (docs/spec/pauses-pomodoro.md § La cloche attend la fin de la tâche).
 */
data class ChronoAlert(val kind: ChronoAlertKind, val at: Instant, val minutes: Int, val breakMinutes: Int? = null)

/**
 * Quand notifier (pur). Les seuils sont vérifiés chaque seconde dans la
 * page ; ici, les instants de franchissement se calculent d'avance, ce qui
 * sert aussi aux alarmes Android, programmées même application fermée.
 */
object ChronoAlerts {
    /** Report de la cloche de pause jusqu'à la fin prévue de la tâche, au plus (choix du propriétaire, 2026-12-13). */
    val BREAKPOINT_WAIT: Duration = 15.minutes

    /**
     * Seuils d'une session démarrée à [startedAt], [baseMinutes] étant le temps
     * déjà passé sur la tâche avant elle (manuel compris). Un seuil à 0 ou
     * sans estimation est désactivé. Dépassement : total ≥ estimé ; oubli :
     * durée de **la session** ≥ seuil.
     *
     * Pause (docs/spec/pauses-pomodoro.md) : le seuil porte sur le travail continu, [focusBeforeMinutes] étant la séquence déjà
     * faite avant la session (`FocusStretch.minutesBefore`) ; une séquence déjà au seuil ne sonne plus. Si le dépassement tombe
     * après l'instant de pause et au plus [BREAKPOINT_WAIT] plus tard, la pause attend la fin de la tâche : pas d'alerte de pause,
     * le dépassement la dit ([ChronoAlert.breakMinutes]).
     */
    fun thresholds(
        startedAt: Instant,
        baseMinutes: Int,
        estimateMinutes: Int?,
        idleMinutes: Int,
        pomodoroMinutes: Int,
        focusBeforeMinutes: Int = 0,
    ): List<ChronoAlert> = buildList {
        val estimate = estimateMinutes?.takeIf { it > 0 }
        val overLeft = estimate?.let { maxOf(0, it - baseMinutes) } ?: 0
        val overAt = estimate?.let { startedAt + overLeft.minutes }
        val pauseAt = if (pomodoroMinutes > 0 && focusBeforeMinutes < pomodoroMinutes) startedAt + (pomodoroMinutes - focusBeforeMinutes).minutes else null
        val deferred = pauseAt != null && overAt != null && overAt > pauseAt && overAt <= pauseAt + BREAKPOINT_WAIT
        if (estimate != null && overAt != null) {
            add(ChronoAlert(ChronoAlertKind.OVER, overAt, estimate, breakMinutes = if (deferred) focusBeforeMinutes + overLeft else null))
        }
        if (idleMinutes > 0) add(ChronoAlert(ChronoAlertKind.IDLE, startedAt + idleMinutes.minutes, idleMinutes))
        if (pauseAt != null && !deferred) add(ChronoAlert(ChronoAlertKind.POMODORO, pauseAt, pomodoroMinutes))
    }

    /**
     * Seuils franchis dans `]since, now]` : seuls ceux qui passent **pendant**
     * qu'on observe notifient ; un seuil déjà dépassé quand l'observation
     * commence ne notifie jamais (anti-répétition).
     */
    fun crossed(alerts: List<ChronoAlert>, since: Instant, now: Instant): List<ChronoAlert> =
        alerts.filter { it.at > since && it.at <= now }

    /** Seuils encore à venir après [now] (alarmes à programmer). */
    fun upcoming(alerts: List<ChronoAlert>, now: Instant): List<ChronoAlert> = alerts.filter { it.at > now }

    /**
     * Garde-fou (docs/spec/temps-reel-chrono.md § Garde-fou, issue #220) : l'instant où la session démarrée à [startedAt]
     * est close d'office, `début + limite` ; nul si [limitMinutes] vaut 0 ou moins (jamais).
     */
    fun autoStopAt(startedAt: Instant, limitMinutes: Int): Instant? = if (limitMinutes > 0) startedAt + limitMinutes.minutes else null

    /** Les seuils situés avant l'arrêt [stopAt] : une session close ne notifie plus (ni bandeau ni alarme). */
    fun beforeStop(alerts: List<ChronoAlert>, stopAt: Instant?): List<ChronoAlert> =
        if (stopAt == null) alerts else alerts.filter { it.at < stopAt }
}
