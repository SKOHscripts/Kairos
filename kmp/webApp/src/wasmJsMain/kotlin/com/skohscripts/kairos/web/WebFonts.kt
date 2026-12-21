package com.skohscripts.kairos.web

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.platform.Font
import org.jetbrains.skiko.loadBytesFromPath

/**
 * Polices de repli de la version web (docs/spec/web-fonts.md R2) : les symboles de l'interface que Roboto n'a pas
 * (`→`, `▷`, `⚠`, `↪`…), servis par le site à côté de l'application (`fonts/`, produits par `kmp/tools/make_web_fonts.py`).
 * Préchargées dans le résolveur de Compose, ils ne déclenchent plus le téléchargement de polices Noto chez Google.
 */
internal object WebFonts {
    /** Fichiers servis, relatifs à la page ; l'ordre est celui de la recherche d'un caractère. */
    val FILES = listOf("fonts/kairos-symbols-math.ttf", "fonts/kairos-symbols-2.ttf")

    /** Les familles prêtes à précharger ; une police illisible est sautée (l'interface montre alors un carré vide). */
    suspend fun load(): List<FontFamily> = FILES.mapNotNull { path ->
        runCatching { FontFamily(Font(path.substringAfterLast('/'), loadBytesFromPath(path))) }
            .onFailure { println("Kairos: fallback font $path unreadable: $it") }
            .getOrNull()
    }
}
