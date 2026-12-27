package com.skohscripts.kairos.desktop

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.File

/**
 * Une version d'avant la 4.12.0, installée par son `.msi` et restée à côté de la version du Microsoft Store ou d'une copie portable
 * (docs/spec/windows-data.md) : quand on la retire, elle vide le dossier noté dans la valeur [VALUE] du registre, celui des données.
 * Sans cette valeur, elle ne retire que son programme.
 */
class OldInstaller internal constructor(
    /** `%LOCALAPPDATA%\Kairos` : les données, et le programme de ces versions. */
    private val root: File,
    private val log: (String) -> Unit,
    /** Celui des secrets : arguments en liste, jamais de shell, et un processus arrêté au bout de 10 s. */
    private val runner: SecretProcessRunner = SystemSecretProcessRunner,
) {
    private val failed = MutableStateFlow(false)

    /** Vrai quand une ancienne version est là et que [disarm] n'a pas pu la rendre inoffensive. */
    val dangerous: StateFlow<Boolean> = failed

    /** Retire la valeur de chaque version, jamais une clé ni autre chose ; la moindre surprise l'arrête. Pas pour le fil d'interface. */
    fun disarm() {
        val done = runCatching {
            // Une stratégie peut interdire `reg.exe` : il rend alors 1, comme quand il ne trouve rien. HKCU, elle, existe toujours.
            check(reg("query", "HKCU").exitCode == 0)
            val found = reg("query", KEY, "/s", "/v", VALUE)
            // Le reste de la réponse est traduit, dans la page de codes de Windows ; pas le nom des clés.
            val versions = found.output.lines().filter { it.startsWith("HKEY_CURRENT_USER\\") }
            check(found.exitCode == if (versions.isEmpty()) 1 else 0)
            versions.forEach { check(reg("delete", it, "/v", VALUE, "/f").exitCode == 0) }
            versions.size
        }
        log(done.fold({ "old-msi disarmed $it" }, { "old-msi failed" }))
        // Sans programme dans ce dossier, rien ne dit qu'il y ait une ancienne version ; avec le marqueur, c'est une copie portable.
        failed.value = done.isFailure && File(root, "Kairos.exe").isFile && !File(root, "app/${PortableCopy.MARKER}").isFile
    }

    private fun reg(vararg arguments: String): SecretProcessResult =
        checkNotNull(runner.run(listOf("${System.getenv("SystemRoot")}\\System32\\reg.exe", *arguments), ""))

    companion object {
        /** Clé des versions d'avant la 4.12.0 seulement (une version corrigée a la sienne) : figée par `validate_identity.py`. */
        private const val KEY = """HKCU\Software\Corentin Michel\Kairos"""
        private const val VALUE = "RM_RF48431AECBD69377EA800D62616352F20"

        /** `null` hors de Windows, et pour la version installée par un `.msi` corrigé ([beside] faux) : il s'en est chargé. */
        fun detect(beside: Boolean, root: File, log: (String) -> Unit, osName: String = System.getProperty("os.name")): OldInstaller? =
            if (beside && osName.lowercase().startsWith("windows")) OldInstaller(root, log) else null
    }
}
