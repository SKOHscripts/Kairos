package com.skohscripts.kairos.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.skohscripts.kairos.core.model.KairosSnapshot
import com.skohscripts.kairos.core.model.NoteStatus
import com.skohscripts.kairos.core.notes.AudioBudget
import com.skohscripts.kairos.core.notes.EncodedAudio
import com.skohscripts.kairos.core.notes.EncodedImage
import com.skohscripts.kairos.core.notes.OggOpus
import com.skohscripts.kairos.data.db.KairosDatabase
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone
import kotlin.io.encoding.Base64
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * Notes vocales dans le dépôt (docs/spec/notes-vocales.md § Stockage, § Export, § Synchronisation) : plafond, note faite de notes
 * vocales seules, suppression avec la note, conversion qui les garde, migration additive, export qui vérifie le flux, fichier lié.
 */
class NoteAudioRepositoryTest {
    private var now = Instant.parse("2026-11-30T09:00:00Z")
    private val clock = object : Clock {
        override fun now(): Instant = now
    }

    private suspend fun open(): KairosRepository =
        KairosRepository.open(KairosStore.open(JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)), { KairosSnapshot() }, clock, timeZone = TimeZone.UTC)

    /** Un vrai flux Ogg Opus (paquets factices) de [seconds] secondes : l'import le relit pour en vérifier la durée. */
    private fun stream(tag: Int, seconds: Long = 3): String {
        val samples = seconds * AudioBudget.SAMPLE_RATE
        val frames = ((samples + 312) / AudioBudget.FRAME_SAMPLES + 1).toInt()
        val packets = List(frames) { byteArrayOf(tag.toByte(), 1, 2) }
        return Base64.encode(OggOpus.write(packets, preSkip = 312, inputRate = 48_000, serial = tag, endSamples = samples))
    }

    private fun audio(tag: Int, seconds: Long = 3) = EncodedAudio(AudioBudget.OGG_OPUS, seconds * 1_000, stream(tag, seconds))

    @Test
    fun aNoteTakesUpToFourVoiceNotesAndMayHaveNothingElse() = runTest {
        val r = open()
        assertFalse(r.createNote("Trop", audios = (1..5).map(::audio)))
        assertTrue(r.createNote("", audios = listOf(audio(1))))
        assertTrue(r.createNote("Idée", listOf(EncodedImage("image/jpeg", 10, 10, "AA==")), listOf(audio(2), audio(3))))
        val notes = r.snapshot.value.notes
        assertEquals(listOf("", "Idée"), notes.map { it.body })
        val audios = r.snapshot.value.noteAudios
        assertEquals(listOf(notes[0].id, notes[1].id, notes[1].id), audios.map { it.noteId })
        // L'ordre d'ajout est gardé : une milliseconde de plus par note vocale.
        assertEquals(listOf(audio(2).data, audio(3).data), audios.filter { it.noteId == notes[1].id }.map { it.data })
        assertTrue(audios[2].createdAt > audios[1].createdAt)
        assertEquals(3_000L, audios[0].durationMs)
        assertEquals(1, r.snapshot.value.noteImages.size)
    }

    @Test
    fun editingKeepsRemovesAndAddsVoiceNotesWithinTheCap() = runTest {
        val r = open()
        r.createNote("Courses", audios = listOf(audio(1), audio(2)))
        val note = r.snapshot.value.notes.single()
        val (first, second) = r.snapshot.value.noteAudios
        r.editNote(note.id, "Courses", keepAudios = listOf(second.id), addAudios = listOf(audio(3)))
        assertEquals(listOf(second.data, audio(3).data), r.snapshot.value.noteAudios.map { it.data })
        // Plus de quatre : rien ne change.
        val before = r.snapshot.value
        r.editNote(note.id, "Courses", addAudios = (4..6).map(::audio))
        assertEquals(before.noteAudios, r.snapshot.value.noteAudios)
        // Ni texte, ni image, ni note vocale : rien ne change non plus.
        r.editNote(note.id, "", keepAudios = emptyList())
        assertEquals("Courses", r.snapshot.value.notes.single().body)
        // Sans texte mais avec une note vocale : accepté ; les images ne bougent pas.
        r.editNote(note.id, "", keepAudios = listOf(second.id))
        assertEquals("", r.snapshot.value.notes.single().body)
        assertEquals(listOf(second.id), r.snapshot.value.noteAudios.map { it.id })
        assertTrue(first.id !in r.snapshot.value.noteAudios.map { it.id })
    }

    @Test
    fun deletingANoteRemovesItsVoiceNotesConvertingOrArchivingKeepsThem() = runTest {
        val r = open()
        r.createNote("Appeler le garage\npour le contrôle technique", audios = listOf(audio(1)))
        r.createNote("", audios = listOf(audio(2)))
        r.createNote("À jeter", audios = listOf(audio(3)))
        val (withText, withoutText, toDelete) = r.snapshot.value.notes
        val taskId = assertNotNull(r.convertNote(withText.id))
        assertEquals(null, r.convertNote(withoutText.id))
        r.archiveNote(withoutText.id)
        r.deleteNote(toDelete.id)
        val s = r.snapshot.value
        assertEquals(NoteStatus.ARCHIVED, s.notes.single { it.id == withText.id }.status)
        assertEquals(taskId, s.notes.single { it.id == withText.id }.convertedTaskId)
        assertEquals(setOf(withText.id, withoutText.id), s.noteAudios.map { it.noteId }.toSet())
    }

    @Test
    fun aSchemaEighteenDatabaseGainsAnEmptyTable() = runTest {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        KairosRepository(KairosStore.open(driver).database).also { it.load() }.createNote("Idée")
        driver.execute(null, "DROP TABLE task_mirror_item", 0).await()
        driver.execute(null, "DROP TABLE task_inbox_seen", 0).await()
        driver.execute(null, "DROP TABLE task_connection", 0).await()
        driver.execute(null, "DROP TABLE note_audio", 0).await()
        assertEquals(18L, KairosStore.actualVersion(driver))
        val opened = KairosStore.open(driver)
        assertEquals(KairosDatabase.Schema.version, KairosStore.actualVersion(driver))
        val repo = KairosRepository(opened.database).also { it.load() }
        assertEquals(listOf("Idée"), repo.snapshot.value.notes.map { it.body })
        assertTrue(repo.snapshot.value.noteAudios.isEmpty())
    }

    @Test
    fun theExportCarriesThemAndIgnoresUnreadableOrTooLongOnes() = runTest {
        val r = open()
        r.createNote("Idée")
        assertTrue("noteAudios" !in ExportCodec.encode(r.snapshot.value, "test", now))
        r.createNote("Mémo", audios = listOf(audio(1), audio(2)))
        val back = ExportCodec.decode(ExportCodec.encode(r.snapshot.value, "test", now))
        assertEquals(r.snapshot.value.noteAudios, back.noteAudios)
        // Orpheline, illisible, trop longue ou de trop : ignorée ; le reste s'importe. La durée vient du flux, pas du fichier.
        val note = r.snapshot.value.notes.last().id
        val extra = r.snapshot.value.noteAudios.first()
        val odd = r.snapshot.value.copy(
            noteAudios = r.snapshot.value.noteAudios +
                extra.copy(id = 10, noteId = 999) +
                extra.copy(id = 11, data = Base64.encode("pas un ogg".encodeToByteArray())) +
                extra.copy(id = 12, data = stream(9, seconds = 130), durationMs = 1_000) +
                extra.copy(id = 13, createdAt = now + 13.minutes, durationMs = 99_999) +
                (14L..15L).map { extra.copy(id = it, createdAt = now + it.minutes) },
        )
        val read = ExportCodec.decode(ExportCodec.encode(odd, "test", now)).noteAudios
        assertEquals(listOf(note), read.map { it.noteId }.distinct())
        assertEquals(4, read.size)
        assertTrue(read.none { it.id in 10L..12L })
        assertEquals(3_000L, read.single { it.id == 13L }.durationMs)
    }

    @Test
    fun theyTravelThroughTheLinkedFileAndLeaveWithTheirNote() = runTest {
        val a = open()
        a.enableSync("PC")
        a.createNote("Mémo", audios = listOf(audio(1), audio(2)))
        val b = open()
        b.enableSync("Téléphone")
        assertIs<MergeResult.Applied>(b.merge(ExportCodec.decodeSynced(ExportCodec.encode(a.snapshot.value, "test", now, a.sync.value))) { true })
        val note = b.snapshot.value.notes.single()
        assertEquals(listOf(audio(1).data, audio(2).data), b.snapshot.value.noteAudios.filter { it.noteId == note.id }.map { it.data })
        assertEquals(listOf(3_000L, 3_000L), b.snapshot.value.noteAudios.map { it.durationMs })
        // Retirée d'un côté qui l'avait vue : elle disparaît de l'autre.
        now += 1.minutes
        b.editNote(note.id, note.body, keepAudios = listOf(b.snapshot.value.noteAudios.last().id))
        assertIs<MergeResult.Applied>(a.merge(ExportCodec.decodeSynced(ExportCodec.encode(b.snapshot.value, "test", now, b.sync.value))) { true })
        assertEquals(listOf(audio(2).data), a.snapshot.value.noteAudios.map { it.data })
        // Une note supprimée emporte ses notes vocales partout.
        now += 1.minutes
        a.deleteNote(a.snapshot.value.notes.single().id)
        assertIs<MergeResult.Applied>(b.merge(ExportCodec.decodeSynced(ExportCodec.encode(a.snapshot.value, "test", now, a.sync.value))) { true })
        assertTrue(b.snapshot.value.notes.isEmpty())
        assertTrue(b.snapshot.value.noteAudios.isEmpty())
    }
}
