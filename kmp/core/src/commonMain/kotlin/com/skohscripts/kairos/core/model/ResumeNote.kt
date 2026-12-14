package com.skohscripts.kairos.core.model

/**
 * Note « Pour reprendre » (docs/spec/pauses-pomodoro.md § Note « Pour reprendre ») : une ligne en tête de la description de la
 * tâche, marquée par [MARK], lisible partout où la description se lit. Dans la description plutôt qu'une colonne : demandé par
 * le propriétaire, et ni schéma, ni export, ni synchronisation à changer. Pur.
 */
object ResumeNote {
    /** Début de la ligne de la note ; indépendant de la langue, pour la relire quelle que soit celle de l'interface. */
    const val MARK = "↪ "

    /** Longueur maximale d'une note. */
    const val MAX = 200

    /** La note en tête de [description], ou `null`. */
    fun of(description: String): String? =
        description.lineSequence().firstOrNull()?.takeIf { it.startsWith(MARK) }?.removePrefix(MARK)?.trim()?.takeIf { it.isNotEmpty() }

    /** [description] sans sa note (la ligne marquée et les lignes vides qui la suivent) ; inchangée sans note. */
    fun clear(description: String): String {
        if (!description.startsWith(MARK)) return description
        return description.substringAfter('\n', "").trimStart('\n')
    }

    /** La note telle qu'elle sera écrite : une ligne, espaces rognés, [MAX] caractères au plus. */
    fun normalize(note: String): String = note.replace(Regex("\\s*[\\r\\n]+\\s*"), " ").trim().take(MAX).trim()

    /** [description] avec [note] en tête, à la place d'une note existante ; une note vide efface. */
    fun write(description: String, note: String): String {
        val line = normalize(note)
        val rest = clear(description)
        return when {
            line.isEmpty() -> rest
            rest.isEmpty() -> MARK + line
            else -> MARK + line + "\n\n" + rest
        }
    }
}
