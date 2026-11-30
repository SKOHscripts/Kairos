package com.skohscripts.kairos.core.notes

/**
 * Un flux Opus lu dans son enveloppe Ogg : ses paquets audio (sans les en-têtes), le décalage d'amorce ([preSkip], en
 * échantillons à 48 kHz) et sa durée jouée.
 */
class OpusStream(val packets: List<ByteArray>, val preSkip: Int, val inputRate: Int, val endGranule: Long) {
    /** Échantillons joués (à 48 kHz) : la position finale moins l'amorce. */
    val samples: Long get() = (endGranule - preSkip).coerceAtLeast(0)
    val durationMs: Long get() = samples * 1_000 / AudioBudget.SAMPLE_RATE
}

/**
 * Enveloppe Ogg des notes vocales (docs/spec/notes-vocales.md § Modèle et plafonds ; Ogg : RFC 3533, Opus dans Ogg :
 * RFC 7845), pure et commune : le bureau et Android y mettent les paquets de Concentus, le web ceux de WebCodecs, et l'import
 * s'en sert pour vérifier une note vocale. Mono, famille de canaux 0.
 */
object OggOpus {
    private const val HEADER_TYPE_CONTINUED = 0x01
    private const val HEADER_TYPE_FIRST = 0x02
    private const val HEADER_TYPE_LAST = 0x04
    private const val MAX_SEGMENTS = 255
    private val CAPTURE = "OggS".encodeToByteArray()
    private val OPUS_HEAD = "OpusHead".encodeToByteArray()
    private val OPUS_TAGS = "OpusTags".encodeToByteArray()
    private const val VENDOR = "Kairos"

    /**
     * Le flux Ogg de [packets] (des trames Opus de [frameSamples] échantillons à 48 kHz) : page `OpusHead`, page `OpusTags`,
     * puis les paquets, 255 segments au plus par page et jamais un paquet coupé entre deux pages (une trame de voix tient
     * dans un segment ou deux). [endSamples] : les échantillons réels de l'enregistrement, pour que la dernière page coupe
     * le bourrage de la dernière trame (RFC 7845 § 4.4) ; par défaut, toutes les trames.
     */
    fun write(
        packets: List<ByteArray>,
        preSkip: Int,
        inputRate: Int,
        serial: Int,
        frameSamples: Int = AudioBudget.FRAME_SAMPLES,
        endSamples: Long? = null,
    ): ByteArray {
        require(packets.isNotEmpty()) { "aucun paquet" }
        require(packets.all { it.isNotEmpty() && it.size < MAX_SEGMENTS * 255 }) { "paquet vide ou trop long" }
        val out = ByteSink()
        var sequence = 0
        out.page(HEADER_TYPE_FIRST, 0, serial, sequence++, listOf(head(preSkip, inputRate)))
        out.page(0, 0, serial, sequence++, listOf(tags()))
        val total = packets.size.toLong() * frameSamples
        val end = endSamples?.let { (it + preSkip).coerceIn(1, total) } ?: total
        var index = 0
        while (index < packets.size) {
            val page = ArrayList<ByteArray>()
            var segments = 0
            while (index < packets.size && segments + lacing(packets[index].size) <= MAX_SEGMENTS) {
                segments += lacing(packets[index].size)
                page += packets[index++]
            }
            val last = index == packets.size
            val granule = if (last) end else index.toLong() * frameSamples
            out.page(if (last) HEADER_TYPE_LAST else 0, granule, serial, sequence++, page)
        }
        return out.toByteArray()
    }

    /**
     * Le flux de [bytes], ou `null` s'il n'est pas un Ogg Opus mono lisible : capture `OggS`, version 0, CRC justes, un seul
     * numéro de série, pages numérotées à la suite, `OpusHead` (version 1) puis `OpusTags`, au moins un paquet audio.
     */
    fun read(bytes: ByteArray): OpusStream? = runCatching { parse(bytes) }.getOrNull()

    private fun parse(bytes: ByteArray): OpusStream? {
        val packets = ArrayList<ByteArray>()
        var pending = ByteSink()
        var offset = 0
        var expected = 0
        var serial: Int? = null
        var granule = -1L
        var sawLast = false
        while (offset < bytes.size) {
            if (sawLast) return null
            if (offset + 27 > bytes.size) return null
            if (!bytes.matches(offset, CAPTURE) || bytes[offset + 4].toInt() != 0) return null
            val type = bytes[offset + 5].toInt() and 0xFF
            val pageGranule = bytes.long(offset + 6)
            val pageSerial = bytes.int(offset + 14)
            val pageSequence = bytes.int(offset + 18)
            val crc = bytes.int(offset + 22)
            val count = bytes[offset + 26].toInt() and 0xFF
            val bodyStart = offset + 27 + count
            if (bodyStart > bytes.size) return null
            var bodySize = 0
            for (i in 0 until count) bodySize += bytes[offset + 27 + i].toInt() and 0xFF
            val end = bodyStart + bodySize
            if (end > bytes.size) return null
            if (serial == null) serial = pageSerial else if (serial != pageSerial) return null
            if (pageSequence != expected++) return null
            if ((expected == 1) != (type and HEADER_TYPE_FIRST != 0)) return null
            if (Crc.of(bytes, offset, end, crcAt = offset + 22) != crc) return null
            if (type and HEADER_TYPE_CONTINUED == 0 && pending.size > 0) return null
            var cursor = bodyStart
            for (i in 0 until count) {
                val lace = bytes[offset + 27 + i].toInt() and 0xFF
                pending.write(bytes, cursor, lace)
                cursor += lace
                if (lace < 255) {
                    packets += pending.toByteArray()
                    pending = ByteSink()
                }
            }
            if (pageGranule != -1L) granule = pageGranule
            sawLast = type and HEADER_TYPE_LAST != 0
            offset = end
        }
        if (!sawLast || pending.size > 0 || packets.size < 3) return null
        val head = packets[0]
        if (head.size < 19 || !head.matches(0, OPUS_HEAD) || head[8].toInt() != 1) return null
        if ((head[9].toInt() and 0xFF) !in 1..2 || head[18].toInt() != 0) return null
        if (!packets[1].matches(0, OPUS_TAGS)) return null
        val preSkip = (head[10].toInt() and 0xFF) or ((head[11].toInt() and 0xFF) shl 8)
        val inputRate = head.int(12)
        if (granule < 0) return null
        return OpusStream(packets.subList(2, packets.size).toList(), preSkip, inputRate, granule)
    }

