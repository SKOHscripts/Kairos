package com.skohscripts.kairos.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.skohscripts.kairos.core.calendar.ImportedCalendars
import com.skohscripts.kairos.core.calendar.SkipReason
import com.skohscripts.kairos.core.connections.ConnectionError
import com.skohscripts.kairos.core.connections.ConnectionKind
import com.skohscripts.kairos.core.connections.SyncInterval
import com.skohscripts.kairos.core.connections.TaskConnection
import com.skohscripts.kairos.core.connections.TaskConnectionRole
import com.skohscripts.kairos.core.model.BlockSource
import com.skohscripts.kairos.ui.app.AppServices
import com.skohscripts.kairos.ui.app.CalDavAccount
import com.skohscripts.kairos.ui.app.CalDavCalendar
import com.skohscripts.kairos.ui.app.CalDavClient
import com.skohscripts.kairos.ui.app.CalDavPreview
import com.skohscripts.kairos.ui.app.CalDavSignIn
import com.skohscripts.kairos.ui.app.IcsConfirmation
import com.skohscripts.kairos.ui.app.IcsPreviewResult
import com.skohscripts.kairos.ui.app.InboxPreview
import com.skohscripts.kairos.ui.app.LocalMessages
import com.skohscripts.kairos.ui.app.MirrorResult
import com.skohscripts.kairos.ui.app.MirrorTarget
import com.skohscripts.kairos.ui.app.SavedCalDavAccount
import com.skohscripts.kairos.ui.app.SecretLevel
import com.skohscripts.kairos.ui.app.TaskListsResult
import com.skohscripts.kairos.ui.app.offlineHelp
import com.skohscripts.kairos.ui.app.uiLanguage
import com.skohscripts.kairos.ui.day.Dates
import com.skohscripts.kairos.ui.day.LabeledCheckbox
import com.skohscripts.kairos.ui.day.verticalScrollWithThumb
import com.skohscripts.kairos.ui.generated.resources.*
import com.skohscripts.kairos.ui.icons.KairosIcons
import com.skohscripts.kairos.ui.theme.KairosOutlinedButton
import com.skohscripts.kairos.ui.theme.KairosSpacing
import com.skohscripts.kairos.ui.theme.KairosTextButton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

/** [browser] : le web, où `OFFLINE` couvre aussi un serveur qui n'autorise pas les pages web (docs/spec/connexions-en-ligne.md § Web). */
internal fun connectionErrorText(error: ConnectionError, browser: Boolean = false): StringResource = when (error) {
    ConnectionError.OFFLINE -> if (browser) Res.string.online_error_browser else Res.string.online_error_offline
    ConnectionError.TLS -> Res.string.online_error_tls
    ConnectionError.AUTH -> Res.string.online_error_auth
    ConnectionError.REAUTH -> Res.string.online_error_reauth
    ConnectionError.GONE -> Res.string.online_error_gone
    ConnectionError.NOT_CALENDAR -> Res.string.online_error_calendar
    ConnectionError.TRUNCATED -> Res.string.online_error_truncated
    ConnectionError.TOO_BIG -> Res.string.online_error_big
    ConnectionError.UNAVAILABLE -> Res.string.online_error_unavailable
    ConnectionError.REDIRECT_HOST -> Res.string.online_error_redirect
    ConnectionError.INSECURE_REDIRECT -> Res.string.online_error_downgrade
    ConnectionError.NO_SECRET -> Res.string.online_error_secret
    ConnectionError.UNSUPPORTED -> Res.string.online_error_unsupported
}

