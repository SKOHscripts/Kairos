package com.skohscripts.kairos.ui.recurrence

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.skohscripts.kairos.core.model.RecurrencePreset
import com.skohscripts.kairos.core.model.RepeatRule
import com.skohscripts.kairos.core.model.RepeatTrigger
import com.skohscripts.kairos.core.model.RepeatUnit
import com.skohscripts.kairos.core.settings.UiLanguage
import com.skohscripts.kairos.ui.app.uiLanguage
import com.skohscripts.kairos.ui.day.DateField
import com.skohscripts.kairos.ui.day.Dates
import com.skohscripts.kairos.ui.day.rankLabel
import com.skohscripts.kairos.ui.generated.resources.Res
import com.skohscripts.kairos.ui.generated.resources.action_cancel
import com.skohscripts.kairos.ui.generated.resources.action_ok
import com.skohscripts.kairos.ui.generated.resources.rec_by_date
import com.skohscripts.kairos.ui.generated.resources.rec_by_day
import com.skohscripts.kairos.ui.generated.resources.rec_by_rank
import com.skohscripts.kairos.ui.generated.resources.rec_by_rank_month
import com.skohscripts.kairos.ui.generated.resources.rec_count_invalid
import com.skohscripts.kairos.ui.generated.resources.rec_custom_item
import com.skohscripts.kairos.ui.generated.resources.rec_custom_title
import com.skohscripts.kairos.ui.generated.resources.rec_ends
import com.skohscripts.kairos.ui.generated.resources.rec_ends_after
import com.skohscripts.kairos.ui.generated.resources.rec_ends_count
import com.skohscripts.kairos.ui.generated.resources.rec_ends_date
import com.skohscripts.kairos.ui.generated.resources.rec_ends_never
import com.skohscripts.kairos.ui.generated.resources.rec_ends_on
import com.skohscripts.kairos.ui.generated.resources.rec_every
import com.skohscripts.kairos.ui.generated.resources.rec_interval_invalid
import com.skohscripts.kairos.ui.generated.resources.rec_menu_daily
import com.skohscripts.kairos.ui.generated.resources.rec_menu_monthly
import com.skohscripts.kairos.ui.generated.resources.rec_menu_none
import com.skohscripts.kairos.ui.generated.resources.rec_menu_weekly
import com.skohscripts.kairos.ui.generated.resources.rec_menu_workdays
import com.skohscripts.kairos.ui.generated.resources.rec_menu_yearly
import com.skohscripts.kairos.ui.generated.resources.rec_move_back
import com.skohscripts.kairos.ui.generated.resources.rec_on_weekdays
import com.skohscripts.kairos.ui.generated.resources.rec_sum_after_done
import com.skohscripts.kairos.ui.generated.resources.rec_sum_count
import com.skohscripts.kairos.ui.generated.resources.rec_sum_day
import com.skohscripts.kairos.ui.generated.resources.rec_sum_days
import com.skohscripts.kairos.ui.generated.resources.rec_sum_fixed
import com.skohscripts.kairos.ui.generated.resources.rec_sum_list_end
import com.skohscripts.kairos.ui.generated.resources.rec_sum_month
import com.skohscripts.kairos.ui.generated.resources.rec_sum_months
import com.skohscripts.kairos.ui.generated.resources.rec_sum_move_back
import com.skohscripts.kairos.ui.generated.resources.rec_sum_on_weekdays
import com.skohscripts.kairos.ui.generated.resources.rec_sum_once
import com.skohscripts.kairos.ui.generated.resources.rec_sum_until
import com.skohscripts.kairos.ui.generated.resources.rec_sum_week
import com.skohscripts.kairos.ui.generated.resources.rec_sum_weekday_item
import com.skohscripts.kairos.ui.generated.resources.rec_sum_weeks
import com.skohscripts.kairos.ui.generated.resources.rec_sum_workday
import com.skohscripts.kairos.ui.generated.resources.rec_sum_workdays
import com.skohscripts.kairos.ui.generated.resources.rec_sum_year
import com.skohscripts.kairos.ui.generated.resources.rec_sum_years
import com.skohscripts.kairos.ui.generated.resources.rec_trigger
import com.skohscripts.kairos.ui.generated.resources.rec_trigger_date
import com.skohscripts.kairos.ui.generated.resources.rec_trigger_done
import com.skohscripts.kairos.ui.generated.resources.rec_unit_days
import com.skohscripts.kairos.ui.generated.resources.rec_unit_months
import com.skohscripts.kairos.ui.generated.resources.rec_unit_weeks
import com.skohscripts.kairos.ui.generated.resources.rec_unit_years
import com.skohscripts.kairos.ui.generated.resources.rec_workdays_only
import com.skohscripts.kairos.ui.settings.SwitchRow
import com.skohscripts.kairos.ui.theme.KairosFilterChip
import com.skohscripts.kairos.ui.theme.KairosTextButton
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/*
 * Éditeur des récurrences (docs/spec/recurrence-personnalisee.md § Interface) : le menu « Récurrence » de la fiche d'une tâche
 * et du dialogue d'un créneau, sa ligne « Personnaliser… », le dialogue « Récurrence personnalisée » et le résumé d'une règle.
 */

