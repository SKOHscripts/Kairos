package com.skohscripts.kairos.data

import com.skohscripts.kairos.core.model.RepeatRule
import com.skohscripts.kairos.core.connections.CalendarConnection
import com.skohscripts.kairos.core.connections.ConnectionKind
import com.skohscripts.kairos.core.connections.ConnectionError
import com.skohscripts.kairos.core.connections.OAuthProvider
import com.skohscripts.kairos.core.connections.SyncInterval
import com.skohscripts.kairos.core.connections.TaskConnection
import com.skohscripts.kairos.core.connections.TaskConnectionRole
import com.skohscripts.kairos.data.db.Calendar_connection as ConnectionRow
import com.skohscripts.kairos.core.model.ExchangeNote
import com.skohscripts.kairos.core.model.BlockException
import com.skohscripts.kairos.core.model.BlockKind
import com.skohscripts.kairos.core.model.BlockRecurrence
import com.skohscripts.kairos.core.model.Interruption
import com.skohscripts.kairos.core.model.InterruptionSource
import com.skohscripts.kairos.core.model.Note
import com.skohscripts.kairos.core.model.NoteAudio
import com.skohscripts.kairos.core.model.NoteImage
import com.skohscripts.kairos.core.model.NoteStatus
import com.skohscripts.kairos.core.model.Task
import com.skohscripts.kairos.core.model.TaskDependency
import com.skohscripts.kairos.core.model.TaskRecurrence
import com.skohscripts.kairos.core.model.TaskSpace
import com.skohscripts.kairos.core.model.TaskStatus
import com.skohscripts.kairos.core.model.TimeBlock
import com.skohscripts.kairos.core.model.DayMark
import com.skohscripts.kairos.core.model.BlockSource
import com.skohscripts.kairos.core.model.CalendarSource
import com.skohscripts.kairos.core.model.WorkSession
import com.skohscripts.kairos.core.team.MemberAbsence
import com.skohscripts.kairos.core.team.TeamEvent
import com.skohscripts.kairos.core.team.TeamEventKind
import com.skohscripts.kairos.core.team.TeamEventSource
import com.skohscripts.kairos.core.team.TeamMember
import com.skohscripts.kairos.core.team.forecast.ScenarioCodec
import com.skohscripts.kairos.core.team.forecast.TeamScenario
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlin.time.Instant
import com.skohscripts.kairos.data.db.Member_absence as AbsenceRow
import com.skohscripts.kairos.data.db.Time_block_exception as BlockExceptionRow
import com.skohscripts.kairos.data.db.Note as NoteRow
import com.skohscripts.kairos.data.db.Note_image as NoteImageRow
import com.skohscripts.kairos.data.db.Note_audio as NoteAudioRow
import com.skohscripts.kairos.data.db.Interruption as InterruptionRow
import com.skohscripts.kairos.data.db.Task as TaskRow
import com.skohscripts.kairos.data.db.Task_connection as TaskConnectionRow
import com.skohscripts.kairos.data.db.Team_event as EventRow
import com.skohscripts.kairos.data.db.Team_member as MemberRow
import com.skohscripts.kairos.data.db.Team_scenario as ScenarioRow
import com.skohscripts.kairos.data.db.Task_dependency as DependencyRow
import com.skohscripts.kairos.data.db.Time_block as BlockRow
import com.skohscripts.kairos.data.db.Day_mark as DayMarkRow
import com.skohscripts.kairos.data.db.Calendar_source as CalendarSourceRow
import com.skohscripts.kairos.data.db.Work_session as SessionRow

// Conversions ligne SQLite <-> modèle (docs/spec/modele-donnees.md § Stockage) :
// dates « 2026-09-28 », heures locales « 2026-09-28T09:30 », instants ISO UTC.

