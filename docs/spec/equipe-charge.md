# Espace Équipe : capacité, charge et répartition

_Rôle : ce que chaque membre peut faire (capacité), ce qu'on lui a confié
(charge), la vision globale et par catégorie, le plan de charge
déterministe qui dit quand chaque tâche devrait finir, et la suggestion de
répartition du backlog. Fichiers prévus : `kmp/core/.../core/team/`
(`Capacity.kt`, `Effort.kt`, `LoadPlan.kt`, `AssignmentSuggestion.kt`),
`kmp/ui/.../team/` (`TeamMembersScreen.kt`, `MemberSheetContent.kt`,
`LoadBar.kt`, `SuggestionSheet.kt`). Les prévisions probabilistes sont dans
`equipe-simulation.md`, qui réutilise ces calculs._

État : **jalon E4 implémenté (2026-10-01)**.

## 1. Besoin métier (cahier des charges)

### Objectif / problème

« Qui est surchargé ? Qui a de la marge ? L'équipe peut-elle absorber ce
backlog ? Sur quelles catégories passe notre capacité ? » : le manager a
besoin d'une vue de la **charge** rapportée à la **capacité**, individuelle
et globale, sur un horizon proche, et d'une aide pour **distribuer** le
backlog.

### Comportement attendu (utilisateur)

#### Horizon

- Les chiffres de charge se lisent sur un **horizon glissant** de
  `teamHorizonWeeks` semaines (4 par défaut), d'aujourd'hui inclus au
  dimanche de la dernière semaine. Un sélecteur en tête de la destination
  Équipe propose 1, 2, 4, 8 semaines (le réglage est la valeur par défaut).

#### Capacité

- Capacité d'un membre sur l'horizon, en heures : pour chaque **jour ouvré**
  (jours ouvrés et fériés des Réglages, `ordonnancement.md`) hors de ses
  absences : `heures du jour × quotité × taux de focus`.
- **Semaine type** (3.9.0, issue #104) : un membre travaille par défaut les
  mêmes heures chaque jour ouvré (« heures par jour »). Sa fiche peut lui
  donner des **heures différentes du lundi au vendredi** (semaine de quatre
  jours, mercredi libre, demi-journées) : un jour à 0 est un **jour libre**,
  de capacité nulle ; le week-end reste non travaillé, comme partout dans
  Kairos. Sans semaine type, la capacité, la charge et les prévisions sont
  exactement celles d'avant. La carte du membre dit « 4 j · 30 h/sem. » au
  lieu de « 7 h/j ».
- **Taux de focus** de l'équipe (`teamFocusFactor`, 80 % par défaut) : la
  part du temps réellement disponible pour les tâches (réunions, support et
  imprévus en moins). Il s'affiche en clair : « Capacité : 96 h (focus
  80 %) ».
