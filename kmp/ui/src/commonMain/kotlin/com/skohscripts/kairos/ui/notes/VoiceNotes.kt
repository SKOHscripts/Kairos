package com.skohscripts.kairos.ui.notes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.skohscripts.kairos.core.model.NoteAudio
import com.skohscripts.kairos.core.notes.AudioBudget
import com.skohscripts.kairos.core.notes.EncodedAudio
import com.skohscripts.kairos.ui.LocalPlatform
import com.skohscripts.kairos.ui.Platform
import com.skohscripts.kairos.ui.app.LocalMessages
import com.skohscripts.kairos.ui.generated.resources.Res
import com.skohscripts.kairos.ui.generated.resources.note_image_close
import com.skohscripts.kairos.ui.generated.resources.task_origin_voice
import com.skohscripts.kairos.ui.generated.resources.voice_limit
import com.skohscripts.kairos.ui.generated.resources.voice_mic_unavailable
import com.skohscripts.kairos.ui.generated.resources.voice_mic_unavailable_web
import com.skohscripts.kairos.ui.generated.resources.voice_note_added
import com.skohscripts.kairos.ui.generated.resources.action_cancel
import com.skohscripts.kairos.ui.generated.resources.action_save
import com.skohscripts.kairos.ui.generated.resources.voice_open_settings
import com.skohscripts.kairos.ui.generated.resources.voice_panel_permission
import com.skohscripts.kairos.ui.generated.resources.voice_tile_label
import com.skohscripts.kairos.ui.generated.resources.voice_elapsed
import com.skohscripts.kairos.ui.generated.resources.voice_level
import com.skohscripts.kairos.ui.generated.resources.voice_pause
import com.skohscripts.kairos.ui.generated.resources.voice_play
import com.skohscripts.kairos.ui.generated.resources.voice_record
import com.skohscripts.kairos.ui.generated.resources.voice_remove
import com.skohscripts.kairos.ui.generated.resources.voice_stop
import com.skohscripts.kairos.ui.icons.KairosIcons
import com.skohscripts.kairos.ui.theme.KairosButton
import com.skohscripts.kairos.ui.theme.KairosRowIconButton
import com.skohscripts.kairos.ui.theme.KairosTextButton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

/** Une note vocale à l'écran : enregistrée ([NoteAudio]) ou en attente ([EncodedAudio]) ; [key] distingue son lecteur. */
data class ShownAudio(val key: String, val data: String, val durationMs: Long)

internal fun NoteAudio.shown() = ShownAudio("audio-$id", data, durationMs)

internal fun EncodedAudio.shown(index: Int) = ShownAudio("pending-audio-$index-${data.hashCode()}", data, durationMs)

/**
 * Les lecteurs d'un écran (docs/spec/notes-vocales.md § Écouter) : un par note vocale, créé à la demande, libérés en quittant
 * l'écran ; **une seule lecture à la fois** : en lancer une met les autres en pause.
 */
class VoicePlayers(private val service: VoiceService) {
    private val players = HashMap<String, VoicePlayer>()

    fun of(audio: ShownAudio): VoicePlayer = players.getOrPut(audio.key) { service.player(audio.data, audio.durationMs) }

    fun play(key: String) {
        players.forEach { (k, p) -> if (k != key) p.pause() }
        players[key]?.play()
    }

    fun release(key: String) {
        players.remove(key)?.release()
    }

    fun releaseAll() {
        players.values.forEach { it.release() }
        players.clear()
    }
}

/** Les lecteurs de l'écran, libérés à sa sortie ; `null` sans service (tests d'un écran seul, démonstration). */
@Composable
fun rememberVoicePlayers(service: VoiceService?): VoicePlayers? {
    val players = remember(service) { service?.let(::VoicePlayers) }
    DisposableEffect(players) { onDispose { players?.releaseAll() } }
    return players
}

/**
 * L'enregistrement d'un formulaire (capture, « Modifier ») : démarrer, arrêter en gardant, annuler ; annulé en quittant le
 * formulaire (ce qui restait en attente se perd de toute façon, comme une image en attente). Un seul à la fois.
 */
