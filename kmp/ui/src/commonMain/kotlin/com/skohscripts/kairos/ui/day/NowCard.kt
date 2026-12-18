package com.skohscripts.kairos.ui.day

import androidx.compose.runtime.remember
import com.skohscripts.kairos.ui.guide.GtdStepText
import com.skohscripts.kairos.ui.guide.GtdStep
import com.skohscripts.kairos.ui.guide.demo.DemoSpot
import com.skohscripts.kairos.ui.guide.demo.DemoMark
import com.skohscripts.kairos.ui.theme.KairosButtonIconPadding
import com.skohscripts.kairos.ui.theme.KairosButton
import com.skohscripts.kairos.ui.theme.KairosOutlinedButton
import com.skohscripts.kairos.ui.theme.KairosTextButton
import com.skohscripts.kairos.ui.theme.LocalKairosExtraColors
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.skohscripts.kairos.core.engine.DurationEstimator
import com.skohscripts.kairos.core.engine.model.Remaining
import com.skohscripts.kairos.core.model.ResumeNote
import com.skohscripts.kairos.core.model.Settings
import com.skohscripts.kairos.core.day.DayView
import com.skohscripts.kairos.core.model.Task
import com.skohscripts.kairos.ui.generated.resources.Res
import com.skohscripts.kairos.ui.generated.resources.action_done_labelled
import com.skohscripts.kairos.ui.generated.resources.action_done_next
import com.skohscripts.kairos.ui.generated.resources.action_interrupted
import com.skohscripts.kairos.ui.generated.resources.action_snooze_labelled
import com.skohscripts.kairos.ui.generated.resources.action_timer_start
import com.skohscripts.kairos.ui.generated.resources.action_timer_stop
import com.skohscripts.kairos.ui.generated.resources.alerts_active
import com.skohscripts.kairos.ui.generated.resources.alerts_denied
import com.skohscripts.kairos.ui.generated.resources.alerts_enable
import com.skohscripts.kairos.ui.generated.resources.alerts_hint_battery
import com.skohscripts.kairos.ui.generated.resources.alerts_hint_battery_action
import com.skohscripts.kairos.ui.generated.resources.alerts_hint_exact
import com.skohscripts.kairos.ui.generated.resources.alerts_hint_exact_action
import com.skohscripts.kairos.ui.generated.resources.alerts_unavailable
import com.skohscripts.kairos.ui.generated.resources.now_mini_timer
import com.skohscripts.kairos.ui.generated.resources.now_running_empty
import com.skohscripts.kairos.ui.generated.resources.now_running_remaining
import com.skohscripts.kairos.ui.generated.resources.now_running_estimate
import com.skohscripts.kairos.ui.generated.resources.now_running_label
import com.skohscripts.kairos.ui.generated.resources.now_label
import com.skohscripts.kairos.ui.generated.resources.resume_note_action
import com.skohscripts.kairos.ui.generated.resources.resume_note_shown
import com.skohscripts.kairos.ui.generated.resources.todo_empty
import com.skohscripts.kairos.ui.app.NotifyHint
import com.skohscripts.kairos.ui.app.NotifyState
import com.skohscripts.kairos.ui.chrono.ResumeNoteTags
import com.skohscripts.kairos.ui.chrono.rememberLiveMinutes
import com.skohscripts.kairos.ui.icons.KairosIcons
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock

/**
 * Alertes du chrono : bouton d'autorisation tant qu'elle est à demander,
 * sinon ce qui va réellement se passer (issue #34).
 */
