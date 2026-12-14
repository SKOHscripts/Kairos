# Chrono visible : mini-fenêtre, « Dérangé » dans la notification, réglages du pomodoro

_Rôle : garder le chrono sous les yeux quand Kairos n'est pas au premier plan (mini-fenêtre du bureau, toujours au premier
plan ; notification Android avec « Dérangé ») et dire clairement ce que fait le réglage du pomodoro, sources à l'appui.
Fichiers couverts : `desktopApp/.../Main.kt`, `desktopApp/.../MiniTimerWindow.kt`, `desktopApp/.../DesktopServices.kt`,
`desktopApp/.../SelfTest.kt` (captures `mini-timer*`), `ui/chrono/MiniTimer.kt`, `ui/chrono/ChronoTexts.kt` (`interrupted`),
`ui/app/AppServices.kt` (`MiniTimerService`), `ui/KairosApp.kt` (`ExternalAction`, `KairosSettingsTheme`),
`ui/navigation/NavState.kt` (`interruptionRequest`), `ui/screens/DestinationScreen.kt`, `ui/day/NowCard.kt` (`RunningCard`),
`ui/day/DayScreen.kt`, `ui/settings/` (carte « Alertes du chrono »), `core/model/Settings.kt` (`miniTimerOnMinimize`,
`miniTimerOn`), `core/settings/SettingsForm.kt`, `core/sync/SyncScope.kt`, `androidApp/.../ChronoSync.kt`,
`androidApp/.../MainActivity.kt`, `KairosIcons` (`make_icons.py`), `FeatureCatalog` (carte `mini_timer`). Tests :
`MiniTimerUiTest`, `SettingsFormTest`, `SyncScopeTest`, `SettingsCategoryTest`, `FeatureCatalogTest`, `StringsParityTest`._

