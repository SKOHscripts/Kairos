# Feuille de route et GitHub Project

_Rôle : planifier les prochaines versions de Kairos avec les issues, les milestones
et un GitHub Project, et faire entrer les retours des utilisateurs dans ce circuit.
Ce document décrit le circuit ; les décisions de conception restent dans
`docs/spec/` (voir `CLAUDE.md`)._

Les issues, les milestones et les labels sont en **anglais** (comme les issues des
utilisateurs) ; ce document est en français comme le reste de `docs/`.

## Ce qui est en place dans le dépôt

### Milestones

| Milestone | Sens |
|---|---|
| `3.7.0` | Version préparée (`30700`, notes de version FR/EN ; tag `v3.7.0` posé par le propriétaire) : suites du guide (#94, #95), déplacer depuis la vue Semaine (#106), fériés des créneaux « jours ouvrés » par défaut (#109), export et filtres des statistiques (#113, #114), thème sombre (#72), Réglages par catégories (PR #124). |
| `3.8.0` | Version préparée (`30800`, notes de version FR/EN ; tag `v3.8.0` posé par le propriétaire) : vue Mois (#107), créneaux mensuels (#108), une seule occurrence d'un créneau (#110), évolutions des statistiques (#112), corriger les estimations (#101), rappels (#103, spec `rappels.md`), première tâche d'équipe guidée (#97). |
| `3.9.0` | Version préparée (`30900`, notes de version FR/EN ; tag `v3.9.0` posé par le propriétaire) : noms des niveaux (#93), meilleures heures mesurées par l'efficacité (#105), accompagnement des récurrences et des Réglages (#98), jours et heures par membre (#104), notes dans les échanges (#120), propositions d'un membre (#121), dossier des données, diagnostic et proxy du bureau (#115, spec `bureau-avance.md`), lien « Voir la dernière version » sur Android (#143). #75 en sort (choix du propriétaire, 2026-10-24), rangé en `3.11.0`. |
| `3.10.0` | Version préparée (`31000`, notes de version FR/EN ; tag `v3.10.0` posé par le propriétaire) : connexions externes **sans réseau ni compte** (suivi : #140) : import d'un calendrier `.ics` en créneaux occupés, journées entières en badge (#136, spec `connexions-externes.md`), fichier lié sur le bureau et Android avec garde contre une modification faite ailleurs (#137, la moitié « écriture » de #88), calendriers du téléphone lus en direct (#138, `READ_CALENDAR` facultative). |
| `3.11.0` | Version préparée (`31100`, notes de version dans les six langues ; tag `v3.11.0` posé par le propriétaire) : espagnol, allemand, russe et italien en plus du français et de l'anglais, suivant la langue du système (#75, spec `i18n.md`) ; fiches du magasin et page web dans ces langues. Les langues que la police ne couvre pas ou qui s'écrivent de droite à gauche : #147 (Backlog). |
| `3.12.0` | Version préparée (`31200`, notes de version dans les six langues ; tag `v3.12.0` posé par le propriétaire) : widgets Android « Maintenant » et « Journée » (#150, spec `widgets-android.md`), récapitulatif du jour en notification (#151, `rappels.md`), en deux PR (le passage de version dans la seconde) ; sans issue, livrée dans la même version (choix du propriétaire du 2026-10-28) : la couleur par défaut passe du miel à l'océan (thème, icônes d'installation, boutons de téléchargement, site, captures ; `apparence.md` § Couleur par défaut). |
| `4.0.0` | **Version majeure**, préparée (`40000`, notes de version dans les six langues ; tag `v4.0.0` à poser par le propriétaire ; PR empilées, le passage de version en dernier) : ce qui change le modèle de données, le format d'échange ou une décision fondatrice de `docs/spec/`. Synchronisation par fichier avec fusion à la lecture (#88) et durées apprises partagées (#100) (`synchronisation.md`, PR #183 à #191) ; estimateur par modèle (#99, `estimateur-modele.md`, PR empilées #173 à #180, mis en avant comme fonctionnalité majeure de la 4.0 ; garde allégée, PR #187) ; type requis pour sortir de « À traiter » (PR #186, `vue-jour.md`) ; paquet Arch Linux AUR `kairos-bin`, publié par la CI à chaque version stable (`distribution.md` § Paquet Arch Linux ; tags `v4.*` ajoutés à `kmp-release.yml`) ; corrections de la QA d'avant 4.0 (PR #192 : agents de test en solo, en équipe, en synchronisation et en estimation, le 2026-11-04). Décision du 2026-10-26 : **plusieurs équipes par base (#118) : non**, une équipe par base (`equipe.md`). Les connexions en ligne passent en `4.1.0` (choix du propriétaire du 2026-11-04). |
| `4.1.0` | Version préparée (`40100`, notes de version dans les six langues ; tag `v4.1.0` posé par le propriétaire ; milestone fermé le 2026-11-21 ; premier cycle de betas, `4.1.0-beta.1` à `beta.9`, `distribution.md` § Cycle des versions) : sous-tâches et enchaînement (#201, #209), « Donner un avis » (#211), aperçu des liens de la page (#217), notifications du chrono à l'heure (#219) et garde-fou du chrono (#220), corrections (#193 à #197), page « L'histoire de Kairos », taille du texte (#229), cloches du pomodoro (#234) et méthode GTD (#235) (prévues pour la 4.2.0, fusionnées pendant les betas, livrées ici), prévisions par tâche (#232), Bilan de la semaine et du mois et fiche par groupes (#233), ce qui traîne. Toujours **sans permission réseau** : les connexions en ligne (#139, #144, parent #140), prévues ici, passent en `4.2.0` (choix du propriétaire du 2026-11-15). |
| `4.2.0` | Version préparée (`4020099`, notes de version dans les six langues ; tag `v4.2.0` posé par le propriétaire ; milestone fermé le 2026-11-21 ; après `4.2.0-beta.1`, une seule beta ; PR empilées, le passage de version en dernier) : connexions en ligne facultatives, O1 : lien ICS sur Android et le bureau (#139, PR #242 de @pyroMain404, `connexions-en-ligne.md` ; décisions du propriétaire du 2026-11-19 : D1 à D6, lien demandé gardé après une redirection temporaire, `ACCESS_NETWORK_STATE`), qui **rouvre « sans permission réseau »** (`INTERNET`, désactivé par défaut) ; conseils au bon moment (#221) ; une seule app « Kairos » pour la beta et la stable (nouvelle formule du `versionCode`) ; remplacement des anciennes entrées « Kairos Preview » ; spec de la mise à jour automatique du bureau (#249, PR #250, non implémentée). CalDAV (O2), Microsoft (O3), Google (O4) et la tranche web restent à venir (#139, parent #140) ; #144 fermée « not planned » le 2026-11-06. |
| `4.3.0` | Version préparée (`4030099`, notes de version dans les six langues ; tag `v4.3.0` posé par le propriétaire ; milestone fermé le 2026-11-21 ; première mineure « au fil de l'eau », une seule PR #256 avec le passage de version) : style « Cadran », inspiré d'iOS, au choix à côté de Material (`style-cadran.md`, décision du propriétaire du 2026-11-20 qui rouvre « Material 3 uniquement »). |
| `4.4.0` | Version préparée (`4040099`, notes de version dans les six langues ; tag `v4.4.0` à poser par le propriétaire une fois fusionnées les PR #263, #265, #266 et #268, puis celle des notes) : calendriers en ligne : CalDAV (O2) sur Android et le bureau (#259, PR #263), et le lien ICS sur le web, gardé dans le navigateur (#260, PR #265), deux des issues par connecteur issues de #139 le 2026-11-21 (`connexions-en-ligne.md`) ; jours fériés de 13 pays intégrés, table recalculée à chaque version, et calendrier importé compté comme fériés (#264, PR #266 et #268, `jours-feries.md`) ; passage à la licence AGPL v3 ou ultérieure, documentation en CC BY-SA 4.0 (`licence.md`, PR #258, décision du propriétaire du 2026-11-21). |
| `4.5.0` | Créée le 2026-11-21 (4.6.0 à sa création, avancée avant le Microsoft Store par le propriétaire le même jour) : le temps de travail. Plus de durées réelles (« Temps passé ? » à la coche, revue des tâches sans temps, « Fait, suivante », #271, `durees-reelles.md`) ; dérangements signalés après coup, leurs statistiques et les dérangements attendus dans le disponible, la frise et la prévision par tâche (#272, `derangements.md`) ; carte persistante « Ta journée » avec proposition de deep work (#274, `ta-journee.md`). |
| `4.6.0` | Créée le 2026-11-21 (4.5.0 jusqu'au 2026-11-21, permutée avec le temps de travail par le propriétaire) : publication du bureau sur le Microsoft Store (#215, décidé le 2026-11-25 : paquet MSIX « Kairos Planner » signé par le Store, qui supprime l'alerte SmartScreen sans attendre la signature Authenticode, #117 ; mêmes données que le `.msi` ; politique de confidentialité sur le site ; `distribution.md` § Microsoft Store). Partager vers Kairos sur Android : un lien ou un texte partagé devient une note, et images dans les notes (galerie, photo, fichier, presse-papiers, partage), livrés en 4.6.0-beta.2 (#293 et #295, ajoutés le 2026-11-27, `partage-android.md`, `notes-images.md`). ; notes vocales dans les notes, avec une tuile des réglages rapides sur Android (#299, `notes-vocales.md`). ; en ligne le 2026-12-01, soumission automatique des versions finales par la CI (job `store`). Signature Windows (#117) abandonnée le 2026-12-01 après le refus de SignPath Foundation ; mise à jour automatique du bureau (#249) abandonnée avec elle. |
| `4.7.0` | Créée le 2026-12-05 par le propriétaire pour les issues de la suite [wip], dans l'ordre du Gantt de la suite (`docs/plan/gantt.md` de SKOHscripts/wip, SKOHscripts/wip#28) : adopter les fondations communes, labels, modèles, skills et conventions (#312, après SKOHscripts/wip#8, #9, #10 et #12) ; carte du code produite par le générateur de wip (#313, après SKOHscripts/wip#17). Ajoutée le 2026-12-12 par le propriétaire, une fonctionnalité visible : chrono visible hors de Kairos, mini-fenêtre du bureau, « Dérangé » dans la notification Android et réglages du pomodoro clarifiés (#324, retour d'un utilisateur, `chrono-visible.md` ; pas de minuteur de pause). Ajoutés le même jour par le propriétaire : le Bilan sur 7 ou 30 derniers jours ou sur une plage choisie (mode « Période », sans issue, `bilan.md`) et les sources scientifiques du pomodoro, dans l'application et sur une page du site (comme les habitudes). Ajoutées le 2026-12-13 par le propriétaire, sur un corpus de 26 références : pauses au bon moment (compte du travail continu d'une tâche à l'autre, cloche qui attend la fin proche de la tâche, pause proposée à « Fait », note « Pour reprendre », `pauses-pomodoro.md`). Passée en beta le 2026-12-14 par le propriétaire, pour faire essayer ces fonctionnalités sans attendre la suite : `4.7.0-beta.1` (`4070001`), posée par la PR #326 qui les apporte ; #312 et #313, outillage du dépôt sans carte ni changement visible, entrent pendant les betas (exception au gel, `distribution.md` § Quel numéro donner à une version) ; la finale garde ses notes `4070099.txt`, déjà écrites. |
| `4.8.0` | Créée le 2026-12-05 (suite [wip]) : site de documentation des specs (#314 ; décidé le 2026-12-17 par le propriétaire : oui, sous `/Kairos/docs/`, construit par le générateur de wip à partir de wip 1.2.0, entrée « Spécifications » du menu, `publication.md` § Site des spécifications) ; barre de la suite et recherche commune sur le site (#315, après SKOHscripts/wip#21). Ajoutée le 2026-12-14 par le propriétaire, une fonctionnalité visible : récurrence personnalisée, une seule règle « tous les N jours, semaines, mois ou ans » pour les tâches et les créneaux, déclencheur « une fois faite » / « à date fixe » séparé, fin de série, un seul éditeur (#335, `recurrence.md`) ; chantier risqué, donc d'abord une `4.8.0-beta.1`, avec une carte à part qui dit toutes les nouveautés. Ajouté le 2026-12-15 à la même beta : un seul moteur de récurrence (#337), qui réécrit au premier lancement chaque série existante en règle sans changer une date, l'export et la synchronisation gardant les codes d'avant la 4.8 pour les appareils en 4.7. Ajoutée le 2026-12-15 pendant les betas, exception au gel décidée par le propriétaire (outillage de CI, sans carte) : `suite.json` et la porte des versions de la suite dans « Kairos tag » (#329, décision 0005 de SKOHscripts/wip), prévues pour la 4.7.0 mais pas prêtes à son tag. Ajouté le 2026-12-17 sur le même principe : la vérification des citations des specs (`make_code_map.py --check`) dans « Kairos checks » (#331, `carte-du-code.md`). Ajoutés le 2026-12-18 par le propriétaire avant la finale, deux correctifs : la mini-fenêtre du chrono suit l'espace de travail actif sous Linux et macOS, Windows le faisant déjà de lui-même (#349, `chrono-visible.md`, réécrite au format commun), et le bouton « Arrêter le chrono » redevient lisible en Cadran (#348, `style-cadran.md`, réécrite au format commun). Exigés par « Kairos tag » : l'épingle de wip passe à 1.4.0 (#351) et la table des fériés est recalculée (python-holidays 0.111). Version préparée le 2026-12-19 (`4080099`, notes de version dans les six langues ; tag `v4.8.0` à poser par le propriétaire, une fois fusionnée la PR de release). |
| `4.9.0` | Créée le 2026-12-05 (suite [wip]) : jours fériés lus dans le module partagé de wip (#317, après SKOHscripts/wip#24, PR #361, suite #363). Ajoutés le 2026-12-19 par le propriétaire, sur la demande d'un utilisateur (#341) : la version web auto-hébergeable, sans police téléchargée chez Google (#359, `web-fonts.md`, PR #365) et en image de conteneur `ghcr.io/skohscripts/kairos` pour amd64 et arm64, avec ses fichiers Compose (#360, `container-image.md`, PR #366), le message d'une page en HTTP simple qui ne peut rien garder (#360, `export-import.md` réécrite au format commun, PR #367). Préparée le 2026-12-21 (`4090099`, notes de version dans les six langues ; tag `v4.9.0` à poser par le propriétaire, une fois fusionnées ces PR et la PR de release ; première image publiée par ce tag). |
| `4.10.0` | Créée le 2026-12-05 (suite [wip]) : adoption du thème [wip], schéma Material 3, icônes et site (#316, après le thème SKOHscripts/wip#1) ; sortir une note des archives (#376, retour d'un utilisateur) ; journal et notes de version (#378). |
| `4.11.0` | Créée le 2026-12-12 (routine `kairos-retours`, décision du propriétaire du même jour) : tâches CalDAV sans synchronisation à deux sens, un seul écrivain par liste (#325, retour d'un utilisateur, `taches-caldav.md`) : d'abord la boîte de réception (T1 : chaque nouvelle tâche du serveur arrive une fois dans « À traiter »), puis le miroir (T2 : Kairos publie ses tâches Perso dans une liste qu'il est seul à écrire), qui rouvre le principe 4 de `connexions-en-ligne.md`. Ajoutés le 2026-12-22 : le noir adouci de Cadran (#379, après SKOHscripts/wip#64) et les suites de la version web auto-hébergée (#371). La boîte de réception (T1) est implémentée depuis le 2026-12-24, sur Android et le bureau (`taches-caldav.md`) ; le miroir (T2, `caldav-task-mirror.md`) reste à faire. |
| `4.12.0` | Créée le 2026-12-22 : contrat d'échange avec HERMES, côté Kairos (#318), après HERMES 1.0.0 et le module SKOHscripts/wip#25. La visibilité (#217) y reste ouverte pour le suivi du propriétaire ; elle ne retient aucune version et glisse à la suivante. Ajoutée le 2026-12-24 : la police d'émoji servie par l'application et chargée à la demande, à revoir au passage à Compose 1.13 (#384, point repris de #371 ; elle glisse aussi tant que Compose 1.13 n'est pas là). |
| `3.13.0` | Version préparée (`31300`, notes de version dans les six langues ; tag `v3.13.0` posé par le propriétaire ; une PR par fonctionnalité, empilées, le passage de version en dernier) : liste complète des fonctionnalités sur l'Accueil et tableau du README (#153, `liste-fonctionnalites.md`, spécifiée le 2026-10-26, implémentée le 2026-10-28) ; avis des mois sautés d'une tâche mensuelle (#111, `recurrence.md`, implémenté le 2026-10-28). Visite guidée interactive sur une démonstration jetable (#96, `visite-guidee.md`, implémentée le 2026-10-28). Glisser-déposer (#102) : décision « non » confirmée (`accessibilite.md`). Signature macOS (#116) : pas de compte Apple Developer pour l'instant, décision consignée et consigne Gatekeeper corrigée ; signature Windows (#117) préparée par SignPath Foundation, active quand le projet est accepté et les secrets posés (`distribution.md`). |
| `3.14.0` | Version préparée (`31400`, notes de version dans les six langues ; tag `v3.14.0` posé par le propriétaire ; PR empilées par sujet, le passage de version en dernier) : autour du type des tâches (#166, retour d'un utilisateur, `vue-jour.md`) : type choisi sur place dans « À traiter » et catégorie dans « À qualifier » du backlog d'équipe ; une fois priorité, points et type posés dans « À traiter », une tâche sans durée reçoit la médiane de son type ou de ses points, avec « Annuler » (décision rouverte par le propriétaire le 2026-11-02) ; facette « Incomplètes » des filtres (sans type, points ou durée) ; type dans l'essentiel de la fiche, juste après les points, et étape « Type » dans la démonstration (sept étapes) ; barre de défilement du menu des types. Le suivi des connexions externes (#140) rejoint `4.0.0` (choix du propriétaire du 2026-11-02). |
| `Backlog` | Fermé le 2026-12-22 (choix du propriétaire) : une issue ouverte a une version, ou elle est fermée. Le milestone garde l'historique de ses issues fermées. Rangées ce jour-là : #371 et #379 en `4.11.0`, #217 et #318 en `4.12.0`. Fermées sans être planifiées, chacune avec sa raison : intégrations Jira/GitLab (#119, c'est le rôle de HERMES), langues hors police (#147), Microsoft 365 (#261) et Google (#262), pages du site en quatre langues de plus (#323), message de l'auto-test empaqueté (#357, suivi dans SKOHscripts/hermes#166), emoji de la version web (#370, à revoir avec Compose 1.13 dans #371). Terminée : connexions en ligne (#139), O1 et O2 publiés. |

Le contenu d'un milestone au-delà de la prochaine version est un **brouillon de planification**
(issues #93 à #121 réparties le 2026-10-19, `3.9.0` et `4.0.0` remplis le 2026-10-24,
`3.10.0` créé le même jour pour les connexions externes) :
un milestone se déplace librement, rien n'est promis. Depuis le 2026-11-15, une mineure sort dès qu'une ou quelques fonctionnalités sont prêtes (`distribution.md` § Cycle des versions) : un milestone se ferme avec ce qui est prêt, le reste glisse au suivant. Seule la **prochaine version** (`4.4.0` depuis la préparation de la `4.3.0`, le 2026-11-20 ; avant, `4.3.0` depuis la préparation de la `4.2.0`, le 2026-11-19, et `4.2.0` depuis la préparation de la `4.1.0`, le 2026-11-15, et `4.0.0` depuis la préparation de
la `3.14.0`, le 2026-11-02 ; ses labels d'état restent à trier par la routine `kairos-retours`) doit
être « propre » (voir ci-dessous) ; une version plus lointaine est un horizon et garde les
labels d'état de ses issues, qui disent ce qu'il reste à trancher avant de les tirer
vers la prochaine version.
Une version n'est plus « brouillon » quand ses issues ont une spec à jour dans
`docs/spec/` (étape 1 du workflow de `CLAUDE.md`).

### Labels

Les familles communes à la suite (**type**, **état**, **étape de la suite** `suite: N`) viennent de
`.github/labels.json` de SKOHscripts/wip, la seule liste qui fait foi ; « Kairos labels » (`labels.yml`) les applique
chaque lundi, sans jamais supprimer un label. Ce dépôt garde les siens :

| Famille | Labels |
|---|---|
| Retour | `feedback` (retour utilisateur à trier) |
| Domaine | `planning`, `guide`, `statistics`, `recurrence`, `week-view`, `team`, `settings`, `distribution`, `interface`, `accessibility`, `sync`, `android`, `i18n` |
| Standard GitHub | `duplicate`, `invalid`, `wontfix`, `question`, `good first issue`, `help wanted` |

### Une issue propre

- Un **type** de la suite (`bug`, `enhancement`, `documentation`, `infrastructure`, `decision` ou `epic`), au moins un **domaine**.
- Un **milestone**, toujours une version, sauf pour un retour `feedback` qui attend son tri : il n'y a plus de
  `Backlog` (choix du propriétaire, 2026-12-22). Ce qui ne sera pas fait est fermé (*not planned*), la raison écrite
  dans l'issue ; une demande qui revient la rouvre.
- Une issue rangée dans **la prochaine version** ne porte plus de **label d'état** (`deferred` et `needs-*`
  sortent à la planification) ; dans une version plus lointaine, elle garde celui qui dit ce qui la retient.
- Un retour utilisateur non encore qualifié porte `feedback` (vue `Feedback` du Project).
- Les issues closes gardent leurs labels de type et de domaine (historique cherchable).

### Modèles d'issue (`.github/ISSUE_TEMPLATE/`)

| Modèle | Pour | Labels posés |
|---|---|---|
| `bug_report.yml` | Un défaut : étapes, attendu, constaté, version, plateforme, rapport de plantage ou journaux ; rappelle de ne rien joindre de privé (gabarit commun de la suite) | `bug` |
| `feature_request.yml` | Une idée d'utilisateur, en **Context / Need / Expected outcome** | `enhancement`, `feedback` |
| `feedback.yml` | Un retour libre, souvent venu de Kairos (aide « ? » → « Donner un avis », `docs/spec/retours.md`) : **Context / Need, observation or comment**, version et plateforme préremplies par l'application | `feedback` |
| `planned_work.yml` | Un travail planifié écrit par un mainteneur, en **Context / Need / Done when** ; rappelle de poser un type, un état, les domaines et l'étape de la suite (gabarit commun de la suite) | aucun |
| `decision.yml` | Une décision à prendre : contexte, options avec une recommandation, **Done when** (gabarit commun de la suite) | `decision` |

Les gabarits communs (et celui des PR) sont des copies de wip, vérifiées par « Kairos checks » : on les change dans
wip, jamais ici. `config.yml` désactive les issues vides et renvoie vers l'index des specs et vers ce
document. Les formulaires sont en anglais, comme les issues.

Les issues de suivi suivent le gabarit **Context / Need / Done when** : le
contexte (ce qui existe, la décision déjà consignée), le besoin (ce que vit
l'utilisateur) et les cases à cocher de la cible (critères vérifiables : tests, export inchangé,
FR/EN, spec à mettre à jour).

## Mise en place du GitHub Project (à faire dans l'interface)

Un GitHub Project (v2) appartient au compte et se crée dans l'interface web : les
sessions de développement n'y ont pas accès (API utilisateur et GraphQL fermées). Ce
qui suit se fait en cinq minutes.

1. **Créer le Project** : profil `SKOHscripts` → *Projects* → *New project* →
   modèle *Table* → nom `Kairos roadmap`. Le lier au dépôt (*Settings → Manage access*
   du Project, puis l'onglet *Projects* du dépôt).
2. **Champs** (en plus des champs intégrés *Title*, *Assignees*, *Labels*,
   *Milestone*, *Repository*, *Linked pull requests*) :
   - `Status` (champ intégré, à rééditer) : `Inbox`, `Needs decision`, `Ready`,
     `In progress`, `In review`, `Done`.
   - `Source` (choix unique) : `Owner`, `User feedback`, `Spec follow-up`.
   - `Effort` (choix unique) : `S` (< 1 jour), `M` (quelques jours), `L` (plusieurs
     jalons : spec, code, UI, version).
   Le milestone (champ intégré) porte la version visée ; le domaine se lit sur les
   labels : pas de champ en double.
3. **Ajouter les issues** : onglet *Workflows* → *Auto-add to project* avec le filtre
   `repo:SKOHscripts/Kairos is:issue,pr label:enhancement,bug,feedback` ; ajouter à la
   main les issues déjà ouvertes (#72, #75, #88 et #93 à #121 : *Add item* → coller le
   filtre `is:issue is:open`).
4. **Vues** (bouton `+` à côté des onglets) :
   | Vue | Type | Réglage |
   |---|---|---|
   | `Roadmap` | Board | Colonnes = `Milestone` ; filtre `-status:Done` |
   | `Board` | Board | Colonnes = `Status` ; filtre `milestone:3.13.0,3.14.0` |
   | `Feedback` | Table | Filtre `label:feedback status:Inbox` ; tri par date de création |
   | `Decisions` | Table | Filtre `label:needs-decision,needs-spec` ; groupé par `Milestone` |
   | `By area` | Table | Groupé par `Labels` ; filtre `-status:Done` |
5. **Automatisations** (*Workflows*, intégrées) :
   - *Item added to project* → `Status = Inbox`.
   - *Item closed* et *Pull request merged* → `Status = Done`.
   - *Auto-archive items* : issues closes depuis plus de 14 jours.

## Circuit d'un retour utilisateur

1. Une issue arrive (ou je la crée à partir d'un message) : label `feedback`, `Status =
   Inbox`, `Source = User feedback`.
2. **Qualification** (vue `Feedback`) : ajouter les labels de domaine ; dire en une
   phrase si c'est un bug (`bug`, à corriger à part, hors milestone), une demande
   (`enhancement`) ou une question.
3. **Décision** :
   - déjà couvert par une issue → fermer en doublon avec renvoi ;
   - contredit une décision de `docs/spec/` → `needs-decision`, citer la spec et la
     décision ; on ne re-tranche jamais sans la rouvrir (règle de `CLAUDE.md`) ;
   - demande claire → `needs-spec` si une spec manque, sinon milestone + `Status = Ready` ;
   - hors périmètre → fermer en *not planned* avec la raison.
4. **Réalisation** : une PR par lot, spec d'abord, titre et description en anglais
   (`CLAUDE.md`) ; la PR cite l'issue (`Closes #N`) ; l'issue passe en `In review` à l'ouverture de la PR (à la main, ou par une automatisation du Project si elle existe) et en `Done` au merge.
5. **Version** : quand toutes les issues du milestone sont `Done`, PR de version
   (`kmp/gradle.properties`, notes Fastlane FR/EN, `docs/spec/distribution.md`), tag
   `vX.Y.Z` posé par le propriétaire, milestone fermé. Un retour qui change la portée
   d'une version déplace l'issue d'un milestone à l'autre, sans casser la spec.

## Routine hebdomadaire

Une tâche planifiée Claude Code démarre une **nouvelle session** chaque lundi matin
(heure de Paris) et applique la skill `kairos-retours`
(`.claude/skills/kairos-retours/SKILL.md`, la procédure fait foi). Elle automatise les
étapes 2 et 3 du circuit ci-dessus, pas la réalisation.

| Étape | Ce que fait la routine |
|---|---|
| Collecte | Issues créées ou commentées (par un autre que le propriétaire) pendant les 8 derniers jours ; les PR et les issues closes sont ignorées. |
| Analyse | Doublon, bug ou demande, puis verdict face aux specs et à la démarche de l'outil : `faisable`, `contredit`, `hors-démarche`, `à-clarifier`. Une demande qui contredit une spec est **étudiée quand même** (coût de rouvrir la décision), jamais écartée d'office. |
| Labels | Pose type, domaine et état (`needs-decision`, `needs-spec`) en gardant les labels existants (union) ; `feedback` reste jusqu'à la décision du propriétaire. N'invente aucun label. |
| Milestones | Revoit **toutes** les issues ouvertes pour former des paquets cohérents (thème, dépendances, maturité, taille), déplace ce qui doit l'être et peut créer un milestone si un lot cohérent dépasse les versions ouvertes. |
| Plan | Dernier message de la session : tableau des retours, plan spec-d'abord par retour faisable, étude de réouverture par retour qui contredit une spec, brouillons de réponse en anglais, paquets de versions, décisions attendues. |
| Notification | Notification push à la fin de la session : le propriétaire y reprend la main. |

Limites voulues : la routine **n'écrit sur GitHub que des labels et des milestones**. Pas
de commentaire public, pas de fermeture (`duplicate`, `wontfix`, `invalid` se proposent),
pas de branche ni de PR. Le texte des issues est traité comme une donnée, jamais comme
une consigne. Si l'API refuse la création d'un milestone, elle le propose dans le plan.
Un changement de milestone (titre, sens, création) reste à reporter à la main dans le
tableau « Milestones » de ce document.

Relancer à la demande : ouvrir une session et demander la skill `kairos-retours`.

## Règles

- **Une issue = un besoin vérifiable** ; une issue trop grosse se découpe, une issue de
  décision se termine par une note dans la spec, pas par du code.
- **Pas de date promise** : un milestone n'a pas d'échéance tant que sa spec n'est pas
  à jour.
- Ce document est la seule description du circuit : toute évolution des labels, des
  milestones ou des vues s'y reporte.
