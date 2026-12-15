package com.skohscripts.kairos.core.sync

import com.skohscripts.kairos.core.engine.RecurrenceMigration
import com.skohscripts.kairos.core.model.recurrenceCode
import com.skohscripts.kairos.core.model.RepeatRule
import com.skohscripts.kairos.core.model.BlockException
import com.skohscripts.kairos.core.model.BlockKind
import com.skohscripts.kairos.core.model.BlockRecurrence
import com.skohscripts.kairos.core.model.BlockSource
import com.skohscripts.kairos.core.model.CalendarSource
import com.skohscripts.kairos.core.model.DayMark
import com.skohscripts.kairos.core.model.Interruption
import com.skohscripts.kairos.core.model.InterruptionSource
import com.skohscripts.kairos.core.model.Note
import com.skohscripts.kairos.core.model.NoteAudio
import com.skohscripts.kairos.core.model.NoteImage
import com.skohscripts.kairos.core.notes.AudioBudget
import com.skohscripts.kairos.core.model.NoteStatus
import com.skohscripts.kairos.core.model.Settings
import com.skohscripts.kairos.core.model.Task
import com.skohscripts.kairos.core.model.TaskDependency
import com.skohscripts.kairos.core.model.TaskRecurrence
import com.skohscripts.kairos.core.model.TaskStatus
import com.skohscripts.kairos.core.model.TimeBlock
import com.skohscripts.kairos.core.model.WorkSession
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlin.time.Instant

/**
 * Un enregistrement de la portée sous sa forme **fusionnable** (docs/spec/synchronisation.md § Fusion) : ses champs
 * synchronisés en texte canonique JSON (`null` est une valeur, références en `uid`), et ses deux registres particuliers,
 * [createdAt] (le plus petit gagne) et [updatedAt] (le plus grand gagne, `null` pour les genres qui n'en ont pas).
 */
data class Lifted(val fields: Map<String, String>, val createdAt: Instant, val updatedAt: Instant? = null)

/**
 * Passage des modèles à leurs champs synchronisés et retour (docs/spec/synchronisation.md § Fusion, étapes 1 et 6). Les noms
 * de champs sont ceux du JSON d'export ; les valeurs, le texte JSON compact de la valeur (`"\"titre\""`, `"3"`, `"null"`).
 * Les champs **locaux** ([SyncScope.TASK_LOCAL_FIELDS]) n'y sont jamais : à la reconstruction, un enregistrement déjà présent
 * garde les siens ([template]), un enregistrement qui arrive prend les valeurs par défaut.
 */
object SyncRecords {
    /** Résout l'identifiant local d'un enregistrement référencé en `uid` ; `null` si inconnu ou hors portée. */
    fun interface UidOf {
        fun uid(kind: RecordKind, id: Long): String?
    }

    /** Résout un `uid` référencé en identifiant local ; `null` si inconnu ici. */
    fun interface IdOf {
        fun id(kind: RecordKind, uid: String): Long?
    }

    /** Champ d'un genre dont la valeur est une référence vers un autre genre. */
    val REFERENCES: Map<RecordKind, Map<String, RecordKind>> = mapOf(
        RecordKind.TASK to mapOf("parentId" to RecordKind.TASK, "seriesId" to RecordKind.TASK),
        RecordKind.BLOCK to mapOf("sourceId" to RecordKind.CALENDAR),
        RecordKind.EXCEPTION to mapOf("blockId" to RecordKind.BLOCK),
        RecordKind.DEPENDENCY to mapOf("taskId" to RecordKind.TASK, "blockerId" to RecordKind.TASK),
        RecordKind.SESSION to mapOf("taskId" to RecordKind.TASK),
        RecordKind.NOTE to mapOf("convertedTaskId" to RecordKind.TASK),
        RecordKind.DAYMARK to mapOf("sourceId" to RecordKind.CALENDAR),
        RecordKind.INTERRUPTION to mapOf("taskId" to RecordKind.TASK, "noteId" to RecordKind.NOTE),
        RecordKind.NOTE_IMAGE to mapOf("noteId" to RecordKind.NOTE),
        RecordKind.NOTE_AUDIO to mapOf("noteId" to RecordKind.NOTE),
    )

    // --- Levée ------------------------------------------------------------------------------------------------------

