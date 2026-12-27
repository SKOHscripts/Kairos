package com.skohscripts.kairos.web

import com.skohscripts.kairos.ui.app.DemoSource
import com.skohscripts.kairos.ui.app.openDemo
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import app.cash.sqldelight.driver.worker.WebWorkerDriver
import com.skohscripts.kairos.core.ExampleData
import com.skohscripts.kairos.core.KairosBuild
import com.skohscripts.kairos.core.model.KairosSnapshot
import com.skohscripts.kairos.data.ExportCodec
import com.skohscripts.kairos.data.KairosRepository
import com.skohscripts.kairos.data.KairosStore
import com.skohscripts.kairos.ui.app.AppServices
import com.skohscripts.kairos.ui.app.BackupStore
import com.skohscripts.kairos.ui.app.BrowserConnections
import com.skohscripts.kairos.ui.app.BrowserSecrets
import com.skohscripts.kairos.ui.app.ConnectionWatcher
import com.skohscripts.kairos.ui.app.DefaultOnlineConnections
import com.skohscripts.kairos.ui.app.FileService
import com.skohscripts.kairos.core.sync.Stamp
import com.skohscripts.kairos.ui.app.LinkHash
import com.skohscripts.kairos.ui.app.LinkedFileSync
import com.skohscripts.kairos.ui.app.LinkedMerge
import com.skohscripts.kairos.ui.app.LinkedFileState
import com.skohscripts.kairos.ui.app.LinkedStorage
import com.skohscripts.kairos.ui.app.OpenedFile
import com.skohscripts.kairos.ui.app.mimeOf
import kotlinx.browser.window
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.await
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import org.w3c.dom.Worker
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.time.Clock

/**
 * Services de la version web (docs/spec/export-import.md § Web version).
 *
 * La base SQLite vit **en mémoire** dans un worker (sql.js). La persistance
 * est un instantané JSON (le format d'export) écrit à chaque changement dans
 * l'OPFS (`kairos.json`) et, s'il y en a un, dans le fichier lié. Au
 * lancement, l'instantané est rechargé depuis l'OPFS, ou depuis le fichier lié
 * si le navigateur a perdu l'OPFS.
 */
object WebServices {
    private const val DATA_FILE = "kairos.json"

    /** « À revoir » et la dernière fusion de ce navigateur (docs/spec/synchronisation.md § Précisions (étape 7)). */
    internal const val EXTRAS_FILE = "kairos-sync.json"
    private val BACKUPS = BackupStore { name, text -> KairosWeb.opfsBackup(name, text, 10).await<JsAny?>() }

