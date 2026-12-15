package com.skohscripts.kairos.core.engine

import com.skohscripts.kairos.core.model.BlockRecurrence
import com.skohscripts.kairos.core.model.TaskRecurrence
import com.skohscripts.kairos.core.model.TimeBlock
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/**
 * Le calcul d'avant la 4.8, gardé tel quel comme oracle des tests (docs/spec/recurrence.md R25, R27) : chaque code d'avant la
 * 4.8 doit donner, par sa règle, les mêmes dates que ce calcul. Jamais appelé par l'application.
 */
object LegacyRecurrence {
    /** Prochaine échéance d'une récurrence « après la fin » (ancien `Recurrence.nextDeadline`, issue #197). */
    fun nextDeadline(
        rule: TaskRecurrence,
        base: LocalDate,
        dayOfWeek: Int? = null,
        holidays: Set<LocalDate> = emptySet(),
        dayOfMonth: Int? = null,
    ): LocalDate = when (rule) {
        TaskRecurrence.DAILY -> base.plus(DatePeriod(days = 1))
        TaskRecurrence.WEEKDAYS -> {
            var step = base.plus(DatePeriod(days = 1))
            while (Workdays.weekday(step) >= 5 || step in holidays) step = step.plus(DatePeriod(days = 1))
            step
        }
        TaskRecurrence.WEEKLY -> {
            val target = dayOfWeek ?: Workdays.weekday(base)
            var delta = (target - Workdays.weekday(base)).mod(7)
            if (delta == 0) delta = 7
            base.plus(DatePeriod(days = delta))
        }
        TaskRecurrence.MONTHLY -> {
            val december = base.month.ordinal == 11
            val year = if (december) base.year + 1 else base.year
            val month = if (december) 1 else base.month.ordinal + 2
            LocalDate(year, month, minOf((dayOfMonth ?: base.day).coerceIn(1, 31), Recurrence.daysInMonth(year, month)))
        }
        else -> throw IllegalArgumentException("Règle de récurrence inconnue : $rule")
    }

    /** Échéance, dans le mois de [today], d'une série « le N du mois » (ancien `Recurrence.calendarDeadline`). */
    fun calendarDeadline(dayOfMonth: Int, today: LocalDate, holidays: Set<LocalDate>): LocalDate {
        val month = today.month.ordinal + 1
        val target = LocalDate(today.year, month, minOf(dayOfMonth, Recurrence.daysInMonth(today.year, month)))
        return Workdays.onOrBeforeBusinessDay(target, holidays)
    }

    /** Le créneau [tpl] (code d'avant la 4.8) a-t-il une occurrence le jour [day] (ancien `Recurrence.occursOn`) ? */
    fun occursOn(tpl: TimeBlock, day: LocalDate, holidays: Set<LocalDate> = emptySet()): Boolean {
        val origin = tpl.start.date
        if (day < origin) return false
        return when (tpl.recurrence) {
            BlockRecurrence.NONE, BlockRecurrence.CUSTOM -> false
            BlockRecurrence.DAILY -> true
            BlockRecurrence.WEEKDAYS -> Workdays.isWorkday(day, holidays)
            BlockRecurrence.WEEKLY -> Workdays.weekday(day) == Workdays.weekday(origin)
            BlockRecurrence.MONTHLY_DAY -> {
                val next = if (day.month.ordinal == 11) LocalDate(day.year + 1, 1, 1) else LocalDate(day.year, day.month.ordinal + 2, 1)
                monthlyDayOccurrence(origin, day, holidays) == day || monthlyDayOccurrence(origin, next, holidays) == day
            }
            BlockRecurrence.MONTHLY_WEEKDAY ->
                Workdays.weekday(day) == Workdays.weekday(origin) && Recurrence.hasRank(day, Recurrence.weekdayRank(origin))
        }
    }

    /** Occurrence « le N du mois » d'un créneau d'origine [origin] dans le mois de [inMonth] (ancien `monthlyDayOccurrence`). */
    fun monthlyDayOccurrence(origin: LocalDate, inMonth: LocalDate, holidays: Set<LocalDate> = emptySet()): LocalDate {
        if (inMonth.year == origin.year && inMonth.month == origin.month) return origin
        val month = inMonth.month.ordinal + 1
        val target = LocalDate(inMonth.year, month, minOf(origin.day, Recurrence.daysInMonth(inMonth.year, month)))
        return Workdays.onOrBeforeBusinessDay(target, holidays)
    }
}
