package com.skohscripts.kairos.core.model

import com.skohscripts.kairos.core.engine.Recurrence
import com.skohscripts.kairos.core.engine.Workdays
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus

/** Unité d'une [RepeatRule]. */
enum class RepeatUnit(val freq: String) {
    DAYS("DAILY"),
    WEEKS("WEEKLY"),
    MONTHS("MONTHLY"),
    YEARS("YEARLY"),
}

/** Quand naît l'occurrence suivante d'une tâche : à la coche de la précédente, ou au calendrier. */
enum class RepeatTrigger(val code: String) {
    AFTER_DONE("DONE"),
    FIXED_DATE("DATE"),
}

/**
 * Une occurrence d'une règle : [nominal] est la date que la règle désigne (le 15, le 3e mardi), [date] celle où elle tombe
 * après le recul au jour ouvré précédent (`moveBack`). [nominal] identifie l'occurrence (clé de période d'une tâche à date fixe).
 */
data class RepeatOccurrence(val nominal: LocalDate, val date: LocalDate)

/**
 * Règle de récurrence personnalisée (docs/spec/recurrence-personnalisee.md, issue #335) : tous les [interval] [unit], avec
 * selon l'unité les jours de la semaine ([weekdays], 0 = lundi), « le N » ([dayOfMonth], borné à la fin du mois, reculé au
 * jour ouvré précédent si [moveBack]) ou « le Ne jour de semaine » ([byRank] : [rank] 1 à 4 ou [Recurrence.LAST_RANK],
 * [rankWeekday]), le mois ([month]) d'une règle annuelle, les jours ouvrés seulement ([workdaysOnly], unité jours), le
 * déclencheur ([trigger], tâches) et une fin ([until] incluse, ou [count] occurrences). [start] est la date de départ d'une
 * tâche (toujours la première occurrence de la grille) ; un créneau part de son origine, passée aux calculs.
 *
 * Pure : les fériés sont un paramètre. Les règles qui ont un code d'avant la 4.8 ne passent jamais par ici (elles gardent leur
 * calcul, `Recurrence`) : seules les règles nouvelles ([TaskRecurrence.CUSTOM], [BlockRecurrence.CUSTOM]) le font.
 */
