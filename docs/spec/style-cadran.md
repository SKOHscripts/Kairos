# "Cadran" style: a second visual language, inspired by iOS

_Role: offer, next to Material 3, a clean interface style inspired by iOS, chosen in Settings → Appearance. Files
covered: `kmp/core/.../model/Settings.kt` (`uiStyle`), `kmp/core/.../settings/UiStyle.kt`,
`kmp/core/.../settings/SettingsForm.kt` (`uiStyle` field), `kmp/core/.../sync/SyncScope.kt` (`LOCAL_SETTINGS`),
`kmp/ui/.../theme/KairosStyle.kt` (current style), `kmp/ui/.../theme/CadranTheme.kt` (scheme, extra colours, shapes,
typography, touch feedback), `kmp/ui/.../theme/KairosTheme.kt` (`KairosTheme`, `KairosExtraColors.onInversePrimary`),
`kmp/ui/.../theme/ThemeColors.kt` (`accentFor`), `kmp/ui/.../theme/KairosComponents.kt` (buttons, chips, segmented
rows, row actions, switch, cards), `kmp/ui/.../day/NowCard.kt` (`RunningCard`, the "Stop the timer" button),
`kmp/ui/.../KairosApp.kt`, `kmp/ui/.../navigation/AppShell.kt` (bars and rail), `kmp/ui/.../settings/AppearanceCard.kt`,
`kmp/ui/.../settings/SettingsScreen.kt`, `kmp/ui/.../settings/SettingsFormCards.kt` (`SwitchRow`),
`kmp/ui/.../settings/SettingsCategory.kt`, `kmp/ui/.../guide/FeatureCatalog.kt` (`ui_style` card),
`kmp/desktopApp/.../SelfTest.kt` (`cadran-*` captures). Tests: `core/.../settings/UiStyleTest.kt`,
`ui/.../theme/CadranThemeTest.kt`, `ui/.../theme/ThemeColorsTest.kt`, `ui/.../ComponentDensityTest.kt`,
`data/.../TeamIsolationTest.kt` (export golden file), `desktopApp/.../CadranStyleUiTest.kt`,
`desktopApp/.../M5ScreensUiTest.kt`._

Status: specified on 2026-11-20 (owner's request), implemented in 4.3.0; the "Stop the timer" button pair (R13) and the
judgement of the running card in dark implemented on 2026-12-18 for 4.8.0. Rewritten in the common format of the suite on
2026-12-18. Default style of a new installation (R10) and check against the tokens of the suite (R14) implemented on
2026-12-21 for 4.10.0. Dark greys moved from the pure black of iOS to the softer black of the suite (R3) on 2026-12-24
for 4.11.0, and the text from pure black and white to the softer ink of the suite (R3) on 2026-12-26 for 4.12.0. Ticket:
#348 (R13), #316 (R10, R14), #379 (R3 in dark), #389 (R3, the ink); none for the style itself.

## 1. Business need

### Problem and goal

Kairos speaks Material Design 3 (`docs/DESIGN_SYSTEM.md`): it is Android's language, but not everyone's. Some users come
from iOS, or prefer a plainer look: neutral grey backgrounds, grouped white cards, bold titles, buttons that fade under the
finger rather than a ripple, iOS-style switches. Two languages can live side by side in one application, at the user's
choice.

Kairos therefore offers a **second style**, "**Cadran**" (the sundial of the logo), inspired by iOS but Kairos's own: it
keeps the chosen colour, the rules on where colour goes and the density of the charter.

### Users and roles

One role: the person who uses Kairos on a device. The style is a setting of that device; no other role exists (solo or
team space alike).

### Requirements

- **R1.** When the user opens Settings → General → **Appearance**, Kairos shows first a two-segment row **"Style"**:
  **"Material"** and **"Cadran"** (R10 says which one an installation starts in), with the help line "Material: Android’s look. Cadran: a clean,
  iOS-inspired look with neutral greys, grouped cards, and iOS-style buttons and switches. Applied on Save." (French:
  "Material : le style d’Android. Cadran : un style épuré inspiré d’iOS, gris neutres, cartes groupées, boutons et
  interrupteurs à la iOS. Appliqué à « Enregistrer ». »). Like every setting, the choice applies only on **"Save"**; the
  whole screen then changes style, without leaving the screen that is open.
- **R2.** When Cadran is chosen, Kairos combines it with the rest of the Appearance card: the **dark theme** (Cadran has its
  light and its dark), the **colour** (swatches, custom colour, system colours: in Cadran it is the accent colour) and the
  **text size**.
- **R3.** When Cadran is active, Kairos paints the **backgrounds** in neutral greys: in light those of iOS, the page
  light grey (`#F2F2F7`) and cards, task rows, bars and menus white; in dark the softer black of the suite theme, the
  page `#18181B`, never pure black, and cards, task rows, bars and menus a step lighter (`#232327`); dialogs and fills
  follow, each a step lighter again. No tint of the chosen colour reaches the greys. The **text** takes the softer ink of
  the suite theme: near-black in light (`#1C1C1E`), near-white in dark (`#F2F2F7`), never pure black or pure white.
- **R4.** When Cadran is active, Kairos shows the **accent**, the chosen colour kept vivid (its hue and its chroma),
  darkened or lightened just enough to stay readable (at least 4.5:1 on its backgrounds), on links, buttons, the switched-on
  switch and the active tab; and the **reserved colours** of the charter, taken from the iOS system colours under the same
  readability conditions: **red** (P0, errors, overruns), **green** ("done"), **purple** (deep work), each keeping its
  exclusive use.