/**
 * Champ « Récurrence », le même pour les tâches et les créneaux : [text] est la règle choisie ([recurrenceFieldText]) ; le menu
 * propose les entrées de [RecurrencePreset], libellées d'après la date de départ [start], puis « Personnaliser… » ([onCustom]).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RecurrenceMenuField(
    text: String,
    label: String,
    start: LocalDate,
    onPick: (RecurrencePreset) -> Unit,
    onCustom: () -> Unit,
    modifier: Modifier = Modifier,
    fieldModifier: Modifier = Modifier.fillMaxWidth(),
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }, modifier = modifier) {
        OutlinedTextField(
            value = text,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = fieldModifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            RecurrencePreset.entries.forEach { preset ->
                DropdownMenuItem(
                    text = { Text(recurrenceMenuLabel(preset, start)) },
                    onClick = { onPick(preset); expanded = false },
                    modifier = Modifier.testTag("recurrence-preset-${preset.name}"),
                )
            }
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.rec_custom_item)) },
                onClick = { expanded = false; onCustom() },
                modifier = Modifier.testTag("recurrence-custom"),
            )
        }
    }
}

/** Libellé d'une entrée du menu pour la date de départ [start] : « Chaque semaine (le mardi) », « Chaque année (le 14 mars) ». */
@Composable
internal fun recurrenceMenuLabel(preset: RecurrencePreset, start: LocalDate): String {
    val language = uiLanguage()
    return when (preset) {
        RecurrencePreset.NONE -> stringResource(Res.string.rec_menu_none)
        RecurrencePreset.DAILY -> stringResource(Res.string.rec_menu_daily)
        RecurrencePreset.WORKDAYS -> stringResource(Res.string.rec_menu_workdays)
        RecurrencePreset.WEEKLY -> stringResource(Res.string.rec_menu_weekly, Dates.weekdayName(start, language))
        RecurrencePreset.MONTHLY -> stringResource(Res.string.rec_menu_monthly, Dates.dayOfMonth(start, language))
        RecurrencePreset.YEARLY -> stringResource(Res.string.rec_menu_yearly, Dates.dayMonthLong(start, language))
    }
}

/**
 * Texte du champ « Récurrence » : le libellé de l'entrée [preset] quand la règle en est une pour sa date de départ [start], sinon
 * le résumé de [rule] avec une majuscule (séries d'avant la 4.8 que le menu ne propose plus, règles personnalisées).
 */
@Composable
internal fun recurrenceFieldText(preset: RecurrencePreset?, rule: RepeatRule?, forTask: Boolean, start: LocalDate, today: LocalDate): String =
    when {
        preset != null -> recurrenceMenuLabel(preset, start)
        rule != null -> recurrenceSummary(rule, forTask, today).capitalized()
        else -> recurrenceMenuLabel(RecurrencePreset.NONE, start)
    }

