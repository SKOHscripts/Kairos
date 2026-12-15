package com.skohscripts.kairos.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.skohscripts.kairos.core.engine.Recurrence
import com.skohscripts.kairos.core.engine.RecurrenceMigration
import com.skohscripts.kairos.core.model.KairosSnapshot
import com.skohscripts.kairos.core.model.Settings
import com.skohscripts.kairos.core.model.Task
import com.skohscripts.kairos.core.model.TaskRecurrence
import com.skohscripts.kairos.core.model.TaskStatus
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Séries « le N du mois » (docs/spec/recurrence.md, issue #282) : une occurrence supprimée ne revient plus quand on le demande,
 * et les sous-tâches restent sous leur mère. Une série le 23 qui a trois sous-tâches en septembre, que l'ancien comportement
 * recréait chaque mois au premier niveau ; aujourd'hui le mercredi 2 décembre 2026.
 */
class CalendarSeriesTest {
    private val now = Instant.parse("2026-12-02T08:00:00Z")
    private val today = LocalDate(2026, 12, 2)
    private val t0 = Instant.parse("2026-08-01T00:00:00Z")

    /** La clé partagée de la série « tous les mois, le 23 » (recurrence R16). */
    private val seriesKey = Recurrence.seriesKey(RecurrenceMigration.dayOfMonthRule(23), "Bilan mensuel")

    private fun t(id: Long, title: String, period: String, parent: Long? = null, status: TaskStatus = TaskStatus.DONE) = Task(
        id, title, status = status, recurrence = TaskRecurrence.MONTHLY_ON_DAY, recurrenceDayOfMonth = 23, recurrencePeriod = period,
        deadline = LocalDate.parse("$period-23"), scheduledDate = LocalDate.parse("$period-23"), parentId = parent, priority = 1,
        fibonacciPoints = 2, createdAt = t0, updatedAt = t0,
    )

    private val tasks = listOf(
        t(254, "Bilan mensuel", "2026-09"),
        t(281, "Rassembler les relevés", "2026-09", parent = 254),
        t(282, "Faire signer", "2026-09", parent = 254),
        t(283, "Classer les pièces jointes", "2026-09", parent = 254),
        // Orphelines créées chaque mois par l'ancien comportement.
        t(413, "Rassembler les relevés", "2026-10"),
        t(414, "Faire signer", "2026-10"),
        t(412, "Bilan mensuel", "2026-10"),
        t(466, "Bilan mensuel", "2026-11", status = TaskStatus.TODO),
        t(467, "Rassembler les relevés", "2026-11", status = TaskStatus.TODO),
    )

    private suspend fun repo(tasks: List<Task> = this.tasks): KairosRepository =
        KairosRepository.open(KairosStore.open(JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)), { KairosSnapshot() }, object : Clock {
            override fun now() = now
        }, timeZone = TimeZone.UTC).also { it.replaceAll(KairosSnapshot(tasks = tasks, settings = Settings(holidaysFr = false))) }

    private fun KairosRepository.december() = snapshot.value.tasks.filter { it.recurrencePeriod == "2026-12" || it.deadline?.let { d -> d.month.ordinal == 11 } == true }

    @Test
    fun theMonthOccurrenceComesWithItsSubtasksAndNoOrphanSeries() = runTest {
        val r = repo()
        r.ensureCalendarOccurrences(today)
        val created = r.december()
        val mother = created.single { it.parentId == null }
        assertEquals("Bilan mensuel", mother.title)
        assertEquals(LocalDate(2026, 12, 23), mother.deadline)
        val children = created.filter { it.parentId == mother.id }
        assertEquals(listOf("Rassembler les relevés", "Faire signer", "Classer les pièces jointes"), children.map { it.title })
        assertTrue(children.all { it.recurrence == TaskRecurrence.NONE && it.deadline == mother.deadline && it.status == TaskStatus.TODO })
        // Rien d'autre : les séries des sous-tâches (orphelines comprises) ne sont pas recréées.
        assertEquals(4, created.size)
        r.ensureCalendarOccurrences(today)
        assertEquals(4, r.december().size)
    }

    @Test
    fun onlyThisMonthDeletesItAndItDoesNotComeBack() = runTest {
        val r = repo()
        r.ensureCalendarOccurrences(today)
        val mother = r.december().single { it.parentId == null }
        r.skipCalendarMonth(mother.id)
        assertTrue(r.december().isEmpty(), "l'occurrence et ses sous-tâches")
        assertEquals("2026-12-23", r.snapshot.value.settings.recurrence?.skipIgnored?.get(seriesKey))
        r.ensureCalendarOccurrences(today)
        assertTrue(r.december().isEmpty())
        // Le mois suivant, la série revient.
        r.ensureCalendarOccurrences(LocalDate(2027, 1, 4))
        assertEquals(1, r.snapshot.value.tasks.count { it.title == "Bilan mensuel" && it.recurrencePeriod == "2027-01-23" })
    }

    @Test
    fun stoppingTheSeriesEndsItAndKeepsTheHistory() = runTest {
        val r = repo()
        r.stopCalendarSeries(466)
        val series = r.snapshot.value.tasks.filter { it.title == "Bilan mensuel" }
        assertEquals(listOf(254L, 412L), series.map { it.id })
        assertTrue(series.all { it.recurrence == TaskRecurrence.NONE && it.updatedAt == t0 })
        r.ensureCalendarOccurrences(today)
        r.ensureCalendarOccurrences(LocalDate(2027, 1, 4))
        assertTrue(r.snapshot.value.tasks.none { it.title == "Bilan mensuel" && it.status == TaskStatus.TODO })
        // Une orpheline restante se supprime comme toute tâche, et ne revient pas.
        r.deleteTask(467)
        r.ensureCalendarOccurrences(today)
        assertTrue(r.snapshot.value.tasks.none { it.id == 467L || (it.title == "Rassembler les relevés" && it.status == TaskStatus.TODO) })
    }

    @Test
    fun skippingAnEarlierMonthKeepsTheLaterWatermark() = runTest {
        val r = repo()
        r.ensureCalendarOccurrences(LocalDate(2027, 1, 4))
        r.skipCalendarMonth(r.snapshot.value.tasks.single { it.recurrencePeriod == "2027-01-23" && it.parentId == null }.id)
        // Novembre, encore à faire, sauté après janvier : le filigrane reste à janvier, décembre ne revient pas.
        r.skipCalendarMonth(466)
        assertEquals("2027-01-23", r.snapshot.value.settings.recurrence?.skipIgnored?.get(seriesKey))
        r.ensureCalendarOccurrences(today)
        assertTrue(r.december().isEmpty())
    }

    @Test
    fun recreatedSkippedMonthsComeWithTheirSubtasks() = runTest {
        // Octobre manque : l'avis des mois sautés le propose, « Les recréer » rend l'occurrence et ses sous-tâches.
        val r = repo(tasks.filter { it.id != 412L })
        val created = r.recreateSkippedOccurrences(seriesKey, today)
        val october = r.snapshot.value.tasks.single { it.id == created.single() }
        assertEquals(LocalDate(2026, 10, 23), october.deadline)
        val children = r.snapshot.value.tasks.filter { it.parentId == october.id }
        assertEquals(listOf("Rassembler les relevés", "Faire signer", "Classer les pièces jointes"), children.map { it.title })
        assertTrue(children.all { it.deadline == october.deadline && it.status == TaskStatus.TODO })
        assertEquals(emptyList(), r.recreateSkippedOccurrences(seriesKey, today))
    }
}
