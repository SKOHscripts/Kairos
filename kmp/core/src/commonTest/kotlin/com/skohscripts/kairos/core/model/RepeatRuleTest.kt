package com.skohscripts.kairos.core.model

import com.skohscripts.kairos.core.engine.Recurrence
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

/** Règle de récurrence personnalisée (docs/spec/recurrence-personnalisee.md, issue #335). */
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

    @Test
    fun legacy_task_rules_keep_their_next_deadline() {
        for (base in starts) {
            assertEquals(Recurrence.nextDeadline(TaskRecurrence.DAILY, base), RepeatRule(RepeatUnit.DAYS).nextAfter(base, base), "daily $base")
            assertEquals(
                Recurrence.nextDeadline(TaskRecurrence.WEEKDAYS, base, holidays = holidays),
                RepeatRule(RepeatUnit.DAYS, workdaysOnly = true).nextAfter(base, base, holidays),
                "weekdays $base",
            )
            val anchor = (base.day * 3) % 7
            assertEquals(
                Recurrence.nextDeadline(TaskRecurrence.WEEKLY, base, anchor),
                RepeatRule(RepeatUnit.WEEKS, weekdays = setOf(anchor)).nextAfter(base, base),
                "weekly $base",
            )
            // Mensuelle terminée à l'heure : l'échéance est le jour ancré (borné) de son mois.
            for (day in listOf(1, 15, 28, 29, 30, 31)) {
                val due = LocalDate(base.year, base.month.ordinal + 1, minOf(day, Recurrence.daysInMonth(base.year, base.month.ordinal + 1)))
                assertEquals(
                    Recurrence.nextDeadline(TaskRecurrence.MONTHLY, due, dayOfMonth = day),
                    RepeatRule(RepeatUnit.MONTHS, dayOfMonth = day, moveBack = false).nextAfter(due, due),
                    "monthly $due ($day)",
                )
            }
        }
    }

    @Test
    fun legacy_day_n_of_the_month_keeps_its_occurrences() {
        for (day in 1..31) {
            val origin = d(2026, 1, minOf(day, 31))
            val rule = RepeatRule(RepeatUnit.MONTHS, dayOfMonth = day, trigger = RepeatTrigger.FIXED_DATE)
            val occurrences = rule.occurrences(origin, origin, holidays).drop(1).take(35).toList()
            for (occ in occurrences) {
                assertEquals(Recurrence.calendarDeadline(day, occ.nominal, holidays), occ.date, "le $day, ${occ.nominal}")
            }
        }
    }

    @Test
    fun legacy_slot_rules_keep_their_occurrences() {
        val origins = generateSequence(d(2026, 1, 1)) { it.plus(DatePeriod(days = 5)) }.takeWhile { it <= d(2027, 12, 31) }.toList()
        for (origin in origins) {
            val legacy = mapOf(
                BlockRecurrence.DAILY to RepeatRule(RepeatUnit.DAYS),
                BlockRecurrence.WEEKDAYS to RepeatRule(RepeatUnit.DAYS, workdaysOnly = true),
                BlockRecurrence.WEEKLY to RepeatRule(RepeatUnit.WEEKS, weekdays = setOf(Workdays.weekday(origin))),
                BlockRecurrence.MONTHLY_DAY to RepeatRule(RepeatUnit.MONTHS, dayOfMonth = origin.day),
                BlockRecurrence.MONTHLY_WEEKDAY to RepeatRule(RepeatUnit.MONTHS, byRank = true, rank = Recurrence.weekdayRank(origin), rankWeekday = Workdays.weekday(origin)),
            )
            val from = origin.plus(DatePeriod(days = -3))
            val to = origin.plus(DatePeriod(days = 400))
            for ((code, rule) in legacy) {
                val tpl = TimeBlock(1, "t", origin.atTime(LocalTime(9, 0)), origin.atTime(LocalTime(10, 0)), recurrence = code, createdAt = Instant.fromEpochSeconds(0))
                val expected = Recurrence.expandRecurringBlocks(listOf(tpl), from, to, holidays).map { it.start.date }
                assertEquals(expected, rule.dates(origin, from, to, holidays), "$code depuis $origin")
            }
        }
    }

    @Test
    fun aRuleThatHasALegacyCodeIsSavedWithIt() {
        // « Rien ne casse » : l'éditeur rend le code d'avant la 4.8 quand la règle en a un, avec son ancre.
        val friday = LocalDate(2026, 12, 4)
        val today = LocalDate(2026, 12, 2)
        for (r in TaskRecurrence.entries.filter { it != TaskRecurrence.NONE && it != TaskRecurrence.CUSTOM }) {
            val day = if (r == TaskRecurrence.MONTHLY_ON_DAY) 23 else null
            val rule = RepeatRule.ofTask(r, day, friday)!!.copy(start = friday)
            assertEquals(r to day, RepeatRule.legacyTask(rule, friday, today), "$r")
        }
        // Sans échéance, hebdomadaire et mensuelle n'ont pas d'ancre : la règle reste personnalisée.
        assertNull(RepeatRule.legacyTask(RepeatRule.ofTask(TaskRecurrence.WEEKLY, null, today)!!, null, today))
        // Un autre jour que celui de l'échéance, un intervalle, une fin : personnalisée.
        assertNull(RepeatRule.legacyTask(RepeatRule.from(RepeatUnit.WEEKS, friday).copy(weekdays = setOf(1)), friday, today))
        assertNull(RepeatRule.legacyTask(RepeatRule.from(RepeatUnit.DAYS, friday).copy(interval = 2), friday, today))
        assertNull(RepeatRule.legacyTask(RepeatRule.from(RepeatUnit.DAYS, friday).copy(count = 3), friday, today))
        for (r in BlockRecurrence.entries.filter { it != BlockRecurrence.NONE && it != BlockRecurrence.CUSTOM }) {
            assertEquals(r, RepeatRule.legacyBlock(RepeatRule.ofBlock(r, friday)!!.copy(trigger = RepeatTrigger.AFTER_DONE), friday), "$r")
        }
        assertNull(RepeatRule.legacyBlock(RepeatRule.from(RepeatUnit.YEARS, friday), friday))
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
