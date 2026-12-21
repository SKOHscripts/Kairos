# Site utilisateur : le contenu passe du README au site

_Rôle : mettre sur le site tout ce qui sert à l'utilisateur (fonctionnalités, utilisation, apprentissage automatique,
installation, réglages, feuille de route, histoire), et réduire les README à leurs titres et à des liens vers le site.
Fichiers couverts : `site/pages/fr/*.md`, `site/pages/en/*.md`, `kmp/tools/make_site_pages.py`,
`kmp/tools/make_roadmap_page.py`, `.github/workflows/pages.yml`, `README.md`, `README.fr.md`, les pages
« histoire » (`site/histoire/`, `site/en/story/`), `kmp/tools/validate_menu.py`, `kmp/tools/validate_badges.py`.
Tests : `kmp/tools/test_make_site_pages.py`, `kmp/tools/test_make_roadmap_page.py`, `FeatureCatalogTest`._

Statut : spécifié et **implémenté le 2026-12-06**. Issue : #321. Décision : [wip 0002](https://github.com/SKOHscripts/wip/blob/main/docs/decisions/0002-sites-first.md),
les utilisateurs lisent les sites (choix du propriétaire du 2026-12-06).

## 1. Besoin métier (cahier des charges)

### Objectif / problème

Le README anglais et le README français font chacun près de 1 000 lignes : présentation, apprentissage automatique,
installation, fonctionnalités par chapitre, liste complète, réglages, traduction, développement. Le site n'a que la page
de téléchargement (six langues), l'histoire (FR, EN), les habitudes et la confidentialité. Les utilisateurs arrivent par
le site, pas par GitHub : ce qui les aide doit y être, et le README n'en garde que les titres avec un lien.

