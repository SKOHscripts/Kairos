package com.skohscripts.kairos.ui.day

import androidx.compose.ui.platform.testTag
import com.skohscripts.kairos.ui.app.LocalShowcaseTask
import com.skohscripts.kairos.ui.generated.resources.spent_tracked_hint
import com.skohscripts.kairos.ui.generated.resources.spent_floor_timed
import com.skohscripts.kairos.ui.generated.resources.spent_floor_running
import com.skohscripts.kairos.ui.generated.resources.edit_summary_model
import com.skohscripts.kairos.ui.generated.resources.edit_summary_spent
import com.skohscripts.kairos.ui.generated.resources.edit_summary_estimate
import com.skohscripts.kairos.ui.generated.resources.edit_summary_deadline
import com.skohscripts.kairos.ui.generated.resources.edit_summary_invalid
import com.skohscripts.kairos.ui.generated.resources.edit_summary_split_advice
import com.skohscripts.kairos.ui.generated.resources.edit_summary_unqualified
import com.skohscripts.kairos.ui.generated.resources.stats_percent
import kotlin.time.Instant
import com.skohscripts.kairos.core.model.WorkSession
import com.skohscripts.kairos.core.engine.TimeTracking
import com.skohscripts.kairos.core.engine.TimeCorrection
import com.skohscripts.kairos.ui.generated.resources.team_mark
import com.skohscripts.kairos.ui.generated.resources.edit_summary_pinned
import com.skohscripts.kairos.ui.generated.resources.edit_summary_recurring
import com.skohscripts.kairos.ui.generated.resources.edit_summary_project
import com.skohscripts.kairos.ui.generated.resources.edit_summary_scheduled
import com.skohscripts.kairos.ui.generated.resources.edit_summary_blockers
import com.skohscripts.kairos.ui.generated.resources.edit_summary_subtasks
import com.skohscripts.kairos.ui.generated.resources.edit_section_when
import com.skohscripts.kairos.ui.generated.resources.edit_section_qualify
import com.skohscripts.kairos.ui.theme.KairosSpacing
import com.skohscripts.kairos.ui.app.heading
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material3.HorizontalDivider
import com.skohscripts.kairos.core.forecast.SoloForecast
import com.skohscripts.kairos.ui.generated.resources.whatif_open
import com.skohscripts.kairos.ui.generated.resources.whatif_none
import com.skohscripts.kairos.ui.generated.resources.whatif_hurt
import com.skohscripts.kairos.ui.generated.resources.whatif_more
import com.skohscripts.kairos.ui.generated.resources.whatif_unavailable
import com.skohscripts.kairos.ui.generated.resources.why_finish_out
import com.skohscripts.kairos.ui.generated.resources.why_finish_single
import com.skohscripts.kairos.ui.generated.resources.why_finish_range
import com.skohscripts.kairos.ui.generated.resources.why_finish_deadline
import com.skohscripts.kairos.ui.app.uiLanguage
import com.skohscripts.kairos.ui.generated.resources.review_apply
import com.skohscripts.kairos.ui.generated.resources.sheet_model_differs
import com.skohscripts.kairos.core.engine.model.EstimateChanges
import com.skohscripts.kairos.core.model.TaskSpace
import com.skohscripts.kairos.ui.generated.resources.proposal_help
import com.skohscripts.kairos.ui.generated.resources.proposal_switch
import com.skohscripts.kairos.data.ProposalChange
import com.skohscripts.kairos.ui.generated.resources.exchange_note_help_pack
import com.skohscripts.kairos.ui.generated.resources.exchange_note_help_report
import com.skohscripts.kairos.ui.generated.resources.exchange_note_for_member
import com.skohscripts.kairos.ui.generated.resources.exchange_note_for_manager
import com.skohscripts.kairos.ui.generated.resources.exchange_note_from
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.TimeZone
import com.skohscripts.kairos.core.model.ExchangeNote
import com.skohscripts.kairos.ui.guide.RecurrencePreview
import com.skohscripts.kairos.ui.app.uiLanguage
import com.skohscripts.kairos.ui.theme.KairosButtonIconPadding
import com.skohscripts.kairos.ui.theme.KairosButton
import com.skohscripts.kairos.ui.theme.KairosOutlinedButton
import com.skohscripts.kairos.ui.theme.KairosTextButton
import com.skohscripts.kairos.ui.app.expandedState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import com.skohscripts.kairos.ui.generated.resources.split_section_hint
import com.skohscripts.kairos.ui.generated.resources.subtasks_chain
import com.skohscripts.kairos.ui.generated.resources.split_section_title
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.skohscripts.kairos.core.model.Task
import com.skohscripts.kairos.core.model.TaskTree
import com.skohscripts.kairos.core.stats.SplitAdvice
import com.skohscripts.kairos.core.model.TaskDependency
import com.skohscripts.kairos.core.model.TaskRecurrence
import com.skohscripts.kairos.core.model.RepeatRule
import com.skohscripts.kairos.core.model.RepeatUnit
import com.skohscripts.kairos.core.model.repeatRule
import com.skohscripts.kairos.ui.generated.resources.delete_series_body_rule
import com.skohscripts.kairos.ui.generated.resources.delete_series_one
import com.skohscripts.kairos.ui.generated.resources.rec_custom_item
import com.skohscripts.kairos.ui.recurrence.CustomRecurrenceDialog
import com.skohscripts.kairos.ui.recurrence.RecurrenceMenuField
import com.skohscripts.kairos.ui.recurrence.recurrenceSummary
import com.skohscripts.kairos.core.model.TaskStatus
import com.skohscripts.kairos.data.Reassignment
import com.skohscripts.kairos.data.TaskEdit
import com.skohscripts.kairos.core.team.exchange.TeamOrigin
import com.skohscripts.kairos.ui.generated.resources.received_edit_help
import com.skohscripts.kairos.ui.generated.resources.received_keep
import com.skohscripts.kairos.ui.team.KeepInProgressDialog
import com.skohscripts.kairos.ui.team.ProgressField
import com.skohscripts.kairos.ui.team.managerLabel
import com.skohscripts.kairos.ui.team.TaskHistory
import com.skohscripts.kairos.ui.team.TeamTaskFields
import com.skohscripts.kairos.ui.team.TeamTaskSheet
import com.skohscripts.kairos.ui.team.TeamTaskTabs
import kotlin.math.roundToInt
import com.skohscripts.kairos.ui.generated.resources.Res
import com.skohscripts.kairos.ui.generated.resources.action_cancel
import com.skohscripts.kairos.ui.generated.resources.action_delete
import com.skohscripts.kairos.ui.generated.resources.action_save
import com.skohscripts.kairos.ui.generated.resources.delete_confirm_body
import com.skohscripts.kairos.ui.generated.resources.delete_confirm_title
import com.skohscripts.kairos.ui.generated.resources.delete_series_stop
import com.skohscripts.kairos.ui.generated.resources.delete_series_month
import com.skohscripts.kairos.ui.generated.resources.delete_series_body
import com.skohscripts.kairos.ui.generated.resources.delete_series_title
import com.skohscripts.kairos.ui.generated.resources.edit_title
import com.skohscripts.kairos.ui.generated.resources.edit_title_first
import com.skohscripts.kairos.ui.generated.resources.field_deadline
import com.skohscripts.kairos.ui.generated.resources.rollup_sheet
import com.skohscripts.kairos.ui.generated.resources.deadline_floor
import com.skohscripts.kairos.ui.generated.resources.field_description
import com.skohscripts.kairos.ui.generated.resources.task_origin_note
import com.skohscripts.kairos.ui.generated.resources.task_origin_voice
import com.skohscripts.kairos.ui.notes.OriginVoiceNotes
import com.skohscripts.kairos.core.model.NoteImage
import com.skohscripts.kairos.ui.notes.ImageViewer
import com.skohscripts.kairos.ui.notes.ShownImage
import com.skohscripts.kairos.ui.generated.resources.field_minutes
import com.skohscripts.kairos.ui.generated.resources.field_project
import com.skohscripts.kairos.ui.generated.resources.field_title
import com.skohscripts.kairos.ui.generated.resources.field_type
import com.skohscripts.kairos.ui.generated.resources.field_category
import com.skohscripts.kairos.ui.generated.resources.field_blockers
import com.skohscripts.kairos.ui.generated.resources.team_count_in_team
import com.skohscripts.kairos.ui.generated.resources.team_count_in_team_hint
import com.skohscripts.kairos.ui.app.tabLeavesField
import com.skohscripts.kairos.ui.settings.SwitchRow
import com.skohscripts.kairos.ui.generated.resources.field_blockers_hint
import com.skohscripts.kairos.ui.generated.resources.field_day_invalid
import com.skohscripts.kairos.ui.generated.resources.field_day_of_month
import com.skohscripts.kairos.ui.generated.resources.field_day_of_month_hint
import com.skohscripts.kairos.ui.generated.resources.field_manual_time
import com.skohscripts.kairos.ui.generated.resources.field_pin_hint
import com.skohscripts.kairos.ui.generated.resources.field_pin_time
import com.skohscripts.kairos.ui.generated.resources.field_recurrence
import com.skohscripts.kairos.ui.generated.resources.field_scheduled
import com.skohscripts.kairos.ui.generated.resources.field_subtasks
import com.skohscripts.kairos.ui.generated.resources.task_rec_daily
import com.skohscripts.kairos.ui.generated.resources.task_rec_monthly
import com.skohscripts.kairos.ui.generated.resources.task_rec_monthly_on_day
import com.skohscripts.kairos.ui.generated.resources.task_rec_none
import com.skohscripts.kairos.ui.generated.resources.task_rec_weekdays
import com.skohscripts.kairos.ui.generated.resources.task_rec_weekly
import com.skohscripts.kairos.ui.generated.resources.time_invalid
import com.skohscripts.kairos.ui.icons.KairosIcons
import com.skohscripts.kairos.core.engine.DurationEstimator
import com.skohscripts.kairos.core.model.LearningSettings
import com.skohscripts.kairos.ui.guide.CoachPanel
import com.skohscripts.kairos.ui.guide.CoachSession
import com.skohscripts.kairos.ui.guide.coachField
import com.skohscripts.kairos.ui.generated.resources.edit_title_first_team
import com.skohscripts.kairos.ui.guide.coachHighlight
import androidx.compose.runtime.LaunchedEffect
import com.skohscripts.kairos.core.settings.UiLanguage
import com.skohscripts.kairos.ui.generated.resources.learned_use
import com.skohscripts.kairos.ui.generated.resources.learned_weak
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.foundation.layout.Box
import kotlinx.datetime.LocalTime
import com.skohscripts.kairos.data.HabitChange
import com.skohscripts.kairos.core.habit.Habits
import com.skohscripts.kairos.core.habit.HabitStatus
import com.skohscripts.kairos.ui.habit.HabitSheet
import com.skohscripts.kairos.ui.habit.HabitCurve
import com.skohscripts.kairos.ui.generated.resources.habit_section
import com.skohscripts.kairos.ui.generated.resources.habit_status_installed
import com.skohscripts.kairos.ui.generated.resources.habit_status_progress
import com.skohscripts.kairos.ui.generated.resources.habit_section_hint
import com.skohscripts.kairos.ui.generated.resources.habit_make
import com.skohscripts.kairos.ui.generated.resources.habit_hour
import com.skohscripts.kairos.ui.generated.resources.habit_no_hour
import com.skohscripts.kairos.ui.generated.resources.habit_observed
import com.skohscripts.kairos.ui.generated.resources.habit_after
import com.skohscripts.kairos.ui.generated.resources.habit_after_example
import com.skohscripts.kairos.ui.generated.resources.habit_after_hint

