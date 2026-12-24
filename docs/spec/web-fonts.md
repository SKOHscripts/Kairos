# Fonts of the web version: no font from another site

_Role: draw every character of the interface in the browser with fonts served by the site that serves Kairos, and never
let the browser fetch a font from Google. Files covered: `kmp/webApp/src/wasmJsMain/kotlin/com/skohscripts/kairos/web/Main.kt`,
`kmp/webApp/src/wasmJsMain/kotlin/com/skohscripts/kairos/web/WebFonts.kt`, `kmp/webApp/src/wasmJsMain/resources/kairos-web.js`
(guard on `fetch`), `kmp/webApp/src/wasmJsMain/resources/fonts/` (`kairos-symbols-math.ttf`, `kairos-symbols-2.ttf`,
`OFL.txt`), `kmp/licenses/Noto-OFL.txt`, `kmp/tools/make_web_fonts.py`. Tests: `kmp/tools/test_web_fonts.py`,
`packaging/docker/check-image.cjs` (the built web version in Chromium, `container-image.md`)._

Status: implemented on 2026-12-21, for 4.9.0; the check in Chromium automated on 2026-12-24 (#371). Ticket: #359.

## 1. Business need

### Problem and goal

Kairos promises that nothing leaves the site that serves it, except the calendar links the user adds and the update
check (`docs/DESIGN_SYSTEM.md` § Typographie: "aucune police distante"; the privacy page of the site, § Network
connections). Since Compose Multiplatform 1.12, the web version broke that promise: when a text holds a character that
no loaded font can draw, Compose downloads a Noto font from `fonts.gstatic.com`. It happened at every start, because
the interface itself uses four characters that Roboto lacks (`→`, `▷`, `⚠`, `↪`), and again whenever the user typed an
emoji or a script that Roboto does not cover. Each request gives Google the user's IP address, and the name of the file
tells which group of characters was typed.

Android and the desktop draw these characters with the fonts of the system and make no request. A web page has no such
fonts. The goal is a web version that makes no font request to another site, with the interface drawn in full.

### Users and roles

- **Visitor of the web version**, at `https://skohscripts.github.io/Kairos/app/` or on their own server: the only role.

### Requirements

- **R1.** When the interface shows one of its own texts (the strings in the six languages, and the texts written in the
  Kotlin code), Kairos draws every character with Roboto or with a fallback font bundled with Kairos.
- **R2.** When the web version starts, Kairos loads its fallback fonts from the site that serves it (`fonts/` next to
  `index.html`), before it shows its first text; their licence is served next to them.
- **R3.** When Compose asks for a font from Google (`fonts.gstatic.com` or `fonts.googleapis.com`) for a character that
  no loaded font has, Kairos refuses the request in the page before it leaves the browser, and the character is drawn
  as an empty box.
- **R4.** When the page asks for any other address (a calendar link, the files of the site), Kairos lets the request go
  as before.

### Business rules and data

- The fallback fonts are two cut-down Noto fonts under the SIL Open Font License 1.1, taken from the npm packages that
  Expo publishes (the same source as Roboto, `navigation-theme.md`):
  - `kairos-symbols-math.ttf`, from Noto Sans Math 0.4.2: the Unicode blocks Arrows (U+2190 to U+21FF) and Geometric
    Shapes (U+25A0 to U+25FF);
  - `kairos-symbols-2.ttf`, from Noto Sans Symbols 2 0.4.1: the block Miscellaneous Symbols (U+2600 to U+26FF), less
    what the first font already holds.
- A whole block is kept rather than the four characters of today, so that a new string with another arrow or shape
  needs no new font; the two files stay under 128 KiB together (95 KiB today).
- Emojis and the scripts that Roboto does not cover (Chinese, Japanese, Korean, Arabic, Hebrew, Indic scripts…) are not
  bundled: they are drawn as empty boxes on the web, as #147 already says of these languages. Android and the desktop
  are unchanged.

### Errors and edge cases

- **A fallback font cannot be read or loaded** (missing file, damaged copy): Kairos writes a line in the console and
  starts without it; the characters it would have drawn are empty boxes.
- **Compose retries a refused font**: it waits a little longer after each refusal (0 s, 5 s, 10 s…) and writes a line in
  the console. Nothing reaches the network, and the rest of the interface is not affected.
- **The page is opened by another script with its own `fetch`**: not a case; the guard is installed by `kairos-web.js`,
  which `index.html` loads before `kairos.js`.

### Non-functional requirements

- **Privacy**: no request to another site at start, nor when the user types any character (R3).
- **Size**: the fallback fonts stay under 128 KiB together (R2).
- **Licence**: the OFL text ships with the fonts in the web bundle, and is kept in `kmp/licenses/` with Roboto's.
- **Reproducibility**: `make_web_fonts.py` writes the same bytes from the same packages: the font header keeps the
  date of the source font (`recalcTimestamp=False`; without it fontTools writes the time of the run).

### Success criteria

- R1: every character of the strings of the six languages and of the string literals of the Kotlin code is in Roboto or
  in a bundled font (`kmp/tools/test_web_fonts.py::WebFontsTest::test_interface_characters_are_covered`).
- R2: the bundled fonts stay under 128 KiB and their licence is served next to them
  (`test_web_fonts.py::WebFontsTest::test_fallback_fonts_are_small`, `test_licence_ships_with_the_fonts`);
  `packaging/docker/check-image.cjs`: in Chromium, `→ ▷ ⚠ ↪` typed in the title of the first task makes the page ask
  for no font.
- R3: the page refuses the two font hosts in `fetch`, in a script loaded before the application
  (`test_web_fonts.py::WebFontsTest::test_font_hosts_are_refused_before_the_application_starts`).
- R3, R4: `packaging/docker/check-image.cjs`, with the web version served on `localhost` and opened in a headless
  Chromium: once `🎉 中文` is added to that title, Compose asks the font hosts through `window.fetch` (the check fails if
  it asks nothing: the guard would no longer be what holds the fonts back), and no request leaves `localhost`, at start
  or after; the page's own requests pass, since the application loads and saves the task. Run by `kmp-image.yml` at
  each release and on every pull request that changes the web version, the image or the versions of the dependencies.
  First checked by hand on 2026-12-21 with the 4.9.0 bundle.

### Out of scope / deferred

- Bundling emoji or CJK fonts: several megabytes for a character that only the web lacks (#147, languages that the
  bundled font cannot display, not planned). An emoji font loaded on demand (#370) is looked at again with
  Compose 1.13 (#371).
- Turning the automatic download off inside Compose: Compose 1.12 has no public setting for it (§ Decisions and pitfalls).

## 2. Technical solution

### Design

- `make_web_fonts.py` cuts the two Noto fonts with fontTools (`FONTS`: output file, source font, blocks kept) into
  `kmp/webApp/src/wasmJsMain/resources/fonts/`; a character taken by the first font is not taken again by the second.
  It runs by hand, like `make_icons.py`; its result is versioned.
- `WebFonts.load()` reads `WebFonts.FILES` with `loadBytesFromPath` (skiko, a same-site `fetch`) and builds one
  `FontFamily` per file; a file that fails is skipped with a console line.
- `main()` (`Main.kt`) preloads these families in `LocalFontFamilyResolver.current` inside `ComposeViewport`, then shows
  `KairosApp` and removes the loading block of `index.html`. A character that a preloaded font draws is never reported
  as unresolved, so Compose's downloader is never asked for it.
- `kairos-web.js` replaces `window.fetch` by a function that rejects a request to a host of `FONT_HOSTS`
  (`fonts.gstatic.com`, `fonts.googleapis.com`) with a `TypeError`, and passes any other request to the browser's own
  `fetch`.

### Data model and migrations

None.

### Interfaces

- Files served with the web version: `fonts/kairos-symbols-math.ttf`, `fonts/kairos-symbols-2.ttf`, `fonts/OFL.txt`.
- `python3 kmp/tools/make_web_fonts.py <folder of the Expo packages>`, after
  `npm install --prefix /tmp/noto @expo-google-fonts/noto-sans-math@0.4.2 @expo-google-fonts/noto-sans-symbols-2@0.4.1`
  and `pip install fonttools`.
- The privacy page of the site (`site/en/privacy/index.html`, § Network connections, paragraph "Corrected in 4.9.0")
  says that the web version downloaded fonts from Google up to 4.8.0, what this gave Google, and that since 4.9.0 an
  emoji or a script that Roboto lacks is drawn as an empty box on the web; the "Web version" bullet of the features
  page says the latter in French and English (`site/pages/*/features.md`). `NOTICE` and `licence.md` name the Noto
  fonts; `docs/DESIGN_SYSTEM.md` § Typographie names the exception to "no second font".

### Traceability

| Req. | Code | Tests |
|------|------|-------|
| R1 | `kmp/tools/make_web_fonts.py` (`FONTS`); `kmp/webApp/src/wasmJsMain/resources/fonts/` | `kmp/tools/test_web_fonts.py::WebFontsTest::test_interface_characters_are_covered` |
| R2 | `WebFonts.kt::WebFonts`; `Main.kt::main`; `kmp/licenses/Noto-OFL.txt` | `test_web_fonts.py::WebFontsTest::test_fallback_fonts_are_small`, `test_licence_ships_with_the_fonts`; `packaging/docker/check-image.cjs` |
| R3, R4 | `kmp/webApp/src/wasmJsMain/resources/kairos-web.js` (`FONT_HOSTS`, `window.fetch`) | `test_web_fonts.py::WebFontsTest::test_font_hosts_are_refused_before_the_application_starts` (R3); `packaging/docker/check-image.cjs` |

### Decisions and pitfalls

- **Refuse in `fetch`, not with a Content Security Policy** (2026-12-21). A `connect-src` limited to the site would
  also block the calendar links that the web version reads (`connexions-en-ligne.md` § Web), and CSP has no deny list.
  The guard on `fetch` refuses only the two font hosts. It works because Compose downloads through skiko's
  `loadBytesFromPath`, which calls `window.fetch` at each request.
- **No access to Compose internals** (2026-12-21). The downloader (`defaultFallbackFontDownloader`,
  `installFallbackFontDownloader` in `androidx.compose.ui.platform`) is `internal`, and `ComposeViewportConfiguration`
  has no setting for it in 1.12.1. Reaching it with suppressed visibility errors would break at the next update.
  Preloading our fonts is the public way to keep the interface's own characters out of the downloader. To check at
  each Compose update: if a public setting appears, use it and drop the guard.
- **The check in Chromium is that recheck** (2026-12-24, #371). A pull request that changes
  `kmp/gradle/libs.versions.toml` runs it on the web version built with the new Compose. It fails when a request leaves
  the page (a new host that the guard does not know, such as one set by the `fontFallbackUrl` of Compose 1.13), and
  also when Compose asks for no font at all after an emoji: either way someone reads the guard again. The check sees
  what Compose asks by wrapping `window.fetch` when `kairos-web.js` sets its guard, not by reading Compose's console
  lines, whose wording belongs to Compose.
- **Fonts served next to the page, not in `composeResources` of `ui`** (2026-12-21): the Android and desktop packages do
  not need them, and the web bundle reads them like its other files.
- **Show nothing before the fonts are loaded** (2026-12-21): a first frame drawn without them would report `→` to
  Compose, whose download would then be refused and retried for nothing. The loading block of `index.html` stays until
  then.
- **Noto Sans Math for the arrows**: Noto Sans Symbols 2 has `▷` and `⚠` but no arrows; Noto Sans Math has the arrows
  and the shapes, so `▷` comes from it with the arrows, for one drawing style.

### Open questions

None.