Ce changement porte sur le **contenu** : les nouvelles pages reprennent la mise en page actuelle du site, sans refonte
(la passe complète de l'interface est venue avec le thème de la suite, le 2026-12-22 : `site-theme.md`).

### Comportement attendu (utilisateur)

- **Nouvelles pages**, en français et en anglais, dans le menu de toutes les pages du site :

  | Page | Français | Anglais | Contenu (repris du README) |
  |---|---|---|---|
  | Fonctionnalités | `fonctionnalites/` | `en/features/` | « En bref », puis chaque chapitre de « Fonctionnalités » (Notes, Tâches, « À traiter », Ordonnancement, Dépendances, Créneaux et deep work, Temps réel et alertes, Vues, Données, S'y retrouver, Gestion d'équipe, Soutenir, Apparence), puis le tableau « Liste des fonctionnalités » |
  | Apprentissage automatique | `apprentissage/` | `en/machine-learning/` | « Machine learning sur l'appareil » et « Comment l'estimation est choisie » |
  | Installer | `installer/` | `en/install/` | « Installer » : chaque plateforme, mises à jour, vérification |
  | Réglages | `reglages/` | `en/settings/` | « Réglages » |
  | Feuille de route | `feuille-de-route/` | `en/roadmap/` | les prochaines versions et leurs issues, puis les versions publiées |

- **Histoire** : la section « Pourquoi j'ai construit Kairos » du README y renvoie ; les pages existantes la
  racontaient déjà (constat de l'implémentation), elles gagnent seulement l'ancre de « On en parle »
  (`#on-en-parle`, `#mentioned-on`) que le README vise.
- **Autres langues** (ES, DE, RU, IT) : le menu de leurs pages mène aux pages anglaises, marquées « (en anglais) » dans
  leur langue, comme l'histoire aujourd'hui. Leur traduction fait l'objet d'une issue à part.
- **Feuille de route** : elle se régénère à chaque publication du site, depuis les milestones de version ouverts
  (`X.Y.Z`, dans l'ordre) et leurs issues ouvertes et fermées ; chaque issue est un lien, son titre reste en anglais
  (celui de GitHub) ; « Backlog » n'y figure pas. Les versions publiées renvoient vers `CHANGELOG.md` et les releases.
- **README** (anglais et français, section pour section) : gardent l'en-tête, les badges, le pitch et la rangée de
  boutons de téléchargement ; chaque section utilisateur devient son titre, une phrase au plus et un lien vers la page
  du site (« En bref », « Pourquoi j'ai construit Kairos », « Machine learning », « Installer », « Fonctionnalités »,
  « Liste des fonctionnalités », « Réglages », « Feuille de route », « On en parle ») ; « Traduire Kairos », « Développement » et « Licence »
  restent entières. Les badges d'en-tête qui visaient une ancre du README visent la page du site.
- **Liste des fonctionnalités** (décision rouverte, `liste-fonctionnalites.md`) : une fonctionnalité = une carte du
  catalogue, une puce en gras de la page Fonctionnalités et une ligne de son tableau, en anglais et en français ;
  `FeatureCatalogTest` lit les sources de la page au lieu des README.

### Critères de succès

- Les cinq pages existent en français et en anglais, avec le menu complet, et `validate_menu.py` les vérifie
  (`kmp/tools/test_make_site_pages.py::test_pages_et_menu`).
- Le rendu Markdown des pages ne perd rien : titres, listes, tableaux, liens, gras, code
  (`kmp/tools/test_make_site_pages.py::test_rendu_markdown`).
- La feuille de route classe les versions, exclut « Backlog » et lie chaque issue
  (`kmp/tools/test_make_roadmap_page.py::test_versions_et_issues`).
- Chaque carte a sa puce et sa ligne sur la page Fonctionnalités, en anglais et en français (`FeatureCatalogTest`,
  qui lit `site/pages/en/features.md` et `site/pages/fr/features.md`).
- Chaque README garde une rangée de boutons (en tête) et pointe vers chaque page (`validate_badges.py`).
- Aucune ancre de README orpheline : chaque lien `#…` des README vise un titre qui existe encore.

### Hors périmètre

- **Refonte visuelle** : pages dans le style du site (`style.css`), sans nouveau composant (décision wip 0002, point 4) ;
  l'apparence est celle de `site-theme.md` depuis le 2026-12-22.
- **Traduction ES, DE, RU, IT** des nouvelles pages : issue à part.
- **Documentation développeur** (`docs/spec/`, carte du code) : inchangée, déjà publiée.

## 2. Solution technique

### Sources

- `site/pages/<langue>/<page>.md`, `<langue>` ∈ {`fr`, `en`}, `<page>` ∈ {`features`, `machine-learning`, `install`,
  `settings`} : le texte **déplacé** des README (pas recopié), seule source désormais. Plan de `features.md` :
  `# Features`, `## In short`, `## Features in detail` (un `###` par chapitre), `## Feature list` ; en français
  `# Fonctionnalités`, `## En bref`, `## Fonctionnalités en détail`, `## Liste des fonctionnalités`.
- Liens entre sources : chemin relatif (`machine-learning.md`, `features.md#ancre`) ; vers un autre fichier du dépôt :
  chemin relatif depuis la source, réécrit en adresse GitHub ; ce qui n'existe que dans le README (« Traduire Kairos »)
  : son adresse GitHub écrite telle quelle.

### Génération des pages (`kmp/tools/make_site_pages.py`)

- Bibliothèque standard seulement. `PATHS` associe chaque page à son dossier : `fonctionnalites/`, `installer/`,
  `feuille-de-route/`, `apprentissage/`, `reglages/` en français (à la racine, comme la page de téléchargement), et
  `en/features/`, `en/install/`, `en/roadmap/`, `en/machine-learning/`, `en/settings/` en anglais. `MARKDOWN_PAGES` :
  les quatre pages écrites en Markdown ; `DESCRIPTIONS` : la `meta description` de chacune des cinq.
- **Rendu** (`Renderer`, `markdown(text, href)` → HTML et ancres) : titres avec ancre à la GitHub (`slug`, doublons
  suffixés `-1`, `-2`), paragraphes, listes imbriquées (puces et numérotées), tableaux, citations, blocs de code,
  gras, italique, code, liens, images, `<https://…>`. Le même rendu existe dans wip (tools/make_portal.py) jusqu'au
  générateur commun (wip #18).
- **Liens** (`make_href`) : une autre source devient le lien relatif vers sa page (l'ancre est vérifiée contre les
  titres de la page cible, d'où deux passages dans `build`) ; un autre fichier du dépôt devient son adresse GitHub
  (`blob` ou `tree`, branche `main`) ; un fichier absent est une erreur ; une adresse externe ou une ancre restent.
- **Gabarit** (`page`) : `<html lang>`, titre « Kairos · <titre> », description, favicon, `hreflang` vers l'autre
  langue, en-tête avec l'icône, le **menu copié de la page de téléchargement de la langue** (`site_menu` : ses liens
  relatifs recalculés depuis le dossier de la page, l'entrée courante en `aria-current`), lien vers l'autre langue,
  `<main class="story doc">`, pied de page (licence, code source). Le menu n'existe que dans le site assemblé : d'où
  l'appel des scripts **après** l'assemblage dans `pages.yml`, et un menu vide sous `--check`.
- **Vérification** (`build`, lève `Errors` avec toutes les erreurs) : source absente dans une langue, lien cassé,
  ancre inconnue, HTML brut ou bloc Mermaid (`outside_subset` : le site n'a pas de script). `--check` vérifie sans
  écrire ; `<dossier>` écrit les huit pages.
- **Styles** : les pages portent `main class="frame story doc"` ; leur apparence (texte, listes, blocs de code, tableaux
  dans la carte de tableau de la suite, qui défile horizontalement sous 360 dp) est celle de `site-theme.md`.

### Feuille de route (`kmp/tools/make_roadmap_page.py`)

- `fetch(api)` lit par `gh api` les milestones ouverts dont le titre est une version `X.Y.Z`, puis leurs issues
  (`state=all`, pages de 100, pull requests écartées). `versions(data)` trie par version et écarte « Backlog » et tout
  autre titre. `body(data, lang)` : un `h2` lié au milestone par version, « n issue(s) fermée(s) sur m », une liste
  des issues par numéro, chacune liée, son titre en `lang="en"`, les fermées marquées « (fait) » / « (done) » ; puis
  « Versions publiées » (liens vers `CHANGELOG.md` et les releases) et un lien pour ouvrir une issue. Même gabarit
  (`make_site_pages.page`).
- `python3 kmp/tools/make_roadmap_page.py <dossier>` lit GitHub ; `--from FICHIER` lit une réponse enregistrée (tests).

### Publication et vérifications

- **`pages.yml`** : après la page des habitudes, les étapes « Pages utilisateur » (`make_site_pages.py`) et « Feuille de
  route » (`make_roadmap_page.py`, `GH_TOKEN`). Déclencheurs : les deux scripts s'ajoutent aux chemins (`site/**`
  couvrait déjà les sources), et un `schedule` quotidien (`41 4 * * *`) tient la feuille de route à jour.
  Permission ajoutée : `issues: read` (milestones et issues).
- **`metadata.yml`** (sans filtre de chemins) : `make_site_pages.py --check` après `validate_menu.py`.
- **Barre de la suite** (2026-12-17, #315) : les pages utilisateur et la feuille de route la reçoivent comme toutes les
  pages, à l'étape « Barre de la suite » qui suit la feuille de route dans `pages.yml` ; elles entrent dans l'index de
  recherche du site, en français et en anglais (`publication.md` § Barre de la suite et recherche).
- **Menu** (`validate_menu.py`, `publication.md` § Menu du site) : onze entrées dans l'ordre Télécharger,
  Fonctionnalités, Installer, Feuille de route, Apprentissage, Réglages, Histoire, Version web, Carte du code, Code
  source, Soutenir (douze depuis le 2026-12-18 : Spécifications après Carte du code, #314), sur les neuf pages versionnées ; en espagnol, allemand, russe et italien, les cinq entrées
  nouvelles mènent aux pages anglaises (`hreflang="en"`), marquées « (en inglés) », « (auf Englisch) »,
  « (на английском) », « (in inglese) ». La carte du code (gabarit `kmp/tools/code-map.html`) suit, en anglais.
- **README** : `validate_badges.py` attend une rangée de boutons par README (l'en-tête) ;
  `test_make_site_pages.py::test_readme_renvoie_au_site` vérifie que chaque README garde ses titres, renvoie à chaque
  page et n'a aucune ancre `#…` orpheline.
- **`FeatureCatalogTest`** : `readme()` lit `site/pages/en/features.md`, entre « ## Features in detail » et
  « ## Feature list » ; `readmeTableMatchesCatalog` lit `site/pages/en/features.md` (« ## Feature list ») et
  `site/pages/fr/features.md` (« ## Liste des fonctionnalités »). `README_FEATURES` garde son nom.

### Traçabilité

| Exigence | Code | Test |
|---|---|---|
| Cinq pages FR/EN, menu complet | `make_site_pages.build`, `page`, `site_menu` ; `make_roadmap_page.build` ; `validate_menu.py` | `test_make_site_pages.py::test_pages_et_menu`, `validate_menu.py` |
| Rendu sans perte | `Renderer`, `markdown`, `inline` | `test_make_site_pages.py::test_rendu_markdown` |
| Liens, ancres, sous-ensemble | `make_href`, `outside_subset` | `test_make_site_pages.py::test_check_signale_les_erreurs`, `test_sources_du_depot` |
| Feuille de route | `fetch`, `versions`, `body` | `test_make_roadmap_page.py` (trois tests) |
| Une carte, une puce, une ligne | `FeatureCatalog.README_FEATURES`, `site/pages/*/features.md` | `FeatureCatalogTest` |
| README : titres et liens, boutons | `README.md`, `README.fr.md`, `validate_badges.py` | `test_readme_renvoie_au_site`, `validate_badges.py` |

### Décisions et pièges tracés

- **Le site d'abord** (propriétaire, 2026-12-06, décision wip 0002) : le README garde titres et liens. Écarté : garder
  le README comme documentation principale et le site en miroir (deux copies qui divergent).
- **Liste des fonctionnalités sur le site** (propriétaire, 2026-12-06) : rouvre la décision « une puce et une ligne du
  README » de `liste-fonctionnalites.md` ; le test suit la page. Écarté : garder la liste aussi au README.
- **Français et anglais d'abord** (propriétaire, 2026-12-06) : les quatre autres langues mènent aux pages anglaises.
  Écarté : tout traduire d'emblée. Traduction : issue #323.
- **Markdown plutôt que HTML écrit à la main** (2026-12-06) : environ 900 lignes par langue, qu'on enrichit à chaque
  version ; le Markdown se relit et se modifie comme le README d'aujourd'hui. Écarté : HTML à la main comme l'histoire.
- **Bibliothèque standard** (2026-12-06), comme les autres scripts de `kmp/tools/`. Écarté : `markdown-it-py`.
- **Feuille de route générée depuis GitHub** (2026-12-06) : les milestones sont la source de la planification ;
  `docs/ROADMAP.md` reste le document interne du circuit. Écarté : une page tenue à la main. Le README gagne une
  section « Roadmap » / « Feuille de route » (titre, phrase, lien) pour que la page ait son entrée.
- **Le schéma Mermaid devient une liste numérotée** (2026-12-06) : le site n'a pas de script et n'en aura pas pour un
  schéma ; les étapes de l'estimation se lisent aussi bien en liste. Le contrôle refuse tout bloc Mermaid.
- **Pas de rangée de badges sur la page Installer** (2026-12-06) : le bloc `<p>` de badges du README était du HTML brut ;
  la page de téléchargement porte déjà les boutons. Le README garde sa rangée d'en-tête.
- **Le menu est copié de la page de téléchargement** (2026-12-06) plutôt que redéfini en Python : une seule source pour
  ses libellés (les pages versionnées, vérifiées par `validate_menu.py`). Piège : sans site assemblé, pas de menu.
- **Les ancres suivent GitHub** (2026-12-06) : un lien `features.md#ancre` écrit pour GitHub marche sur le site.
- **Mentions historiques du README** : les specs écrites avant le 2026-12-06 qui parlent de « la section X du README »
  désignent désormais la page du site qui a reçu la section (Fonctionnalités, Installer, Apprentissage, Réglages) ;
  elles ne sont réécrites que lorsqu'on y touche, sauf les règles en vigueur (`liste-fonctionnalites.md`,
  `publication.md`, `conseils.md`), mises à jour ici.

### Impacts reportés sur les autres specs

- `liste-fonctionnalites.md` : README → page Fonctionnalités du site (besoin, critères, solution, décisions).
- `publication.md` : § Menu du site (onze entrées), § Boutons de téléchargement (une rangée par README).
- `conseils.md` : la concordance avec « le README » devient la concordance avec la page Fonctionnalités.
- `estimateur-modele.md` : le schéma de l'estimation est une liste sur la page Apprentissage.
- `carte-du-code.md` : le menu de la carte du code a onze entrées.
- `CLAUDE.md` (§ Les quatre étapes) : étape 4, une fonctionnalité = carte, puce et ligne de la page Fonctionnalités.
