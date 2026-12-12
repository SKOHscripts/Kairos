# Bilan de la semaine et du mois

_Rôle : dire en une carte ce qui s'est passé sur la période affichée (fait, avancé, réunions, reste), prêt à être lu ou
collé en réunion hebdomadaire ; dire dans une seconde carte ce que le modèle d'estimation a appris et comment il progresse ;
alléger l'en-tête des vues Semaine et Mois qui les portent, dans la destination renommée « Bilan ». Fichiers couverts :
`kmp/core/src/commonMain/.../core/recap/Recap.kt` (modèle, pur), `kmp/core/.../recap/RecapPeriod.kt` et
`kmp/ui/.../recap/PeriodScreen.kt` (mode « Période »), `kmp/ui/.../recap/RecapCard.kt` (carte, texte copié,
en-tête de période `PeriodHeader`), `kmp/core/.../recap/ModelReview.kt` (ce que le modèle a appris, pur),
`kmp/ui/.../recap/ModelCard.kt`, leur appel dans `week/WeekScreen.kt` et `month/MonthScreen.kt`, le libellé de la
destination (`nav_week`, `title_week`). Tests : `core/.../recap/RecapTest.kt`, `core/.../recap/ModelReviewTest.kt`,
`desktopApp/.../RecapUiTest.kt`, `desktopApp/.../ModelCardUiTest.kt`, `core/.../recap/RecapPeriodTest.kt`,
`desktopApp/.../RecapPeriodUiTest.kt`._