État : issue [#324](https://github.com/SKOHscripts/Kairos/issues/324) (retour d'un utilisateur), jalon 4.7.0. **Spécifiée et
implémentée le 2026-12-12** ; périmètre décidé par le propriétaire le même jour : pas de minuteur de pause, mini-fenêtre
ouverte par un bouton et à la réduction, « Dérangé » de la notification qui ouvre le dialogue habituel.

## 1. Besoin métier (cahier des charges)

### Objectif / problème

L'utilisateur se concentre mieux quand il **voit** le temps qui passe sur la tâche en cours. Kairos l'affiche déjà (ligne de la
tâche, carte « En ce moment », titre de la fenêtre ou de l'onglet, notification permanente d'Android), mais dès que Kairos est
réduit sur le bureau, il ne reste que le titre dans la barre des tâches : il faut rouvrir la fenêtre pour voir le temps, arrêter
le chrono ou signaler un dérangement. Sur Android, la notification permet d'arrêter le chrono, pas de signaler un dérangement :
il faut ouvrir Kairos, aller dans la vue Jour, toucher « Dérangé ».

L'issue demande aussi un minuteur de pause (pomodoro avec pauses minutées). **Non retenu** (propriétaire, 2026-12-12) : le
fonctionnement actuel suffit, une cloche rappelle la pause, on arrête le chrono, on fait la pause, on le relance. En revanche,
les réglages du pomodoro doivent dire ce fonctionnement sans ambiguïté, et s'appuyer sur ce que la recherche sait des pauses.

### Comportement attendu (utilisateur)

#### Mini-fenêtre du chrono (bureau : Windows, Linux, macOS)

- Une **petite fenêtre toujours au premier plan** montre, pendant qu'un chrono tourne :
  - le titre de la tâche (une ligne, coupé par « … ») ;
  - le temps passé sur la tâche, écrit comme dans « En ce moment » (« 42 min », « 1 h 05 ») et relu chaque seconde, puis, s'il y a
    une estimation (saisie, sinon la durée apprise fiable), « estimé 1 h 30 » ; au-delà de l'estimation, le temps passe dans une
    pastille rouge (le conteneur d'erreur, réservé aux dépassements) ;
  - la note « Pour reprendre » de la tâche, s'il y en a une, sous le titre (`pauses-pomodoro.md`) ;
  - cinq boutons à icône, chacun avec son infobulle : « Arrêter le chrono », « Dérangé », « Pour reprendre » (ajouté le
    2026-12-13, `pauses-pomodoro.md`), « Revenir à Kairos » et « Fermer la mini-fenêtre ».
- Elle a l'aspect de la carte « En ce moment » (c'est la même carte, posée dans sa fenêtre) et se déplace en la faisant
  glisser. Elle apparaît d'abord **en bas à droite de l'écran** ; déplacée, elle garde sa place jusqu'à la fermeture de Kairos.
- **Ouverture** :
  - par un bouton **« Mini-fenêtre »** de la carte « En ce moment » (bureau seulement) : Kairos se réduit et la mini-fenêtre
    s'ouvre ;
  - **automatiquement** quand on réduit Kairos pendant qu'un chrono tourne, si le réglage « Mini-fenêtre quand Kairos est
    réduit » est activé (il l'est par défaut) ;
  - jamais sans chrono en cours. Dans la démonstration (visite guidée), le bouton est absent ; la mini-fenêtre ne montre que le
    chrono réel, jamais celui de la démonstration.
- **Fermeture** : la mini-fenêtre disparaît quand Kairos revient au premier plan (par « Revenir à Kairos », la barre des tâches,
  l'icône du plateau ou un second lancement), quand le chrono s'arrête (bouton « Arrêter », tâche finie ailleurs, garde-fou,
  synchronisation) et par « Fermer la mini-fenêtre » (Kairos reste réduit ; elle reviendra à la prochaine réduction).
- **« Dérangé »** ramène Kairos au premier plan, sur la vue Jour, avec le dialogue « Dérangé » ouvert (source, durée, note) :
  le même que celui de la carte « Maintenant » (`derangements.md`). Le dialogue ne tient pas dans la mini-fenêtre.
- **« Arrêter le chrono »** arrête la session comme partout ailleurs ; Kairos reste réduit.
- Les alertes du chrono (pause suggérée, dépassement, chrono oublié, arrêt automatique) gardent leurs voies : notification du
  système, cloches, bandeaux dans la fenêtre principale. La mini-fenêtre n'en affiche pas.

#### « Dérangé » dans la notification du chrono (Android)

- La notification permanente du chrono porte **deux** boutons : « Arrêter » (existant) puis **« Dérangé »**.
- « Dérangé » ouvre Kairos sur la vue Jour avec le dialogue « Dérangé » ouvert, application fermée ou non. Enregistrer met le
  chrono en pause après coup, exactement comme depuis la carte « Maintenant » ; « Annuler » du dialogue ne change rien.
- Le widget Android reste sans « Dérangé » (différé, `derangements.md`).

#### Réglages du pomodoro clarifiés (toutes plateformes)

La carte « Alertes du chrono » garde ses réglages et leurs valeurs ; ses textes disent maintenant le fonctionnement :

| Texte | Avant | Après |
|---|---|---|
| Intro de la carte | « Pomodoro pendant qu’un chrono tourne : une pause après un temps de concentration, un rappel pour un chrono oublié. Un seuil à 0 désactive l’alerte ; le dépassement de l’estimation est toujours signalé. » | « Pendant qu’un chrono tourne. Pomodoro : une cloche rappelle de faire une pause ; arrêtez le chrono, faites la pause, puis relancez-le : le compte repart de zéro. Un seuil à 0 désactive l’alerte ; le dépassement de l’estimation est toujours signalé. » |
| Libellé du seuil | « Pomodoro : pause après (min de concentration) » | « Pomodoro : rappel de pause après (min) » |
| Aide du seuil | « Une cloche. 0 = pas de pause suggérée. » | « Une cloche, une fois par chrono. 25 = rythme classique. 0 = aucun rappel. » |

En anglais : « While a timer runs. Pomodoro: a bell reminds you to take a break; stop the timer, take the break, then start it
again: the count starts over from zero. A threshold of 0 turns the alert off; going past the estimate is always reported. »,
« Pomodoro: break reminder after (min) », « One bell, once per timer. 25 = classic rhythm. 0 = no reminder. » Les quatre autres
langues suivent (`i18n.md`).

L'intro de la carte et l'aide du seuil ont été réécrites une seconde fois le 2026-12-13, avec le compte continu et la cloche qui
attend la fin de la tâche : textes actuels dans `pauses-pomodoro.md` (§ Réglages et sources) ; le libellé du seuil reste celui
du tableau. La carte gagne aussi un bouton « Sources scientifiques ».

Nouveau réglage, **bureau seulement**, dans la même carte, sous les cloches : interrupteur « Mini-fenêtre quand Kairos est
réduit » (EN « Mini window when Kairos is minimized »), aide « Pendant un chrono : le temps et ses boutons, toujours au premier
plan. » (EN « While a timer runs: the time and its buttons, always on top. »). Activé par défaut.

#### Ce que dit la recherche (pourquoi un rappel, et pas de pause minutée)

Corpus d'origine (R1 à R6 ci-dessous), repris et élargi le 2026-12-13 dans `pauses-pomodoro.md` § Ce que dit la recherche
(affirmations P1 à P10, références R1 à R26, numérotées à part) ; c'est cette base que montrent l'application et le site.

- Les pauses **courtes** améliorent l'état ressenti : une méta-analyse de 22 échantillons (N = 2 335) trouve un effet
  faible mais significatif des micro-pauses (10 min au plus) sur la vigueur (d = 0,36) et la fatigue (d = 0,35), et aucun effet
  global significatif sur la performance (d = 0,16) ; plus la pause est longue, plus la performance en profite [R1].
- Une courte **interruption de la tâche** suffit à empêcher la baisse de vigilance au fil d'une longue tâche : la baisse viendrait
  d'une habituation au but, qu'un bref décrochage réactive, plutôt que d'un épuisement de l'attention [R2]. C'est le rôle de la
  cloche : faire décrocher.
- Laissés à eux-mêmes, des étudiants font des séances **plus longues**, avec plus de fatigue et de distraction et moins de
  concentration et de motivation, que ceux qui suivent des pauses fixes (24 min / 6 min, ou 12 min / 3 min), pour autant de
  travail fait [R3]. D'où un **rappel** à heure fixe plutôt que rien.
- Mais deux études plus récentes de la même équipe ne trouvent **aucune différence de productivité** entre pauses fixes
  (Pomodoro 25 / 5) et pauses choisies, et des humeurs meilleures avec les pauses choisies ; la flexibilité compterait [R4, R5].
  D'où un rappel **qui ne commande rien** : pas de minuteur de pause imposé, pas de relance automatique ; on décide quand
  s'arrêter et quand reprendre.
- Une revue de portée (32 études) conclut à des effets favorables du Pomodoro sur la concentration ressentie et la fatigue,
  avec seulement trois essais randomisés (n = 87) et des mesures surtout déclaratives [R6].
- **Aucune** de ces études ne désigne une durée de concentration optimale pour du travail : elles comparent des rythmes de 12,
  24 ou 25 minutes à des pauses libres, chez des étudiants. La valeur par défaut de Kairos (50 min, jalon M3) n'est donc pas
  rouverte ; l'aide cite la plage étudiée, 20 à 60 min (`pauses-pomodoro.md`, qui remplace « 25 = rythme classique »).

### Critères de succès

- Mini-fenêtre (`MiniTimerUiTest`, bureau, horloge simulée) : avec un chrono, elle montre le titre, le temps vivant et l'estimé ;
  au-delà de l'estimé, le temps passe dans la pastille d'erreur ; « Arrêter » ferme la session et la carte disparaît ;
  « Dérangé », « Pour reprendre », « Revenir à Kairos » et « Fermer » appellent chacun leur action. Les cinq boutons ont une
  aire de 48 dp et portent une description ; la note « Pour reprendre » paraît sous le titre.
- Ouverture et fermeture (`MiniTimerUiTest`, règle pure `MiniTimerWindowState.visible` et ses transitions) : réduction avec chrono
  et réglage activé → ouverte ; réglage coupé → fermée sauf demande du bouton ; sans chrono ou Kairos au premier plan → fermée ;
  fermée par son bouton → jusqu'à la prochaine réduction ; retour au premier plan → demande consommée.
- Le bouton « Mini-fenêtre » de « En ce moment » n'existe qu'avec un `MiniTimerService` (bureau) et l'appelle
  (`MiniTimerUiTest`) ; sans lui (Android, web, démonstration), ni bouton ni interrupteur dans les réglages.
- « Dérangé » venu de l'extérieur (`MiniTimerUiTest`) : une demande `ExternalAction.INTERRUPTION`, depuis un autre écran, ouvre
  la vue Jour et le dialogue, une seule fois (rendue par `onExternalActionHandled`) ; dans la démonstration, elle en sort
  d'abord, comme une destination extérieure.
- Android (sur appareil, pas d'émulateur dans l'environnement de développement) : la notification porte « Arrêter » et
  « Dérangé » ; « Dérangé » ouvre le dialogue, application fermée ou en mémoire.
- Réglage `miniTimerOnMinimize` : activé par défaut (nul), propre à l'appareil (`SyncScopeTest.everySettingIsClassified`), jamais écrit
  tant qu'on n'y touche pas (export inchangé, `SettingsFormTest`) ; montré sur le bureau seulement.
- Textes : les trois textes réécrits et les nouveaux dans les six langues (`StringsParityTest`).
- Catalogue : une carte « Mini-fenêtre du chrono », `since` 4.7.0, bureau seulement ; puce et ligne des pages
  Fonctionnalités du site en anglais et en français (`FeatureCatalogTest`). Son texte cite aussi la note et le bouton
  « Pour reprendre » (`pauses-pomodoro.md`) et « Dérangé » dans la notification Android : c'est la seule carte de la 4.7.0
  sur le chrono hors de Kairos, donc la seule à le dire dans « Nouveau dans cette version » (2026-12-13).
- Rendu : captures hors écran de la mini-fenêtre, en clair et en sombre, styles Material et Cadran, avec et sans dépassement
  (`--self-test`, `desktop-mini-timer*.png`).

### Hors périmètre / différé

- **Minuteur de pause** (compte à rebours de la pause, cycle pomodoro, pause longue, relance automatique du chrono) : non
  retenu (propriétaire, 2026-12-12), voir § Ce que dit la recherche.
- **Mini-fenêtre sur le web** : l'API « Document Picture-in-Picture » n'existe que dans Chromium ; piste notée. Le titre de
  l'onglet porte déjà le chrono.
- **Image dans l'image Android** (picture-in-picture) : la notification permanente et les widgets suffisent.
- **« Dérangé » dans le widget Android** : toujours différé (`derangements.md` § Endroits).
- **Durées de dérangement dans la notification** (signaler sans ouvrir Kairos) : écarté, voir § Décisions.
- **Position de la mini-fenêtre retenue d'une ouverture de Kairos à l'autre** : piste notée.
- **Mini-fenêtre sans chrono** (tâche suivante, temps du jour) : non.

## 2. Solution technique

### Modèle et réglage (`core`)

- `Settings.miniTimerOnMinimize: Boolean? = null` et `val miniTimerOn: Boolean get() = miniTimerOnMinimize != false` (même
  règle que `askSpentOnDone` : activé par défaut, écrit nul quand on le rallume, rien d'écrit tant qu'on n'y touche pas) ; ajouté à
  `SyncScope.LOCAL_SETTINGS` (une préférence d'affichage de cet appareil, comme `dayBriefFolded`). `SettingsForm` :
  `bool("miniTimerOnMinimize", { it.miniTimerOn }) { s, v -> s.copy(miniTimerOnMinimize = if (v) null else false) }`, après
  `timerAlertSound`. La carte « Alertes du chrono » ne montre l'interrupteur que si `services.miniTimer` est non nul (bureau),
  comme `UpdatesCard` ne paraît qu'avec `services.updates` : `SettingsFormCards(hidden = setOf("miniTimerOnMinimize"))` sinon,
  `SectionCard` écartant les clés cachées (une erreur de champ n'y ramène pas une clé cachée). Rangé dans `TRACKING_KEYS`
  (catégorie « Suivi », `SettingsCategory`).
- Ce changement ne touchait pas `ChronoAlerts` (seuil par session, `début + pomodoroFocusMinutes`, une fois). Depuis le
  2026-12-13, le seuil porte sur le travail continu d'avant la session et la cloche peut attendre la fin de la tâche
  (`pauses-pomodoro.md` § Compte continu et placement de la cloche) : relancer le chrono aussitôt ne remet plus le compte à zéro,
  seul un arrêt de 5 min ou plus le fait.

### Demande extérieure « Dérangé » (`ui`)

- `enum class ExternalAction { INTERRUPTION }` (`ui/KairosApp.kt`) ; `KairosApp(externalAction: ExternalAction? = null,
  onExternalActionHandled: () -> Unit = {})`, sur le modèle de `externalDestination` : `RealOrDemoShell` sort de la
  démonstration, puis `KairosShell` ouvre `Destination.DAY` dans l'espace Perso (`openPersonal`, partagé avec la destination
  extérieure), pose `NavState.interruptionRequest = true` et rend l'action. `DayScreen(interruptionRequest,
  onInterruptionRequestHandled)` met `interrupting = true` et remet la demande à faux : le drapeau survit au changement d'écran,
  là où un paramètre lu une fois par la vue Jour arriverait avant qu'elle soit composée.
  Un enum plutôt qu'un booléen : une seconde action extérieure (widget) n'ajoutera pas de paramètre.

### Mini-fenêtre (`ui`, `desktopApp`)

- `ui/chrono/MiniTimer.kt` : `rememberMiniTimerTask(services)` lit `repository.personalSnapshot` (la vue Perso seulement, comme
  `ChronoWatcher`) et rend un `MiniTimerTask(title, startedAt, baseMinutes, expectedMinutes, taskId, resumeNote)` ou `null` sans
  chrono (`taskId` et `resumeNote` : `pauses-pomodoro.md`) ; l'attendu est
  `DurationEstimator.effectiveMinutes` (saisie, sinon durée apprise fiable), comme l'alerte de dépassement. `MiniTimer(task,
  clock, onStop, onInterruption, onBack, onClose, modifier, onNote)`, la carte « En ce moment » réduite : `inverseSurface` / `inverseOnSurface`,
  forme `large`, sans ombre ; titre `titleSmall` sur une ligne, temps `titleLarge` par `rememberLiveMinutes` et `duration(…)`
  (la même écriture que « En ce moment »), « estimé 1 h 30 » (`now_running_estimate`) `bodySmall`. Au-delà de l'estimé, le
  temps passe dans une `Surface` `errorContainer` / `onErrorContainer` (forme `small`, étiquette `MiniTimerTags.OVER`) : la
  couleur d'erreur seule se lit mal sur la surface inverse du thème sombre, la pastille reste lisible dans les deux thèmes
  (captures `mini-timer-over-dark`, `mini-timer-cadran-over`). Cinq `KairosRowIconButton` (aire de 48 dp), chacun dans un
  `TooltipBox` / `PlainTooltip` de Material 3, sa description servant d'infobulle : `KairosIcons.Stop`, `FrontHand`, `EditNote`
  (« Pour reprendre », seulement avec `onNote`), `OpenInFull` (nouvelle, `open_in_full`), `Close`. Les captures `mini-timer` et
  `mini-timer-cadran-dark` montrent une note. Largeur fixe `MiniTimerWidth` = 320 dp, hauteur au contenu.
- `ui/app/AppServices.kt` : `val miniTimer: MiniTimerService? = null`, `fun interface MiniTimerService { fun open() }` ;
  `AppServices.forDemo` le laisse nul. `RunningCard(onMiniTimer)` montre « Mini-fenêtre » (`KairosTextButton` en
  `inversePrimary`, icône `PictureInPictureAlt`, nouvelle, `picture_in_picture_alt`) à côté de « Arrêter », dans un `FlowRow`,
  quand `DayScreen` lui passe `services.miniTimer?.open`.
- `ui/KairosApp.kt` : `KairosSettingsTheme(services, platform, content)`, le thème de l'application tiré des réglages (graine,
  clair ou sombre, style, langue, zoom du texte, noms des niveaux), sans les couleurs du système : une seconde fenêtre n'est pas
  sous `KairosApp`.
- `desktopApp/.../MiniTimerWindow.kt` : `MiniTimerWindowState` (`requested`, `closed`, `editingNote` — l'éditeur de la note ouvert, `pauses-pomodoro.md` —, `window`, un `WindowState` posé en
  `WindowPosition(Alignment.BottomEnd)` au premier affichage, de taille `MiniTimerWidth` × hauteur au contenu, gardé en mémoire
  du processus) et la règle d'affichage, pure et testée : `visible(running, minimized, closed, requested, auto) = running ∧
  minimized ∧ ¬closed ∧ (requested ∨ auto)`, `auto = settings.miniTimerOn`. `minimized()` remet `closed` à faux à chaque nouvelle
  réduction ; `restored()` remet `requested`, `closed` et `editingNote` à faux au retour au premier plan. La démonstration n'y entre pas : elle a
  sa propre base, que la mini-fenêtre ne lit pas. `MiniTimerWindow(services, state, minimized, icon, onInterruption, onBack)` :
  `Window` `undecorated = true`, `transparent = true` (coins arrondis de la carte), `resizable = false`, `alwaysOnTop = true`,
  `focusable = false` (ne vole pas le clavier), titre « Kairos », même icône, `onCloseRequest` = fermée ; contenu
  `KairosSettingsTheme` + `WindowDraggableArea` + `MiniTimer` ; « Arrêter » appelle `repository.stopTimer()`.
- `desktopApp/.../Main.kt` : un `MiniTimerWindowState` par processus ; `LaunchedEffect(state.isMinimized)` appelle `minimized()`
  ou `restored()` (l'état de la réduction est celui de `WindowState`, déjà suivi par `windowIconified` / `windowDeiconified`) ;
  `restore()` fait ce que fait `watchActivations` (`isMinimized = false`, `toFront`, `requestFocus`), qui l'utilise aussi.
  `openServices` donne à `DesktopServices.open(…, miniTimer = …)` un `MiniTimerService` qui pose `requested = true` et réduit
  Kairos ; les services ouverts sont gardés pour la mini-fenêtre, composée après la fenêtre principale dans `application {}`.
  « Revenir à Kairos » appelle `restore()` ; « Dérangé » pose `externalAction = INTERRUPTION` puis `restore()`.

### Android (`androidApp`)

- `ChronoSync.running(...)` : seconde action « Dérangé » (`ChronoTexts.interrupted()`, chaîne `action_interrupted` existante),
  `PendingIntent.getActivity` (code de requête 2, `FLAG_UPDATE_CURRENT or FLAG_IMMUTABLE`) vers `MainActivity` avec `EXTRA_ACTION =
  "com.skohscripts.kairos.ACTION"` valant `INTERRUPTION`, `FLAG_ACTIVITY_NEW_TASK or FLAG_ACTIVITY_SINGLE_TOP`.
- `MainActivity` : `actionOf(intent)` lu au premier démarrage (`savedInstanceState == null` : une rotation ne rouvre pas le
  dialogue) et dans `onNewIntent`, gardé dans un état Compose passé à `KairosApp(externalAction = …)` et remis à nul par
  `onExternalActionHandled`, comme `destinationOf`. Aucune permission, aucun composant nouveau. Non compilé dans
  l'environnement de développement (pas de SDK Android) : la CI le compile.

### Décisions et pièges tracés

- **Pas de minuteur de pause** (propriétaire, 2026-12-12, commentaire sur #324) : arrêter et relancer le chrono suffit ; un
  rappel qui ne commande rien respecte les résultats sur la flexibilité des pauses [R4, R5]. Écartés : compte à rebours de pause
  (un état de plus à garder hors de la base, une alarme de plus sur Android) et relance automatique.
- **Valeur par défaut du pomodoro inchangée (50 min)** : la recherche ne désigne pas de durée optimale pour du travail ; changer le
  défaut changerait le comportement des utilisateurs existants sans preuve. L'aide citait 25, le rythme classique ; elle cite
  depuis le 2026-12-13 la plage étudiée, 20 à 60 min (`pauses-pomodoro.md` § Décisions).
- **Mini-fenêtre ouverte par un bouton et à la réduction** (propriétaire, 2026-12-12) ; écartés « bouton seulement » (le besoin est
  de voir le temps sans y penser) et « réduction seulement » (pas de moyen de l'avoir à la demande). Réglage activé par défaut, propre
  à l'appareil.
- **Même aspect que « En ce moment »** : la surface inverse reste réservée à cette carte et à la snackbar d'alerte
  (`DESIGN_SYSTEM.md`) ; la mini-fenêtre **est** cette carte. Aucune exception nouvelle.
- **« Dérangé » ouvre le dialogue** (propriétaire, 2026-12-12), dans la mini-fenêtre comme dans la notification ; écartés les
  boutons de durée dans la notification : Android n'y montre que trois actions (« Arrêter » + deux durées fixes), sans source ni
  note, et deux chemins de signalement à tenir.
- **Fenêtre non focalisable** : un clic sur la mini-fenêtre ne prend pas le clavier à l'application en cours de travail ; les
  boutons répondent à la souris. Piège : sous certains gestionnaires de fenêtres Linux, `alwaysOnTop` d'une fenêtre non focalisable
  est ignoré ; non vérifiable dans l'environnement de développement (rendu hors écran seulement), à vérifier sous GNOME et KDE,
  repli `focusable = true` si un utilisateur le signale.
- **Pastille d'erreur plutôt que texte rouge** (implémentation, 2026-12-12) : sur la surface inverse, claire en thème sombre, le
  rouge d'erreur du thème sombre (clair) ne contraste pas ; le conteneur d'erreur garde son contraste avec son texte dans les deux
  thèmes. Le rouge reste réservé aux dépassements.
- **Pas de garde « démonstration » dans la règle d'affichage** (implémentation) : la démonstration ouvre ses propres services, sans
  `MiniTimerService` ; la mini-fenêtre lit la base réelle, donc un chrono de démonstration n'y paraît jamais, et un vrai chrono
  y reste visible même si la démonstration est ouverte.
- **Position en mémoire seulement** : pas de réglage de plus pour une coordonnée d'écran qui dépend des moniteurs branchés.

### Références

- **R1** Albulescu, P., Macsinga, I., Rusu, A., Sulea, C., Bodnaru, A., & Tulbure, B. T. (2022). "Give me a break!" A systematic
  review and meta-analysis on the efficacy of micro-breaks for increasing well-being and performance. *PLOS ONE, 17*(8),
  e0272460. https://doi.org/10.1371/journal.pone.0272460
- **R2** Ariga, A., & Lleras, A. (2011). Brief and rare mental "breaks" keep you focused: Deactivation and reactivation of task
  goals preempt vigilance decrements. *Cognition, 118*(3), 439–443. https://doi.org/10.1016/j.cognition.2010.12.007
- **R3** Biwer, F., Wiradhany, W., oude Egbrink, M. G. A., & de Bruin, A. B. H. (2023). Understanding effort regulation: Comparing
  "Pomodoro" breaks and self-regulated breaks. *British Journal of Educational Psychology, 93*(S2), 353–367.
  https://doi.org/10.1111/bjep.12593
- **R4** Smits, E. J. C., Wenzel, N., & de Bruin, A. (2025). Investigating the effectiveness of self-regulated, Pomodoro, and
  Flowtime break-taking techniques among students. *Behavioral Sciences, 15*(7), 861. https://doi.org/10.3390/bs15070861
- **R5** Göksu, A., Wiradhany, W., & de Bruin, A. B. H. (2026). When to take a break: Comparing effects of systematic short
  (Pomodoro) and self-regulated breaks on subjective experience and actual learning. *Behavioral Sciences, 16*(7), 1158.
  https://doi.org/10.3390/bs16071158
- **R6** Ogut, E. (2025). Assessing the efficacy of the Pomodoro technique in enhancing anatomy lesson retention during study
  sessions: A scoping review. *BMC Medical Education, 25*, 1440. https://doi.org/10.1186/s12909-025-08001-0
