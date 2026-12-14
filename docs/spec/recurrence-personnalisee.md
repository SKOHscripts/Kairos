# Récurrence personnalisée : une seule règle pour les tâches et les créneaux

_Rôle : remplacer les deux listes fermées de règles (tâches et créneaux) par une seule règle « tous les N jours, semaines,
mois ou ans », avec le moment où naît l'occurrence suivante en choix séparé, une fin de série et un seul éditeur.
Fichiers couverts (prévus) : `core/model/RepeatRule.kt`, `core/engine/Recurrence.kt`, `core/team/TeamWork.kt`,
`data/.../KairosRepository.kt`, `ui/recurrence/RecurrencePicker.kt`, `ui/day/EditTaskDialog.kt`, `ui/day/Blocks.kt`.
Tests (prévus) : `RepeatRuleTest`, `RecurrenceTest`, `DifferentialTest`, `KairosRepositoryTest`, `TeamWorkTest`,
`RecurrencePickerUiTest`, `StringsParityTest`._

État : issue #335, version 4.8.0, livrée d'abord en **`4.8.0-beta.1`** (chantier risqué : il touche toutes les récurrences
existantes, `distribution.md` § Quel numéro donner à une version), **spécifiée le 2026-12-14, non implémentée**. Prolonge `recurrence.md`, dont les
décisions restent valables sauf celles que la § Décisions rouvre explicitement.

## 1. Besoin métier (cahier des charges)

### Objectif / problème

Les récurrences de Kairos sont deux listes fermées (`recurrence.md`) :

- **tâches** : quotidienne, jours ouvrés, hebdomadaire, mensuelle (recréées quand on coche « Fait ») et « le N du mois »
  (créée au calendrier chaque mois, faite ou non) ;
- **créneaux** : quotidien, jours ouvrés, hebdomadaire, « mensuel (le 15) », « mensuel (3e mardi) ».

Le propriétaire, en posant une récurrence un peu personnalisée (2026-12-14), a constaté que des cas courants sont
impossibles : toutes les 2 semaines, tous les X jours, toutes les X semaines. Les deux listes ne sont pas non plus
d'accord : « 3e mardi » n'existe que pour les créneaux. Enfin, « mensuelle » et « le N du mois » semblent redondantes :
les deux reviennent le même jour du mois. Ce qui les distingue vraiment est **quand** naît l'occurrence suivante (à la
coche ou au calendrier), et ce choix est caché dans le nom de la règle.

Le besoin : une règle unique, simple, qui couvre presque tous les cas, pour les tâches comme pour les créneaux.

### Comportement attendu (utilisateur)

#### La règle

Une récurrence se lit « tous les **N** **jours | semaines | mois | ans** », N de 1 à 99, avec selon l'unité :

- **Jours** : interrupteur « Jours ouvrés seulement ». Activé, les week-ends et les jours fériés des réglages ne comptent
  pas : « tous les 2 jours ouvrés » saute du vendredi au mardi. Désactivé, tous les jours comptent.
- **Semaines** : un ou plusieurs jours de la semaine, en puces (« L M M J V S D »), au moins un. Par défaut, le jour de
  la date de départ. « Toutes les 2 semaines, le mardi et le vendredi » donne les deux jours une semaine sur deux. Les
  fériés ne changent rien : on saute un jour avec « Seulement celle-ci » (créneaux) ou en décalant la tâche.
- **Mois** : « le N » (le jour du mois de la date de départ, ramené au dernier jour des mois courts : le 31 tombe le
  30 avril, le 28 ou le 29 février) ou « le Ne jour de semaine » (« 1er », « 2e », « 3e », « 4e » ou « dernier »
  mardi ; un 5e devient « dernier »), **pour les tâches comme pour les créneaux**.
- **Ans** : la même date chaque année (le 29 février tombe le 28 les années non bissextiles), ou le Ne jour de semaine
  du même mois (« le 2e dimanche de mai »).
- **Jour ouvré** (« le N » d'un mois ou d'un an) : interrupteur « Si c'est un week-end ou un férié, avancer au jour
  ouvré d'avant », activé par défaut. Le « Ne jour de semaine » ne recule jamais : la réunion du premier lundi reste au
  premier lundi, férié ou non.

#### Quand la suivante apparaît (tâches)

Choix à part, valable pour toutes les unités, sous le titre « La suivante apparaît » :

