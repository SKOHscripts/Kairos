package com.skohscripts.kairos.core.engine

import com.skohscripts.kairos.core.model.BlockException
import com.skohscripts.kairos.core.model.BlockRecurrence
import com.skohscripts.kairos.core.model.RepeatRule
import com.skohscripts.kairos.core.model.RepeatTrigger
import com.skohscripts.kairos.core.model.Task
import com.skohscripts.kairos.core.model.TaskRecurrence
import com.skohscripts.kairos.core.model.TaskSpace
import com.skohscripts.kairos.core.model.TaskStatus
import com.skohscripts.kairos.core.model.TimeBlock
import com.skohscripts.kairos.core.model.repeatRule
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.atTime
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus
import kotlin.time.Instant

/**
 * Récurrence des tâches et des créneaux (docs/spec/recurrence.md). Pur : les occurrences à créer sont
 * rendues, le dépôt les enregistre.
 */
/**
 * Une série « le N du mois » de l'espace Perso dont des mois passés n'ont pas d'occurrence (issue #111) : [months] = le premier
 * jour de chaque mois sauté, dans l'ordre ; [key] = la clé de « Ignorer » (`Settings.recurrence`).
 */
data class SkippedSeries(val title: String, val dayOfMonth: Int, val months: List<LocalDate>) {
    val key: String get() = Recurrence.seriesKey(dayOfMonth, title)
}

object Recurrence {
    /** Règles recréées à la complétion. */
    val COMPLETION_RULES = setOf(TaskRecurrence.DAILY, TaskRecurrence.WEEKDAYS, TaskRecurrence.WEEKLY, TaskRecurrence.MONTHLY)

