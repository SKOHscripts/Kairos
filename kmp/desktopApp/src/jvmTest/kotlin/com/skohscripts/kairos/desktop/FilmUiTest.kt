package com.skohscripts.kairos.desktop

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.runSkikoComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.skohscripts.kairos.core.model.BlockKind
import com.skohscripts.kairos.core.model.BlockRecurrence
import com.skohscripts.kairos.core.model.KairosSnapshot
import com.skohscripts.kairos.core.model.Settings
import com.skohscripts.kairos.core.model.Task
import com.skohscripts.kairos.core.model.TaskStatus
import com.skohscripts.kairos.core.model.TimeBlock
import com.skohscripts.kairos.core.model.WorkSession
import com.skohscripts.kairos.data.KairosRepository
import com.skohscripts.kairos.data.KairosStore
import com.skohscripts.kairos.ui.KairosApp
import com.skohscripts.kairos.ui.Platform
import com.skohscripts.kairos.ui.app.AppServices
import com.skohscripts.kairos.ui.app.ChronoNotifier
import com.skohscripts.kairos.ui.app.FileService
import com.skohscripts.kairos.ui.app.NotifyState
import com.skohscripts.kairos.ui.navigation.Destination
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import java.io.File
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.fail
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * Les écrans du film (docs/spec/film.md) : la vue Jour d'un téléphone, hors écran, sur une journée inventée à une heure
 * figée, en anglais. Chaque PR vérifie ici que l'application montre toujours ce que dit le film. La commande
 * `kmp/tools/film/film.mjs` lance ce test avec `FILM_OUT=<dossier>` : il y écrit en plus l'image de chaque vue (3 px par dp)
 * et la place des textes que le film montre, en dp.
 */
@OptIn(ExperimentalTestApi::class)
class FilmUiTest {
    private val today = LocalDate(2027, 1, 12) // un mardi
    private val out = System.getenv("FILM_OUT")?.let(::File)

    /** Une vue : son état de la journée, et les textes qu'il faut y trouver ; le film souligne ce que dit [marks]. */
    private class View(
        val name: String, val state: State, val texts: Map<String, String>, val marks: Map<String, String> = emptyMap(),
        val report: Int? = null, val dark: Boolean = false, val sheet: Boolean = false,
    )

    /** [learning] : le rapport n'a pas de durée saisie, le modèle la donne ; [call] : l'appel de 10 h est posé ; [zoom] : taille du texte. */
    private class State(val hour: Int, val minute: Int, val tasks: Int = 7, val learning: Boolean = false, val call: Boolean = false, val done: Boolean = false, val zoom: Int = 115)

    private val now = mapOf("top" to "GTD step 5 · Engage", "end" to "Timer alerts are on.")
    private val views = listOf(
        View("empty", State(8, 55, tasks = 0), mapOf("hours" to "9:00", "lunch" to "12:00 · Lunch", "meeting" to "15:00 · Project meeting")),
        View(
            "typed", State(8, 55), now + mapOf("hours" to "9:00", "title" to "Up next: Send the quote to Nadia (09:00)"),
            mapOf("title" to "Send the quote to Nadia"), report = 45,
        ),
        View("learned", State(8, 55, learning = true), mapOf("hours" to "9:00", "learned" to "~1 h 30"), report = 90),
        View(
            "call", State(8, 55, learning = true, call = true),
            mapOf("hours" to "9:00", "call" to "10:00 · Client call", "learned" to "~1 h 30", "day" to "Your day", "fits" to "It fits before 18:00."),
            mapOf("fits" to "It fits before 18:00."), report = 90,
        ),
        View(
            "sheet", State(8, 55, learning = true),
            mapOf(
                "title" to "Machine-learning estimate", "use" to "Use 1 h 30 (between 1 h 15 and 1 h 35)",
                "similar" to "Write the July activity report: 1 h 20, 59% similar", "third" to "Write the May activity report: 1 h 25, 58% similar",
            ),
            mapOf("use" to "Use 1 h 30"), sheet = true,
        ),
        // À 100 % : à 115 %, « Time slot / deep work » passe sur deux lignes dans son segment.
        View(
            "evening", State(18, 0, done = true, zoom = 100), now + mapOf("rest" to "The rest of your day", "done" to "Done today: 7 · worked", "nothing" to "Nothing to do for now."),
            mapOf("done" to "Done today: 7"), dark = true,
        ),
    )

