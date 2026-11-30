package com.skohscripts.kairos.android

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.skohscripts.kairos.core.notes.AudioBudget
import com.skohscripts.kairos.core.settings.UiLanguage
import com.skohscripts.kairos.ui.notes.ShareTexts
import com.skohscripts.kairos.ui.notes.VoicePanel
import com.skohscripts.kairos.ui.theme.KairosTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Panneau d'enregistrement de la tuile (docs/spec/notes-vocales.md § Enregistrer depuis la tuile) : il enregistre dès qu'il est
 * visible ; « Enregistrer » crée une note qui porte l'enregistrement, sans ouvrir Kairos ; « Annuler » ne garde rien ; le quitter
 * ou verrouiller l'écran garde ce qui a été dit (moins d'une seconde : rien). Activité transparente, sans historique ni affinité
 * (manifeste), comme la cible de partage.
 */
class VoiceNoteActivity : ComponentActivity() {
    private var recording by mutableStateOf<AndroidRecording?>(null)
    private var denied by mutableStateOf(false)
    private var finishing = false

    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) begin() else denied = true
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Un plantage au lancement précédent : la base reste fermée, comme pour MainActivity (docs/spec/demarrage.md).
        if (KairosCrash.pending(applicationContext) != null) {
            finishing = true
            KairosProcess.scope.launch {
                val text = runCatching { ShareTexts.failed() }.getOrNull()
                withContext(Dispatchers.Main) {
                    if (text != null) Toast.makeText(applicationContext, text, Toast.LENGTH_SHORT).show()
                    finish()
                }
            }
            return
        }
        KairosProcess.scope.launch {
            // Processus ouvert par la tuile : la langue choisie dans Kairos n'est pas encore posée (comme la cible de partage).
            val services = runCatching { KairosProcess.services(applicationContext).await() }.getOrNull()
            services?.let {
                val settings = it.repository.personalSnapshot.value.settings
                it.applyLanguage(UiLanguage.resolve(settings.language, it.systemLanguage ?: Locale.getDefault().language))
            }
            withContext(Dispatchers.Main) {
                setContent {
                    KairosTheme {
                        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f)), contentAlignment = Alignment.Center) {
                            VoicePanel(recording, denied, onSave = ::save, onCancel = ::cancel, onOpenSettings = ::openSettings)
                        }
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (finishing || recording != null || denied) return
        if (AndroidVoice.granted(this)) begin() else permission.launch(Manifest.permission.RECORD_AUDIO)
    }

    /** Quitter le panneau ou verrouiller l'écran : on garde ce qui a été enregistré. */
    override fun onStop() {
        super.onStop()
        if (recording != null) save()
    }

    private fun begin() {
        KairosProcess.scope.launch {
            val started = AndroidVoice.start()
            withContext(Dispatchers.Main) { if (started == null) denied = true else recording = started }
        }
    }

    private fun save() {
        val current = recording ?: return
        recording = null
        finishing = true
        val app = applicationContext
        KairosProcess.scope.launch {
            val audio = current.stop()
            val text = if (audio == null || audio.durationMs < AudioBudget.MIN_DURATION_MS) {
                null
            } else {
                val services = runCatching { KairosProcess.services(app).await() }.getOrNull()
                val created = services != null && runCatching { services.repository.createNote("", audios = listOf(audio)) }.getOrDefault(false)
                if (created) runCatching { org.jetbrains.compose.resources.getString(com.skohscripts.kairos.ui.generated.resources.Res.string.voice_note_added) }.getOrNull()
                else runCatching { ShareTexts.failed() }.getOrNull()
            }
            withContext(Dispatchers.Main) {
                if (text != null) Toast.makeText(app, text, Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }

    private fun cancel() {
        finishing = true
        recording?.cancel()
        recording = null
        finish()
    }

    private fun openSettings() {
        startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
        finishing = true
        finish()
    }
}