- Aujourd'hui compte pour sa part restante seulement si le membre est
  « moi » et que la journée de travail est entamée ; sinon il compte en
  entier (le manager ne connaît pas l'heure des autres).
- Pour « moi » seulement, les créneaux occupés de la vue Jour sont retirés
  des heures du jour avant le focus (`equipe-moi.md` § Créneaux de « moi ») ;
  ses tâches perso qui comptent dans l'équipe et les occurrences à venir
  des tâches récurrentes entrent dans le plan (`equipe-moi.md`).

#### Effort restant d'une tâche

- Effort de base, en heures, par ordre de préférence :
  1. la **durée estimée** de la tâche, si renseignée ;
  2. sinon, la **médiane réelle** du palier de points de la tâche mesurée
     sur les tâches d'équipe faites (`equipe-simulation.md` § Données), si
     elle est fiable (au moins 3 tâches) ;
  3. sinon, `points × teamHoursPerPoint` (2 h par point par défaut).
- Effort **restant** = effort de base × (1 − avancement) ; sans avancement
  déclaré, effort de base − temps passé, sans descendre sous 10 % de
  l'effort (`equipe-moi.md` § Historique et temps passé).
- Une tâche sans points ni durée est **non estimée** : elle n'est jamais
  comptée pour zéro en silence ; elle est comptée à part (« + 3 tâches non
  estimées ») et signalée (contour + icône).
- La source de chaque effort est lisible dans la fiche (« 6 h, médiane des
  tâches à 3 points, n=8 »).

#### Charge individuelle

- Destination **Équipe** : une carte par membre actif (« moi » d'abord),
  avec son nom, son rôle, sa quotité, et :
  - **charge / capacité** sur l'horizon : barre neutre, remplissage
    primaire jusqu'à 100 %, la part au-delà en **rouge** (dépassement,
    charte), valeur écrite (« 112 h / 96 h · 117 % ») ; la charge compte tout le
    travail posé par la simulation, y compris la part qui finit **après** l'horizon,
    alors que les barres hebdomadaires ne couvrent que les semaines de l'horizon :
    leur somme peut donc être inférieure à la charge (c'est voulu, ce n'est pas
    une perte) ;
  - le nombre de tâches en cours et à faire, non estimées comprises ;
  - la prochaine absence (« absent du 12 au 16 oct. ») ;
  - les tâches **en danger** du plan de charge (ci-dessous) : « 2 échéances
    en danger ».
- Seuils : **surchargé** au-delà de 100 % ; **à surveiller** au-delà de
  `teamLoadWarnPercent` (90 % par défaut) : contour + icône, jamais d'ambre.
- Toucher la carte ouvre la **fiche membre** : coordonnées de capacité,
  absences (ajout, modification, suppression), charge **par semaine** de
  l'horizon (une barre par semaine), charge **par catégorie**, liste de ses
  tâches ouvertes dans l'ordre du plan avec leur date de fin prévue, et son
  activité (`equipe-backlog-suivi.md` § Journal).

#### Charge globale et par catégorie

- En tête de la destination Équipe, quatre chiffres clés : **capacité de
  l'équipe**, **charge assignée**, **taux de charge**, **backlog non
  assigné** (en heures, et en semaines d'équipe : « ≈ 1,5 semaine »).
- Panneau **Par catégorie** : pour chaque catégorie (« Sans catégorie »
  comprise), charge assignée + backlog, et part de la capacité de
  l'horizon, de la plus à la moins lourde. Répond à « où passe notre
  capacité ».
- Panneau **Répartition** : charge de chaque membre sur la même échelle,
  pour voir d'un coup d'œil le déséquilibre ; indicateur d'écart
  (« écart max : Marc 117 %, Léa 54 % »).

#### Plan de charge (déterministe)

- Pour chaque membre, ses tâches ouvertes sont posées l'une après l'autre
  dans l'ordre du score (en retard d'abord, comme la vue Jour), dans sa
  capacité jour après jour, en respectant les dépendances (une tâche ne
  commence pas avant la fin prévue de ses bloqueurs, même chez un autre
  membre). On obtient une **date de fin prévue** par tâche.
- Une tâche dont la fin prévue dépasse son échéance est **en danger** ;
  la fiche dit de combien (« fin prévue le 14 oct., échéance le 10 »).
- Ce plan est une estimation ponctuelle, sans incertitude : l'écran le dit
  (« Plan sans aléa : voir Prévisions pour les probabilités »).

#### Suggestion de répartition

- Depuis le Backlog, « Suggérer une répartition » propose un assigné pour
  chaque tâche **prête** (qualifiée), ou pour la sélection.
- Règle, lisible par le manager : les tâches sont prises dans l'ordre du
  score ; chacune va au membre actif qui la **finirait le plus tôt** selon
  le plan de charge, en tenant compte de ses absences, avec deux
  préférences :
  - **affinité** : à fin égale à `teamAffinityDays` jours ouvrés près (2 par
    défaut), on préfère le membre qui a fait le plus de tâches de cette
    catégorie sur les 12 dernières semaines ;
  - **limite d'en-cours** : un membre déjà au-delà de `teamWipLimit` passe
    après les autres.
- Chaque ligne proposée dit pourquoi (« Léa : fin prévue le 8 oct., 5
  tâches Développement faites en 12 semaines »). Le manager accepte tout,
  refuse tout, ou change une ligne ; rien n'est assigné avant « Appliquer ».
  L'application passe par l'assignation normale (journalisée).
- Tâches à qualifier et membres archivés : exclus, et l'écran le dit.

### Critères de succès

- Capacité : un membre à 80 % de quotité, 7 h/j, focus 80 %, sur une semaine
  de 5 jours ouvrés avec un jour férié et un jour d'absence : 3 jours ×
  7 × 0,8 × 0,8 = 13,44 h (`CapacityTest`).
- Effort : les trois sources dans l'ordre de préférence ; avancement à 50 %
  divise par deux ; une tâche non estimée est comptée à part, jamais à zéro
  (`EffortTest`).
- Plan de charge : deux tâches de 8 h pour un membre à 8 h/j sans focus
  réduit finissent à J et J+1 ; une tâche bloquée par la tâche d'un autre
  membre qui finit à J+2 commence après ; une absence décale d'autant
  (`LoadPlanTest`).
- Suggestion : déterministe (mêmes entrées → même proposition), ne propose
  jamais un membre archivé ou absent sur tout l'horizon, et, à capacité
  égale, répartit en alternance (`AssignmentSuggestionTest`).
- Aucune barre sans sa valeur écrite ; la couleur n'encode rien que le texte
  ne dise (`statistiques.md` § Décisions).

### Hors périmètre / différé

- Capacité heure par heure (créneaux des membres) : le manager ne tient pas
  leur agenda ; la capacité est journalière (la semaine type donne des heures
  par jour, pas des plages).
- Semaine type de « moi » tirée de ses horaires personnels (`planning-personnalise.md`) :
  le manager la saisit comme pour tout membre ; les deux restent distincts.
- Week-end travaillé : le calendrier de Kairos (échéances, jours ouvrés,
  traîne, débit) ne connaît que le lundi-vendredi.
- Optimisation globale de la répartition (programmation linéaire) : un
  glouton explicable suffit et reste prévisible.
- Plusieurs taux de focus par membre : un seul, d'équipe (une évolution par
  membre est possible sans migration, le réglage vivant dans le JSON).