- **« Une fois celle-ci faite »** (par défaut) : cocher « Fait » crée la suivante, à la prochaine date de la règle
  après l'échéance (ou après aujourd'hui si la tâche est faite en retard : pas de rattrapage en rafale). Rien n'apparaît
  tant que la tâche n'est pas faite.
- **« À date fixe »** : chaque occurrence apparaît d'elle-même, faite ou non la précédente, au **début de sa période** :
  le jour même (jours), le lundi de sa semaine (semaines), le 1er du mois (mois, comme « le N du mois » aujourd'hui), le
  1er de son mois (ans). Une occurrence restée ouverte n'est jamais touchée.

Un créneau n'est jamais « fait » : il n'a pas ce choix, ses occurrences sont toujours calculées au calendrier, comme
aujourd'hui.

#### Fin de la série

« Se termine » : **« Jamais »** (par défaut), **« Le »** une date (la dernière occurrence possible, incluse) ou
**« Après »** N occurrences (de 1 à 999, la première comprise). Une série terminée ne crée plus rien ; ses occurrences
passées restent. Pour une tâche « une fois celle-ci faite », la N-ième occurrence cochée ne crée pas de suivante.

#### L'éditeur

- Le champ « Récurrence » de la fiche d'une tâche et du dialogue d'un créneau devient le même menu :
  « Aucune », « Tous les jours », « Tous les jours ouvrés », « Chaque semaine (le mardi) », « Chaque mois (le 15) »,
  « Chaque année (le 14 mars) », puis « Personnaliser… ». Les libellés entre parenthèses suivent la date de départ (date
  de l'échéance d'une tâche, sinon le jour affiché ; date du créneau).
- « Personnaliser… » ouvre le dialogue « Récurrence personnalisée » : « Tous les » + nombre + unité (segmenté
  « Jours », « Semaines », « Mois », « Ans »), puis les choix de l'unité ci-dessus, « La suivante apparaît » (tâches
  seulement), « Se termine », un **résumé** en une phrase qui se met à jour, « Annuler » et « OK ».
- Une règle personnalisée s'affiche dans le menu par son résumé : « Toutes les 2 semaines, le mardi et le vendredi,
  jusqu'au 30 juin », « Tous les 3 jours », « Chaque mois, le dernier vendredi, à date fixe, 12 fois ». Le badge de la
  ligne de tâche ou de créneau garde un mot court : « quotidien », « hebdo », « mensuel », « annuel ».
- À 360 dp, le dialogue tient sans défilement horizontal ; chaque contrôle a une cible de 48 dp ; chaque puce de jour a
  le nom du jour complet pour les lecteurs d'écran (« lundi, sélectionné »).

#### Ce qui ne change pas

- Toute règle existante garde **exactement** les mêmes occurrences (§ Correspondance des règles existantes), sans action
  de l'utilisateur.
- « Seulement celle-ci » / « Toutes les occurrences » des créneaux, les exceptions d'un jour, « Décaler », la série
  stable (`seriesId`), l'habitude, les sous-tâches recréées sous la mère, la suppression « Seulement ce mois » /
  « Arrêter la série » (qui devient « Seulement celle-ci » / « Arrêter la série » pour toute règle à date fixe).
- L'avis des occurrences sautées (`recurrence.md` § Mois sautés) vaut pour **toute** règle de tâche « à date fixe » : il
  dit « 3 occurrences ont été sautées : Arroser les plantes » ; au plus les douze dernières occurrences.

#### Rien ne casse (exigence du propriétaire, 2026-12-14)

La refonte touche toutes les récurrences de tous les utilisateurs : rien de ce qui existe ne doit changer de
comportement.

- Une série existante garde ses dates, son jour, son déclencheur, ses exceptions, son filigrane d'avis et son
  `seriesId`, sans que l'utilisateur ait rien à faire ni à revoir.
- Rien n'est réécrit à l'ouverture : une tâche ou un créneau n'est enregistré dans le nouveau codage que lorsqu'on
  choisit une règle qui n'a pas de code d'aujourd'hui.
- Ouvrir la fiche d'une tâche récurrente et l'enregistrer telle quelle ne change pas sa règle (ni son code, ni ses
  ancres : la fiche de l'occurrence du 28 février d'une mensuelle du 31 garde le 31).
- La version sort d'abord en beta, pour être essayée sur de vraies séries avant la finale.

#### Correspondance des règles existantes

