# Recurrence (tasks and slots) and "Postpone"

_Role: obligations that repeat (tasks and time slots), computed by one rule and one engine, and "Postpone" to the next
working day. Files covered: `kmp/core/.../core/model/RepeatRule.kt`, `core/model/RecurrencePreset.kt`,
`core/model/Task.kt` and `core/model/TimeBlock.kt` (`recurrence`, `recurrenceRule`, `recurrenceCode`, `repeatRule`),
`core/engine/Recurrence.kt`, `core/engine/RecurrenceMigration.kt`, `core/team/TeamWork.kt` (`occurrences`,
`seriesDates`), `core/habit/Habits.kt` (eligibility and expected count), `core/sync/SyncScope.kt` (pre-4.8 view),
`core/sync/SyncRecords.kt`, `core/sync/SyncReconcile.kt` (`taskUid`), `core/sync/SnapshotMerge.kt` (`keepById`),
`data/.../KairosRepository.kt` (`load`, `write`, `merge`, `restoreSynced`, `migrateStored`,
`toggleDone`, `ensureCalendarOccurrences`, `skipCalendarMonth`, `stopCalendarSeries`, `recreateSkippedOccurrences`,
`ignoreSkippedOccurrences`, `restoreSkipNotice`, `snooze`, `updateTask`, `updateBlock`, block exceptions),
`data/.../ExportCodec.kt`, `data/.../Mappers.kt`, `ui/recurrence/RecurrencePicker.kt`, `ui/day/EditTaskDialog.kt`,
`ui/day/Blocks.kt`, `ui/day/DayScreen.kt`, `ui/day/SkippedSeriesNotice.kt`, `ui/day/Dates.kt` (`monthName`,
`dayMonthLong`), `ui/guide/FirstTaskCoach.kt` (`RecurrencePreview`), `ui/guide/FeatureCatalog.kt`. Tests:
`core/.../model/RepeatRuleTest.kt`, `core/.../model/RecurrencePresetTest.kt`, `core/.../engine/RecurrenceTest.kt`,
`core/.../engine/CustomRecurrenceTest.kt`, `core/.../engine/RecurrenceMigrationTest.kt`, `core/.../engine/LegacyRecurrence.kt`
(the pre-4.8 calculation, test oracle only), `core/jvmTest/.../engine/DifferentialTest.kt` (calendar golden file),
`core/.../sync/SyncRecordsTest.kt`, `core/.../habit/HabitsTest.kt`, `core/.../team/TeamWorkTest.kt`,
`data/.../KairosRepositoryTest.kt`, `data/.../CalendarSeriesTest.kt`, `data/.../CustomRecurrenceRepositoryTest.kt`,
`data/.../RecurrenceMigrationRepositoryTest.kt`, `data/.../BlockExceptionMigrationTest.kt`,
`desktopApp/.../RecurrencePickerUiTest.kt`, `RecurrenceCoachUiTest`, `SkippedMonthsUiTest`, `CalendarSeriesUiTest`,
`BlockOccurrenceUiTest`, `FeatureCatalogTest`, `StringsParityTest`._

Status: implemented in 4.8.0 (first in `4.8.0-beta.1`). Tickets: #108, #109, #110, #111, #197, #282 (rules with a code,
up to 4.7), #335 (custom rule, one menu, 2026-12-14), #337 (one engine, every series rewritten at the first launch,
2026-12-14). This spec replaces the former `recurrence.md` (old format) and `recurrence-personnalisee.md`.

## 1. Business need

### Problem and goal

