package com.skohscripts.kairos.core.model

import com.skohscripts.kairos.core.engine.LegacyRecurrence
import com.skohscripts.kairos.core.engine.Recurrence
import com.skohscripts.kairos.core.engine.RecurrenceMigration
import com.skohscripts.kairos.core.engine.Workdays
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

/** Règle de récurrence personnalisée (docs/spec/recurrence.md, issues #335 et #337). */
class RepeatRuleTest {
    private fun d(y: Int, m: Int, day: Int) = LocalDate(y, m, day)
    private val holidays = setOf(d(2026, 5, 1), d(2026, 5, 8), d(2026, 5, 14), d(2026, 5, 25), d(2026, 7, 14), d(2026, 8, 15),
        d(2026, 11, 1), d(2026, 11, 11), d(2026, 12, 25), d(2027, 1, 1), d(2027, 4, 5), d(2027, 5, 1), d(2027, 5, 8))

    // --- Codage ---------------------------------------------------------------------------------------------------------------

    @Test
    fun every_rule_round_trips_through_its_text() {
        val rules = listOf(
            RepeatRule(RepeatUnit.DAYS, interval = 3, start = d(2026, 12, 14)),
            RepeatRule(RepeatUnit.DAYS, interval = 2, workdaysOnly = true, trigger = RepeatTrigger.FIXED_DATE, start = d(2026, 12, 14)),
            RepeatRule(RepeatUnit.WEEKS, interval = 2, weekdays = setOf(1, 4), until = d(2027, 6, 30), start = d(2026, 12, 15)),
            RepeatRule(RepeatUnit.MONTHS, dayOfMonth = 31, moveBack = false, count = 12, start = d(2027, 1, 31)),
            RepeatRule(RepeatUnit.MONTHS, byRank = true, rank = Recurrence.LAST_RANK, rankWeekday = 4, trigger = RepeatTrigger.FIXED_DATE),
            RepeatRule(RepeatUnit.YEARS, dayOfMonth = 29, month = 2, start = d(2028, 2, 29)),
            RepeatRule(RepeatUnit.YEARS, byRank = true, rank = 2, rankWeekday = 6, month = 5),
        )
        for (rule in rules) assertEquals(rule, RepeatRule.decode(rule.encode()), rule.encode())
    }

    @Test
    fun the_text_follows_the_rrule_syntax_with_kairos_parts() {
        assertEquals(
            "rrule:FREQ=WEEKLY;INTERVAL=2;BYDAY=TU,FR;UNTIL=20270630;X-KAIROS-FROM=20261215;X-KAIROS-TRIGGER=DONE",
            RepeatRule(RepeatUnit.WEEKS, interval = 2, weekdays = setOf(4, 1), until = d(2027, 6, 30), start = d(2026, 12, 15)).encode(),
        )
        assertEquals(
            "rrule:FREQ=MONTHLY;BYDAY=-1FR;X-KAIROS-TRIGGER=DATE",
            RepeatRule(RepeatUnit.MONTHS, byRank = true, rank = Recurrence.LAST_RANK, rankWeekday = 4, trigger = RepeatTrigger.FIXED_DATE).encode(),
        )
    }

    @Test
    fun an_unreadable_text_reads_as_no_rule_and_legacy_codes_do_not_change() {
        for (bad in listOf("rrule:", "rrule:FREQ=HOURLY", "rrule:FREQ=WEEKLY", "rrule:FREQ=WEEKLY;BYDAY=XX", "rrule:FREQ=DAILY;INTERVAL=0",
            "rrule:FREQ=MONTHLY;BYMONTHDAY=32", "rrule:FREQ=DAILY;COUNT=1000", "rrule:FREQ=DAILY;UNTIL=2026")) {
            assertNull(RepeatRule.decode(bad), bad)
            assertEquals(TaskRecurrence.NONE, TaskRecurrence.fromCode(bad), bad)
            assertEquals(BlockRecurrence.NONE, BlockRecurrence.fromCode(bad), bad)
        }
        for (r in TaskRecurrence.entries.filter { it != TaskRecurrence.CUSTOM }) assertEquals(r, TaskRecurrence.fromCode(r.code))
        for (r in BlockRecurrence.entries.filter { it != BlockRecurrence.CUSTOM }) assertEquals(r, BlockRecurrence.fromCode(r.code))
        val text = RepeatRule(RepeatUnit.DAYS, interval = 3).encode()
        assertEquals(TaskRecurrence.CUSTOM, TaskRecurrence.fromCode(text))
        val task = Task(id = 1, title = "t", createdAt = Instant.fromEpochSeconds(0), updatedAt = Instant.fromEpochSeconds(0)).withRecurrenceCode(text)
        assertEquals(text, task.recurrenceCode)
        assertEquals(TaskRecurrence.WEEKLY.code, task.withRecurrenceCode("weekly").recurrenceCode)
        assertEquals("", task.withRecurrenceCode("weekly").recurrenceRule)
    }

