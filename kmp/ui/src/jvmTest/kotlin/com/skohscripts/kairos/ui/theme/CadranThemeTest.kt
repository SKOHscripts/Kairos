package com.skohscripts.kairos.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import com.skohscripts.kairos.core.model.Settings
import com.skohscripts.kairos.core.settings.SettingsForm
import java.io.File
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Schéma du style Cadran (docs/spec/style-cadran.md § Critères de succès) : lisibilité pour chaque graine proposée. */
class CadranThemeTest {
    private fun contrast(a: Color, b: Color): Double {
        val (hi, lo) = listOf(a.luminance() + 0.05, b.luminance() + 0.05).sortedDescending()
        return hi / lo
    }

    private fun schemes() = ThemeColors.PRESETS.flatMap { preset ->
        val rgb = SettingsForm.parseColor(preset.color)!!
        listOf(false, true).map { dark ->
            "${preset.color} ${if (dark) "sombre" else "clair"}" to CadranTheme.scheme(ThemeColors.schemeFor(preset.color, null, dark), rgb, dark)
        }
    }

    /** style-cadran R4: accent, rouge, violet et vert à 4,5:1 sur la page, la carte et le dialogue, pour chaque graine. */
    @Test
    fun accentAndReservedColorsReadOnPageCardAndDialog() {
        val failures = schemes().flatMap { (name, s) ->
            val green = CadranTheme.extraColors(s, null, dark = s.background.luminance() < 0.5f).ok
            listOf("accent" to s.primary, "rouge" to s.error, "violet" to s.tertiary, "vert" to green).flatMap { (role, color) ->
                listOf("page" to s.background, "carte" to s.surfaceContainerLow, "dialogue" to s.surfaceContainerHigh)
                    .filter { (_, bg) -> contrast(color, bg) < 4.5 }
                    .map { (bg, _) -> "$name : $role sur $bg" }
            }
        }
        assertEquals(emptyList(), failures)
    }

    /** style-cadran R4: texte secondaire, contour et texte sur l'accent lisibles, pour chaque graine. */
    @Test
    fun secondaryTextAndOutlineStayReadable() {
        for ((name, s) in schemes()) {
            for (bg in listOf(s.background, s.surfaceContainerLow, s.surfaceContainerHighest)) {
                assertTrue(contrast(s.onSurfaceVariant, bg) >= 4.5, "$name : texte secondaire")
            }
            assertTrue(contrast(s.outline, s.background) >= 3.0 && contrast(s.outline, s.surfaceContainerLow) >= 3.0, "$name : contour")
            assertTrue(contrast(s.onPrimary, s.primary) >= 4.5, "$name : texte sur l'accent")
        }
    }

    /** style-cadran R3: les gris fixes et l'encre adoucie de la suite, quelle que soit la graine. */
    @Test
    fun greysAreTheIosOnesWhateverTheSeed() {
        val light = CadranTheme.scheme(ThemeColors.schemeFor(Settings.HONEY_THEME_COLOR, null), 0xC28417, dark = false)
        assertEquals(Color(0xFFF2F2F7), light.background)
        assertEquals(Color(0xFFFFFFFF), light.surfaceContainerLow)
        assertEquals(Color(0xFF1C1C1E), light.onSurface)
        val dark = CadranTheme.scheme(ThemeColors.schemeFor(Settings.HONEY_THEME_COLOR, null, dark = true), 0xC28417, dark = true)
        assertEquals(Color(0xFF18181B), dark.background)
        assertEquals(Color(0xFF232327), dark.surfaceContainerLow)
        assertEquals(Color(0xFFF2F2F7), dark.onSurface)
        assertEquals(Color.Transparent, dark.surfaceTint)
    }

    /** style-cadran R2: l'accent garde la teinte de la graine. */
    @Test
    fun theAccentKeepsTheSeedHue() {
        // L'océan en Cadran reste un bleu : la composante bleue domine.
        val ocean = CadranTheme.scheme(KairosLightColors, 0x2F6FED, dark = false).primary
        assertTrue(ocean.blue > ocean.red && ocean.blue > ocean.green, "accent océan : ${Integer.toHexString(ocean.toArgb())}")
    }

    /** style-cadran R2: la graine de l'accent suit la couleur choisie, couleurs du système comprises. */
    @Test
    fun theAccentSeedFollowsTheThemeColor() {
        assertEquals(0xC28417, ThemeColors.accentFor("#C28417", systemAvailable = false))
        assertNull(ThemeColors.accentFor(Settings.SYSTEM_THEME, systemAvailable = true))
        assertEquals(0x2F6FED, ThemeColors.accentFor(Settings.SYSTEM_THEME, systemAvailable = false))
        assertEquals(0x2F6FED, ThemeColors.accentFor("bleu", systemAvailable = false))
    }

