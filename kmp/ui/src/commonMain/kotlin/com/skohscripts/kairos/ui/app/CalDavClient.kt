package com.skohscripts.kairos.ui.app

import com.skohscripts.kairos.core.connections.CalDav
import com.skohscripts.kairos.core.connections.CalDavMerge
import com.skohscripts.kairos.core.connections.CalDavQueries
import com.skohscripts.kairos.core.connections.ConnectionError
import com.skohscripts.kairos.core.connections.ConnectionKind
import com.skohscripts.kairos.core.connections.HttpPolicy
import com.skohscripts.kairos.core.connections.RemoteTask
import com.skohscripts.kairos.core.connections.VTodo
import com.skohscripts.kairos.core.connections.XmlException
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlin.io.encoding.Base64

/**
 * Compte CalDAV, gardé en JSON dans le magasin de secrets sous `account:<compte>` (docs/spec/connexions-en-ligne.md § CalDAV) :
 * jamais dans la base, l'export ni un journal.
 */
data class CalDavAccount(val server: String, val user: String, val password: String) {
    /** `Basic`, identifiant et mot de passe en UTF-8. */
    val authorization: String get() = "Basic " + Base64.encode("$user:$password".encodeToByteArray())

    fun toJson(): String = buildJsonObject {
        put("server", server)
        put("user", user)
        put("password", password)
    }.toString()

    companion object {
        /** Une valeur illisible est absente (la connexion passe en `NO_SECRET`), jamais une exception. */
        fun fromJson(text: String?): CalDavAccount? = text?.let {
            runCatching {
                val json = Json.parseToJsonElement(it).jsonObject
                CalDavAccount(json["server"]!!.jsonPrimitive.content, json["user"]!!.jsonPrimitive.content, json["password"]!!.jsonPrimitive.content)
            }.getOrNull()
        }
    }
}

/**
 * Un calendrier, ou une liste de tâches (docs/spec/taches-caldav.md R12), trouvé sur le serveur : [url] absolue (un secret : elle
 * contient souvent l'identifiant), [name] à afficher.
 */
data class CalDavCalendar(val url: String, val name: String)

/**
 * Découverte et lecture CalDAV par la porte réseau (docs/spec/connexions-en-ligne.md § CalDAV). Aucune requête ne contourne
 * [OnlineGate] ; les réponses sont lues par `CalDav` (`core`, pur).
 */
class CalDavClient(private val gate: OnlineGate) {
    sealed interface Discovery {
        /** [home] : le dossier dont les collections ont été lues, où un miroir crée sa liste (docs/spec/caldav-task-mirror.md R3). */
        data class Found(val host: String, val calendars: List<CalDavCalendar>, val home: String = "") : Discovery
        data class Failed(val error: ConnectionError, val host: String?, val detail: String? = null) : Discovery
    }

    sealed interface Read {
        /** [text] : un seul calendrier, lu ensuite par `CalendarImport.plan`. */
        data class Success(val text: String) : Read
        data class Failed(val error: ConnectionError, val retryAfterSeconds: Long? = null, val detail: String? = null) : Read
        data object GateClosed : Read
    }

    /** Lecture d'une liste de tâches (docs/spec/taches-caldav.md R13) : toutes ses tâches, terminées comprises. */
    sealed interface TaskRead {
        data class Success(val tasks: List<RemoteTask>) : TaskRead
        data class Failed(val error: ConnectionError, val retryAfterSeconds: Long? = null, val detail: String? = null) : TaskRead
        data object GateClosed : TaskRead
    }

    /** Une écriture du miroir (docs/spec/caldav-task-mirror.md § CalDAV requests of the mirror). */
    sealed interface Write {
        data object Done : Write
        /** Le serveur a refusé cet objet-là (R19) : les autres passent, celui-ci sera retenté au passage suivant. */
        data class Refused(val status: Int) : Write
        /** La liste, le compte ou le serveur : le passage s'arrête et sera rejoué. [status] : l'état HTTP, si le serveur a répondu. */
        data class Failed(val error: ConnectionError, val retryAfterSeconds: Long? = null, val detail: String? = null, val status: Int? = null) : Write
        data object GateClosed : Write
    }

    /** Les noms des objets d'une liste (R4), ou pourquoi ils n'ont pas pu être lus. */
    sealed interface Names {
        data class Found(val names: List<String>) : Names
        data class Failed(val error: ConnectionError, val detail: String? = null) : Names
    }

