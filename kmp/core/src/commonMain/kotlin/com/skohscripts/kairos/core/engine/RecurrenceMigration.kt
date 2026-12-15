package com.skohscripts.kairos.core.engine

import com.skohscripts.kairos.core.model.BlockRecurrence
import com.skohscripts.kairos.core.model.KairosSnapshot
import com.skohscripts.kairos.core.model.RecurrenceSettings
import com.skohscripts.kairos.core.model.RepeatRule
import com.skohscripts.kairos.core.model.RepeatTrigger
import com.skohscripts.kairos.core.model.RepeatUnit
import com.skohscripts.kairos.core.model.Settings
import com.skohscripts.kairos.core.model.Task
import com.skohscripts.kairos.core.model.TaskRecurrence
import com.skohscripts.kairos.core.model.TimeBlock
import com.skohscripts.kairos.core.model.repeatRule
import kotlinx.datetime.LocalDate

/**
 * Le moteur unique (docs/spec/recurrence.md § Design, issue #337) : la règle ([RepeatRule]) de toute tâche et de tout créneau,
 * la réécriture des codes d'avant la 4.8 en règle (au lancement, après un import ou une synchronisation, et pour un choix du
 * menu, sans changer une date ni `updatedAt`), et la vue d'avant la 4.8 qu'écrivent l'export et la synchronisation pour
 * qu'un appareil en 4.7 lise encore chaque série qui a un code. Pur : la date du jour est un paramètre.
 */
object RecurrenceMigration {
    /**
     * La règle d'une tâche : son texte, ou celle de son code d'avant la 4.8 (tableau de la spec, § Business rules) ; `null` sans
     * règle. Ancre d'une hebdomadaire : `recurrenceDayOfWeek`, sinon le jour de l'échéance, sinon celui de [today] ; `null`
     * laisse les jours de semaine vides (le jour de l'origine du calcul, comme avant la 4.8 : `Habits.expected` seulement).
     * Ancre d'une mensuelle : `recurrenceDayOfMonth`, sinon le jour de l'échéance, sinon celui de [today]. Une « le N du mois »
     * sans jour n'était pas une série : pas de règle.
     */
    fun taskRule(task: Task, today: LocalDate?): RepeatRule? = when (task.recurrence) {
        TaskRecurrence.NONE -> null
        TaskRecurrence.CUSTOM -> task.repeatRule
        TaskRecurrence.DAILY -> RepeatRule(RepeatUnit.DAYS)
        TaskRecurrence.WEEKDAYS -> RepeatRule(RepeatUnit.DAYS, workdaysOnly = true)
        TaskRecurrence.WEEKLY -> RepeatRule(
            RepeatUnit.WEEKS,
            weekdays = setOfNotNull(task.recurrenceDayOfWeek?.takeIf { it in 0..6 } ?: (task.deadline ?: today)?.let(Workdays::weekday)),
        )
        TaskRecurrence.MONTHLY -> RepeatRule(
            RepeatUnit.MONTHS,
            dayOfMonth = (task.recurrenceDayOfMonth?.takeIf { it in 1..31 } ?: (task.deadline ?: today)?.day ?: 1),
            moveBack = false,
        )
        TaskRecurrence.MONTHLY_ON_DAY -> task.recurrenceDayOfMonth?.takeIf { it in 1..31 }?.let(::dayOfMonthRule)
    }

    /** La règle « le N du mois » d'avant la 4.8 : tous les mois, le N, reculé au jour ouvré d'avant, à date fixe. */
    fun dayOfMonthRule(day: Int): RepeatRule = RepeatRule(RepeatUnit.MONTHS, dayOfMonth = day, trigger = RepeatTrigger.FIXED_DATE)

    /** La règle d'un créneau (toujours à date fixe) : son texte, ou celle de son code, ancrée sur son origine. */
    fun blockRule(block: TimeBlock): RepeatRule? {
        val origin = block.start.date
        return when (block.recurrence) {
            BlockRecurrence.NONE -> null
            BlockRecurrence.CUSTOM -> block.repeatRule
            // Forme canonique : les ancres que l'unité n'utilise pas ne s'écrivent pas.
            else -> RepeatRule.ofBlock(block.recurrence, origin)?.canonical()
        }
    }

