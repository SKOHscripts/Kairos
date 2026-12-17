# Tâches CalDAV : boîte de réception, puis miroir

_Rôle : relier les tâches de Kairos à un serveur CalDAV (Radicale, Nextcloud, Baikal…) **sans synchronisation à deux sens**,
donc sans conflit : chaque collection a un seul écrivain. Étape T1, la **boîte de réception** : une liste de tâches du serveur
où chaque nouvelle tâche entre une fois dans Kairos, dans « À traiter ». Étape T2, le **miroir** : Kairos publie ses tâches Perso
dans une collection qu'il est seul à écrire et qu'il ne relit jamais. Fichiers couverts (à l'implémentation) :
`core/connections/VTodo.kt`, `core/connections/TaskInbox.kt`, `core/connections/TaskMirror.kt`, `core/connections/CalDav.kt`
(requêtes `VTODO`), `core/calendar/IcsWriter.kt`, `data` (tables `task_connection`, `task_inbox_seen`, `task_mirror_item`,
migration `19.sqm`, `KairosRepository`), `ui/app/{CalDavClient,OnlineGate,TaskConnectionSync,ConnectionWatcher}.kt`,
`ui/settings/OnlineConnectionsCard.kt`, `androidApp/{AndroidHttp,SyncJobService,ConnectionScheduler}.kt`, `desktopApp/DesktopHttp.kt`,
`FeatureCatalog` (carte `caldavTasks`). Tests : `VTodoTest`, `IcsWriterTest`, `TaskInboxTest`, `TaskMirrorTest`, `CalDavTaskClientTest`,
`TaskConnectionRepositoryTest`, `NetworkIsolationTest`, `TeamIsolationTest`, `ExportCodecTest`, `FeatureCatalogTest`._

Status: not implemented, planned for 4.11.0 (the generator of the suite skips the citations of such a spec, `wip/docs/spec/code-map.md` R3).

État : issue [#325](https://github.com/SKOHscripts/Kairos/issues/325) (retour d'un utilisateur, Radicale + DAVx5 + GNOME Agenda).
**Spécifiée le 2026-12-12, non implémentée.** Décision du propriétaire du même jour : la boîte de réception (T1), **puis** le miroir (T2),
qui **rouvre** le principe 4 de `connexions-en-ligne.md` (« rien ne sort par une connexion ») et la ligne « tâches et contacts : non »
de son hors-périmètre (§ Décisions).

- [ ] **T1** : boîte de réception, Android et bureau.
- [ ] **T2** : miroir, Android et bureau, après T1.

## 1. Besoin métier (cahier des charges)

### Objectif / problème

Qui héberge son agenda (Radicale, Nextcloud, Baikal) et le synchronise sur ses appareils (DAVx5, GNOME Agenda, Thunderbird,
tasks.org, jtx Board) lit déjà ses calendriers dans Kairos depuis la 4.4.0 (#259 ; l'auteur de #325 confirme que cela marche sur son
installation). Il lui manque les **tâches** :

- une tâche notée au vol sur le téléphone ou dans GNOME Agenda devrait arriver dans Kairos, sans la recopier ;
- les tâches de Kairos devraient se voir sur les appareils et logiciels qui n'ont pas Kairos.

Une synchronisation à deux sens poserait les problèmes qui ont fait écarter l'écriture le 2026-11-21 (`connexions-en-ligne.md`
§ Hors périmètre) : identité, conflits, suppressions, écritures en rafale. La réponse retenue les supprime par construction :
**une collection n'a qu'un écrivain**, il n'y a donc jamais rien à fusionner.

### Comportement attendu (utilisateur)

#### Principes visibles

- **Désactivé par défaut**, ajouté connexion par connexion, comme les calendriers en ligne ; sans connexion de tâches, Kairos ne fait
  aucune requête de plus et l'export ne change pas.
- **Boîte de réception = le serveur écrit, Kairos lit une fois.** Une tâche reçue appartient ensuite à Kairos : la modifier ailleurs
  ne la change plus dans Kairos.
- **Miroir = Kairos écrit, le serveur affiche.** Une modification faite ailleurs sur une tâche du miroir est écrasée à la publication
  suivante ; Kairos ne la relit jamais.
- **Jamais la même collection pour les deux** (§ Ajouter).
- **Les tâches d'équipe ne sortent jamais** et n'entrent jamais : boîte et miroir ne touchent que l'espace Perso.
- Hors ligne, tout marche ; une publication ou une lecture qui échoue ne change rien et se rejoue (mêmes règles que les calendriers).

#### Où l'on active quoi

Réglages → Données → carte « Connexions en ligne » → « Ajouter une connexion » propose deux entrées de plus, sur Android et le bureau
(pas sur le web, comme CalDAV) :

| Connexion | Texte avant activation |
|---|---|
| **Boîte de réception de tâches (CalDAV)** | « Kairos lira cette liste de tâches sur votre serveur. Chaque nouvelle tâche ouverte arrive une fois dans « À traiter » ; la modifier ensuite sur le serveur ne change plus celle de Kairos. Kairos n’écrit rien sur le serveur. » |
| **Publier mes tâches (CalDAV)** | « Kairos enverra à ce serveur le titre, l’échéance, la priorité et l’état de vos tâches Perso (pas celles de l’équipe), dans une liste réservée à Kairos. Vos tâches quittent donc cet appareil, vers ce serveur seulement. Les modifications faites ailleurs dans cette liste seront remplacées. » |

La phrase d'ouverture de la carte devient : « Kairos ne se connecte à rien tant que vous n’ajoutez pas de connexion. Les calendriers
sont en lecture seule ; seule la publication de tâches, si vous l’ajoutez, écrit sur votre serveur. Les identifiants restent sur cet
appareil. »

#### Ajouter une boîte de réception (T1)

1. Adresse du serveur, identifiant, mot de passe (mêmes règles que CalDAV : `https` seulement, mot de passe d'application conseillé).
   Un compte CalDAV déjà ajouté sur cet appareil se choisit dans une liste, sans ressaisir le mot de passe.
2. Kairos liste les **listes de tâches** du compte (collections qui acceptent les tâches) ; **aucune cochée par défaut** ; une seule.
3. **Aperçu** : « N tâches ouvertes dans « Nom » » et la case **« Prendre aussi les tâches déjà présentes »** (cochée). Décochée, seules
   les tâches créées après l'ajout arriveront.
4. « Ajouter » : sauvegarde automatique d'abord (son échec interdit l'ajout), puis la première lecture.

#### Une tâche reçue

- Elle arrive dans « À traiter » de la vue Jour, espace Perso, comme une tâche capturée : elle n'a pas de points, donc elle demande à
  être qualifiée (`vue-jour.md`, `methode-gtd.md`).
- Repris du serveur : titre (« Sans titre » s'il est vide, 200 caractères au plus), description, échéance (date de `DUE`, dans le fuseau
  local), priorité quand le serveur en donne une (1 à 4 → P0, 5 → P1, 6 à 9 → P2 ; 0 ou absente : aucune).
- Pas repris : répétition, sous-tâches, catégories, alarmes, pièces jointes, état « en cours » et pourcentage.
- Seules les tâches **ouvertes** arrivent (ni terminées ni annulées).
- **Une fois.** Modifier, terminer ou supprimer la tâche dans Kairos ne change rien sur le serveur ; la modifier ou la supprimer sur le
  serveur ne change rien dans Kairos ; la supprimer dans Kairos ne la fait pas revenir.
- Deux appareils qui ont la même boîte ne créent qu'une tâche : elle a la même identité sur les deux (§ Solution technique), et le
  fichier lié les réunit.
- Le serveur garde sa copie : c'est à l'utilisateur de vider sa liste s'il le souhaite (§ Hors périmètre).

#### Ajouter un miroir (T2)

1. Même saisie du compte.
2. Kairos propose de **créer une liste « Kairos »** sur le serveur (choix par défaut), ou d'en choisir une **vide** existante. Une liste
   non vide est refusée : « Choisissez une liste vide : Kairos y remplacera tout. » La liste de la boîte de réception est refusée :
   « Cette liste est déjà votre boîte de réception. »
3. Case **« Publier aussi les descriptions »** (décochée).
4. « Ajouter » : première publication.

#### Le miroir au quotidien

- Publié : les tâches Perso **à faire** et celles **faites depuis moins de 30 jours** (pour qu'un client montre qu'elles sont
  terminées). Les tâches archivées, d'équipe, ou faites depuis plus de 30 jours disparaissent du miroir ; une tâche supprimée aussi.
- Pour chaque tâche : titre, échéance, priorité (P0 → 1, P1 → 5, P2 → 9), état (à faire, ou terminée avec sa date), tâche mère
  (une sous-tâche reste rangée sous sa mère dans les clients qui le montrent), description si la case est cochée.
- Kairos ne republie que ce qui a changé : une tâche inchangée n'est jamais réécrite.
- Fréquence et boutons comme un calendrier connecté (« À l’ouverture » par défaut, « Synchroniser maintenant », interrupteur,
  « Retirer ») ; « Retirer » propose « Effacer aussi la liste sur le serveur » (décochée).
- Sur deux appareils, deux miroirs vers la même liste écrivent la même chose (même identité, même contenu après le fichier lié) :
  aucun conflit, seulement des écritures en double. L'aide conseille de publier depuis un seul appareil.

#### Erreurs

Mêmes textes que les calendriers CalDAV (`connexions-en-ligne.md` § Hors ligne et erreurs), plus :

| Cause | Texte |
|---|---|
| Le serveur refuse de créer la liste | « Le serveur n’a pas créé la liste. Créez-la dans votre agenda, puis choisissez-la. » |
| Le serveur refuse une tâche (403, 409, 415) | « Le serveur a refusé N tâches. » (les autres sont publiées) |
| La liste du miroir a disparu (404, 410) | « La liste « Kairos » n’existe plus sur le serveur. » avec « La recréer » |

### Contraintes

- Aucune permission, aucune dépendance de plus ; CalDAV est un protocole générique : aucune anti-fonctionnalité F-Droid.
- `core` reste pur : lecture et écriture des tâches iCalendar, plans de capture et de publication ; ni requête ni horloge.
- Format d'export inchangé : les tâches reçues sont des tâches ordinaires ; connexions, mémoire de la boîte et état du miroir restent
  sur l'appareil, hors de l'export, de la sauvegarde, du fichier lié et des paquets d'équipe.
- Isolation : aucune table `team_*` lue ou écrite ; le miroir lit la vue Perso (`personalSnapshot`) et filtre l'espace Perso.

### Critères de succès

- Lecture d'une tâche (`VTodoTest`) : titre, description, `DUE` en date ou date-heure (fuseau), priorités 0 à 9, tâches terminées et
  annulées écartées, `UID` absent (ignorée), textes échappés et lignes repliées ; exemples de Radicale, Nextcloud Tasks, tasks.org,
  GNOME Agenda.
- Capture (`TaskInboxTest`) : une tâche vue n'est jamais reprise, même supprimée ensuite dans Kairos ; « Prendre aussi les tâches déjà
  présentes » décochée : celles de l'aperçu sont notées vues sans être prises ; une identité déjà présente dans la base n'est pas
  recréée ; la mémoire oublie les `UID` disparus du serveur.
- Publication (`TaskMirrorTest`) : tâches retenues (Perso, à faire, faites depuis moins de 30 jours), aucune tâche d'équipe ; une tâche
  inchangée ne produit aucune écriture ; changée : une écriture ; disparue ou sortie du périmètre : une suppression ; descriptions
  seulement si la case est cochée.
- Écriture iCalendar (`IcsWriterTest`) : échappement, repli à 75 octets, `CRLF`, relu à l'identique par `IcsParser`.
- Client (`CalDavTaskClientTest`, faux transport) : découverte des listes de tâches, lecture, création de la liste, écriture,
  suppression, liste non vide refusée, erreurs (§ Erreurs) ; essai réel contre Radicale sur le bureau.
- Base (`TaskConnectionRepositoryTest`) : migration additive, connexion ajoutée et retirée, mémoire et état purgés avec elle, export
  identique à l'octet près sans connexion et avec (`ExportCodecTest`).
- Isolation : porte réseau fermée → aucune requête (`NetworkIsolationTest`) ; aucune tâche d'équipe publiée ni reçue
  (`TeamIsolationTest`).
- Textes dans les six langues ; carte du catalogue « Tâches CalDAV », `since` = version de T1, Android et bureau ; puce et ligne des
  pages Fonctionnalités du site (`FeatureCatalogTest`).

### Hors périmètre / différé

- **Synchronisation à deux sens** d'une même tâche : non, c'est ce que la règle « un seul écrivain » évite.
- **Relire l'état « terminée » depuis le miroir** (cocher dans GNOME Agenda termine la tâche dans Kairos) : piste notée. Terminer est un
  geste qu'on ne défait guère, il ne crée pas de conflit à fusionner ; mais c'est relire une collection que Kairos écrit (§ Décisions).
- **Vider la boîte de réception sur le serveur** après la capture (supprimer ou terminer la tâche reçue) : écarté pour T1, qui n'écrit
  rien ; piste à rouvrir si les retours le demandent.
- Répétitions, sous-tâches, catégories, alarmes reçues ; durée estimée publiée (aucune propriété standard).
- Créneaux et planning vers un agenda : toujours non (`connexions-en-ligne.md` § Hors périmètre, décision du 2026-11-21 inchangée).
- Version web ; Microsoft To Do, Google Tasks (API propres, pas CalDAV).

## 2. Solution technique

### Lecture et écriture iCalendar (`core`, pur)

- `VTodo.parse(component: IcsComponent, zone: TimeZone): RemoteTask?` sur l'arbre de `IcsParser` (déjà générique : composants
  inconnus gardés). `RemoteTask(uid, title, description, due: LocalDate?, priority: Int?, open: Boolean)`. `DUE` avec heure → sa date
  dans `zone` ; `STATUS:COMPLETED` ou `CANCELLED`, ou `COMPLETED` présent → `open = false`.
