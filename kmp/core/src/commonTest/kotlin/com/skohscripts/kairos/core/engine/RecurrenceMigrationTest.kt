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
import com.skohscripts.kairos.core.model.TaskSpace
import com.skohscripts.kairos.core.model.TimeBlock
import com.skohscripts.kairos.core.model.repeatRule
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.atTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.time.Instant

/** Le moteur unique : réécriture des codes d'avant la 4.8 et vue d'avant la 4.8 (docs/spec/recurrence.md R25-R30, issue #337). */
class RecurrenceMigrationTest {
    private val today = LocalDate(2026, 12, 15)
    private val created = Instant.parse("2026-01-05T08:00:00Z")
    private val edited = Instant.parse("2026-11-20T10:00:00Z")

    private fun task(
        id: Long,
        code: TaskRecurrence,
        deadline: LocalDate? = LocalDate(2026, 12, 3),
        dayOfWeek: Int? = null,
        dayOfMonth: Int? = null,
        period: String = "",
        title: String = "Note de frais",
        space: TaskSpace = TaskSpace.PERSONAL,
    ) = Task(
        id, title, recurrence = code, deadline = deadline, recurrenceDayOfWeek = dayOfWeek, recurrenceDayOfMonth = dayOfMonth,
        recurrencePeriod = period, space = space, createdAt = created, updatedAt = edited,
    )

    private fun block(code: BlockRecurrence, origin: LocalDate = LocalDate(2026, 11, 17)) =
        TimeBlock(1, "Comité", origin.atTime(LocalTime(9, 0)), origin.atTime(LocalTime(10, 0)), recurrence = code, createdAt = created)

    /** recurrence R26: every pre-4.8 task and slot is rewritten as its rule, anchors cleared, month periods as nominal dates. */
    @Test
    fun every_legacy_task_and_slot_becomes_its_rule() {
        val expected = mapOf(
            task(1, TaskRecurrence.DAILY) to RepeatRule(RepeatUnit.DAYS),
            task(2, TaskRecurrence.WEEKDAYS) to RepeatRule(RepeatUnit.DAYS, workdaysOnly = true),
            // Ancre stockée, sinon le jour de l'échéance (jeudi 3 décembre 2026).
            task(3, TaskRecurrence.WEEKLY, dayOfWeek = 1) to RepeatRule(RepeatUnit.WEEKS, weekdays = setOf(1)),
            task(4, TaskRecurrence.WEEKLY) to RepeatRule(RepeatUnit.WEEKS, weekdays = setOf(3)),
            task(5, TaskRecurrence.MONTHLY, dayOfMonth = 31) to RepeatRule(RepeatUnit.MONTHS, dayOfMonth = 31, moveBack = false),
            task(6, TaskRecurrence.MONTHLY) to RepeatRule(RepeatUnit.MONTHS, dayOfMonth = 3, moveBack = false),
            task(7, TaskRecurrence.MONTHLY_ON_DAY, dayOfMonth = 14) to RecurrenceMigration.dayOfMonthRule(14),
        )
        for ((legacy, rule) in expected) {
            val migrated = RecurrenceMigration.migrateTask(legacy, today)
            assertEquals(TaskRecurrence.CUSTOM, migrated.recurrence, "${legacy.recurrence}")
            assertEquals(rule.canonical(), migrated.repeatRule!!.canonical(), "${legacy.recurrence}")
            assertEquals(null to null, migrated.recurrenceDayOfMonth to migrated.recurrenceDayOfWeek)
            assertEquals(legacy.deadline, migrated.deadline)
            assertEquals(edited, migrated.updatedAt)
        }
        // Sans échéance, l'ancre est le jour de la migration (mardi 15 décembre).
        assertEquals(setOf(1), RecurrenceMigration.migrateTask(task(8, TaskRecurrence.WEEKLY, deadline = null), today).repeatRule!!.weekdays)
        // Mois `AAAA-MM` → date nominale, bornée à la fin du mois.
        assertEquals("2026-07-14", RecurrenceMigration.migrateTask(task(9, TaskRecurrence.MONTHLY_ON_DAY, dayOfMonth = 14, period = "2026-07"), today).recurrencePeriod)
        assertEquals("2027-02-28", RecurrenceMigration.migrateTask(task(9, TaskRecurrence.MONTHLY_ON_DAY, dayOfMonth = 31, period = "2027-02"), today).recurrencePeriod)
        // Une « le N du mois » sans jour n'était pas une série : plus de récurrence.
        val orphan = RecurrenceMigration.migrateTask(task(10, TaskRecurrence.MONTHLY_ON_DAY), today)
        assertEquals(TaskRecurrence.NONE to "", orphan.recurrence to orphan.recurrenceRule)
        // Chaque créneau : sa règle, ancrée sur son origine (mardi 17 novembre 2026, 3e mardi).
        val origin = LocalDate(2026, 11, 17)
        val slots = mapOf(
            BlockRecurrence.DAILY to RepeatRule(RepeatUnit.DAYS),
            BlockRecurrence.WEEKDAYS to RepeatRule(RepeatUnit.DAYS, workdaysOnly = true),
            BlockRecurrence.WEEKLY to RepeatRule(RepeatUnit.WEEKS, weekdays = setOf(1)),
            BlockRecurrence.MONTHLY_DAY to RepeatRule(RepeatUnit.MONTHS, dayOfMonth = 17),
            BlockRecurrence.MONTHLY_WEEKDAY to RepeatRule(RepeatUnit.MONTHS, byRank = true, rank = 3, rankWeekday = 1),
        )
        for ((code, rule) in slots) {
            val migrated = RecurrenceMigration.migrateBlock(block(code, origin))
            assertEquals(BlockRecurrence.CUSTOM, migrated.recurrence, "$code")
            assertEquals(rule.copy(trigger = RepeatTrigger.FIXED_DATE).canonical(), migrated.repeatRule!!.copy(trigger = RepeatTrigger.FIXED_DATE).canonical(), "$code")
        }
    }