    // --- Réécriture ---------------------------------------------------------------------------------------------------

    /** Une tâche a-t-elle encore un code d’avant la 4.8 ? */
    fun isLegacy(task: Task): Boolean = task.recurrence != TaskRecurrence.NONE && task.recurrence != TaskRecurrence.CUSTOM

    fun isLegacy(block: TimeBlock): Boolean = block.recurrence != BlockRecurrence.NONE && block.recurrence != BlockRecurrence.CUSTOM

    /**
     * Une tâche réécrite seule : [TaskRecurrence.CUSTOM] et le texte de sa règle (sans date de départ : la grille d'une règle
     * d'intervalle 1 n'en dépend pas), colonnes d'ancre vidées, période `AAAA-MM` → date nominale du mois. `updatedAt` inchangé.
     * Sans règle (« le N du mois » sans jour) : aucune récurrence.
     */
    fun migrateTask(task: Task, today: LocalDate): Task {
        if (!isLegacy(task)) return task
        val rule = taskRule(task, today)
            ?: return task.copy(recurrence = TaskRecurrence.NONE, recurrenceRule = "", recurrenceDayOfMonth = null, recurrenceDayOfWeek = null)
        return task.copy(
            recurrence = TaskRecurrence.CUSTOM,
            recurrenceRule = rule.encode(),
            recurrenceDayOfMonth = null,
            recurrenceDayOfWeek = null,
            recurrencePeriod = nominalOfPeriod(task.recurrencePeriod, rule),
        )
    }

    /** Un créneau réécrit : [BlockRecurrence.CUSTOM] et le texte de sa règle. */
    fun migrateBlock(block: TimeBlock): TimeBlock {
        if (!isLegacy(block)) return block
        val rule = blockRule(block) ?: return block.copy(recurrence = BlockRecurrence.NONE, recurrenceRule = "")
        return block.copy(recurrence = BlockRecurrence.CUSTOM, recurrenceRule = rule.encode())
    }

    /**
     * Les tâches réécrites. Les « le N du mois » d'un même titre, jour et espace forment **une** série (c'était la clé de série
     * avant la 4.8) : elles rejoignent la série personnalisée à date fixe de même titre, espace et règle s'il y en a une
     * (synchronisation venue d'un appareil en 4.7), sinon la plus ancienne d'entre elles (`seriesId`). Rend la même liste si
     * rien n'est à réécrire.
     */
    fun migrateTasks(tasks: List<Task>, today: LocalDate): List<Task> {
        if (tasks.none(::isLegacy)) return tasks
        val target = HashMap<Long, Long>()
        val legacySeries = tasks.filter { it.recurrence == TaskRecurrence.MONTHLY_ON_DAY && it.recurrenceDayOfMonth?.let { d -> d in 1..31 } == true }
            .groupBy { Triple(it.title, it.recurrenceDayOfMonth!!, it.space) }
        for ((key, members) in legacySeries) {
            val rule = dayOfMonthRule(key.second).canonical()
            val existing = tasks.filter {
                it.recurrence == TaskRecurrence.CUSTOM && it.title == key.first && it.space == key.third && it.repeatRule?.canonical() == rule
            }
            val series = (existing.ifEmpty { members }).minOf { it.seriesId ?: it.id }
            members.forEach { target[it.id] = series }
        }
        return tasks.map { t ->
            val migrated = migrateTask(t, today)
            val series = target[t.id]
            if (series == null || t.origin != null || series == t.id) migrated else migrated.copy(seriesId = series)
        }
    }