| Règle d'aujourd'hui | Règle unique |
|---|---|
| Tâche « quotidienne » | tous les 1 jours, une fois faite |
| Tâche « jours ouvrés » | tous les 1 jours, jours ouvrés seulement, une fois faite |
| Tâche « hebdomadaire » (ancre `recurrenceDayOfWeek`) | toutes les 1 semaines, ce jour, une fois faite |
| Tâche « mensuelle » (ancre `recurrenceDayOfMonth`) | tous les 1 mois, le N, sans recul au jour ouvré, une fois faite |
| Tâche « le N du mois » | tous les 1 mois, le N, recul au jour ouvré, à date fixe |
| Créneau « quotidien » | tous les 1 jours |
| Créneau « jours ouvrés » | tous les 1 jours, jours ouvrés seulement |
| Créneau « hebdomadaire » | toutes les 1 semaines, jour de l'origine |
| Créneau « mensuel (le 15) » | tous les 1 mois, le N de l'origine, recul au jour ouvré (le mois de l'origine garde l'origine) |
| Créneau « mensuel (3e mardi) » | tous les 1 mois, Ne jour de semaine de l'origine |

### Critères de succès

- Chaque règle existante, relue comme règle unique, donne les mêmes occurrences que l'ancien calcul sur le jeu
  calendaire : `DifferentialTest.calendar_matches_golden` inchangé, et un test de propriété qui compare l'ancien et le
  nouveau calcul pour les dix lignes du tableau, sur trois ans de dates de départ (fériés compris)
  (`RecurrenceTest.legacy_rules_keep_their_occurrences`).
- Toutes les 2 semaines le mardi et le vendredi, tous les 3 jours, tous les 2 jours ouvrés (vendredi → mardi, férié
  sauté), le dernier vendredi du mois, le 31 de chaque mois (30 avril, 28/29 février), le 29 février de chaque année, le
  2e dimanche de mai, fin à une date et après N fois (`RecurrenceTest`).
- Une tâche « à date fixe » de chaque unité apparaît au début de sa période, une seule fois, jamais avant sa date de
  départ, et l'avis des occurrences sautées la couvre (`RecurrenceTest`, `KairosRepositoryTest`).
- Une tâche « une fois faite » terminée en retard repart d'aujourd'hui ; la N-ième occurrence ne crée pas de suivante
  (`RecurrenceTest`, `KairosRepositoryTest`).
- Codage : aller-retour sans perte de toute règle ; une règle qui a un code d'aujourd'hui l'écrit tel quel (export
  identique à l'octet pour un utilisateur qui n'utilise que celles-là, `TeamIsolationTest.soloExportIsByteIdentical`
  inchangé) ; une règle illisible se lit « aucune » (`RepeatRuleTest`).
- La projection des séries d'équipe suit la même règle (`TeamWorkTest`).
- Éditeur : menu, dialogue, résumé, 48 dp, 360 dp sans débordement, noms accessibles des jours
  (`RecurrencePickerUiTest`) ; textes dans les six langues (`StringsParityTest`) ; captures `--self-test` regardées.
- **Non-régression** : l'ancien calcul (`nextDeadline`, `calendarOccurrences`, `occursOn` d'avant la refonte) est
  gardé tel quel dans les tests, comme oracle (`LegacyRecurrence` sous `core/src/commonTest`) ; le test de propriété
  ci-dessus compare les deux. Une base de 4.7 ouverte, puis exportée sans modification, donne un export identique à
  l'octet (`KairosRepositoryTest.aLegacyDatabaseExportsUnchanged`) ; enregistrer telle quelle la fiche d'une tâche de
  chaque règle d'aujourd'hui ne change ni son code ni ses ancres (`KairosRepositoryTest.savingALegacyRuleAsIsKeepsIt`) ;
  les tests de `recurrence.md` (`RecurrenceTest`, `CalendarSeriesTest`, `SkippedMonthsUiTest`, `CalendarSeriesUiTest`,
  `BlockOccurrenceUiTest`, `TeamWorkTest`) passent sans être modifiés, sauf leurs libellés d'interface.
