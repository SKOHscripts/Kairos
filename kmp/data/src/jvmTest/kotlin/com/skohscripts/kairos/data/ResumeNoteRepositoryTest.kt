package com.skohscripts.kairos.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.skohscripts.kairos.core.model.KairosSnapshot
import com.skohscripts.kairos.core.model.Task
import com.skohscripts.kairos.core.model.TaskRecurrence
import com.skohscripts.kairos.core.model.TaskStatus
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Instant

/** Note « Pour reprendre » dans le dépôt (docs/spec/pauses-pomodoro.md § Note « Pour reprendre »). */
class ResumeNoteRepositoryTest {
    private val now = Instant.parse("2026-12-13T09:00:00Z")
    private val clock = object : Clock {
        override fun now() = now
    }
    private val day = LocalDate(2026, 12, 13)

    private suspend fun repo(vararg tasks: Task): KairosRepository =
        KairosRepository.open(KairosStore.open(JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)), { KairosSnapshot() }, clock, timeZone = TimeZone.UTC)
            .also { it.replaceAll(KairosSnapshot(tasks = tasks.toList())) }

    private fun task(recurrence: TaskRecurrence = TaskRecurrence.NONE) = Task(
        1, "Rapport", description = "Plan", recurrence = recurrence, deadline = day, scheduledDate = day, priority = 1,
        fibonacciPoints = 3, createdAt = now, updatedAt = now,
    )

    @Test
    fun theNoteIsWrittenAtTheTopOfTheDescriptionAndReplaced() = runTest {
        val r = repo(task())
        r.setResumeNote(1, "Section 3")
        assertEquals("↪ Section 3\n\nPlan", r.snapshot.value.tasks.single().description)
        r.setResumeNote(1, "Annexe")
        assertEquals("↪ Annexe\n\nPlan", r.snapshot.value.tasks.single().description)
        r.setResumeNote(1, "")
        assertEquals("Plan", r.snapshot.value.tasks.single().description)
    }

    @Test
    fun doneClearsTheNoteAndTheNextOccurrenceDoesNotInheritIt() = runTest {
        val r = repo(task(TaskRecurrence.DAILY))
        r.setResumeNote(1, "Section 3")
        r.toggleDone(1)
        val tasks = r.snapshot.value.tasks
        assertEquals("Plan", tasks.single { it.status == TaskStatus.DONE }.description)
        assertEquals("Plan", tasks.single { it.status == TaskStatus.TODO }.description)
    }
}
