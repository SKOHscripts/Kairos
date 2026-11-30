package com.skohscripts.kairos.ui

import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Notes vocales dans le manifeste Android (docs/spec/notes-vocales.md § Critères de succès) : la tuile des réglages rapides,
 * réservée au système, son panneau privé, et la seule permission `RECORD_AUDIO` en plus. Lu depuis `androidApp`, sans SDK
 * Android, comme [ShareTargetManifestTest].
 */
class VoiceTileManifestTest {
    private val android = "http://schemas.android.com/apk/res/android"
    private val manifest = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        .newDocumentBuilder().parse(File("../androidApp/src/main/AndroidManifest.xml")).documentElement

    private fun Element.children(tag: String): List<Element> =
        (0 until childNodes.length).map { childNodes.item(it) }.filterIsInstance<Element>().filter { it.tagName == tag }

    private fun Element.attr(name: String): String = getAttributeNS(android, name)

    private val application get() = manifest.children("application").single()

    @Test
    fun theTileServiceIsReservedToTheSystem() {
        val tile = application.children("service").single { it.attr("name") == ".VoiceNoteTileService" }
        assertEquals("true", tile.attr("exported"))
        assertEquals("android.permission.BIND_QUICK_SETTINGS_TILE", tile.attr("permission"))
        assertEquals("@string/voice_tile_label", tile.attr("label"))
        assertEquals("@drawable/ic_tile_mic", tile.attr("icon"))
        val actions = tile.children("intent-filter").flatMap { f -> f.children("action").map { it.attr("name") } }
        assertEquals(listOf("android.service.quicksettings.action.QS_TILE"), actions)
    }

    @Test
    fun thePanelIsPrivateAndLeavesNoTrace() {
        val panel = application.children("activity").single { it.attr("name") == ".VoiceNoteActivity" }
        assertEquals("false", panel.attr("exported"))
        assertEquals("true", panel.attr("noHistory"))
        assertEquals("true", panel.attr("excludeFromRecents"))
        assertEquals("", panel.attr("taskAffinity"))
        assertTrue(panel.children("intent-filter").isEmpty())
    }

    @Test
    fun voiceNotesAddOnlyTheMicrophonePermission() {
        val permissions = manifest.children("uses-permission").map { it.attr("name").substringAfterLast('.') }.toSet()
        assertTrue("RECORD_AUDIO" in permissions)
        // Pas de service de premier plan : ni FOREGROUND_SERVICE ni FOREGROUND_SERVICE_MICROPHONE.
        assertTrue(permissions.none { it.startsWith("FOREGROUND_SERVICE") }, "$permissions")
    }
}
