# Code map

_Role: give the organisation of the Kairos code (modules, packages, files, dependencies between packages, and the
specs that describe them) as a compact index for coding agents and a public page that updates itself. The generator is
the suite's, in the `wip` submodule ([its spec](https://github.com/SKOHscripts/wip/blob/main/docs/spec/code-map.md));
this spec covers what is Kairos's own. Files covered: `code-map.json`, `kmp/tools/code-map.html`,
`kmp/tools/test_code_map_page.py`, `.github/workflows/pages.yml` (step "Carte du code"), `.github/workflows/metadata.yml` ("Kairos checks"), `CLAUDE.md` (§ Carte du code),
`README.md` and `README.fr.md` (link in the documents section). Tests: `kmp/tools/test_code_map_page.py`
(`python3 -m unittest discover -s kmp/tools -p 'test_*.py'`)._

Status: implemented on 2026-11-15 (owner's request); generator moved to wip on 2026-12-14
([#313](https://github.com/SKOHscripts/Kairos/issues/313), SKOHscripts/wip#17). Rewritten in the common format of the
suite on the same day (decision 0004 of SKOHscripts/wip). Suite bar and theme choice on 2026-12-17
([#315](https://github.com/SKOHscripts/Kairos/issues/315)).

## 1. Business need

### Problem and goal

- **Coding agents** must locate a feature without reading dozens of files: for each package, its files, what they
  declare, what the package depends on, and which spec describes it.
- **Contributors and curious readers** want to see how the repository is organised at a glance, without cloning it or
  installing a tool, on a public page that is always up to date.
- **One generator for the suite**: Kairos and HERMES each kept a copy, and the copies drifted.

### Users and roles

Contributors and coding agents read the index and the page; the "Pages" workflow publishes the page.

### Requirements

- **R1.** `python3 wip/tools/make_code_map.py --index [filter]`, run from the root, writes the index of the Kotlin
  production code of `kmp/core`, `kmp/data`, `kmp/ui`, `kmp/androidApp`, `kmp/desktopApp` and `kmp/webApp`, with
  package names without `com.skohscripts.kairos.`.
- **R2.** The page `https://skohscripts.github.io/Kairos/code/` shows one column per module in the order of their
  dependencies (`core`, `data`, `ui`, then the three applications), one box per package, and a curve when a package
  imports another; selecting a package highlights what it depends on and what depends on it, and dims the rest. Below,
  the list of packages, each one folding: its files (link to GitHub at the published commit, line count, top-level
  declarations, specs), its dependencies and its specs. A search filters packages, files and declarations. The page
  shows the commit it was generated from.
- **R3.** The page is in English, carries the site's header and menu (twelve entries since 2026-12-18, "Code map" current, "Web version"
  as on the other pages, `publication.md` § Menu du site) and the site's look (`site-theme.md`), and loads nothing from a third party.
  It carries the suite bar of the site, and its light or dark theme follows the reader's choice in that bar, or the
  system without one (`publication.md` § Barre de la suite et recherche); readable at 360 px (the graph scrolls horizontally, the list does not).
- **R4.** The page is regenerated at each publication of the site, from `main`.
- **R5.** "Kairos checks" runs `python3 wip/tools/make_code_map.py --check` on every pull request and every push to
  `main`: a spec that cites a file, a function or a test that does not exist fails the check. The modules that no spec
  cites are a warning, not a failure. A spec whose status line says "not implemented" is skipped (rule of the
  generator).

### Business rules and data

- `code-map.json`: the repository URL, the six source directories in column order, the prefix
  `com.skohscripts.kairos.`, a "package" graph and the template `kmp/tools/code-map.html`.
- The template holds the page's chrome (header, menu, style, script) and the generator's placeholders; its menu keeps
  `@@WEB@@`, which `pages.yml` fills like on the other pages.
- A file is linked to a spec when the spec cites it (full path, path tail or bare name), and a package to the specs of
  its files; a file that no spec cites is marked "no spec": a lead for bijectivity.

### Errors and edge cases

- `wip/` empty (clone without submodules): the command fails with "No such file"; run `git submodule update --init`.
- An import of generated code (`Res`, `KairosBuild`) is not a dependency: no source file declares it.

### Non-functional requirements

- Standard library only; well under a second for the whole code.

### Success criteria

- R1, R2: the generator's tests in wip (tools/test_make_code_map.py of SKOHscripts/wip), and its parity check on
  this repository on 2026-12-14 (same packages, files, declarations and spec links as the former generator).
- R3: placeholders, no third-party resource, the menu
  (`kmp/tools/test_code_map_page.py::CodeMapPageTest::test_holds_the_generator_placeholders`,
  `kmp/tools/test_code_map_page.py::CodeMapPageTest::test_is_self_contained`,
  `kmp/tools/test_code_map_page.py::CodeMapPageTest::test_carries_the_site_menu`,
  `kmp/tools/test_code_map_page.py::CodeMapPageTest::test_honours_the_theme_choice`); the bar itself is checked with
  the other pages (`kmp/tools/test_make_suite_bar.py::SuiteBarTest::test_every_page_carries_the_bar`).
- R4: the "Pages" workflow is green on `main`, and the page shows the published commit.
- R5: `python3 wip/tools/make_code_map.py --check` reports 0 errors on the repository (checked on 2026-12-17, after the 31
  broken citations of #331 were fixed), and the "Kairos checks" run is green.

### Out of scope / deferred

- A call graph between functions: heavy and fragile without a compiler (owner's choice of 2026-11-15).
- Tests, resources and generated code outside the source sets.
- An index committed to the repository, or a map per branch or pull request.
- Giving every module a spec: the "cited by no spec" warnings of `--check` stay warnings.

## 2. Technical solution

### Design

- The generator of the suite (make_code_map.py, in the `wip` submodule), at the pinned commit, reads `code-map.json`.
- `kmp/tools/code-map.html`: the former page of kmp/tools/make_code_map.py (fonts, palette of the charter, header,
  menu, search script), turned into a template.
- `pages.yml`, step "Carte du code": checkout with `submodules: true`, then
  `python3 wip/tools/make_code_map.py --html "$RUNNER_TEMP/site/code/index.html" --stamp "$GITHUB_SHA"`, then `@@WEB@@`
  replaced by the web entry and a check that no placeholder is left.
- `metadata.yml`, job `metadata` (checkout with `submodules: true`): the step `python3 wip/tools/make_code_map.py --check`,
  without a path filter, like the other quick checks.

### Data model and migrations

None.

### Interfaces

| Command | Effect |
|---|---|
| `python3 wip/tools/make_code_map.py --index <filter>` | Index for agents (`CLAUDE.md` § Carte du code). |
| `python3 wip/tools/make_code_map.py --html <file> --stamp <commit>` | The page, from the template. |
| `python3 wip/tools/make_code_map.py --check` | Exit 1 and one `error:` line per citation of a spec that matches no code; warnings for modules without spec. |

### Traceability

| Req. | Code | Tests |
|------|------|-------|
| R1 | `code-map.json` | wip tools/test_make_code_map.py |
| R2 | `code-map.json`, `kmp/tools/code-map.html` | wip tools/test_make_code_map.py |
| R3 | `kmp/tools/code-map.html` | `kmp/tools/test_code_map_page.py::CodeMapPageTest` |
| R4 | `.github/workflows/pages.yml` | the workflow run |
| R5 | `.github/workflows/metadata.yml` | the "Kairos checks" run; wip tools/test_make_code_map.py for the generator |

### Decisions and pitfalls

- **In-house generator rather than a plugin** (owner's choice of 2026-11-15): a page that updates itself is produced by
  CI, and the same script gives the agents' index, one source.
- **Packages and files, no call graph** (owner's choice of 2026-11-15): readable and stable from one commit to the next.
- **The generator of wip, the page of Kairos** (2026-12-14, #313): Kairos keeps its menu, fonts and colours in its
  template, so wip holds no tool's identity.
- **Links at the published commit** (2026-12-14): the former page linked to `main`; a page published from a commit now
  links to the files as they were.
- **Imports of generated code are not dependencies** (2026-12-14): the former generator matched them by package
  prefix, which added 17 dependency lines toward `core` and `ui` that do not exist in the sources.
- **The page embeds only the links between packages** as JSON: files, declarations and specs are already in the HTML
  (embedding everything doubled the weight, about 410 KB against 330 KB).
- **Dark colours under the suite bar's two selectors** (2026-12-17, #315): `:root[data-theme="dark"]`, and
  `:root:not([data-theme="light"])` inside `prefers-color-scheme: dark`, as the bar's integration contract asks
  (SKOHscripts/wip `suite-bar.md`, Interfaces, step 4). Rejected: the former block under `prefers-color-scheme` alone,
  which ignored the reader's choice. The page is not in the site's search index (`publication.md` § Décisions).
  The template's search field style is scoped to its own field (`#q`), so that it does not reach the bar's field.
  Since 2026-12-22 the template defines no colour at all: light and dark come from the suite's tokens, which carry
  these two selectors (`site-theme.md` R1), and the page links the site's `style.css` for the header and the menu.
- **A second page under `docs/code/`** (2026-12-18, #314): the specifications site publishes the same map with its own
  chrome, because its generator links every cited file to it (`publication.md` § Site des spécifications). This page,
  `code/`, stays the one of the site's menu.
- **Triggers of `pages.yml`**: `androidApp` and `desktopApp` stay out of the triggers (they do not change the download
  page); their map updates at the next publication. The specs, the template, `code-map.json` and the `wip` pin trigger
  the publication.

### Open questions

None.

### Impacts on existing specs

- `publication.md` § Menu du site: the menu of the code map is checked by `test_code_map_page.py`.
- `architecture.md` § tools: `code-map.html` replaces make_code_map.py.