Up to 4.7 Kairos had two closed lists of rules: five for tasks (daily, working days, weekly, monthly, "day N of the
month") and five for slots (daily, working days, weekly, "monthly (day 15)", "monthly (3rd Tuesday)"). Common cases were
impossible (every 2 weeks, every 3 days), the two lists disagreed ("3rd Tuesday" for slots only), and "monthly" and "day N
of the month" looked the same while differing only in **when** the next occurrence is born.

4.8 brings one rule, "every N days, weeks, months or years", with the trigger as a separate choice, one menu and one
editor for tasks and slots (#335). Since #337, this rule is also the **only** stored form and the **only** calculation:
every existing series is rewritten to it at the first launch of 4.8, without any action from the user and without
changing a single date. Files and devices that still speak the pre-4.8 codes keep working.

"Postpone" moves a task to the next working day.

### Users and roles

- **The user** (solo): creates and edits recurring tasks and slots; completes, deletes and postpones occurrences.
- **The team manager** (`equipe.md`): team tasks recur like personal ones; their future occurrences are projected in the
  team load.
- **Another device or an older version**: a second device still on 4.7 or older, or an export read by such a version,
  must keep reading every series that has a pre-4.8 code.

### Requirements

**The rule**

- **R1.** A rule reads "every **N** days | weeks | months | years", N from 1 to 99. Days: a "working days only" switch
  (weekends and the public holidays of the settings do not count; the grid starts on the first working day from the start
  date). Weeks: one or more weekdays, at least one (the start date's by default); weeks are counted from the start date's
  week; holidays change nothing. Months: "day N" (clamped to the end of short months) or "the Nth weekday" (1st to 4th, or
  last). Years: the same date every year (29 February falls on the 28th in other years) or the Nth weekday of the same
  month.
- **R2.** "Day N" of a month or a year moves back to the previous working day when it falls on a weekend or a holiday
  ("move back", on by default); the Nth weekday never moves. The period of the start date keeps the start date: it never
  moves back before it.
- **R3.** A series ends never (default), on a date (the last possible occurrence, included), or after a number of times
  (1 to 999, the first one included).
- **R4.** The start date of a task is its due date, else its scheduled date, else the day shown; it is always the first
  possible date of the series. A slot starts on its own day. A due date earlier than the start date of its rule starts the
  grid there.

**Tasks: when the next one appears**

- **R5.** "Once this one is done" (default): completing the task creates the next one, at the first date of the rule
  after the due date, or after today when it is done late (no burst of catch-up occurrences, and the grid never drifts).
  For months and years, the next one is in a later calendar month than that base date (a monthly task done early, or moved
  earlier, never comes back in the same month). Nothing appears while the task is not done. Done, reopened and done again:
  one next occurrence only.
- **R6.** The next occurrence copies title, description, priority, points, type, estimate, project, rule, fixed time (same
  hour, new day), space and assignee, and the habit (`habitSince`, `habitAfter`, never `habitScore`); its scheduled date is
  its due date; it keeps the series (`seriesId` of the task, else its id; a task received from a manager never opens a
  personal series).
- **R7.** "On a fixed date": each occurrence appears by itself, whether the previous one is done or not, at the **start of
  its period** (the day itself for days, the Monday of its week for weeks, the 1st of its month for months and years), and
  no longer once its period is over: an occurrence Kairos was not opened for is not created afterwards (R18 tells it).
  An occurrence left open is never touched; completing one creates nothing.
- **R8.** An occurrence on a fixed date is **covered** (not created) when the series already has an occurrence for it or a
  later one, when one of its occurrences has its due date inside that period (unless the rule has several dates per week),
  or when the user dismissed it (R16, R19).
- **R9.** A task saved with a fixed-date rule and no period yet becomes the first occurrence whose period is not over (its
  due date, its scheduled date when empty, its period); otherwise the calendar would create a second one.
- **R10.** "After N times" counts the tasks of the series for "once this one is done" (a deleted or archived occurrence
  still counts) and the dates of the rule from the start date for a fixed-date series and a slot.
- **R11.** A subtask is never a series on its own: a fixed-date series that has a member under a parent is ignored, and
  each new occurrence of a parent series gets a copy of the subtasks of the latest occurrence that had some (title,
  description, priority, points, type, estimate, project; same due and scheduled date as the parent; no rule).

**Tasks: deleting an occurrence on a fixed date**

- **R12.** Deleting an occurrence of a fixed-date series asks what to do: "Only this one" deletes it (and its direct
  subtasks) and it does not come back; "Stop the series" deletes it the same way and removes the rule from the other
  members, which stay in the history without touching their `updatedAt`; "Cancel". A series "every month, day N, on a
  fixed date" (the rule of the pre-4.8 "day N of the month") keeps its pre-4.8 words: "Only this month", and a body that
  names day N.

**Tasks: skipped occurrences notice**

- **R13.** On today's Day view only, one discreet line per personal monthly fixed-date series (unit months, any interval)
  that has skipped occurrences: "2 monthly occurrences were skipped: Expense report", with "Recreate them" and "Ignore".
  Showing it writes nothing; it never blocks and is never tinted.
- **R14.** An occurrence is **skipped** when its month is after the series' first covered month, before the current
  month, within the last twelve months, not covered by any member (its period or a due date in that month) and later than
  the "Ignore" watermark.
- **R15.** "Recreate them" creates one occurrence per skipped date, due on that date (moved back like any occurrence, so
  already overdue), without fixed time, with the fields of the latest member; a message offers "Undo" (the created
  occurrences are deleted). Recreating twice creates once; nothing to recreate shows no message.
- **R16.** "Ignore" hides those occurrences for good (a later gap gives a new notice); a message offers "Undo" (the
  notice comes back). "Only this one" (R12) writes the same watermark. Restoring the default settings keeps it.

**Slots**

- **R17.** A recurring slot appears at the same time on the days of its rule, never before its origin; it is never
  "done", so its occurrences are always computed (fixed date). Deleting it, or editing "All occurrences", acts on the
  whole series.
- **R18.** A slot's recurring dialog opens on "Only this one" / "All occurrences" ("Only this one" by default). "Only this
  one" changes the title and times of that day only, or "Skip this day" (message with "Undo"); a skipped or changed
  occurrence also offers "Restore". The day's slot list shows a skipped occurrence struck through with "skipped this day",
  a changed one with "changed this day". The exception applies wherever the slot counts (Day view timeline and plan, Week
  view, "me" load in the Team space).
- **R19.** "Working days" slots skip weekends and the holidays of the settings, like working-day tasks; daily and weekly
  slots ignore holidays.

**Menu and editor**

- **R20.** The "Recurrence" field of the task sheet and of the slot dialog is the same menu: "None", "Every day", "Every
  working day", "Every week (on Tuesday)", "Every month (on the 15th)", "Every year (on March 14)", then, under a divider,
  "Customize…". The words in brackets follow the start date (R4). For a task, days, working days and weeks are "once this
  one is done"; month and year are "on a fixed date", moved back to the previous working day.
- **R21.** The field shows the menu entry when the rule is exactly that entry for its start date; otherwise the summary of
  the rule, capitalised ("Every 2 weeks on Tuesday and Friday"), so series the menu no longer offers keep their rule and
  stay readable. Saving a sheet unchanged keeps its rule unchanged.
- **R22.** "Customize…" opens the "Custom recurrence" dialog: "Repeat every" (number, 1 to 99) and the unit; the unit's
  choices (R1, R2); "The next one appears" (tasks only); "Ends"; a one-sentence summary; "Cancel" and "OK" (disabled while
  a number or date is invalid). It opens on the current rule, else weekly on the start date's weekday.
- **R23.** A task's summary names its trigger only when it differs from what the menu gives its unit ("on a fixed date"
  for days and weeks, "once this one is done" for months and years). A slot row keeps a short badge of its unit ("daily",
  "working days", "weekly", "monthly", "yearly"); a task row keeps the repeat icon.
- **R24.** At 360 dp the dialog fits the window, every control has a 48 dp target, and every weekday chip has the full
  day name for screen readers.

**One engine and migration (#337)**

- **R25.** Every series, created at any version, is computed by the rule of R1-R4: there is no other calculation.
- **R26.** At the first launch of 4.8 (and at every launch after), every task and slot still stored with a pre-4.8 code is
  rewritten to its rule, without any action from the user and without changing its dates or its `updatedAt`. The same
  happens to anything that arrives with a pre-4.8 code (import, sync, the menu).
- **R27.** Every pre-4.8 code has a rule that gives exactly its dates (table of § Business rules); the rewritten series
  keeps its next dates, its skipped-occurrence notices, its "Only this month" and "Ignore" choices, its subtasks and its
  habit.
- **R28.** The "monthly, once done" task series of 4.7 keeps its behaviour: the next one comes in the month after the
  base date's month, on its day clamped to short months (31 January → 28 February → 31 March).

**Compatibility**

- **R29.** An export, and the data sent to the sync file, write a series with its pre-4.8 code whenever its rule has one
  (table of § Business rules); the other rules travel as their text. A file or a sync from 4.7 or older is read without
  loss; a 4.7 device keeps reading every series that has a code.
- **R30.** A database, an export or a sync that only uses rules with a pre-4.8 code exports byte-identically before and
  after the migration.

**Habits and team**

- **R31.** A task can be a habit when its rule is "every day", "every working day" or "every week on one day", once
  done, without end (`habitudes.md`); the expected count of a regular series follows that rule.
- **R32.** The team load projects the future dates of each team series from its rule, after its open occurrence: the next
  dates for "once this one is done", the next periods for "on a fixed date".

**Postpone**

- **R33.** "Postpone" moves the due date to the working day after it (Friday → Monday, or Tuesday when that Monday is a
  holiday), from today when the due date is past, and schedules a personal task for that day.

### Business rules and data

- **Rule** (`RepeatRule`): unit (days, weeks, months, years), interval 1-99, working days only (days), weekdays (weeks,
  0 = Monday), day N 1-31 or rank 1-4 / last with its weekday (months, years), month 1-12 (years), move back (day N),
  trigger (once done / on a fixed date; a slot is always on a fixed date), start date (tasks), end date or count 1-999
  (exclusive).
- **Occurrence**: its **nominal** date (the date the rule names) and its date (after moving back). The nominal date, as
  ISO text (`2026-08-01`), is the occurrence's **period key** (`recurrencePeriod`) for a fixed-date task: moving back
  never changes the key.
- **Series**: the tasks that share `seriesId` (or the id of the first task). A fixed-date series is personal or team
  (`space`); the assignee is not part of it.
- **Watermark** (`Settings.recurrence.skipIgnored`): series key `rule:<rule text without start>|<title>` → the latest
  dismissed period key; it hides that occurrence and every earlier one. The key is the same on every device.
- **Pre-4.8 codes and their rules** (each pair gives exactly the same dates):

  | Pre-4.8 code | Rule | Pre-4.8 extra fields |
  |---|---|---|
  | Task `daily` | every 1 day, once done | |
  | Task `weekdays` | every 1 day, working days only, once done | |
  | Task `weekly` | every 1 week on day D, once done | `recurrenceDayOfWeek` = D |
  | Task `monthly` | every 1 month on day N, no move back, once done | `recurrenceDayOfMonth` = N |
  | Task `monthly_on_day` | every 1 month on day N, move back, on a fixed date | `recurrenceDayOfMonth` = N, period `YYYY-MM` |
  | Slot `daily` | every 1 day | |
  | Slot `weekdays` | every 1 day, working days only | |
  | Slot `weekly` | every 1 week on the origin's weekday | |
  | Slot `monthly_day` | every 1 month on the origin's day, move back | |
  | Slot `monthly_weekday` | every 1 month on the origin's rank and weekday | |

  None of them has an end. A pre-4.8 weekly or monthly task without anchor takes the weekday or day of its due date, else
  of the day of the migration. A pre-4.8 "day N" period `YYYY-MM` becomes the nominal date of that month; a watermark
  `N|title` becomes the series key of that rule and the nominal date of its month.

### Errors and edge cases

- An unreadable rule text reads as "no rule", like an unknown code.
- A rule without start date (pre-4.8 series, rewritten) starts from its due date, else today: for the interval-1 rules of
  the table the grid does not depend on it.
- A pre-4.8 "day N" series made of separately created tasks (same title, day and space) becomes one series.
- A series stopped, renamed or deleted leaves its watermark (a few bytes, never purged).
- A `rule:<number>` watermark written by `4.8.0-beta.1` (local id) is rewritten to the shared key when its series is
  found, dropped otherwise.
- Months skipped more than twelve months ago are not offered; a month deleted by hand is seen as skipped ("Ignore" is there
  for that).
- A 4.7 device reads a rule without code as "no rule"; editing that task there can erase its rule at the next merge.

### Non-functional requirements

- `core` stays pure: today, holidays and the clock are parameters.
- The migration is idempotent and writes nothing when nothing is legacy; a launch with migrated data costs one pass over
  the tasks.
- Every text exists in the six languages; targets of 48 dp; nothing overflows at 360 dp.

### Success criteria

- R1, R2, R3: every 2 weeks on Tuesday and Friday, every 3 days and every 2 working days (Ascension skipped), the last
  Friday and the 31st of each month (moved back), 29 February each year, the 2nd Sunday of May, every 2 years, end on a
  date and after N times (`RepeatRuleTest::every_two_weeks_on_tuesday_and_friday`, `every_three_days_and_every_two_workdays`,
  `the_last_friday_and_the_31st_of_each_month`, `yearly_rules_keep_february_29_and_the_nth_weekday`,
  `a_series_ends_on_a_date_or_after_n_occurrences`); text round trip and RRULE syntax
  (`every_rule_round_trips_through_its_text`, `the_text_follows_the_rrule_syntax_with_kairos_parts`,
  `an_unreadable_text_reads_as_no_rule_and_legacy_codes_do_not_change`).
- R4: a due date earlier than the start starts the grid there (`CustomRecurrenceTest::a_due_date_before_the_start_starts_the_grid`).
- R5, R6: `RecurrenceTest::spawn_copies_fields_and_advances_deadline`, `spawn_shifts_pinned_time_to_new_deadline_same_hour`,
  `weekdays_never_lands_on_a_holiday`, `spawn_overdue_recurring_restarts_from_today`, `spawn_guards_against_duplicates`,
  `weekly_anchor_survives_late_completions`, `next_occurrence_of_a_team_task_starts_clean`;
  `CustomRecurrenceTest::after_done_gives_the_next_date_of_the_grid_and_restarts_from_today_when_late`,
  `a_monthly_rule_done_early_comes_back_next_month`.
- R7, R8: `RecurrenceTest::calendar_generates_this_month_once`, `calendar_seed_deadline_this_month_counts_as_occurrence`,
  `calendar_moves_back_to_previous_business_day`, `calendar_uses_most_recent_representative_and_keeps_open_past_month`,
  `calendar_series_key_includes_space_but_not_assignee`; `CustomRecurrenceTest::a_fixed_date_rule_never_comes_back_on_completion`,
  `fixed_date_occurrences_appear_at_the_start_of_their_period_once`,
  `a_fixed_date_month_moves_back_to_the_previous_workday_and_keeps_its_nominal_key`, `a_later_occurrence_covers_an_earlier_period`;
  `RecurrenceTest::the_occurrence_key_is_its_period_else_the_nominal_date_of_its_deadline_period`.
- R9: `CustomRecurrenceTest::the_first_fixed_date_occurrence_is_the_one_whose_period_is_not_over`;
  `CustomRecurrenceRepositoryTest::aFixedDateRuleBecomesItsFirstOccurrenceThenSkipsOnlyOne`, `switchingToAnotherRuleResetsItsPeriodKey`.
- R10: `CustomRecurrenceTest::after_n_occurrences_the_series_stops`.
- R11: `RecurrenceTest::a_series_with_a_member_under_a_parent_is_no_series`,
  `subtasks_are_copied_from_the_latest_occurrence_that_has_some`; `CalendarSeriesTest`.
- R12: `CalendarSeriesTest` ("Only this month" and its watermark that never moves back, "Stop the series");
  `CalendarSeriesUiTest`; `RecurrenceTest::recreated_occurrences_fall_on_the_business_day_before_day_n_of_each_skipped_month`
  (`monthlyDay`).
- R13, R14: `RecurrenceTest::skipped_months_lie_between_the_series_start_and_the_current_month`,
  `a_done_or_archived_occurrence_covers_its_month`, `a_deadline_inside_a_month_covers_it`,
  `only_the_last_twelve_months_are_offered`, `ignoring_hides_months_up_to_the_watermark_and_a_later_gap_shows_again`,
  `a_series_started_this_month_a_team_series_and_other_rules_have_no_notice`, `series_are_keyed_by_title_and_day_of_month`;
  `CustomRecurrenceTest::a_custom_monthly_series_has_a_skipped_notice`; `SkippedMonthsUiTest`.
- R15, R16: `RecurrenceTest::recreated_occurrences_fall_on_the_business_day_before_day_n_of_each_skipped_month`;
  `KairosRepositoryTest::recreatingSkippedOccurrencesIsIdempotent`, `ignoringASkipNoticeWritesTheWatermarkAndUndoRestoresIt`,
  `theSkipNoticeSurvivesAnExportAndIsAbsentByDefault`; `SettingsFormTest.restoringDefaultsKeepsTheSkipNotices`;
  `SkippedMonthsUiTest`.
- R17, R18, R19: `RecurrenceTest::weekday_slots_skip_holidays_like_weekday_tasks`,
  `weekday_slots_keep_every_workday_of_a_week_without_holiday`, `daily_and_weekly_slots_ignore_holidays`,
  `monthly_day_slots_clamp_to_the_end_of_month_and_move_back_to_a_workday`, `monthly_day_slots_skip_holidays_like_monthly_tasks`,
  `a_monthly_day_slot_moved_back_can_land_in_the_previous_month`, `monthly_weekday_slots_keep_the_rank_of_their_origin`,
  `an_exception_skips_or_changes_one_occurrence_only`; `CustomRecurrenceTest::a_custom_slot_follows_its_rule_and_its_exceptions`;
  `DayViewTest`, `WeekViewTest`, `TeamWorkTest`; `KairosRepositoryTest::oneOccurrenceIsSkippedChangedOrRestoredWithoutTouchingTheSeries`,
  `deletingASeriesDeletesItsExceptionsAndExportsRoundTripThem`; `BlockExceptionMigrationTest`; `BlockOccurrenceUiTest`.
- R20, R21: `RecurrencePresetTest::eachEntrySavesTheRuleItNames`, `aRuleIsAnEntryOnlyForItsStartDate`;
  `RecurrencePickerUiTest::theMenuNamesTheStartDateAndEveryMonthIsOnAFixedDate`, `everyYearIsACustomRuleOnAFixedDate`,
  `aSeriesTheMenuNoLongerOffersIsReadByItsSummaryAndKept`; `CustomRecurrenceRepositoryTest::savingAnUnchangedSheetKeepsItsRule`.
- R22, R23, R24: `RecurrencePickerUiTest::everyTwoWeeksOnTuesdayAndFridayIsSavedAsACustomRule`, `theDialogFitsA360dpWindow`;
  `StringsParityTest`.
- R25, R27: for each pre-4.8 code, the rule gives the same dates as the pre-4.8 calculation (`LegacyRecurrence`, test
  oracle), for every start date of 2026 to 2028 and with holidays (`RepeatRuleTest::legacy_task_rules_keep_their_next_deadline`,
  `legacy_day_n_of_the_month_keeps_its_occurrences`, `legacy_slot_rules_keep_their_occurrences`); calendar golden file
  unchanged (`DifferentialTest.calendar_matches_golden`).
- R26: `RecurrenceMigrationTest::every_legacy_task_and_slot_becomes_its_rule`, `migration_is_idempotent_and_keeps_updated_at`,
  `day_n_tasks_of_one_title_become_one_series`, `watermarks_become_shared_series_keys`;
  `RecurrenceMigrationRepositoryTest::aLegacyDatabaseIsRewrittenAtLaunchWithoutChangingItsDates`,
  `aLegacyImportAndALegacySyncAreRewrittenToo`, `aLegacyMenuChoiceIsStoredAsItsRule`;
  `CustomRecurrenceTest::legacy_and_custom_series_are_computed_by_one_engine`; `SyncRepositoryTest::twoDevicesConvergeThroughTheFile`
  (a migrated example slot does not come back twice from a merge).
- R28: `RecurrenceTest::monthly_keeps_its_day_after_a_short_month`, `monthly_occurrences_carry_their_anchor`;
  `KairosRepositoryTest::aMonthlyTaskKeepsItsDayEvenWhenItsFebruarySheetIsSavedAsIs`.
- R29, R30: `RecurrenceMigrationTest::the_legacy_view_gives_back_the_pre_4_8_fields`;
  `RecurrenceMigrationRepositoryTest::aLegacyDatabaseExportsByteIdenticallyAfterTheMigration`;
  `CustomRecurrenceRepositoryTest::aCustomRuleIsSavedWithItsStartAndRoundTripsThroughTheExport`; `SyncRecordsTest`.
- R31: `HabitsTest` (eligibility and expected count by rule).
- R32: `TeamWorkTest`, `CustomRecurrenceTest::team_series_project_the_dates_of_their_custom_rule`.
- R33: `DifferentialTest.calendar_matches_golden` (snooze), `KairosRepositoryTest`.

### Out of scope / deferred

- Automatic catch-up of skipped occurrences (the notice of R13 replaces it); a notice for team series, for days, weeks
  and years, or on another day than today.
- Several days of the month ("the 1st and the 15th"), several months of the year, several times a day: two series do it.
- Moving one slot occurrence to another day (skip it and add a one-off slot); editing an occurrence from the Week view.
- Writing rules to an online calendar (CalDAV, `taches-caldav.md`): the RRULE text prepares it.

## 2. Technical solution

### Design

- **Model** (`RepeatRule`): the fields of § Business rules; `occurrences(origin, from, holidays)` gives
  `RepeatOccurrence(nominal, date)` from `from` on, only nominal dates ≥ `origin`, `count` counted from the origin, then
  `until`, at most `MAX_OCCURRENCES` (5 000). Days step `interval` days (working days: `Workdays.addBusinessDays` from
  the first working day; every working day directly for interval 1); weeks take the chosen days of every `interval`-th
  week from the origin's; months and years step `interval` months (12 × for years, from month `month` of the origin's
  year), day clamped, moved back except the origin itself and ranks. `dates(origin, from, to, holidays)` (slots, 14-day
  margin for moving back); `nextAfter(origin, base, holidays)`: the first date after `base`, and for months and years the
  first whose nominal month is after `base`'s month (R5, R28); `periodStart` / `periodEnd` (day; week from Monday;
  month); `normalized`, `canonical` (without start and without what the unit ignores), `anchoredAt`, `from(unit, anchor,
  trigger)`, `ofTask(code, dayOfMonth, start)` / `ofBlock(code, origin)` (the rule of a pre-4.8 code), `nthWeekday`.
- **Migration** (`RecurrenceMigration`, pure):
  - `taskRule(task, today)` / `blockRule(block)`: the rule of any task or slot (its own text, or the rule of its pre-4.8
    code with the anchors of § Business rules); `null` without rule.
  - `migrateTasks(tasks, today)`: each task with a pre-4.8 code becomes `CUSTOM` with its rule text (no start for the
    interval-1 rules) and empty `recurrenceDayOfMonth` / `recurrenceDayOfWeek`; "day N" members join the fixed-date series
    of the same title, space and rule (`seriesId` of the oldest one) and their `YYYY-MM` period becomes the nominal date.
    `updatedAt` never changes; `migrateTask(task, today)` does the same for one task (a "day N" task without day loses its
    rule), `isLegacy(task | block)` tells a pre-4.8 code, `dayOfMonthRule(n)` is the rule of "day N of the month".
    `migrateBlock(block)`, `migrateWatermarks(map, tasks)` (`N|title` and beta `rule:<id>` keys); `migrate(snapshot,
    today)` applies the three and returns the same instance when nothing is legacy.
  - `legacyTask(task)` / `legacyBlock(block)` / `legacyWatermarks(map)` / `legacyView(snapshot)`: the pre-4.8 form of a
    rule that has a code (table of § Business rules, pattern-matched on the rule; slots compared with their origin),
    period `YYYY-MM`; any other rule stays its text.
- **Engine** (`Recurrence`, pure): every function reads `RecurrenceMigration.taskRule` / `blockRule`, so a pre-4.8 input
  (tests, an unmigrated file) gives the same dates as a migrated one; created tasks are always `CUSTOM`.
  - `nextOccurrence(task, today, existing, now, holidays)`: `null` without rule, for a fixed-date rule, when the series
    has `count` tasks, when the series is over, or when a task to do with the same title, rule and due date exists;
    otherwise the copy of R6, due on `nextAfter(origin, max(due, today))`, origin = `min(start, due)` (R4).
  - `calendarOccurrences(tasks, today, holidays, now, dismissed)`: per fixed-date series of first level (`seriesId`,
    else id; a series with a member under a parent is ignored), from its latest member: the occurrences whose period
    contains today, not covered (R8), copied from the latest member with their period key. `firstCustomOccurrence`
    (R9).
  - `skippedSeries(tasks, today, ignored)` → `SkippedSeries(key, title, series, dates)`; `recreateSkipped(tasks, series,
    holidays, now)` (R13-R15), personal monthly fixed-date series only.
  - `calendarSeriesOf(tasks, task)`, `calendarSubtasks(tasks, occurrence, now)` (R11, R12; the occurrence carries its
    `seriesId`), `seriesKey(rule, title)`, `occurrenceKey(task, rule)` (its period key, else the nominal date whose
    period holds its due date), `monthlyDay(rule)` (N for "every month, day N, on a fixed date", R12).
  - `expandRecurringBlocks(templates, from, to, holidays, exceptions)`, `occursOn`, `occurrence` (R17-R19).
  - `nextSnoozeDate(due, today, holidays)` (R33); `period`, `daysInMonth`, `weekdayRank`, `hasRank`, `LAST_RANK`.
- **Team** (`TeamWork.occurrences`, `seriesDates`): series grouped by title, canonical rule and assignee; dates from
  `nextAfter` repeatedly (once done) or the rule's occurrences after the open one's period (fixed date) (R32).
- **Habits** (`Habits.eligible`, `expected`): by rule (R31).
- **Repository** (`KairosRepository`):
  - `load()`, `write { }`, `merge` and `restoreSynced` call `migrateStored(all)` after reading the base: rows whose
    recurrence changes are rewritten without touching `updatedAt`, then the state is read again; the migration is
    therefore applied at launch, after an import (`replaceAll`), after a sync merge, and to any pre-4.8 code saved from a
    sheet (R26).
  - `toggleDone` inserts `nextOccurrence` in the transaction that completes the task; `ensureCalendarOccurrences`
    recomputes inside its transaction and writes only when needed; `insertOccurrence` adds the subtasks.
  - `updateTask`: a rule text without start gets the due date, else the day shown (`customRuleText`); an unreadable text
    saves as no rule; a rule that changes resets the period key; R9; `keepUnchanged` also compares `recurrenceRule`.
  - `skipCalendarMonth` (R12, R16: watermark `max` with the previous one), `stopCalendarSeries`,
    `recreateSkippedOccurrences(key, today)`, `ignoreSkippedOccurrences(key, today)`, `restoreSkipNotice(key, previous)`.
  - Slot exceptions: `skipOccurrence`, `overrideOccurrence`, `restoreOccurrence`, `putOccurrenceException`; `deleteBlock`
    deletes the exceptions; `updateBlock` keeps them unless the slot becomes one-off.
- **Sync and export**: `SyncScope.of` returns the pre-4.8 view of tasks and slots (`RecurrenceMigration.legacyTask` /
  `legacyBlock`), and `SyncRecords.liftSettings` that of the watermarks, so reconciliation, merge, edits and `uid`s see
  exactly what a 4.7 device sees; the merged result is migrated again by `merge`. Since the scoped tasks and slots are
  no longer the stored objects, `SnapshotMerge` replaces them by id (`keepById`), not by equality. `ExportCodec.encode` writes
  `RecurrenceMigration.legacyView(snapshot)`. `SyncReconcile.taskUid`: `cal:<series uid>:<period>` for an occurrence with
  a period key (pre-4.8 `YYYY-MM`, or nominal date), `next:<series uid>` otherwise.
- **Interface**:
  - `RecurrenceMenuField(text, label, start, onPick, onCustom)` (`ExposedDropdownMenu`, tags
    `recurrence-preset-<NAME>` and `recurrence-custom`), `recurrenceMenuLabel(preset, start)`,
    `recurrenceFieldText(preset, rule, forTask, start, today)`, `recurrenceSummary(rule, forTask, today)`,
    `CustomRecurrenceDialog(initial, start, forTask, today, onDismiss, onConfirm)`, `RecurrencePreview` (first recurring
    task coach, `premiere-tache.md`).
  - `RecurrencePreset` (`NONE`, `DAILY`, `WORKDAYS`, `WEEKLY`, `MONTHLY`, `YEARLY`): `forTask(start)` /
    `forBlock(origin)` give the rule of each entry, `ofTask(rule, start)` / `ofBlock(rule, origin)` the entry whose rule
    has the same canonical form, `preview(base, holidays)` the next date of each entry.
  - `EditTaskDialog` holds the rule (`RepeatRule?`); the start date is the due date typed, else the scheduled date, else
    the day shown; habit eligibility reads `Habits.eligibleRule`. `Blocks.kt`: `BlockFormState` holds the slot's rule
    (`RecurrenceMigration.blockRule`) and saves it as `CUSTOM` and its text; `BlockFields` with the same menu, badge by
    unit (`recurrenceBadge`), `DayBlockList`, `BlockDialog` with `OccurrenceActions`.
  - `SkippedSeriesNotice(series, onRecreate, onIgnore)` in `DayScreen` (key `skipped-<series key>`, between the capture
    and "To sort", today only), `KairosOutlinedCard` with a decorative `Repeat` icon and two text buttons whose
    accessible name is "label: series".
  - `CalendarSeriesDelete(dayOfMonth, onSkipMonth, onStopSeries)` in the delete confirmation of `EditTaskDialog`;
    `DayScreen` passes `Recurrence.monthlyDay` of the task's rule (R12).

### Data model and migrations

- `task.recurrence` (text): `""`, or `rrule:` followed by the rule (stored form since 4.8; pre-4.8 codes `daily`,
  `weekdays`, `weekly`, `monthly`, `monthly_on_day` are still read and rewritten at once). `recurrence_day_of_month` and
  `recurrence_day_of_week` stay in the schema, empty for rewritten rows (read for pre-4.8 rows, written by the pre-4.8
  view). `recurrence_period`: the nominal date `YYYY-MM-DD` of a fixed-date occurrence (pre-4.8 `YYYY-MM` read and
  rewritten). `series_id` unchanged.
- `time_block.recurrence`: `""` or `rrule:…` (pre-4.8 `daily`, `weekdays`, `weekly`, `monthly_day`, `monthly_weekday`
  read and rewritten). `time_block_exception` unchanged.
- `Settings.recurrence` (`RecurrenceSettings?`, null by default): `skipIgnored`, series key → latest dismissed period key.
- No SQL migration, no schema version, no `formatVersion` change: the columns are text and the rewrite is a data pass in
  the repository (R26).

### Interfaces

- **Rule text**: `rrule:` then, in this order: `FREQ` (`DAILY`, `WEEKLY`, `MONTHLY`, `YEARLY`), `INTERVAL` (omitted at
  1), `BYDAY` (`TU,FR` for weeks; `3TU`, `-1FR` for a rank), `BYMONTHDAY`, `BYMONTH`, `COUNT`, `UNTIL` (`YYYYMMDD`),
  `X-KAIROS-FROM` (start date), `X-KAIROS-TRIGGER=DONE|DATE` (always written), `X-KAIROS-WORKDAYS=ONLY|BACK`. Example:
  `rrule:FREQ=WEEKLY;INTERVAL=2;BYDAY=TU,FR;X-KAIROS-FROM=20261204;X-KAIROS-TRIGGER=DONE`. `BYMONTHDAY=N` is clamped to
  the end of the month (not skipped as in RFC 5545). An out-of-bounds or malformed text decodes to `null`; an unknown part
  is ignored.
- **Export and sync**: field `recurrence` holds the pre-4.8 code when the rule has one (with `recurrenceDayOfMonth`,
  `recurrenceDayOfWeek`, period `YYYY-MM`), the rule text otherwise. `settings.recurrence.skipIgnored` holds `N|title`
  keys for monthly "day N" series and `rule:…|title` keys otherwise.
- **Texts** (six languages): `rec_*` (menu `rec_menu_*`, dialog, summaries), `block_badge_*`, `delete_series_*`,
  `skipped_*`, `card_recurrence_*`, `card_recurrence_custom_*`, `card_skipped_months_*`.

### Traceability

| Req. | Code | Tests |
|------|------|-------|
| R1, R2, R3 | `RepeatRule.kt` (`occurrences`, `dates`, `encode`, `decode`) | `RepeatRuleTest` |
| R4 | `Recurrence.kt::nextOccurrence` (origin) | `CustomRecurrenceTest::a_due_date_before_the_start_starts_the_grid` |
| R5, R6, R28 | `Recurrence.kt::nextOccurrence`, `RepeatRule.kt::nextAfter`; `KairosRepository.kt::toggleDone` | `RecurrenceTest`, `CustomRecurrenceTest`, `KairosRepositoryTest` |
| R7, R8, R9 | `Recurrence.kt::calendarOccurrences`, `firstCustomOccurrence`; `KairosRepository.kt::ensureCalendarOccurrences`, `updateTask` | `RecurrenceTest`, `CustomRecurrenceTest`, `CustomRecurrenceRepositoryTest` |
| R10 | `Recurrence.kt::nextOccurrence`, `RepeatRule.kt::occurrences` | `CustomRecurrenceTest::after_n_occurrences_the_series_stops` |
| R11, R12 | `Recurrence.kt::calendarSeriesOf`, `calendarSubtasks`; `KairosRepository.kt::insertOccurrence`, `skipCalendarMonth`, `stopCalendarSeries`; `EditTaskDialog.kt::CalendarSeriesDelete` | `RecurrenceTest`, `CalendarSeriesTest`, `CalendarSeriesUiTest` |
| R13-R16 | `Recurrence.kt::skippedSeries`, `recreateSkipped`; `KairosRepository.kt::recreateSkippedOccurrences`, `ignoreSkippedOccurrences`, `restoreSkipNotice`; `SkippedSeriesNotice.kt`; `DayScreen.kt` | `RecurrenceTest`, `CustomRecurrenceTest`, `KairosRepositoryTest`, `SkippedMonthsUiTest` |
| R17-R19 | `Recurrence.kt::expandRecurringBlocks`, `occursOn`, `occurrence`; `DayView.kt`, `WeekView.kt`, `TeamWork.kt::busyHours`; `KairosRepository.kt` (exceptions); `Blocks.kt` | `RecurrenceTest`, `DayViewTest`, `WeekViewTest`, `TeamWorkTest`, `KairosRepositoryTest`, `BlockOccurrenceUiTest` |
| R20-R24 | `RecurrencePreset.kt`; `RecurrencePicker.kt`; `EditTaskDialog.kt`; `Blocks.kt` | `RecurrencePresetTest`, `RecurrencePickerUiTest`, `CustomRecurrenceRepositoryTest`, `StringsParityTest` |
| R25, R27 | `Recurrence.kt`, `RecurrenceMigration.kt::taskRule`, `blockRule` | `RepeatRuleTest`, `DifferentialTest`, `RecurrenceTest` |
| R26 | `RecurrenceMigration.kt::migrate`; `KairosRepository.kt::load`, `write`, `merge`, `restoreSynced`, `migrateStored`; `SnapshotMerge.kt::keepById` | `RecurrenceMigrationTest`, `RecurrenceMigrationRepositoryTest`, `SyncRepositoryTest` |
| R29, R30 | `RecurrenceMigration.kt::legacyView`; `SyncScope.kt::of`; `SyncRecords.kt::liftSettings`; `ExportCodec.kt::encode`; `SyncReconcile.kt::taskUid` | `RecurrenceMigrationTest`, `RecurrenceMigrationRepositoryTest`, `CustomRecurrenceRepositoryTest`, `SyncRecordsTest` |
| R31 | `Habits.kt::eligible`, `eligibleRule`, `expected` | `HabitsTest` |
| R32 | `TeamWork.kt::occurrences`, `seriesDates` | `TeamWorkTest`, `CustomRecurrenceTest` |
| R33 | `Recurrence.kt::nextSnoozeDate`; `KairosRepository.kt::snooze` | `DifferentialTest`, `KairosRepositoryTest` |

### Decisions and pitfalls

- **One engine, every series rewritten at launch** (owner, 2026-12-14, #337): the owner first chose a progressive
  rewrite (when a series is edited), then "everything at launch" so that every instance moves to the new engine at once.
  The pre-4.8 calculation is kept only as the test oracle (`LegacyRecurrence`). Rejected: keeping two calculations side
  by side (the #335 beta), rewriting only on edit (two forms to read for years).
- **The pre-4.8 code is still written when it exists** (owner, 2026-12-14): export and sync give a 4.7 device what it
  reads, so the version stays a **minor** and `formatVersion` does not change. The view is computed at the boundary
  (`SyncScope.of`, `liftSettings`, `ExportCodec.encode`) rather than stored: one stored form, and reconciliation sees no
  change from the migration. Rejected: writing only `rrule:` (a 4.7 device would lose every series), a `BREAKING CHANGE`.
- **A legacy sheet with a past due date becomes the first open occurrence** (2026-12-15): a "day N" saved from an older
  client with a due date whose period is over now goes through R9 like any fixed-date rule (4.7 kept the past due date and
  created the current month's occurrence beside it). Only tests and older clients send such sheets; the menu sends rules.
- **`R12` keeps its "this month" words for "every month, day N"** (2026-12-15): the series that were "day N of the
  month" keep the dialog their users know; every other fixed-date rule says "Only this one".
- **Migration in the repository's write funnel, not in SQL**: the same pass covers launch, import, sync merge and the
  menu, and it reuses the pure conversion; `updatedAt` is kept so that the "done on" day of a task never moves. Rejected: a
  `.sqm` migration (SQL cannot read the rule, and would run only once while imports and syncs keep bringing old codes).
- **No start date for rewritten rules**: for the interval-1 rules of the table the grid does not depend on the start, so
  the rewrite and the pre-4.8 view are exact inverses.
- **Months and years once done: the next one is in a later month** (2026-12-14): this is the pre-4.8 "monthly" (#197)
  generalised, and it prevents two occurrences in one month when a task is done early or moved earlier. It changes the
  beta.1 custom rules, whose next date was "the first date after the base".
- **A later occurrence covers an earlier period, a due date covers its period** (generalised from "day N of the month";
  not for weekly rules with several days, whose occurrences share one period). Beta.1 custom series only looked at
  exact keys.
- **Watermark key shared by devices** (`rule:<rule>|<title>`): the beta.1 key used the local id of the series, which
  differs on each device while settings are synced. The `N|title` key of "day N" series is kept in the pre-4.8 view.
- **Skipped notice for monthly fixed-date series only**: its texts say "monthly occurrences"; a daily or weekly fixed
  series would notify too often, a yearly one too late to matter.
- **One rule, a separate trigger** (owner, 2026-12-14, #335): "monthly" and "day N of the month" are one rule with two
  triggers, and the choice holds for every unit. Rejected: everything on a fixed date (an unfinished daily task would
  pile up), everything on completion (the expense report of the 23rd would not come back by itself).
- **Tasks and slots share the model and the editor** (owner, 2026-12-14): "3rd Tuesday" and "yearly" come for both.
- **One menu** (owner, 2026-12-14): "Every month (on the 15th)" is on a fixed date (what "the 15th" leads to expect);
  "Every year" too, moved back like the month; "3rd Tuesday" goes through "Customize…". The day of the month is taken when
  the entry is chosen and does not follow a due date moved later (the field then shows the summary).
- **The summary names the trigger by difference with the menu**, so that "Every month, on the 15th, once this one is done"
  is not mistaken for "Every month (on the 15th)".
- **RRULE syntax** rather than a home-made JSON: a readable standard, ready for CalDAV (#325); the differences (clamping,
  `X-KAIROS-*` parts) are written in the text, never implicit. **Anchors in the text**, not in the
  `recurrenceDayOfWeek` / `recurrenceDayOfMonth` columns: a rule is complete in its one value wherever it travels.
- **Start date frozen** (`X-KAIROS-FROM`): set when the rule is saved, it does not follow a moved due date, so "every
  other week" never slides; a due date earlier than the start starts the grid there (R4).
- **Period key = nominal ISO date** for every unit: unique per occurrence, comparable as text for the watermark, and
  moving back does not change it.
- **Fixed-date occurrences appear at the start of their period** (the 1st for months and years), never after it: no
  catch-up. "Move back" is on by default; weeks ignore holidays; working days go through the days unit.
- **"After N times" counts the series** (deleted or archived occurrences included) so the end never moves back.
- **Unit menu and radio buttons** in the dialog rather than segments: four segments and "Once this one is done" do not fit
  360 dp in six languages.
- **Day N of the month clamped**, and **a monthly task keeps its day** (#197, 2026-11-06): 31 January → 28 February →
  31 March. Rejected: "+1 month from the last due date" (the 31st was lost for good).
- **Working-day slots skip holidays too** (#109, 2026-10-22), by default and without a setting; daily and weekly ignore
  them. **Working-day tasks skip holidays** (2026-10-12).
- **A slot's origin is the date of its start**: changing the date changes the start and, for a monthly slot, the day or
  rank. **The origin's month keeps the origin**, even on a weekend. **A 5th weekday becomes "last"**. **The Nth weekday
  ignores holidays** (skip it with "Only this one").
- **Exceptions stored, occurrences always computed** (#110, 2026-10-24): a slot exception is a day and the slot's id; a
  day without occurrence (rule changed since) makes it inert, and it comes back if the rule does. No move to another day;
  "Only this one" by default; undo by the message, restore from the list.
- **Deleting a fixed-date occurrence asks** (#282, 2026-11-22): "Only this one" writes the series watermark, "Stop the
  series" sets the other members to no rule without touching `updatedAt`. Rejected: always delete the series, always skip
  the month, a list of stopped series in the settings.
- **Subtasks follow their parent** (#282): a subtask series is ignored and its subtasks are copied under each new
  occurrence of the parent.
- **Skipped months: one notice per series, never a burst** (#111, 2026-10-26): Kairos tells, the user chooses.
  Detection reads the occurrences, never a "last opened" date (the solo database would change at every launch). "Ignore"
  is one watermark per series, stored in the settings JSON (no schema change, travels with the export, null by default),
  kept by "Restore defaults". At most twelve months; recreated occurrences are due on their own date (honestly overdue)
  and without fixed time; personal series only; the current month is never a candidate.
- **Beta first** (owner, 2026-12-14): `4.8.0-beta.1` carries the custom rule (#335) and the one engine (#337).
- **A card of its own** in "New in this version" (`recurrence_custom`, `since = "4.8.0"`).

### Open questions

None.
