package com.skohscripts.kairos.core.science

/** Niveau de preuve d'une affirmation (docs/spec/habitudes.md § Base scientifique, docs/spec/pauses-pomodoro.md). */
enum class EvidenceLevel { SOLID, MODERATE, WEAK }

/** Référence publiée : [id] (« R6 »), [citation] APA en texte (non traduite), [doi] sans préfixe (« 10.1002/ejsp.674 »). */
data class Reference(val id: String, val citation: String, val doi: String)

/**
 * Affirmation affichée : [id] (« H1 », « P1 » ; texte dans les ressources `habit_claim_h1`, `pomodoro_claim_p1`), [level],
 * [refs] identifiants de [Reference].
 */
data class Claim(val id: String, val level: EvidenceLevel, val refs: List<String>)

/**
 * Une base scientifique (docs/spec/pauses-pomodoro.md § Base scientifique partagée) : ses références et ses affirmations, source
 * unique de l'écran « Sources scientifiques » et de la page du site (`kmp/tools/make_science_pages.py`, qui lit les listes
 * `REFERENCES` et `CLAIMS` dans le source de chaque base).
 */
interface ScienceBase {
    val references: List<Reference>
    val claims: List<Claim>

    /** La référence [id], ou `null`. */
    fun reference(id: String): Reference? = references.firstOrNull { it.id == id }

    /** Lien d'un DOI. */
    fun doiUrl(doi: String): String = "https://doi.org/$doi"
}
