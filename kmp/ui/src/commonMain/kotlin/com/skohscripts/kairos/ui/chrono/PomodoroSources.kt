package com.skohscripts.kairos.ui.chrono

import androidx.compose.runtime.Composable
import com.skohscripts.kairos.core.alerts.PomodoroScience
import com.skohscripts.kairos.ui.generated.resources.*
import com.skohscripts.kairos.ui.science.SourcesDialog
import org.jetbrains.compose.resources.StringResource

/**
 * Texte de chaque affirmation de [PomodoroScience.CLAIMS] (docs/spec/pauses-pomodoro.md § Ce que dit la recherche), dans les
 * six langues ; `ScienceStringsTest` garde la correspondance.
 */
val POMODORO_CLAIM_TEXTS: Map<String, StringResource> = mapOf(
    "P1" to Res.string.pomodoro_claim_p1,
    "P2" to Res.string.pomodoro_claim_p2,
    "P3" to Res.string.pomodoro_claim_p3,
    "P4" to Res.string.pomodoro_claim_p4,
    "P5" to Res.string.pomodoro_claim_p5,
    "P6" to Res.string.pomodoro_claim_p6,
    "P7" to Res.string.pomodoro_claim_p7,
    "P8" to Res.string.pomodoro_claim_p8,
    "P9" to Res.string.pomodoro_claim_p9,
    "P10" to Res.string.pomodoro_claim_p10,
)

/** « Sources scientifiques » du pomodoro, ouvert depuis la carte « Alertes du chrono » (docs/spec/pauses-pomodoro.md). */
@Composable
fun PomodoroSourcesDialog(onDismiss: () -> Unit) = SourcesDialog(
    PomodoroScience,
    POMODORO_CLAIM_TEXTS,
    intro = Res.string.pomodoro_sources_intro,
    notes = listOf(Res.string.pomodoro_sources_not_claimed),
    tag = "pomodoro-sources",
    onDismiss = onDismiss,
)