internal fun LocalDate?.store(): String? = this?.toString()
internal fun LocalDateTime?.store(): String? = this?.toString()
internal fun Instant.store(): String = toString()
internal fun String?.localDate(): LocalDate? = this?.let(LocalDate::parse)
internal fun String?.localDateTime(): LocalDateTime? = this?.let(LocalDateTime::parse)
internal fun String.instant(): Instant = Instant.parse(this)

internal fun TaskRow.toModel() = Task(
    id = id,
    title = title.take(ExportCodec.MAX_TITLE),
    description = description,
    priority = priority?.toInt(),
    deadline = deadline.localDate(),
    projectTag = project_tag,
    status = TaskStatus.fromCode(status),
    estimatedMinutes = estimated_minutes?.toInt(),
    pinnedStart = pinned_start.localDateTime(),
    parentId = parent_id,
    recurrence = TaskRecurrence.fromCode(recurrence),
    recurrenceRule = RepeatRule.textOf(recurrence),
    scheduledDate = scheduled_date.localDate(),
    recurrenceDayOfMonth = recurrence_day_of_month?.toInt(),
    recurrenceDayOfWeek = recurrence_day_of_week?.toInt(),
    recurrencePeriod = recurrence_period,
    taskType = task_type,
    fibonacciPoints = fibonacci_points?.toInt(),
    manualTimeSpentMinutes = manual_time_spent_minutes?.toInt(),
    createdAt = created_at.instant(),
    updatedAt = updated_at.instant(),
    space = TaskSpace.fromCode(space.toInt()),
    assigneeId = assignee_id,
    progressPercent = progress_percent?.toInt(),
    startedOn = started_on.localDate(),
    teamUid = team_uid,
    origin = origin,
    originRemoved = origin_removed != 0L,
    reportedMinutes = reported_minutes?.toInt(),
    teamExcluded = team_excluded != 0L,
    seriesId = series_id,
    noteOut = note_out,
    noteIn = ExchangeNote.decode(note_in),
    proposedTo = proposed_to,
    habitSince = habit_since?.instant(),
    habitAfter = habit_after,
    habitScore = habit_score?.toInt(),
)

internal fun EventRow.toModel() = TeamEvent(
    id = id,
    taskId = task_id,
    taskTitle = task_title,
    memberId = member_id,
    kind = TeamEventKind.fromCode(kind),
    fromValue = from_value,
    toValue = to_value,
    source = TeamEventSource.fromCode(source),
    at = at.instant(),
)

internal fun ScenarioRow.toModel(): TeamScenario {
    val decoded = ScenarioCodec.decode(modifications)
    return TeamScenario(id, name, decoded.modifications, created_at.instant(), updated_at.instant(), decoded.ignored)
}

internal fun MemberRow.toModel() = TeamMember(
    id = id,
    uid = uid,
    name = name,
    role = role,
    availabilityPercent = availability_percent.toInt(),
    hoursPerDay = hours_per_day,
    isSelf = is_self != 0L,
    archived = archived != 0L,
    createdAt = created_at.instant(),
    updatedAt = updated_at.instant(),
    lastReportAt = last_report_at?.instant(),
    weekHours = TeamMember.decodeWeekHours(week_hours),
)

internal fun AbsenceRow.toModel() = MemberAbsence(
    id = id,
    memberId = member_id,
    start = LocalDate.parse(start),
    end = LocalDate.parse(end),
    label = label,
    createdAt = created_at.instant(),
)

internal fun BlockRow.toModel() = TimeBlock(
    id = id,
    title = title,
    start = LocalDateTime.parse(start),
    end = LocalDateTime.parse(end),
    kind = BlockKind.fromCode(kind),
    recurrence = BlockRecurrence.fromCode(recurrence),
    recurrenceRule = RepeatRule.textOf(recurrence),
    createdAt = created_at.instant(),
    source = source_id?.let { BlockSource.Imported(it, source_uid.orEmpty()) },
)