    /** La liste qu'un miroir vient de créer (R3), ou le refus du serveur (R18). */
    sealed interface Created {
        data class Done(val list: CalDavCalendar) : Created
        data class Failed(val error: ConnectionError, val detail: String? = null, val status: Int? = null) : Created
    }

    /**
     * Principal (`current-user-principal`, sur l'adresse puis sur `/.well-known/caldav`), dossier (`calendar-home-set`), puis
     * calendriers ; sans principal ni dossier, l'adresse saisie sert de dossier. Les adresses d'un autre hôte sont ignorées.
     * [tasks] : les listes de tâches, c'est-à-dire les collections qui acceptent `VTODO`, à la place des calendriers
     * (docs/spec/taches-caldav.md R12). [allowEmpty] : un compte sans aucune liste est trouvé quand même, pour un miroir, qui
     * peut créer la sienne (docs/spec/caldav-task-mirror.md R3).
     */
    suspend fun discover(account: CalDavAccount, tasks: Boolean = false, allowEmpty: Boolean = false): Discovery {
        val checked = HttpPolicy.check(account.server, ConnectionKind.CALDAV, withCredentials = true, confirmedInsecure = false)
        if (checked !is HttpPolicy.Check.Ok) return Discovery.Failed(ConnectionError.UNSUPPORTED, HttpPolicy.host(account.server))
        val host = checked.host
        suspend fun propfind(url: String, depth: Int, body: String) =
            gate.davPreview(host, "PROPFIND", url, depth, body, account.authorization)
        fun failed(error: ConnectionError, detail: String? = null) = Discovery.Failed(error, host, detail)
        fun sameHost(base: String, href: String) = HttpPolicy.resolve(base, href)?.takeIf { HttpPolicy.host(it) == host }

        var principal: String? = null
        for (candidate in listOf(checked.url, HttpPolicy.resolve(checked.url, "/.well-known/caldav") ?: checked.url).distinct()) {
            when (val result = propfind(candidate, 0, CalDavQueries.PRINCIPAL)) {
                is OnlineGate.Result.Success -> {
                    principal = read(result.text) { CalDav.principal(it) }.getOrElse { return failed(it) }?.let { sameHost(result.url, it) }
                    if (principal != null) break
                }
                is OnlineGate.Result.Failed ->
                    if (result.error != ConnectionError.GONE && result.error != ConnectionError.UNSUPPORTED) return failed(result.error, result.detail)
                else -> return failed(ConnectionError.UNSUPPORTED)
            }
        }
        val home = principal?.let { url ->
            when (val result = propfind(url, 0, CalDavQueries.HOME_SET)) {
                is OnlineGate.Result.Success -> read(result.text) { CalDav.homeSet(it) }.getOrElse { return failed(it) }?.let { sameHost(result.url, it) }
                is OnlineGate.Result.Failed -> if (result.error == ConnectionError.AUTH) return failed(result.error, result.detail) else null
                else -> null
            }
        }
        return when (val result = propfind(home ?: principal ?: checked.url, 1, CalDavQueries.CALENDARS)) {
            is OnlineGate.Result.Success -> {
                val calendars = read(result.text) { if (tasks) CalDav.taskLists(it) else CalDav.calendars(it) }.getOrElse { return failed(it) }
                    .mapNotNull { calendar -> sameHost(result.url, calendar.href)?.let { CalDavCalendar(it, calendar.name) } }
                    .distinctBy { it.url }
                if (calendars.isEmpty() && !allowEmpty) failed(ConnectionError.NOT_CALENDAR) else Discovery.Found(host, calendars, result.url)
            }
            is OnlineGate.Result.Failed -> failed(if (result.error == ConnectionError.GONE) ConnectionError.NOT_CALENDAR else result.error, result.detail)
            else -> failed(ConnectionError.UNSUPPORTED)
        }
    }

    /** Aperçu d'un calendrier à l'ajout (autorisé par l'ajout explicite). */
    suspend fun preview(account: CalDavAccount, host: String, calendar: CalDavCalendar, today: LocalDate): Read =
        report(gate.davPreview(host, "REPORT", calendar.url, 1, CalDavQueries.calendarQuery(today), account.authorization))

    /** Synchronisation d'une connexion existante et active. */
    suspend fun read(sourceId: Long, account: CalDavAccount, url: String, today: LocalDate): Read =
        report(gate.dav(sourceId, "REPORT", url, 1, CalDavQueries.calendarQuery(today), account.authorization))

