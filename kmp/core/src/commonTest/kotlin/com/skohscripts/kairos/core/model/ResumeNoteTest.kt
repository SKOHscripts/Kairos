package com.skohscripts.kairos.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Note « Pour reprendre » (docs/spec/pauses-pomodoro.md § Note « Pour reprendre »). */
class ResumeNoteTest {
    @Test
    fun writesAtTheTopAndReadsBack() {
        assertEquals("↪ Section 3", ResumeNote.write("", "Section 3"))
        val d = ResumeNote.write("Plan du rapport", "  Section 3  ")
        assertEquals("↪ Section 3\n\nPlan du rapport", d)
        assertEquals("Section 3", ResumeNote.of(d))
        assertNull(ResumeNote.of("Plan du rapport"))
    }

    @Test
    fun replacesAndClears() {
        val d = ResumeNote.write("Plan", "Section 3")
        assertEquals("↪ Annexe\n\nPlan", ResumeNote.write(d, "Annexe"))
        assertEquals("Plan", ResumeNote.write(d, "   "))
        assertEquals("Plan", ResumeNote.clear(d))
        assertEquals("", ResumeNote.clear("↪ Seule"))
    }

    @Test
    fun aDescriptionWithoutNoteIsLeftIntact() {
        assertEquals("\nTexte ↪ milieu", ResumeNote.clear("\nTexte ↪ milieu"))
        assertNull(ResumeNote.of("Texte\n↪ pas en tête"))
    }

    @Test
    fun oneLineAtMostMaxCharacters() {
        assertEquals("↪ un deux trois", ResumeNote.write("", "un\ndeux\r\n  trois"))
        assertEquals(ResumeNote.MAX, ResumeNote.normalize("x".repeat(500)).length)
    }
}
