package com.skohscripts.kairos.ui.notes

import com.skohscripts.kairos.core.notes.EncodedAudio
import kotlinx.coroutines.flow.StateFlow

/**
 * Notes vocales, fournies par la plateforme (docs/spec/notes-vocales.md § Services des plateformes) : enregistrement au micro,
 * encodé en Ogg Opus sur l'appareil, et lecture. `AppServices.voice` est `null` dans les tests d'un écran seul et dans la
 * démonstration : ni bouton ni lecteur.
 */
interface VoiceService {
    /** La plateforme sait enregistrer (micro, et sur le web l'encodage Opus du navigateur). Sinon, pas de bouton. */
    val canRecord: Boolean

    /** Démarre un enregistrement ; `null` si le micro est indisponible ou refusé (le système a pu demander l'autorisation). */
    suspend fun record(): VoiceRecording?

    /** Un lecteur de la note vocale [data] (Ogg Opus en Base64) ; à libérer ([VoicePlayer.release]). */
    fun player(data: String, durationMs: Long): VoicePlayer
}

/**
 * Un enregistrement en cours. Il peut s'arrêter de lui-même : deux minutes atteintes, ou Kairos passé en arrière-plan sur
 * Android ; [ended] passe alors à vrai, et l'écran appelle [stop] pour garder ce qui a été enregistré.
 */
interface VoiceRecording {
    val elapsedMs: StateFlow<Long>

    /** Niveau de la voix, de 0 à 1. */
    val level: StateFlow<Float>

    /** Vrai une fois l'enregistrement arrêté de lui-même. */
    val ended: StateFlow<Boolean>

    /** Arrête et rend l'enregistrement encodé ; `null` s'il est vide. */
    suspend fun stop(): EncodedAudio?

    /** Arrête sans rien garder. */
    fun cancel()
}

/** Un lecteur de note vocale. */
interface VoicePlayer {
    val durationMs: Long
    val positionMs: StateFlow<Long>
    val playing: StateFlow<Boolean>
    fun play()
    fun pause()
    fun seek(ms: Long)
    fun release()
}

/**
 * Ce que la plateforme répond à « Ajouter la tuile » (docs/spec/notes-vocales.md § Ajouter la tuile) : ajoutée, déjà là, ou
 * rien (refus ou erreur, sans message).
 */
enum class TileRequestResult { ADDED, ALREADY_ADDED, NOT_ADDED }

/** La tuile « Note vocale » des réglages rapides (Android). `AppServices.quickTile` est `null` ailleurs. */
interface QuickTileService {
    /** Android 13 et plus : la plateforme sait demander l'ajout. Avant, la carte explique le geste. */
    val canRequest: Boolean

    suspend fun request(): TileRequestResult
}
