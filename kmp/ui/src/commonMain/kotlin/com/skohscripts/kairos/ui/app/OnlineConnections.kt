package com.skohscripts.kairos.ui.app

import com.skohscripts.kairos.core.calendar.CalendarPlan
import com.skohscripts.kairos.core.connections.CalendarConnection
import com.skohscripts.kairos.core.connections.ConnectionError
import com.skohscripts.kairos.core.connections.SyncInterval
import com.skohscripts.kairos.core.connections.TaskConnection
import kotlinx.coroutines.flow.StateFlow

/** Ce que l'utilisateur doit confirmer avant qu'un lien ICS soit lu. */
enum class IcsConfirmation { INSECURE_HTTP, REDIRECT_HOST }

/** Résultat de l'aperçu d'un lien ICS : rien n'est écrit tant que [OnlineConnections.addIcs] n'est pas appelé. */
sealed interface IcsPreviewResult {
    /**
     * Lien lu et plan calculé. [existingWithoutConnection] : un calendrier de même nom existe sans connexion, « Ajouter » s'y
     * rattache (D5). [insecure] / [redirectHost] : confirmations déjà données, à conserver dans la connexion.
     */
    data class Ready(
        val name: String,
        val plan: CalendarPlan,
        val host: String,
        val existingWithoutConnection: Boolean,
        val insecure: Boolean,
        val redirectHost: String?,
        /** Adresse finale à garder dans le magasin de secrets (schéma https, `webcal` converti). */
        val url: String,
        val etag: String?,
    ) : IcsPreviewResult

    /** Demande de confirmation : l'interface la pose, puis rappelle `previewIcs` avec la confirmation. */
    data class NeedsConfirmation(val kind: IcsConfirmation, val host: String) : IcsPreviewResult

    data class Failed(val error: ConnectionError, val host: String?) : IcsPreviewResult
}

/** Aperçu d'un calendrier CalDAV coché (docs/spec/connexions-en-ligne.md § CalDAV) : son plan, ou l'erreur de sa lecture. */
data class CalDavPreview(val calendar: CalDavCalendar, val plan: CalendarPlan?, val error: ConnectionError?, val detail: String? = null)

/** Compte CalDAV d'une connexion de tâches (docs/spec/taches-caldav.md R11) : saisi, ou déjà enregistré sur cet appareil. */
sealed interface CalDavSignIn {
    data class Typed(val account: CalDavAccount) : CalDavSignIn

    /** [key] : le compte `account:<key>` du magasin de secrets ; son mot de passe n'en sort pas. */
    data class Saved(val key: String) : CalDavSignIn
}

/** Un compte CalDAV déjà ajouté sur cet appareil, proposé sans redemander son mot de passe : [user] et [host] pour l'afficher. */
data class SavedCalDavAccount(val key: String, val user: String, val host: String)

/** Les listes de tâches d'un compte (docs/spec/taches-caldav.md R12). */
sealed interface TaskListsResult {
    /**
     * [used] : adresses des listes déjà reliées à une connexion de tâches de cet appareil, à ne pas proposer une seconde fois ;
     * [mirrors] : celles d'entre elles où Kairos publie (docs/spec/caldav-task-mirror.md). [home] : le dossier du compte, où un
     * miroir crée sa liste.
     */
    data class Found(
        val host: String, val lists: List<CalDavCalendar>, val used: Set<String>, val mirrors: Set<String> = emptySet(), val home: String = "",
    ) : TaskListsResult
    data class Failed(val error: ConnectionError, val host: String?, val detail: String? = null) : TaskListsResult
}

/**
 * Aperçu d'une boîte de réception (docs/spec/taches-caldav.md R13) : [open], les `UID` des tâches ouvertes de la liste, ou
 * l'erreur de sa lecture.
 */
data class InboxPreview(val list: CalDavCalendar, val open: List<String>?, val error: ConnectionError?, val detail: String? = null)

/** Où un miroir publie (docs/spec/caldav-task-mirror.md R3) : une liste que Kairos crée, ou une liste du serveur. */
sealed interface MirrorTarget {
    data object Create : MirrorTarget
    data class Existing(val list: CalDavCalendar) : MirrorTarget
}

