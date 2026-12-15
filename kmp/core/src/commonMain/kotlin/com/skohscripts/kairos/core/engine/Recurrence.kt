package com.skohscripts.kairos.core.engine

import com.skohscripts.kairos.core.model.BlockException
import com.skohscripts.kairos.core.model.RepeatRule
import com.skohscripts.kairos.core.model.RepeatTrigger
import com.skohscripts.kairos.core.model.RepeatUnit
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
 * Une série mensuelle à date fixe de l'espace Perso dont des occurrences passées manquent (docs/spec/recurrence.md R13-R16,
 * issue #111) : [dates] = les dates nominales sautées, dans l'ordre ; [key] = la clé de « Ignorer » ([Recurrence.seriesKey]) ;
 * [series] = l'identifiant de la série (`seriesId`, sinon celui de sa première tâche).
 */
data class SkippedSeries(val key: String, val title: String, val series: Long, val dates: List<LocalDate>)

/**
 * Récurrence des tâches et des créneaux (docs/spec/recurrence.md), un seul calcul depuis l'issue #337 : chaque fonction lit la
 * règle ([RecurrenceMigration.taskRule], [RecurrenceMigration.blockRule]) ; une entrée encore au code d'avant la 4.8 donne donc
 * les mêmes dates qu'une entrée réécrite, et ce qui est créé est toujours une règle ([TaskRecurrence.CUSTOM]). Pur : les
 * occurrences à créer sont rendues, le dépôt les enregistre.
 */
object Recurrence {
    fun daysInMonth(year: Int, month: Int): Int {
        val first = LocalDate(year, month, 1)
        val next = if (month == 12) LocalDate(year + 1, 1, 1) else LocalDate(year, month + 1, 1)
        return first.daysUntil(next)
    }

    private fun shiftPinned(pinned: LocalDateTime?, newDate: LocalDate): LocalDateTime? =
        pinned?.let { newDate.atTime(it.time) }

    /**
     * Origine de la grille d'une règle « une fois celle-ci faite » (R4) : sa date de départ, ramenée à l'échéance quand celle-ci
     * la précède ; sans date de départ (série réécrite, intervalle 1), l'échéance, sinon [today].
     */
    private fun afterDoneOrigin(rule: RepeatRule, deadline: LocalDate?, today: LocalDate): LocalDate =
        rule.start?.let { s -> if (deadline != null && deadline < s) deadline else s } ?: deadline ?: today

    /**
     * Origine de la grille d'une série à date fixe : sa date de départ ; sans elle (série « le N du mois » réécrite, intervalle 1,
     * dont la grille ne dépend pas de l'origine), une date lointaine, pour qu'aucune occurrence ne soit « celle de l'origine »
     * (qui ne recule pas) : comme avant la 4.8.
     */
    private fun fixedOrigin(rule: RepeatRule): LocalDate = rule.start ?: GRID_ORIGIN

    /** Origine lointaine des séries sans date de départ (un lundi). */
    private val GRID_ORIGIN = LocalDate(2000, 1, 3)

