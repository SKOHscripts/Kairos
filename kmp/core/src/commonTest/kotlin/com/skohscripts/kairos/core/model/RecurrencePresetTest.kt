package com.skohscripts.kairos.core.model

import com.skohscripts.kairos.core.engine.Workdays
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Entrées du menu « Récurrence » (docs/spec/recurrence-personnalisee.md § Entrées du menu) et leur aperçu (premiere-tache.md). */
class RecurrencePresetTest {
    private val start = LocalDate(2027, 3, 15)

    @Test
    fun eachEntrySavesTheRuleItNames() {
        assertEquals(TaskRepeat(TaskRecurrence.WEEKLY), RecurrencePreset.WEEKLY.forTask(start))
        // « Chaque mois (le 15) » est « le N du mois » : à date fixe, reculé au jour ouvré d'avant (propriétaire, 2026-12-14).
        assertEquals(TaskRepeat(TaskRecurrence.MONTHLY_ON_DAY, dayOfMonth = 15), RecurrencePreset.MONTHLY.forTask(start))
        val yearly = RecurrencePreset.YEARLY.forTask(start)
        assertEquals(TaskRecurrence.CUSTOM, yearly.recurrence)
        assertEquals(RepeatUnit.YEARS, yearly.rule!!.unit)
        assertEquals(3, yearly.rule.month)
        assertEquals(15, yearly.rule.dayOfMonth)
        assertEquals(RepeatTrigger.FIXED_DATE, yearly.rule.trigger)
        assertEquals(true, yearly.rule.moveBack)
        assertEquals(BlockRepeat(BlockRecurrence.MONTHLY_DAY), RecurrencePreset.MONTHLY.forBlock(start))
        assertEquals(BlockRecurrence.CUSTOM, RecurrencePreset.YEARLY.forBlock(start).recurrence)
    }

    @Test
    fun aRuleIsAnEntryOnlyForItsStartDate() {
        for (p in RecurrencePreset.entries) {
            val t = p.forTask(start)
            assertEquals(p, RecurrencePreset.ofTask(t.recurrence, t.dayOfMonth, t.rule, start))
            val b = p.forBlock(start)
            assertEquals(p, RecurrencePreset.ofBlock(b.recurrence, b.rule, start))
        }
        // Une série du 31 vue sur son occurrence du 30 avril n'est pas « Chaque mois (le 30) » : le champ montre son résumé.
        assertNull(RecurrencePreset.ofTask(TaskRecurrence.MONTHLY_ON_DAY, 31, null, LocalDate(2027, 4, 30)))
        // L'ancienne « mensuelle » (une fois faite) et le « 3e mardi » d'un créneau ne sont plus dans le menu.
        assertNull(RecurrencePreset.ofTask(TaskRecurrence.MONTHLY, 15, null, start))
        assertNull(RecurrencePreset.ofBlock(BlockRecurrence.MONTHLY_WEEKDAY, null, start))
        // Une règle annuelle avec une fin n'est pas l'entrée « Chaque année ».
        val ending = RecurrencePreset.YEARLY.forTask(start).rule!!.copy(count = 3)
        assertNull(RecurrencePreset.ofTask(TaskRecurrence.CUSTOM, null, ending, start))
        // La date de départ enregistrée d'une règle ne compte pas.
        val stored = RecurrencePreset.YEARLY.forTask(start).rule!!.copy(start = start)
        assertEquals(RecurrencePreset.YEARLY, RecurrencePreset.ofTask(TaskRecurrence.CUSTOM, null, stored, start))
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
