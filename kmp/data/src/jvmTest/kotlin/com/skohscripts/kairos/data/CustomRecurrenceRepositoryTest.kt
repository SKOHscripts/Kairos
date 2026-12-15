package com.skohscripts.kairos.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.skohscripts.kairos.core.model.BlockRecurrence
import com.skohscripts.kairos.core.model.KairosSnapshot
import com.skohscripts.kairos.core.model.Settings
import com.skohscripts.kairos.core.model.Task
import com.skohscripts.kairos.core.model.TaskRecurrence
import com.skohscripts.kairos.core.model.TaskStatus
import com.skohscripts.kairos.core.model.TimeBlock
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Règles personnalisées dans le dépôt (docs/spec/recurrence.md) : la colonne, l'export et la fiche portent le texte
 * `rrule:` ; une base d'avant la 4.8.0 s'exporte et se relit à l'identique. Aujourd'hui le mercredi 2 décembre 2026.
 */
class CustomRecurrenceRepositoryTest {
    private val now = Instant.parse("2026-12-02T08:00:00Z")
    private val today = LocalDate(2026, 12, 2)
    private val t0 = Instant.parse("2026-08-01T00:00:00Z")

    private suspend fun repo(snapshot: KairosSnapshot = KairosSnapshot(settings = Settings(holidaysFr = false))): KairosRepository =
        KairosRepository.open(KairosStore.open(JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)), { KairosSnapshot() }, object : Clock {
            override fun now() = now
        }, timeZone = TimeZone.UTC).also { it.replaceAll(snapshot) }

    private val legacy = KairosSnapshot(
        tasks = listOf(
            Task(1, "Point hebdo", recurrence = TaskRecurrence.WEEKLY, recurrenceDayOfWeek = 3, deadline = LocalDate(2026, 12, 3), createdAt = t0, updatedAt = t0),
            Task(2, "Loyer", recurrence = TaskRecurrence.MONTHLY_ON_DAY, recurrenceDayOfMonth = 5, recurrencePeriod = "2026-12",
                deadline = LocalDate(2026, 12, 4), createdAt = t0, updatedAt = t0),
            Task(3, "Arroser", recurrence = TaskRecurrence.DAILY, createdAt = t0, updatedAt = t0),
        ),
        timeBlocks = listOf(
            TimeBlock(1, "Focus", LocalDateTime(2026, 10, 2, 9, 0), LocalDateTime(2026, 10, 2, 11, 0), recurrence = BlockRecurrence.WEEKDAYS, createdAt = t0),
        ),
        settings = Settings(holidaysFr = false),
    )

    @Test
    fun aLegacyDatabaseExportsUnchanged() = runTest {
        val r = repo(legacy)
        val text = ExportCodec.encode(r.snapshot.value, "4.8.0", now)
        assertTrue("rrule:" !in text)
        val back = ExportCodec.decode(text)
        assertEquals(legacy.tasks.map { it.recurrence to it.recurrenceRule }, back.tasks.map { it.recurrence to it.recurrenceRule })
        assertEquals(text, ExportCodec.encode(repo(back).snapshot.value, "4.8.0", now))
    }

    /** recurrence R21: a sheet saved unchanged keeps its rule's text, its period key and its due date. */
    @Test
    fun savingAnUnchangedSheetKeepsItsRule() = runTest {
        val r = repo(legacy)
        val loyer = r.snapshot.value.tasks.single { it.id == 2L }
        r.updateTask(2, TaskEdit("Loyer", deadline = loyer.deadline, recurrence = TaskRecurrence.CUSTOM, recurrenceRule = loyer.recurrenceRule, pinDay = today))
        val saved = r.snapshot.value.tasks.single { it.id == 2L }
        assertEquals(
            listOf(TaskRecurrence.CUSTOM, loyer.recurrenceRule, "2026-12-05", LocalDate(2026, 12, 4)),
            listOf(saved.recurrence, saved.recurrenceRule, saved.recurrencePeriod, saved.deadline),
        )
    }

    @Test
    fun aCustomRuleIsSavedWithItsStartAndRoundTripsThroughTheExport() = runTest {
        val r = repo()
        val id = r.createTask("Sport")!!
        r.updateTask(id, TaskEdit("Sport", deadline = LocalDate(2026, 12, 4), recurrence = TaskRecurrence.CUSTOM,
            recurrenceRule = "rrule:FREQ=WEEKLY;INTERVAL=2;BYDAY=TU,FR", pinDay = today))
        val saved = r.snapshot.value.tasks.single()
        assertEquals(TaskRecurrence.CUSTOM, saved.recurrence)
        assertEquals("rrule:FREQ=WEEKLY;INTERVAL=2;BYDAY=TU,FR;X-KAIROS-FROM=20261204;X-KAIROS-TRIGGER=DONE", saved.recurrenceRule)
        // Après la fin : prochaine date de la grille après l'échéance, sans dérive.
        r.toggleDone(id)
        val next = r.snapshot.value.tasks.single { it.id != id }
        assertEquals(LocalDate(2026, 12, 15) to saved.recurrenceRule, next.deadline to next.recurrenceRule)
        val back = ExportCodec.decode(ExportCodec.encode(r.snapshot.value, "4.8.0", now))
        assertEquals(r.snapshot.value.tasks.map { it.recurrence to it.recurrenceRule }, back.tasks.map { it.recurrence to it.recurrenceRule })
        // Relue depuis la base.
        assertEquals(saved.recurrenceRule, repo(back).snapshot.value.tasks.first { it.title == "Sport" }.recurrenceRule)
    }

    @Test
    fun anUnreadableRuleSavesAsNone() = runTest {
        val r = repo()
        val id = r.createTask("Bizarre")!!
        r.updateTask(id, TaskEdit("Bizarre", recurrence = TaskRecurrence.CUSTOM, recurrenceRule = "rrule:FREQ=HOURLY", pinDay = today))
        assertEquals(TaskRecurrence.NONE to "", r.snapshot.value.tasks.single().let { it.recurrence to it.recurrenceRule })
    }

    @Test
    fun aFixedDateRuleBecomesItsFirstOccurrenceThenSkipsOnlyOne() = runTest {
        val r = repo()
        val id = r.createTask("Revue")!!
        // Le dernier vendredi du mois, à date fixe, parti d'aujourd'hui : la tâche EST l'occurrence de décembre.
        r.updateTask(id, TaskEdit("Revue", recurrence = TaskRecurrence.CUSTOM,
            recurrenceRule = "rrule:FREQ=MONTHLY;BYDAY=-1FR;X-KAIROS-TRIGGER=DATE", pinDay = today))
        val first = r.snapshot.value.tasks.single()
        assertEquals(Triple(LocalDate(2026, 12, 25), "2026-12-25", LocalDate(2026, 12, 25)), Triple(first.deadline, first.recurrencePeriod, first.scheduledDate))
        r.ensureCalendarOccurrences(today)
        assertEquals(1, r.snapshot.value.tasks.size, "décembre est déjà couvert")
        // Janvier : l'occurrence du mois apparaît le 1er.
        r.ensureCalendarOccurrences(LocalDate(2027, 1, 1))
        val january = r.snapshot.value.tasks.single { it.id != id }
        assertEquals(LocalDate(2027, 1, 29) to "2027-01-29", january.deadline to january.recurrencePeriod)
        assertEquals(TaskStatus.TODO, january.status)
        // « Seulement celle-ci » : elle part et ne revient pas ; la série continue en février.
        r.skipCalendarMonth(january.id)
        r.ensureCalendarOccurrences(LocalDate(2027, 1, 2))
        assertEquals(listOf(id), r.snapshot.value.tasks.map { it.id })
        r.ensureCalendarOccurrences(LocalDate(2027, 2, 1))
        assertEquals(LocalDate(2027, 2, 26), r.snapshot.value.tasks.single { it.id != id }.deadline)
    }

    /** recurrence R9: a series switched to another rule loses its period key and becomes the first occurrence of the new one. */
    @Test
    fun switchingToAnotherRuleResetsItsPeriodKey() = runTest {
        val r = repo(legacy)
        // Le 5 → le 6 : le dimanche 6 décembre 2026 recule au vendredi 4.
        r.updateTask(2, TaskEdit("Loyer", recurrence = TaskRecurrence.CUSTOM,
            recurrenceRule = "rrule:FREQ=MONTHLY;BYMONTHDAY=6;X-KAIROS-TRIGGER=DATE;X-KAIROS-WORKDAYS=BACK", pinDay = today))
        val saved = r.snapshot.value.tasks.single { it.id == 2L }
        assertEquals(LocalDate(2026, 12, 4) to "2026-12-06", saved.deadline to saved.recurrencePeriod)
    }

    @Test
    fun aCustomSlotIsStoredAsItsText() = runTest {
        val r = repo()
        val rule = "rrule:FREQ=WEEKLY;INTERVAL=2;BYDAY=MO"
        assertTrue(r.createBlock(BlockEdit("Rétro", LocalDateTime(2026, 12, 7, 14, 0), LocalDateTime(2026, 12, 7, 15, 0),
            recurrence = BlockRecurrence.CUSTOM, recurrenceRule = rule)))
        val block = r.snapshot.value.timeBlocks.single()
        assertEquals(BlockRecurrence.CUSTOM to rule, block.recurrence to block.recurrenceRule)
        val back = ExportCodec.decode(ExportCodec.encode(r.snapshot.value, "4.8.0", now)).timeBlocks.single()
        assertEquals(BlockRecurrence.CUSTOM to rule, back.recurrence to back.recurrenceRule)
    }
}