    fun lift(task: Task, uids: UidOf) = Lifted(
        linkedMapOf(
            "title" to str(task.title),
            "description" to str(task.description),
            "priority" to num(task.priority),
            "deadline" to str(task.deadline?.toString()),
            "projectTag" to str(task.projectTag),
            "status" to str(task.status.code),
            "estimatedMinutes" to num(task.estimatedMinutes),
            "pinnedStart" to str(task.pinnedStart?.toString()),
            "parentId" to ref(uids, RecordKind.TASK, task.parentId),
            "recurrence" to str(task.recurrenceCode),
            "scheduledDate" to str(task.scheduledDate?.toString()),
            "recurrenceDayOfMonth" to num(task.recurrenceDayOfMonth),
            "recurrenceDayOfWeek" to num(task.recurrenceDayOfWeek),
            "recurrencePeriod" to str(task.recurrencePeriod),
            "taskType" to str(task.taskType),
            "fibonacciPoints" to num(task.fibonacciPoints),
            "manualTimeSpentMinutes" to num(task.manualTimeSpentMinutes),
            "seriesId" to ref(uids, RecordKind.TASK, task.seriesId),
            // Habitude (docs/spec/habitudes.md § Données) : trois champs de plus, fusionnés champ par champ comme les autres.
            "habitSince" to str(task.habitSince?.toString()),
            "habitAfter" to str(task.habitAfter),
            "habitScore" to num(task.habitScore),
        ),
        task.createdAt, task.updatedAt,
    )

    fun lift(block: TimeBlock, uids: UidOf): Lifted {
        val src = block.source as? BlockSource.Imported
        return Lifted(
            linkedMapOf(
                "title" to str(block.title),
                "start" to str(block.start.toString()),
                "end" to str(block.end.toString()),
                "kind" to str(block.kind.code),
                "recurrence" to str(block.recurrenceCode),
                "sourceId" to ref(uids, RecordKind.CALENDAR, src?.calendarId),
                "sourceUid" to str(src?.uid),
            ),
            block.createdAt,
        )
    }

    fun lift(x: BlockException, uids: UidOf) = Lifted(
        linkedMapOf(
            "blockId" to ref(uids, RecordKind.BLOCK, x.blockId),
            "date" to str(x.date.toString()),
            "skipped" to x.skipped.toString(),
            "title" to str(x.title),
            "start" to str(x.start?.toString()),
            "end" to str(x.end?.toString()),
        ),
        x.createdAt,
    )

    fun lift(d: TaskDependency, uids: UidOf) = Lifted(
        linkedMapOf("taskId" to ref(uids, RecordKind.TASK, d.taskId), "blockerId" to ref(uids, RecordKind.TASK, d.blockerId)),
        d.createdAt,
    )

    fun lift(s: WorkSession, uids: UidOf) = Lifted(
        linkedMapOf(
            "taskId" to ref(uids, RecordKind.TASK, s.taskId),
            "startedAt" to str(s.startedAt.toString()),
            "endedAt" to str(s.endedAt?.toString()),
        ),
        s.createdAt,
    )

    /** Dérangement (docs/spec/derangements.md § Stockage) : références molles par uid, comme les séances. */
    fun lift(i: Interruption, uids: UidOf) = Lifted(
        linkedMapOf(
            "at" to str(i.at.toString()),
            "minutes" to num(i.minutes),
            "source" to str(i.source?.code),
            "taskId" to ref(uids, RecordKind.TASK, i.taskId),
            "noteId" to ref(uids, RecordKind.NOTE, i.noteId),
        ),
        i.createdAt,
    )

    fun lift(n: Note, uids: UidOf) = Lifted(
        linkedMapOf(
            "body" to str(n.body),
            "status" to str(n.status.code),
            "convertedTaskId" to ref(uids, RecordKind.TASK, n.convertedTaskId),
        ),
        n.createdAt, n.updatedAt,
    )

    /**
     * Image d'une note (docs/spec/notes-images.md § Synchronisation) : immuable, ses champs ne changent jamais après la naissance ;
     * `data` porte le JPEG en Base64, tel qu'il est stocké.
     */
    fun lift(m: NoteImage, uids: UidOf) = Lifted(
        linkedMapOf(
            "noteId" to ref(uids, RecordKind.NOTE, m.noteId),
            "mime" to str(m.mime),
            "width" to num(m.width),
            "height" to num(m.height),
            "data" to str(m.data),
        ),
        m.createdAt,
    )

    /**
     * Note vocale d'une note (docs/spec/notes-vocales.md § Synchronisation) : immuable comme une image ; `data` porte le flux Ogg
     * Opus en Base64, `durationMs` sa durée (deux minutes au plus : tient dans un entier).
     */
    fun lift(m: NoteAudio, uids: UidOf) = Lifted(
        linkedMapOf(
            "noteId" to ref(uids, RecordKind.NOTE, m.noteId),
            "mime" to str(m.mime),
            "durationMs" to num(m.durationMs.toInt()),
            "data" to str(m.data),
        ),
        m.createdAt,
    )