- **R5.** When Cadran is active, Kairos draws **shapes** with fields at 10 dp and dialogs at 22 dp, cards (12 dp), chips
  (8 dp) and pill buttons as in Material; and **text** in Roboto at the same sizes as Material (the charter's density,
  14 sp), with bold titles and no extra spacing between letters.
- **R6.** When Cadran is active, Kairos draws the **controls** the iOS way:
  - **buttons**: the main one filled with the accent; the secondary one plain grey (neither outline nor tint); the tonal
    one as in Material; the text button in the accent. Under the finger, a button **fades** (no ripple);
  - **rows and clickable items**: under the finger, a **grey veil** (the iOS highlight), no ripple;
  - **segmented rows**: a grey track where the chosen segment is a white pill (grey in dark), in bold, without a check
    mark;
  - **chips**: grey pills without an outline, the chosen one in the selection colour;
  - **switches**: iOS-style (rounded track, white knob), switched on in the accent;
  - **cards**: filled, without an outline, white on the grey page (the iOS grouped list).
- **R7.** When Cadran is active, Kairos shows **navigation** (bottom bar, rail and top bar) without a pill under the active
  tab: the active icon and label take the accent, the others are grey; the top bar has the page background and a bold
  title; the bottom bar has a separator on top.
- **R8.** When the user synchronises, exports or imports, Kairos treats the style as **belonging to the device** (like the
  colour and the dark theme): it does not travel through synchronisation; it travels with export and import.