    // --- Cas de la spec ------------------------------------------------------------------------------------------------------

    @Test
    fun every_two_weeks_on_tuesday_and_friday() {
        val rule = RepeatRule(RepeatUnit.WEEKS, interval = 2, weekdays = setOf(1, 4))
        assertEquals(
            listOf(d(2026, 12, 15), d(2026, 12, 18), d(2026, 12, 29), d(2027, 1, 1), d(2027, 1, 12), d(2027, 1, 15)),
            rule.dates(d(2026, 12, 15), d(2026, 12, 1), d(2027, 1, 17)),
        )
        // Partie un mercredi : le mardi de la première semaine est avant le départ, le vendredi en est.
        assertEquals(listOf(d(2026, 12, 18), d(2026, 12, 29)), rule.dates(d(2026, 12, 16), d(2026, 12, 1), d(2026, 12, 31)))
    }

    @Test
    fun every_three_days_and_every_two_workdays() {
        assertEquals(listOf(d(2026, 12, 14), d(2026, 12, 17), d(2026, 12, 20)), RepeatRule(RepeatUnit.DAYS, interval = 3).dates(d(2026, 12, 14), d(2026, 12, 14), d(2026, 12, 22)))
        // Tous les 2 jours ouvrés : vendredi → mardi ; le jeudi 14 mai 2026 (Ascension) ne compte pas.
        val rule = RepeatRule(RepeatUnit.DAYS, interval = 2, workdaysOnly = true)
        assertEquals(listOf(d(2026, 12, 11), d(2026, 12, 15), d(2026, 12, 17)), rule.dates(d(2026, 12, 11), d(2026, 12, 11), d(2026, 12, 17), holidays))
        assertEquals(listOf(d(2026, 5, 12), d(2026, 5, 15), d(2026, 5, 19)), rule.dates(d(2026, 5, 12), d(2026, 5, 12), d(2026, 5, 19), holidays))
    }

    @Test
    fun the_last_friday_and_the_31st_of_each_month() {
        val lastFriday = RepeatRule(RepeatUnit.MONTHS, byRank = true, rank = Recurrence.LAST_RANK, rankWeekday = 4)
        assertEquals(listOf(d(2026, 12, 25), d(2027, 1, 29), d(2027, 2, 26), d(2027, 3, 26)), lastFriday.dates(d(2026, 12, 1), d(2026, 12, 1), d(2027, 3, 31)))
        val the31st = RepeatRule(RepeatUnit.MONTHS, dayOfMonth = 31, moveBack = false)
        assertEquals(
            listOf(d(2027, 1, 31), d(2027, 2, 28), d(2027, 3, 31), d(2027, 4, 30), d(2028, 2, 29)),
            the31st.dates(d(2027, 1, 31), d(2027, 1, 1), d(2027, 4, 30)) + the31st.dates(d(2027, 1, 31), d(2028, 2, 1), d(2028, 2, 29)),
        )
        // Recul au jour ouvré : le 31 janvier 2027 est un dimanche, mais c'est le départ (la période du départ le garde) ;
        // le 31 octobre 2027, un dimanche, recule au vendredi 29.
        val back = RepeatRule(RepeatUnit.MONTHS, dayOfMonth = 31)
        assertEquals(listOf(d(2027, 1, 31), d(2027, 2, 26)), back.dates(d(2027, 1, 31), d(2027, 1, 1), d(2027, 2, 28)))
        assertEquals(listOf(d(2027, 10, 29)), back.dates(d(2027, 1, 31), d(2027, 10, 1), d(2027, 10, 31)))
    }