    /** recurrence R26: the rewrite is idempotent, keeps `updatedAt` and changes no computed date. */
    @Test
    fun migration_is_idempotent_and_keeps_updated_at() {
        val tasks = listOf(
            task(1, TaskRecurrence.MONTHLY_ON_DAY, dayOfMonth = 14, period = "2026-11", deadline = LocalDate(2026, 11, 13)),
            task(2, TaskRecurrence.WEEKLY, title = "Revue"),
            task(3, TaskRecurrence.NONE, title = "Ponctuelle"),
        )
        val snapshot = KairosSnapshot(
            tasks = tasks,
            timeBlocks = listOf(block(BlockRecurrence.MONTHLY_WEEKDAY)),
            settings = Settings(recurrence = RecurrenceSettings(mapOf("14|Note de frais" to "2026-10"))),
        )
        val once = RecurrenceMigration.migrate(snapshot, today)
        assertSame(once, RecurrenceMigration.migrate(once, today))
        assertEquals(tasks.map { it.updatedAt }, once.tasks.map { it.updatedAt })
        assertEquals(snapshot.tasks[2], once.tasks[2])
        // Mêmes occurrences avant et après : la série de décembre, l'avis des mois sautés, les créneaux.
        val holidays = setOf(LocalDate(2026, 12, 25))
        assertEquals(
            Recurrence.calendarOccurrences(snapshot.tasks, today, holidays, edited).map { it.deadline },
            Recurrence.calendarOccurrences(once.tasks, today, holidays, edited).map { it.deadline },
        )
        val from = LocalDate(2026, 11, 1)
        val to = LocalDate(2027, 12, 31)
        assertEquals(
            Recurrence.expandRecurringBlocks(snapshot.timeBlocks, from, to, holidays).map { it.start },
            Recurrence.expandRecurringBlocks(once.timeBlocks, from, to, holidays).map { it.start },
        )
        // Rien à réécrire : le même instantané.
        val clean = KairosSnapshot(tasks = listOf(tasks[2]))
        assertSame(clean, RecurrenceMigration.migrate(clean, today))
    }