    /** Aperçu d'une liste de tâches à l'ajout d'une boîte de réception (autorisé par l'ajout explicite). */
    suspend fun previewTasks(account: CalDavAccount, host: String, list: CalDavCalendar, zone: TimeZone): TaskRead =
        tasks(gate.davPreview(host, "REPORT", list.url, 1, CalDavQueries.TASKS, account.authorization), zone)

    /** Lecture de la liste d'une connexion de tâches existante et active. */
    suspend fun readTasks(connectionId: Long, account: CalDavAccount, url: String, zone: TimeZone): TaskRead =
        tasks(gate.davTask(connectionId, "REPORT", url, 1, CalDavQueries.TASKS, account.authorization), zone)

    /**
     * Les noms des objets de [list], à l'ajout d'un miroir (R4) : une liste qui en tient que Kairos n'a pas nommés est refusée.
     * Les objets eux-mêmes ne sont pas lus.
     */
    suspend fun objectNames(account: CalDavAccount, host: String, list: CalDavCalendar): Names =
        when (val result = gate.davPreview(host, "PROPFIND", list.url, 1, CalDavQueries.RESOURCES, account.authorization)) {
            is OnlineGate.Result.Success -> read(result.text) { CalDav.objectNames(it) }.fold({ Names.Found(it) }, { Names.Failed(it) })
            is OnlineGate.Result.Failed -> Names.Failed(result.error, result.detail)
            is OnlineGate.Result.Confirm -> Names.Failed(ConnectionError.REDIRECT_HOST)
            OnlineGate.Result.GateClosed -> Names.Failed(ConnectionError.UNSUPPORTED)
        }

    /** Crée la liste [name] d'un miroir sous [home], à l'adresse `kairos-<slug>/` (R3) : `MKCALENDAR`, tâches seulement. */
    suspend fun createList(account: CalDavAccount, host: String, home: String, slug: String, name: String): Created {
        val url = home.trimEnd('/') + "/kairos-$slug/"
        return when (val result = gate.davPreviewWrite(host, "MKCALENDAR", url, CalDavQueries.mkcalendar(name), account.authorization)) {
            is OnlineGate.Result.Success -> Created.Done(CalDavCalendar(result.url, name))
            is OnlineGate.Result.Failed -> Created.Failed(result.error, result.detail, result.status)
            is OnlineGate.Result.Confirm -> Created.Failed(ConnectionError.REDIRECT_HOST)
            OnlineGate.Result.GateClosed -> Created.Failed(ConnectionError.UNSUPPORTED)
        }
    }

    /**
     * Début d'un passage du miroir : la liste est-elle là ? `PROPFIND` de profondeur 0, qui ne lit aucun objet. C'est ainsi qu'un
     * passage sans rien à écrire sait quand même que le serveur répond, que le compte est accepté et que la liste existe (R20).
     */
    suspend fun checkList(connectionId: Long, account: CalDavAccount, url: String): Write =
        written(gate.davTask(connectionId, "PROPFIND", url, 0, CalDavQueries.RESOURCES, account.authorization), refusals = emptySet())

    /**
     * Écrit l'objet [name] de la liste : `PUT` sans condition (Kairos fait autorité sur cette liste, R10). 409 et 412 : une
     * seconde tentative, puis l'objet est refusé (R19).
     */
    suspend fun putTask(connectionId: Long, account: CalDavAccount, listUrl: String, name: String, text: String): Write {
        val url = objectUrl(listUrl, name)
        var last: Write = Write.GateClosed
        repeat(2) {
            last = written(gate.davTaskWrite(connectionId, "PUT", url, text, "text/calendar; charset=utf-8", account.authorization), PUT_REFUSALS)
            val status = (last as? Write.Refused)?.status
            if (status != 409 && status != 412) return last
        }
        return last
    }

    /** Efface l'objet [name] de la liste ; un objet déjà absent (404, 410) est effacé. */
    suspend fun deleteObject(connectionId: Long, account: CalDavAccount, listUrl: String, name: String): Write =
        when (val result = written(gate.davTaskWrite(connectionId, "DELETE", objectUrl(listUrl, name), null, "", account.authorization), DELETE_REFUSALS)) {
            is Write.Failed -> if (result.error == ConnectionError.GONE) Write.Done else result
            else -> result
        }