    /**
     * Occurrence suivante d'une tâche « une fois celle-ci faite » qui vient d'être terminée (R5, R6, R10), ou `null` : pas de
     * règle, règle à date fixe (le calendrier les crée, [calendarOccurrences]), série finie (date de fin passée, ou
     * [RepeatRule.count] tâches déjà dans la série), ou occurrence identique (titre, règle, échéance) déjà à faire dans
     * [existing]. Échéance : [RepeatRule.nextAfter] de `max(échéance, aujourd'hui)` (pas de rattrapage en rafale) sur la grille
     * de [afterDoneOrigin] (sans dérive). L'identifiant rendu vaut 0 (attribué par la base).
     */
    fun nextOccurrence(task: Task, today: LocalDate, existing: List<Task>, now: Instant, holidays: Set<LocalDate> = emptySet()): Task? {
        val rule = RecurrenceMigration.taskRule(task, today) ?: return null
        if (rule.trigger != RepeatTrigger.AFTER_DONE) return null
        val series = task.seriesId ?: task.id
        rule.count?.let { count ->
            val members = existing.count { it.id == series || it.seriesId == series }.coerceAtLeast(1)
            if (members >= count) return null
        }
        val base = maxOf(task.deadline ?: today, today)
        val deadline = rule.copy(count = null).nextAfter(afterDoneOrigin(rule, task.deadline, today), base, holidays) ?: return null
        val shape = rule.canonical()
        val duplicate = existing.any {
            it.title == task.title && it.deadline == deadline && it.status == TaskStatus.TODO && RecurrenceMigration.taskRule(it, today)?.canonical() == shape
        }
        if (duplicate) return null
        return copyForOccurrence(task, ruleText(task, rule), deadline, now).copy(
            // La série garde l'identifiant de sa première tâche (docs/spec/durees-apprises.md) ; une tâche reçue d'un manager
            // n'ouvre jamais de série personnelle (isolation d'espace).
            seriesId = if (task.origin == null) task.seriesId ?: task.id else null,
            // L'habitude est un attribut de la série, comme l'heure fixe ; la réponse (habitScore) reste à son occurrence
            // (docs/spec/habitudes.md). Une série passée à une règle non éligible garde les champs mais l'habitude y est
            // ignorée (Habits.eligible), et revient si la règle redevient éligible.
            habitSince = task.habitSince,
            habitAfter = task.habitAfter,
        )
    }

    /** Le texte de la règle d'une tâche : le sien, ou celui de la règle de son code d'avant la 4.8. */
    private fun ruleText(task: Task, rule: RepeatRule): String =
        if (task.recurrence == TaskRecurrence.CUSTOM) task.recurrenceRule else rule.encode()

    /**
     * Copie d'une occurrence (R6) : titre, description, priorité, points, type, échéance et date programmée [deadline], heure fixe
     * (même heure, nouveau jour), projet, estimation, règle [text], mère, espace et assigné (une tâche d'équipe récurrente ne
     * fait jamais naître une tâche Perso, docs/spec/equipe.md).
     */
    private fun copyForOccurrence(rep: Task, text: String, deadline: LocalDate, now: Instant): Task = Task(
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
        recurrenceRule = text,
        parentId = rep.parentId,
        space = rep.space,
        assigneeId = rep.assigneeId,
        createdAt = now,
        updatedAt = now,
    )

    /** « Décaler » (R33) : jour ouvré suivant l'échéance, ou aujourd'hui si absente ou dépassée. */
    fun nextSnoozeDate(deadline: LocalDate?, today: LocalDate, holidays: Set<LocalDate> = emptySet()): LocalDate {
        val base = if (deadline != null && deadline > today) deadline else today
        return Workdays.addBusinessDays(base, 1, holidays)
    }

    /** Mois `AAAA-MM` d'une date (clé de période d'une série « le N du mois » d'avant la 4.8). */
    fun period(day: LocalDate): String = "${day.year.toString().padStart(4, '0')}-${(day.month.ordinal + 1).toString().padStart(2, '0')}"

    /**
     * Clé d'une série pour les filigranes « Seulement celle-ci » et « Ignorer » (`Settings.recurrence.skipIgnored`) : sa règle
     * (forme canonique, sans date de départ) et son titre, la même sur tous les appareils (l'identifiant de la série est local).
     */
    fun seriesKey(rule: RepeatRule, title: String): String = "rule:" + rule.canonical().encode().removePrefix(RepeatRule.PREFIX) + "|" + title

    /** Le filigrane d'une série : le plus tardif de ceux de ses titres (une occurrence renommée garde sa série). */
    private fun watermark(rule: RepeatRule, members: List<Task>, marks: Map<String, String>): String =
        members.map { it.title }.distinct().maxOfOrNull { marks[seriesKey(rule, it)].orEmpty() }.orEmpty()

