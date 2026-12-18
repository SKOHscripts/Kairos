# Pauses du pomodoro : base scientifique, compte continu, fin de tâche, note pour reprendre

_Rôle : faire du rappel de pause du chrono un système fondé sur la recherche, sans rien imposer : compter le travail continu
d'une tâche à l'autre, placer la cloche au bon moment (la fin de la tâche quand elle est proche), proposer la pause à la coche
« Fait » après une longue séquence, aider à reprendre une tâche laissée en plan, et montrer les sources. Fichiers couverts :
`core/alerts/ChronoAlerts.kt`, `core/alerts/FocusStretch.kt`, `core/alerts/PomodoroScience.kt`, `core/science/Science.kt`,
`core/habit/HabitScience.kt`, `core/model/ResumeNote.kt`, `data/KairosRepository.kt` (`setResumeNote`, `toggleDone`),
`ui/chrono/ChronoWatcher.kt`, `ui/chrono/ChronoTexts.kt`, `ui/chrono/MiniTimer.kt`, `ui/chrono/ResumeNote.kt`,
`ui/science/SourcesDialog.kt`, `ui/habit/HabitSources.kt`, `ui/chrono/PomodoroSources.kt`, `ui/day/NowCard.kt`
(`RunningCard`), `ui/day/DayScreen.kt`, `ui/settings/` (carte « Alertes du chrono »), `desktopApp/.../MiniTimerWindow.kt`,
`androidApp/.../ChronoSync.kt`, `kmp/tools/make_science_pages.py`, `.github/workflows/pages.yml`, `FeatureCatalog` (carte
`pomodoro_breaks`). Tests : partie 2 § Tests._

État : demandé par le propriétaire le 2026-12-13 (suite de #324, `chrono-visible.md`), jalon 4.7.0. Corpus vérifié et
affirmations validées par le propriétaire le 2026-12-13, ainsi que les cinq choix de conception (§ Décisions). **Spécifiée et
implémentée le 2026-12-13.**

## 1. Besoin métier (cahier des charges)

### Objectif / problème

Le chrono de Kairos rappelle une pause par une cloche (pomodoro, issue #234) ; la 4.7.0 en a clarifié les textes et confirmé
le principe : un rappel qui ne commande rien, des pauses choisies, pas de minuteur de pause (`chrono-visible.md`). Le
propriétaire veut aller plus loin : un système **prouvé** efficace, qui garde l'existant là où la recherche le soutient et le
change là où elle le contredit, et qui examine si la durée estimée de la tâche en cours doit régler le rythme.

Trois défauts du fonctionnement d'avant, au regard des sources (§ Ce que dit la recherche) :

1. **Le compte repartait de zéro à chaque chrono.** La fatigue suit le temps passé à travailler, pas le nombre de tâches [P2] :
   trois tâches de 30 min enchaînées (« Fait, suivante ») ne faisaient jamais sonner la cloche.
2. **La cloche pouvait sonner trois minutes avant la fin de la tâche**, le pire moment pour interrompre [P6].
3. **Une pause au milieu d'une tâche n'aidait pas à la reprendre** [P7].

### Comportement attendu (utilisateur)

#### Ce qui ne change pas

- La cloche **rappelle** la pause ; elle ne la commande pas : pas de minuteur de pause, pas de relance automatique, la pause se
  prend et se termine quand on veut [P4].
- Le seuil reste **50 min** par défaut, réglable (0 = aucun rappel) : il est dans la plage étudiée, et aucune étude ne désigne
  une durée meilleure [P5]. L'aide le dit : « 20 à 60 min : la plage étudiée ».
- **Une seule cloche** par séquence de travail ; si on l'ignore, pas de seconde cloche (la proposition à la coche « Fait »
  suffit).

#### Compte continu, d'une tâche à l'autre

- Le seuil porte sur le **travail continu** : les sessions de chrono qui se suivent, sur n'importe quelles tâches, s'ajoutent
  tant que l'écart entre la fin de l'une et le début de la suivante reste **sous 5 minutes**. Un arrêt de 5 minutes ou plus est
  une vraie pause : le compte repart de zéro [P1].
- Une séquence dont le seuil est déjà dépassé au démarrage d'un chrono (la cloche a sonné sur la tâche précédente, ou Kairos
  était fermé) ne sonne plus : on ne rappelle pas deux fois la même séquence.