## 2. Solution technique

### Capacité (`core/team/Capacity.kt`, pur)

- `Capacity.dailyHours(membre, jour, fériés, absences, réglages,
  todayFraction = 1.0)` : 0 hors jour ouvré (`Workdays.isWorkday`), 0 un
  jour d'absence (plage incluse, `isAbsent`), sinon `hoursPerDay ×
  availabilityPercent / 100 × focusFactor`, multiplié par `todayFraction`.
- `todayFraction(maintenant, réglages)` : 1 avant le début de la journée de
  travail, 0 après sa fin, la part restante entre les deux ; appliquée au
  seul membre « moi », aujourd'hui.
- `overRange(…)`, `team(…)` (membres actifs seulement),
  `isAvailableDuring(…)`, `nominalDayHours`, `weeklyHours` (5 jours ×
  heures × quotité × focus), `horizonEnd(aujourd'hui, semaines)` (dimanche
  de la dernière semaine).

**Horaires par jour, plages et contextes** (3.4-3.5, `planning-personnalise.md`) : la capacité d'un membre ne les suit **pas** ; elle lit toujours
`workdayStartHour` et `workdayEndHour` (décision tracée, à reconsidérer si les horaires par jour deviennent courants chez les managers).

**Semaine type** (3.9.0, issue #104, **rouvre** la décision précédente pour la capacité) : `TeamMember.weekHours: List<Double>?` (cinq
valeurs, lundi à vendredi, 0 à 24, au moins une > 0 ; `null` = `hoursPerDay` chaque jour ouvré). `Capacity.baseHours(membre, jour)` rend
`weekHours[jour de la semaine]` ou `hoursPerDay` ; `dailyHours` part de là (fériés, absences, créneaux de « moi », focus et part du jour
inchangés) ; `weeklyHours` = somme de la semaine type (sinon 5 × heures) × quotité × focus ; `workdays(membre)` = jours > 0 (5 sans
semaine type). Tout ce qui lit la capacité suit (`LoadPlan`, `TeamLoad`, `EffortModel` et `ForecastData` des prévisions, suggestion de
répartition) ; le modèle **par débit** des prévisions, qui compte des tâches finies par semaine d'équipe, n'en dépend pas. Saisie : fiche
du membre (`MemberForm` : `weekly`, `weekHours`, champs `weekHours.0`…`4`, vide = 0 ; « Au moins un jour travaillé. » si tout est à 0 ;
`withWeekly` : activer l'interrupteur sur des jours vides les remplit des heures par jour ; masquées, des heures par jour invalides
sont remplacées par la journée la plus longue).
Base : colonne `team_member.week_hours` (texte « 8,8,8,8,0 », point décimal, `NULL` = aucune ; migration `9.sqm`, schéma 10, marqueur
`week_hours`). Export : `weekHours` du membre, absent quand nul (un export d'avant ne change pas) ; refusé à l'import si mal formé.
Échanges : rien ne change, la capacité reste chez le manager (comme la quotité et les heures). Membre hypothétique d'un scénario : heures
uniformes, comme avant.
- *Décisions* : **un modèle par membre** (choix du propriétaire ; écarté : « moi » seulement, d'après ses horaires personnels, qui laissait
  les autres membres uniformes ; et le statu quo) ; **heures par jour, pas des plages** (le manager ne tient pas les agendas) ; **lundi à
  vendredi** (le calendrier de Kairos ne travaille pas le week-end) ; **les contextes ne restreignent pas** les tâches d'équipe.

### Effort (`core/team/Effort.kt`, pur)

- `EffortSource` (paquet `team`) : `ESTIMATE`, `CALIBRATED`, `POINTS_RATE`,
  `LEARNED` (3.4 : durée apprise des occurrences passées, `durees-apprises.md`, posée par `TeamTaskSheet`), `MODEL` (4.0.0 :
  durée estimée par le modèle, lue comme `LEARNED` par les calculs ; la fiche l'écrit avec son intervalle,
  `estimateur-modele.md`), `NONE`.
  `TeamLoad.build`, `AssignmentSuggestion.suggest` et `MonteCarlo.prepare` lisent d'abord
  `DurationEstimator.withLearnedEstimates` : une tâche **à faire** sans estimation y porte sa durée apprise fiable comme
  estimation, sans autre changement de calcul ; les tâches faites ne sont jamais touchées.
- `Effort.base(tâche, calibration, réglages): Pair<Double?, EffortSource>`
  en heures ; `Effort.remaining` applique `progressPercent` ;
  `Effort.planned` rend `Planned(heures, source, unestimated)`, avec la
  valeur par défaut `defaultFibonacciPoints × hoursPerPoint` pour une tâche
  non estimée.
- `Effort.teamCalibration(snapshot, maintenant)` :
  `TaskStats.fibonacciCalibration` sur les tâches d'**équipe** faites,
  temps passé = sessions (une session ouverte court jusqu'à maintenant) +
  temps manuel + temps rapporté par le membre (`reportedMinutes`,
  `equipe-echanges.md`). Fiable si
  n ≥ 3.
- Réglages ajoutés (`TeamSettings`) : `horizonWeeks` (4, 1-26),
  `focusFactor` (0.8, > 0 exclu et ≤ 1), `hoursPerPoint` (2.0, > 0 exclu),
  `loadWarnPercent` (90, 1-100), `affinityDays` (2, ≥ 0) ; champs `team.*`
  de `SettingsForm`, nuls en mode solo.

### Plan de charge (`core/team/LoadPlan.kt`, pur)

- `LoadPlan.build(snapshot, jour, calibration, horizonWeeks, todayFraction,
  efforts?, capacity?)` : `efforts` (heures restantes par tâche) et
  `capacity` ((membre, jour) → heures) **surchargent** les valeurs
  calculées : c'est le point d'entrée de la simulation (E5).
- Ordre d'un membre : `Scheduling.sortKey` (en retard d'abord, puis score)
  avec l'urgence héritée des dépendances (`Dependencies.derivedUrgency`),
  comme la vue Jour.
- Posage : simulation à événements, tous les membres ensemble, jour par
  jour. À chaque instant libre, un membre prend la **première** tâche de
  son ordre dont tous les bloqueurs d'équipe sont finis ; sinon il attend
  (capacité perdue, comptée en heures d'attente). Une tâche en cours n'est
  jamais interrompue. Une tâche bloquée par la tâche d'**un autre membre**
  commence le jour ouvré **suivant** la fin de ce bloqueur (le résultat ne
  dépend pas de l'ordre de traitement des membres) ; chez le même membre,
  elle peut commencer le jour même. Un bloqueur hors équipe ou fait ne
  bloque pas. Une tâche déjà à 100 % finit au premier jour de capacité.
- Une tâche d'équipe ouverte **sans porteur** (non assignée, ou assignée à
  un archivé) ne finira pas : elle et ses dépendantes sortent de la
  simulation avec `Placement.BLOCKED_BY_BACKLOG`, sans dates, sans compter
  en attente ; leur charge compte quand même. Au-delà de 730 jours
  (`GUARD_DAYS`) : `OUT_OF_HORIZON`. Pour ces deux placements, `late` = la
  tâche a une échéance, `lateDays = 0` ; pour une tâche posée, `lateDays`
  en jours ouvrés, au moins 1.
- Échéance héritée (`sous-taches.md` § Échéance) : une sous-tâche d'équipe sans échéance, ou plus tardive que
  celle d'un ancêtre, est planifiée avec celle de l'ancêtre (`TaskTree.inheritedDeadlines`, comme la vue Jour).
- Cycles : `Dependencies.acyclicEdges` (même traitement que la vue Jour :
  seules les arêtes internes au cycle sont ignorées, une tâche en aval d'un
  cycle garde la sienne et attend, depuis le 2026-11-04, `dependances.md`).
- Sortie : `Result(jour, horizonEnd, members, tasks)` ; `PlannedTask(taskId,
  memberId, start?, end?, late, lateDays, effortSource, unestimated, hours,
  placement)` ; `MemberPlan(memberId, tasks, capacityHours, loadHours,
  assumedHours, unestimatedCount, weeks, byCategory, waitHours)` ;
  `WeekLoad(start, end, capacityHours, hours, assumedHours)` (la première
  semaine commence aujourd'hui, les suivantes le lundi, toutes finissent le
  dimanche).

### Charge (`core/team/TeamLoad.kt`, pur)

- `TeamLoad.build(snapshot, maintenant, fuseau, horizonWeeks?,
  calibration?)` : `MemberLoad` par membre actif (capacité, charge, taux,
  `LoadLevel` `OK` / `WATCH` / `OVERLOADED`, en-cours, à faire, non
  estimées, prochaine absence, échéances en danger, plan) ; capacité,
  charge et taux de l'équipe ; backlog (toutes les tâches d'équipe à faire
  sans membre actif, à qualifier comprises) en heures, en tâches et en
  **semaines d'équipe** (heures ÷ capacité hebdomadaire nominale, sans
  férié ni absence) ; non estimées assignées et du backlog ; `CategoryLoad`
  (heures estimées assignées + backlog, toutes tâches et pas seulement
  l'horizon, part de la capacité en fraction) ; `LoadSpread` (taux le plus
  bas et le plus haut).