    /**
     * Occurrences à date fixe du jour (R7, R8 ; `ensure_calendar_occurrences`) : pour chaque série à date fixe de premier niveau
     * ([fixedSeries]), à partir de son membre le plus récent (plus grand id) : chaque date de la règle dont la période
     * ([RepeatRule.periodStart] … [RepeatRule.periodEnd]) contient [today], pas encore couverte ([covered]) ni écartée (filigrane
     * ≥ clé, [dismissed]). Champs hérités du membre le plus récent, règle et espace compris, clé de période = date nominale ISO.
     * Identifiants à 0. Jamais de rattrapage des périodes passées.
     */
    fun calendarOccurrences(
        tasks: List<Task>,
        today: LocalDate,
        holidays: Set<LocalDate>,
        now: Instant,
        /** Filigranes « Seulement celle-ci » et « Ignorer » ([RecurrenceSettings.skipIgnored]) : une clé ≤ filigrane est écartée. */
        dismissed: Map<String, String> = emptyMap(),
    ): List<Task> {
        val all = RecurrenceMigration.migrateTasks(tasks, today)
        val marks = RecurrenceMigration.migrateWatermarks(dismissed, all)
        return fixedSeries(all).flatMap { (series, members) ->
            val rep = members.maxBy { it.id }
            val rule = rep.repeatRule ?: return@flatMap emptyList()
            val mark = watermark(rule, members, marks)
            rule.occurrences(fixedOrigin(rule), today.plus(DatePeriod(days = -LOOKBACK_DAYS)), holidays)
                .takeWhile { rule.periodStart(it.nominal) <= today }
                .filter { today < rule.periodEnd(it.nominal) }
                .filter { occ -> occ.nominal.toString() > mark && !covered(rule, members, occ.nominal) }
                .map { occ ->
                    copyForOccurrence(rep, rep.recurrenceRule, occ.date, now).copy(
                        recurrencePeriod = occ.nominal.toString(),
                        seriesId = if (rep.origin == null) series else null,
                    )
                }
                .toList()
        }
    }

    /**
     * L'occurrence de date nominale [nominal] est-elle couverte par un membre (R8) : une clé de période égale ou postérieure (une
     * occurrence posée pour une période suivante couvre aussi celle-ci), ou une échéance dans sa période (une tâche enregistrée
     * avec une échéance ce mois-ci compte comme l'occurrence du mois) — sauf pour une règle à plusieurs jours par semaine, dont
     * les occurrences partagent une période.
     */
    private fun covered(rule: RepeatRule, members: List<Task>, nominal: LocalDate): Boolean {
        val key = nominal.toString()
        val start = rule.periodStart(nominal)
        val end = rule.periodEnd(nominal)
        val onePerPeriod = !(rule.unit == RepeatUnit.WEEKS && rule.weekdays.size > 1)
        return members.any { m ->
            (m.recurrencePeriod.isNotEmpty() && m.recurrencePeriod >= key) ||
                (onePerPeriod && m.deadline != null && m.deadline >= start && m.deadline < end)
        }
    }

    /** Une période (au plus un mois et quelques jours de recul) : bornes de la recherche des occurrences à date fixe du jour. */
    private const val LOOKBACK_DAYS = 45

    /**
     * Séries à date fixe de premier niveau : tâches dont la règle est [RepeatTrigger.FIXED_DATE], groupées par série (`seriesId`,
     * sinon l'identifiant de la tâche), dans l'ordre de première apparition. Une série dont un membre a une mère est écartée
     * (R11, issue #282) : une sous-tâche n'est jamais une série à elle seule, sa mère la recrée ([calendarSubtasks]). Les tâches
     * doivent être réécrites ([RecurrenceMigration.migrateTasks]).
     */
    private fun fixedSeries(tasks: List<Task>): Map<Long, List<Task>> {
        val series = LinkedHashMap<Long, MutableList<Task>>()
        tasks.filter { it.repeatRule?.trigger == RepeatTrigger.FIXED_DATE }
            .forEach { series.getOrPut(it.seriesId ?: it.id) { mutableListOf() } += it }
        return series.filterValues { members -> members.none { it.parentId != null } }
    }

