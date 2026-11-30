package com.skohscripts.kairos.core.notes

/**
 * Un enregistrement encodé, prêt à entrer dans une note (docs/spec/notes-vocales.md § Modèle et plafonds) : produit par la
 * plateforme, écrit tel quel par le dépôt. [data] : le flux Ogg Opus en Base64 standard.
 */
data class EncodedAudio(val mime: String, val durationMs: Long, val data: String)

/** Plafonds et réglages d'encodage des notes vocales (docs/spec/notes-vocales.md), communs aux trois plateformes. */
object AudioBudget {
    /** Notes vocales au plus par note. */
    const val MAX_AUDIOS = 4

    /** Durée d'un enregistrement au plus : il s'arrête de lui-même à deux minutes. */
    const val MAX_DURATION_MS = 120_000L

    /** En dessous, l'enregistrement de la tuile n'est pas gardé : un toucher par erreur ne crée pas de note. */
    const val MIN_DURATION_MS = 1_000L

    /** Marge à l'import : un flux un peu plus long (fin de la dernière trame) reste lisible. */
    const val IMPORT_TOLERANCE_MS = 1_000L

    /** Fréquence d'échantillonnage de l'Opus, celle des positions de granule de l'Ogg (RFC 7845). */
    const val SAMPLE_RATE = 48_000

    /** Durée d'une trame Opus. */
    const val FRAME_MS = 20

    /** Échantillons d'une trame à [SAMPLE_RATE]. */
    const val FRAME_SAMPLES = SAMPLE_RATE * FRAME_MS / 1_000

    /** Débit visé : environ 240 Ko pour deux minutes de voix. */
    const val BITRATE = 16_000

    const val OGG_OPUS = "audio/ogg; codecs=opus"

    /** « m:ss » d'une durée en millisecondes, arrondie à la seconde inférieure (minuteur et lecteur). */
    fun clock(ms: Long): String {
        val seconds = (ms.coerceAtLeast(0) / 1_000)
        return "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"
    }

    /** Une durée lue à l'import est acceptée jusqu'à [MAX_DURATION_MS] + [IMPORT_TOLERANCE_MS]. */
    fun acceptable(durationMs: Long): Boolean = durationMs in 1..(MAX_DURATION_MS + IMPORT_TOLERANCE_MS)
}
