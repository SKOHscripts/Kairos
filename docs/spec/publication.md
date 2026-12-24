# Publication : F-Droid, fiches, page de téléchargement

_Rôle : comment Kairos 3 est présenté et proposé aux utilisateurs hors de
GitHub. Fichiers couverts : `fastlane/metadata/android/` (fiches FR/EN),
`kmp/desktopApp/.../StoreScreenshots.kt` et l'option `--store-screenshots` de
`Main.kt`, `kmp/tools/validate_fastlane.py`, `kmp/tools/fdroid_check.sh`,
`kmp/tools/make_app_icons.py` (icônes des fiches et de la page, aperçu des liens `site/og/`), `kmp/tools/make_badges.py` et
`validate_badges.py` (boutons de téléchargement, `site/badges/`), `kmp/tools/validate_og.py` (aperçu des liens),
`kmp/tools/validate_menu.py` (menu du site), `kmp/tools/make_suite_bar.py` et `kmp/tools/test_make_suite_bar.py` (barre de
la suite et index de recherche), `docs-site.json` (site des spécifications), `fdroid/com.skohscripts.kairos.yml`, `fdroid/README.md`, `site/` (dont la
politique de confidentialité `site/en/privacy/`),
`.github/workflows/fdroid-check.yml`, `.github/workflows/metadata.yml`, `.github/workflows/pages.yml`. Versions,
construction et releases : `distribution.md`._

État : **jalon M7** (`3.0.0`) ; mis en place au jalon M6 (`3.0.0-beta.1`). La soumission elle-même (merge
request fdroiddata) est faite par le propriétaire du dépôt après la release
`v3.0.0` (`fdroid/README.md`) : acceptée, en test chez F-Droid au
2026-09-30. IzzyOnDroid a refusé l'application (§ Décisions).

## 1. Besoin métier (cahier des charges)

### Objectif / problème

Une application installable seulement depuis les releases GitHub oblige à
connaître le dépôt, à choisir le bon fichier, et à revenir vérifier les nouvelles
versions. Kairos doit se trouver et se mettre à jour là où les utilisateurs
d'Android libre cherchent leurs applications (**F-Droid**), et
disposer d'une **page de téléchargement** claire pour toutes les plateformes.

### Comportement attendu (utilisateur)

- Dans F-Droid, une fiche en **français et en anglais** : nom,
  résumé d'une ligne, description, icône, neuf captures d'un téléphone
  (Jour, Semaine, Statistiques, Notes, Réglages, puis, gestion d'équipe
  activée : Suivi, Équipe avec la charge, Prévisions avec un résultat, enfin
  la vue Jour en thème sombre, `apparence.md`),
  notes de version. La description présente aussi la gestion d'équipe,
  facultative, échanges par fichier compris.
- L'APK distribué par F-Droid est **le même** que celui des releases GitHub
  (même signature) : on passe de l'un à l'autre sans désinstaller ni perdre
  ses données.
- Une page web (`https://skohscripts.github.io/Kairos/`, et `/en/`) présente
  Kairos en trois points, propose le bon fichier par système (celui du
  visiteur mis en avant), montre les captures, et explique la première
  installation (Gatekeeper, SmartScreen, Android).
- Le dépôt GitHub se présente en **anglais** (`README.md`, affiché par défaut) et en
  français (`README.fr.md`), avec un lien de langue en tête de chacun : un
  visiteur venu de F-Droid ou de l'étranger arrive sur de l'anglais.
- Tant que Kairos 3 n'est pas sorti, la page le dit et renvoie vers la
  dernière préversion ; ensuite, vers la dernière version stable.
- Une **politique de confidentialité** publique (`https://skohscripts.github.io/Kairos/en/privacy/`, 2026-11-25, #215),
  exigée par le Microsoft Store (Partner Center demande son adresse) et utile à tout magasin : ce que Kairos collecte
  (rien), où vivent les données, **chaque** connexion réseau que l'application peut ouvrir, à qui, et comment la couper,
  les services tiers (GitHub, magasins, sauvegarde d'Android), comment effacer ses données, et un contact (les issues
  GitHub). En anglais seulement pour l'instant (choix du propriétaire du 2026-11-25).
- **Barre de la suite [wip]** (2026-12-17, #315) : chaque page du site porte en tête la barre commune de la suite (spec
  `suite-bar.md` de SKOHscripts/wip) : liens vers le portail [wip], HERMES et Kairos (la page courante), une recherche
  dans les trois sites et un choix clair ou sombre partagé par les trois. Tout le site suit ce choix, ou le réglage du
  système tant qu'il n'y en a pas ; la recherche de la barre, sur le portail comme sur chaque site qui la porte,
  trouve les pages de Kairos.
- **Site des spécifications** (décision du propriétaire du 2026-12-17, #314) : les specs de Kairos sont publiées sous
  `https://skohscripts.github.io/Kairos/docs/`, avec la barre de la suite ; l'entrée « Spécifications » du menu y mène
  depuis toutes les pages. La recherche de la barre les trouve depuis toutes les pages de la suite (pages utilisateur,
  portail, HERMES), dans un groupe de résultats à part, « Kairos · spécifications » (depuis wip 1.3.0, #346). La page de
  téléchargement ne change pas, sauf cette entrée du menu.

### Boutons de téléchargement (3.12.0)

- **Un jeu de boutons** (badges SVG aux couleurs du thème « océan » en tonal clair, fond `#DAE2FF`, texte et icône `#1C2F59`, forme de pilule ; changé le
  2026-10-27 : primaire plein miel, texte blanc, avant) aux deux
  endroits où l'utilisateur vient télécharger : **la page GitHub Pages** (les six langues, sous l'accroche) et **le README**
  (`README.md` en anglais, `README.fr.md` en français : en tête, à la place du lien « Download » ; aussi dans « Install »
  jusqu'au 2026-12-06, date où cette section est partie sur la page Installer du site, `site-utilisateur.md`).
- Huit boutons, dans cet ordre : **F-Droid** (« Get it on F-Droid », le paquet est publié), **Obtainium** (ajoute Kairos à
  Obtainium, qui suit les releases GitHub), **APK** (le fichier `Kairos-android.apk` de la dernière version), **Microsoft
  Store** (« Get it on Microsoft Store », la fiche « Kairos Planner », en ligne depuis le 2026-12-01, ajouté le même jour,
  `distribution.md` § Microsoft Store), **Windows** (`.msi`), **Linux** (`.deb`), **macOS** (`.dmg` Apple Silicon ; l'Intel reste dans le tableau d'installation et sur la page) et
  **Navigateur** (la version web).
- Chaque bouton est écrit **dans la langue de la page** (anglais, français, espagnol, allemand, russe, italien) et porte un texte
  alternatif ; il fonctionne sans JavaScript.
- « Bientôt sur F-Droid » disparaît partout où il figurait dans un point d'entrée de téléchargement (README, six pages).
- Pas de bouton dans l'application : elle reste hors ligne et ne propose pas de téléchargement (« Voir la dernière version », 3.9.0,
  mène à la page).

**Critères de succès** : les huit boutons sont présents et pointent vers la bonne cible sur la page (six langues) et dans les deux
README ; aucune mention « bientôt sur F-Droid » ne reste ; le test de CI `pages` échoue si un marqueur reste ; la page garde 390 px
sans débordement (les boutons passent à la ligne) ; les images se lisent sur fond clair et sombre de GitHub.

### Badges d'état du README (2026-11-15)

- Sous le titre des deux README, deux rangées de badges, dans la langue du README (demande du propriétaire du 2026-11-15) :
  - **l'état du projet, en direct** : CI de `main`, build reproductible (vérification F-Droid), dernière version, dernière
    version beta comprise, version publiée sur F-Droid, téléchargements, activité des commits, licence ;
  - **ce qu'est Kairos** : vie privée (sans compte, sans pub, sans pistage), données sur l'appareil et hors ligne d'abord,
    machine learning sur l'appareil, méthodes (WSJF, GTD, time blocking), plateformes, six langues, Kotlin Multiplatform +
    Compose, specs d'abord et bijectives.
- Chaque badge mène à ce qu'il résume (workflow, releases, fiche F-Droid, section du README, `docs/spec/`). Ils ne remplacent
  pas les boutons de téléchargement, qui restent juste en dessous de l'accroche.

### Aperçu des liens (2026-11-06, #217)

- Un lien vers la page de téléchargement partagé sur un réseau social, une messagerie ou un forum s'affiche avec une **image
  d'aperçu** et le résumé de la page, **dans la langue de la page** : le logo, « Kairos », l'accroche de l'application, et la
  ligne « Gratuit · Open source · Android, Windows, Linux, macOS, Web » (« Free · Open-source · … » en anglais).
- Fond **clair**, celui de l'application (choix du propriétaire du 2026-11-06, préféré au fond océan des icônes).
- La même image anglaise sert d'**aperçu du dépôt GitHub** (Settings → General → Social preview, posée à la main par le
  propriétaire : GitHub ne la lit pas dans le dépôt).

**Critères de succès** : chaque page porte ses balises d'aperçu, cohérentes avec son titre, sa description et sa langue ; chaque
image fait 1280×640 (`validate_og.py`, workflow `metadata.yml`) ; le texte tient dans une marge de 80 px (garanti par la
construction, `make_app_icons.py`).

**Hors périmètre** : badge « Latest release » (déjà en tête du README), logos de marque des systèmes (Windows, Apple, Linux) et des
magasins (badges officiels : choix du propriétaire de dessiner les nôtres), bouton dans l'application.

### Critères de succès

- Une fiche incomplète ou trop longue, ou une version sans notes de version,
  fait échouer la CI **avant** le tag.
- La recette F-Droid passe `fdroid lint` et se construit dans l'image des
  serveurs de F-Droid à chaque changement de `kmp/`.
- À chaque changement, la CI prouve que l'APK reconstruit par F-Droid est
  identique à celui que construit la release ; après la release d'une version
  finale, qu'il est identique à l'APK publié (condition pour que F-Droid le
  distribue signé par nous).
- La page s'affiche sans débordement sur un téléphone (390 px), n'appelle
  aucun service tiers (polices servies par la page), et ses liens de
  téléchargement visent toujours un tag nommé, jamais « latest ».
- Les captures ne dépendent ni du jour ni de la machine qui les produit.
- La politique de confidentialité dit vrai : chaque usage du réseau du code (vérification des mises à jour du bureau,
  connexions de calendrier) y figure, et elle ne cite aucune connexion inexistante. Toute nouvelle connexion réseau la
  met à jour dans le même changement (relecture, pas de test automatique) ; le menu y est vérifié par
  `validate_menu.py`.
- Une page du site sans la barre de la suite fait échouer la publication ; l'index de recherche suit le format commun,
  ne mène qu'à des pages et des ancres qui existent et pèse moins de 1,5 Mo ; le site honore le choix de thème
  (`kmp/tools/test_make_suite_bar.py`).
- Le site des spécifications se construit sans erreur (`make_site.py --check` dans « Kairos checks ») ; chacune de ses
  pages porte la barre une fois et ne charge rien d'un autre site ; son index (`docs/search-index.json`) mène à des
  pages et des ancres qui existent et ne dépasse 1,5 Mo que coupé au plancher du générateur (2 000 caractères par
  texte), et l'index de la racine n'a aucune entrée sous `docs/` (`kmp/tools/test_make_suite_bar.py`).

### Hors périmètre

- Google Play (plan § 2.2 : pas de compte, pas de dépendance Google).
- Captures de tablette ou de bureau dans les fiches ; la page montre celles du
  téléphone.
- Préversions dans F-Droid : elles portent l'identifiant `.preview` et
  restent sur GitHub.
- IzzyOnDroid : demande d'inclusion refusée (§ Décisions).
- Badge F-Droid sur la page et le README : une fois l'application publiée
  par F-Droid (d'ici là, « Bientôt sur F-Droid »).

## 2. Solution technique

### Fiches Fastlane (`fastlane/metadata/android/`)

- Six langues (3.11.0, `i18n.md`) : `fr-FR`, `en-US`, `es-ES`, `de-DE`, `ru-RU` et `it-IT`, lues par F-Droid au commit
  du tag. Les images (icône, captures) ne sont que dans `fr-FR` et `en-US` : F-Droid replie les autres langues sur `en-US`
  (`validate_fastlane.py` ne les exige que pour ces deux dossiers). Dans chaque dossier : `title.txt` (« Kairos »), `short_description.txt` (≤ 80),
  `full_description.txt` (≤ 4000, HTML simple `<b>`, `<ul>`, `<li>`),
  `changelogs/<versionCode>.txt` (≤ 500), `images/icon.png` (512 px, carré plein : le logo
  sur un fond uni océan profond `#1C2F59`, `make_app_icons.py`, `apparence.md` § Icônes et supports fixes), `images/phoneScreenshots/1.png` à `12.png`.
- L'accroche (première phrase) dit que Kairos apprend la durée des tâches **par machine learning sur l'appareil**, comme la
  description courte (« … par machine learning local », ≤ 80) ; la description ouvre ensuite sur **« Nouveau en 4.0 : du
  machine learning sur l'appareil »** (l'estimateur par modèle, qui finit sur « Une IA ? Non, du machine learning : … »,
  `estimateur-modele.md`, fonctionnalité majeure de la 4.0, demande du propriétaire du 2026-11-03), puis présente la
  formule du score, le placement dans la journée, le chrono et ses alertes, les statistiques, et l'absence de compte et de réseau (jusqu'à la 4.1 : la 4.2.0 devra dire les connexions en ligne facultatives,
  désactivées par défaut, et la permission réseau, `connexions-en-ligne.md`) ; depuis la 3.10.0, le fichier lié et les
  calendriers (fichier `.ics`, ou calendriers du téléphone avec l'autorisation **facultative** de lecture du
  calendrier, `connexions-externes.md`).
