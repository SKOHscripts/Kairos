package com.skohscripts.kairos.android

import android.Manifest
import android.annotation.SuppressLint
import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.os.Build
import androidx.core.content.ContextCompat
import com.skohscripts.kairos.audio.OpusCodec
import com.skohscripts.kairos.audio.PcmRecording
import com.skohscripts.kairos.core.notes.AudioBudget
import com.skohscripts.kairos.core.notes.EncodedAudio
import com.skohscripts.kairos.ui.notes.QuickTileService
import com.skohscripts.kairos.ui.notes.TileRequestResult
import com.skohscripts.kairos.ui.notes.VoicePlayer
import com.skohscripts.kairos.ui.notes.VoiceRecording
import com.skohscripts.kairos.ui.notes.VoiceService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.concurrent.thread
import kotlin.coroutines.resume

/**
 * Notes vocales sur Android (docs/spec/notes-vocales.md § Services des plateformes) : `AudioRecord` (micro, 48 kHz mono PCM
 * 16 bits, 16 kHz si l'appareil le refuse) lu sur un fil vers [PcmRecording], `AudioTrack` pour la lecture. `RECORD_AUDIO` est
 * demandée par l'activité à la première utilisation. Pas de service de premier plan : [stopInBackground] arrête l'enregistrement
 * en cours quand Kairos passe en arrière-plan (`MainActivity.onStop`), en gardant ce qui a été enregistré.
 */
class AndroidVoice(private val context: Context) : VoiceService {
    override val canRecord: Boolean = context.packageManager.hasSystemFeature(PackageManager.FEATURE_MICROPHONE)

    override suspend fun record(): VoiceRecording? {
        if (!granted(context)) {
            val activity = KairosProcess.activity as? MainActivity ?: return null
            if (!activity.requestPermission(Manifest.permission.RECORD_AUDIO)) return null
        }
        return start()
    }

    override fun player(data: String, durationMs: Long): VoicePlayer = AndroidPlayer(data, durationMs)

    companion object {
        @Volatile
        private var current: AndroidRecording? = null

        fun granted(context: Context) =
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

        /** Ouvre le micro, autorisation déjà accordée ; `null` s'il ne s'ouvre pas (occupé, absent). */
        @SuppressLint("MissingPermission")
        suspend fun start(): AndroidRecording? = withContext(Dispatchers.IO) {
            for (rate in listOf(AudioBudget.SAMPLE_RATE, 16_000)) {
                val size = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
                if (size <= 0) continue
                val record = runCatching {
                    AudioRecord(MediaRecorder.AudioSource.MIC, rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, size * 4)
                }.getOrNull() ?: continue
                if (record.state != AudioRecord.STATE_INITIALIZED) {
                    record.release()
                    continue
                }
                record.startRecording()
                return@withContext AndroidRecording(record, rate).also { current = it }
            }
            null
        }

        /** Kairos passe en arrière-plan : Android couperait le micro ; l'enregistrement s'arrête et garde ce qu'il a. */
        fun stopInBackground() {
            current?.end()
        }

        internal fun forget(recording: AndroidRecording) {
            if (current === recording) current = null
        }
    }
}

/** Un enregistrement : un fil lit le micro par blocs de 20 ms et les passe à [PcmRecording]. */
class AndroidRecording internal constructor(private val record: AudioRecord, rate: Int) : VoiceRecording {
    private val pcm = PcmRecording(rate)
    private val _ended = MutableStateFlow(false)

    @Volatile
    private var running = true
    override val elapsedMs: StateFlow<Long> = pcm.elapsedMs
    override val level: StateFlow<Float> = pcm.level
    override val ended: StateFlow<Boolean> = _ended

    private val reader = thread(name = "kairos-voice", isDaemon = true) {
        val block = ShortArray(rate * AudioBudget.FRAME_MS / 1_000)
        while (running) {
            val read = record.read(block, 0, block.size)
            if (read <= 0) continue
            if (!pcm.feed(block, read)) {
                _ended.value = true
                break
            }
        }
    }

    /** Arrêt venu d'ailleurs (deux minutes, arrière-plan) : on cesse de lire ; l'écran appelle [stop] pour garder. */
    internal fun end() {
        running = false
        _ended.value = true
    }

    private fun close() {
        running = false
        reader.join(1_000)
        runCatching { record.stop() }
        record.release()
        AndroidVoice.forget(this)
    }

