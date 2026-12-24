package com.skohscripts.kairos.ui.app

import com.skohscripts.kairos.core.KairosBuild
import com.skohscripts.kairos.core.calendar.CalendarImport
import com.skohscripts.kairos.core.calendar.ImportedCalendars
import com.skohscripts.kairos.core.connections.CalendarConnection
import com.skohscripts.kairos.core.connections.ConnectionKind
import com.skohscripts.kairos.core.connections.HttpPolicy
import com.skohscripts.kairos.core.connections.SyncInterval
import com.skohscripts.kairos.core.connections.TaskConnection
import com.skohscripts.kairos.core.connections.TaskConnectionRole
import com.skohscripts.kairos.data.ExportCodec
import com.skohscripts.kairos.data.KairosRepository
import com.skohscripts.kairos.ui.generated.resources.Res
import com.skohscripts.kairos.ui.generated.resources.app_name
import com.skohscripts.kairos.ui.generated.resources.task_untitled
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant
import org.jetbrains.compose.resources.getString

class DefaultOnlineConnections(
    private val repository: KairosRepository,
    private val backups: BackupStore,
    http: HttpFetcher,
    private val secrets: SecretStore,
    scope: CoroutineScope,
    private val now: () -> Instant = { Clock.System.now() },
    override val browser: Boolean = false,
    /** Titre d'une tâche reçue sans titre (docs/spec/taches-caldav.md R16), dans la langue de l'application. */
    untitled: suspend () -> String = { getString(Res.string.task_untitled) },
    /** Nom de la liste qu'un miroir crée (docs/spec/caldav-task-mirror.md R3) : celui de l'application. */
    private val mirrorListName: suspend () -> String = { getString(Res.string.app_name) },
    /** Les 8 chiffres hexadécimaux de l'adresse d'une liste créée (`kairos-<8 chiffres>/`), tirés au hasard. */
    private val mirrorSlug: () -> String = { kotlin.random.Random.nextBytes(4).joinToString("") { (it.toInt() and 0xFF).toString(16).padStart(2, '0') } },
) : OnlineConnections {
    private val gate = OnlineGate(http, repository)
    private val caldav = CalDavClient(gate)
    private val mutations = Mutex()
    // Un seul transport à la fois, calendriers et tâches confondus.
    private val syncLock = Mutex()
    private val taskSync = TaskConnectionSync(repository, secrets, caldav, untitled, now, mutex = syncLock)
    val sync = ConnectionSync(repository, gate, secrets, now, caldav = caldav, tasks = taskSync, mutex = syncLock)
    override val connections = repository.connections
    override val taskConnections = repository.taskConnections
    override val secretLevel get() = secrets.level

    override suspend fun previewIcs(link: String, confirmedInsecure: Boolean, acceptedRedirectHost: String?): IcsPreviewResult {
        val zone = TimeZone.currentSystemDefault()
        val today = now().toLocalDateTime(zone).date
        return try {
            withTimeout(60_000) {
                when (val result = gate.preview(link, confirmedInsecure, acceptedRedirectHost, today)) {
                    OnlineGate.Result.GateClosed -> IcsPreviewResult.Failed(com.skohscripts.kairos.core.connections.ConnectionError.UNSUPPORTED, HttpPolicy.host(link))
                    is OnlineGate.Result.Failed -> IcsPreviewResult.Failed(result.error, HttpPolicy.host(link))
                    is OnlineGate.Result.Confirm -> IcsPreviewResult.NeedsConfirmation(result.kind, result.host)
                    is OnlineGate.Result.Success -> {
                        val plan = withContext(Dispatchers.Default) { CalendarImport.plan(result.text, today, zone) }
                        // L'adresse gardée (lien demandé, ou finale après des redirections permanentes seulement) fixe l'hôte de
                        // la connexion et son consentement HTTP ; une redirection acceptée vers un autre hôte est rejouée.
                        val host = HttpPolicy.host(result.storedUrl).orEmpty()
                        val name = plan.name ?: host
                        val existing = ImportedCalendars.named(repository.snapshot.value, name)
                        IcsPreviewResult.Ready(name, plan, host,
                            existing != null && connections.value.none { it.sourceId == existing.id },
                            result.storedUrl.startsWith("http://"), acceptedRedirectHost, result.storedUrl, result.response.headers["etag"])
                    }
                }
            }
        } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
            IcsPreviewResult.Failed(com.skohscripts.kairos.core.connections.ConnectionError.OFFLINE, HttpPolicy.host(link))
        } catch (e: IllegalArgumentException) {
            IcsPreviewResult.Failed(com.skohscripts.kairos.core.connections.ConnectionError.NOT_CALENDAR, HttpPolicy.host(link))
        }
    }

    override suspend fun addIcs(preview: IcsPreviewResult.Ready, name: String, hideTitles: Boolean, holidays: Boolean): Long? = mutations.withLock {
        if (name.isBlank()) return@withLock null
        val instant = now()
        backups.save("avant-import-${instant.toEpochMilliseconds()}.json", ExportCodec.encode(repository.snapshot.value, KairosBuild.VERSION_NAME, instant))
        var secretId: Long? = null
        try {
            repository.connectCalendar(name, hideTitles, preview.plan, instant.toLocalDateTime(TimeZone.currentSystemDefault()).date,
                CalendarConnection(0, ConnectionKind.URL, host = preview.host, lastAttemptAt = instant, lastSyncAt = instant,
                    etag = preview.etag, plannedOn = instant.toLocalDateTime(TimeZone.currentSystemDefault()).date.toString(),
                    insecureConfirmed = preview.insecure, redirectHost = preview.redirectHost), instant,
                beforeCommit = { id -> secretId = id; secrets.put("url:$id", preview.url) }, holidays = holidays)
        } catch (e: Throwable) {
            secretId?.let { secrets.delete("url:$it") }
            throw e
        }
    }

    override suspend fun syncNow(sourceId: Long) = sync.run(sourceId, force = true)

    override suspend fun setSyncEnabled(sourceId: Long, enabled: Boolean) {
        mutations.withLock { repository.updateConnection(sourceId) { it.copy(syncEnabled = enabled) } }
    }

    override suspend fun setInterval(sourceId: Long, interval: SyncInterval) {
        mutations.withLock { repository.updateConnection(sourceId) { it.copy(interval = interval) } }
    }

    override suspend fun replaceIcsLink(sourceId: Long, link: String, confirmedInsecure: Boolean, acceptedRedirectHost: String?): IcsPreviewResult {
        val preview = previewIcs(link, confirmedInsecure, acceptedRedirectHost)
        if (preview !is IcsPreviewResult.Ready) return preview
        mutations.withLock {
            if (connections.value.none { it.sourceId == sourceId }) return preview
            val key = "url:$sourceId"
            val old = secrets.get(key)
            try {
                secrets.put(key, preview.url)
                repository.updateConnection(sourceId) {
                    it.copy(host = preview.host, insecureConfirmed = preview.insecure, redirectHost = preview.redirectHost,
                        etag = null, plannedOn = null, lastError = null, failures = 0, nextAttemptAt = null)
                }
            } catch (e: Throwable) {
                if (old == null) secrets.delete(key) else secrets.put(key, old)
                throw e
            }
        }
        syncNow(sourceId)
        return preview
    }

    override suspend fun discoverCalDav(account: CalDavAccount): CalDavClient.Discovery = try {
        withTimeout(120_000) { caldav.discover(account) }
    } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
        CalDavClient.Discovery.Failed(com.skohscripts.kairos.core.connections.ConnectionError.OFFLINE, HttpPolicy.host(account.server))
    }

    override suspend fun previewCalDav(account: CalDavAccount, host: String, calendars: List<CalDavCalendar>): List<CalDavPreview> {
        val zone = TimeZone.currentSystemDefault()
        val today = now().toLocalDateTime(zone).date
        return calendars.map { calendar ->
            try {
                withTimeout(60_000) {
                    when (val read = caldav.preview(account, host, calendar, today)) {
                        is CalDavClient.Read.Success -> CalDavPreview(calendar, withContext(Dispatchers.Default) { CalendarImport.plan(read.text, today, zone) }, null)
                        is CalDavClient.Read.Failed -> CalDavPreview(calendar, null, read.error, read.detail)
                        CalDavClient.Read.GateClosed -> CalDavPreview(calendar, null, com.skohscripts.kairos.core.connections.ConnectionError.UNSUPPORTED)
                    }
                }
            } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
                CalDavPreview(calendar, null, com.skohscripts.kairos.core.connections.ConnectionError.OFFLINE)
            } catch (e: IllegalArgumentException) {
                CalDavPreview(calendar, null, com.skohscripts.kairos.core.connections.ConnectionError.NOT_CALENDAR)
            }
        }
    }

    override suspend fun addCalDav(account: CalDavAccount, host: String, previews: List<CalDavPreview>, hideTitles: Boolean, holidays: Set<String>): List<Long> = mutations.withLock {
        val ready = previews.filter { it.plan != null }
        if (ready.isEmpty()) return@withLock emptyList()
        val instant = now()
        val today = instant.toLocalDateTime(TimeZone.currentSystemDefault()).date
        backups.save("avant-import-${instant.toEpochMilliseconds()}.json", ExportCodec.encode(repository.snapshot.value, KairosBuild.VERSION_NAME, instant))
        // Un compte par ajout, partagé par les calendriers cochés ensemble ; jamais réutilisé d'un ajout de calendriers à l'autre.
        val key = newAccountKey()
        secrets.put("account:$key", account.toJson())
        val added = mutableListOf<Long>()
        try {
            for (preview in ready) {
                var secretId: Long? = null
                try {
                    repository.connectCalendar(preview.calendar.name, hideTitles, preview.plan!!, today,
                        CalendarConnection(0, ConnectionKind.CALDAV, host = host, account = key, lastAttemptAt = instant, lastSyncAt = instant),
                        instant, holidays = preview.calendar.url in holidays,
                        beforeCommit = { id -> secretId = id; secrets.put("remote:$id", preview.calendar.url) })?.let { added += it }
                } catch (e: Throwable) {
                    secretId?.let { secrets.delete("remote:$it") }
                    throw e
                }
            }
        } finally {
            // Aucun calendrier ajouté : le compte ne sert à rien et ne reste pas dans le magasin.
            if (added.isEmpty()) secrets.delete("account:$key")
        }
        added
    }

    override suspend fun changeCalDavPassword(sourceId: Long, password: String) {
        val key = connections.value.firstOrNull { it.sourceId == sourceId && it.kind == ConnectionKind.CALDAV }?.account ?: return
        changePassword(key, password)
    }

    override suspend fun changeTaskPassword(connectionId: Long, password: String) {
        changePassword(taskConnections.value.firstOrNull { it.id == connectionId }?.account ?: return, password)
    }

    /** Le compte est partagé : ses calendriers et ses connexions de tâches oublient leur erreur, puis repartent. */
    private suspend fun changePassword(key: String, password: String) {
        mutations.withLock {
            val account = CalDavAccount.fromJson(secrets.get("account:$key")) ?: return
            secrets.put("account:$key", account.copy(password = password).toJson())
            for (connection in connections.value.filter { it.account == key }) {
                repository.updateConnection(connection.sourceId) { it.copy(lastError = null, failures = 0, nextAttemptAt = null) }
            }
            for (connection in taskConnections.value.filter { it.account == key }) {
                repository.updateTaskConnection(connection.id) { it.copy(lastError = null, failures = 0, nextAttemptAt = null) }
            }
        }
        for (connection in connections.value.filter { it.account == key }) syncNow(connection.sourceId)
        for (connection in taskConnections.value.filter { it.account == key }) syncTasksNow(connection.id)
    }

    override suspend fun disconnect(sourceId: Long) {
        mutations.withLock { eraseSecrets(sourceId); repository.disconnectCalendar(sourceId) }
    }

    override suspend fun remove(sourceId: Long) {
        mutations.withLock { eraseSecrets(sourceId); repository.removeCalendar(sourceId) }
    }

    private fun eraseSecrets(sourceId: Long) {
        val connection = connections.value.firstOrNull { it.sourceId == sourceId }
        secrets.delete("url:$sourceId")
        secrets.delete("remote:$sourceId")
        connection?.account?.takeIf { accountUnused(it, exceptSource = sourceId) }?.let { secrets.delete("account:$it") }
    }

    /** Un compte reste tant qu'un calendrier ou une connexion de tâches s'en sert (docs/spec/taches-caldav.md § Data model). */
    private fun accountUnused(key: String, exceptSource: Long? = null, exceptTask: Long? = null): Boolean =
        connections.value.none { it.sourceId != exceptSource && it.account == key } &&
            taskConnections.value.none { it.id != exceptTask && it.account == key }

    private fun newAccountKey(): String =
        "caldav-" + kotlin.random.Random.nextBytes(8).joinToString("") { (it.toInt() and 0xFF).toString(16).padStart(2, '0') }

    private fun resolve(signIn: CalDavSignIn): CalDavAccount? = when (signIn) {
        is CalDavSignIn.Typed -> signIn.account
        is CalDavSignIn.Saved -> CalDavAccount.fromJson(secrets.get("account:${signIn.key}"))
    }

    /** Adresses des listes déjà reliées à une connexion de tâches de cet appareil ; [role] : de ce rôle seulement. */
    private fun usedTaskLists(role: TaskConnectionRole? = null): Set<String> =
        taskConnections.value.filter { role == null || it.role == role }.mapNotNullTo(HashSet()) { secrets.get(TaskConnectionSync.urlKey(it.id)) }

    override suspend fun savedCalDavAccounts(): List<SavedCalDavAccount> = mutations.withLock {
        val seen = HashSet<Pair<String, String>>()
        (connections.value.mapNotNull { it.account } + taskConnections.value.map { it.account }).distinct().mapNotNull { key ->
            val account = CalDavAccount.fromJson(secrets.get("account:$key")) ?: return@mapNotNull null
            // Chaque ajout de calendriers crée son compte : le même serveur et le même identifiant ne sont proposés qu'une fois.
            if (!seen.add(account.server to account.user)) return@mapNotNull null
            SavedCalDavAccount(key, account.user, HttpPolicy.host(account.server).orEmpty())
        }
    }

    override suspend fun discoverTaskLists(signIn: CalDavSignIn): TaskListsResult = discoverLists(signIn, allowEmpty = false)

    override suspend fun discoverMirrorLists(signIn: CalDavSignIn): TaskListsResult = discoverLists(signIn, allowEmpty = true)

    private suspend fun discoverLists(signIn: CalDavSignIn, allowEmpty: Boolean): TaskListsResult {
        val account = resolve(signIn) ?: return TaskListsResult.Failed(com.skohscripts.kairos.core.connections.ConnectionError.NO_SECRET, null)
        return try {
            when (val found = withTimeout(120_000) { caldav.discover(account, tasks = true, allowEmpty = allowEmpty) }) {
                is CalDavClient.Discovery.Found ->
                    TaskListsResult.Found(found.host, found.calendars, usedTaskLists(), usedTaskLists(TaskConnectionRole.MIRROR), found.home)
                is CalDavClient.Discovery.Failed -> TaskListsResult.Failed(found.error, found.host, found.detail)
            }
        } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
            TaskListsResult.Failed(com.skohscripts.kairos.core.connections.ConnectionError.OFFLINE, HttpPolicy.host(account.server))
        }
    }

    override suspend fun previewInbox(signIn: CalDavSignIn, host: String, list: CalDavCalendar): InboxPreview {
        val account = resolve(signIn) ?: return InboxPreview(list, null, com.skohscripts.kairos.core.connections.ConnectionError.NO_SECRET)
        return try {
            withTimeout(60_000) {
                when (val read = caldav.previewTasks(account, host, list, TimeZone.currentSystemDefault())) {
                    is CalDavClient.TaskRead.Success -> InboxPreview(list, read.tasks.filter { it.open }.map { it.uid }.distinct(), null)
                    is CalDavClient.TaskRead.Failed -> InboxPreview(list, null, read.error, read.detail)
                    CalDavClient.TaskRead.GateClosed -> InboxPreview(list, null, com.skohscripts.kairos.core.connections.ConnectionError.UNSUPPORTED)
                }
            }
        } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
            InboxPreview(list, null, com.skohscripts.kairos.core.connections.ConnectionError.OFFLINE)
        }
    }

    override suspend fun addInbox(signIn: CalDavSignIn, host: String, preview: InboxPreview, takeExisting: Boolean): Long? {
        val id = mutations.withLock {
            val open = preview.open ?: return null
            // Une liste, une boîte de réception : une seconde lirait les mêmes tâches et les créerait en double. Et jamais la
            // liste d'un miroir : Kairos y relirait ce qu'il publie.
            if (preview.list.url in usedTaskLists()) return null
            val account = resolve(signIn) ?: return null
            val instant = now()
            backups.save("avant-import-${instant.toEpochMilliseconds()}.json", ExportCodec.encode(repository.snapshot.value, KairosBuild.VERSION_NAME, instant))
            val saved = (signIn as? CalDavSignIn.Saved)?.key
            val key = saved ?: newAccountKey()
            if (saved == null) secrets.put("account:$key", account.toJson())
            var secretId: Long? = null
            try {
                repository.addTaskConnection(
                    TaskConnection(0, TaskConnectionRole.INBOX, preview.list.name.ifBlank { host }, host, key),
                    seen = if (takeExisting) emptySet() else open.toSet(),
                    beforeCommit = { id -> secretId = id; secrets.put(TaskConnectionSync.urlKey(id), preview.list.url) },
                )
            } catch (e: Throwable) {
                secretId?.let { secrets.delete(TaskConnectionSync.urlKey(it)) }
                if (saved == null) secrets.delete("account:$key")
                throw e
            }
        }
        // Première lecture (R14) : avec « Prendre aussi les tâches déjà présentes », elle prend celles de l'aperçu.
        taskSync.run(id, force = true)
        return id
    }

    override suspend fun syncTasksNow(connectionId: Long) = taskSync.run(connectionId, force = true)

    override suspend fun setTaskSyncEnabled(connectionId: Long, enabled: Boolean) {
        mutations.withLock { repository.updateTaskConnection(connectionId) { it.copy(syncEnabled = enabled) } }
    }

    override suspend fun setTaskInterval(connectionId: Long, interval: SyncInterval) {
        mutations.withLock { repository.updateTaskConnection(connectionId) { it.copy(interval = interval) } }
    }

    override suspend fun removeTaskConnection(connectionId: Long) {
        mutations.withLock {
            val connection = taskConnections.value.firstOrNull { it.id == connectionId }
            secrets.delete(TaskConnectionSync.urlKey(connectionId))
            connection?.account?.takeIf { accountUnused(it, exceptTask = connectionId) }?.let { secrets.delete("account:$it") }
            repository.removeTaskConnection(connectionId)
        }
    }

    // --- Miroir de tâches (docs/spec/caldav-task-mirror.md) -----------------------------------------------------------

    private fun failed(error: com.skohscripts.kairos.core.connections.ConnectionError, detail: String? = null) = MirrorResult.Failed(error, detail)

    override suspend fun addMirror(signIn: CalDavSignIn, found: TaskListsResult.Found, target: MirrorTarget, withDescriptions: Boolean): MirrorResult {
        val account = resolve(signIn) ?: return failed(com.skohscripts.kairos.core.connections.ConnectionError.NO_SECRET)
        // Les objets d'une liste déjà publiée par Kairos : ils entrent dans l'état du miroir, à réécrire ou à effacer (R4).
        var taken = emptySet<String>()
        val list: CalDavCalendar = try {
            when (target) {
                MirrorTarget.Create -> when (val created = withTimeout(60_000) { caldav.createList(account, found.host, found.home, mirrorSlug(), mirrorListName()) }) {
                    is CalDavClient.Created.Done -> created.list
                    // Le serveur a répondu non (R18) ; sans réponse, c'est une panne de transport, avec son texte.
                    is CalDavClient.Created.Failed -> return if (created.status != null) MirrorResult.NotCreated else failed(created.error, created.detail)
                }
                is MirrorTarget.Existing -> {
                    if (target.list.url in usedTaskLists(TaskConnectionRole.INBOX)) return MirrorResult.Inbox
                    if (target.list.url in usedTaskLists()) return failed(com.skohscripts.kairos.core.connections.ConnectionError.UNSUPPORTED)
                    when (val names = withTimeout(60_000) { caldav.objectNames(account, found.host, target.list) }) {
                        is CalDavClient.Names.Failed -> return failed(names.error, names.detail)
                        is CalDavClient.Names.Found -> {
                            if (!names.names.all(com.skohscripts.kairos.core.connections.TaskMirror::isOwnName)) return MirrorResult.NotEmpty
                            taken = names.names.toSet()
                            target.list
                        }
                    }
                }
            }
        } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
            return failed(com.skohscripts.kairos.core.connections.ConnectionError.OFFLINE)
        }
        val id = mutations.withLock {
            if (list.url in usedTaskLists()) return failed(com.skohscripts.kairos.core.connections.ConnectionError.UNSUPPORTED)
            val saved = (signIn as? CalDavSignIn.Saved)?.key
            val key = saved ?: newAccountKey()
            if (saved == null) secrets.put("account:$key", account.toJson())
            var secretId: Long? = null
            try {
                repository.addTaskConnection(
                    TaskConnection(0, TaskConnectionRole.MIRROR, list.name.ifBlank { found.host }, found.host, key, withDescriptions = withDescriptions),
                    items = taken,
                    beforeCommit = { id -> secretId = id; secrets.put(TaskConnectionSync.urlKey(id), list.url) },
                )
            } catch (e: Throwable) {
                secretId?.let { secrets.delete(TaskConnectionSync.urlKey(it)) }
                if (saved == null) secrets.delete("account:$key")
                throw e
            }
        }
        // Première publication (R6) : l'interface lit sur la ligne comment elle s'est passée.
        taskSync.run(id, force = true)
        return MirrorResult.Done(id)
    }

    override suspend fun setMirrorDescriptions(connectionId: Long, enabled: Boolean) {
        mutations.withLock { repository.updateTaskConnection(connectionId) { it.copy(withDescriptions = enabled) } }
    }

    /** Le miroir [connectionId], l'adresse de sa liste et son compte ; nul si l'un manque. */
    private fun mirror(connectionId: Long): Triple<TaskConnection, String, CalDavAccount>? {
        val connection = taskConnections.value.firstOrNull { it.id == connectionId && it.role == TaskConnectionRole.MIRROR } ?: return null
        val url = secrets.get(TaskConnectionSync.urlKey(connectionId)) ?: return null
        val account = CalDavAccount.fromJson(secrets.get("account:${connection.account}")) ?: return null
        return Triple(connection, url, account)
    }

    override suspend fun recreateMirrorList(connectionId: Long): MirrorResult {
        val (connection, url, account) = mirror(connectionId) ?: return failed(com.skohscripts.kairos.core.connections.ConnectionError.NO_SECRET)
        val created = try {
            syncLock.withLock { withTimeout(60_000) { caldav.recreateList(connectionId, account, url, connection.name) } }
        } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
            return failed(com.skohscripts.kairos.core.connections.ConnectionError.OFFLINE)
        }
        if (created is CalDavClient.Created.Failed && created.status == null) return failed(created.error, created.detail)
        // Créée, ou refusée par le serveur (elle existe peut-être de nouveau) : l'état repart vide et une publication dit ce
        // qu'il en est. Si la liste est là, tout y est republié ; sinon la ligne garde son erreur.
        mutations.withLock {
            repository.resetMirror(connectionId)
            repository.updateTaskConnection(connectionId) { it.copy(lastError = null, failures = 0, nextAttemptAt = null) }
        }
        taskSync.run(connectionId, force = true)
        val error = taskConnections.value.firstOrNull { it.id == connectionId }?.lastError
        return if (created is CalDavClient.Created.Failed && error != null) MirrorResult.NotCreated else MirrorResult.Done(connectionId)
    }

    override suspend fun removeMirror(connectionId: Long, deleteList: Boolean): MirrorResult {
        if (deleteList) {
            val (_, url, account) = mirror(connectionId) ?: return failed(com.skohscripts.kairos.core.connections.ConnectionError.NO_SECRET)
            val deleted = try {
                syncLock.withLock { withTimeout(60_000) { caldav.deleteList(connectionId, account, url) } }
            } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
                return failed(com.skohscripts.kairos.core.connections.ConnectionError.OFFLINE)
            }
            when (deleted) {
                CalDavClient.Write.Done -> Unit
                // Le serveur a répondu non : la connexion reste, pour ne pas laisser une liste que Kairos ne connaît plus.
                is CalDavClient.Write.Refused -> return MirrorResult.NotDeleted
                is CalDavClient.Write.Failed -> return if (deleted.status != null) MirrorResult.NotDeleted else failed(deleted.error, deleted.detail)
                CalDavClient.Write.GateClosed -> return failed(com.skohscripts.kairos.core.connections.ConnectionError.UNSUPPORTED)
            }
        }
        removeTaskConnection(connectionId)
        return MirrorResult.Done(connectionId)
    }

    /** Sous le verrou des écritures : une purge lancée en arrière-plan ne supprime pas le secret d'un ajout en cours (écrit avant la ligne). */
    suspend fun purgeOrphans() = mutations.withLock {
        val rows = connections.value
        val tasks = taskConnections.value
        for (key in secrets.keys()) {
            when {
                // Avant `remote:` : la suite de `remote:task:<id>` n'est pas un nombre, la branche suivante l'effacerait.
                key.startsWith("remote:task:") -> if (tasks.none { it.id == key.substringAfterLast(':').toLongOrNull() }) secrets.delete(key)
                key.startsWith("url:") || key.startsWith("remote:") -> if (rows.none { it.sourceId == key.substringAfter(':').toLongOrNull() }) secrets.delete(key)
                key.startsWith("account:") -> key.substringAfter(':').let { account ->
                    if (rows.none { it.account == account } && tasks.none { it.account == account }) secrets.delete(key)
                }
            }
        }
    }
}