- **R9.** Outside the application, Kairos changes nothing with the style: logo, install icons, startup page (shown before
  the settings are read), Android widgets and images exported from Stats (light, in Material: an image is pasted into a
  report). The store captures and the image of the site's story page show Cadran, the style a new installation starts
  in (changed on 2026-12-21, #316: they showed Material until 4.9).
- **R10.** (changed on 2026-12-21, owner's decision of 2026-12-17, #316: Material was the default until 4.9) When Kairos
  is installed anew, it starts in **Cadran**, the style of the [wip] suite; the demonstration starts in it too, and
  "Restore the default values" proposes it. An installation that existed before 4.10.0, and a file it exported, keep
  their style, Material unless the user chose Cadran: nothing changes without action. **Material** stays a choice and
  does not change **at all**: same values, same captures as before the Cadran style existed.
- **R11.** When the stored style is an unknown value (import, file edited by hand), Kairos uses Material, never an error.
- **R12.** When Cadran is active, no screen overflows at 420 dp wide, in light or dark.
- **R13.** When a timer runs, the **"Stop the timer"** button of the running card ("Right now" / « En ce moment », day view) has a
  label that reaches at least 4.5:1 on the button, and the button, like the card's other accent actions ("Resume note",
  "Mini window"), reaches at least 4.5:1 on the card, for each of the eight proposed colours, in light and dark, in Cadran
  and in Material. In Cadran the label takes the text colour of the accent of the other theme (near-black in light, white
  in dark); in Material it keeps its colour (R10).
- **R14.** Cadran's values are the tokens of the suite theme at Kairos's `wip` pin (`wip/theme/tokens.json`): with the
  ocean, the default colour, every colour of Cadran that has a token (greys, accent, selection, red, green, purple, their
  containers and texts) equals it in light and in dark, and its shapes equal the radii. A difference, on either side,
  fails the tests of Kairos.

### Business rules and data

- Setting `uiStyle`: `"material"` (the value of a base that has none) or `"cadran"` (the value a new installation is
  created with, R10); any other value reads as `"material"` (case and spaces
  ignored). It belongs to the General category (Appearance card).
- The **accent** is the chosen colour (`#RRGGBB`); with the system colours, the primary of the system scheme when the
  platform provides one; the ocean (`#2F6FED`) for an unreadable value or missing system colours.
- **Colour families** (HCT colour space): from a colour, keep its hue and chroma; the role sits at tone **45** in light and
  **70** in dark; the text on the role at tone 100 / 10 (light / dark); the container at tone 90 / 30 and its text at
  tone 10 / 90, at a chroma capped at 32. A chroma out of the sRGB gamut is brought back into it.
- **Reserved colours**: red `#FF3B30`, green `#34C759`, purple `#AF52DE` (iOS system colours, of which only hue and chroma
  are used).
- **Greys** (fixed values: after the iOS system colours in light and for the secondary text; the label, and in dark the
  backgrounds and the separator, are the softer set of the suite theme, § Decisions; light / dark):

  | Roles | Light | Dark | Use |
  |---|---|---|---|
  | `background`, `surface` | `#F2F2F7` | `#18181B` | page (iOS grouped background in light) |
  | `surfaceContainerLowest` | `#FFFFFF` | `#18181B` | |
  | `surfaceContainerLow`, `surfaceContainer` | `#FFFFFF` | `#232327` | cards, task rows, bars, menus |
  | `surfaceContainerHigh` | `#FFFFFF` | `#2F2F34` | dialogs, sheets |
  | `surfaceContainerHighest`, `surfaceVariant` | `#E5E5EA` | `#3D3D42` | fills (chips, badges, segmented track) |
  | `surfaceBright` / `surfaceDim` | `#FFFFFF` / `#E5E5EA` | `#2F2F34` / `#18181B` | |
  | `onSurface`, `onBackground` | `#1C1C1E` | `#F2F2F7` | label |
  | `onSurfaceVariant` | `#636366` | `#AEAEB2` | secondary label, readable variant |
  | `outline` | `#8A8A8E` | `#8E8E93` | outlines (fields) |
  | `outlineVariant` | `#C6C6C8` | `#404046` | opaque separator |
  | `inverseSurface` / `inverseOnSurface` | `#1C1C1E` / `#FFFFFF` | `#F2F2F7` / `#000000` | running card ("Right now"), alert snackbar |

- **The running card** keeps the inverse surface in both themes: a dark block on the light page, a light block (`#F2F2F7`)
  on the dark page. It is the one strong block that makes the running task impossible to miss (`docs/DESIGN_SYSTEM.md`,
  rule 9). Its "Stop the timer" button is filled with the accent of the other theme (`inversePrimary`); its label (R13):

  | Style | Light | Dark |
  |---|---|---|
  | Material | `onPrimaryContainer` of the scheme (tone 30) | `onPrimaryContainer` of the scheme (tone 90) |
  | Cadran | text of the accent family of the dark theme (tone 10) | text of the accent family of the light theme (tone 100) |

- **Readability thresholds** (WCAG 2.1 contrast ratio): 4.5:1 for text, 3:1 for outlines.

### Errors and edge cases

- Unknown or empty `uiStyle` (import, file edited by hand, older version): Material, without a message (R11).
- An export written before the setting existed has no `uiStyle`: the import keeps the default value (Material).
- System colours chosen but not provided by the platform: the accent is the ocean, as for the Material scheme.
- A light chosen colour (honey) or a dark one (slate): the fixed tones keep every pair readable (R4, R13).
- Material components with no Cadran variant (menus, check boxes, radio buttons, tabs, icon buttons of the bars) keep
  their look with a neutral ripple, so they still give feedback on touch, hover and keyboard focus.

### Non-functional requirements

- **Accessibility**: the contrast thresholds of R4 and R13 for every proposed colour, in light and dark; touch targets of
  48 dp kept for every Cadran control (`docs/spec/accessibilite.md`).
- **Density**: the text sizes of the charter (14 sp body) in both styles (`docs/spec/densite.md`).
- **i18n**: the strings of the setting in the six languages; "Material" and "Cadran" are names, identical in every
  language.
- **Platforms**: Android, desktop and web alike: the style lives in shared code (`kmp/ui`); no new dependency.

### Success criteria

- R1: choosing "Cadran" then "Save" stores `uiStyle = cadran` and repaints the screen, which stays open: the background
  becomes `#F2F2F7` (`desktopApp/.../CadranStyleUiTest.kt::choosingCadranRepaintsTheScreenOnceSaved`).
- R2: the accent follows the colour setting, system colours included, and keeps the seed's hue
  (`ui/.../theme/CadranThemeTest.kt::theAccentSeedFollowsTheThemeColor`, `CadranThemeTest.kt::theAccentKeepsTheSeedHue`);
  every check of R4 runs on each proposed colour in light and dark (`CadranThemeTest.kt`); the dark theme is seen on the
  `cadran-dark` and `cadran-settings-general-dark` captures of `--self-test`.
- R3: the greys are the fixed ones whatever the seed, the dark page `#18181B` and its card `#232327`
  (`CadranThemeTest.kt::greysAreTheIosOnesWhateverTheSeed`); the dark page is seen on the `cadran-dark` captures of
  `--self-test`, at desktop and phone width.
- R4: for each of the eight proposed colours, in light and dark: the accent, red, green and purple reach 4.5:1 on the page,
  the card and the dialog (`CadranThemeTest.kt::accentAndReservedColorsReadOnPageCardAndDialog`); the secondary text
  reaches 4.5:1 on the page, the card and the fill, the outline 3:1 on the page and the card, the text on the accent 4.5:1
  (`CadranThemeTest.kt::secondaryTextAndOutlineStayReadable`).
- R5, R7: looked at on the `cadran`, `cadran-full`, `cadran-home`, `cadran-week`, `cadran-stats`, `cadran-notes` and
  `cadran-settings` captures of `--self-test` (no automated test reads shapes, weights or bar colours).
- R6: no direct call to a Material outlined card or switch outside the wrappers
  (`ui/.../ComponentDensityTest.kt::material3ButtonsAreOnlyUsedInKairosComponents`); the controls are looked at on the
  `cadran-settings-general` and `cadran-settings-general-dark` captures.
- R8: the style is a local setting (`core/.../settings/UiStyleTest.kt::theStyleBelongsToTheDevice`); the export carries
  `"uiStyle": "material"` (`data/.../TeamIsolationTest.kt::soloExportIsByteIdentical`, golden file
  `solo-export-v1.json`).
- R9: store captures, desktop captures and the story image are rendered from bases set to Cadran (`--store-screenshots`,
  `--desktop-screenshots`, `--story-screenshots`), and exported Stats images use the
  light Material scheme (`LocalLightColorScheme`); looked at on the captures, no automated test.
- R10: a new installation and the demonstration start in Cadran, a base or an export without a style stays in Material
  (`UiStyleTest.kt::aNewInstallationStartsInCadranAndABaseWithoutAStyleStaysInMaterial`), and restoring the defaults
  proposes Cadran (`UiStyleTest.kt::restoringTheDefaultsProposesCadran`); Material keeps the
  charter values (`ui/.../theme/ThemeColorsTest.kt::the_embedded_algorithm_gives_the_charter_colors_for_the_default_seed`,
  `ThemeColorsTest.kt::the_embedded_algorithm_gives_the_generated_dark_colors_for_the_default_seed`) and its screens
  (`desktopApp/.../M5ScreensUiTest.kt`, captures of `--self-test`).
- R11: an unknown value gives Material, never an error
  (`UiStyleTest.kt::anUnknownValueGivesMaterial`,
  `UiStyleTest.kt::theFormNormalisesAndNeverRefusesTheStyle`).
- R12: no overflow at 420 dp in Cadran, light or dark (captures `cadran-narrow`, `cadran-dark-narrow`).
- R13: for each of the eight proposed colours, in light and dark, in Cadran and in Material: the "Stop the timer" label on
  `inversePrimary` and `inversePrimary` on `inverseSurface` reach 4.5:1
  (`CadranThemeTest.kt::theStopButtonReadsOnTheRunningCard`); looked at on the `cadran-chrono`, `cadran-dark`,
  `day-chrono` and `dark-chrono` captures.
- R14: the Cadran scheme of the ocean, its extra colours and its shapes equal the tokens read from the submodule, in light
  and in dark (`CadranThemeTest.kt::theOceanSchemeIsTheSuiteTheme`).

### Out of scope / deferred

- **Liquid glass** (translucent blur of bars and menus): rejected. It needs a blur library specific to Android 12 and
  later, with no equivalent on desktop or web, and it loads the GPU.
- **The iOS font**: SF Pro is not free. Also rejected: embedding Inter (a free font close to SF): 300 to 600 KB more and a
  second font. Cadran keeps Roboto.
- **iOS large titles** (34 sp at the top of the page, folding on scroll), **chevrons** at the end of rows, iOS-style
  **sheets**, **haptic feedback**: deferred; they touch every screen, not only the shared components.
- **iOS-style input fields** (without an outline): rejected; the grey outline (3:1, `docs/spec/accessibilite.md`) and the
  floating label of Material stay, with 10 dp corners.
- **Remaining Material components** (menus, check boxes, radio buttons, tabs, icon buttons of the bars): kept as they are,
  with a neutral ripple (see Decisions).
- Other styles or palettes: not requested.
- The rest of #316, outside the application: the download site still wears the Material ocean charter, and the install
  icons do not change (R9). Each is a visible change of its own, to frame with the owner.
- Tokens without a Cadran value to compare: the veils of `CadranHighlight` and the pill of the chosen segment are drawn
  from the content colour at run time, and the spacing, widths and type scale of the tokens are the sites' own.
- A softer dark value of the running card: not taken (see Decisions, 2026-12-18).

## 2. Technical solution

### Design

**Setting (`core`)**

- `Settings.uiStyle: String`, default `"material"` (`Settings.UI_STYLE_MATERIAL`), or `"cadran"` (`UI_STYLE_CADRAN`).
- `UiStyle` (`core/settings`, pure): `normalize(value)` (lower case, spaces removed; anything but `cadran` → `material`),
  `isCadran(value)`.
- `SettingsForm`: field `uiStyle` (`FieldKind.TEXT`, normalised by `UiStyle.normalize`, never refused, like
  `themeMode`).
- `SettingsCategory.GENERAL_KEYS` holds `uiStyle` (General category, Appearance card).
- `SyncScope.LOCAL_SETTINGS` holds `uiStyle` (device setting). The golden file `solo-export-v1.json` holds
  `"uiStyle": "material"`; an older export ignores it on import (default value).

**Current style (`ui/theme/KairosStyle.kt`)**

- `enum class KairosStyle { MATERIAL, CADRAN }`, `KairosStyle.of(setting)` (through `UiStyle.isCadran`);
  `LocalKairosStyle` (`staticCompositionLocalOf`, `MATERIAL` by default), provided by `KairosTheme`. Only the theme, the
  wrappers of `KairosComponents` and the navigation shell read it: a screen does not know the style.

**Theme (`ui/theme/KairosTheme.kt`, `CadranTheme.kt`)**

- `KairosTheme(colorScheme, dark, light, style = MATERIAL, accent = null)`: in `MATERIAL`, unchanged. In `CADRAN`:
  `CadranTheme.scheme(colorScheme, accent, dark)` replaces the scheme, `CadranTheme.typography(…)` the typography,
  `CadranTheme.shapes` the shapes, `CadranTheme.extraColors(colorScheme, accent, dark)` the extra colours ("ok" colour and
  `onInversePrimary`); `LocalIndication` becomes `CadranHighlight`, and `LocalRippleConfiguration` a neutral ripple
  (`RippleConfiguration(color = onSurface)`). `LocalLightColorScheme` stays the **Material** light scheme; `StatsExport`
  calls `KairosTheme` without a style: exported images stay in Material.
- `KairosApp` reads `settings.uiStyle` (`KairosStyle.of`) and the accent `ThemeColors.accentFor(themeColor,
  systemAvailable)`: the chosen colour (`0xRRGGBB`); `null` for the system colours when the platform provides them (the
  accent then starts from the `primary` of the system scheme); the ocean for an unreadable value or missing system colours
  (like `schemeFor`). One call to `KairosTheme` in both styles: changing style does not recreate the open screen.
- **Colour families** (`CadranTheme.family(rgb, dark)`): HCT hue and chroma of `rgb`, role at tone **45** in light,
  **70** in dark (`LIGHT_TONE`, `DARK_TONE`), text of the role at tone 100 / 10, container at tone 90 / 30 and its text at
  tone 10 / 90, at a chroma capped at 32 (`CONTAINER_CHROMA`); `Hct.from` brings the chroma back into the sRGB gamut.
- **Accent**: the family of the seed (`primary`, `onPrimary`); `inversePrimary` = the role of the same family in the
  inverse theme. The seed is `accent`, or the `primary` of the Material scheme when `accent` is `null`
  (`CadranTheme.seed`, shared by `scheme` and `extraColors`). The other roles of the accent family (`primaryContainer`,
  `secondary*`) stay those of the Material scheme of the same seed (one tinted block per screen, selection in
  `secondaryContainer`).
- **Reserved colours**: red `#FF3B30` → `error*`, purple `#AF52DE` → `tertiary*` (deep work), green `#34C759` →
  `KairosExtraColors.ok*` (`IOS_RED`, `IOS_PURPLE`, `IOS_GREEN`).
- **Greys**: the table of § Business rules (`LightGreys`, `DarkGreys`). `surfaceTint` is transparent (no elevation tint),
  `scrim` black.
- **Text on `inversePrimary`** (R13): no Material 3 role gives it. `KairosExtraColors.onInversePrimary` carries it:
  `Color.Unspecified` by default (Material, where `KairosTheme` leaves it unset); in Cadran,
  `CadranTheme.extraColors` sets it to `family(seed, !dark).onRole`, the colour Cadran already computes for the other
  theme's `onPrimary`.
- **Shapes** (`CadranTheme.shapes`): `extraSmall` 10 dp (fields), `small` 8, `medium` 12, `large` 16, `extraLarge` 22 dp
  (dialogs).
- **Typography** (`CadranTheme.typography(base)`): the scale of `kairosTypography` (same sizes, same line heights);
  `display*`, `headline*` and `titleLarge` in bold (700); `letterSpacing` at 0 everywhere.

**Touch feedback (`CadranTheme.kt`)**

- `CadranHighlight` (`IndicationNodeFactory`): a veil of the content colour (`LocalContentColor`), 10 % on press and
  keyboard focus, 5 % on hover. Provided as `LocalIndication`, it serves every `clickable`, `selectable` or `toggleable`
  without an explicit indication (rows, colour swatches, switch rows), and the Cadran buttons and row actions.
- `Modifier.cadranPressDim(source)`: the opacity drops to 45 % during the press, at once, and comes back in 150 ms.
  Cadran buttons, chips, segments and row actions.

**Components (`ui/theme/KairosComponents.kt`)**

The wrappers keep their signature; each reads `LocalKairosStyle` and, in Cadran:

- `KairosButton`, `KairosTonalButton`, `KairosOutlinedButton`, `KairosTextButton`: `CadranButton`, a clickable `Row`
  (`Role.Button`, `minimumInteractiveComponentSize`, at least 36 dp × 58 dp, the caller's shape: a pill by default, label
  in `labelLarge`), without elevation or ripple, `cadranPressDim` and `CadranHighlight` within the shape. Colours
  (`cadranButtonColors`): filled → `primary` / `onPrimary`; tonal → `secondaryContainer` / `onSecondaryContainer`;
  secondary → `surfaceContainerHighest` / `onSurface`, without the default outline; text → transparent / `primary`.
  `colors` passed by the caller (different from Material's defaults, for example a delete button in `error`, or the
  "Stop the timer" button of the running card) are respected, a chosen outline too. Disabled: content `onSurface` at 38 %,
  background `onSurface` at 12 % (except a transparent background).
- `KairosFilterChip`: Material's `FilterChip`, a pill (when the caller keeps the default shape), without the default
  outline, container `surfaceContainerHighest`, label `onSurface`, chosen in `secondaryContainer` (Material's default),
  with `cadranPressDim`.
- `KairosSegmentedRow` / `KairosSegmentedButton`: `CadranSegmentedRow`, a `Row` at least 48 dp high (touch target), equal
  segments (`width(IntrinsicSize.Min)`, `weight(1f)`), which draws a `surfaceContainerHighest` track of 32 dp rounded at
  9 dp; `CadranSegment`: `Role.RadioButton`, at least 48 dp wide, chosen pill of 28 dp rounded at 7 dp
  (`surfaceContainerLowest` in light, `outline` at 50 % in dark, that is iOS's `#636366`), label `labelLarge` in
  `onSurface`, the chosen one in bold, `cadranPressDim`, a 2 dp accent outline on keyboard focus. `shape`,
  `contentPadding` and `icon` are ignored (no check mark).
- `KairosRowIconButton`: a round `Box` of 40 dp, `Role.Button`, 48 dp target, `cadranPressDim` and `CadranHighlight`, a
  20 dp icon in the content colour (or `tint`), at 38 % when disabled.
- `KairosSwitch(checked)` (replaces `Switch` in `SwitchRow`): in Material, Material 3's `Switch`; in Cadran, a 51 × 31 dp
  track (`primary` on, `surfaceContainerHighest` off), a white 27 dp knob 2 dp from the edge with a 2 dp shadow, colour and
  position animated in 200 ms. Display only: the row carries the touch and the `Switch` role.
- `KairosOutlinedCard(modifier, shape, content)` and `KairosOutlinedCard(onClick, modifier, shape, content)` (replace
  `OutlinedCard` everywhere): in Material, Material 3's `OutlinedCard`; in Cadran, a filled `Card`
  `surfaceContainerLow`, without an outline; the clickable one is clipped to its shape and `clickable` (`Role.Button`,
  `CadranHighlight` veil).

**Running card (`ui/day/NowCard.kt`)**

- `RunningCard`: card `inverseSurface` / `inverseOnSurface`; "Stop the timer" `KairosButton` with
  `containerColor = inversePrimary` and `contentColor = LocalKairosExtraColors.current.onInversePrimary`, or the scheme's
  `onPrimaryContainer` when it is unspecified (Material); "Resume note" and "Mini window" `KairosTextButton` in
  `inversePrimary`.

**Navigation (`navigation/AppShell.kt`)**

- In Cadran, `NavigationBarItem` and `NavigationRailItem` take `cadranBarItemColors` / `cadranRailItemColors`: a
  transparent pill, active icon and label in `primary`, inactive ones in `onSurfaceVariant`; the bottom bar has no tonal
  elevation and an `outlineVariant` `HorizontalDivider` above it; the `TopAppBar` has the `background` colour. The bold
  title comes from the typography (`titleLarge`).
- The compact horizontal bar (desktop, narrow web) goes through `KairosFilterChip`: nothing more.

**Appearance card (`settings/AppearanceCard.kt`)**

- `AppearanceCard(style, onStyleChange, …)`: first, before the "Dark theme" switch: label `ui_style`, a full-width
  `KairosSegmentedRow` with two segments `ui_style_material` and `ui_style_cadran`, help `ui_style_help`;
  `SettingsScreen` passes it the value of the form's `uiStyle` and writes it through `onChange("uiStyle", …)`. Strings in
  the six languages.

**Catalogue, captures**

- Card `ui_style` (Settings chapter, `Palette` icon, `since` 4.3.0, all platforms, opens the Appearance card);
  `README_FEATURES`: "Cadran style"; a bullet and a row of the "Feature list" table of the site's Features page, in
  English and French (`site/pages/en/features.md`, `site/pages/fr/features.md`), and a "Style" row of the settings table
  of the Settings page (`site/pages/en/settings.md`, `site/pages/fr/settings.md`).
- `--self-test`: captures `cadran`, `cadran-full`, `cadran-narrow`, `cadran-chrono`, `cadran-dark`, `cadran-dark-narrow`,
  `cadran-home`, `cadran-week`, `cadran-stats`, `cadran-notes`, `cadran-settings`, `cadran-settings-general` and
  `cadran-settings-general-dark` (example bases set to Cadran), plus the mini window in Cadran
  (`mini-timer-cadran-over`, `mini-timer-cadran-dark`, `docs/spec/chrono-visible.md`). The store captures stay in
  Material.

### Data model and migrations

- One setting, `uiStyle` (text, default `"material"`), stored with the other settings; no schema change, no migration.
  Export: one more key in the settings object; an export without it imports as Material.

### Interfaces

- Setting `uiStyle`: string, `"material"` (default) or `"cadran"`; any other value reads as `"material"`. Local to the
  device (`SyncScope.LOCAL_SETTINGS`), exported and imported.
- `KairosTheme(colorScheme, dark, light, style, accent)`, `CadranTheme.scheme(material, accent, dark)`,
  `CadranTheme.extraColors(material, accent, dark)`, `KairosExtraColors.onInversePrimary` (`Color`, `Unspecified` by
  default).

### Traceability

| Req. | Code | Tests |
|------|------|-------|
| R1 | `settings/AppearanceCard.kt`, `settings/SettingsScreen.kt`, `KairosApp.kt` | `CadranStyleUiTest.kt::choosingCadranRepaintsTheScreenOnceSaved` |
| R2 | `ThemeColors.kt::accentFor`, `KairosApp.kt`, `CadranTheme.kt::scheme` | `CadranThemeTest.kt::theAccentSeedFollowsTheThemeColor`, `CadranThemeTest.kt::theAccentKeepsTheSeedHue` |
| R3 | `CadranTheme.kt` (`LightGreys`, `DarkGreys`) | `CadranThemeTest.kt::greysAreTheIosOnesWhateverTheSeed` |
| R4 | `CadranTheme.kt::family`, `CadranTheme.kt::scheme`, `CadranTheme.kt::extraColors` | `CadranThemeTest.kt::accentAndReservedColorsReadOnPageCardAndDialog`, `CadranThemeTest.kt::secondaryTextAndOutlineStayReadable` |
| R5 | `CadranTheme.kt::shapes`, `CadranTheme.kt::typography` | captures `cadran`, `cadran-full` |
| R6 | `KairosComponents.kt`, `CadranTheme.kt` (`CadranHighlight`, `cadranPressDim`), `settings/SettingsFormCards.kt` | `ComponentDensityTest.kt::material3ButtonsAreOnlyUsedInKairosComponents`, captures `cadran-settings-general*` |
| R7 | `navigation/AppShell.kt` | captures `cadran`, `cadran-narrow` |
| R8 | `SyncScope.kt` (`LOCAL_SETTINGS`), `SettingsCategory.kt` | `UiStyleTest.kt::theStyleBelongsToTheDevice`, `TeamIsolationTest.kt::soloExportIsByteIdentical` |
| R9 | `KairosTheme.kt` (`LocalLightColorScheme`), `KairosApp.kt`, `desktopApp/.../StoreScreenshots.kt`, `desktopApp/.../StoreTeam.kt` | captures |
| R10 | `KairosTheme.kt` (Material branch unchanged), `Settings.kt` (`uiStyle`, `defaults`), `SettingsForm.kt::restoreDefaults` | `UiStyleTest.kt::aNewInstallationStartsInCadranAndABaseWithoutAStyleStaysInMaterial`, `UiStyleTest.kt::restoringTheDefaultsProposesCadran`, `ThemeColorsTest.kt::the_embedded_algorithm_gives_the_charter_colors_for_the_default_seed`, `ThemeColorsTest.kt::the_embedded_algorithm_gives_the_generated_dark_colors_for_the_default_seed`, `M5ScreensUiTest.kt` |
| R11 | `UiStyle.kt`, `SettingsForm.kt`, `KairosStyle.kt::of` | `UiStyleTest.kt::anUnknownValueGivesMaterial`, `UiStyleTest.kt::theFormNormalisesAndNeverRefusesTheStyle` |
| R12 | all of the above | captures `cadran-narrow`, `cadran-dark-narrow` |
| R13 | `day/NowCard.kt::RunningCard`, `CadranTheme.kt::extraColors`, `KairosTheme.kt` (`KairosExtraColors.onInversePrimary`) | `CadranThemeTest.kt::theStopButtonReadsOnTheRunningCard` |
| R14 | `CadranTheme.kt::scheme`, `CadranTheme.kt::extraColors`, `CadranTheme.kt` (`shapes`), the `wip` submodule (`wip/theme/tokens.json`) | `CadranThemeTest.kt::theOceanSchemeIsTheSuiteTheme` |

### Decisions and pitfalls

- **Reopening "Material 3 only"** (`CLAUDE.md`, `docs/DESIGN_SYSTEM.md`): owner's decision of 2026-11-20. Material stays
  the default style and the reference of the charter; Cadran is a variant that keeps its rules on where colour goes, its
  density and its 48 dp targets. What changes is limited to the theme, the wrappers of `KairosComponents` and the
  navigation shell.
- **An accent derived from the seed, not iOS's fixed blue** (owner's choice, 2026-11-20): the swatches and the custom
  colour keep their meaning in both styles; the ocean at tone 45 is close to iOS's blue. A fixed tone (45 / 70) rather
  than the seed's: it guarantees 4.5:1 whatever the seed (honey is light, slate dark); iOS's blue (tone ~52) reaches only
  4:1 on white. In dark, the text on the accent is dark (tone 10), as in Material: a white would not reach 4.5:1 there.
- **Red, green and purple of iOS, at readable tones** (2026-11-20): the iOS values (`#FF3B30`, `#34C759`) are too light for
  14 sp text on white (3.5:1 and 2.2:1). Their hue and chroma are kept, at the same tone as the accent. Containers at a
  capped chroma (32): at full chroma, the dark container of the purple made the deep work hatching garish.
- **Fixed greys, not derived from the seed** (2026-11-20): the neutral grey of iOS is what sets Cadran apart from Material
  (whose surfaces are tinted by the seed). The secondary text takes a readable variant (`#636366` / `#AEAEB2`), not iOS's
  `secondaryLabel` (60 % opacity, 3.5:1), because it must hold 4.5:1 even on fills (badges). Light outline `#8A8A8E`
  rather than iOS's `#8E8E93`: 3:1 on the grey page.
- **In dark, the softer black of the suite, not the pure black of iOS** (2026-12-24, #379; owner's choice of 2026-12-22
  among three sets drawn on the screens of the suite, SKOHscripts/wip#64). After the first real use of the suite in
  dark, pure black read as too abrupt everywhere. The page goes from `#000000` to `#18181B`, and every background rises
  with it to keep its step: card `#1C1C1E` to `#232327`, dialog `#2C2C2E` to `#2F2F34`, fill `#3A3A3C` to `#3D3D42`,
  separator `#38383A` to `#404046`, which stays as visible on the lighter card. Texts, the outline and the inverse
  surface do not move. With the ocean: card on page 1.13:1 (1.23:1 before), text on page 17.7:1, secondary text 7.1:1 on
  the card and 4.9:1 on the fill, accent 7.7:1 on the page and 6.8:1 on the card; the checks of R4 pass for the eight
  colours. Rejected: the page alone (`#121214`, the rest as before), which brings the cards too close to the page
  (1.10:1); a darker set (`#121214` / `#1E1E21`), which still read as black. Kairos holds the values in Kotlin and the
  suite in its tokens: the pin moves to wip 1.7.0 in the same change, or R14 fails. Nothing else held the old black: the
  splash screen and the window background of Android, its system bars and the page of the web version while it loads
  take the page of the Material style (`#121318` in dark), before any setting is read.
- **The softer ink of the suite, not pure black and white** (2026-12-26, #389; owner's choice of 2026-12-25,
  SKOHscripts/wip#74): the label goes from `#000000` to `#1C1C1E` in light and from `#FFFFFF` to `#F2F2F7` in dark, the
  values the inverse surface already has, so that the application, HERMES and the sites keep one ink. In light it reads
  17.0:1 on a card, 15.2:1 on the page and 13.6:1 on the fill; in dark 14.0:1, 15.9:1 and 9.7:1. The text of the inverse
  surface stays pure, as in the tokens. The pin moves to wip 1.9.0 in the same change, or R14 fails. Rejected: pure black
  kept in Cadran, with an exception written in R14 and in its test. The other colours wip 1.8.0 adds (edge of a card,
  tints of a state, amber) have no Material role: Kairos takes none, and keeps an outline for "to watch".
- **Grey page, white blocks** (2026-11-20): Kairos paints the page in `background` / `surface` and its blocks (Settings
  cards, task rows, menus, bars, dialogs) in `surfaceContainer*`; in Material the blocks are darker than the page, in
  Cadran they are white on a grey page (the iOS grouped list). `surface` stays the page colour: what uses it (a blocked
  task's row, the top bar, the rail) melts into the page in both styles. Rejected: a white `surface`, which made the top
  bar, the rail and blocked tasks white like the blocks.
- **`OutlinedCard` wrapped** (2026-11-20): in Cadran, an outlined grey card on the grey page looked like nothing on iOS;
  the 21 calls go through `KairosOutlinedCard` (a filled white card without an outline), guarded by
  `ComponentDensityTest` like `Switch`.
- **Neutral ripple kept for the remaining Material components** (menus, check boxes, tabs, icon buttons of the bars,
  2026-11-20): without it (`LocalRippleConfiguration` at `null`), they would have no feedback on touch, hover or keyboard
  focus. The most frequent components (buttons, chips, segments, row actions, clickable rows, cards) have the iOS
  feedback.
- **Fade for a button, veil for a row** (2026-11-20): this is iOS's distinction (a "highlighted" button against a selected
  cell). A row's veil is a rectangle on its bounds; a button gets it clipped to its shape, and fades as well.
- **Switch on in the accent, not iOS's green** (2026-11-20): green is reserved for "done" (charter). The knob stays white
  in dark as in light (iOS): `Color.White`, no role of the scheme being white in both themes; it carries a 2 dp shadow (an
  element floating on its track, not a card).
- **Secondary button plain grey, label `onSurface`** (2026-11-20): iOS's grey "bordered"; an accent text on that grey
  (`#E5E5EA`) would fall to 4.3:1. **Tonal button**: `secondaryContainer` as in Material; a translucent accent tint fell
  under 4.5:1 on the grey page.
- **Same text sizes as Material** (2026-11-20): the charter's density (14 sp) holds for both styles; only weights and
  letter spacing change. A size change would make screens checked at 360 dp overflow.
- **Changing style does not recreate the screen** (2026-11-20): `KairosTheme` keeps the same tree in both styles; only the
  `CompositionLocal`s change.
- **Stats exported images in Material** (2026-11-20): `LocalLightColorScheme` stays the Material light scheme, as for the
  dark theme; an image pasted into a report does not depend on the device's style.
- **"Stop the timer" label: the text colour of the inverse accent family** (#348, 2026-12-18). Cadran's `inversePrimary` is
  the accent at tone 70 (light) / 45 (dark), while the label took Material's `onPrimaryContainer` (tone 30 / 90 of the
  Material scheme): the two were never a pair, 4.1:1 in light and 4.2:1 in dark with the ocean, under 4.5:1 for every
  proposed colour. The label now takes `family(seed, !dark).onRole` (tone 10 / 100), the pair Cadran already uses for the
  other theme's `primary` / `onPrimary`: 7.4:1 to 7.5:1 in light, 5.4:1 in dark, for the eight colours. It travels in
  `KairosExtraColors.onInversePrimary`, the only place outside the scheme the charter allows for a colour, because no
  Material 3 role means "text on `inversePrimary`" and `onPrimaryContainer` cannot change (the "Up next" block, « Maintenant », uses it).
  Material keeps `onPrimaryContainer` (5.0:1 to 5.5:1 for the eight colours: R10). Rejected: the card's colour as the
  label (`inverseSurface`), one line in `NowCard.kt` for both styles, nearly the same look in Cadran (`#1C1C1E` instead
  of the accent's tone 10 in light, `#F2F2F7` instead of white in dark) but 4.8:1 in Cadran dark and a change of the
  Material pixels; Material's `inversePrimary` in Cadran (delete the override), which reads at 5:1 but turns the card's
  accent from the vivid seed to Material's muted one.
- **The running card stays `#F2F2F7` in dark** (#348, 2026-12-18, owner's standing answer: keep the inverse surface, judge
  on a dark capture, soften only the dark value if it glares). Judged on the `cadran-dark` capture: a light block on the
  black page of the time, the one strong block of the screen, which is what makes the running task impossible to miss. At desktop
  width it is a column about 320 dp wide; at phone width (360 dp) it spans the width like Material's own light running
  card in dark (`#E2E2E9` with the ocean), and it does not glare more than that one. Kept. A softer value (`#E5E5EA`) was rejected: the card's
  accent actions (`inversePrimary`, tone 45) would fall from 4.8:1 to 4.3:1 on it, and it would also change the alert
  snackbar and the mini window, which share the inverse surface.
- **Cadran for new installations only** (2026-12-21, #316). The owner's decision of 2026-12-17: the suite theme becomes
  the default of Kairos and the choices in Settings stay. The default of the `uiStyle` field stays Material, so that a
  base or an export written before 4.10.0 keeps the look its user knows; `Settings.defaults`, which builds the settings
  of a new installation and of the demonstration, sets Cadran, as it sets the holiday country. Rejected: Cadran as the
  field's default, which would switch at their update the installations that never saved the field; a one-time
  migration of every Material installation, which would undo the choice of users who tried Cadran and came back.
- **"Restore the default values" proposes Cadran** (2026-12-21, #316): the defaults are those of a new installation.
  Nothing is written before "Save", and the row shows the style, so the user sees it.
- **Checked against the tokens, not generated from them** (2026-12-21, #316). The tokens come from Cadran, and most of
  its colours are computed at run time from the colour the user chose; only the thirteen greys and five radii are
  constants. A test reads `wip/theme/tokens.json` in the submodule and compares the ocean, so a change of the tokens or
  of Cadran fails Kairos's tests at the next pin move or change. Rejected: a generated Kotlin file of constants, with
  its generator and its own check, which would hold the fixed third and still need this test for the rest.

### Open questions

None.