/**
 * Résumé d'une règle, en minuscules : « toutes les 2 semaines, le mardi et le vendredi, jusqu’au
 * 30 juin 2027 ». [forTask] : dit le déclencheur quand il diffère de celui du menu (un créneau est toujours à date fixe, il ne
 * le dit pas).
 */
@Composable
internal fun recurrenceSummary(rule: RepeatRule, forTask: Boolean, today: LocalDate): String {
    val language = uiLanguage()
    val n = rule.interval
    fun every(one: StringResource, many: StringResource) = if (n == 1) one to null else many to n
    val (base, arg) = when (rule.unit) {
        RepeatUnit.DAYS -> if (rule.workdaysOnly) every(Res.string.rec_sum_workday, Res.string.rec_sum_workdays) else every(Res.string.rec_sum_day, Res.string.rec_sum_days)
        RepeatUnit.WEEKS -> every(Res.string.rec_sum_week, Res.string.rec_sum_weeks)
        RepeatUnit.MONTHS -> every(Res.string.rec_sum_month, Res.string.rec_sum_months)
        RepeatUnit.YEARS -> every(Res.string.rec_sum_year, Res.string.rec_sum_years)
    }
    val parts = mutableListOf(if (arg == null) stringResource(base) else stringResource(base, arg))
    when (rule.unit) {
        RepeatUnit.DAYS -> Unit
        RepeatUnit.WEEKS -> parts += stringResource(Res.string.rec_sum_on_weekdays, weekdayList(rule.weekdays.sorted(), language))
        RepeatUnit.MONTHS, RepeatUnit.YEARS -> {
            parts += anchorText(rule, language)
            if (!rule.byRank && rule.moveBack) parts += stringResource(Res.string.rec_sum_move_back)
        }
    }
    // Le déclencheur n'est dit que s'il diffère de celui du menu pour l'unité : jours et semaines « une fois faite », mois et ans
    // « à date fixe » (« Chaque mois, le 15, une fois celle-ci faite » ne se confond pas avec « Chaque mois (le 15) »).
    if (forTask) {
        val menuFixed = rule.unit == RepeatUnit.MONTHS || rule.unit == RepeatUnit.YEARS
        if (rule.trigger == RepeatTrigger.FIXED_DATE && !menuFixed) parts += stringResource(Res.string.rec_sum_fixed)
        if (rule.trigger == RepeatTrigger.AFTER_DONE && menuFixed) parts += stringResource(Res.string.rec_sum_after_done)
    }
    rule.until?.let { parts += stringResource(Res.string.rec_sum_until, Dates.short(it, language, today)) }
    rule.count?.let { parts += if (it == 1) stringResource(Res.string.rec_sum_once) else stringResource(Res.string.rec_sum_count, it) }
    return parts.joinToString(", ")
}

/** « le mardi et le vendredi » : chaque jour par sa formule, le dernier relié par « et ». */
@Composable
private fun weekdayList(days: List<Int>, language: String): String {
    val items = days.map { stringResource(Res.string.rec_sum_weekday_item, Dates.weekdayName(it, language)) }
    return if (items.size <= 1) items.joinToString() else stringResource(Res.string.rec_sum_list_end, items.dropLast(1).joinToString(", "), items.last())
}

/** Le jour d'une règle mensuelle ou annuelle : « le 15 », « le 3e mardi », « le 14 mars », « le 2e dimanche, en mai ». */
@Composable
private fun anchorText(rule: RepeatRule, language: String): String {
    val rank = stringResource(rankLabel(rule.rank))
    val weekday = Dates.weekdayName(rule.rankWeekday, language)
    return when {
        rule.unit == RepeatUnit.MONTHS && rule.byRank -> stringResource(Res.string.rec_by_rank, rank, weekday)
        rule.unit == RepeatUnit.MONTHS -> stringResource(Res.string.rec_by_day, Dates.dayOfMonth(LocalDate(2028, 1, rule.dayOfMonth), language))
        rule.byRank -> stringResource(Res.string.rec_by_rank_month, rank, weekday, Dates.monthName(rule.month, language))
        else -> stringResource(Res.string.rec_by_date, Dates.dayMonthLong(yearlyDate(rule), language))
    }
}

