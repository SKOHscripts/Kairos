package com.skohscripts.kairos.core.connections

import kotlin.time.Instant

/** Type d'une connexion (docs/spec/connexions-en-ligne.md § Modèle). Sans ligne `calendar_connection`, un calendrier est [FILE]. */
enum class ConnectionKind { FILE, URL, CALDAV, OAUTH }

enum class OAuthProvider { MICROSOFT, GOOGLE }

/** Fréquence de synchronisation : [minutes] est l'écart minimal entre deux essais réguliers, nul pour [MANUAL] et [ON_OPEN]. */
enum class SyncInterval(val minutes: Int?) {
    MANUAL(null),
    ON_OPEN(null),
    HOURLY(60),
    SIX_HOURS(360),
    DAILY(1_440),
}

/** Ce que l'échéancier (`SyncSchedule`) lit d'une connexion, de calendrier ou de tâches. */
interface Scheduled {
    val syncEnabled: Boolean
    val interval: SyncInterval
    val lastAttemptAt: Instant?
    val nextAttemptAt: Instant?
    val failures: Int
}

/** Pourquoi une synchronisation a échoué ; chaque valeur a son texte d'interface (§ Hors ligne et erreurs). */
enum class ConnectionError {
    OFFLINE,
    TLS,
    AUTH,
    REAUTH,
    GONE,
    NOT_CALENDAR,
    TRUNCATED,
    TOO_BIG,
    UNAVAILABLE,
    REDIRECT_HOST,
    INSECURE_REDIRECT,
    NO_SECRET,
    UNSUPPORTED,
}

/**
 * Une ligne de `calendar_connection` : l'état d'une connexion, local à l'appareil, hors export et hors synchronisation du
 * fichier lié (§ Connexions et synchronisation du fichier lié, D1). Jamais d'adresse, d'identifiant ni de jeton ici :
 * ils vivent dans le magasin de secrets.
 */
data class CalendarConnection(
    /** `calendar_source.id` du calendrier connecté. */
    val sourceId: Long,
    val kind: ConnectionKind,
    val provider: OAuthProvider? = null,
    /** Hôte affiché, sans chemin ni requête. */
    val host: String? = null,
    /** Clé opaque du compte dans le magasin de secrets (CALDAV, OAUTH). */
    val account: String? = null,
    override val syncEnabled: Boolean = true,
    override val interval: SyncInterval = SyncInterval.ON_OPEN,
    override val lastAttemptAt: Instant? = null,
    val lastSyncAt: Instant? = null,
    val lastError: ConnectionError? = null,
    override val failures: Int = 0,
    override val nextAttemptAt: Instant? = null,
    val etag: String? = null,
    /** Jour (ISO `AAAA-MM-JJ`) du plan dont vient [etag] : le plan dépend du jour, un ETag d'hier n'est pas repris. */
    val plannedOn: String? = null,
    val insecureConfirmed: Boolean = false,
    /** Hôte de redirection que l'utilisateur a accepté pour un lien ICS. */
    val redirectHost: String? = null,
) : Scheduled {
    init {
        require(kind != ConnectionKind.FILE) { "FILE n'a pas de ligne calendar_connection" }
    }
}

/**
 * Ce qu'une connexion de tâches fait d'une liste du serveur : [INBOX], Kairos la lit (docs/spec/taches-caldav.md) ; [MIRROR],
 * Kairos y publie ses tâches Perso et ne la relit jamais (docs/spec/caldav-task-mirror.md). Jamais la même liste pour les deux.
 */
enum class TaskConnectionRole { INBOX, MIRROR }

/**
 * Une ligne de `task_connection` (docs/spec/taches-caldav.md § Data model) : l'état d'une connexion de tâches, local à l'appareil,
 * hors export et hors synchronisation du fichier lié. L'adresse de la liste et le compte vivent dans le magasin de secrets
 * (`remote:task:<id>`, `account:<compte>`) ; [account] n'en est que la clé.
 */
data class TaskConnection(
    val id: Long,
    val role: TaskConnectionRole,
    /** Nom de la liste, tel que le serveur le donnait à l'ajout. */
    val name: String,
    /** Hôte affiché, sans chemin ni requête. */
    val host: String,
    val account: String,
    override val syncEnabled: Boolean = true,
    override val interval: SyncInterval = SyncInterval.ON_OPEN,
    override val lastAttemptAt: Instant? = null,
    val lastSyncAt: Instant? = null,
    val lastError: ConnectionError? = null,
    override val failures: Int = 0,
    override val nextAttemptAt: Instant? = null,
    /** Miroir : « Publier aussi les descriptions » (docs/spec/caldav-task-mirror.md R6). Sans effet sur une boîte de réception. */
    val withDescriptions: Boolean = false,
    /** Miroir : nombre de tâches que le serveur a refusées au dernier passage réussi (R19) ; elles sont retentées à chaque passage. */
    val refused: Int = 0,
) : Scheduled
