package com.skohscripts.kairos.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.skohscripts.kairos.core.engine.Recurrence
import com.skohscripts.kairos.core.engine.RecurrenceMigration
import com.skohscripts.kairos.core.model.BlockRecurrence
import com.skohscripts.kairos.core.model.KairosSnapshot
import com.skohscripts.kairos.core.model.RecurrenceSettings
import com.skohscripts.kairos.core.model.RepeatRule
import com.skohscripts.kairos.core.model.RepeatUnit
import com.skohscripts.kairos.core.model.Settings
import com.skohscripts.kairos.core.model.Task
import com.skohscripts.kairos.core.model.TaskRecurrence
import com.skohscripts.kairos.core.model.TimeBlock
import com.skohscripts.kairos.core.model.repeatRule
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Le moteur unique dans le dépôt (docs/spec/recurrence.md R26-R30, issue #337) : une base, un import ou une synchronisation
 * d'avant la 4.8 sont réécrits comme leurs règles, sans changer une date ni `updatedAt` ; l'export reste celui d'avant la 4.8.
 * Aujourd'hui le mercredi 2 décembre 2026.
 */
class RecurrenceMigrationRepositoryTest {
    private val now = Instant.parse("2026-12-02T08:00:00Z")
    private val today = LocalDate(2026, 12, 2)
    private val t0 = Instant.parse("2026-08-01T00:00:00Z")
    private val clock = object : Clock {
        override fun now() = now
    }

    private suspend fun open(file: File? = null, posed: () -> KairosSnapshot = { KairosSnapshot() }) = KairosRepository.open(
        KairosStore.open(JdbcSqliteDriver(if (file == null) JdbcSqliteDriver.IN_MEMORY else "jdbc:sqlite:${file.path}")),
        posed, clock, timeZone = TimeZone.UTC,
    )

    /** Une base d'avant la 4.8, telle que l'enregistraient ses fiches (ancres explicites, mois `AAAA-MM`). */
    private val legacy = KairosSnapshot(
        tasks = listOf(
            Task(1, "Point hebdo", recurrence = TaskRecurrence.WEEKLY, recurrenceDayOfWeek = 3, deadline = LocalDate(2026, 12, 3), createdAt = t0, updatedAt = t0),
            Task(2, "Note de frais", recurrence = TaskRecurrence.MONTHLY_ON_DAY, recurrenceDayOfMonth = 14, recurrencePeriod = "2026-09",
                deadline = LocalDate(2026, 9, 14), createdAt = t0, updatedAt = t0),
            Task(3, "Note de frais", recurrence = TaskRecurrence.MONTHLY_ON_DAY, recurrenceDayOfMonth = 14, recurrencePeriod = "2026-11",
                deadline = LocalDate(2026, 11, 13), createdAt = t0, updatedAt = t0),
            Task(4, "Loyer", recurrence = TaskRecurrence.MONTHLY, recurrenceDayOfMonth = 31, deadline = LocalDate(2026, 11, 30), createdAt = t0, updatedAt = t0),
            Task(5, "Arroser", recurrence = TaskRecurrence.DAILY, deadline = LocalDate(2026, 12, 2), createdAt = t0, updatedAt = t0),
        ),
        timeBlocks = listOf(
            // Dans l'ordre où la base les relit (par début).
            TimeBlock(2, "Focus", LocalDateTime(2026, 10, 2, 9, 0), LocalDateTime(2026, 10, 2, 11, 0), recurrence = BlockRecurrence.WEEKDAYS, createdAt = t0),
            TimeBlock(1, "Comité", LocalDateTime(2026, 11, 17, 9, 0), LocalDateTime(2026, 11, 17, 10, 0), recurrence = BlockRecurrence.MONTHLY_WEEKDAY, createdAt = t0),
        ),
        settings = Settings(holidaysFr = false, recurrence = RecurrenceSettings(mapOf("14|Note de frais" to "2026-10"))),
    )

    private fun sql(file: File, vararg statements: String) =
        java.sql.DriverManager.getConnection("jdbc:sqlite:${file.path}").use { c -> c.createStatement().use { st -> statements.forEach { st.execute(it) } } }

    private fun stored(file: File, query: String): List<String> =
        java.sql.DriverManager.getConnection("jdbc:sqlite:${file.path}").use { c ->
            c.createStatement().use { st -> st.executeQuery(query).use { rs -> buildList { while (rs.next()) add(rs.getString(1)) } } }
        }

    /** La base [legacy] écrite telle qu'une 4.7 l'a laissée : ses codes et ses colonnes d'ancre, directement en SQL. */
    private suspend fun legacyFile(): File {
        val file = Files.createTempFile("kairos-4-7", ".db").toFile().also { it.delete() }
        open(file).replaceAll(legacy)
        sql(
            file,
            "UPDATE task SET recurrence = 'weekly', recurrence_day_of_week = 3, recurrence_day_of_month = NULL WHERE id = 1",
            "UPDATE task SET recurrence = 'monthly_on_day', recurrence_day_of_month = 14, recurrence_period = '2026-09', series_id = NULL WHERE id = 2",
            "UPDATE task SET recurrence = 'monthly_on_day', recurrence_day_of_month = 14, recurrence_period = '2026-11', series_id = NULL WHERE id = 3",
            "UPDATE task SET recurrence = 'monthly', recurrence_day_of_month = 31 WHERE id = 4",
            "UPDATE task SET recurrence = 'daily' WHERE id = 5",
            "UPDATE time_block SET recurrence = 'monthly_weekday' WHERE id = 1",
            "UPDATE time_block SET recurrence = 'weekdays' WHERE id = 2",
            "UPDATE settings SET json = '{\"holidaysFr\":false,\"recurrence\":{\"skipIgnored\":{\"14|Note de frais\":\"2026-10\"}}}'",
        )
        assertEquals(listOf("weekly", "monthly_on_day", "monthly_on_day", "monthly", "daily"), stored(file, "SELECT recurrence FROM task ORDER BY id"))
        return file
    }

    /** recurrence R26: a pre-4.8 database is rewritten at launch, every series as its rule, without changing a date or `updatedAt`. */
    @Test
    fun aLegacyDatabaseIsRewrittenAtLaunchWithoutChangingItsDates() = runTest {
        val file = legacyFile()
        val r = open(file)
        val tasks = r.snapshot.value.tasks
        assertTrue(tasks.all { it.recurrence == TaskRecurrence.CUSTOM && it.recurrenceDayOfMonth == null && it.recurrenceDayOfWeek == null })
        assertTrue(stored(file, "SELECT recurrence FROM task").all { it.startsWith(RepeatRule.PREFIX) })
        assertTrue(stored(file, "SELECT recurrence FROM time_block").all { it.startsWith(RepeatRule.PREFIX) })
        assertEquals(legacy.tasks.map { it.deadline to it.updatedAt }, tasks.map { it.deadline to it.updatedAt })
        assertEquals(listOf("2026-09-14", "2026-11-14"), tasks.filter { it.title == "Note de frais" }.map { it.recurrencePeriod })
        assertEquals(listOf(2L, 2L), tasks.filter { it.title == "Note de frais" }.map { it.seriesId ?: it.id })
        val key = Recurrence.seriesKey(RecurrenceMigration.dayOfMonthRule(14), "Note de frais")
        assertEquals(mapOf(key to "2026-10-14"), r.snapshot.value.settings.recurrence?.skipIgnored)
        // Mêmes dates qu'avant : l'occurrence de décembre, l'avis des mois sautés, les créneaux, l'occurrence suivante.
        val holidays = emptySet<LocalDate>()
        assertEquals(
            Recurrence.calendarOccurrences(legacy.tasks, today, holidays, now, legacy.settings.recurrence!!.skipIgnored).map { it.deadline },
            Recurrence.calendarOccurrences(tasks, today, holidays, now, r.snapshot.value.settings.recurrence!!.skipIgnored).map { it.deadline },
        )
        assertEquals(
            Recurrence.skippedSeries(legacy.tasks, today, legacy.settings.recurrence!!.skipIgnored).map { it.dates },
            Recurrence.skippedSeries(tasks, today, r.snapshot.value.settings.recurrence!!.skipIgnored).map { it.dates },
        )
        val from = LocalDate(2026, 11, 1)
        val to = LocalDate(2027, 12, 31)
        assertEquals(
            Recurrence.expandRecurringBlocks(legacy.timeBlocks, from, to).map { it.id to it.start }.sortedWith(compareBy({ it.second }, { it.first })),
            Recurrence.expandRecurringBlocks(r.snapshot.value.timeBlocks, from, to).map { it.id to it.start }.sortedWith(compareBy({ it.second }, { it.first })),
        )
        for (old in legacy.tasks.filter { it.recurrence != TaskRecurrence.MONTHLY_ON_DAY }) {
            assertEquals(
                Recurrence.nextOccurrence(old, today, emptyList(), now)?.deadline,
                Recurrence.nextOccurrence(tasks.single { it.id == old.id }, today, emptyList(), now)?.deadline,
                old.title,
            )
        }
        // Rouvrir ne réécrit plus rien.
        assertEquals(r.snapshot.value.tasks, open(file).snapshot.value.tasks)
        file.delete()
    }

    /** recurrence R26: a pre-4.8 import and a merge from a pre-4.8 device are rewritten as their rules too. */
    @Test
    fun aLegacyImportAndALegacySyncAreRewrittenToo() = runTest {
        val imported = open()
        imported.replaceAll(ExportCodec.decode(ExportCodec.encode(legacy, "4.7.0", now)))
        assertTrue(imported.snapshot.value.tasks.all { it.recurrence == TaskRecurrence.CUSTOM })
        assertTrue(imported.snapshot.value.timeBlocks.all { it.recurrence == BlockRecurrence.CUSTOM })
        // Un appareil en 4.7 : son fichier porte les anciens codes ; l'appareil en 4.8 les reçoit comme règles.
        val old = open()
        old.replaceAll(legacy)
        old.enableSync("4.7")
        val fresh = open()
        fresh.enableSync("4.8")
        assertIs<MergeResult.Applied>(fresh.merge(ExportCodec.decodeSynced(ExportCodec.encode(old.snapshot.value, "4.7.0", now, old.sync.value))) { true })
        val received = fresh.snapshot.value.tasks
        assertEquals(legacy.tasks.map { it.title }.toSet(), received.map { it.title }.toSet())
        assertTrue(received.all { it.recurrence == TaskRecurrence.CUSTOM && it.repeatRule != null })
        assertTrue(fresh.snapshot.value.timeBlocks.all { it.recurrence == BlockRecurrence.CUSTOM })
    }

    /** recurrence R26: a pre-4.8 code received from a sheet (an older client, the coach) is stored as its rule. */
    @Test
    fun aLegacyMenuChoiceIsStoredAsItsRule() = runTest {
        val r = open()
        val id = r.createTask("Revue")!!
        r.updateTask(id, TaskEdit("Revue", deadline = LocalDate(2026, 12, 3), recurrence = TaskRecurrence.WEEKLY, pinDay = today))
        val task = r.snapshot.value.tasks.single()
        assertEquals(TaskRecurrence.CUSTOM, task.recurrence)
        assertEquals(RepeatRule(RepeatUnit.WEEKS, weekdays = setOf(3)), task.repeatRule)
        r.createBlock(BlockEdit("Focus", LocalDateTime(2026, 12, 2, 9, 0), LocalDateTime(2026, 12, 2, 11, 0), recurrence = BlockRecurrence.WEEKDAYS))
        val block = r.snapshot.value.timeBlocks.single()
        assertEquals(BlockRecurrence.CUSTOM, block.recurrence)
        assertEquals(RepeatUnit.DAYS to true, block.repeatRule!!.unit to block.repeatRule!!.workdaysOnly)
    }

    /** recurrence R29, R30: once rewritten, a pre-4.8 database exports byte for byte the file it exported before. */
    @Test
    fun aLegacyDatabaseExportsByteIdenticallyAfterTheMigration() = runTest {
        val file = legacyFile()
        val r = open(file)
        assertTrue(r.snapshot.value.tasks.all { it.recurrence == TaskRecurrence.CUSTOM })
        // Les « le N du mois » d'une série partagent désormais un `seriesId` : la seule différence, retirée de la comparaison.
        val exported = ExportCodec.decode(ExportCodec.encode(r.snapshot.value, "4.8.0", now))
        val unseries = { s: KairosSnapshot -> s.copy(tasks = s.tasks.map { it.copy(seriesId = null) }) }
        assertEquals(
            ExportCodec.encode(unseries(legacy), "4.8.0", now),
            ExportCodec.encode(unseries(exported), "4.8.0", now),
        )
        file.delete()
    }
}