    /**
     * style-cadran R13: le libellé de « Arrêter le chrono » atteint 4,5:1 sur `inversePrimary`, et `inversePrimary` 4,5:1 sur
     * la carte « En ce moment » (`inverseSurface`), pour chaque graine, en clair et en sombre, en Cadran et en Material. Le
     * libellé est celui que dessine `RunningCard` : `onInversePrimary` du style, à défaut `onPrimaryContainer`.
     */
    @Test
    fun theStopButtonReadsOnTheRunningCard() {
        val failures = ThemeColors.PRESETS.flatMap { preset ->
            listOf(false, true).flatMap { dark ->
                val material = ThemeColors.schemeFor(preset.color, null, dark)
                val rgb = SettingsForm.parseColor(preset.color)!!
                listOf(
                    "Material" to (material to KairosExtraColors()),
                    "Cadran" to (CadranTheme.scheme(material, rgb, dark) to CadranTheme.extraColors(material, rgb, dark)),
                ).flatMap { (style, pair) ->
                    val (s, extra) = pair
                    val label = extra.onInversePrimary.takeOrElse { s.onPrimaryContainer }
                    val name = "${preset.color} ${if (dark) "sombre" else "clair"} $style"
                    listOfNotNull(
                        "$name : libellé sur le bouton".takeIf { contrast(label, s.inversePrimary) < 4.5 },
                        "$name : bouton sur la carte".takeIf { contrast(s.inversePrimary, s.inverseSurface) < 4.5 },
                    )
                }
            }
        }
        assertEquals(emptyList(), failures)
    }

    /**
     * style-cadran R14: avec l'océan, chaque couleur de Cadran qui a un jeton du thème de la suite lui est égale, en clair
     * et en sombre, et ses formes sont les rayons des jetons (lus dans le sous-module `wip`, à l'épingle).
     */
    @Test
    fun theOceanSchemeIsTheSuiteTheme() {
        val file = File("../../wip/theme/tokens.json")
        assertTrue(file.isFile, "Sous-module wip vide : lancer « git submodule update --init ».")
        val tokens = Json.parseToJsonElement(file.readText()).jsonObject
        val colors = tokens.getValue("color").jsonObject
        fun token(name: String, dark: Boolean): Color {
            val hex = colors.getValue(name).jsonObject.getValue(if (dark) "dark" else "light").jsonPrimitive.content
            return Color(0xFF000000 or hex.removePrefix("#").toLong(16))
        }
        val ocean = SettingsForm.parseColor(Settings.DEFAULT_THEME_COLOR)!!
        for (dark in listOf(false, true)) {
            val material = ThemeColors.schemeFor(Settings.DEFAULT_THEME_COLOR, null, dark)
            val scheme = CadranTheme.scheme(material, ocean, dark)
            val extra = CadranTheme.extraColors(material, ocean, dark)
            val roles = mapOf(
                "page" to scheme.background, "card" to scheme.surfaceContainerLow, "raised" to scheme.surfaceContainerHigh,
                "fill" to scheme.surfaceContainerHighest, "text" to scheme.onSurface, "text-2" to scheme.onSurfaceVariant,
                "outline" to scheme.outline, "separator" to scheme.outlineVariant, "inverse" to scheme.inverseSurface,
                "on-inverse" to scheme.inverseOnSurface, "accent" to scheme.primary, "on-accent" to scheme.onPrimary,
                "accent-inverse" to scheme.inversePrimary, "on-accent-inverse" to extra.onInversePrimary,
                "select" to scheme.secondaryContainer, "on-select" to scheme.onSecondaryContainer,
                "red" to scheme.error, "red-container" to scheme.errorContainer, "on-red-container" to scheme.onErrorContainer,
                "green" to extra.ok, "green-container" to extra.okContainer, "on-green-container" to extra.onOkContainer,
                "purple" to scheme.tertiary, "purple-container" to scheme.tertiaryContainer,
                "on-purple-container" to scheme.onTertiaryContainer,
            )
            for ((name, color) in roles) assertEquals(token(name, dark), color, "$name ${if (dark) "sombre" else "clair"}")
        }
        val values = tokens.getValue("value").jsonObject
        fun radius(name: String) = RoundedCornerShape(values.getValue(name).jsonPrimitive.content.removeSuffix("px").toInt().dp)
        assertEquals(radius("radius-chip"), CadranTheme.shapes.small)
        assertEquals(radius("radius-field"), CadranTheme.shapes.extraSmall)
        assertEquals(radius("radius-card"), CadranTheme.shapes.medium)
        assertEquals(radius("radius-large"), CadranTheme.shapes.large)
        assertEquals(radius("radius-dialog"), CadranTheme.shapes.extraLarge)
    }
}
