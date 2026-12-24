package com.skohscripts.kairos.core.connections

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Ce que la boîte de réception prend, retient et oublie à chaque lecture (docs/spec/taches-caldav.md). */
class TaskInboxTest {
    private fun task(uid: String, open: Boolean = true) = RemoteTask(uid, "Task $uid", "", due = null, priority = null, open = open)

    /** taches-caldav R18: a new open task is taken once, and noted as seen. */
    @Test
    fun aNewOpenTaskIsTakenAndNoted() {
        val plan = TaskInbox.plan(listOf(task("a"), task("b")), seen = setOf("a"), existingUids = emptySet(), takeExisting = true)
        assertEquals(listOf("b"), plan.capture.map { it.uid })
        assertEquals(setOf("b"), plan.markSeen)
        assertTrue(plan.forget.isEmpty())
    }

    /** taches-caldav R18: a seen task is never taken again, even once it is deleted in Kairos. */
    @Test
    fun aSeenTaskIsNeverTakenAgainEvenDeletedInKairos() {
        // Supprimée dans Kairos : son identité n'est plus dans la base, mais la mémoire la retient.
        val plan = TaskInbox.plan(listOf(task("a")), seen = setOf("a"), existingUids = emptySet(), takeExisting = true)
        assertTrue(plan.capture.isEmpty())
        assertTrue(plan.markSeen.isEmpty())
    }

    /** taches-caldav R18: the memory forgets the tasks that are gone from the server, and only those. */
    @Test
    fun theMemoryForgetsTheUidsGoneFromTheServer() {
        val plan = TaskInbox.plan(listOf(task("a"), task("done", open = false)), seen = setOf("a", "done", "gone"), existingUids = emptySet(), takeExisting = true)
        // « done » est terminée sur le serveur, mais y est toujours : elle reste en mémoire, pour ne pas revenir si on la rouvre.
        assertEquals(setOf("gone"), plan.forget)
    }

    /** taches-caldav R17: a completed or cancelled task is neither taken nor noted. */
    @Test
    fun aTaskThatIsNotOpenIsNeitherTakenNorNoted() {
        val plan = TaskInbox.plan(listOf(task("a", open = false)), seen = emptySet(), existingUids = emptySet(), takeExisting = true)
        assertTrue(plan.capture.isEmpty())
        assertTrue(plan.markSeen.isEmpty())
    }

    /** taches-caldav R19: a task whose identity is already in the database is not created again, and is noted as seen. */
    @Test
    fun anIdentityAlreadyInTheDatabaseIsNotCreatedAgain() {
        val plan = TaskInbox.plan(listOf(task("a"), task("b")), seen = emptySet(), existingUids = setOf("vtodo:a"), takeExisting = true)
        assertEquals(listOf("b"), plan.capture.map { it.uid })
        assertEquals(setOf("a", "b"), plan.markSeen)
    }

    /** taches-caldav R13: with "Also take the tasks already there" unchecked, the open tasks are noted as seen and none is taken. */
    @Test
    fun withTheBoxUncheckedTheTasksOfThePreviewAreSeenAndNotTaken() {
        val plan = TaskInbox.plan(listOf(task("a"), task("b"), task("c", open = false)), seen = emptySet(), existingUids = emptySet(), takeExisting = false)
        assertTrue(plan.capture.isEmpty())
        assertEquals(setOf("a", "b"), plan.markSeen)
    }

    /** taches-caldav R18: the same task read twice in one answer is taken once. */
    @Test
    fun theSameTaskReadTwiceIsTakenOnce() {
        val plan = TaskInbox.plan(listOf(task("a"), task("a")), seen = emptySet(), existingUids = emptySet(), takeExisting = true)
        assertEquals(1, plan.capture.size)
    }

    /** taches-caldav R19: the identity of a received task depends on its `UID` alone, and stays within the limit of identities. */
    @Test
    fun theIdentityIsDeterministicAndBounded() {
        assertEquals("vtodo:f3b0c7e2-5d1a", TaskInbox.inboxUid("f3b0c7e2-5d1a"))
        val long = "x".repeat(95)
        val bounded = TaskInbox.inboxUid(long)
        // Valeur écrite en toutes lettres : une divergence entre cibles (JVM, Android, wasm) se verrait ici.
        assertEquals("vtodo:#a8724492e573f263", bounded)
        assertEquals(bounded, TaskInbox.inboxUid(long))
        assertTrue(TaskInbox.inboxUid("x".repeat(94)).length == 100)
        assertTrue(TaskInbox.inboxUid("y".repeat(95)) != bounded)
    }
}