- **La charge ne compte que les tâches estimées** ; les non estimées sont
  dénombrées à part et leur valeur supposée exposée à part
  (`assumedHours`) : la charge affichée ne ment jamais par défaut.
- Taux sans capacité : `null`, niveau `OVERLOADED` s'il y a de la charge,
  `OK` sinon. Seuils stricts : > 100 % surchargé, > `loadWarnPercent` à
  surveiller.

### Suggestion (`core/team/AssignmentSuggestion.kt`, pur)

- `AssignmentSuggestion.suggest(snapshot, maintenant, fuseau, taskIds?,
  horizonWeeks?, calibration?)` → `Result(suggestions, toQualify,
  unplaceable, archivedMembers)` ; `Suggestion(taskId, memberId,
  plannedEnd?, reason)` ; `Reason(plannedEnd, category, affinityTasks,
  wipLimit, overWipLimit, decidedBy)`, `Decider` : `EARLIEST`, `AFFINITY`,
  `WIP_LIMIT`, `LOAD`, `ID`.
- Glouton : tâches prêtes non assignées (ou la sélection) dans l'ordre de
  `TeamBoard.ready` (urgence héritée : un bloqueur passe avant ce qu'il
  bloque) ; candidats = membres actifs ayant au moins un jour ouvré hors
  absence sur l'horizon ; pour chacun, le plan est rejoué avec la tâche
  ajoutée et l'on garde la fin la plus tôt ; dans `affinityDays` jours
  ouvrés de la meilleure fin, départage par affinité (tâches faites de la
  même catégorie sur `AFFINITY_WEEKS` = 12 semaines ; 0 pour une tâche
  sans catégorie), puis membre sous la limite d'en-cours
  (`TeamSignals.wipExceeded`), puis charge la plus faible, puis plus petit
  identifiant. Le plan est mis à jour après chaque choix. Si aucun
  candidat n'a de date (tâche qui attend le backlog), tous sont ex æquo et
  `plannedEnd` est nul.