/** La date d'une règle annuelle « le N », dans une année bissextile (le 29 février se montre), bornée à la fin du mois. */
private fun yearlyDate(rule: RepeatRule): LocalDate {
    val first = LocalDate(2028, rule.month, 1)
    val last = first.plus(DatePeriod(months = 1)).minus(DatePeriod(days = 1))
    return LocalDate(2028, rule.month, minOf(rule.dayOfMonth, last.day))
}

private fun String.capitalized() = replaceFirstChar { it.titlecase() }

/**
 * Dialogue « Récurrence personnalisée » : tous les N jours, semaines, mois ou ans, les choix de l'unité, « La suivante apparaît »
 * ([forTask] seulement : un créneau est toujours à date fixe), « Se termine » et le résumé. [start] donne les ancres proposées
 * (jour de la semaine, du mois, rang, mois) ; [onConfirm] reçoit la règle sans date de départ (le dépôt pose celle de l'échéance).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CustomRecurrenceDialog(
    initial: RepeatRule,
    start: LocalDate,
    forTask: Boolean,
    today: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (RepeatRule) -> Unit,
) {
    val language = uiLanguage()
    val dayFirst = UiLanguage.dayFirst(language)
    var rule by remember { mutableStateOf(initial.anchoredAt(start).let { if (forTask) it else it.copy(trigger = RepeatTrigger.FIXED_DATE) }) }
    var interval by remember { mutableStateOf(rule.interval.toString()) }
    var endMode by remember { mutableStateOf(if (rule.count != null) END_COUNT else if (rule.until != null) END_DATE else END_NEVER) }
    var until by remember { mutableStateOf(rule.until?.toString().orEmpty()) }
    var count by remember { mutableStateOf((rule.count ?: DEFAULT_COUNT).toString()) }
    val parsedInterval = interval.toIntOrNull()?.takeIf { it in 1..RepeatRule.MAX_INTERVAL }
    val parsedUntil = Dates.parseDate(until, dayFirst)
    val parsedCount = count.toIntOrNull()?.takeIf { it in 1..RepeatRule.MAX_COUNT }
    val result: RepeatRule? = parsedInterval?.let { n ->
        when (endMode) {
            END_DATE -> parsedUntil?.let { rule.copy(until = it, count = null) }
            END_COUNT -> parsedCount?.let { rule.copy(count = it, until = null) }
            else -> rule.copy(until = null, count = null)
        }?.copy(interval = n, start = null)?.normalized(start)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.rec_custom_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                    OutlinedTextField(
                        interval,
                        { value -> interval = value.filter(Char::isDigit).take(2) },
                        label = { Text(stringResource(Res.string.rec_every)) },
                        isError = parsedInterval == null,
                        supportingText = if (parsedInterval == null) ({ Text(stringResource(Res.string.rec_interval_invalid)) }) else null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("recurrence-interval"),
                    )
                    UnitField(rule.unit, Modifier.weight(1f)) { rule = rule.copy(unit = it).anchoredAt(start) }
                }
                when (rule.unit) {
                    RepeatUnit.DAYS -> SwitchRow(rule.workdaysOnly, stringResource(Res.string.rec_workdays_only)) { rule = rule.copy(workdaysOnly = it) }
                    RepeatUnit.WEEKS -> {
                        Text(stringResource(Res.string.rec_on_weekdays), style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            for (day in 0..6) {
                                val on = day in rule.weekdays
                                val name = Dates.weekdayName(day, language)
                                KairosFilterChip(
                                    selected = on,
                                    // Au moins un jour : la dernière puce ne se désélectionne pas.
                                    onClick = { if (!on || rule.weekdays.size > 1) rule = rule.copy(weekdays = if (on) rule.weekdays - day else rule.weekdays + day) },
                                    label = { Text(Dates.weekdayAbbrev(day, language)) },
                                    modifier = Modifier.semantics { contentDescription = name }.testTag("recurrence-day-$day"),
                                )
                            }
                        }
                    }
                    RepeatUnit.MONTHS, RepeatUnit.YEARS -> {
                        Column(Modifier.selectableGroup()) {
                            RadioLine(!rule.byRank, anchorText(rule.copy(byRank = false), language).capitalized()) { rule = rule.copy(byRank = false) }
                            RadioLine(rule.byRank, anchorText(rule.copy(byRank = true), language).capitalized()) { rule = rule.copy(byRank = true) }
                        }
                        if (!rule.byRank) SwitchRow(rule.moveBack, stringResource(Res.string.rec_move_back)) { rule = rule.copy(moveBack = it) }
                    }
                }
                if (forTask) {
                    Text(stringResource(Res.string.rec_trigger), style = MaterialTheme.typography.labelLarge)
                    Column(Modifier.selectableGroup()) {
                        RadioLine(rule.trigger == RepeatTrigger.AFTER_DONE, stringResource(Res.string.rec_trigger_done)) { rule = rule.copy(trigger = RepeatTrigger.AFTER_DONE) }
                        RadioLine(rule.trigger == RepeatTrigger.FIXED_DATE, stringResource(Res.string.rec_trigger_date)) { rule = rule.copy(trigger = RepeatTrigger.FIXED_DATE) }
                    }
                }
                Text(stringResource(Res.string.rec_ends), style = MaterialTheme.typography.labelLarge)
                Column(Modifier.selectableGroup()) {
                    RadioLine(endMode == END_NEVER, stringResource(Res.string.rec_ends_never)) { endMode = END_NEVER }
                    RadioLine(endMode == END_DATE, stringResource(Res.string.rec_ends_on)) {
                        endMode = END_DATE
                        if (until.isBlank()) until = start.plus(DatePeriod(months = 6)).toString()
                    }
                    RadioLine(endMode == END_COUNT, stringResource(Res.string.rec_ends_after)) { endMode = END_COUNT }
                }
                if (endMode == END_DATE) {
                    DateField(until, { until = it }, Res.string.rec_ends_date, parsedUntil == null, start, shortcuts = false)
                }
                if (endMode == END_COUNT) {
                    OutlinedTextField(
                        count,
                        { value -> count = value.filter(Char::isDigit).take(3) },
                        label = { Text(stringResource(Res.string.rec_ends_count)) },
                        isError = parsedCount == null,
                        supportingText = if (parsedCount == null) ({ Text(stringResource(Res.string.rec_count_invalid)) }) else null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (result != null) {
                    Text(
                        recurrenceSummary(result, forTask, today).capitalized(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("recurrence-summary"),
                    )
                }
            }
        },
        confirmButton = {
            KairosTextButton(enabled = result != null, onClick = { result?.let(onConfirm) }, modifier = Modifier.testTag("recurrence-ok")) {
                Text(stringResource(Res.string.action_ok))
            }
        },
        dismissButton = { KairosTextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
    )
}

/** Unité de la règle : menu déroulant (quatre segments ne tiennent pas à 360 dp dans toutes les langues). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UnitField(value: RepeatUnit, modifier: Modifier, onChange: (RepeatUnit) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }, modifier = modifier) {
        OutlinedTextField(
            value = stringResource(unitLabel(value)),
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).testTag("recurrence-unit"),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            RepeatUnit.entries.forEach { u ->
                DropdownMenuItem(text = { Text(stringResource(unitLabel(u))) }, onClick = { onChange(u); expanded = false })
            }
        }
    }
}

private fun unitLabel(u: RepeatUnit) = when (u) {
    RepeatUnit.DAYS -> Res.string.rec_unit_days
    RepeatUnit.WEEKS -> Res.string.rec_unit_weeks
    RepeatUnit.MONTHS -> Res.string.rec_unit_months
    RepeatUnit.YEARS -> Res.string.rec_unit_years
}

/** Bouton radio dont toute la ligne est cliquable (48 dp, lu comme un seul contrôle). */
@Composable
private fun RadioLine(selected: Boolean, label: String, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).selectable(selected = selected, onClick = onClick, role = Role.RadioButton),
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}

private const val END_NEVER = 0
private const val END_DATE = 1
private const val END_COUNT = 2
private const val DEFAULT_COUNT = 10
