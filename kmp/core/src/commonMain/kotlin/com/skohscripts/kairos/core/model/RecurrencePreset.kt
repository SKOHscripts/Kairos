package com.skohscripts.kairos.core.model

import kotlinx.datetime.LocalDate

/**
 * Entrées du menu « Récurrence », les mêmes pour les tâches et les créneaux (docs/spec/recurrence.md R20, R21) : « Aucune »,
 * « Tous les jours », « Tous les jours ouvrés », « Chaque semaine (le mardi) », « Chaque mois (le 15) », « Chaque année (le
 * 14 mars) ». Chaque entrée est une règle ([RepeatRule]) partie de la date de départ ; pour une tâche, les jours et la semaine
 * sont « une fois celle-ci faite », le mois et l'an « à date fixe », reculés au jour ouvré d'avant.
 */
enum class RecurrencePreset {
    NONE, DAILY, WORKDAYS, WEEKLY, MONTHLY, YEARLY;

    /** La règle de tâche de l'entrée partie de [start] (sans date de départ : le dépôt la pose) ; `null` pour « Aucune ». */
    fun forTask(start: LocalDate): RepeatRule? = when (this) {
        NONE -> null
        DAILY -> RepeatRule(RepeatUnit.DAYS)
        WORKDAYS -> RepeatRule(RepeatUnit.DAYS, workdaysOnly = true)
        WEEKLY -> RepeatRule.from(RepeatUnit.WEEKS, start).canonical()
        MONTHLY -> RepeatRule.from(RepeatUnit.MONTHS, start, RepeatTrigger.FIXED_DATE).canonical()
        YEARLY -> RepeatRule.from(RepeatUnit.YEARS, start, RepeatTrigger.FIXED_DATE).canonical()
    }

    /** La règle de créneau de l'entrée partie de [origin] (un créneau est toujours à date fixe). */
    fun forBlock(origin: LocalDate): RepeatRule? = forTask(origin)?.copy(trigger = RepeatTrigger.FIXED_DATE)

    companion object {
        /**
         * L'entrée qui donne exactement la règle de tâche [rule] partie de [start] (même forme canonique) ; `null` si aucune : le
         * champ montre alors le résumé de la règle (R21).
         */
        fun ofTask(rule: RepeatRule?, start: LocalDate): RecurrencePreset? {
            val shape = rule?.canonical()
            return entries.firstOrNull { it.forTask(start)?.canonical() == shape }
        }

        /** Comme [ofTask], pour un créneau parti de [origin] (son déclencheur ne compte pas). */
        fun ofBlock(rule: RepeatRule?, origin: LocalDate): RecurrencePreset? {
            val shape = rule?.copy(trigger = RepeatTrigger.FIXED_DATE)?.canonical()
            return entries.firstOrNull { it.forBlock(origin)?.canonical() == shape }
        }

        /**
         * La prochaine échéance de chaque entrée autre que « Aucune » après [base] (accompagnement de la première tâche récurrente,
         * docs/spec/premiere-tache.md) : la date suivante de sa règle partie de [base] ([RepeatRule.nextAfter] : le mois suivant
         * pour le mois, l'an suivant pour l'an).
         */
        fun preview(base: LocalDate, holidays: Set<LocalDate>): Map<RecurrencePreset, LocalDate> =
            entries.mapNotNull { p -> p.forTask(base)?.nextAfter(base, base, holidays)?.let { p to it } }.toMap(LinkedHashMap())
    }
}