#### La cloche attend la fin de la tâche

- Au seuil, si la tâche en cours doit finir dans les **15 minutes** qui suivent (d'après son estimation, ou sa durée apprise
  fiable : la même que l'alerte de dépassement), la cloche attend : elle sonne à la fin prévue de la tâche, avec l'alerte de
  dépassement, en **une seule** alerte qui dit les deux (« … au-delà de l'estimation (45 min). 55 min d'affilée : bon moment
  pour une pause. ») [P6, P8].
- Au-delà de 15 minutes, ou sans estimation, la cloche sonne au seuil.
- L'estimation ne règle **jamais** le rythme : une tâche de trois heures n'échappe pas à la pause, des tâches de dix minutes ne
  la multiplient pas [P2, P8].

#### Pause proposée à la coche « Fait »

- Cocher « Fait » sur la tâche du chrono, quand la séquence qui s'achève atteint le seuil, montre un bandeau : « 55 min
  d'affilée : bon moment pour une pause. » La fin d'une tâche est le meilleur moment pour s'arrêter [P6]. Ni cloche ni
  notification : on est dans Kairos, on vient d'agir. Le bandeau paraît même si la cloche a déjà sonné pendant la séquence
  (c'est une proposition au bon moment, pas une seconde cloche) ; « Fait, suivante » le montre aussi, le chrono suivant
  tournant déjà.

#### Texte de la cloche

- Au seuil, au milieu d'une tâche : « 50 min d'affilée : quelques minutes loin de l'écran, à marcher ou souffler ; 10 min ou
  plus après une longue séance. Note d’abord où tu en es. » [P3, P7, P9, P10].

#### Note « Pour reprendre »

- Pendant un chrono, « Pour reprendre » (carte « En ce moment », et bouton de la mini-fenêtre du bureau) ouvre un champ d'une
  ligne : où l'on en est, la prochaine étape. Enregistrée, la note s'écrit **en tête de la description** de la tâche, sur une
  ligne qui commence par « ↪ », lisible partout où la description se lit ; une nouvelle note remplace l'ancienne ; un champ vide
  l'efface [P7].
- Au prochain chrono de la tâche, la carte « En ce moment » et la mini-fenêtre la **réaffichent** sous le titre : « Pour
  reprendre : … ».
- Cocher « Fait » efface la note (elle n'a plus d'objet) ; une tâche récurrente ne la transmet donc pas à l'occurrence
  suivante.
- On peut aussi l'écrire ou l'effacer à la main dans la description : c'est du texte.

#### Sources scientifiques

- Carte « Alertes du chrono » : un bouton « Sources scientifiques » ouvre la liste des affirmations, chacune avec son niveau de
  preuve et ses références complètes (DOI ouvrable), comme pour les habitudes (`habitudes.md` § Réglages).
- Une page « Pomodoro » du site, générée dans les six langues depuis la même base que l'écran.
- Ce que Kairos ne dit pas, écrit sous la liste : aucune étude ne teste un compte qui court d'une tâche à l'autre ni une cloche
  calée sur une durée apprise ; ce sont des déductions de P2, P6 et P8. Les seuils de 5 et 15 minutes sont des choix de Kairos.
  Kairos lui-même n'a été évalué par aucune étude.

### Ce que dit la recherche

Corpus vérifié le 2026-12-13 : chaque DOI résolu (Crossref : auteur, année, revue, pages), chaque résultat relu dans le résumé
(PubMed, OpenAlex, Semantic Scholar). Écartés faute de résumé lisible : Leroy (2009), Zacher et al. (2014), Katidioti et al.
(2016). Niveaux : **solide** (méta-analyse, grand échantillon naturel ou plusieurs expériences concordantes), **modéré** (quelques
expériences ou essais, résultats parfois mêlés), **faible** (études de journal, petits effets, mesures déclarées).

| Id | Affirmation (texte de l'application) | Niveau | Références |
|---|---|---|---|
| P1 | Les pauses courtes réduisent la fatigue et donnent de l'énergie ; leur effet sur la performance est faible et incertain. | solide | R1, R25 |
| P2 | Sans pause, la performance baisse à mesure que le travail dure ; une pause la rétablit, d'autant plus que le travail a été long et exigeant. | solide | R7, R8, R9 |
| P3 | Décrocher brièvement de la tâche empêche la baisse de vigilance. | modéré | R2 |
| P4 | Pauses à heure fixe ou choisies : autant de travail fait ; livré à soi-même, on repousse la pause et on se fatigue plus ; choisies, l'humeur est meilleure. | modéré | R3, R4, R5, R10 |
| P5 | Aucune durée de travail optimale n'est établie : les études favorables aux pauses utilisent des séquences de 12 à 60 minutes. | modéré | R3, R6, R9, R11, R12 |
| P6 | Être interrompu au milieu d'une tâche coûte plus qu'à sa fin ou entre deux étapes : reprise plus lente, plus de frustration et de stress. | modéré | R13, R14, R15, R16 |
| P7 | Une tâche laissée en plan continue d'occuper l'esprit ; noter en une ligne comment la reprendre libère l'attention. | modéré | R17, R18, R19 |
| P8 | On estime les durées de façon trop optimiste. | solide | R20, R21 |
| P9 | Se détendre, parler à quelqu'un ou marcher fait mieux récupérer qu'une autre activité mentale (mails, actualités) ; se lever régulièrement fait aussi du bien au corps. | faible | R22, R23, R8, R24 |
| P10 | Plus une pause est longue, plus la performance en profite ; après un long travail exigeant, 10 minutes ou plus. | modéré | R1, R7, R26 |

Résultats retenus, par référence (pour relire sans rouvrir les articles) :

- R1 : 22 échantillons (N = 2 335) ; micro-pauses (≤ 10 min) : vigueur d = 0,36, fatigue d = 0,35, performance d = 0,16 (non
  significatif) ; plus la pause est longue, plus la performance en profite.
- R2 : deux brefs décrochages pendant une longue tâche de vigilance suppriment la baisse de performance.
- R3 : 87 étudiants ; pauses libres → séances plus longues, plus de fatigue et de distraction ; pauses fixes (24/6, 12/3) : autant
  de travail en moins de temps.
- R4 : 94 étudiants ; libres, Pomodoro 25/5, Flowtime : ni productivité ni fatigue globale différentes.
- R5 : 176 étudiants ; pas de différence de performance ; pauses libres : meilleure humeur, moins de distraction.
- R6 : revue de portée, 32 études, 3 essais randomisés (n = 87), mesures surtout déclaratives.
- R7 : tous les écoliers danois, 2009-2013 ; −0,9 % d'écart-type par heure plus tard dans la journée ; une pause de 20 à 30 min :
  +1,7 %.
- R8 : la pause améliore le calcul mental, d'autant plus que le temps passé et l'exigence sont grands ; repos actif (marcher) et
  passif se valent.
- R9 : Stroop de 160 min ; sans pause, la traîne des temps de réaction s'allonge ; avec pauses (blocs de 40 min), stable.
- R10 : 72 participants, contrôle de bagages ; pauses spontanées ou fixées : même performance.
- R11 : micro-pauses toutes les 20 ou 40 min, ou libres ; moins d'inconfort, surtout à 20 min ; productivité intacte.
- R12 : essai, 42 opérateurs ; 5 min de pause de plus par heure : moins d'inconfort et de fatigue visuelle, performance gardée.
- R13 : notifications reportées aux points de rupture de la tâche : moins de frustration, réaction plus rapide.
- R14 : interrompre aux grands points de rupture coûte à peu près autant que ne pas interrompre ; aux petits, reprise plus lente
  et charge plus forte.
- R15 : plus l'interruption est longue et exigeante, plus la reprise est lente.
- R16 : interrompus, on finit aussi vite, au prix de plus de stress, de frustration et de pression.
- R17 : quatre études ; un plan « prêt à reprendre » réduit le résidu d'attention et rétablit la performance sur la tâche
  suivante.
- R18 : essai de terrain (50 salariés × 4 jours) ; écrire où l'on en est réduit le résidu d'attention et l'épuisement.
- R19 : un but inachevé provoque des pensées intrusives ; formuler un plan précis les supprime.
- R20 : les durées de ses propres tâches sont sous-estimées ; le biais disparaît quand on s'appuie sur ses expériences passées.
- R21 : on sous-estime la durée des tâches à venir parce qu'on se souvient de durées passées trop courtes.
- R22 : 86 employés, 10 jours ; détente et contacts sociaux atténuent l'effet des exigences du travail ; les activités cognitives
  l'aggravent.
- R23 : expérience (n = 232) ; certaines durées et activités de micro-pause ramènent l'énergie et l'attention à leur niveau de
  départ, pas toutes.
- R24 : essai croisé (n = 19) ; 2 min de marche toutes les 20 min abaissent la glycémie et l'insuline après un repas.
- R25 : revue systématique de 83 études ; les pauses se décrivent par leur initiateur, durée, fréquence, activités et vécu.
- R26 : 95 employés ; des pauses longues, ou courtes et fréquentes, récupèrent mieux que des pauses courtes et rares.

**Pourquoi pas une fraction de l'estimation comme rythme** (question du propriétaire) : la fatigue dépend du temps travaillé,
pas de la taille de la tâche [P2] ; une tâche de trois heures n'aurait pas de pause, des tâches de dix minutes en auraient trop,
chaque reprise ayant un coût [P6] ; et les estimations sont optimistes [P8]. L'estimation sert seulement à **placer** la cloche
à la fin de la tâche quand elle est proche, avec la durée apprise de Kairos, déjà corrigée par l'historique (`durees-apprises.md`).

### Critères de succès

- `FocusStretchTest` : sessions enchaînées (écart < 5 min, toutes tâches) additionnées ; écart de 5 min ou plus : compte remis à
  zéro ; sessions qui chevauchent ou qui finissent après le début ignorées ; proposition à la coche (`afterDone`) seulement pour
  une tâche faite, une séquence au seuil et un seuil non nul.
- `ChronoAlertsTest` : seuil décalé du travail déjà fait ; aucune cloche si la séquence a déjà dépassé le seuil ; fin prévue
  dans les 15 min après le seuil : une seule alerte, le dépassement, qui porte la durée de la séquence ; au-delà, ou fin prévue
  avant le seuil : deux alertes distinctes.
- `ResumeNoteTest` : écrire en tête (description vide ou non), remplacer, effacer (champ vide, coche), une ligne seulement,
  200 caractères au plus ; une description sans note reste intacte.
- Dépôt (`ResumeNoteRepositoryTest`) : `setResumeNote` écrit la description ; cocher « Fait » efface la note, y compris dans
  l'occurrence suivante d'une récurrente.
- `PomodoroScienceTest` (comme `HabitScienceTest`) : chaque affirmation cite au moins une référence existante, aucune référence
  orpheline, identifiants P1 à P10, DOI bien formés ; `ScienceStringsTest` : chaque affirmation a son texte.
- Interface (`PomodoroBreaksUiTest`, bureau, horloge simulée) : « Pour reprendre » ouvre le champ, enregistre, la note paraît
  sous le titre ; cocher « Fait » après une séquence au seuil montre le bandeau ; le bouton « Sources scientifiques » de la carte
  « Alertes du chrono » ouvre le dialogue.
- Mini-fenêtre (`MiniTimerUiTest`) : cinq boutons de 48 dp avec description, dont « Pour reprendre » ; la note sous le titre.
- Textes dans les six langues (`StringsParityTest`) ; page « Pomodoro » générée (`make_science_pages.py --check`) ; carte du
  catalogue, puce et ligne des pages Fonctionnalités (`FeatureCatalogTest`).

### Hors périmètre / différé

- Minuteur de pause, cycle de pauses longues, relance automatique : non (`chrono-visible.md` § Decisions and pitfalls).
- Seconde cloche si l'on ignore la première : non (§ Décisions).
- Conseiller l'heure des pauses dans la journée (matin, après-midi) : les résultats sont mêlés, rien n'est retenu.
- Note « Pour reprendre » hors chrono (depuis la fiche) : la description s'édite déjà à la main.

## 2. Solution technique

### Base scientifique partagée (`core/science`, `ui/science`)

- `core/science/Science.kt` : `EvidenceLevel { SOLID, MODERATE, WEAK }`, `Reference(id, citation, doi)`, `Claim(id, level,
  refs)` (déplacés de `core/habit/HabitScience.kt`) et `interface ScienceBase { val references; val claims; fun reference(id);
  fun doiUrl(doi) }`, ces deux fonctions par défaut. `HabitScience` et `PomodoroScience` sont des `object … : ScienceBase` ;
  leurs listes gardent les noms `REFERENCES` et `CLAIMS`, que le générateur du site lit dans le source (citations en
  chaînes Kotlin, guillemets échappés `\"` que le générateur rétablit).
- `core/alerts/PomodoroScience.kt` : R1 à R26 (citation APA en texte, non traduite) et P1 à P10 (niveau, références), dans
  l'ordre du tableau ci-dessus.
- `ui/science/SourcesDialog.kt` : `SourcesDialog(base, texts, intro, notes, tag, onDismiss)`, le dialogue d'avant rendu générique
  (titre « Sources scientifiques », affirmations, niveau, références, DOI ouvrable, puis les paragraphes de [notes]).
  `HabitSourcesDialog` et `PomodoroSourcesDialog` l'appellent avec leur base, leurs textes (`HABIT_CLAIM_TEXTS`,
  `POMODORO_CLAIM_TEXTS`), leur introduction et leurs notes.
- Chaînes génériques renommées (six langues) : `science_sources_open`, `science_sources_title`, `science_level`,
  `science_level_solid` / `_moderate` / `_weak`, `science_doi` (ex-`habit_…`). Propres au pomodoro : `pomodoro_claim_p1` …
  `p10`, `pomodoro_sources_intro`, `pomodoro_sources_not_claimed`, `pomodoro_page_title` et `pomodoro_page_body` (titre et
  paragraphe de la page du site).

### Compte continu et placement de la cloche (`core/alerts`)

- `FocusStretch` (pur) : `BREAK_GAP = 5.minutes` ; `minutesBefore(sessions, start)` remonte les sessions **closes** qui
  finissent au plus tard à `start`, de la plus récente à la plus ancienne : tant que l'écart entre la fin d'une session et le
  début du maillon suivant (au départ `start`) est sous `BREAK_GAP`, sa durée s'ajoute et le maillon devient son début ; une
  session qui finit après le maillon (chevauchement) est sautée. `afterDone(sessions, tasks, sessionId, pomodoroMinutes)` : la
  durée de la séquence qui s'achève avec la session close [sessionId] (`minutesBefore` + sa durée), si sa tâche est faite, le
  seuil non nul et la séquence au seuil ; sinon `null`. Les temps saisis à la main n'y entrent pas (ils n'ont pas d'heure).
- `ChronoAlerts.thresholds(début, base, estimé, oubli, pause, avant = 0)` : `avant` est `FocusStretch.minutesBefore`. Pause :
  `début + (seuil − avant)`, seulement si `avant < seuil` (une séquence déjà au seuil ne sonne plus). `BREAKPOINT_WAIT =
  15.minutes` : si le dépassement tombe **après** l'instant de pause et au plus `BREAKPOINT_WAIT` plus tard, l'alerte de pause
  n'est pas émise et le dépassement porte `breakMinutes = avant + (estimé − base)`, la séquence à cet instant. `ChronoAlert`
  gagne `breakMinutes: Int? = null`.
- `ChronoWatcher` et `ChronoSync` (Android) passent `FocusStretch.minutesBefore(snapshot.workSessions, running.startedAt)` ; la
  clé de `ChronoSync` le porte, et les alarmes sont reprogrammées quand il change ; la veille du bureau et du web l'a dans les
  clés de son `LaunchedEffect`. `ChronoTexts.alertBody` ajoute au dépassement `ChronoTexts.breakMoment(breakMinutes)`
  (`alert_break_moment`, « %1$s d’affilée : bon moment pour une pause. ») quand `breakMinutes` est posé ; `alert_pomodoro` est
  réécrite (§ Texte de la cloche).
- Proposition à la coche : `ChronoWatcher` retient la session qui tournait ; quand elle change (arrêt, « Fait », « Fait,
  suivante »), `FocusStretch.afterDone(…)` sur la vue Perso du moment ; un résultat ajoute au fil des alertes le bandeau
  « titre · `breakMoment` » (la même chaîne `alert_break_moment`), sans notification ni cloche. La session retenue vit dans un
  petit porteur `remember` (`LastSession`) : au premier passage, rien n'est proposé.

### Note « Pour reprendre » (`core/model`, `data`, `ui`, `desktopApp`)

- `core/model/ResumeNote.kt` (pur) : `MARK = "↪ "`, `MAX = 200` ; `of(description)` lit la première ligne si elle commence par
  `MARK` ; `write(description, note)` aplatit la note sur une ligne (retours à la ligne → espaces, espaces rognés, coupée à
  `MAX`), la pose en tête (`MARK + note`, puis une ligne vide et le reste), remplace une note existante, efface si elle est
  vide ; `clear(description)` retire la ligne et les lignes vides qui la suivent.
- Pourquoi dans la description et pas une colonne : demandé par le propriétaire (lisible là où la description se lit) ; aucun
  changement de schéma, d'export ni de synchronisation (la description y est déjà).
- `KairosRepository.setResumeNote(taskId, note)` : `modify` avec `ResumeNote.write`. `toggleInTransaction` : passer à « fait »
  écrit la description sans la note, et `Recurrence.nextOccurrence` reçoit la tâche nettoyée.
- `ui/chrono/ResumeNote.kt` : un champ privé d'une ligne (`OutlinedTextField`, libellé `resume_note_label`, aide
  `resume_note_help` suivie du compteur sur `MAX`, retours à la ligne changés en espaces, « Terminé » du clavier = enregistrer,
  focus d'office), `ResumeNoteDialog(initial, onSave, onDismiss)` (le champ dans un `AlertDialog`, « Enregistrer »,
  « Annuler ») et `ResumeNoteEditor(initial, onSave, onCancel, modifier)` (le même en colonne, pour une fenêtre). Repères de
  test `ResumeNoteTags` : `resume-note-field`, `resume-note-save`, `resume-note-shown`. `RunningCard` montre la
  note (`resume_note_shown`, « Pour reprendre : %1$s ») sous le titre et un bouton texte « Pour reprendre » (icône `EditNote`)
  qui ouvre le dialogue ; `DayScreen` enregistre par `setResumeNote`.
- Mini-fenêtre : `MiniTimerTask.resumeNote` ; `MiniTimer(onNote)` ajoute un cinquième bouton (`EditNote`, « Pour reprendre »)
  et une ligne de note sous le titre. La mini-fenêtre est non focalisable (`chrono-visible.md`) : `MiniTimerWindow` ouvre
  l'éditeur dans une `DialogWindow` focalisable, toujours au premier plan, fermée à l'enregistrement ou à l'annulation, et
  oubliée quand Kairos revient au premier plan (`restored`). La mini-fenêtre est taillée à son contenu à l'ouverture
  seulement : quand la ligne de la note apparaît ou disparaît, elle redemande sa taille au contenu (`Dp.Unspecified`), sinon
  la rangée de boutons serait coupée. `MiniTimerTask` gagne aussi `taskId`, la tâche où écrire.

### Réglages et sources (`ui/settings`)

- Carte « Alertes du chrono » : bouton « Sources scientifiques » (`science_sources_open`) sous les réglages, qui ouvre
  `PomodoroSourcesDialog` (même placement que celui de la carte Habitudes). Textes réécrits : `settings_chrono_body` (le compte
  continu, repartant après 5 min d'arrêt ; la cloche qui attend la fin proche de la tâche) et `settings_pomodoro_help`
  (« 20 à 60 min : la plage étudiée. 0 = aucun rappel. »).

### Site (`kmp/tools/make_science_pages.py`)

- make_habits_page.py devient `make_science_pages.py` : deux pages décrites par une table (source Kotlin, préfixe des
  affirmations, clés de titre, de corps, d'introduction et de notes, chemins) ; « Habitudes » inchangée (`habitudes/`,
  `<langue>/habits/`), « Pomodoro » nouvelle (`pomodoro/`, `<langue>/pomodoro/`). `--check` vérifie les deux.
  `.github/workflows/pages.yml` l'appelle à la place de l'ancien script.

### Catalogue

- Carte `pomodoro_breaks` (« Pauses au bon moment »), catégorie `FOLLOW`, `since` 4.7.0, toutes plateformes, cible la carte
  « Maintenant » ; puce « Breaks at the right moment » / « Pauses au bon moment » et ligne des pages Fonctionnalités, avec le
  lien de la page « Pomodoro ».

### Tests

`FocusStretchTest`, `ChronoAlertsTest`, `ResumeNoteTest`, `PomodoroScienceTest`, `HabitScienceTest` (`core`) ;
`ResumeNoteRepositoryTest` (`data`) ; `ScienceStringsTest` (`ui`, remplace `HabitStringsTest`) ; `PomodoroBreaksUiTest`,
`MiniTimerUiTest` (`desktopApp`) ; `StringsParityTest`, `FeatureCatalogTest`.

### Décisions et pièges tracés

Choix du propriétaire du 2026-12-13, sur proposition fondée sur le corpus :

- **Compte remis à zéro après 5 min d'arrêt** : une pause courte suffit pour l'énergie [P1] ; écartés 10 min et « à chaque
  chrono » (défaut 1). Valeur de conception, pas de mesure.
- **Cloche reportée de 15 min au plus**, jusqu'à la fin prévue de la tâche [P6] ; écartés 10 min et l'absence de report.
  Fusionnée avec l'alerte de dépassement, qui tombe au même instant (même estimation attendue) : une seule cloche, un seul
  bandeau.
- **Note dans la description**, réaffichée au chrono suivant et écrite aussi depuis la mini-fenêtre ; écarté le simple conseil
  dans le texte de la cloche.
- **Seuil par défaut gardé à 50 min**, aide « 20 à 60 min » [P5] ; écarté 25 (rythme classique, sans preuve de supériorité).
- **Pas de seconde cloche** : la proposition à la coche « Fait » suffit ; écartée une cloche au double du seuil.
- **L'estimation ne règle pas le rythme** (§ Ce que dit la recherche) : elle ne fait que placer la cloche.
- **Sources partagées** : un modèle, un dialogue, un générateur pour les habitudes et le pomodoro (choix du propriétaire du
  2026-12-12) ; les chaînes génériques perdent leur préfixe `habit_`.
- Piège : une note écrite sur une tâche d'équipe assignée à « moi » voyage avec sa description dans le rapport ; acceptable, la
  note décrit l'avancement de la tâche.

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
- **R7** Sievertsen, H. H., Gino, F., & Piovesan, M. (2016). Cognitive fatigue influences students' performance on standardized
  tests. *Proceedings of the National Academy of Sciences, 113*(10), 2621–2624. https://doi.org/10.1073/pnas.1516947113
- **R8** Steinborn, M. B., & Huestegge, L. (2016). A walk down the lane gives wings to your brain: Restorative benefits of rest
  breaks on cognition and self-control. *Applied Cognitive Psychology, 30*(5), 795–805. https://doi.org/10.1002/acp.3255
- **R9** Gilsoul, J., Libertiaux, V., & Collette, F. (2022). Cognitive fatigue in young, middle-aged, and older: Breaks as a way
  to recover. *Applied Psychology, 71*(4), 1565–1597. https://doi.org/10.1111/apps.12358
- **R10** Chavaillaz, A., Schwaninger, A., Michel, S., & Sauer, J. (2019). Work design for airport security officers: Effects of
  rest break schedules and adaptable automation. *Applied Ergonomics, 79*, 66–75. https://doi.org/10.1016/j.apergo.2019.04.004
- **R11** McLean, L., Tingley, M., Scott, R. N., & Rickards, J. (2001). Computer terminal work and the benefit of microbreaks.
  *Applied Ergonomics, 32*(3), 225–237. https://doi.org/10.1016/S0003-6870(00)00071-5
- **R12** Galinsky, T. L., Swanson, N. G., Sauter, S. L., Hurrell, J. J., & Schleifer, L. M. (2000). A field study of
  supplementary rest breaks for data-entry operators. *Ergonomics, 43*(5), 622–638. https://doi.org/10.1080/001401300184297
- **R13** Iqbal, S. T., & Bailey, B. P. (2008). Effects of intelligent notification management on users and their tasks.
  *Proceedings of CHI '08*, 93–102. https://doi.org/10.1145/1357054.1357070
- **R14** Powers, S. A., & Scerbo, M. W. (2023). Examining the effect of interruptions at different breakpoints and frequencies
  within a task. *Human Factors, 65*(1), 22–36. https://doi.org/10.1177/00187208211009010
- **R15** Monk, C. A., Trafton, J. G., & Boehm-Davis, D. A. (2008). The effect of interruption duration and demand on resuming
  suspended goals. *Journal of Experimental Psychology: Applied, 14*(4), 299–313. https://doi.org/10.1037/a0014402
- **R16** Mark, G., Gudith, D., & Klocke, U. (2008). The cost of interrupted work: More speed and stress. *Proceedings of CHI
  '08*, 107–110. https://doi.org/10.1145/1357054.1357072
- **R17** Leroy, S., & Glomb, T. M. (2018). Tasks interrupted: How anticipating time pressure on resumption of an interrupted task
  causes attention residue and low performance on interrupting tasks and how a "ready-to-resume" plan mitigates the effects.
  *Organization Science, 29*(3), 380–397. https://doi.org/10.1287/orsc.2017.1184
- **R18** van Zoonen, W., & Scharp, Y. S. (2025). Managing daily work intrusions: An intervention to reduce attention residue and
  exhaustion. *International Journal of Stress Management, 32*(4), 395–407. https://doi.org/10.1037/str0000362
- **R19** Masicampo, E. J., & Baumeister, R. F. (2011). Consider it done! Plan making can eliminate the cognitive effects of
  unfulfilled goals. *Journal of Personality and Social Psychology, 101*(4), 667–683. https://doi.org/10.1037/a0024192
- **R20** Buehler, R., Griffin, D., & Ross, M. (1994). Exploring the "planning fallacy": Why people underestimate their task
  completion times. *Journal of Personality and Social Psychology, 67*(3), 366–381. https://doi.org/10.1037/0022-3514.67.3.366
- **R21** Roy, M. M., Christenfeld, N. J. S., & McKenzie, C. R. M. (2005). Underestimating the duration of future events: Memory
  incorrectly used or memory bias? *Psychological Bulletin, 131*(5), 738–756. https://doi.org/10.1037/0033-2909.131.5.738
- **R22** Kim, S., Park, Y., & Niu, Q. (2017). Micro-break activities at work to recover from daily work demands. *Journal of
  Organizational Behavior, 38*(1), 28–44. https://doi.org/10.1002/job.2109
- **R23** Bennett, A. A., Gabriel, A. S., & Calderwood, C. (2020). Examining the interplay of micro-break durations and activities
  for employee recovery: A mixed-methods investigation. *Journal of Occupational Health Psychology, 25*(2), 126–142.
  https://doi.org/10.1037/ocp0000168
- **R24** Dunstan, D. W., Kingwell, B. A., Larsen, R., Healy, G. N., Cerin, E., Hamilton, M. T., Shaw, J. E., Bertovic, D. A., Zimmet, P. Z., Salmon, J., &
  Owen, N. (2012). Breaking up
  prolonged sitting reduces postprandial glucose and insulin responses. *Diabetes Care, 35*(5), 976–983.
  https://doi.org/10.2337/dc11-1931
- **R25** Lyubykh, Z., Gulseren, D., Premji, Z., Wingate, T. G., Deng, C., Bélanger, L. J., & Turner, N. (2022). Role of work
  breaks in well-being and performance: A systematic review and future research agenda. *Journal of Occupational Health
  Psychology, 27*(5), 470–487. https://doi.org/10.1037/ocp0000337
- **R26** Hunter, E. M., & Wu, C. (2016). Give me a better break: Choosing workday break activities to maximize resource
  recovery. *Journal of Applied Psychology, 101*(2), 302–311. https://doi.org/10.1037/apl0000045
