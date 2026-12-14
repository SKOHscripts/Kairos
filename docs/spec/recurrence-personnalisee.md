# Récurrence personnalisée : une seule règle pour les tâches et les créneaux

_Rôle : ajouter aux deux listes fermées de règles (tâches et créneaux) une règle « tous les N jours, semaines, mois ou
ans », avec le moment où naît l'occurrence suivante en choix séparé, une fin de série, un seul menu et un seul éditeur, sans
rien changer aux règles existantes.
Fichiers couverts : `core/model/RepeatRule.kt`, `core/model/RecurrencePreset.kt`, `core/model/Task.kt` et `core/model/TimeBlock.kt` (entrée `CUSTOM`, champ
`recurrenceRule`), `core/engine/Recurrence.kt`, `core/team/TeamWork.kt`, `core/sync/SyncRecords.kt`,
`core/sync/SyncReconcile.kt`, `data/.../KairosRepository.kt`, `data/.../ExportCodec.kt`, `data/.../Mappers.kt`,
`ui/recurrence/RecurrencePicker.kt`, `ui/day/EditTaskDialog.kt`, `ui/day/Blocks.kt`, `ui/day/DayScreen.kt`,
`ui/day/Dates.kt` (`monthName`, `dayMonthLong`), `ui/guide/FirstTaskCoach.kt` (`RecurrencePreview`), `ui/guide/FeatureCatalog.kt`.
Tests : `core/.../model/RepeatRuleTest.kt`, `core/.../model/RecurrencePresetTest.kt`, `core/.../engine/CustomRecurrenceTest.kt`, `core/.../sync/SyncRecordsTest.kt`,
`data/.../CustomRecurrenceRepositoryTest.kt`, `desktopApp/.../RecurrencePickerUiTest.kt`, `RecurrenceCoachUiTest`, `FeatureCatalogTest`,
`StringsParityTest`._

État : issue #335, version 4.8.0, livrée d'abord en **`4.8.0-beta.1`** (chantier risqué : il touche toutes les récurrences,
`distribution.md` § Quel numéro donner à une version), **spécifiée et implémentée le 2026-12-14**. Prolonge `recurrence.md`,
dont toutes les règles et décisions restent valables pour les règles à code (§ Rien ne casse) ; cette spec décrit seule les
règles personnalisées, leur stockage, leur export et leur synchronisation compris.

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

Une règle personnalisée se lit « tous les **N** **jours | semaines | mois | ans** », N de 1 à 99, avec selon l'unité :

- **Jours** : interrupteur « Jours ouvrés seulement ». Activé, les week-ends et les jours fériés des réglages ne comptent
  pas : « tous les 2 jours ouvrés » saute du vendredi au mardi, la grille partant du premier jour ouvré à partir de la date
  de départ. Désactivé, tous les jours comptent.
- **Semaines** : un ou plusieurs jours de la semaine, en puces, au moins un (la dernière puce cochée ne se décoche pas).
  Par défaut, le jour de la date de départ. « Toutes les 2 semaines, le mardi et le vendredi » donne les deux jours une
  semaine sur deux, les semaines comptées à partir de celle de la date de départ. Les fériés ne changent rien.
- **Mois** : « le N » (ramené au dernier jour des mois courts : le 31 tombe le 30 avril, le 28 ou le 29 février) ou « le Ne
  jour de semaine » (« 1er », « 2e », « 3e », « 4e » ou « dernier » mardi), **pour les tâches comme pour les créneaux**.
  Les ancres proposées sont celles de la date de départ.
- **Ans** : la même date chaque année (le 29 février tombe le 28 les années non bissextiles), ou le Ne jour de semaine
  du même mois (« le 2e dimanche, en mai »).
- **Jour ouvré** (« le N » d'un mois ou d'un an) : interrupteur « Si c'est un week-end ou un férié, avancer au jour ouvré
  d'avant », activé par défaut. Le « Ne jour de semaine » ne recule jamais. La période de la date de départ garde la date de
  départ : elle ne recule pas avant elle.

La **date de départ** d'une tâche est son échéance, sinon sa date programmée, sinon le jour affiché ; c'est toujours la
première date possible de la série. Celle d'un créneau est son jour.

#### Quand la suivante apparaît (tâches)

Choix à part, valable pour toutes les unités, sous le titre « La suivante apparaît » :

- **« Une fois celle-ci faite »** (par défaut) : cocher « Fait » crée la suivante, à la première date de la règle après
  l'échéance, ou après aujourd'hui si la tâche est faite en retard (pas de rattrapage en rafale, et la grille ne dérive pas :
  faite en retard, une tâche « toutes les 2 semaines le mardi » revient encore un mardi de la grille). Rien n'apparaît tant
  que la tâche n'est pas faite.
- **« À date fixe »** : chaque occurrence apparaît d'elle-même, faite ou non la précédente, au **début de sa période** : le
  jour même (jours), le lundi de sa semaine (semaines), le 1er de son mois (mois et ans). Elle n'apparaît plus une fois sa
  période finie : une occurrence manquée (Kairos pas ouvert de toute sa période) n'est pas recréée après coup. Une
  occurrence restée ouverte n'est jamais touchée. Cocher « Fait » ne crée rien.

