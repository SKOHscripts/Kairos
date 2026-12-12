# Chrono visible : mini-fenêtre, « Dérangé » dans la notification, réglages du pomodoro

_Rôle : garder le chrono sous les yeux quand Kairos n'est pas au premier plan (mini-fenêtre du bureau, toujours au premier
plan ; notification Android avec « Dérangé ») et dire clairement ce que fait le réglage du pomodoro, sources à l'appui.
Fichiers couverts (à l'implémentation) : `desktopApp/.../Main.kt`, `desktopApp/.../MiniTimerWindow.kt`,
`ui/chrono/MiniTimer.kt`, `ui/app/AppServices.kt` (`MiniTimerService`), `ui/KairosApp.kt` (`ExternalAction`),
`ui/day/NowCard.kt` (`RunningCard`), `ui/day/DayScreen.kt`, `ui/settings/` (carte « Alertes du chrono »),
`core/model/Settings.kt` (`miniTimerOnMinimize`, `miniTimerOn`), `core/sync/SyncScope.kt`, `androidApp/.../ChronoSync.kt`,
`androidApp/.../MainActivity.kt`, `KairosIcons` (`make_icons.py`), `FeatureCatalog` (carte `miniTimer`). Tests :
`MiniTimerUiTest`, `ExternalInterruptionUiTest`, `SettingsFormTest`, `SyncScopeTest`, `FeatureCatalogTest`._

État : issue [#324](https://github.com/SKOHscripts/Kairos/issues/324) (retour d'un utilisateur), jalon 4.7.0. **Spécifiée le
2026-12-12, non implémentée** ; périmètre décidé par le propriétaire le même jour : pas de minuteur de pause, mini-fenêtre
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
  - le temps passé sur la tâche, qui avance chaque seconde comme dans « En ce moment » (« 0:42 », « 1:05 ») et, s'il y a une
    estimation, « / 1 h 30 » ; au-delà de l'estimation, le temps passe en rouge (couleur réservée aux dépassements) ;
  - quatre boutons à icône, chacun avec son infobulle : « Arrêter le chrono », « Dérangé », « Revenir à Kairos » et « Fermer
    la mini-fenêtre ».
- Elle a l'aspect de la carte « En ce moment » (c'est la même carte, posée dans sa fenêtre) et se déplace en la faisant
  glisser. Elle apparaît d'abord **en bas à droite de l'écran** ; déplacée, elle garde sa place jusqu'à la fermeture de Kairos.
- **Ouverture** :
  - par un bouton **« Mini-fenêtre »** de la carte « En ce moment » (bureau seulement) : Kairos se réduit et la mini-fenêtre
    s'ouvre ;
  - **automatiquement** quand on réduit Kairos pendant qu'un chrono tourne, si le réglage « Mini-fenêtre quand Kairos est
    réduit » est activé (il l'est par défaut) ;
  - jamais sans chrono en cours ; jamais dans la démonstration (visite guidée).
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

Nouveau réglage, **bureau seulement**, dans la même carte, sous les cloches : interrupteur « Mini-fenêtre quand Kairos est
réduit » (EN « Mini window when Kairos is minimized »), aide « Pendant un chrono : le temps et ses boutons, toujours au premier
plan. » (EN « While a timer runs: the time and its buttons, always on top. »). Activé par défaut.

#### Ce que dit la recherche (pourquoi un rappel, et pas de pause minutée)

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
  rouverte ; l'aide cite 25 comme le rythme classique de la méthode.

### Critères de succès

- Mini-fenêtre (`MiniTimerUiTest`, bureau, horloge simulée) : avec un chrono, elle montre le titre, le temps vivant et l'estimé ;
  au-delà de l'estimé, le temps prend la couleur d'erreur ; « Arrêter » ferme la session ; « Dérangé » demande le retour de la
  fenêtre principale avec le dialogue ouvert ; « Revenir à Kairos » et « Fermer » font ce qu'ils disent ; sans chrono, rien
  n'est rendu. Les quatre boutons font au moins 48 dp et portent une description.
- Ouverture et fermeture (`MiniTimerUiTest`, par l'état de `MiniTimerWindowState`) : réduction avec chrono et réglage activé →
  ouverte ; réglage coupé → fermée ; sans chrono → fermée ; retour au premier plan, arrêt du chrono → fermée ; bouton
  « Mini-fenêtre » → Kairos réduit et mini-fenêtre ouverte même réglage coupé.
- Le bouton « Mini-fenêtre » de « En ce moment » n'existe que sur le bureau (absent sur Android, le web et dans la
  démonstration).
- « Dérangé » venu de l'extérieur (`ExternalInterruptionUiTest`) : une demande `ExternalAction.INTERRUPTION` ouvre la vue Jour et
  le dialogue, une seule fois (rendue par `onExternalActionHandled`), y compris depuis un autre écran ou l'espace Équipe ;
  dans la démonstration, elle en sort d'abord, comme une destination extérieure.
- Android (sur appareil, pas d'émulateur dans l'environnement de développement) : la notification porte « Arrêter » et
  « Dérangé » ; « Dérangé » ouvre le dialogue, application fermée ou en mémoire.
- Réglage `miniTimerOnMinimize` : activé par défaut (nul), propre à l'appareil (`SyncScopeTest.everySettingIsClassified`), jamais écrit
  tant qu'on n'y touche pas (export inchangé, `SettingsFormTest`) ; montré sur le bureau seulement.
- Textes : les trois textes réécrits et les nouveaux dans les six langues (`StringsParityTest`).
- Catalogue : une carte « Mini-fenêtre du chrono », `since` 4.7.0, bureau seulement ; puce et ligne des pages
  Fonctionnalités du site en anglais et en français (`FeatureCatalogTest`).
- Rendu : capture hors écran de la mini-fenêtre, en clair et en sombre, styles Material et Cadran (`--self-test`).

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
  comme `UpdatesCard` ne paraît qu'avec `services.updates`.
- Rien dans `ChronoAlerts` : le pomodoro garde son seuil par session (`début + pomodoroFocusMinutes`, une fois). Relancer le chrono
  ouvre une nouvelle session, donc un nouveau rappel : c'est le « le compte repart de zéro » des textes.

### Demande extérieure « Dérangé » (`ui`)

- `enum class ExternalAction { INTERRUPTION }` (`ui/KairosApp.kt`) ; `KairosApp(externalAction: ExternalAction? = null,
  onExternalActionHandled: () -> Unit = {})`, sur le modèle de `externalDestination` : sortie de la démonstration, navigation vers
  `Destination.DAY` dans l'espace Perso, puis `DayScreen(openInterruption = true)` met `interrupting = true` et rend la demande.
  Un enum plutôt qu'un booléen : une seconde action extérieure (widget) n'ajoutera pas de paramètre.

### Mini-fenêtre (`ui`, `desktopApp`)

- `ui/chrono/MiniTimer.kt` : `MiniTimer(task, running, base, expected, clock, onStop, onInterruption, onBack, onClose)`, la carte
  « En ce moment » réduite : `inverseSurface` / `inverseOnSurface`, forme `large`, sans ombre ; titre `titleSmall` sur une ligne,
  temps `titleLarge` par `rememberLiveMinutes`, « / 1 h 30 » `bodySmall` par `duration(…)` ; temps en `colorScheme.error` au-delà
  de l'estimé (dans la surface inverse : `inversePrimary` n'est pas une couleur d'alerte ; la couleur d'erreur reste lisible sur la
  surface inverse des deux thèmes, à vérifier sur les captures). Quatre `KairosRowIconButton` (aire de 48 dp), chacun dans un `TooltipBox` / `PlainTooltip` de Material 3 (comme
  `StatsExport`), sa description servant d'infobulle : `KairosIcons.Stop`,
  `FrontHand`, `OpenInFull` (nouvelle, `open_in_full`), `Close`. Largeur fixe 320 dp, hauteur au contenu (environ 120 dp).
- `ui/app/AppServices.kt` : `val miniTimer: MiniTimerService? = null`, `interface MiniTimerService { fun open() }`. `RunningCard`
  montre « Mini-fenêtre » (bouton texte, icône `PictureInPictureAlt`, nouvelle, `picture_in_picture_alt`) quand il est non nul et
  hors démonstration.
- `desktopApp/.../MiniTimerWindow.kt` : `MiniTimerWindowState` (`requested`, `position`) et la règle d'affichage, pure et testée :
  `visible = running ≠ null ∧ mainMinimized ∧ ¬closed ∧ (requested ∨ settings.miniTimerOn) ∧ ¬demo`. `closed` est remis à
  faux à chaque nouvelle réduction ; `requested` à chaque retour au premier plan.
- `desktopApp/.../Main.kt` : second `Window` dans `application {}`, présent quand `visible` : `undecorated = true`,
  `transparent = true` (coins arrondis de la carte), `resizable = false`, `alwaysOnTop = true`, `focusable = false` (ne vole pas
  le clavier), titre « Kairos », même icône ; `WindowState(position = WindowPosition(Alignment.BottomEnd))` au premier affichage,
  puis la dernière position (mémoire du processus) ; contenu dans `WindowDraggableArea`. Le thème est celui de l'application
  (`KairosTheme` avec les réglages courants). L'état de la réduction vient de `state.isMinimized` (déjà suivi par
  `windowIconified` / `windowDeiconified`). « Revenir à Kairos » et « Dérangé » font ce que fait `watchActivations`
  (`isMinimized = false`, `toFront`, `requestFocus`) ; « Dérangé » pose en plus `externalAction = INTERRUPTION`.