@Composable
private fun AlertsOptIn(state: NotifyState, onEnable: () -> Unit, hints: Set<NotifyHint>, onHint: (NotifyHint) -> Unit) {
    if (state == NotifyState.CAN_REQUEST) {
        // En contour, pas en texte nu : sur le bloc teinté, un bouton sans bord ne se voyait pas (2026-11-07).
        KairosOutlinedButton(onClick = onEnable, contentPadding = KairosButtonIconPadding) {
            Icon(KairosIcons.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(stringResource(Res.string.alerts_enable), modifier = Modifier.padding(start = 6.dp))
        }
        return
    }
    val text = when (state) {
        NotifyState.ACTIVE -> Res.string.alerts_active
        NotifyState.DENIED -> Res.string.alerts_denied
        else -> Res.string.alerts_unavailable
    }
    Text(stringResource(text), style = MaterialTheme.typography.bodySmall)
    if (state != NotifyState.ACTIVE) return
    // Freins connus (issue #219) : une phrase et le bouton vers le réglage du système ; rien n'est demandé d'office.
    for (hint in NotifyHint.entries.filter { it in hints }) {
        val (line, action) = when (hint) {
            NotifyHint.EXACT_ALARMS -> Res.string.alerts_hint_exact to Res.string.alerts_hint_exact_action
            NotifyHint.BATTERY -> Res.string.alerts_hint_battery to Res.string.alerts_hint_battery_action
        }
        Text(stringResource(line), style = MaterialTheme.typography.bodyMedium)
        KairosOutlinedButton(onClick = { onHint(hint) }) { Text(stringResource(action)) }
    }
}

/**
 * « En ce moment » (surface inverse, seul élément sombre posé dans la page) :
 * la tâche du chrono, son minuteur vivant, l'estimé, « Arrêter le chrono » et, sur le bureau, « Mini-fenêtre ».
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RunningCard(
    view: DayView,
    clock: Clock,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
    /** Occurrences passées et réglages, pour dire ce qui reste quand la tâche dérape (docs/spec/previsions-taches.md § Étape D). */
    history: List<DurationEstimator.Sample> = emptyList(),
    settings: Settings? = null,
    /** « Mini-fenêtre » (bureau, docs/spec/chrono-visible.md) ; `null` : pas de bouton (Android, web, démonstration). */
    onMiniTimer: (() -> Unit)? = null,
    /** « Pour reprendre » (docs/spec/pauses-pomodoro.md) : ouvre l'éditeur de la note ; `null` : pas de bouton. */
    onResumeNote: (() -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    Card(
        colors = CardDefaults.cardColors(containerColor = scheme.inverseSurface, contentColor = scheme.inverseOnSurface),
        elevation = CardDefaults.cardElevation(0.dp),
        shape = MaterialTheme.shapes.large,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(Res.string.now_running_label), style = MaterialTheme.typography.labelLarge)
            val running = view.running
            val task = view.runningTask
            if (running == null || task == null) {
                Text(stringResource(Res.string.now_running_empty), style = MaterialTheme.typography.bodyMedium)
                return@Column
            }
            Text(task.title, style = MaterialTheme.typography.titleMedium)
            // La note « Pour reprendre », réaffichée au chrono suivant (docs/spec/pauses-pomodoro.md).
            ResumeNote.of(task.description)?.let { note ->
                Text(stringResource(Res.string.resume_note_shown, note), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.testTag(ResumeNoteTags.SHOWN))
            }
            val minutes by rememberLiveMinutes(running.startedAt, view.runningBaseMinutes, clock)
            Text(duration(minutes), style = MaterialTheme.typography.displaySmall)
            // L'estimation attendue : explicite, sinon la durée apprise fiable (docs/spec/durees-apprises.md).
            (task.estimatedMinutes?.takeIf { it > 0 } ?: view.learned[task.id]?.takeIf { it.reliable }?.minutes)?.let { expected ->
                Text(stringResource(Res.string.now_running_estimate, duration(expected)), style = MaterialTheme.typography.bodySmall)
                // Dépassée : ce qu'ont pris, au total, les tâches comparables qui ont duré plus longtemps que le temps déjà passé.
                val left = remember(task.id, minutes, expected, history, settings) {
                    if (settings == null) null else Remaining.of(task, minutes, expected, history, settings)
                }
                left?.let {
                    Text(
                        stringResource(Res.string.now_running_remaining, duration(it.spentMinutes), duration(it.minutes), duration(it.low), duration(it.high), it.samples),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DemoMark(DemoSpot.TIMER_STOP) {
                    KairosButton(
                        onClick = onStop,
                        // Texte sur `inversePrimary` du style (Cadran), sinon `onPrimaryContainer` (Material) : docs/spec/style-cadran.md R13.
                        colors = ButtonDefaults.buttonColors(
                            containerColor = scheme.inversePrimary,
                            contentColor = LocalKairosExtraColors.current.onInversePrimary.takeOrElse { scheme.onPrimaryContainer },
                        ),
                        contentPadding = KairosButtonIconPadding,
                    ) {
                        Icon(KairosIcons.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(stringResource(Res.string.action_timer_stop), modifier = Modifier.padding(start = 6.dp))
                    }
                }
                // « Pour reprendre » et « Mini-fenêtre » : boutons de texte, les actions secondaires de la carte, à la couleur
                // d'accent de la surface inverse.
                onResumeNote?.let { edit ->
                    KairosTextButton(
                        onClick = edit,
                        colors = ButtonDefaults.textButtonColors(contentColor = scheme.inversePrimary),
                        contentPadding = KairosButtonIconPadding,
                    ) {
                        Icon(KairosIcons.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(stringResource(Res.string.resume_note_action), modifier = Modifier.padding(start = 6.dp))
                    }
                }
                onMiniTimer?.let { open ->
                    KairosTextButton(
                        onClick = open,
                        colors = ButtonDefaults.textButtonColors(contentColor = scheme.inversePrimary),
                        contentPadding = KairosButtonIconPadding,
                    ) {
                        Icon(KairosIcons.PictureInPictureAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(stringResource(Res.string.now_mini_timer), modifier = Modifier.padding(start = 6.dp))
                    }
                }
            }
        }
    }
}

/**
 * « Maintenant » : le bloc teinté principal de l'écran (conteneur primaire ; « Ta journée » est le second, en conteneur
 * secondaire). La prochaine tâche et ses actions nommées (« Fait » plein, chrono en contour, « Décaler » et « Dérangé » en
 * texte), puis l'état des alertes du chrono. Les bilans du jour sont dans « Ta journée » (docs/spec/ta-journee.md).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun NowCard(
    view: DayView,
    language: String,
    notifyState: NotifyState,
    onDone: (Task) -> Unit,
    onSnooze: (Task) -> Unit,
    onToggleTimer: (Task) -> Unit,
    onEnableAlerts: () -> Unit,
    /** « Fait, suivante » (docs/spec/durees-reelles.md) : la tâche affichée, puis celle qui la suit dans le plan. */
    onDoneNext: (Task, Task) -> Unit = { _, _ -> },
    /** « Dérangé » (docs/spec/derangements.md) : ouvre le panneau du dérangement ; `null` : pas de bouton (démonstration). */
    onInterrupted: (() -> Unit)? = null,
    /** Touche `D` indiquée à côté du bouton (bureau, web). */
    showShortcut: Boolean = false,
    hints: Set<NotifyHint> = emptySet(),
    onHint: (NotifyHint) -> Unit = {},
) {
    val scheme = MaterialTheme.colorScheme
    Card(
        colors = CardDefaults.cardColors(containerColor = scheme.primaryContainer, contentColor = scheme.onPrimaryContainer),
        elevation = CardDefaults.cardElevation(0.dp),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Étape 5 de GTD : texte simple, la carte teintée ne reçoit pas de bouton texte (docs/spec/methode-gtd.md).
            GtdStepText(GtdStep.ENGAGE)
            val next = view.nextUp
            // « Dérangé » : avec ou sans chrono, en bouton texte (la carte teintée n'a qu'une action pleine).
            val interrupted: @Composable () -> Unit = {
                if (onInterrupted != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        KairosTextButton(onClick = onInterrupted, contentPadding = KairosButtonIconPadding, modifier = Modifier.testTag("interrupted")) {
                            Icon(KairosIcons.FrontHand, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(stringResource(Res.string.action_interrupted), modifier = Modifier.padding(start = 6.dp))
                        }
                        if (showShortcut) KeyHint("D")
                    }
                }
            }
            if (next == null) {
                Text(stringResource(Res.string.todo_empty), style = MaterialTheme.typography.titleLarge)
                interrupted()
            } else {
                val label = stringResource(Res.string.now_label)
                Text(
                    buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(label) }
                        append(" ")
                        append(next.title)
                        view.nextUpStart?.let { append(" (${Dates.time(it, language)})") }
                    },
                    style = MaterialTheme.typography.titleLarge,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                    val running = view.running?.taskId == next.id
                    // Chrono lancé sur la tâche affichée et une tâche après elle : « Fait » enchaîne le chrono sur la suivante ;
                    // la case de la ligne garde le « Fait » simple.
                    val following = view.followUp?.takeIf { running }
                    if (following != null) {
                        KairosButton(onClick = { onDoneNext(next, following) }, contentPadding = KairosButtonIconPadding, modifier = Modifier.testTag("done-next")) {
                            Icon(KairosIcons.SkipNext, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(stringResource(Res.string.action_done_next), modifier = Modifier.padding(start = 6.dp))
                        }
                    } else {
                        KairosButton(onClick = { onDone(next) }, contentPadding = KairosButtonIconPadding) {
                            Icon(KairosIcons.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(stringResource(Res.string.action_done_labelled), modifier = Modifier.padding(start = 6.dp))
                        }
                    }
                    KairosOutlinedButton(onClick = { onToggleTimer(next) }, contentPadding = KairosButtonIconPadding) {
                        Icon(if (running) KairosIcons.Stop else KairosIcons.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(
                            stringResource(if (running) Res.string.action_timer_stop else Res.string.action_timer_start),
                            modifier = Modifier.padding(start = 6.dp),
                        )
                    }
                    KairosTextButton(onClick = { onSnooze(next) }, contentPadding = KairosButtonIconPadding) {
                        Icon(KairosIcons.Redo, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(stringResource(Res.string.action_snooze_labelled), modifier = Modifier.padding(start = 6.dp))
                    }
                    interrupted()
                }
            }
            // Les bilans du jour sont passés dans « Ta journée » (docs/spec/ta-journee.md) : ici, la tâche du moment seule.
            AlertsOptIn(notifyState, onEnableAlerts, hints, onHint)
        }
    }
}