private fun intervalText(interval: SyncInterval): StringResource = when (interval) {
    SyncInterval.MANUAL -> Res.string.online_manual
    SyncInterval.ON_OPEN -> Res.string.online_on_open
    SyncInterval.HOURLY -> Res.string.online_hourly
    SyncInterval.SIX_HOURS -> Res.string.online_six_hours
    SyncInterval.DAILY -> Res.string.online_daily
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OnlineConnectionsCard(services: AppServices) {
    val online = services.online ?: return
    val connections by online.connections.collectAsState()
    val taskConnections by online.taskConnections.collectAsState()
    val snapshot by services.repository.snapshot.collectAsState()
    val scope = rememberCoroutineScope()
    val messages = LocalMessages.current
    val language = uiLanguage()
    var menu by remember { mutableStateOf(false) }
    var phase by rememberSaveable { mutableStateOf("") }
    var link by rememberSaveable { mutableStateOf("") }
    var replacing by rememberSaveable { mutableStateOf<Long?>(null) }
    var removing by rememberSaveable { mutableStateOf<Long?>(null) }
    var insecure by rememberSaveable { mutableStateOf(false) }
    var redirect by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmationKind by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmationHost by rememberSaveable { mutableStateOf("") }
    var failure by rememberSaveable { mutableStateOf<String?>(null) }
    var failureHost by rememberSaveable { mutableStateOf("") }
    var name by rememberSaveable { mutableStateOf("") }
    var hideTitles by rememberSaveable { mutableStateOf(false) }
    var holidays by rememberSaveable { mutableStateOf(false) }
    var preview by remember { mutableStateOf<IcsPreviewResult.Ready?>(null) }
    var busy by remember { mutableStateOf(false) }
    // CalDAV (docs/spec/connexions-en-ligne.md § CalDAV) : le mot de passe et les adresses des calendriers ne sont jamais dans l'état
    // sauvegardé (`remember`, pas `rememberSaveable`) ; après une rotation, le parcours reprend à la saisie.
    var server by rememberSaveable { mutableStateOf("") }
    var user by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var davHost by remember { mutableStateOf("") }
    var davCalendars by remember { mutableStateOf<List<CalDavCalendar>>(emptyList()) }
    var davChecked by remember { mutableStateOf<Set<String>>(emptySet()) }
    var davPreviews by remember { mutableStateOf<List<CalDavPreview>>(emptyList()) }
    // Calendriers CalDAV dont les journées entières comptent comme fériés (docs/spec/jours-feries.md § Voie B), par adresse.
    var davHolidays by remember { mutableStateOf<Set<String>>(emptySet()) }
    var passwordFor by rememberSaveable { mutableStateOf<Long?>(null) }
    var failureCaldav by rememberSaveable { mutableStateOf(false) }
    var failureDetail by rememberSaveable { mutableStateOf<String?>(null) }
    // Boîte de réception de tâches (docs/spec/taches-caldav.md) : comme pour CalDAV, ni mot de passe ni adresse de liste dans l'état
    // sauvegardé. [savedKey] : le compte déjà enregistré choisi ; nul, un autre compte, saisi.
    var savedAccounts by remember { mutableStateOf<List<SavedCalDavAccount>>(emptyList()) }
    var savedKey by remember { mutableStateOf<String?>(null) }
    var taskLists by remember { mutableStateOf<TaskListsResult.Found?>(null) }
    var taskList by remember { mutableStateOf<String?>(null) }
    var inboxPreview by remember { mutableStateOf<InboxPreview?>(null) }
    var takeExisting by rememberSaveable { mutableStateOf(true) }
    var removingTask by rememberSaveable { mutableStateOf<Long?>(null) }
    var passwordForTask by rememberSaveable { mutableStateOf<Long?>(null) }
    var failureInbox by rememberSaveable { mutableStateOf(false) }
    // Miroir de tâches (docs/spec/caldav-task-mirror.md) : [taskList] nul, Kairos crée sa liste (le choix par défaut, R3).
    // [mirrorRefusal] : pourquoi la liste choisie est refusée (R4, R5, R18) ; [removalError] : pourquoi le retrait n'a pas eu lieu.
    var mirrorDescriptions by rememberSaveable { mutableStateOf(false) }
    var mirrorRefusal by remember { mutableStateOf<String?>(null) }
    var deleteList by rememberSaveable { mutableStateOf(false) }
    var removalError by remember { mutableStateOf<String?>(null) }
    fun signIn(): CalDavSignIn = savedKey?.let { CalDavSignIn.Saved(it) } ?: CalDavSignIn.Typed(CalDavAccount(server.trim(), user.trim(), password))
    fun close() {
        phase = ""
        preview = null
        link = ""
        replacing = null
        confirmationKind = null
        password = ""
        davCalendars = emptyList()
        davChecked = emptySet()
        davPreviews = emptyList()
        davHolidays = emptySet()
        passwordFor = null
        savedAccounts = emptyList()
        savedKey = null
        taskLists = null
        taskList = null
        inboxPreview = null
        passwordForTask = null
        mirrorRefusal = null
    }
    fun action(block: suspend () -> Unit) {
        if (busy) return
        busy = true
        scope.launch {
            try {
                block()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                messages(getString(Res.string.file_error))
            } finally {
                busy = false
            }
        }
    }
    fun readLink() = action {
        val result = online.previewIcs(link, insecure, redirect)
        when (result) {
            is IcsPreviewResult.Ready -> {
                preview = result
                if (phase != "preview") {
                    val source = snapshot.calendarSources.firstOrNull { it.id == replacing }
                    name = source?.name ?: result.name
                    hideTitles = source?.hideTitles ?: ImportedCalendars.named(snapshot, name)?.hideTitles ?: false
                    holidays = source?.countsAsHolidays ?: ImportedCalendars.named(snapshot, name)?.countsAsHolidays ?: false
                }
                phase = "preview"
                confirmationKind = null
            }
            is IcsPreviewResult.NeedsConfirmation -> {
                confirmationKind = result.kind.name
                confirmationHost = result.host
            }
            is IcsPreviewResult.Failed -> {
                failure = result.error.name
                failureHost = result.host.orEmpty()
                failureCaldav = false
                failureDetail = null
                phase = "link"
            }
        }
    }
    // Rebuild the transient plan after rotation; the editable fields remain saved.
    LaunchedEffect(phase) {
        if (phase == "preview" && preview == null && !busy) readLink()
        if ((phase == "caldav-pick" && davCalendars.isEmpty()) || (phase == "caldav-preview" && davPreviews.isEmpty())) phase = "caldav-login"
        if (phase == "caldav-password" && passwordFor == null) phase = ""
        if ((phase == "inbox-pick" && taskLists == null) || (phase == "inbox-preview" && inboxPreview == null)) phase = "inbox-login"
        if (phase == "inbox-password" && passwordForTask == null) phase = ""
        if (phase == "mirror-pick" && taskLists == null) phase = "mirror-login"
    }
    fun connectCalDav() = action {
        when (val result = online.discoverCalDav(CalDavAccount(server.trim(), user.trim(), password))) {
            is CalDavClient.Discovery.Found -> {
                davHost = result.host
                davCalendars = result.calendars
                davChecked = emptySet()
                phase = "caldav-pick"
            }
            is CalDavClient.Discovery.Failed -> {
                failure = result.error.name
                failureHost = result.host.orEmpty()
                failureCaldav = true
                failureInbox = false
                failureDetail = result.detail
            }
        }
    }
    fun connectInbox() = action {
        when (val result = online.discoverTaskLists(signIn())) {
            is TaskListsResult.Found -> {
                taskLists = result
                taskList = null
                phase = "inbox-pick"
            }
            is TaskListsResult.Failed -> {
                failure = result.error.name
                failureHost = result.host.orEmpty()
                failureCaldav = true
                failureInbox = true
                failureDetail = result.detail
            }
        }
    }
    fun connectMirror() = action {
        when (val result = online.discoverMirrorLists(signIn())) {
            is TaskListsResult.Found -> {
                taskLists = result
                taskList = null
                mirrorRefusal = null
                phase = "mirror-pick"
            }
            is TaskListsResult.Failed -> {
                failure = result.error.name
                failureHost = result.host.orEmpty()
                failureCaldav = true
                failureInbox = false
                failureDetail = result.detail
            }
        }
    }
    // Ce qu'une publication a donné, lu sur la ligne du miroir : son erreur, les tâches refusées (R19), ou « Tâches publiées. »
    suspend fun mirrorOutcome(id: Long): String {
        val row = online.taskConnections.value.firstOrNull { it.id == id }
        val error = row?.lastError
        return when {
            row == null -> getString(Res.string.file_error)
            error == ConnectionError.GONE -> getString(Res.string.online_mirror_gone, row.name)
            error != null -> getString(connectionErrorText(error))
            row.refused == 1 -> getString(Res.string.online_mirror_refused_one)
            row.refused > 1 -> getString(Res.string.online_mirror_refused_many, row.refused)
            else -> getString(Res.string.online_mirror_done)
        }
    }
    SettingsCard(spacing = KairosSpacing.m) {
        SettingsCardHeader(KairosIcons.Sync, stringResource(Res.string.online_title), stringResource(Res.string.online_body))
        // Hors du fil d'interface : le premier accès au magasin de secrets peut lancer un processus du système (bureau).
        val secretLevel by produceState<SecretLevel?>(null, online) { value = withContext(Dispatchers.Default) { online.secretLevel } }
        if (secretLevel == SecretLevel.FILE) Text(stringResource(Res.string.online_file_secrets), style = MaterialTheme.typography.bodyMedium)
        fun addIcs() {
            menu = false
            replacing = null
            link = ""
            insecure = false
            redirect = null
            phase = if (connections.isEmpty()) "activation" else "link"
        }
        Box {
            // Navigateur : lien ICS seulement (spec § Web), le bouton l'ouvre sans menu.
            KairosOutlinedButton(enabled = !busy, onClick = { if (online.browser) addIcs() else menu = true }) { Text(stringResource(Res.string.online_add_connection)) }
            if (!online.browser) DropdownMenu(menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(text = { Text(stringResource(Res.string.online_ics)) }, onClick = ::addIcs)
                DropdownMenuItem(text = { Text(stringResource(Res.string.online_caldav)) }, onClick = {
                    menu = false
                    password = ""
                    phase = if (connections.isEmpty()) "caldav-activation" else "caldav-login"
                })
                DropdownMenuItem(text = { Text(stringResource(Res.string.online_inbox)) }, onClick = {
                    menu = false
                    password = ""
                    takeExisting = true
                    // À chaque ajout, pas seulement au premier : le texte dit ce que cette connexion-là lira (taches-caldav.md R2).
                    phase = "inbox-activation"
                })
                DropdownMenuItem(text = { Text(stringResource(Res.string.online_mirror)) }, onClick = {
                    menu = false
                    password = ""
                    mirrorDescriptions = false
                    // À chaque ajout : le texte dit ce qui quittera l'appareil, et vers où (caldav-task-mirror.md R1).
                    phase = "mirror-activation"
                })
            }
        }
        connections.forEach { connection ->
            val source = snapshot.calendarSources.firstOrNull { it.id == connection.sourceId } ?: return@forEach
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(source.name, style = MaterialTheme.typography.titleMedium)
                val synced = connection.lastSyncAt?.toLocalDateTime(TimeZone.currentSystemDefault())
                Text(
                    if (synced == null) stringResource(Res.string.online_never_synced, connection.host.orEmpty())
                    else stringResource(Res.string.online_synced, connection.host.orEmpty(), Dates.short(synced.date, language), Dates.time(synced, language)),
                    style = MaterialTheme.typography.bodyMedium,
                )
                connection.lastError?.let { error ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(KairosIcons.Warning, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Column {
                            val text = if (connection.kind == ConnectionKind.CALDAV && error == ConnectionError.UNSUPPORTED) Res.string.online_caldav_unsupported else connectionErrorText(error, online.browser)
                            Text(stringResource(text), style = MaterialTheme.typography.bodyMedium)
                            if (error == ConnectionError.OFFLINE && synced != null) Text(stringResource(Res.string.online_events_date, Dates.short(synced.date, language)), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                SwitchRow(connection.syncEnabled, stringResource(Res.string.online_sync)) {
                    action { online.setSyncEnabled(source.id, it) }
                }
                var frequencyMenu by remember(connection.sourceId) { mutableStateOf(false) }
                Box {
                    KairosTextButton(enabled = !busy, onClick = { frequencyMenu = true }) { Text(stringResource(intervalText(connection.interval))) }
                    DropdownMenu(frequencyMenu, onDismissRequest = { frequencyMenu = false }) {
                        SyncInterval.entries.forEach { interval ->
                            DropdownMenuItem(text = { Text(stringResource(intervalText(interval))) }, onClick = {
                                frequencyMenu = false
                                action { online.setInterval(source.id, interval) }
                            })
                        }
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KairosTextButton(enabled = !busy, onClick = { action {
                        online.syncNow(source.id)
                        val error = online.connections.value.firstOrNull { it.sourceId == source.id }?.lastError
                        messages(getString(error?.let { connectionErrorText(it, online.browser) } ?: Res.string.online_sync_done))
                    } }) { Text(stringResource(Res.string.online_sync_now)) }
                    if (connection.kind == ConnectionKind.CALDAV && connection.lastError == ConnectionError.AUTH) {
                        KairosTextButton(enabled = !busy, onClick = {
                            passwordFor = source.id
                            password = ""
                            phase = "caldav-password"
                        }) { Text(stringResource(Res.string.online_caldav_change_password)) }
                    }
                    if (connection.kind == ConnectionKind.URL && (connection.lastError == ConnectionError.AUTH || connection.lastError == ConnectionError.GONE ||
                        connection.lastError == ConnectionError.NO_SECRET || connection.lastError == ConnectionError.REDIRECT_HOST)) {
                        KairosTextButton(enabled = !busy, onClick = {
                            replacing = source.id
                            link = ""
                            insecure = false
                            redirect = null
                            phase = "link"
                        }) { Text(stringResource(Res.string.online_replace)) }
                    }
                    KairosTextButton(enabled = !busy, onClick = { action { online.disconnect(source.id) } }) { Text(stringResource(Res.string.online_disconnect)) }
                    KairosTextButton(enabled = !busy, onClick = { removing = source.id }) { Text(stringResource(Res.string.calendars_remove)) }
                }
            }
        }
        taskConnections.forEach { connection ->
            TaskConnectionRow(
                connection, busy, language,
                onSyncEnabled = { action { online.setTaskSyncEnabled(connection.id, it) } },
                onInterval = { action { online.setTaskInterval(connection.id, it) } },
                onSync = { action {
                    online.syncTasksNow(connection.id)
                    if (connection.role == TaskConnectionRole.MIRROR) return@action messages(mirrorOutcome(connection.id))
                    val error = online.taskConnections.value.firstOrNull { it.id == connection.id }?.lastError
                    messages(getString(error?.let { connectionErrorText(it) } ?: Res.string.online_inbox_sync_done))
                } },
                onDescriptions = { action { online.setMirrorDescriptions(connection.id, it) } },
                onRecreate = { action {
                    when (val result = online.recreateMirrorList(connection.id)) {
                        is MirrorResult.Done -> messages(mirrorOutcome(connection.id))
                        is MirrorResult.Failed -> messages(getString(connectionErrorText(result.error)))
                        else -> messages(getString(Res.string.online_mirror_not_created))
                    }
                } },
                onPassword = {
                    passwordForTask = connection.id
                    password = ""
                    phase = "inbox-password"
                },
                onRemove = {
                    deleteList = false
                    removalError = null
                    removingTask = connection.id
                },
            )
        }
    }
    if (phase == "activation") AlertDialog(
        onDismissRequest = ::close,
        title = { Text(stringResource(Res.string.online_ics)) },
        text = { Text(stringResource(if (online.browser) Res.string.online_activation_web else Res.string.online_activation)) },
        confirmButton = { KairosTextButton(onClick = { phase = "link" }) { Text(stringResource(Res.string.online_activate)) } },
        dismissButton = { KairosTextButton(onClick = ::close) { Text(stringResource(Res.string.action_cancel)) } },
    )
    if (phase == "link") AlertDialog(
        onDismissRequest = { if (!busy) close() },
        title = { Text(stringResource(if (replacing == null) Res.string.online_ics else Res.string.online_replace)) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(link, { link = it; insecure = false; redirect = null }, label = { Text(stringResource(Res.string.online_link)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri), singleLine = true, enabled = !busy, modifier = Modifier.fillMaxWidth())
            Text(stringResource(if (online.browser) Res.string.online_link_help_web else Res.string.online_link_help), style = MaterialTheme.typography.bodyMedium)
        } },
        confirmButton = { KairosTextButton(enabled = !busy && link.isNotBlank(), onClick = { readLink() }) { Text(stringResource(Res.string.online_preview)) } },
        dismissButton = { KairosTextButton(enabled = !busy, onClick = ::close) { Text(stringResource(Res.string.action_cancel)) } },
    )
    confirmationKind?.let { kind -> AlertDialog(
        onDismissRequest = { confirmationKind = null },
        title = { Text(confirmationHost) },
        text = { Text(if (kind == IcsConfirmation.INSECURE_HTTP.name) stringResource(Res.string.online_insecure) else stringResource(Res.string.online_redirect, confirmationHost)) },
        confirmButton = { KairosTextButton(enabled = !busy, onClick = {
            if (kind == IcsConfirmation.INSECURE_HTTP.name) insecure = true else redirect = confirmationHost
            confirmationKind = null
            readLink()
        }) { Text(stringResource(if (kind == IcsConfirmation.INSECURE_HTTP.name) Res.string.online_use_anyway else Res.string.online_follow)) } },
        dismissButton = { KairosTextButton(onClick = { confirmationKind = null }) { Text(stringResource(Res.string.action_cancel)) } },
    ) }
    if (phase == "preview") preview?.let { ready ->
        val existing = ImportedCalendars.named(snapshot, name)
        val attaches = existing != null && connections.none { it.sourceId == existing.id }
        AlertDialog(
            onDismissRequest = { if (!busy) close() },
            title = { Text(stringResource(Res.string.online_preview)) },
            text = { Column(Modifier.verticalScrollWithThumb(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(ready.host, style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(name, { name = it.take(60) }, enabled = !busy && replacing == null, label = { Text(stringResource(Res.string.calendar_name)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (replacing == null) LabeledCheckbox(hideTitles, { hideTitles = it }, stringResource(Res.string.calendar_hide_titles))
                // Fériés d'un calendrier importé (docs/spec/jours-feries.md § Voie B) : seulement s'il a des journées entières.
                if (replacing == null && ready.plan.days.isNotEmpty()) LabeledCheckbox(holidays, { holidays = it }, stringResource(Res.string.calendar_holidays))
                val first = ready.plan.first
                val last = ready.plan.last
                Text(if (first == null || last == null) stringResource(Res.string.calendar_events_none) else stringResource(Res.string.calendar_events, ready.plan.events.size, Dates.short(first, language), Dates.short(last, language, first)), style = MaterialTheme.typography.bodyMedium)
                if (ready.plan.days.isNotEmpty()) Text(stringResource(Res.string.calendar_days, ready.plan.days.size), style = MaterialTheme.typography.bodyMedium)
                ready.plan.skipped.forEach { (reason, count) ->
                    val text = when (reason) {
                        SkipReason.FREE -> Res.string.calendar_skipped_free
                        SkipReason.CANCELLED -> Res.string.calendar_skipped_cancelled
                        SkipReason.PAST -> Res.string.calendar_skipped_past
                        SkipReason.BEYOND_HORIZON -> Res.string.calendar_skipped_beyond
                        SkipReason.UNSUPPORTED_RULE -> Res.string.calendar_skipped_rule
                        SkipReason.UNKNOWN_ZONE -> Res.string.calendar_skipped_zone
                        SkipReason.INVALID -> Res.string.calendar_skipped_invalid
                        SkipReason.TOO_MANY -> Res.string.calendar_skipped_too_many
                    }
                    Text(if (reason == SkipReason.UNKNOWN_ZONE) stringResource(text, count, ready.plan.unknownZones.joinToString(", ")) else stringResource(text, count), style = MaterialTheme.typography.bodyMedium)
                }
                if (replacing == null && (attaches || ready.existingWithoutConnection && name == ready.name)) Text(stringResource(Res.string.online_attach), style = MaterialTheme.typography.bodyMedium)
            } },
            confirmButton = { KairosTextButton(enabled = !busy && name.isNotBlank(), onClick = { action {
                val id = replacing
                if (id == null) {
                    if (online.addIcs(ready, name.trim(), hideTitles, holidays && ready.plan.days.isNotEmpty()) != null) close()
                } else {
                    when (val result = online.replaceIcsLink(id, link, insecure, redirect)) {
                        is IcsPreviewResult.Ready -> close()
                        is IcsPreviewResult.Failed -> { failure = result.error.name; failureHost = result.host.orEmpty() }
                        is IcsPreviewResult.NeedsConfirmation -> { confirmationKind = result.kind.name; confirmationHost = result.host }
                    }
                }
            } }) { Text(stringResource(if (replacing == null) Res.string.online_add else Res.string.online_replace)) } },
            dismissButton = { KairosTextButton(enabled = !busy, onClick = ::close) { Text(stringResource(Res.string.action_cancel)) } },
        )
    }
    if (phase == "caldav-activation") AlertDialog(
        onDismissRequest = ::close,
        title = { Text(stringResource(Res.string.online_caldav)) },
        text = { Text(stringResource(Res.string.online_caldav_activation)) },
        confirmButton = { KairosTextButton(onClick = { phase = "caldav-login" }) { Text(stringResource(Res.string.online_activate)) } },
        dismissButton = { KairosTextButton(onClick = ::close) { Text(stringResource(Res.string.action_cancel)) } },
    )
    if (phase == "caldav-login") AlertDialog(
        onDismissRequest = { if (!busy) close() },
        title = { Text(stringResource(Res.string.online_caldav)) },
        text = { Column(Modifier.verticalScrollWithThumb(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(server, { server = it }, label = { Text(stringResource(Res.string.online_caldav_server)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri), singleLine = true, enabled = !busy, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(user, { user = it }, label = { Text(stringResource(Res.string.online_caldav_user)) }, singleLine = true, enabled = !busy, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(password, { password = it }, label = { Text(stringResource(Res.string.online_caldav_password)) }, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), singleLine = true, enabled = !busy, modifier = Modifier.fillMaxWidth())
            Text(stringResource(Res.string.online_caldav_help), style = MaterialTheme.typography.bodyMedium)
        } },
        confirmButton = { KairosTextButton(enabled = !busy && server.isNotBlank() && user.isNotBlank() && password.isNotEmpty(), onClick = { connectCalDav() }) { Text(stringResource(Res.string.online_caldav_connect)) } },
        dismissButton = { KairosTextButton(enabled = !busy, onClick = ::close) { Text(stringResource(Res.string.action_cancel)) } },
    )
    if (phase == "caldav-pick") AlertDialog(
        onDismissRequest = { if (!busy) close() },
        title = { Text(stringResource(Res.string.online_caldav_pick)) },
        text = { Column(Modifier.verticalScrollWithThumb(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(davHost, style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(Res.string.online_caldav_pick_help), style = MaterialTheme.typography.bodyMedium)
            davCalendars.forEach { calendar ->
                LabeledCheckbox(calendar.url in davChecked, { checked -> davChecked = if (checked) davChecked + calendar.url else davChecked - calendar.url }, calendar.name)
            }
            LabeledCheckbox(hideTitles, { hideTitles = it }, stringResource(Res.string.calendar_hide_titles))
        } },
        confirmButton = { KairosTextButton(enabled = !busy && davChecked.isNotEmpty(), onClick = { action {
            davPreviews = online.previewCalDav(CalDavAccount(server.trim(), user.trim(), password), davHost, davCalendars.filter { it.url in davChecked })
            phase = "caldav-preview"
        } }) { Text(stringResource(Res.string.online_preview)) } },
        dismissButton = { KairosTextButton(enabled = !busy, onClick = ::close) { Text(stringResource(Res.string.action_cancel)) } },
    )
    if (phase == "caldav-preview") AlertDialog(
        onDismissRequest = { if (!busy) close() },
        title = { Text(stringResource(Res.string.online_preview)) },
        text = { Column(Modifier.verticalScrollWithThumb(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(davHost, style = MaterialTheme.typography.bodyMedium)
            davPreviews.forEach { item ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(item.calendar.name, style = MaterialTheme.typography.titleSmall)
                    val plan = item.plan
                    val error = item.error
                    when {
                        plan != null -> {
                            val first = plan.first
                            val last = plan.last
                            Text(if (first == null || last == null) stringResource(Res.string.calendar_events_none) else stringResource(Res.string.calendar_events, plan.events.size, Dates.short(first, language), Dates.short(last, language, first)), style = MaterialTheme.typography.bodyMedium)
                            if (plan.days.isNotEmpty()) {
                                Text(stringResource(Res.string.calendar_days, plan.days.size), style = MaterialTheme.typography.bodyMedium)
                                val url = item.calendar.url
                                LabeledCheckbox(url in davHolidays, { davHolidays = if (it) davHolidays + url else davHolidays - url }, stringResource(Res.string.calendar_holidays))
                            }
                        }
                        error != null -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(KairosIcons.Warning, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Column {
                                Text(stringResource(if (error == ConnectionError.UNSUPPORTED) Res.string.online_caldav_unsupported else connectionErrorText(error)), style = MaterialTheme.typography.bodyMedium)
                                offlineHelp(error, services.networkAccess)?.let { help ->
                                    Text(stringResource(help), style = MaterialTheme.typography.bodyMedium)
                                    KairosTextButton(onClick = { services.networkAccess?.openSettings() }) { Text(stringResource(Res.string.online_network_settings)) }
                                }
                                item.detail?.let { Text(stringResource(Res.string.online_error_detail, it), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                            }
                        }
                    }
                }
            }
        } },
        confirmButton = { KairosTextButton(enabled = !busy && davPreviews.any { it.plan != null }, onClick = { action {
            online.addCalDav(CalDavAccount(server.trim(), user.trim(), password), davHost, davPreviews, hideTitles, davHolidays.filterTo(HashSet()) { url -> davPreviews.any { it.calendar.url == url && it.plan?.days?.isNotEmpty() == true } })
            close()
            server = ""
            user = ""
        } }) { Text(stringResource(Res.string.online_add)) } },
        dismissButton = { KairosTextButton(enabled = !busy, onClick = ::close) { Text(stringResource(Res.string.action_cancel)) } },
    )
    if (phase == "inbox-activation") AlertDialog(
        onDismissRequest = { if (!busy) close() },
        title = { Text(stringResource(Res.string.online_inbox)) },
        text = { Text(stringResource(Res.string.online_inbox_activation)) },
        confirmButton = { KairosTextButton(enabled = !busy, onClick = { action {
            savedAccounts = online.savedCalDavAccounts()
            savedKey = savedAccounts.firstOrNull()?.key
            phase = "inbox-login"
        } }) { Text(stringResource(Res.string.online_activate)) } },
        dismissButton = { KairosTextButton(enabled = !busy, onClick = ::close) { Text(stringResource(Res.string.action_cancel)) } },
    )
    // Le compte se choisit de la même façon pour une boîte de réception et pour un miroir (caldav-task-mirror.md R3).
    if (phase == "inbox-login" || phase == "mirror-login") AlertDialog(
        onDismissRequest = { if (!busy) close() },
        title = { Text(stringResource(if (phase == "mirror-login") Res.string.online_mirror else Res.string.online_inbox)) },
        text = { Column(Modifier.verticalScrollWithThumb(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Un compte CalDAV déjà sur cet appareil se choisit sans retaper son mot de passe (taches-caldav.md R11).
            if (savedAccounts.isNotEmpty()) Column(Modifier.selectableGroup()) {
                savedAccounts.forEach { account -> RadioRow(savedKey == account.key, "${account.user} · ${account.host}", !busy) { savedKey = account.key } }
                RadioRow(savedKey == null, stringResource(Res.string.online_inbox_other_account), !busy) { savedKey = null }
            }
            if (savedKey == null) {
                OutlinedTextField(server, { server = it }, label = { Text(stringResource(Res.string.online_caldav_server)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri), singleLine = true, enabled = !busy, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(user, { user = it }, label = { Text(stringResource(Res.string.online_caldav_user)) }, singleLine = true, enabled = !busy, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(password, { password = it }, label = { Text(stringResource(Res.string.online_caldav_password)) }, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), singleLine = true, enabled = !busy, modifier = Modifier.fillMaxWidth())
                Text(stringResource(Res.string.online_caldav_help), style = MaterialTheme.typography.bodyMedium)
            }
        } },
        confirmButton = { KairosTextButton(enabled = !busy && (savedKey != null || (server.isNotBlank() && user.isNotBlank() && password.isNotEmpty())), onClick = { if (phase == "mirror-login") connectMirror() else connectInbox() }) { Text(stringResource(Res.string.online_caldav_connect)) } },
        dismissButton = { KairosTextButton(enabled = !busy, onClick = ::close) { Text(stringResource(Res.string.action_cancel)) } },
    )
    if (phase == "inbox-pick") taskLists?.let { found -> AlertDialog(
        onDismissRequest = { if (!busy) close() },
        title = { Text(stringResource(Res.string.online_inbox_pick)) },
        text = { Column(Modifier.verticalScrollWithThumb(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(found.host, style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(Res.string.online_inbox_pick_help), style = MaterialTheme.typography.bodyMedium)
            // Une liste seulement, aucune choisie d'avance (R12) ; celle qui est déjà une boîte de réception ne se reprend pas.
            Column(Modifier.selectableGroup()) {
                found.lists.forEach { list ->
                    val used = list.url in found.used
                    // La liste où Kairos publie ne se relit pas non plus : il y recevrait ses propres tâches (caldav-task-mirror.md R5).
                    val label = when {
                        list.url in found.mirrors -> stringResource(Res.string.online_mirror_used, list.name)
                        used -> stringResource(Res.string.online_inbox_used, list.name)
                        else -> list.name
                    }
                    RadioRow(taskList == list.url, label, !busy && !used) { taskList = list.url }
                }
            }
        } },
        confirmButton = { KairosTextButton(enabled = !busy && taskList != null, onClick = { action {
            found.lists.firstOrNull { it.url == taskList }?.let { list ->
                inboxPreview = online.previewInbox(signIn(), found.host, list)
                phase = "inbox-preview"
            }
        } }) { Text(stringResource(Res.string.online_preview)) } },
        dismissButton = { KairosTextButton(enabled = !busy, onClick = ::close) { Text(stringResource(Res.string.action_cancel)) } },
    ) }
    if (phase == "inbox-preview") inboxPreview?.let { item -> AlertDialog(
        onDismissRequest = { if (!busy) close() },
        title = { Text(stringResource(Res.string.online_preview)) },
        text = { Column(Modifier.verticalScrollWithThumb(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(taskLists?.host.orEmpty(), style = MaterialTheme.typography.bodyMedium)
            val open = item.open
            val error = item.error
            when {
                open != null -> {
                    Text(when (open.size) {
                        0 -> stringResource(Res.string.online_inbox_preview_none, item.list.name)
                        1 -> stringResource(Res.string.online_inbox_preview_one, item.list.name)
                        else -> stringResource(Res.string.online_inbox_preview_many, open.size, item.list.name)
                    }, style = MaterialTheme.typography.bodyMedium)
                    // Sans tâche ouverte, la case ne changerait rien.
                    if (open.isNotEmpty()) LabeledCheckbox(takeExisting, { takeExisting = it }, stringResource(Res.string.online_inbox_take_existing), enabled = !busy)
                }
                error != null -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(KairosIcons.Warning, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Column {
                        Text(stringResource(if (error == ConnectionError.UNSUPPORTED) Res.string.online_caldav_unsupported else connectionErrorText(error)), style = MaterialTheme.typography.bodyMedium)
                        offlineHelp(error, services.networkAccess)?.let { help ->
                            Text(stringResource(help), style = MaterialTheme.typography.bodyMedium)
                            KairosTextButton(onClick = { services.networkAccess?.openSettings() }) { Text(stringResource(Res.string.online_network_settings)) }
                        }
                        item.detail?.let { Text(stringResource(Res.string.online_error_detail, it), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                }
            }
        } },
        confirmButton = { KairosTextButton(enabled = !busy && item.open != null, onClick = { action {
            // Sauvegarde automatique, puis première lecture (R14) : le message dit comment elle s'est passée.
            val id = online.addInbox(signIn(), taskLists?.host.orEmpty(), item, takeExisting)
            close()
            server = ""
            user = ""
            val error = if (id == null) null else online.taskConnections.value.firstOrNull { it.id == id }?.lastError
            messages(getString(when {
                id == null -> Res.string.file_error
                error != null -> connectionErrorText(error)
                else -> Res.string.online_inbox_sync_done
            }))
        } }) { Text(stringResource(Res.string.online_add)) } },
        dismissButton = { KairosTextButton(enabled = !busy, onClick = ::close) { Text(stringResource(Res.string.action_cancel)) } },
    ) }
    if (phase == "mirror-activation") AlertDialog(
        onDismissRequest = { if (!busy) close() },
        title = { Text(stringResource(Res.string.online_mirror)) },
        text = { Text(stringResource(Res.string.online_mirror_activation)) },
        confirmButton = { KairosTextButton(enabled = !busy, onClick = { action {
            savedAccounts = online.savedCalDavAccounts()
            savedKey = savedAccounts.firstOrNull()?.key
            phase = "mirror-login"
        } }) { Text(stringResource(Res.string.online_activate)) } },
        dismissButton = { KairosTextButton(enabled = !busy, onClick = ::close) { Text(stringResource(Res.string.action_cancel)) } },
    )
    if (phase == "mirror-pick") taskLists?.let { found -> AlertDialog(
        onDismissRequest = { if (!busy) close() },
        title = { Text(stringResource(Res.string.online_mirror_pick)) },
        text = { Column(Modifier.verticalScrollWithThumb(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(found.host, style = MaterialTheme.typography.bodyMedium)
            // Créer la liste « Kairos » est le choix par défaut (R3) ; sinon une liste du serveur, vide ou déjà publiée par Kairos.
            Column(Modifier.selectableGroup()) {
                RadioRow(taskList == null, stringResource(Res.string.online_mirror_create, stringResource(Res.string.app_name)), !busy) {
                    taskList = null
                    mirrorRefusal = null
                }
                found.lists.forEach { list ->
                    val published = list.url in found.mirrors
                    RadioRow(taskList == list.url, if (published) stringResource(Res.string.online_mirror_used, list.name) else list.name, !busy && !published) {
                        taskList = list.url
                        // La liste d'une boîte de réception de cet appareil se refuse sans rien demander au serveur (R5).
                        mirrorRefusal = if (list.url in found.used) "INBOX" else null
                    }
                }
            }
            mirrorRefusal?.let { refusal ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(KairosIcons.Warning, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(stringResource(when (refusal) {
                        "INBOX" -> Res.string.online_mirror_is_inbox
                        "NOT_CREATED" -> Res.string.online_mirror_not_created
                        else -> Res.string.online_mirror_not_empty
                    }), style = MaterialTheme.typography.bodyMedium)
                }
            }
            LabeledCheckbox(mirrorDescriptions, { mirrorDescriptions = it }, stringResource(Res.string.online_mirror_descriptions), enabled = !busy)
        } },
        confirmButton = { KairosTextButton(enabled = !busy && mirrorRefusal != "INBOX", onClick = { action {
            // Crée la liste si demandé, puis première publication (R6) : le message dit comment elle s'est passée.
            val target = found.lists.firstOrNull { it.url == taskList }?.let { MirrorTarget.Existing(it) } ?: MirrorTarget.Create
            when (val result = online.addMirror(signIn(), found, target, mirrorDescriptions)) {
                is MirrorResult.Done -> {
                    close()
                    server = ""
                    user = ""
                    messages(mirrorOutcome(result.id))
                }
                MirrorResult.NotEmpty -> mirrorRefusal = "NOT_EMPTY"
                MirrorResult.Inbox -> mirrorRefusal = "INBOX"
                MirrorResult.NotCreated -> mirrorRefusal = "NOT_CREATED"
                MirrorResult.NotDeleted -> Unit
                is MirrorResult.Failed -> {
                    failure = result.error.name
                    failureHost = found.host
                    failureCaldav = true
                    failureInbox = false
                    failureDetail = result.detail
                }
            }
        } }) { Text(stringResource(Res.string.online_add)) } },
        dismissButton = { KairosTextButton(enabled = !busy, onClick = ::close) { Text(stringResource(Res.string.action_cancel)) } },
    ) }
    if (phase == "inbox-password") passwordForTask?.let { id -> AlertDialog(
        onDismissRequest = { if (!busy) close() },
        title = { Text(stringResource(Res.string.online_caldav_change_password)) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(taskConnections.firstOrNull { it.id == id }?.host.orEmpty(), style = MaterialTheme.typography.bodyMedium)
            OutlinedTextField(password, { password = it }, label = { Text(stringResource(Res.string.online_caldav_password)) }, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), singleLine = true, enabled = !busy, modifier = Modifier.fillMaxWidth())
        } },
        confirmButton = { KairosTextButton(enabled = !busy && password.isNotEmpty(), onClick = { action {
            online.changeTaskPassword(id, password)
            close()
        } }) { Text(stringResource(Res.string.action_save)) } },
        dismissButton = { KairosTextButton(enabled = !busy, onClick = ::close) { Text(stringResource(Res.string.action_cancel)) } },
    ) }
    if (phase == "caldav-password") passwordFor?.let { id -> AlertDialog(
        onDismissRequest = { if (!busy) close() },
        title = { Text(stringResource(Res.string.online_caldav_change_password)) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(connections.firstOrNull { it.sourceId == id }?.host.orEmpty(), style = MaterialTheme.typography.bodyMedium)
            OutlinedTextField(password, { password = it }, label = { Text(stringResource(Res.string.online_caldav_password)) }, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), singleLine = true, enabled = !busy, modifier = Modifier.fillMaxWidth())
        } },
        confirmButton = { KairosTextButton(enabled = !busy && password.isNotEmpty(), onClick = { action {
            online.changeCalDavPassword(id, password)
            close()
        } }) { Text(stringResource(Res.string.action_save)) } },
        dismissButton = { KairosTextButton(enabled = !busy, onClick = ::close) { Text(stringResource(Res.string.action_cancel)) } },
    ) }
    failure?.let { error ->
    // Réseau peut-être bloqué pour Kairos seul (Android) : l'aide et le bouton « Réglages de Kairos » (spec § Réseau bloqué).
    val help = remember(error) { offlineHelp(ConnectionError.valueOf(error), services.networkAccess) }
    AlertDialog(
        onDismissRequest = { failure = null; failureCaldav = false; failureInbox = false; failureDetail = null },
        title = { Text(stringResource(Res.string.online_title)) },
        text = { Column {
            Text(failureHost)
            val kind = ConnectionError.valueOf(error)
            Text(stringResource(when {
                failureCaldav && kind == ConnectionError.UNSUPPORTED -> Res.string.online_caldav_address
                // Un compte qui a des calendriers mais aucune liste de tâches : le dire, plutôt que « pas un calendrier ».
                failureInbox && kind == ConnectionError.NOT_CALENDAR -> Res.string.online_inbox_none
                else -> connectionErrorText(kind, online.browser)
            }))
            help?.let { Text(stringResource(it), style = MaterialTheme.typography.bodyMedium) }
            failureDetail?.let { Text(stringResource(Res.string.online_error_detail, it), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } },
        confirmButton = { KairosTextButton(onClick = { failure = null; failureCaldav = false; failureInbox = false; failureDetail = null }) { Text(stringResource(Res.string.calendar_close)) } },
        dismissButton = if (help == null) null else {
            { KairosTextButton(onClick = { services.networkAccess?.openSettings() }) { Text(stringResource(Res.string.online_network_settings)) } }
        },
    ) }
    removing?.let { id ->
        snapshot.calendarSources.firstOrNull { it.id == id }?.let { source ->
            val count = snapshot.timeBlocks.count { (it.source as? BlockSource.Imported)?.calendarId == id }
            AlertDialog(
                onDismissRequest = { if (!busy) removing = null },
                title = { Text(stringResource(Res.string.calendars_remove_title, source.name, count)) },
                text = { Text(stringResource(Res.string.calendars_remove_body)) },
                confirmButton = { KairosTextButton(enabled = !busy, onClick = { action { online.remove(id); removing = null } }) { Text(stringResource(Res.string.calendars_remove), color = MaterialTheme.colorScheme.error) } },
                dismissButton = { KairosTextButton(enabled = !busy, onClick = { removing = null }) { Text(stringResource(Res.string.action_cancel)) } },
            )
        }
    }
    removingTask?.let { id ->
        taskConnections.firstOrNull { it.id == id }?.let { connection ->
            val mirror = connection.role == TaskConnectionRole.MIRROR
            AlertDialog(
                onDismissRequest = { if (!busy) removingTask = null },
                title = { Text(stringResource(if (mirror) Res.string.online_mirror_remove_title else Res.string.online_inbox_remove_title, connection.name)) },
                text = {
                    if (!mirror) Text(stringResource(Res.string.online_inbox_remove_body)) else Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(Res.string.online_mirror_remove_body))
                        // « Effacer aussi la liste sur le serveur », décochée (caldav-task-mirror.md R11).
                        LabeledCheckbox(deleteList, { deleteList = it; removalError = null }, stringResource(Res.string.online_mirror_delete_list), enabled = !busy)
                        removalError?.let { error ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(KairosIcons.Warning, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(stringResource(if (error == "NOT_DELETED") Res.string.online_mirror_not_deleted else connectionErrorText(ConnectionError.valueOf(error))), style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                },
                confirmButton = { KairosTextButton(enabled = !busy, onClick = { action {
                    if (!mirror) {
                        online.removeTaskConnection(id)
                        removingTask = null
                    } else when (val result = online.removeMirror(id, deleteList)) {
                        is MirrorResult.Done -> removingTask = null
                        // La liste n'a pas été effacée : la connexion reste, et le dialogue dit pourquoi (R11).
                        is MirrorResult.Failed -> removalError = result.error.name
                        else -> removalError = "NOT_DELETED"
                    }
                } }) { Text(stringResource(Res.string.calendars_remove), color = MaterialTheme.colorScheme.error) } },
                dismissButton = { KairosTextButton(enabled = !busy, onClick = { removingTask = null }) { Text(stringResource(Res.string.action_cancel)) } },
            )
        }
    }
}

/** Ligne à bouton radio d'un dialogue, cible de 48 dp : un compte, ou une liste de tâches. */
@Composable
private fun RadioRow(selected: Boolean, label: String, enabled: Boolean, onSelect: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .selectable(selected = selected, enabled = enabled, onClick = onSelect, role = Role.RadioButton),
    ) {
        RadioButton(selected = selected, onClick = null, enabled = enabled)
        Text(label, style = MaterialTheme.typography.bodyLarge, color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * Une connexion de tâches sous les calendriers connectés (docs/spec/taches-caldav.md R6) : son nom, son rôle, « hôte · synchronisé
 * le … », son erreur, l'interrupteur, la fréquence, « Synchroniser maintenant » et « Retirer ». Un miroir
 * (docs/spec/caldav-task-mirror.md R11) y ajoute les tâches que le serveur a refusées (R19), l'interrupteur « Publier aussi les
 * descriptions », et « La recréer » quand sa liste a disparu (R20).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TaskConnectionRow(
    connection: TaskConnection, busy: Boolean, language: String,
    onSyncEnabled: (Boolean) -> Unit, onInterval: (SyncInterval) -> Unit, onSync: () -> Unit, onPassword: () -> Unit, onRemove: () -> Unit,
    onDescriptions: (Boolean) -> Unit, onRecreate: () -> Unit,
) {
    val mirror = connection.role == TaskConnectionRole.MIRROR
    val gone = mirror && connection.lastError == ConnectionError.GONE
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(connection.name, style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(if (mirror) KairosIcons.Upload else KairosIcons.Inbox, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(stringResource(if (mirror) Res.string.online_mirror_kind else Res.string.online_inbox_kind), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        val synced = connection.lastSyncAt?.toLocalDateTime(TimeZone.currentSystemDefault())
        Text(
            if (synced == null) stringResource(Res.string.online_never_synced, connection.host)
            else stringResource(Res.string.online_synced, connection.host, Dates.short(synced.date, language), Dates.time(synced, language)),
            style = MaterialTheme.typography.bodyMedium,
        )
        connection.lastError?.let { error ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(KairosIcons.Warning, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(when {
                    gone -> stringResource(Res.string.online_mirror_gone, connection.name)
                    error == ConnectionError.UNSUPPORTED -> stringResource(Res.string.online_caldav_unsupported)
                    else -> stringResource(connectionErrorText(error))
                }, style = MaterialTheme.typography.bodyMedium)
            }
        }
        // Des tâches que le serveur a refusées : le passage a réussi pour les autres, celles-ci seront retentées (R19). Le compte
        // est celui du dernier passage réussi : sous une erreur, il ne dit plus rien.
        if (connection.refused > 0 && connection.lastError == null) Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(KairosIcons.Warning, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                if (connection.refused == 1) stringResource(Res.string.online_mirror_refused_one) else stringResource(Res.string.online_mirror_refused_many, connection.refused),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        SwitchRow(connection.syncEnabled, stringResource(Res.string.online_sync), onSyncEnabled)
        if (mirror) SwitchRow(connection.withDescriptions, stringResource(Res.string.online_mirror_descriptions), onDescriptions)
        var frequencyMenu by remember(connection.id) { mutableStateOf(false) }
        Box {
            KairosTextButton(enabled = !busy, onClick = { frequencyMenu = true }) { Text(stringResource(intervalText(connection.interval))) }
            DropdownMenu(frequencyMenu, onDismissRequest = { frequencyMenu = false }) {
                SyncInterval.entries.forEach { interval ->
                    DropdownMenuItem(text = { Text(stringResource(intervalText(interval))) }, onClick = {
                        frequencyMenu = false
                        onInterval(interval)
                    })
                }
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KairosTextButton(enabled = !busy, onClick = onSync) { Text(stringResource(Res.string.online_sync_now)) }
            // Recréer la liste, c'est écrire sur le serveur : pas tant que la synchronisation du miroir est coupée.
            if (gone && connection.syncEnabled) KairosTextButton(enabled = !busy, onClick = onRecreate) { Text(stringResource(Res.string.online_mirror_recreate)) }
            if (connection.lastError == ConnectionError.AUTH) {
                KairosTextButton(enabled = !busy, onClick = onPassword) { Text(stringResource(Res.string.online_caldav_change_password)) }
            }
            KairosTextButton(enabled = !busy, onClick = onRemove) { Text(stringResource(Res.string.calendars_remove)) }
        }
    }
}
