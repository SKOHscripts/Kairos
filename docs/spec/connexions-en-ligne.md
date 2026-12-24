# Connexions en ligne : lien ICS, CalDAV, Microsoft 365, Google

_Rôle : permettre à Kairos, sur demande et connexion par connexion, de lire un calendrier distant.
Rouvrir explicitement la règle « l'APK Android n'a aucune permission réseau » (`connexions-externes.md`, décision du 2026-10-24).
L'application reste entièrement utilisable hors ligne, sans activité réseau de calendrier tant que rien n'est activé.
Fichiers O1 : `core/connections/{ConnectionModel,HttpPolicy,SyncSchedule}.kt`, `data/{KairosRepository,KairosStore,Mappers}.kt`,
`Kairos.sq`, `13.sqm`, `ui/app/{HttpFetcher,SecretStore,OnlineConnections,OnlineGate,ConnectionSync,ConnectionWatcher,DefaultOnlineConnections,AppServices}.kt`,
`ui/settings/{OnlineConnectionsCard,CalendarImport,SettingsScreen}.kt`, `androidApp/{AndroidHttp,AndroidSecrets,ConnectionScheduler,SyncJobService,MainActivity}.kt`,
le manifeste et les règles XML de réseau et sauvegarde, `desktopApp/{DesktopHttp,DesktopSecrets,DesktopServices,Main}.kt`.
Fichiers O2 (CalDAV) : `core/connections/CalDavXml.kt`, `core/connections/CalDav.kt` (`CalDav`, `CalDavQueries`, `CalDavMerge`,
`RemoteCalendar`), `HttpPolicy.resolve`, `ui/app/CalDavClient.kt`, `ui/app/Http11.kt`, `OnlineGate.dav`, `ConnectionSync`,
`OnlineConnections`, `DefaultOnlineConnections`, `ui/settings/OnlineConnectionsCard.kt`, `android/AndroidRawHttp.kt`, `AndroidHttp`.
Modèle et calendrier des essais (O1) : `core/connections/ConnectionModel.kt`, `core/connections/SyncSchedule.kt`.
Fichiers O1 web (#260) : `ui/app/BrowserConnections.kt` (`BrowserSecrets`, `BrowserConnections`), `HttpFetcher.httpsOnly`,
`OnlineGate`, `OnlineConnections.browser`, `ConnectionWatcher` (`active`), `KairosRepository.restoreConnections`,
`webApp/{WebHttp,WebServices,WebInterop}.kt`, `webApp/.../resources/kairos-web.js` (`fetchText`).
Tâches CalDAV (4.11.0, `taches-caldav.md`) : la boîte de réception réutilise la carte, la porte (`OnlineGate.davTask`), le client CalDAV,
le calendrier des essais (`Scheduled`) et le secret du compte ; `ConnectionSync.runDue` enchaîne ses connexions (`TaskConnectionSync`).
Le miroir de tâches (4.11.0, `caldav-task-mirror.md`) y ajoute les seules écritures : `OnlineGate.davTaskWrite` et
`OnlineGate.davPreviewWrite`, réservées à une connexion de tâches de rôle miroir.
Les fichiers OAuth décrits plus bas restent prévus, non écrits.
Tests O1 et O2 : voir § Critères de succès._

État : **O1 (socle et lien ICS, Android et bureau) implémenté en 4.2.0** (PR #242 de @pyroMain404, revue et décisions du
propriétaire du 2026-11-19 : D1 à D6 validés, lien demandé gardé après une redirection temporaire, `ACCESS_NETWORK_STATE`).
**O2 (CalDAV, Android et bureau) implémenté pour la 4.4.0** (#259, 2026-11-21) : vérifié de bout en bout sur le bureau contre un
Radicale réel (TLS, mot de passe) ; sur Android, le transport des méthodes WebDAV attend l'essai réel sur téléphone du propriétaire
(§ Points ouverts). **La tranche web de O1 (lien ICS dans le navigateur) est implémentée pour la 4.4.0** (#260, 2026-11-21 ;
persistance dans le navigateur décidée par le propriétaire le même jour). Microsoft (O3, #261) et Google (O4, #262) restent
**spécifiés, non implémentés**.
Prévue d'abord pour la 4.0.0, reportée à la 4.1.0 par le propriétaire le 2026-11-04, puis à la 4.2.0 le 2026-11-15 (la 4.1.0 sort sans permission réseau).
#139 suit les jalons ci-dessous ; @pyroMain404 propose l'implémentation dans #212 ; parent #140.
#144 a été fermée « not planned » par le propriétaire le 2026-11-06.
Choix du propriétaire du 2026-10-26 : **un seul APK avec `INTERNET`**, pour F-Droid et GitHub.
**Toutes les connexions de calendrier sont désactivées par défaut**, activées une par une dans les Réglages.
Les reports O1 dans les specs de données, synchronisation, calendriers, réglages et démonstration sont faits.
Les autres impacts restent listés en fin de document.

- [x] **O1 Android/bureau** : socle, carte et lien ICS, publiés en 4.2.0.
- [ ] **O1 web** : lien ICS et persistance à implémenter (#260).
- [x] **O2** : CalDAV sur Android et bureau (#259), essai réel sur Android en attente.
- [ ] **O3** : Microsoft 365, bloqué sur l'inscription Entra du propriétaire ; ne pas commencer avant l'identifiant de client.
- [ ] **O4** : Google, bloqué sur Google Cloud et la vérification OAuth du propriétaire ; même condition de démarrage.

Sans identifiant de client, le connecteur concerné n'est ni compilé ni proposé.
Si les inscriptions manquent, la 4.2.0 livre O1+O2 sans `NonFreeNet` ; O3/O4 passent en 4.3.0.

## 1. Besoin métier (cahier des charges)

### Objectif / problème

La 3.10.0 a fait entrer les réunions dans Kairos par un fichier `.ics` (réimporté à la main) ou par les calendriers du
téléphone. Cela laisse un manque, signalé par les utilisateurs (#139) :

- **Rester à jour sans recommencer.** Un fichier exporté vieillit le jour même ; un calendrier du téléphone n'existe que sur
  Android et que si l'application de calendrier y copie les événements (Outlook pour Android le désactive par défaut, une
  organisation peut l'interdire). Sur le bureau, rien ne remplace le geste « exporter, importer ».

La seule réponse est que Kairos aille chercher l'information lui-même, donc ouvre le réseau. Cela change une **décision
fondatrice** : Kairos 3 s'est présenté comme « sans compte, sans réseau » (F-Droid, fiches, README), et la 3.10.0 a refusé la
permission réseau le 2026-10-24. Le propriétaire la rouvre le 2026-10-26, à trois conditions qui structurent toute la spec :

1. **Rien ne se connecte sans geste.** Chaque connexion est désactivée par défaut et s'active seule, après une phrase qui dit ce
   qui est envoyé et à qui.
2. **Kairos reste un outil hors ligne.** Aucune fonction ne dépend du réseau ; une connexion qui échoue laisse les événements tels
   que lus à la dernière synchronisation.
3. **Lecture seule, rien dans l'export.** Kairos ne modifie jamais le calendrier distant, ne crée aucun compte Kairos, ne
   transmet aucune télémétrie, et aucune donnée de connexion (adresse, identifiant, mot de passe, jeton) ne sort de l'appareil
   ni n'entre dans un export, une sauvegarde ou un paquet d'équipe.
4. **Les données de Kairos restent privées** (propriétaire, 2026-11-21). Chaque connexion est une fenêtre ouverte **dans un seul
   sens** : des données de calendrier entrent dans Kairos, rien de plus. Aucune tâche, aucun créneau, aucune note, aucun réglage,
   aucune statistique ne sort par une connexion ; la seule chose envoyée est ce que le protocole exige pour lire (requête, identifiant
   et mot de passe ou jeton, au seul serveur choisi).
   Les principes 3 et 4 valent pour les calendriers de cette spec. Rouvert par le propriétaire le 2026-12-12 (#325) pour les tâches
   seulement : le miroir de tâches CalDAV, une connexion ajoutée à part et après sa propre phrase, publie les tâches Perso dans une
   liste du serveur choisi (`caldav-task-mirror.md`, qui porte aussi la nouvelle phrase d'ouverture de la carte, R2).

### Comportement attendu (utilisateur)

#### Principes visibles

- **Aucune activité réseau de calendrier tant qu'aucune connexion n'est active** : installation, mise à jour, import de données.
  Sans activation, les calendriers restent hors ligne. La vérification existante du bureau reste inchangée.
- **Une permission d'installation, une garantie dans l'application.** La permission réseau d'Android est accordée à
  l'installation et ne se demande pas ensuite : le consentement se donne donc dans Kairos, connexion par connexion. Qui veut
  une garantie au niveau du système peut restreindre le réseau de l'application (pare-feu, réglage de son appareil).
- **Lecture seule.** Les événements arrivent comme créneaux occupés et badges de journée entière, exactement comme un fichier
  importé (`connexions-externes.md` : libres, annulés, passés écartés ; horizon de 6 mois ; titre, début, fin seulement, jamais
  la description, le lieu ni les participants ; « Masquer les titres »).
- **Hors ligne, tout marche.** Une connexion qui ne peut pas aboutir (pas de réseau, serveur en panne, mot de passe changé)
  n'ouvre aucune fenêtre bloquante : sous la connexion, une ligne dit ce qui s'est passé et depuis quand les événements datent.

#### Où l'on active quoi

- **Réglages → Données → carte « Connexions en ligne »**, après la carte « Calendriers » (celle de la 3.10.0). Phrase d'ouverture :
  « Kairos ne se connecte à rien tant que vous n’ajoutez pas de connexion. Chaque connexion est en lecture seule, et ses
  identifiants restent sur cet appareil. »
- « Ajouter une connexion » propose le **lien ICS** et le **serveur CalDAV** sur Android et bureau. Le dialogue d'activation (texte du
  tableau ci-dessous) apparaît quand aucune connexion n'existe. Sinon, l'ajout passe directement à la saisie ; « Aperçu » autorise la
  lecture, sans écriture persistante. OAuth reste le comportement spécifié des jalons suivants.

| Connexion | Plateformes | Texte avant activation |
|---|---|---|
| **Lien de calendrier (ICS)** : Outlook (« Publier un calendrier »), Google (« adresse secrète au format iCal »), Nextcloud, Proton… | Android, bureau, web (au mieux) | « Kairos téléchargera ce lien à intervalles réguliers. Le serveur qui l’héberge voit votre adresse IP et le nom « Kairos » ; rien d’autre n’est envoyé. Ce lien donne accès à votre agenda : ne le partagez pas. » |
| **Serveur CalDAV** : Nextcloud, Radicale, SOGo, Synology… | Android, bureau | « Kairos se connectera à ce serveur avec cet identifiant et lira les calendriers que vous cochez. Le mot de passe est gardé chiffré sur cet appareil et n’est envoyé qu’à ce serveur. Utilisez de préférence un mot de passe d’application. » |
| **Microsoft 365 / Outlook.com** | Android, bureau | « Kairos ouvrira la page de connexion de Microsoft dans votre navigateur. Kairos ne voit jamais votre mot de passe ; il reçoit seulement l’autorisation de lire vos calendriers (« Calendars.Read », lecture seule). Microsoft sait que Kairos se connecte. » |
| **Google Agenda** | Android, bureau | Même forme, avec Google et les autorisations de lecture des agendas et de leurs événements. |

- **Web** : seul le lien ICS est proposé (§ Web), avec son propre texte avant activation : « Kairos téléchargera ce lien depuis ce
  navigateur, tant que la page est ouverte. Le serveur qui l’héberge voit votre adresse IP, votre navigateur et l’adresse de cette
  page ; rien d’autre n’est envoyé. Ce lien donne accès à votre agenda : ne le partagez pas. » Il ne marche qu'avec un serveur qui
  autorise les pages web à le lire (souvent ni Outlook ni Google) ; l'aide du lien le dit **avant** l'ajout, et ajoute « Cette adresse
  est gardée dans ce navigateur. ».

#### Ajouter une connexion de calendrier

1. **Lien ICS** : coller l'adresse (`webcal://` accepté, lu comme `https://`). Un lien `http://` est refusé avec « Ce lien
   n’est pas chiffré (http). N’importez que ce que vous seriez prêt à voir lu par d’autres. » et un bouton « Utiliser quand même »
   (jamais proposé avec un identifiant, voir § Politique d'adresse et journal).
   **CalDAV** : adresse du serveur, identifiant, mot de passe ; Kairos liste les calendriers (nom), **aucun coché par défaut**.
   **Microsoft / Google** : « Se connecter » ouvre le navigateur du système ; au retour, la liste des calendriers du compte,
   **aucun coché par défaut**.
2. **Aperçu avant toute écriture** : O1 utilise un dialogue dédié, avec les mêmes données que l'import de fichier.
   Il montre le nom distant modifiable (60 caractères maximum), « Masquer les titres », les créneaux, journées et raisons d'écart.
   « Ajouter » et « Annuler » terminent l'aperçu. Une sauvegarde automatique précède l'ajout ; son échec interdit toute écriture.
   La raison « refusés » reste prévue pour les API Microsoft et Google, pas pour O1.
   Si un calendrier du même nom existe sans connexion ici, l'aperçu annonce :
   « Ce calendrier existe déjà : la connexion s'y rattache et remplacera ses événements à venir ».
   « Ajouter » rattache alors la connexion au calendrier existant. Sinon, un calendrier déjà connecté impose un suffixe « (2) », « (3) »…
3. Le calendrier apparaît dans la liste de la carte, avec ses événements.

#### Une connexion au quotidien

- Chaque calendrier connecté montre : son nom ; « <hôte> · synchronisé le JJ/MM à HH:MM » (l'hôte seul, jamais l'adresse
  complète, qui peut contenir un secret) ; la fréquence ; l'erreur éventuelle.
- **Fréquence**, par calendrier : « À la main », « À l’ouverture » (**défaut**), « Toutes les heures », « Toutes les 6 heures »,
  « Une fois par jour ». « À l’ouverture » : au lancement et au retour dans l'application, au plus une fois tous les 15 minutes.
  Les trois fréquences régulières jouent aussi **application fermée sur Android** (tâche du système), et tant que l'application
  est ouverte sur le bureau ; le même fonctionnement reste prévu pour le web.
- Boutons : « Synchroniser maintenant » passe outre fréquence et délai d'échec, mais pas la pause ni l'absence de secret ;
  l'interrupteur « Synchroniser » met la connexion en pause sans perdre les événements ;
  « Déconnecter » (garde les événements lus comme un calendrier importé, efface identifiants et lien), « Retirer » (efface tout, comme
  la carte « Calendriers » : confirmation « Retirer « Nom » et ses N créneaux ? »).
- **Synchroniser** remet les événements à venir en accord avec le serveur, sans réécrire ceux qui sont identiques.
  Les créneaux à partir d'aujourd'hui et les badges pas finis suivent le serveur ; le passé reste.
  Les créneaux saisis à la main et les autres calendriers ne changent jamais.
- Créneaux en lecture seule, sauf suppression, comme à l'import. O1 conserve la confirmation existante :
  « « Titre » reviendra au prochain import de « Nom » ». Le retour effectif se fait à la prochaine synchronisation.
- Les calendriers connectés comptent partout comme les calendriers importés (planning, vue Semaine et Mois, charge de « moi »,
  widgets et rappels de l'espace Perso). Un événement reçu à la fois par une connexion et par le téléphone n'apparaît qu'une
  fois (celui du téléphone, `connexions-externes.md`).

#### Plusieurs appareils

- La connexion reste sur cet appareil. Les événements passent par le fichier lié comme ceux d'un calendrier importé.
- Le deuxième appareil reçoit le calendrier sans connexion. Ajouter une connexion du même nom la rattache à ce calendrier.
- Deux appareils connectés au même calendrier ne remplissent jamais « À revoir » avec leurs différences d'événements.
  Les autres conflits, notamment le nom du calendrier et « Masquer les titres », restent visibles.
- Supprimer un événement d'un calendrier connecté ne le retire pas du serveur.
  Il revient à la prochaine synchronisation, puis sur les autres appareils par le fichier lié.

#### Hors ligne et erreurs

- L'application n'attend jamais le réseau : ouverture, planning et chrono ne dépendent d'aucune réponse.
- Une synchronisation qui échoue **ne change aucun événement**. Message sous la connexion, jamais une fenêtre (sauf « Synchroniser
  maintenant », qui répond par une barre de message) :

| Cause | Texte |
|---|---|
| Pas de réseau, hôte introuvable, délai dépassé | « Pas de connexion. Les événements datent du JJ/MM. » |
| Certificat refusé | « Le certificat de ce serveur n’est pas reconnu par votre appareil. » |
| Identifiants refusés (401, 403) | « Le serveur a refusé les identifiants. » (CalDAV : bouton « Modifier le mot de passe ») |
| Autorisation retirée ou expirée (OAuth `invalid_grant`) | « Reconnectez-vous à Microsoft (ou Google). » avec « Se reconnecter » |
| Lien disparu (404, 410) | « Ce lien n’existe plus. » |
| Le serveur répond autre chose qu’un calendrier | « Cette adresse ne renvoie pas un calendrier. » |
| Trop de requêtes (429), serveur en panne (5xx) | « Le serveur est indisponible. Nouvel essai plus tard. » |
| Redirection vers un autre serveur (lien ICS) | À l'aperçu : hôte, « Suivre » et « Annuler ». En synchronisation : erreur et « Remplacer le lien ». |
| Identifiants absents de cet appareil (base copiée d'ailleurs) | « Les identifiants de cette connexion ne sont pas sur cet appareil. » ; O1 propose « Remplacer le lien ». |

- **Réseau bloqué pour Kairos (Android)** : `INTERNET` est une permission normale, sans dialogue système à demander ; mais le
  téléphone peut couper le réseau de Kairos seul (autorisation « Réseau » de GrapheneOS, interrupteur « Données mobiles et Wi-Fi » d'une
  surcouche, pare-feu). Le premier essai réel l'a montré (2026-11-21, GrapheneOS : « Pas de connexion », `UnknownHostException`). Quand un
  ajout (lien ICS ou CalDAV) échoue en `OFFLINE` sur Android, le dialogue d'erreur dit, si le système signale le blocage : « Le téléphone
  bloque l’accès de Kairos au réseau. Autorisez-le dans les réglages de Kairos (autorisation « Réseau » ou « Données mobiles et
  Wi-Fi »). » ; sinon : « Si les autres applis ont du réseau, l’accès de Kairos au réseau est peut-être bloqué dans les réglages du
  téléphone. » ; et un bouton **« Réglages de Kairos »** ouvre la page de Kairos dans les réglages du téléphone. Aucune permission
  nouvelle, rien d'envoyé : aucun effet sur F-Droid.
- Après un échec, les essais automatiques espacent : au moins 15 minutes, 6 heures après 5 échecs de suite, et jamais avant
  le délai du serveur (`Retry-After` numérique en secondes, plafonné à 24 heures). La forme date HTTP n'est pas interprétée.
  « Synchroniser maintenant » passe outre ces délais, pas la pause.

### Contraintes

- `INTERNET` est la seule permission ajoutée **par cette fonctionnalité**, dans la PR O1, pas avant.
  L'APK 4.1.0 gagne aussi `SCHEDULE_EXACT_ALARM` pour les alertes du chrono (`temps-reel-chrono.md`).
  Les connexions n'ajoutent aucune permission d'état du réseau, alarme exacte ou service au premier plan.
- Aucun SDK propriétaire ni Google Play Services : les connexions Microsoft et Google passent par le **navigateur du système**
  et un flux OAuth 2.0 avec PKCE écrit dans Kairos.
- `core` reste pur : aucune requête, aucune horloge, aucun secret (`architecture.md`).
- Dépendances libres seulement ; **aucune dépendance ajoutée** (§ Décisions).
- **F-Droid** : `INTERNET`, comptes et OAuth ne sont pas interdits ; une anti-fonctionnalité **non déclarée** entraîne un refus
  (`connexions-externes.md` § Décisions). La 4.2.0 déclare `NonFreeNet` dès qu'elle embarque un connecteur dédié à un service
  non libre (Microsoft, Google). Voir § Solution technique, F-Droid.
- Mode solo et espace Équipe intacts (§ Isolation).

### Critères de succès

Les classes ci-dessous existent dans `kmp/*/src/jvmTest`. Leurs transports sont simulés ; cette liste ne remplace pas une preuve sur appareil.

- `HttpPolicyTest` : adresses (hôte ASCII seulement), consentement HTTP, redirections et journal sans secret.
- `SyncScheduleTest` : fréquences, pause, forçage, secrets absents et espacement des échecs.
- `ConnectionRepositoryTest` : migration 13→14, différentiel, identité, date d'import, export, notifications, transaction et cycle de vie local.
- `SyncReviewConnectedTest` : conflits et éléments conservés connectés exclus, autres conflits maintenus, convergence de deux appareils.
- `ConnectionSyncScopeTest` : métadonnées locales hors portée du fichier lié.
- `OnlineGateTest` : porte fermée, origine, pause, aperçu autorisé, codes HTTP, calendrier complet, ETag et redirections.
- `ConnectionSyncTest` : succès et 304, erreurs sans perte, secret absent, exception quelconque notée en `UNAVAILABLE` sans arrêter les autres connexions, verrou, sauvegarde, purge, rollback et arrêt du watcher.
- `NetworkIsolationTest` : réseau de calendrier limité à la porte et aux transports de plateforme.
- `OnlineConnectionsCardTest` : correspondance distincte entre chaque erreur et son texte localisé ; ce n'est pas un test d'interface interactif.
- `DesktopSecretsTest` : chiffrement, lecture, suppression, enveloppe altérée et clé perdue sans remplacement du chiffrat, empreinte propre à chaque dossier de données, clé macOS jamais en argument.
- `ExchangeMigrationTest.everyMigrationHasAMarker` : marqueur structurel pour chaque migration.
- `StringsParityTest` : parité des ressources de texte.
- `FeatureCatalogTest.readmeFeaturesAreCovered` : carte du catalogue et fonctionnalité documentée.

Les scénarios O1 d'interface, les captures étroites et la vérification réelle des transports et du planificateur restent à vérifier.
Le manifeste source déclare `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`, `SCHEDULE_EXACT_ALARM`, `READ_CALENDAR` et `INTERNET`.
Le contrôle de l'APK final avec `aapt2 dump permissions` reste nécessaire ; aucun test dédié de manifeste n'est revendiqué.
Le test de convergence existant est `SyncReviewConnectedTest.twoDevicesConverge`, pas une classe autonome de simulation.
L'isolation des échanges d'équipe reste celle des créneaux importés ; aucun nouveau test `TeamIsolationTest` dédié aux connexions n'est revendiqué.

Tests à écrire à l'implémentation des jalons restants :

- **CalDAV** (écrits avec O2, ils existent) : `CalDavXmlTest` (espaces de noms, entités, `CDATA`, refus de `DOCTYPE` et d'entités déclarées, profondeur), `CalDavTest` (réponses Radicale capturées : principal, dossier, calendriers, `REPORT`, fusion, `VTIMEZONE` uniques), `Http11Test` (requête, longueur fixe, `chunked`, fermeture, plafond, en-têtes), `CalDavClientTest` (découverte par un faux transport, repli `/.well-known`, hôte étranger ignoré, erreurs, `UNSUPPORTED`), `CalDavConnectionsTest` (ajout de deux calendriers d'un compte, secrets, synchronisation, mot de passe modifié, `NO_SECRET`, retrait du dernier calendrier qui efface le compte).
- **Microsoft / Google** : `GraphEventsTest`, `GoogleEventsTest` : événements, disponibilités, journées entières et pagination.
- **OAuth** : `OAuthPkceTest`, `Sha256Test`, `OAuthFlowTest` : RFC 7636, état, retour, rafraîchissement unique et révocation.
- **Web** (écrits avec #260, ils existent) : `BrowserConnectionsTest` (commun, donc compilé aussi en wasm : aller-retour du fichier sans
  `ETag`, fichier illisible ou d'une autre version ignoré, entrée incomplète écartée, valeurs inconnues ramenées au défaut, secrets `NONE`
  et leur `version`), `BrowserConnectionsRestoreTest` (rechargement : rattachement par le nom sous un autre identifiant, calendrier absent
  ignoré, connexion déjà là gardée ; `keep` ne réécrit que si le texte change), `OnlineGateTest` (`http://` refusé sans requête ni
  confirmation quand le transport est `httpsOnly`, `webcal://` lu en `https://`), `ConnectionRepositoryTest` (`restoreConnections`),
  `OnlineConnectionsCardTest` (`online_error_browser` pour `OFFLINE` dans le navigateur seulement ; la carte du catalogue sur les trois
  plateformes). Essai réel dans Chromium à partir de la sortie compilée, fait le 2026-11-21 : un serveur `https` local avec et sans
  `Access-Control-Allow-Origin` ; sans, « Le navigateur n’a pas pu lire ce lien… » ; avec, aperçu par `webcal://` puis ajout ; requête
  sans requête préliminaire, sans cookie ni référent ; corps trop gros coupé ; après rechargement de la page, la connexion revient et
  « Synchroniser maintenant » relit le lien.
- **À vérifier à la main, sur appareil** (la CI ne voit ni un vrai fournisseur ni un vrai système) : un lien Outlook publié, un lien Google,
  un Nextcloud et un Radicale réels ; connexion Microsoft (compte personnel et compte d'organisation) et Google par le navigateur,
  retour dans Kairos, révocation côté fournisseur ; tâche de fond sur Android en veille profonde ; mode avion ; trousseau de chaque
  système de bureau ; installation par F-Droid et par APK à la main.
- **Preuve de chaque PR** : réponses réelles capturées, nettoyées de toute donnée personnelle, rejouées par un faux `HttpFetcher` en CI sans réseau.
  La description de PR donne un bref compte rendu manuel : fournisseur, plateforme, version du système, gestes et résultat observé.
  Ne jamais donner de lien réel, chemin d'URL ou jeton.
  Le propriétaire n'a aucun compte de calendrier : il peut essayer un flux ICS public et un Radicale local, pas Microsoft ou Google.

### Hors périmètre / différé

- **Écrire vers un calendrier distant** (créer une réunion, poser un créneau de deep work) : jamais dans cette spec.
  **Réexaminé et abandonné le 2026-11-21** (propriétaire, après O2) : envoyer les créneaux de Kairos vers un agenda, en CalDAV, dans le
  calendrier du téléphone ou par un fichier `.ics` synchronisé, voire une synchronisation bidirectionnelle. Raison décisive : les données
  de Kairos restent privées (principe 4). Autres coûts relevés : boucle si Kairos relit ce qu'il écrit (calendrier dédié jamais relu),
  planning recalculé sans cesse (écritures et notifications en rafale), bidirectionnel (identité, conflits, suppressions). Ne pas rouvrir
  sans nouvelle décision du propriétaire.
- **Notification poussée** (push), webhooks, serveur Kairos, relais, compte Kairos : aucun.
  Le fichier lié existant continue de transporter les événements (`synchronisation.md`), jamais la connexion.
- **Télémétrie, statistiques d'usage, rapport de plantage distant** : aucun. Le projet ne reçoit rien.
- Vérification des nouvelles versions sur Android (#144) : fermée « not planned » par le propriétaire le 2026-11-06 ; Android n'a aucune vérification, le bureau garde la sienne (`mises-a-jour.md`). Ne pas rouvrir sans nouvelle décision.
- **Garder une connexion d'un appareil à l'autre** (export, sauvegarde, dossier de données synchronisé) : une base copiée ailleurs
  retrouve ses calendriers mais pas leurs connexions, à refaire.
- **Identifiant d'application OAuth personnalisé** (organisation qui exige sa propre inscription) : piste, non retenue pour l'instant.
- **Autres fournisseurs OAuth** (Yahoo, Zoho, iCloud…), **CardDAV** et contacts : non. Les **tâches**, écartées ici le 2026-11-21, ont été
  rouvertes par le propriétaire le 2026-12-12 (#325) : la boîte de réception CalDAV (4.11.0) est spécifiée dans `taches-caldav.md`, le
  miroir (4.11.0) dans `caldav-task-mirror.md`, qui rouvre le principe 4 pour les tâches. Écrire des créneaux ou des réunions dans un
  calendrier distant reste abandonné (ci-dessus).
- **Certificats d'autorité ajoutés par l'utilisateur ou l'entreprise** (inspection TLS), épinglage de certificat, option « ignorer
  l'erreur de certificat » : non (§ Décisions). Un serveur à autorité privée se rejoint par un lien ICS publié ou un fichier.
- **Version web de CalDAV, Microsoft et Google** (§ Décisions).
- Synchroniser plus souvent que toutes les heures, ou pousser sur changement du serveur.
- Convertir un créneau synchronisé en créneau manuel (comme pour l'import : piste notée).

## 2. Solution technique

### Permission, manifeste et réseau d'Android (`androidApp`)

- `AndroidManifest.xml` déclare `INTERNET` dans O1 ; son commentaire décrit le consentement explicite et la garde `HttpPolicy`.
  C'est la seule permission ajoutée par cette fonctionnalité ; `SCHEDULE_EXACT_ALARM` vient du chrono.
- `android:networkSecurityConfig="@xml/network_security_config"` : `base-config` avec `trust-anchors` = **`system` seulement**
  (jamais `user`), et `cleartextTrafficPermitted="true"`. Le clair est autorisé **au niveau du système parce que le système ne peut
  pas confirmer une adresse choisie à l'exécution** ; la garde est `HttpPolicy` (ci-dessous), seul chemin vers le réseau
  (`NetworkIsolationTest`). Alternative écartée : interdire `http` partout (le propriétaire veut pouvoir confirmer un lien clair).
- Sauvegarde automatique d'Android (`allowBackup="true"`, déjà) : `data_extraction_rules.xml` et `fullBackupContent` **excluent**
  les préférences `online-secrets` (un chiffrat restauré sur un autre appareil serait illisible : autant ne pas le copier).
- Retour OAuth (O3/O4, non implémenté) : `intent-filter` (`VIEW`, `DEFAULT`, `BROWSABLE`) sur `MainActivity`.
  Les schémas de Providers.kt (fichier à créer) et le traitement par `onNewIntent` restent prévus.
- Tâche de fond : `SyncJobService` (`JobService`, `android:permission="android.permission.BIND_JOB_SERVICE"`, attribut du service, pas
  une permission demandée). `JobScheduler` plutôt que `WorkManager` (dépendance et fusion de permissions) ou `AlarmManager`
  (§ Décisions).

### Porte réseau unique (`ui/app/OnlineGate.kt`) et isolation du code réseau

- `HttpFetcher` (interface de `ui/app`, comme `FileService`) : `suspend fun fetch(request: HttpRequest): HttpResponse`, où
  `HttpRequest(method, url, headers, body, timeoutMillis)` et `HttpResponse(status, headers, body: ByteArray)` ; ne suit **aucune**
  redirection (la politique les traite), n'envoie aucun cookie et n'en garde aucun, décompresse `gzip`, plafonne le corps à
  `MAX_BODY_BYTES` = 16 Mio, délais 10 s de connexion et 30 s au total. Implémentations : Android `HttpURLConnection` (framework), bureau
  `java.net.http` (proxy du système) ; le transport web `fetch` reste prévu, non implémenté. Tests : transport simulé.
- `OnlineGate.fetch` refuse (`GateClosed`, sans réseau) toute source sans ligne activée, ou dont l'hôte ne correspond pas à l'origine.
  La porte vérifie encore l'activation avant chaque requête et redirection.
  `preview(...)`, interne et en lecture seule, autorise l'aperçu demandé par l'utilisateur sans connexion persistée.
  Les deux entrées appliquent `HttpPolicy`. Le réseau historique du bureau reste inchangé.
- `NetworkIsolationTest` (JVM, analyse des sources) limite le nouveau réseau à `ui/app/` (`OnlineGate`, `ConnectionSync`, `DefaultOnlineConnections`)
  et aux fichiers `*Http.kt` des applications. `core`, `data` et le reste de `ui` n'y accèdent pas.
  Le test distingue explicitement le chemin historique de vérification du bureau, hors de cette fonctionnalité.

### Modèle (`core/connections`, `core/model`)

- `ConnectionKind` : `FILE` (calendrier importé, comportement de la 3.10.0, **défaut**), `URL`, `CALDAV`, `OAUTH` ; `OAuthProvider` :
  `MICROSOFT`, `GOOGLE`. `SyncInterval` : `MANUAL`, `ON_OPEN` (défaut), `HOURLY` (60 min), `SIX_HOURS` (360), `DAILY` (1 440).
- `CalendarSource` reste inchangé : `id`, `name`, `hideTitles`, `importedAt`, `createdAt`.
  Le nouveau modèle local `CalendarConnection` correspond à une ligne de `calendar_connection`, jamais à un objet du `KairosSnapshot`.
  Sans ligne associée, le calendrier est `FILE`. Une ligne décrit seulement `URL`, `CALDAV` ou `OAUTH`.

| Champ du modèle | Colonne de `calendar_connection` | Rôle | Défaut |
|---|---|---|---|
| `sourceId` | `source_id` | clé primaire, identifiant de `calendar_source` | obligatoire |
| `kind` | `kind` | type de connexion | obligatoire, aucun défaut `FILE` |
| `provider` | `provider` | `MICROSOFT` / `GOOGLE` pour `OAUTH` | nul |
| `host` | `host` | hôte affiché, sans chemin ni requête | nul |
| `account` | `account` | clé opaque du compte dans le magasin de secrets | nul |
| `syncEnabled` | `sync_enabled` | interrupteur « Synchroniser » après ajout explicite | vrai |
| `interval` | `interval` | `SyncInterval` | `ON_OPEN` |
| `lastAttemptAt` / `lastSyncAt` | `last_attempt_at` / `last_sync_at` | dernier essai / réussite, instants UTC | nul |
| `lastError` | `last_error` | `ConnectionError`, nul si réussi | nul |
| `failures` / `nextAttemptAt` | `failures` / `next_attempt_at` | échecs successifs / borne du prochain essai | 0 / nul |
| `etag` / `plannedOn` | `etag` / `planned_on` | ETag / jour du plan | nul |
| `insecureConfirmed` / `redirectHost` | `insecure_confirmed` / `redirect_host` | HTTP confirmé / hôte accepté | faux / nul |

- **Adresse, identifiant, mot de passe, jetons, identifiant du calendrier distant : jamais dans la base.** Le lien ICS est un secret
  (les adresses « publiées » d'Outlook et « secrètes » de Google donnent l'agenda à qui les connaît) ; l'identifiant du calendrier CalDAV
  contient souvent le nom d'utilisateur. La base ne garde que l'hôte à afficher.
- `ConnectionError` : `OFFLINE`, `TLS`, `AUTH`, `REAUTH`, `GONE`, `NOT_CALENDAR`, `TRUNCATED`, `TOO_BIG`, `UNAVAILABLE` (5xx, 429),
  `REDIRECT_HOST`, `INSECURE_REDIRECT`, `NO_SECRET`, `UNSUPPORTED` (serveur CalDAV sans `calendar-query`). Chacun a son texte (§ Hors ligne).
- `SyncSchedule.due(connection, now, force, hasSecret)` (pur) : faux si `syncEnabled` est faux ou si les secrets manquent ;
  vrai si `force` ; `MANUAL` jamais ; avant `nextAttemptAt` jamais ; `ON_OPEN` après 15 minutes depuis `lastAttemptAt` ;
  sinon `now − lastAttemptAt ≥ interval`. `SyncSchedule.afterFailure(connection, error, retryAfterSeconds, now)` calcule `failures`
  et `nextAttemptAt` (≥ 15 minutes, 6 heures dès 5 échecs, `Retry-After` plafonné à 24 heures).
- `SkipReason.DECLINED` reste prévu pour O3/O4, non implémenté. L'import de fichier et O1 gardent leurs raisons actuelles.
  `ExternalBlocks` (téléphone) écarte déjà les refusés.

### Stockage (`data`)

- Schéma 14 : `13.sqm` crée `calendar_connection`, table additive vide pour les bases existantes.
  `11.sqm` (schéma 12, couleur par défaut) et `12.sqm` (schéma 13, fichier lié) sont déjà implémentées.
  `KairosStore.MARKERS` commence par le marqueur structurel `calendar_connection` pour la version 14.
  `ExchangeMigrationTest.everyMigrationHasAMarker` couvre cette convention.
  Les fixtures qui reconstruisent un ancien schéma depuis le schéma courant retirent aussi `calendar_connection`.
  Sinon, son marqueur fait détecter la version 14 et saute les migrations attendues.
- `KairosRepository.syncCalendar(sourceId, plan, today, etag, now)` applique le plan et les métadonnées locales dans une transaction.
  `recordSyncFailure(sourceId, error, now, failures, nextAttemptAt)` ne change que les métadonnées locales, jamais les événements.
  `disconnectCalendar(id)` efface la ligne de connexion, garde les créneaux et journées.
  `removeCalendar(id)` efface aussi cette ligne dans sa transaction.
  Le détail du différentiel, du rattachement et du cycle de vie figure dans la section suivante.
- `ExportCodec` ne change pas : `calendarSources` garde ses champs actuels, dont `createdAt` et les marques du format synchronisé.
  Aucune connexion n'entre dans l'export, la sauvegarde automatique ou le paquet d'équipe.
  Le format et `formatVersion` ne changent pas. Un import d'export n'active aucune connexion.

### Connexions et synchronisation du fichier lié (plusieurs appareils)

Les mécanismes D1–D6 ci-dessous sont implémentés dans O1 (4.2.0) et validés par le propriétaire le 2026-11-19.

#### État local et remplacement des lignes (D1)

`KairosRepository.replaceRows` efface puis recrée `calendar_source` (`deleteAllCalendarSources`).
Ses appelants sont `replaceAll`, `restoreSynced`, `merge`, sa réparation `SyncRepair`, `resolveReview` et `deleteKept`.
Des colonnes de connexion sur `calendar_source` disparaîtraient donc à chaque fusion.
La table séparée `calendar_connection` n'est pas réinsérée par `replaceRows` et reste hors du snapshot, des exports et de la portée synchronisée.
`source_id` désigne l'identifiant local du calendrier, sans suppression en cascade lors du remplacement transitoire des sources.

`SnapshotMerge.lower` reprend `known[kind][uid]` pour les éléments connus.
Un nouvel élément reçoit le plus grand identifiant du genre + 1.
Les calendriers déjà connus gardent donc leur identifiant local à la fusion.

Seul `replaceAll` efface toutes les connexions : import d'export, restauration de sauvegarde ou « Remplacer ».
Ces opérations peuvent apporter des identifiants étrangers ; les calendriers reçus deviennent `FILE`.
Les secrets devenus orphelins sont purgés au lancement.
`restoreSynced` recharge l'état synchronisé de cet appareil, avec ses identifiants ; il conserve les lignes locales existantes.
`merge`, sa réparation, `resolveReview` et `deleteKept` les conservent aussi.
Chaque transaction purge ensuite les lignes dont la source a disparu, après réinsertion des sources.

#### Différentiel et date affichée (D2, D3)

`syncCalendar` passe par `write`. Il compare les identités des événements de cette source avec celles du plan.
Il insère les nouveaux, met à jour les champs modifiés (titre, fin, journée entière), et laisse les lignes identiques intactes.
Il supprime seulement les absents du serveur : créneaux de début ≥ `today 00:00`, journées de fin ≥ `today`, de cette source seulement.
Un changement de début change l'identité ; il suit les mêmes règles d'insertion et de suppression.
Le passé reste intact, comme les créneaux manuels et les autres calendriers.

Une réponse inchangée n'écrit aucune ligne de créneau ou de journée, ne change aucun `id` et ne pose aucune marque de synchronisation.
Seules les métadonnées locales de réussite avancent : `last_sync_at`, `last_attempt_at`, `etag`, `planned_on`, `failures = 0`, `last_error = NULL`.
Le réimport manuel de fichier (`importCalendar`, 3.10.0) garde son comportement.

`SyncRecords.lift(CalendarSource)` partage `name`, `hideTitles` et `importedAt`.
Une synchronisation connectée n'écrit donc jamais `imported_at` : les heures propres à deux appareils provoqueraient des conflits permanents.
Cette date reste celle de l'ajout ; seul « Réimporter » d'un fichier continue de la modifier.
La liste affiche `calendar_connection.last_sync_at` pour un calendrier connecté, `CalendarSource.importedAt` sinon.

#### Autorité du serveur et conflits (D4)

`KairosRepository.recordReview` filtre `out.conflicts` et `out.kept` après la fusion.
Pour un créneau ou une journée, il retrouve le calendrier dans l'état fusionné.
Si ce calendrier possède une ligne `calendar_connection` ici, il ne consigne ni conflit ni élément conservé.
Le filtre s'applique aussi à une connexion en pause : sa présence, non sa fréquence, désigne l'autorité du serveur.
La marque la plus haute gagne comme aujourd'hui ; la prochaine synchronisation rétablit ensuite la valeur du serveur.

Les autres enregistrements restent listés, notamment les calendriers eux-mêmes (`name`, `hideTitles`).
Sur un appareil sans connexion pour ce calendrier, les conflits restent également listés.
Supprimer ici un événement connecté ne le supprime pas du serveur : il revient au prochain passage.
L'« ajout gagnant » le fait ensuite revenir partout ; ce retour attendu ne produit pas d'élément « À revoir » ici.

#### Rattachement par le nom (D5)

L'identité existante du calendrier est `cal:<nom en minuscules sans blancs>` (`synchronisation.md`, § Identité).
Les créneaux ont pour uid `ics:<uid du calendrier>:<UID iCalendar>:<début>`, les journées `mark:<uid du calendrier>:<UID>:<début>`.
Si le nom existe sans connexion ici, « Ajouter » rattache la nouvelle connexion au calendrier existant après sauvegarde automatique.
L'aperçu avertit du remplacement de ses événements à venir (§ Ajouter une connexion de calendrier).
Le rattachement garde les identités et `imported_at` ; il applique ensuite le différentiel, comme le périmètre de « Réimporter ».
Si le calendrier du même nom est déjà connecté ici, le nom reçoit le premier suffixe libre « (2) », « (3) »…

`connectCalendar(..., beforeCommit)` applique le plan sous transaction, puis appelle `beforeCommit(id)` avant d'insérer la connexion.
`DefaultOnlineConnections.addIcs` y écrit le secret `url:<id>`. Une exception annule la transaction et déclenche le nettoyage du secret.
La sauvegarde précède cette transaction ; son échec empêche l'ajout.

#### Un seul écrivain et portée inchangée (D6)

`syncCalendar` utilise `write`, donc le même verrou que la fusion du fichier lié.
Fusion et application du plan ne s'entrelacent jamais.
Un changement d'événement suit le chemin habituel `changed`, puis l'écriture du fichier lié après 2 secondes.
Sans changement partagé, aucune écriture du fichier lié : les seules métadonnées locales ne doivent pas déclencher ce chemin.
`write` conserve sa notification après chaque écriture pour les appelants existants (`notifyOnlyIfChanged = false` par défaut).
Seules les opérations en ligne choisissent `notifyOnlyIfChanged = true`.
Sous le même verrou, `write` lit, réconcilie et publie le snapshot ; il compare le résultat au snapshot précédent.
Il appelle `onChanged` seulement si ce snapshot partagé diffère pour ces opérations ; les flux locaux restent publiés.

`SyncScope.of(snapshot, data)` conserve les calendriers, créneaux importés et journées de leurs sources dans sa portée.
`calendar_connection` n'a aucun `RecordKind` et n'entre ni dans `SyncScope` ni dans `SyncRecords`.
Les champs `kind`, ETag, dates, erreurs, fréquence et consentement restent locaux.
Les champs de `Settings`, dont `textZoom` et `subtaskChain`, gardent leur classement actuel.

### Secrets (`ui/app/SecretStore.kt` et plateformes)

- `SecretStore` : `get(key)`, `put(key, value)`, `delete(key)`, `keys()`, `level` (`HARDWARE`, `SYSTEM`, `FILE`, `NONE`, pour dire la
  vérité à l'utilisateur). Clés : `url:<idSource>` (lien ICS), `remote:<idSource>` (identifiant du calendrier distant), `account:<compte>`
  (format JSON prévu pour CalDAV et OAuth : serveur, identifiant, mot de passe ou jetons `access`, `refresh`, `expiresAt`). Une valeur illisible
  (clé perdue, fichier altéré) est **absente**, jamais une exception : la connexion passe en `NO_SECRET`.
- `DefaultOnlineConnections.purgeOrphans()` (suspendue, sous le verrou des écritures `mutations`, lancée en arrière-plan : au premier accès le magasin du bureau peut lancer un processus du système, et une purge concurrente d'un ajout supprimerait le secret écrit avant la ligne) au lancement supprime les clés sans ligne `calendar_connection` correspondante, puis les comptes sans connexion restante.
  Vérifier la ligne de connexion, pas seulement la source : un remplacement peut réutiliser son identifiant sans conserver la connexion.
  « Retirer » et « Déconnecter » effacent leurs clés, et le compte sans autre connexion, avant de toucher la base.
- **Android** (`AndroidSecrets`) : clé AES-256 `AES/GCM/NoPadding` dans l'**Android Keystore** (alias `kairos-secrets`, non
  exportable), valeurs chiffrées (IV + texte chiffré en Base64) dans les préférences `online-secrets`.
  Le nom de clé sert de données authentifiées GCM ; une lecture ne régénère jamais une clé perdue.
  API du framework, aucune dépendance. Niveau `HARDWARE` ou `SYSTEM`, `NONE` si le niveau est illisible.
- **Bureau** (`DesktopSecrets(dataDir)`) : valeurs chiffrées en AES-256-GCM dans `secrets.bin`, **dans le dossier utilisateur par défaut de Kairos
  (`platformdirs`), jamais dans le dossier de données choisi** (qui peut être synchronisé, `bureau-avance.md`) ni dans une copie
  portable. **Un sous-dossier par dossier de données** : `secrets/<empreinte>/`, l'empreinte étant les 8 premiers octets du SHA-256 du chemin
  canonique du dossier de données (`DesktopSecrets.profileId`). Deux profils (`--data-dir=`, `KAIROS_DATA_DIR`, copie portable, dossier choisi
  dans les Réglages) ne partagent ni `secrets.bin`, ni clé, ni entrée de trousseau (le compte du trousseau et l'attribut `purpose` de
  `secret-tool` portent la même empreinte) : la purge de l'un ne touche pas les liens de l'autre, et un lien ne sert jamais à un autre profil.
  Limite connue : déplacer ou renommer le dossier de données change l'empreinte ; ses connexions passent en `NO_SECRET` et
  « Remplacer le lien » les rétablit. La clé est confiée, par ordre : Windows, DPAPI (`ProtectedData`, portée utilisateur, par PowerShell, entrée standard) ;
  macOS, trousseau de session (`security`, la clé est écrite par `security -i` sur l'entrée standard, jamais en argument visible dans la liste des processus ; le code de sortie du mode interactif ne dit pas si la commande a réussi, la clé est donc relue ; non essayé sur un Mac) ; Linux, `secret-tool` (libsecret) s'il est
  présent ; sinon un fichier `secrets.key` aux droits POSIX `600`, ou avec une ACL réservée au propriétaire sur un système non-POSIX.
  L'absence de mécanisme de droits privés fait échouer la création. Niveau `FILE` : avertissement dans la carte, dont la carte lit `secretLevel` hors du fil d'interface (`produceState` sur `Dispatchers.Default`).
  Windows garde la clé protégée par DPAPI dans `secrets.dpapi` ; l'entrée standard transporte la clé vers PowerShell.
  Un `secrets.key` existant garde priorité. Une clé système perdue n'est jamais remplacée si un chiffrat existe.
  Le magasin rend alors les secrets absents et conserve le chiffrat récupérable. Aucune bibliothèque JNA ni trousseau tiers.
- **Web** : aucun magasin de secrets protégé (`BrowserSecrets`, `level = NONE`, en mémoire) ; le seul secret possible, le lien ICS
  (`url:<id>`), est gardé dans le fichier `kairos-connections.json` de l'OPFS du navigateur (§ Web).

### Politique d'adresse et journal (`core/connections/HttpPolicy.kt`, pur)

- `HttpPolicy.check(url, kind, withCredentials, confirmedInsecure)` : schéma `https` ; `webcal` → `https` ; `http` accepté **seulement**
  pour un lien ICS sans identifiant et confirmé ; jamais d'identifiant, de jeton ou de Basic en `http` ; hôte non vide, pas
  d'identifiant dans l'adresse (`https://user:pass@…` refusé) ; port 1-65535 ; **hôte en ASCII** (lettres, chiffres, `.`, `-`, `_`) : une lettre
  non ASCII permettrait un homographe affiché à l'utilisateur ; un nom internationalisé se colle en `xn--` (punycode).
- Redirections traitées par `OnlineGate`, jamais par la bibliothèque (`HttpFetcher` n'en suit aucune) : au plus 5 ; même hôte (ou
  `http` → `https` du même hôte) suivie ; **autre hôte** : lien ICS → `REDIRECT_HOST` et demande à l'utilisateur, le choix retenu dans
  `redirectHost` ; CalDAV et OAuth → refusée ; `https` → `http` toujours refusée (`INSECURE_REDIRECT`).
  L'en-tête `Authorization` n'est envoyé qu'à l'hôte configuré, jamais après une redirection.
- En-têtes : `User-Agent: Kairos` pour les calendriers (sans version : rien à pister),
  `Accept-Encoding: gzip`, `If-None-Match` si un `ETag` existe et que le plan est du jour.
- **Journal** : `HttpPolicy.logLine` ne produit que hôte, méthode, statut, durée et taille.
  `OnlineGate` accepte un callback de journal ; `DefaultOnlineConnections` conserve actuellement son callback vide par défaut.
  Aucun chemin, requête, en-tête, corps, jeton, identifiant ou titre n'est journalisé.

### Lien ICS

- `ConnectionSync.run(sourceId, force)` : lit `url:<id>`, `GET` via la porte ; 200 → `IcsParser.isCalendar` et présence de `END:VCALENDAR`, sinon `NOT_CALENDAR`
  ou `TRUNCATED` ; `CalendarImport.plan(texte, aujourd'hui, fuseau)` (hors du fil d'interface, `Dispatchers.Default`) puis
  `syncCalendar` ; 304 (même jour) → seules `last_attempt_at` et `last_sync_at` avancent ; 404/410 → `GONE` ; 401/403 → `AUTH` (le lien est
  un secret : il ne se « reconnecte » pas, on le remplace) ; 429/5xx → `UNAVAILABLE`. **Le corps n'est jamais conservé**, seul le plan l'est.
- `ETag` : le plan dépend du jour (horizon de 6 mois glissant) : un 304 d'un jour antérieur n'est donc pas pris, la requête repart sans
  `If-None-Match` au moins une fois par jour.
- Nom proposé : `X-WR-CALNAME`, sinon l'hôte.
- **Adresse gardée** (décision du propriétaire du 2026-11-19, revue de la PR #242) : `url:<id>` reçoit le **lien demandé**
  (`webcal://` déjà réécrit en `https://`), et chaque synchronisation rejoue les redirections, dont celle vers l'hôte accepté
  (`redirectHost`). L'adresse finale n'est gardée que si **toutes** les redirections suivies à l'aperçu étaient permanentes (301, 308) :
  `OnlineGate.Result.Success.storedUrl`. Raison : une redirection temporaire (302, 303, 307) vers une adresse signée qui expire
  aurait cassé la connexion quelques heures plus tard. L'hôte de la connexion et son consentement HTTP sont ceux de l'adresse
  gardée. Une redirection permanente vue pendant une synchronisation ne change pas l'adresse gardée.
- **Aucune exception ne tue la synchronisation** : `run` note toute autre exception (hors annulation) en `UNAVAILABLE`, avec l'espacement des échecs ; `runDue` poursuit avec les connexions restantes. Les transports convertissent une adresse que `java.net.URI`/`URL` refuse (`|`, `{`, que `HttpPolicy` accepte, ou un en-tête `Location`) en `HttpTransportException(invalidAddress = true)`, jamais en exception brute ; la porte la note `UNSUPPORTED` (adresse non prise en charge), pas `OFFLINE`, qui ferait croire à une coupure du réseau (2026-11-19).
- **Le corps est décodé une fois** : `OnlineGate.Result.Success.text` porte le texte (vide pour un 304) que lisent l'aperçu et `ConnectionSync`, au lieu d'un second `decodeToString` sur 16 Mo.
- **Écritures de ligne sous le verrou** : `KairosRepository.updateConnection(sourceId) { it.copy(…) }` lit la ligne dans le verrou d'écriture, donc `setInterval`, `setSyncEnabled` et `replaceIcsLink` n'écrasent ni l'ETag ni les dates d'une synchronisation en cours.

### CalDAV (O2, #259 ; `core/connections/CalDav*.kt`, `ui/app/CalDavClient.kt`, `ui/app/Http11.kt`)

- **Saisie** : adresse du serveur (`https` seulement, sans identifiant dans l'adresse : `HttpPolicy` refuse `http` avec identifiants et
  `user@host`), identifiant, mot de passe. Authentification `Basic` (identifiant et mot de passe en UTF-8), envoyée **seulement** à l'hôte de
  la connexion, jamais après une redirection vers un autre hôte (`HttpPolicy.redirect` refuse pour `CALDAV`).
- **Découverte** (`CalDavClient.discover`) :
  1. `PROPFIND` profondeur 0 `current-user-principal` sur l'adresse saisie ; sans principal (404, 405, propriété absente), même requête sur
     `/.well-known/caldav` du même hôte (redirections du même hôte suivies, cinq au plus) ;
  2. `PROPFIND` profondeur 0 `calendar-home-set` sur le principal ;
  3. `PROPFIND` profondeur 1 sur le dossier : garder les réponses dont `resourcetype` contient `calendar` (espace `urn:ietf:params:xml:ns:caldav`)
     et dont `supported-calendar-component-set` est absent ou contient `VEVENT` ; nom = `displayname`, sinon dernier segment du chemin décodé.
  Sans principal ni dossier, l'adresse saisie sert de dossier (serveurs qui n'exposent que leur collection). Aucun calendrier → `NOT_CALENDAR`.
  Les adresses (`href`) sont résolues sur l'adresse de la requête et doivent rester sur le même hôte ; une autre est ignorée.
- **Lecture** (`CalDavClient.read`, aperçu et synchronisation) : `REPORT` profondeur 1 `calendar-query`, filtre `VEVENT`, `time-range` de
  `aujourd'hui − 1 jour` à `aujourd'hui + 6 mois` (minuit UTC, `AAAAMMJJTHHMMSSZ`), `calendar-data` brut **sans** `expand` (tous les serveurs
  ne l'offrent pas ; Kairos déploie lui-même les répétitions, `IcsRule`). `CalDavQueries` écrit les corps, `CalDav.parseMultistatus` lit
  les réponses, `CalDavMerge.merge(objets)` rassemble les `VCALENDAR` en **un seul** texte (en-tête `VERSION`, `VTIMEZONE` gardés une fois par
  `TZID`, puis les composants dans l'ordre reçu), lu par `CalendarImport.plan` comme un fichier : une seule logique d'événements pour fichier,
  lien et CalDAV. Zéro objet donne un calendrier vide, écrit comme tel (aucun événement à venir).
- **Réponses** : `207` attendu ; corps qui n'est pas un `multistatus` complet → `NOT_CALENDAR` ; XML coupé → `TRUNCATED` ; 401, 403 → `AUTH` ;
  404, 410 → `GONE` ; 400, 405, 415, 501 sur `REPORT` (serveur sans `calendar-query`) → `UNSUPPORTED` ; 5xx, 429 → `UNAVAILABLE`
  (`Retry-After`) ; une réponse de `multistatus` en échec (`status` ≠ 200) pour un objet est ignorée.
- **Lecteur XML maison, minimal** (`CalDavXml`) : éléments, attributs, espaces de noms (préfixes libres, espace par défaut), texte, `CDATA`,
  les cinq entités prédéfinies et les références numériques (`&#13;`, `&#xD;`, fréquentes dans `calendar-data`) ; refuse `<!DOCTYPE`, toute
  autre entité, profondeur > 32 et document de plus de 16 Mio (aucune lecture externe, ni XXE ni explosion d'entités). Aucun analyseur de
  plateforme n'existe en wasm ; le même code sert les tests de `core` sur toutes les cibles.
- **Plusieurs calendriers par compte** : l'utilisateur coche un ou plusieurs calendriers (**aucun coché par défaut**) ; chacun devient un
  calendrier Kairos (`calendar_source`) et une ligne `CALDAV` (`host`, `account`), lus et synchronisés séparément.
- **Secrets** : `account:<compte>` = JSON `{"server": adresse saisie, "user": identifiant, "password": mot de passe}` ; `<compte>` = `caldav-`
  suivi de 16 chiffres hexadécimaux aléatoires, partagé par les calendriers cochés ensemble ; `remote:<idSource>` = adresse absolue du
  calendrier. Ni l'identifiant, ni le chemin (qui contient souvent l'identifiant), ni le mot de passe n'entrent dans la base ou un journal.
  « Modifier le mot de passe » (erreur `AUTH`) réécrit `account:<compte>` et force la synchronisation des calendriers de ce compte.
  `NO_SECRET` si `account:<compte>` ou `remote:<idSource>` manque.
- **Détail technique** : une panne de transport (`HttpTransportException`) garde le type et le message de sa cause (`detail`, 200
  caractères au plus, ni identifiant ni mot de passe) ; la découverte et l'aperçu CalDAV le montrent sous l'erreur
  (`online_error_detail`, « Détail technique : … »), pour qu'un essai réel dise pourquoi il échoue. La synchronisation de fond ne garde
  que le `ConnectionError`.
- Pas de `sync-collection` ni de CTag en première version : une requête par synchronisation et par calendrier suffit à l'échelle d'un
  agenda personnel ; `etag` ne sert pas ici.
- Limite connue : un serveur sans `calendar-query` → `UNSUPPORTED`, avec le conseil du lien ICS.

### Transport des méthodes WebDAV

- **Bureau** : `java.net.http` envoie `PROPFIND` et `REPORT` tels quels (`DesktopHttp`).
- **Android** : `HttpURLConnection` refuse toute méthode hors `GET`, `HEAD`, `POST`, `PUT`, `DELETE`, `OPTIONS`, `TRACE`, `PATCH`
  (`ProtocolException`). `AndroidHttp` garde `HttpURLConnection` pour ces méthodes et passe les autres par **HTTP/1.1 minimal** sur un
  `SSLSocket` du système (option (2) de § Décisions) : `Http11` (`ui/app`, Kotlin commun, sans plateforme) écrit la requête (ligne de
  requête, `Host`, `Content-Length`, `Connection: close`, en-têtes sans `Cookie` ni `Accept-Encoding`) et lit la réponse (ligne d'état,
  en-têtes, corps de longueur fixe, découpé `chunked` ou jusqu'à la fermeture, plafond `MAX_BODY_BYTES`) depuis une source d'octets ;
  `AndroidRawHttp` n'apporte que le socket : `https` seulement, port 443 par défaut, **chaque adresse IP** du serveur essayée à son tour
  (comme `HttpURLConnection`), **SNI posé explicitement** (`SSLParameters.serverNames`, sauf pour une adresse IP) et vérification du nom
  d'hôte (`endpointIdentificationAlgorithm` `HTTPS` et `HttpsURLConnection.getDefaultHostnameVerifier`), délais de 10 s de connexion et
  du total de la requête, et décompresse par `java.util.zip` un corps
  `gzip` envoyé malgré tout (Kotlin commun n'a pas de décompresseur ; le chemin brut ne demande pas `gzip`). Le mandataire (proxy) du système n'est pas utilisé
  pour ces méthodes (limite connue). Aucune dépendance.
- **Web** : pas de CalDAV (§ Web).

### Microsoft 365 et Google par OAuth 2.0 (O3/O4 spécifiés, non implémentés)

- **Flux** (RFC 7636, RFC 8252) : Kairos génère un `code_verifier` (32 octets aléatoires fournis en paramètre à `core`, 43 caractères
  `base64url`), le `code_challenge` (`S256`, `Sha256` en Kotlin pur) et un `state` (16 octets) ; ouvre l'adresse d'autorisation dans le
  **navigateur du système** (`ACTION_VIEW` sur Android, `LocalUriHandler` sur le bureau ; **jamais une `WebView`**) ; reçoit le code à
  l'adresse de redirection ; vérifie `state` (une seule fois, durée de vie 10 minutes) ; échange le code au point de terminaison de
  jeton avec le `code_verifier` ; garde jetons et expiration dans `account:<compte>`. Les jetons d'accès ne sont envoyés qu'aux hôtes
  fixes de Providers.kt (à créer) ; toute `nextLink`/`nextPageToken` qui sort de cet hôte est refusée.
- **Retour** : Android, schéma propre à l'application (`MainActivity.onNewIntent`) ; bureau, **boucle locale** (`127.0.0.1`, port libre,
  `com.sun.net.httpserver`, module `jdk.httpserver` ajouté au runtime) ouverte **le temps de la connexion seulement** (5 minutes au
  plus, une requête, chemin et `state` vérifiés, page de fin dans la langue de l'interface). L'instance unique de la 4.0 n'ouvre aucun
  port (`distribution.md`) ; cette boucle est la seule exception, et ne vit que pendant une connexion.
- **Autorisations minimales, lecture seule, aucun jeton d'identité** (`openid` non demandé) :

| | Microsoft | Google |
|---|---|---|
| Autorité | `https://login.microsoftonline.com/common/oauth2/v2.0/` (comptes d'organisation et personnels) | `https://accounts.google.com/o/oauth2/v2/auth`, jeton `https://oauth2.googleapis.com/token` |
| Portées | `Calendars.Read`, `offline_access` | `calendar.calendarlist.readonly`, `calendar.events.readonly` |
| Liste des calendriers | `GET /me/calendars` | `GET /calendar/v3/users/me/calendarList` |
| Événements | `GET /me/calendars/{id}/calendarView?startDateTime=&endDateTime=` ; `$select` limité à identifiant, `iCalUId`, sujet, début, fin, journée entière, annulé, disponibilité, réponse ; `Prefer: outlook.timezone="UTC"` ; pagination `@odata.nextLink` | `GET /calendar/v3/calendars/{id}/events?singleEvents=true&timeMin=&timeMax=&orderBy=startTime` ; `fields` limité à identifiant, `iCalUID`, résumé, début, fin, état, transparence, type d'événement ; pagination `nextPageToken` |
| Libre | `showAs` = `free` ou `workingElsewhere` | `transparency` = `transparent` ; `eventType` = `workingLocation` |
| Écarté | `isCancelled`, réponse `declined` | `status` = `cancelled`, participant « moi » à `declined` |

  Les deux API **déploient déjà les répétitions** : `GraphEvents` et `GoogleEvents` (purs) produisent directement un `CalendarPlan`
  (mêmes `PlannedEvent`/`PlannedDay`, mêmes raisons d'écart, `SkipReason.DECLINED` en plus), découpé à minuit par
  `CalendarImport.splitAtMidnight`, sans passer par `IcsRule`. `remote:<id>` = identifiant du calendrier. L'identifiant de calendrier
  coché et le compte vivent dans le magasin de secrets.
- **Jeton expiré** : rafraîchi avant la requête (60 s de marge), **un seul rafraîchissement à la fois** par compte (verrou), puis la
  requête rejouée une fois ; `invalid_grant` ou refus de rafraîchir → `REAUTH`, plus aucune requête automatique jusqu'à « Se reconnecter ».
- **Retrait** : les jetons locaux sont effacés ; Google est prévenu au mieux (`/revoke`, sans bloquer) ; Microsoft n'a pas de point de
  révocation public pour ce flux : la carte renvoie, dans son aide, vers la page des applications du compte pour révoquer.
- **Ce qu'il faut côté fournisseur** : le propriétaire termine l'inscription avant de commencer le connecteur.
  Les identifiants de client sont publics, dans Providers.kt (à créer) ; aucun secret de client ne va dans le dépôt.
  - **Microsoft** : une inscription d'application dans Microsoft Entra (gratuite), « comptes de n'importe quel annuaire
    d'organisation et comptes Microsoft personnels », plateforme « Applications mobiles et de bureau » avec les adresses de redirection
    (schéma propre à l'application pour Android, `http://localhost` pour le bureau), « Autoriser les flux de client public » = oui,
    autorisations déléguées `Calendars.Read` et `offline_access`. **Contrainte réelle** : sans éditeur vérifié (programme partenaire et
    domaine vérifié), l'écran de consentement affiche « non vérifié », et **beaucoup d'organisations bloquent le consentement
    des utilisateurs** (« Need admin approval ») ; un administrateur peut approuver l'application par son identifiant de client.
    Ce que la 3.10.0 avait déjà constaté (`connexions-externes.md`) reste vrai : là où le consentement est bloqué, la connexion Microsoft
    échoue, et le lien ICS publié ou le fichier restent la voie.
  - **Google** : un projet Cloud, un écran de consentement OAuth, les deux portées ci-dessus (portées « sensibles » : **vérification
    de l'application** par Google, avec page d'accueil et politique de confidentialité sur un domaine vérifié ; tant qu'elle n'est pas faite,
    l'application reste en « test » : 100 utilisateurs de test au plus, jetons de rafraîchissement expirant en 7 jours, écran
    « application non vérifiée »). Types de client : Android (nom de paquet + empreinte SHA-1 du certificat de signature) et
    ordinateur (boucle locale ; le « secret » de ce type est public, sans valeur). Le détail des adresses de redirection admises par Google pour
    le type Android et la classification actuelle des portées sont **à confirmer à l'inscription**.
  - Tant que l'inscription d'un fournisseur n'est pas faite, son connecteur n'est **ni compilé ni proposé** (identifiant de client vide =
    section absente) ; il n'y a alors pas de `NonFreeNet`.

### Synchronisation (`ConnectionSync`, `ConnectionWatcher`, tâche de fond)

- `ConnectionSync.run(sourceId, force)` : verrou unique, 60 s au plus par source ; seul `URL` est pris en charge dans O1.
  Il lit les secrets, appelle la porte, calcule le plan hors du fil d'interface, puis écrit réussite ou échec.
  `runDue(now)` parcourt les sources séquentiellement ; un secret absent pose `NO_SECRET` sans requête.
- `ConnectionWatcher.start()` rend un `Job`, réutilise le job actif et lance `runDue` immédiatement, puis toutes les 30 minutes.
  Android le démarre dans `MainActivity.onStart` et l'annule dans `onStop` ; `onResume` lance aussi `runDue`.
  Le bureau démarre le watcher avec ses services et relance `runDue` au retour du focus de la fenêtre.
- **Android, application fermée** : `ConnectionScheduler.apply(sources)` pose, à chaque changement des connexions, **une seule**
  `JobInfo` périodique (`setPeriodic`, période = la plus courte des fréquences régulières actives, 60 minutes au moins, `setPersisted(true)` — il
  profite de `RECEIVE_BOOT_COMPLETED`, déjà déclarée —, `setRequiresBatteryNotLow(true)`), ou l'annule s'il n'y en a aucune.
  Contrainte `setRequiredNetworkType(NETWORK_TYPE_ANY)` : le système ne lance le job qu'avec un réseau, si bien qu'un passage hors
  ligne ne compte pas comme un échec ; elle exige `ACCESS_NETWORK_STATE` (cible API 34 et plus), permission normale déclarée en
  4.2.0 (décision du 2026-11-19). L'application ouverte, elle, essaie sans condition : un échec hors ligne y est noté et rejoué. `SyncJobService.onStartJob` ouvre les services par `KairosProcess` (base ouverte
  une fois par processus, comme `ChronoReceiver`) et lance `runDue`. Aucune alarme exacte, aucun service au premier plan, aucune notification.
  `onStopJob` annule le job courant et demande sa reprise ; une exception inattendue demande aussi une reprise au système.
  Le widget (`widgets-android.md`) et les rappels (`rappels.md`) lisent `personalSnapshot` : ils suivent la synchronisation sans rien ajouter.
- Le planificateur conserve le job existant si sa période est inchangée ; les métadonnées ne repoussent donc pas son exécution.
- **Bureau** : application ouverte uniquement, sans processus de fond. Le watcher web reste prévu.
- **Un échec ne bloque jamais** : l'écran n'attend pas ; l'erreur est écrite en base et lue par la carte.
- Pas de sauvegarde à chaque synchronisation (§ Décisions) ; la première, à l'ajout, a la sienne.

### Web (O1, #260 ; `webApp/.../WebHttp.kt`, `webApp/.../WebServices.kt`, `ui/app/BrowserConnections.kt`)

- Seul le **lien ICS** est proposé. **CalDAV et OAuth n'y sont pas proposés**, pour trois raisons : (1) aucun magasin de secrets (tout
  script de l'origine lit IndexedDB, l'OPFS et `localStorage` : un mot de passe ou un jeton de rafraîchissement y serait lisible) ; (2) les
  serveurs CalDAV n'envoient en général pas les en-têtes CORS et exigent des requêtes préliminaires pour `PROPFIND`/`REPORT` ; (3) un flux
  OAuth de page web demande une inscription « application monopage » distincte et des jetons de rafraîchissement à vie courte. La version
  web reste le recours du poste verrouillé : les fichiers `.ics` y fonctionnent.
- **Lecture** : `WebHttp` (`HttpFetcher` du web) appelle `KairosWeb.fetchText` (`kairos-web.js`) : `fetch` en `GET` **sans aucun en-tête
  ajouté** (`User-Agent` et `Accept-Encoding` sont interdits aux pages, et tout en-tête hors de la liste CORS sûre, `If-None-Match`
  compris, déclencherait une requête préliminaire `OPTIONS` que les serveurs de calendrier ne servent pas), `credentials: "omit"`
  (aucun cookie), `cache: "no-store"`, `referrerPolicy: "no-referrer"`, délai total par `AbortController`. Le corps est lu en flux et
  coupé au-delà de 16 Mio (`HttpTooBigException`). La réponse rendue n'a **aucun en-tête** : l'`ETag` n'est pas exposé par défaut en CORS,
  la connexion garde donc `etag` nul et ne reçoit jamais de `304`.
- **CORS** : la lecture ne marche que si le serveur envoie `Access-Control-Allow-Origin`, ce que ni Outlook, ni Google, ni la plupart des
  serveurs de calendrier ne font toujours. Sinon `fetch` lève `TypeError`, que le navigateur ne distingue pas d'une panne de réseau :
  `HttpTransportException` (détail « TypeError: … »), donc `OFFLINE`. Sur le web, la carte dit alors « Le navigateur n’a pas pu lire ce
  lien (hors ligne, ou serveur qui n’autorise pas les pages web). » (`online_error_browser`) au lieu de « Pas de connexion. ».
- **`https` seulement** : une page `https` ne peut pas lire une adresse `http` (contenu mixte bloqué). `WebHttp.httpsOnly` est vrai ;
  `OnlineGate` refuse alors un lien `http://` en `UNSUPPORTED`, **sans requête ni demande de confirmation**. `webcal://` reste lu comme
  `https://`.
- **Redirections suivies par le navigateur** (`redirect: "follow"`) : une réponse `redirect: "manual"` est opaque (ni état ni `Location`),
  Kairos ne peut donc ni voir ni confirmer une redirection. Le changement d'hôte ne demande pas de confirmation sur le web ; il ne réussit que
  si l'hôte final autorise aussi les pages web, et le passage à `http` est impossible (contenu mixte). Aucun identifiant n'est jamais
  envoyé, si bien qu'aucun secret ne fuit vers l'autre hôte. Le lien gardé est toujours le lien demandé.
- **Persistance** (décision du propriétaire du 2026-11-21 : garder le lien dans le navigateur, plutôt qu'une connexion limitée à la
  session) : la base du navigateur est en mémoire, rechargée depuis l'instantané `kairos.json` de l'OPFS (`export-import.md` § Web version), qui ne
  contient pas les connexions. Les connexions vivent donc à part, dans le fichier `kairos-connections.json` de l'OPFS :
  - `BrowserSecrets` : magasin en mémoire, `level = NONE` ; chaque changement incrémente `version`.
  - `BrowserConnections.encode` écrit `{"version":1,"connections":[…]}` : pour chaque connexion `URL` dont le calendrier et le lien existent,
    le **nom** du calendrier, le lien, et les métadonnées (`host`, `syncEnabled`, `interval`, dates d'essai et de synchronisation, erreur,
    échecs, prochain essai, `plannedOn`, `redirectHost`). Jamais dans l'export, la sauvegarde, le fichier lié ni `kairos.json`.
  - `BrowserConnections.keep` réécrit ce fichier à chaque changement des connexions, des noms de calendriers ou des secrets, seulement si
    le texte change (un échec d'écriture est ignoré : le prochain changement réessaie).
  - Au chargement, après la restauration de l'instantané, `BrowserConnections.restore` rattache chaque entrée au calendrier **du même nom**
    (les identifiants changent après un « Remplacer » par le fichier lié), s'il existe et n'a pas déjà de connexion
    (`KairosRepository.restoreConnections`), et remet son lien dans `BrowserSecrets`. Une entrée sans calendrier, ou un fichier illisible,
    est ignoré ; la réécriture suivante l'efface. Un import « Remplacer » efface les connexions comme ailleurs, et le fichier suit.
  - Tout script de l'origine (`skohscripts.github.io`) peut lire l'OPFS : seules les pages du propriétaire du dépôt. L'aide du lien dit
    « Cette adresse est gardée dans ce navigateur. ». Aucun identifiant, mot de passe ni jeton autre que le lien lui-même.
- **Synchronisation** : `ConnectionWatcher` avec `active = pageVisible` : `runDue` au chargement, puis toutes les 30 minutes, **l'onglet
  visible seulement** (comme le fichier lié : aucun calcul dans un onglet caché). Les fréquences valent tant que la page est ouverte, comme
  sur le bureau ; aucune tâche de fond. `purgeOrphans` au démarrage.
- La démonstration (`demo`) reste sans connexion (`AppServices.online` nul).

### Interface (`ui/settings/OnlineConnectionsCard.kt`)

- **Accès au réseau** (`ui/app/NetworkAccess.kt`, `AppServices.networkAccess`, nul hors Android ; `android/AndroidNetworkAccess.kt`) :
  `blocked()` vrai si `checkSelfPermission(INTERNET)` est refusée (autorisation « Réseau » de GrapheneOS, qui rend `INTERNET` révocable) ou
  si `ConnectivityManager.activeNetworkInfo` est `BLOCKED` (règle du système pour l'app) ; `openSettings()` ouvre
  `ACTION_APPLICATION_DETAILS_SETTINGS` de Kairos, comme le refus du calendrier du téléphone. `offlineHelp(erreur, accès)` choisit le texte :
  `online_network_blocked`, `online_network_hint`, ou rien (autre erreur, ou hors Android). Le dialogue d'erreur d'un ajout et l'aperçu
  CalDAV l'affichent avec le bouton `online_network_settings`.
- **Navigateur** (`OnlineConnections.browser`, vrai sur le web) : « Ajouter une connexion » ouvre directement le lien ICS, sans menu ni
  CalDAV ; l'activation dit `online_activation_web`, l'aide du lien `online_link_help_web` ; `connectionErrorText(error, browser)` rend
  `online_error_browser` pour `OFFLINE`, dans la ligne de la connexion, le dialogue d'erreur et la barre de « Synchroniser maintenant ».

- `AppServices.online` et `connectionSync` sont nullables, ajoutés en dernier avec `null` par défaut.
  La démonstration les fixe tous deux à `null` ; le web ne fournit actuellement aucun service en ligne.
- `OnlineConnectionsCard` apparaît dans Données après `CalendarsCard` seulement si `services.online != null`.
  Le menu « Ajouter une connexion » propose « Lien ICS » et « Serveur CalDAV » ; les connexions affichent date locale de réussite, hôte,
  fréquence, pause et erreurs.
- O1 possède ses dialogues d'activation, saisie, confirmation HTTP/redirection et aperçu ; il ne réutilise pas `CalendarImportDialog`.
  Le plan d'aperçu est transitoire ; après rotation, il est relu, tandis que les champs modifiables restent sauvegardés.
  « Remplacer le lien » apparaît pour un lien ICS en `AUTH`, `GONE`, `NO_SECRET` et `REDIRECT_HOST`.
- **CalDAV** : dialogue d'activation (`online_caldav_activation`), saisie (adresse, identifiant, mot de passe masqué, aide
  `online_caldav_help`, « Se connecter »), choix des calendriers (hôte, `online_caldav_pick_help`, une case par calendrier, **aucune cochée**,
  « Masquer les titres », « Aperçu » actif dès une case), aperçu (par calendrier : créneaux et journées, ou l'erreur de sa lecture ;
  « Ajouter » actif si au moins un calendrier a été lu). Le mot de passe et les adresses des calendriers vivent dans un `remember`, jamais
  dans l'état sauvegardé : après une rotation, le parcours reprend à la saisie (adresse et identifiant gardés). Une erreur de découverte
  s'affiche dans le dialogue d'erreur ; `UNSUPPORTED` y devient `online_caldav_address` (adresse non `https` ou avec identifiant).
  Une connexion CalDAV en `AUTH` montre « Modifier le mot de passe » (dialogue d'un champ, « Enregistrer ») ; en `UNSUPPORTED`, le texte
  `online_caldav_unsupported` conseille le lien ICS. Un CalDAV en `NO_SECRET` se retire et se rajoute (aucun « Remplacer le lien »).
  Le remplacement prévisualise le lien, restaure l'ancien secret si l'écriture échoue, puis force une synchronisation.
  Une connexion en pause reste en pause, même pour une demande manuelle.
- `CalendarsCard` affiche `lastSyncAt` plutôt que `importedAt` pour une connexion et masque son bouton fichier « Réimporter ».
  Son retrait passe par le service en ligne pour effacer aussi les secrets.
  Avec `services.online != null`, son texte d'introduction (`calendars_body_online`) ne dit plus « Kairos ne se connecte à aucun compte » : il garde la
  première phrase seule ; sans service en ligne (web), le texte historique reste.
- Couleurs par `MaterialTheme.colorScheme` seulement ; l'erreur est une ligne de texte avec l'icône existante `Warning`,
  **pas** de conteneur d'erreur : ce sont des incidents attendus, pas des échecs de l'application (`DESIGN_SYSTEM.md`). Cibles de 48 dp.
- Carte du guide `online_connections` implémentée (Organiser, `since = "4.2.0"`, Android/bureau, cible Réglages → Données).
  `FeatureCatalog.README_FEATURES` contient « Online connections ».
- Textes dans les six langues (`values*/strings.xml`), apostrophe typographique `’`.

### Isolation du mode solo et de l'espace Équipe

- **Mode solo** : tant qu'aucune connexion n'est ajoutée, aucune ligne de connexion n'existe, aucune tâche de fond n'est planifiée,
  `ConnectionWatcher` ne trouve rien de dû, l'export est identique à l'octet près. `Settings` n'a aucun champ nouveau.
- **Espace Équipe** : les créneaux synchronisés sont des créneaux importés de l'espace Perso (`personalView`, `equipe.md`) ; la synchronisation
  n'écrit que les tables de calendrier Perso et `calendar_connection`. Elle ne lit ni n'écrit aucune table `team_*`, ne passe par aucun filtre d'équipe et
  ne voit pas `teamView`. Aucune adresse, aucun hôte, aucun nom de calendrier connecté, aucun secret n'entre dans un paquet, un rapport ou une
  sauvegarde d'équipe (`equipe-echanges.md`) ; la charge de « moi » compte les créneaux synchronisés comme les créneaux importés
  (`connexions-externes.md`). Aucun collègue ne reçoit rien. Une tâche reçue d'une boîte de réception CalDAV naît dans l'espace Perso
  (`taches-caldav.md` R4, `TeamIsolationTest.kt::noTeamTaskIsReceived`), et un miroir ne publie aucune tâche d'équipe
  (`caldav-task-mirror.md` R7, `TeamIsolationTest.kt::noTeamTaskIsPublished`).

### F-Droid, distribution et publication

- **Un seul APK** (`distribution.md`) : celui de F-Droid et des releases GitHub, même signature, reproductible (`publication.md`). `INTERNET` n'est
  pas conditionné par une variante ou un drapeau. Les identifiants OAuth resteront des constantes publiques lors de O3/O4.
- **Anti-fonctionnalités** : l'étiquette est **par application**, pas par fonction. Dès que le code d'un connecteur dédié à un service non
  libre (Microsoft, Google) est dans l'APK, **tous** les utilisateurs de la fiche F-Droid la voient, même s'ils n'activent rien. Donc :
  - `NonFreeNet` est **déclaré** dans la recette (`AntiFeatures: NonFreeNet`, description anglaise : « Optional, off-by-default connectors
    to Microsoft 365 and Google Calendar ») dans la **version qui embarque le premier de ces connecteurs**, et pas avant ;
  - le lien ICS et CalDAV sont des protocoles génériques : aucune étiquette à eux seuls ;
  - aucune étiquette n'est omise « pour ne pas faire peur » : la règle de `connexions-externes.md` (« une anti-fonctionnalité non déclarée
    entraîne un refus ») s'applique à chaque version.
  `fdroid_check.sh` fait passer `fdroid lint` et `rewritemeta` sur la recette canonique avec l'étiquette ; la fiche Fastlane et la page
  de téléchargement cessent de dire « aucune permission réseau » (§ Impacts).
- **Jalons** : O1-O4 selon la checklist de l'État. O1 apporte `INTERNET`, pas avant.
  Les inscriptions conditionnent le démarrage de O3/O4 ; faute d'inscription, O1+O2 sortent en 4.2.0 sans `NonFreeNet`, O3/O4 en 4.3.0.
  `INTERNET` est la seule permission de cette fonctionnalité ; `SCHEDULE_EXACT_ALARM` vient des alertes du chrono.
  La permission réseau ne revient pas en arrière dans une version mineure.
- **Version** : prévue `4.2.0` (`kairos.versionCode` 40200, formule de `distribution.md`) : elle change une décision fondatrice, mais arrive dans une version mineure : la 4.0.0 a déjà ouvert la série majeure
  (choix du 2026-11-04 ; la règle « jamais en arrière dans une version mineure » vaut à partir de la 4.2.0).
  La PR de publication doit encore ajouter `40200.txt` dans les six langues, qui **dit** l'ajout de la permission réseau et que tout est désactivé par défaut,
  et actualiser la recette F-Droid et les textes d'anti-fonctionnalité.
  O1 seul ne justifie pas l'étiquette `NonFreeNet` ; elle sera ajoutée seulement avec Microsoft ou Google.

### Décisions et pièges tracés

- **Rouvrir « sans permission réseau »** (propriétaire, 2026-10-26, #139) : remplace la décision du 2026-10-24 de
  `connexions-externes.md` ; contreparties acceptées : la fiche F-Droid et les textes de publication ne disent plus « aucune permission
  réseau », `NonFreeNet` apparaît avec les connecteurs Microsoft et Google, la permission arrive avec la 4.2.0 (prévue pour la 4.0.0, reports du 2026-11-04 puis du 2026-11-15). Le calendrier du téléphone (3.10.0)
  et le fichier `.ics` restent, hors ligne, la voie de qui ne veut pas du réseau.
- **Un seul APK avec `INTERNET`**, plutôt que deux APK (un « sans réseau », un « en ligne »). Écarté : deux identifiants d'application ou deux
  signatures, donc des données non partagées, une fiche F-Droid double, une reproductibilité à prouver deux fois, et des utilisateurs qui ne savent
  pas lequel prendre. Le prix est une permission réseau accordée même sans connexion active.
- **`INTERNET` demandée à l'exécution : impossible sur Android.** C'est une permission « normale », accordée à l'installation, qu'on ne peut ni
  demander ni refuser ensuite. Le consentement est donc dans Kairos (interrupteurs, dialogue qui dit ce qui est envoyé), et la garantie est
  dans le code (`OnlineGateTest.closedGateNeverTouchesTransport`, `NetworkIsolationTest`), pas dans le système.
- **Calendriers désactivés par défaut sur toutes les plateformes** : l'ajout explicite vaut consentement.
  Écarté : déduire une activation d'un import. Le comportement historique du bureau reste hors de ce changement.
- **`ACCESS_NETWORK_STATE` et contrainte réseau du planificateur** (propriétaire, 2026-11-19, revue de la PR #242) : sans
  `setRequiredNetworkType(NETWORK_TYPE_ANY)`, chaque passage hors ligne comptait comme un échec (cinquième échec : 6 h d'attente) ;
  avec `targetSdk` 36, `JobScheduler.schedule` lève une `SecurityException` sans `ACCESS_NETWORK_STATE`
  (https://developer.android.com/about/versions/14/behavior-changes-14). Permission normale : aucune demande à l'utilisateur, aucun
  accès au réseau, aucune anti-fonctionnalité F-Droid. Écarté d'abord (« ne pas ajouter de permission pour détecter une panne »),
  rouvert par le propriétaire.
- **`JobScheduler`, pas `WorkManager`, pas `AlarmManager`.** `WorkManager` ajoute une dépendance et fusionne ses propres permissions dans le manifeste ;
  `AlarmManager` sans permission exacte (`rappels.md`) fonctionnerait mais réveillerait le téléphone sans condition. `JobScheduler` est le
  mécanisme du système pour un travail périodique, sans permission exacte, avec reprise au redémarrage déjà couverte.
- **Pas de Ktor, pas d'OkHttp, pas d'AppAuth, pas de bibliothèque XML.** `HttpURLConnection` (Android) et `java.net.http` (bureau, déjà au
  runtime depuis M5) font ce qu'il faut (`GET`, `POST`, et `PROPFIND`/`REPORT` sous réserve du piège ci-dessous pour Android) ; Ktor serait une dépendance de plus (graphe de construction
  reproductible, taille de l'APK de 2 Mo) pour un code partagé que l'interface `HttpFetcher` donne déjà ; AppAuth, libre, tire des
  dépendances pour un flux d'une page de code qu'on teste mieux chez soi ; un lecteur XML maison de quelques dizaines de lignes est le seul
  qui marche en wasm et sans XXE. Le propriétaire confirme cette contrainte le 2026-11-06 ([#212](https://github.com/SKOHscripts/Kairos/issues/212#issuecomment-6687966751)).
  Piège de O2 : `HttpURLConnection` peut refuser `PROPFIND` et `REPORT`.
  Tester réellement sur Android 8 à 16 : (1) méthode telle quelle ; (2) HTTP/1.1 minimal sur `SSLSocket` système, dans `AndroidHttp.kt` seulement.
  (3) OkHttp reste le dernier recours, avec **accord explicite du propriétaire après cet essai réel**, jamais une décision implicite d'implémentation.
  Écartés : réflexion sur `method` (API cachées) et `X-HTTP-Method-Override` (Radicale ne le prend pas en charge).
  Le bureau (`java.net.http`) accepte ces méthodes.
- **Lien ICS et URL de calendrier = secrets.** Ils donnent l'agenda à qui les a ; ils sont chiffrés comme un mot de passe, absents de la base,
  de l'export, des journaux et de l'affichage (hôte seul).
- **Ne rien écrire si la réponse n'est pas un calendrier complet** : un portail captif ou une page de connexion répond 200 en HTML ; un calendrier
  tronqué effacerait des réunions réelles (la synchronisation remplace le futur). Un calendrier légitimement vide est écrit.
- **Pas de sauvegarde à chaque synchronisation** : la première (ajout) a sa sauvegarde comme tout import ; ensuite la synchronisation ne remplace que le
  futur de **son** calendrier, comme « Réimporter », sans toucher aux créneaux manuels ni aux autres calendriers (`ConnectionRepositoryTest`).
  Une sauvegarde par heure remplirait le dossier des sauvegardes.
- **Les événements, jamais les corps.** La réponse brute n'est ni gardée ni journalisée ; seuls titre (ou « Occupé »), début, fin, identifiant
  d'événement et journée entière entrent en base, comme à l'import. Les API Microsoft et Google sont interrogées avec une liste de champs
  réduite : Kairos ne reçoit même pas la description, le lieu ni les participants.
- **Certificats du système seulement.** Un serveur à autorité privée, ou un réseau d'entreprise qui inspecte le TLS avec sa propre autorité,
  échoue (`TLS`). Écarté : accepter les autorités de l'utilisateur ou ignorer l'erreur (une porte ouverte aux interceptions, pour un gain réservé à
  quelques réseaux) ; piste à rouvrir si les retours le demandent, avec un épinglage explicite.
- **`http` en clair confirmé pour un lien ICS, jamais avec un identifiant ni un jeton.** Un lien clair est lisible par le réseau, mais sans
  identifiant il n'y a pas d'identifiant à voler : la confirmation suffit. Un mot de passe CalDAV ou un jeton en clair est refusé sans appel.
- **Redirection vers un autre hôte** : suivie seulement si l'utilisateur le confirme (lien ICS) ; refusée avec des identifiants ; `https` vers
  `http` refusée. Google et Outlook servent souvent le fichier depuis un hôte différent de celui du lien.
- **Retour OAuth par boucle locale sur le bureau, schéma propre sur Android** (RFC 8252) plutôt qu'une page hébergée ou une `WebView` : la `WebView`
  verrait le mot de passe (interdit par les deux fournisseurs et par l'esprit du flux) ; une page de redirection hébergée suppose un serveur du projet.
- **`Déconnecter` ≠ `Retirer`** : on peut vouloir cesser de se connecter sans perdre la trace de ses journées. Déconnecter fait du calendrier un calendrier
  importé ordinaire (réimport d'un fichier toujours possible).
- **Les connexions ne sont pas exportées** : l'appareil destinataire reçoit les événements, pas les accès.
  Écarté : transporter les secrets avec les données. Le maintien des connexions déjà locales suit D1, pas un effacement à chaque fusion.
- **Corps de réponse plafonné à 16 Mio** (`MAX_BODY_BYTES`) : un fichier de 5 000 événements fait environ 3 Mio ; au-delà, c'est une
  erreur de serveur, pas un agenda.
- **Dates des journées entières de Microsoft Graph** : l'API les rend à minuit dans un fuseau ; la date retenue est celle de `start.dateTime` telle
  qu'écrite, sans conversion. **À vérifier sur de vrais comptes** (créés dans un autre fuseau) avant livraison de O3.
- **Hors périmètre de cette spec, noté** : le journal et la vue « État de la connexion » en détail (historique des synchronisations) ; le
  mode « sans réponse du serveur depuis N jours » signalé en badge ; un identifiant d'application OAuth personnalisé.
- **D1 — Table locale séparée** (proposée le 2026-11-11, implémentée le 2026-11-12, **validée par le propriétaire le 2026-11-19**).
  Choisi : `calendar_connection`, selon § État local et remplacement des lignes, pour survivre aux fusions.
  Écartés : colonnes sur `calendar_source`, connexion dans le snapshot ou l'export ; leur cycle de vie ne convient pas.
  Accepté (auteur de la PR #242 et propriétaire, 2026-11-19) : `replaceAll` écrase les connexions sans les fusionner ; les liens orphelins restent dans le magasin de secrets jusqu'au prochain lancement.
- **D2 — Différentiel par identité** (proposée le 2026-11-11, implémentée le 2026-11-12, **validée par le propriétaire le 2026-11-19**).
  Choisi : § Différentiel et date affichée, pour éviter des écritures et identifiants nouveaux chaque heure.
  Écarté : effacer puis réinsérer les événements identiques.
- **D3 — Date de réussite locale** (proposée le 2026-11-11, implémentée le 2026-11-12, **validée par le propriétaire le 2026-11-19**).
  Choisi : § Différentiel et date affichée, pour éviter les conflits d'horodatage entre appareils.
  Écarté : rafraîchir le champ partagé `importedAt`.
- **D4 — Serveur autoritaire pour les événements connectés** (proposée le 2026-11-11, implémentée le 2026-11-12, **validée par le propriétaire le 2026-11-19**).
  Choisi : § Autorité du serveur et conflits, pour ne pas demander de résoudre des valeurs transitoires.
  Écarté : remplir « À revoir » avec ces divergences.
- **D5 — Rattachement au calendrier existant** (proposée le 2026-11-11, implémentée le 2026-11-12, **validée par le propriétaire le 2026-11-19**).
  Choisi : § Rattachement par le nom, pour garder l'identité reçue du fichier lié.
  Écarté : créer systématiquement un doublon suffixé.
- **D6 — Verrou commun, état hors portée** (proposée le 2026-11-11, implémentée le 2026-11-12, **validée par le propriétaire le 2026-11-19**).
  Choisi : § Un seul écrivain et portée inchangée, pour sérialiser les données sans partager l'état de l'appareil.
  Écartés : écrivain parallèle et nouveau genre de synchronisation pour les connexions.
- **D7 — Périmètre réduit aux calendriers** (propriétaire, 2026-11-06, [#212](https://github.com/SKOHscripts/Kairos/issues/212#issuecomment-6687966751)).
  Choisi : le retrait tracé une seule fois dans § Hors périmètre, pour respecter la clôture du propriétaire.
  Écarté : maintenir la proposition abandonnée.
- **D8 — Permission avec O1 seulement** (propriétaire, 2026-11-06, [#212](https://github.com/SKOHscripts/Kairos/issues/212#issuecomment-6687966751)).
  Choisi : `INTERNET` dans la première PR réseau ; seule permission de cette fonctionnalité, distincte du chrono.
  Écarté : ajouter une permission inutilisée dans une PR préalable.
- **D9 — Inscriptions avant O3/O4** (propriétaire, 2026-11-06, [#212](https://github.com/SKOHscripts/Kairos/issues/212#issuecomment-6687966751)).
  Choisi : jalons bloqués jusqu'aux identifiants, selon l'État et § OAuth, pour livrer des connecteurs utilisables.
  Écarté : commencer ou embarquer un connecteur sans inscription ; repli O1+O2 puis 4.2.0.
- **D10 — Chaque PR apporte sa preuve** (propriétaire, 2026-11-06, [#212](https://github.com/SKOHscripts/Kairos/issues/212#issuecomment-6687966751)).
  Choisi : captures nettoyées et rapport manuel (§ Critères de succès), car le propriétaire n'a pas les comptes nécessaires.
  Écarté : reporter toute vérification réelle sur le propriétaire.
- **Aperçu autorisé distinct** (2026-11-12) : choisi `preview` sans ligne persistée, pour lire avant l'ajout ; écartée une connexion temporaire.
- **Secret avant commit** (2026-11-12) : choisi `beforeCommit` dans la transaction, pour annuler l'ajout si le secret échoue ; écartée l'écriture après commit.
- **Cycle visible du watcher** (2026-11-12) : choisi un `Job` annulable et les reprises natives, pour arrêter le travail invisible ; écarté un watcher Android permanent.
- **Notification D2/D6 ciblée** (2026-11-12) : choisi le comparatif de snapshot optionnel pour les écritures en ligne ; écarté un changement global de `write`.
- **Fixtures d'ancien schéma** (2026-11-12) : choisi de retirer aussi `calendar_connection`, pour éviter le marqueur 14 ; écarté le seul retrait de `sync_*`.
- **Clé de bureau privée** (2026-11-12) : choisi POSIX `600` ou ACL propriétaire et conservation du chiffrat sans clé ; écartés droits publics et régénération silencieuse.
- **Services optionnels** (2026-11-12) : choisi deux champs nullables en fin d'`AppServices`, pour garder les services sans réseau ; écartée leur reprise en démonstration.
- **Date et actions cohérentes** (2026-11-12) : choisi `lastSyncAt` et aucun réimport fichier pour une connexion ; écartée l'affichage d'une date partagée artificielle.
- **Lien web gardé dans le navigateur** (2026-11-21, propriétaire) : choisi un fichier `kairos-connections.json` dans l'OPFS, rattaché par le
  nom du calendrier au chargement ; écartées la connexion limitée à la session (inutile après un rechargement) et IndexedDB (l'OPFS porte
  déjà `kairos.json` et `kairos-sync.json`, même exposition à l'origine, et se lit par les mêmes fonctions).
- **Aucun en-tête sur le web** (2026-11-21) : choisi une requête CORS « simple » ; écartés `If-None-Match` et `User-Agent`, qui
  déclencheraient une requête préliminaire refusée par la plupart des serveurs.
- **`http://` refusé d'emblée sur le web** (2026-11-21) : choisi `HttpFetcher.httpsOnly` lu par `OnlineGate`, pour ne pas demander une
  confirmation suivie d'un échec certain (contenu mixte) ; écarté un message d'erreur après coup.

### Points ouverts

- **Premier essai réel sur Android (2026-11-21)** : avec `caldav.mailo.com` (qui marche sur le même téléphone dans DAVx⁵),
  « Pas de connexion » dès la découverte : une panne de transport. Le serveur parle HTTP/1.1, n'a qu'une adresse IPv4 et sert plusieurs noms
  derrière un frontal (`proxy-dav.mailo.com`). Cause supposée : SNI non envoyé par le socket superposé ; d'où le SNI explicite, l'essai de
  chaque adresse et le détail technique affiché. À confirmer par un second essai.

- O2 Android : essai réel du transport `AndroidRawHttp` (Android 8 à 16 si possible) par le propriétaire, avant la publication : ajout d'un
  serveur CalDAV (Radicale local ou Nextcloud), liste des calendriers, aperçu, ajout, « Synchroniser maintenant », mauvais mot de passe
  (`AUTH`, « Modifier le mot de passe »), certificat d'un autre nom (`TLS`). Sur le JVM, la même couche (copie de test) a passé le 2026-11-21
  `PROPFIND`, `REPORT`, 401 et un nom d'hôte absent du certificat contre un Radicale réel en TLS. OkHttp reste écarté sauf échec réel.
- O3/O4 : inscriptions du propriétaire, adresses de retour et vérification des portées (§ OAuth).

### Impacts restants sur les specs existantes

Les reports O1 dans `synchronisation.md`, `modele-donnees.md`, `connexions-externes.md`, `reglages.md` et `visite-guidee.md` sont effectués.
Les éléments ci-dessous restent à reporter au jalon ou à la publication concernés :

- `architecture.md` : exceptions réseau de plateforme, `core` pur, absence de nouvelle dépendance.
- `distribution.md` : APK unique, `INTERNET` avec O1, consentement par connexion.
- `publication.md` et `fdroid/README.md` : permission réseau facultativement utilisée, chrono avec `SCHEDULE_EXACT_ALARM`, anti-fonctionnalités selon les connecteurs embarqués.
- `README.md` et `README.fr.md` : fonctionnalité des connexions en ligne, formulations « sans réseau », puce et tableau correspondants.
  `FeatureCatalog`, six langues et carte du guide doivent rester cohérents (`liste-fonctionnalites.md`).
- `docs/ROADMAP.md` : #139 suit O1-O4, #212 porte l'implémentation ; 4.2.0 confirmée, O3/O4 conditionnels.
  `docs/spec/README.md` : index et renvoi depuis `connexions-externes.md`.
- `soutien.md` : l'absence de permission ajoutée concerne le don, pas l'ensemble de l'APK.
- `equipe.md`, `equipe-echanges.md` et les specs `equipe*.md` concernées : l'espace Équipe reste sans réseau ni échange automatique.
  Les permissions concernent les calendriers et le chrono ; paquets et rapports ne contiennent aucune connexion.
- `export-import.md` : aucune donnée de connexion exportée ; préciser le stockage web après arbitrage de O1.
- `bureau-avance.md` : proxy système aussi pour le réseau de calendrier du bureau ; diagnostic sans envoi distant inchangé.
- `rappels.md` : préciser que les rappels n'utilisent pas le réseau.
  `ordonnancement.md` : créneaux connectés traités comme les créneaux importés.
  `demarrage.md` : rapport de plantage sans envoi, sans invoquer l'absence globale de `INTERNET`.
- `i18n.md` : textes dans les six langues.
  `accessibilite.md` : cibles et libellés de la carte.
  `visite-guidee.md` : carte `online_connections` (les services de démonstration sont déjà documentés).
- `site/en/privacy/index.html` (politique de confidentialité, `publication.md`) : O3 et O4 y ajoutent Microsoft et Google
  (portée en lecture seule, jetons sur l'appareil), avec la date « Last updated ». La boîte de réception de tâches y figure
  depuis le 2026-12-24 (`taches-caldav.md` § Interfaces), la publication des tâches aussi (`caldav-task-mirror.md` § Interfaces).
- `docs/plan-v3-kotlin.md` : conserver l'historique M0, ajouter seulement un renvoi vers cette décision lors de l'implémentation.
- `fdroid/com.skohscripts.kairos.yml` : `NonFreeNet` à l'embarquement de Microsoft ou Google seulement.
  `fastlane/metadata/android/*/full_description.txt` et `site/` : l'absence de réseau est remplacée par les connexions facultatives (fait avec O1, PR #242). Reste la note finale `40200.txt` dans les six langues, au cycle de publication.
  `kmp/desktopApp/build.gradle.kts` : `jdk.httpserver` avec OAuth (le manifeste O1 est déjà modifié).
  Ne modifier version ou tags que dans le cycle de publication prévu.
