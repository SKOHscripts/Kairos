package com.skohscripts.kairos.ui.chrono

import kotlinx.datetime.TimeZone
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.produceState
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.skohscripts.kairos.core.alerts.Bell
import com.skohscripts.kairos.core.alerts.ChronoAlerts
import com.skohscripts.kairos.core.alerts.FocusStretch
import com.skohscripts.kairos.core.engine.DurationEstimator
import com.skohscripts.kairos.core.engine.TimeTracking
import com.skohscripts.kairos.core.model.KairosSnapshot
import com.skohscripts.kairos.core.model.WorkSession
import com.skohscripts.kairos.ui.app.AppServices
import com.skohscripts.kairos.ui.generated.resources.Res
import com.skohscripts.kairos.ui.generated.resources.alert_close
import com.skohscripts.kairos.ui.icons.KairosIcons
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** Minutes déjà passées sur la tâche du chrono **avant** la session en cours (sessions closes et saisie manuelle). */
fun baseMinutes(snapshot: KairosSnapshot, running: WorkSession): Int {
    val closed = snapshot.workSessions.filter { it.taskId == running.taskId && it.id != running.id }
    val manual = snapshot.tasks.firstOrNull { it.id == running.taskId }?.manualTimeSpentMinutes ?: 0
    // Sessions closes : l'instant courant ne sert pas, sauf à une session restée ouverte par erreur (comptée nulle, comme avant).
    return TimeTracking.withoutOverlaps(closed, Instant.DISTANT_PAST).sumOf { TimeTracking.sessionMinutes(it, it.endedAt ?: it.startedAt) } + manual
}

/** Minutes écoulées depuis [start], plus [base], rafraîchies chaque seconde (minuteur vivant). */
@Composable
fun rememberLiveMinutes(start: Instant, base: Int, clock: Clock): State<Int> = produceState(base + minutesSince(start, clock.now()), start, base) {
    while (true) {
        value = base + minutesSince(start, clock.now())
        delay(1_000)
    }
}

private fun minutesSince(start: Instant, now: Instant) = maxOf(0L, (now - start).inWholeSeconds / 60).toInt()

/**
 * Veille du chrono, pour toute l'application (docs/spec/temps-reel-chrono.md
 * § Alertes) : chaque seconde, le titre de fenêtre montre le temps qui tourne ;
 * un seuil franchi **pendant** la veille ajoute un bandeau (toujours), une
 * notification système (`notifyChrono`, issue #219 : tout de suite, même sur Android), et à défaut le
 * titre clignotant pendant une minute ; les cloches, si elles sont activées, sonnent à chaque alerte (issue #234).
 *
 * Pause (docs/spec/pauses-pomodoro.md) : le seuil porte sur le travail continu d'avant la session ; quand la session qui tournait
 * se ferme sur une tâche faite au bout d'une séquence au seuil, un bandeau propose la pause, sans notification ni cloche.
 */