    /** Les tâches réécrites, quand seules les séries à date fixe comptent (leurs ancres ne dépendent pas du jour). */
    private fun fixedView(tasks: List<Task>): List<Task> = RecurrenceMigration.migrateTasks(tasks, GRID_ORIGIN)

    /**
     * La première occurrence à date fixe d'une règle enregistrée à partir de [origin] (R9) : celle dont la période n'est pas
     * finie à [today] (elle naîtrait sinon en retard) ; `null` si la série est déjà finie.
     */
    fun firstCustomOccurrence(rule: RepeatRule, origin: LocalDate, today: LocalDate, holidays: Set<LocalDate>) =
        rule.occurrences(origin, origin, holidays).firstOrNull { today < rule.periodEnd(it.nominal) }

    /** Fenêtre de l'avis des occurrences sautées : douze mois en arrière au plus (R14). */
    const val SKIPPED_LOOKBACK_MONTHS = 12

    /**
     * Séries mensuelles à date fixe de l'espace Perso dont des occurrences passées manquent (R13, R14, issue #111). Mois couverts
     * = ceux des clés de période et des échéances de ses membres ; premier mois = le plus ancien. Sautée = une date nominale de la
     * règle dont le mois suit le premier, précède le mois courant, est dans les douze derniers mois, n'est pas couvert, et dont la
     * clé suit le filigrane de « Ignorer » ([ignored]). Le mois courant et la suite restent à [calendarOccurrences]. Tri par titre
     * sans casse, puis clé.
     */
    fun skippedSeries(tasks: List<Task>, today: LocalDate, ignored: Map<String, String>): List<SkippedSeries> {
        val all = fixedView(tasks)
        val marks = RecurrenceMigration.migrateWatermarks(ignored, all)
        val current = LocalDate(today.year, today.month.ordinal + 1, 1)
        val oldest = current.plus(DatePeriod(months = -SKIPPED_LOOKBACK_MONTHS))
        return fixedSeries(all).mapNotNull { (series, members) ->
            val rep = members.maxBy { it.id }
            val rule = rep.repeatRule ?: return@mapNotNull null
            if (rep.space != TaskSpace.PERSONAL || rule.unit != RepeatUnit.MONTHS) return@mapNotNull null
            val covered = members.flatMap { m -> listOfNotNull(keyDate(m)?.let(::monthOf), m.deadline?.let(::monthOf)) }.toSet()
            val first = covered.minOrNull() ?: return@mapNotNull null
            val mark = watermark(rule, members, marks)
            val dates = rule.occurrences(fixedOrigin(rule), oldest)
                .map { it.nominal }
                .takeWhile { monthOf(it) < current }
                .filter { n -> monthOf(n).let { it > first && it >= oldest && it !in covered } && n.toString() > mark }
                .toList()
            if (dates.isEmpty()) null else SkippedSeries(seriesKey(rule, rep.title), rep.title, series, dates)
        }.sortedWith(compareBy<SkippedSeries>({ it.title.lowercase() }, { it.key }))
    }

    private fun monthOf(day: LocalDate) = LocalDate(day.year, day.month.ordinal + 1, 1)

    /** La date nominale d'une clé de période (`AAAA-MM-JJ`), `null` sinon. */
    private fun keyDate(task: Task): LocalDate? = task.recurrencePeriod.takeIf { it.length == 10 }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

    /**
     * Les occurrences à recréer pour [series] (R15) : une par date sautée, copie du membre de plus grand id (mêmes champs hérités
     * que [calendarOccurrences]), échéance = la date de l'occurrence (reculée au jour ouvré précédent), donc déjà en retard ;
     * sans heure fixe.
     */
    fun recreateSkipped(tasks: List<Task>, series: SkippedSeries, holidays: Set<LocalDate>, now: Instant): List<Task> {
        val all = fixedView(tasks)
        val members = fixedSeries(all)[series.series] ?: return emptyList()
        val rep = members.maxBy { it.id }
        val rule = rep.repeatRule ?: return emptyList()
        return series.dates.mapNotNull { nominal ->
            val occ = rule.occurrences(fixedOrigin(rule), nominal.plus(DatePeriod(days = -LOOKBACK_DAYS)), holidays).firstOrNull { it.nominal == nominal }
                ?: return@mapNotNull null
            copyForOccurrence(rep, rep.recurrenceRule, occ.date, now).copy(
                pinnedStart = null,
                recurrencePeriod = nominal.toString(),
                seriesId = if (rep.origin == null) series.series else null,
            )
        }
    }