internal fun DayMarkRow.toModel() = DayMark(
    id = id,
    title = title,
    start = LocalDate.parse(start),
    end = LocalDate.parse(end),
    source = BlockSource.Imported(source_id, source_uid),
    createdAt = created_at.instant(),
)

internal fun CalendarSourceRow.toModel() = CalendarSource(
    id = id,
    name = name,
    hideTitles = hide_titles != 0L,
    importedAt = imported_at.instant(),
    createdAt = created_at.instant(),
    countsAsHolidays = counts_as_holidays != 0L,
)

internal fun ConnectionRow.toModel() = CalendarConnection(
    sourceId = source_id,
    kind = ConnectionKind.valueOf(kind),
    provider = provider?.let(OAuthProvider::valueOf),
    host = host,
    account = account,
    syncEnabled = sync_enabled != 0L,
    interval = SyncInterval.valueOf(interval),
    lastAttemptAt = last_attempt_at?.instant(),
    lastSyncAt = last_sync_at?.instant(),
    lastError = last_error?.let(ConnectionError::valueOf),
    failures = failures.toInt(),
    nextAttemptAt = next_attempt_at?.instant(),
    etag = etag,
    plannedOn = planned_on,
    insecureConfirmed = insecure_confirmed != 0L,
    redirectHost = redirect_host,
)

/** Une ligne dont le rôle n'est pas connu de cette version (écrite par une version plus récente) est ignorée, jamais une erreur. */
internal fun TaskConnectionRow.toModel(): TaskConnection? {
    val known = TaskConnectionRole.entries.firstOrNull { it.name == role } ?: return null
    return TaskConnection(
        id = id,
        role = known,
        name = name,
        host = host,
        account = account,
        syncEnabled = sync_enabled != 0L,
        interval = SyncInterval.entries.firstOrNull { it.name == interval } ?: SyncInterval.ON_OPEN,
        lastAttemptAt = last_attempt_at?.instant(),
        lastSyncAt = last_sync_at?.instant(),
        lastError = last_error?.let { e -> ConnectionError.entries.firstOrNull { it.name == e } },
        failures = failures.toInt(),
        nextAttemptAt = next_attempt_at?.instant(),
        withDescriptions = with_descriptions != 0L,
        refused = refused.toInt(),
    )
}

/** Heure locale stockée « 09:30 » (heures d'une exception de créneau). */
internal fun LocalTime.hm(): String = "${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}"

internal fun BlockExceptionRow.toModel() = BlockException(
    id = id,
    blockId = block_id,
    date = LocalDate.parse(date),
    skipped = skipped != 0L,
    title = title,
    start = start?.let(LocalTime::parse),
    end = end?.let(LocalTime::parse),
    createdAt = created_at.instant(),
)

internal fun DependencyRow.toModel() = TaskDependency(id, task_id, blocker_id, created_at.instant())

internal fun SessionRow.toModel() = WorkSession(id, task_id, started_at.instant(), ended_at?.instant(), created_at.instant())

internal fun InterruptionRow.toModel() = Interruption(
    id = id,
    at = at.instant(),
    minutes = minutes.toInt(),
    source = InterruptionSource.fromCode(source),
    taskId = task_id,
    noteId = note_id,
    createdAt = created_at.instant(),
)

internal fun NoteRow.toModel() = Note(
    id = id,
    body = body,
    status = NoteStatus.fromCode(status),
    convertedTaskId = converted_task_id,
    createdAt = created_at.instant(),
    updatedAt = updated_at.instant(),
)

internal fun NoteImageRow.toModel() = NoteImage(
    id = id,
    noteId = note_id,
    createdAt = created_at.instant(),
    mime = mime,
    width = width.toInt(),
    height = height.toInt(),
    data = data_,
)

internal fun NoteAudioRow.toModel() = NoteAudio(
    id = id,
    noteId = note_id,
    createdAt = created_at.instant(),
    mime = mime,
    durationMs = duration_ms,
    data = data_,
)