/** Ce qu'un geste sur un miroir a donné : son ajout, « La recréer », son retrait (docs/spec/caldav-task-mirror.md). */
sealed interface MirrorResult {
    /** Fait ; pour un ajout ou une recréation, la publication a eu lieu et la ligne [id] porte son erreur éventuelle. */
    data class Done(val id: Long) : MirrorResult
    /** La liste choisie tient des objets que Kairos n'a pas écrits (R4). */
    data object NotEmpty : MirrorResult
    /** La liste choisie est déjà une boîte de réception de cet appareil (R5). */
    data object Inbox : MirrorResult
    /** Le serveur a refusé de créer la liste (R18). */
    data object NotCreated : MirrorResult
    /** Le serveur a refusé d'effacer la liste : la connexion reste (R11). */
    data object NotDeleted : MirrorResult
    data class Failed(val error: ConnectionError, val detail: String? = null) : MirrorResult
}

/**
 * Connexions de calendrier en ligne, côté interface (docs/spec/connexions-en-ligne.md § Interface, § Synchronisation).
 * `AppServices.online` : nul en démonstration et dans l'auto-test ; sur le web, lien ICS seulement ([browser]).
 * Toutes les requêtes passent par `OnlineGate` ; aucun secret n'est exposé ici.
 */
interface OnlineConnections {
    /** Les lignes `calendar_connection` (une par calendrier connecté), triées par identifiant de source. */
    val connections: StateFlow<List<CalendarConnection>>

    /** Niveau de protection du magasin de secrets de la plateforme (pour le texte de la carte). */
    val secretLevel: SecretLevel

    /**
     * Vrai dans le navigateur (docs/spec/connexions-en-ligne.md § Web) : lien ICS seulement, textes d'activation et d'aide du web,
     * `OFFLINE` dit « le navigateur n'a pas pu lire ce lien ».
     */
    val browser: Boolean get() = false

    /** Lit le lien et calcule le plan, sans rien écrire. [acceptedRedirectHost] : hôte de redirection déjà accepté. */
    suspend fun previewIcs(link: String, confirmedInsecure: Boolean, acceptedRedirectHost: String?): IcsPreviewResult

    /**
     * Ajoute (ou rattache, D5) le calendrier : sauvegarde automatique, secret `url:<id>`, plan appliqué, ligne de connexion.
     * Rend l'identifiant de la source, nul si le nom est vide.
     */
    suspend fun addIcs(preview: IcsPreviewResult.Ready, name: String, hideTitles: Boolean, holidays: Boolean = false): Long?

    /** « Synchroniser maintenant » : force une synchronisation, hors file des échéances. */
    suspend fun syncNow(sourceId: Long)

    suspend fun setSyncEnabled(sourceId: Long, enabled: Boolean)

    suspend fun setInterval(sourceId: Long, interval: SyncInterval)

    /** Remplace le lien d'un calendrier connecté (erreur `AUTH` ou `GONE`) ; mêmes confirmations qu'à l'ajout. */
    suspend fun replaceIcsLink(sourceId: Long, link: String, confirmedInsecure: Boolean, acceptedRedirectHost: String?): IcsPreviewResult

    /** Serveur CalDAV : découverte des calendriers, sans rien écrire (docs/spec/connexions-en-ligne.md § CalDAV). */
    suspend fun discoverCalDav(account: CalDavAccount): CalDavClient.Discovery

    /** Lit chaque calendrier coché et calcule son plan, sans rien écrire. */
    suspend fun previewCalDav(account: CalDavAccount, host: String, calendars: List<CalDavCalendar>): List<CalDavPreview>

    /**
     * Ajoute les calendriers lus (plan non nul) : une sauvegarde automatique, un compte `account:<compte>` partagé, puis pour chacun
     * une source, son adresse `remote:<id>`, son plan et sa ligne `CALDAV`. Rend les identifiants des sources.
     */
    /** [holidays] : adresses des calendriers dont les journées entières comptent comme fériés (docs/spec/jours-feries.md § Voie B). */
    suspend fun addCalDav(account: CalDavAccount, host: String, previews: List<CalDavPreview>, hideTitles: Boolean, holidays: Set<String> = emptySet()): List<Long>