    /**
     * Les filigranes réécrits : `N|titre` (« le N du mois ») → clé de série partagée ([Recurrence.seriesKey]) et mois `AAAA-MM`
     * → date nominale ; `rule:<id>` (4.8.0-beta.1, identifiant local) → clé de la série trouvée dans [tasks], écarté sinon.
     * Deux filigranes qui tombent sur la même clé gardent le plus tardif. Rend la même table si rien n'est à réécrire.
     */
    fun migrateWatermarks(watermarks: Map<String, String>, tasks: List<Task>): Map<String, String> {
        if (watermarks.keys.none { DAY_KEY.matches(it) || BETA_KEY.matches(it) }) return watermarks
        val out = LinkedHashMap<String, String>()
        fun put(key: String, value: String) { out[key] = maxOf(value, out[key].orEmpty()) }
        for ((key, value) in watermarks) {
            val day = DAY_KEY.matchEntire(key)
            val beta = BETA_KEY.matchEntire(key)
            when {
                day != null -> {
                    val rule = dayOfMonthRule(day.groupValues[1].toInt())
                    put(Recurrence.seriesKey(rule, day.groupValues[2]), nominalOfPeriod(value, rule))
                }
                beta != null -> {
                    val id = beta.groupValues[1].toLong()
                    val rep = tasks.filter { (it.seriesId ?: it.id) == id && it.repeatRule != null }.maxByOrNull { it.id } ?: continue
                    put(Recurrence.seriesKey(rep.repeatRule!!, rep.title), value)
                }
                else -> put(key, value)
            }
        }
        return out
    }

    /** L'instantané réécrit (tâches, créneaux, filigranes) ; le même instantané si rien n'est à réécrire. */
    fun migrate(snapshot: KairosSnapshot, today: LocalDate): KairosSnapshot {
        val tasks = migrateTasks(snapshot.tasks, today)
        val blocks = if (snapshot.timeBlocks.none(::isLegacy)) snapshot.timeBlocks else snapshot.timeBlocks.map(::migrateBlock)
        val watermarks = snapshot.settings.recurrence?.skipIgnored.orEmpty()
        val newWatermarks = migrateWatermarks(watermarks, tasks)
        if (tasks === snapshot.tasks && blocks === snapshot.timeBlocks && newWatermarks === watermarks) return snapshot
        return snapshot.copy(tasks = tasks, timeBlocks = blocks, settings = withWatermarks(snapshot.settings, newWatermarks))
    }

    // --- Vue d'avant la 4.8 -------------------------------------------------------------------------------------------

    /**
     * La tâche telle qu'un appareil d'avant la 4.8 la lit : le code de sa règle quand elle en a un (tableau de la spec), ses
     * colonnes d'ancre et sa période `AAAA-MM` ; inchangée sinon (texte `rrule:`). Reconnue sur la forme de la règle : intervalle
     * 1, sans fin, et le déclencheur du code.
     */
    fun legacyTask(task: Task): Task {
        if (task.recurrence != TaskRecurrence.CUSTOM) return task
        val r = task.repeatRule ?: return task
        if (r.interval != 1 || r.count != null || r.until != null) return task
        val after = r.trigger == RepeatTrigger.AFTER_DONE
        fun legacy(code: TaskRecurrence, day: Int? = null, weekday: Int? = null, period: String = "") =
            task.copy(recurrence = code, recurrenceRule = "", recurrenceDayOfMonth = day, recurrenceDayOfWeek = weekday, recurrencePeriod = period)
        return when {
            r.unit == RepeatUnit.DAYS && after -> legacy(if (r.workdaysOnly) TaskRecurrence.WEEKDAYS else TaskRecurrence.DAILY)
            r.unit == RepeatUnit.WEEKS && after && r.weekdays.size == 1 -> legacy(TaskRecurrence.WEEKLY, weekday = r.weekdays.single())
            r.unit == RepeatUnit.MONTHS && !r.byRank && after && !r.moveBack -> legacy(TaskRecurrence.MONTHLY, day = r.dayOfMonth)
            r.unit == RepeatUnit.MONTHS && !r.byRank && !after && r.moveBack ->
                legacy(TaskRecurrence.MONTHLY_ON_DAY, day = r.dayOfMonth, period = monthOfNominal(task.recurrencePeriod))
            else -> task
        }
    }

