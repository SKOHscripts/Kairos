package com.skohscripts.kairos.core.sync

import com.skohscripts.kairos.core.engine.RecurrenceMigration
import com.skohscripts.kairos.core.model.BlockSource
import com.skohscripts.kairos.core.model.KairosSnapshot
import com.skohscripts.kairos.core.model.Settings
import com.skohscripts.kairos.core.model.TaskSpace

/**
 * Genre d'un enregistrement synchronisé (docs/spec/synchronisation.md § Portée). [code] : nom stable du fichier et des tables
 * `sync_*` (jamais renommé). Un `uid` est unique **par genre** ([RecordRef]).
 */
enum class RecordKind(val code: String) {
    CALENDAR("calendar"),
    TASK("task"),
    BLOCK("block"),
    NOTE("note"),
    SESSION("session"),
    EXCEPTION("exception"),
    DEPENDENCY("dependency"),
    DAYMARK("daymark"),
    /** Dérangements (4.5.0, docs/spec/derangements.md) : données personnelles, toujours dans la portée. */
    INTERRUPTION("interruption"),
    /**
     * Images des notes (4.6.0, docs/spec/notes-images.md § Synchronisation) : **dernier** genre, sa note est construite avant lui ;
     * immuables, toujours dans la portée. Jamais avant un genre existant : le rang ordonne les `RecordRef`.
     */
    NOTE_IMAGE("noteImage"),
    /**
     * Notes vocales des notes (docs/spec/notes-vocales.md § Synchronisation) : après les images, sa note est construite avant
     * lui ; immuables, toujours dans la portée.
     */
    NOTE_AUDIO("noteAudio"),
    ;

    companion object {
        fun fromCode(code: String): RecordKind? = entries.firstOrNull { it.code == code }
    }
}

/** Identité d'un enregistrement sur tous les appareils : son genre et son `uid`. */
data class RecordRef(val kind: RecordKind, val uid: String) : Comparable<RecordRef> {
    override fun compareTo(other: RecordRef): Int = compareValuesBy(this, other, { it.kind.ordinal }, { it.uid })
}

/**
 * Portée de la synchronisation (docs/spec/synchronisation.md § Portée) : **une seule définition**, utilisée par la
 * réconciliation, la fusion et l'export. Pure ; ne dépend jamais de l'appareil.
 *
 * L'espace Équipe n'est **jamais** dans la portée : tâches d'équipe, tâches reçues d'un manager, membres, absences, journal,
 * scénarios, réglages d'équipe. C'est ce qui garantit qu'aucune donnée d'équipe ne peut entrer dans une base solo par une fusion.
 */
object SyncScope {
    /** Longueur maximale d'un `uid` (validé à la lecture d'un fichier). */
    const val MAX_UID = 100

    /** Réglages propres à l'appareil, jamais fusionnés : présentation, notifications, guide et équipe. */
    val LOCAL_SETTINGS: Set<String> = setOf(
        "language", "themeColor", "themeMode", "uiStyle", "textZoom", "updateCheckEnabled", "timerAlertSound", "reminders", "guide", "team",
        // Mémoire d'un interrupteur de la fiche (issue #209) : une habitude de saisie, pas un réglage du planning.
        "subtaskChain",
        // Pli de la carte « Ta journée » (issue #274) : une préférence d'affichage de cet appareil.
        "dayBriefFolded",
        // Période du Bilan (mode « Période ») : un choix d'affichage de cet appareil.
        "recapPeriod",
        // Mini-fenêtre du chrono (issue #324) : un comportement de l'écran de cet ordinateur.
        "miniTimerOnMinimize",
        // Dates des derniers paquets reçus (issue #397) : les tâches reçues ne quittent pas cet appareil.
        "receivedPacks",
    )

    /**
     * Réglages partagés : tous les champs de premier niveau de [Settings] sauf [LOCAL_SETTINGS]. Un champ ajouté plus tard à
     * `Settings` est donc **partagé par défaut** (`SyncScopeTest.everySettingIsClassified`). Ordre : celui de la déclaration.
     */
    val SHARED_SETTINGS: List<String> = Settings.serializer().descriptor.let { d ->
        (0 until d.elementsCount).map(d::getElementName).filter { it !in LOCAL_SETTINGS }
    }

    /** Champs d'une tâche propres à l'appareil (équipe, échanges) : jamais fusionnés ; une tâche qui arrive les prend par défaut. */
    val TASK_LOCAL_FIELDS: Set<String> = setOf(
        "space", "assigneeId", "progressPercent", "startedOn", "teamUid", "origin", "originRemoved", "reportedMinutes",
        "teamExcluded", "noteOut", "noteIn", "proposedTo",
    )