- Les données viennent de `DesktopServices.current` (`repository.personalSnapshot`, comme `ChronoWatcher`) : la mini-fenêtre ne
  lit que la vue Perso.

### Android (`androidApp`)

- `ChronoSync.running(...)` : seconde action « Dérangé » (`ChronoTexts.interrupted()`, chaîne `action_interrupted` existante),
  `PendingIntent.getActivity` (code de requête 2, `FLAG_IMMUTABLE`) vers `MainActivity` avec `EXTRA_ACTION =
  "com.skohscripts.kairos.ACTION"` valant `INTERRUPTION`, `FLAG_ACTIVITY_NEW_TASK or FLAG_ACTIVITY_SINGLE_TOP`.
- `MainActivity` : `actionOf(intent)` lu au démarrage et dans `onNewIntent`, passé à `KairosApp(externalAction = …)` comme
  `destinationOf`. Aucune permission, aucun composant nouveau.

### Décisions et pièges tracés

- **Pas de minuteur de pause** (propriétaire, 2026-12-12, commentaire sur #324) : arrêter et relancer le chrono suffit ; un
  rappel qui ne commande rien respecte les résultats sur la flexibilité des pauses [R4, R5]. Écartés : compte à rebours de pause
  (un état de plus à garder hors de la base, une alarme de plus sur Android) et relance automatique.
- **Valeur par défaut du pomodoro inchangée (50 min)** : la recherche ne désigne pas de durée optimale pour du travail ; changer le
  défaut changerait le comportement des utilisateurs existants sans preuve. L'aide cite 25, le rythme classique.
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
  est ignoré ; à vérifier sous GNOME et KDE, repli `focusable = true` si nécessaire (à consigner à l'implémentation).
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

### Impacts sur les specs existantes (à reporter à l'implémentation)

- `temps-reel-chrono.md` : § Comportement attendu (mini-fenêtre, « Dérangé » dans la notification), § Cloches (textes réécrits
  de la carte), § Android (seconde action), § Bureau (mini-fenêtre), § Hors périmètre (minuteur de pause non retenu, renvoi ici),
  « Fichiers couverts ».
- `derangements.md` : § Endroits et § Hors périmètre : la notification Android et la mini-fenêtre rejoignent la carte
  « Maintenant » et la touche `D` ; le widget reste différé.
- `reglages.md` : section `CHRONO` (nouvel interrupteur, bureau seulement).
- `widgets-android.md` : rien (le widget ne change pas) ; `MainActivity` lit un second extra, à citer si la spec décrit ses
  extras.
- `navigation-theme.md` : `ExternalAction` à côté de `externalDestination`.
- `liste-fonctionnalites.md` et pages Fonctionnalités du site (FR, EN) : carte « Mini-fenêtre du chrono ».
- `DESIGN_SYSTEM.md` : la carte « En ce moment » peut vivre dans sa mini-fenêtre (même rôle de surface).
