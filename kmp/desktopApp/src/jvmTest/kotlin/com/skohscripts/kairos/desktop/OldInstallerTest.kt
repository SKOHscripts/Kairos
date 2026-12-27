package com.skohscripts.kairos.desktop

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import java.io.File
import java.util.Collections
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/**
 * Un `.msi` d'avant la 4.12.0 resté à côté de la version du Microsoft Store ou d'une copie portable (docs/spec/windows-data.md).
 * `reg.exe` est remplacé ; le vrai tourne dans `packaging/windows/test-data.ps1`.
 */
class OldInstallerTest {
    private val root = createTempDirectory("old-msi").toFile()
    private val log: MutableList<String> = Collections.synchronizedList(mutableListOf())
    private val commands = mutableListOf<List<String>>()

    private val kairos = """HKCU\Software\Corentin Michel\Kairos"""
    private val value = "RM_RF48431AECBD69377EA800D62616352F20"
    private val old = listOf("3.0.0", "4.11.99").map { """HKEY_CURRENT_USER\Software\Corentin Michel\Kairos\$it""" }

    @AfterTest
    fun clean() {
        root.deleteRecursively()
    }

    /** Un registre où les versions [noted] ont la valeur : répond comme `reg.exe`, qui rend 1 quand il ne trouve rien. */
    private fun registry(noted: MutableList<String>) = SecretProcessRunner { command, _ ->
        commands += command
        when {
            command[2] == "HKCU" -> SecretProcessResult(0, """HKEY_CURRENT_USER\Software""")
            command[1] == "delete" -> SecretProcessResult(if (noted.remove(command[2])) 0 else 1, "")
            noted.isEmpty() -> SecretProcessResult(1, "Fin de la recherche : 0 correspondance(s) trouvée(s).")
            else -> SecretProcessResult(0, noted.joinToString("") { "$it\r\n    $value    REG_SZ    C:\\Zoé\\Kairos\\\r\n\r\n" } + "Fin")
        }
    }

    private fun dangerousAfter(runner: SecretProcessRunner): Boolean {
        log.clear()
        return OldInstaller(root, log::add, runner).apply { disarm() }.dangerous.value
    }

    /** windows-data R7: the Microsoft Store version and the portable copies, on Windows only. */
    @Test
    fun onlyTheStoreVersionAndThePortableCopiesOfWindowsDisarm() {
        assertNotNull(OldInstaller.detect(beside = true, root, log::add, "Windows 11"))
        // Installée par son .msi, corrigé : il l'a fait en s'installant. Paquet AUR, copie portable de Linux : pas de .msi.
        assertNull(OldInstaller.detect(beside = false, root, log::add, "Windows 11"))
        assertNull(OldInstaller.detect(beside = true, root, log::add, "Linux"))
    }

    /** windows-data R7: the one value of each version that has it, and nothing else; the log says how many, none included. */
    @Test
    fun theValueOfEachVersionIsRemovedAndNothingElse() {
        File(root, "Kairos.exe").writeText("")
        val registry = registry(old.toMutableList())
        assertEquals(false, dangerousAfter(registry))
        assertEquals(listOf("old-msi disarmed 2"), log)
        assertEquals(true, commands.all { it.first().endsWith("""\System32\reg.exe""") })
        assertEquals(
            listOf(listOf("query", "HKCU"), listOf("query", kairos, "/s", "/v", value)) +
                old.map { listOf("delete", it, "/v", value, "/f") },
            commands.map { it.drop(1) },
        )
        assertEquals(false, dangerousAfter(registry))
        assertEquals(listOf("old-msi disarmed 0"), log)
    }

    /** windows-data R8: whatever keeps `reg.exe` from doing it warns when the program of an old version is there. */
    @Test
    fun aFailureWarnsBesideTheProgramOfAnOldVersion() {
        File(root, "Kairos.exe").writeText("")
        val works = registry(old.toMutableList())
        val failures = mapOf(
            "absent, or stopped after its time" to SecretProcessRunner { _, _ -> null },
            "forbidden by a policy: the code of a search that finds nothing" to SecretProcessRunner { _, _ -> SecretProcessResult(1, "") },
            "value refused" to SecretProcessRunner { command, input ->
                if (command[1] == "delete") SecretProcessResult(1, "") else works.run(command, input)
            },
            "unexpected answer" to SecretProcessRunner { _, _ -> SecretProcessResult(0, "") },
        )
        for ((why, runner) in failures) {
            assertEquals(true, dangerousAfter(runner), why)
            assertEquals(listOf("old-msi failed"), log, why)
        }
    }

    /** windows-data R8: only the log when nothing shows that an old version is there, or when that program is a portable copy. */
    @Test
    fun aFailureOnlyGoesToTheLogWithoutTheProgramOfAnOldVersion() {
        assertEquals(false, dangerousAfter { _, _ -> null })
        assertEquals(listOf("old-msi failed"), log)
        File(root, "Kairos.exe").writeText("")
        File(root, "app").mkdirs()
        File(root, "app/${PortableCopy.MARKER}").writeText("")
        assertEquals(false, dangerousAfter { _, _ -> null })
        assertEquals(listOf("old-msi failed"), log)
    }

    /** windows-data R7, R8: opening the data does it once, and the interface learns that it failed. */
    @Test
    fun openingTheDataDisarmsAndTellsTheInterface() = runBlocking<Unit> {
        File(root, "Kairos.exe").writeText("")
        val services = DesktopServices.open(File(root, "v3"), oldInstaller = OldInstaller(root, log::add) { _, _ -> null })
        withTimeout(10_000) { assertNotNull(services.oldInstaller).first { it } }
        assertEquals(listOf("old-msi failed"), log)
        assertNull(DesktopServices.open(File(root, "other")).oldInstaller)
    }
}