Un créneau n'est jamais « fait » : il n'a pas ce choix, ses occurrences sont toujours calculées au calendrier.

#### Fin de la série

« Se termine » : **« Jamais »** (par défaut), **« À une date »** (la dernière occurrence possible, incluse ; proposée à six
mois de la date de départ) ou **« Après un nombre de fois »** (de 1 à 999, la première comprise ; 10 proposé). Une série
terminée ne crée plus rien ; ses occurrences passées restent. Pour une tâche « une fois celle-ci faite », le nombre compte
les tâches de la série (§ Décisions) : la N-ième ne crée pas de suivante. Pour une série « à date fixe » et pour un créneau,
il compte les dates de la règle depuis la date de départ.

#### L'éditeur

- Le champ « Récurrence » de la fiche d'une tâche (section « Dates et temps ») et du dialogue d'un créneau est **le même
  menu** (propriétaire, 2026-12-14) : « Aucune », « Tous les jours », « Tous les jours ouvrés », « Chaque semaine (le
  mardi) », « Chaque mois (le 15) », « Chaque année (le 14 mars) », puis, sous un trait, **« Personnaliser… »**, qui ouvre
  le dialogue « Récurrence personnalisée ». Les mots entre parenthèses suivent la date de départ : l'échéance saisie
  d'une tâche, sinon sa date programmée, sinon le jour affiché ; la date d'un créneau.
- Ce que chaque entrée enregistre : pour une tâche, « Tous les jours », « Tous les jours ouvrés » et « Chaque semaine »
  sont les règles à code « quotidienne », « jours ouvrés » et « hebdomadaire » (la suivante apparaît une fois celle-ci
  faite) ; **« Chaque mois (le 15) » est « le N du mois »** (à date fixe, reculée au jour ouvré d'avant ; propriétaire,
  2026-12-14), N étant le jour de la date de départ au moment du choix ; « Chaque année (le 14 mars) » est une règle
  personnalisée annuelle, à date fixe, reculée au jour ouvré d'avant. Pour un créneau : « quotidien », « jours ouvrés »,
  « hebdomadaire (même jour) », « mensuel (le 15) » et une règle personnalisée annuelle.
