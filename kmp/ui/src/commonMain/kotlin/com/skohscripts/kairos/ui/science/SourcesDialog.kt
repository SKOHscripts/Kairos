package com.skohscripts.kairos.ui.science

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.skohscripts.kairos.core.science.Claim
import com.skohscripts.kairos.core.science.EvidenceLevel
import com.skohscripts.kairos.core.science.ScienceBase
import com.skohscripts.kairos.ui.app.heading
import com.skohscripts.kairos.ui.app.rememberLinkOpener
import com.skohscripts.kairos.ui.day.verticalScrollWithThumb
import com.skohscripts.kairos.ui.generated.resources.Res
import com.skohscripts.kairos.ui.generated.resources.help_close
import com.skohscripts.kairos.ui.generated.resources.science_doi
import com.skohscripts.kairos.ui.generated.resources.science_level
import com.skohscripts.kairos.ui.generated.resources.science_level_moderate
import com.skohscripts.kairos.ui.generated.resources.science_level_solid
import com.skohscripts.kairos.ui.generated.resources.science_level_weak
import com.skohscripts.kairos.ui.generated.resources.science_sources_title
import com.skohscripts.kairos.ui.icons.KairosIcons
import com.skohscripts.kairos.ui.theme.KairosTextButton
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private fun EvidenceLevel.label(): StringResource = when (this) {
    EvidenceLevel.SOLID -> Res.string.science_level_solid
    EvidenceLevel.MODERATE -> Res.string.science_level_moderate
    EvidenceLevel.WEAK -> Res.string.science_level_weak
}

/**
 * « Sources scientifiques » (docs/spec/pauses-pomodoro.md § Base scientifique partagée) : chaque affirmation de [base], son
 * niveau de preuve et ses références complètes ; le DOI s'ouvre dans le navigateur, tout le reste est hors ligne. [texts] donne
 * le texte de chaque affirmation, [intro] précède la liste, [notes] la suivent (ce que Kairos ne dit pas, les limites).
 * Utilisé par les habitudes (`HabitSourcesDialog`) et le pomodoro (`PomodoroSourcesDialog`).
 */
@Composable
fun SourcesDialog(
    base: ScienceBase,
    texts: Map<String, StringResource>,
    intro: StringResource,
    notes: List<StringResource>,
    tag: String,
    onDismiss: () -> Unit,
) {
    val openLink = rememberLinkOpener()
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag(tag),
        icon = { Icon(KairosIcons.Science, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
        title = { Text(stringResource(Res.string.science_sources_title), modifier = Modifier.heading()) },
        text = {
            Column(Modifier.verticalScrollWithThumb(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(intro), style = MaterialTheme.typography.bodyMedium)
                base.claims.forEach { claim -> ClaimBlock(base, claim, stringResource(texts.getValue(claim.id)), openLink) }
                HorizontalDivider()
                notes.forEach { note ->
                    Text(stringResource(note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
        confirmButton = { KairosTextButton(onClick = onDismiss) { Text(stringResource(Res.string.help_close)) } },
    )
}

@Composable
private fun ClaimBlock(base: ScienceBase, claim: Claim, text: String, openLink: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text, style = MaterialTheme.typography.titleSmall, modifier = Modifier.heading())
        Text(
            stringResource(Res.string.science_level, stringResource(claim.level.label())),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        claim.refs.mapNotNull(base::reference).forEach { ref ->
            Column(Modifier.padding(start = 8.dp)) {
                Text(ref.citation, style = MaterialTheme.typography.bodySmall)
                KairosTextButton(onClick = { openLink(base.doiUrl(ref.doi)) }) {
                    Text(stringResource(Res.string.science_doi, ref.doi), style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