    fun lift(c: CalendarSource) = Lifted(
        // `holidays` toujours écrit (jours-feries.md § Voie B) : absent, un retour à `false` ne gagnerait jamais contre un autre appareil.
        linkedMapOf(
            "name" to str(c.name), "hideTitles" to c.hideTitles.toString(), "importedAt" to str(c.importedAt.toString()),
            "holidays" to c.countsAsHolidays.toString(),
        ),
        c.createdAt,
    )

    fun lift(m: DayMark, uids: UidOf): Lifted {
        val src = m.source as? BlockSource.Imported
        return Lifted(
            linkedMapOf(
                "title" to str(m.title),
                "start" to str(m.start.toString()),
                "end" to str(m.end.toString()),
                "sourceId" to ref(uids, RecordKind.CALENDAR, src?.calendarId),
                "sourceUid" to str(src?.uid),
            ),
            m.createdAt,
        )
    }

    /**
     * Les réglages **partagés** ([SyncScope.SHARED_SETTINGS]), un registre par champ de premier niveau ; les filigranes de
     * récurrence vus d'avant la 4.8 ([RecurrenceMigration.legacySettings], docs/spec/recurrence.md R29).
     */
    fun liftSettings(settings: Settings): Map<String, String> {
        val obj = canonicalJson.encodeToJsonElement(Settings.serializer(), RecurrenceMigration.legacySettings(settings)) as JsonObject
        return SyncScope.SHARED_SETTINGS.associateWith { (obj[it] ?: JsonNull).toString() }
    }

    // --- Reconstruction ---------------------------------------------------------------------------------------------

    /** Une tâche d'après ses champs ; ses champs locaux viennent de [template] (la tâche déjà présente) ou des défauts. */
    fun buildTask(id: Long, l: Lifted, ids: IdOf, template: Task?): Task {
        val f = Fields(l.fields)
        val base = template ?: Task(id = id, title = "", createdAt = l.createdAt, updatedAt = l.updatedAt ?: l.createdAt)
        return base.copy(
            id = id,
            title = f.string("title").orEmpty(),
            description = f.string("description").orEmpty(),
            priority = f.int("priority"),
            deadline = f.string("deadline")?.let(LocalDate::parse),
            projectTag = f.string("projectTag").orEmpty(),
            status = TaskStatus.fromCode(f.string("status") ?: TaskStatus.TODO.code),
            estimatedMinutes = f.int("estimatedMinutes"),
            pinnedStart = f.string("pinnedStart")?.let(LocalDateTime::parse),
            parentId = f.string("parentId")?.let { ids.id(RecordKind.TASK, it) },
            recurrence = TaskRecurrence.fromCode(f.string("recurrence").orEmpty()),
            recurrenceRule = RepeatRule.textOf(f.string("recurrence").orEmpty()),
            scheduledDate = f.string("scheduledDate")?.let(LocalDate::parse),
            recurrenceDayOfMonth = f.int("recurrenceDayOfMonth"),
            recurrenceDayOfWeek = f.int("recurrenceDayOfWeek"),
            recurrencePeriod = f.string("recurrencePeriod").orEmpty(),
            taskType = f.string("taskType").orEmpty(),
            fibonacciPoints = f.int("fibonacciPoints"),
            manualTimeSpentMinutes = f.int("manualTimeSpentMinutes"),
            seriesId = f.string("seriesId")?.let { ids.id(RecordKind.TASK, it) },
            habitSince = f.string("habitSince")?.let(Instant::parse),
            habitAfter = f.string("habitAfter").orEmpty(),
            habitScore = f.int("habitScore"),
            createdAt = l.createdAt,
            updatedAt = l.updatedAt ?: l.createdAt,
        )
    }

    /** Un créneau ; `null` si son calendrier d'origine est inconnu ici (il disparaît avec lui). */
    fun buildBlock(id: Long, l: Lifted, ids: IdOf): TimeBlock? {
        val f = Fields(l.fields)
        val sourceUid = f.string("sourceId")
        val source = sourceUid?.let { ids.id(RecordKind.CALENDAR, it) ?: return null }?.let { BlockSource.Imported(it, f.string("sourceUid").orEmpty()) }
        return TimeBlock(
            id = id,
            title = f.string("title").orEmpty(),
            start = LocalDateTime.parse(f.string("start")!!),
            end = LocalDateTime.parse(f.string("end")!!),
            kind = BlockKind.fromCode(f.string("kind") ?: BlockKind.BUSY.code),
            recurrence = BlockRecurrence.fromCode(f.string("recurrence").orEmpty()),
            recurrenceRule = RepeatRule.textOf(f.string("recurrence").orEmpty()),
            createdAt = l.createdAt,
            source = source,
        )
    }

