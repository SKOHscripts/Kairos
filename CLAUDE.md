# Workflow de développement du dépôt Kairos

Ce dépôt suit un cycle **spécification-d'abord**. Toute contribution respecte les
quatre étapes ci-dessous, dans cet ordre.

## Les quatre étapes

1. **Spécifier d'abord.** Avant d'implémenter, rédiger une spécification — ou un
   « plan » au sens Claude Code. Pour un petit changement, ce peut être un ajout
   à une spec existante ; pour un chantier, une nouvelle spec de domaine.
2. **Implémenter.**
3. **Tracer dans la spec.** Une fois le code écrit, consigner dans `docs/spec/`.
   La spec doit rester **exhaustive et bijective** avec le code : tout
   comportement du code y est décrit, et rien dans la spec ne décrit du code
   inexistant. Y consigner aussi les **petites prises de décision** qui ne
   méritent pas un document dédié mais qu'il faut tracer pour ne pas les
   re-trancher plus tard. Ces micro-décisions vivent souvent en commentaire de
   code (le commentaire porte le « pourquoi » local) ; la spec en est le
   registre consolidé au niveau conception.
4. **Documenter sur le site si — et seulement si — c'est une feature.** Depuis le
   2026-12-06 (décision wip 0002, choix du propriétaire), tout ce qui sert à
   l'utilisateur va **d'abord sur le site** (fonctionnalités, utilisation,
   installation, réglages, feuille de route, histoire), en français et en anglais ;
   les README (`README.md` anglais, `README.fr.md` français, section pour section)
   n'en gardent que les titres, une phrase et un lien vers la page du site, plus les
   boutons de téléchargement et les sections pour contributeurs (Traduire,
   Développement, Licence). Sources des pages : `site/pages/<fr|en>/*.md`
   (`docs/spec/site-utilisateur.md`, `make_site_pages.py --check`). Une fonctionnalité =
   **une carte** du catalogue (`FeatureCatalog` : `since` = la version, `platforms`,
   textes dans les six langues), **une puce** en gras de « Features in detail » et
   **une ligne** du tableau « Feature list » de la page Fonctionnalités, en anglais
   (`site/pages/en/features.md`) et en français (`site/pages/fr/features.md`,
   `docs/spec/liste-fonctionnalites.md`) : `FeatureCatalogTest` échoue sinon. Un correctif
   de bug, un refactor ou une décision technique interne n'y vont **pas** (ils sont
   tracés en spec).

## Pull requests

- **Titre et description des pull requests en anglais** (ainsi que les réponses
  aux revues sur la PR), même si le code, les specs et les commits restent en
  français. Les issues des utilisateurs sont en anglais : la PR qui les traite
  doit se lire de la même façon. Si un gabarit de PR existe, on remplit ses
  sections en anglais.
- **Messages de commit en anglais** aussi, depuis le 2026-11-11 : conventional commits
  `type(scope): description [#<issue>]`, un changement logique par commit, sans mention
  d'IA (skill `commit`). Les anciens commits en français ne sont pas réécrits. Le sujet
  **est** la ligne du journal (`CHANGELOG.md`, écrit par la PR de release) : il dit ce qui
  est ajouté, corrigé ou retiré, du point de vue de l'utilisateur ; le type choisit la
  section (`feat`, `fix`, `perf`, `revert`, `refactor`, `docs`, `build`, `ci`, `deps`
  visibles ; `chore`, `test`, `style` cachés) ; un format de fichier qu'une version plus
  ancienne ne lit plus porte `!` et un pied `BREAKING CHANGE:`.
