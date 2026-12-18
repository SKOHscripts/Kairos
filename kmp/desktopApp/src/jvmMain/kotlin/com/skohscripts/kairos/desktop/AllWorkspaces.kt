package com.skohscripts.kairos.desktop

import com.sun.jna.Callback
import com.sun.jna.NativeLibrary
import com.sun.jna.Pointer
import java.awt.Component
import java.awt.EventQueue
import java.awt.GraphicsEnvironment
import java.awt.Toolkit
import java.awt.Window
import javax.swing.JFrame

/**
 * La mini-fenêtre du chrono et sa note suivent l'espace de travail actif (docs/spec/chrono-visible.md R10 à R12), un seul
 * écran. Tout est « au mieux » : un échec natif (bibliothèque absente, gestionnaire de fenêtres inconnu, système trop
 * ancien) laisse la fenêtre sur son espace, comme avant, sans message ni plantage. Linux (X11, XWayland) : la fenêtre se
 * déclare sur tous les bureaux (EWMH) ; macOS : elle rejoint tous les Spaces ; Windows : rien à faire, le système montre
 * déjà sur chaque bureau virtuel une fenêtre qui ne prend pas le focus (la note, focalisable, reste sur le sien).
 */
object AllWorkspaces {
    /** Le mécanisme d'un système ; aucun ailleurs (Windows, Wayland natif, autre toolkit). */
    enum class Mechanism { X11, MAC_SPACES }

    fun mechanism(osName: String, toolkit: String): Mechanism? = when {
        toolkit == "sun.awt.X11.XToolkit" -> Mechanism.X11
        osName.startsWith("Mac") -> Mechanism.MAC_SPACES
        // Windows : une fenêtre qui ne prend pas le focus n'est rangée sur aucun bureau virtuel, il la montre sur tous.
        else -> null
    }

    /** EWMH § _NET_WM_DESKTOP : 0xFFFFFFFF, « sur tous les bureaux » (STICKY ne parle que du défilement, KWin l'ignore). */
    const val ALL_DESKTOPS = 0xFFFFFFFFL

    /** NSWindowCollectionBehavior : une seule option du groupe Spaces à la fois, d'où le retrait de MoveToActiveSpace. */
    const val CAN_JOIN_ALL_SPACES = 1L shl 0
    const val MOVE_TO_ACTIVE_SPACE = 1L shl 1
    const val FULL_SCREEN_PRIMARY = 1L shl 7

    /** NSFloatingWindowLevel : le niveau qu'AWT donne aux fenêtres « toujours au premier plan » (AWTWindow.m). */
    const val FLOATING_LEVEL = 3L

    /** Le comportement qui rejoint tous les Spaces, les autres groupes gardés ; jamais deux options du même groupe. */
    fun allSpaces(behavior: Long): Long = behavior and (MOVE_TO_ACTIVE_SPACE or FULL_SCREEN_PRIMARY).inv() or CAN_JOIN_ALL_SPACES

    /** macOS : les fenêtres de Kairos toujours au premier plan sont la mini-fenêtre et sa note, et elles seules. */
    fun joinsAllSpaces(level: Long): Boolean = level == FLOATING_LEVEL

    private val current: Mechanism? by lazy {
        runCatching {
            if (GraphicsEnvironment.isHeadless()) null
            else mechanism(System.getProperty("os.name").orEmpty(), Toolkit.getDefaultToolkit().javaClass.name)
        }.getOrNull()
    }

    /** Linux et macOS, la fenêtre ouverte : elle rejoint tous les espaces. Sans effet ailleurs, et à l'échec. */
    fun join(window: Window) {
        runCatching {
            when (current) {
                Mechanism.X11 -> X11Desktops.join(window)
                Mechanism.MAC_SPACES -> MacSpaces.join()
                else -> Unit
            }
        }
    }

    /**
     * Auto-test de l'application empaquetée (`SelfTest`, docs/spec/chrono-visible.md § Success criteria) : une vraie
     * fenêtre faite comme la mini-fenêtre, le mécanisme du système appliqué, et ce que le système en répond. Les lanceurs
     * macOS de la release sont les seuls à exécuter ces appels natifs avant les utilisateurs. La ligne se lit, elle ne
     * fait pas échouer l'auto-test (R12) ; un plantage natif, lui, l'arrête.
     */
    fun probe(): String {
        val mechanism = current ?: return "aucun appel (Windows suit de lui-même une fenêtre sans focus ; ou sans écran)"
        return runCatching {
            val window = JFrame().apply {
                isUndecorated = true
                isAlwaysOnTop = true
                focusableWindowState = false
                setBounds(0, 0, 16, 16)
            }
            try {
                EventQueue.invokeAndWait { window.isVisible = true }
                when (mechanism) {
                    Mechanism.X11 -> {
                        X11Desktops.join(window)
                        "X11 : tous les bureaux demandés"
                    }
                    Mechanism.MAC_SPACES -> {
                        MacSpaces.last = null
                        MacSpaces.join()
                        val end = System.nanoTime() + 5_000_000_000
                        while (MacSpaces.last == null && System.nanoTime() < end) Thread.sleep(50)
                        "macOS : ${MacSpaces.last ?: "pas de réponse du fil principal"}"
                    }
                }
            } finally {
                EventQueue.invokeAndWait { window.dispose() }
            }
        }.getOrElse { "$mechanism : échec, $it" }
    }
}

/**
 * X11 et XWayland par les classes internes d'AWT, ouvertes au lancement (`--add-opens java.desktop/sun.awt.X11`,
 * `--add-exports java.desktop/sun.awt`, `build.gradle.kts`) : la fenêtre est déjà affichée, d'où le message au
 * gestionnaire de fenêtres (EWMH § _NET_WM_DESKTOP, source 1 : une application), envoyé comme AWT envoie les siens.
 */
