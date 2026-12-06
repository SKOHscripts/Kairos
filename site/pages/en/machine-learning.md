# On-device machine learning: how long your tasks really take

A machine-learning model that learns from your finished tasks how
long the next ones will take. It is trained and run entirely on your device:
nearest neighbours on your history, a ridge regression as a fallback, and a
check against your own data before it changes anything.

> **AI? No, machine learning.** No chatbot, no giant model, no cloud: just
> good old machine learning, robust and local, that trains on every task you
> finish. It keeps only your last 500 finished tasks and computes 200
> estimates in under a second (measured on every build). Your phone won’t even
> get warm.

- **By resemblance, with its proof.** A task you have never done before
  ("Quarterly report for the board") is compared with your finished tasks: words
  of the title, type, points, project. Its duration is the weighted median of
  the closest ones, with a range ("~45 min, between 30 and 60") and the list of
  those tasks, their real time and how similar they are. Without close tasks, a
  small regression on type and points takes over and says so.
- **Only once it has proven itself.** Kairos replays the model on your last 30
  finished tasks, without letting it see their real time, and applies it only
  if it clearly beats the default duration. Settings shows the result ("median
  error 12%, against 48% for the default duration"); otherwise the estimate is
  shown as "not reliable yet" and changes nothing.
- **Your pace.** If you are consistently slower on Monday mornings or faster in
  the evening, it learns that from your timed sessions and adjusts planned
  tasks ("Your pace: +20% on Monday").
- **It keeps you posted.** When finished tasks move the estimates of tasks to
  do, a banner (and at most one notification a day) says so, with before and
  after. Typed estimates the model clearly disagrees with are offered for
  review, never changed without you.
- **Everywhere the duration matters**: the day plan, the "Now" card, the
  overrun alert, triage in "To process", and team forecasts, where each
  model-estimated task is drawn within its own learned range.
- **Private and explainable by design.** Nothing is sent anywhere, no pre-trained
  weights, no black box: only your own history, and the same result to the bit on Android,
  desktop and web. Measured on simulated histories, it cuts the median error on
  new titles by more than half, and when there is nothing to learn it stays
  within 10% of the default duration.
  It can be switched off in Settings.

## How the estimate is chosen

For a task without a typed estimate, Kairos walks down this path and stops at
the first level whose answer is **reliable**. A level that has something to say
but too few examples is shown as "not reliable yet", never applied, and the
search goes on.

1. **Did you type an estimate?** Yes: your estimate wins, nothing is computed.
2. **Is learning on, and the task not received from a manager?** No: the default duration (step 6).
3. **Level 1, same series**: at least 3 timed occurrences? Yes: the median of the last 5, forgotten timers dropped,
   rounded to 5 min.
4. **Level 2, same title**: at least 3 timed tasks? Yes: the same median.
5. **Level 3, the model, on your device**:
   - at least 12 finished timed tasks? No: the default duration;
   - at least 3 neighbours (resemblance ≥ 25%)? If not, a known type or points, for the regression? Neither: the
     default duration;
   - the proof: an error at most 85% of the default's, on your last 30 tasks (at least 6 tested)? No: the default
     duration;
   - yes: the pace factor (day and time of day) adjusts it, and you get a duration with a range.
6. **Level 4, the default duration** (30 min unless you change it).

- **What counts as an example.** Your finished tasks with at least 2 minutes of
  real time, in the same space (personal or team). A task received from a
  manager is never estimated this way.
- **Levels 1 and 2.** Median of the last 5 occurrences (Settings: "occurrences
  considered"), without those above 3 times the median (a forgotten timer),
  rounded to 5 minutes. Reliable from 3 examples (Settings: "occurrences
  needed"). A series follows a recurring task even if you rename it; titles are
  compared ignoring case and surrounding spaces.
- **Resemblance (level 3).** The title weighs half (whole words and groups of
  three letters), type 20%, points 20%, project tag 10%, counted only on what
  the task has filled in. The neighbours are the 5 closest, above 25%.
- **The proof.** The model is replayed on your last 30 finished tasks, each time
  trained only on older ones. At least 6 must be testable, and its median error
  must be at most 85% of the default duration's. If almost all your tasks last
  about the default duration, the model cannot beat it and stays off: nothing
  is lost.
- **Your pace.** A weekday or time-of-day factor, applied only to the model's
  estimates, only if it is learned from at least 8 timed sessions in that
  group, moves the estimate by at least 10% and measurably lowers the error. It
  needs a planned day (and a fixed time for the time-of-day part).

**What you can do to get the most out of it**

| You can | What it changes |
|---|---|
| **Time your tasks** with the timer | Everything is learned from finished, timed tasks: 3 are enough for a series or a title, the model starts at 12. |
| **Fill in type and points** | 20% of the resemblance each. The regression fallback needs points, or a type used on at least 3 tasks. |
| **Keep titles consistent** | Title words are half of the resemblance, and an identical title is picked up at level 2 without the model. |
| **Add a project tag** | 10% of the resemblance, when the task has one. |
| **Stop forgotten timers** | Durations above 3 times the median are ignored. |
| **Plan on dates, fix times** | The pace factor needs a planned day, and a fixed time for the time of day. |
| **Lower "occurrences needed"** | Levels 1 and 2 answer sooner (minimum 2), with less reliable estimates. The neighbours stay at 3 at least. |
| **Read the Settings line** | "Median error 12%, against 48% for the default duration" tells you whether the proof is passed. |
