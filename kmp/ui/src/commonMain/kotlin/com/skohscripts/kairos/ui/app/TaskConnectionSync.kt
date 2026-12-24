package com.skohscripts.kairos.ui.app

import com.skohscripts.kairos.core.connections.ConnectionError
import com.skohscripts.kairos.core.connections.SyncSchedule
import com.skohscripts.kairos.core.connections.TaskConnection
import com.skohscripts.kairos.core.connections.TaskConnectionRole
import com.skohscripts.kairos.data.KairosRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Passage d'une connexion de tâches CalDAV (docs/spec/taches-caldav.md § Synchronisation) : la boîte de réception lit sa liste,
 * puis le dépôt prend chaque nouvelle tâche ouverte une fois ; le miroir vérifie que sa liste est là, puis écrit ce qui a changé
 * et efface ce qui n'est plus à publier (docs/spec/caldav-task-mirror.md § Synchronisation). Même calendrier que les calendriers
 * en ligne (`SyncSchedule`), et même verrou [mutex] que [ConnectionSync] : un seul transport à la fois.
 *
 * Secrets : `remote:task:<id>` (l'adresse de la liste) et `account:<compte>` (partagé avec les calendriers du même compte).
 * [untitled] : le titre traduit d'une tâche reçue sans titre, lu au moment de la capture.
 */
class TaskConnectionSync(
    private val repository: KairosRepository,
    private val secrets: SecretStore,
    private val caldav: CalDavClient,
    private val untitled: suspend () -> String,
    private val now: () -> Instant = { Clock.System.now() },
    private val zone: TimeZone = TimeZone.currentSystemDefault(),
    private val mutex: Mutex = Mutex(),
) {
    private fun url(connection: TaskConnection): String? = secrets.get(urlKey(connection.id))

    private fun account(connection: TaskConnection): CalDavAccount? = CalDavAccount.fromJson(secrets.get("account:${connection.account}"))

    private fun hasSecrets(connection: TaskConnection): Boolean = url(connection) != null && account(connection) != null

    suspend fun run(connectionId: Long, force: Boolean): Unit = mutex.withLock {
        val connection = repository.taskConnections.value.firstOrNull { it.id == connectionId } ?: return@withLock
        val instant = now()
        if (!connection.syncEnabled) return@withLock
        val url = url(connection)
        val account = account(connection)
        if (url == null || account == null) {
            if (connection.lastError != ConnectionError.NO_SECRET) failed(connection, ConnectionError.NO_SECRET, null, instant)
            return@withLock
        }
        if (!SyncSchedule.due(connection, instant, force, true)) return@withLock
        try {
            when (connection.role) {
                TaskConnectionRole.INBOX -> withTimeout(60_000) {
                    when (val read = caldav.readTasks(connectionId, account, url, zone)) {
                        CalDavClient.TaskRead.GateClosed -> Unit
                        is CalDavClient.TaskRead.Failed -> failed(connection, read.error, read.retryAfterSeconds, instant)
                        is CalDavClient.TaskRead.Success -> repository.captureInboxTasks(connectionId, read.tasks, untitled(), instant)
                    }
                }
                TaskConnectionRole.MIRROR -> publish(connection, account, url, instant)
            }
        } catch (e: TimeoutCancellationException) {
            failed(connection, ConnectionError.OFFLINE, null, instant)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Comme pour un calendrier : une panne (lecture, stockage, transport) est un échec de cette connexion, rejoué plus tard.
            failed(connection, ConnectionError.UNAVAILABLE, null, instant)
        }
        Unit
    }

    suspend fun runDue(now: Instant) {
        for (connection in repository.taskConnections.value) {
            val hasSecret = hasSecrets(connection)
            if ((connection.syncEnabled && !hasSecret && connection.lastError != ConnectionError.NO_SECRET) ||
                SyncSchedule.due(connection, now, false, hasSecret)) {
                try {
                    run(connection.id, force = false)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // `run` a déjà noté ce qu'il pouvait ; les autres connexions passent quand même.
                }
            }
        }
    }

    /**
     * Passage d'un miroir. D'abord la liste (`PROPFIND` de profondeur 0) : un passage sans rien à écrire sait ainsi que le
     * serveur répond et que la liste existe. Puis le plan du dépôt : chaque écriture, chaque effacement, une requête à la fois,
     * hors du verrou de la base. L'état n'avance que de ce que le serveur a accepté, par lots de [BATCH] : une panne en route
     * garde ce qui est fait et rejoue le reste. Un objet refusé ne fait pas échouer le passage : il est compté et retenté.
     * Pas de délai global, une première publication peut compter des centaines d'objets : chaque requête a le sien.
     */
    private suspend fun publish(connection: TaskConnection, account: CalDavAccount, url: String, instant: Instant) {
        when (val check = withTimeout(60_000) { caldav.checkList(connection.id, account, url) }) {
            CalDavClient.Write.Done, is CalDavClient.Write.Refused -> Unit
            CalDavClient.Write.GateClosed -> return
            is CalDavClient.Write.Failed -> return failed(connection, check.error, check.retryAfterSeconds, instant)
        }
        val plan = repository.mirrorPlan(connection.id, instant.toLocalDateTime(zone).date, zone, instant) ?: return
        val written = LinkedHashMap<String, String>()
        val deleted = ArrayList<String>()
        var refused = 0
        suspend fun flush(done: Int?) {
            repository.recordMirrorPass(connection.id, written.toMap(), deleted.toList(), done, instant)
            written.clear()
            deleted.clear()
        }
        // `null` : continuer ; sinon le passage s'arrête, sur une fermeture de la porte (`GateClosed`) ou une panne.
        suspend fun apply(result: CalDavClient.Write, onDone: () -> Unit): CalDavClient.Write? {
            when (result) {
                CalDavClient.Write.Done -> onDone()
                is CalDavClient.Write.Refused -> refused++
                CalDavClient.Write.GateClosed, is CalDavClient.Write.Failed -> return result
            }
            if (written.size + deleted.size >= BATCH) flush(null)
            return null
        }
        var stopped: CalDavClient.Write? = null
        for (put in plan.put) {
            stopped = apply(withTimeout(60_000) { caldav.putTask(connection.id, account, url, put.name, put.text) }) { written[put.name] = put.hash }
            if (stopped != null) break
        }
        if (stopped == null) for (name in plan.delete) {
            stopped = apply(withTimeout(60_000) { caldav.deleteObject(connection.id, account, url, name) }) { deleted += name }
            if (stopped != null) break
        }
        when (val end = stopped) {
            null -> flush(refused)
            is CalDavClient.Write.Failed -> {
                flush(null)
                failed(connection, end.error, end.retryAfterSeconds, instant)
            }
            // La synchronisation coupée, ou la connexion retirée, en cours de passage : ce qui est fait reste noté.
            else -> flush(null)
        }
    }

    private suspend fun failed(connection: TaskConnection, error: ConnectionError, retryAfter: Long?, instant: Instant) {
        val failure = SyncSchedule.afterFailure(connection, error, retryAfter, instant)
        repository.recordTaskSyncFailure(connection.id, error, instant, failure.failures, failure.nextAttemptAt)
    }

    companion object {
        /** Écritures d'un miroir notées ensemble dans son état : assez petit pour qu'une panne en rejoue peu. */
        private const val BATCH = 25

        /** Clé du secret qui garde l'adresse de la liste : jamais dans la base, elle contient souvent l'identifiant. */
        fun urlKey(connectionId: Long): String = "remote:task:$connectionId"
    }
}
