package com.skohscripts.kairos.desktop

import kotlinx.coroutines.runBlocking
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.Tray
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.isTraySupported
import androidx.compose.ui.window.rememberTrayState
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.skohscripts.kairos.ui.ExternalAction
import com.skohscripts.kairos.ui.KairosApp
import com.skohscripts.kairos.ui.app.AppServices
import com.skohscripts.kairos.ui.app.MiniTimerService
import com.skohscripts.kairos.ui.Platform
import com.skohscripts.kairos.ui.icons.KairosLogo
import java.awt.Frame
import java.awt.Window as AwtWindow
import javax.swing.SwingUtilities
import kotlin.system.exitProcess

/** Point d'entrée de l'application de bureau (docs/spec/distribution.md § Bureau). */
fun main(args: Array<String>) {
    // Avant toute connexion : le sélecteur de proxy lit cette option une seule fois (docs/spec/bureau-avance.md § Proxy).
    DesktopUpdates.useSystemProxies()
    val env = System.getenv()
    val resolved = DataDirectory.resolveAll(args.toList(), env)
    val dataDir = resolved.dir
    CrashLog.install(dataDir)

    if (args.any { it == "--self-test" || it.startsWith("--self-test=") }) {
        exitProcess(SelfTest.run(args.toList(), dataDir))
    }
    // Captures des fiches de magasin (développement seulement, docs/spec/publication.md).
    args.firstOrNull { it.startsWith("--store-screenshots=") }?.let {
        exitProcess(StoreScreenshots.run(java.io.File(it.substringAfter('='))))
    }
    // Captures du bureau pour la fiche du Microsoft Store (développement seulement, docs/spec/publication.md § Captures).
    args.firstOrNull { it.startsWith("--desktop-screenshots=") }?.let {
        exitProcess(StoreScreenshots.runDesktop(java.io.File(it.substringAfter('='))))
    }
    // Image de la page « histoire » (site/histoire, docs/spec/publication.md § Captures).
    args.firstOrNull { it.startsWith("--story-screenshots=") }?.let {
        exitProcess(StoreScreenshots.runStory(java.io.File(it.substringAfter('='))))
    }

    // Une seule app pour la beta et la stable depuis la 4.2.0 (docs/spec/distribution.md § Bureau).
    val appName = "Kairos"
    val portable = PortableCopy.detect(appName = appName)
    // Paquet AUR (docs/spec/distribution.md § Paquet Arch Linux) : pacman met à jour, pas Kairos.
    val managed = SystemPackage.detect()
    // Un `.msi` d'avant la 4.12.0 resté à côté effacerait les données quand on le retire (docs/spec/windows-data.md).
    val root = DataDirectory.kairosRoot(env, System.getProperty("os.name"), System.getProperty("user.home"))
    fun oldInstaller(log: (String) -> Unit) = OldInstaller.detect(beside = portable != null || managed, root, log)
    // Instance déjà ouverte : elle est ramenée au premier plan, celle-ci s'arrête. C'est peut-être ce `.msi`, à rendre inoffensif
    // d'abord ; le journal est à elle.
    val instance = SingleInstance.acquire(dataDir) ?: run {
        oldInstaller(log = {})?.disarm()
        exitProcess(0)
    }
    // Dossier choisi et journal de diagnostic (docs/spec/bureau-avance.md) : le journal note la source du dossier, jamais son chemin.
    val folder = DesktopDataFolder(resolved, root)
    val diagnostics = FileDiagnostics(dataDir, resolved.source)
    diagnostics.log("start ${com.skohscripts.kairos.core.KairosBuild.VERSION_NAME} ${System.getProperty("os.name")} java=${System.getProperty("java.version")} folder=${resolved.source.name.lowercase()}")
    // Avant toute fenêtre : la classe X11 que cite l'entrée `.desktop` d'une copie portable.
    WindowClass.apply()

    application {
        val state = rememberWindowState(size = DpSize(1200.dp, 800.dp))
        val icon = rememberVectorPainter(KairosLogo)
        // Plateau système : voie des notifications du chrono, quand le bureau en a un.
        val tray = if (isTraySupported) rememberTrayState() else null
        val notifier = remember { DesktopNotifier(tray) }
        // Mini-fenêtre du chrono (docs/spec/chrono-visible.md) : elle lit les services ouverts par la fenêtre principale.
        val mini = remember { MiniTimerWindowState() }
        var services by remember { mutableStateOf<AppServices?>(null) }
        var mainWindow by remember { mutableStateOf<AwtWindow?>(null) }
        var externalAction by remember { mutableStateOf<ExternalAction?>(null) }
        // Ramène la fenêtre principale au premier plan (second lancement, mini-fenêtre).
        fun restore() {
            if (state.isMinimized) state.isMinimized = false
            val window = mainWindow ?: return
            (window as? Frame)?.state = Frame.NORMAL
            window.toFront()
            window.requestFocus()
        }
        LaunchedEffect(state.isMinimized) { if (state.isMinimized) mini.minimized() else mini.restored() }
        if (tray != null) {
            Tray(icon = icon, state = tray, tooltip = appName, onAction = {
                state.isMinimized = false
            })
        }
        Window(
            onCloseRequest = {
                // Le fichier lié reçoit ce qui attendait encore son délai (docs/spec/export-import.md).
                runBlocking { runCatching { DesktopServices.current?.flush() } }
                instance.release()
                exitApplication()
            },
            state = state,
            // Le chrono qui tourne (ou l'alerte qui clignote) précède le nom de l'application.
            title = notifier.titlePrefix?.let { "$it · $appName" } ?: appName,
            icon = icon,
        ) {
            window.minimumSize = java.awt.Dimension(360, 480)
            val awtWindow: AwtWindow = window
            mainWindow = awtWindow
            // Fichier lié (docs/spec/synchronisation.md § Fichier lié : cycle) : relu au retour du focus, et toutes les minutes
            // tant que la fenêtre n'est pas réduite.
            DisposableEffect(awtWindow) {
                val listener = object : java.awt.event.WindowAdapter() {
                    override fun windowIconified(e: java.awt.event.WindowEvent) { DesktopServices.current?.setVisible(false) }
                    override fun windowDeiconified(e: java.awt.event.WindowEvent) { DesktopServices.current?.setVisible(true) }
                    override fun windowActivated(e: java.awt.event.WindowEvent) {
                        DesktopServices.current?.resume()
                        DesktopServices.resumeConnections()
                    }
                }
                awtWindow.addWindowListener(listener)
                onDispose { awtWindow.removeWindowListener(listener) }
            }
            instance.watchActivations { SwingUtilities.invokeLater { restore() } }
            KairosApp(
                Platform.DESKTOP, splash = true,
                externalAction = externalAction, onExternalActionHandled = { externalAction = null },
            ) {
                // « Mini-fenêtre » de « En ce moment » : Kairos se réduit, la mini-fenêtre s'ouvre même sans ouverture automatique.
                val miniTimer = MiniTimerService {
                    mini.requested = true
                    state.isMinimized = true
                }
                DesktopServices.open(dataDir, notifier = notifier, portable = portable, folder = folder, diagnostics = diagnostics, managed = managed, miniTimer = miniTimer, oldInstaller = oldInstaller(diagnostics::log))
                    .also { services = it }
            }
        }
        services?.let { opened ->
            MiniTimerWindow(
                opened, mini, minimized = state.isMinimized, icon = icon,
                // « Dérangé » : la fenêtre principale revient, vue Jour, dialogue « Dérangé » ouvert (docs/spec/derangements.md).
                onInterruption = {
                    externalAction = ExternalAction.INTERRUPTION
                    restore()
                },
                onBack = ::restore,
            )
        }
    }
}