    @Test
    fun yearly_rules_keep_february_29_and_the_nth_weekday() {
        val leap = RepeatRule(RepeatUnit.YEARS, dayOfMonth = 29, month = 2, moveBack = false)
        assertEquals(listOf(d(2028, 2, 29), d(2029, 2, 28), d(2030, 2, 28), d(2031, 2, 28), d(2032, 2, 29)), leap.dates(d(2028, 2, 29), d(2028, 1, 1), d(2032, 12, 31)))
        val mothers = RepeatRule(RepeatUnit.YEARS, byRank = true, rank = 2, rankWeekday = 6, month = 5)
        assertEquals(listOf(d(2027, 5, 9), d(2028, 5, 14)), mothers.dates(d(2026, 12, 14), d(2026, 12, 14), d(2028, 12, 31)))
        // Tous les 2 ans : la grille part de l'année du départ.
        assertEquals(listOf(d(2027, 3, 14), d(2029, 3, 14)), RepeatRule(RepeatUnit.YEARS, interval = 2, dayOfMonth = 14, month = 3, moveBack = false)
            .dates(d(2027, 3, 14), d(2027, 1, 1), d(2030, 12, 31)))
    }

    @Test
    fun a_series_ends_on_a_date_or_after_n_occurrences() {
        val daily = RepeatRule(RepeatUnit.DAYS)
        assertEquals(listOf(d(2026, 12, 14), d(2026, 12, 15), d(2026, 12, 16)), daily.copy(until = d(2026, 12, 16)).dates(d(2026, 12, 14), d(2026, 12, 1), d(2026, 12, 31)))
        assertEquals(listOf(d(2026, 12, 14), d(2026, 12, 15)), daily.copy(count = 2).dates(d(2026, 12, 14), d(2026, 12, 1), d(2026, 12, 31)))
        // Le compte part du départ, même quand la plage commence plus tard.
        assertEquals(listOf(d(2026, 12, 16)), daily.copy(count = 3).dates(d(2026, 12, 14), d(2026, 12, 16), d(2026, 12, 31)))
        assertNull(daily.copy(count = 3).nextAfter(d(2026, 12, 14), d(2026, 12, 16)))
        assertNull(daily.copy(until = d(2026, 12, 16)).nextAfter(d(2026, 12, 14), d(2026, 12, 16)))
    }

    @Test
    fun periods_start_on_the_day_the_monday_or_the_first_of_the_month() {
        val day = d(2026, 12, 17)
        assertEquals(day, RepeatRule(RepeatUnit.DAYS).periodStart(day))
        assertEquals(d(2026, 12, 14), RepeatRule(RepeatUnit.WEEKS).periodStart(day))
        assertEquals(d(2026, 12, 21), RepeatRule(RepeatUnit.WEEKS).periodEnd(day))
        assertEquals(d(2026, 12, 1), RepeatRule(RepeatUnit.MONTHS).periodStart(day))
        assertEquals(d(2026, 12, 1), RepeatRule(RepeatUnit.YEARS).periodStart(day))
        assertEquals(d(2027, 1, 1), RepeatRule(RepeatUnit.YEARS).periodEnd(day))
    }

    // --- Rien ne casse : chaque règle d'aujourd'hui, écrite comme règle unique, donne les mêmes dates --------------------------

    private val starts: List<LocalDate> = generateSequence(d(2026, 1, 1)) { it.plus(DatePeriod(days = 1)) }.takeWhile { it <= d(2028, 12, 31) }.toList()

    /** Une tâche au code d'avant la 4.8, échéance [due], réécrite par la migration (R26) : sa règle. */
    private fun ruleOf(code: TaskRecurrence, due: LocalDate, dayOfWeek: Int? = null, dayOfMonth: Int? = null): RepeatRule {
        val task = Task(0, "t", deadline = due, recurrence = code, recurrenceDayOfWeek = dayOfWeek, recurrenceDayOfMonth = dayOfMonth,
            createdAt = Instant.fromEpochSeconds(0), updatedAt = Instant.fromEpochSeconds(0))
        return RecurrenceMigration.taskRule(task, due)!!
    }