- **Une carte à part pour la version** (propriétaire, 2026-12-14) : carte `recurrence_custom` du catalogue,
  `since = "4.8.0"`, chapitre Organiser, qui dit **toutes** les nouveautés en une fois, puisqu'elles concernent tout
  le monde : tous les N jours, semaines, mois ou ans ; plusieurs jours de la semaine ; le Ne jour de semaine pour les
  tâches ; l'annuel ; la fin de série ; le choix « Une fois celle-ci faite » / « À date fixe » ; un seul éditeur pour
  les tâches et les créneaux ; les séries existantes inchangées. Elle s'affiche dans « Nouveau dans cette version »
  (`FeatureCatalog.newIn`) dès la beta ; la carte « Récurrence » existante (`card_recurrence_body`) est mise à jour
  pour décrire la règle unique. Puce et ligne de la page Fonctionnalités (`FeatureCatalogTest`), note de version
  Fastlane de la 4.8.0 (finale seulement).

### Hors périmètre / différé

- Plusieurs jours du mois (« le 1er et le 15 ») et plusieurs mois de l'année : deux séries le font. À rouvrir sur demande.
- Toutes les heures ou plusieurs fois par jour.
- Déplacer une occurrence de créneau à un autre jour (inchangé, `recurrence.md` § Décisions).
- Écrire les règles dans un calendrier en ligne (CalDAV, `taches-caldav.md`) : le codage choisi le prépare, sans le faire.
- Avis des occurrences sautées pour les séries d'équipe (inchangé).

## 2. Solution technique

### Modèle (`core/model/RepeatRule.kt`)

```kotlin
data class RepeatRule(
    val unit: RepeatUnit,                 // DAYS, WEEKS, MONTHS, YEARS
    val interval: Int = 1,                // 1..99
    val workdaysOnly: Boolean = false,    // DAYS : week-ends et fériés ne comptent pas
    val weekdays: Set<DayOfWeek> = emptySet(),   // WEEKS : vide = jour de la date de départ
    val monthly: MonthlyMode = DAY_OF_MONTH,     // MONTHS, YEARS : DAY_OF_MONTH ou WEEKDAY_RANK
    val dayOfMonth: Int? = null,          // ancre « le N » (1..31), null = jour de la date de départ
    val rank: Int? = null,                // ancre « Ne jour » (1..4, LAST = -1), null = celui de la date de départ
    val moveBackToWorkday: Boolean = true,// DAY_OF_MONTH : recul au jour ouvré précédent
    val trigger: Trigger = AFTER_DONE,    // tâches : AFTER_DONE ou FIXED_DATE ; créneaux : toujours FIXED_DATE
    val until: LocalDate? = null,
    val count: Int? = null,               // 1..999, exclusif avec until
)
```

- `RepeatRule.dates(start, from, to, holidays)` : les dates de la série dans `[from, to]`, en partant de `start` (date de
  départ, toujours la première), au plus `MAX_OCCURRENCES`. `nextAfter(start, base, holidays)` : la première date
  strictement après `base`. `periodStart(date)` : début de la période d'une date (§ Quand la suivante apparaît). Fonctions
  pures, sans horloge.
- Ancres : la règle porte ses ancres (`weekdays`, `dayOfMonth`, `rank`) ; les colonnes `recurrenceDayOfWeek` et
  `recurrenceDayOfMonth` ne sont plus lues que pour décoder les codes d'aujourd'hui.

### Codage (colonne `recurrence` de `task` et `time_block`, champ `recurrence` de l'export)

- **Codes d'aujourd'hui gardés** : une règle qui a un équivalent exact (§ Correspondance) s'écrit avec ce code (`daily`,
  `weekdays`, `weekly`, `monthly`, `monthly_on_day`, `monthly_day`, `monthly_weekday`) et ses colonnes d'ancre
  habituelles. Une base, un export ou un fichier de synchronisation qui n'utilise que ces règles reste identique à
  l'octet, et une version 4.7 les lit comme avant.
- **Sinon, `rrule:` + sous-ensemble RFC 5545** : `rrule:FREQ=WEEKLY;INTERVAL=2;BYDAY=TU,FR;UNTIL=20270630`. Parties
  écrites : `FREQ` (`DAILY`, `WEEKLY`, `MONTHLY`, `YEARLY`), `INTERVAL` (omis à 1), `BYDAY` (jours, ou rang `3TU`,
  `-1FR`), `BYMONTHDAY` (un seul N), `BYMONTH` (ans), `UNTIL` (date), `COUNT`, plus deux parties propres à Kairos,
  `X-KAIROS-WORKDAYS=ONLY|BACK|NONE` et `X-KAIROS-TRIGGER=DONE|DATE`, toujours écrites dans cet ordre. Kairos interprète
  `BYMONTHDAY=N` **borné à la fin du mois** (et non « mois sans ce jour sauté » comme la RFC) : c'est la règle de toute
  la récurrence de Kairos depuis #197.
