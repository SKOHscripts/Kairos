package com.skohscripts.kairos.core.notes

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Plafonds des notes vocales (docs/spec/notes-vocales.md § Modèle et plafonds). */
class AudioBudgetTest {
    @Test
    fun theClockShowsMinutesAndSeconds() {
        assertEquals("0:00", AudioBudget.clock(0))
        assertEquals("0:00", AudioBudget.clock(999))
        assertEquals("0:12", AudioBudget.clock(12_400))
        assertEquals("1:05", AudioBudget.clock(65_000))
        assertEquals("2:00", AudioBudget.clock(AudioBudget.MAX_DURATION_MS))
        assertEquals("0:00", AudioBudget.clock(-5))
    }

    @Test
    fun anImportedRecordingMayRunOneSecondOverTwoMinutes() {
        assertTrue(AudioBudget.acceptable(1))
        assertTrue(AudioBudget.acceptable(AudioBudget.MAX_DURATION_MS))
        assertTrue(AudioBudget.acceptable(121_000))
        assertFalse(AudioBudget.acceptable(121_001))
        assertFalse(AudioBudget.acceptable(0))
    }

    @Test
    fun aFrameIsTwentyMillisecondsAtFortyEightKilohertz() {
        assertEquals(960, AudioBudget.FRAME_SAMPLES)
        assertEquals(4, AudioBudget.MAX_AUDIOS)
    }
}
