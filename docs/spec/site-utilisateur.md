# Site utilisateur : le contenu passe du README au site

_Rôle : mettre sur le site tout ce qui sert à l'utilisateur (fonctionnalités, utilisation, apprentissage automatique,
installation, réglages, feuille de route, histoire), et réduire les README à leurs titres et à des liens vers le site.
Fichiers couverts : `site/pages/fr/*.md`, `site/pages/en/*.md`, `kmp/tools/make_site_pages.py`,
`kmp/tools/make_roadmap_page.py`, `.github/workflows/pages.yml`, `README.md`, `README.fr.md`, les pages
« histoire » (`site/histoire/`, `site/en/story/`), `kmp/tools/validate_menu.py`, `kmp/tools/validate_badges.py`.
Tests : `kmp/tools/test_make_site_pages.py`, `kmp/tools/test_make_roadmap_page.py`, `FeatureCatalogTest`._

Statut : spécifié le 2026-12-06, non implémenté. Issue : #321. Décision : [wip 0002](https://github.com/SKOHscripts/wip/blob/main/docs/decisions/0002-sites-first.md),
les utilisateurs lisent les sites (choix du propriétaire du 2026-12-06).

## 1. Besoin métier (cahier des charges)

### Objectif / problème

Le README anglais et le README français font chacun près de 1 000 lignes : présentation, apprentissage automatique,
installation, fonctionnalités par chapitre, liste complète, réglages, traduction, développement. Le site n'a que la page
de téléchargement (six langues), l'histoire (FR, EN), les habitudes et la confidentialité. Les utilisateurs arrivent par
le site, pas par GitHub : ce qui les aide doit y être, et le README n'en garde que les titres avec un lien.

