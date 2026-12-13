package com.skohscripts.kairos.ui.chrono

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.skohscripts.kairos.core.model.ResumeNote
import com.skohscripts.kairos.ui.app.heading
import com.skohscripts.kairos.ui.generated.resources.Res
import com.skohscripts.kairos.ui.generated.resources.action_cancel
import com.skohscripts.kairos.ui.generated.resources.action_save
import com.skohscripts.kairos.ui.generated.resources.resume_note_action
import com.skohscripts.kairos.ui.generated.resources.resume_note_help
import com.skohscripts.kairos.ui.generated.resources.resume_note_label
import com.skohscripts.kairos.ui.icons.KairosIcons
import com.skohscripts.kairos.ui.theme.KairosButton
import com.skohscripts.kairos.ui.theme.KairosTextButton
import org.jetbrains.compose.resources.stringResource

/** Étiquettes de test de la note « Pour reprendre ». */
object ResumeNoteTags {
    const val FIELD = "resume-note-field"
    const val SAVE = "resume-note-save"
    const val SHOWN = "resume-note-shown"
}

/** Le champ de la note (docs/spec/pauses-pomodoro.md § Note « Pour reprendre ») : une ligne, [ResumeNote.MAX] caractères au plus. */
@Composable
private fun ResumeNoteField(text: String, onText: (String) -> Unit, onDone: () -> Unit) {
    val focus = remember { FocusRequester() }
    OutlinedTextField(
        text,
        { value -> onText(value.replace('\n', ' ').take(ResumeNote.MAX)) },
        label = { Text(stringResource(Res.string.resume_note_label)) },
        supportingText = { Text(stringResource(Res.string.resume_note_help) + "  ${text.length}/${ResumeNote.MAX}") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        modifier = Modifier.fillMaxWidth().focusRequester(focus).testTag(ResumeNoteTags.FIELD),
    )
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
}

/**
 * « Pour reprendre » dans Kairos : la note en cours ([initial]) à modifier ; « Enregistrer » passe le texte à [onSave] (vide :
 * la note est effacée), « Annuler » ferme sans rien écrire.
 */
@Composable
fun ResumeNoteDialog(initial: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(KairosIcons.EditNote, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
        title = { Text(stringResource(Res.string.resume_note_action), modifier = Modifier.heading()) },
        text = { ResumeNoteField(text, { text = it }) { onSave(text) } },
        confirmButton = {
            KairosButton(onClick = { onSave(text) }, modifier = Modifier.testTag(ResumeNoteTags.SAVE)) { Text(stringResource(Res.string.action_save)) }
        },
        dismissButton = { KairosTextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } },
    )
}

/**
 * Le même éditeur, sans dialogue, pour la fenêtre de la mini-fenêtre du bureau (une `DialogWindow` focalisable, la mini-fenêtre
 * ne l'étant pas) : titre, champ, « Annuler » et « Enregistrer ».
 */
@Composable
fun ResumeNoteEditor(initial: String, onSave: (String) -> Unit, onCancel: () -> Unit, modifier: Modifier = Modifier) {
    var text by remember { mutableStateOf(initial) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(Res.string.resume_note_action), style = MaterialTheme.typography.titleMedium, modifier = Modifier.heading())
        ResumeNoteField(text, { text = it }) { onSave(text) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
            KairosTextButton(onClick = onCancel) { Text(stringResource(Res.string.action_cancel)) }
            KairosButton(onClick = { onSave(text) }, modifier = Modifier.testTag(ResumeNoteTags.SAVE)) { Text(stringResource(Res.string.action_save)) }
        }
    }
}