    override suspend fun stop(): EncodedAudio? = withContext(Dispatchers.IO) {
        close()
        pcm.finish()
    }

    override fun cancel() = close()
}

/**
 * Un lecteur : décodé au premier « Lire », puis un fil écrit le PCM par blocs de 100 ms dans un `AudioTrack` en flux, depuis la
 * position courante ; « Pause » arrête l'écriture, « Déplacer » change la position (même logique que le bureau).
 */
private class AndroidPlayer(private val data: String, override val durationMs: Long) : VoicePlayer {
    override val positionMs = MutableStateFlow(0L)
    override val playing = MutableStateFlow(false)
    private val lock = Object()
    private var pcm: ShortArray? = null
    private var track: AudioTrack? = null

    @Volatile
    private var cursor = 0

    @Volatile
    private var worker: Thread? = null

    override fun play() {
        if (playing.value) return
        playing.value = true
        worker = thread(name = "kairos-voice-play", isDaemon = true) { run() }
    }

    private fun run() {
        val samples = synchronized(lock) { pcm ?: OpusCodec.decode(data).also { pcm = it } }
        val output = synchronized(lock) { track ?: runCatching { newTrack() }.getOrNull().also { track = it } }
        if (samples == null || output == null) {
            playing.value = false
            return
        }
        if (cursor >= samples.size) cursor = 0
        output.play()
        while (playing.value && cursor < samples.size) {
            val from = cursor
            val count = minOf(BLOCK, samples.size - from)
            output.write(samples, from, count)
            if (cursor == from) cursor = from + count
            positionMs.value = cursor.toLong() * 1_000 / AudioBudget.SAMPLE_RATE
        }
        if (cursor >= samples.size) {
            output.stop()
            cursor = 0
            positionMs.value = 0
            playing.value = false
        }
    }

    private fun newTrack(): AudioTrack {
        val format = AudioFormat.Builder()
            .setSampleRate(AudioBudget.SAMPLE_RATE)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .build()
        val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()
        val size = AudioTrack.getMinBufferSize(AudioBudget.SAMPLE_RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
        return AudioTrack.Builder().setAudioAttributes(attributes).setAudioFormat(format)
            .setBufferSizeInBytes(maxOf(size, BLOCK * 2)).setTransferMode(AudioTrack.MODE_STREAM).build()
    }

    override fun pause() {
        playing.value = false
        track?.let { runCatching { it.pause(); it.flush() } }
    }

    override fun seek(ms: Long) {
        cursor = (ms.coerceIn(0, durationMs) * AudioBudget.SAMPLE_RATE / 1_000).toInt()
        positionMs.value = ms.coerceIn(0, durationMs)
        track?.let { runCatching { it.flush() } }
    }

    override fun release() {
        playing.value = false
        worker?.join(500)
        synchronized(lock) {
            track?.release()
            track = null
            pcm = null
        }
    }

    private companion object {
        const val BLOCK = AudioBudget.SAMPLE_RATE / 10
    }
}

/**
 * La tuile « Note vocale » vue des Réglages (docs/spec/notes-vocales.md § Ajouter la tuile) : Android 13 et plus savent demander
 * son ajout (`StatusBarManager.requestAddTileService`) ; une erreur est un refus silencieux.
 */
class AndroidQuickTile(private val context: Context) : QuickTileService {
    override val canRequest: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    override suspend fun request(): TileRequestResult {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return TileRequestResult.NOT_ADDED
        val manager = context.getSystemService(StatusBarManager::class.java) ?: return TileRequestResult.NOT_ADDED
        return suspendCancellableCoroutine { continuation ->
            runCatching {
                manager.requestAddTileService(
                    ComponentName(context, VoiceNoteTileService::class.java),
                    context.getString(R.string.voice_tile_label),
                    Icon.createWithResource(context, R.drawable.ic_tile_mic),
                    ContextCompat.getMainExecutor(context),
                ) { result ->
                    val answer = when (result) {
                        StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED -> TileRequestResult.ADDED
                        StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED -> TileRequestResult.ALREADY_ADDED
                        else -> TileRequestResult.NOT_ADDED
                    }
                    if (continuation.isActive) continuation.resume(answer)
                }
            }.onFailure { if (continuation.isActive) continuation.resume(TileRequestResult.NOT_ADDED) }
        }
    }
}
