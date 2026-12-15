package com.skohscripts.kairos.core.model

import com.skohscripts.kairos.core.engine.RecurrenceMigration
import com.skohscripts.kairos.core.engine.Workdays
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Entrées du menu « Récurrence » (docs/spec/recurrence.md R20, R21) et leur aperçu (premiere-tache.md). */
class RecurrencePresetTest {
    private val start = LocalDate(2027, 3, 15)

    /** recurrence R20: each menu entry saves the rule it names, the one a pre-4.8 code was rewritten to (R26). */
    @Test
    fun eachEntrySavesTheRuleItNames() {
        assertNull(RecurrencePreset.NONE.forTask(start))
        assertEquals(RepeatRule(RepeatUnit.DAYS), RecurrencePreset.DAILY.forTask(start))
        assertEquals(RepeatRule(RepeatUnit.DAYS, workdaysOnly = true), RecurrencePreset.WORKDAYS.forTask(start))
        // Le lundi 15 mars 2027 : « Chaque semaine (le lundi) », une fois celle-ci faite.
        assertEquals(RepeatRule(RepeatUnit.WEEKS, weekdays = setOf(0)), RecurrencePreset.WEEKLY.forTask(start))
        // « Chaque mois (le 15) » est la règle d'une ancienne série « le N du mois » : à date fixe, reculée au jour ouvré d'avant.
        assertEquals(RecurrenceMigration.dayOfMonthRule(15).canonical(), RecurrencePreset.MONTHLY.forTask(start))
        val yearly = RecurrencePreset.YEARLY.forTask(start)!!
        assertEquals(RepeatUnit.YEARS, yearly.unit)
        assertEquals(3, yearly.month)
        assertEquals(15, yearly.dayOfMonth)
        assertEquals(RepeatTrigger.FIXED_DATE, yearly.trigger)
        assertEquals(true, yearly.moveBack)
        // Un créneau est toujours à date fixe.
        assertEquals(RepeatTrigger.FIXED_DATE, RecurrencePreset.WEEKLY.forBlock(start)!!.trigger)
        assertEquals(RecurrencePreset.MONTHLY.forTask(start), RecurrencePreset.MONTHLY.forBlock(start))
    }

    /** recurrence R21: a rule is a menu entry only for the start date it was made from; otherwise the field shows its summary. */
    @Test
    fun aRuleIsAnEntryOnlyForItsStartDate() {
        for (p in RecurrencePreset.entries) {
            assertEquals(p, RecurrencePreset.ofTask(p.forTask(start), start))
            assertEquals(p, RecurrencePreset.ofBlock(p.forBlock(start), start))
        }
        // Une série du 31 vue sur son occurrence du 30 avril n'est pas « Chaque mois (le 30) » : le champ montre son résumé.
        assertNull(RecurrencePreset.ofTask(RecurrenceMigration.dayOfMonthRule(31), LocalDate(2027, 4, 30)))
        // L'ancienne « mensuelle » (une fois faite) et le « 3e mardi » d'un créneau ne sont plus dans le menu.
        assertNull(RecurrencePreset.ofTask(RepeatRule(RepeatUnit.MONTHS, dayOfMonth = 15, moveBack = false), start))
        assertNull(RecurrencePreset.ofBlock(RepeatRule.from(RepeatUnit.MONTHS, start, RepeatTrigger.FIXED_DATE).copy(byRank = true), start))
        // Une règle annuelle avec une fin n'est pas l'entrée « Chaque année ».
        assertNull(RecurrencePreset.ofTask(RecurrencePreset.YEARLY.forTask(start)!!.copy(count = 3), start))
        // La date de départ enregistrée d'une règle ne compte pas.
        assertEquals(RecurrencePreset.YEARLY, RecurrencePreset.ofTask(RecurrencePreset.YEARLY.forTask(start)!!.copy(start = start), start))
    }

    @Test
    fun thePreviewGivesTheNextDateOfEachEntry() {
        // Vendredi 30 octobre 2026 ; le dimanche 1er novembre est férié, le lundi 2 ne l'est pas.
        val holidays = Workdays.holidaysFor(LocalDate(2026, 10, 30), country = "FR", extra = "") +
            Workdays.holidaysFor(LocalDate(2027, 10, 30), country = "FR", extra = "")
        val preview = RecurrencePreset.preview(LocalDate(2026, 10, 30), holidays)
        assertEquals(
            listOf(RecurrencePreset.DAILY, RecurrencePreset.WORKDAYS, RecurrencePreset.WEEKLY, RecurrencePreset.MONTHLY, RecurrencePreset.YEARLY),
            preview.keys.toList(),
        )
        assertEquals(LocalDate(2026, 10, 31), preview[RecurrencePreset.DAILY])
        assertEquals(LocalDate(2026, 11, 2), preview[RecurrencePreset.WORKDAYS])
        assertEquals(LocalDate(2026, 11, 6), preview[RecurrencePreset.WEEKLY])
        // Le 30 novembre 2026 est un lundi ouvré.
        assertEquals(LocalDate(2026, 11, 30), preview[RecurrencePreset.MONTHLY])
        // Le samedi 30 octobre 2027 recule au vendredi 29.
        assertEquals(LocalDate(2027, 10, 29), preview[RecurrencePreset.YEARLY])
    }

    @Test
    fun workingDaysSkipAHolidayAndTheMonthMovesBack() {
        // Mardi 10 novembre 2026 : le 11 est férié, « jours ouvrés » passe au 12.
        val holidays = Workdays.holidaysFor(LocalDate(2026, 11, 10), country = "FR", extra = "")
        assertEquals(LocalDate(2026, 11, 12), RecurrencePreset.preview(LocalDate(2026, 11, 10), holidays)[RecurrencePreset.WORKDAYS])
        // Le 25 décembre est férié : « Chaque mois (le 25) » recule au jeudi 24.
        val christmas = Workdays.holidaysFor(LocalDate(2026, 12, 25), country = "FR", extra = "")
        assertEquals(LocalDate(2026, 12, 24), RecurrencePreset.preview(LocalDate(2026, 11, 25), christmas)[RecurrencePreset.MONTHLY])
        // En décembre, le mois suivant est janvier de l'année d'après.
        assertEquals(LocalDate(2027, 1, 15), RecurrencePreset.preview(LocalDate(2026, 12, 15), emptySet())[RecurrencePreset.MONTHLY])
    }
}