    /** `OpusHead` (RFC 7845 § 5.1) : version 1, mono, amorce, fréquence d'origine, gain nul, famille 0. */
    private fun head(preSkip: Int, inputRate: Int): ByteArray = ByteSink().apply {
        write(OPUS_HEAD)
        byte(1)
        byte(1)
        short(preSkip)
        int(inputRate)
        short(0)
        byte(0)
    }.toByteArray()

    /** `OpusTags` (RFC 7845 § 5.2) : le fournisseur, aucun commentaire. */
    private fun tags(): ByteArray = ByteSink().apply {
        write(OPUS_TAGS)
        val vendor = VENDOR.encodeToByteArray()
        int(vendor.size)
        write(vendor)
        int(0)
    }.toByteArray()

    /** Valeurs de laçage d'un paquet : un 255 par tranche pleine, puis le reste (un 0 si la taille est un multiple de 255). */
    private fun lacing(size: Int) = size / 255 + 1

    private fun ByteSink.page(type: Int, granule: Long, serial: Int, sequence: Int, packets: List<ByteArray>) {
        val page = ByteSink()
        page.write(CAPTURE)
        page.byte(0)
        page.byte(type)
        page.long(granule)
        page.int(serial)
        page.int(sequence)
        page.int(0)
        page.byte(packets.sumOf { lacing(it.size) })
        for (packet in packets) {
            repeat(packet.size / 255) { page.byte(255) }
            page.byte(packet.size % 255)
        }
        for (packet in packets) page.write(packet)
        val bytes = page.toByteArray()
        val crc = Crc.of(bytes, 0, bytes.size, crcAt = 22)
        for (i in 0 until 4) bytes[22 + i] = (crc ushr (8 * i)).toByte()
        write(bytes)
    }

    private fun ByteArray.matches(at: Int, tag: ByteArray) = at + tag.size <= size && tag.indices.all { this[at + it] == tag[it] }

    private fun ByteArray.int(at: Int): Int =
        (this[at].toInt() and 0xFF) or ((this[at + 1].toInt() and 0xFF) shl 8) or
            ((this[at + 2].toInt() and 0xFF) shl 16) or ((this[at + 3].toInt() and 0xFF) shl 24)

    private fun ByteArray.long(at: Int): Long = (int(at).toLong() and 0xFFFFFFFFL) or (int(at + 4).toLong() shl 32)

    /** CRC des pages Ogg : polynôme 0x04C11DB7, sans réflexion, valeur initiale et finale nulles. */
    private object Crc {
        private val TABLE = IntArray(256) { i ->
            var r = i shl 24
            repeat(8) { r = if (r and 0x80000000.toInt() != 0) (r shl 1) xor 0x04C11DB7 else r shl 1 }
            r
        }

        /** Le CRC de `bytes[from, to)`, les quatre octets du champ CRC (à [crcAt]) comptés nuls. */
        fun of(bytes: ByteArray, from: Int, to: Int, crcAt: Int): Int {
            var crc = 0
            for (i in from until to) {
                val b = if (i in crcAt until crcAt + 4) 0 else bytes[i].toInt() and 0xFF
                crc = (crc shl 8) xor TABLE[((crc ushr 24) xor b) and 0xFF]
            }
            return crc
        }
    }
}

/** Tampon d'octets extensible, en petit-boutiste (Ogg et Opus) : `core` n'a pas de flux d'entrée-sortie. */
private class ByteSink {
    private var buffer = ByteArray(256)
    var size = 0
        private set

    private fun ensure(more: Int) {
        if (size + more > buffer.size) buffer = buffer.copyOf(maxOf(buffer.size * 2, size + more))
    }

    fun byte(value: Int) {
        ensure(1)
        buffer[size++] = value.toByte()
    }

    fun short(value: Int) {
        byte(value)
        byte(value ushr 8)
    }

    fun int(value: Int) {
        for (i in 0 until 4) byte(value ushr (8 * i))
    }

    fun long(value: Long) {
        int(value.toInt())
        int((value ushr 32).toInt())
    }

    fun write(bytes: ByteArray, from: Int = 0, count: Int = bytes.size) {
        ensure(count)
        bytes.copyInto(buffer, size, from, from + count)
        size += count
    }

    fun toByteArray(): ByteArray = buffer.copyOf(size)
}