- `VTodo.priorityOf(ical: Int?): Int?` (1-4 → 0, 5 → 1, 6-9 → 2, sinon nul) ; `VTodo.icalPriority(p: Int): Int` (0 → 1, 1 → 5, 2 → 9).
- `IcsWriter` (nouveau, `core/calendar`) : `VCALENDAR` (`VERSION:2.0`, `PRODID:-//Kairos//Kairos//EN`) avec un `VTODO` ; échappement
  RFC 5545 (`\\`, `\;`, `\,`, `\n`), repli à 75 octets UTF-8 sans couper un caractère, `CRLF`. `VTodo.write(task, parentUid,
  withDescription, now)` : `UID` = uid de synchronisation de la tâche, `DTSTAMP` = `now`, `LAST-MODIFIED` = `updatedAt`, `SUMMARY`,
  `DUE;VALUE=DATE`, `PRIORITY`, `STATUS:NEEDS-ACTION` ou `COMPLETED` avec `COMPLETED`, `RELATED-TO;RELTYPE=PARENT` (uid de la mère
  si elle est publiée), `DESCRIPTION` selon la case. Aucune propriété `X-` : rien que Kairos aurait à relire.
- `TaskInbox.plan(remote, seen, existingUids, takeExisting)` → `InboxPlan(capture: List<RemoteTask>, markSeen: Set<String>,
  forget: Set<String>)` : `capture` = tâches ouvertes non vues dont l'identité (`inboxUid`) n'existe pas encore ; `forget` = `UID` vus
  qui ne sont plus sur le serveur.
