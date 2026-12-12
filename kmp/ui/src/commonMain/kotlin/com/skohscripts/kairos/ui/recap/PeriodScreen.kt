package com.skohscripts.kairos.ui.recap

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.skohscripts.kairos.core.engine.SpentReview
import com.skohscripts.kairos.core.recap.Recap
import com.skohscripts.kairos.core.recap.RecapPeriod
import com.skohscripts.kairos.ui.app.AppServices
import com.skohscripts.kairos.ui.app.heading
import com.skohscripts.kairos.ui.app.uiLanguage
import com.skohscripts.kairos.ui.app.withDeviceCalendars
import com.skohscripts.kairos.ui.day.Dates
import com.skohscripts.kairos.ui.generated.resources.Res
import com.skohscripts.kairos.ui.generated.resources.action_cancel
import com.skohscripts.kairos.ui.generated.resources.action_ok
import com.skohscripts.kairos.ui.generated.resources.recap_period_custom
import com.skohscripts.kairos.ui.generated.resources.recap_period_dates
import com.skohscripts.kairos.ui.generated.resources.recap_period_month
import com.skohscripts.kairos.ui.generated.resources.recap_period_pick
import com.skohscripts.kairos.ui.generated.resources.recap_period_range
import com.skohscripts.kairos.ui.generated.resources.recap_period_week
import com.skohscripts.kairos.ui.generated.resources.recap_title_period
import com.skohscripts.kairos.ui.navigation.LocalWindowWidth
import com.skohscripts.kairos.ui.navigation.NavState
import com.skohscripts.kairos.ui.navigation.isCompactWidth
import com.skohscripts.kairos.ui.team.toPickerDate
import com.skohscripts.kairos.ui.team.toPickerMillis
import com.skohscripts.kairos.ui.theme.KairosButton
import com.skohscripts.kairos.ui.theme.KairosFilterChip
import com.skohscripts.kairos.ui.theme.KairosSpacing
import com.skohscripts.kairos.ui.theme.KairosTextButton
import com.skohscripts.kairos.ui.week.RecapModeSwitch
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource

/** Étiquettes de test du mode « Période ». */
object PeriodTags {
    const val WEEK = "recap-period-week"
    const val MONTH = "recap-period-month"
    const val CUSTOM = "recap-period-custom"
    const val RANGE = "recap-period-range"
    const val PICKER = "recap-period-picker"
}

/** « du 6 déc. au 12 déc. » ; l'année est écrite quand elle n'est pas celle d'aujourd'hui. */
@Composable
internal fun rangeText(range: ClosedRange<LocalDate>, today: LocalDate, language: String): String =
    stringResource(Res.string.recap_period_range, Dates.short(range.start, language, today), Dates.short(range.endInclusive, language, today))

/** Le nom de la période : « 7 derniers jours », « 30 derniers jours », ou la plage choisie. Titre de la barre et du bilan copié. */
@Composable
fun periodLabel(period: RecapPeriod, today: LocalDate, language: String): String = when (period) {
    RecapPeriod.WEEK -> stringResource(Res.string.recap_period_week)
    RecapPeriod.MONTH -> stringResource(Res.string.recap_period_month)
    else -> rangeText(period.range(today), today, language)
}