- Coût : un plan rejoué par candidat et par tâche, environ 1,2 s en JVM
  pour 150 tâches de backlog, 60 assignées et 8 membres ; l'interface
  calcule hors du fil principal. Un recalcul incrémental reste possible si
  le web le demande.

### Interface (`ui/team/`)

- Calculs hors composition (`LoadCompute.kt` : `rememberComputed`,
  `rememberTeamLoad`) : `LaunchedEffect` + `withContext(Dispatchers.Default)`
  à chaque changement de la base ; l'ancien résultat reste affiché, avec un
  `LinearProgressIndicator`, jusqu'au nouveau. La suggestion n'est calculée
  qu'à l'ouverture de sa feuille. Textes d'heures, de taux et de semaines :
  `LoadFormat.kt` (virgule décimale en français).
- `TeamMembersScreen` : sélecteur d'horizon (bouton segmenté 1, 2, 4,
  8 semaines, plus la valeur du réglage si elle n'en fait pas partie ; non
  retenu entre deux ouvertures) ; quatre `StatTile` (paramètre `note` :
  pastille « + 3 non estimées » en contour + icône) : capacité (le focus
  dans le libellé : « Capacité de l'équipe · focus 80 % »), charge
  assignée, taux, backlog non assigné (« ≈ 1,5 semaine ») ; la phrase
  « Plan sans aléa : voir Prévisions pour les probabilités » ; cartes de
  membres avec `LoadBar` ; panneaux (`Panel`, rendu `internal`) « Par
  catégorie » et « Répartition » (`BarRow`, étendu : `overflow`, `mark`,
  `detail`, `stackedWhenNarrow` — libellé au-dessus de la barre sous
  420 dp ; `BarTrack` partagé, identique à l'ancien tracé sans ces options :
  les statistiques ne changent pas). Dans « Répartition », chaque barre a
  une seule annonce pour le lecteur d'écran (« Alex 137 % »).
- `LoadBar` (`LoadBar.kt`, avec `LoadFractions` et `Flag`) : piste
  `surfaceContainerHighest`, `primary` jusqu'à 100 %, `error` pour la seule
  part au-delà ; valeur écrite ; `WATCH` et `OVERLOADED` en contour + icône
  `Warning`. Barres des cartes sur leur propre échelle (au moins 100 %),
  « Répartition » sur une échelle commune ; une part de catégorie au-delà
  de 100 % reste `primary` (ce n'est pas un dépassement de membre).
- Fiche membre (`MemberLoadSection.kt`, `MemberLoadView`, après les champs,
  avant les absences) : capacité sur l'horizon, une barre par semaine
  (échelle commune, repère de capacité), charge par catégorie, tâches
  ouvertes dans l'ordre du plan (« Fin prévue le 30 sept., échéance le
  29 sept. » en contour + icône si en danger, « hors horizon », « attend le
  backlog »), heures d'attente.
- Fiche d'une tâche d'équipe, onglet Détails (`EffortLine`) : « Effort :
  6 h, médiane des tâches à 3 points, n=8 » / « estimation » / « 3 points ×
  2 h » / « non estimée », plus « · reste X h » si elle est avancée ; pas en
  espace Perso.
- `AssignMenu` : taux de charge de chaque membre (`AssignContext.rates`),
  contour + icône au niveau `WATCH` ou `OVERLOADED`.
- Backlog : `OutlinedButton` « Suggérer une répartition » sous la capture,
  remplacé par un bouton de la barre de sélection quand une sélection est
  en cours (la suggestion porte alors sur elle). `SuggestionSheet` (plein
  écran sous 600 dp, dialogue au-delà) : une ligne par proposition, cochée
  par défaut, assigné modifiable (« choisi par vous »), raison mise en
  phrase depuis `Reason`, limite d'en-cours en contour + icône ; en bas, ce
  qui est exclu (à qualifier, impossible à placer, membres archivés) ;
  « Appliquer » (bouton primaire plein, `assign` groupé par membre),
  « Annuler ».
- Réglages, carte Équipe : `team.horizonWeeks`, `team.focusFactor`,
  `team.hoursPerPoint`, `team.loadWarnPercent`, `team.affinityDays`.
- Icône `Balance` (panneau « Répartition »).
- Tests : `CapacityTest`, `EffortTest`, `LoadPlanTest`, `TeamLoadTest`,
  `AssignmentSuggestionTest` (`core`), `TeamLoadUiTest` (`desktopApp`).
  Auto-test : `desktop-team-load[-narrow]`, `desktop-team-member-load[-narrow]`,
  `desktop-team-suggestion[-narrow]` ; `SelfTest.render` attend une image
  stable (80 images au plus, 100 ms entre deux) pour laisser finir les
  calculs asynchrones ; les données `TeamSeed` dépendent du jour de
  l'auto-test.

### Décisions et alternatives écartées

- **Heures plutôt que points pour la charge** : la capacité se compte en
  temps (quotité, absences, jours fériés) ; les points sont convertis par
  la calibration réelle de l'équipe quand elle existe, par un taux réglable
  sinon. Les points restent l'unité du score.
- **Taux de focus explicite** plutôt qu'une capacité « brute » : sans lui,
  toute équipe paraît sous-chargée ; l'afficher évite qu'il soit un
  paramètre caché.
- **Non estimées comptées à part** : une charge qui les compterait pour
  zéro mentirait ; la charge affiche donc toujours ce qu'elle ne sait pas.
- **Plan déterministe distinct de la simulation** : il répond vite et
  explique chaque date ; la simulation (`equipe-simulation.md`) y ajoute
  l'incertitude en rejouant le **même** plan avec des efforts tirés.
- **Glouton « fin la plus tôt » plutôt que « charge la plus faible »** :
  il tient compte des absences et des dépendances, qui comptent plus que
  l'équilibre brut.
- **Piège tracé : juger sur la fin de toute la file du candidat**, pas sur
  la seule fin de la tâche. Le plan rejoué pose la tâche à son rang de
  score ; jugée sur sa propre fin, une P0 doublait tout le travail d'un
  membre surchargé et lui était proposée (vu sur la capture d'auto-test :
  137 % et au-delà de la limite d'en-cours). La fin de file revient à
  l'ajouter « en fin de plan » ; la date affichée reste la fin prévue de
  la tâche (`anUrgentTaskDoesNotGoToAnOverloadedMemberByJumpingHisQueue`).

### Impacts sur les specs existantes

Reportés au jalon E4 : `reglages.md` (réglages de charge),
`statistiques.md` (`StatTile.note`, `BarRow` étendu, `BarTrack`, `Panel`
partagé), `navigation-theme.md` (icône `Balance`).