/**
 * Dialogue d'édition d'une tâche (docs/spec/vue-jour.md § Édition) :
 * essentiels toujours visibles (titre, description juste sous le titre,
 * priorité, points, échéance, durée, puis les sous-tâches existantes s'il y en a,
 * [SubtaskEditor]), puis « Options avancées » repliées
 * (programmée pour, projet, temps passé manuel, récurrence et jour du mois,
 * type, heure fixe, nouvelles sous-tâches, bloqueurs). Guide des points
 * sous les pastilles ; palier ou type calibré → durée suggérée. Un seul
 * « Enregistrer » pose tout. Dialogue MD3 : coins de 28 dp, seul élément
 * flottant à porter une ombre.
 */
/**
 * Ce que la fiche d'une tâche **reçue** ajoute (docs/spec/equipe-echanges.md) : son [origin], [removed] si le dernier paquet
 * l'a retirée, et l'enregistrement qui écrit l'édition puis l'avancement déclaré (`null` = inchangé, `setReceivedProgress`) et, pour une tâche
 * retirée, [onKeep] : « Garder comme tâche personnelle » (`detachOrigin`).
 */
internal class ReceivedTaskSheet(val origin: TeamOrigin, val removed: Boolean, val onKeep: () -> Unit, val onSave: (TaskEdit, Int?) -> Unit)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun EditTaskDialog(
    task: Task,
    day: LocalDate,
    /** Le vrai jour d'aujourd'hui (raccourcis des champs date) ; `day` est le jour affiché, qui peut être un autre. */
    today: LocalDate = day,
    taskTypes: List<String>,
    candidates: List<Task>,
    blockerIds: Set<Long>,
    /** Sous-tâches existantes de la tâche (docs/spec/vue-jour.md § Édition, issue #69) ; vide pour une tâche d'équipe ou sans fille. */
    subtasks: List<Task> = emptyList(),
    /** Dépendances existantes et toutes les tâches par identifiant (lignée « A › C › », cycles) : « Bloquée par » ([BlockerChoices]). */
    dependencies: List<TaskDependency>,
    tasksById: Map<Long, Task>,
    /** Images de la note dont la tâche est née (docs/spec/notes-images.md § Interface) ; vide sinon : pas de lien. */
    originImages: List<NoteImage> = emptyList(),
    /** Notes vocales de la note dont la tâche est née (docs/spec/notes-vocales.md § Écouter) ; vide sinon : pas de lien. */
    originAudios: List<com.skohscripts.kairos.core.model.NoteAudio> = emptyList(),
    /** Lecture des notes vocales de [originAudios] ; `null` (tests d'un écran seul, démonstration) : pas de lien. */
    voice: com.skohscripts.kairos.ui.notes.VoiceService? = null,
    /** Ce que coûtent ses sous-tâches (docs/spec/sous-taches.md § Agrégation), `null` sans sous-tâche. */
    rollup: TaskTree.Rollup? = null,
    /** Historique par niveau de points de son espace, pour le conseil de découpage (§ Conseil) ; `null` : pas de conseil. */
    splitHistory: SplitAdvice.History? = null,
    estimates: Estimates,
    onDismiss: () -> Unit,
    onSave: (TaskEdit) -> Unit,
    onDelete: () -> Unit,
    /**
     * Occurrence d'une série « le N du mois » (docs/spec/recurrence.md, issue #282) : la confirmation demande « Seulement ce mois »
     * ([onSkipMonth]) ou « Arrêter la série » ([onStopSeries]) ; `null` : la confirmation ordinaire.
     */
    calendarSeries: CalendarSeriesDelete? = null,
    /** Tâche d'équipe : champs et historique de la fiche (docs/spec/equipe-backlog-suivi.md) ; `null` pour une tâche personnelle. */
    team: TeamTaskSheet? = null,
    /** Tâche reçue d'un manager (docs/spec/equipe-echanges.md) : sa marque, une phrase d'aide et le curseur d'avancement ; `null` sinon. */
    received: ReceivedTaskSheet? = null,
    /**
     * Interrupteur « Compter dans l'équipe » (docs/spec/equipe-moi.md) : sa valeur initiale pour une tâche perso qui peut
     * compter (gestion d'équipe activée, « moi » existe) ; `null` le masque.
     */
    countInTeam: Boolean? = null,
    /** Durée apprise de la tâche (docs/spec/durees-apprises.md) : proposée dans le champ des minutes quand il est vide. */
    learned: DurationEstimator.Estimate? = null,
    /** Réglages des durées apprises : le nombre de tâches proches nécessaires que dit la provenance du modèle. */
    learning: LearningSettings = LearningSettings(),
    /** Durée saisie que le modèle conteste (docs/spec/estimateur-modele.md, besoin 13) : proposée, jamais appliquée seule. */
    proposal: EstimateChanges.Proposal? = null,
    /**
     * Accompagnement de la première tâche (docs/spec/premiere-tache.md) : le panneau d'explication en bas de la fiche, le champ expliqué
     * mis en évidence ; `null` : la fiche habituelle, qui n'est alors pas modifiée.
     */
    coach: CoachSession? = null,
    /**
     * Équipes d'origine auxquelles proposer cette tâche personnelle (docs/spec/equipe-echanges.md § Propositions, issue #121) ;
     * vide : pas de section.
     */
    proposalTargets: List<TeamOrigin> = emptyList(),
    /** Dernier choix de « Enchaîner » des nouvelles sous-tâches (docs/spec/sous-taches.md § File, `Settings.subtaskChain`). */
    chainSubtasks: Boolean = false,
    /**
     * « Et si j'accepte ? » (docs/spec/previsions-taches.md § Étape F) : ce que la tâche, telle que la fiche la décrit, change
     * aux échéances des autres ; `null` masque le bouton (tâche d'équipe ou reçue).
     */
    whatIf: ((Task) -> SoloForecast.Impact?)? = null,
    /** Sessions de chrono de la tâche, pour le temps passé corrigeable (docs/spec/fiche-tache.md § Temps passé). */
    sessions: List<WorkSession> = emptyList(),
    /** L'instant de l'ouverture : le total affiché (un chrono en cours compte jusque-là). */
    now: Instant = kotlin.time.Clock.System.now(),
    /** Section « Habitude » (docs/spec/habitudes.md § Interface) ; `null` la masque (habitudes coupées, tâche d'équipe ou reçue). */
    habit: HabitSheet? = null,
    /** Ouvrir la section « Habitude » d'emblée (conseil « En faire une habitude ? », accompagnement de la première habitude). */
    openHabit: Boolean = false,
) {
    var title by remember { mutableStateOf(task.title) }
    var description by remember { mutableStateOf(task.description) }
    var viewingOrigin by remember { mutableStateOf(false) }
    if (viewingOrigin) ImageViewer(originImages.map { ShownImage("image-${it.id}", it.data) }, 0) { viewingOrigin = false }
    var listeningOrigin by remember { mutableStateOf(false) }
    if (listeningOrigin && voice != null) OriginVoiceNotes(originAudios, voice) { listeningOrigin = false }
    var priority by remember { mutableStateOf(task.priority) }
    var points by remember { mutableStateOf(task.fibonacciPoints) }
    var deadline by remember { mutableStateOf(task.deadline?.toString().orEmpty()) }
    var minutes by remember { mutableStateOf(task.estimatedMinutes?.toString().orEmpty()) }
    var project by remember { mutableStateOf(task.projectTag) }
    var type by remember { mutableStateOf(task.taskType) }
    var scheduled by remember { mutableStateOf(task.scheduledDate?.toString().orEmpty()) }
    // Temps passé (docs/spec/fiche-tache.md § Temps passé) : le champ montre le total (chrono + saisi), figé à l'ouverture ;
    // non touché, il n'écrit rien (un chrono qui tourne pendant l'édition ne réécrit pas le temps saisi).
    val trimmable = task.space == TaskSpace.PERSONAL && task.origin == null
    val spentBaseline = remember(task.id) { TimeCorrection.total(sessions, task.manualTimeSpentMinutes, now).takeIf { it > 0 }?.toString().orEmpty() }
    val timedMinutes = remember(task.id) { TimeTracking.totalMinutes(sessions, now) }
    var spent by remember { mutableStateOf(spentBaseline) }
    var recurrence by remember { mutableStateOf(task.recurrence) }
    // Règle personnalisée (docs/spec/recurrence-personnalisee.md) : celle de la tâche, ou celle choisie dans le dialogue.
    var customRule by remember { mutableStateOf(task.repeatRule) }
    var editingRule by remember { mutableStateOf(false) }
    var dayOfMonth by remember { mutableStateOf(task.recurrenceDayOfMonth?.toString().orEmpty()) }
    var pin by remember { mutableStateOf(task.pinnedStart?.time?.let(Dates::field).orEmpty()) }
    var habitOn by remember { mutableStateOf(task.habitSince != null) }
    var habitAfter by remember { mutableStateOf(task.habitAfter) }
    var newSubtasks by remember { mutableStateOf("") }
    var chainNew by remember { mutableStateOf(chainSubtasks) }
    // Brouillons des sous-tâches existantes, figés à l'ouverture : la fiche reste stable si la base change dessous.
    val originalSubtasks = remember(task.id) { subtasks }
    var subtaskDrafts by remember(task.id) { mutableStateOf(originalSubtasks.map { SubtaskDraft.of(it) }) }
    var blockers by remember { mutableStateOf(blockerIds) }
    // Sections repliées à l'ouverture, toutes (docs/spec/fiche-tache.md) : leur en-tête dit ce qu'elles contiennent.
    // Seule exception : la vitrine des captures des magasins (LocalShowcaseTask) ouvre « Dates et temps » pour montrer
    // l'estimation par machine learning sans interaction (docs/spec/publication.md § Captures).
    val showcase = LocalShowcaseTask.current == task.id
    // La vitrine d'une habitude (capture 3, docs/spec/habitudes.md) ouvre sa section « Habitude » plutôt que « Dates et temps ».
    var open by remember {
        mutableStateOf(
            when {
                showcase && task.habitSince != null -> setOf(SheetSection.HABIT)
                showcase -> setOf(SheetSection.TIME)
                openHabit -> setOf(SheetSection.HABIT)
                else -> emptySet()
            },
        )
    }
    val newSubtasksFocus = remember { FocusRequester() }
    var focusNewSubtasks by remember { mutableStateOf(0) }
    LaunchedEffect(focusNewSubtasks) { if (focusNewSubtasks > 0) { withFrameNanos { }; runCatching { newSubtasksFocus.requestFocus() } } }
    var confirmDelete by remember { mutableStateOf(false) }
    // Tâche d'équipe (espace Équipe) : titulaire en cours d'édition, réponse « garder En cours ? », avancement, onglet.
    var assignee by remember { mutableStateOf(task.assigneeId) }
    var keepInProgress by remember { mutableStateOf(false) }
    var askKeepFor by remember { mutableStateOf<Long?>(null) }
    var progress by remember { mutableStateOf((task.progressPercent ?: 0).toFloat()) }
    var tab by remember { mutableStateOf(if (team?.initialHistory == true) 1 else 0) }
    val teamEditing = team?.editable == true
    var receivedProgress by remember { mutableStateOf((task.progressPercent ?: 0).toFloat()) }
    // Note à envoyer (docs/spec/equipe-echanges.md § Notes) : tâche d'équipe ou tâche reçue seulement.
    var noteOut by remember { mutableStateOf(task.noteOut) }
    var proposedTo by remember { mutableStateOf(task.proposedTo) }
    val canPropose = proposalTargets.isNotEmpty() && task.id != 0L && task.space == TaskSpace.PERSONAL && task.origin == null && task.parentId == null
    var counted by remember { mutableStateOf(countInTeam ?: true) }
    // Création (identifiant 0, docs/spec/premiere-tache.md) : rien n'existe encore, donc pas de « Supprimer » ; le titre est requis.
    val creating = task.id == 0L
    // Le coach ouvre la section du champ qu'il explique.
    LaunchedEffect(coach?.step) { coach?.current?.sections?.let { open = open + it } }

    val dayFirst = UiLanguage.dayFirst(uiLanguage())
    val parsedDeadline = Dates.parseDate(deadline, dayFirst)
    val deadlineInvalid = deadline.isNotBlank() && parsedDeadline == null
    val parsedScheduled = Dates.parseDate(scheduled, dayFirst)
    val scheduledInvalid = scheduled.isNotBlank() && parsedScheduled == null
    val parsedPin = Dates.parseTime(pin)
    val pinInvalid = pin.isNotBlank() && parsedPin == null
    val parsedDayOfMonth = dayOfMonth.toIntOrNull()?.takeIf { it in 1..31 }
    val dayOfMonthInvalid = recurrence == TaskRecurrence.MONTHLY_ON_DAY && parsedDayOfMonth == null
    // Vidé : inchangé (l'ancien « pas de temps saisi ») ; seul un « 0 » explicite ramène le total à zéro.
    val spentPlan = if (spent.isNotBlank() && spent != spentBaseline) TimeCorrection.plan(sessions, task.manualTimeSpentMinutes, spent.toIntOrNull() ?: 0, now, trimmable) else null
    val spentInvalid = spentPlan != null && (spent.toIntOrNull() ?: 0) < spentPlan.floor
    val timeInvalid = deadlineInvalid || scheduledInvalid || pinInvalid || dayOfMonthInvalid || spentInvalid
    val invalid = timeInvalid
    // Une section qui contient une erreur ne se replie pas : « Enregistrer » serait grisé sans raison visible.
    fun toggle(section: SheetSection, locked: Boolean = false) {
        open = if (section in open) { if (locked) open else open - section } else open + section
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            shadowElevation = 6.dp,
            modifier = Modifier.padding(16.dp).widthIn(max = 640.dp),
        ) {
            // Fiche à onglets (tâche d'équipe) : la hauteur ne redescend jamais d'un onglet à l'autre, sinon l'en-tête
            // sautait et le clic suivant tombait sur le fond, qui ferme la fiche.
            val density = LocalDensity.current
            var tallest by remember { mutableStateOf(0.dp) }
            Column(
                modifier = Modifier
                    .heightIn(min = if (team != null && teamEditing) tallest else 0.dp)
                    .onSizeChanged { size -> with(density) { size.height.toDp() }.let { if (it > tallest) tallest = it } },
            ) {
                // Seul le contenu défile : Supprimer, Annuler et Enregistrer restent en bas de la fiche, atteignables sans
                // faire défiler (à 900x700, « Enregistrer » était hors de vue sous les options avancées).
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.weight(1f, fill = false).verticalScrollWithThumb().padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 8.dp),
                ) {
                    Text(
                        stringResource(
                            when {
                                creating && team != null -> Res.string.edit_title_first_team
                                creating -> Res.string.edit_title_first
                                else -> Res.string.edit_title
                            },
                        ),
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    // Création : pas encore d'historique, pas d'onglets.
                    if (team != null && teamEditing && !creating) TeamTaskTabs(tab, team.history.size) { tab = it }
                    if (team != null && teamEditing && tab == 1) {
                        TaskHistory(team.history, team.assign, team.today)
                    }
                    if (tab == 0) {
                        OutlinedTextField(title, { title = it }, label = { Text(stringResource(Res.string.field_title)) }, modifier = Modifier.fillMaxWidth().coachField(EditField.TITLE, coach))
                        OutlinedTextField(
                            description,
                            { description = it },
                            label = { Text(stringResource(Res.string.field_description)) },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth().tabLeavesField().coachField(EditField.DESCRIPTION, coach),
                        )
                        if (originImages.isNotEmpty()) {
                            KairosTextButton(onClick = { viewingOrigin = true }, contentPadding = KairosButtonIconPadding) {
                                Icon(KairosIcons.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text(stringResource(Res.string.task_origin_note, originImages.size), modifier = Modifier.padding(start = 6.dp))
                            }
                        }
                        if (originAudios.isNotEmpty() && voice != null) {
                            KairosTextButton(onClick = { listeningOrigin = true }, contentPadding = KairosButtonIconPadding) {
                                Icon(KairosIcons.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text(stringResource(Res.string.task_origin_voice, originAudios.size), modifier = Modifier.padding(start = 6.dp))
                            }
                        }
                        if (canPropose) ProposalSection(proposalTargets, proposedTo) { proposedTo = it }
                        if (received != null) {
                            ReceivedMark(received.origin, received.removed)
                            Text(
                                stringResource(Res.string.received_edit_help, managerLabel(received.origin)),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (task.status == TaskStatus.TODO) ProgressField(receivedProgress) { receivedProgress = it }
                            ExchangeNoteSection(task.noteIn, noteOut, toManager = true) { noteOut = it }
                        }
                        if (team != null) {
                            SectionToggle(
                                stringResource(Res.string.team_mark),
                                listOfNotNull(
                                    team.assign.name(assignee),
                                    progress.roundToInt().takeIf { it > 0 }?.let { stringResource(Res.string.stats_percent, it) },
                                ),
                                SheetSection.TEAM in open,
                            ) { toggle(SheetSection.TEAM) }
                            if (SheetSection.TEAM in open) {
                                TeamTaskFields(
                                    task = task,
                                    sheet = team,
                                    assignee = assignee,
                                    onPickAssignee = { picked ->
                                        when {
                                            picked == assignee -> Unit
                                            // Une tâche en cours chez quelqu'un d'autre : la question se pose avant de changer de titulaire.
                                            picked != null && task.assigneeId != null && picked != task.assigneeId && task.startedOn != null -> askKeepFor = picked
                                            else -> { assignee = picked; keepInProgress = false }
                                        }
                                    },
                                    progress = progress,
                                    onProgress = { progress = it },
                                    coach = coach,
                                )
                                if (teamEditing && !creating) ExchangeNoteSection(task.noteIn, noteOut, toManager = false) { noteOut = it }
                            }
                        }
                        val language = uiLanguage()
                        // Conseil de découpage (docs/spec/sous-taches.md § Conseil) : suit les points choisis ; jamais pour une tâche
                        // faite ou déjà découpée. Le résumé de « Qualification » le dit aussi, section repliée.
                        val split = splitHistory?.takeIf { task.status != TaskStatus.DONE }?.let { h ->
                            SplitAdvice.advise(points, hasSubtasks = subtasks.isNotEmpty() || rollup != null, history = h)
                        }
                        val qualifySummary = listOfNotNull(
                            priority?.let { Levels.priorityShort(it) },
                            points?.let { Levels.pointsShort(it) },
                            type.trim().takeIf { it.isNotEmpty() },
                            project.trim().takeIf { it.isNotEmpty() }?.let { stringResource(Res.string.edit_summary_project, it) },
                        )
                        SectionToggle(
                            stringResource(Res.string.edit_section_qualify),
                            qualifySummary.ifEmpty { listOf(stringResource(Res.string.edit_summary_unqualified)) } +
                                listOfNotNull(split?.let { stringResource(Res.string.edit_summary_split_advice) }),
                            SheetSection.QUALIFY in open,
                        ) { toggle(SheetSection.QUALIFY) }
                        if (SheetSection.QUALIFY in open) {
                            Column(Modifier.coachField(EditField.PRIORITY, coach)) { PriorityPills(priority, { priority = it }, showMeaning = true, floor = remember(task.id, tasksById) { TaskTree.floorTask(task.id, tasksById) }) }
                            // Durée suggérée (issue #15.6) : choisir un palier calibré
                            // REMPLACE la durée, même déjà saisie ; on reste libre de la retoucher.
                            Column(Modifier.coachField(EditField.POINTS, coach), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                PointsPills(points, { chosen ->
                                    points = chosen
                                    chosen?.let(estimates.minutesByPoints::get)?.let { minutes = it.toString() }
                                })
                                split?.let { SplitAdviceLine(it) { open = open + SheetSection.SPLIT; focusNewSubtasks++ } }
                                PointsGuide(estimates.references)
                            }
                            // Suggestion par type (issue #7) : seulement si la durée est encore vide, pour ne jamais écraser une
                            // estimation saisie à la main.
                            TypeField(type, taskTypes, label = if (teamEditing) Res.string.field_category else Res.string.field_type, modifier = Modifier.coachField(EditField.TYPE, coach)) { chosen ->
                                type = chosen
                                if (minutes.isBlank()) estimates.minutesByType[chosen]?.let { minutes = it.toString() }
                            }
                            OutlinedTextField(
                                project,
                                { project = it },
                                label = { Text(stringResource(Res.string.field_project)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().coachField(EditField.PROJECT, coach),
                            )
                            if (countInTeam != null) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    SwitchRow(counted, stringResource(Res.string.team_count_in_team)) { counted = it }
                                    Text(
                                        stringResource(Res.string.team_count_in_team_hint),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                        // Dates et temps : tout ce qui touche à la temporalité (docs/spec/fiche-tache.md).
                        val modelDiffers = proposal != null && minutes == proposal.typed.toString()
                        SectionToggle(
                            stringResource(Res.string.edit_section_when),
                            listOfNotNull(
                                stringResource(Res.string.edit_summary_invalid).takeIf { timeInvalid },
                                parsedDeadline?.let { stringResource(Res.string.edit_summary_deadline, Dates.short(it, language, today)) },
                                minutes.toIntOrNull()?.takeIf { it > 0 }?.let { stringResource(Res.string.edit_summary_estimate, duration(it)) },
                                parsedScheduled?.let { stringResource(Res.string.edit_summary_scheduled, Dates.short(it, language, today)) },
                                parsedPin?.let { stringResource(Res.string.edit_summary_pinned, Dates.field(it)) },
                                stringResource(Res.string.edit_summary_recurring).takeIf { recurrence != TaskRecurrence.NONE },
                                spent.toIntOrNull()?.takeIf { it > 0 }?.let { stringResource(Res.string.edit_summary_spent, duration(it)) },
                                proposal?.takeIf { modelDiffers }?.let { stringResource(Res.string.edit_summary_model, duration(it.estimate.minutes)) },
                            ),
                            SheetSection.TIME in open,
                            error = timeInvalid,
                        ) { toggle(SheetSection.TIME, locked = timeInvalid) }
                        if (SheetSection.TIME in open) {
                            BoxWithConstraints(Modifier.fillMaxWidth()) {
                                // Deux paires côte à côte dès 560 dp, raccourcis de date sous la paire (sinon trois lignes sous la seule date).
                                val wide = maxWidth >= 560.dp
                                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                    FieldPair(wide, {
                                        Column(it.coachField(EditField.DEADLINE, coach)) {
                                            DateField(deadline, { deadline = it }, Res.string.field_deadline, deadlineInvalid, today, shortcuts = !wide)
                                            // Échéance d'un ancêtre (docs/spec/sous-taches.md § Échéance) : la borne, et ce qu'elle prend sans la sienne.
                                            val floorTask = remember(task.id, tasksById) { TaskTree.deadlineFloorTask(task.id, tasksById) }
                                            floorTask?.deadline?.let { floorDate ->
                                                Text(
                                                    stringResource(Res.string.deadline_floor, Dates.short(floorDate, language, today), floorTask.title),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }, {
                                        OutlinedTextField(
                                            minutes,
                                            { value -> minutes = value.filter(Char::isDigit).take(4) },
                                            label = { Text(stringResource(Res.string.field_minutes)) },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            modifier = it.coachField(EditField.MINUTES, coach),
                                        )
                                    }, below = { if (wide) DateShortcuts(deadline, { deadline = it }, today) })
                                    rollup?.let { rollupText(it) }?.let { cost ->
                                        Text(stringResource(Res.string.rollup_sheet, cost), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    // Le modèle s'écarte nettement de la durée saisie : il le dit, et la puce la remplace sur action.
                                    if (proposal != null && modelDiffers) {
                                        val e = proposal.estimate
                                        Text(
                                            stringResource(Res.string.sheet_model_differs, duration(e.minutes), duration(e.low ?: e.minutes), duration(e.high ?: e.minutes)),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        KairosTextButton(onClick = { minutes = e.minutes.toString() }, contentPadding = KairosButtonIconPadding) {
                                            Icon(KairosIcons.Model, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Text(stringResource(Res.string.review_apply, duration(e.minutes)), modifier = Modifier.padding(start = 6.dp))
                                        }
                                    }
                                    // Durée apprise : une puce qui ne remplit le champ que sur action (on ne remplit que ce qui est vide) ; peu
                                    // fiable, elle est dite mais pas proposée.
                                    if (learned != null && minutes.isBlank()) {
                                        if (learned.source == DurationEstimator.Source.MODEL) {
                                            ModelSuggestion(learned, learning) { minutes = it.toString() }
                                        } else if (learned.reliable) {
                                            KairosTextButton(onClick = { minutes = learned.minutes.toString() }, contentPadding = KairosButtonIconPadding) {
                                                Icon(KairosIcons.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Text(stringResource(Res.string.learned_use, duration(learned.minutes), learned.samples), modifier = Modifier.padding(start = 6.dp))
                                            }
                                        } else {
                                            Text(stringResource(Res.string.learned_weak, learned.samples), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    FieldPair(wide, {
                                        Column(it.coachField(EditField.SCHEDULED, coach)) {
                                            DateField(scheduled, { scheduled = it }, Res.string.field_scheduled, scheduledInvalid, today, shortcuts = !wide)
                                        }
                                    }, {
                                        OutlinedTextField(
                                            pin,
                                            { pin = it },
                                            label = { Text(stringResource(Res.string.field_pin_time)) },
                                            isError = pinInvalid,
                                            supportingText = { Text(stringResource(if (pinInvalid) Res.string.time_invalid else Res.string.field_pin_hint)) },
                                            singleLine = true,
                                            modifier = it.coachField(EditField.PIN, coach),
                                        )
                                    }, below = { if (wide) DateShortcuts(scheduled, { scheduled = it }, today) })
                                    RecurrenceMenuField(
                                        text = customRule?.takeIf { recurrence == TaskRecurrence.CUSTOM }?.let { recurrenceSummary(it, forTask = true, today) }
                                            ?: stringResource(recurrenceLabel(recurrence)),
                                        label = stringResource(Res.string.field_recurrence),
                                        options = TaskRecurrence.entries.filter { it != TaskRecurrence.CUSTOM }.map { it to stringResource(recurrenceLabel(it)) },
                                        onPick = {
                                            recurrence = it
                                            // « Le … du mois » : proposer le jour de l'échéance (sinon du jour affiché) plutôt qu'un champ vide en erreur.
                                            if (it == TaskRecurrence.MONTHLY_ON_DAY && dayOfMonth.isBlank()) {
                                                dayOfMonth = ((Dates.parseDate(deadline, dayFirst) ?: day).day).toString()
                                            }
                                        },
                                        onCustom = { editingRule = true },
                                        modifier = Modifier.coachField(EditField.RECURRENCE, coach),
                                    )
                                    if (recurrence == TaskRecurrence.MONTHLY_ON_DAY) {
                                        OutlinedTextField(
                                            dayOfMonth,
                                            { value -> dayOfMonth = value.filter(Char::isDigit).take(2) },
                                            label = { Text(stringResource(Res.string.field_day_of_month)) },
                                            isError = dayOfMonthInvalid,
                                            supportingText = {
                                                Text(stringResource(if (dayOfMonthInvalid) Res.string.field_day_invalid else Res.string.field_day_of_month_hint))
                                            },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                    // Temps passé : le total, corrigeable dans les deux sens (docs/spec/fiche-tache.md § Temps passé).
                                    OutlinedTextField(
                                        spent,
                                        { value -> spent = value.filter(Char::isDigit).take(5) },
                                        label = { Text(stringResource(Res.string.field_manual_time)) },
                                        isError = spentInvalid,
                                        supportingText = when {
                                            spentInvalid -> ({ Text(stringResource(if (trimmable) Res.string.spent_floor_running else Res.string.spent_floor_timed, duration(spentPlan!!.floor))) })
                                            timedMinutes > 0 -> ({ Text(stringResource(Res.string.spent_tracked_hint, duration(timedMinutes))) })
                                            else -> null
                                        },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().coachField(EditField.MANUAL_TIME, coach),
                                    )
                                    // « Et si j'accepte ? » : calculé sur action, avec les champs tels qu'ils sont saisis ; rien n'est enregistré.
                                    if (whatIf != null) {
                                        var asked by remember { mutableStateOf(false) }
                                        var impact by remember { mutableStateOf<SoloForecast.Impact?>(null) }
                                        KairosTextButton(
                                            onClick = {
                                                impact = whatIf(
                                                    task.copy(
                                                        title = title, priority = priority, fibonacciPoints = points, taskType = type,
                                                        estimatedMinutes = minutes.toIntOrNull(), deadline = parsedDeadline, scheduledDate = parsedScheduled,
                                                    ),
                                                )
                                                asked = true
                                            },
                                            contentPadding = KairosButtonIconPadding,
                                        ) {
                                            Icon(KairosIcons.Event, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Text(stringResource(Res.string.whatif_open), modifier = Modifier.padding(start = 6.dp))
                                        }
                                        if (asked) WhatIfLines(impact)
                                    }
                                }
                            }
                        }
                        // Habitude (docs/spec/habitudes.md § Interface) : une série Perso éligible ; l'heure de l'habitude est l'heure fixe.
                        if (habit != null && recurrence in Habits.ELIGIBLE_RULES) {
                            val status = Habits.status(habit.scores).takeIf { task.habitSince != null && habitOn }
                            SectionToggle(
                                stringResource(Res.string.habit_section),
                                listOfNotNull(
                                    when {
                                        status == HabitStatus.INSTALLED -> stringResource(Res.string.habit_status_installed)
                                        habitOn -> stringResource(Res.string.habit_status_progress)
                                        else -> null
                                    },
                                ),
                                SheetSection.HABIT in open,
                            ) { toggle(SheetSection.HABIT) }
                            if (SheetSection.HABIT in open) {
                                Text(stringResource(Res.string.habit_section_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Box(Modifier.coachField(EditField.HABIT, coach)) {
                                    SwitchRow(habitOn, stringResource(Res.string.habit_make)) { on ->
                                        habitOn = on
                                        // L'heure observée de la série préremplit l'heure fixe une fois ; elle ne bouge plus ensuite.
                                        if (on && pin.isBlank()) habit.observedMinute?.let { pin = Dates.field(LocalTime(it / 60, it % 60)) }
                                    }
                                }
                                if (habitOn) {
                                    Text(
                                        parsedPin?.let { stringResource(Res.string.habit_hour, Dates.field(it)) } ?: stringResource(Res.string.habit_no_hour),
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                    habit.observedMinute?.let {
                                        Text(
                                            stringResource(Res.string.habit_observed, Dates.field(LocalTime(it / 60, it % 60))),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    OutlinedTextField(
                                        habitAfter,
                                        { habitAfter = it.take(Habits.MAX_AFTER) },
                                        label = { Text(stringResource(Res.string.habit_after)) },
                                        placeholder = { Text(stringResource(Res.string.habit_after_example)) },
                                        supportingText = { Text(stringResource(Res.string.habit_after_hint)) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().coachField(EditField.HABIT_AFTER, coach),
                                    )
                                    if (task.habitSince != null) {
                                        Text(
                                            stringResource(if (status == HabitStatus.INSTALLED) Res.string.habit_status_installed else Res.string.habit_status_progress),
                                            style = MaterialTheme.typography.titleSmall,
                                        )
                                        HabitCurve(habit.scores)
                                    }
                                }
                            }
                        }
                        // Découpage et enchaînement (docs/spec/sous-taches.md § Section) : les sous-tâches découpent ce travail, « Bloquée
                        // par » l'enchaîne à d'autres ; deux relations, une section qui dit le rôle de chacune.
                        val blockerChoices = remember(task.id, candidates, dependencies, tasksById, language) {
                            BlockerChoices.of(task, candidates, dependencies, tasksById, language)
                        }
                        SectionToggle(
                            stringResource(Res.string.split_section_title),
                            listOfNotNull(
                                originalSubtasks.size.takeIf { it > 0 }?.let { stringResource(Res.string.edit_summary_subtasks, it) },
                                // Ceux qui ont une puce : un bloqueur déjà fait reste enregistré mais n'est plus proposé ni compté.
                                blockerChoices.count { it.task.id in blockers }.takeIf { it > 0 }?.let { stringResource(Res.string.edit_summary_blockers, it) },
                            ),
                            SheetSection.SPLIT in open,
                        ) { toggle(SheetSection.SPLIT) }
                        if (SheetSection.SPLIT in open) {
                            Text(stringResource(Res.string.split_section_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (subtaskDrafts.isNotEmpty()) {
                                SubtaskEditor(subtaskDrafts) { changed -> subtaskDrafts = subtaskDrafts.map { if (it.id == changed.id) changed else it } }
                            }
                            // File (§ File, issue #209) : juste avant le champ qu'elle règle ; chaque ligne attendra la précédente.
                            SwitchRow(chainNew, stringResource(Res.string.subtasks_chain)) { chainNew = it }
                            OutlinedTextField(
                                newSubtasks,
                                { newSubtasks = it },
                                label = { Text(stringResource(Res.string.field_subtasks)) },
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth().focusRequester(newSubtasksFocus).tabLeavesField().coachField(EditField.SUBTASKS, coach),
                            )
                            Column(Modifier.coachField(EditField.BLOCKERS, coach), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(stringResource(Res.string.field_blockers), style = MaterialTheme.typography.labelLarge, modifier = Modifier.heading())
                                Text(stringResource(Res.string.field_blockers_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                BlockerPicker(blockerChoices, blockers) { blockers = it }
                            }
                        }
                    }
                    // Tâche retirée par le manager : la garder (elle devient une tâche personnelle) ou la supprimer, au choix du membre.
                    if (received != null && received.removed && tab == 0) {
                        KairosOutlinedButton(onClick = received.onKeep) { Text(stringResource(Res.string.received_keep)) }
                    }
                }
                // Panneau du coach, en bas de la fiche : il ne prend pas le focus, la saisie continue dans la fiche.
                coach?.let { c ->
                    CoachPanel(
                        step = c.current,
                        index = c.step,
                        total = c.steps.size,
                        onPrevious = if (c.step > 0) ({ c.onStep(c.step - 1) }) else null,
                        onNext = { c.onStep(c.step + 1) },
                        onSkip = c.onSkip,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
                        extra = if (c.current.preview) {
                            // La règle part de la date saisie : échéance, sinon date programmée, sinon aujourd'hui (issue #98).
                            { RecurrencePreview(parsedDeadline ?: parsedScheduled ?: today, recurrence, parsedDayOfMonth, c.holidays, uiLanguage()) }
                        } else {
                            null
                        },
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    // 16 dp et libellés sur une ligne : à 360 dp, « Enregistrer » se coupait en deux entre Supprimer et Annuler.
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
                ) {
                    if (!creating) {
                        KairosTextButton(onClick = { confirmDelete = true }) {
                            Text(stringResource(Res.string.action_delete), color = MaterialTheme.colorScheme.error, maxLines = 1)
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    KairosTextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel), maxLines = 1) }
                    KairosButton(
                        enabled = !invalid && (!creating || title.isNotBlank()),
                        modifier = Modifier.coachHighlight(coach?.current?.save == true, coach != null),
                        onClick = {
                            val edit =
                                TaskEdit(
                                    title = title,
                                    description = description,
                                    priority = priority,
                                    points = points,
                                    deadline = parsedDeadline,
                                    estimatedMinutes = minutes.toIntOrNull(),
                                    projectTag = project,
                                    taskType = type,
                                    scheduledDate = parsedScheduled,
                                    recurrence = recurrence,
                                    recurrenceRule = customRule?.takeIf { recurrence == TaskRecurrence.CUSTOM }?.encode().orEmpty(),
                                    recurrenceDayOfMonth = parsedDayOfMonth,
                                    pinTime = parsedPin,
                                    pinDay = day,
                                    // Champ non touché : le temps saisi d'origine, aucune session ; changé : le plan de correction.
                                    manualTimeSpentMinutes = if (spentPlan == null) task.manualTimeSpentMinutes else spentPlan.manual,
                                    sessionEnds = spentPlan?.ends.orEmpty(),
                                    newSubtasks = newSubtasks,
                                    chainNewSubtasks = chainNew,
                                    subtaskEdits = subtaskDrafts.edits(originalSubtasks),
                                    blockerIds = blockers,
                                    reassign = if (teamEditing && assignee != task.assigneeId) Reassignment(assignee, keepInProgress) else null,
                                    teamExcluded = if (countInTeam != null && counted != countInTeam) !counted else null,
                                    noteOut = noteOut.takeIf { (teamEditing || received != null) && it != task.noteOut },
                                    proposal = if (canPropose && proposedTo != task.proposedTo) ProposalChange(proposedTo) else null,
                                    // Habitude : seulement si la section a changé quelque chose ; le dépôt vérifie l'éligibilité.
                                    // Une tâche en création (id 0) marquée habitude l'est toujours : rien n'existe encore en base.
                                    habit = HabitChange(habitOn, habitAfter).takeIf {
                                        habit != null && ((creating && habitOn) || habitOn != (task.habitSince != null) || (habitOn && habitAfter.trim() != task.habitAfter))
                                    },
                                )
                            if (team != null && teamEditing) {
                                val percent = progress.roundToInt()
                                // Réaffecté sans garder « En cours » : la tâche repart « À faire » ; le curseur (brouillon) ne la
                                // recommence pas (« En cours 50 % » après un « Non »).
                                val restarts = task.startedOn != null && assignee != task.assigneeId && !keepInProgress
                                team.onSave(edit, percent.takeIf { !restarts && assignee != null && task.status == TaskStatus.TODO && percent != (task.progressPercent ?: 0) })
                            } else if (received != null) {
                                val percent = receivedProgress.roundToInt()
                                received.onSave(edit, percent.takeIf { task.status == TaskStatus.TODO && percent != (task.progressPercent ?: 0) })
                            } else {
                                onSave(edit)
                            }
                        },
                    ) { Text(stringResource(Res.string.action_save), maxLines = 1, softWrap = false) }
                }
            }
        }
    }

    askKeepFor?.let { picked ->
        KeepInProgressDialog(
            taskTitle = task.title,
            toName = team?.assign?.name(picked).orEmpty(),
            onAnswer = { keep -> assignee = picked; keepInProgress = keep; askKeepFor = null },
            onCancel = { askKeepFor = null },
        )
    }

    if (editingRule) {
        // La règle part de la date saisie : échéance, sinon date programmée, sinon le jour affiché (comme l'aperçu du coach).
        val start = parsedDeadline ?: parsedScheduled ?: day
        CustomRecurrenceDialog(
            initial = customRule?.takeIf { recurrence == TaskRecurrence.CUSTOM }
                ?: RepeatRule.ofTask(recurrence, parsedDayOfMonth, start)
                ?: RepeatRule.from(RepeatUnit.WEEKS, start),
            start = start,
            forTask = true,
            today = today,
            onDismiss = { editingRule = false },
            onConfirm = { rule ->
                // Une règle qui a un code d'avant la 4.8 s'enregistre avec ce code (« Rien ne casse »).
                val legacy = RepeatRule.legacyTask(rule, parsedDeadline, day)
                if (legacy != null) {
                    recurrence = legacy.first
                    legacy.second?.let { dayOfMonth = it.toString() }
                } else {
                    recurrence = TaskRecurrence.CUSTOM
                    customRule = rule
                }
                editingRule = false
            },
        )
    }

    if (confirmDelete && calendarSeries != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(Res.string.delete_series_title, task.title)) },
            text = {
                // Règle personnalisée à date fixe : pas de jour du mois à dire, « Seulement celle-ci ».
                Text(calendarSeries.dayOfMonth?.let { stringResource(Res.string.delete_series_body, it) } ?: stringResource(Res.string.delete_series_body_rule))
            },
            confirmButton = {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(KairosSpacing.s)) {
                    KairosTextButton(onClick = calendarSeries.onSkipMonth, modifier = Modifier.testTag("delete-series-month")) {
                        Text(stringResource(if (calendarSeries.dayOfMonth == null) Res.string.delete_series_one else Res.string.delete_series_month))
                    }
                    KairosTextButton(onClick = calendarSeries.onStopSeries, modifier = Modifier.testTag("delete-series-stop")) {
                        Text(stringResource(Res.string.delete_series_stop), color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            dismissButton = { KairosTextButton(onClick = { confirmDelete = false }) { Text(stringResource(Res.string.action_cancel)) } },
        )
    } else if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(Res.string.delete_confirm_title)) },
            text = { Text(stringResource(Res.string.delete_confirm_body, task.title)) },
            confirmButton = {
                KairosTextButton(onClick = onDelete) { Text(stringResource(Res.string.action_delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { KairosTextButton(onClick = { confirmDelete = false }) { Text(stringResource(Res.string.action_cancel)) } },
        )
    }
}

private fun recurrenceLabel(r: TaskRecurrence): StringResource = when (r) {
    TaskRecurrence.NONE -> Res.string.task_rec_none
    TaskRecurrence.DAILY -> Res.string.task_rec_daily
    TaskRecurrence.WEEKDAYS -> Res.string.task_rec_weekdays
    TaskRecurrence.WEEKLY -> Res.string.task_rec_weekly
    TaskRecurrence.MONTHLY -> Res.string.task_rec_monthly
    TaskRecurrence.MONTHLY_ON_DAY -> Res.string.task_rec_monthly_on_day
    // Affichée par son résumé (RecurrenceMenuField) ; jamais proposée dans le menu.
    TaskRecurrence.CUSTOM -> Res.string.rec_custom_item
}

/**
 * Note d'échange (docs/spec/equipe-echanges.md § Notes, issue #120) : la dernière note reçue de l'autre côté (auteur, date), puis
 * celle à envoyer avec le prochain rapport ([toManager], tâche reçue) ou le prochain paquet (tâche d'équipe). Bornée à
 * `ExchangeNote.MAX_LENGTH` ; l'aide rappelle que le fichier n'est pas chiffré.
 */
@Composable
private fun ExchangeNoteSection(received: ExchangeNote?, value: String, toManager: Boolean, onChange: (String) -> Unit) {
    val language = uiLanguage()
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        received?.let { note ->
            val date = Dates.short(note.at.toLocalDateTime(TimeZone.currentSystemDefault()).date, language)
            Text(stringResource(Res.string.exchange_note_from, note.from, date), style = MaterialTheme.typography.labelLarge)
            Text(note.text, style = MaterialTheme.typography.bodyMedium)
        }
        OutlinedTextField(
            value,
            { onChange(it.take(ExchangeNote.MAX_LENGTH)) },
            label = { Text(stringResource(if (toManager) Res.string.exchange_note_for_manager else Res.string.exchange_note_for_member)) },
            supportingText = { Text(stringResource(if (toManager) Res.string.exchange_note_help_report else Res.string.exchange_note_help_pack, ExchangeNote.MAX_LENGTH)) },
            minLines = 2,
            modifier = Modifier.fillMaxWidth().tabLeavesField(),
        )
    }
}

/**
 * Proposer une tâche personnelle au manager d'une équipe dont on a reçu des tâches (docs/spec/equipe-echanges.md § Propositions,
 * issue #121) : un interrupteur par équipe (une seule cible à la fois) ; la proposition part avec le prochain rapport.
 */
@Composable
private fun ProposalSection(targets: List<TeamOrigin>, selected: String?, onChange: (String?) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        targets.forEach { origin ->
            SwitchRow(selected == origin.key, stringResource(Res.string.proposal_switch, managerLabel(origin), origin.teamName)) { on ->
                onChange(if (on) origin.key else null)
            }
        }
        Text(stringResource(Res.string.proposal_help), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** La réponse de « Et si j'accepte ? » : la fin probable de la tâche, puis les échéances des autres qui en souffrent (trois au plus, le reste compté). */
@Composable
private fun WhatIfLines(impact: SoloForecast.Impact?) {
    val language = uiLanguage()
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    if (impact == null) {
        Text(stringResource(Res.string.whatif_unavailable), style = MaterialTheme.typography.bodySmall, color = muted)
        return
    }
    impact.outlook?.let { o ->
        val p50 = o.p50
        val p85 = o.p85
        val finish = when {
            p50 == null || p85 == null -> stringResource(Res.string.why_finish_out)
            p50 == p85 -> stringResource(Res.string.why_finish_single, Dates.dayShort(p85, language))
            else -> stringResource(Res.string.why_finish_range, Dates.dayShort(p50, language), Dates.dayShort(p85, language))
        }
        val deadline = o.onTimeDraws?.let { " " + stringResource(Res.string.why_finish_deadline, it * 10 / impact.runs) }.orEmpty()
        Text(finish + deadline, style = MaterialTheme.typography.bodySmall)
    }
    if (impact.hurt.isEmpty()) {
        Text(stringResource(Res.string.whatif_none), style = MaterialTheme.typography.bodySmall, color = muted)
    } else {
        impact.hurt.take(3).forEach { Text(stringResource(Res.string.whatif_hurt, it.title, it.afterPerTen, it.beforePerTen), style = MaterialTheme.typography.bodySmall) }
        if (impact.hurt.size > 3) Text(stringResource(Res.string.whatif_more, impact.hurt.size - 3), style = MaterialTheme.typography.bodySmall, color = muted)
    }
}

/**
 * En-tête d'une section repliable de la fiche : une ligne de toute la largeur (48 dp au moins), le titre, ce que la
 * section contient ([summary], joint par « · ») et le chevron. Avant, un bouton de texte qui ne disait pas s'il cachait
 * quelque chose (docs/spec/fiche-tache.md).
 */
@Composable
private fun SectionToggle(title: String, summary: List<String>, open: Boolean, error: Boolean = false, onToggle: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(KairosSpacing.s)) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(MaterialTheme.shapes.small)
                .expandedState(open)
                .clickable(role = Role.Button, onClick = onToggle)
                .padding(vertical = KairosSpacing.xs),
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                if (summary.isNotEmpty()) {
                    // Une erreur dans la section : son résumé le dit en rouge, avec l'icône (jamais la couleur seule).
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (error) Icon(KairosIcons.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(14.dp))
                        Text(
                            summary.joinToString(" · "), style = MaterialTheme.typography.bodySmall,
                            color = if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2, overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Icon(if (open) KairosIcons.ExpandLess else KairosIcons.ExpandMore, contentDescription = null)
        }
    }
}

/**
 * Deux champs de « Dates et temps » : côte à côte à poids égaux si [wide], l'un sous l'autre sinon ; [below] (les raccourcis
 * de date) sous la paire. Chaque champ reçoit son modificateur de largeur.
 */
@Composable
private fun FieldPair(wide: Boolean, first: @Composable (Modifier) -> Unit, second: @Composable (Modifier) -> Unit, below: @Composable () -> Unit = {}) {
    if (wide) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(KairosSpacing.l), verticalAlignment = Alignment.Top) {
                first(Modifier.weight(1f))
                second(Modifier.weight(1f))
            }
            below()
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            first(Modifier.fillMaxWidth())
            second(Modifier.fillMaxWidth())
        }
    }
}

/** Supprimer une occurrence d'une série « le N du mois » (issue #282) : son jour, et les deux suites possibles. */
internal class CalendarSeriesDelete(val dayOfMonth: Int?, val onSkipMonth: () -> Unit, val onStopSeries: () -> Unit)