private object X11Desktops {
    private const val CLIENT_MESSAGE = 33
    private const val SUBSTRUCTURE_NOTIFY_MASK = 1L shl 19
    private const val SUBSTRUCTURE_REDIRECT_MASK = 1L shl 20

    fun join(window: Window) {
        val accessor = Class.forName("sun.awt.AWTAccessor").getMethod("getComponentAccessor").invoke(null)
        val peer = Class.forName("sun.awt.AWTAccessor\$ComponentAccessor").getMethod("getPeer", Component::class.java).invoke(accessor, window)
            ?: return
        val xid = Class.forName("sun.awt.X11.XBaseWindow").getMethod("getWindow").invoke(peer) as Long
        val atom = Class.forName("sun.awt.X11.XAtom").let { it.getDeclaredMethod("getAtom").accessible().invoke(it.getMethod("get", String::class.java).invoke(null, "_NET_WM_DESKTOP")) } as Long
        val toolkit = Class.forName("sun.awt.X11.XToolkit")
        val xlib = Class.forName("sun.awt.X11.XlibWrapper")
        val sunToolkit = Class.forName("sun.awt.SunToolkit")
        val event = Class.forName("sun.awt.X11.XClientMessageEvent").getConstructor().newInstance()
        fun set(name: String, type: Class<*>, value: Any) = event.javaClass.getMethod(name, type).invoke(event, value)
        val setData = event.javaClass.getMethod("set_data", Int::class.java, Long::class.java)
        try {
            set("set_type", Int::class.java, CLIENT_MESSAGE)
            set("set_window", Long::class.java, xid)
            set("set_message_type", Long::class.java, atom)
            set("set_format", Int::class.java, 32)
            setData.invoke(event, 0, AllWorkspaces.ALL_DESKTOPS)
            setData.invoke(event, 1, 1L)
            sunToolkit.getMethod("awtLock").invoke(null)
            try {
                xlib.getDeclaredMethod("XSendEvent", Long::class.java, Long::class.java, Boolean::class.java, Long::class.java, Long::class.java).accessible().invoke(
                    null,
                    toolkit.getMethod("getDisplay").invoke(null),
                    toolkit.getMethod("getDefaultRootWindow").invoke(null),
                    false,
                    SUBSTRUCTURE_REDIRECT_MASK or SUBSTRUCTURE_NOTIFY_MASK,
                    event.javaClass.getMethod("getPData").invoke(event),
                )
                toolkit.getDeclaredMethod("XSync").accessible().invoke(null)
            } finally {
                sunToolkit.getMethod("awtUnlock").invoke(null)
            }
        } finally {
            event.javaClass.getMethod("dispose").invoke(event)
        }
    }

    private fun java.lang.reflect.Method.accessible() = apply { isAccessible = true }
}

/**
 * macOS par JNA : `collectionBehavior` des fenêtres toujours au premier plan, sur le fil principal d'AppKit
 * (`dispatch_async_f` sur la file principale), qu'AWT n'occupe pas. `objc_msgSend` appelé avec ses arguments fixes, jamais
 * en variadique (Apple Silicon). Faute de pointeur NSWindow public, on parcourt les fenêtres de l'application.
 */
private object MacSpaces {
    private val objc by lazy { NativeLibrary.getInstance("objc") }
    private val send by lazy { objc.getFunction("objc_msgSend") }
    private val libSystem by lazy { NativeLibrary.getInstance("System") }

    /** Ce que le dernier passage a fait, pour l'auto-test ([AllWorkspaces.probe]). */
    @Volatile
    var last: String? = null

    /** Rappel gardé en champ : JNA ne garde pas un rappel que plus rien ne référence. */
    private val work = object : MainThreadWork {
        override fun run(context: Pointer?) {
            last = runCatching { joinAll() }.getOrElse { "échec, $it" }
        }
    }

    fun join() {
        libSystem.getFunction("dispatch_async_f").invokeVoid(arrayOf<Any?>(libSystem.getGlobalVariableAddress("_dispatch_main_q"), null, work))
    }

    private fun selector(name: String): Pointer = objc.getFunction("sel_registerName").invokePointer(arrayOf<Any?>(name))

    private fun Pointer.pointer(name: String, vararg args: Any): Pointer? = send.invokePointer(arrayOf<Any?>(this, selector(name), *args))

    private fun Pointer.long(name: String): Long = send.invokeLong(arrayOf<Any?>(this, selector(name)))

    /** Rend le comportement de chaque fenêtre au premier plan, avant puis relu après. */
    private fun joinAll(): String {
        val app = objc.getFunction("objc_getClass").invokePointer(arrayOf<Any?>("NSApplication"))?.pointer("sharedApplication") ?: return "pas d'application"
        val windows = app.pointer("windows") ?: return "pas de fenêtres"
        val joined = mutableListOf<String>()
        for (i in 0L until windows.long("count")) {
            val window = windows.pointer("objectAtIndex:", i) ?: continue
            if (AllWorkspaces.joinsAllSpaces(window.long("level"))) {
                val before = window.long("collectionBehavior")
                send.invokeVoid(arrayOf<Any?>(window, selector("setCollectionBehavior:"), AllWorkspaces.allSpaces(before)))
                joined += "0x%X → 0x%X".format(before, window.long("collectionBehavior"))
            }
        }
        return "${joined.size} fenêtre(s) au premier plan, comportement $joined"
    }
}

/** Fonction `dispatch_function_t` de libdispatch ; publique pour que JNA en appelle la méthode. */
internal fun interface MainThreadWork : Callback {
    fun run(context: Pointer?)
}
