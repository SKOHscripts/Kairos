package com.skohscripts.kairos.core.model

import kotlin.time.Instant

/**
 * Une note vocale d'une note (docs/spec/notes-vocales.md, issue #299), encodée sur l'appareil. **Immuable**, comme une image
 * ([NoteImage]) : on l'ajoute ou on la retire. [data] : le flux Ogg Opus en Base64 standard, tel qu'il est stocké, exporté et
 * synchronisé ; [mime] vaut `audio/ogg; codecs=opus` ; [durationMs] est lue dans le flux à l'écriture. Ordre d'une note :
 * [createdAt], puis [id].
 */
data class NoteAudio(
    val id: Long,
    val noteId: Long,
    val createdAt: Instant,
    val mime: String,
    val durationMs: Long,
    val data: String,
)