- `RepeatRule.decode(code, dayOfWeek, dayOfMonth)` / `encode(): Encoded(code, dayOfWeek, dayOfMonth)` ; un code
  inconnu ou illisible se lit « aucune », comme aujourd'hui (`TaskRecurrence.fromCode`). Le lecteur RRULE de l'import
  iCalendar (`core/calendar/IcsRule.kt`) sert au découpage du texte ; le dépliage reste celui de `RepeatRule` (bornage au
  mois, jours ouvrés, recul).
- Pas de migration SQL : la colonne est déjà du texte, les nouvelles règles y tiennent.

### Calcul (`core/engine/Recurrence.kt`)

- `nextOccurrence` : pour une règle `AFTER_DONE`, `rule.nextAfter(start, max(échéance, aujourd'hui))` remplace
  `nextDeadline` ; `null` si la série est finie (`until` dépassé, ou `count` atteint, compté sur les tâches de même
  `seriesId`, faites, ouvertes ou archivées).
- `calendarOccurrences` : toute règle `FIXED_DATE` de premier niveau (aujourd'hui seulement `MONTHLY_ON_DAY`) ; la clé de
  période `recurrencePeriod` devient celle de l'unité : `AAAA-MM-JJ` (jours), `AAAA-Www` (semaine ISO), `AAAA-MM`
  (mois, valeur d'aujourd'hui inchangée), `AAAA` (ans). Une occurrence par date de la règle dont la période a commencé et
  qui n'est pas couverte ; jamais avant la date de départ ; recul au jour ouvré selon `moveBackToWorkday`.
- `occursOn` / `expandRecurringBlocks` (créneaux) : `rule.dates(origine, début, fin, fériés)` ; le mois de l'origine
  garde l'origine pour « le N » (décision de `recurrence.md` conservée).
- Avis des occurrences sautées (`skippedMonths` → `skippedOccurrences`) : mêmes règles, pour toute série `FIXED_DATE`,
  au plus douze occurrences ; la clé du filigrane (`jour|titre`) devient `période|titre` pour les nouvelles règles, et
  reste `jour|titre` pour « le N du mois » (filigranes existants gardés).
- `TeamWork.seriesDates` : `rule.dates` pour les deux déclencheurs.
- Les fichiers d'or (`calendar.json`) ne passent pas de fériés et restent identiques.

### Interface (`ui/recurrence/RecurrencePicker.kt`)

- `RecurrenceField(rule, start, forTask, onChange)` : menu déroulant (`ExposedDropdownMenu`) des préréglages et de
  « Personnaliser… », partagé par `EditTaskDialog` (remplace le menu et le champ « jour du mois ») et `BlockDialog`.
- `CustomRecurrenceDialog` : `KairosSegmentedRow` de l'unité, champ numérique (1–99), `FilterChip` des jours (au moins
  un sélectionné : la dernière puce ne se désélectionne pas), `RadioButton` « le N » / « le Ne jour », `KairosSwitch`
  jours ouvrés et recul, `KairosSegmentedRow` « Une fois celle-ci faite » / « À date fixe », « Se termine » en
  `RadioButton` + `DatePicker` / champ numérique, résumé `recurrenceSummary(rule, start)`.
- `recurrenceSummary` et `recurrenceBadge` dans les six langues, pluriels par `pluralStringResource` ; ordinaux par
  `rankLabel` (déjà là pour les créneaux mensuels).
- Design system : aucune couleur nouvelle, rôles de `MaterialTheme.colorScheme`, enveloppes `Kairos*` (style Cadran).

### Décisions et pièges tracés

- **Une règle, un déclencheur séparé** (propriétaire, 2026-12-14) : « mensuelle » et « le N du mois » deviennent la même
  règle avec deux déclencheurs, et le choix vaut pour toutes les unités. Écartés : tout à date fixe (une tâche
  quotidienne non faite empilerait les occurrences) ; tout à la coche (la note de frais du 23 ne reviendrait plus seule).
