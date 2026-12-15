package com.skohscripts.kairos.core.engine

import com.skohscripts.kairos.core.model.BlockException
import com.skohscripts.kairos.core.model.BlockRecurrence
import com.skohscripts.kairos.core.model.RepeatRule
import com.skohscripts.kairos.core.model.RepeatTrigger
import com.skohscripts.kairos.core.model.RepeatUnit
import com.skohscripts.kairos.core.model.Task
import com.skohscripts.kairos.core.model.TaskRecurrence
import com.skohscripts.kairos.core.model.TaskStatus
import com.skohscripts.kairos.core.model.TimeBlock
import com.skohscripts.kairos.core.model.repeatRule
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.atTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/** Règles personnalisées dans le moteur de récurrence (docs/spec/recurrence.md, issues #335 et #337). */
class CustomRecurrenceTest {
    private val now = Instant.parse("2026-12-14T08:00:00Z")
    private fun d(y: Int, m: Int, day: Int) = LocalDate(y, m, day)

    private fun task(id: Long, rule: RepeatRule, deadline: LocalDate?, status: TaskStatus = TaskStatus.TODO, seriesId: Long? = null, period: String = "") = Task(
        id = id, title = "Arroser", recurrence = TaskRecurrence.CUSTOM, recurrenceRule = rule.encode(), deadline = deadline,
        status = status, seriesId = seriesId, recurrencePeriod = period, priority = 1, fibonacciPoints = 2, createdAt = now, updatedAt = now,
    )

    @Test
    fun after_done_gives_the_next_date_of_the_grid_and_restarts_from_today_when_late() {
        val rule = RepeatRule(RepeatUnit.WEEKS, interval = 2, weekdays = setOf(1, 4), start = d(2026, 12, 15))
        val done = task(1, rule, d(2026, 12, 15), TaskStatus.DONE)
        val next = Recurrence.nextOccurrence(done, d(2026, 12, 15), listOf(done), now)!!
        assertEquals(d(2026, 12, 18), next.deadline)
        assertEquals(TaskRecurrence.CUSTOM, next.recurrence)
        assertEquals(done.recurrenceRule, next.recurrenceRule)
        assertEquals(1L, next.seriesId)
        // Faite en retard le mercredi 23 : la grille continue (sans dérive), au mardi 29.
        assertEquals(d(2026, 12, 29), Recurrence.nextOccurrence(done.copy(deadline = d(2026, 12, 18)), d(2026, 12, 23), listOf(done), now)!!.deadline)
    }

    @Test
    fun after_n_occurrences_the_series_stops() {
        val rule = RepeatRule(RepeatUnit.DAYS, count = 2, start = d(2026, 12, 14))
        val first = task(1, rule, d(2026, 12, 14), TaskStatus.DONE)
        val second = task(2, rule, d(2026, 12, 15), TaskStatus.DONE, seriesId = 1)
        assertEquals(d(2026, 12, 15), Recurrence.nextOccurrence(first, d(2026, 12, 14), listOf(first), now)!!.deadline)
        assertNull(Recurrence.nextOccurrence(second, d(2026, 12, 15), listOf(first, second), now))
        // Une date de fin passée arrête aussi la série.
        val until = task(3, RepeatRule(RepeatUnit.DAYS, until = d(2026, 12, 14), start = d(2026, 12, 14)), d(2026, 12, 14), TaskStatus.DONE)
        assertNull(Recurrence.nextOccurrence(until, d(2026, 12, 14), listOf(until), now))
    }

    @Test
    fun a_fixed_date_rule_never_comes_back_on_completion() {
        val rule = RepeatRule(RepeatUnit.WEEKS, weekdays = setOf(0), trigger = RepeatTrigger.FIXED_DATE, start = d(2026, 12, 14))
        val done = task(1, rule, d(2026, 12, 14), TaskStatus.DONE, period = "2026-12-14")
        assertNull(Recurrence.nextOccurrence(done, d(2026, 12, 14), listOf(done), now))
    }

    @Test
    fun fixed_date_occurrences_appear_at_the_start_of_their_period_once() {
        // Toutes les semaines, le mardi et le vendredi, à date fixe, depuis le mardi 15 décembre.
        val rule = RepeatRule(RepeatUnit.WEEKS, weekdays = setOf(1, 4), trigger = RepeatTrigger.FIXED_DATE, start = d(2026, 12, 15))
        val first = task(1, rule, d(2026, 12, 15), period = "2026-12-15")
        // Le mardi 15 : le vendredi de la même semaine apparaît aussi.
        val week = Recurrence.calendarOccurrences(listOf(first), d(2026, 12, 15), emptySet(), now)
        assertEquals(listOf(d(2026, 12, 18)), week.map { it.deadline })
        assertEquals("2026-12-18", week.single().recurrencePeriod)
        assertEquals(1L, week.single().seriesId)
        // Une fois créée, rien de plus cette semaine-là ; le lundi suivant, les deux de la semaine, même si rien n'est fait.
        val friday = week.single().copy(id = 2)
        assertTrue(Recurrence.calendarOccurrences(listOf(first, friday), d(2026, 12, 17), emptySet(), now).isEmpty())
        assertEquals(
            listOf(d(2026, 12, 22), d(2026, 12, 25)),
            Recurrence.calendarOccurrences(listOf(first, friday), d(2026, 12, 21), emptySet(), now).map { it.deadline },
        )
        // « Seulement celle-ci » : le filigrane de la série écarte l'occurrence.
        assertEquals(
            listOf(d(2026, 12, 25)),
            Recurrence.calendarOccurrences(listOf(first, friday), d(2026, 12, 21), emptySet(), now, mapOf(Recurrence.seriesKey(rule, first.title) to "2026-12-22"))
                .map { it.deadline },
        )
    }