    /** Le créneau tel qu'un appareil d'avant la 4.8 le lit : le code de sa règle quand elle en a un, rapportée à son origine. */
    fun legacyBlock(block: TimeBlock): TimeBlock {
        if (block.recurrence != BlockRecurrence.CUSTOM) return block
        val r = block.repeatRule ?: return block
        if (r.interval != 1 || r.count != null || r.until != null) return block
        val origin = block.start.date
        val code = when {
            r.unit == RepeatUnit.DAYS -> if (r.workdaysOnly) BlockRecurrence.WEEKDAYS else BlockRecurrence.DAILY
            r.unit == RepeatUnit.WEEKS && r.weekdays == setOf(Workdays.weekday(origin)) -> BlockRecurrence.WEEKLY
            r.unit == RepeatUnit.MONTHS && !r.byRank && r.moveBack && r.dayOfMonth == origin.day -> BlockRecurrence.MONTHLY_DAY
            r.unit == RepeatUnit.MONTHS && r.byRank && r.rank == Recurrence.weekdayRank(origin) && r.rankWeekday == Workdays.weekday(origin) ->
                BlockRecurrence.MONTHLY_WEEKDAY
            else -> return block
        }
        return block.copy(recurrence = code, recurrenceRule = "")
    }

    /** Les filigranes d'avant la 4.8 : la clé d'une série « le N du mois » redevient `N|titre`, sa valeur le mois `AAAA-MM`. */
    fun legacyWatermarks(watermarks: Map<String, String>): Map<String, String> {
        if (watermarks.isEmpty()) return watermarks
        val out = LinkedHashMap<String, String>()
        for ((key, value) in watermarks) {
            val m = SERIES_KEY.matchEntire(key)
            val rule = m?.let { RepeatRule.decode(RepeatRule.PREFIX + it.groupValues[1]) }
            if (rule != null && rule.canonical() == dayOfMonthRule(rule.dayOfMonth).canonical()) {
                val legacyKey = "${rule.dayOfMonth}|${m.groupValues[2]}"
                out[legacyKey] = maxOf(monthOfNominal(value), out[legacyKey].orEmpty())
            } else {
                out[key] = maxOf(value, out[key].orEmpty())
            }
        }
        return out
    }

    /** Réglages vus d'avant la 4.8 (filigranes). */
    fun legacySettings(settings: Settings): Settings {
        val watermarks = settings.recurrence?.skipIgnored ?: return settings
        val legacy = legacyWatermarks(watermarks)
        return if (legacy == watermarks) settings else withWatermarks(settings, legacy)
    }

    /** L'instantané vu d'avant la 4.8 : ce qu'écrivent l'export et la synchronisation. */
    fun legacyView(snapshot: KairosSnapshot): KairosSnapshot = snapshot.copy(
        tasks = snapshot.tasks.map(::legacyTask),
        timeBlocks = snapshot.timeBlocks.map(::legacyBlock),
        settings = legacySettings(snapshot.settings),
    )

    // --- Outils -------------------------------------------------------------------------------------------------------

    /** `AAAA-MM` → la date nominale de la règle mensuelle dans ce mois ; toute autre valeur (déjà une date, vide) inchangée. */
    private fun nominalOfPeriod(period: String, rule: RepeatRule): String {
        val m = MONTH.matchEntire(period) ?: return period
        val year = m.groupValues[1].toInt()
        val month = m.groupValues[2].toInt()
        if (month !in 1..12) return period
        return LocalDate(year, month, minOf(rule.dayOfMonth, Recurrence.daysInMonth(year, month))).toString()
    }

    /** Date nominale `AAAA-MM-JJ` → son mois `AAAA-MM` ; toute autre valeur inchangée. */
    private fun monthOfNominal(key: String): String = if (DATE.matches(key)) key.take(7) else key

    private fun withWatermarks(settings: Settings, watermarks: Map<String, String>): Settings =
        settings.copy(recurrence = if (watermarks.isEmpty()) null else RecurrenceSettings(watermarks))

    private val DAY_KEY = Regex("^(\\d{1,2})\\|(.*)$", RegexOption.DOT_MATCHES_ALL)
    private val BETA_KEY = Regex("^rule:(\\d+)$")
    private val SERIES_KEY = Regex("^rule:([^|]*)\\|(.*)$", RegexOption.DOT_MATCHES_ALL)
    private val MONTH = Regex("^(\\d{4})-(\\d{2})$")
    private val DATE = Regex("^\\d{4}-\\d{2}-\\d{2}$")
}
