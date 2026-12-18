package com.skohscripts.kairos.desktop

import com.skohscripts.kairos.desktop.AllWorkspaces.Mechanism
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Mini-fenêtre sur l'espace de travail actif (docs/spec/chrono-visible.md R10 à R12) : les règles pures. Les appels natifs
 * demandent un vrai bureau et les options de la JVM de l'application empaquetée : vérifiés à la main sous Linux, et sous
 * macOS (arm64 et x64) par l'auto-test de l'application empaquetée (`AllWorkspaces.probe`). Windows n'en a aucun : il
 * montre de lui-même sur chaque bureau virtuel une fenêtre sans focus (vu sous Windows Server 2025).
 */
class AllWorkspacesTest {
    /** chrono-visible R10, R12: X11 wherever AWT uses it, Spaces on macOS, nothing on Windows (the system does it) nor elsewhere. */
    @Test
    fun eachSystemHasItsMechanism() {
        assertEquals(Mechanism.X11, AllWorkspaces.mechanism("Linux", "sun.awt.X11.XToolkit"))
        assertEquals(Mechanism.MAC_SPACES, AllWorkspaces.mechanism("Mac OS X", "sun.lwawt.macosx.LWCToolkit"))
        assertNull(AllWorkspaces.mechanism("Windows 11", "sun.awt.windows.WToolkit"), "Windows montre déjà la fenêtre sans focus partout")
        assertNull(AllWorkspaces.mechanism("Linux", "sun.awt.HeadlessToolkit"), "sans bureau, rien")
        assertNull(AllWorkspaces.mechanism("FreeBSD", "sun.awt.wl.WLToolkit"), "un autre toolkit, rien")
        assertEquals(0xFFFFFFFFL, AllWorkspaces.ALL_DESKTOPS, "EWMH : tous les bureaux")
    }

    /** chrono-visible R10, R11: on macOS the windows on top join all Spaces, with one option of the Spaces group only. */
    @Test
    fun onMacOnlyTheWindowsOnTopJoinAllSpaces() {
        assertTrue(AllWorkspaces.joinsAllSpaces(3), "NSFloatingWindowLevel : la mini-fenêtre et sa note")
        assertFalse(AllWorkspaces.joinsAllSpaces(0), "la fenêtre principale reste sur son espace")
        assertFalse(AllWorkspaces.joinsAllSpaces(101), "menus et autres niveaux : rien")
        assertEquals(1L, AllWorkspaces.allSpaces(0L), "le comportement par défaut")
        assertEquals(1L, AllWorkspaces.allSpaces(2L), "MoveToActiveSpace laisse la place, jamais deux options du groupe Spaces")
        assertEquals(1L, AllWorkspaces.allSpaces(128L), "FullScreenPrimary retiré")
        assertEquals(1L or 256L or 16L, AllWorkspaces.allSpaces(256L or 16L or 2L), "les autres groupes sont gardés")
    }
}
