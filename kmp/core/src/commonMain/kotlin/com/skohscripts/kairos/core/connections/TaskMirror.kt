package com.skohscripts.kairos.core.connections

import com.skohscripts.kairos.core.engine.SpentReview
import com.skohscripts.kairos.core.model.KairosSnapshot
import com.skohscripts.kairos.core.model.Task
import com.skohscripts.kairos.core.model.TaskSpace
import com.skohscripts.kairos.core.model.TaskStatus
import com.skohscripts.kairos.core.sync.RecordKind
import com.skohscripts.kairos.core.sync.SyncRecords
import com.skohscripts.kairos.core.sync.SyncReconcile
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlin.time.Instant

/** Un objet à écrire dans la liste du miroir : son [name] (`<16 chiffres hexadécimaux>.ics`), son [text] iCalendar et son [hash]. */
data class MirrorPut(val name: String, val text: String, val hash: String)

/** Ce qu'un passage du miroir doit faire (docs/spec/caldav-task-mirror.md R9) : [put], les objets à écrire ; [delete], les noms à effacer. */
data class MirrorPlan(val put: List<MirrorPut>, val delete: List<String>)

/**
 * Miroir de tâches : Kairos publie ses tâches Perso dans une liste CalDAV qu'il est seul à écrire et qu'il ne relit jamais
 * (docs/spec/caldav-task-mirror.md). Pur : ni requête ni horloge.
 */
object TaskMirror {
    /** Une tâche terminée reste publiée tant que le jour où elle l'a été date de moins de [DONE_DAYS] jours (R7). */
    const val DONE_DAYS = 30

    private val OWN_NAME = Regex("[0-9a-f]{16}\\.ics")

    /**
     * Les tâches à publier, par identifiant : celles de l'espace Perso, à faire, ou terminées depuis moins de [DONE_DAYS] jours
     * dans [zone]. Jamais une tâche archivée, une tâche d'équipe, ni une tâche reçue d'un manager (`origin`), qui reste le
     * travail de l'équipe. Le jour où une tâche a été terminée est celui de son dernier changement (`SpentReview.doneOn`).
     */
    fun scope(snapshot: KairosSnapshot, today: LocalDate, zone: TimeZone): List<Task> = snapshot.tasks.filter { task ->
        task.space == TaskSpace.PERSONAL && task.origin == null && when (task.status) {
            TaskStatus.TODO -> true
            TaskStatus.DONE -> SpentReview.doneOn(task, zone).daysUntil(today) < DONE_DAYS
            TaskStatus.ARCHIVED -> false
        }
    }.sortedBy { it.id }

    /**
     * Identité publiée d'une tâche (R13) : celle de la synchronisation par fichier lié ([uids], par identifiant local), sinon
     * celle que son activation lui donnerait (`legacy:task:<id>:<createdAt>`), pour qu'activer plus tard ne renomme rien.
     */
    fun uid(task: Task, uids: Map<Long, String>): String = uids[task.id] ?: SyncReconcile.legacyUid(RecordKind.TASK, task.id, task.createdAt)

    /** Nom de l'objet d'une tâche dans la liste : l'empreinte de son identité, en 16 chiffres hexadécimaux, puis `.ics`. */
    fun name(uid: String): String = hex(uid) + ".ics"

    /** Vrai pour un nom que [name] a pu donner : c'est à lui qu'une liste déjà publiée par Kairos se reconnaît (R4). */
    fun isOwnName(name: String): Boolean = OWN_NAME.matches(name)

    /**
     * [tasks] : la portée ([scope]). [items] : l'état du miroir, l'empreinte de ce qui a été écrit sous chaque nom (vide pour
     * un objet repris d'une liste déjà publiée). Une tâche est écrite quand son empreinte diffère, un nom est effacé quand
     * plus aucune tâche de la portée ne le porte. L'empreinte couvre le texte **sans** `DTSTAMP` ni `LAST-MODIFIED` : l'heure du
     * passage ne réécrit rien, un champ qui n'est pas publié non plus. Le parent n'est écrit que s'il est publié lui aussi.
     * Deux identités de même empreinte (jamais, en pratique) : la tâche de plus petit identifiant est publiée, l'autre non.
     */
    fun plan(tasks: List<Task>, uids: Map<Long, String>, items: Map<String, String>, withDescriptions: Boolean, stamp: Instant): MirrorPlan {
        val ordered = tasks.sortedBy { it.id }
        val published = ordered.associate { it.id to uid(it, uids) }
        val wanted = LinkedHashSet<String>()
        val put = ArrayList<MirrorPut>()
        for (task in ordered) {
            val uid = published.getValue(task.id)
            val name = name(uid)
            if (!wanted.add(name)) continue
            val parent = task.parentId?.let { published[it] }
            val hash = hex(VTodo.write(task, uid, parent, withDescriptions, stamp = null))
            if (items[name] != hash) put += MirrorPut(name, VTodo.write(task, uid, parent, withDescriptions, stamp), hash)
        }
        return MirrorPlan(put, items.keys.filter { it !in wanted }.sorted())
    }

    /** Empreinte FNV-1a 64 bits, celle des champs de `core/sync`, en 16 chiffres hexadécimaux. */
    private fun hex(text: String): String = SyncRecords.hash(text).toULong().toString(16).padStart(16, '0')
}