- **Description de PR** (gabarit `.github/pull_request_template.md`, 2026-11-28) : un
  « Summary » de deux à quatre phrases, puis des sections **Added**, **Changed**,
  **Removed** et **Decisions**, une puce par élément, chacune commençant par ce qui change
  (nom de fonction, d'écran, de fichier ou de réglage) puis le pourquoi ; « Removed » liste
  tout ce qui disparaît (code, réglage, texte, fichier), « Decisions » chaque choix tranché
  avec l'alternative écartée et la spec qui le trace. Une section sans objet porte « None ».
- **PR de release** (Release Please, `docs/spec/distribution.md` § Release Please) : ouverte
  et tenue à jour sur `main` par « Kairos release PR » ; ne pas la modifier à la main, ni
  `CHANGELOG.md`, `version.txt` ou `.release-please-manifest.json`.

## Où vivent les specs

- `docs/spec/` : **une spec par domaine fonctionnel** (ordonnancement,
  dépendances, temps réel, vue Jour, distribution, publication, réglages,
  etc.), index dans `docs/spec/README.md`.
- **Chaque spec est découpée en deux parties**, dans cet ordre :
  1. **Besoin métier** (cahier des charges) : le problème, le comportement
     attendu du point de vue de l'utilisateur, les critères de succès, le
     hors-périmètre. Le « quoi » et le « pourquoi », sans détail d'implémentation.
  2. **Solution technique** : l'implémentation retenue, les fichiers/fonctions
     concernés, les invariants, les décisions techniques et les alternatives
     écartées. Le « comment ».
- `docs/DESIGN_SYSTEM.md` (charte visuelle) reste une **référence transverse**,
  citée par les specs de domaine plutôt que dupliquée.
- `docs/plan-v3-kotlin.md` garde l'historique des décisions de la réécriture.

## Carte du code

Avant de parcourir le code pour situer une fonctionnalité, lancer
`python3 wip/tools/make_code_map.py --index <filtre>` depuis la racine (filtre : un bout de nom de paquet ou de chemin,
par exemple `guide`, `core/stats`, `team.forecast`) : paquets, fichiers, déclarations de premier niveau, dépendances et
specs qui les citent, en quelques centaines de lignes. Sans filtre, l'index entier est long : filtrer. Le générateur est
celui de la suite, dans le sous-module `wip` (`git submodule update --init` s'il est vide), réglé par `code-map.json` ;
la même source publie la page `https://skohscripts.github.io/Kairos/code/` (`docs/spec/carte-du-code.md`). Un fichier
marqué « no spec » est une piste pour la bijectivité.

## Skills du dépôt (`.claude/skills/`)

- `kairos-spec` : le workflow ci-dessus, pas à pas (gabarit de spec,
  checklist de bijectivité).
- `commit` : conventions des commits (anglais, `type(scope): … [#issue]`,
  commits atomiques, indexation partielle sans `git add -p`).
- `kairos-ecran` : checklist d'un écran ou composant conforme au design
  system.
- `kairos-equipe` : implémentation de l'espace Équipe et isolation du mode
  solo (`docs/spec/equipe.md`).
- `kairos-monte-carlo` : simulations probabilistes reproductibles
  (`docs/spec/equipe-simulation.md`).
- `kairos-retours` : routine hebdomadaire de tri des retours utilisateurs
  (labels, milestones, plan de réponse), circuit dans `docs/ROADMAP.md`.

## Règles de traçabilité

- **Bijectivité** : à tout comportement du code correspond une trace de spec, et
  toute affirmation de spec correspond à du code réel. Un écart constaté se
  corrige (spec ou code) dans le même changement.
- **Ne jamais re-trancher** une décision déjà consignée sans la rouvrir
  explicitement : chercher d'abord dans `docs/spec/` puis dans les commentaires
  de code avant de reprendre une conception.
- Les commentaires de code portent le « pourquoi » local non évident (invariant,
  piège, décision produit) ; la spec de domaine en est le registre consolidé.

---

# Kairos : Kotlin Multiplatform (`kmp/`)

Kairos est écrit en Kotlin Multiplatform + Compose Multiplatform : Android,
bureau Windows/Linux/macOS (JVM), web (Kotlin/Wasm).

- **Licence** (`docs/spec/licence.md`, 2026-11-21) : code en **AGPL-3.0-or-later**, avec une
  mention d'auteur obligatoire dans « À propos » des dérivés (section 7(b), `NOTICE`) ;
  documentation en **CC BY-SA 4.0** ; `LICENSE` reste le texte de la FSF sans ajout.
- **Architecture** (`docs/spec/architecture.md`) : `core` reste **pur** (ni
  Compose, ni plateforme, ni horloge, ni I/O : l'heure et les réglages sont des
  paramètres) ; `data` porte la base (SQLDelight) et le dépôt ; toute interface
  vit dans `ui` ; `androidApp`, `desktopApp` et `webApp` ne fournissent que la
  plateforme. Dépendances **libres** uniquement (Maven Central, Google),
  versions figées dans `kmp/gradle/libs.versions.toml` : l'APK doit rester
  acceptable par F-Droid, **sans permission réseau** (jusqu'à la 4.1 : la 4.2.0 ajoute
  `INTERNET` avec des connexions en ligne facultatives, désactivées par défaut,
  `docs/spec/connexions-en-ligne.md`, décision du 2026-10-26), et reproductible
  (`docs/spec/publication.md`).
- **Versions** : `kmp/gradle.properties` est la source unique
  (`kairos.versionName`, `kairos.versionCode`, posés ensemble par
  `python3 kmp/tools/set_version.py X.Y.Z[-beta.N]`, formule et cycle dans
  `docs/spec/distribution.md` § Cycle des versions). Cycle (2026-11-15) : mineures
  au fil de l'eau, en finale dès qu'une ou quelques fonctionnalités sont prêtes ;
  des betas `X.Y.0-beta.N` seulement pour un chantier risqué ; `main` porte
  toujours la prochaine version (juste après une finale, la mineure suivante,
  par une PR que « Kairos tag » ouvre ; « Kairos checks » dit à chaque PR la
  version attendue, `kmp/tools/next_version.py`). `set_version.py` écrit aussi la version dans
  `release-please-config.json` (`release-as`) : la PR de release propose la version de `main`.
  Chaque version **finale**
  a sa note de version Fastlane dans les six langues
  (`fastlane/metadata/android/*/changelogs/<versionCode>.txt`, `ReleaseNotesTest`) ;
  une beta n'en a pas. Le tag se pose depuis l'onglet Actions (« Kairos tag »,
  `kmp-tag.yml`), qui vérifie (dont la section de `CHANGELOG.md` : fusionner d'abord la PR
  de release) puis lance `kmp-release.yml` ; l'environnement de développement ne peut pas
  pousser de tag.
- **Textes** : aucun texte d'interface en dur. Français (`values-fr/`) **et**
  anglais (`values/`, langue de repli) à chaque ajout, apostrophe typographique `’`
  (`StringsParityTest`, `docs/spec/i18n.md`).
- **Vérifier avant de pousser** : `cd kmp && ./gradlew :core:jvmTest :data:jvmTest
  :ui:jvmTest :desktopApp:jvmTest`, et pour l'interface `./gradlew :desktopApp:run
  --args=--self-test=/tmp/captures` (rendu hors écran, à regarder). La version
  web se teste dans Chromium à partir de la sortie compilée
  (`docs/spec/architecture.md` § Décisions). Une modification visible sur
  téléphone se regarde aussi sur les captures des magasins
  (`--store-screenshots`, `docs/spec/publication.md`), à régénérer si l'écran
  capturé change.

---

# Design system Kairos — Material Design 3, thème « océan »

Toute nouvelle vue ou composant Kairos doit s'y conformer et suivre **Material
Design 3** (https://m3.material.io) : chercher le composant Material 3 de
Compose correspondant avant d'en inventer un. Détail complet :
`docs/DESIGN_SYSTEM.md` ; mise en œuvre Compose :
`docs/spec/navigation-theme.md`.

## Deux styles
- **Material** (par défaut, la charte ci-dessous) et **Cadran**, un style épuré
  inspiré d'iOS (Réglages → Apparence, `docs/spec/style-cadran.md`), qui garde les
  règles d'usage de la couleur, la densité et les cibles de 48 dp. Un écran ne
  connaît pas le style : il passe par les enveloppes `Kairos*`
  (`KairosComponents.kt` : boutons, puces, segmentés, actions de ligne,
  `KairosSwitch`, `KairosOutlinedCard`) et les rôles de `MaterialTheme.colorScheme`.

## Palette
- Rôles MD3 générés (schéma *Tonal spot*) depuis **une seule graine, l'océan
  `#2F6FED`** (changé le 2026-10-27 : l'océan remplace le miel `#C28417` comme
  graine par défaut ; le miel, couleur du logo, reste une graine au choix) :
  primaire `#485D92`, conteneur primaire `#DAE2FF`, conteneur secondaire
  `#DCE2F9`, tertiaire (mauve rosé) `#FED7F9`, erreur `#BA1A1A` / `#FFDAD6`,
  surface `#FAF8FF`, texte `#1A1B21` / `#44464F`, contours `#757780` /
  `#C5C6D0`, surface inverse `#2F3036` (valeurs du thème clair ; le sombre en
  est généré, surface `#121318`).
- Couleurs par `MaterialTheme.colorScheme` et `LocalKairosExtraColors`
  uniquement, **jamais de `Color(0x…)` dans un composant** (seule exception :
  les pastilles de la carte Apparence, qui montrent la graine elle-même). Le
  schéma est **généré** par `kmp/tools/make_theme.py` depuis la graine : pour
  changer de couleur, regénérer tout le schéma, jamais retoucher un rôle
  isolé.
- **Où va la couleur** : un seul bloc teinté par écran (« Maintenant »,
  `primaryContainer`), sauf la vue Jour qui a aussi « Ta journée » en
  `secondaryContainer` (décision du 2026-11-21, `docs/spec/ta-journee.md`) ; primaire plein pour l'action principale d'une zone ;
  score WSJF en chiffre primaire sans pastille ; rouge seulement pour P0, les
  erreurs et les dépassements ; tertiaire seulement pour le deep work ; vert
  « ok » (couleur personnalisée) pour le fait ; sélection en
  `secondaryContainer` ; surface inverse (sombre en thème clair, claire en
  thème sombre) seulement pour la carte « En ce moment » et la snackbar
  d'alerte. Tout le reste est neutre.
- **Pas d'ambre** : indiscernable du miel (couleur du logo et graine au choix,
  que le primaire prend alors). Les états « à surveiller » passent
  par la forme (contour + icône) ; le conteneur d'erreur est réservé aux vrais
  échecs.