data class RepeatRule(
    val unit: RepeatUnit,
    val interval: Int = 1,
    val workdaysOnly: Boolean = false,
    val weekdays: Set<Int> = emptySet(),
    val byRank: Boolean = false,
    val dayOfMonth: Int = 1,
    val rank: Int = 1,
    val rankWeekday: Int = 0,
    val month: Int = 1,
    val moveBack: Boolean = true,
    val trigger: RepeatTrigger = RepeatTrigger.AFTER_DONE,
    val start: LocalDate? = null,
    val until: LocalDate? = null,
    val count: Int? = null,
) {
    /** La règle bornée aux valeurs permises (intervalle 1-99, compte 1-999, au moins un jour de semaine pour les semaines). */
    fun normalized(anchor: LocalDate): RepeatRule = copy(
        interval = interval.coerceIn(1, MAX_INTERVAL),
        weekdays = if (unit == RepeatUnit.WEEKS && weekdays.isEmpty()) setOf(Workdays.weekday(anchor)) else weekdays.filter { it in 0..6 }.toSet(),
        dayOfMonth = dayOfMonth.coerceIn(1, 31),
        rank = rank.coerceIn(1, Recurrence.LAST_RANK),
        rankWeekday = rankWeekday.coerceIn(0, 6),
        month = month.coerceIn(1, 12),
        count = count?.coerceIn(1, MAX_COUNT),
        until = if (count != null) null else until,
    )

    /**
     * La règle sans ce qui ne compte pas pour son unité (jours de semaine d'une règle mensuelle, jour du mois d'une règle par
     * rang…) ni sa date de départ : deux règles qui donnent les mêmes dates à partir d'une même origine ont la même forme.
     */
    fun canonical(): RepeatRule {
        val blank = RepeatRule(unit)
        val monthly = unit == RepeatUnit.MONTHS || unit == RepeatUnit.YEARS
        return blank.copy(
            interval = interval,
            workdaysOnly = workdaysOnly && unit == RepeatUnit.DAYS,
            weekdays = if (unit == RepeatUnit.WEEKS) weekdays else emptySet(),
            byRank = byRank && monthly,
            dayOfMonth = if (monthly && !byRank) dayOfMonth else blank.dayOfMonth,
            moveBack = if (monthly && !byRank) moveBack else blank.moveBack,
            rank = if (monthly && byRank) rank else blank.rank,
            rankWeekday = if (monthly && byRank) rankWeekday else blank.rankWeekday,
            month = if (unit == RepeatUnit.YEARS) month else blank.month,
            trigger = trigger,
            until = until,
            count = count,
        )
    }

    /**
     * Les ancres que l'unité n'utilise pas reprises de [anchor] (éditeur : passer de « semaines » à « mois » propose le jour de
     * la date de départ, pas le 1er) ; celles de l'unité sont gardées.
     */
    fun anchoredAt(anchor: LocalDate): RepeatRule {
        val b = from(unit, anchor)
        val monthly = unit == RepeatUnit.MONTHS || unit == RepeatUnit.YEARS
        return copy(
            weekdays = if (unit == RepeatUnit.WEEKS && weekdays.isNotEmpty()) weekdays else b.weekdays,
            dayOfMonth = if (monthly && !byRank) dayOfMonth else b.dayOfMonth,
            rank = if (monthly && byRank) rank else b.rank,
            rankWeekday = if (monthly && byRank) rankWeekday else b.rankWeekday,
            month = if (unit == RepeatUnit.YEARS) month else b.month,
        )
    }

    /** Les occurrences à partir de [from] (incluse, sur la date d'occurrence), en partant de [origin] ; finies par [until] / [count]. */
    fun occurrences(origin: LocalDate, from: LocalDate, holidays: Set<LocalDate> = emptySet()): Sequence<RepeatOccurrence> {
        val all = when (unit) {
            RepeatUnit.DAYS -> days(origin, from, holidays)
            RepeatUnit.WEEKS -> weeks(origin, from)
            RepeatUnit.MONTHS, RepeatUnit.YEARS -> monthly(origin, from, holidays)
        }
        val limited = count?.let { indexedLimit(origin, holidays, it) }
        return all.filter { it.nominal >= origin }
            .takeWhile { until == null || it.nominal <= until }
            .let { seq -> if (limited == null) seq else seq.takeWhile { it.nominal <= limited } }
            .filter { it.date >= from }
            .take(MAX_OCCURRENCES)
    }

    /** Les dates d'occurrence dans `[from, to]`. */
    fun dates(origin: LocalDate, from: LocalDate, to: LocalDate, holidays: Set<LocalDate> = emptySet()): List<LocalDate> =
        occurrences(origin, from.plus(DatePeriod(days = -MOVE_BACK_MARGIN)), holidays)
            .takeWhile { it.date <= to.plus(DatePeriod(days = MOVE_BACK_MARGIN)) }
            .map { it.date }
            .filter { it in from..to }
            .toList()

    /** La première date d'occurrence strictement après [base] (déclencheur « une fois celle-ci faite ») ; `null` si la série est finie. */
    fun nextAfter(origin: LocalDate, base: LocalDate, holidays: Set<LocalDate> = emptySet()): LocalDate? =
        occurrences(origin, base.plus(DatePeriod(days = 1)), holidays).firstOrNull()?.date

    /**
     * Début de la période d'une occurrence (déclencheur « à date fixe ») : le jour même (jours), le lundi de sa semaine
     * (semaines), le 1er de son mois (mois et ans).
     */
    fun periodStart(nominal: LocalDate): LocalDate = when (unit) {
        RepeatUnit.DAYS -> nominal
        RepeatUnit.WEEKS -> nominal.plus(DatePeriod(days = -Workdays.weekday(nominal)))
        RepeatUnit.MONTHS, RepeatUnit.YEARS -> LocalDate(nominal.year, nominal.month.ordinal + 1, 1)
    }

    /** Fin (exclue) de la période de [nominal]. */
    fun periodEnd(nominal: LocalDate): LocalDate = when (unit) {
        RepeatUnit.DAYS -> nominal.plus(DatePeriod(days = 1))
        RepeatUnit.WEEKS -> periodStart(nominal).plus(DatePeriod(days = 7))
        RepeatUnit.MONTHS, RepeatUnit.YEARS -> periodStart(nominal).plus(DatePeriod(months = 1))
    }

    /** Le texte stocké : `rrule:` puis les parties, dans un ordre fixe (docs/spec/recurrence-personnalisee.md § Codage). */
    fun encode(): String = buildList {
        add("FREQ=${unit.freq}")
        if (interval != 1) add("INTERVAL=$interval")
        when (unit) {
            RepeatUnit.DAYS -> Unit
            RepeatUnit.WEEKS -> add("BYDAY=" + weekdays.sorted().joinToString(",") { DAY_CODES[it] })
            RepeatUnit.MONTHS, RepeatUnit.YEARS -> {
                if (byRank) add("BYDAY=${if (rank == Recurrence.LAST_RANK) -1 else rank}${DAY_CODES[rankWeekday]}") else add("BYMONTHDAY=$dayOfMonth")
                if (unit == RepeatUnit.YEARS) add("BYMONTH=$month")
            }
        }
        count?.let { add("COUNT=$it") }
        until?.let { add("UNTIL=${compact(it)}") }
        start?.let { add("X-KAIROS-FROM=${compact(it)}") }
        add("X-KAIROS-TRIGGER=${trigger.code}")
        when {
            unit == RepeatUnit.DAYS && workdaysOnly -> add("X-KAIROS-WORKDAYS=ONLY")
            (unit == RepeatUnit.MONTHS || unit == RepeatUnit.YEARS) && !byRank && moveBack -> add("X-KAIROS-WORKDAYS=BACK")
        }
    }.joinToString(";", prefix = PREFIX)

    private fun days(origin: LocalDate, from: LocalDate, holidays: Set<LocalDate>): Sequence<RepeatOccurrence> = if (!workdaysOnly) {
        val skip = maxOf(0, origin.daysUntil(from)) / interval
        generateSequence(skip.toLong()) { it + 1 }.map { k -> origin.plus(DatePeriod(days = (k * interval).toInt())) }.map { RepeatOccurrence(it, it) }
    } else {
        // Tous les N jours ouvrés : la grille part du premier jour ouvré à partir de l'origine (les fériés ne comptent pas).
        var day = origin
        while (!Workdays.isWorkday(day, holidays)) day = day.plus(DatePeriod(days = 1))
        generateSequence(day) { Workdays.addBusinessDays(it, interval, holidays) }.map { RepeatOccurrence(it, it) }
    }

    private fun weeks(origin: LocalDate, from: LocalDate): Sequence<RepeatOccurrence> {
        val monday = origin.plus(DatePeriod(days = -Workdays.weekday(origin)))
        val firstWeek = (maxOf(0, monday.daysUntil(from)) / 7 / interval) * interval
        // Jamais de semaine vide (la séquence ne finirait pas) : à défaut, le jour de l'origine.
        val days = weekdays.filter { it in 0..6 }.sorted().ifEmpty { listOf(Workdays.weekday(origin)) }
        return generateSequence(firstWeek.toLong()) { it + interval }.flatMap { w ->
            days.asSequence().map { d -> monday.plus(DatePeriod(days = (w * 7 + d).toInt())) }
        }.map { RepeatOccurrence(it, it) }
    }

    private fun monthly(origin: LocalDate, from: LocalDate, holidays: Set<LocalDate>): Sequence<RepeatOccurrence> {
        val step = if (unit == RepeatUnit.YEARS) 12 * interval else interval
        // Premier mois de la grille : celui de l'origine (ans : le mois de la règle dans l'année de l'origine).
        val firstMonth = if (unit == RepeatUnit.YEARS) LocalDate(origin.year, month, 1) else LocalDate(origin.year, origin.month.ordinal + 1, 1)
        val fromMonth = LocalDate(from.year, from.month.ordinal + 1, 1).plus(DatePeriod(months = -1))
        val elapsed = monthsBetween(firstMonth, fromMonth)
        val skip = if (elapsed > 0) (elapsed / step) * step else 0
        return generateSequence(skip.toLong()) { it + step }.map { k ->
            val first = firstMonth.plus(DatePeriod(months = k.toInt()))
            val y = first.year
            val m = first.month.ordinal + 1
            if (byRank) {
                val d = nthWeekday(y, m, rankWeekday, rank)
                RepeatOccurrence(d, d)
            } else {
                val nominal = LocalDate(y, m, minOf(dayOfMonth, Recurrence.daysInMonth(y, m)))
                // La période de l'origine garde l'origine, même un week-end : la règle est posée là où l'utilisateur l'a mise.
                val date = if (moveBack && nominal != origin) Workdays.onOrBeforeBusinessDay(nominal, holidays) else nominal
                RepeatOccurrence(nominal, date)
            }
        }
    }

    /** La dernière date nominale de la série quand elle compte [count] occurrences depuis [origin]. */
    private fun indexedLimit(origin: LocalDate, holidays: Set<LocalDate>, count: Int): LocalDate? =
        copy(count = null, until = null).let { open ->
            when (unit) {
                RepeatUnit.DAYS -> open.days(origin, origin, holidays)
                RepeatUnit.WEEKS -> open.weeks(origin, origin)
                else -> open.monthly(origin, origin, holidays)
            }.filter { it.nominal >= origin }.take(count).lastOrNull()?.nominal
        }

    companion object {
        const val PREFIX = "rrule:"
        const val MAX_INTERVAL = 99
        const val MAX_COUNT = 999
        const val MAX_OCCURRENCES = 5000

        /** Marge du recul au jour ouvré (au plus quelques jours, fériés compris) dans [dates]. */
        private const val MOVE_BACK_MARGIN = 14

        val DAY_CODES = listOf("MO", "TU", "WE", "TH", "FR", "SA", "SU")

        /** Le texte d'une valeur stockée s'il est une règle lisible, vide sinon : `Task.recurrenceRule`, `TimeBlock.recurrenceRule`. */
        fun textOf(code: String): String = if (code.startsWith(PREFIX) && decode(code) != null) code else ""

        /**
         * Lit un texte `rrule:` ; `null` s'il est illisible ou d'une autre forme (une règle illisible se lit « aucune »,
         * comme un code inconnu, docs/spec/recurrence-personnalisee.md § Codage).
         */
        fun decode(code: String): RepeatRule? {
            if (!code.startsWith(PREFIX)) return null
            val parts = code.removePrefix(PREFIX).split(';').mapNotNull { p ->
                val i = p.indexOf('=')
                if (i <= 0) null else p.substring(0, i).uppercase() to p.substring(i + 1)
            }.toMap()
            val unit = RepeatUnit.entries.firstOrNull { it.freq == parts["FREQ"] } ?: return null
            val interval = parts["INTERVAL"]?.toIntOrNull() ?: 1
            if (interval !in 1..MAX_INTERVAL) return null
            var rule = RepeatRule(unit = unit, interval = interval)
            when (unit) {
                RepeatUnit.DAYS -> rule = rule.copy(workdaysOnly = parts["X-KAIROS-WORKDAYS"] == "ONLY")
                RepeatUnit.WEEKS -> {
                    val days = parts["BYDAY"]?.split(',')?.map { DAY_CODES.indexOf(it.trim().uppercase()) } ?: return null
                    if (days.isEmpty() || days.any { it < 0 }) return null
                    rule = rule.copy(weekdays = days.toSet())
                }
                RepeatUnit.MONTHS, RepeatUnit.YEARS -> {
                    val byDay = parts["BYDAY"]
                    rule = if (byDay != null) {
                        val m = Regex("^(-1|[1-4])([A-Z]{2})$").matchEntire(byDay.trim().uppercase()) ?: return null
                        val day = DAY_CODES.indexOf(m.groupValues[2]).takeIf { it >= 0 } ?: return null
                        val n = m.groupValues[1].toInt()
                        rule.copy(byRank = true, rank = if (n == -1) Recurrence.LAST_RANK else n, rankWeekday = day)
                    } else {
                        val n = parts["BYMONTHDAY"]?.toIntOrNull()?.takeIf { it in 1..31 } ?: return null
                        rule.copy(dayOfMonth = n, moveBack = parts["X-KAIROS-WORKDAYS"] == "BACK")
                    }
                    if (unit == RepeatUnit.YEARS) rule = rule.copy(month = parts["BYMONTH"]?.toIntOrNull()?.takeIf { it in 1..12 } ?: return null)
                }
            }
            val trigger = RepeatTrigger.entries.firstOrNull { it.code == parts["X-KAIROS-TRIGGER"] } ?: RepeatTrigger.AFTER_DONE
            val count = parts["COUNT"]?.let { it.toIntOrNull()?.takeIf { c -> c in 1..MAX_COUNT } ?: return null }
            val until = parts["UNTIL"]?.let { parseCompact(it) ?: return null }
            val start = parts["X-KAIROS-FROM"]?.let { parseCompact(it) ?: return null }
            return rule.copy(trigger = trigger, count = count, until = if (count != null) null else until, start = start)
        }

        /**
         * Une règle « vierge » partie de [anchor] : ses ancres (jour du mois, rang, jour de semaine, mois) sont ceux de la date.
         */
        fun from(unit: RepeatUnit, anchor: LocalDate, trigger: RepeatTrigger = RepeatTrigger.AFTER_DONE): RepeatRule = RepeatRule(
            unit = unit,
            weekdays = setOf(Workdays.weekday(anchor)),
            dayOfMonth = anchor.day,
            rank = Recurrence.weekdayRank(anchor),
            rankWeekday = Workdays.weekday(anchor),
            month = anchor.month.ordinal + 1,
            trigger = trigger,
        )

        /**
         * La règle personnalisée qui donne les mêmes dates qu'une règle de tâche à code, partie de [start] (l'éditeur s'ouvre
         * sur la règle actuelle) ; `null` pour « aucune » et pour une règle déjà personnalisée.
         */
        fun ofTask(recurrence: TaskRecurrence, dayOfMonth: Int?, start: LocalDate): RepeatRule? = when (recurrence) {
            TaskRecurrence.NONE, TaskRecurrence.CUSTOM -> null
            TaskRecurrence.DAILY -> from(RepeatUnit.DAYS, start)
            TaskRecurrence.WEEKDAYS -> from(RepeatUnit.DAYS, start).copy(workdaysOnly = true)
            TaskRecurrence.WEEKLY -> from(RepeatUnit.WEEKS, start)
            TaskRecurrence.MONTHLY -> from(RepeatUnit.MONTHS, start).copy(dayOfMonth = dayOfMonth ?: start.day, moveBack = false)
            TaskRecurrence.MONTHLY_ON_DAY -> from(RepeatUnit.MONTHS, start, RepeatTrigger.FIXED_DATE).copy(dayOfMonth = dayOfMonth ?: start.day)
        }

        /** Comme [ofTask], pour un créneau parti de [origin] (toujours à date fixe). */
        fun ofBlock(recurrence: BlockRecurrence, origin: LocalDate): RepeatRule? = when (recurrence) {
            BlockRecurrence.NONE, BlockRecurrence.CUSTOM -> null
            BlockRecurrence.DAILY -> from(RepeatUnit.DAYS, origin, RepeatTrigger.FIXED_DATE)
            BlockRecurrence.WEEKDAYS -> from(RepeatUnit.DAYS, origin, RepeatTrigger.FIXED_DATE).copy(workdaysOnly = true)
            BlockRecurrence.WEEKLY -> from(RepeatUnit.WEEKS, origin, RepeatTrigger.FIXED_DATE)
            BlockRecurrence.MONTHLY_DAY -> from(RepeatUnit.MONTHS, origin, RepeatTrigger.FIXED_DATE)
            BlockRecurrence.MONTHLY_WEEKDAY -> from(RepeatUnit.MONTHS, origin, RepeatTrigger.FIXED_DATE).copy(byRank = true)
        }

        /**
         * La règle de tâche à code qui donne exactement les dates de [rule] (« Rien ne casse » : une règle qui a un code d'avant la
         * 4.8 s'enregistre avec ce code) et son jour du mois ; `null` si aucune. [deadline] est l'échéance de la tâche, ancre des
         * règles hebdomadaire et mensuelle : sans elle, seules les autres sont reconnues.
         */
        fun legacyTask(rule: RepeatRule, deadline: LocalDate?, today: LocalDate): Pair<TaskRecurrence, Int?>? {
            val target = rule.canonical()
            val start = deadline ?: today
            return TaskRecurrence.entries.asSequence()
                .filter { it != TaskRecurrence.NONE && it != TaskRecurrence.CUSTOM }
                .filter { deadline != null || (it != TaskRecurrence.WEEKLY && it != TaskRecurrence.MONTHLY) }
                .map { r -> r to (if (r == TaskRecurrence.MONTHLY_ON_DAY) rule.dayOfMonth else null) }
                .firstOrNull { (r, day) -> ofTask(r, day, start)?.canonical() == target }
        }

        /** La règle de créneau à code qui donne exactement les dates de [rule] parti de [origin] ; `null` si aucune. */
        fun legacyBlock(rule: RepeatRule, origin: LocalDate): BlockRecurrence? {
            val target = rule.copy(trigger = RepeatTrigger.FIXED_DATE).canonical()
            return BlockRecurrence.entries.firstOrNull { ofBlock(it, origin)?.canonical() == target }
        }

        /** Le [rank]-ième [weekday] (0 = lundi) du mois ; [Recurrence.LAST_RANK] : le dernier. */
        fun nthWeekday(year: Int, month: Int, weekday: Int, rank: Int): LocalDate {
            val first = LocalDate(year, month, 1)
            val firstMatch = first.plus(DatePeriod(days = (weekday - Workdays.weekday(first)).mod(7)))
            if (rank != Recurrence.LAST_RANK) return firstMatch.plus(DatePeriod(days = 7 * (rank - 1)))
            var last = firstMatch
            while (true) {
                val next = last.plus(DatePeriod(days = 7))
                if (next.month != first.month) return last
                last = next
            }
        }

        private fun monthsBetween(a: LocalDate, b: LocalDate): Int = (b.year - a.year) * 12 + (b.month.ordinal - a.month.ordinal)

        private fun compact(d: LocalDate): String =
            "${d.year.toString().padStart(4, '0')}${(d.month.ordinal + 1).toString().padStart(2, '0')}${d.day.toString().padStart(2, '0')}"

        private fun parseCompact(s: String): LocalDate? {
            val digits = s.take(8)
            if (digits.length != 8 || !digits.all(Char::isDigit)) return null
            return runCatching { LocalDate(digits.take(4).toInt(), digits.substring(4, 6).toInt(), digits.substring(6, 8).toInt()) }.getOrNull()
        }
    }
}
