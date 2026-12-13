package com.skohscripts.kairos.core.alerts

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Base scientifique des pauses (docs/spec/pauses-pomodoro.md § Ce que dit la recherche). */
class PomodoroScienceTest {
    @Test
    fun everyClaimHasAtLeastOneExistingReference() {
        for (claim in PomodoroScience.CLAIMS) {
            assertTrue(claim.refs.isNotEmpty(), "${claim.id} sans référence")
            for (ref in claim.refs) assertTrue(PomodoroScience.reference(ref) != null, "${claim.id} cite $ref, inconnue")
        }
    }

    @Test
    fun noOrphanReference() {
        val cited = PomodoroScience.CLAIMS.flatMap { it.refs }.toSet()
        assertEquals(emptyList(), PomodoroScience.REFERENCES.map { it.id }.filterNot { it in cited })
    }

    @Test
    fun idsAreR1ToR26AndP1ToP10() {
        assertEquals((1..26).map { "R$it" }, PomodoroScience.REFERENCES.map { it.id })
        assertEquals((1..10).map { "P$it" }, PomodoroScience.CLAIMS.map { it.id })
    }

    @Test
    fun doisAreWellFormed() {
        val doi = Regex("""^10\.\d{4,9}/\S+$""")
        for (r in PomodoroScience.REFERENCES) assertTrue(doi.matches(r.doi), "${r.id} : DOI mal formé ${r.doi}")
    }
}
