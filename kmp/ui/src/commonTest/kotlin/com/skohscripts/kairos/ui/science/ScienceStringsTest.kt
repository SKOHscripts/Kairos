package com.skohscripts.kairos.ui.science

import com.skohscripts.kairos.core.alerts.PomodoroScience
import com.skohscripts.kairos.core.habit.HabitScience
import com.skohscripts.kairos.ui.chrono.POMODORO_CLAIM_TEXTS
import com.skohscripts.kairos.ui.habit.HABIT_CLAIM_TEXTS
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Chaque affirmation des bases scientifiques a son texte, et aucun texte n'est sans affirmation (docs/spec/habitudes.md,
 * docs/spec/pauses-pomodoro.md).
 */
class ScienceStringsTest {
    @Test
    fun everyHabitClaimHasItsTextAndNoTextIsOrphan() {
        assertEquals(HabitScience.CLAIMS.map { it.id }, HABIT_CLAIM_TEXTS.keys.toList())
    }

    @Test
    fun everyPomodoroClaimHasItsTextAndNoTextIsOrphan() {
        assertEquals(PomodoroScience.CLAIMS.map { it.id }, POMODORO_CLAIM_TEXTS.keys.toList())
    }
}