/**
 * Mode « Période » du Bilan (docs/spec/bilan.md § Mode « Période ») : 7 ou 30 derniers jours, aujourd'hui compris, ou une
 * plage choisie ; le choix est retenu sur l'appareil (`Settings.recapPeriod`). Puis, comme le mois : la revue des tâches
 * faites sans temps si la plage contient aujourd'hui, le bilan et « Ce que Kairos apprend ». Ni grille, ni filtre.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PeriodScreen(services: AppServices, nav: NavState) {
    val stored by services.repository.personalSnapshot.collectAsState()
    // Calendriers du téléphone (Android) : ajoutés pour le calcul, jamais écrits (docs/spec/connexions-externes.md).
    val snapshot = withDeviceCalendars(services, stored)
    val timeZone = remember { TimeZone.currentSystemDefault() }
    val now = services.clock.now()
    val today = now.toLocalDateTime(timeZone).date
    val language = uiLanguage()
    val scope = rememberCoroutineScope()
    val period = RecapPeriod.parse(services.repository.snapshot.collectAsState().value.settings.recapPeriod)
    val range = period.range(today)
    var picking by remember { mutableStateOf(false) }
    fun choose(next: RecapPeriod) {
        scope.launch { services.repository.setRecapPeriod(next.encode()) }
    }

    Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 1000.dp).fillMaxWidth().padding(KairosSpacing.l), verticalArrangement = Arrangement.spacedBy(KairosSpacing.m)) {
            RecapModeSwitch(nav, today)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(KairosSpacing.s)) {
                KairosFilterChip(period == RecapPeriod.WEEK, { choose(RecapPeriod.WEEK) }, { Text(stringResource(Res.string.recap_period_week)) }, Modifier.testTag(PeriodTags.WEEK))
                KairosFilterChip(period == RecapPeriod.MONTH, { choose(RecapPeriod.MONTH) }, { Text(stringResource(Res.string.recap_period_month)) }, Modifier.testTag(PeriodTags.MONTH))
                KairosFilterChip(period is RecapPeriod.Custom, { picking = true }, { Text(stringResource(Res.string.recap_period_custom)) }, Modifier.testTag(PeriodTags.CUSTOM))
            }
            val heading = rangeText(range, today, language)
            // Seule sur sa ligne, la plage prend une majuscule (« Du 6 déc. au 12 déc. ») ; dans un titre, non.
            Text(heading.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.titleMedium, modifier = Modifier.heading().testTag(PeriodTags.RANGE))
            // Tâches faites sans temps (docs/spec/durees-reelles.md) : quand la plage contient aujourd'hui.
            if (today in range) {
                val untimed = remember(stored, today) { SpentReview.review(stored, today, timeZone) }
                SpentReviewCard(services.repository, untimed, today, language)
            }
            val recap = remember(snapshot, range, today) { Recap.build(snapshot, range.start, range.endInclusive, now, timeZone) }
            val label = periodLabel(period, today, language)
            RecapCard(recap, stringResource(Res.string.recap_title_period), if (period is RecapPeriod.Custom) label else "$label · $heading", today, language)
            ModelCard(services, stored, range.start, range.endInclusive, today, language)
        }
    }
    if (picking) {
        PeriodPicker(range, today, onConfirm = { start, end -> picking = false; choose(RecapPeriod.Custom(start, end)) }, onDismiss = { picking = false })
    }
}

/**
 * « Personnalisée… » : le sélecteur de plage de Material 3, prérempli de la plage affichée (premier et dernier jour inclus,
 * un seul jour touché = ce jour seul), comme l'éditeur d'absence (`AbsenceEditor`, mêmes conversions à minuit UTC).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PeriodPicker(range: ClosedRange<LocalDate>, today: LocalDate, onConfirm: (LocalDate, LocalDate) -> Unit, onDismiss: () -> Unit) {
    val compact = LocalWindowWidth.current.isCompactWidth
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val state = rememberDateRangePickerState(
            initialSelectedStartDateMillis = range.start.toPickerMillis(),
            initialSelectedEndDateMillis = range.endInclusive.toPickerMillis(),
            initialDisplayedMonthMillis = (range.endInclusive.takeIf { it <= today } ?: today).toPickerMillis(),
        )
        val start = state.selectedStartDateMillis?.toPickerDate()
        val end = state.selectedEndDateMillis?.toPickerDate() ?: start
        val padding = if (compact) 16.dp else 24.dp
        Surface(
            shape = if (compact) RectangleShape else MaterialTheme.shapes.extraLarge,
            // Même fond que le sélecteur (surfaceContainerHigh) : pas de bandeau de deux tons en plein écran.
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = if (compact) 0.dp else 6.dp,
            shadowElevation = if (compact) 0.dp else 6.dp,
            modifier = (if (compact) Modifier.fillMaxSize() else Modifier.padding(16.dp).width(480.dp).heightIn(max = 640.dp)).testTag(PeriodTags.PICKER),
        ) {
            Column(Modifier.fillMaxWidth()) {
                Text(
                    stringResource(Res.string.recap_period_pick),
                    style = if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.heading().padding(start = padding, end = padding, top = if (compact) 16.dp else padding, bottom = 8.dp),
                )
                DateRangePicker(
                    state = state,
                    title = {
                        Text(
                            stringResource(Res.string.recap_period_dates),
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(start = padding, end = 12.dp, top = 8.dp),
                        )
                    },
                    modifier = Modifier.weight(1f),
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = padding, vertical = 12.dp),
                ) {
                    KairosTextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) }
                    KairosButton(enabled = start != null && end != null && start <= end, onClick = { if (start != null && end != null) onConfirm(start, end) }) {
                        Text(stringResource(Res.string.action_ok))
                    }
                }
            }
        }
    }
}