- L'océan est la graine **par défaut** : l'utilisateur peut en choisir une
  autre (Réglages → Apparence, `docs/spec/apparence.md`), le miel compris, dont
  tout le schéma est recalculé par le même algorithme (`ThemeColors`). Un
  composant ne suppose donc jamais l'océan.
- Thème **clair et sombre**, générés de la même graine par le même algorithme
  (`make_theme.py` : `KairosLightColors`, `KairosDarkColors`) ; Kairos suit le
  système, un interrupteur à deux états choisit l'autre (`docs/spec/apparence.md`).
  Un composant ne suppose jamais le clair : rôles de `MaterialTheme.colorScheme`
  seulement ; ce qui doit rester clair (image exportée) passe par
  `LocalLightColorScheme`.

## Typographie & icônes
- **Roboto** 400/500/700, embarquée dans `composeResources/font/` : jamais de
  police distante (application hors ligne ; la page `site/` sert aussi ses
  polices). Échelle typographique MD3 ; aucun italique décoratif, aucune
  seconde police.
- **Material Symbols** (Outlined 400) via `KairosIcons`, **généré** par
  `kmp/tools/make_icons.py` : ajouter l'icône dans le script, jamais à la
  main. Variante pleine pour la destination active.
- Densité d'information : corps 14 sp par défaut ; ne pas l'augmenter ni la réduire lors
  de futurs ajouts. Seul l'utilisateur la change, par le zoom du texte (Réglages →
  Apparence, `docs/spec/apparence.md` § Taille du texte, issue #229).