- **Tâches et créneaux partagent le modèle et l'éditeur** (propriétaire, 2026-12-14) : « 3e mardi » et « annuel »
  arrivent ainsi pour les deux. Écarté : refaire les tâches seulement (deux éditeurs à tenir d'accord).
- **Périmètre** (propriétaire, 2026-12-14) : plusieurs jours de semaine, annuel, fin de série, « Ne jour de semaine »
  partout.
- **Codes d'aujourd'hui gardés quand ils suffisent** : export et synchronisation inchangés pour qui n'utilise pas les
  nouvelles règles ; un appareil en 4.7 lit une règle nouvelle comme « aucune », comme une 3.7 lisait « mensuel (le 15) »
  (précédent de la 3.8.0, `export-import.md` § Créneaux). La version reste donc une **mineure**, `formatVersion`
  inchangé. Écartés : réécrire toutes les règles en `rrule:` (chaque export changerait, et une 4.7 perdrait aussi les
  règles simples) ; monter `formatVersion` et sortir une 5.0.0 (une version 4.7 cesserait de fusionner tout le fichier
  pour une poignée de règles nouvelles). Prix : sur un second appareil resté en 4.7, une tâche à règle nouvelle n'est
  pas récurrente, et la modifier là-bas peut effacer sa règle à la fusion suivante. La note de version de la 4.8.0 le dit
  (« mettez à jour tous vos appareils »).
- **Syntaxe RRULE** plutôt qu'un JSON maison : un standard lisible, déjà lu par l'import iCalendar, et prêt pour CalDAV
  (#325). Les deux écarts (bornage au mois, parties `X-KAIROS-*`) sont écrits dans la règle, jamais implicites, pour
  qu'une future écriture CalDAV sache les traduire.
- **Début de période pour « à date fixe »** : généralise ce que fait « le N du mois » (visible dès le 1er) ; pour un an,
  le 1er de son mois (un an d'avance serait du bruit). Écarté : apparaître le jour même pour toutes les unités (la note
  de frais du 23 ne se verrait plus dans le mois).
- **Recul au jour ouvré activé par défaut** pour « le N » : c'est le comportement de « le N du mois » et des créneaux
  mensuels ; la tâche « mensuelle » d'aujourd'hui, qui ne reculait pas, est migrée avec l'interrupteur désactivé.
- **Les semaines ignorent les fériés** : décision de `recurrence.md` (« quotidien et hebdomadaire ignorent les fériés »)
  conservée ; les jours ouvrés passent par l'unité jours.
- **Beta d'abord** (propriétaire, 2026-12-14) : refonte d'un comportement central et nouveau codage, le cas que
  `distribution.md` réserve aux betas. `main` porte `4.8.0-beta.1` dès l'ouverture de la 4.8 (PR #334, 2026-12-14) ; le tag de la beta attend que la refonte
  soit fusionnée.
- **Ancien calcul gardé comme oracle de test** plutôt que supprimé sans trace : la seule preuve que « rien ne casse »
  est de comparer, date par date, l'ancien et le nouveau calcul. Il vit dans les tests, jamais dans le code livré.
- **Carte à part** plutôt que seulement la carte « Récurrence » mise à jour : « Nouveau dans cette version » ne montre
  que les cartes de la version, et une mise à jour de carte ancienne n'y apparaîtrait pas.
- **« Après N fois » compte la série** (`seriesId`) et non les occurrences cochées : une occurrence supprimée ou
  archivée compte, pour que la fin ne recule pas quand on fait le ménage.

### Impacts sur les specs existantes (à reporter à l'implémentation)

- `recurrence.md` : les règles et l'éditeur renvoient ici ; « créneau annuel » sort du hors-périmètre ; § Mois sautés
  généralisé aux occurrences sautées ; suppression « Seulement ce mois » → « Seulement celle-ci ».
- `modele-donnees.md` : valeurs `rrule:` de `recurrence`, rôle des colonnes d'ancre.
- `export-import.md` et `synchronisation.md` : codes `rrule:`, clés de période de `recurrencePeriod` et `uid` déterministes
  `cal:<série>:<période>`, compatibilité avec une 4.7.
- `equipe.md` / `equipe-backlog-suivi.md` : projection des séries par la règle unique.
- `fiche-tache.md`, `vue-jour.md` : champ « Récurrence » et dialogue « Récurrence personnalisée ».
- `habitudes.md`, `conseils.md` (`tip_recurrence_body`), `visite-guidee.md` (`card_recurrence_body`), `i18n.md`,
  `accessibilite.md`, `liste-fonctionnalites.md` et `site/pages/{fr,en}/features.md` : carte, textes et page.