    suspend fun open(): AppServices {
        // Page où le navigateur ne garde rien (HTTP simple hors localhost, fenêtre de navigation privée) : on le dit, on n'écrit
        // rien (export-import.md R19, R20).
        val nothingKept = LinkedFileState.ofPage(KairosWeb.storageState().await<JsString>().toString())
        runCatching { KairosWeb.persist().await<JsBoolean>() }
        val clock = Clock.System
        val storage = WebLinkedStorage(clock, DATA_FILE)

        var stored = KairosWeb.opfsRead(DATA_FILE).await<JsString?>()?.toString()
        val link = if (KairosWeb.linkSupported()) KairosWeb.linkState().await<JsString>().toString() else "unsupported"
        if (stored == null && link.startsWith("granted:")) stored = KairosWeb.linkRead().await<JsString?>()?.toString()
        // Un instantané illisible fait échouer l'ouverture (écran d'erreur) plutôt que
        // de repartir de zéro et d'écraser les données au premier changement.
        val synced = stored?.let { ExportCodec.decodeSynced(it) }
        val snapshot: KairosSnapshot? = synced?.snapshot
        val restorePending = snapshot == null && link.startsWith("prompt:")

        val opened = KairosStore.open(WebWorkerDriver(Worker("kairos-sqljs.worker.js")))
        val repository = KairosRepository(opened.database, clock) { storage.persist(it) }
        storage.attach(repository, BACKUPS)
        val language = window.navigator.language
        when {
            // L'instantané porte l'état de synchronisation de ce navigateur (identité, marques) : il le garde d'un chargement à l'autre.
            synced != null && synced.data.device != Stamp.LEGACY_DEVICE -> {
                repository.restoreSynced(synced)
                // « À revoir » et la dernière fusion : locaux, dans leur propre fichier de l'OPFS.
                KairosWeb.opfsRead(EXTRAS_FILE).await<JsString?>()?.toString()?.let { repository.importSyncExtras(it) }
            }
            snapshot != null -> repository.replaceAll(snapshot)
            // Pays des fériés : la région de `navigator.language` (« fr-BE » → « BE » ; sans région, aucun ; docs/spec/jours-feries.md).
            else -> repository.replaceAll(ExampleData.snapshot(clock.todayIn(TimeZone.currentSystemDefault()), clock.now(), language, language.split('-', '_').getOrNull(1).orEmpty()))
        }
        storage.start(link, restorePending, repository.snapshot.value, nothingKept)

        // Lien ICS (docs/spec/connexions-en-ligne.md § Web) : les connexions ne sont pas dans l'instantané ; elles reviennent de leur
        // propre fichier de l'OPFS, rattachées par le nom du calendrier, avant que leur réécriture ne commence.
        val secrets = BrowserSecrets()
        val scope = MainScope()
        runCatching { BrowserConnections.restore(repository, secrets, KairosWeb.opfsRead(BrowserConnections.FILE).await<JsString?>()?.toString()) }
        BrowserConnections.keep(scope, repository, secrets) { KairosWeb.opfsWrite(BrowserConnections.FILE, it).await<JsAny?>() }
        val online = DefaultOnlineConnections(repository, BACKUPS, WebHttp, secrets, scope, now = { clock.now() }, browser = true)
        scope.launch {
            online.purgeOrphans()
            ConnectionWatcher(online.sync, scope, now = { clock.now() }, active = ::pageVisible).start()
        }

        return AppServices(
            repository = repository,
            files = BrowserFiles,
            backups = BACKUPS,
            dataLocation = null,
            linkedStorage = storage,
            clock = clock,
            notifier = WebNotifier,
            // Ni instantané ni fichier lié en attente : premier passage dans ce navigateur.
            firstLaunch = snapshot == null && !restorePending,
            systemLanguage = language,
            applyLanguage = { KairosWeb.setLanguage(it) },
            // Démonstration jetable (docs/spec/visite-guidee.md § Visite interactive) : un worker neuf, dont la base sql.js est
            // en mémoire et distincte de celle que l'OPFS conserve ; le fermer termine le worker.
            deviceLabel = "Web",
            demo = DemoSource { lang ->
                val driver = WebWorkerDriver(Worker("kairos-sqljs.worker.js"))
                openDemo(KairosStore.open(driver), lang, close = { driver.close() }, clock = clock)
            },
            // Conseils au bon moment (docs/spec/conseils.md).
            tips = true,
            online = online,
            connectionSync = online.sync,
            images = WebImages,
            // Notes vocales (docs/spec/notes-vocales.md § Web).
            voice = WebVoice,
        )
    }
}

/** Export : téléchargement ; import : sélecteur de fichier du navigateur. */
private object BrowserFiles : FileService {
    override suspend fun saveText(suggestedName: String, text: String): Boolean {
        KairosWeb.download(suggestedName, text, mimeOf(suggestedName))
        return true
    }

    /** PNG par Skia (le moteur de rendu de Compose dans le navigateur), puis téléchargement. */
    @OptIn(ExperimentalEncodingApi::class)
    override suspend fun saveImage(suggestedName: String, image: ImageBitmap): Boolean {
        val png = checkNotNull(Image.makeFromBitmap(image.asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)) { "encodage PNG" }.bytes
        // Base64 : une chaîne passe la frontière wasm/JS sans recopie octet par octet.
        KairosWeb.downloadBase64(suggestedName, Base64.encode(png), "image/png")
        return true
    }

    override suspend fun openText(): String? = KairosWeb.pickText().await<JsString?>()?.toString()
}

/**
 * Fichier lié du navigateur (docs/spec/synchronisation.md § Fichier lié : cycle) : même contrat et même passe ([LinkedMerge])
 * que le bureau et Android, par l'API File System Access. L'instantané de l'OPFS (`kairos.json`) reste la persistance complète
 * du navigateur, avec son état de synchronisation, et ne se fusionne jamais : seul le fichier lié se fusionne.
 */
private class WebLinkedStorage(private val clock: Clock, private val dataFile: String) : LinkedStorage {
    private lateinit var repository: KairosRepository
    private lateinit var engine: LinkedMerge
    private val mutable = MutableStateFlow<LinkedFileState>(LinkedFileState.NotLinked)
    override val state: StateFlow<LinkedFileState> = mutable.asStateFlow()
    override val browser: Boolean = true