    /** recurrence R26: the "day N" tasks of one title, day and space form one series, joined to an equivalent rule series. */
    @Test
    fun day_n_tasks_of_one_title_become_one_series() {
        val tasks = listOf(
            task(3, TaskRecurrence.MONTHLY_ON_DAY, dayOfMonth = 14, period = "2026-09"),
            task(5, TaskRecurrence.MONTHLY_ON_DAY, dayOfMonth = 14, period = "2026-10"),
            task(7, TaskRecurrence.MONTHLY_ON_DAY, dayOfMonth = 14, period = "2026-10", space = TaskSpace.TEAM),
            task(8, TaskRecurrence.MONTHLY_ON_DAY, dayOfMonth = 5, period = "2026-10"),
        )
        val migrated = RecurrenceMigration.migrateTasks(tasks, today).associateBy { it.id }
        assertEquals(listOf(3L, 3L), listOf(migrated.getValue(3).seriesId ?: 3, migrated.getValue(5).seriesId))
        // Un autre espace ou un autre jour : une autre série.
        assertEquals(7L, migrated.getValue(7).seriesId ?: 7)
        assertEquals(8L, migrated.getValue(8).seriesId ?: 8)
        // Une série de même règle déjà réécrite (synchronisée depuis un appareil en 4.8) : les anciennes la rejoignent.
        val rewritten = RecurrenceMigration.migrateTask(task(2, TaskRecurrence.MONTHLY_ON_DAY, dayOfMonth = 14, period = "2026-08"), today)
        val joined = RecurrenceMigration.migrateTasks(tasks + rewritten, today).associateBy { it.id }
        assertEquals(listOf(2L, 2L), listOf(joined.getValue(3).seriesId, joined.getValue(5).seriesId))
    }

    /** recurrence R16, R26: watermarks move to the shared series key, with nominal dates; beta keys follow their series. */
    @Test
    fun watermarks_become_shared_series_keys() {
        val weekly = RepeatRule(RepeatUnit.WEEKS, weekdays = setOf(1, 4), trigger = RepeatTrigger.FIXED_DATE)
        val custom = task(2, TaskRecurrence.CUSTOM, title = "Sport").copy(recurrenceRule = weekly.encode())
        val marks = RecurrenceMigration.migrateWatermarks(
            mapOf("14|Note de frais" to "2026-08", "rule:2" to "2026-12-22", "rule:99" to "2026-12-01"),
            listOf(custom),
        )
        assertEquals(
            mapOf(
                Recurrence.seriesKey(RecurrenceMigration.dayOfMonthRule(14), "Note de frais") to "2026-08-14",
                Recurrence.seriesKey(weekly, "Sport") to "2026-12-22",
            ),
            marks,
        )
        // Déjà réécrits : la même table.
        assertSame(marks, RecurrenceMigration.migrateWatermarks(marks, listOf(custom)))
    }

    /** recurrence R29: the pre-4.8 view gives each rule that has a code back its code, anchors and month period. */
    @Test
    fun the_legacy_view_gives_back_the_pre_4_8_fields() {
        val legacy = listOf(
            task(1, TaskRecurrence.DAILY),
            task(2, TaskRecurrence.WEEKDAYS),
            task(3, TaskRecurrence.WEEKLY, dayOfWeek = 1),
            task(4, TaskRecurrence.MONTHLY, dayOfMonth = 31),
            task(5, TaskRecurrence.MONTHLY_ON_DAY, dayOfMonth = 14, period = "2026-07"),
        )
        for (t in legacy) assertEquals(t, RecurrenceMigration.legacyTask(RecurrenceMigration.migrateTask(t, today)), "${t.recurrence}")
        for (code in BlockRecurrence.entries.filter { it != BlockRecurrence.NONE && it != BlockRecurrence.CUSTOM }) {
            assertEquals(block(code), RecurrenceMigration.legacyBlock(RecurrenceMigration.migrateBlock(block(code))), "$code")
        }
        // Une règle sans code (intervalle, fin, plusieurs jours, autre jour que l'origine) reste son texte.
        val everyTwoWeeks = task(6, TaskRecurrence.CUSTOM).copy(recurrenceRule = RepeatRule(RepeatUnit.WEEKS, interval = 2, weekdays = setOf(1)).encode())
        assertSame(everyTwoWeeks, RecurrenceMigration.legacyTask(everyTwoWeeks))
        val yearly = block(BlockRecurrence.CUSTOM).copy(recurrenceRule = RepeatRule.from(RepeatUnit.YEARS, LocalDate(2026, 11, 17), RepeatTrigger.FIXED_DATE).encode())
        assertSame(yearly, RecurrenceMigration.legacyBlock(yearly))
        // Filigranes : retour à « jour|titre » → mois.
        val marks = mapOf("14|Note de frais" to "2026-08")
        assertEquals(marks, RecurrenceMigration.legacyWatermarks(RecurrenceMigration.migrateWatermarks(marks, emptyList())))
        val snapshot = KairosSnapshot(tasks = legacy, timeBlocks = listOf(block(BlockRecurrence.WEEKLY)), settings = Settings(recurrence = RecurrenceSettings(marks)))
        assertEquals(snapshot, RecurrenceMigration.legacyView(RecurrenceMigration.migrate(snapshot, today)))
    }
}
