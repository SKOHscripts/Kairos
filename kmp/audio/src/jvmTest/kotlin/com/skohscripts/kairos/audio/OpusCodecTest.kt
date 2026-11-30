package com.skohscripts.kairos.audio

import com.skohscripts.kairos.core.notes.AudioBudget
import com.skohscripts.kairos.core.notes.OggOpus
import kotlin.io.encoding.Base64
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Codec Opus des notes vocales (docs/spec/notes-vocales.md § Codec, § Critères de succès). */
class OpusCodecTest {
    private fun sine(seconds: Double, rate: Int = 48_000, amplitude: Double = 8_000.0) =
        ShortArray((seconds * rate).roundToInt()) { i -> (amplitude * sin(2 * PI * 440 * i / rate)).roundToInt().toShort() }

    private fun rms(pcm: ShortArray, from: Int = 0, to: Int = pcm.size) =
        sqrt((from until to).sumOf { pcm[it].toDouble() * pcm[it] } / (to - from))

    @Test
    fun oneSecondKeepsItsLengthAndItsLevel() {
        val pcm = sine(1.0)
        val audio = assertNotNull(OpusCodec.encode(pcm))
        assertEquals(AudioBudget.OGG_OPUS, audio.mime)
        assertEquals(1_000L, audio.durationMs)
        val stream = assertNotNull(OggOpus.read(Base64.decode(audio.data)))
        assertEquals(1_000L, stream.durationMs)
        val decoded = assertNotNull(OpusCodec.decode(audio.data))
        // Durée à 20 ms près, niveau à 3 dB près (hors bords, où le codec s'installe).
        assertTrue(abs(decoded.size - pcm.size) <= 960, "échantillons : ${decoded.size}")
        val gain = 20 * log10(rms(decoded, 4_800, decoded.size - 4_800) / rms(pcm, 4_800, pcm.size - 4_800))
        assertTrue(abs(gain) < 3.0, "écart de niveau : $gain dB")
    }

    @Test
    fun twoMinutesOfVoiceStayUnderThreeHundredKilobytes() {
        val encoder = OpusStreamEncoder()
        val second = sine(1.0)
        repeat(120) { encoder.write(second) }
        assertEquals(120_000L, encoder.elapsedMs)
        val audio = assertNotNull(encoder.finish())
        assertEquals(120_000L, audio.durationMs)
        val bytes = Base64.decode(audio.data).size
        assertTrue(bytes < 300_000, "taille : $bytes octets")
        assertTrue(AudioBudget.acceptable(assertNotNull(OggOpus.read(Base64.decode(audio.data))).durationMs))
    }

    @Test
    fun aSixteenKilohertzMicrophoneGivesTheSameDuration() {
        val audio = assertNotNull(OpusCodec.encode(sine(0.5, rate = 16_000), sampleRate = 16_000))
        assertEquals(500L, audio.durationMs)
        val decoded = assertNotNull(OpusCodec.decode(audio.data))
        assertTrue(abs(decoded.size - 24_000) <= 960, "échantillons : ${decoded.size}")
    }

    @Test
    fun anOddChunkingGivesTheSameStreamAsOneBlock() {
        val pcm = sine(0.3)
        val chunked = OpusStreamEncoder().apply {
            var i = 0
            while (i < pcm.size) {
                val n = minOf(333, pcm.size - i)
                write(pcm, i, n)
                i += n
            }
        }.finish()
        val whole = OpusCodec.encode(pcm)
        assertEquals(assertNotNull(whole).durationMs, assertNotNull(chunked).durationMs)
        assertEquals(OggOpus.read(Base64.decode(whole.data))?.packets?.size, OggOpus.read(Base64.decode(chunked.data))?.packets?.size)
    }

    @Test
    fun nothingRecordedGivesNothingAndAnUnreadableStreamIsRefused() {
        assertNull(OpusStreamEncoder().finish())
        assertNull(OpusCodec.decode(Base64.encode("pas un ogg".encodeToByteArray())))
        assertNull(OpusCodec.decode("%%%"))
    }
}