@Composable
fun ChronoWatcher(services: AppServices, alerts: SnapshotStateList<String>) {
    val snapshot by services.repository.personalSnapshot.collectAsState()
    val running = TimeTracking.runningSession(snapshot.workSessions)
    val task = running?.let { r -> snapshot.tasks.firstOrNull { it.id == r.taskId } }
    val base = running?.let { baseMinutes(snapshot, it) } ?: 0
    val focusBefore = running?.let { FocusStretch.minutesBefore(snapshot.workSessions, it.startedAt) } ?: 0
    val settings = snapshot.settings
    val notifier = services.notifier
    val clock = services.clock

    // L'estimation attendue : explicite, sinon la durée apprise fiable (docs/spec/durees-apprises.md) ; l'alerte « dépassement » la suit.
    val expected = task?.let { DurationEstimator.effectiveMinutes(it, snapshot, services.clock.now(), TimeZone.currentSystemDefault()) }

    // Pause proposée à la coche « Fait » : la session qui tournait vient de se fermer (arrêt, « Fait », « Fait, suivante »).
    val last = remember { LastSession() }
    LaunchedEffect(running?.id) {
        val previous = last.id
        last.id = running?.id
        if (previous == null || previous == running?.id) return@LaunchedEffect
        val now = services.repository.personalSnapshot.value
        FocusStretch.afterDone(now.workSessions, now.tasks, previous, now.settings.pomodoroFocusMinutes)?.let { minutes ->
            val title = now.workSessions.firstOrNull { it.id == previous }?.let { s -> now.tasks.firstOrNull { it.id == s.taskId }?.title }
            alerts += listOfNotNull(title, ChronoTexts.breakMoment(minutes)).joinToString(" · ")
        }
    }

    LaunchedEffect(
        running?.id, task?.title, expected, base, focusBefore,
        settings.timerIdleAlertMinutes, settings.pomodoroFocusMinutes, settings.timerAlertSound, settings.timerAutoStop,
    ) {
        if (running == null || task == null) {
            notifier.setTitle(null)
            return@LaunchedEffect
        }
        // Garde-fou (docs/spec/temps-reel-chrono.md § Garde-fou) : instant de l'arrêt d'office ; les seuils d'après ne sonnent pas.
        val stopAt = ChronoAlerts.autoStopAt(running.startedAt, settings.timerAutoStop)
        val thresholds = ChronoAlerts.beforeStop(
            ChronoAlerts.thresholds(running.startedAt, base, expected, settings.timerIdleAlertMinutes, settings.pomodoroFocusMinutes, focusBefore),
            stopAt,
        )
        var since = clock.now()
        var flashUntil = Instant.DISTANT_PAST
        var flashText = ""
        var flashOn = false
        try {
            while (true) {
                val now = clock.now()
                // Vérifié dès le premier tour, contrairement aux alertes : une session ouverte après la limite (application
                // fermée, téléphone éteint) est close à l'ouverture, à l'instant limite.
                if (stopAt != null && now >= stopAt) {
                    // Fermer la session relance la veille (la session disparaît) : le bandeau ne doit pas être annulé en route.
                    withContext(NonCancellable) {
                        if (services.repository.stopTimerAt(running.id, stopAt)) {
                            val body = ChronoTexts.autoStopBody(settings.timerAutoStop)
                            alerts += "${task.title} · $body"
                            val sent = notifier.notifyChrono(ChronoTexts.alertTitle(task.title), body, "AUTO_STOP")
                            if (settings.timerAlertSound && !(sent && notifier.ringsWithNotification)) notifier.ring(Bell.AUTO_STOP)
                        }
                    }
                    break
                }
                for (alert in ChronoAlerts.crossed(thresholds, since, now)) {
                    val body = ChronoTexts.alertBody(alert)
                    val message = "${task.title} · $body"
                    alerts += message
                    val sent = notifier.notifyChrono(ChronoTexts.alertTitle(task.title), body, alert.kind.name)
                    if (!sent) {
                        flashText = message
                        flashUntil = now + 60.seconds
                    }
                    // Cloches à chaque alerte (issue #234), sauf si la notification sortie la porte déjà (Android).
                    if (settings.timerAlertSound && !(sent && notifier.ringsWithNotification)) notifier.ring(Bell.of(alert.kind))
                }
                since = now
                if (now < flashUntil) {
                    flashOn = !flashOn
                    notifier.setTitle(if (flashOn) "⚠ $flashText" else null)
                } else {
                    val total = base + minutesSince(running.startedAt, now)
                    notifier.setTitle("(${total / 60}:${(total % 60).toString().padStart(2, '0')}) ${task.title}")
                }
                delay(1_000)
            }
        } finally {
            notifier.setTitle(null)
        }
    }
}

/** La session qui tournait au dernier passage de la veille (pause proposée à la coche « Fait »). */
private class LastSession(var id: Long? = null)

/**
 * Bandeaux d'alerte flottants (surface inverse, charte « snackbar
 * d'alerte ») : persistants, un clic les ferme ; une alerte manquée serait
 * une alerte perdue.
 */
@Composable
fun AlertBanners(alerts: SnapshotStateList<String>, modifier: Modifier = Modifier) {
    if (alerts.isEmpty()) return
    val close = stringResource(Res.string.alert_close)
    Column(modifier.widthIn(max = 560.dp).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        alerts.forEachIndexed { index, message ->
            Surface(
                color = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                shape = MaterialTheme.shapes.small,
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 16.dp)) {
                    Icon(KairosIcons.Warning, contentDescription = null)
                    Text(message, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 14.dp))
                    IconButton(onClick = { if (index < alerts.size) alerts.removeAt(index) }) {
                        Icon(KairosIcons.Close, contentDescription = close)
                    }
                }
            }
        }
    }
}