    /**
     * Prochaine échéance après [base] ; [dayOfWeek] (0 = lundi) ancre `weekly`, [dayOfMonth] ancre `monthly` (issue #197 :
     * sans ancre, le jour de la base). [holidays] : `weekdays` (jours ouvrés)
     * saute aussi les fériés, jamais une échéance un jour férié (docs/spec/recurrence.md) ;
     * vide par défaut : les tests différentiels n'en ont pas.
     */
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
            // Mois suivant, au jour ancré borné à la fin du mois cible (31 janv. → 28/29 févr. → 31 mars : l'ancre
            // survit aux mois courts, issue #197).
            val december = base.month.ordinal == 11
            val year = if (december) base.year + 1 else base.year
            val month = if (december) 1 else base.month.ordinal + 2
            LocalDate(year, month, minOf((dayOfMonth ?: base.day).coerceIn(1, 31), daysInMonth(year, month)))
        }
        else -> throw IllegalArgumentException("Règle de récurrence inconnue : $rule")
    }

    /**
     * Aperçu de l'accompagnement de la première tâche récurrente (docs/spec/premiere-tache.md, issue #98) : pour chaque
     * règle, la prochaine échéance après [base] (première occurrence). Hebdomadaire : ancrée sur le jour de [base] ;
     * « le N du mois » : l'échéance du mois suivant, N = [dayOfMonth] ou le jour de [base], reculée au jour ouvré précédent.
     */
    fun preview(base: LocalDate, dayOfMonth: Int?, holidays: Set<LocalDate>): Map<TaskRecurrence, LocalDate> {
        val nextMonth = LocalDate(base.year, base.month.ordinal + 1, 1).plus(DatePeriod(months = 1))
        return linkedMapOf(
            TaskRecurrence.DAILY to nextDeadline(TaskRecurrence.DAILY, base, holidays = holidays),
            TaskRecurrence.WEEKDAYS to nextDeadline(TaskRecurrence.WEEKDAYS, base, holidays = holidays),
            TaskRecurrence.WEEKLY to nextDeadline(TaskRecurrence.WEEKLY, base, holidays = holidays),
            TaskRecurrence.MONTHLY to nextDeadline(TaskRecurrence.MONTHLY, base, holidays = holidays),
            TaskRecurrence.MONTHLY_ON_DAY to calendarDeadline((dayOfMonth ?: base.day).coerceIn(1, 31), nextMonth, holidays),
        )
    }

    /**
     * Jour d'ancrage d'une mensuelle (issue #197) : celui gardé dans `recurrenceDayOfMonth`, sinon le jour de son échéance ;
     * `null` pour toute autre règle (le champ est alors celui de « le N du mois », ou rien).
     */
    fun monthlyAnchor(task: Task): Int? =
        if (task.recurrence == TaskRecurrence.MONTHLY) task.recurrenceDayOfMonth ?: task.deadline?.day else null

    fun daysInMonth(year: Int, month: Int): Int {
        val first = LocalDate(year, month, 1)
        val next = if (month == 12) LocalDate(year + 1, 1, 1) else LocalDate(year, month + 1, 1)
        return first.daysUntil(next)
    }

    private fun shiftPinned(pinned: LocalDateTime?, newDate: LocalDate): LocalDateTime? =
        pinned?.let { newDate.atTime(it.time) }

    /**
     * Occurrence suivante d'une tâche récurrente qui vient d'être terminée
     * (`spawn_next_occurrence`), ou `null` : règle non récurrente, ou occurrence
     * identique (titre, règle, échéance) déjà à faire dans [existing].
     * L'identifiant rendu vaut 0 (attribué par la base).
     */
    fun nextOccurrence(task: Task, today: LocalDate, existing: List<Task>, now: Instant, holidays: Set<LocalDate> = emptySet()): Task? {
        if (task.recurrence == TaskRecurrence.CUSTOM) return nextCustomOccurrence(task, today, existing, now, holidays)
        if (task.recurrence !in COMPLETION_RULES) return null
        val base = maxOf(task.deadline ?: today, today)
        val anchor = if (task.recurrence == TaskRecurrence.WEEKLY) {
            task.recurrenceDayOfWeek ?: task.deadline?.let(Workdays::weekday)
        } else {
            null
        }
        val monthAnchor = monthlyAnchor(task)
        val deadline = nextDeadline(task.recurrence, base, anchor, holidays, monthAnchor)
        val duplicate = existing.any {
            it.title == task.title && it.recurrence == task.recurrence && it.deadline == deadline && it.status == TaskStatus.TODO
        }
        if (duplicate) return null
        return Task(
            id = 0,
            title = task.title,
            description = task.description,
            priority = task.priority,
            fibonacciPoints = task.fibonacciPoints,
            taskType = task.taskType,
            deadline = deadline,
            scheduledDate = deadline,
            pinnedStart = shiftPinned(task.pinnedStart, deadline),
            projectTag = task.projectTag,
            estimatedMinutes = task.estimatedMinutes,
            recurrence = task.recurrence,
            recurrenceDayOfWeek = anchor,
            recurrenceDayOfMonth = monthAnchor,
            parentId = task.parentId,
            // L'occurrence suivante reste dans l'espace de sa mère : sinon une tâche
            // d'équipe récurrente ferait naître une tâche Perso (docs/spec/equipe.md).
            space = task.space,
            assigneeId = task.assigneeId,
            // La série garde l'identifiant de sa première tâche (docs/spec/durees-apprises.md) ; une tâche reçue d'un manager
            // n'ouvre jamais de série personnelle (isolation d'espace).
            seriesId = if (task.origin == null) task.seriesId ?: task.id else null,
            // L'habitude est un attribut de la série, comme l'heure fixe ; la réponse (habitScore) reste à son occurrence
            // (docs/spec/habitudes.md). Une série passée à une règle mensuelle garde les champs mais n'est plus éligible
            // (Habits.eligible) : l'habitude y est ignorée, et revient si la règle redevient éligible.
            habitSince = task.habitSince,
            habitAfter = task.habitAfter,
            createdAt = now,
            updatedAt = now,
        )
    }

    /**
     * Occurrence suivante d'une tâche à règle personnalisée « une fois celle-ci faite » (docs/spec/recurrence-personnalisee.md) :
     * la première date de la règle après `max(échéance, aujourd'hui)` (pas de rattrapage en rafale), sur la grille partie de la
     * date de départ de la règle (sans dérive) ; `null` pour une règle « à date fixe » (le calendrier les crée,
     * [calendarOccurrences]), une série finie (date de fin passée, ou [RepeatRule.count] occurrences déjà dans la série) ou une
     * occurrence identique déjà à faire.
     */
    private fun nextCustomOccurrence(task: Task, today: LocalDate, existing: List<Task>, now: Instant, holidays: Set<LocalDate>): Task? {
        val rule = task.repeatRule ?: return null
        if (rule.trigger != RepeatTrigger.AFTER_DONE) return null
        val origin = rule.start ?: task.deadline ?: today
        val series = task.seriesId ?: task.id
        rule.count?.let { count ->
            val members = existing.count { it.id == series || it.seriesId == series }.coerceAtLeast(1)
            if (members >= count) return null
        }
        val base = maxOf(task.deadline ?: today, today)
        val deadline = rule.copy(count = null).nextAfter(origin, base, holidays) ?: return null
        val duplicate = existing.any {
            it.title == task.title && it.recurrence == task.recurrence && it.deadline == deadline && it.status == TaskStatus.TODO
        }
        if (duplicate) return null
        return copyForOccurrence(task, deadline, now).copy(
            seriesId = if (task.origin == null) task.seriesId ?: task.id else null,
            habitSince = task.habitSince,
            habitAfter = task.habitAfter,
        )
    }

    /** Copie d'une occurrence de série personnalisée : mêmes champs que les autres règles, règle comprise, échéance [deadline]. */
    private fun copyForOccurrence(rep: Task, deadline: LocalDate, now: Instant): Task = Task(
        id = 0,
        title = rep.title,
        description = rep.description,
        priority = rep.priority,
        fibonacciPoints = rep.fibonacciPoints,
        taskType = rep.taskType,
        deadline = deadline,
        scheduledDate = deadline,
        pinnedStart = shiftPinned(rep.pinnedStart, deadline),
        projectTag = rep.projectTag,
        estimatedMinutes = rep.estimatedMinutes,
        recurrence = TaskRecurrence.CUSTOM,
        recurrenceRule = rep.recurrenceRule,
        parentId = rep.parentId,
        space = rep.space,
        assigneeId = rep.assigneeId,
        createdAt = now,
        updatedAt = now,
    )

    /** « Décaler » : jour ouvré suivant l'échéance, ou aujourd'hui si absente ou dépassée. */
    fun nextSnoozeDate(deadline: LocalDate?, today: LocalDate, holidays: Set<LocalDate> = emptySet()): LocalDate {
        val base = if (deadline != null && deadline > today) deadline else today
        return Workdays.addBusinessDays(base, 1, holidays)
    }

    /**
     * Clé d'une série « le N du mois » : titre, jour du mois et espace. L'assigné n'en fait
     * pas partie : réaffecter une occurrence d'équipe changerait sinon de série, et l'ancien
     * titulaire recevrait une occurrence de plus ; l'occurrence créée hérite de l'assigné du
     * membre le plus récent (docs/spec/equipe.md § Questions ouvertes).
     */
    private data class SeriesKey(val title: String, val dayOfMonth: Int, val space: TaskSpace)

    fun period(day: LocalDate): String = "${day.year.toString().padStart(4, '0')}-${(day.month.ordinal + 1).toString().padStart(2, '0')}"

    /** Échéance, ce mois-ci, d'une série « le N du mois » : le jour N (borné à la fin du mois), reculé au jour ouvré précédent. */
    fun calendarDeadline(dayOfMonth: Int, today: LocalDate, holidays: Set<LocalDate>): LocalDate {
        val month = today.month.ordinal + 1
        val target = LocalDate(today.year, month, minOf(dayOfMonth, daysInMonth(today.year, month)))
        return Workdays.onOrBeforeBusinessDay(target, holidays)
    }

    /**
     * Occurrences du mois de [today] des séries « le N du mois »
     * (`ensure_calendar_occurrences`) : une par série `(titre, jour, espace)` pas
     * encore couverte ce mois-ci (l'espace distingue une série Perso d'une série
     * d'équipe de même titre, docs/spec/equipe.md), échéance reculée au jour ouvré
     * précédent si besoin,
     * champs hérités du membre le plus récent. Identifiants à 0. Jamais de
     * rattrapage des mois passés.
     */
    fun calendarOccurrences(
        tasks: List<Task>,
        today: LocalDate,
        holidays: Set<LocalDate>,
        now: Instant,
        /** Filigranes « Seulement ce mois » et « Ignorer » ([RecurrenceSettings.skipIgnored]) : un mois ≤ filigrane est couvert. */
        dismissed: Map<String, String> = emptyMap(),
    ): List<Task> {
        val currentPeriod = period(today)
        return calendarSeries(tasks).mapNotNull { (key, members) ->
            // Une occurrence déjà posée pour un mois suivant (série créée après le jour N) couvre aussi le mois courant.
            val covered = members.any { m ->
                (m.recurrencePeriod.isNotEmpty() && m.recurrencePeriod >= currentPeriod) || (m.deadline != null && period(m.deadline) == currentPeriod)
            } || dismissed[seriesKey(key.dayOfMonth, key.title)]?.let { it >= currentPeriod } == true
            if (covered) return@mapNotNull null
            val title = key.title
            val dayOfMonth = key.dayOfMonth
            val rep = members.maxBy { it.id }
            val deadline = calendarDeadline(dayOfMonth, today, holidays)
            Task(
                id = 0,
                title = title,
                description = rep.description,
                priority = rep.priority,
                fibonacciPoints = rep.fibonacciPoints,
                taskType = rep.taskType,
                deadline = deadline,
                scheduledDate = deadline,
                pinnedStart = shiftPinned(rep.pinnedStart, deadline),
                projectTag = rep.projectTag,
                estimatedMinutes = rep.estimatedMinutes,
                recurrence = TaskRecurrence.MONTHLY_ON_DAY,
                recurrenceDayOfMonth = dayOfMonth,
                recurrencePeriod = currentPeriod,
                space = rep.space,
                assigneeId = rep.assigneeId,
                seriesId = if (rep.origin == null) rep.seriesId ?: rep.id else null,
                createdAt = now,
                updatedAt = now,
            )
        } + customCalendarOccurrences(tasks, today, holidays, now, dismissed)
    }

    /**
     * Occurrences « à date fixe » des séries personnalisées (docs/spec/recurrence-personnalisee.md § Quand la suivante apparaît) :
     * chaque date de la règle dont la période ([RepeatRule.periodStart] … [RepeatRule.periodEnd]) contient [today], jamais avant
     * la date de départ, pas encore couverte (une occurrence de la série a cette clé, la date nominale ISO, dans
     * `recurrencePeriod`) ni écartée (filigrane `rule:<série>` ≥ clé, « Seulement celle-ci »). Champs hérités du membre le plus
     * récent, règle comprise. Jamais de rattrapage des périodes passées.
     */
    private fun customCalendarOccurrences(
        tasks: List<Task>,
        today: LocalDate,
        holidays: Set<LocalDate>,
        now: Instant,
        dismissed: Map<String, String>,
    ): List<Task> = customCalendarSeries(tasks).flatMap { (series, members) ->
        val rep = members.maxBy { it.id }
        val rule = rep.repeatRule ?: return@flatMap emptyList()
        val origin = rule.start ?: members.mapNotNull { it.deadline }.minOrNull() ?: return@flatMap emptyList()
        val covered = members.map { it.recurrencePeriod }.filter { it.isNotEmpty() }.toSet()
        val watermark = dismissed[customSeriesKey(series)].orEmpty()
        rule.occurrences(origin, today.plus(DatePeriod(days = -CUSTOM_LOOKBACK_DAYS)), holidays)
            .takeWhile { rule.periodStart(it.nominal) <= today }
            .filter { today < rule.periodEnd(it.nominal) }
            .filter { it.nominal.toString().let { key -> key !in covered && key > watermark } }
            .map { occ ->
                copyForOccurrence(rep, occ.date, now).copy(
                    recurrencePeriod = occ.nominal.toString(),
                    seriesId = if (rep.origin == null) rep.seriesId ?: rep.id else null,
                )
            }
            .toList()
    }

    /** Une période (au plus un mois et quelques jours de recul) : bornes de la recherche des occurrences « à date fixe » du jour. */
    private const val CUSTOM_LOOKBACK_DAYS = 45

    /**
     * Séries personnalisées « à date fixe » de premier niveau : tâches [TaskRecurrence.CUSTOM] dont la règle est
     * [RepeatTrigger.FIXED_DATE], groupées par série (`seriesId`, sinon l'identifiant de la première tâche). Une série dont un
     * membre a une mère est écartée, comme pour « le N du mois » (issue #282).
     */
    private fun customCalendarSeries(tasks: List<Task>): Map<Long, List<Task>> {
        val series = LinkedHashMap<Long, MutableList<Task>>()
        tasks.filter { it.recurrence == TaskRecurrence.CUSTOM && it.repeatRule?.trigger == RepeatTrigger.FIXED_DATE }
            .forEach { series.getOrPut(it.seriesId ?: it.id) { mutableListOf() } += it }
        return series.filterValues { members -> members.none { it.parentId != null } }
    }

    /** Clé du filigrane d'une série personnalisée (`Settings.recurrence.skipIgnored`), « Seulement celle-ci ». */
    fun customSeriesKey(series: Long): String = "rule:$series"

    /**
     * La première occurrence « à date fixe » d'une règle personnalisée enregistrée à partir de [origin] : celle dont la période
     * n'est pas finie à [today] (elle naîtrait sinon en retard) ; `null` si la série est déjà finie.
     */
    fun firstCustomOccurrence(rule: RepeatRule, origin: LocalDate, today: LocalDate, holidays: Set<LocalDate>) =
        rule.occurrences(origin, origin, holidays).firstOrNull { today < rule.periodEnd(it.nominal) }

    /** Fenêtre de l'avis des mois sautés : douze mois en arrière au plus (docs/spec/recurrence.md § Avis des mois sautés). */
    const val SKIPPED_LOOKBACK_MONTHS = 12

    /**
     * Séries « le N du mois » de l'espace Perso dont des mois passés n'ont aucune occurrence (issue #111). Mêmes séries que
     * [calendarOccurrences], restreintes à `PERSONAL`. Mois couverts = les périodes de ses membres (`recurrencePeriod` ou mois de
     * l'échéance) ; candidats = de `max(premier mois couvert + 1, mois courant − 12)` au mois précédent ; sauté = candidat non
     * couvert **et** postérieur au filigrane de « Ignorer » ([ignored], clé de série → dernier mois ignoré `AAAA-MM`). Le mois
     * courant et la suite restent à [calendarOccurrences]. Tri par titre sans casse, puis jour.
     */
    fun skippedSeries(tasks: List<Task>, today: LocalDate, ignored: Map<String, String>): List<SkippedSeries> {
        val current = LocalDate(today.year, today.month.ordinal + 1, 1)
        val oldest = current.plus(DatePeriod(months = -SKIPPED_LOOKBACK_MONTHS))
        return personalSeries(tasks).mapNotNull { (key, members) ->
            val covered = coveredPeriods(members)
            val first = covered.minOrNull() ?: return@mapNotNull null
            val watermark = ignored[seriesKey(key.dayOfMonth, key.title)].orEmpty()
            val months = generateSequence(oldest) { it.plus(DatePeriod(months = 1)) }
                .takeWhile { it < current }
                .filter { month -> period(month).let { it > first && it !in covered && it > watermark } }
                .toList()
            if (months.isEmpty()) null else SkippedSeries(key.title, key.dayOfMonth, months)
        }.sortedWith(compareBy<SkippedSeries>({ it.title.lowercase() }, { it.dayOfMonth }))
    }

    /**
     * Les occurrences à recréer pour [series] : une par mois sauté, copie du membre de plus grand id (mêmes champs hérités que
     * [calendarOccurrences]), échéance = le N de ce mois reculé au jour ouvré précédent, donc déjà en retard ; sans heure fixe.
     */
    fun recreateSkipped(tasks: List<Task>, series: SkippedSeries, holidays: Set<LocalDate>, now: Instant): List<Task> {
        val rep = personalSeries(tasks)[SeriesKey(series.title, series.dayOfMonth, TaskSpace.PERSONAL)]?.maxBy { it.id } ?: return emptyList()
        return series.months.map { month ->
            val deadline = calendarDeadline(series.dayOfMonth, month, holidays)
            Task(
                id = 0,
                title = series.title,
                description = rep.description,
                priority = rep.priority,
                fibonacciPoints = rep.fibonacciPoints,
                taskType = rep.taskType,
                deadline = deadline,
                scheduledDate = deadline,
                projectTag = rep.projectTag,
                estimatedMinutes = rep.estimatedMinutes,
                recurrence = TaskRecurrence.MONTHLY_ON_DAY,
                recurrenceDayOfMonth = series.dayOfMonth,
                recurrencePeriod = period(month),
                seriesId = if (rep.origin == null) rep.seriesId ?: rep.id else null,
                createdAt = now,
                updatedAt = now,
            )
        }
    }

    /** Clé d'une série Perso pour la mémoire de « Ignorer » (`jour|titre`). */
    fun seriesKey(dayOfMonth: Int, title: String): String = "$dayOfMonth|$title"

    private fun personalSeries(tasks: List<Task>): Map<SeriesKey, List<Task>> =
        calendarSeries(tasks).filterKeys { it.space == TaskSpace.PERSONAL }

    /**
     * Séries « le N du mois » : tâches `MONTHLY_ON_DAY` avec un jour, groupées par (titre, jour, espace), dans l'ordre de première
     * apparition. Une série dont un membre a une mère est écartée (issue #282) : une sous-tâche n'est jamais une série à elle
     * seule, sa mère la recrée ([calendarSubtasks]).
     */
    private fun calendarSeries(tasks: List<Task>): Map<SeriesKey, List<Task>> {
        val series = LinkedHashMap<SeriesKey, MutableList<Task>>()
        tasks.filter { it.recurrence == TaskRecurrence.MONTHLY_ON_DAY && it.recurrenceDayOfMonth != null }
            .forEach { series.getOrPut(SeriesKey(it.title, it.recurrenceDayOfMonth!!, it.space)) { mutableListOf() } += it }
        return series.filterValues { members -> members.none { it.parentId != null } }
    }

    /** Les membres de la série « le N du mois » de [task] (elle comprise) ; vide si elle n'en est pas un (issue #282). */
    fun calendarSeriesOf(tasks: List<Task>, task: Task): List<Task> {
        if (task.recurrence == TaskRecurrence.CUSTOM) return customCalendarSeries(tasks)[task.seriesId ?: task.id].orEmpty()
        val day = task.recurrenceDayOfMonth ?: return emptyList()
        if (task.recurrence != TaskRecurrence.MONTHLY_ON_DAY) return emptyList()
        return calendarSeries(tasks)[SeriesKey(task.title, day, task.space)].orEmpty()
    }

    /** Mois d'une occurrence « le N du mois » : sa période, sinon le mois de son échéance ; `null` sans l'une ni l'autre. */
    fun occurrencePeriod(task: Task): String? = task.recurrencePeriod.takeIf { it.isNotEmpty() } ?: task.deadline?.let(::period)

    /**
     * Sous-tâches à créer sous [occurrence], nouvelle occurrence d'une série « le N du mois » (issue #282) : les enfants de la plus
     * récente occurrence de la série qui en a, recopiés (titre, description, priorité, points, type, durée, projet), identifiant
     * 0, mère à poser par le dépôt, sans récurrence, échéance et jour de l'occurrence. Vide si aucune occurrence n'en avait.
     */
    fun calendarSubtasks(tasks: List<Task>, occurrence: Task, now: Instant): List<Task> {
        val members = if (occurrence.recurrence == TaskRecurrence.CUSTOM) {
            occurrence.seriesId?.let { customCalendarSeries(tasks)[it] }.orEmpty()
        } else {
            val day = occurrence.recurrenceDayOfMonth ?: return emptyList()
            calendarSeries(tasks)[SeriesKey(occurrence.title, day, occurrence.space)].orEmpty()
        }
        val withChildren = members.sortedByDescending { it.id }.firstOrNull { m -> tasks.any { it.parentId == m.id } } ?: return emptyList()
        return tasks.filter { it.parentId == withChildren.id }.sortedBy { it.id }.map { c ->
            Task(
                id = 0,
                title = c.title,
                description = c.description,
                priority = c.priority,
                fibonacciPoints = c.fibonacciPoints,
                taskType = c.taskType,
                estimatedMinutes = c.estimatedMinutes,
                projectTag = c.projectTag,
                deadline = occurrence.deadline,
                scheduledDate = occurrence.scheduledDate,
                space = occurrence.space,
                assigneeId = occurrence.assigneeId,
                createdAt = now,
                updatedAt = now,
            )
        }
    }

    private fun coveredPeriods(members: List<Task>): Set<String> =
        members.flatMap { m -> listOfNotNull(m.recurrencePeriod.takeIf { it.isNotEmpty() }, m.deadline?.let(::period)) }.toSet()

    /**
     * Occurrences des créneaux récurrents sur `[rangeStart, rangeEnd]` : le
     * créneau stocké est le modèle (date d'origine, heures), jamais avant son
     * origine. Les occurrences gardent l'identifiant du modèle. [holidays] : `weekdays` saute aussi les fériés, comme
     * une tâche « jours ouvrés » (issue #109), et « le N du mois » recule au jour ouvré précédent ; vide par défaut, les
     * fichiers d'or n'en ont pas. [exceptions] (issue #110) : une occurrence sautée disparaît, une occurrence remplacée
     * prend le titre et les heures de son exception ; vide par défaut.
     */
    fun expandRecurringBlocks(
        templates: List<TimeBlock>,
        rangeStart: LocalDate,
        rangeEnd: LocalDate,
        holidays: Set<LocalDate> = emptySet(),
        exceptions: List<BlockException> = emptyList(),
    ): List<TimeBlock> {
        val byDay = if (exceptions.isEmpty()) emptyMap() else exceptions.associateBy { it.blockId to it.date }
        val out = mutableListOf<TimeBlock>()
        for (tpl in templates) {
            if (tpl.recurrence == BlockRecurrence.NONE) continue
            if (tpl.recurrence == BlockRecurrence.CUSTOM) {
                // Règle personnalisée : ses dates sur la plage, d'un coup (docs/spec/recurrence-personnalisee.md).
                val rule = tpl.repeatRule ?: continue
                for (day in rule.dates(tpl.start.date, maxOf(rangeStart, tpl.start.date), rangeEnd, holidays)) {
                    val exception = byDay[tpl.id to day]
                    if (exception?.skipped != true) out += occurrence(tpl, day, exception)
                }
                continue
            }
            var day = maxOf(rangeStart, tpl.start.date)
            while (day <= rangeEnd) {
                if (occursOn(tpl, day, holidays)) {
                    val exception = byDay[tpl.id to day]
                    if (exception?.skipped != true) out += occurrence(tpl, day, exception)
                }
                day = day.plus(DatePeriod(days = 1))
            }
        }
        return out
    }

    /**
     * L'occurrence du modèle [tpl] le jour [day] (qui doit en être un jour), avec l'exception [exception] appliquée s'il
     * y en a une et qu'elle n'est pas « sautée » : son titre et ses heures remplacent ceux du modèle, champ par champ.
     */
    fun occurrence(tpl: TimeBlock, day: LocalDate, exception: BlockException? = null): TimeBlock {
        val start = day.atTime(exception?.start ?: tpl.start.time)
        val end = exception?.end?.let { day.atTime(it) } ?: start.plusMinutes(minutesBetween(tpl.start, tpl.end))
        return tpl.copy(title = exception?.title ?: tpl.title, start = start, end = end)
    }

    /** Le modèle [tpl] a-t-il une occurrence le jour [day] ? Jamais avant son origine ; toujours faux pour un ponctuel. */
    fun occursOn(tpl: TimeBlock, day: LocalDate, holidays: Set<LocalDate> = emptySet()): Boolean {
        val origin = tpl.start.date
        if (day < origin) return false
        return when (tpl.recurrence) {
            BlockRecurrence.NONE -> false
            BlockRecurrence.DAILY -> true
            BlockRecurrence.WEEKDAYS -> Workdays.isWorkday(day, holidays)
            BlockRecurrence.WEEKLY -> Workdays.weekday(day) == Workdays.weekday(origin)
            BlockRecurrence.MONTHLY_DAY -> {
                // Reculer au jour ouvré précédent peut faire passer l'occurrence d'un mois dans le mois d'avant
                // (le 1er tombe un samedi → le 30) : le mois du jour et le suivant sont candidats.
                val next = if (day.month.ordinal == 11) LocalDate(day.year + 1, 1, 1) else LocalDate(day.year, day.month.ordinal + 2, 1)
                monthlyDayOccurrence(origin, day, holidays) == day || monthlyDayOccurrence(origin, next, holidays) == day
            }
            BlockRecurrence.MONTHLY_WEEKDAY -> Workdays.weekday(day) == Workdays.weekday(origin) && hasRank(day, weekdayRank(origin))
            BlockRecurrence.CUSTOM -> tpl.repeatRule?.dates(origin, day, day, holidays)?.isNotEmpty() == true
        }
    }

    /**
     * Occurrence « le N du mois » d'un créneau d'origine [origin], dans le mois de [inMonth] : le jour N de l'origine
     * (borné à la fin du mois) reculé au jour ouvré précédent, comme les tâches « le N du mois ». Le mois de l'origine
     * a pour occurrence l'origine elle-même, même un week-end : le créneau est posé là où l'utilisateur l'a mis.
     */
    fun monthlyDayOccurrence(origin: LocalDate, inMonth: LocalDate, holidays: Set<LocalDate> = emptySet()): LocalDate {
        if (inMonth.year == origin.year && inMonth.month == origin.month) return origin
        val month = inMonth.month.ordinal + 1
        val target = LocalDate(inMonth.year, month, minOf(origin.day, daysInMonth(inMonth.year, month)))
        return Workdays.onOrBeforeBusinessDay(target, holidays)
    }

    /**
     * Rang du jour [day] parmi les mêmes jours de la semaine de son mois : 1 à 4, ou [LAST_RANK] pour un jour des sept
     * derniers du mois qui serait le 5e (« 5e mardi » n'existe pas tous les mois : il devient « dernier mardi »).
     */
    fun weekdayRank(day: LocalDate): Int {
        val rank = (day.day - 1) / 7 + 1
        return if (rank >= LAST_RANK) LAST_RANK else rank
    }

    /** [day] est-il le [rank]-ième de ses jours de la semaine dans son mois ([LAST_RANK] : le dernier, 4e ou 5e) ? */
    fun hasRank(day: LocalDate, rank: Int): Boolean =
        if (rank == LAST_RANK) day.day + 7 > daysInMonth(day.year, day.month.ordinal + 1) else (day.day - 1) / 7 + 1 == rank

    /** Rang « dernier » de [weekdayRank]. */
    const val LAST_RANK = 5
}