Ce changement porte sur le **contenu** : les nouvelles pages reprennent la mise en page actuelle du site, sans refonte
(une passe complète de l'interface viendra avec le thème de la suite).

### Comportement attendu (utilisateur)

- **Nouvelles pages**, en français et en anglais, dans le menu de toutes les pages du site :

  | Page | Français | Anglais | Contenu (repris du README) |
  |---|---|---|---|
  | Fonctionnalités | `fonctionnalites/` | `en/features/` | « En bref », puis chaque chapitre de « Fonctionnalités » (Notes, Tâches, « À traiter », Ordonnancement, Dépendances, Créneaux et deep work, Temps réel et alertes, Vues, Données, S'y retrouver, Gestion d'équipe, Soutenir, Apparence), puis le tableau « Liste des fonctionnalités » |
  | Apprentissage automatique | `apprentissage/` | `en/machine-learning/` | « Machine learning sur l'appareil » et « Comment l'estimation est choisie » |
  | Installer | `installer/` | `en/install/` | « Installer » : chaque plateforme, mises à jour, vérification |
  | Réglages | `reglages/` | `en/settings/` | « Réglages » |
  | Feuille de route | `feuille-de-route/` | `en/roadmap/` | les prochaines versions et leurs issues, puis les versions publiées |

- **Histoire** : les pages existantes gagnent la section « Pourquoi j'ai construit Kairos » du README.
- **Autres langues** (ES, DE, RU, IT) : le menu de leurs pages mène aux pages anglaises, marquées « (en anglais) » dans
  leur langue, comme l'histoire aujourd'hui. Leur traduction fait l'objet d'une issue à part.
- **Feuille de route** : elle se régénère à chaque publication du site, depuis les milestones de version ouverts
  (`X.Y.Z`, dans l'ordre) et leurs issues ouvertes et fermées ; chaque issue est un lien, son titre reste en anglais
  (celui de GitHub) ; « Backlog » n'y figure pas. Les versions publiées renvoient vers `CHANGELOG.md` et les releases.
- **README** (anglais et français, section pour section) : gardent l'en-tête, les badges, le pitch et la rangée de
  boutons de téléchargement ; chaque section utilisateur devient son titre, une phrase au plus et un lien vers la page
  du site (« En bref », « Pourquoi j'ai construit Kairos », « Machine learning », « Installer », « Fonctionnalités »,
  « Liste des fonctionnalités », « Réglages », « On en parle ») ; « Traduire Kairos », « Développement » et « Licence »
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

- **Refonte visuelle** : pages dans le style actuel (`style.css`), sans nouveau composant (décision wip 0002, point 4).
- **Traduction ES, DE, RU, IT** des nouvelles pages : issue à part.
- **Documentation développeur** (`docs/spec/`, carte du code) : inchangée, déjà publiée.

## 2. Solution technique

### Sources et génération

- **Sources** : `site/pages/<langue>/<page>.md` (`features`, `machine-learning`, `install`, `settings`), en Markdown,
  dans le sous-ensemble que le README utilise déjà (titres, paragraphes, listes, tableaux, gras, italique, code, liens,
  images). Le texte est **déplacé** du README, pas recopié : la source unique devient la page.
- **`kmp/tools/make_site_pages.py <dossier du site assemblé>`** (bibliothèque standard seulement, comme
  `make_habits_page.py`) : rend chaque source dans le gabarit des pages du site (en-tête, menu, pied de page), écrit
  `fonctionnalites/index.html`, `en/features/index.html`, etc. `--check` vérifie sans écrire : source présente dans les
  deux langues, liens relatifs valides, Markdown hors sous-ensemble signalé.
- **`kmp/tools/make_roadmap_page.py <dossier du site assemblé>`** : lit les milestones et leurs issues par `gh api`
  (jeton de `pages.yml`), écrit `feuille-de-route/index.html` et `en/roadmap/index.html`. Sans réseau (`--from FICHIER`),
  il lit une réponse enregistrée : c'est ainsi que le testent ses tests.
- **`pages.yml`** appelle les deux scripts après `make_habits_page.py`, et se déclenche aussi sur `site/pages/**`. La
  feuille de route se met à jour à chaque publication et au moins une fois par jour (`schedule`).

### Tests et vérifications modifiés

- `FeatureCatalogTest` : `readme()` devient la lecture de `site/pages/en/features.md` ; `readmeTableMatchesCatalog` lit
  `site/pages/en/features.md` (« ## Feature list ») et `site/pages/fr/features.md` (« ## Liste des fonctionnalités »).
  `README_FEATURES` garde son nom (les fonctionnalités de la page), pour ne pas toucher aux autres tests.
- `validate_menu.py` : les entrées du menu passent de six à onze (Télécharger, Fonctionnalités, Installer, Feuille de
  route, Apprentissage, Réglages, Histoire, Version web, Carte du code, Code source, Soutenir), dans l'ordre.
- `validate_badges.py` : une rangée de boutons par README (en tête) au lieu de deux.
- `metadata.yml` : se déclenche aussi sur `site/pages/**`.

### Décisions et pièges tracés

- **Le site d'abord** (propriétaire, 2026-12-06, décision wip 0002) : le README garde titres et liens. Écarté : garder
  le README comme documentation principale et le site en miroir (deux copies qui divergent).
- **Liste des fonctionnalités sur le site** (propriétaire, 2026-12-06) : rouvre la décision « une puce et une ligne du
  README » de `liste-fonctionnalites.md` ; le test suit la page. Écarté : garder la liste aussi au README.
- **Français et anglais d'abord** (propriétaire, 2026-12-06) : les quatre autres langues mènent aux pages anglaises.
  Écarté : tout traduire d'emblée.
- **Markdown plutôt que HTML écrit à la main** (2026-12-06) : environ 900 lignes par langue, qu'on enrichit à chaque
  version ; le Markdown se relit et se modifie comme le README d'aujourd'hui. Écarté : HTML à la main comme l'histoire.
- **Bibliothèque standard** (2026-12-06), comme les autres scripts de `kmp/tools/`. Écarté : `markdown-it-py`.
- **Feuille de route générée depuis GitHub** (2026-12-06) : les milestones sont la source de la planification ;
  `docs/ROADMAP.md` reste le document interne du circuit. Écarté : une page tenue à la main.

### Impacts sur les autres specs (à reporter à l'implémentation)

- `liste-fonctionnalites.md` : README → page Fonctionnalités du site (besoin, critères, solution, décisions).
- `publication.md` : § Page de téléchargement (nouvelles pages, menu à onze entrées), § Boutons de téléchargement (une
  rangée par README), § Badges d'état du README (cibles).
- `conseils.md` : la concordance avec « le README » devient la concordance avec la page Fonctionnalités.
- `CLAUDE.md` : étape 4 « Documenter sur le site » ; la règle d'une fonctionnalité (carte, puce, ligne) vise le site.
