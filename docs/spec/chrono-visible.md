# Timer in sight: desktop mini window, "Interrupted" in the notification, pomodoro settings

_Role: keep the running timer in sight while Kairos is not in front (desktop mini window, always on top and on the active
workspace; Android notification with "Interrupted"), and say clearly what the pomodoro setting does, with its sources.
Files covered: `kmp/desktopApp/.../Main.kt`, `desktopApp/.../MiniTimerWindow.kt`, `desktopApp/.../AllWorkspaces.kt`,
`desktopApp/.../DesktopServices.kt`, `desktopApp/.../SelfTest.kt` (`mini-timer*` captures), `kmp/desktopApp/build.gradle.kts`
(JVM options, JNA), `ui/chrono/MiniTimer.kt`, `ui/chrono/ChronoTexts.kt` (`interrupted`), `ui/app/AppServices.kt`
(`MiniTimerService`), `ui/KairosApp.kt` (`ExternalAction`, `KairosSettingsTheme`), `ui/navigation/NavState.kt`
(`interruptionRequest`), `ui/screens/DestinationScreen.kt`, `ui/day/NowCard.kt` (`RunningCard`), `ui/day/DayScreen.kt`,
`ui/settings/` ("Timer alerts" card), `core/model/Settings.kt` (`miniTimerOnMinimize`, `miniTimerOn`),
`core/settings/SettingsForm.kt`, `core/sync/SyncScope.kt`, `androidApp/.../ChronoSync.kt`, `androidApp/.../MainActivity.kt`,
`KairosIcons` (`make_icons.py`), `FeatureCatalog` (card `mini_timer`). Tests: `MiniTimerUiTest`, `AllWorkspacesTest`,
`SettingsFormTest`, `SyncScopeTest`, `SettingsCategoryTest`, `FeatureCatalogTest`, `StringsParityTest`._

Status: R1 to R9 and R13 to R18 implemented in 4.7.0 (specified and implemented on 2026-12-12; scope decided by the
owner the same day: no break timer, mini window opened by a button and at minimisation, "Interrupted" in the notification
opens the usual dialog). R10 to R12 implemented on 2026-12-18 for 4.8.0: verified on a real Linux machine; on macOS
(arm64 and x64) and Windows (Server 2025), on GitHub-hosted runners with the packaged application, without a real
workspace switch on macOS (§ Decisions and pitfalls). Tickets: #324 (a user's feedback), #349
(the mini window follows the active workspace). This spec replaces the former `chrono-visible.md` (old format, French).

## 1. Business need

### Problem and goal

