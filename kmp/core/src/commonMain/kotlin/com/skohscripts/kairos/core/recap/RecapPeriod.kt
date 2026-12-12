package com.skohscripts.kairos.core.recap

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

/**
 * Période du mode « Période » du Bilan (docs/spec/bilan.md § Mode « Période ») : les derniers jours, aujourd'hui compris, qui
 * glissent d'un jour chaque jour, ou une plage choisie, fixe. Retenue dans `Settings.recapPeriod` sous la forme de [encode].
 */
sealed interface RecapPeriod {
    /** Premier et dernier jour, inclus. */
    fun range(today: LocalDate): ClosedRange<LocalDate>

    /** La valeur écrite dans les réglages : `null` pour le choix par défaut (rien d'écrit tant qu'on le garde). */
    fun encode(): String?

    /** [days] derniers jours, aujourd'hui compris : `[aujourd'hui − (days − 1), aujourd'hui]`. */
    data class Last(val days: Int) : RecapPeriod {
        override fun range(today: LocalDate): ClosedRange<LocalDate> = today.minus(DatePeriod(days = days - 1))..today

        override fun encode(): String? = if (this == DEFAULT) null else days.toString()
    }

    /** Une plage choisie, fixe : elle ne glisse pas. */
    data class Custom(val start: LocalDate, val end: LocalDate) : RecapPeriod {
        override fun range(today: LocalDate): ClosedRange<LocalDate> = start..end

        override fun encode(): String = "$start/$end"
    }

    companion object {
        val WEEK = Last(7)
        val MONTH = Last(30)
        val DEFAULT: RecapPeriod = WEEK

        /** Lit la valeur des réglages ; tout le reste (nul, inconnu, plage inversée ou illisible) donne [DEFAULT]. */
        fun parse(value: String?): RecapPeriod {
            if (value == null) return DEFAULT
            if (value == MONTH.days.toString()) return MONTH
            val parts = value.split('/')
            if (parts.size != 2) return DEFAULT
            val start = runCatching { LocalDate.parse(parts[0]) }.getOrNull() ?: return DEFAULT
            val end = runCatching { LocalDate.parse(parts[1]) }.getOrNull() ?: return DEFAULT
            return if (start <= end) Custom(start, end) else DEFAULT
        }
    }
}