## Forme & effets
- Formes MD3 : champs 4 dp, chips/pastilles 8 dp, cartes et lignes 12 dp,
  grands blocs 16 dp, dialogue 28 dp, boutons/badges/indicateurs en pilule.
- Cartes « outlined » ou « filled », **jamais d'ombre sur une carte** : seuls
  les éléments flottants en portent une (dialogue, snackbar, menu).
- Couches d'état MD3 sur tout élément interactif (celles de Material 3).
- Pas de dégradé, sauf les hachures deep work de la frise.
- Liseré critique d'une ligne de tâche P0 : bord gauche rouge, jamais de
  remplissage.

## Identité
- Logo (mire/cadran solaire) : il **garde son miel**, qui n'est plus la graine
  du thème par défaut et contraste avec l'océan (cadran `#FFEEDC`, anneau
  `#FFCC85`, secteur `#C28417`, axe `#2B251C`, couleurs fixes de
  `KairosLogo.kt`). Les icônes d'installation le posent sur un fond uni océan
  profond `#1C2F59`. Toute évolution passe par `kmp/tools/make_app_icons.py`
  (icônes bureau, web, fiches Fastlane, page) et les ressources Android
  (`docs/DESIGN_SYSTEM.md` § Logo).

## Navigation & mobile
- **Rail de navigation** MD3 si la fenêtre fait 600 dp ou plus ; en dessous,
  **barre basse seulement sur Android**, barre horizontale en haut sinon
  (`NavigationLayout`, `docs/spec/navigation-theme.md`) : un navigateur ou une
  fenêtre de bureau rétrécis n'affichent jamais de barre basse.
- Cibles tactiles ≥ 48 dp pour les contrôles à un toucher
  (`docs/spec/accessibilite.md`) ; vérifier qu'aucun écran ne déborde
  horizontalement sur un téléphone (~360 dp de large).
- Pas de raccourci clavier annoncé sur Android (`LocalPlatform`).

## Références
- Charte complète, rôles, composants : `docs/DESIGN_SYSTEM.md`.
- Thème Compose : `kmp/ui/.../theme/`.