    private val scope = MainScope()
    private val lock = Mutex()

    /** Faux tant que des données attendent d'être rechargées du fichier lié : rien n'est écrit. */
    private var persisting = false
    private var dirty = false
    private var pendingName: String? = null
    private var inPass = false

    fun attach(repository: KairosRepository, backups: BackupStore) {
        this.repository = repository
        engine = LinkedMerge(repository, clock, "Web", backups)
        // « À revoir » change aussi sans nouvel état (« Garder celle-ci », « Tout garder ») : son fichier suit la liste.
        scope.launch {
            combine(repository.syncReview, repository.lastMerge) { _, _ -> }.collect {
                if (!persisting) return@collect
                val text = repository.exportSyncExtras() ?: return@collect
                runCatching { KairosWeb.opfsWrite(WebServices.EXTRAS_FILE, text).await<JsAny?>() }
            }
        }
    }

    suspend fun start(link: String, restorePending: Boolean, current: KairosSnapshot, nothingKept: LinkedFileState? = null) {
        if (nothingKept != null) {
            // Rien ne serait gardé : ni écriture (persisting reste faux), ni relecture d'un fichier lié.
            mutable.value = nothingKept
            return
        }
        mutable.value = when {
            link == "unsupported" -> LinkedFileState.Unsupported
            link == "none" -> LinkedFileState.NotLinked
            link.startsWith("granted:") -> LinkedFileState.Linked(link.substringAfter(':'))
            else -> LinkedFileState.NeedsPermission(link.substringAfter(':'), restorePending)
        }
        persisting = !restorePending
        if (persisting) persist(current)
        // Relecture toutes les minutes, l'onglet visible seulement (aucun calcul dans un onglet caché).
        scope.launch {
            while (isActive) {
                delay(LinkedFileSync.POLL_MS)
                if (pageVisible()) lock.withLock { pass() }
            }
        }
    }

    private fun encodeLocal(snapshot: KairosSnapshot) = ExportCodec.encode(snapshot, KairosBuild.VERSION_NAME, clock.now(), repository.sync.value)

    /** Chaque nouvel état : l'instantané de l'OPFS, puis une passe sur le fichier lié (sauf l'état publié par une fusion). */
    suspend fun persist(snapshot: KairosSnapshot) {
        if (!persisting) return
        try {
            KairosWeb.opfsWrite(dataFile, encodeLocal(snapshot)).await<JsAny?>()
        } catch (e: Throwable) {
            mutable.value = LinkedFileState.SaveFailed(e.message ?: e.toString())
            return
        }
        val current = mutable.value
        if (current is LinkedFileState.SaveFailed) mutable.value = LinkedFileState.NotLinked
        if (inPass && snapshot === repository.mergedSnapshot) return
        dirty = true
        // Hors du verrou : une fusion en cours publie elle-même un état, qui repasse ici.
        if (current is LinkedFileState.Linked) scope.launch { lock.withLock { pass() } }
    }

    /** Une passe (sous [lock]) : lire le fichier lié, fusionner, écrire si besoin ; même logique que `LinkedFileSync`. */
    private suspend fun pass(confirmed: Boolean = false, force: Boolean = false) {
        val name = when (val s = mutable.value) {
            is LinkedFileState.Linked -> s.name
            is LinkedFileState.NeedsConfirmation -> if (confirmed) s.name else return
            is LinkedFileState.Unreadable -> if (force) s.name else return
            else -> return
        }
        val text = KairosWeb.linkRead().await<JsString?>()?.toString()
        if (text == null) {
            mutable.value = LinkedFileState.NeedsPermission(name, restore = false)
            return
        }
        val known = KairosWeb.linkHashGet().await<JsString?>()?.toString()
        val pending = dirty
        dirty = false
        inPass = true
        val result = try {
            engine.pass(text, known, pending, confirmed)
        } finally {
            inPass = false
        }
        when (val step = result) {
            is LinkedMerge.Step.Done -> {
                val write = step.write
                if (write != null) {
                    if (!KairosWeb.linkWrite(write).await<JsBoolean>().toBoolean()) {
                        dirty = true
                        mutable.value = LinkedFileState.NeedsPermission(name, restore = false)
                        return
                    }
                    KairosWeb.linkHashSet(LinkHash.of(write)).await<JsAny?>()
                } else {
                    KairosWeb.linkHashSet(step.seenHash).await<JsAny?>()
                }
                mutable.value = LinkedFileState.Linked(name)
            }
            is LinkedMerge.Step.Confirm -> {
                dirty = dirty || pending
                mutable.value = LinkedFileState.NeedsConfirmation(name, step.summary)
            }
            LinkedMerge.Step.Retry -> dirty = dirty || pending
            is LinkedMerge.Step.Unreadable -> {
                dirty = dirty || pending
                mutable.value = LinkedFileState.Unreadable(name, step.reason)
            }
            LinkedMerge.Step.BackupFailed -> {
                dirty = dirty || pending
                mutable.value = LinkedFileState.SaveFailed("backup")
            }
        }
    }