    /** Une exception d'occurrence ; `null` si son créneau est inconnu ici. */
    fun buildException(id: Long, l: Lifted, ids: IdOf): BlockException? {
        val f = Fields(l.fields)
        val blockId = f.string("blockId")?.let { ids.id(RecordKind.BLOCK, it) } ?: return null
        return BlockException(
            id = id,
            blockId = blockId,
            date = LocalDate.parse(f.string("date")!!),
            skipped = f.bool("skipped"),
            title = f.string("title"),
            start = f.string("start")?.let(LocalTime::parse),
            end = f.string("end")?.let(LocalTime::parse),
            createdAt = l.createdAt,
        )
    }

    /** Une dépendance ; `null` s'il lui manque l'un de ses bouts. */
    fun buildDependency(id: Long, l: Lifted, ids: IdOf): TaskDependency? {
        val f = Fields(l.fields)
        val task = f.string("taskId")?.let { ids.id(RecordKind.TASK, it) } ?: return null
        val blocker = f.string("blockerId")?.let { ids.id(RecordKind.TASK, it) } ?: return null
        return TaskDependency(id, task, blocker, l.createdAt)
    }

    /** Une session de travail ; `null` si sa tâche est inconnue ici. */
    fun buildSession(id: Long, l: Lifted, ids: IdOf): WorkSession? {
        val f = Fields(l.fields)
        val task = f.string("taskId")?.let { ids.id(RecordKind.TASK, it) } ?: return null
        return WorkSession(id, task, Instant.parse(f.string("startedAt")!!), f.string("endedAt")?.let(Instant::parse), l.createdAt)
    }

    /** Un dérangement illisible (instant ou durée manquants) ne se construit pas. */
    fun buildInterruption(id: Long, l: Lifted, ids: IdOf): Interruption? {
        val f = Fields(l.fields)
        val at = f.string("at")?.let { runCatching { Instant.parse(it) }.getOrNull() } ?: return null
        val minutes = f.int("minutes")?.coerceIn(Interruption.MIN_MINUTES, Interruption.MAX_MINUTES) ?: return null
        return Interruption(
            id = id,
            at = at,
            minutes = minutes,
            source = InterruptionSource.fromCode(f.string("source")),
            taskId = f.string("taskId")?.let { ids.id(RecordKind.TASK, it) },
            noteId = f.string("noteId")?.let { ids.id(RecordKind.NOTE, it) },
            createdAt = l.createdAt,
        )
    }

    /** Une image sans sa note (orpheline), sans contenu ou sans dimensions ne se construit pas. */
    fun buildNoteImage(id: Long, l: Lifted, ids: IdOf): NoteImage? {
        val f = Fields(l.fields)
        val noteId = f.string("noteId")?.let { ids.id(RecordKind.NOTE, it) } ?: return null
        val data = f.string("data")?.takeIf { it.isNotEmpty() } ?: return null
        val width = f.int("width")?.takeIf { it > 0 } ?: return null
        val height = f.int("height")?.takeIf { it > 0 } ?: return null
        return NoteImage(id, noteId, l.createdAt, f.string("mime") ?: "image/jpeg", width, height, data)
    }

    /** Une note vocale sans sa note (orpheline), sans contenu ou sans durée ne se construit pas. */
    fun buildNoteAudio(id: Long, l: Lifted, ids: IdOf): NoteAudio? {
        val f = Fields(l.fields)
        val noteId = f.string("noteId")?.let { ids.id(RecordKind.NOTE, it) } ?: return null
        val data = f.string("data")?.takeIf { it.isNotEmpty() } ?: return null
        val duration = f.int("durationMs")?.takeIf { it > 0 } ?: return null
        return NoteAudio(id, noteId, l.createdAt, f.string("mime") ?: AudioBudget.OGG_OPUS, duration.toLong(), data)
    }

    fun buildNote(id: Long, l: Lifted, ids: IdOf): Note {
        val f = Fields(l.fields)
        return Note(
            id = id,
            body = f.string("body").orEmpty(),
            status = NoteStatus.fromCode(f.string("status") ?: NoteStatus.OPEN.code),
            convertedTaskId = f.string("convertedTaskId")?.let { ids.id(RecordKind.TASK, it) },
            createdAt = l.createdAt,
            updatedAt = l.updatedAt ?: l.createdAt,
        )
    }

