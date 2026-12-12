package com.skohscripts.kairos.desktop

import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.WindowState
import com.skohscripts.kairos.ui.KairosSettingsTheme
import com.skohscripts.kairos.ui.Platform
import com.skohscripts.kairos.ui.app.AppServices
import com.skohscripts.kairos.ui.chrono.MiniTimer
import com.skohscripts.kairos.ui.chrono.MiniTimerWidth
import com.skohscripts.kairos.ui.chrono.rememberMiniTimerTask
import kotlinx.coroutines.launch

/**
 * État de la mini-fenêtre du chrono (docs/spec/chrono-visible.md § Mini-fenêtre) : demandée par le bouton « Mini-fenêtre »,
 * fermée par son bouton, et sa place, gardée en mémoire jusqu'à la fermeture de Kairos.
 */
class MiniTimerWindowState {
    /** Ouverte par le bouton « Mini-fenêtre » : visible même si l'ouverture automatique est coupée. */
    var requested by mutableStateOf(false)

    /** Fermée par « Fermer la mini-fenêtre » : elle ne revient qu'à la prochaine réduction. */
    var closed by mutableStateOf(false)

    /** Taille au contenu et place : en bas à droite de l'écran au premier affichage, puis là où on l'a posée. */
    val window = WindowState(position = WindowPosition(Alignment.BottomEnd), size = DpSize(MiniTimerWidth, Dp.Unspecified))

    /** Kairos vient d'être réduit : une fermeture précédente ne vaut plus. */
    fun minimized() {
        closed = false
    }

    /** Kairos revient au premier plan : la demande est consommée. */
    fun restored() {
        requested = false
        closed = false
    }

    companion object {
        /**
         * Règle d'affichage (pure) : un chrono tourne, Kairos est réduit, la mini-fenêtre n'a pas été fermée, et elle est demandée
         * ou son ouverture automatique est activée.
         */
        fun visible(running: Boolean, minimized: Boolean, closed: Boolean, requested: Boolean, auto: Boolean): Boolean =
            running && minimized && !closed && (requested || auto)
    }
}

/**
 * La mini-fenêtre : sans cadre (la carte a ses coins arrondis, d'où la transparence), toujours au premier plan, non focalisable
 * (un clic n'enlève pas le clavier à l'application où l'on travaille), déplacée en la faisant glisser. Rien sans chrono.
 */
@Composable
fun MiniTimerWindow(
    services: AppServices,
    state: MiniTimerWindowState,
    minimized: Boolean,
    icon: Painter,
    onInterruption: () -> Unit,
    onBack: () -> Unit,
) {
    val task = rememberMiniTimerTask(services) ?: return
    val auto = services.repository.snapshot.collectAsState().value.settings.miniTimerOn
    if (!MiniTimerWindowState.visible(running = true, minimized, state.closed, state.requested, auto)) return
    val scope = rememberCoroutineScope()
    Window(
        onCloseRequest = { state.closed = true },
        state = state.window,
        title = "Kairos",
        icon = icon,
        undecorated = true,
        transparent = true,
        resizable = false,
        focusable = false,
        alwaysOnTop = true,
    ) {
        KairosSettingsTheme(services, Platform.DESKTOP) {
            WindowDraggableArea {
                MiniTimer(
                    task,
                    services.clock,
                    onStop = { scope.launch { services.repository.stopTimer() } },
                    onInterruption = onInterruption,
                    onBack = onBack,
                    onClose = { state.closed = true },
                )
            }
        }
    }
}