    /**
     * Les enregistrements de [snapshot] dans la portée, par genre. [data] (l'état de synchronisation de cette base) fait entrer
     * les sessions d'une tâche **supprimée** dont l'identité est gardée (fantôme, issue #193) : sans lui, une session ne suit
     * que sa tâche. Une session d'une tâche qui existe hors de la portée (équipe, reçue) reste toujours dehors.
     *
     * Tâches et créneaux sont vus **d'avant la 4.8** (docs/spec/recurrence.md R29) : une règle qui a un code d'avant la 4.8 s'y
     * lit avec ce code ([RecurrenceMigration.legacyTask], [RecurrenceMigration.legacyBlock]), comme un appareil en 4.7 la lit ;
     * la réconciliation, la fusion et les `uid` ne voient donc rien de la réécriture des séries, et le résultat d'une fusion est
     * réécrit par le dépôt.
     */
    fun of(snapshot: KairosSnapshot, data: SyncData? = null): Scoped {
        val tasks = snapshot.tasks.filter { it.space == TaskSpace.PERSONAL && it.origin == null }.map(RecurrenceMigration::legacyTask)
        val taskIds = tasks.mapTo(HashSet()) { it.id }
        val phantoms = data?.uids?.get(RecordKind.TASK)?.keys.orEmpty().let { known ->
            if (known.isEmpty()) emptySet() else snapshot.tasks.mapTo(HashSet()) { it.id }.let { present -> known.filterTo(HashSet()) { it !in present } }
        }
        val calendarIds = snapshot.calendarSources.mapTo(HashSet()) { it.id }
        return Scoped(
            calendars = snapshot.calendarSources,
            tasks = tasks,
            blocks = snapshot.timeBlocks.filter { b -> b.source.let { it == null || (it is BlockSource.Imported && it.calendarId in calendarIds) } }
                .map(RecurrenceMigration::legacyBlock),
            notes = snapshot.notes,
            sessions = snapshot.workSessions.filter { it.taskId in taskIds || it.taskId in phantoms },
            exceptions = snapshot.blockExceptions,
            dependencies = snapshot.dependencies.filter { it.taskId in taskIds && it.blockerId in taskIds },
            dayMarks = snapshot.dayMarks.filter { m -> (m.source as? BlockSource.Imported)?.calendarId in calendarIds },
            interruptions = snapshot.interruptions,
            noteImages = snapshot.noteImages,
            noteAudios = snapshot.noteAudios,
        )
    }

    /** Le contenu de la portée, genre par genre (listes dans l'ordre du snapshot). */
    data class Scoped(
        val calendars: List<com.skohscripts.kairos.core.model.CalendarSource>,
        val tasks: List<com.skohscripts.kairos.core.model.Task>,
        val blocks: List<com.skohscripts.kairos.core.model.TimeBlock>,
        val notes: List<com.skohscripts.kairos.core.model.Note>,
        val sessions: List<com.skohscripts.kairos.core.model.WorkSession>,
        val exceptions: List<com.skohscripts.kairos.core.model.BlockException>,
        val dependencies: List<com.skohscripts.kairos.core.model.TaskDependency>,
        val dayMarks: List<com.skohscripts.kairos.core.model.DayMark>,
        val interruptions: List<com.skohscripts.kairos.core.model.Interruption> = emptyList(),
        val noteImages: List<com.skohscripts.kairos.core.model.NoteImage> = emptyList(),
        val noteAudios: List<com.skohscripts.kairos.core.model.NoteAudio> = emptyList(),
    ) {
        /** Identifiants locaux par genre. */
        fun ids(kind: RecordKind): List<Long> = when (kind) {
            RecordKind.CALENDAR -> calendars.map { it.id }
            RecordKind.TASK -> tasks.map { it.id }
            RecordKind.BLOCK -> blocks.map { it.id }
            RecordKind.NOTE -> notes.map { it.id }
            RecordKind.SESSION -> sessions.map { it.id }
            RecordKind.EXCEPTION -> exceptions.map { it.id }
            RecordKind.DEPENDENCY -> dependencies.map { it.id }
            RecordKind.DAYMARK -> dayMarks.map { it.id }
            RecordKind.INTERRUPTION -> interruptions.map { it.id }
            RecordKind.NOTE_IMAGE -> noteImages.map { it.id }
            RecordKind.NOTE_AUDIO -> noteAudios.map { it.id }
        }

        val size: Int get() = RecordKind.entries.sumOf { ids(it).size }
    }
}
