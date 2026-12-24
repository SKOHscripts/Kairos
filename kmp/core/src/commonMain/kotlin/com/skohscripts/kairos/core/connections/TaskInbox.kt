package com.skohscripts.kairos.core.connections

import com.skohscripts.kairos.core.sync.SyncReconcile

/**
 * Ce qu'une lecture de la boîte de réception décide (docs/spec/taches-caldav.md § Inbox plan) : [capture], les tâches à créer ;
 * [markSeen], les `UID` à retenir pour ne plus jamais les prendre ; [forget], ceux que la mémoire peut oublier.
 */
data class InboxPlan(val capture: List<RemoteTask>, val markSeen: Set<String>, val forget: Set<String>)

/** Boîte de réception de tâches : chaque tâche ouverte du serveur entre une fois dans Kairos. Pur. */
object TaskInbox {
    /**
     * [remote] : **toutes** les tâches de la liste, terminées comprises, d'une lecture complète (sans quoi [InboxPlan.forget]
     * oublierait à tort). [seen] : la mémoire de la connexion. [existingUids] : les identités de synchronisation des tâches de la
     * base (vide sans synchronisation). [takeExisting] faux : la première fois, quand l'utilisateur ne veut pas des tâches déjà là.
     *
     * Une tâche terminée n'est ni prise ni retenue : rouverte plus tard, elle arrive comme une nouvelle. Une tâche dont l'identité
     * existe déjà (un autre appareil l'a prise, le fichier lié l'a apportée) est retenue sans être recréée.
     */
    fun plan(remote: List<RemoteTask>, seen: Set<String>, existingUids: Set<String>, takeExisting: Boolean): InboxPlan {
        val unique = remote.distinctBy { it.uid }
        val fresh = unique.filter { it.open && it.uid !in seen }
        val onServer = unique.mapTo(HashSet()) { it.uid }
        return InboxPlan(
            capture = if (takeExisting) fresh.filter { inboxUid(it.uid) !in existingUids } else emptyList(),
            markSeen = fresh.mapTo(LinkedHashSet()) { it.uid },
            forget = seen.filterTo(LinkedHashSet()) { it !in onServer },
        )
    }

    /**
     * Identité de synchronisation d'une tâche reçue : `vtodo:<UID>`, ou son empreinte au-delà de 100 caractères
     * (docs/spec/synchronisation.md § Identité). Sans le compte ni la liste : deux appareils qui prennent la même tâche lui
     * donnent la même identité, et le fichier lié n'en garde qu'une.
     */
    fun inboxUid(remoteUid: String): String = SyncReconcile.bounded("vtodo:$remoteUid")
}