- Le champ montre l'entrée du menu quand la règle de la tâche ou du créneau est exactement celle-là pour sa date de départ ;
  sinon, le résumé de la règle, avec une majuscule : ainsi les séries d'avant la 4.8 que le menu ne propose plus
  (« mensuelle » une fois faite, « mensuel (3e mardi) », « le 31 du mois » d'une occurrence du 30 avril) se lisent sans
  changer, et « Personnaliser… » les retrouve. Le champ « jour du mois » de « le … du mois » disparaît de la fiche.
- Le dialogue : « Répéter tous les » (nombre, 1 à 99) et l'unité (menu « Jours », « Semaines », « Mois », « Ans ») ; puis
  les choix de l'unité ci-dessus (interrupteur, puces des jours, deux boutons radio « le 15 » / « le 3e mardi » et
  l'interrupteur du jour ouvré) ; « La suivante apparaît » (tâches seulement, deux boutons radio) ; « Se termine » (trois
  boutons radio, puis la date ou le nombre) ; un **résumé** en une phrase qui suit les choix ; « Annuler » et « OK »
  (grisé tant qu'un nombre ou une date est invalide). Il s'ouvre sur la règle actuelle : la règle personnalisée, ou
  l'équivalent de la règle à code choisie, sinon « chaque semaine » le jour de la date de départ.
- « OK » sur une règle qui a un équivalent exact parmi les règles à code (« tous les 1 jours », ou « chaque mois, le 15,
  une fois faite », par exemple) enregistre ce code : la tâche ou le créneau garde une règle à code. Sinon la règle est
  personnalisée et le champ montre son résumé : « Toutes les 2 semaines, le mardi et le vendredi », « Tous les 3 jours »,
  « Chaque mois, le dernier vendredi, 12 fois », « Chaque année, le 14 mars, ou le jour ouvré d'avant,
  jusqu'au 30 juin 2027 ».
- Le résumé d'une règle de tâche dit son déclencheur quand ce n'est pas celui que le menu donne à son unité : « à date
  fixe » pour les jours et les semaines, « une fois celle-ci faite » pour les mois et les ans.
- La ligne d'un créneau garde un badge court, celui de l'unité de sa règle personnalisée : « quotidien » (« jours ouvrés »
  si les jours ouvrés seulement), « hebdomadaire », « mensuel », « annuel ». Une ligne de tâche garde l'icône de répétition.
- À 360 dp, le dialogue tient dans la fenêtre ; chaque contrôle se touche sur 48 dp ; chaque puce de jour a le nom du jour
  complet pour les lecteurs d'écran.

#### Supprimer une occurrence « à date fixe »

Supprimer une tâche d'une série personnalisée « à date fixe » demande « Seulement celle-ci » ou « Arrêter la série »,
comme « Seulement ce mois » / « Arrêter la série » d'une série « le N du mois » (`recurrence.md`, issue #282, inchangé) :
« Seulement celle-ci » la supprime et elle ne revient pas ; « Arrêter la série » la supprime et retire la règle des autres
tâches de la série, qui restent dans l'historique.

#### Rien ne casse (exigence du propriétaire, 2026-12-14)

La refonte touche toutes les récurrences de tous les utilisateurs : rien de ce qui existe ne doit changer de
comportement.

- Une règle à code (les dix règles d'aujourd'hui) garde **son code, ses ancres et son calcul**, inchangés : les règles
  personnalisées passent par un chemin à part, sans toucher le leur.
- Rien n'est réécrit à l'ouverture : une tâche ou un créneau n'est enregistré dans le nouveau codage que lorsqu'on
  choisit une règle personnalisée qui n'a pas de code.
- Ouvrir la fiche d'une tâche récurrente et l'enregistrer telle quelle ne change pas sa règle (ni son code, ni ses
  ancres : la fiche de l'occurrence du 28 février d'une mensuelle du 31 garde le 31).
- Une base, un export ou une synchronisation qui n'utilise que des règles à code reste identique.
- La version sort d'abord en beta, pour être essayée sur de vraies séries avant la finale.

#### Correspondance des règles à code

Chaque règle à code a une règle personnalisée équivalente, qui donne exactement les mêmes dates (prouvé par les tests,
§ Critères) : c'est elle que le dialogue montre en s'ouvrant, et c'est elle qu'il reconnaît pour garder le code.

| Règle à code | Règle personnalisée équivalente |
|---|---|
| Tâche « quotidienne » | tous les 1 jours, une fois faite |
| Tâche « jours ouvrés » | tous les 1 jours, jours ouvrés seulement, une fois faite |
| Tâche « hebdomadaire » (ancre : jour de l'échéance) | toutes les 1 semaines, ce jour, une fois faite |
| Tâche « mensuelle » (ancre : jour de l'échéance) | tous les 1 mois, le N, sans recul au jour ouvré, une fois faite |
| Tâche « le N du mois » | tous les 1 mois, le N, recul au jour ouvré, à date fixe |
| Créneau « quotidien » | tous les 1 jours |
| Créneau « jours ouvrés » | tous les 1 jours, jours ouvrés seulement |
| Créneau « hebdomadaire » | toutes les 1 semaines, jour de l'origine |
| Créneau « mensuel (le 15) » | tous les 1 mois, le N de l'origine, recul au jour ouvré (le mois de l'origine garde l'origine) |
| Créneau « mensuel (3e mardi) » | tous les 1 mois, Ne jour de semaine de l'origine |

Une tâche hebdomadaire ou mensuelle sans échéance n'a pas d'ancre : une règle choisie sans échéance n'est donc reconnue
comme « hebdomadaire » ou « mensuelle » que si la tâche a une échéance ; sinon elle reste personnalisée.

### Critères de succès

- **Équivalence** : pour chaque règle à code, sa règle personnalisée équivalente donne les mêmes dates que le calcul à code
  (`Recurrence.nextDeadline`, `calendarDeadline`, `expandRecurringBlocks`), pour toute date de départ de 2026 à 2028 (tâches)
  ou une origine tous les cinq jours de 2026 à 2027 sur 400 jours (créneaux), fériés compris (`RepeatRuleTest`).
- Toutes les 2 semaines le mardi et le vendredi, tous les 3 jours, tous les 2 jours ouvrés (l'Ascension sautée), le
  dernier vendredi du mois, le 31 de chaque mois (30 avril, 28/29 février, recul au jour ouvré), le 29 février de chaque
  année, le 2e dimanche de mai, tous les 2 ans, fin à une date et après N fois (`RepeatRuleTest`).
- Codage : aller-retour sans perte ; texte illisible lu « aucune » ; codes d'aujourd'hui inchangés ; règle à code
  reconnue avec son ancre, ancres d'une autre unité reprises de la date de départ (`RepeatRuleTest`, `SyncRecordsTest`).
- Une tâche « une fois faite » suit la grille, repart d'aujourd'hui si elle est faite en retard, s'arrête au compte ou à la
  date ; une tâche « à date fixe » ne revient jamais à la coche, apparaît une seule fois par période, ne revient pas après
  « Seulement celle-ci » ; un créneau personnalisé suit sa règle et ses exceptions ; les séries à code voisines ne bougent
  pas ; la charge de l'équipe projette les dates de la règle (`CustomRecurrenceTest`).
- Dépôt : une base de règles à code s'exporte à l'identique et se relit sans changement ; une fiche à code enregistrée
  telle quelle garde sa règle ; une règle personnalisée s'enregistre avec sa date de départ et fait l'aller-retour de
  l'export ; une règle illisible s'enregistre « aucune » ; une tâche « à date fixe » devient sa première occurrence, puis
  « Seulement celle-ci » tient ; passer de « le N du mois » à une règle personnalisée remet la clé de période ; un créneau
  personnalisé s'enregistre et s'exporte (`CustomRecurrenceRepositoryTest`).
- Menu : chaque entrée enregistre la règle dite (« Chaque mois (le 15) » = « le N du mois » du jour de départ,
  « Chaque année » = règle annuelle à date fixe) ; une règle se reconnaît comme entrée seulement pour sa date de départ ;
  l'aperçu donne la prochaine date de chaque entrée (`RecurrencePresetTest`).
- Éditeur : entrées du menu suivant la date de départ, « Chaque mois (le 15) » enregistré en « le N du mois »,
  « Chaque année » en règle personnalisée, série d'avant la 4.8 hors menu lue par son résumé, « Personnaliser… », résumé,
  enregistrement d'une règle personnalisée, règle à code reconnue ; créneau annuel ; 360 dp et 48 dp
  (`RecurrencePickerUiTest`) ; textes dans les six langues (`StringsParityTest`).
- Les tests de `recurrence.md` (`RecurrenceTest`, `DifferentialTest`, `CalendarSeriesTest`, `SkippedMonthsUiTest`,
  `CalendarSeriesUiTest`, `BlockOccurrenceUiTest`, `TeamWorkTest`) passent sans être modifiés ; l'accompagnement de la
  première tâche récurrente suit le nouveau menu (`premiere-tache.md`, `RecurrenceCoachUiTest`, `RecurrencePreviewTest`).
- **Une carte à part pour la version** (propriétaire, 2026-12-14) : carte `recurrence_custom` du catalogue,
  `since = "4.8.0"`, chapitre Organiser, qui dit toutes les nouveautés en une fois (tous les N jours, semaines, mois ou ans ;
  plusieurs jours de la semaine ; le Ne jour de semaine ; l'annuel ; la fin ; « une fois celle-ci faite » / « à date
  fixe » ; tâches et créneaux ; séries existantes inchangées). Elle s'affiche dans « Nouveau dans cette version » dès la
  beta ; la carte « Récurrence » (`card_recurrence_body`) dit en une phrase ce que couvre « Personnaliser… ». Puce et ligne
  « Custom recurrence » / « Récurrence personnalisée » de la page Fonctionnalités (`FeatureCatalogTest`). Note de version
  Fastlane de la 4.8.0 : à la finale seulement.

### Hors périmètre / différé

- **Moteur unique** (propriétaire, 2026-12-14, issue #337, PR suivante) : toutes les règles, à code ou personnalisées,
  calculées par `RepeatRule`, le calcul à code gardé comme oracle des tests seulement ; une série existante lue comme sa
  règle personnalisée et réécrite en `rrule:` seulement quand on la modifie ; l'export et la synchronisation écrivent
  encore le code d'avant la 4.8 quand la règle en a un, pour qu'un appareil en 4.7 la lise. D'ici là, la décision « Les
  règles à code gardent leur calcul » (§ Décisions) vaut.
- **Avis des occurrences sautées** (`recurrence.md` § Avis des mois sautés) pour les règles personnalisées « à date fixe » :
  il reste propre aux séries « le N du mois ». Une occurrence personnalisée manquée n'est ni recréée ni signalée.
- **Habitude** : une règle personnalisée n'est pas éligible (`Habits.ELIGIBLE_RULES` inchangé, `habitudes.md`).
- Plusieurs jours du mois (« le 1er et le 15 ») et plusieurs mois de l'année : deux séries le font.
- Toutes les heures ou plusieurs fois par jour.
- Déplacer une occurrence de créneau à un autre jour (inchangé, `recurrence.md` § Décisions).
- Écrire les règles dans un calendrier en ligne (CalDAV, `taches-caldav.md`) : le codage choisi le prépare, sans le faire.
- Réécrire `recurrence.md`, `modele-donnees.md`, `export-import.md` et `synchronisation.md` au format commun avec les
  règles personnalisées : ce qu'elles disent reste vrai pour les règles à code, et cette spec décrit seule le reste. Seule
  exception : le « créneau annuel » que `recurrence.md` met hors périmètre existe désormais, comme règle personnalisée.

## 2. Solution technique

### Modèle (`core/model/RepeatRule.kt`)

```kotlin
data class RepeatRule(
    val unit: RepeatUnit,                    // DAYS, WEEKS, MONTHS, YEARS
    val interval: Int = 1,                   // 1..99
    val workdaysOnly: Boolean = false,       // DAYS : week-ends et fériés ne comptent pas
    val weekdays: Set<Int> = emptySet(),     // WEEKS : 0 = lundi ; vide = jour de l'origine
    val byRank: Boolean = false,             // MONTHS, YEARS : « le Ne jour de semaine » plutôt que « le N »
    val dayOfMonth: Int = 1,                 // « le N » (1..31, borné à la fin du mois)
    val rank: Int = 1,                       // 1..4, ou Recurrence.LAST_RANK (dernier)
    val rankWeekday: Int = 0,                // jour du rang (0 = lundi)
    val month: Int = 1,                      // YEARS : mois (1..12)
    val moveBack: Boolean = true,            // « le N » : recul au jour ouvré précédent
    val trigger: RepeatTrigger = AFTER_DONE, // AFTER_DONE ou FIXED_DATE (un créneau est toujours FIXED_DATE)
    val start: LocalDate? = null,            // date de départ d'une tâche ; un créneau part de son jour
    val until: LocalDate? = null,            // dernière date possible, incluse
    val count: Int? = null,                  // 1..999, exclusif avec until
)
```

- `occurrences(origin, from, holidays)` : les occurrences (`RepeatOccurrence(nominal, date)` : la date que la règle désigne
  et celle où elle tombe après le recul) à partir de `from`, en partant de `origin`. Seules comptent les dates nominales
  ≥ `origin` ; `count` est compté depuis l'origine, puis `until`, puis la date ≥ `from` ; au plus `MAX_OCCURRENCES` (5 000).
  Jours : pas de `interval` jours depuis l'origine (jours ouvrés : `Workdays.addBusinessDays` depuis le premier jour ouvré) ;
  semaines : les jours choisis des semaines de rang multiple de `interval` depuis celle de l'origine ; mois et ans : pas de
  `interval` mois (12 × `interval` pour les ans, à partir du mois `month` de l'année de l'origine), jour borné à la fin du
  mois, recul au jour ouvré sauf pour la date de départ elle-même et pour le rang.
- `dates(origin, from, to, holidays)` (créneaux, avec une marge de 14 jours pour le recul), `nextAfter(origin, base,
  holidays)` (première date strictement après `base`), `periodStart(nominal)` / `periodEnd(nominal)` (le jour ; la semaine
  depuis le lundi ; le mois). Fonctions pures, sans horloge.
- Éditeur : `normalized(anchor)` (bornes, au moins un jour de semaine), `anchoredAt(anchor)` (ancres des autres unités
  reprises de la date de départ), `canonical()` (la règle sans ce que son unité n'utilise ni sa date de départ : deux règles
  qui donnent les mêmes dates ont la même forme), `from(unit, anchor, trigger)`, `ofTask(recurrence, dayOfMonth, start)` /
  `ofBlock(recurrence, origin)` (l'équivalent d'une règle à code, § Correspondance), `legacyTask(rule, deadline, today)` /
  `legacyBlock(rule, origin)` (le code d'une règle personnalisée qui en a un, par comparaison des formes canoniques ; sans
  échéance, « hebdomadaire » et « mensuelle » ne sont pas reconnues), `nthWeekday(year, month, weekday, rank)`.
- `TaskRecurrence.CUSTOM` et `BlockRecurrence.CUSTOM` (code `rrule:`) : les règles personnalisées ; le texte est dans le
  nouveau champ `Task.recurrenceRule` / `TimeBlock.recurrenceRule` (vide pour une règle à code). `Task.recurrenceCode` /
  `TimeBlock.recurrenceCode` : la valeur stockée (le code, ou le texte) ; `withRecurrenceCode(code)` : l'inverse ;
  `repeatRule` : la règle lue, `null` pour une règle à code. `fromCode` rend `CUSTOM` pour un texte lisible, `NONE` pour un
  texte `rrule:` illisible.

### Entrées du menu (`core/model/RecurrencePreset.kt`)

- `RecurrencePreset` : `NONE`, `DAILY`, `WORKDAYS`, `WEEKLY`, `MONTHLY`, `YEARLY`. `forTask(start)` rend la règle de tâche
  d'une entrée (`TaskRepeat(recurrence, dayOfMonth, rule)` : `MONTHLY` = `MONTHLY_ON_DAY` du jour de `start`, `YEARLY` =
  `CUSTOM` annuelle à date fixe partie de `start`) ; `forBlock(origin)` celle d'un créneau (`MONTHLY_DAY`, `YEARLY` =
  `CUSTOM`). `ofTask(recurrence, dayOfMonth, rule, start)` / `ofBlock(recurrence, rule, origin)` : l'entrée qui donne
  exactement cette règle à cette date (même code, même jour du mois, même règle `canonical`), sinon `null`.
- `RecurrencePreset.preview(base, holidays)` : la prochaine date de chaque entrée autre que « Aucune » après `base`
  (accompagnement de la première tâche récurrente, `premiere-tache.md`) : `Recurrence.nextDeadline` pour les jours, les
  jours ouvrés et la semaine ; `calendarDeadline` du mois suivant pour le mois ; l'occurrence de l'an suivant de la règle
  annuelle. Remplace `Recurrence.preview`.

### Codage (colonne `recurrence` de `task` et `time_block`, champ `recurrence` de l'export et de la synchronisation)

- **Codes d'aujourd'hui gardés** pour les règles à code, avec leurs colonnes d'ancre (`recurrenceDayOfWeek`,
  `recurrenceDayOfMonth`) : rien ne change pour elles.
- **Règle personnalisée : `rrule:` + sous-ensemble RFC 5545**, parties dans cet ordre : `FREQ` (`DAILY`, `WEEKLY`,
  `MONTHLY`, `YEARLY`), `INTERVAL` (omis à 1), `BYDAY` (jours `TU,FR` pour les semaines ; rang `3TU`, `-1FR` pour un mois ou
  un an), `BYMONTHDAY` (« le N »), `BYMONTH` (ans), `COUNT`, `UNTIL` (`AAAAMMJJ`), puis trois parties propres à Kairos :
  `X-KAIROS-FROM` (date de départ d'une tâche), `X-KAIROS-TRIGGER=DONE|DATE` (toujours écrite) et `X-KAIROS-WORKDAYS=ONLY`
  (jours ouvrés seulement) ou `BACK` (recul au jour ouvré de « le N ») ; absente, ni l'un ni l'autre. Exemple :
  `rrule:FREQ=WEEKLY;INTERVAL=2;BYDAY=TU,FR;X-KAIROS-FROM=20261204;X-KAIROS-TRIGGER=DONE`. Kairos lit `BYMONTHDAY=N`
  **borné à la fin du mois** (et non « mois sans ce jour sauté » comme la RFC), la règle de toute sa récurrence depuis #197.
- `RepeatRule.decode(code)` : une valeur hors bornes ou malformée rend `null` ; une partie inconnue est ignorée ; `encode()` ;
  `textOf(code)` : le texte s'il est lisible, vide sinon. La lecture de la base (`Mappers`), de l'export (`ExportCodec`) et de
  la synchronisation (`SyncRecords.buildTask` / `buildBlock`) pose `recurrenceRule = textOf(valeur)` ; leur écriture prend
  `recurrenceCode`. Un texte illisible se lit « aucune », comme un code inconnu aujourd'hui.
- Pas de migration SQL ni de `formatVersion` nouveau : la colonne est déjà du texte.

### Calcul (`core/engine/Recurrence.kt`, `core/team/TeamWork.kt`)

Les règles à code gardent leurs fonctions ; chaque fonction a une branche `CUSTOM` à part.

- `nextOccurrence` (coche « Fait ») → `nextCustomOccurrence`, pour `AFTER_DONE` seulement : origine = `start`, sinon
  l'échéance, sinon aujourd'hui ; rien si la série (`seriesId`, sinon l'identifiant) compte déjà `count` tâches ; sinon
  `nextAfter(origine, max(échéance, aujourd'hui))` sans le compte (`until` compris), copie de la tâche (règle et `seriesId`
  compris), pas de doublon (même titre, même règle, même échéance, à faire).
- `calendarOccurrences` (affichage de la vue Jour) ajoute `customCalendarOccurrences` : séries personnalisées `FIXED_DATE`
  de premier niveau (groupées par `seriesId`, sinon l'identifiant ; une série dont un membre a une mère est écartée, comme
  « le N du mois »). Pour chaque série, à partir de sa tâche la plus récente : les occurrences de la règle depuis 45 jours
  dont la période a commencé et n'est pas finie, non couvertes (la **clé de période** `recurrencePeriod` est la date
  nominale ISO, `AAAA-MM-JJ`) et postérieures au filigrane de la série (`Settings.recurrence.skipIgnored`, clé
  `customSeriesKey(série)` = `rule:<série>`). Les sous-tâches sont recréées sous la mère (`calendarSubtasks`), comme pour
  « le N du mois ».
- `firstCustomOccurrence(rule, origin, today, holidays)` : la première occurrence dont la période n'est pas finie.
- `calendarSeriesOf` : la série personnalisée d'une tâche (« Arrêter la série »).
- `expandRecurringBlocks` et `occursOn` (créneaux) : `rule.dates(jour du créneau, début, fin, fériés)`, exceptions
  appliquées comme pour les autres règles.
- `TeamWork.occurrences` (charge de l'équipe) : séries groupées par titre, `recurrenceCode` et assigné ; `seriesDates`
  projette les dates de la règle après l'occurrence à faire, pour les deux déclencheurs.
- `SyncReconcile.taskUid` : une occurrence personnalisée « à date fixe » a un `uid` déterministe `cal:`, comme une
  occurrence « le N du mois », pour que deux appareils qui la créent le même jour la fusionnent.

### Dépôt (`data/.../KairosRepository.kt`)

- `updateTask` : `TaskEdit.recurrenceRule` porte le texte ; une règle illisible enregistre « aucune » ; une règle sans
  `X-KAIROS-FROM` reçoit l'échéance, sinon le jour affiché (`customRuleText`). Passer d'une règle personnalisée à une autre
  règle, ou l'inverse, vide la clé de période. Une règle `FIXED_DATE` sans clé de période fait de la tâche sa première
  occurrence (échéance, date programmée si vide, clé). `keepUnchanged` (fiche ouverte pendant une fusion) compare aussi
  `recurrenceRule`.
- `skipCalendarMonth` (« Seulement celle-ci ») : pour une tâche personnalisée, supprime l'occurrence et pose le filigrane de
  la série à sa clé (la plus tardive des deux). `stopCalendarSeries` vide aussi `recurrenceRule` des autres membres.
- `BlockEdit.recurrenceRule` / `recurrenceCode` : création et modification d'un créneau personnalisé.

### Interface (`ui/recurrence/RecurrencePicker.kt`)

- `RecurrenceMenuField(text, label, start, onPick, onCustom)` : menu déroulant (`ExposedDropdownMenu`) des
  `RecurrencePreset` (libellés `recurrenceMenuLabel(preset, start)` : `rec_menu_*`, jour de semaine `Dates.weekdayName`,
  jour du mois `Dates.dayOfMonth`, date d'un an `Dates.dayMonthLong`), d'un trait et de « Personnaliser… » ; utilisé par
  `EditTaskDialog` et `BlockFields` (`Blocks.kt`). Le texte du champ : `recurrenceMenuLabel` de l'entrée reconnue
  (`RecurrencePreset.ofTask` / `ofBlock` à la date de départ), sinon `recurrenceSummary` avec une majuscule.
- `EditTaskDialog` : choisir une entrée pose `recurrence`, le jour du mois (« le N du mois ») et la règle personnalisée
  (« Chaque année ») de `RecurrencePreset.forTask(start)` ; le jour d'une règle à code est gardé tel quel tant qu'on ne
  choisit rien (§ Rien ne casse). `start` = échéance saisie, sinon date programmée, sinon le jour affiché. Le champ
  « jour du mois » et ses textes (`field_day_of_month_hint`, `field_day_invalid`) sont retirés.
- `CustomRecurrenceDialog(initial, start, forTask, today, onDismiss, onConfirm)` : `AlertDialog` défilant ; nombre et menu
  d'unité côte à côte ; `SwitchRow` (jours ouvrés, recul) ; `KairosFilterChip` des jours (abréviation affichée, nom complet
  en description) ; `RadioButton` sur des lignes de 48 dp (« le N » / rang, déclencheur, fin) ; `DateField` (date de fin) ou
  champ numérique (nombre de fois) ; résumé ; « OK » rend la règle bornée, sans date de départ. La fiche (et le dialogue
  d'un créneau) passe la règle par `legacyTask` / `legacyBlock` : un code s'il y en a un, sinon `CUSTOM` et le texte.
- `recurrenceSummary(rule, forTask, today)` : le résumé, en minuscules (le dialogue et le champ mettent une majuscule) ;
  jours de semaine reliés par « et », « le N » / « le Ne jour » / date d'un an (`Dates.dayMonthLong`) / « le Ne jour, en mai »
  (`Dates.monthName`), « ou le jour ouvré d'avant », le déclencheur d'une tâche quand il n'est pas celui du menu pour
  l'unité (« à date fixe » : jours et semaines ; « une fois celle-ci faite » : mois et ans), « jusqu'au … », « N fois » /
  « une seule fois ». Ordinaux : `rankLabel` (`Blocks.kt`).
- `DayScreen` : la confirmation de suppression d'une tâche personnalisée « à date fixe » passe `CalendarSeriesDelete` sans
  jour du mois (`delete_series_body_rule`, « Seulement celle-ci »).
- Textes `rec_*` (dont `rec_menu_*`), `block_badge_yearly`, `delete_series_body_rule`, `delete_series_one`, `card_recurrence_custom_*` dans les
  six langues ; aucune couleur nouvelle ; enveloppes `Kairos*`.

### Décisions et pièges tracés

- **Une règle, un déclencheur séparé** (propriétaire, 2026-12-14) : « mensuelle » et « le N du mois » sont la même règle
  avec deux déclencheurs (§ Correspondance), et le choix vaut pour toutes les unités. Écartés : tout à date fixe (une tâche
  quotidienne non faite empilerait les occurrences) ; tout à la coche (la note de frais du 23 ne reviendrait plus seule).
- **Tâches et créneaux partagent le modèle et l'éditeur** (propriétaire, 2026-12-14) : « 3e mardi » et « annuel »
  arrivent ainsi pour les deux. Écarté : refaire les tâches seulement (deux éditeurs à tenir d'accord).
- **Périmètre** (propriétaire, 2026-12-14) : plusieurs jours de semaine, annuel, fin de série, « Ne jour de semaine »
  partout.
- **Les règles à code gardent leur calcul**, plutôt que d'être recalculées par `RepeatRule` : « rien ne casse » se prouve
  au plus sûr quand le code des séries existantes ne change pas. Le calcul à code sert d'oracle aux tests d'équivalence
  (§ Critères), qui prouvent que la règle unique couvre aussi ces cas. Écarté : tout faire passer par `RepeatRule` et
  garder l'ancien calcul dans les tests seulement (plus simple à terme, mais chaque série existante changeait de code).
- **Un seul menu dès la beta** (propriétaire, 2026-12-14), plutôt que le menu d'avant la 4.8 suivi de « personnalisée… »
  (première version de cette PR) : deux menus pour une même notion, et « mensuelle » / « le … du mois » qu'il fallait
  expliquer. Le menu n'est qu'une façon de choisir : il enregistre les mêmes codes qu'avant, donc rien ne change pour les
  séries existantes ; seuls leurs libellés dans la fiche changent.
- **« Chaque mois (le 15) » est à date fixe** (propriétaire, 2026-12-14) : c'est ce que « le 15 » laisse attendre, et la
  règle que l'accompagnement mettait en avant. Écarté : « une fois faite » (l'ancienne « mensuelle »), qui reste dans
  « Personnaliser… » et pour les séries qui l'ont.
- **Même menu pour les créneaux, sans « 3e mardi »** (propriétaire, 2026-12-14) : « mensuel (3e mardi) » passe par
  « Personnaliser… » ; les séries qui l'ont le gardent et se lisent par leur résumé. Écarté : une entrée de plus pour les
  créneaux seulement.
- **« Chaque année » à date fixe, reculée au jour ouvré d'avant**, pour les tâches comme pour « Chaque mois » : une même
  famille d'entrées, un même comportement. Écarté : « une fois faite » (une date annuelle manquée glisserait d'un an).
- **Le jour du mois est pris au choix de l'entrée** et ne suit pas une échéance déplacée ensuite : le champ montre alors le
  résumé (« Chaque mois, le 15, … »), ce qui dit le décalage ; choisir à nouveau l'entrée le reprend. Écarté : recalculer
  à chaque changement de date (une occurrence du 30 avril d'une série du 31 perdrait son 31 à l'enregistrement).
- **Le résumé dit le déclencheur par écart au menu** : le menu met les jours et les semaines « une fois faite », les mois et
  les ans « à date fixe » ; le résumé ne le dit que s'il diffère, pour que « Chaque mois, le 15, une fois celle-ci faite »
  ne se confonde pas avec « Chaque mois (le 15) ».
- **Codes d'aujourd'hui gardés quand ils suffisent** : export et synchronisation inchangés pour qui n'utilise pas les
  règles personnalisées ; un appareil en 4.7 lit une règle personnalisée comme « aucune », comme une 3.7 lisait « mensuel
  (le 15) » (précédent de la 3.8.0, `export-import.md` § Créneaux). La version reste donc une **mineure**, `formatVersion`
  inchangé. Écartés : tout réécrire en `rrule:` (chaque export changerait, et une 4.7 perdrait aussi les règles simples) ;
  monter `formatVersion` et sortir une 5.0.0. Prix : sur un second appareil resté en 4.7, une tâche à règle personnalisée
  n'est pas récurrente, et la modifier là-bas peut effacer sa règle à la fusion suivante ; la page Fonctionnalités le dit
  (« mets à jour tous tes appareils »), la note de version de la 4.8.0 le dira.
- **Le texte dans un champ à part** (`recurrenceRule`) plutôt qu'une `sealed class` à la place de l'énumération : les
  `when` existants sur `TaskRecurrence` / `BlockRecurrence` restent tels quels, et le compilateur montre chaque endroit qui
  doit connaître `CUSTOM`.
- **Syntaxe RRULE** plutôt qu'un JSON maison : un standard lisible, prêt pour CalDAV (#325). Les écarts (bornage au mois,
  parties `X-KAIROS-*`) sont écrits dans la règle, jamais implicites, pour qu'une future écriture CalDAV sache les
  traduire. Le lecteur est propre à `RepeatRule` (bornes de Kairos) plutôt que celui de l'import iCalendar.
- **Les ancres dans le texte** (`BYDAY`, `BYMONTHDAY`, `BYMONTH`, `X-KAIROS-FROM`) plutôt que dans les colonnes
  `recurrenceDayOfWeek` / `recurrenceDayOfMonth` : une règle personnalisée est complète dans sa seule valeur, partout où
  elle voyage (base, export, synchronisation).
- **Date de départ figée** (`X-KAIROS-FROM`) : posée à l'enregistrement (échéance, sinon jour affiché), elle ne suit pas une
  échéance déplacée ensuite : la grille « une semaine sur deux » ne glisse pas quand on décale une occurrence. Le dialogue
  rend une règle sans date de départ : la changer la repose.
- **Clé de période = date nominale ISO** pour toutes les unités, plutôt qu'une clé par unité (`AAAA-Www`, `AAAA-MM`…) :
  unique par occurrence même pour « tous les 2 jours » ou plusieurs jours par semaine, et comparable comme texte pour le
  filigrane. Le recul au jour ouvré ne change pas la clé (le 1er août reculé au 31 juillet reste `2026-08-01`).
- **Début de période pour « à date fixe »** : généralise ce que fait « le N du mois » (visible dès le 1er) ; pour un an, le
  1er de son mois (un an d'avance serait du bruit). Écarté : apparaître le jour même pour toutes les unités (la note de
  frais du 23 ne se verrait plus dans le mois). Une occurrence n'apparaît que pendant sa période : pas de rattrapage.
- **Recul au jour ouvré activé par défaut** pour « le N » : c'est le comportement de « le N du mois » et des créneaux
  mensuels.
- **Les semaines ignorent les fériés** : décision de `recurrence.md` (« quotidien et hebdomadaire ignorent les fériés »)
  conservée ; les jours ouvrés passent par l'unité jours.
- **« Après N fois » compte la série** (`seriesId`) pour une tâche « une fois faite », et non les occurrences cochées : une
  occurrence supprimée ou archivée compte, pour que la fin ne recule pas quand on fait le ménage.
- **Unité en menu et choix en boutons radio** dans le dialogue, plutôt qu'en segments : quatre segments (« Semaines »,
  « Settimane »…) et « Une fois celle-ci faite » ne tiennent pas à 360 dp dans les six langues.
- **Une règle à code reconnue garde son code** : choisir « tous les 1 jours » dans le dialogue enregistre « quotidienne »,
  pour qu'un appareil en 4.7 la lise encore.
- **Beta d'abord** (propriétaire, 2026-12-14) : refonte d'un comportement central et nouveau codage, le cas que
  `distribution.md` réserve aux betas. `main` porte `4.8.0-beta.1` dès l'ouverture de la 4.8 (PR #334, 2026-12-14) ;
  le tag de la beta attend que la refonte soit fusionnée.
- **Carte à part** plutôt que seulement la carte « Récurrence » mise à jour : « Nouveau dans cette version » ne montre
  que les cartes de la version, et une mise à jour de carte ancienne n'y apparaîtrait pas.