État : 4.1.0 (issue #233), implémentée ; carte « Ce que Kairos apprend » et destination « Bilan » ajoutées le 2026-11-11
(demande du propriétaire, sans issue). Mode « Période » (7 ou 30 derniers jours, ou plage choisie) : demande du
propriétaire du 2026-12-12, sans issue, 4.7.0, implémenté le même jour. Dépend des prévisions par tâche (#232, `previsions-taches.md` § Étape C) pour la
ligne « Réaliste ».

## 1. Besoin métier (cahier des charges)

### Objectif / problème

En réunion hebdomadaire on dit « cette semaine j'ai fait ceci et cela, on a parlé de tel sujet en réunion, et voilà ce
qui reste ». La vue Semaine ne donnait que deux lignes grises (« Temps réel cette semaine… », « Réaliste… ») ; les tâches
faites étaient dispersées dans sept cartes, sans leur temps, les réunions aussi, et la vue Mois n'avait rien. Avec les
prévisions (#232), les informations se sont multipliées : il faut un endroit où la période se résume, lisible d'un coup
d'œil, détaillable à la demande.

### Comportement attendu (utilisateur)

- **Revue des tâches faites sans temps** (4.5.0, `durees-reelles.md`) : sur la période en cours seulement, une carte au-dessus du
  bilan liste les tâches faites ces 7 derniers jours sans aucun temps, chacune avec ses durées d'un toucher et « Ignorer ».
- **Carte « Bilan de la semaine »** (vue Semaine) et **« Bilan du mois »** (vue Mois), sous l'en-tête de période (et sous
  « Rechercher / filtrer » dans la semaine), avant la grille. Toujours visibles, quatre chiffres :
  - « tâche(s) faite(s) » (le nombre ; avec des points : « 3 · 13 pts ») ;
  - « temps chronométré » ;
  - « en réunion ou créneau » (durée des créneaux occupés déjà terminés) ;
  - « à échéance, pas encore faite(s) » (icône d'avertissement si l'une est en retard).
- Sous les chiffres, « Détail » (replié ; **ouvert d'office pour une période passée**, dont le bilan est l'objet) et
  « Copier le bilan ». Le détail liste, sections vides omises :
  - **« Fait »** : les tâches terminées dans la période, par projet puis titre, chacune avec son projet et le temps
    chronométré dans la période (« 2 h 10 ») s'il y en a ;
  - **« Avancé, pas fini »** : les tâches encore à faire chronométrées dans la période, la plus travaillée d'abord, avec
    ce temps ;
  - **« Réunions et créneaux »** : les créneaux occupés déjà terminés, **regroupés par titre** (« Point d'équipe ×5 ·
    2 h 30 »), le plus long d'abord ; les fenêtres de deep work n'y sont pas (ce qu'on y a fait est dans les tâches) ;
  - **« Reste »** : les tâches à faire dont l'échéance tombe dans la période, par échéance (« échéance 13 nov. »), en
    contour d'avertissement si elle est passée ;
  - **« Où est passé le temps »** : une barre par type de tâche (types non vides), la plus longue d'abord ;
  - la ligne « Réaliste : 12 h à 22 h … » des prévisions (semaine courante ou à venir seulement, inchangée).
- Rien sur la période : la carte dit « Rien de fait ni de chronométré sur cette période. », sans chiffres ni boutons.
- **« Copier le bilan »** met dans le presse-papiers le même contenu en texte brut (titre « Bilan · semaine du 09/11 » ou
  « Bilan · novembre 2026 », puis les sections en listes à tirets, puis « Temps chronométré : 14 h (Dev 6 h · Réunion
  5 h) ») ; message « Bilan copié. ». Rien n'est écrit ni envoyé.
- **Filtre** (vue Semaine) : il réduit les tâches du bilan et leur temps (bilan d'un projet pour la réunion de ce
  projet) ; les créneaux, qui n'ont ni projet ni type, restent tous.
- Espace Perso seulement, comme les deux vues.
- La même passe d'ergonomie allège la ligne de tâche de la vue Jour (`vue-jour.md` § Lisibilité de la ligne).
- **En-tête de période** (les deux vues) : une seule ligne « ‹  Semaine du 09/11  › » (deux boutons à icône de 48 dp,
  décrits « Semaine précédente » / « Semaine suivante », « Mois précédent » / « Mois suivant »), et, hors de la période
  courante, « Revenir à aujourd'hui ». Remplace le titre suivi d'une ligne de deux grands boutons à texte.
- **Carte d'un jour** (vue Semaine) : le « — » ne s'affiche plus quand le jour a un créneau ou une journée de calendrier
  (il disait « rien » sous une liste de créneaux).

- **Destination « Bilan »** : l'onglet « Semaine » de la navigation s'appelle « Bilan » (« Recap », « Bilanz »,
  « Balance », « Bilancio », « Итоги », les noms de la carte), avec la même icône ; la bascule « Semaine » / « Mois » et
  les titres de période (« Semaine · du lundi … », « Mois · … ») ne changent pas : ils disent le contenu, l'onglet dit
  l'usage (faire le point, étape 4 de GTD).
- **Carte « Ce que Kairos apprend »**, sous le bilan, semaine comme mois. Le modèle d'estimation des durées apprend de
  chaque tâche terminée chronométrée ; la carte dit où il en est, en restant honnête sur les petits nombres :
  - toujours visibles, quatre chiffres : « tâches apprises » (le corpus, et « +5 sur la période ») ; « erreur du modèle »
    (erreur médiane sur les dernières tâches vérifiées, avec celle de la durée par défaut : « défaut : 47 % ») ;
    « dans la fourchette » (« 24 / 30 ») ; « tâches de la période dans la fourchette » (« 3 / 4 », ou « — » si aucune
    de la période n'a été vérifiée) ;
  - dessous, la phrase d'état des Réglages, la même (« Vérifié sur tes 30 dernières tâches : 31 % d'écart médian contre
    47 % avec la durée par défaut. ») : jamais deux discours ;
  - « Détail » : la **convergence**, l'erreur du modèle à la fin de chacune des huit dernières semaines, comme s'il
    avait été vérifié ce jour-là avec ce qu'il savait alors (« Semaine du 19/10 : 41 % · défaut 49 % · 62 tâches »,
    « pas encore assez de tâches » sous le seuil), avec le résumé « Il y a 8 semaines : 58 %, aujourd'hui : 31 %. » ;
    ce que la période dit de tes estimations (« Sur la période : ×1.30 le temps estimé, 5 tâches », « peu fiable » sous
    3) ; les durées apprises de tes tâches ouvertes par origine (« 12 par machine learning · 5 par série · 3 par titre ») ;
    « Le modèle conteste 3 durées saisies » avec « Revoir… » (la revue des Réglages) ;
  - modèle pas encore prêt (moins de 12 tâches apprises) : la phrase dit combien il en manque, sans chiffres d'erreur ;
  - modèle coupé (durées apprises ou machine learning désactivés dans les Réglages) : une seule ligne « L'estimation
    par machine learning est coupée : Réglages → Durées apprises. », sans chiffres ;
  - le calcul est lourd (le modèle reconstruit huit fois) : il se fait hors de l'affichage, la carte dit « Calcul… »
    jusqu'au résultat ; espace Perso seulement, comme le reste du bilan.
- **Mode « Période »** (4.7.0, propriétaire, 2026-12-12) : la bascule devient « Semaine » / « Mois » / « Période ». En
  « Période », le Bilan porte sur une plage de jours qui ne suit pas le calendrier :
  - trois puces sous la bascule : **« 7 derniers jours »** (aujourd'hui et les six jours d'avant), **« 30 derniers
    jours »** (aujourd'hui et les vingt-neuf d'avant) et **« Personnalisée… »**. Les deux premières glissent : demain,
    la plage avance d'un jour ;
  - « Personnalisée… » ouvre le sélecteur de plage de Material 3 (premier et dernier jour, un seul jour touché = ce jour
    seul), prérempli de la plage affichée ; « OK » l'applique, « Annuler » garde la précédente. La plage choisie est fixe
    (elle ne glisse pas) ; elle peut déborder sur l'avenir (« Reste » liste alors les échéances à venir) ;
  - sous les puces, la plage (« Du 6 déc. au 12 déc. », l'année ajoutée quand elle n'est pas l'année en cours) ; ni flèches précédent /
    suivant, ni « Revenir à aujourd'hui » : les plages glissantes finissent aujourd'hui, la plage choisie se rechoisit ;
  - puis, comme pour le mois : la revue des tâches faites sans temps si la plage contient aujourd'hui, la carte **« Bilan
    de la période »** (mêmes chiffres, même détail, ouvert d'office pour une plage passée, « Copier le bilan » titré
    « Bilan · 7 derniers jours · du 6 déc. au 12 déc. », ou « Bilan · du 1 nov. au 30 nov. » pour une plage choisie), et la carte « Ce que Kairos apprend » sur la plage. Pas de grille de jours, pas de filtre, pas de ligne
    « Réaliste » (elle concerne une semaine à venir) ;
  - le titre de la barre dit la plage : « Bilan · 7 derniers jours », « Bilan · 30 derniers jours », « Bilan · du 1 nov.
    au 30 nov. » ;
  - « OK » du sélecteur reste inactif tant qu'aucun jour n'est touché ; le sélecteur s'ouvre sur le mois du dernier jour
    de la plage (ou le mois courant si la plage finit plus tard) ;
  - **le dernier choix est retenu** sur l'appareil, d'une ouverture de Kairos à l'autre (7 jours, 30 jours ou la plage
    choisie, propriétaire) ; rien n'est retenu tant qu'on garde « 7 derniers jours », le choix par défaut. Le mode, lui,
    n'est pas retenu : le Bilan s'ouvre en « Semaine », comme avant ;
  - passer de « Période » à « Semaine » ou « Mois » ouvre la semaine ou le mois courants.

### Critères de succès

- Fait, avancé, créneaux regroupés et terminés seulement, reste et retard, temps par tâche dans la période, temps par
  type, filtre, bornes de la période (`RecapTest`).
- La carte montre les chiffres, « Détail » ouvre les sections, « Copier le bilan » pose le texte attendu dans le
  presse-papiers ; une semaine passée s'ouvre dépliée ; le mois a sa carte ; l'en-tête tient à 360 dp et « Revenir à
  aujourd'hui » ramène à la semaine courante (`RecapUiTest`).
- « Semaine suivante », « Mois suivant » restent atteignables par leur description (`M4ScreensUiTest`,
  `MonthViewUiTest`).
- Captures `desktop-week-recap.png`, `desktop-week-recap-narrow.png` et `desktop-week-recap-past.png` (base à
  historique), regardées.
- Période : bornes des plages glissantes (7 et 30 jours, aujourd'hui compris), plage choisie lue et écrite, valeur
  inconnue lue comme « 7 derniers jours » (`RecapPeriodTest`) ; la bascule à trois choix ouvre la période, les puces
  changent la plage et le bilan, « Personnalisée… » ouvre le sélecteur, le choix est retenu dans les réglages (local à
  l'appareil, `RecapPeriodTest`), « Annuler » ne change rien, une plage passée s'ouvre dépliée, quitter « Période » ouvre
  la semaine courante, la page tient à 360 dp (`RecapPeriodUiTest`) ; captures `desktop-recap-period.png` et
  `desktop-recap-period-narrow.png`, regardées.

- Carte du modèle : point d'une date passée sans fuite du futur (une tâche finie après la date ne change pas ce point),
  corpus, tâches de la période apprises et vérifiées, biais de la période, durées apprises par origine
  (`ModelReviewTest`) ; la carte montre les chiffres, le détail ouvre la convergence, modèle coupé : une ligne
  (`ModelCardUiTest`) ; la destination s'appelle « Recap » (`M4ScreensUiTest`, `MonthViewUiTest`).

### Hors périmètre / différé

- Notes prises pendant une réunion rattachées au créneau (un créneau n'a pas de note) ; bilan de l'espace Équipe
  (`equipe-backlog-suivi.md` a « Faites ces 7 jours ») ; export du bilan en fichier ou en image (le presse-papiers
  suffit pour une réunion). Période libre : **rouverte le 2026-12-12** (mode « Période », ci-dessus) ; restent hors
  périmètre le filtre en mode Période, les plages glissantes autres que 7 et 30 jours, et la comparaison de deux plages.
- Date de complétion exacte : « faite dans la période » lit la dernière modification, comme les vues Jour et Semaine.

## 2. Solution technique

### Calcul (`core/recap/Recap.kt`)

`Recap.build(snapshot, start, end, now, timeZone, filter)` :

- `done` : tâches `DONE` retenues par le filtre dont la date **locale** de `updatedAt` est dans `[start, end]`, triées
  `(projectTag, title)` ; `advanced` : tâches `TODO` retenues ayant des minutes dans la période, minutes décroissantes
  puis titre. Chaque ligne (`Recap.Line`) porte les minutes de **la période** : `TimeTracking.spentMinutesByTask` sur
  `TimeTracking.sessionsInRange` (sessions commencées dans la période ; le temps saisi à la main, sans date, n'y entre
  pas).
- `slots` (`Recap.Slot` : titre, nombre, minutes) : créneaux `BUSY` du `[start, end]` (ponctuels et
  `Recurrence.expandRecurringBlocks`, fériés et exceptions compris, comme `WeekView`) dont la fin est `<= now`,
  regroupés par titre, minutes décroissantes puis titre.
- `left` : tâches `TODO` retenues dont `deadline` est dans la période, par échéance puis titre ; `late` = celles dont
  l'échéance est avant aujourd'hui.
- `spentMinutes`, `spentByType` : sessions de la période (celles des tâches retenues si le filtre est actif), types non
  vides et minutes > 0, minutes décroissantes. `points` = somme des points des tâches faites.
- `WeekView` ne porte plus `spentMinutes` ni `spentByType` : le bilan les remplace (un seul calcul).

### Période (`core/recap/RecapPeriod.kt`, `ui/recap/PeriodScreen.kt`)

- `RecapPeriod` (pur) : `Last(days)` (7 ou 30) ou `Custom(start, end)` ; `range(today)` = `[today − (days − 1), today]`
  ou `[start, end]` ; `encode()` = `null` pour 7 jours, `"30"`, `"2026-11-01/2026-11-30"` ; `parse(String?)` lit le
  reste comme 7 jours (valeur inconnue, plage inversée).
- `Settings.recapPeriod: String? = null`, dans `SyncScope.LOCAL_SETTINGS` (une préférence d'affichage de l'appareil,
  comme `dayBriefFolded`), hors du formulaire des Réglages ; écrit par `KairosRepository.setRecapPeriod(String?)`, qui
  n'écrit rien si la valeur ne change pas.
- `NavState.recapMode` (`RecapMode.WEEK`, `MONTH`, `PERIOD`) remplace `monthMode` ; `RecapModeSwitch` (ex-`WeekMonthSwitch`,
  `week/WeekScreen.kt`), trois segments : vers « Semaine » depuis « Période », `nav.week = null` ; vers « Mois » depuis
  « Période », `nav.month = null`. `DestinationScreen` ouvre `PeriodScreen` en `PERIOD`. Le titre de la barre (`AppShell`,
  `title_period_of`) suit la période lue dans les réglages (`periodLabel`).
- `PeriodScreen(services, nav)` : `KairosFilterChip` × 3 dans un `FlowRow` (étiquettes `PeriodTags`) ; un toucher écrit
  `setRecapPeriod(période.encode())`, « Personnalisée… » ouvre `PeriodPicker`. La plage (`rangeText` : `recap_period_range`
  et `Dates.short(jour, langue, aujourd'hui)`) en `titleMedium`, en titre de section ; `SpentReviewCard` si la plage contient
  aujourd'hui ; `Recap.build(snapshot, début, fin, now, fuseau)` (snapshot avec les calendriers du téléphone, comme le
  mois) ; `RecapCard(recap_title_period, en-tête)` avec l'en-tête `periodLabel · rangeText` pour une plage glissante,
  `rangeText` seul pour une plage choisie ; `ModelCard(début, fin)`.
- `PeriodPicker` : `Dialog` plein écran en largeur compacte, sinon `Surface` `extraLarge` de 480 dp (comme
  `AbsenceEditorContent`), titre `recap_period_pick`, `DateRangePicker` (titre `recap_period_dates`) prérempli de la plage,
  conversions `toPickerMillis` / `toPickerDate` (minuit UTC) de `AbsenceEditor` ; « Annuler » / « OK » (`KairosButton`,
  actif quand début ≤ fin ; un seul jour touché = ce jour).

### Interface (`ui/recap/RecapCard.kt`)

- `RecapCard(recap, title, heading, today, language, footer)` : `Panel` des statistiques (carte à contour, icône
  `Checklist`) ; quatre `Figure` (valeur `titleLarge`, libellé `bodySmall`, sans fond) dans un `FlowRow` à cellules
  égales, 4 par ligne dès 560 dp, sinon 2 × 2 ; `BarRow` pour les types. « Détail » : `KairosTextButton`
  avec `expandedState` ; état `remember(recap.start)` initialisé à `recap.end < aujourd'hui`. `footer` : la ligne
  « Réaliste » fournie par `WeekScreen`.
- `recapText(recap, heading, …)` : le texte copié, construit avec les mêmes ressources ; `LocalClipboardManager`, échec
  signalé par `file_error` (comme « Copier le diagnostic », `bureau-avance.md`).
- `PeriodHeader(title, previous, next, onPrevious, onNext, onToday)` : `IconButton` (48 dp) à `contentDescription` de part
  et d'autre du titre `titleMedium` (une ligne, `weight(1f, fill = false)`), le groupe centré, puis `KairosTextButton` « Revenir à aujourd'hui » (`day_back_today`, le texte de la vue Jour) si `onToday` n'est
  pas nul (`nav.week` / `nav.month` remis à `null`).
- `WeekScreen` : `Recap.build(snapshot, lundi, dimanche, now, fuseau, filtre)` (snapshot avec les calendriers du
  téléphone) ; `MonthScreen` : du 1er au dernier jour du mois, sans filtre.
- Stats : « Corriger les estimations… » et « Chronos à vérifier (n)… » partagent une ligne (`CorrectionButtons`,
  `FlowRow`) sous la calibration au lieu de s'empiler ; « Flux et backlog » remonte sous les chiffres clés et une carte
  unique remplace les cinq cartes de temps vides (`statistiques.md` § Ordre et cartes vides).
- Vue Jour : « Décaler » rejoint le menu « Déplacer… » de la ligne (`vue-jour.md` § Lisibilité de la ligne).

**Conseils** (4.2.0, `conseils.md`) : la destination retient sa première ouverture, en semaine comme en mois
(`Tips.seen(SCREEN_RECAP)` dans `DestinationScreen`), lue par le conseil `recap`. Le conseil « Ta semaine passée »
(`week_review`) l'ouvre en semaine sur la semaine d'il y a sept jours (`GuideTarget.Personal(WEEK, weeksBack = 1)` :
`nav.recapMode = RecapMode.WEEK`, `nav.week` posé avant la navigation).

### Ce que Kairos apprend (`core/recap/ModelReview.kt`, `ui/recap/ModelCard.kt`)

- `ModelReview.asOf(snapshot, instant)` : la base telle qu'elle était à `instant` pour le modèle : une tâche terminée
  après redevient « à faire », les sessions commencées après disparaissent, une session à cheval est arrêtée à
  `instant` (le temps saisi à la main, sans date, reste aux tâches terminées avant).
- `ModelReview.build(snapshot, start, end, now, timeZone, weeks = 8)` rend `Review` : `status`
  (`DurationEstimator.modelStatus`, `null` si coupé), `learnedInPeriod` (échantillons dont la tâche est terminée dans
  la période, date locale de `updatedAt`), `checked` / `inside` (parmi les candidats de `ModelGate.candidates`, ceux de
  la période, et ceux dont `ModelGate.score` ≤ l'étirement de la garde : la fourchette **calibrée** que l'utilisateur
  voit), `bias` (`TaskStats.estimationBias` des tâches terminées de la période), `bySource` (durées apprises fiables
  des tâches ouvertes sans estimation, par `DurationEstimator.Source`), `contested` (`EstimateChanges.proposals`), et
  `history` : un `Point` par fin de semaine (dimanche) des `weeks` dernières jusqu'à `min(end, aujourd'hui)`, statut
  calculé sur `asOf(fin de ce dimanche)` avec un `ModelCache.NONE` (rien n'évince le cache partagé).
- `ModelCard(services, start, end)` : `rememberComputed` (hors composition, `Dispatchers.Default`), `Panel` avec
  icône `Model`, quatre `Figure`, `modelStatusText` partagé avec `ModelStatusLine` (Réglages), « Détail » (`BarRow` par
  semaine, fraction = erreur, date au-dessus sous 420 dp), pourcentages à espace insécable (`pct`), bouton « Revoir… » qui ouvre `EstimateReviewDialog`.
- Destination : `nav_week` et `title_week` valent « Bilan » ; l'enum `Destination.WEEK` et les clés ne changent pas.
  Les textes qui nomment l'onglet (guide, GTD, cartes) disent « Bilan » ; « vue Semaine » (le mode) reste.

### Décisions et pièges tracés

- **Ligne des dérangements** (4.5.0, `derangements.md`) : sous les quatre chiffres et dans le texte copié, seulement s'il y en a
  sur la période ; source et moment cités s'ils pèsent au moins un tiers.
- **Une carte à part pour le modèle, pas dans le bilan** (2026-11-11) : le bilan se copie pour une réunion, l'état du
  modèle n'y a pas sa place ; même page, même motif (chiffres, puis détail). Écarté : une section du bilan.
- **La convergence par reconstruction, pas par un journal** : rien n'enregistre l'erreur du modèle au fil du temps ; la
  reconstruire à chaque fin de semaine sur la base « telle qu'elle était » donne la courbe sans nouveau stockage ni
  export. Huit semaines : au-delà, le calcul s'allonge sans rien dire de plus sur la convergence récente.
- **La fourchette calibrée pour la période** : « dans la fourchette » compte avec l'étirement de la garde, comme les
  fourchettes montrées dans la fiche et « Pourquoi » ; compter avec l'intervalle brut contredirait l'écran.
- **Modèle coupé : une ligne, pas de carte vide** : l'utilisateur qui l'a coupé sait pourquoi il n'y a rien ; la ligne
  dit où le rallumer.
- **« Bilan » plutôt que « Semaine »** (propriétaire, 2026-11-11) : la page sert à faire le point, semaine ou mois ;
  « Semaine » ne disait ni le mois ni le bilan. Le nom anglais suit celui de la carte (« Recap ») : « Reflect », le
  nom de l'étape GTD, est un verbe.

- **Chiffres toujours visibles, détail à la demande** (2026-11-11) : la semaine courante sert d'abord à planifier, la
  grille doit rester haute ; une semaine passée ne sert qu'au bilan, il s'ouvre donc seul. Écarté : un troisième mode
  « Bilan » dans la bascule Semaine / Mois (le bilan est celui de la période affichée, pas une autre vue).
- **Décision rouverte, troisième mode** (2026-12-12, propriétaire) : « un troisième mode « Bilan » » avait été écarté
  parce que le bilan est celui de la période affichée. Le mode « Période » ne contredit pas cette raison : il affiche une
  période, simplement pas calendaire. Écartés : des puces « 7 derniers jours » dans le mode Semaine et « 30 derniers
  jours » dans le mode Mois (deux endroits pour une même idée, et la grille d'une semaine calendaire n'a pas de sens sur
  sept jours glissants), et le remplacement de Semaine / Mois (la réunion hebdomadaire parle d'une semaine calendaire).
- **Glissant = aujourd'hui compris** (propriétaire) : « 7 derniers jours » va d'il y a six jours à aujourd'hui, comme les
  fenêtres des Stats ; écarté : sept journées terminées (le bilan du jour même manquerait).
- **Choix retenu, mode non retenu** (propriétaire pour le choix) : la période sert à un point régulier, on la reprend
  telle quelle ; le mode n'est pas retenu, comme la semaine et le mois affichés qui reviennent à aujourd'hui.
- **Créneaux regroupés par titre** : sept « Déjeuner » noyaient la réunion dont on veut parler ; « ×7 · 7 h » le dit en
  une ligne. Écarté : exclure les créneaux récurrents (un point d'équipe quotidien compte).
- **Créneaux terminés seulement** : un bilan dit ce qui a eu lieu ; la réunion de demain est dans la grille.
- **Le filtre ne touche pas les créneaux** : ils n'ont aucune facette ; les masquer dès qu'un filtre est actif ferait
  disparaître le temps de réunion sans raison visible.
- **Presse-papiers plutôt qu'un fichier** : le texte part dans un compte rendu ou une messagerie ; aucun format à
  choisir, rien à ranger.
- **Décision rouverte, en-tête** (`vue-semaine.md` : « titre au-dessus d'une Row des deux boutons ») : le titre placé
  entre deux boutons **à texte** s'écrivait une lettre par ligne à 360 dp ; entre deux boutons **à icône** (96 dp à
  deux) il tient. Gain : une ligne de 48 dp, et le retour à aujourd'hui, qui demandait de quitter la destination.
- **Décision rouverte, mois** (`vue-mois.md` § Hors périmètre, « temps chronométré du mois ») : l'issue #233 le demande.
- **Des chiffres nus, pas les tuiles des Stats** : `StatTile` a 150 dp de large au moins ; dans la carte, à 360 dp, les
  quatre s'empilaient sur 400 dp et repoussaient la grille hors de l'écran. Deux par ligne, sans fond, le bilan tient en
  120 dp. Les chevrons sont collés au titre : aux deux bords d'une fenêtre de 1 200 dp, on ne les associait plus au titre.
- **Pas de couleur de plus** : carte à contour neutre, chiffres neutres ; le seul bloc teinté de la semaine reste
  aujourd'hui. Le retard passe par le contour et l'icône (`WarnBadge`), jamais par l'ambre.