    @Test
    fun a_fixed_date_month_moves_back_to_the_previous_workday_and_keeps_its_nominal_key() {
        // Le 1er de chaque mois à date fixe : août 2026 commence un samedi, l'occurrence recule au vendredi 31 juillet,
        // et sa clé reste le 1er août.
        val rule = RepeatRule(RepeatUnit.MONTHS, dayOfMonth = 1, trigger = RepeatTrigger.FIXED_DATE, start = d(2026, 6, 1))
        val june = task(1, rule, d(2026, 6, 1), period = "2026-06-01")
        val july = task(2, rule, d(2026, 7, 1), period = "2026-07-01", seriesId = 1)
        val august = Recurrence.calendarOccurrences(listOf(june, july), d(2026, 8, 3), emptySet(), now).single()
        assertEquals(d(2026, 7, 31), august.deadline)
        assertEquals("2026-08-01", august.recurrencePeriod)
    }

    @Test
    fun the_first_fixed_date_occurrence_is_the_one_whose_period_is_not_over() {
        val monthly = RepeatRule(RepeatUnit.MONTHS, dayOfMonth = 10, trigger = RepeatTrigger.FIXED_DATE)
        // Partie le 10 décembre, enregistrée le 14 : décembre n'est pas fini, la tâche est celle de décembre (déjà en retard).
        assertEquals(d(2026, 12, 10), Recurrence.firstCustomOccurrence(monthly, d(2026, 12, 10), d(2026, 12, 14), emptySet())!!.nominal)
        val daily = RepeatRule(RepeatUnit.DAYS, trigger = RepeatTrigger.FIXED_DATE)
        assertEquals(d(2026, 12, 14), Recurrence.firstCustomOccurrence(daily, d(2026, 12, 10), d(2026, 12, 14), emptySet())!!.nominal)
    }

    /** recurrence R25, R27: a pre-4.8 series and a rule series are computed side by side, by one engine, each on its own dates. */
    @Test
    fun legacy_and_custom_series_are_computed_by_one_engine() {
        val legacy = Task(
            id = 5, title = "Note de frais", recurrence = TaskRecurrence.MONTHLY_ON_DAY, recurrenceDayOfMonth = 23,
            deadline = d(2026, 11, 23), recurrencePeriod = "2026-11", createdAt = now, updatedAt = now,
        )
        val custom = task(1, RepeatRule(RepeatUnit.DAYS, trigger = RepeatTrigger.FIXED_DATE, start = d(2026, 12, 14)), d(2026, 12, 14), period = "2026-12-14")
        val created = Recurrence.calendarOccurrences(listOf(legacy, custom), d(2026, 12, 15), emptySet(), now)
        assertEquals(listOf(d(2026, 12, 23), d(2026, 12, 15)), created.map { it.deadline })
        // L'occurrence de l'ancienne série est écrite comme sa règle, dans la série de son membre, clé = date nominale.
        assertTrue(created.all { it.recurrence == TaskRecurrence.CUSTOM })
        assertEquals(23, Recurrence.monthlyDay(created.first().repeatRule))
        assertEquals(5L, created.first().seriesId)
        assertEquals("2026-12-23", created.first().recurrencePeriod)
    }

    @Test
    fun a_custom_slot_follows_its_rule_and_its_exceptions() {
        val rule = RepeatRule(RepeatUnit.WEEKS, interval = 2, weekdays = setOf(1, 3))
        val tpl = TimeBlock(
            7, "Sport", d(2026, 12, 15).atTime(LocalTime(18, 0)), d(2026, 12, 15).atTime(LocalTime(19, 0)),
            recurrence = BlockRecurrence.CUSTOM, recurrenceRule = rule.encode(), createdAt = now,
        )
        val skip = BlockException(1, 7, d(2026, 12, 17), skipped = true, createdAt = now)
        val days = Recurrence.expandRecurringBlocks(listOf(tpl), d(2026, 12, 14), d(2027, 1, 3), exceptions = listOf(skip)).map { it.start.date }
        assertEquals(listOf(d(2026, 12, 15), d(2026, 12, 29), d(2026, 12, 31)), days)
        assertTrue(Recurrence.occursOn(tpl, d(2026, 12, 29)))
        assertTrue(!Recurrence.occursOn(tpl, d(2026, 12, 22)))
        assertTrue(!Recurrence.occursOn(tpl, d(2026, 12, 8)))
    }