- `TaskInbox.inboxUid(remoteUid)` = `vtodo:<UID>`, ou `vtodo:#<FNV-1a 64 bits en hexadécimal>` si le résultat dépasse 100 caractères
  (limite des uid, `synchronisation.md` § Identité). Déterministe, sans le compte ni la collection : deux appareils (ou deux comptes vers le
  même serveur) qui captent la même tâche lui donnent la même identité.
- `TaskMirror.scope(snapshot, today)` : tâches `PERSONAL`, `TODO`, ou `DONE` dont le jour de fin est à moins de 30 jours ; jamais
  `ARCHIVED`. `TaskMirror.plan(scope, items, texts)` → `MirrorPlan(put: List<Put>, delete: List<String>)`, par empreinte (FNV-1a 64 bits,
  comme les empreintes de champ de `core/sync`) du texte écrit **hors** `DTSTAMP` (sinon tout changerait à chaque passage).

### Requêtes CalDAV (`core/connections/CalDav.kt`, `ui/app/CalDavClient.kt`)

- Découverte : même chemin que O2 ; `CalDav.taskLists` garde les collections dont `supported-calendar-component-set` contient
  `VTODO` (absent : acceptée, comme pour `VEVENT`) ; T2 lit aussi le nombre d'objets (`PROPFIND` profondeur 1, `getetag`) pour refuser
  une liste non vide.