    /** recurrence R25, R27: each pre-4.8 after-done code gives, as its rule, the next due date of the pre-4.8 calculation. */
    @Test
    fun legacy_task_rules_keep_their_next_deadline() {
        for (base in starts) {
            assertEquals(LegacyRecurrence.nextDeadline(TaskRecurrence.DAILY, base), ruleOf(TaskRecurrence.DAILY, base).nextAfter(base, base), "daily $base")
            assertEquals(
                LegacyRecurrence.nextDeadline(TaskRecurrence.WEEKDAYS, base, holidays = holidays),
                ruleOf(TaskRecurrence.WEEKDAYS, base).nextAfter(base, base, holidays),
                "weekdays $base",
            )
            val anchor = (base.day * 3) % 7
            assertEquals(
                LegacyRecurrence.nextDeadline(TaskRecurrence.WEEKLY, base, anchor),
                ruleOf(TaskRecurrence.WEEKLY, base, dayOfWeek = anchor).nextAfter(base, base),
                "weekly $base",
            )
            assertEquals(LegacyRecurrence.nextDeadline(TaskRecurrence.WEEKLY, base), ruleOf(TaskRecurrence.WEEKLY, base).nextAfter(base, base))
            // Mensuelle terminée le jour de son échéance, ou avant dans son mois : le jour ancré (borné) du mois suivant.
            for (day in listOf(1, 15, 28, 29, 30, 31)) {
                val due = LocalDate(base.year, base.month.ordinal + 1, minOf(day, Recurrence.daysInMonth(base.year, base.month.ordinal + 1)))
                assertEquals(
                    LegacyRecurrence.nextDeadline(TaskRecurrence.MONTHLY, due, dayOfMonth = day),
                    ruleOf(TaskRecurrence.MONTHLY, due, dayOfMonth = day).nextAfter(due, due),
                    "monthly $due ($day)",
                )
            }
        }
    }

    /** recurrence R25, R27: a pre-4.8 "day N of the month" series falls, as its rule, on the dates of the pre-4.8 calculation. */
    @Test
    fun legacy_day_n_of_the_month_keeps_its_occurrences() {
        for (day in 1..31) {
            val origin = d(2026, 1, 1)
            val rule = ruleOf(TaskRecurrence.MONTHLY_ON_DAY, origin, dayOfMonth = day)
            // Sans date de début, comme une série migrée : grille du 3 janvier 2000 (aucune exception d’origine).
            val occurrences = rule.occurrences(d(2000, 1, 3), origin, holidays).take(36).toList()
            assertEquals(36, occurrences.size)
            for (occ in occurrences) {
                assertEquals(LegacyRecurrence.calendarDeadline(day, occ.nominal, holidays), occ.date, "le $day, ${occ.nominal}")
            }
        }
    }

    /** recurrence R25, R27: each pre-4.8 slot code, rewritten as its rule, has the occurrences of the pre-4.8 calculation. */
    @Test
    fun legacy_slot_rules_keep_their_occurrences() {
        val origins = generateSequence(d(2026, 1, 1)) { it.plus(DatePeriod(days = 5)) }.takeWhile { it <= d(2027, 12, 31) }.toList()
        for (origin in origins) {
            val from = origin.plus(DatePeriod(days = -3))
            val to = origin.plus(DatePeriod(days = 400))
            val days = generateSequence(from) { it.plus(DatePeriod(days = 1)) }.takeWhile { it <= to }.toList()
            for (code in BlockRecurrence.entries.filter { it != BlockRecurrence.NONE && it != BlockRecurrence.CUSTOM }) {
                val tpl = TimeBlock(1, "t", origin.atTime(LocalTime(9, 0)), origin.atTime(LocalTime(10, 0)), recurrence = code, createdAt = Instant.fromEpochSeconds(0))
                val expected = days.filter { LegacyRecurrence.occursOn(tpl, it, holidays) }
                val migrated = RecurrenceMigration.migrateBlock(tpl)
                assertEquals(expected, Recurrence.expandRecurringBlocks(listOf(migrated), from, to, holidays).map { it.start.date }, "$code depuis $origin")
                assertEquals(expected, Recurrence.expandRecurringBlocks(listOf(tpl), from, to, holidays).map { it.start.date }, "$code lu tel quel")
            }
        }
    }

    @Test
    fun switchingUnitsTakesTheAnchorsOfTheStartDate() {
        val start = LocalDate(2026, 12, 15) // 3e mardi
        val weekly = RepeatRule(RepeatUnit.DAYS, interval = 3).copy(unit = RepeatUnit.WEEKS).anchoredAt(start)
        assertEquals(setOf(1), weekly.weekdays)
        val monthly = weekly.copy(unit = RepeatUnit.MONTHS).anchoredAt(start)
        assertEquals(Triple(15, 3, 1), Triple(monthly.dayOfMonth, monthly.rank, monthly.rankWeekday))
        // Les ancres de l'unité restent : « le 31 » ne redevient pas « le 15 ».
        assertEquals(31, RepeatRule(RepeatUnit.MONTHS, dayOfMonth = 31).anchoredAt(start).dayOfMonth)
        assertEquals(12, monthly.copy(unit = RepeatUnit.YEARS).anchoredAt(start).month)
    }
}