The user focuses better when they **see** the time passing on the current task. Kairos already shows it (the task's row,
the "Right now" card, the title of the window or tab, Android's permanent notification), but once Kairos is minimised on
the desktop only the title in the taskbar is left: the window must be reopened to see the time, stop the timer or report
an interruption. On Android, the notification can stop the timer but not report an interruption: the user must open
Kairos, go to the Day view and touch "Interrupted".

The mini window is there to keep the timer under the eyes. On Linux and macOS, with several workspaces (virtual
desktops, Spaces), it stayed on the workspace where it opened (#349): after a switch, the timer was out of sight again.
On Windows it was already on every virtual desktop, because it takes no focus (§ Decisions and pitfalls, "Windows:
nothing to call").

The issue also asked for a break timer (pomodoro with timed breaks). **Not kept** (owner, 2026-12-12): today's way is
enough: a bell reminds of the break, the user stops the timer, takes the break, starts it again. The pomodoro settings
must say this way of working without ambiguity, and rest on what research knows about breaks.

### Users and roles

One role: the person using Kairos on their own device (desktop for the mini window, Android for the notification). No
permission and no account.

### Requirements

**Mini window (desktop: Windows, Linux, macOS)**

- **R1.** When Kairos is minimised while a timer runs and the setting "Mini window when Kairos is minimized" is on (on by
  default), Kairos opens the mini window: a small window, always on top of the others. It never opens without a running
  timer, and shows only the real timer, never the one of the demo (guided tour).
- **R2.** While it is open, the mini window shows the task's title (one line, cut with "…"), then the time spent on the
  task, written as in "Right now" ("42 min", "1 h 05") and read again every second, then, when the task has an estimate
  (entered, else the reliable learned duration), "estimated 1 h 30". Past the estimate, the time sits in a red pill (the
  error container, reserved for overruns). The task's "Resume note", when it has one, shows under the title
  (`pauses-pomodoro.md`).
- **R3.** The mini window carries five icon buttons, each with its tooltip, in this order: "Stop the timer",
  "Interrupted", "Resume note" (added on 2026-12-13, `pauses-pomodoro.md`), "Back to Kairos" and "Close the mini window".
  Each has a 48 dp touch area and a description for screen readers.
- **R4.** The mini window looks like the "Right now" card (it is the same card, set in its own window), never takes the
  keyboard from the application the user works in (a click on it does not take the focus; its buttons answer the
  mouse), and moves by dragging it. It first appears **at the bottom right of the screen**; once moved, it keeps its place
  until Kairos closes.
- **R5.** When the user touches **"Mini window"** on the "Right now" card (desktop only), Kairos minimises itself and the
  mini window opens, even when its automatic opening is off. The button exists only on the desktop, and not in the demo.
- **R6.** The mini window closes when Kairos comes back to the front ("Back to Kairos", the taskbar, the tray icon or a
  second launch), when the timer stops ("Stop the timer", task done elsewhere, timer guard, synchronisation), and with
  "Close the mini window": Kairos stays minimised and the mini window comes back at the next minimisation.
- **R7.** When the user touches "Interrupted" in the mini window, Kairos comes back to the front, on the Day view, with the
  "Interrupted" dialog open (source, duration, note): the same dialog as the one of the "Now" card (`derangements.md`).
  The dialog does not fit in the mini window.
- **R8.** When the user touches "Stop the timer" in the mini window, the session stops as everywhere else; Kairos stays
  minimised.
- **R9.** The timer alerts (break suggested, overrun, forgotten timer, automatic stop) keep their channels: system
  notification, bells, banners in the main window. The mini window shows none.
- **R10.** When the user switches to another workspace (virtual desktop on Linux and Windows, Space on macOS) while the
  mini window is open, the mini window is on the workspace they switch to, at once, at the same place on the screen (see
  "Business rules"). One screen only. On Windows the system does it by itself, because the mini window takes no focus
  (R4).
- **R11.** On Linux and macOS, when the user switches workspace while the "Resume note" window of the mini window is
  open, that window follows too, with the text being typed kept. On Windows it does not: the note window stays on the
  virtual desktop where it was opened, and is found there with its text; when it is closed and the user opens it from
  the mini window on another desktop, it opens on that desktop (a new window). Why: see "Business rules".
- **R12.** When the system refuses or does not offer the mechanism (window manager that ignores it, missing native
  library, internal Java interface closed), the mini window and its note window behave as before this change: they stay
  on the workspace where they opened, with no message, no error and no crash.

**"Interrupted" from outside the main window**

- **R13.** When "Interrupted" is requested from outside the main window (the mini window, the Android notification),
  Kairos opens the Day view of the Personal space with the "Interrupted" dialog open, once, from any screen; in the demo,
  it leaves the demo first, as for a destination asked from outside.

**"Interrupted" in the timer notification (Android)**

- **R14.** While a timer runs, the permanent notification carries **two** buttons: "Stop" (existing), then
  **"Interrupted"**. The Android widget stays without "Interrupted" (deferred, `derangements.md`).
- **R15.** When the user touches "Interrupted" in the notification, Kairos opens on the Day view with the "Interrupted"
  dialog open, whether the application was closed or not. "Save" pauses the timer after the fact, exactly as from the
  "Now" card; "Cancel" changes nothing. A screen rotation does not reopen the dialog.

**Pomodoro settings clarified (every platform)**

- **R16.** The "Timer alerts" card keeps its settings and their values; its texts say how it works (§ Pomodoro settings
  clarified).
- **R17.** On the desktop only, the same card shows, under the bells, the switch "Mini window when Kairos is minimized"
  (FR « Mini-fenêtre quand Kairos est réduit »), with the help "While a timer runs: the time and its buttons, always on
  top." (FR « Pendant un chrono : le temps et ses boutons, toujours au premier plan. »). On by default; it belongs to the
  device (never synchronised); nothing is written while the user does not touch it. Absent on Android, on the web and in
  the demo.

**Feature catalogue**

- **R18.** The feature catalogue has a "Timer mini window" card, since 4.7.0, desktop only, with its bullet and its row
  on the Features pages of the site, in English and in French. Its text also cites the resume note, the "Resume note"
  button (`pauses-pomodoro.md`) and "Interrupted" in the Android notification: it is the only 4.7.0 card about the timer
  outside Kairos, so the only one to say it in "New in this version" (2026-12-13).

### Business rules and data

#### Following the active workspace (R10 to R12)

- The mini window (and, on Linux and macOS, its note window) appears on **every** workspace, so that the one the user
  looks at shows it. Kairos never switches the user's workspace, and never moves its main window: "Back to Kairos" brings back the main
  window on the workspace where it is, and the system decides whether that switches the workspace.
- Per system:
  - **Linux** (X11 and XWayland, which the desktop application always uses): the windows ask the window manager to be on
    all desktops, the standard way (EWMH). Verified on a real machine (GNOME on Wayland through XWayland, 2026-12-18);
    other window managers (KDE Plasma, Xfce…) follow the same standard but were not tried.
  - **macOS**: the windows join all Spaces. The call runs on real Macs (arm64 and x64) in every release build; a real
    Space switch was not observed.
  - **Windows**: Kairos calls nothing. Windows ties no virtual desktop to a window that takes no focus and shows it on
    every desktop: that is the mini window (R4). The note window takes the keyboard, so Windows ties it to the desktop
    where it opens. Kairos does not move it: the only documented call, `MoveWindowToDesktop`, needs the identifier of a
    desktop, which only a window tied to one gives, and the mini window is tied to none; opening the note window again
    on the active desktop would lose the text being typed. Observed on Windows Server 2025 (build 26100); Windows 10 and
    Windows 11 desktops were not run.
- **One screen.** With two screens or more, Kairos does nothing more (some systems show the workspaces on one screen
  only, or switch them per screen).

#### Pomodoro settings clarified (R16)

The "Timer alerts" card keeps its settings and their values; its texts now say how it works:

| Text | Before | After |
|---|---|---|
| Card intro | « Pomodoro pendant qu’un chrono tourne : une pause après un temps de concentration, un rappel pour un chrono oublié. Un seuil à 0 désactive l’alerte ; le dépassement de l’estimation est toujours signalé. » | « Pendant qu’un chrono tourne. Pomodoro : une cloche rappelle de faire une pause ; arrêtez le chrono, faites la pause, puis relancez-le : le compte repart de zéro. Un seuil à 0 désactive l’alerte ; le dépassement de l’estimation est toujours signalé. » |
| Threshold label | « Pomodoro : pause après (min de concentration) » | « Pomodoro : rappel de pause après (min) » |
| Threshold help | « Une cloche. 0 = pas de pause suggérée. » | « Une cloche, une fois par chrono. 25 = rythme classique. 0 = aucun rappel. » |

In English: "While a timer runs. Pomodoro: a bell reminds you to take a break; stop the timer, take the break, then start
it again: the count starts over from zero. A threshold of 0 turns the alert off; going past the estimate is always
reported.", "Pomodoro: break reminder after (min)", "One bell, once per timer. 25 = classic rhythm. 0 = no reminder." The
four other languages follow (`i18n.md`).

The card intro and the threshold help were rewritten a second time on 2026-12-13, with the continuous count and the bell
that waits for the end of the task: current texts in `pauses-pomodoro.md` (§ Réglages et sources); the threshold label
stays the one of the table. The card also gains a "Scientific sources" button.

#### What research says (why a reminder, and no timed break)

Original corpus (S1 to S6 below; numbered R1 to R6 before this spec was rewritten), taken up and widened on 2026-12-13 in
`pauses-pomodoro.md` § Ce que dit la recherche (claims P1 to P10, references R1 to R26, numbered on their own); that is
the base the application and the site show.

- **Short** breaks improve how one feels: a meta-analysis of 22 samples (N = 2,335) finds a small but significant effect
  of micro-breaks (10 min at most) on vigour (d = 0.36) and fatigue (d = 0.35), and no significant overall effect on
  performance (d = 0.16); the longer the break, the more performance benefits [S1].
- A short **interruption of the task** is enough to prevent the decline in vigilance over a long task: the decline would
  come from a habituation to the goal, which a brief disengagement reactivates, rather than from an exhaustion of attention
  [S2]. That is the bell's role: making one disengage.
- Left to themselves, students work in **longer** stretches, with more fatigue and distraction and less concentration and
  motivation, than those who follow fixed breaks (24 min / 6 min, or 12 min / 3 min), for as much work done [S3]. Hence a
  **reminder** at a fixed time rather than nothing.
- But two more recent studies by the same team find **no difference in productivity** between fixed breaks (Pomodoro
  25 / 5) and chosen breaks, and better moods with chosen breaks; flexibility would matter [S4, S5]. Hence a reminder
  **that commands nothing**: no imposed break timer, no automatic restart; the user decides when to stop and when to resume.
- A scoping review (32 studies) concludes to favourable effects of the Pomodoro technique on perceived concentration and
  fatigue, with only three randomised trials (n = 87) and mostly self-reported measures [S6].
- **None** of these studies names an optimal length of concentration for work: they compare rhythms of 12, 24 or
  25 minutes with free breaks, among students. Kairos's default (50 min, milestone M3) is therefore not reopened; the help
  cites the range studied, 20 to 60 min (`pauses-pomodoro.md`, which replaces "25 = classic rhythm").

### Errors and edge cases

- No running timer, Kairos in front, mini window closed by its button: no mini window (R1, R6).
- The task's note appears or disappears while the mini window is open (written from the mini window itself): the window
  takes its size from its content again, so that the row of buttons is never cut.
- Workspace switch on Windows while the note window is open: the mini window is on the new desktop, the note window is
  not; back on the first desktop, the note window is there with its text (R11). Touching "Resume note" on the new desktop
  changes nothing while the note window is open on the other one.
- A window manager or system that refuses: today's behaviour, no message (R12).

### Non-functional requirements

- **Cost**: one call when the window opens, on Linux and macOS; nothing on Windows; nothing after the window opens.
- **Privacy**: nothing leaves the device; no network, no new permission.
- **Accessibility**: 48 dp touch areas and descriptions for the five buttons (R3, `accessibilite.md`).
- **i18n**: every new or rewritten text in the six languages (`i18n.md`).

### Success criteria

- R1, R6: display rule and transitions: minimised with a timer and the setting on → open; setting off → closed unless the
  button asked; without a timer or with Kairos in front → closed; closed by its button → until the next minimisation;
  back to the front → the request is used up (`MiniTimerUiTest::theWindowShowsOnlyWhileATimerRunsAndKairosIsMinimised`).
- R2, R3, R7, R8: with a timer, the card shows the title, the live time and the estimate; past the estimate, the time sits
  in the error pill; the resume note shows under the title; the five buttons have a 48 dp area and a description;
  "Interrupted", "Resume note", "Back to Kairos" and "Close" each call their action; "Stop" ends the session and the card
  disappears (`MiniTimerUiTest::theCardCountsTheTimeTurnsRedPastTheEstimateAndItsButtonsAct`).
- R4: render: off-screen captures of the mini window, light and dark, Material and Cadran styles, with and without
  overrun (`SelfTest.kt`, `--self-test`, `desktop-mini-timer*.png`); position and dragging: manual.
- R5, R17 (hidden): the "Mini window" button exists only with a `MiniTimerService` (desktop) and calls it; without it
  (Android, web, demo), neither button nor switch
  (`MiniTimerUiTest::theNowCardOpensTheMiniWindowOnlyWhereThePlatformHasOne`,
  `MiniTimerUiTest::withoutAMiniWindowTheButtonAndTheSettingAreHidden`).
- R9: by construction (the mini window has no alert); manual.
- R10, R11, R12: the mechanism of each system (none on Windows) and the macOS behaviour that joins all Spaces with one
  option of the Spaces group (`AllWorkspacesTest::eachSystemHasItsMechanism`,
  `AllWorkspacesTest::onMacOnlyTheWindowsOnTopJoinAllSpaces`); the native calls, on the packaged application: the last
  step of `--self-test` opens a window made like the mini window, applies the system's mechanism and writes the system's
  answer to `workspaces.txt` (`AllWorkspaces.probe`; the release's macOS runners run it, `distribution.md` § Auto-test);
  on a real machine: Linux verified, macOS by the probe on GitHub-hosted runners, Windows by an experiment on a
  GitHub-hosted runner (§ Decisions and pitfalls: "Verified on Linux", "Verified on macOS", "Windows: nothing to
  call"); a real switch on macOS and on Windows 10 or 11 by the manual tests of § Decisions and pitfalls.
- R13: an `ExternalAction.INTERRUPTION` request, from another screen, opens the Day view and the dialog, once (handed back
  by `onExternalActionHandled`); in the demo, it leaves the demo first
  (`MiniTimerUiTest::interruptedFromOutsideOpensTheDialogOnTheDayView`).
- R14, R15: on a device (no emulator in the development environment): the notification carries "Stop" and "Interrupted";
  "Interrupted" opens the dialog, application closed or in memory. The CI compiles the Android application.
- R16: the three rewritten texts and the new ones in the six languages (`StringsParityTest`).
- R17: on by default (null), local to the device, never written while untouched (export unchanged)
  (`SettingsFormTest::theMiniTimerIsOnByDefaultAndOnlyTheOffStateIsWritten`, `SyncScopeTest::everySettingIsClassified`,
  `SettingsCategoryTest::everyFieldOfTheFormBelongsToACategory`).
- R18: one "Timer mini window" card, `since` 4.7.0, desktop only; bullet and row of the Features pages in English and in
  French (`FeatureCatalogTest`).

### Out of scope / deferred

- **Break timer** (countdown of the break, pomodoro cycle, long break, automatic restart of the timer): not kept (owner,
  2026-12-12), see § What research says.
- **Mini window on the web**: the "Document Picture-in-Picture" API exists only in Chromium; idea noted. The tab's title
  already carries the timer.
- **Android picture-in-picture**: the permanent notification and the widgets are enough.
- **"Interrupted" in the Android widget**: still deferred (`derangements.md` § Endroits).
- **Interruption durations in the notification** (report without opening Kairos): rejected, see § Decisions and pitfalls.
- **Mini window position kept from one launch of Kairos to the next**: idea noted.
- **Mini window without a timer** (next task, time of the day): no.
- **Two screens or more** (#349): nothing specific; the behaviour on one screen applies as the system allows.
- **macOS full-screen Spaces**: a Space taken by another application in full screen is not covered (it would need the
  "full-screen auxiliary" behaviour, which joining all Spaces does not give); not asked.
- **The main window** does not follow the workspace: only the mini window and its note window do.
- **The note window following on Windows** (R11): not done; `MoveWindowToDesktop` needs a desktop identifier that the
  mini window cannot give (it is tied to no desktop, observed), and opening the note window again would lose the text
  being typed (§ Business rules).

## 2. Technical solution

### Design

#### Model and setting (`core`)

- `Settings.miniTimerOnMinimize: Boolean? = null` and `val miniTimerOn: Boolean get() = miniTimerOnMinimize != false` (same
  rule as `askSpentOnDone`: on by default, written null when switched back on, nothing written while untouched); added to
  `SyncScope.LOCAL_SETTINGS` (a display preference of this device, like `dayBriefFolded`). `SettingsForm`:
  `bool("miniTimerOnMinimize", { it.miniTimerOn }) { s, v -> s.copy(miniTimerOnMinimize = if (v) null else false) }`,
  after `timerAlertSound`. The "Timer alerts" card shows the switch only when `services.miniTimer` is not null (desktop),
  as `UpdatesCard` shows only with `services.updates`: `SettingsFormCards(hidden = setOf("miniTimerOnMinimize"))` otherwise,
  `SectionCard` leaving out hidden keys (a field error never brings back a hidden key). Filed in `TRACKING_KEYS` (category
  "Tracking", `SettingsCategory`).
- This change did not touch `ChronoAlerts` (threshold per session, `start + pomodoroFocusMinutes`, once). Since
  2026-12-13, the threshold counts the continuous work before the session and the bell can wait for the end of the task
  (`pauses-pomodoro.md` § Compte continu et placement de la cloche): starting the timer again at once no longer resets
  the count, only a stop of 5 min or more does.

#### External "Interrupted" request (`ui`)

- `enum class ExternalAction { INTERRUPTION }` (`ui/KairosApp.kt`); `KairosApp(externalAction: ExternalAction? = null,
  onExternalActionHandled: () -> Unit = {})`, on the model of `externalDestination`: `RealOrDemoShell` leaves the demo,
  then `KairosShell` opens `Destination.DAY` in the Personal space (`openPersonal`, shared with the external destination),
  sets `NavState.interruptionRequest = true` and hands the action back. `DayScreen(interruptionRequest,
  onInterruptionRequestHandled)` sets `interrupting = true` and puts the request back to false: the flag survives the
  change of screen, where a parameter read once by the Day view would arrive before it is composed. An enum rather than a
  boolean: a second external action (widget) will not add a parameter.

#### Mini window (`ui`, `desktopApp`)

- `ui/chrono/MiniTimer.kt`: `rememberMiniTimerTask(services)` reads `repository.personalSnapshot` (the Personal view only,
  like `ChronoWatcher`) and returns a `MiniTimerTask(title, startedAt, baseMinutes, expectedMinutes, taskId, resumeNote)`
  or `null` without a timer (`taskId` and `resumeNote`: `pauses-pomodoro.md`); the expected time is
  `DurationEstimator.effectiveMinutes` (entered, else reliable learned duration), as for the overrun alert. `MiniTimer(task,
  clock, onStop, onInterruption, onBack, onClose, modifier, onNote)`, the "Right now" card made small: `inverseSurface` /
  `inverseOnSurface`, shape `large`, no shadow; title `titleSmall` on one line, time `titleLarge` through
  `rememberLiveMinutes` and `duration(…)` (the same writing as "Right now"), "estimated 1 h 30" (`now_running_estimate`)
  `bodySmall`. Past the estimate, the time sits in a `Surface` `errorContainer` / `onErrorContainer` (shape `small`, tag
  `MiniTimerTags.OVER`): the error colour alone reads badly on the inverse surface of the dark theme, the pill stays
  readable in both themes (captures `mini-timer-over-dark`, `mini-timer-cadran-over`). Five `KairosRowIconButton` (48 dp
  area), each in a Material 3 `TooltipBox` / `PlainTooltip`, its description serving as tooltip: `KairosIcons.Stop`,
  `FrontHand`, `EditNote` ("Resume note", only with `onNote`), `OpenInFull` (new, `open_in_full`), `Close`. The captures
  `mini-timer` and `mini-timer-cadran-dark` show a note. Fixed width `MiniTimerWidth` = 320 dp, height from the content.
- `ui/app/AppServices.kt`: `val miniTimer: MiniTimerService? = null`, `fun interface MiniTimerService { fun open() }`;
  `AppServices.forDemo` leaves it null. `RunningCard(onMiniTimer)` shows "Mini window" (`KairosTextButton` in
  `inversePrimary`, icon `PictureInPictureAlt`, new, `picture_in_picture_alt`) next to "Stop", in a `FlowRow`, when
  `DayScreen` passes it `services.miniTimer?.open`.
- `ui/KairosApp.kt`: `KairosSettingsTheme(services, platform, content)`, the application's theme taken from the settings
  (seed, light or dark, style, language, text zoom, level names), without the system colours: a second window is not under
  `KairosApp`.
- `desktopApp/.../MiniTimerWindow.kt`: `MiniTimerWindowState` (`requested`, `closed`, `editingNote` — the note editor is
  open, `pauses-pomodoro.md` —, `window`, a `WindowState` set at `WindowPosition(Alignment.BottomEnd)` on first display,
  of size `MiniTimerWidth` × content height, kept in the process memory) and the display rule, pure and tested:
  `visible(running, minimized, closed, requested, auto) = running ∧ minimized ∧ ¬closed ∧ (requested ∨ auto)`,
  `auto = settings.miniTimerOn`. `minimized()` puts `closed` back to false at each new minimisation; `restored()` puts
  `requested`, `closed` and `editingNote` back to false when Kairos comes back to the front. The demo does not enter it: it
  has its own database, which the mini window does not read. `MiniTimerWindow(services, state, minimized, icon,
  onInterruption, onBack)`: `Window` `undecorated = true`, `transparent = true` (rounded corners of the card),
  `resizable = false`, `alwaysOnTop = true`, `focusable = false` (does not steal the keyboard), title "Kairos", same icon,
  `onCloseRequest` = closed; content `KairosSettingsTheme` + `WindowDraggableArea` + `MiniTimer`; "Stop" calls
  `repository.stopTimer()`. A `LaunchedEffect(withNote)` asks for the size from the content again when the note line
  appears or disappears. The note is written in a `DialogWindow` (focusable, `alwaysOnTop`, 420 dp wide) holding
  `ResumeNoteEditor`, since the mini window does not take the keyboard.
- `desktopApp/.../Main.kt`: one `MiniTimerWindowState` per process; `LaunchedEffect(state.isMinimized)` calls
  `minimized()` or `restored()` (the minimised state is the one of `WindowState`, already followed through
  `windowIconified` / `windowDeiconified`); `restore()` does what `watchActivations` does (`isMinimized = false`,
  `toFront`, `requestFocus`), which uses it too. `openServices` gives `DesktopServices.open(…, miniTimer = …)` a
  `MiniTimerService` that sets `requested = true` and minimises Kairos; the opened services are kept for the mini window,
  composed after the main window in `application {}`. "Back to Kairos" calls `restore()`; "Interrupted" sets
  `externalAction = INTERRUPTION`, then `restore()`.

#### Following the active workspace (`desktopApp`, R10 to R12)

- `desktopApp/.../MiniTimerWindow.kt`: `FollowActiveWorkspace(window)`, composed in the content of the mini window and of
  the note window. When the window is shown (at once if it already is, else at its `windowOpened`), it calls
  `AllWorkspaces.join(window)`. Compose disposes the native window each time the mini window hides, so the call is made
  at each opening.
- `desktopApp/.../AllWorkspaces.kt`: `AllWorkspaces.mechanism(osName, toolkit)`: `X11` when the AWT toolkit is
  `sun.awt.X11.XToolkit`, `MAC_SPACES` on macOS, none otherwise (Windows, headless, another toolkit). Every native call
  is inside `runCatching`; a failure leaves the window as it is (R12).
  - **X11** (`X11Desktops`): the AWT peer of the window (`sun.awt.AWTAccessor`), its X window, then a `_NET_WM_DESKTOP`
    client message to the root window, `data[0] = ALL_DESKTOPS` (0xFFFFFFFF), `data[1] = 1` (source: an application),
    mask `SubstructureRedirect | SubstructureNotify`, sent under the AWT lock (`SunToolkit.awtLock`) like AWT sends its own
    `_NET_WM_STATE` messages (`XNETProtocol.requestState`). The window is already mapped when the call comes, and the
    property alone is honoured only when a withdrawn window is mapped (EWMH 1.5 § _NET_WM_DESKTOP), hence the message.
  - **macOS** (`MacSpaces`, JNA): `dispatch_async_f` on the main queue (`_dispatch_main_q`), AppKit's thread; there, every
    window of `[NSApplication sharedApplication].windows` whose `level` is `NSFloatingWindowLevel` (3, the level AWT gives to
    an always-on-top window) gets `collectionBehavior = allSpaces(collectionBehavior)`: `CanJoinAllSpaces` (1 << 0) added,
    `MoveToActiveSpace` (1 << 1) and `FullScreenPrimary` (1 << 7) removed, the other groups kept. The callback object is
    kept in a field (JNA does not keep it); it records what it did in `MacSpaces.last` (count of windows, behaviour before
    and after), for the probe.
  - **Windows**: no call (`join` does nothing).
  - `AllWorkspaces.probe()`, the last step of `SelfTest.run`: without a mechanism, a line saying so; otherwise a 16 px
    undecorated, always-on-top, non-focusable `JFrame` shown for the call: X11 → `X11Desktops.join`, "X11 : tous les
    bureaux demandés"; macOS → `MacSpaces.join()`, then up to 5 s for `MacSpaces.last`, "macOS : …"; any exception →
    "… : échec, …". The line is written to `workspaces.txt` in the captures folder and printed; it never fails the
    self-test, a native crash does.

#### Android (`androidApp`)

- `ChronoSync.running(...)`: second action "Interrupted" (`ChronoTexts.interrupted()`, existing string
  `action_interrupted`), `PendingIntent.getActivity` (request code 2, `FLAG_UPDATE_CURRENT or FLAG_IMMUTABLE`) to
  `MainActivity` with `EXTRA_ACTION = "com.skohscripts.kairos.ACTION"` set to `INTERRUPTION`, `FLAG_ACTIVITY_NEW_TASK or
  FLAG_ACTIVITY_SINGLE_TOP`.
- `MainActivity`: `actionOf(intent)` read at the first start (`savedInstanceState == null`: a rotation does not reopen
  the dialog) and in `onNewIntent`, kept in a Compose state passed to `KairosApp(externalAction = …)` and set back to
  null by `onExternalActionHandled`, like `destinationOf`. No permission, no new component. Not compiled in the
  development environment (no Android SDK): the CI compiles it.

### Data model and migrations

One setting, `Settings.miniTimerOnMinimize` (§ Model and setting); no schema change, no migration, nothing in the export
while untouched.

### Interfaces

- Setting key `miniTimerOnMinimize`: `Boolean?`, `null` (on) by default, `false` when switched off; local to the device.
- Desktop JVM options (`kmp/desktopApp/build.gradle.kts`, packaged applications): `--add-opens
  java.desktop/sun.awt.X11=ALL-UNNAMED` (existing, X11 window class and X11 calls) and `--add-exports
  java.desktop/sun.awt=ALL-UNNAMED` (the AWT peer and lock for the X11 call). Without them (unit tests, a JVM launched
  otherwise), the X11 call fails and is ignored.
- Dependency `net.java.dev.jna:jna` 5.19.1 (Apache-2.0 or LGPL-2.1, at the user's choice; Maven Central), desktop only,
  loaded only on macOS.
- Android intent extra `com.skohscripts.kairos.ACTION` = `INTERRUPTION`.

### Traceability

| Req. | Code | Tests |
|------|------|-------|
| R1, R6 | `MiniTimerWindow.kt::MiniTimerWindowState` (`visible`, `minimized`, `restored`); `Main.kt` | `MiniTimerUiTest::theWindowShowsOnlyWhileATimerRunsAndKairosIsMinimised` |
| R2, R3 | `MiniTimer.kt::MiniTimer`, `rememberMiniTimerTask` | `MiniTimerUiTest::theCardCountsTheTimeTurnsRedPastTheEstimateAndItsButtonsAct` |
| R4 | `MiniTimerWindow.kt::MiniTimerWindow`; `SelfTest.kt` (captures) | `--self-test` captures |
| R5 | `NowCard.kt::RunningCard`; `DayScreen.kt`; `AppServices.kt::MiniTimerService`; `Main.kt` | `MiniTimerUiTest::theNowCardOpensTheMiniWindowOnlyWhereThePlatformHasOne`, `MiniTimerUiTest::withoutAMiniWindowTheButtonAndTheSettingAreHidden` |
| R7, R8 | `MiniTimerWindow.kt::MiniTimerWindow`; `Main.kt` (`restore`, `externalAction`) | `MiniTimerUiTest::theCardCountsTheTimeTurnsRedPastTheEstimateAndItsButtonsAct` |
| R9 | `MiniTimer.kt` (no alert) | manual |
| R10, R11, R12 | `AllWorkspaces.kt`; `MiniTimerWindow.kt::FollowActiveWorkspace`; `SelfTest.kt` (probe); `build.gradle.kts` (JVM options, JNA) | `AllWorkspacesTest`; `--self-test` probe (`workspaces.txt`); manual on macOS and Windows 10 or 11 |
| R13 | `KairosApp.kt::ExternalAction`; `NavState.kt::interruptionRequest`; `DayScreen.kt` | `MiniTimerUiTest::interruptedFromOutsideOpensTheDialogOnTheDayView` |
| R14, R15 | `ChronoSync.kt::running`; `MainActivity.kt::actionOf` | manual on a device |
| R16 | `ui/settings/` ("Timer alerts" card), string resources | `StringsParityTest` |
| R17 | `Settings.kt::miniTimerOn`; `SettingsForm.kt`; `SyncScope.kt::LOCAL_SETTINGS`; `ui/settings/` | `SettingsFormTest::theMiniTimerIsOnByDefaultAndOnlyTheOffStateIsWritten`, `SyncScopeTest::everySettingIsClassified`, `SettingsCategoryTest::everyFieldOfTheFormBelongsToACategory` |
| R18 | `FeatureCatalog.kt` (card `mini_timer`); `site/pages/en/features.md`, `site/pages/fr/features.md` | `FeatureCatalogTest` |

### Decisions and pitfalls

- **No break timer** (owner, 2026-12-12, comment on #324): stopping and starting the timer again is enough; a reminder
  that commands nothing respects the findings on the flexibility of breaks [S4, S5]. Rejected: a break countdown (one more
  state to keep outside the database, one more alarm on Android) and an automatic restart.
- **Pomodoro default unchanged (50 min)**: research names no optimal length for work; changing the default would change
  the behaviour of existing users without evidence. The help cited 25, the classic rhythm; since 2026-12-13 it cites the
  range studied, 20 to 60 min (`pauses-pomodoro.md` § Décisions).
- **Mini window opened by a button and at minimisation** (owner, 2026-12-12); rejected "button only" (the need is to see
  the time without thinking of it) and "minimisation only" (no way to get it on demand). Setting on by default, local to
  the device.
- **Same look as "Right now"**: the inverse surface stays reserved for this card and the alert snackbar
  (`DESIGN_SYSTEM.md`); the mini window **is** this card. No new exception.
- **"Interrupted" opens the dialog** (owner, 2026-12-12), in the mini window as in the notification; rejected: duration
  buttons in the notification: Android shows only three actions there ("Stop" + two fixed durations), without source or
  note, and two reporting paths to keep.
- **Non-focusable window**: a click on the mini window does not take the keyboard from the application being worked in;
  the buttons answer the mouse. Pitfall: under some Linux window managers, `alwaysOnTop` of a non-focusable window is
  ignored; not checked in the development environment at the time (off-screen render only), to check under GNOME and KDE,
  fallback `focusable = true` if a user reports it. Seen on 2026-12-18 under GNOME (Mutter, XWayland): the mini window has
  `_NET_WM_STATE_ABOVE`. On Windows, being non-focusable is also what shows the mini window on every virtual desktop
  (§ "Windows: nothing to call"): the fallback `focusable = true` would tie it to one desktop there.
- **Error pill rather than red text** (implementation, 2026-12-12): on the inverse surface, light in the dark theme, the
  dark theme's (light) error red does not contrast; the error container keeps its contrast with its text in both themes.
  Red stays reserved for overruns.
- **No "demo" guard in the display rule** (implementation): the demo opens its own services, without
  `MiniTimerService`; the mini window reads the real database, so a demo timer never shows there, and a real timer stays
  visible even when the demo is open.
- **Position in memory only**: no extra setting for a screen coordinate that depends on the monitors plugged in.
- **Every workspace rather than moving to the active one** (2026-12-18, #349): Linux and macOS have a documented "on
  every workspace" state, applied once when the window opens; there is no notification to follow. Windows gives it by
  itself to a window that takes no focus; its pinning interface (`IVirtualDesktopPinnedApps`) is undocumented and
  changes between builds, so it is not used.
- **Linux: `_NET_WM_DESKTOP` = 0xFFFFFFFF, not `_NET_WM_STATE_STICKY`** (2026-12-18): EWMH defines STICKY as "keep the
  position fixed when the virtual desktop scrolls" (viewports), and KWin does not implement it (KDE bug 460023); "all
  desktops" is `_NET_WM_DESKTOP` = 0xFFFFFFFF. Mutter then adds STICKY by itself.
- **Linux: through AWT's internal classes, no native library** (2026-12-18): the build already opens `sun.awt.X11`;
  AWT has no call for `_NET_WM_DESKTOP`, so the client message is built with its own wrappers and sent under its lock.
  This needs one more JVM option, `--add-exports java.desktop/sun.awt=ALL-UNNAMED` (the peer through `AWTAccessor`,
  the lock through `SunToolkit`); rejected: reading `XToolkit.winMap` without the lock (racy), JNA and Xlib (the JAWT
  drawable is not the window the window manager handles).
- **Verified on Linux** (2026-12-18, GNOME on Wayland, XWayland, JDK 21.0.13): the real `MiniTimerWindow` with a running
  timer, then its note window, opened for 3 s with the options of the packaged application; `xprop` read
  `_NET_WM_DESKTOP = 4294967295` and `_NET_WM_STATE` with `_NET_WM_STATE_STICKY` on both windows (the window manager's
  own answer). Without `--add-exports java.desktop/sun.awt`, the call failed silently and both windows opened as before
  (`_NET_WM_DESKTOP = 0`, no STICKY). The workspace itself was not switched (the owner's session).
  Packaging: the Linux image of `createDistributable` carries the JNA jar and both JVM options, its `--self-test` passes
  and writes `X11 : tous les bureaux demandés`, and JNA loads under exactly the modules of its reduced runtime
  (`java.logging` included).
- **macOS: through JNA, every always-on-top window of Kairos** (2026-12-18): Java 21 offers no call for
  `collectionBehavior`, and its foreign-function interface is still a preview; JNA's own window handle on macOS reads the
  old JAWT view (`cocoaViewRef`), which current JDKs no longer give, and AWT's `CPlatformWindow` would need three more
  internal packages opened. So Kairos walks the application's windows and keeps those at `NSFloatingWindowLevel`: they
  are exactly the mini window and its note window. AppKit is called on its main thread (`dispatch_async_f`), never on
  AWT's event thread. Apple allows one option of the Spaces group at a time (an invalid set raises an Objective-C
  exception, which would stop the process), hence `MoveToActiveSpace` removed; `FullScreenPrimary` removed too (the mini
  window never goes full screen). `objc_msgSend` is called with fixed arguments, never as a variadic function (Apple
  Silicon). AWT sets `collectionBehavior` again only when the `apple.awt.fullscreenable` property changes, which Kairos
  never sets.
- **Windows: nothing to call** (2026-12-18): observed on a GitHub-hosted runner (Windows Server 2025 Datacenter, build
  26100), with the packaged application and a robot switching desktops (Windows + Control + D). A window made like the
  mini window (undecorated, always on top, non-focusable): `IsWindowOnCurrentVirtualDesktop` true, `GetWindowDesktopId`
  0x8002802B (`TYPE_E_ELEMENTNOTFOUND`: tied to no desktop), and still shown on the new desktop. A dialog made like the
  note window: `MoveWindowToDesktop` to its own desktop 0x00000000, to the desktop of the mini window 0x8002802B; not
  shown on the new desktop (`IsWindowOnCurrentVirtualDesktop` false); both back on the first desktop. So the first
  version's Windows code (check every second, open the mini window again, move the note window, `IVirtualDesktopManager`
  through JNA) did nothing and was removed before release. Pitfall: the mini window follows **because** it is not
  focusable (R4); making it focusable on Windows would tie it to one virtual desktop. Windows 10 and Windows 11 desktops
  were not run.
- **JNA rather than another way** (2026-12-18): the only free library that calls Objective-C from the JVM without writing
  native code; 5.19.1, Apache-2.0 or LGPL-2.1, about 2 MB with the native parts of every system, in every desktop
  package; ProGuard is off (`distribution.md`); it is loaded only on macOS. Its native part is unpacked at
  the first call; on macOS, the application is not signed (`distribution.md`), so no library validation refuses it; any
  failure falls back to R12.
- **Verified on macOS** (2026-12-18): the `--self-test` probe of the packaged application, on GitHub-hosted runners
  (arm64 and x64, a test build of "Kairos release"), wrote `macOS : 1 fenêtre(s) au premier plan, comportement
  [0x80 → 0x1]`: one window at `NSFloatingWindowLevel`, `FullScreenPrimary` replaced by `CanJoinAllSpaces`, no crash. A
  real Space switch was not observed (manual test below).
- **Tests**: the unit tests run without the JVM options of the packaged application and, on the CI, without a real
  desktop: they cover the pure rules (`AllWorkspacesTest`); the native calls run in the packaged `--self-test`
  (`AllWorkspaces.probe`).
- **Native crashes are not caught**: `runCatching` catches Java exceptions, not a fault inside a native call
  (`objc_msgSend`). Windows has no native call left. On macOS, the probe runs the calls in every release build, so a
  native crash stops the release before users get it; it ran without one on arm64 and x64.
- **Manual test, Linux** (two workspaces): start a timer, minimise Kairos, switch workspace (GNOME: Super + Page Down;
  KDE: Control + F2): the mini window is there, at the same place; touch "Resume note", type a word, switch back: the note
  window and its word are there.
- **Manual test, macOS** (Mission Control, two desktops): start a timer, minimise Kairos (the mini window opens), switch
  to the other desktop (Control + Right Arrow): the mini window is there, at the same place; touch "Resume note", type a
  word, switch back (Control + Left Arrow): the note window and its word are there.
- **Manual test, Windows 10 or 11** (two virtual desktops, Task view): start a timer, minimise Kairos, switch desktop
  (Windows + Control + Right Arrow): the mini window is there at once, at the same place; touch "Resume note", type a
  word, switch desktop: the note window stays on its desktop; switch back: it is there with its word.
- **On every system, one more step**: from the other workspace, touch "Back to Kairos" (or "Interrupted"), and note what
  the system does with the main window (switch to its workspace, notification, flashing taskbar entry): Kairos leaves
  it to the system (§ Following the active workspace); this path is new, since the button was never on another workspace.

### References

- **S1** Albulescu, P., Macsinga, I., Rusu, A., Sulea, C., Bodnaru, A., & Tulbure, B. T. (2022). "Give me a break!" A
  systematic review and meta-analysis on the efficacy of micro-breaks for increasing well-being and performance.
  *PLOS ONE, 17*(8), e0272460. https://doi.org/10.1371/journal.pone.0272460
- **S2** Ariga, A., & Lleras, A. (2011). Brief and rare mental "breaks" keep you focused: Deactivation and reactivation of
  task goals preempt vigilance decrements. *Cognition, 118*(3), 439–443. https://doi.org/10.1016/j.cognition.2010.12.007
- **S3** Biwer, F., Wiradhany, W., oude Egbrink, M. G. A., & de Bruin, A. B. H. (2023). Understanding effort regulation:
  Comparing "Pomodoro" breaks and self-regulated breaks. *British Journal of Educational Psychology, 93*(S2), 353–367.
  https://doi.org/10.1111/bjep.12593
- **S4** Smits, E. J. C., Wenzel, N., & de Bruin, A. (2025). Investigating the effectiveness of self-regulated, Pomodoro,
  and Flowtime break-taking techniques among students. *Behavioral Sciences, 15*(7), 861.
  https://doi.org/10.3390/bs15070861
- **S5** Göksu, A., Wiradhany, W., & de Bruin, A. B. H. (2026). When to take a break: Comparing effects of systematic
  short (Pomodoro) and self-regulated breaks on subjective experience and actual learning. *Behavioral Sciences, 16*(7),
  1158. https://doi.org/10.3390/bs16071158
- **S6** Ogut, E. (2025). Assessing the efficacy of the Pomodoro technique in enhancing anatomy lesson retention during
  study sessions: A scoping review. *BMC Medical Education, 25*, 1440. https://doi.org/10.1186/s12909-025-08001-0
- Workspace mechanisms: EWMH 1.5 § _NET_WM_DESKTOP and § _NET_WM_STATE
  (https://specifications.freedesktop.org/wm/1.5/ar01s05.html); KDE bug 460023 (https://bugs.kde.org/show_bug.cgi?id=460023);
  `NSWindow.CollectionBehavior` (https://developer.apple.com/documentation/appkit/nswindow/collectionbehavior-swift.struct)
  and "Setting Window Collection Behavior"
  (https://developer.apple.com/library/archive/documentation/Cocoa/Conceptual/WinPanel/Articles/SettingWindowCollectionBehavior.html);
  `IVirtualDesktopManager` (`MoveWindowToDesktop` takes a desktop identifier,
  https://learn.microsoft.com/en-us/windows/win32/api/shobjidl_core/nn-shobjidl_core-ivirtualdesktopmanager); OpenJDK 21
  `AWTWindow.m` (window level, collection behaviour) and `XNETProtocol.java` (`requestState`).

### Open questions

None.