- Lecture de la boîte : `REPORT` `calendar-query`, filtre `VTODO` **sans** `time-range` (une tâche n'a souvent pas de date), filtre de
  propriété `STATUS` non égal à `COMPLETED` quand le serveur le permet, sinon filtré dans `VTodo`. `CalDavMerge` n'est pas utilisé : chaque
  objet est lu à part.
- Écritures du miroir : `MKCALENDAR` (nom « Kairos », composant `VTODO`) sur `calendar-home-set/kairos-<8 hexadécimaux>/` ; `PUT`
  `<liste>/<empreinte de l'uid>.ics` avec `Content-Type: text/calendar; charset=utf-8`, **sans** `If-Match` (Kairos fait autorité,
  § Décisions) ; `DELETE` des objets sortis. 412 et 409 sur un `PUT` : un second essai sans condition, puis l'erreur.
- Transport : bureau, `java.net.http` (toutes méthodes) ; Android, `PUT` et `DELETE` par `HttpURLConnection`, `MKCALENDAR` par `Http11`
  comme `PROPFIND` et `REPORT`. `OnlineGate.davTask(connectionId, …)` : même politique d'adresse, même hôte, porte fermée sans connexion.

### Stockage (`data`)

- Migration additive `19.sqm` (schéma 19 → 20) :
  - `task_connection(id INTEGER PRIMARY KEY AUTOINCREMENT, role TEXT NOT NULL /* INBOX | MIRROR */, name TEXT NOT NULL, host TEXT NOT NULL,
    account TEXT NOT NULL, with_descriptions INTEGER NOT NULL DEFAULT 0, sync_enabled INTEGER NOT NULL DEFAULT 1, interval TEXT NOT NULL,
    last_attempt_at TEXT, last_sync_at TEXT, last_error TEXT, failures INTEGER NOT NULL DEFAULT 0, next_attempt_at TEXT, created_at TEXT NOT NULL)` ;
  - `task_inbox_seen(connection_id INTEGER NOT NULL, remote_uid TEXT NOT NULL, PRIMARY KEY (connection_id, remote_uid))` ;
  - `task_mirror_item(connection_id INTEGER NOT NULL, task_uid TEXT NOT NULL, href TEXT NOT NULL, hash TEXT NOT NULL,
    PRIMARY KEY (connection_id, task_uid))`.
  Marqueur `20L` (table `task_connection`) en tête de `KairosStore.MARKERS`. Aucune `RecordKind`, rien dans `SyncScope`, `ExportCodec` ou les paquets.
- Secrets : `account:<compte>` partagé avec les calendriers CalDAV du même compte ; `remote:task:<id>` = adresse absolue de la liste.
  L'adresse de la liste n'entre pas dans la base (elle contient souvent l'identifiant).
- `KairosRepository.captureInboxTasks(connectionId, plan, now)` : une transaction (tâches créées avec l'uid `inboxUid`, mémoire mise à
  jour) par le chemin `write` habituel ; une tâche créée suit `changed`, puis le fichier lié. `recordTaskConnection…` pour réussite et échec,
  métadonnées locales seulement. `removeTaskConnection(id)` efface la ligne, sa mémoire et son état de miroir.
- `replaceAll` (import « Remplacer », restauration) efface les connexions de tâches comme celles des calendriers ; les secrets orphelins
  sont purgés au lancement.

### Synchronisation (`ui/app/TaskConnectionSync.kt`)

- Même calendrier que les calendriers en ligne : `SyncSchedule.due`, `afterFailure`, `ConnectionWatcher` (`runDue` aussi pour les tâches),
  tâche de fond Android (`ConnectionScheduler` compte les fréquences des connexions de tâches), bureau application ouverte.
- Boîte : lire, `TaskInbox.plan`, `captureInboxTasks`. Miroir : lire la vue Perso, `TaskMirror.plan`, `PUT` et `DELETE` hors du verrou de la
  base, puis enregistrer `task_mirror_item` (empreinte posée seulement après un `PUT` réussi : un échec est rejoué au passage suivant).
- Pas de publication à chaque modification : le miroir suit la fréquence de sa connexion (au plus toutes les 15 minutes à l'ouverture),
  ce qui évite les rafales d'écritures quand le planning bouge.

### Interface (`ui/settings/OnlineConnectionsCard.kt`)

- Deux entrées d'ajout, leurs dialogues (§ Comportement), la liste des connexions de tâches sous les calendriers connectés, avec
  « <hôte> · synchronisé le JJ/MM à HH:MM », la fréquence, l'erreur, « Synchroniser maintenant », l'interrupteur et « Retirer ».
- Textes dans les six langues (`i18n.md`).

### Décisions et pièges tracés

- **Rouvrir le principe 4 et « tâches : non »** (propriétaire, 2026-12-12, #325) : le besoin (voir ses tâches hors de Kairos sur son propre
  serveur) ne se sert pas sans écrire. Contreparties : ajout explicite, texte qui dit ce qui sort et vers où, tâches d'équipe exclues, aucun
  créneau ni planning publié. L'écriture de créneaux vers un agenda reste abandonnée (décision du 2026-11-21 inchangée).
- **Un seul écrivain par collection, plutôt qu'une synchronisation à deux sens** : pas d'identité à rapprocher, pas de conflit, pas de
  suppression à arbitrer. Écartés : synchronisation à deux sens avec ETag et dernier écrivain gagnant (perd des modifications en silence),
  conflits soumis à l'utilisateur (un « À revoir » de plus, pour des tâches).
- **T1 avant T2** (propriétaire) : la boîte n'écrit rien sur le serveur et ne rouvre que « tâches : non » ; le miroir s'appuie ensuite sur
  la découverte et la lecture des listes de tâches.
- **Identité déterministe des tâches reçues** (`vtodo:<UID>`) : deux appareils créent la même tâche, que le fichier lié réunit ; écartée
  une identité aléatoire (doublons sur chaque appareil). Limite : un second appareil qui ajoute la boîte plus tard, « Prendre aussi les
  tâches déjà présentes » cochée, reprend une tâche reçue puis supprimée ailleurs (la suppression ne laisse pas de trace,
  `synchronisation.md`) ; l'aperçu les compte, la case se décoche.
- **Mémoire locale des `UID` vus**, plutôt que vider la boîte sur le serveur : T1 n'écrit rien ; écarté pour l'instant.
- **Le miroir n'est jamais relu** : pas de boucle (Kairos qui relirait ce qu'il a écrit), pas de conflit. `PUT` sans `If-Match` : Kairos
  fait autorité sur cette liste, une modification faite ailleurs est écrasée, comme annoncé à l'ajout.
- **Liste vide ou créée par Kairos** : publier dans une liste qui contient déjà des tâches d'autres logiciels effacerait ou mélangerait
  leurs données ; écarté.
- **`UID` publié = uid de synchronisation** : stable entre appareils ; deux miroirs vers la même liste écrivent le même objet.
- **30 jours de tâches faites** : assez pour voir qu'une tâche est terminée dans un autre client, sans publier tout l'historique.
- **Priorités** : RFC 5545 (1 la plus haute, 9 la plus basse, 0 indéfinie) ; P0/P1/P2 → 1/5/9, les trois valeurs que les clients
  courants affichent (haute, moyenne, basse) ; à la lecture, les plages 1-4, 5, 6-9.
- **Pas de description par défaut dans le miroir** : elle contient souvent plus que ce qu'on veut voir sur un serveur ; la case la publie.

### Impacts sur les specs existantes (à reporter à l'implémentation)

- `connexions-en-ligne.md` : principe 4 (« dans un seul sens » vaut pour les calendriers ; renvoi ici), phrase d'ouverture de la carte,
  § Hors périmètre (« tâches et contacts : non » → « contacts : non » ; renvoi ici), § Isolation, liste des fichiers.
- `synchronisation.md` § Identité : uid déterministe `vtodo:<UID>` des tâches reçues.
- `modele-donnees.md` : tables `task_connection`, `task_inbox_seen`, `task_mirror_item`, schéma 20.
- `export-import.md` : connexions de tâches hors de l'export ; `replaceAll` les efface.
- `methode-gtd.md` et `vue-jour.md` : une tâche reçue arrive dans « À traiter ».
- `liste-fonctionnalites.md` et pages Fonctionnalités du site (FR, EN) : carte « Tâches CalDAV ».
- `distribution.md` et fiches : rien (aucune permission, aucune anti-fonctionnalité).