    /** film R5: the app still shows each text of the film, on 47 open tasks, 7 of them today; with `FILM_OUT`, writes the pictures. */
    @Test
    fun theAppShowsWhatTheFilmSays() {
        val locale = Locale.getDefault()
        val zone = java.util.TimeZone.getDefault()
        try {
            Locale.setDefault(Locale.US)
            java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("UTC"))
            val open = snapshot(views[1].state).tasks.filter { it.status == TaskStatus.TODO }.map { it.title }
            assertEquals(listOf(47, 47), listOf(open.size, open.toSet().size))
            write("tasks.json", buildJsonObject { putJsonArray("open") { open.forEach { add(JsonPrimitive(it)) } } }.toString().encodeToByteArray())
            views.forEach(::draw)
        } finally {
            Locale.setDefault(locale)
            java.util.TimeZone.setDefault(zone)
        }
    }

    private fun write(name: String, bytes: ByteArray) {
        if (out != null) File(out.apply { mkdirs() }, name).writeBytes(bytes)
    }

    private fun draw(view: View) {
        val density = if (out != null) 3f else 1f
        val services = services(view.state)
        runSkikoComposeUiTest(size = Size(WIDTH * density, (if (view.sheet) SHEET_HEIGHT else HEIGHT) * density), density = Density(density)) {
            val sheet = if (view.sheet) services.repository.snapshot.value.tasks.first { it.title == REPORT }.id else null
            setContent { KairosApp(Platform.ANDROID, Destination.DAY, systemDark = view.dark, showcaseTaskId = sheet) { services } }
            // Le modèle apprend hors de la composition : on attend ce que la vue doit dire, au plus dix secondes.
            try {
                waitUntil(timeoutMillis = 10_000) { nodes().let { all -> view.texts.values.all { find(all, it) != null } } }
            } catch (_: ComposeTimeoutException) {
                val all = nodes()
                fail("${view.name} : l'application ne montre plus « ${view.texts.values.first { find(all, it) == null }} »")
            }
            waitForIdle()
            val all = nodes()
            val places = buildJsonObject {
                putJsonObject("places") {
                    view.texts.forEach { (name, text) ->
                        val node = find(all, text)!!
                        putJsonObject(name) {
                            put("text", text)
                            box(node.boundsInWindow, density)
                            view.marks[name]?.let { mark -> putJsonArray("lines") { lines(node, mark).forEach { addJsonObject { box(it, density) } } } }
                        }
                    }
                }
                if (view.state.tasks > 0 && !view.state.done && !view.sheet) {
                    val plan = plan(all)
                    assertEquals(view.report, plan.first { it.first == REPORT }.third, view.name)
                    putJsonArray("tasks") { plan.forEach { (title, from, long) -> addJsonObject { put("title", title); put("from", from); put("long", long) } } }
                }
            }
            if (out != null) {
                write("${view.name}.json", places.toString().encodeToByteArray())
                val root = onAllNodes(isRoot()).let { it[it.fetchSemanticsNodes().size - 1] }
                write("${view.name}.png", Image.makeFromBitmap(root.captureToImage().asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)!!.bytes)
            }
        }
    }

    /** Les nœuds qui portent un texte, ceux d'une fiche ouverte d'abord. */
    private fun SkikoComposeUiTest.nodes(): List<Pair<SemanticsNode, String>> = buildList {
        fun walk(node: SemanticsNode) {
            node.config.getOrNull(SemanticsProperties.Text)?.let { add(node to it.joinToString(" ") { text -> text.text }) }
            node.children.forEach(::walk)
        }
        onAllNodes(isRoot(), useUnmergedTree = true).fetchSemanticsNodes().reversed().forEach(::walk)
    }

    private fun find(all: List<Pair<SemanticsNode, String>>, text: String): SemanticsNode? =
        (all.firstOrNull { it.second == text } ?: all.firstOrNull { text in it.second })?.first

    /** La place de [mark] dans le texte du nœud, ligne par ligne. */
    private fun lines(node: SemanticsNode, mark: String): List<Rect> {
        val layouts = mutableListOf<TextLayoutResult>()
        node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(layouts)
        val layout = layouts.single()
        val start = layout.layoutInput.text.text.indexOf(mark)
        val origin = node.boundsInWindow.topLeft
        return (start until start + mark.length).groupBy { layout.getLineForOffset(it) }.values.map { offsets ->
            offsets.map { layout.getBoundingBox(it) }.reduce { a, b -> Rect(a.left, a.top, maxOf(a.right, b.right), maxOf(a.bottom, b.bottom)) }.translate(origin)
        }
    }

    private fun JsonObjectBuilder.box(r: Rect, density: Float) {
        put("x", r.left / density)
        put("y", r.top / density)
        put("w", r.width / density)
        put("h", r.height / density)
    }

    /** Le plan que montre « Aujourd'hui, dans l'ordre » : titre, début en minutes depuis 9 h, durée en minutes. */
    private fun plan(all: List<Pair<SemanticsNode, String>>): List<Triple<String, Int, Int>> = day.map { task ->
        val at = all.indexOfFirst { it.second.matches(Regex("\\d\\d:\\d\\d +${Regex.escape(task.title)}")) }
        if (at < 0) fail("« ${task.title} » n'a pas de créneau")
        val (h, m) = all[at].second.take(5).split(":").map(String::toInt)
        // Sous le titre : « Administration · 20 min · due Jan 12 », ou la durée du modèle, seule : « ~1 h 30 ».
        val long = all.drop(at + 1).take(6).flatMap { it.second.split(" · ") }.firstNotNullOf { Regex("~?(?:(\\d+) h(?: (\\d+))?|(\\d+) min)").matchEntire(it) }
        val (hours, rest, minutes) = long.destructured
        Triple(task.title, (h - 9) * 60 + m, listOf(hours, "0").first { it != "" }.toInt() * 60 + listOf(rest, minutes, "0").first { it != "" }.toInt())
    }

    // --- La journée inventée -------------------------------------------------------------------------------------------

    private class Planned(val title: String, val priority: Int, val points: Int, val minutes: Int, val type: String, val due: Int?, val start: Pair<Int, Int>, val real: Int)

    /** Les sept tâches du jour ; [Planned.start] et [Planned.real] : le chrono qu'elles ont le soir. */
    private val day = listOf(
        Planned("Prepare the client demo", 0, 3, 50, "Meeting", 1, 9 to 31, 52),
        Planned("Send the quote to Nadia", 0, 2, 20, "Administration", 0, 9 to 2, 18),
        Planned("Review the contract", 1, 2, 45, "Documentation", 2, 10 to 25, 41),
        Planned("Pay the electricity bill", 1, 1, 10, "Administration", 1, 9 to 21, 9),
        Planned(REPORT, 1, 3, 45, "Documentation", 3, 13 to 6, 88),
        Planned("Answer the supplier", 1, 2, 30, "Administration", 4, 11 to 8, 33),
        Planned("Book the dentist", 2, 1, 10, "Administration", null, 14 to 36, 8),
    )

    /** Les quarante autres, prévues plus tard : elles ne font que passer au début du film. */
    private val later = listOf(
        "Order a new office chair", "Plan the spring newsletter", "Clean up the shared folder", "Renew the passport",
        "Compare the energy offers", "Sort the holiday photos", "Update the price list", "Read the survey results",
        "Prepare the team workshop", "Book the summer train tickets", "Archive last year’s invoices", "Call the plumber back",
        "Rewrite the welcome email", "Check the car insurance", "Find a gift for Emma", "Test the new camera",
        "Draft the job offer", "Replace the smoke detector", "Update the online profile", "Finish the online course",
        "Print the family album", "Ask for a second quote", "Review the travel policy", "Repair the bike light",
        "Plan the garden", "Back up the old laptop", "Write to the landlord", "Learn the new accounting tool",
        "Prepare the tax return", "List the books to give away", "Follow up with the printer", "Choose the new logo",
        "Clear the attic", "Update the emergency contacts", "Try the bread recipe", "Prepare the budget meeting",
        "Cancel the old phone plan", "Translate the brochure", "Tidy the kitchen shelves", "Set up the shared calendar",
    )

    /** Le passé dont le modèle apprend : des tâches faites, chronométrées, et leur durée réelle en minutes. */
    private val past = listOf(
        "Write the May activity report" to 85, "Write the June activity report" to 95, "Write the July activity report" to 80,
        "Write the August activity report" to 90, "Write the September activity report" to 100, "Write the access audit report" to 85,
        "Write the load testing report" to 90, "Write the annual report" to 95, "Pay the water bill" to 10, "Pay the phone bill" to 8,
        "Pay the rent" to 10, "Answer the insurance" to 25, "Answer the accountant" to 30, "Answer the school" to 20,
        "Review the lease contract" to 45, "Review the supplier contract" to 50, "Review the service contract" to 40,
    )

    private fun at(hour: Int, minute: Int = 0, date: LocalDate = today) = LocalDateTime(date, LocalTime(hour, minute))
    private fun instant(hour: Int, minute: Int = 0, date: LocalDate = today) = at(hour, minute, date).toInstant(TimeZone.UTC)
    private fun ago(days: Int) = today.minus(DatePeriod(days = days))
    private fun ahead(days: Int) = today.plus(DatePeriod(days = days))

    private fun snapshot(state: State): KairosSnapshot {
        val tasks = mutableListOf<Task>()
        val sessions = mutableListOf<WorkSession>()
        val created = instant(9, 0, ago(4))
        fun timed(task: Task, start: Instant, minutes: Int) {
            sessions += WorkSession(sessions.size + 1L, task.id, start, start + minutes.minutes, start)
        }
        day.take(state.tasks).forEachIndexed { i, t ->
            val task = Task(
                id = tasks.size + 1L, title = t.title, priority = t.priority, fibonacciPoints = t.points, taskType = t.type,
                estimatedMinutes = t.minutes.takeUnless { state.learning && t.title == REPORT }, deadline = t.due?.let(::ahead),
                status = if (state.done) TaskStatus.DONE else TaskStatus.TODO, createdAt = created, updatedAt = if (state.done) instant(9 + i, 50) else created,
            )
            tasks += task
            if (state.done) timed(task, instant(t.start.first, t.start.second), t.real)
        }
        later.forEachIndexed { i, title ->
            tasks += Task(
                id = tasks.size + 1L, title = title, priority = 2, fibonacciPoints = listOf(1, 2, 3, 5)[i % 4], taskType = "Administration",
                estimatedMinutes = listOf(15, 30, 45, 60)[i % 4], scheduledDate = ahead(2 + i % 20), createdAt = created, updatedAt = created,
            )
        }
        past.forEachIndexed { i, (title, minutes) ->
            val date = ago(4 + 3 * i)
            val task = Task(
                id = tasks.size + 1L, title = title, priority = 2, fibonacciPoints = if (minutes >= 80) 3 else if (minutes > 10) 2 else 1,
                taskType = if (title.startsWith("Write") || title.startsWith("Review")) "Documentation" else "Administration",
                status = TaskStatus.DONE, createdAt = instant(9, 0, date.minus(DatePeriod(days = 1))), updatedAt = instant(16, 0, date),
            )
            tasks += task
            timed(task, instant(14, 0, date), minutes)
        }
        val blocks = listOfNotNull(
            TimeBlock(1, "Lunch", at(12), at(13), BlockKind.BUSY, BlockRecurrence.DAILY, created),
            TimeBlock(2, "Project meeting", at(15), at(16), BlockKind.BUSY, createdAt = created),
            if (state.call) TimeBlock(3, "Client call", at(10), at(11), BlockKind.BUSY, createdAt = created) else null,
        )
        val settings = Settings(taskTypes = Settings.DEFAULT_TASK_TYPES_EN, uiStyle = Settings.UI_STYLE_CADRAN, textZoom = state.zoom)
        return KairosSnapshot(tasks = tasks, timeBlocks = blocks, workSessions = sessions, settings = settings)
    }

    private fun services(state: State): AppServices = runBlocking {
        val clock = object : Clock { override fun now() = instant(state.hour, state.minute) }
        val store = KairosStore.open(JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY))
        val repository = KairosRepository.open(store, examples = { snapshot(state) }, clock = clock, timeZone = TimeZone.UTC)
        val files = object : FileService {
            override suspend fun saveText(suggestedName: String, text: String) = false
            override suspend fun openText(): String? = null
        }
        val notifier = object : ChronoNotifier { override val state = MutableStateFlow(NotifyState.ACTIVE) }
        AppServices(repository, files, { _, _ -> }, clock = clock, notifier = notifier)
    }

    private companion object {
        const val REPORT = "Write the quarterly report"

        /** Un téléphone de 412 dp, assez haut pour que toute la page tienne dans l'image. */
        const val WIDTH = 412
        const val HEIGHT = 3600
        const val SHEET_HEIGHT = 2600
    }
}