- **Une note de version par version finale** (`30000` pour `3.0.0`, `40100` pour `4.1.0`), dans les six langues des
  fiches, avant son tag (« Kairos tag » ; la CI ne l'exige plus pour la version déclarée depuis le 2026-11-15,
  `distribution.md` § Cycle des versions) ; une beta n'en a pas, depuis le cycle des versions du
  2026-11-05 (`distribution.md` § Cycle des versions) : elle ne va ni sur F-Droid ni dans les fiches (la `3.0.0-beta.1`,
  `29501`, en avait une).
- `validate_fastlane.py` (sans dépendance) vérifie pour chaque langue : fichiers
  présents, non vides, longueurs ; note de version du `kairos.versionCode`
  courant dans les six langues dès qu'une existe (absente partout : simple rappel, exigée au tag) ; icône PNG 512 × 512 ; au moins deux captures PNG numérotées 1, 2…
  sans trou, de 320 à 3840 px de côté. Code de sortie 1 au premier écart.

### Captures (`StoreScreenshots`)

- `./gradlew :desktopApp:run --args=--store-screenshots=<dépôt>/fastlane/metadata/android`
  rend hors écran (`ImageComposeScene`, comme l'auto-test) l'interface
  **Android** (`KairosApp(Platform.ANDROID, destination)` : barre basse,
  textes tactiles) en 1080 × 2400 px, densité 2,625 (téléphone de 411 dp de
  large), pour Jour, **la fiche d'une tâche estimée par machine learning** (2, ci-dessous), **la fiche d'une habitude**
  (3, ci-dessous), Semaine, Statistiques, Notes et Réglages (1 à 7), puis, sur une base où la gestion d'équipe est
  activée, Suivi, Équipe (charge) et Prévisions (8 à 10, `equipe.md`), puis la vue Jour de la capture 1, système en sombre
  (11, `apparence.md` § Thème sombre ; 1 à 10 imposent un système clair, `systemDark = false`), puis les jours fériés de
  trois pays (12, ci-dessous), puis le Bilan sur les 30 derniers jours et les sources scientifiques des pauses (13 et 14,
  ci-dessous),
  dans les **six langues des fiches** : `fr-FR`, `en-US`, `de-DE`, `es-ES`, `it-IT`, `ru-RU` (depuis le 2026-11-21, issue
  #264, décision du propriétaire ; avant, `fr-FR` et `en-US` seulement).
- **Capture 3, les habitudes** (ajoutée le 2026-11-25, issue #284, décision du propriétaire : la nouvelle fonctionnalité
  doit se voir sur F-Droid) : la base de la capture 1, enrichie de « Méditer 10 minutes » (`Words.habit`), quotidienne,
  déclarée habitude il y a 44 jours, faite presque chaque matin vers 7 h 30 (deux oublis), avec quatre réponses à la
  question d'automatisme espacées de 14 jours (2, 4, 6, 7 : « Habitude installée ») et la phrase « Après mon café »
  (`Words.habitAfter`). La fiche de l'occurrence du jour s'ouvre d'emblée (`showcaseTaskId`) ; pour une habitude, la
  vitrine déplie la section « Habitude » au lieu de « Dates et temps » (`EditTaskDialog`), défilée de `HABIT_SCROLL`.
  Placée 3e, juste après le machine learning : les trois arguments-phares en tête ; les suivantes sont renumérotées, comme
  la galerie « Aperçu » des pages d'accueil.
- **Captures 13 et 14, la 4.7.0** (ajoutées le 2026-12-13, choix du propriétaire : les fonctionnalités nouvelles doivent se
  voir sur les fiches, comme les habitudes en 4.6) : 13, le Bilan en mode « Période » sur les 30 derniers jours
  (`bilan.md`) : le jeu règle `recapPeriod` sur `RecapPeriod.MONTH` et `KairosApp(initialRecapMode = RecapMode.PERIOD)`
  ouvre le Bilan dans ce mode (paramètre des captures seulement, `RecapMode.WEEK` par défaut, posé sur le `NavState` de
  `RealOrDemoShell`) ; 14, le dialogue « Sources scientifiques » des pauses (`PomodoroSourcesDialog`,
  `pauses-pomodoro.md`), posé par-dessus les Réglages. Ajoutées à la fin plutôt qu'insérées : les numéros des captures
  existantes, que cite la galerie « Aperçu » du site, ne bougent pas ; la galerie des six pages d'accueil les montre après
  la 11. Dans le même jeu, la tâche du chrono (la fuite mémoire) porte une note « Pour reprendre » (`Words.resumeNote`,
  écrite par `ResumeNote.write`) : sur le téléphone, la carte « En ce moment » est sous le pli de la capture 1, la note se
  voit sur les captures du bureau.
- **Captures du bureau pour le Microsoft Store** (2026-11-25, #215, `distribution.md` § Microsoft Store) : le Store exige
  au moins une capture de bureau (1366 × 768 px conseillés au minimum), et les fiches F-Droid sont au format téléphone.
  `./gradlew :desktopApp:run --args=--desktop-screenshots=<dépôt>/packaging/msix/screenshots` (`StoreScreenshots.runDesktop`)
  rend le **même jeu de données** et la même horloge figée dans l'interface **du bureau** (`Platform.DESKTOP`, rail de
  navigation) en 1920 × 1080 px, densité 1,25 (1536 × 864 dp), dans les deux langues de la fiche du Store, `en-US` et
  `fr-FR` (choix du propriétaire du 2026-11-25) : 1 Jour, 2 la fiche estimée par machine learning, 3 la fiche d'une
  habitude (défilements propres au bureau, `DESKTOP_SHEET_SCROLL`, `DESKTOP_HABIT_SCROLL`), 4 Semaine (défilée jusqu'à la
  grille des jours, `DESKTOP_WEEK_SCROLL`), 5 Statistiques,
  6 le Suivi de l'espace Équipe (seconde base, image stable attendue), 7 la vue Jour en thème sombre, 8 le Bilan sur les
  30 derniers jours, 9 les sources scientifiques des pauses (comme les captures 13 et 14 du téléphone). Versionnées dans
  `packaging/msix/screenshots/<langue>/`, téléversées à la main dans Partner Center ; à refaire si un écran capturé change.
  Les captures du téléphone ne changent pas (`render` garde ses valeurs par défaut).
- **Workflow « Store screenshots »** (`.github/workflows/store-screenshots.yml`, 2026-11-25) : rend les captures sur un
  runner (lancement manuel, ou PR qui change `StoreScreenshots.kt`, `StoreTeam.kt` ou le workflow) et les dépose comme
  artefact `store-screenshots`, avec celles du bureau (`desktop-screenshots`) ; rien n'est écrit dans le dépôt : on relit les images, puis on les commite. Né d'un
  environnement de développement où Gradle ne pouvait pas télécharger ses dépendances.
- **Capture 12, les fériés par pays** (`HolidayShowcase`, `ui/month`, `jours-feries.md`) : le titre « Les jours fériés de ton
  pays » dans la langue de la fiche, puis la grille de mai 2026 de l'Allemagne en allemand, des États-Unis en anglais et de
  l'Italie en italien, sur une base vide, fériés marqués comme dans la vue Mois ; mai 2026 parce que les trois diffèrent
  (1er mai, Ascension et Pentecôte ; Memorial Day ; 1er mai). Rendue en densité 2,0 (540 × 1200 dp) pour que les trois
  grilles tiennent, l'image gardant 1080 × 2400 px. Le composant n'est appelé que par l'outil des captures. Les captures 1 à 6 restent celles du mode solo : le jeu de
  l'équipe vit dans une seconde base, pour que les écrans personnels
  n'en montrent rien.
- Données : une base en mémoire remplie d'un jeu réaliste dans la langue de la
  capture (fuite mémoire P0 au chrono en marche, démo, revue, stand-up épinglé
  à 9 h 30, tâche bloquée par la fuite, rapport fait ; six semaines
  d'historique avec échéances ; notes ; créneaux deep work, déjeuner, réunion ;
  aucune tâche « À traiter », qui masquerait « Maintenant » en haut de
  l'écran). Horloge figée au mardi 6 octobre 2026, 10 h 12, fuseau UTC, tirages
  à graine fixe : deux exécutions donnent les mêmes images. Textes du jeu dans les six langues : `Words` de
  `StoreScreenshots` (un jeu par langue, types de tâche par défaut de la langue) ; `StoreTeam` garde le français et
  l'anglais à l'appel et prend l'allemand, l'espagnol, l'italien et le russe dans une table indexée par le texte
  français (`OTHER`), un titre sans traduction faisant échouer la génération plutôt que d'en mêler deux. Jeu d'équipe
  (captures 7 à 9) : trois membres dont « moi », une absence, une dizaine de
  tâches d'équipe à divers états, un historique de tâches faites estimées et
  chronométrées sur plusieurs semaines, dates relatives à la même horloge ;
  la simulation de la capture 9 est calculée avant le rendu, à graine fixe.
  Ce jeu de vitrine (`StoreTeam.kt`) n'est pas celui de l'auto-test
  (`TeamSeed`, qui suit le jour réel). « Moi » (Claire) porte le
  dépassement de charge : l'espace Équipe la montre en premier, donc dans
  les 2400 px. Le dépôt tire des `teamUid` aléatoires dont la simulation
  dérive ses tirages : le jeu les remplace par des identités fixes
  (`replaceAll`), sans quoi la capture 9 changeait d'une exécution à
  l'autre malgré la graine fixe. `KairosApp` accepte une destination
  d'équipe initiale (`initialTeamDestination`, par défaut le Suivi) ; la
  capture 9 est défilée jusqu'au résultat. Les captures 7 à 9 attendent une
  image stable (calculs de charge asynchrones) ; 1 et 3 à 6 sont rendues comme
  avant, à l'octet près. Ce jeu n'est pas
  livré dans l'application (ce ne sont pas les exemples).
- **Capture 2, le machine learning** (ajoutée le 2026-11-03 : aucune capture ne le montrait, la fonctionnalité majeure de la
  4.0 doit se voir) : la base de la capture 1, enrichie de huit rapports faits ces dernières semaines (« Rédiger le rapport
  d'activité de mai »…, chronométrés de 40 à 60 min), et un rapport au titre nouveau sans durée saisie (« Rédiger le rapport
  d'activité du trimestre »). `KairosApp(showcaseTaskId = …)` (`LocalShowcaseTask`, `ui/app/StoreShowcase.kt`) fait
  ouvrir sa fiche d'emblée par la vue Jour, « Tâches proches » dépliée ; la fiche est défilée à la molette jusqu'au champ
  des minutes (`SHEET_SCROLL`) et la capture attend une image stable (le calcul du modèle se fait hors composition). On y
  lit « Estimation par machine learning », « Utiliser 45 min (entre 40 min et 1 h) » et les cinq rapports les plus
  proches, leur temps réel et leur ressemblance. Ce point d'entrée ne sert qu'aux captures : l'application et les tests ne
  le posent jamais. Décision : une capture de plus (en 2e position, juste après la vue Jour) plutôt que remplacer celle
  des Réglages, qui garde la vue d'ensemble des catégories.
- `KairosApp` accepte pour cela une destination initiale
  (`initialDestination`, par défaut l'écran d'accueil habituel).
- **Couleur** (changé le 2026-10-27) : les captures montrent le thème par défaut, donc l'océan ; elles ont été régénérées
  (fiches `fr-FR` et `en-US`, qui sont aussi celles de la page). Toute modification du thème par défaut ou d'un écran capturé les
  régénère (`CLAUDE.md`).
- Les captures ont servi de revue d'interface en largeur téléphone et ont
  corrigé trois défauts (voir `statistiques.md`, `vue-semaine.md`,
  `notes-capture.md`) : tuiles de statistiques à largeur fixe (une par ligne),
  titre de la semaine écrasé entre ses boutons, aide de capture parlant de la
  touche Entrée sur Android.

### Recette F-Droid (`fdroid/com.skohscripts.kairos.yml`)

- Catégories `Calendar & Agenda`, `Task`, `Time Tracker` (liste officielle,
  `config/categories.yml` de fdroiddata), licence `AGPL-3.0-or-later` (`licence.md`), liens site, source,
  tickets, releases ; `AutoName: Kairos`.
- Construction : `subdir: kmp/androidApp`, `submodules: true` (depuis la 4.9.0 : `core` compile le module partagé des fériés
  depuis le sous-module `wip`, `jours-feries.md` § Module partagé ; à reporter dans la recette de fdroiddata), `gradle: [yes]` (variante release),
  `commit` = **hash complet** du commit du tag `vX.Y.Z` (exigence des
  relecteurs de fdroiddata : jamais un tag ni une branche, qui peuvent bouger ;
  `f5784cb…` pour la 3.0.0). Rien à supprimer (`scandelete`) : le scanner de F-Droid
  retire lui-même les `gradle-wrapper.jar`, et le dépôt ne contient aucun
  binaire à exclure ; une entrée inutile y est une erreur.
- **APK signé par nous** : `Binaries` (asset `Kairos-android.apk` de la release
  `v%v`) et `AllowedAPKSigningKeys` (SHA-256 du certificat de signature, inchangé,
  `3885399c…2111`). F-Droid reconstruit l'APK, le compare à celui de GitHub
  signature ôtée, et publie le nôtre s'ils sont identiques.
- **Anti-fonctionnalités** : aucune déclarée jusqu'à la 4.0 (APK sans permission réseau). **Rouvert le 2026-10-26 par
  `connexions-en-ligne.md`** : la 4.2.0 ajoute `INTERNET` (pas d'étiquette en soi) et déclare `AntiFeatures: NonFreeNet` dans la version qui
  embarque un connecteur dédié à Microsoft 365 ou à Google Agenda (service non libre, étiquette par application et non par fonction) ; jamais
  d'anti-fonctionnalité non déclarée. À implémenter dans cette recette, avec `fdroid lint` et `rewritemeta` (§ Vérification continue).
- Mises à jour : `UpdateCheckMode: Tags ^v[0-9]+\.[0-9]+\.[0-9]+$` (tags finals
  seulement), `UpdateCheckData` lisant `kairos.versionCode` et
  `kairos.versionName` dans `kmp/gradle.properties`, `AutoUpdateMode: Version`.
- Identifiant : `com.skohscripts.kairos` pour toutes les versions, betas comprises, depuis la 4.2.0
  (`distribution.md` § Décisions « Une seule app pour la beta et la stable ») ; la propriété Gradle `kairos.preview`,
  qui forçait l'identifiant définitif pour construire une bêta comme la recette, est retirée (passée encore, elle est
  sans effet).

### Vérification continue (`fdroid_check.sh`, `fdroid-check.yml`)

- `fdroid_check.sh [--binaries]` tourne **dans l'image des serveurs de
  F-Droid** (`registry.gitlab.com/fdroid/fdroidserver:buildserver`), le dépôt
  monté en lecture (`REPO`, par défaut `/repo`) :
  1. clone `fdroidserver` (`FDROIDSERVER_REF`, par défaut `master`) et le
     dossier `config/` de fdroiddata (clone partiel : catégories et leurs
     icônes, que `fdroid lint` exige) ;
  2. `fdroid lint` de la recette publiée, puis `fdroid rewritemeta` : la
     recette doit déjà être sous sa forme canonique (le fichier réécrit est
     comparé à l'original), comme l'exige la CI de fdroiddata ;
  3. copie de la recette : dernière construction réécrite à la version de
     `gradle.properties` et au commit courant, sans `gradleprops`, `Repo` = copie locale du dépôt (branche
     `fdroid-check` au commit testé), `Binaries` retiré sauf avec
     `--binaries` ;
  4. `git init` du dossier fdroiddata (`fdroid build` date la construction,
     `SOURCE_DATE_EPOCH`, d'après son historique) puis `fdroid build`.
     `fdroid build` sortant avec 0 même en échec, le script juge sur l'APK
     `unsigned/com.skohscripts.kairos_<versionCode>.apk`, copié dans `OUT`.
- `fdroid-check.yml` : sur PR et push sur `main` touchant ce qui change l'APK ou la recette (`fdroid/**`, `kmp/**` hors
  `kmp/tools/**`, sauf `kmp/tools/fdroid_check.sh` ; l'épingle `wip` depuis la 4.9.0) : job `build` (`fdroid_check.sh` dans l'image, APK non signé en
  artefact gardé 1 jour, le temps du job `reproducible`). Une PR qui reçoit un nouveau commit annule le run précédent
  (`concurrency`, 2026-11-06). Les contrôles de textes (`validate_fastlane.py`, `validate_badges.py`, `validate_og.py`)
  sont dans le job `metadata` de `metadata.yml` (« Kairos checks », chaque PR et push sur `main`) : une modification de
  texte ne relance pas la construction F-Droid. Après une
  exécution réussie de « Kairos release » déclenchée par un tag **final**
  (sans `-`) : job `build` avec `--binaries`, qui compare au
  `Kairos-android.apk` publié. Une préversion n'est pas comparée à son APK
  publié (F-Droid ne publie que les finales).
- Jobs `runner` et `reproducible` (PR et `main`) : `runner`, **en parallèle** de `build` (2026-11-15 ; avant, il
  l'attendait), construit l'APK comme `kmp-release.yml` (Temurin 21, `assembleRelease`), non signé, et le garde en
  artefact 1 jour ; `reproducible`, après les deux, le compare octet pour octet (`cmp`) à celui du
  job `build` ; en cas d'écart, il liste les entrées du zip qui diffèrent
  (nom, CRC) et échoue. La reproductibilité est ainsi vérifiée à chaque
  changement, bien avant la release finale.
- Constat en M6 (`3.0.0-beta.1`) : l'APK de l'image F-Droid et celui construit
  hors image (autre JDK, autre chemin du dépôt) sont identiques octet pour
  octet (SHA-256 `33beb19e…545a`). Aucun réglage de reproductibilité
  supplémentaire n'a été nécessaire au-delà de ceux de `distribution.md`
  (`dependenciesInfo` désactivé, versions figées).

### Page de téléchargement (`site/`, `pages.yml`)

- **Message des fiches (2026-11-08)** : les `short_description.txt` et le premier paragraphe des `full_description.txt`
  (six langues) portent le constat fondateur de la page « histoire » : les outils de todo gèrent une liste sans la
  trier ; Kairos fusionne agile, todo et GTD en une liste qui évolue seule et dit quoi faire maintenant, avec des
  estimations qui s'affinent par machine learning local. Le russe est le plus serré (le paragraphe tient en ~210
  caractères pour rester sous les 4000 de `full_description.txt`). La description du dépôt GitHub (« About »,
  hors dépôt, `gh repo edit`) dit la même chose en anglais. Les fiches restent au vouvoiement (ou équivalent), la page
  histoire et le README français au tutoiement.
- **Vitrine des fonctionnalités (2026-11-25, décision du propriétaire, rouvre le « Message des fiches » ci-dessus)** :
  Kairos se vend par ses fonctionnalités, à des lecteurs qui ne le connaissent pas. Les **habitudes** (`habitudes.md`)
  deviennent un argument produit, avec le mot-clé F-Droid du propriétaire.
  - `short_description.txt` (six langues) : des **bénéfices concrets** (« Vos tâches triées, votre journée planifiée, vos
    habitudes ancrées. ») ; le slogan passe dans la description longue.
  - `full_description.txt` : une **vitrine** : une accroche (ce que Kairos fait, le slogan, la vie privée), une liste
    « En un coup d'œil » d'une ligne de bénéfice par fonctionnalité-phare (ordre, journée, habitudes, durées apprises,
    temps réel, données), puis le détail ; le récit « agile + todo + GTD » reste à la page histoire.
  - **Jamais de numéro de version** dans les fiches, les README et les pages d'accueil (« Nouveau en 4.0 » est retiré :
    une fiche se lit des mois après) ; les nouveautés vont dans les notes de version.
  - Les habitudes ne disent que ce que leur base soutient (`habitudes.md` § 14) : repère stable, question validée,
    sources dans l'appli et sur la page « Habitudes » ; ni durée promise, ni « scientifiquement prouvé ».
  - README (accroche, « In short » / « En bref », un badge), pages d'accueil du site (accroche, carte « Habitudes » qui
    mène à la page des sources) et description du dépôt GitHub disent la même chose.
- **Page « L'histoire de Kairos » (2026-11-08)** : `site/histoire/index.html` (français) et
  `site/en/story/index.html` (anglais), HTML et CSS seuls (`style.css`, bloc « Page histoire »), sans `@@…@@`.
  Ton : **tutoiement** (décision du propriétaire, pour toucher les lecteurs), première personne. Plan : une scène
  (47 tâches, dix qui traînent : « la pile est infinie »), la citation (seul bloc teinté), le constat (agile + todo +
  GTD), l'image de la vue Jour, la frise des quatre étapes, « pas d'IA : du machine learning », « pourquoi 14h55 »
  (une étude : l'heure statistiquement la moins efficace), « qui a fait quoi » (Claude Code est la plume ; cap, specs, CI
  et bornes sont du propriétaire), « je réponds à chaque retour » (issues #150, #88, #65, #131, sans citer
  d'utilisateur), « ce que je ne cache pas » (macOS non signé, 99 $ par an, #116 ; Windows : installeur non signé, signature refusée par
  SignPath Foundation, le Microsoft Store signe son paquet, #117),
  « Kairos n'est peut-être pas pour toi si… », « on en parle » (les deux liens de la section du README), le slogan,
  deux boutons. Les citations d'utilisateurs sont **hors périmètre** tant que le propriétaire ne le décide pas.
  Un bouton sous la rangée des huit boutons de chaque page d'accueil y mène ; les quatre autres langues (es, de, ru, it)
  pointent vers la page anglaise, libellé dans leur langue suivi de la mention de la langue, `hreflang="en"` : pas de
  traduction d'un récit à la première personne tant que le propriétaire ne la valide pas. Les validateurs
  (`validate_og.py`, `validate_badges.py`) ne lisent que les `index.html` de langue : ces pages n'en dépendent pas.
  Les README ne gardent qu'un résumé, le slogan et le lien (section « Pourquoi j'ai construit Kairos »).
- **Image de la page** : `site/story/order-fr.png` et `order-en.png`, **versionnées** (pas régénérées par la CI), la vue
  Jour des fiches (mêmes tâches d'exemple, heure figée) défilée jusqu'à « Aujourd'hui, dans l'ordre ».
  `./gradlew :desktopApp:run --args=--story-screenshots=<dépôt>/site/story` (`StoreScreenshots.runStory`,
  `STORY_SCROLL`) ; à refaire si la vue Jour change. Sous Java 21 (`JAVA_HOME`), le JDK 17 ne lit pas les classes.
- **Reconstitution de la première version (2026-11-08)** : la page montre, sous la frise, `site/story/cli-fr.svg` et
  `cli-en.svg`, une image de terminal (`kairos --capture="…" --prio=N --fibo=N`, puis `kairos --list`, tâches triées par
  score décroissant ; ni durée ni échéance). La première version n'a **jamais été sous git** : l'image est une
  **reconstitution d'après les souvenirs du propriétaire**, annoncée comme telle dans la légende (jamais présentée
  comme une capture d'époque). Score = 4^(2 − priorité) / points, celui de Kairos sans l'échéance. Générée et versionnée
  par `kmp/tools/make_story_cli.py` (le calcul des scores est dans le script, pas écrit à la main) ; SVG, polices
  système à chasse fixe. Aucune version intermédiaire (page web locale) n'est illustrée : pas de capture d'époque.
- **Slogan (2026-11-08)** : « Tu captures. Kairos décide. » (« You capture. Kairos decides. »), répété à quatre
  endroits : la page histoire (sous le titre et en clôture), le résumé des README, la description courte des fiches
  (six langues, au registre de chaque fiche : « Vous capturez… », « Sie erfassen… », « Lei cattura… ») et la
  description du dépôt GitHub.
- **Message des fiches (2026-11-08)** : les `short_description.txt` et le premier paragraphe des `full_description.txt`
  (six langues) portent le constat fondateur de la page « histoire » : les outils de todo gèrent une liste sans la
  trier ; Kairos fusionne agile, todo et GTD en une liste qui évolue seule et dit quoi faire maintenant, avec des
  estimations qui s'affinent par machine learning local. Le russe est le plus serré (le paragraphe tient en ~210
  caractères pour rester sous les 4000 de `full_description.txt`). La description du dépôt GitHub (« About »,
  hors dépôt, `gh repo edit`) dit la même chose en anglais. Les fiches restent au vouvoiement (ou équivalent), la page
  histoire et le README français au tutoiement.
- **Page « L'histoire de Kairos » (2026-11-08)** : `site/histoire/index.html` (français) et
  `site/en/story/index.html` (anglais), HTML et CSS seuls, sans `@@…@@` (rien à substituer). Un bouton
  sous la rangée des huit boutons de chaque page d'accueil y mène ; les quatre autres langues (es, de, ru, it)
  pointent vers la page anglaise, libellé dans leur langue suivi de la mention de la langue, `hreflang="en"` :
  pas de traduction d'un récit à la première personne tant que le propriétaire ne la valide pas. Les validateurs
  (`validate_og.py`, `validate_badges.py`) ne lisent que les `index.html` de langue : ces pages n'en dépendent pas.
  Les README ne gardent qu'un court résumé et le lien (section « Pourquoi j'ai construit Kairos »).
- **Page « Habitudes » (4.6.0, `habitudes.md` § README, site, magasins)** : générée à la publication par
  `kmp/tools/make_science_pages.py` (ex-make_habits_page.py) depuis `HabitScience.kt` et les `strings.xml`, en six
  langues (`habitudes/`, `<langue>/habits/`), avec le menu de la page de téléchargement de sa langue (liens relatifs un
  niveau plus bas, aucune entrée courante) ; elle n'est pas une entrée du menu.
- **Page « Pomodoro » (4.7.0, `pauses-pomodoro.md` § Site)** : générée par le même script depuis `PomodoroScience.kt`, en
  six langues (`pomodoro/`, `<langue>/pomodoro/`), même menu, pas une entrée du menu ; liée depuis la puce « Pauses au bon
  moment » de la page Fonctionnalités.
- **Menu du site (2026-11-15, demande du propriétaire ; onze entrées depuis le 2026-12-06, `site-utilisateur.md` ;
  douze depuis le 2026-12-18, #314)** :
  toutes les pages du site (les six pages de téléchargement, les deux pages « histoire », la carte du code `code/`, les
  pages « Habitudes », la politique de confidentialité et les pages utilisateur de `site-utilisateur.md`) portent dans
  leur en-tête le même menu, dans la langue de la page, à côté du sélecteur de langue qui ne change pas. Douze entrées,
  dans cet ordre : **Télécharger** (la page de téléchargement de la langue), **Fonctionnalités**, **Installer**,
  **Feuille de route**, **Apprentissage**, **Réglages** (les pages utilisateur de la langue, `fonctionnalites/`…
  en français, `en/features/`… en anglais ; en espagnol, allemand, russe et italien, les pages anglaises, libellé
  suivi de la langue, `hreflang="en"`, jusqu'à leur traduction, #323), **Histoire** (la page « histoire » de la langue ; en espagnol, allemand, russe et italien,
  la page anglaise, libellé suivi de la langue, `hreflang="en"`), **Version web** (`app/`, ou `preview/` tant qu'aucune
  version stable n'existe : le marqueur `@@WEB@@` que `pages.yml` remplace, aussi dans les pages « histoire » et dans
  la carte du code), **Carte du code** (`code/`), **Spécifications** (`docs/`, le site des spécifications, § Site des spécifications ; sans
  mention de langue, comme la carte du code : l'habillage est anglais, les specs surtout en français), **Code source**
  (le dépôt GitHub), **Soutenir** (la page de
  don, la même que l'application, `soutien.md`). L'entrée de la page affichée porte `aria-current="page"`.
  - Forme : à 720 px et plus, une rangée de liens dans l'en-tête ; en dessous, un **bouton « Menu »** (icône Material
    Symbols `menu`, SVG en ligne) qui déplie la liste (`<details>` / `<summary>`), sans JavaScript (seule la barre de la
    suite en emploie, § Barre de la suite). Les deux formes sont dans la page, l'une cachée par CSS selon la largeur ; cibles de 48 px.
  - Libellés (les cinq pages utilisateur entre Télécharger et Histoire, `LABELS` de `validate_menu.py`) : FR
    Télécharger, Fonctionnalités, Installer, Feuille de route, Apprentissage, Réglages, Histoire, Version web, Carte du
    code, Spécifications, Code source, Soutenir ; EN Download, Features, Install, Roadmap, Machine learning, Settings,
    Story, Web version, Code map, Specifications, Source code, Support ; ES Descargar, Funciones, Instalar, Hoja de
    ruta, Aprendizaje automático, Ajustes, Historia, Versión web, Mapa del código, Especificaciones, Código fuente,
    Apoyar ; DE Herunterladen, Funktionen, Installieren, Fahrplan, Maschinelles Lernen, Einstellungen, Geschichte,
    Webversion, Code-Karte, Spezifikationen, Quellcode, Unterstützen ; RU Скачать, Возможности, Установка, Дорожная
    карта, Машинное обучение, Настройки, История, Веб-версия, Карта кода, Спецификации, Исходный код, Поддержать ; IT
    Scarica, Funzionalità, Installare, Tabella di marcia, Apprendimento automatico, Impostazioni, Storia, Versione web,
    Mappa del codice, Specifiche, Codice sorgente, Sostieni. Dans ces
    quatre langues, les six entrées qui mènent à une page anglaise (Fonctionnalités à Histoire) sont suivies de
    « (en inglés) », « (auf Englisch) », « (на английском) », « (in inglese) ». La carte du code est en anglais.
  - `kmp/tools/validate_menu.py` (lancé par `metadata.yml`) vérifie que chaque page versionnée porte les douze entrées, dans
    l'ordre, avec la bonne cible et la bonne entrée courante, dans ses deux formes ; `test_code_map_page.py` vérifie le
    menu du gabarit de la carte du code (`kmp/tools/code-map.html`).
- `site/index.html` (français), `site/en/`, `site/es/`, `site/de/`, `site/ru/` et `site/it/` (`index.html` chacun, 3.11.0),
  versionnés ; chaque page relie les cinq autres (`<nav>`, `hreflang`) et affiche les captures de `screens/en/`,
  en HTML et CSS seuls (`style.css`) ; `os.js` (facultatif) ajoute `current`
  à la carte du système du visiteur, seul bloc teinté.
  Apparence : le thème de la suite [wip] depuis le 2026-12-22 (`site-theme.md` : couleurs, police, en-tête, boutons,
  cartes et tableaux ; charte « océan » avant, « miel » avant le 2026-10-27) ; icône et favicon de la page : le logo sur
  le fond océan profond à coins arrondis (`make_app_icons.py`). « F-Droid » dans la petite ligne de la carte Android est dans
  un `<span class="nowrap">` : sans cela, la carte étroite le coupait au trait d'union (« F- / Droid »).
- Contenu : accroche (le héros et la description de la page disent le machine learning embarqué), quatre points (en tête,
  **« Nouveau en 4.0 : du machine learning sur l'appareil »**, suivi d'un paragraphe « Une IA ? Non, du machine learning », l'estimateur par
  modèle, `estimateur-modele.md`, mis en avant comme fonctionnalité majeure de la 4.0, demande du propriétaire du
  2026-11-03 ; puis ordre expliqué par la formule, journée réaliste, temps réel), cartes de téléchargement (Android : APK ; Windows :
  Microsoft Store en premier (« Microsoft Store (conseillé) », bouton plein, depuis le 2026-12-01), puis MSI et zip portable ;
  Linux : `.deb`, `.tar.gz` et le paquet AUR (lien vers `https://aur.archlinux.org/packages/kairos-bin`,
  « Arch Linux (AUR) », 4.0.0, `distribution.md` § Paquet Arch Linux) ; macOS : DMG Apple
  Silicon et Intel ; navigateur), lien vers les releases et `SHA256SUMS`,
  captures 1 à 6 et 10 (dont la 2, le machine learning), le thème sombre (défilement horizontal), notes de première installation, « On en parle »
  (liens texte vers les mentions publiques, liste ci-dessous), pied de page (licence, source, tickets ; sur la page anglaise, la politique de confidentialité).
- **« On en parle » / « Mentioned on »** (2026-10-29, demande du propriétaire) : les mentions publiques de Kairos, aussi
  dans le README (anglais et français, juste avant la licence), qui porte en plus le badge AlternativeTo (lien vers la
  fiche avec `utm_source=badge`, image `alternativeto.net/static/badges/badge-compact-color.svg`). Le badge reste au
  README : GitHub sert les images par son propre relais, le visiteur ne contacte pas AlternativeTo. La page de
  téléchargement n'a que des liens texte : elle ne charge aucune ressource d'un tiers (polices servies par la page,
  même règle). Une nouvelle mention (article, journal LinuxFr…) s'ajoute aux deux README et aux huit pages qui portent
  la section (les six pages de téléchargement et les deux pages « histoire », `site/histoire/` et `site/en/story/`),
  dans le même ordre partout, avec une phrase dans la langue de la page et « (en anglais) » quand la source est en
  anglais ; ces références ont aussi servi à la candidature à SignPath Foundation, refusée (`distribution.md` § Signature
  Windows). Mentions actuelles, dans l'ordre : la fiche AlternativeTo et le post r/foss (2026-10-29), l'article
  WhatWeMade, puis trois listes « awesome » (2026-11-15) : `pcqpcq/open-source-android-apps` (catégorie
  Productivity, lien vers `categories/productivity.md`), `jaywcjlove/awesome-mac` (To-Do Lists, ancre
  `#to-do-lists`) et `Anil-matcha/awesome-open-source-saas-alternatives` (alternative à Todoist). Les trois listes
  sont citées dès la proposition, sans attendre la fusion des pull requests (choix du propriétaire du 2026-11-15).
- Marqueurs remplacés par `pages.yml` : `@@DL@@` (base des téléchargements),
  `@@WEB@@` (`app/` ou `preview/`), `@@NOTICE_FR@@`, `@@NOTICE_EN@@`, `@@NOTICE_ES@@`, `@@NOTICE_DE@@`, `@@NOTICE_RU@@` et
  `@@NOTICE_IT@@` (bandeau de préversion, texte par langue dans le script Python de `pages.yml`). Un marqueur restant fait échouer la construction.
- `pages.yml` assemble le site dans `$RUNNER_TEMP/site` : `site/`, la
  préversion web sous `preview/` (plus aucune police depuis le 2026-12-22, `site-theme.md` R5), les captures
  des fiches Fastlane sous `screens/fr/` et `screens/en/` (une seule source),
  la version web stable sous `app/`, et la carte du code sous `code/` (générée par le générateur de wip,
  le script make_code_map.py du sous-module `wip`, depuis le gabarit `kmp/tools/code-map.html`, `carte-du-code.md`).
- Cible des liens :
  - une release stable de la version 3 ou plus récente (`v3.*`, `v4.*`…) existe : `releases/download/<son tag>`, pas de
    bandeau, « Utiliser Kairos en ligne » vers `app/` ;
  - sinon, la dernière préversion de ces versions : `releases/download/<son tag>`,
    bandeau « Préversion X » (sur Android, elle remplace la version stable : même app « Kairos » depuis la 4.2.0 ;
    avant, une app « Kairos Preview » à côté), lien web vers `preview/` ; le texte du bandeau, par langue, est dans le
    script Python de `pages.yml`.
- Déclenchement : push sur `main` touchant `kmp/**` (hors `androidApp`, `desktopApp` et `tools`, sauf
  le gabarit `tools/code-map.html` et les scripts des pages générées), `code-map.json`, l'épingle `wip`, `docs/spec/**`, `site/**`, `fastlane/**` ou `pages.yml` ; release publiée à la main ; **fin du workflow « Kairos 3
  release »** ; lancement manuel.

### Barre de la suite et recherche (`kmp/tools/make_suite_bar.py`, 2026-12-17, #315)

- **Pages** : toutes les pages HTML du site assemblé, versionnées (les six pages de téléchargement, les deux pages
  « histoire », la politique de confidentialité) comme générées (pages utilisateur, feuille de route, « Habitudes »,
  « Pomodoro », carte du code), sauf `preview/` et `app/` (l'application web, pas des pages du site). Les pages du site
  des spécifications (`docs/`, § Site des spécifications) portent déjà la barre, écrite par le générateur de wip depuis
  le même `suite_bar` (clé `site` de `docs-site.json`) : l'étape vérifie que chacune en porte exactement une, de Kairos,
  et n'y touche pas ; sinon, elle échoue comme pour toute page sans barre.
- **Un seul mécanisme** : `python3 kmp/tools/make_suite_bar.py <site>`, étape « Barre de la suite » de `pages.yml`, la
  dernière qui touche aux pages (après la feuille de route). Dans chaque page, `suite_bar.head(racine)` juste avant sa
  première feuille de style (`<link rel="stylesheet">`, ou le `<style>` de la carte du code) et
  `suite_bar.bar("Kairos", langue, racine)` juste après `<body>` ; racine : le chemin relatif de la racine du site
  (`./`, `../`, `../../`) ; langue : le `<html lang>` de la page. Une page sans `<html lang>`, sans `<body>`, sans
  feuille de style, ou qui porte déjà la barre, fait échouer l'étape, qui n'écrit alors rien : aucune page ne part sans
  la barre (hors `docs/`, une page qui porte déjà la barre trahit un second passage). Les sources (`site/`, gabarits des
  scripts) ne la portent pas : comme le menu des pages générées, elle
  n'existe que dans le site assemblé.
- **Fichiers** : ceux de `suite_bar.files()` (`suite/suite.css`, `suite/suite.js` et, depuis wip 1.4.0, les jetons du
  thème de la suite `suite/tokens.css` et `suite/theme.css`) et de `suite_bar.fonts()` (`suite/fonts/`, la police à
  chasse fixe de la barre et sa licence), lus dans le sous-module `wip` à la
  version épinglée et écrits sous `suite/` à la racine du site par la même étape ; jamais recopiés dans le dépôt,
  jamais chargés depuis un autre site.
- **Textes** : ceux du wip épinglé, dans la langue de la page quand wip les a, en anglais sinon (R5 de
  `suite-bar.md`) : avec wip 1.2.0, français et anglais ; les pages en espagnol, allemand, russe et italien ont la
  barre en anglais jusqu'à la version de wip qui apporte leurs textes (SKOHscripts/wip#45), sans rien changer ici.
- **Thème** : clair et sombre viennent des jetons de la suite (`suite/tokens.css`), que `style.css` et le gabarit de la
  carte du code (`carte-du-code.md`) utilisent sans définir aucune couleur ; l'étape relie aussi `suite/theme.css`, les
  composants communs, à chaque page, entre l'en-tête de la barre et la feuille du site (`site-theme.md`). Le seul contrôle du
  thème est celui de la barre : le site n'en avait pas. Le choix est gardé dans le stockage local du navigateur (clé
  `wip-theme`, commune aux trois sites) ; la politique de confidentialité le dit, ainsi que la lecture des index des
  deux autres sites de la suite, à la même adresse, quand on cherche.
- **Sans JavaScript** : la barre montre le nom et ses deux liens, ni recherche ni bouton de thème ; les pages suivent
  le système. Le menu reste sans JavaScript.
- **Index de recherche** (`search-index.json` à la racine du site, format de `suite-bar.md` § Business rules), écrit
  par la même étape : une entrée par section de titre (`h1` à `h3`) du `<main>` de chaque page française et anglaise,
  sauf la carte du code. `u` : le dossier de la page, plus `#id` quand le titre a un `id` (les pages générées en ont ;
  les pages écrites à la main presque jamais, et le résultat mène alors en haut de la page) ; `p` : le `<title>` ;
  `s` : l'entrée courante du menu, ou le `<title>` pour une page hors menu (« Habitudes », « Pomodoro »,
  confidentialité) ; `h` : le titre de la section (celui de la page pour le texte qui précède le premier titre) ; `x` :
  son texte, sans balise, script ni style, espaces réduits ; `i` : vide ; `l` : la langue. Une section sans ancre et
  sans texte n'a pas d'entrée. Ordre : celui des chemins des pages. Cet index ne porte que les pages utilisateur,
  rien du site des spécifications.
- **Index du site des spécifications** (`docs/search-index.json`, écrit par le générateur : une entrée par section de
  chaque spec, avec ses exigences et ses fichiers cités en `i`, `u` relatif à `docs/`, **sans `l`**). L'étape ne le
  réécrit pas (depuis wip 1.3.0, #346) : le générateur le tient lui-même dans le budget de 1,5 Mo en coupant le `x` de
  chaque entrée à la même longueur, la plus grande qui tienne (R24 de `docs-site.md` de wip ; 1 659 caractères le
  2026-12-18, entier il pèse 2,1 Mo), et le dit par un avertissement ; un mot plus loin dans une longue section ne se
  trouve pas (sa page reste trouvée par son titre, ses titres de section, ses exigences et ses fichiers). Depuis wip
  1.7.0 (épingle du 2026-12-24, #379), le générateur ne coupe plus sous 2 000 caractères : l'index de `docs/` pèse
  alors 1,72 Mo, au-dessus du budget, et l'avertissement dit de combien (choix de la suite, SKOHscripts/wip#62 : sous
  2 000, la fin des sections ordinaires ne se cherchait plus ; à revoir si une première recherche devient trop lente).
  Le test de Kairos n'exige donc plus 1,5 Mo de cet index, mais qu'un dépassement vienne de ce plancher. L'index de la
  racine pèse moins de 1,5 Mo, sinon l'étape échoue.
- **Les deux index sont lus partout** (R14 et R15 de `suite-bar.md` de wip, depuis wip 1.3.0, #346) : `docs/` est le
  sous-site de Kairos. Les pages utilisateur, le portail et HERMES montrent les specs dans un groupe à part,
  « Kairos · spécifications », après le groupe « Kairos » ; les pages de `docs/` montrent d'abord ce groupe, puis les
  pages utilisateur, puis les autres sites. Chaque groupe garde ses 8 résultats : les specs ne chassent pas les pages
  utilisateur.
- **Vérifications** (`test_make_suite_bar.py`, dans `unittest discover` de « Kairos checks ») : sur un site assemblé
  sans Gradle ni réseau (`site/`, pages utilisateur, « Habitudes » et « Pomodoro », feuille de route d'exemple,
  gabarit de la carte du code, et site des spécifications construit par le générateur si ses dépendances sont
  installées), chaque page porte la barre une fois, en tête de `<body>`, son en-tête avant la feuille de style, et
  `preview/` reste intact ; aucune page ne charge de script, de feuille de style ou d'image d'un autre site ; une page sans `<body>` fait échouer l'étape sans rien écrire ; l'index suit le
  format, chaque `u` mène à une page et une ancre qui existent, il pèse moins de 1,5 Mo, et le moteur de la barre
  (`prepare` et `search` de `suite.js`, sous Node) y trouve des pages ; l'index de `docs/` est celui du générateur,
  octet pour octet, et le moteur y trouve une spec depuis une page anglaise ; le thème est vérifié par
  `test_site_theme.py` (`site-theme.md`).

### Site des spécifications (`docs-site.json`, `pages.yml`, 2026-12-18, #314)

- **Générateur** : celui de la suite, make_site.py de wip (spec `docs-site.md` de SKOHscripts/wip), à la version
  épinglée, avec ses dépendances figées (`wip/tools/requirements-site.txt`, installées par
  `pip install --require-hashes`, Python 3.11). Il lit `docs-site.json` à la racine du dépôt : `name` « Kairos »,
  `site` « Kairos » (chaque page porte la barre de la suite, R19), `lang` « fr » (la langue des specs, R23, #346),
  `sections` « Specifications », « Code map »,
  « Contributor guide ». Kairos n'a ni `docs/decisions/`, ni `docs/plan/`, ni inventaire : pas de « Decisions »,
  « Plan », « Inventory » ni « Traceability » (aucune spec à l'ancien format n'a d'exigences numérotées).
- **Contenu** : l'accueil (l'introduction de `README.md`, sans ses badges d'autres sites, R21), les 68 specs de
  `docs/spec/` dans l'ordre de leur index (`docs/spec/README.md`), la carte du code sous `docs/code/` et le guide du
  contributeur (`CLAUDE.md` et les skills partagées). L'accueil et les specs déclarent `lang="fr"` et portent la barre
  en français ; l'habillage du générateur reste en anglais et le dit (`lang="en"` sur ses mots), comme les pages qu'il
  écrit en entier (la carte du code) et les skills partagées (R23). Le badge d'état d'une spec vient seulement de sa
  ligne `Status:` au format de la suite (R20) : les specs à l'ancien format n'en ont pas et ne comptent pas dans les
  totaux de l'accueil.
- **Seconde carte du code** (`docs/code/`) : le générateur relie chaque fichier cité par une spec à `code/` du site des
  spécifications ; sans la section « Code map », chacun de ces liens « map » mènerait à une page absente. La page
  `code/` du site (`carte-du-code.md`) reste celle du menu.
- **Publication** : étape « Site des spécifications » de `pages.yml`, après la feuille de route et avant « Barre de la
  suite » : `python3 wip/tools/make_site.py --out "$RUNNER_TEMP/site/docs" --stamp "$GITHUB_SHA"` ; le reste du site
  ne change pas. Déclencheurs ajoutés : `docs-site.json`, `README.md`, `CLAUDE.md`, `.claude/skills/**` (les specs,
  `docs/spec/**`, y étaient déjà).
- **Vérifications** : « Kairos checks » installe les mêmes dépendances, puis lance
  `python3 wip/tools/make_site.py --check` (lien ou ancre cassés, citation de code introuvable, image d'un autre site :
  échec, R16) avant les tests de `kmp/tools/`, dont `test_make_suite_bar.py` (§ Barre de la suite et recherche).
- **Confidentialité** : rien ne change ; le site des spécifications sert ses polices, ses scripts et ses images, et
  sa recherche est celle de la barre.

### Politique de confidentialité (`site/en/privacy/index.html`, 2026-11-25, #215)

- Page **anglaise seule**, HTML et CSS seuls (`style.css`, bloc « Page histoire » réutilisé : `main class="story"`,
  `ul.plain`), même en-tête et même menu que la page « histoire » anglaise, **sans entrée courante** (elle n'est pas une
  entrée du menu, comme les pages « Habitudes »). Seul marqueur : `@@WEB@@` du menu, remplacé par `pages.yml` avec ceux des
  pages « histoire ». Aucune ressource tierce, aucun cookie ; seul script, celui de la barre de la suite (§ Barre de la
  suite), dont la page dit le choix de thème gardé dans le navigateur (« Last updated » du 2026-12-17).
- On y arrive par le pied de page de la page de téléchargement anglaise (« privacy policy ») et par l'adresse donnée au
  Microsoft Store ; les autres langues n'ont pas de lien tant que la page n'est pas traduite.
- Plan : en bref (rien de collecté, ni compte, ni publicité, ni mesure d'audience, ni rapport de plantage envoyé) ; où
  vivent les données (appareil, dossier des données du bureau, stockage du navigateur pour la version web, fichiers
  choisis par l'utilisateur : export, fichier lié, échanges d'équipe) ; journal de diagnostic local ; **connexions
  réseau**, liste fermée : (1) vérification des mises à jour du bureau (`mises-a-jour.md` : active par défaut, au plus
  toutes les 6 heures, API GitHub, `User-Agent: Kairos/<version>`, ni sur Android, ni dans le navigateur, ni pour une
  installation par le Microsoft Store ou un gestionnaire de paquets) ; (2) connexions de calendrier (`connexions-en-ligne.md` : lien ICS et
  CalDAV, désactivées par défaut, une par une, vers le seul serveur saisi, secrets chiffrés sur l'appareil et jamais
  exportés ; sur le web, lien ICS gardé dans le stockage du navigateur) ; (3) liens ouverts par l'utilisateur dans son
  navigateur (« Give feedback », don, sources) ; permissions Android ; sauvegarde du système Android
  (`allowBackup`, secrets exclus) ; services tiers (GitHub, GitHub Pages, Microsoft Store, F-Droid) ; enfants ; effacer
  ses données ; modifications ; contact. Depuis les notes vocales (`notes-vocales.md`, 2026-11-30), la page dit aussi le micro :
  utilisé seulement pendant un enregistrement lancé par l'utilisateur, encodé et gardé sur l'appareil, jamais transcrit ni
  envoyé ; et la permission Android de l'enregistrement.
- **Bijectivité avec le code** : la page est une affirmation sur le code. Microsoft 365 et Google (O3, O4) n'y figurent
  pas tant qu'ils ne sont pas livrés. Chacun l'ajoute
  à son implémentation, avec la date « Last updated ». Le paragraphe « Corrected in 4.9.0 » (polices de repli de la
  version web, « Last updated » du 2026-12-21) est tracé dans `web-fonts.md` § Interfaces.
  La boîte de réception de tâches CalDAV (4.11.0, « Last updated » du 2026-12-24) est tracée dans `taches-caldav.md`
  § Interfaces, la publication des tâches (même version, même date) dans `caldav-task-mirror.md` § Interfaces.

### Aperçu des liens (`site/og/`, `make_app_icons.py`, `validate_og.py`)

- **Images** : `make_app_icons.py` (`social_preview`, lancé à la main avec les icônes ; la CI ne le relance pas) écrit
  `site/og/<langue>.png` (`fr`, `en`, `es`, `de`, `ru`, `it`), 1280×640, **versionnées**. Logo `render_master` (le même que les
  icônes, couleurs miel fixes) à gauche, textes à droite : « Kairos » en Roboto Regular, l'accroche (`app_tagline` de la langue,
  recopiée dans `PREVIEW_TEXTS`) en Regular, la ligne du bas en Medium. Couleurs `PREVIEW_COLORS` : rôles du thème clair
  `KairosLightColors` (surface `#FAF8FF`, texte `#1A1B21`, texte secondaire `#44464F`, primaire `#485D92` pour la ligne du bas).
  Rendu à 2x puis réduit (bords nets). L'ensemble est centré, et réduit par pas de 2 % tant qu'il dépasse la marge
  `PREVIEW_MARGIN` = 80 px de chaque côté (le russe et l'allemand, plus longs, sont un peu plus petits).
- **Balises** (dans le `<head>` de chaque page, après la description) : `og:type` `website`, `og:site_name` `Kairos`,
  `og:title` = le `<title>`, `og:description` = la description, `og:url` (adresse absolue de la page,
  `https://skohscripts.github.io/Kairos/` + `<langue>/` sauf le français à la racine), `og:locale` (`fr_FR`, `en_US`…),
  `og:image` (adresse **absolue** `…/og/<langue>.png` : les robots d'aperçu ne résolvent pas les chemins relatifs),
  `og:image:width`/`height` (1280, 640), `og:image:alt` = le titre, `twitter:card` `summary_large_image`. Elles ne
  chargent rien chez le visiteur : seuls les services qui affichent l'aperçu lisent l'image.
- **Vérification** : `kmp/tools/validate_og.py` (sans dépendance, workflow `metadata.yml`) compare chaque balise
  à sa valeur attendue et lit l'en-tête PNG de chaque image (1280×640).
- `pages.yml` copie `site/` tel quel : les images sont servies sous `og/` sans étape de plus.

### Boutons de téléchargement (`make_badges.py`, `site/badges/`)

- **Source** : `kmp/tools/make_badges.py` génère `site/badges/<langue>/<id>.svg` (`id` : `fdroid`, `obtainium`, `apk`, `msstore`,
  `windows`, `linux`, `macos`, `web` ; `langue` : `en`, `fr`, `es`, `de`, `ru`, `it`), 48 fichiers **versionnés** (un seul jeu : la page les sert, le
  README les référence en chemin relatif `site/badges/<langue>/<id>.svg`, que GitHub affiche).
- **Dessin** : 56 px de haut, largeur selon le texte, `rx` = 28 (pilule), fond `#DAE2FF` (conteneur primaire de l'océan, **tonal clair** : un fond discret, lisible sur fond clair comme sur le fond sombre
  de GitHub), texte et icône `#1C2F59` (ton 20 de la palette primaire océan) ; constantes `FILL` et `INK` du script ; avant le
  2026-10-27 : primaire plein du miel `#7F5610`, texte blanc ; à gauche une icône **Material Symbols** (Outlined 400, Apache 2.0, comme `make_icons.py`) générique par
  bouton (`download`, `update`, `android`, `storefront`, `desktop_windows`, `terminal`, `laptop_mac`, `language`), jamais un logo de marque ; deux lignes
  de texte (petite : « Get it on », « Download for »… ; grande : « F-Droid », « Windows »…). **Le texte est converti en tracés** avec les polices
  Roboto Regular et Medium du dépôt (`composeResources/font/`) : le rendu ne dépend d'aucune police du visiteur et n'embarque rien. Un
  `<title>` porte le texte alternatif.
- **Textes** (petite ligne / grande ligne) : tableau `TEXTS` du script, les six langues ; les noms propres (F-Droid, Obtainium, GitHub,
  Microsoft Store, Windows, Linux, macOS) ne se traduisent pas.
- **Régénération** : le script (`fontTools` pour les tracés, le paquet `@material-symbols/svg-400` comme `make_icons.py`) est lancé à la
  main quand un texte, une icône ou la couleur du thème change ; la CI ne le relance pas. Un test de CI (`kmp/tools/validate_badges.py`,
  workflow `metadata.yml`, qui se déclenche sur `site/**` et les README) vérifie que les 48 fichiers existent, que chaque page porte une rangée des huit boutons dans sa langue et chaque README une (en tête ; deux jusqu'au 2026-12-06, `site-utilisateur.md`), qu'aucun badge référencé n'est absent, et qu'aucun « bientôt sur F-Droid » ne reste.
- **Cibles** : F-Droid `https://f-droid.org/packages/com.skohscripts.kairos/` ; Obtainium `obtainium://add/https://github.com/SKOHscripts/Kairos`
  sur la page, `https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/SKOHscripts/Kairos` dans le README (GitHub retire
  les liens aux schémas inconnus) ; Microsoft Store `https://apps.microsoft.com/detail/9MX45HFZ42TF` partout ; APK, Windows, Linux, macOS : `@@DL@@/<fichier>` sur la page (release stable, ou dernière préversion), `…/releases/latest/download/<fichier>`
  dans le README ; navigateur : `@@WEB@@` sur la page, `https://skohscripts.github.io/Kairos/app/` dans le README.
- **Page** : une rangée `<p class="badges">` sous l'accroche de chaque `index.html` ; `style.css` : `.badges` en flex qui passe à la ligne, `img`
  de 56 px, anneau de focus visible ; textes alternatifs dans la langue de la page. Les cartes de téléchargement par système restent.
- **Décisions** : badges dessinés par nous plutôt que les badges officiels (licences à vérifier, pas d'équivalent pour le bureau, un style
  unique et la langue de la page) ; pas de logos de marque (marques déposées) ; tracés plutôt que texte SVG (rendu stable dans une balise `img`) ;
  Obtainium par le redirecteur du projet dans le README seulement, parce que GitHub filtre les schémas personnalisés.

### Badges d'état du README (`README.md`, `README.fr.md`)

- Images de shields.io, pas de fichier dans le dépôt : en direct, `github/actions/workflow/status` (`kmp.yml`,
  `fdroid-check.yml`, branche `main`), `github/v/release` (avec et sans `include_prereleases`), `f-droid/v`,
  `github/downloads/…/total`, `github/commit-activity/m`, `github/license` ; statiques, `badge/<libellé>-<message>-2F6FED`
  avec `labelColor=1C2F59` (l'océan et l'océan profond du fond des icônes), logos Simple Icons (`githubactions`, `fdroid`,
  `github`, `kotlin`) en blanc. Rangées séparées par une ligne vide.
- Libellés traduits dans `README.fr.md` (« build reproductible », « téléchargements », « vie privée »…), messages des badges
  en direct tels que shields.io les écrit.
- **Décisions** : pas de badge AUR tant que `kairos-bin` n'est pas publié (shields.io répond « package not found ») ; pas
  d'étoiles (rien sur l'outil) ; « hors ligne d'abord » plutôt que « sans réseau », vrai aussi en 4.2.0 où les connexions en
  ligne sont facultatives et désactivées par défaut (`connexions-en-ligne.md`). Les images viennent d'un service tiers que
  GitHub met en cache : le README n'est pas l'application, qui reste sans police ni image distante.

### Décisions et pièges tracés

- **Aperçu des liens sur fond clair, une image par langue** (2026-11-06, choix du propriétaire, #217) : le fond océan des icônes
  a été essayé et écarté au profit du fond de l'application. Ligne du bas « Gratuit · Open source » plutôt que « Libre · Hors
  ligne » : « hors ligne » cesse d'être toute la vérité avec les connexions en ligne facultatives de la 4.2.0
  (`connexions-en-ligne.md`), et « libre » ferait doublon avec « open source ». Images générées par le script des icônes plutôt
  que dessinées à la main : le logo reste le même partout, et un changement d'accroche se régénère.

- **README bilingue** (demande du 2026-10-12, ouverture à l'international via
  F-Droid) : `README.md` en anglais, `README.fr.md` en français, mêmes sections
  dans le même ordre ; toute feature se décrit dans les deux (`CLAUDE.md`, étape 4).
  Les libellés d'interface cités reprennent ceux de `values/strings.xml`
  (« To process », « Why this position? », « This is me »…). Écarté : garder le
  français par défaut avec un `README.en.md` (le visiteur étranger arrive d'abord
  sur du français). Restent en français, signalé dans le README : `docs/`
  (spécifications, charte), `CLAUDE.md` et le dossier F-Droid `fdroid/README.md`.
- **Politique de confidentialité** (2026-11-25, choix du propriétaire, #215) : une page dédiée du site plutôt que le
  README, qui mêle la vie privée à 800 lignes de fonctionnalités et disait « le seul usage du réseau est celui des
  connexions de calendrier » en oubliant la vérification des mises à jour du bureau (corrigé dans les deux README et les
  six pages de téléchargement le même jour). En anglais seulement (la langue que lit le Store et les relecteurs) ;
  dossier `en/privacy/` comme `en/story/`, pour une adresse sans `.html`. Contact : les issues GitHub, pas d'adresse
  e-mail publique. Écartés : un fichier `PRIVACY.md` du dépôt (GitHub l'affiche, mais hors du site et sans le menu) et
  une page générée depuis le code (les usages du réseau sont peu nombreux et décrits en spec).
- **Barre de la suite ajoutée au site assemblé** (2026-12-17, #315) : une étape après toutes les autres, qui voit
  toutes les pages, écrites à la main ou générées. Écartés : coller le balisage dans les neuf pages versionnées (une
  seconde copie du balisage de suite_bar.py de wip, que `suite-bar.md` refuse) ; un appel dans chacun des quatre générateurs, plus les
  pages à la main (cinq endroits à tenir d'accord).
- **Index en français et en anglais seulement** (2026-12-17) : la barre ne se rabat sur l'anglais que si l'index n'a
  aucune entrée dans la langue de la page (R10 de `suite-bar.md`). Indexer les pages espagnoles, allemandes, russes et
  italiennes (téléchargement, « Habitudes », « Pomodoro ») cacherait à leurs lecteurs les pages utilisateur anglaises,
  celles où leur menu les envoie. Écarté : les six langues.
- **Carte du code hors de l'index** (2026-12-17) : une seule section de milliers de noms de paquets, de fichiers et de
  déclarations, qui noierait les résultats et le budget ; la page a son propre filtre, et le site des specs (#314) est
  la recherche des développeurs. Elle porte la barre comme les autres pages.
- **Un thème sombre pour le site** (2026-12-17) : sans lui, le bouton de la barre n'aurait changé que la barre. Les
  couleurs sont les rôles sombres générés de l'application, pas un nouveau dessin. Écarté : laisser le site clair seul.
- **Pas d'`id` ajouté aux titres des pages écrites à la main** (2026-12-17) : leurs résultats mènent en haut de la page.
  Écarté pour ce changement : toucher aux neuf pages versionnées pour des ancres.

- **Un site pour les spécifications, sous `/Kairos/docs/`** (propriétaire, 2026-12-17, #314) : construit par le
  générateur de la suite, comme celui de HERMES. Écartés : pas de site (les specs restent lisibles seulement sur
  GitHub), un site à une autre adresse.
- **La barre des pages `docs/` est celle du générateur, vérifiée et non ajoutée** (2026-12-18) : `site` « Kairos »
  dans `docs-site.json`, et `make_suite_bar.py` contrôle ces pages au lieu de les modifier. Écartés : sans `site`,
  ajouter la barre comme ailleurs (le générateur charge alors déjà `suite/suite.js` pour ses filtres : deux moteurs, et
  le bouton de thème s'inverserait deux fois par clic) ; exclure `docs/` de l'étape (plus aucune garantie de barre sur
  ces 75 pages).
- **Deux index, celui de la racine pour les seules pages utilisateur** (2026-12-18) : la barre lit l'index de la racine
  qu'elle croit être celle du site ; sur les pages `docs/`, c'est `docs/`, qui garde l'index du générateur. Le site
  utilisateur sert les utilisateurs, en six langues ; les specs et les noms du code, en français, servent les
  contributeurs. Écartés : un seul index à la racine avec aussi les specs (`u` sous `docs/`) : longues et nombreuses,
  elles passent avant les pages utilisateur et la barre ne montre que 8 résultats par site (constaté le 2026-12-18 :
  « pomodoro » depuis la page Fonctionnalités, à 360 px, donne deux specs et deux entrées de la carte du code d'abord,
  la page « Pomodoro » au 5e rang sur 8) ; mettre les pages utilisateur dans l'index de `docs/` avec des `u` en `../`,
  hors du format (« relative to the site's root »). Limite assumée, des deux côtés : depuis `docs/`, pas de pages
  utilisateur dans les résultats ; ailleurs, pas de specs. Limite levée par wip 1.3.0 (#346) : les deux index
  restent, et chaque barre lit les deux, en deux groupes.
- **Texte des entrées des specs coupé à 1 000 caractères** (2026-12-18) : entières, elles pèsent 2,1 Mo, au-delà du
  budget de 1,5 Mo de `suite-bar.md` R6 ; à 1 000, l'index de `docs/` pèse environ 1,2 Mo. Écartés : dépasser le
  budget ; 1 200 (1,31 Mo) et 1 500 (1,44 Mo), trop près du budget pour les prochaines specs. Retirée le
  2026-12-18 (#346) : le générateur de wip 1.3.0 coupe lui-même, à la plus grande longueur qui tienne ; une seule règle
  pour la suite, et plus de constante à réviser quand les specs grossissent.
- **Entrées des specs sans langue** (2026-12-18) : le générateur n'en écrit pas, et c'est juste ; `l` « fr »
  cacherait toutes les specs à la barre d'une page anglaise (R10 de `suite-bar.md`), dont celles du portail et de
  HERMES, et `l` « en » serait faux. Les pages des specs déclarent `lang="fr"` depuis #346 (avant : `lang="en"`).
- **Une seconde carte du code, sous `docs/`** (2026-12-18) : exigée par les liens « map » du générateur (voir § Site des
  spécifications). Écartés : des liens cassés sur chaque citation ; retirer `code/` (adresse publique, menu et habillage
  du site).
- **Une entrée du menu plutôt qu'un lien de pied de page** (2026-12-18) : le menu est le même partout et vérifié par
  `validate_menu.py` ; les pieds de page diffèrent d'une page à l'autre et rien ne les vérifie.

- **Pas d'IzzyOnDroid** : la demande d'inclusion envoyée pour la 3.0.0 a été
  refusée le 2026-09-30, en raison de la part d'IA dans le développement de
  Kairos. F-Droid et les releases GitHub restent les deux canaux Android ;
  IzzyOnDroid n'est plus cité côté utilisateur (README, page de
  téléchargement, notes de version, dossier `fdroid/README.md`).
- **Recette sous forme canonique** : `fdroid rewritemeta` trie les catégories,
  replie les lignes longues (`UpdateCheckData` passe à la ligne) et exige une
  fin de ligne finale ; la CI de fdroiddata échoue sinon. Constaté à la
  soumission de la 3.0.0 (fichier collé dans l'éditeur web de GitLab, sans
  fin de ligne) ; la vérification continue le contrôle depuis.
- **F-Droid distribue notre APK** (`Binaries` + `AllowedAPKSigningKeys`)
  plutôt que de signer avec sa propre clé : avec la clé F-Droid, un
  utilisateur des releases GitHub ne pourrait pas passer à la version F-Droid
  sans désinstaller, donc sans perdre ses données.
  Contrepartie : la construction doit être reproductible, ce que la CI vérifie
  à chaque release finale.
- **Aucune anti-fonctionnalité jusqu'à la 4.1 ; rouvert pour la 4.2.0** (2026-10-26, `connexions-en-ligne.md`) : ce qui était vrai parce que
  l'APK n'avait pas `INTERNET` ne l'est plus automatiquement ; la fiche, la description et la page de téléchargement cessent de dire « aucune
  permission réseau » à la 4.2.0, et la recette déclare ce que le code embarque.
- **Jamais `releases/latest/download`** : « latest » désigne la dernière
  release stable du dépôt, qui n'existe pas tant qu'aucune version stable n'est
  sortie (préversions seules). La page vise un tag v3 nommé.
- **`workflow_run` plutôt que `release`** : une release créée par un workflow
  avec le jeton par défaut ne déclenche aucun autre workflow. Pages et la
  comparaison F-Droid suivent donc la fin de « Kairos release » (d'un tag poussé seulement : la fin d'un build de test
  ne les relance pas).
- **Captures tirées de l'interface Android réelle**, rendue sur la JVM : pas
  d'émulateur en CI, résultat identique d'une machine à l'autre, et les mêmes
  images servent aux magasins et à la page.
- **Page en HTML statique versionné**, sans générateur de site : rien à
  installer, relue comme du code, et conforme à la règle « aucune police
  distante ».
- **Catégories de fdroiddata** : `fdroid lint` ne connaît sans elles que
  d'anciennes catégories ; la vérification clone donc `config/` de fdroiddata
  (clone partiel, le dépôt entier pèse plusieurs gigaoctets).
- **Environnement de développement** : Maven Central y répond 429 et l'outillage
  de l'image F-Droid y refuse le certificat du proxy ; la
  vérification locale y a tourné avec la distribution Gradle et le cache de
  dépendances de l'hôte montés dans le conteneur (`CACHEDIR`,
  `GRADLE_RO_DEP_CACHE`). Rien de cela n'est nécessaire sur GitHub.