    /** « La recréer » (R20) : la liste à l'adresse que la connexion garde. */
    suspend fun recreateList(connectionId: Long, account: CalDavAccount, url: String, name: String): Created =
        when (val result = gate.davTaskWrite(connectionId, "MKCALENDAR", url, CalDavQueries.mkcalendar(name), "application/xml; charset=utf-8", account.authorization)) {
            is OnlineGate.Result.Success -> Created.Done(CalDavCalendar(url, name))
            is OnlineGate.Result.Failed -> Created.Failed(result.error, result.detail, result.status)
            is OnlineGate.Result.Confirm -> Created.Failed(ConnectionError.REDIRECT_HOST)
            OnlineGate.Result.GateClosed -> Created.Failed(ConnectionError.UNSUPPORTED)
        }

    /** « Effacer aussi la liste sur le serveur » (R11), geste explicite au retrait ; une liste déjà absente est effacée. */
    suspend fun deleteList(connectionId: Long, account: CalDavAccount, url: String): Write =
        when (val result = written(gate.davTaskWrite(connectionId, "DELETE", url, null, "", account.authorization, explicit = true), refusals = emptySet())) {
            is Write.Failed -> if (result.error == ConnectionError.GONE) Write.Done else result
            else -> result
        }

    private fun objectUrl(listUrl: String, name: String): String = listUrl.trimEnd('/') + "/" + name

    /** [refusals] : les états HTTP qui parlent de l'objet écrit, pas de la liste ni du compte. */
    private fun written(result: OnlineGate.Result, refusals: Set<Int>): Write = when (result) {
        is OnlineGate.Result.Success -> Write.Done
        OnlineGate.Result.GateClosed -> Write.GateClosed
        is OnlineGate.Result.Confirm -> Write.Failed(ConnectionError.REDIRECT_HOST)
        is OnlineGate.Result.Failed ->
            if (result.status in refusals) Write.Refused(result.status!!) else Write.Failed(result.error, result.retryAfterSeconds, result.detail, result.status)
    }

    /** Chaque objet est lu seul par `VTodo` : pas de fusion en un calendrier, contrairement aux événements. */
    private fun tasks(result: OnlineGate.Result, zone: TimeZone): TaskRead = when (result) {
        OnlineGate.Result.GateClosed -> TaskRead.GateClosed
        is OnlineGate.Result.Failed -> TaskRead.Failed(result.error, result.retryAfterSeconds, result.detail)
        is OnlineGate.Result.Confirm -> TaskRead.Failed(ConnectionError.REDIRECT_HOST)
        is OnlineGate.Result.Success -> read(result.text) { CalDav.calendarData(it) }
            .fold({ objects -> TaskRead.Success(objects.flatMap { VTodo.read(it, zone) }) }, { TaskRead.Failed(it) })
    }

    private fun report(result: OnlineGate.Result): Read = when (result) {
        OnlineGate.Result.GateClosed -> Read.GateClosed
        is OnlineGate.Result.Failed -> Read.Failed(result.error, result.retryAfterSeconds, result.detail)
        is OnlineGate.Result.Confirm -> Read.Failed(ConnectionError.REDIRECT_HOST)
        is OnlineGate.Result.Success -> read(result.text) { CalDav.calendarData(it) }
            .fold({ Read.Success(CalDavMerge.merge(it)) }, { Read.Failed(it) })
    }

    /** Une réponse `207` qui n'est pas un `multistatus` complet : `TRUNCATED` si coupée, `NOT_CALENDAR` sinon. */
    private inline fun <T> read(text: String, parse: (String) -> T): Outcome<T> = try {
        Outcome(parse(text), null)
    } catch (e: XmlException) {
        Outcome(null, if (e.truncated) ConnectionError.TRUNCATED else ConnectionError.NOT_CALENDAR)
    }

    private companion object {
        /**
         * Refus d'un objet (R19) : données jugées invalides (400, 403 `valid-calendar-data`, 415, 422), identité déjà prise ou
         * verrou (409, 412, 423), objet trop gros (413). 401 n'en est pas : c'est le compte.
         */
        val PUT_REFUSALS = setOf(400, 403, 409, 412, 413, 415, 422, 423)
        val DELETE_REFUSALS = setOf(403, 409, 412, 423)
    }

    private class Outcome<T>(private val value: T?, private val error: ConnectionError?) {
        @Suppress("UNCHECKED_CAST")
        inline fun getOrElse(onError: (ConnectionError) -> Nothing): T = if (error != null) onError(error) else value as T

        @Suppress("UNCHECKED_CAST")
        inline fun <R> fold(onValue: (T) -> R, onError: (ConnectionError) -> R): R = if (error != null) onError(error) else onValue(value as T)
    }
}