@Stable
internal class VoiceRecorder(
    private val voice: VoiceService,
    private val scope: CoroutineScope,
    private val messages: (String) -> Unit,
    private val web: Boolean,
    private val onRecorded: (EncodedAudio) -> Unit,
) {
    var recording by mutableStateOf<VoiceRecording?>(null)
        private set
    private var starting = false

    /** Démarre si [room] laisse une place ; sinon « 4 notes vocales au plus par note. » ; micro refusé : le message le dit. */
    fun start(room: Int) {
        if (recording != null || starting) return
        if (room <= 0) {
            scope.launch { messages(getString(Res.string.voice_limit)) }
            return
        }
        starting = true
        scope.launch {
            val started = voice.record()
            starting = false
            if (started == null) {
                messages(getString(if (web) Res.string.voice_mic_unavailable_web else Res.string.voice_mic_unavailable))
            } else {
                recording = started
            }
        }
    }

    fun stop() {
        val current = recording ?: return
        recording = null
        scope.launch { current.stop()?.let(onRecorded) }
    }

    fun cancel() {
        recording?.cancel()
        recording = null
    }
}

/** L'enregistreur d'un formulaire ; `null` si la plateforme ne sait pas enregistrer (pas de bouton). */
@Composable
internal fun rememberVoiceRecorder(voice: VoiceService?, onRecorded: (EncodedAudio) -> Unit): VoiceRecorder? {
    val scope = rememberCoroutineScope()
    val messages = LocalMessages.current
    val web = LocalPlatform.current == Platform.WEB
    val latest by rememberUpdatedState(onRecorded)
    val recorder = remember(voice) { voice?.takeIf { it.canRecord }?.let { VoiceRecorder(it, scope, messages, web) { audio -> latest(audio) } } }
    DisposableEffect(recorder) { onDispose { recorder?.cancel() } }
    return recorder
}

/** Le bouton « Enregistrer une note vocale » (micro) ; inactif pendant un enregistrement. */
@Composable
internal fun RecordVoiceButton(recorder: VoiceRecorder, room: Int) {
    KairosRowIconButton(KairosIcons.Mic, stringResource(Res.string.voice_record), onClick = { recorder.start(room) }, enabled = recorder.recording == null)
}

/** La ligne d'enregistrement de [recorder], s'il enregistre. */
@Composable
internal fun RecorderRow(recorder: VoiceRecorder?) {
    val recording = recorder?.recording ?: return
    RecordingRow(recording, onStop = recorder::stop, onCancel = recorder::cancel)
}

/**
 * La ligne d'un enregistrement en cours (docs/spec/notes-vocales.md § Enregistrer dans Notes) : point d'enregistrement en
 * `primary` (le rouge est réservé aux P0, aux erreurs et aux dépassements), « 0:12 / 2:00 », niveau, « Arrêter » et « Annuler ».
 * Quand l'enregistrement s'arrête de lui-même (deux minutes, arrière-plan), [onStop] le garde.
 */
@Composable
internal fun RecordingRow(recording: VoiceRecording, onStop: () -> Unit, onCancel: () -> Unit) {
    val elapsed by recording.elapsedMs.collectAsState()
    val level by recording.level.collectAsState()
    val ended by recording.ended.collectAsState()
    LaunchedEffect(ended) { if (ended) onStop() }
    val clock = stringResource(Res.string.voice_elapsed, AudioBudget.clock(elapsed), AudioBudget.clock(AudioBudget.MAX_DURATION_MS))
    val levelDescription = stringResource(Res.string.voice_level)
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(10.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
                Text(clock, style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = TABULAR), modifier = Modifier.weight(1f))
            }
            LinearProgressIndicator(
                progress = { level },
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = levelDescription },
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KairosButton(onClick = onStop) { Text(stringResource(Res.string.voice_stop)) }
                KairosTextButton(onClick = onCancel) { Text(stringResource(Res.string.action_cancel)) }
            }
        }
    }
}

/**
 * Les lecteurs des notes vocales d'une note (docs/spec/notes-vocales.md § Écouter), l'un sous l'autre ; « Retirer » si
 * [onRemove] est donné (en attente, dialogue « Modifier »).
 */
@Composable
internal fun VoiceNotesList(audios: List<ShownAudio>, players: VoicePlayers?, modifier: Modifier = Modifier, onRemove: ((Int) -> Unit)? = null) {
    if (audios.isEmpty() || players == null) return
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        audios.forEachIndexed { i, audio ->
            VoicePlayerRow(audio, i + 1, players, onRemove = onRemove?.let { remove -> { players.release(audio.key); remove(i) } })
        }
    }
}

