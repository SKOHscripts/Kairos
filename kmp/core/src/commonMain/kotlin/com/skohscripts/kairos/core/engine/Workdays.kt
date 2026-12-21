package com.skohscripts.kairos.core.engine

import com.skohscripts.kairos.core.model.BlockSource
import com.skohscripts.kairos.core.model.KairosSnapshot
import com.skohscripts.wip.holidays.Workdays as Shared
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/**
 * Jours ouvrés et jours fériés (docs/spec/jours-feries.md). L'arithmétique et les fériés des pays sont ceux du module
 * partagé de la suite [wip] (`com.skohscripts.wip.holidays`, sous-module `wip`) : chaque fonction lui délègue, et seules
 * les deux qui lisent un instantané de Kairos sont écrites ici. Pur.
 */
object Workdays {
    /** Lundi = 0 … dimanche = 6 (convention du projet). */
    fun weekday(day: LocalDate): Int = Shared.weekday(day)

    /** Ouvré : du lundi au vendredi, et pas dans [holidays]. */
    fun isWorkday(day: LocalDate, holidays: Set<LocalDate> = emptySet()): Boolean = Shared.isWorkday(day, holidays)

    /** [start] plus [days] jours ouvrés ; `days ≤ 0` rend [start]. */
    fun addBusinessDays(start: LocalDate, days: Int, holidays: Set<LocalDate> = emptySet()): LocalDate =
        Shared.addBusinessDays(start, days, holidays)

    /** Jour ouvré strictement précédent [start]. */
    fun previousBusinessDay(start: LocalDate, holidays: Set<LocalDate> = emptySet()): LocalDate =
        Shared.previousBusinessDay(start, holidays)

    /** [day] s'il est ouvré, sinon le jour ouvré précédent (jamais en avant). */
    fun onOrBeforeBusinessDay(day: LocalDate, holidays: Set<LocalDate> = emptySet()): LocalDate =
        Shared.onOrBeforeBusinessDay(day, holidays)

    /** Jours ouvrés dans `]start, end]` (0 si `end ≤ start`). */
    fun businessDaysBetween(start: LocalDate, end: LocalDate, holidays: Set<LocalDate> = emptySet()): Int =
        Shared.businessDaysBetween(start, end, holidays)

    /** Dimanche de Pâques (algorithme de Meeus/Butcher). */
    fun easterSunday(year: Int): LocalDate = Shared.easterSunday(year)

    /**
     * Jours fériés à exclure : fériés nationaux de [country] pour [years] (nul = aucun pays), plus les dates [extra] (texte
     * ISO « AAAA-MM-JJ », séparées par des virgules ; une date illisible est ignorée).
     */
    fun buildHolidays(years: IntRange, country: String?, extra: String = ""): Set<LocalDate> =
        Shared.buildHolidays(years, country, extra)

    /** Dimanche de la semaine de [day]. */
    fun endOfWeek(day: LocalDate): LocalDate = Shared.endOfWeek(day)

    /**
     * Jours fériés des réglages : ceux de [country] (`Settings.holidayCountryCode`), plus [extra], de l'année de [today] − 1
     * à + 2 ; vide si rien n'est demandé.
     */
    fun holidaysFor(today: LocalDate, country: String?, extra: String): Set<LocalDate> = Shared.holidaysFor(today, country, extra)

    /**
     * Tous les fériés de [snapshot] autour de [today] (docs/spec/jours-feries.md) : ceux des réglages ([holidaysFor]), plus les
     * journées entières des calendriers importés comptés comme fériés (voie B), de l'année de [today] − 1 à + 2. Les appelants
     * qui ont l'instantané passent par ici.
     */
    fun holidaysFor(today: LocalDate, snapshot: KairosSnapshot): Set<LocalDate> =
        buildHolidays((today.year - 1)..(today.year + 2), snapshot)

    /** [buildHolidays] des réglages de [snapshot], plus ses journées entières comptées comme fériés, sur [years]. */
    fun buildHolidays(years: IntRange, snapshot: KairosSnapshot): Set<LocalDate> {
        val settings = snapshot.settings
        val base = if (settings.holidayCountryCode == null && settings.extraHolidays.split(',').none { it.isNotBlank() }) {
            emptySet()
        } else {
            buildHolidays(years, settings.holidayCountryCode, settings.extraHolidays)
        }
        val calendars = snapshot.calendarSources.filter { it.countsAsHolidays }.mapTo(HashSet()) { it.id }
        if (calendars.isEmpty()) return base
        val first = LocalDate(years.first, 1, 1)
        val last = LocalDate(years.last, 12, 31)
        val out = HashSet(base)
        for (mark in snapshot.dayMarks) {
            if ((mark.source as? BlockSource.Imported)?.calendarId !in calendars) continue
            var day = maxOf(mark.start, first)
            val end = minOf(mark.end, last)
            while (day <= end) {
                out += day
                day = day.plus(DatePeriod(days = 1))
            }
        }
        return out
    }
}
