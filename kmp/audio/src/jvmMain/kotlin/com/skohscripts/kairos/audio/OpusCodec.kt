package com.skohscripts.kairos.audio

import com.skohscripts.kairos.core.notes.AudioBudget
import com.skohscripts.kairos.core.notes.EncodedAudio
import com.skohscripts.kairos.core.notes.OggOpus
import io.github.jaredmdobson.concentus.OpusApplication
import io.github.jaredmdobson.concentus.OpusDecoder
import io.github.jaredmdobson.concentus.OpusEncoder
import io.github.jaredmdobson.concentus.OpusSignal
import kotlin.io.encoding.Base64
import kotlin.random.Random

/**
 * Encodeur incrémental des notes vocales (docs/spec/notes-vocales.md § Codec) : il reçoit le PCM mono 16 bits au fil de
 * l'enregistrement, trame par trame, et ne garde que les paquets Opus (environ 40 octets par trame de 20 ms), jamais deux
 * minutes de PCM. [sampleRate] : 48 000 de préférence ; 16 000 si le micro ne sait pas mieux (Concentus accepte 8, 12, 16, 24
 * et 48 kHz). Pas de fil : l'appelant le nourrit depuis son fil d'enregistrement.
 */
class OpusStreamEncoder(private val sampleRate: Int = AudioBudget.SAMPLE_RATE) {
    init {
        require(sampleRate in SUPPORTED_RATES) { "fréquence non prise en charge : $sampleRate" }
    }

    private val encoder = OpusEncoder(sampleRate, 1, OpusApplication.OPUS_APPLICATION_VOIP).apply {
        setBitrate(AudioBudget.BITRATE)
        setSignalType(OpusSignal.OPUS_SIGNAL_VOICE)
        setUseVBR(true)
        setComplexity(COMPLEXITY)
    }

    /** Échantillons d'une trame de 20 ms à la fréquence d'entrée. */
    val frameSize: Int = sampleRate * AudioBudget.FRAME_MS / 1_000
    private val pending = ShortArray(frameSize)
    private var filled = 0
    private val packets = ArrayList<ByteArray>()
    private val buffer = ByteArray(MAX_PACKET)

    /** Échantillons reçus, à la fréquence d'entrée. */
    var samples: Long = 0
        private set

    /** Durée reçue, en millisecondes. */
    val elapsedMs: Long get() = samples * 1_000 / sampleRate

    /** Ajoute [count] échantillons de [pcm] à partir de [offset]. */
    fun write(pcm: ShortArray, offset: Int = 0, count: Int = pcm.size) {
        var from = offset
        var left = count
        while (left > 0) {
            val take = minOf(left, frameSize - filled)
            pcm.copyInto(pending, filled, from, from + take)
            filled += take
            from += take
            left -= take
            if (filled == frameSize) flushFrame()
        }
        samples += count
    }

    /**
     * Le flux Ogg Opus de ce qui a été reçu (dernière trame complétée de silence, puis coupée par la position finale), ou `null`
     * si rien n'a été reçu. Le décalage d'amorce est celui de l'encodeur, ramené à 48 kHz.
     */
    fun finish(): EncodedAudio? {
        if (samples == 0L) return null
        val ratio = AudioBudget.SAMPLE_RATE / sampleRate
        val preSkip = encoder.lookahead * ratio
        val endSamples = samples * ratio
        // L'encodeur rend le son avec [preSkip] de retard : du silence jusqu'à ce que les trames couvrent tout l'enregistrement,
        // sans quoi la fin (quelques millisecondes) manquerait au décodage.
        while (filled > 0 || packets.size.toLong() * AudioBudget.FRAME_SAMPLES < endSamples + preSkip) {
            pending.fill(0, filled, frameSize)
            flushFrame()
        }
        val ogg = OggOpus.write(packets, preSkip, sampleRate, Random.nextInt(), endSamples = endSamples)
        return EncodedAudio(AudioBudget.OGG_OPUS, endSamples * 1_000 / AudioBudget.SAMPLE_RATE, Base64.encode(ogg))
    }

    private fun flushFrame() {
        val length = encoder.encode(pending, 0, frameSize, buffer, 0, buffer.size)
        packets += buffer.copyOf(length)
        filled = 0
    }

    private companion object {
        val SUPPORTED_RATES = setOf(8_000, 12_000, 16_000, 24_000, 48_000)

        /** Paquet Opus le plus long possible (RFC 6716 § 3.4). */
        const val MAX_PACKET = 1_275

        /** Complexité moyenne : la voix à 16 kbit/s n'y perd rien, et un vieux téléphone suit le temps réel. */
        const val COMPLEXITY = 5
    }
}

/** Encodage d'un bloc et décodage des notes vocales (docs/spec/notes-vocales.md § Codec). */
object OpusCodec {
    /** [pcm] mono 16 bits à [sampleRate], d'un trait. */
    fun encode(pcm: ShortArray, sampleRate: Int = AudioBudget.SAMPLE_RATE): EncodedAudio? =
        OpusStreamEncoder(sampleRate).apply { write(pcm) }.finish()

    /**
     * Le PCM mono 16 bits à 48 kHz d'une note vocale ([data] : l'Ogg Opus en Base64), amorce retirée et coupé à la durée du flux ;
     * `null` si le flux est illisible.
     */
    fun decode(data: String): ShortArray? {
        val stream = runCatching { OggOpus.read(Base64.decode(data)) }.getOrNull() ?: return null
        return runCatching {
            val decoder = OpusDecoder(AudioBudget.SAMPLE_RATE, 1)
            val out = ShortArray(stream.packets.size * MAX_FRAME)
            var written = 0
            for (packet in stream.packets) {
                written += decoder.decode(packet, 0, packet.size, out, written, MAX_FRAME, false)
            }
            val start = stream.preSkip.coerceAtMost(written)
            val end = (stream.preSkip + stream.samples).coerceAtMost(written.toLong()).toInt()
            out.copyOfRange(start, end)
        }.getOrNull()
    }

    /** Trame Opus la plus longue (120 ms à 48 kHz) : de quoi décoder un paquet venu d'ailleurs. */
    private const val MAX_FRAME = 5_760
}