/** Un lecteur compact : lecture/pause (48 dp), barre de progression qu'on peut déplacer, « 0:34 / 1:12 », « Retirer ». */
@Composable
private fun VoicePlayerRow(audio: ShownAudio, number: Int, players: VoicePlayers, onRemove: (() -> Unit)?) {
    val player = remember(audio.key) { players.of(audio) }
    val playing by player.playing.collectAsState()
    val position by player.positionMs.collectAsState()
    val duration = player.durationMs.coerceAtLeast(1)
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(start = 4.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            if (playing) {
                KairosRowIconButton(KairosIcons.Pause, stringResource(Res.string.voice_pause), onClick = { player.pause() })
            } else {
                KairosRowIconButton(KairosIcons.PlayArrow, stringResource(Res.string.voice_play, number), onClick = { players.play(audio.key) })
            }
            Slider(
                value = (position.toFloat() / duration).coerceIn(0f, 1f),
                onValueChange = { player.seek((it * duration).toLong()) },
                modifier = Modifier.weight(1f),
            )
            Text(
                "${AudioBudget.clock(position)} / ${AudioBudget.clock(player.durationMs)}",
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = TABULAR),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.End,
                modifier = Modifier.padding(start = 8.dp).width(72.dp),
            )
            if (onRemove != null) KairosRowIconButton(KairosIcons.Close, stringResource(Res.string.voice_remove), onClick = onRemove)
        }
    }
}

/** Chiffres à chasse fixe : le minuteur ne bouge pas en défilant. */
private const val TABULAR = "tnum"

/** Les notes vocales de la note d'origine d'une tâche (fiche, docs/spec/notes-vocales.md § Écouter), dans un dialogue. */
@Composable
fun OriginVoiceNotes(audios: List<NoteAudio>, voice: VoiceService, onClose: () -> Unit) {
    val players = rememberVoicePlayers(voice)
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(Res.string.task_origin_voice, audios.size)) },
        text = { VoiceNotesList(audios.map { it.shown() }, players) },
        confirmButton = { KairosTextButton(onClick = onClose) { Text(stringResource(Res.string.note_image_close)) } },
    )
}

/**
 * Le panneau de la tuile « Note vocale » (Android, docs/spec/notes-vocales.md § Enregistrer depuis la tuile) : titre, minuteur,
 * niveau, « Annuler » et « Enregistrer » ; micro refusé : l'explication et « Ouvrir les réglages ». Commun pour être testé sur
 * le bureau ; l'activité Android le pose sur un voile.
 */
@Composable
fun VoicePanel(
    recording: VoiceRecording?,
    permissionDenied: Boolean,
    onSave: () -> Unit,
    onCancel: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = MaterialTheme.shapes.extraLarge,
        tonalElevation = 6.dp,
        shadowElevation = 6.dp,
        modifier = Modifier.width(340.dp),
    ) {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(stringResource(Res.string.voice_tile_label), style = MaterialTheme.typography.headlineSmall)
            if (permissionDenied) {
                Text(stringResource(Res.string.voice_panel_permission), style = MaterialTheme.typography.bodyMedium)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                    KairosTextButton(onClick = onCancel) { Text(stringResource(Res.string.action_cancel)) }
                    KairosButton(onClick = onOpenSettings) { Text(stringResource(Res.string.voice_open_settings)) }
                }
            } else {
                val elapsed by (recording?.elapsedMs ?: ZERO).collectAsState()
                val level by (recording?.level ?: SILENT).collectAsState()
                val ended by (recording?.ended ?: NOT_ENDED).collectAsState()
                LaunchedEffect(ended) { if (ended) onSave() }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.size(12.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
                    Text(
                        stringResource(Res.string.voice_elapsed, AudioBudget.clock(elapsed), AudioBudget.clock(AudioBudget.MAX_DURATION_MS)),
                        style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = TABULAR),
                    )
                }
                val levelDescription = stringResource(Res.string.voice_level)
                LinearProgressIndicator(progress = { level }, modifier = Modifier.fillMaxWidth().semantics { contentDescription = levelDescription })
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                    KairosTextButton(onClick = onCancel) { Text(stringResource(Res.string.action_cancel)) }
                    KairosButton(onClick = onSave, enabled = recording != null) { Text(stringResource(Res.string.action_save)) }
                }
            }
        }
    }
}

private val ZERO = kotlinx.coroutines.flow.MutableStateFlow(0L)
private val SILENT = kotlinx.coroutines.flow.MutableStateFlow(0f)
private val NOT_ENDED = kotlinx.coroutines.flow.MutableStateFlow(false)

/** Message du panneau de la tuile, lu hors composition par l'activité Android (comme `ShareTexts`). */
object VoiceTexts {
    suspend fun added(): String = getString(Res.string.voice_note_added)
}
