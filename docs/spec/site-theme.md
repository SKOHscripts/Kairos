# Suite theme on the Kairos site

_Role: give every page of the Kairos site the look of the [wip] suite: its colours, fonts, header, buttons, cards and
tables, in light and dark. Files covered: `site/style.css` (the site's own layout), `kmp/tools/code-map.html` (the code
map's own rules), `kmp/tools/make_suite_bar.py` (`with_bar`, which links the shared components), the header, footer,
button and table markup of the hand-written pages of `site/` and of the templates of `kmp/tools/make_site_pages.py` and
`kmp/tools/make_science_pages.py`, `.github/workflows/pages.yml` (no font copied). Tests:
`kmp/tools/test_site_theme.py`, `kmp/tools/test_code_map_page.py`._

Status: implemented on 2026-12-22. Ticket: #316.

## 1. Business need

### Problem and goal

A visitor moves between the portal of the suite, the HERMES site and the Kairos site through the suite bar. Until
2026-12-22 the Kairos site kept its own look: the "ocean" Material palette, Roboto, its own header, outlined cards and
buttons. The three sites did not read as one suite, and each colour of the site had to be kept in step by hand, in
light and in dark. The owner chose the full suite theme for the Kairos site, with menus and elements that match the
other sites (2026-12-22). What the pages say does not change (`publication.md`, `site-utilisateur.md`): only how they
look.

### Users and roles

- **Visitor**: reads the site in a browser, on a phone or a computer, in light or dark, with or without JavaScript.
- **Contributor**: writes or generates a page, and gets the suite's look without writing a colour or a font.

### Requirements

- **R1.** Every colour, font, text size, radius and space of a page comes from the theme tokens of the suite, at the
  pinned version of wip. The site's stylesheet and the code map's own rules name no colour and no font, and define no
  light or dark theme of their own: light and dark follow the choice made in the suite bar, or the system without one.
- **R2.** When the site is assembled, every page loads the suite's tokens, then the suite's shared components, then
  the site's stylesheet, in this order and from the site itself.
- **R3.** Every page wears the header of the suite: the logo and the name, the language links at the end of the first
  row, then the menu as a row of links where the current entry is bold and not underlined, and a separator below.
  Under 720 px the menu folds behind a "Menu" button that opens the same entries as a list, without JavaScript. The
  content sits in the suite's page frame, and a page's footer is the suite's.
- **R4.** Every button is a primary or a secondary button of the suite, every card is the suite's card, and every
  table of a generated page is the suite's data table in its card. A page has at most one tinted block, in the
  suite's selection colour: the card of the visitor's system on a download page, the quote on a story page.
- **R5.** The site serves no font of its own: the text uses the system font of the suite's tokens, and the monospace
  is the suite's, served with the suite's files.

### Business rules and data

- **Tokens and components**: `suite/tokens.css` and `suite/theme.css`, written into the site at assembly from the
  pinned wip (`publication.md` § Barre de la suite et recherche; `docs/spec/theme.md` of SKOHscripts/wip).
- **Widths**: the menu is a row from 720 px and a button below; under 480 px the title of a download page takes a
  smaller size and the captures are 180 px wide (220 px above). Reading text keeps the suite's measure (70 characters);
  cards, figures and tables take the width of the frame.
- **Targets**: an entry of the folded menu is 48 px high, the "Menu" button and the download buttons 40 px, the other
  buttons the suite's 36 px. The download badges stay 56 px high.
- **Mark of the visitor's system**: unchanged, `os.js` adds `current` to one card (`publication.md`); the card then
  takes the selection colour and its secondary buttons the card colour, so that they stay visible on it.

### Errors and edge cases

- **Without JavaScript**: no card is marked as the visitor's system and the pages follow the system's light or dark
  (the theme button belongs to the suite bar); the menu still folds and opens.
- **A page opened from the sources** (`site/` or a generator's output before assembly): it has no colour and no shared
  component, since the suite's files are only written at assembly. Preview the assembled site.
- **A token renamed or removed by a later wip**: the check of R1 fails when the pin moves, before any page loses a
  colour.
- **Twelve menu entries on a narrow computer window** (720 px to about 1,150 px): the row wraps onto a second line.
- **Long button label in a narrow card** ("Microsoft Store (recommended)"): the label wraps inside the button.

### Non-functional requirements

- **Privacy**: nothing is loaded from another site (`publication.md`, `test_nothing_from_another_origin`), and the site
  stops serving the three Roboto files.
- **Accessibility**: contrasts are the tokens' (checked in wip); the focus ring is the suite's; the menu and its
  current entry keep their markup (`validate_menu.py`).
- **Languages**: no text is added.

### Success criteria

- R1: the two stylesheets hold no hexadecimal, `rgb()` or `hsl()` colour, no `@font-face`, no font name, no theme
  selector and no variable of their own, and every token they use exists in the pinned wip
  (`kmp/tools/test_site_theme.py::SiteThemeTest::test_stylesheets_take_every_colour_and_font_from_the_tokens`); the code
  map template defines no dark theme (`kmp/tools/test_code_map_page.py::CodeMapPageTest::test_honours_the_theme_choice`).
- R2: on the site assembled as the workflow does, each page links the three files once, in order
  (`kmp/tools/test_site_theme.py::SiteThemeTest::test_every_page_loads_the_shared_components_before_the_site_stylesheet`);
  the code map template links only the site's stylesheet
  (`kmp/tools/test_code_map_page.py::CodeMapPageTest::test_is_self_contained`).
- R3: each page has one shared header, one framed content, the menu row and the "Menu" button, and a shared footer when
  it has one (`kmp/tools/test_site_theme.py::SiteThemeTest::test_every_page_wears_the_shared_header_and_footer`).
- R4: every button carries one of the two shared classes, every table is a shared data table, and the site's stylesheet
  does not redefine the button or the card
  (`kmp/tools/test_site_theme.py::SiteThemeTest::test_buttons_cards_and_tables_are_the_shared_components`).
- R5: the workflow copies no font and no page asks for one
  (`kmp/tools/test_site_theme.py::SiteThemeTest::test_the_site_serves_no_font_of_its_own`).
- Looked at on 2026-12-22 in Chromium, on the assembled site: download, features, install, story, roadmap, code map and
  habits pages, at 1,280 px in light and dark and at 390 px in light, the opened "Menu" list and a table at 390 px.

### Out of scope / deferred

- **Download badges, link preview images, installation icons**: they keep their colours (see the decisions below).
- **The application's own theme**: `style-cadran.md` and `navigation-theme.md`.
- **The specifications site** under `docs/`: it is built by the generator of wip, already on the suite theme.
- **The content of the pages and of the menu**: `publication.md` and `site-utilisateur.md`.

## 2. Technical solution

### Design

- **Assembly**: `with_bar` of `kmp/tools/make_suite_bar.py` inserts, before the page's first stylesheet, the head of
  the suite bar (tokens, bar styles, theme script) and then a link to `suite/theme.css`; the site's `style.css` comes
  after. The suite's files are written under `suite/` by the same step, as before.
- **`site/style.css`**: layout only, on tokens. The header's own parts (logo size, name, the menu on its own row, the
  folded menu and its floating list), the download page (title, badges, the grids of cards, the tinted card of the
  visitor's system, the row of captures, the notes), and the reading pages (`.story`: measure, quote, figures,
  timeline, quotation, code block; a table card there has no height limit, the page scrolls).
- **Markup**: `<header class="site-header frame">`, `<main class="frame …">`, `<footer class="site-footer frame">`,
  `<nav class="langs lang">` (the suite pushes `.lang` to the end of the row), `button button-primary` and
  `button button-secondary` (the "Menu" summary is a secondary button), `<div class="table-card"><table class="data">`
  in `kmp/tools/make_site_pages.py`. `nav.menu` and `details.menu-narrow` keep their names: `validate_menu.py` and the
  generators that copy the menu read them.
- **Code map**: `kmp/tools/code-map.html` links `../style.css` for the header and keeps, inline, only the rules of the
  graph and of the list, on tokens; its search field is the suite's field.
- **Fonts**: `.github/workflows/pages.yml` no longer copies the application's Roboto files into the site.

### Data model and migrations

None.

### Interfaces

None: no option, no file format. The tokens available are those of `wip/tools/suite/tokens.css` at the pin.

### Traceability

| Req. | Code | Tests |
|------|------|-------|
| R1 | `site/style.css`, `kmp/tools/code-map.html` | `kmp/tools/test_site_theme.py::SiteThemeTest::test_stylesheets_take_every_colour_and_font_from_the_tokens`, `kmp/tools/test_code_map_page.py::CodeMapPageTest::test_honours_the_theme_choice` |
| R2 | `kmp/tools/make_suite_bar.py`, `kmp/tools/code-map.html` | `kmp/tools/test_site_theme.py::SiteThemeTest::test_every_page_loads_the_shared_components_before_the_site_stylesheet`, `kmp/tools/test_code_map_page.py::CodeMapPageTest::test_is_self_contained` |
| R3 | `site/style.css`, `kmp/tools/make_site_pages.py`, `kmp/tools/make_science_pages.py`, `kmp/tools/code-map.html` | `kmp/tools/test_site_theme.py::SiteThemeTest::test_every_page_wears_the_shared_header_and_footer` |
| R4 | `site/style.css`, `kmp/tools/make_site_pages.py`, `kmp/tools/make_science_pages.py` | `kmp/tools/test_site_theme.py::SiteThemeTest::test_buttons_cards_and_tables_are_the_shared_components` |
| R5 | `.github/workflows/pages.yml` | `kmp/tools/test_site_theme.py::SiteThemeTest::test_the_site_serves_no_font_of_its_own` |

### Decisions and pitfalls

- **Full suite theme, not the application's palette** (2026-12-22, owner's choice, #316): the site takes the colours,
  radii and system font of the suite's tokens, like the portal. Rejected: keeping the ocean palette and Roboto with the
  suite bar only on top, which left three sites with two looks.
- **Installation icons kept as they are** (2026-12-22, owner's choice, #316): the logo on the deep ocean background
  stays the icon of the application, of the page and of the stores; no icon is redrawn for the suite theme.
- **Download badges and link preview images unchanged** (2026-12-22): the badges are also shown by the READMEs on
  GitHub, on a light or a dark page, and were drawn for both (`publication.md` § Boutons de téléchargement); the
  preview images are seen outside the site. Neither reads the tokens.
- **The menu keeps its fold under 720 px** (2026-12-22): the portal's header has five entries and wraps; twelve entries
  would fill a phone's first screen. The fold stays `details`/`summary`, without JavaScript, and the open list is the
  only floating element of the header, so the only one with a shadow.
- **The menu sits on its own row at every width** (2026-12-22): next to the name, the row broke at a different place on
  each page, since the language links differ (five on a download page, one elsewhere).
- **Components are linked at assembly, not in the sources** (2026-12-22): the suite's files exist only in the
  assembled site, at the pinned version, so a link written in a source page would point at nothing in the repository.
  The price: a source page opened directly has layout but no colour.
- **No variable of its own in the site's stylesheet** (2026-12-22): an alias such as "the site's accent" is where a
  second palette starts; the test of R1 refuses any.
- **The quote is two thirds of the measure** (2026-12-22): the measure counts characters, and the quote's text is
  larger than the body's, so the full measure made the quote wider than the paragraphs around it.

### Open questions

None.
