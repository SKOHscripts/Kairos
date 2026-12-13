package com.skohscripts.kairos.ui.chrono

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.skohscripts.kairos.core.engine.DurationEstimator
import com.skohscripts.kairos.core.engine.TimeTracking
import com.skohscripts.kairos.core.model.ResumeNote
import com.skohscripts.kairos.ui.app.AppServices
import com.skohscripts.kairos.ui.day.duration
import com.skohscripts.kairos.ui.generated.resources.Res
import com.skohscripts.kairos.ui.generated.resources.action_interrupted
import com.skohscripts.kairos.ui.generated.resources.action_timer_stop
import com.skohscripts.kairos.ui.generated.resources.mini_timer_back
import com.skohscripts.kairos.ui.generated.resources.mini_timer_close
import com.skohscripts.kairos.ui.generated.resources.now_running_estimate
import com.skohscripts.kairos.ui.generated.resources.resume_note_action
import com.skohscripts.kairos.ui.generated.resources.resume_note_shown
import com.skohscripts.kairos.ui.icons.KairosIcons
import com.skohscripts.kairos.ui.theme.KairosRowIconButton
import kotlinx.datetime.TimeZone
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock
import kotlin.time.Instant

/** Largeur de la mini-fenêtre du chrono (docs/spec/chrono-visible.md § Mini-fenêtre) : cinq boutons de 48 dp et le texte. */
val MiniTimerWidth = 320.dp

/** Étiquettes de test de la mini-fenêtre. */
object MiniTimerTags {
    const val TIME = "mini-timer-time"
    const val OVER = "mini-timer-over"
}

/**
 * Ce que montre la mini-fenêtre : la tâche du chrono, le début de sa session, le temps passé avant, l'estimation attendue, et la
 * note « Pour reprendre » de la tâche (docs/spec/pauses-pomodoro.md).
 */
data class MiniTimerTask(
    val title: String,
    val startedAt: Instant,
    val baseMinutes: Int,
    val expectedMinutes: Int?,
    val taskId: Long = 0,
    val resumeNote: String? = null,
)

/**
 * La tâche du chrono en cours dans la vue Perso, comme la veille du chrono (`ChronoWatcher`) la calcule ; `null` sans chrono.
 * La mini-fenêtre ne lit que la vue Perso (docs/spec/chrono-visible.md § Mini-fenêtre).
 */
@Composable
fun rememberMiniTimerTask(services: AppServices): MiniTimerTask? {
    val snapshot by services.repository.personalSnapshot.collectAsState()
    val running = TimeTracking.runningSession(snapshot.workSessions) ?: return null
    val task = snapshot.tasks.firstOrNull { it.id == running.taskId } ?: return null
    // L'estimation attendue : explicite, sinon la durée apprise fiable (docs/spec/durees-apprises.md), comme l'alerte « dépassement ».
    val expected = DurationEstimator.effectiveMinutes(task, snapshot, services.clock.now(), TimeZone.currentSystemDefault())
    return MiniTimerTask(task.title, running.startedAt, baseMinutes(snapshot, running), expected?.takeIf { it > 0 }, task.id, ResumeNote.of(task.description))
}

/**
 * La mini-fenêtre du chrono (docs/spec/chrono-visible.md § Mini-fenêtre) : la carte « En ce moment » réduite, surface inverse,
 * sans ombre. Titre sur une ligne, note « Pour reprendre » s'il y en a une, temps vivant et estimation ; au-delà de l'estimation,
 * le temps passe dans une pastille du conteneur d'erreur (la couleur d'erreur seule se lit mal sur la surface inverse). Cinq
 * boutons à icône avec infobulle (quatre sans [onNote]).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MiniTimer(
    task: MiniTimerTask,
    clock: Clock,
    onStop: () -> Unit,
    onInterruption: () -> Unit,
    onBack: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    /** « Pour reprendre » (docs/spec/pauses-pomodoro.md) ; `null` : pas de bouton (captures). */
    onNote: (() -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    Card(
        colors = CardDefaults.cardColors(containerColor = scheme.inverseSurface, contentColor = scheme.inverseOnSurface),
        elevation = CardDefaults.cardElevation(0.dp),
        shape = MaterialTheme.shapes.large,
        modifier = modifier.width(MiniTimerWidth),
    ) {
        Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp)) {
            Text(task.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            task.resumeNote?.let { note ->
                Text(
                    stringResource(Res.string.resume_note_shown, note),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag(ResumeNoteTags.SHOWN),
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                val minutes by rememberLiveMinutes(task.startedAt, task.baseMinutes, clock)
                val over = task.expectedMinutes != null && minutes > task.expectedMinutes
                if (over) {
                    Surface(color = scheme.errorContainer, contentColor = scheme.onErrorContainer, shape = MaterialTheme.shapes.small, modifier = Modifier.testTag(MiniTimerTags.OVER)) {
                        Text(duration(minutes), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 6.dp).testTag(MiniTimerTags.TIME))
                    }
                } else {
                    Text(duration(minutes), style = MaterialTheme.typography.titleLarge, modifier = Modifier.testTag(MiniTimerTags.TIME))
                }
                task.expectedMinutes?.let { expected ->
                    Text(
                        stringResource(Res.string.now_running_estimate, duration(expected)),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 8.dp).weight(1f, fill = false),
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                MiniTimerButton(KairosIcons.Stop, stringResource(Res.string.action_timer_stop), onStop)
                MiniTimerButton(KairosIcons.FrontHand, stringResource(Res.string.action_interrupted), onInterruption)
                onNote?.let { MiniTimerButton(KairosIcons.EditNote, stringResource(Res.string.resume_note_action), it) }
                MiniTimerButton(KairosIcons.OpenInFull, stringResource(Res.string.mini_timer_back), onBack)
                MiniTimerButton(KairosIcons.Close, stringResource(Res.string.mini_timer_close), onClose)
            }
        }
    }
}

/** Un bouton de la mini-fenêtre : aire de 48 dp, sa description sert d'infobulle (la souris est la voie de cette fenêtre). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MiniTimerButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = { PlainTooltip { Text(label) } },
        state = rememberTooltipState(),
    ) {
        KairosRowIconButton(icon, label, onClick)
    }
}
