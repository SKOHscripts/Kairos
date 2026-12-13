package com.skohscripts.kairos.ui.habit

import androidx.compose.runtime.Composable
import com.skohscripts.kairos.core.habit.HabitScience
import com.skohscripts.kairos.ui.generated.resources.*
import com.skohscripts.kairos.ui.science.SourcesDialog
import org.jetbrains.compose.resources.StringResource

/**
 * Texte de chaque affirmation de [HabitScience.CLAIMS] (docs/spec/habitudes.md § Base scientifique), dans les six langues.
 * `ScienceStringsTest` garde la correspondance : une affirmation sans texte, ou un texte sans affirmation, fait échouer.
 */
val HABIT_CLAIM_TEXTS: Map<String, StringResource> = mapOf(
    "H1" to Res.string.habit_claim_h1,
    "H2" to Res.string.habit_claim_h2,
    "H3" to Res.string.habit_claim_h3,
    "H4" to Res.string.habit_claim_h4,
    "H5" to Res.string.habit_claim_h5,
    "H6" to Res.string.habit_claim_h6,
    "H7" to Res.string.habit_claim_h7,
    "H8" to Res.string.habit_claim_h8,
    "H9" to Res.string.habit_claim_h9,
    "H10" to Res.string.habit_claim_h10,
    "H11" to Res.string.habit_claim_h11,
    "H12" to Res.string.habit_claim_h12,
    "H13" to Res.string.habit_claim_h13,
)

/**
 * « Sources scientifiques » des habitudes (docs/spec/habitudes.md § Réglages, issue #284), ouvert depuis la carte Habitudes :
 * le dialogue partagé ([SourcesDialog]) sur [HabitScience].
 */
@Composable
fun HabitSourcesDialog(onDismiss: () -> Unit) = SourcesDialog(
    HabitScience,
    HABIT_CLAIM_TEXTS,
    intro = Res.string.habit_sources_intro,
    notes = listOf(Res.string.habit_sources_not_claimed, Res.string.habit_sources_translation),
    tag = "habit-sources",
    onDismiss = onDismiss,
)