    /** « Modifier le mot de passe » (erreur `AUTH`) : réécrit le compte de [sourceId], puis synchronise les calendriers de ce compte. */
    suspend fun changeCalDavPassword(sourceId: Long, password: String)

    /** « Déconnecter » : efface les secrets puis la ligne, garde les événements. */
    suspend fun disconnect(sourceId: Long)

    /** « Retirer » : efface les secrets, la ligne, les créneaux et les journées. */
    suspend fun remove(sourceId: Long)

    /** Les lignes `task_connection` (docs/spec/taches-caldav.md R6), dans l'ordre de leur ajout. Jamais dans le navigateur. */
    val taskConnections: StateFlow<List<TaskConnection>>

    /** Les comptes CalDAV de cet appareil (calendriers et tâches), un par serveur et identifiant (R11). */
    suspend fun savedCalDavAccounts(): List<SavedCalDavAccount>

    /** Découverte des listes de tâches du compte, sans rien écrire (R12). */
    suspend fun discoverTaskLists(signIn: CalDavSignIn): TaskListsResult

    /** Lit la liste et compte ses tâches ouvertes, sans rien écrire (R13). */
    suspend fun previewInbox(signIn: CalDavSignIn, host: String, list: CalDavCalendar): InboxPreview

    /**
     * Ajoute la boîte de réception (R14) : sauvegarde automatique, compte `account:<compte>` (créé, ou celui déjà enregistré),
     * adresse `remote:task:<id>`, ligne, puis première lecture. [takeExisting] faux : les tâches de l'aperçu sont notées comme
     * vues sans être prises (R13). Rend l'identifiant de la connexion ; nul si l'aperçu a échoué, si le compte enregistré a
     * disparu, ou si la liste est déjà une boîte de réception de cet appareil.
     */
    suspend fun addInbox(signIn: CalDavSignIn, host: String, preview: InboxPreview, takeExisting: Boolean): Long?

    /** « Synchroniser maintenant » d'une connexion de tâches. */
    suspend fun syncTasksNow(connectionId: Long)

    suspend fun setTaskSyncEnabled(connectionId: Long, enabled: Boolean)

    suspend fun setTaskInterval(connectionId: Long, interval: SyncInterval)

    /** « Modifier le mot de passe » depuis une connexion de tâches : le compte est partagé, ses calendriers repartent aussi. */
    suspend fun changeTaskPassword(connectionId: Long, password: String)

    /** « Retirer » : efface l'adresse de la liste, le compte s'il ne sert plus, la ligne et sa mémoire ; garde les tâches reçues. */
    suspend fun removeTaskConnection(connectionId: Long)

    /**
     * Les listes de tâches du compte pour un miroir (docs/spec/caldav-task-mirror.md R3) : comme [discoverTaskLists], mais un
     * compte sans aucune liste est trouvé quand même, puisque Kairos peut créer la sienne.
     */
    suspend fun discoverMirrorLists(signIn: CalDavSignIn): TaskListsResult

    /**
     * Ajoute un miroir (R3 à R6) : crée la liste « Kairos », ou prend [target] si elle est vide ou ne tient que des objets
     * publiés par Kairos (repris) ; puis compte, adresse, ligne et première publication. Aucune sauvegarde : rien ne change
     * dans les données de Kairos. Rien n'est écrit nulle part si la liste est refusée.
     */
    suspend fun addMirror(signIn: CalDavSignIn, found: TaskListsResult.Found, target: MirrorTarget, withDescriptions: Boolean): MirrorResult

    /** « Publier aussi les descriptions » d'un miroir (R11) : le passage suivant réécrit les tâches qui en ont une. */
    suspend fun setMirrorDescriptions(connectionId: Long, enabled: Boolean)

    /** « La recréer » (R20) : la liste à la même adresse, l'état du miroir vidé, puis une publication. */
    suspend fun recreateMirrorList(connectionId: Long): MirrorResult

    /**
     * « Retirer » un miroir (R11). [deleteList] : « Effacer aussi la liste sur le serveur », d'abord ; si le serveur ne l'efface
     * pas, rien n'est retiré.
     */
    suspend fun removeMirror(connectionId: Long, deleteList: Boolean): MirrorResult
}
