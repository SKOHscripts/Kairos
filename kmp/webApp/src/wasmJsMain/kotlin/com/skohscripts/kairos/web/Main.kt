package com.skohscripts.kairos.web

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.window.ComposeViewport
import com.skohscripts.kairos.ui.KairosApp
import com.skohscripts.kairos.ui.Platform
import kotlinx.browser.document

/** Point d'entrée de la version web (docs/spec/distribution.md § Web). */
@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    ComposeViewport(document.body!!) {
        // Polices de repli préchargées avant le premier texte (docs/spec/web-fonts.md R2) : un symbole dessiné
        // sans elles serait signalé à Compose, qui partirait le chercher chez Google.
        val resolver = LocalFontFamilyResolver.current
        var fontsReady by remember { mutableStateOf(false) }
        LaunchedEffect(resolver) {
            WebFonts.load().forEach { font ->
                runCatching { resolver.preload(font) }.onFailure { println("Kairos: fallback font not loaded: $it") }
            }
            fontsReady = true
            // Le message de chargement (et de navigateur trop ancien) vit dans
            // index.html ; il est retiré dès que l'interface prend la page.
            document.getElementById("kairos-loading")?.remove()
        }
        if (fontsReady) KairosApp(Platform.WEB, splash = true) { WebServices.open() }
    }
}
