package com.skohscripts.kairos.core.text

/**
 * Profondeur d'un fichier JSON reçu (docs/spec/export-import.md § Reading a file, issue #396). Lire un arbre JSON s'appelle
 * soi-même à chaque niveau : quelques milliers de `[` débordent la pile, et ce débordement n'est pas une `Exception` qu'un
 * import attrape. La profondeur se compte donc sur le texte, avant tout arbre.
 */
object JsonNesting {
    /** Niveaux d'objets et de listes acceptés, champs inconnus compris : la limite du contrat d'échange de la suite. */
    const val MAX_LEVELS = 32

    fun isTooDeep(text: String): Boolean {
        var level = 0
        var quoted = false
        var i = 0
        while (i < text.length) {
            when (text[i]) {
                '\\' -> if (quoted) i++
                '"' -> quoted = !quoted
                '{', '[' -> if (!quoted && ++level > MAX_LEVELS) return true
                '}', ']' -> if (!quoted) level--
            }
            i++
        }
        return false
    }
}