    @Test
    fun team_series_project_the_dates_of_their_custom_rule() {
        // Charge de l'équipe (TeamWork.occurrences) : une série d'équipe personnalisée projette les dates de sa règle.
        val rule = RepeatRule(RepeatUnit.WEEKS, interval = 2, weekdays = setOf(1, 4), start = d(2026, 12, 15))
        val team = task(1, rule, d(2026, 12, 15)).copy(space = com.skohscripts.kairos.core.model.TaskSpace.TEAM, assigneeId = 7)
        val view = com.skohscripts.kairos.core.model.KairosSnapshot(tasks = listOf(team))
        val projected = com.skohscripts.kairos.core.team.TeamWork.occurrences(view, d(2026, 12, 14), d(2027, 1, 15))
        assertEquals(listOf(d(2026, 12, 18), d(2026, 12, 29), d(2027, 1, 1), d(2027, 1, 12), d(2027, 1, 15)), projected.map { it.deadline })
        assertTrue(projected.all { it.id < 0 && it.recurrenceRule == team.recurrenceRule })
    }

    /** recurrence R4: a due date earlier than the rule's start starts the grid there. */
    @Test
    fun a_due_date_before_the_start_starts_the_grid() {
        val rule = RepeatRule(RepeatUnit.DAYS, interval = 3, start = d(2026, 12, 20))
        val done = task(1, rule, d(2026, 12, 14), TaskStatus.DONE)
        assertEquals(d(2026, 12, 17), Recurrence.nextOccurrence(done, d(2026, 12, 14), listOf(done), now)!!.deadline)
    }

    /** recurrence R6, R27: a monthly rule done before its due date comes back the month after, never in the same month. */
    @Test
    fun a_monthly_rule_done_early_comes_back_next_month() {
        val rule = RepeatRule(RepeatUnit.MONTHS, dayOfMonth = 15, moveBack = false)
        val early = task(1, rule, d(2027, 1, 15), TaskStatus.DONE)
        assertEquals(d(2027, 2, 15), Recurrence.nextOccurrence(early, d(2027, 1, 5), listOf(early), now)!!.deadline)
        // Une échéance posée avant le jour de la règle : le mois suivant aussi, comme l'ancienne mensuelle.
        val before = task(1, rule, d(2027, 1, 10), TaskStatus.DONE)
        assertEquals(LegacyRecurrence.nextDeadline(TaskRecurrence.MONTHLY, d(2027, 1, 10), dayOfMonth = 15), Recurrence.nextOccurrence(before, d(2027, 1, 10), listOf(before), now)!!.deadline)
    }

    /** recurrence R8: a member of a later period covers the earlier occurrences of the series. */
    @Test
    fun a_later_occurrence_covers_an_earlier_period() {
        val rule = RepeatRule(RepeatUnit.WEEKS, weekdays = setOf(1, 4), trigger = RepeatTrigger.FIXED_DATE, start = d(2026, 12, 1))
        val tuesday = d(2026, 12, 15)
        val friday = task(1, rule, d(2026, 12, 18), period = "2026-12-18")
        assertTrue(Recurrence.calendarOccurrences(listOf(friday), tuesday, emptySet(), now).isEmpty())
        val older = task(1, rule, d(2026, 12, 11), period = "2026-12-11")
        assertEquals(listOf(tuesday, d(2026, 12, 18)), Recurrence.calendarOccurrences(listOf(older), tuesday, emptySet(), now).map { it.deadline })
    }

    /** recurrence R13: a personal monthly rule on a fixed date has the skipped notice, keyed by its shared series key. */
    @Test
    fun a_custom_monthly_series_has_a_skipped_notice() {
        // Le dernier vendredi du mois, à date fixe ; le mardi 29 septembre 2026, juillet et août n'ont pas d'occurrence.
        val rule = RepeatRule(RepeatUnit.MONTHS, byRank = true, rank = Recurrence.LAST_RANK, rankWeekday = 4, trigger = RepeatTrigger.FIXED_DATE)
        val june = task(1, rule, d(2026, 6, 26), period = "2026-06-26")
        val series = Recurrence.skippedSeries(listOf(june), d(2026, 9, 29), emptyMap()).single()
        assertEquals(listOf(d(2026, 7, 31), d(2026, 8, 28)), series.dates)
        assertEquals(Recurrence.seriesKey(rule, "Arroser"), series.key)
        // Une mensuelle « une fois celle-ci faite » ou une hebdomadaire à date fixe n'en ont pas.
        val afterDone = task(1, rule.copy(trigger = RepeatTrigger.AFTER_DONE), d(2026, 6, 26))
        val weekly = task(1, RepeatRule(RepeatUnit.WEEKS, weekdays = setOf(4), trigger = RepeatTrigger.FIXED_DATE), d(2026, 6, 26), period = "2026-06-26")
        assertTrue(Recurrence.skippedSeries(listOf(afterDone), d(2026, 9, 29), emptyMap()).isEmpty())
        assertTrue(Recurrence.skippedSeries(listOf(weekly), d(2026, 9, 29), emptyMap()).isEmpty())
    }
}