    /**
     * La clé de période d'une occurrence à date fixe : la sienne, sinon la date nominale de l'occurrence de [rule] dont la période
     * contient son échéance ; `null` sans l'une ni l'autre.
     */
    fun occurrenceKey(task: Task, rule: RepeatRule): String? {
        task.recurrencePeriod.takeIf { it.isNotEmpty() }?.let { return it }
        val due = task.deadline ?: return null
        return rule.occurrences(fixedOrigin(rule), due.plus(DatePeriod(days = -LOOKBACK_DAYS)))
            .map { it.nominal }
            .takeWhile { rule.periodStart(it) <= due }
            .lastOrNull { due < rule.periodEnd(it) }
            ?.toString()
    }

    /**
     * Le jour N d'une règle « tous les mois, le N » ([RecurrenceMigration.dayOfMonthRule]), `null` pour toute autre règle : la
     * suppression d'une de ses occurrences garde les mots d'avant la 4.8 (« ce mois seulement », R12, issue #282).
     */
    fun monthlyDay(rule: RepeatRule?): Int? =
        rule?.dayOfMonth?.takeIf { rule.canonical() == RecurrenceMigration.dayOfMonthRule(it).canonical() }

    /** Les membres de la série à date fixe de [task] (elle comprise) ; vide si elle n'en est pas un (R12, issue #282). */
    fun calendarSeriesOf(tasks: List<Task>, task: Task): List<Task> {
        if (RecurrenceMigration.taskRule(task, GRID_ORIGIN)?.trigger != RepeatTrigger.FIXED_DATE) return emptyList()
        val all = fixedView(tasks)
        val series = all.firstOrNull { it.id == task.id }?.let { it.seriesId ?: it.id } ?: (task.seriesId ?: task.id)
        return fixedSeries(all)[series].orEmpty()
    }

    /**
     * Sous-tâches à créer sous [occurrence], nouvelle occurrence d'une série à date fixe (R11, issue #282) : les enfants de la
     * plus récente occurrence de la série qui en a, recopiés (titre, description, priorité, points, type, durée, projet),
     * identifiant 0, mère à poser par le dépôt, sans récurrence, échéance et jour de l'occurrence. Vide si aucune n'en avait.
     */
    fun calendarSubtasks(tasks: List<Task>, occurrence: Task, now: Instant): List<Task> {
        val members = fixedSeries(fixedView(tasks))[occurrence.seriesId ?: occurrence.id].orEmpty()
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

    /**
     * Occurrences des créneaux récurrents sur `[rangeStart, rangeEnd]` (R17-R19) : le créneau stocké est le modèle (date
     * d'origine, heures), ses dates sont celles de sa règle, jamais avant son origine. Les occurrences gardent l'identifiant du
     * modèle. [holidays] : les jours ouvrés sautent aussi les fériés (issue #109), « le N » recule au jour ouvré précédent ;
     * vide par défaut, les fichiers d'or n'en ont pas. [exceptions] (issue #110) : une occurrence sautée disparaît, une
     * occurrence remplacée prend le titre et les heures de son exception ; vide par défaut.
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
            val rule = RecurrenceMigration.blockRule(tpl) ?: continue
            for (day in rule.dates(tpl.start.date, maxOf(rangeStart, tpl.start.date), rangeEnd, holidays)) {
                val exception = byDay[tpl.id to day]
                if (exception?.skipped != true) out += occurrence(tpl, day, exception)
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
        if (day < tpl.start.date) return false
        return RecurrenceMigration.blockRule(tpl)?.dates(tpl.start.date, day, day, holidays)?.isNotEmpty() == true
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
