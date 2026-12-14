package com.skohscripts.kairos.core.model

import com.skohscripts.kairos.core.engine.Recurrence
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/** La règle d'une tâche telle que la fiche l'enregistre : le code, le jour du mois (« le N du mois ») et la règle personnalisée. */
data class TaskRepeat(val recurrence: TaskRecurrence, val dayOfMonth: Int? = null, val rule: RepeatRule? = null)

/** La règle d'un créneau : le code et la règle personnalisée. */
data class BlockRepeat(val recurrence: BlockRecurrence, val rule: RepeatRule? = null)

/**
 * Entrées du menu « Récurrence », les mêmes pour les tâches et les créneaux (docs/spec/recurrence-personnalisee.md § L'éditeur,
 * § Entrées du menu) : « Aucune », « Tous les jours », « Tous les jours ouvrés », « Chaque semaine (le mardi) », « Chaque mois
 * (le 15) », « Chaque année (le 14 mars) ». Le menu n'est qu'une façon de choisir : chaque entrée enregistre un code d'avant la
 * 4.8 quand il y en a un, pour que rien ne change pour les séries existantes ni pour un appareil resté en 4.7.
 */
enum class RecurrencePreset {
    NONE, DAILY, WORKDAYS, WEEKLY, MONTHLY, YEARLY;

    /** La règle de tâche de l'entrée partie de [start] ; « Chaque mois » est « le N du mois » (à date fixe), N le jour de [start]. */
    fun forTask(start: LocalDate): TaskRepeat = when (this) {
        NONE -> TaskRepeat(TaskRecurrence.NONE)
        DAILY -> TaskRepeat(TaskRecurrence.DAILY)
        WORKDAYS -> TaskRepeat(TaskRecurrence.WEEKDAYS)
        WEEKLY -> TaskRepeat(TaskRecurrence.WEEKLY)
        MONTHLY -> TaskRepeat(TaskRecurrence.MONTHLY_ON_DAY, dayOfMonth = start.day)
        YEARLY -> TaskRepeat(TaskRecurrence.CUSTOM, rule = yearly(start))
    }

    /** La règle de créneau de l'entrée partie de [origin] (un créneau est toujours à date fixe). */
    fun forBlock(origin: LocalDate): BlockRepeat = when (this) {
        NONE -> BlockRepeat(BlockRecurrence.NONE)
        DAILY -> BlockRepeat(BlockRecurrence.DAILY)
        WORKDAYS -> BlockRepeat(BlockRecurrence.WEEKDAYS)
        WEEKLY -> BlockRepeat(BlockRecurrence.WEEKLY)
        MONTHLY -> BlockRepeat(BlockRecurrence.MONTHLY_DAY)
        YEARLY -> BlockRepeat(BlockRecurrence.CUSTOM, yearly(origin))
    }

    companion object {
        /** « Chaque année » : le jour et le mois de [anchor], à date fixe, reculé au jour ouvré d'avant comme « Chaque mois ». */
        private fun yearly(anchor: LocalDate) = RepeatRule.from(RepeatUnit.YEARS, anchor, RepeatTrigger.FIXED_DATE)

        /**
         * L'entrée qui donne exactement cette règle de tâche partie de [start] (même code, même jour du mois, même règle à la
         * forme près) ; `null` si aucune : le champ montre alors le résumé de la règle.
         */
        fun ofTask(recurrence: TaskRecurrence, dayOfMonth: Int?, rule: RepeatRule?, start: LocalDate): RecurrencePreset? =
            entries.firstOrNull { p ->
                val r = p.forTask(start)
                r.recurrence == recurrence && when (recurrence) {
                    TaskRecurrence.MONTHLY_ON_DAY -> r.dayOfMonth == dayOfMonth
                    TaskRecurrence.CUSTOM -> rule != null && r.rule?.canonical() == rule.canonical()
                    else -> true
                }
            }

        /** Comme [ofTask], pour un créneau parti de [origin]. */
        fun ofBlock(recurrence: BlockRecurrence, rule: RepeatRule?, origin: LocalDate): RecurrencePreset? =
            entries.firstOrNull { p ->
                val r = p.forBlock(origin)
                r.recurrence == recurrence &&
                    (recurrence != BlockRecurrence.CUSTOM || (rule != null && r.rule?.canonical() == rule.copy(trigger = RepeatTrigger.FIXED_DATE).canonical()))
            }

        /**
         * La prochaine échéance de chaque entrée autre que « Aucune » après [base] (accompagnement de la première tâche récurrente,
         * docs/spec/premiere-tache.md) : le calcul à code pour les jours, les jours ouvrés et la semaine ; « le N du mois » du mois
         * suivant ; l'occurrence de l'an suivant de la règle annuelle.
         */
        fun preview(base: LocalDate, holidays: Set<LocalDate>): Map<RecurrencePreset, LocalDate> {
            val nextMonth = LocalDate(base.year, base.month.ordinal + 1, 1).plus(DatePeriod(months = 1))
            return linkedMapOf(
                DAILY to Recurrence.nextDeadline(TaskRecurrence.DAILY, base, holidays = holidays),
                WORKDAYS to Recurrence.nextDeadline(TaskRecurrence.WEEKDAYS, base, holidays = holidays),
                WEEKLY to Recurrence.nextDeadline(TaskRecurrence.WEEKLY, base, holidays = holidays),
                MONTHLY to Recurrence.calendarDeadline(base.day, nextMonth, holidays),
                YEARLY to yearly(base).occurrences(base, base.plus(DatePeriod(days = 1)), holidays).first().date,
            )
        }
    }
}