    override suspend fun createFile(): Boolean {
        val text = engine.encode()
        val name = KairosWeb.linkCreate("kairos.json", text).await<JsString?>()?.toString()
            ?: return false
        KairosWeb.linkHashSet(LinkHash.of(text)).await<JsAny?>()
        mutable.value = LinkedFileState.Linked(name)
        return true
    }

    override suspend fun openFile(): OpenedFile? {
        val raw = KairosWeb.linkOpen().await<JsString?>()?.toString() ?: return null
        pendingName = raw.substringBefore('\n')
        return OpenedFile(raw.substringBefore('\n'), raw.substringAfter('\n'))
    }

    override suspend fun adoptOpened(merge: Boolean): Boolean = lock.withLock {
        if (!KairosWeb.linkAdopt().await<JsBoolean>().toBoolean()) return@withLock false
        // « Fusionner » : aucune empreinte connue, la passe fusionne le fichier ; « Remplacer » : il est la référence, et la base
        // synchronise dès maintenant pour que le remplacement qui suit reprenne les identités du fichier.
        if (!merge) engine.ensureSync()
        val text = KairosWeb.linkRead().await<JsString?>()?.toString()
        KairosWeb.linkHashSet(if (merge || text == null) "" else LinkHash.of(text)).await<JsAny?>()
        mutable.value = LinkedFileState.Linked(pendingName ?: "kairos.json")
        persisting = true
        if (merge) {
            engine.resetFailures()
            pass(confirmed = true)
        }
        true
    }

    override suspend fun authorize(): Boolean {
        val current = mutable.value as? LinkedFileState.NeedsPermission ?: return false
        if (!KairosWeb.linkAuthorize().await<JsBoolean>().toBoolean()) return false
        if (current.restore) {
            val text = KairosWeb.linkRead().await<JsString?>()?.toString() ?: return false
            // Décodé avant de lier et d'écrire : d'un fichier illisible, les exemples prendraient la place au premier changement.
            val synced = ExportCodec.decodeSynced(text)
            mutable.value = LinkedFileState.Linked(current.name)
            KairosWeb.linkHashSet(LinkHash.of(text)).await<JsAny?>()
            persisting = true
            // Données du navigateur perdues : il repart du fichier lié en reprenant ses identités (une nouvelle identité
            // d'appareil, synchronisée), sans quoi ses prochaines écritures dupliqueraient tout chez les autres appareils.
            engine.ensureSync()
            repository.replaceAll(synced.snapshot, synced.data.uids)
        } else {
            mutable.value = LinkedFileState.Linked(current.name)
            persist(repository.snapshot.value)
        }
        return true
    }

    override suspend fun unlink() {
        KairosWeb.linkForget().await<JsAny?>()
        mutable.value = LinkedFileState.NotLinked
    }

    override suspend fun overwrite() {
        val current = mutable.value as? LinkedFileState.Unreadable ?: return
        val text = engine.encode()
        if (!KairosWeb.linkWrite(text).await<JsBoolean>().toBoolean()) return
        KairosWeb.linkHashSet(LinkHash.of(text)).await<JsAny?>()
        mutable.value = LinkedFileState.Linked(current.name)
    }

    override suspend fun confirmMerge() {
        lock.withLock { if (mutable.value is LinkedFileState.NeedsConfirmation) pass(confirmed = true) }
    }

    override suspend fun cancelMerge() {
        if (mutable.value is LinkedFileState.NeedsConfirmation) unlink()
    }

    override suspend fun mergeNow() {
        lock.withLock { pass() }
    }

    override suspend fun retry() {
        lock.withLock {
            engine.resetFailures()
            pass(force = true)
        }
    }
}