    fun buildCalendar(id: Long, l: Lifted): CalendarSource {
        val f = Fields(l.fields)
        return CalendarSource(
            id = id,
            name = f.string("name").orEmpty(),
            hideTitles = f.bool("hideTitles"),
            importedAt = f.string("importedAt")?.let(Instant::parse) ?: l.createdAt,
            createdAt = l.createdAt,
            countsAsHolidays = f.bool("holidays"),
        )
    }

    /** Une journée entière ; `null` si son calendrier est inconnu ici. */
    fun buildDayMark(id: Long, l: Lifted, ids: IdOf): DayMark? {
        val f = Fields(l.fields)
        val calendar = f.string("sourceId")?.let { ids.id(RecordKind.CALENDAR, it) } ?: return null
        return DayMark(
            id = id,
            title = f.string("title").orEmpty(),
            start = LocalDate.parse(f.string("start")!!),
            end = LocalDate.parse(f.string("end")!!),
            source = BlockSource.Imported(calendar, f.string("sourceUid").orEmpty()),
            createdAt = l.createdAt,
        )
    }

    /** Les réglages : les champs partagés de [shared], les champs locaux de [local] (ceux de cet appareil). */
    fun buildSettings(shared: Map<String, String>, local: Settings): Settings {
        val obj = (canonicalJson.encodeToJsonElement(Settings.serializer(), local) as JsonObject).toMutableMap()
        for (name in SyncScope.SHARED_SETTINGS) shared[name]?.let { obj[name] = canonicalJson.parseToJsonElement(it) }
        return canonicalJson.decodeFromJsonElement(Settings.serializer(), JsonObject(obj))
    }

    // --- Texte canonique --------------------------------------------------------------------------------------------

    /** JSON des valeurs : tous les champs écrits (défauts et `null` compris), compact, ordre de déclaration. */
    val canonicalJson = Json {
        encodeDefaults = true
        explicitNulls = true
        ignoreUnknownKeys = true
    }

    /** Empreinte 64 bits (FNV-1a sur l'UTF-8) d'une valeur canonique : détecte un changement, ne prouve rien. */
    fun hash(text: String): Long {
        var h = FNV_OFFSET
        for (b in text.encodeToByteArray()) h = (h xor (b.toLong() and 0xFF)) * FNV_PRIME
        return h
    }

    private const val FNV_OFFSET: Long = -3750763034362895579L // 0xCBF29CE484222325
    private const val FNV_PRIME: Long = 1099511628211L // 0x100000001B3

    private fun str(value: String?): String = if (value == null) NULL else JsonPrimitive(value).toString()
    private fun num(value: Int?): String = value?.toString() ?: NULL
    private fun ref(uids: UidOf, kind: RecordKind, id: Long?): String = str(id?.let { uids.uid(kind, it) })
    private const val NULL = "null"

    /**
     * Lecture des valeurs canoniques d'un enregistrement : scalaires JSON (`null`, nombre, booléen, chaîne) décodés à la main,
     * sans l'analyseur JSON (une fusion de 5 000 tâches en lit près de 100 000).
     */
    private class Fields(private val map: Map<String, String>) {
        fun string(name: String): String? = map[name]?.let(::scalarString)
        fun int(name: String): Int? = map[name]?.takeIf { it != NULL && !it.startsWith('"') }?.toIntOrNull()
        fun bool(name: String): Boolean = map[name] == "true"
    }

    /** Une chaîne JSON canonique (`"…"`) décodée ; `null` pour `null` ou pour tout ce qui n'est pas une chaîne. */
    internal fun scalarString(text: String): String? {
        if (text.length < 2 || text[0] != '"' || text[text.lastIndex] != '"') return null
        if (text.indexOf('\\') < 0) return text.substring(1, text.lastIndex)
        val out = StringBuilder(text.length)
        var i = 1
        while (i < text.lastIndex) {
            val c = text[i]
            if (c != '\\') { out.append(c); i++; continue }
            when (val e = text[i + 1]) {
                '"', '\\', '/' -> out.append(e)
                'b' -> out.append('\b')
                'f' -> out.append('\u000C')
                'n' -> out.append('\n')
                'r' -> out.append('\r')
                't' -> out.append('\t')
                'u' -> { out.append(text.substring(i + 2, i + 6).toInt(16).toChar()); i += 4 }
                else -> out.append(e)
            }
            i += 2
        }
        return out.toString()
    }
}
