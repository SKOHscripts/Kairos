package com.skohscripts.kairos.ui.app

import com.skohscripts.kairos.core.connections.ConnectionError
import com.skohscripts.kairos.core.connections.SyncSchedule
import com.skohscripts.kairos.core.connections.TaskConnection
import com.skohscripts.kairos.data.KairosRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout
import kotlinx.datetime.TimeZone
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Passage d'une connexion de tâches CalDAV (docs/spec/taches-caldav.md § Synchronisation) : la boîte de réception lit sa liste,
 * puis le dépôt prend chaque nouvelle tâche ouverte une fois. Même calendrier que les calendriers en ligne (`SyncSchedule`), et
 * même verrou [mutex] que [ConnectionSync] : un seul transport à la fois.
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
            withTimeout(60_000) {
                when (val read = caldav.readTasks(connectionId, account, url, zone)) {
                    CalDavClient.TaskRead.GateClosed -> Unit
                    is CalDavClient.TaskRead.Failed -> failed(connection, read.error, read.retryAfterSeconds, instant)
                    is CalDavClient.TaskRead.Success -> repository.captureInboxTasks(connectionId, read.tasks, untitled(), instant)
                }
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

    private suspend fun failed(connection: TaskConnection, error: ConnectionError, retryAfter: Long?, instant: Instant) {
        val failure = SyncSchedule.afterFailure(connection, error, retryAfter, instant)
        repository.recordTaskSyncFailure(connection.id, error, instant, failure.failures, failure.nextAttemptAt)
    }

    companion object {
        /** Clé du secret qui garde l'adresse de la liste : jamais dans la base, elle contient souvent l'identifiant. */
        fun urlKey(connectionId: Long): String = "remote:task:$connectionId"
    }
}
