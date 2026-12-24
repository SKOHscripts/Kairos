# Features

## In short

- **On-device machine learning learns how long your tasks really
  take.** A task with a new title gets a duration from your finished tasks
  that look like it, with a range and the list of those tasks, and only once
  this beats the default duration on your own history.
  [How it works](machine-learning.md).
- **Habits, on a scientific basis.** Turn a daily, weekday or weekly recurring
  task into a habit: Kairos suggests the time you already do it, then never
  moves it, and an "After..." phrase ties it to your routine. Now and then a
  validated question asks whether you do it automatically, and your curve shows
  when the habit is installed. No streaks, no guilt: a single miss does not
  count. Every claim is sourced, in the app and on the
  [habits page](https://skohscripts.github.io/Kairos/en/habits/).
- **Sync between your devices.** Link the same file on each
  device, in a Syncthing or Nextcloud folder for example: Kairos merges it with
  each device's data, keeps everything from both sides, and lists what was
  changed on two devices at once. No account, no server: this sync never uses the
  network.
- It ranks the day's tasks with a priority score, shown on each one, and
  explains that score in one tap.
- It places each task in the gaps of the calendar, around meetings, with a
  buffer after each one.
- It protects deep-work blocks and eases the afternoon dip.
- It times the real work, alerts you when you go over the estimate, forget a
  running timer or need a break, and compares your estimates with the time
  actually spent.

The priority score comes from the WSJF method ("Weighted Shortest Job First"):

```
              value(priority) + criticality(deadline)
  score  =  ──────────────────────────────────────────
                    effort (Fibonacci points)
```

- `value(priority)` is exponential: `4^(2 − p)`, so P0 = 16, P1 = 4, P2 = 1.
- `criticality(deadline)` ramps up as the deadline approaches, or the scheduled
  date if that is closer. An overdue task stays a tier of its own: it always
  comes first, outside the score.
- `effort` is the size in Fibonacci points (1 to 21).

So small and important goes before big and distant. Every weight can be tuned
in **Settings**.

> **Why "Kairos"?** In Greek, *καιρός* means the opportune moment, the right
> instant to act, as opposed to *Chronos*, the time that flows by. That is the
> tool's job: finding the right slot for every task. Code name: **14h55**, the
> post-lunch dip, the least productive hour of the day.

## Features in detail

### Notes (capture)

A screen to empty your head without thinking about structure: a single free
text field, no priority or deadline to choose on the spot (Ctrl/Cmd+Enter
captures without leaving the keyboard). When an idea is ready, **"→ Task"**
converts it: the first line becomes the title, the rest the description, and
the task lands in "To process". The note is archived, never lost. A note can
also be edited, archived without follow-up, or deleted. An archived note comes
back: "Undo" right after archiving it, or "Unarchive" later, in "Processed /
archived".

- **Share to Kairos** (Android): share an article, a link or some text from any
  app, and choose Kairos. It becomes a note at once, without opening Kairos: the
  page title on the first line, the link below, so "→ Task" gives a task named
  after the article. Nothing is fetched online. Images can be shared too.
- **Images in notes**: add up to four images to a note when you capture or edit
  it: from the gallery or the camera on Android, a file on the desktop and the
  web, or the clipboard everywhere (Ctrl/Cmd+V in the field, or "Paste from the
  clipboard"). Each image is reduced (1600 px, JPEG) and loses its metadata,
  location included; a tap opens it full screen. Images travel with your data:
  export, backups and the linked-file sync. "→ Task" keeps them on the original
  note, which the task sheet links to.
- **Voice notes**: record up to four voice notes of two minutes in a note, from
  Notes on Android, the desktop and the web, or on Android in one tap from the
  "Voice note" Quick Settings tile (Settings → General → "Add the tile"). Each
  note gets a compact player. Recordings are encoded on your device (Opus, about
  240 KB for two minutes), never sent anywhere, and travel with your data like
  images. Android asks for the microphone the first time you record.
- **GTD explained**: Kairos follows GTD (capture, clarify, organize, reflect,
  engage). Each screen says which step it is, and "The GTD method" on Notes
  explains the five steps, where they are in Kairos and what Kairos does
  differently (it computes the order itself; Notes is also your "someday/maybe"
  list).

### Tasks

- **One-line capture**: the task lands in "To process", and the field stays
  ready for the next one.
- **Full editing**: title, description, priority, points, deadline, scheduled
  date, project, estimated duration, type, recurrence, fixed time, link,
  subtasks, blockers. A single "Save". Date fields come with a date picker,
  quick choices (Today, Tomorrow, Next Monday, In a week) and loose typing
  (`2026-9-30`, or `30/09/2026` in French).
- **Editable subtasks**: a task's sheet lists its subtasks so you can rename,
  check or delete them, on top of adding new ones.
- **Keyboard shortcuts** (desktop and web): `N` to capture, `/` to search.
- **Subtasks**: split a piece of work (where "Blocked by" chains separate
  ones; both sit in the task sheet's "Splitting and sequencing" section). Only
  the leaves are scheduled. A subtask is never less important than its parent
  (raising the parent raises it) and, without a due date of its own, is planned
  with the parent's; it never ends later. The parent shows n/m progress and the
  sum of its subtasks' durations and time spent; rows show the whole lineage
  ("A › C › D"). A switch chains new subtasks into a queue, in line order: each
  one waits for the previous one (the switch remembers your last choice).
- **Recurrence**: one Repeat menu for tasks and slots: every day, every
  working day and every week (finishing an occurrence creates the next one),
  every month on the same day and every year on the same date (created on their
  date, moved to the previous working day if it falls on a weekend or holiday).
- **Custom recurrence**: pick "Customize…" in the Repeat menu of a task or a slot
  to repeat it every N days, weeks, months or years: several days of the week
  (every 2 weeks on Tuesday and Friday), working days only, the 3rd Tuesday or
  the last Friday of the month, the same date every year, until a date or a
  number of times. For a task, choose when the next one appears: once this one
  is done, or on a fixed date. Your recurring tasks and slots keep exactly the
  same dates. Update all your devices: an older version reads a custom rule as
  no recurrence.
- **Habits**: turn a daily, weekday or weekly recurring task into a habit, with
  a fixed hour (Kairos suggests the time you usually do it, then never moves it)
  and an optional "After..." phrase that ties it to your routine. Now and then,
  when you tick it, Kairos asks one validated question: "It is something I do
  automatically", from 1 to 7. Your answers draw its curve. Kairos says
  "installed" when they stay high, and never counts streaks. Settings →
  Planning → Habits explains the approach and lists the scientific sources
  behind every claim (no "21 days": it takes weeks to months). Same sources on
  the [habits page](https://skohscripts.github.io/Kairos/en/habits/).
- **Skipped months**: if Kairos was not opened for a whole month, a "day N of
  the month" task gets no occurrence for that month. Today's Day view then
  says so, one line per series ("2 monthly occurrences were skipped: Expense
  report"): recreate them (already overdue) or ignore them, with an undo.
  Nothing is recreated without asking.
- **Snooze and move**: a task row's calendar button first offers **"Move to
  the next working day"** (snooze: the deadline moves, always to a working
  day, and the task leaves "Today" until then), then dates to schedule it on
  (tomorrow, next Monday, in a week, or any date) without touching its
  deadline, with an undo.
- **Blockers**: after blocking a task, Kairos says where it went ("Blocked"
  opens); the blocking task shows a "Blocks …" badge. A search field finds the
  task to wait for in a long list.

### "To process"

A task only enters the ranking once its **priority** and **points** are set,
in one tap on chips that say what each choice means (**P0 Critical**,
**P1 Important**, **P2 Useful**; from "1 trivial" to "21 huge"). "How to
qualify?" recalls the rule. The **type** can be picked right there too. Once
priority, points and type are set, a task with no duration gets the median of
its type (or of its points) from your finished tasks, announced with "Undo"; a
duration you entered is never touched. In the team backlog, "To qualify" offers
the **category** the same way, and its estimate comes from finished team tasks
only.

### Scheduling

- **Score** shown on every task; **"Why this position?"** details the
  calculation: what the priority is worth, what the deadline adds, and the
  effort that divides it all.
- **Placement**: tasks are laid into the gaps of the day with their duration,
  a buffer after every meeting, and overflow flagged. A task **pinned** to a
  time is never moved; a conflict is flagged. A task **scheduled** for later
  stays hidden, unless its deadline approaches.
- **Fibonacci points**: a relative size (1, 2, 3, 5, 8, 13, 21). The guide
  "How to estimate points?" shows, for each level, the median real time of
  your own finished tasks and two examples; editing suggests a duration based
  on your history.
- **Split advice**: when your finished tasks show that a point level is poorly
  estimated (actual times spread more than ×2.5, estimates off by more than
  ×1.5, or fewer than 5 tasks to tell), the task sheet suggests splitting it
  into subtasks, with a button that opens the field. The threshold is yours:
  8 points can be reliable and 5 not. Never at 1 or 2 points.
- **Level names** (Settings → Planning): call the priorities and the points
  in your own words ("Urgent", S/M/L…). The badge shows your name, the sheet
  and the guide show it with its value ("M (3)"); P0 stays red and Kairos still
  computes with the values.
- **Afternoon dip (14h55)**: during an adjustable window (1 pm → 4 pm by
  default), Kairos avoids placing complex tasks there and pulls light ones up.
  Deadlines and the critical path always come first; the displayed score does
  not change.
- **Hours by day of the week** (Settings): each day can keep the usual working
  day, have its own hours, or be a day off where nothing is scheduled
  automatically (pinned tasks keep their time). Nothing changes until you set one.
- **Several windows and contexts** (Settings): a day can have several working
  windows (morning, evening…), and a window can be reserved for a context
  (“Work”, “Home”) that groups task types. A task only goes in a window of its
  context; a task with no context goes anywhere, and a context with no window
  that day says so on its tasks. Nothing changes until you set one.
- **Learned durations**: a task without an estimate takes the median real time
  of its last timed occurrences (a recurring task, or tasks with the same
  title) once there are enough of them. It shows as `~45 min` with its source
  in “Why this position?”, and an estimate you type always wins. It can be
  switched off, or tuned, in Settings.
- **Machine-learning estimates**: a machine-learning model trained on your
  device gives a task with a new title a duration from your finished tasks
  that look like it (words of the title, type, points), with a range (“between
  30 and 60 min”) and the list of those tasks with their real time. It only
  applies once it does better than the default duration on your own last
  tasks, which Settings shows. It learns your pace by day and time,
  tells you when estimates change, and offers to review typed estimates it
  disagrees with. Everything is computed on the device, from your history only
  ([details](machine-learning.md)).
- **Likely finish date**: “when will it be done?” Kairos replays your task
  queue with the time you really track over your last 8 weeks, idle days
  included, and durations drawn within their ranges; “Why this position?” then
  gives a range (“between Tue 11/17 and Fri 11/20, if nothing more urgent
  comes up”), never a single date, and how often the deadline is met. The Week
  view says what a week can really hold (“Realistic: 12 h to 22 h”), the
  timer what comparable tasks took when yours overruns, a lingering task how
  many like it were ever done, and team forecasts give each task its own
  finish range and margin. Ranges are checked against your last finished
  tasks and adjusted to hold 8 times in 10. Before you say yes to one more
  task, “What if I take it on?” in the task sheet replays the queue without
  and with it and names the deadlines it would put at risk. Nothing is shown
  without enough tracked history, and nothing is ever written into a task.
- **Timers to check**: a forgotten timer skews everything that learns from
  your real time. In Stats, “Timers to check…” lists the sessions that ran far
  longer than their task usually takes (more than three times, and at least an
  hour more) and offers to bring them back to the usual duration; nothing is
  ticked for you, and “Undo” restores the previous durations.
- **Week and month recap**: in the Week and Month views, the “Recap” card sums
  up the period in four figures (tasks done, time tracked, time in meetings,
  what is still due); “Details” lists what was done with its time, what moved
  forward, meetings and time slots grouped by title, and what is left. “Copy
  the recap” puts it on the clipboard as plain text, ready for the weekly
  meeting.
- **What Kairos learns**: in the Recap tab (formerly Week), a second card shows
  where the duration model stands: tasks learned, its median error against the
  default duration, how often the real time fell within its range, and how it
  converged week after week, rebuilt as it was at each date. It also says how
  your estimates held over the period and which typed durations the model
  disputes.
- **Recap over a period**: next to Week and Month, the Recap tab has a Period
  mode: the last 7 days or the last 30 days, today included, sliding by one day
  every day, or a range picked with the date range picker. It shows the same
  recap and the same "What Kairos learns" card over that range, without the
  calendar grid, and "Copy the recap" names the period. Kairos keeps the last
  choice on the device.
- **What lingers**: a task with no date no longer sinks for good under the
  dated ones: once it is older than 4 of your 5 undated tasks when done, it
  counts as if it were due (an implicit deadline, learned from your own pace,
  30 days until there is enough history; for its score only, never “overdue”;
  adjustable, 0 turns it off). In the Recap tab, the “Backlog, no date” list puts the oldest first,
  counts and marks the tasks that linger, and a tap schedules one, today
  included.
- **Working days and holidays**: your country's public holidays built in,
  with extra dates in Settings.
- **Public holidays of your country**: Settings → Day and hours → Public
  holidays picks the country (Austria, Belgium, Canada, France, Germany,
  Ireland, Italy, Luxembourg, Russia, Spain, Switzerland, United Kingdom,
  United States); its national holidays, "observed" days included, are
  skipped by weekday tasks and slots, the plan and team capacity, offline. A
  new install starts with the device's country.
- **Holidays from a calendar**: in Settings → Data → Calendars, an imported
  calendar (file, link or CalDAV) can count its whole-day events as public holidays:
  company closures, school holidays, regional holidays. They are skipped like
  the country's.

### Dependencies

"Blocked by": a task with a blocker still to do leaves the schedule (section
"Blocked", lifted automatically). A blocker of an urgent task moves up in the
order (critical path). Cycles are refused.

### Slots and deep work

- **Busy slots** (meetings, lunch…), one-off or recurring (daily, weekdays,
  weekly, monthly), editable and deletable.
- **Weekday slots skip holidays**: a "weekdays" slot, like the daily stand-up,
  skips public holidays and extra days off, like a "weekdays" task.
- **Monthly slots, one day apart**: a slot can repeat every month, on a day
  ("the 15th", moved back to the previous working day like a monthly task) or
  on a weekday ("the 3rd Tuesday", "the last Friday"). On any recurring slot,
  "Only this one" skips that day or changes its title and hours for that day
  only; "Restore" brings the series back.
- **Calendar import**: Settings → Data → Calendars → "Import a calendar…" (or
  Import) reads an `.ics` file (Outlook, Google Calendar, Thunderbird,
  Nextcloud…). A preview comes first; each event becomes a read-only busy slot
  in your time zone (repeating events unfolded over the next 6 months,
  cancelled and "free" ones skipped, tentative ones kept, titles can be
  hidden), whole-day events become a badge on the day without blocking time.
  Description, location and attendees are never kept. "Reimport" replaces the
  calendar's slots from today on, never yours; "Remove" takes it all away; an
  imported slot can be deleted on its own. No account; the file import never uses
  the network.
- **Phone calendars** (Android): Settings → Data → "Use my phone calendars"
  shows the events of the calendars you tick (Google, Exchange, DAVx⁵,
  ICSx⁵, Outlook with "Sync calendars" on) as read-only busy slots, read live
  and never stored or exported. Kairos asks for calendar access only at that
  moment (an optional permission, not a network one).
- **Online connections**: Settings → Data subscribes to an ICS calendar link
  after consent and a preview. Sync is read-only, can be paused or run
  manually, and keeps the link on this device. In the web version, only
  servers that let web pages read the calendar work (often not Outlook or
  Google), and the link is kept in the browser.
- **CalDAV calendars** (Android, desktop): Settings → Data → Add a connection →
  CalDAV server (Nextcloud, Radicale, Fastmail…). Kairos lists the server's
  calendars, none ticked; you pick the ones to read, check the preview, then
  they sync read-only like a link. The password stays encrypted on this
  device; an app password is best.
- **CalDAV tasks** (Android, desktop): Settings → Data → Add a connection →
  Task inbox (CalDAV). Pick one task list of your server (Nextcloud, Radicale,
  Baikal…): each new open task noted there, from your phone or another app,
  arrives once in “To process” with its title, description, due date and
  priority. It then belongs to Kairos: changing it on the server no longer
  changes it here, and deleting it here does not bring it back; an inbox
  writes nothing to the server. The other way round, "Publish my tasks
  (CalDAV)" sends your Personal tasks (title, deadline, priority, state, and
  the descriptions if you tick the box) to a list reserved for Kairos, which
  it creates on your server, so that your calendar application shows them.
  Kairos writes that list and never reads it back: a change made elsewhere is
  replaced the next time the task changes in Kairos. Publish from one device
  only: two devices would write the same tasks twice.
- **Deep work**: a slot reserved for a single task, the most urgent one; the
  others work around it.
- **Timeline** of the day: scheduled, busy, pinned, deep work, conflicts, and a
  lane for the time actually tracked.

### Real time and alerts

- **Timer per task** (one at a time), live on the row, in "Up next", in the
  "Right now" card and in the window title; it survives closing the app and
  restarting the phone. The time spent is corrected in the task sheet
  ("Dates and time"): raise it for untimed work, lower it after a forgotten
  timer (the latest sessions are shortened, with an undo).
- **Three alerts**: going past the estimate, a forgotten timer, a suggested
  break. A banner in the app, and a system notification: Android (ongoing
  notification with a stopwatch, even with the app closed), the desktop
  notification area, the browser notification.
- **Timer guard**: a forgotten timer stops by itself after 4 hours (Settings →
  Timer and statistics, 0 = never), at that exact time, even with Kairos
  closed or the phone off. A banner or a notification says so. The task never
  gets a night of time nobody worked.
- **Pomodoro bells** (Settings → Timer and statistics, off by default): one
  light bell when it is time for a break, two when a timer has been forgotten,
  one for going past the estimate or the automatic stop. You can tell them apart
  without looking, on Android (even with the app closed), desktop and web.
- **Time spent in one tap**: tick a task done without the timer and Kairos
  asks how long it took (15 min, 30 min, 45 min, 1 h, 2 h or another value),
  with "Undo". Ticks less than a minute apart are not asked. The Recap lists
  the tasks done in the last 7 days still without a time, one tap each, or
  "Ignore". With the timer running, "Done, next" ticks the task and starts the
  timer on the next one of your plan. More real times make the learned durations
  better (Settings → Timer and statistics, on by default).
- **Interruptions**: just interrupted? "Interrupted" on the "Up next" card (or the
  `D` key on desktop and web) says so in one gesture, after the fact: roughly how
  long (2 min to 1 h, or another value), optionally by what (someone, a call, a
  message, yourself) and, if you like, a note. A running timer is paused
  retroactively, so task times stay real. The statistics show how many, the time
  lost, its share of the measured work time, when and where from, the longest calm
  stretch and the deep-work slots interrupted; the Recap adds one line. Once there
  is enough history, the usual interruptions are taken off the available time, the
  timeline and the forecast by task; deep-work slots are assumed uninterrupted.
- **Timer mini window** (desktop): while Kairos is minimized, a small window
  stays on top of the others with the running timer, its time, its estimate (the
  time turns red past the estimate) and its resume note, and five buttons: Stop,
  Interrupted (brings Kairos back with the interruption panel open), Resume note,
  Back to Kairos, Close. "Mini
  window" on the "Right now" card opens it; it opens by itself when Kairos is
  minimized during a timer, unless turned off in Settings → Timer and statistics.
  It can be dragged anywhere and never takes the keyboard from the app you work in.
  On Android, the timer notification offers "Interrupted" next to "Stop".
- **Breaks at the right moment**: the pomodoro bell counts continuous work,
  across timers and tasks, until you stop for 5 minutes; when the task is due to
  end within 15 minutes, it waits for that end and rings with the end of the
  estimate. Ticking "Done" after a long stretch suggests a break. "Resume note" on
  the "Right now" card, or in the desktop mini window, writes one line at the top
  of the description ("↪ ..."), shown again at the next timer and erased when the
  task is done. No break timer: the bell reminds, you decide. Every claim is
  sourced, in Settings → Timer and statistics → Scientific sources and on the
  [pomodoro page](https://skohscripts.github.io/Kairos/en/pomodoro/).
- **Your day**: a card at the top of the Day view presents your day in the
  morning, then the rest of it: tasks left and their estimate, what is done and
  the time worked, deadlines today and this week, the time available, the share
  of usual interruptions and the real work time left, and whether it fits. When it
  does not, it offers to book a deep-work slot in one tap (with "Undo"), or names a
  task to postpone. It folds to one line and never disappears; the daily summary
  notification carries the same figures.
- **Reminders** (Settings, off by default): a notification a few minutes
  before a fixed-time task and, if you want, when the plan moves on to the
  next task. On Android even with Kairos closed (possibly a few minutes late
  while the phone sleeps, no extra permission); on desktop and the web while
  Kairos is open.
- **Daily summary** (Settings, off by default): a "Your day" notification at
  the time you choose, with the number of tasks and slots the plan holds and the
  first three tasks with their time; nothing on a day with nothing planned. A
  tap opens the Day view.

### Views

- **Day**: "Up next", the ordered agenda, sections "To process", "Blocked",
  "Scheduled later", filters (including "Incomplete": tasks without a type,
  points or duration), backlog, timeline; "lingering for N d" badge and
  P0 overload banner. You can look at another day.
- **Home screen widgets** (Android): "Now" shows the task to do now, its times
  and the next one, with "Done" (tap twice to confirm), the timer and capture;
  "Day" lists the day hour by hour, deadlines first and finished tasks struck
  through. In the app's colours, with no extra permission; a tap opens the Day
  view.
- **Week**: seven days (deadlines, scheduled tasks, finished tasks, slots), the
  week's real time by type.
- **Move from the week**: tap a task in the Week view to move it to another
  day (public holidays and days off are flagged), with "Undo".
- **Month**: the "Month" switch of the Week view shows the whole month, one
  box per day with the number of planned tasks, a flag for deadlines, a warning
  for overloaded days and an icon for public holidays and days off, with the same
  information as lists below; tap a day to open it.
- **Statistics**: weekly throughput, estimation calibration (median real time
  per level, bias), time by type, flow, completeness. The sample size is
  shown; a small sample is marked "not reliable".
- **Statistics your way**: narrow them down by period (4, 8, 12 weeks or all)
  and with the same search and filters as the Day view (type, project,
  priority…); nothing is saved. "Export…" saves what the screen shows: the
  tables as one CSV file (ready for a spreadsheet), or one card as a PNG image
  with its date, period and filter.
- **Trends** (Statistics): tracked time day by day (week by week beyond 8
  weeks) and the estimation bias week by week, each chart with its written
  summary and sample size.
- **Correct the estimates** (Statistics): replaces the estimate of finished,
  timed tasks with the time really spent, after a preview where you untick
  the ones to keep; "Undo" brings the old estimates back.
- **When you work on each type** (Statistics): for each task type, the 2-hour
  slots where you really work (from your timer sessions), compared with your
  usual rhythm. This card only observes.
- **Your most efficient hours** (Statistics): for each type, the slot where you
  finish it fastest compared with your estimates; Best hours can use it
  (measure by efficiency, or both).
- **Best hours** (Settings, off by default): the plan prefers, between tasks of
  similar score, the hours when you usually work each type, the hours when you
  finish it faster than estimated, or both (detected from the timer, strength
  Low / Medium / High), or the preferred hour you set for a type.
  Overdue tasks and urgency still come first; the day view says when it made the
  difference.

### Data

- Everything stays on the device, with no account. The network is used only by
  the optional **online connections** (Settings → Data, off by default, one
  consent per calendar or task list), for which Android declares the `INTERNET` permission,
  and on the desktop by the update check (Settings → General → Updates). Details
  in the [privacy policy](https://skohscripts.github.io/Kairos/en/privacy/).
- **Export and import** (JSON, Settings → Data); an automatic backup precedes
  every import.
- On the desktop, the **data folder** can be changed (Settings → Data →
  "Change folder…", for a synced or encrypted folder) or set at launch with
  `--data-dir=<folder>`; it takes effect at the next start, and your data is
  copied, never moved. Settings → About → **Diagnostics**: an optional local log
  (off by default, no task content) and "Copy diagnostics" for a bug report.
  The update check follows the system proxy.
- **Linked file**: on the desktop and Android too, Settings → Data → "Create a
  file" keeps an up-to-date copy of your data (an export, which opens anywhere)
  in a folder of your choice, for example a Syncthing or Nextcloud folder,
  written 2 seconds after each change. When another device changed
  the file, Kairos merges it with your data instead of stopping.
- **Sync between devices**: link the same file on each device (Settings
  → Data → "Create a file" on the first, "Open a Kairos file" then "Merge" on
  the others). Every change is merged field by field: two devices that change
  different fields of a task both keep their change, a task deleted on one
  device and changed on the other is kept and flagged, and a value changed on
  both before they met lands in **To review** (keep this one or take the
  other). The first meeting of two devices asks before merging; the next ones
  are silent and say in one line what changed. A running timer shows on every
  device, and backups are made before a merge that changes or removes
  something. "Merge a Kairos file…" merges any export by hand, on every
  platform. The team space is never synced. Update every device to 4.0 first.
- **Web version**: data saved in the browser and, in Edge or Chrome, **linked
  to a file** kept up to date on every change. It loads nothing from another
  site: since 4.9.0, an emoji or a text in a script that its font lacks
  (Chinese, Arabic…) is drawn there as an empty box; Android and the desktop
  draw them.
- **Your own server (Docker)**: the web version as a container image for amd64
  and arm64, `ghcr.io/skohscripts/kairos`, with a ready-to-copy Compose file:
  `docker compose up -d` serves Kairos on your machine or NAS, at the version
  you choose. Your tasks stay in your browser; open it over HTTPS or on
  `localhost`. See [Install](install.md#your-own-server-docker).
- **Languages**: the interface speaks **English, French, Spanish, German, Russian
  and Italian**. Kairos follows the system language when it is one of these
  (English otherwise), or the one you pick in Settings → General → Language.
  Dates, hours and numbers follow it, and so do the sample tasks of a new
  installation. Another language? See [Translating Kairos](https://github.com/SKOHscripts/Kairos#translating-kairos).

### Finding your way

- Kairos opens on the **Home** page, the first tab of the navigation: it
  recalls what Kairos is for and what it can do, with direct access to every
  screen; it also explains how to work with a manager or a team.
- **Settings** open from the gear icon, at the top right of every screen.
- **Settings by category**: each category has its icon and a summary of what
  it holds; on a wide window, the list and the category sit side by side.
- A **"?"** button at the top of every screen: help for the screen you are on,
  access to Home and to the guided tour.
- A step-by-step **guided tour** (six steps), offered on first launch and
  available any time; a second tour presents the Team space when it is
  enabled.
- **Guided first task**: on first launch (or from the Day view while you have
  no task of your own), Kairos walks you through the real task sheet, field by
  field (title, priority, Fibonacci points, type, estimate, dates and time,
  splitting), then shows where your task lands in the day and congratulates you
  once it is really created. Nothing is written if you give up.
- **Interactive demo**: "Try it in a demo" in "Discover Kairos" opens the real
  screens on throwaway examples, in memory, and guides you through capturing,
  qualifying, timing and moving one task. Each step offers "Do it for me" or
  "My turn"; a banner and "Exit" stay visible, and your data is never touched.
- **Discover Kairos**: chapters on every feature (Settings, help or Home),
  reopened whenever you like, and a **“New in this version”** section on Home.
- **The guide remembers**: a chapter read to the end is checked, “New in this
  version” stays hidden for the version once dismissed, and “Show me the
  screen” scrolls to the exact place a card talks about and marks it for a
  moment. Settings → About → “See the guide again from the start” brings
  everything back.
- **Recurring task and Settings, step by step**: in "Discover Kairos",
  "Create my first recurring task" walks you through the real sheet and shows,
  for each rule, the next deadline it would produce; "Set up Kairos step by
  step" goes through the working day, the hours, the contexts and the best
  hours, one card at a time, and saves nothing until you press Save.
- **Give feedback**: from the help ("?") or "About & guide", a short form
  (title, context, need, observation or comment) opens a prefilled issue on
  GitHub in your browser, with the Kairos version and your platform already
  filled in; sign in to GitHub and send it. Kairos itself sends nothing.
- **Tips at the right time**: from time to time, and only when it helps,
  Kairos suggests one thing worth a look, with your own numbers: your
  statistics once enough tasks are timed, a setting (working hours, reminders,
  dark theme…) or a feature you have not tried yet, and in the Team space a
  member over capacity or tasks to watch. "Show me" takes you to the spot,
  "Later" brings it back in two weeks, "Don't suggest this again" drops it.
  Never more than one a day and two a week, nothing during the first three
  days, never over a timer, a tour or another dialog; the "Tips" switch in
  Settings → About turns them off.

### Team management (optional)

- Turn it on in **Settings → Team**; when off, nothing changes in Kairos. When
  on, a **Personal | Team** selector appears at the top.
- **Guided first team task**: from "Discover Kairos" (team space on), Kairos
  walks you through the team task sheet, field by field (assignee and their
  load, priority and size, effort, deadline, category), then says where the task
  landed. Nothing is written if you give up.
- **Members**: availability, hours per day (or different hours from Monday
  to Friday, a day at 0 being a day off, for a four-day week), absences;
  "This is me" makes the team tasks assigned to you appear in your Day view.
- **Team backlog** sorted by the same WSJF score, categories = task types.
- **Assignment** and **reassignment** of tasks to members, one by one or in
  bulk.
- **Tracking**: one row per member (in progress, to do, done), progress in 10 %
  steps, signals "late", "no progress", "bounced", limit on tasks in
  progress; a full **history** of every task.
- **Load**: everyone's capacity (availability, absences, public holidays,
  focus rate), load and rate per member, for the team and per category,
  forecast finish date of each task and deadlines at risk; **suggested split**
  of the backlog, to accept line by line.
- **Forecasts** by simulation (Monte Carlo) on the team's real history: finish
  date at 50, 85 and 95 % chance, probability of meeting each deadline, topics
  most at risk, bottleneck member, most likely outcome; **"What if…?"
  scenarios** (absence, reinforcement, reassignment, extra tasks…) compared
  side by side, then applied if you wish.
- **Your personal work counts**: if a member is "This is me", your personal
  tasks enter your load and your team forecasts (marked "Personal"), without
  leaving the Personal space; "Count in the team" (task sheet, "Qualification")
  excludes one. Your meetings in the Day view reduce your capacity, and the
  forecasts offer "My work".
- Forecasts and load take **recurring tasks** into account (every upcoming
  occurrence over the horizon) and the **time already spent** on a task.
- **File exchanges** with members who have Kairos, gathered in the
  **Exchanges** tab of the Team screen: "Send their tasks…" produces a packet
  that the member receives with **Import** (their tasks join their day, marked
  "from <manager>"); they send their progress back ("Send back progress…"),
  which the manager receives in the same place and merges after a preview. For
  each member, the tab shows the date of the last packet and the last report,
  and flags "Waiting for their report". Everyone keeps control of their own
  fields; nothing is deleted unless you choose it. Each task can carry a short
  **note** each way ("Blocked until the API key arrives"), shown with its
  author and date and kept in the task's history. A member can also
  **propose** one of their own tasks to the manager: it goes with the next
  report (title, description, duration, type), and the manager adds it to the
  backlog, declines it or decides later.
- A single user, the manager: everything stays on the device, with no account
  or network; the files travel however you like (email, USB drive…).

### Support

- A **heart** in the top bar (and a button in "About & guide") opens the
  author's [donation page](https://skohscripts.github.io/donate.github.io/).
  Kairos stays free and identical for everyone.

### Appearance

- **Theme color** of your choice (Settings → General → Appearance): ocean by default,
  seven other suggested colors (honey, the color of the logo, among them), or a free color (`#RRGGBB`). The whole theme is
  derived from it (Material Design 3), contrast included.
- On **Android 12 and later**, "System colors" follows the wallpaper colors
  (Material You).
- **Dark theme**: Kairos follows the system (dark when your phone, computer or
  browser is). The "Dark theme" switch (Settings → General → Appearance) picks the
  other theme; switching it back follows the system again. Exported statistics
  images stay light.
- **Text size**: a four-step zoom (100 %, 115 %, 130 %, 150 %) in Settings →
  General → Appearance, for scaled desktop screens or just comfort. 100 % is the
  default; on Android it adds to the system font size. Touch targets keep their size.
- **Cadran style**: a second look next to Material, in Settings → General →
  Appearance. Cadran is clean and inspired by iOS: neutral greys, white grouped
  cards, bold titles, buttons that fade under your finger, iOS-style segments and
  switches. It keeps your color (as the accent), the dark theme and the text size;
  red, green and purple keep their meaning. A new installation starts in Cadran
  (from 4.10); an existing one keeps its style, and Material stays a choice.
- At launch, a **startup page** (Android, desktop, web): the sundial hand makes
  one turn and settles on the logo, then the app fades in. A tap skips it.

## Feature list

Every feature in one table, in the order of the in-app list (Home → "Feature list"), with the
version that brought it and the platforms it exists on.

| Chapter | Feature | Since | Platforms |
|---|---|---|---|
| First steps | Capture without thinking | 3.0.0 | All |
| First steps | Share to Kairos | 4.6.0 | Android |
| First steps | Images in notes | 4.6.0 | All |
| First steps | Voice notes | 4.6.0 | All |
| First steps | The GTD method in Kairos | 4.1.0 | All |
| First steps | Keyboard shortcuts | 3.0.0 | Desktop, Web |
| First steps | Qualify in one click | 3.0.0 | All |
| First steps | Do things in order | 3.0.0 | All |
| First steps | Discover Kairos | 3.4.0 | All |
| First steps | Create your first task | 3.4.0 | All |
| First steps | Interactive demo | 3.13.0 | All |
| First steps | The guide remembers and shows the spot | 3.7.0 | All |
| First steps | Recurring task and Settings, step by step | 3.9.0 | All |
| First steps | Give feedback | 4.1.0 | All |
| First steps | Tips at the right time | 4.2.0 | All |
| Plan | Priority, points and estimate | 3.0.0 | All |
| Plan | Split advice | 4.1.0 | All |
| Plan | Level names | 3.9.0 | All |
| Plan | Score | 3.0.0 | All |
| Plan | Placement in the day | 3.0.0 | All |
| Plan | Afternoon dip | 3.0.0 | All |
| Plan | Several windows and contexts | 3.5.0 | All |
| Plan | Plan around your best hours | 3.6.0 | All |
| Plan | Hours by day of the week | 3.4.0 | All |
| Plan | Working days and holidays | 3.0.0 | All |
| Plan | Public holidays of your country | 4.4.0 | All |
| Plan | Holidays from a calendar | 4.4.0 | All |
| Follow | Timeline of the day | 3.0.0 | All |
| Follow | Track time | 3.0.0 | All |
| Follow | Three timer alerts | 3.0.0 | All |
| Follow | Timer guard | 4.1.0 | All |
| Follow | Pomodoro bells | 4.1.0 | All |
| Follow | Time spent in one tap | 4.5.0 | All |
| Follow | Interruptions | 4.5.0 | All |
| Follow | Timer mini window | 4.7.0 | Desktop |
| Follow | Breaks at the right moment | 4.7.0 | All |
| Follow | Your day | 4.5.0 | All |
| Follow | Learned durations | 3.4.0 | All |
| Follow | Machine-learning estimates | 4.0.0 | All |
| Follow | Likely finish date | 4.1.0 | All |
| Follow | Timers to check | 4.1.0 | All |
| Follow | Week and month recap | 4.1.0 | All |
| Follow | What Kairos learns | 4.1.0 | All |
| Follow | Recap over a period | 4.7.0 | All |
| Follow | What lingers | 4.1.0 | All |
| Follow | When you work on each type | 3.5.0 | All |
| Follow | Your most efficient hours | 3.9.0 | All |
| Follow | Your day on the home screen | 3.12.0 | Android |
| Follow | Plan the week | 3.0.0 | All |
| Follow | The month at a glance | 3.8.0 | All |
| Follow | Move a task from the week | 3.7.0 | All |
| Follow | Recap and statistics | 3.0.0 | All |
| Follow | See how things evolve | 3.8.0 | All |
| Follow | Correct your estimates | 3.8.0 | All |
| Follow | Statistics your way | 3.7.0 | All |
| Organize | Subtasks | 3.0.0 | All |
| Organize | Editable subtasks | 3.3.0 | All |
| Organize | Recurrence | 3.0.0 | All |
| Organize | Custom recurrence | 4.8.0 | All |
| Organize | Habits | 4.6.0 | All |
| Organize | Skipped months | 3.13.0 | All |
| Organize | Snooze and move | 3.0.0 | All |
| Organize | Blockers | 3.0.0 | All |
| Organize | Busy slots | 3.0.0 | All |
| Organize | Deep work | 3.0.0 | All |
| Organize | Weekday slots skip holidays | 3.7.0 | All |
| Organize | Monthly slots, and one day apart | 3.8.0 | All |
| Organize | Import your meetings from a calendar | 3.10.0 | All |
| Organize | Phone calendars | 3.10.0 | Android |
| Organize | Online connections | 4.2.0 | All |
| Organize | CalDAV calendars | 4.4.0 | Android, Desktop |
| Organize | CalDAV tasks | 4.11.0 | Android, Desktop |
| Organize | Sync between your devices | 4.0.0 | All |
| Team | Guided first team task | 3.8.0 | All |
| Team | The members | 3.1.0 | All |
| Team | Your personal work counts | 3.3.0 | All |
| Team | The backlog | 3.1.0 | All |
| Team | Assign | 3.1.0 | All |
| Team | Tracking | 3.1.0 | All |
| Team | Team load | 3.1.0 | All |
| Team | Forecasts | 3.1.0 | All |
| Team | Exchanges | 3.1.0 | All |
| Settings | Plain settings, defaults one tap away | 3.4.0 | All |
| Settings | Settings sorted by category | 3.7.0 | All |
| Settings | Reminders before it is time | 3.8.0 | All |
| Settings | Your day in one notification | 3.12.0 | All |
| Settings | Theme color | 3.1.0 | All |
| Settings | Dark theme | 3.7.0 | All |
| Settings | Text size | 4.1.0 | All |
| Settings | Cadran style | 4.3.0 | All |
| Settings | Languages | 3.11.0 | All |
| Settings | Your data and your manager | 3.0.0 | All |
| Settings | A copy of your data in a synced folder | 3.10.0 | All |
| Settings | Web version | 3.0.0 | Web |
| Settings | Your own server (Docker) | 4.9.0 | Web |
