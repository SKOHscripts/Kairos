package com.skohscripts.kairos.core.notes

import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Enveloppe Ogg Opus des notes vocales (docs/spec/notes-vocales.md § Modèle et plafonds). */
@OptIn(ExperimentalEncodingApi::class)
class OggOpusTest {
    /**
     * 0,3 s d'une sinusoïde à 440 Hz, encodée par ffmpeg et libopus (16 kbit/s, mono, 48 kHz, `-fflags +bitexact`) : un flux
     * écrit par un autre programme, dont les CRC vérifient ceux de [OggOpus]. Amorce 312, position finale 14 712.
     */
    private val reference = Base64.decode("T2dnUwACAAAAAAAAAAAAAAAAAAAAAAIotXIBE09wdXNIZWFkAQE4AYC7AAAAAABPZ2dTAAAAAAAAAAAAAAAAAAABAAAASZW+VAEuT3B1c1RhZ3MGAAAAZmZtcGVnAQAAABQAAABlbmNvZGVyPUxhdmMgbGlib3B1c09nZ1MABHg5AAAAAAAAAAAAAAIAAABMlIfeEEUyOjM2MS42OTApLSosLxh4ggG3bH5A5gAABku047pmEd6dNEZsARzwfiNZtsyF65ne2gSBo3bgtgNcFn7iqKce385a0EuGxi3PgZ2KpCJF3McJXVl4oz/3PEmJIEROODQSvPKmD9Jzu0QjAdBn6TFW2h+dyxmaakfspelI1SiV8wyPLw7Z2HiboxG0HL/dVM5nO7k1AWEdzu5LVKjURyaa6plvjmBaDRbaAuuqc8omJjJn6Ed8bDzSPWeHfNQPyUZ4m6MSVs4f6x7izzTPMTejvk1UXruTLMrp3m+kUYI/STPYqsQU03m1SkpW4O6dNJYB7Yt4m6NfdZz8RZ5Z/HZdHZtC1i3W7dq0/jNKoojx29EA7XTS0fe0L1wvzIX5DuPEnZJaAqHGVhZ4m6MXS922RRWL2wYaQqxXOpEBcTCEbU3IC7dSBcJQJGNxkhGdYx40M2BA1FcPjX/XeJujX3Wc/EXvTdDxqDMwySJ0/JaYanGTvUGim+MuZiBQ8j21HiOUPRlQozvdlHiboxJTqkhOfHalV24RrBWp/i97itDthofWLO5QXEkI5dVTWdLXXUz2IpT2SWKGrxe1ypcAxXiboxJWziIqRNq6jh+uOZepTUzkVbRKTOKdqm3WH1QQpFOh0sAu0IgqZmsbVp0Kj23y0XQJ4rVflkibKx91nPxJDsdD8lPUJfmrjhd7LSnMMTxA49liVEZA6oft/eruNXyEIffVTFWkqUibKtJTqkh6m8amokqJhHKlwX+Ky5wTy6MqJqTr90razH/9gRfqC4SoSJsrH3Wc/EXtyA3LiWqXPKFT0YcORTwndOBp6hbDHDSww6e/yASj+w1sQQaxSJsrH3Wc/Es6RaPIwZd4+vOtnPPXykUaQAcFT7LKTk4R/Z0Xxi5nLd2sSJsq0lOqROIs9FQeF7GBbL8j8PMNS+H18bzglbJVo/rKfJrv66aNQofkSIhImysfdZz8RdC0iSYRZL6huCfC6+3msKx2/kP6k5+v+ISBcuden//mfFTZ5GRgQEgF0Uc6Lv4h5AvBQyu7t9Sz7mc78pjxyA==")

    @Test
    fun aStreamWrittenByLibopusIsRead() {
        val stream = assertNotNull(OggOpus.read(reference))
        assertEquals(16, stream.packets.size)
        assertEquals(312, stream.preSkip)
        assertEquals(48_000, stream.inputRate)
        assertEquals(14_400L, stream.samples)
        assertEquals(300L, stream.durationMs)
    }

    @Test
    fun whatIsWrittenIsReadBackPacketForPacket() {
        val random = Random(7)
        // Tailles autour des bornes du laçage : 254, 255 (un 0 final), 256, 510.
        val sizes = listOf(1, 40, 254, 255, 256, 510) + List(94) { 1 + random.nextInt(300) }
        val packets = sizes.map { size -> ByteArray(size) { random.nextInt().toByte() } }
        val bytes = OggOpus.write(packets, preSkip = 312, inputRate = 48_000, serial = 42)
        val stream = assertNotNull(OggOpus.read(bytes))
        assertEquals(packets.size, stream.packets.size)
        packets.zip(stream.packets).forEach { (a, b) -> assertContentEquals(a, b) }
        assertEquals(312, stream.preSkip)
        assertEquals(100L * 960 - 312, stream.samples)
        assertEquals(1_993L, stream.durationMs)
    }

    @Test
    fun twoMinutesOfVoiceSpreadOverSeveralPages() {
        // 2 min et l'amorce de 312 échantillons tiennent dans 6 001 trames de 20 ms ; une page ne prend que 255 segments.
        val packets = List(6_001) { ByteArray(40) { i -> i.toByte() } }
        val bytes = OggOpus.write(packets, preSkip = 312, inputRate = 48_000, serial = 1, endSamples = 120L * 48_000)
        val pages = bytes.indices.count { i -> i + 4 <= bytes.size && bytes.decodeToString(i, i + 4) == "OggS" }
        assertTrue(pages > 20, "pages : $pages")
        val stream = assertNotNull(OggOpus.read(bytes))
        assertEquals(6_001, stream.packets.size)
        assertEquals(120_000L, stream.durationMs)
    }

    @Test
    fun theLastPageTrimsThePaddingOfTheLastFrame() {
        val packets = List(5) { byteArrayOf(1, 2, 3) }
        val bytes = OggOpus.write(packets, preSkip = 100, inputRate = 16_000, serial = 3, endSamples = 2_000)
        val stream = assertNotNull(OggOpus.read(bytes))
        assertEquals(2_100L, stream.endGranule)
        assertEquals(2_000L, stream.samples)
        assertEquals(16_000, stream.inputRate)
    }

    @Test
    fun aDamagedOrForeignStreamIsRefused() {
        val bytes = OggOpus.write(List(10) { byteArrayOf(9, 9, 9) }, preSkip = 312, inputRate = 48_000, serial = 5)
        assertNotNull(OggOpus.read(bytes))
        // Un octet changé : le CRC de sa page ne correspond plus.
        assertNull(OggOpus.read(bytes.copyOf().also { it[it.size - 1] = (it[it.size - 1] + 1).toByte() }))
        // Tronqué : la dernière page manque.
        assertNull(OggOpus.read(bytes.copyOf(bytes.size - 5)))
        assertNull(OggOpus.read(reference.copyOf(200)))
        // Ni Ogg ni Opus.
        assertNull(OggOpus.read("not an ogg stream at all".encodeToByteArray()))
        assertNull(OggOpus.read(ByteArray(0)))
    }
}
