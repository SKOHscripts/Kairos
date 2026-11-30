package com.skohscripts.kairos.audio

import com.skohscripts.kairos.core.notes.AudioBudget
import com.skohscripts.kairos.core.notes.EncodedAudio
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.sqrt

/**
 * Un enregistrement en cours, commun à Android et au bureau (docs/spec/notes-vocales.md § Services des plateformes) : la
 * plateforme lit le micro sur son fil et passe chaque bloc à [feed] ; on encode au fil de l'eau, on publie la durée et le niveau,
 * et on s'arrête de soi-même à deux minutes ([AudioBudget.MAX_DURATION_MS]).
 */
class PcmRecording(val sampleRate: Int = AudioBudget.SAMPLE_RATE) {
    private val encoder = OpusStreamEncoder(sampleRate)
    private val maxSamples = AudioBudget.MAX_DURATION_MS * sampleRate / 1_000
    private val _elapsedMs = MutableStateFlow(0L)
    private val _level = MutableStateFlow(0f)

    /** Durée enregistrée, en millisecondes. */
    val elapsedMs: StateFlow<Long> = _elapsedMs.asStateFlow()

    /** Niveau de la voix, de 0 à 1 (moyenne quadratique du dernier bloc, à l'échelle de la parole). */
    val level: StateFlow<Float> = _level.asStateFlow()

    /** Vrai une fois les deux minutes atteintes : la plateforme cesse de lire le micro. */
    @Volatile
    var full: Boolean = false
        private set

    /** Encode [count] échantillons de [block] ; rend `false` quand l'enregistrement est plein. */
    @Synchronized
    fun feed(block: ShortArray, count: Int = block.size): Boolean {
        if (full) return false
        val take = minOf(count.toLong(), maxSamples - encoder.samples).toInt()
        if (take > 0) {
            encoder.write(block, 0, take)
            var sum = 0.0
            for (i in 0 until take) sum += block[i].toDouble() * block[i]
            // La parole tourne autour de -20 dBFS : ×4 la remet au milieu de la barre.
            _level.value = (sqrt(sum / take) / Short.MAX_VALUE * 4).coerceIn(0.0, 1.0).toFloat()
            _elapsedMs.value = encoder.elapsedMs
        }
        if (encoder.samples >= maxSamples) full = true
        return !full
    }

    /** Le flux encodé de ce qui a été enregistré ; `null` si rien ne l'a été. */
    @Synchronized
    fun finish(): EncodedAudio? = encoder.finish()
}
