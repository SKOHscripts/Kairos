package com.skohscripts.kairos.desktop

import com.skohscripts.kairos.audio.OpusCodec
import com.skohscripts.kairos.audio.PcmRecording
import com.skohscripts.kairos.core.notes.AudioBudget
import com.skohscripts.kairos.core.notes.EncodedAudio
import com.skohscripts.kairos.ui.notes.VoicePlayer
import com.skohscripts.kairos.ui.notes.VoiceRecording
import com.skohscripts.kairos.ui.notes.VoiceService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.DataLine
import javax.sound.sampled.SourceDataLine
import javax.sound.sampled.TargetDataLine
import kotlin.concurrent.thread

/**
 * Notes vocales du bureau (docs/spec/notes-vocales.md § Services des plateformes) : Java Sound. Le micro en 48 kHz mono 16 bits
 * signés, ou 16 kHz si la ligne le refuse ; la lecture en 48 kHz. Sans ligne d'entrée (machine sans micro, CI), pas de bouton.
 * macOS demande l'autorisation du micro grâce à `NSMicrophoneUsageDescription` (`build.gradle.kts`) ; Windows suit ses réglages
 * de confidentialité.
 */
internal object DesktopVoice : VoiceService {
    private val RATES = listOf(AudioBudget.SAMPLE_RATE, 16_000)

    private fun format(rate: Int) = AudioFormat(rate.toFloat(), 16, 1, true, false)

    private fun inputRate(): Int? = runCatching {
        RATES.firstOrNull { AudioSystem.isLineSupported(DataLine.Info(TargetDataLine::class.java, format(it))) }
    }.getOrNull()

    override val canRecord: Boolean by lazy { inputRate() != null }

    override suspend fun record(): VoiceRecording? = withContext(Dispatchers.IO) {
        val rate = inputRate() ?: return@withContext null
        runCatching {
            val line = AudioSystem.getLine(DataLine.Info(TargetDataLine::class.java, format(rate))) as TargetDataLine
            line.open(format(rate))
            line.start()
            DesktopRecording(line, rate)
        }.getOrNull()
    }

    override fun player(data: String, durationMs: Long): VoicePlayer = DesktopPlayer(data, durationMs)
}

/** Un enregistrement : un fil lit le micro par blocs de 20 ms et les passe à [PcmRecording], qui encode au fil de l'eau. */
private class DesktopRecording(private val line: TargetDataLine, rate: Int) : VoiceRecording {
    private val pcm = PcmRecording(rate)
    private val _ended = MutableStateFlow(false)

    @Volatile
    private var running = true
    override val elapsedMs: StateFlow<Long> = pcm.elapsedMs
    override val level: StateFlow<Float> = pcm.level
    override val ended: StateFlow<Boolean> = _ended

    private val reader = thread(name = "kairos-voice", isDaemon = true) {
        val bytes = ByteArray(rate * 2 * AudioBudget.FRAME_MS / 1_000)
        val samples = ShortArray(bytes.size / 2)
        while (running) {
            val read = line.read(bytes, 0, bytes.size)
            if (read <= 0) continue
            val count = read / 2
            for (i in 0 until count) samples[i] = ((bytes[2 * i + 1].toInt() shl 8) or (bytes[2 * i].toInt() and 0xFF)).toShort()
            if (!pcm.feed(samples, count)) {
                _ended.value = true
                break
            }
        }
    }

    private fun close() {
        running = false
        runCatching { line.stop() }
        runCatching { line.close() }
        reader.join(1_000)
    }

    override suspend fun stop(): EncodedAudio? = withContext(Dispatchers.IO) {
        close()
        pcm.finish()
    }

    override fun cancel() = close()
}

/**
 * Un lecteur : la note vocale est décodée au premier « Lire » (PCM 48 kHz, 11 Mo pour deux minutes), puis un fil l'écrit par
 * blocs dans la ligne de sortie depuis la position courante ; « Pause » arrête l'écriture, « Déplacer » change la position.
 */
private class DesktopPlayer(private val data: String, override val durationMs: Long) : VoicePlayer {
    override val positionMs = MutableStateFlow(0L)
    override val playing = MutableStateFlow(false)
    private val lock = Object()
    private var pcm: ShortArray? = null
    private var line: SourceDataLine? = null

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
        if (samples == null) {
            playing.value = false
            return
        }
        val output = synchronized(lock) {
            line ?: runCatching {
                val format = AudioFormat(AudioBudget.SAMPLE_RATE.toFloat(), 16, 1, true, false)
                (AudioSystem.getLine(DataLine.Info(SourceDataLine::class.java, format)) as SourceDataLine).apply { open(format) }
            }.getOrNull().also { line = it }
        }
        if (output == null) {
            playing.value = false
            return
        }
        if (cursor >= samples.size) cursor = 0
        output.start()
        val block = ByteArray(BLOCK * 2)
        while (playing.value && cursor < samples.size) {
            val from = cursor
            val count = minOf(BLOCK, samples.size - from)
            for (i in 0 until count) {
                val s = samples[from + i].toInt()
                block[2 * i] = s.toByte()
                block[2 * i + 1] = (s shr 8).toByte()
            }
            output.write(block, 0, count * 2)
            // Un « Déplacer » pendant l'écriture a changé le curseur : on ne l'écrase pas.
            if (cursor == from) cursor = from + count
            positionMs.value = cursor.toLong() * 1_000 / AudioBudget.SAMPLE_RATE
        }
        if (cursor >= samples.size) {
            output.drain()
            cursor = 0
            positionMs.value = 0
            playing.value = false
        }
    }

    override fun pause() {
        playing.value = false
        line?.let { runCatching { it.stop(); it.flush() } }
    }

    override fun seek(ms: Long) {
        cursor = (ms.coerceIn(0, durationMs) * AudioBudget.SAMPLE_RATE / 1_000).toInt()
        positionMs.value = ms.coerceIn(0, durationMs)
        line?.let { runCatching { it.flush() } }
    }

    override fun release() {
        playing.value = false
        worker?.join(500)
        synchronized(lock) {
            line?.let { runCatching { it.close() } }
            line = null
            pcm = null
        }
    }

    private companion object {
        /** 100 ms par écriture : la position avance au dixième de seconde, et « Pause » répond vite. */
        const val BLOCK = AudioBudget.SAMPLE_RATE / 10
    }
}
