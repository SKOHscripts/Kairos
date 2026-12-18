package com.skohscripts.kairos.desktop

import com.skohscripts.kairos.ui.sync.SyncReviewDialog
import java.util.Locale
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.skohscripts.kairos.data.KairosStore
import com.skohscripts.kairos.ui.navigation.Space
import com.skohscripts.kairos.ui.navigation.NavigationLayout
import com.skohscripts.kairos.ui.navigation.AppShell
import com.skohscripts.kairos.ui.guide.demo.DemoTour
import com.skohscripts.kairos.ui.app.forDemo
import com.skohscripts.kairos.ui.app.openDemo
import com.skohscripts.kairos.core.calendar.CalendarImport
import com.skohscripts.kairos.ui.settings.CalendarImportDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.ImageComposeScene
import com.skohscripts.kairos.ui.app.SplashFrame
import com.skohscripts.kairos.ui.guide.GuideDialog
import com.skohscripts.kairos.ui.navigation.Destination
import com.skohscripts.kairos.ui.navigation.Secondary
import com.skohscripts.kairos.ui.navigation.TeamDestination
import com.skohscripts.kairos.ui.day.DayScreen
import com.skohscripts.kairos.ui.guide.DiscoverDialog
import com.skohscripts.kairos.ui.guide.GuideKind
import com.skohscripts.kairos.ui.guide.FeedbackDialog
import com.skohscripts.kairos.ui.guide.HelpDialog
import com.skohscripts.kairos.ui.guide.HelpTopic
import com.skohscripts.kairos.ui.screens.FeatureListScreen
import com.skohscripts.kairos.ui.day.SkippedSeriesNotice
import com.skohscripts.kairos.core.engine.SkippedSeries
import kotlinx.datetime.LocalDate
import com.skohscripts.kairos.ui.screens.HomeScreen
import com.skohscripts.kairos.ui.navigation.NavState
import com.skohscripts.kairos.ui.navigation.RecapMode
import com.skohscripts.kairos.ui.notes.NotesScreen
import com.skohscripts.kairos.ui.screens.AboutScreen
import com.skohscripts.kairos.ui.stats.StatsScreen
import com.skohscripts.kairos.ui.week.WeekScreen
import com.skohscripts.kairos.ui.month.MonthScreen
import com.skohscripts.kairos.ui.team.TeamTaskCreateDialog
import com.skohscripts.kairos.ui.guide.GuideChapter
import com.skohscripts.kairos.ui.guide.GuideSection
import com.skohscripts.kairos.ui.guide.GuideSpotState
import com.skohscripts.kairos.ui.guide.LocalGuideSpot
import com.skohscripts.kairos.ui.settings.SettingsCategory
import com.skohscripts.kairos.ui.settings.SettingsNav
import com.skohscripts.kairos.ui.settings.SettingsScreen
import kotlinx.coroutines.runBlocking
import com.skohscripts.kairos.ui.chrono.MiniTimer
import com.skohscripts.kairos.ui.recap.PeriodScreen
import com.skohscripts.kairos.ui.chrono.rememberMiniTimerTask
import com.skohscripts.kairos.ui.theme.KairosTheme
import androidx.compose.ui.unit.Density
import com.skohscripts.kairos.core.AppVersion
import com.skohscripts.kairos.core.KairosBuild
import com.skohscripts.kairos.core.model.TeamSettings
import com.skohscripts.kairos.ui.KairosApp
import com.skohscripts.kairos.ui.Platform
import com.skohscripts.kairos.ui.team.AbsenceEditorContent
import com.skohscripts.kairos.ui.team.MemberSheetContent
import com.skohscripts.kairos.ui.team.TeamBacklogScreen
import com.skohscripts.kairos.ui.team.TeamBoardScreen
import com.skohscripts.kairos.ui.team.TeamMembersScreen
import com.skohscripts.kairos.ui.team.TeamTaskDialog
import com.skohscripts.kairos.ui.team.ExchangePreview
import com.skohscripts.kairos.ui.team.ExchangePreviewCard
import com.skohscripts.kairos.ui.team.forecast.ComparisonRun
import com.skohscripts.kairos.ui.team.forecast.ForecastRun
import com.skohscripts.kairos.ui.team.forecast.ForecastScreen
import com.skohscripts.kairos.ui.team.forecast.ForecastSpec
import com.skohscripts.kairos.ui.team.forecast.ScenarioEditorContent
import com.skohscripts.kairos.ui.team.forecast.TeamUiState
import com.skohscripts.kairos.ui.app.AppServices
import com.skohscripts.kairos.core.guide.Tip
import com.skohscripts.kairos.core.guide.TipId
import com.skohscripts.kairos.ui.guide.TipDialog
import androidx.compose.runtime.remember
import com.skohscripts.kairos.core.team.forecast.ForecastOptions
import com.skohscripts.kairos.core.team.forecast.ForecastScope
import com.skohscripts.kairos.ui.navigation.LocalWindowWidth
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.datetime.DateTimeUnit
import com.skohscripts.kairos.core.model.TaskRecurrence
import com.skohscripts.kairos.data.TaskEdit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import com.skohscripts.kairos.ui.theme.KairosStyle
import com.skohscripts.kairos.core.model.Settings
import com.skohscripts.kairos.ui.theme.ThemeColors

/** Un petit agenda d'exemple autour de [today] : réunion hebdomadaire, atelier provisoire, annulé, séminaire de deux jours. */
private fun sampleCalendar(today: kotlinx.datetime.LocalDate): String {
    fun d(n: Int) = today.plus(n, DateTimeUnit.DAY).let { "%04d%02d%02d".format(it.year, it.month.ordinal + 1, it.day) }
    return listOf(
        "BEGIN:VCALENDAR", "X-WR-CALNAME:Travail",
        "BEGIN:VEVENT", "UID:1", "SUMMARY:Point d'équipe", "DTSTART:${d(0)}T100000", "DTEND:${d(0)}T110000", "RRULE:FREQ=WEEKLY;COUNT=6", "END:VEVENT",
        "BEGIN:VEVENT", "UID:2", "SUMMARY:Atelier client", "STATUS:TENTATIVE", "DTSTART:${d(1)}T140000", "DTEND:${d(1)}T160000", "END:VEVENT",
        "BEGIN:VEVENT", "UID:3", "SUMMARY:Annulé", "STATUS:CANCELLED", "DTSTART:${d(2)}T090000", "DTEND:${d(2)}T100000", "END:VEVENT",
        "BEGIN:VEVENT", "UID:4", "SUMMARY:Séminaire", "DTSTART;VALUE=DATE:${d(0)}", "DTEND;VALUE=DATE:${d(2)}", "END:VEVENT",
        "END:VCALENDAR",
    ).joinToString("\r\n")
}

/**
 * `--self-test[=dossier]` (docs/spec/distribution.md § Auto-test) : vérifie,
 * SANS fenêtre, que l'application empaquetée démarre réellement : version
 * cohérente, dossier de données inscriptible, et rendu hors écran de
 * l'interface complète (thème, polices, chaînes, icônes) en largeur bureau et
 * en largeur étroite. Code de sortie 0 si tout va bien. Avec un dossier, les
 * rendus y sont écrits en PNG (artefacts de CI).
 */
object SelfTest {
    private var sheetTask: Long? = null

    fun run(args: List<String>, dataDir: File): Int = try {
        val version = requireNotNull(AppVersion.parse(KairosBuild.VERSION_NAME)) { "version invalide" }
        check(version.versionCode == KairosBuild.VERSION_CODE) { "versionCode incohérent" }
        dataDir.mkdirs()
        File(dataDir, "self-test.tmp").apply { writeText("ok") }.delete()
        val output = args.firstOrNull { it.startsWith("--self-test=") }?.substringAfter('=')?.let(::File)
        // Base en mémoire avec les exemples : le rendu montre une vraie journée.
        val services = runBlocking { DesktopServices.open(dataDir, inMemory = true) }
        // L'application s'ouvre sur l'Accueil ; les captures de la vue Jour la demandent explicitement.
        val app: @Composable () -> Unit = { KairosApp(Platform.DESKTOP, Destination.DAY) { services } }
        val launch: @Composable () -> Unit = { KairosApp(Platform.DESKTOP) { services } }
        val settings: @Composable () -> Unit = { KairosTheme { Surface { SettingsScreen(services) {} } } }
        // Mise en valeur figée d'une section du guide (« Durées apprises ») : elle ne dure que 3 s à l'écran.
        val spotted: (@Composable () -> Unit) -> @Composable () -> Unit = { content ->
            { CompositionLocalProvider(LocalGuideSpot provides remember { GuideSpotState().apply { shown = GuideSection.SETTINGS_LEARNED } }) { content() } }
        }
        // Une catégorie des Réglages ouverte d'office (docs/spec/reglages.md) : sur un volet, la liste viendrait seule.
        val settingsIn: (AppServices, SettingsCategory) -> @Composable () -> Unit = { s, category ->
            { KairosTheme { Surface { SettingsScreen(s, remember { SettingsNav().apply { this.category = category } }) {} } } }
        }
        val about: @Composable () -> Unit = { KairosTheme { Surface { AboutScreen() } } }
        // Seconde base avec un chrono en marche sur la première tâche qualifiée, et sa note « Pour reprendre ».
        val timed = runBlocking {
            DesktopServices.open(dataDir, inMemory = true).also { s ->
                s.repository.snapshot.value.tasks.firstOrNull { !it.needsProcessing(s.repository.snapshot.value.settings.typeRequired) }?.let {
                    s.repository.startTimer(it.id)
                    s.repository.setResumeNote(it.id, "Check figure 3, then the conclusion")
                }
            }
        }
        val chrono: @Composable () -> Unit = { KairosApp(Platform.DESKTOP, Destination.DAY) { timed } }
        // Mini-fenêtre du chrono (docs/spec/chrono-visible.md) : la carte seule, dans les deux thèmes et les deux styles, avec un
        // temps au-delà de l'estimation (la pastille d'erreur) et sans estimation mais avec une note pour reprendre.
        fun miniTimer(dark: Boolean, style: KairosStyle, over: Boolean): @Composable () -> Unit = {
            KairosTheme(ThemeColors.schemeFor(Settings.DEFAULT_THEME_COLOR, null, dark), dark, style = style, accent = 0x2F6FED) {
                val task = rememberMiniTimerTask(timed)
                if (task != null) {
                    // Sans dépassement, avec une note « Pour reprendre » (docs/spec/pauses-pomodoro.md).
                    val shown = if (over) task.copy(baseMinutes = 95, expectedMinutes = 90) else task.copy(expectedMinutes = null, resumeNote = "Check figure 3, then the conclusion")
                    MiniTimer(shown, timed.clock, {}, {}, {}, {}, onNote = {})
                }
            }
        }
        // Images des notes (docs/spec/notes-images.md) : une note à texte et deux images, une note faite d'une image seule.
        val imaged = runBlocking {
            DesktopServices.open(dataDir, inMemory = true).also { s ->
                fun sample(color: java.awt.Color, w: Int, h: Int) = checkNotNull(DesktopImages.encode(
                    java.io.ByteArrayOutputStream().also { out ->
                        val img = java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_RGB)
                        img.createGraphics().apply { this.color = color; fillRect(0, 0, w, h); this.color = java.awt.Color.WHITE; fillRect(w / 4, h / 4, w / 2, h / 8); dispose() }
                        javax.imageio.ImageIO.write(img, "png", out)
                    }.toByteArray(),
                ))
                s.repository.createNote("Whiteboard of the retro\nSort the action items", listOf(sample(java.awt.Color(0x2F6FED), 1200, 900), sample(java.awt.Color(0x8A5A44), 900, 1200)))
                s.repository.createNote("", listOf(sample(java.awt.Color(0x3C7A4A), 1600, 1000)))
            }
        }
        val notesImages: @Composable () -> Unit = { KairosTheme { Surface { NotesScreen(imaged) {} } } }
        // Notes vocales (docs/spec/notes-vocales.md) : une note à texte et deux notes vocales, une note faite d'une note vocale
        // seule ; flux Opus réels (sinusoïdes), lecteur simulé : l'auto-test ne dépend pas du micro de la machine.
        val voiced = runBlocking {
            val base = DesktopServices.open(dataDir, inMemory = true)
            fun take(seconds: Int) = checkNotNull(com.skohscripts.kairos.audio.OpusCodec.encode(
                ShortArray(seconds * 48_000) { i -> (4_000 * kotlin.math.sin(2 * kotlin.math.PI * 220 * i / 48_000)).toInt().toShort() },
            ))
            base.repository.createNote("Ideas for the retro\nAsk Léa about the demo", audios = listOf(take(72), take(9)))
            base.repository.createNote("", audios = listOf(take(34)))
            AppServices(base.repository, base.files, base.backups, clock = base.clock, voice = SelfTestVoice)
        }
        // Synchronisation (docs/spec/synchronisation.md § Interface) : deux bases d'exemple rapprochées, puis la même tâche
        // repriorisée des deux côtés avant de se revoir : un conflit « À revoir » et une dernière fusion dans la carte Données.
        val synced = runBlocking {
            DesktopServices.open(dataDir, inMemory = true).also { s ->
                val other = DesktopServices.open(dataDir, inMemory = true).repository
                fun ExportFrom(r: com.skohscripts.kairos.data.KairosRepository) =
                    com.skohscripts.kairos.data.ExportCodec.decodeSynced(com.skohscripts.kairos.data.ExportCodec.encode(r.snapshot.value, KairosBuild.VERSION_NAME, kotlin.time.Clock.System.now(), r.sync.value))
                s.repository.enableSync("Windows · 3f9c")
                other.enableSync("Android · 8a21")
                other.createTask("Préparer la démo client")
                s.repository.merge(ExportFrom(other)) { true }
                other.merge(ExportFrom(s.repository)) { true }
                val mine = s.repository.snapshot.value.tasks.first { it.title == "Préparer la démo client" }
                val theirs = other.snapshot.value.tasks.first { it.title == "Préparer la démo client" }
                s.repository.setPriority(mine.id, 1)
                Thread.sleep(5)
                other.setPriority(theirs.id, 0)
                s.repository.merge(ExportFrom(other)) { true }
            }
        }
        // Quatrième base : plages multiples et contextes (docs/spec/planning-personnalise.md § Lot B2), toute la semaine en plages de matin et d'après-midi.
        val planned = runBlocking {
            DesktopServices.open(dataDir, inMemory = true).also { s ->
                val base = s.repository.snapshot.value.settings
                val days = (0..4).associateWith { com.skohscripts.kairos.core.model.DaySchedule(windows = listOf(com.skohscripts.kairos.core.model.WorkWindow(9, 12, "Travail"), com.skohscripts.kairos.core.model.WorkWindow(14, 18, "Travail"))) } +
                    (5 to com.skohscripts.kairos.core.model.DaySchedule(windows = listOf(com.skohscripts.kairos.core.model.WorkWindow(10, 12), com.skohscripts.kairos.core.model.WorkWindow(18, 20, "Maison"))))
                s.repository.updateSettings(
                    base.copy(
                        schedule = com.skohscripts.kairos.core.model.ScheduleSettings(
                            days,
                            listOf(com.skohscripts.kairos.core.model.WorkContext("Travail", listOf("Development", "Meeting")), com.skohscripts.kairos.core.model.WorkContext("Maison", listOf("Learning"))),
                            // Meilleures heures (étape C2) : activées, force Forte, une heure préférée pour « Development ».
                            bestHours = com.skohscripts.kairos.core.model.BestHoursSettings(enabled = true, strength = 2, preferred = mapOf("Development" to 9)),
                        ),
                    ),
                )
            }
        }
        val plannedSettings = settingsIn(planned, SettingsCategory.DAY)
        // Calendrier importé (docs/spec/connexions-externes.md, issue #136) : réunions, un provisoire, deux journées entières.
        val calendarZone = TimeZone.currentSystemDefault()
        val calendarToday = Clock.System.todayIn(calendarZone)
        val calendarPlan = CalendarImport.plan(sampleCalendar(calendarToday), calendarToday, calendarZone)
        // Démonstration interactive (docs/spec/visite-guidee.md § Visite interactive, issue #96) : une démonstration neuve,
        // tâche capturée, à l'étape de la priorité (repère sur les puces de sa ligne).
        val demoServices = runBlocking {
            val session = openDemo(KairosStore.open(JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)), Locale.getDefault().language, close = {}, clock = services.clock)
            services.forDemo(session)
        }
        val demoTour = DemoTour(demoServices.repository, today = { demoServices.clock.todayIn(TimeZone.currentSystemDefault()) }).also { tour ->
            runBlocking { tour.step.act(tour.context("Prepare Monday’s meeting")) }
            tour.observe(demoServices.repository.snapshot.value)
        }
        fun demoShell(layout: NavigationLayout): @Composable () -> Unit = {
            KairosTheme {
                AppShell(
                    layout, demoServices, Space.PERSONAL, Destination.DAY, TeamDestination.HOME, teamModeEnabled = false, teamName = "",
                    secondary = null, nav = NavState(), onNavigate = {}, onNavigateTeam = {}, onSpaceChange = {}, onOpenDay = {},
                    onOpenSettings = {}, onOpenAbout = {}, onCloseSecondary = {}, demo = demoTour,
                )
            }
        }
        val skippedSample = SkippedSeries("rule:FREQ=MONTHLY;BYMONTHDAY=14|Note de frais", "Note de frais", 1, listOf(LocalDate(2026, 7, 14), LocalDate(2026, 8, 14)))
        val calendar = runBlocking {
            DesktopServices.open(dataDir, inMemory = true).also { s -> s.repository.importCalendar(calendarPlan.name ?: "Travail", false, calendarPlan, calendarToday) }
        }
        val plannedDay: @Composable () -> Unit = { KairosApp(Platform.DESKTOP, Destination.DAY) { planned } }
        // Cinquième base : des sessions chronométrées à des heures variées sur trois types, pour la carte « Quand tu travailles chaque type ».
        val hoursServices = runBlocking {
            DesktopServices.open(dataDir, inMemory = true).also { s ->
                val snap = s.repository.snapshot.value
                val types = snap.tasks.filter { it.taskType.isNotBlank() }.groupBy { it.taskType }.entries.take(3).map { it.value.first() }
                val base = kotlin.time.Clock.System.now()
                val hoursByType = listOf(listOf(9, 10, 10, 11, 9, 10), listOf(14, 15, 14, 16, 15), listOf(10, 14, 18))
                var id = 1000L
                val sessions = types.zip(hoursByType).flatMap { (task, hours) ->
                    hours.mapIndexed { day, hour ->
                        val start = base.minus(kotlin.time.Duration.parse("${day + 1}d")).let { instant ->
                            val tz = kotlinx.datetime.TimeZone.currentSystemDefault()
                            val local = instant.toLocalDateTime(tz)
                            kotlinx.datetime.LocalDateTime(local.year, local.month, local.day, hour, 0).toInstant(tz)
                        }
                        com.skohscripts.kairos.core.model.WorkSession(id++, task.id, start, start.plus(kotlin.time.Duration.parse("1h")), start)
                    }
                }
                // Les trois tâches chronométrées sont terminées à une semaine d'écart : le biais par semaine (issue #112) et
                // « Corriger les estimations… » (issue #101) ont de quoi se montrer.
                val estimates = listOf(240, 180, 240)
                val finished = types.mapIndexed { i, t ->
                    t.copy(
                        status = com.skohscripts.kairos.core.model.TaskStatus.DONE,
                        estimatedMinutes = estimates[i],
                        updatedAt = base.minus(kotlin.time.Duration.parse("${7 * i}d")),
                    )
                }.associateBy { it.id }
                s.repository.replaceAll(snap.copy(workSessions = sessions, tasks = snap.tasks.map { finished[it.id] ?: it }))
            }
        }
        // Fiche d'édition (docs/spec/fiche-tache.md) : quarante tâches ouvertes générées, et une tâche qui en attend deux,
        // a une sous-tâche et une date programmée : les deux sections s'ouvrent d'office, « Bloquée par » montre ses puces.
        val sheetServices = runBlocking {
            DesktopServices.open(dataDir, inMemory = true).also { s ->
                val r = s.repository
                val day = Clock.System.todayIn(TimeZone.currentSystemDefault())
                val others = (1..40).map { n -> r.createTask("Dossier $n : relire et valider la note de synthèse")!!.also { r.setPriority(it, 2); r.setPoints(it, 3); r.setTaskType(it, "Documentation") } }
                val id = r.createTask("Préparer la revue trimestrielle")!!
                r.updateTask(id, TaskEdit(
                    title = "Préparer la revue trimestrielle", priority = 1, points = 5, taskType = "Réunion", estimatedMinutes = 90,
                    deadline = day.plus(3, DateTimeUnit.DAY), scheduledDate = day.plus(1, DateTimeUnit.DAY), projectTag = "Pilotage",
                    pinDay = day, newSubtasks = "Rassembler les chiffres", blockerIds = setOf(others[0], others[1]),
                ))
                sheetTask = id
            }
        }
        val editSheet: @Composable () -> Unit = {
            CompositionLocalProvider(com.skohscripts.kairos.ui.app.LocalShowcaseTask provides sheetTask) { KairosTheme { Surface { DayScreen(sheetServices) } } }
        }
        val hoursStats: @Composable () -> Unit = { KairosApp(Platform.DESKTOP, Destination.STATS) { hoursServices } }
        // Troisième base : gestion d'équipe activée, ouverte dans l'espace Équipe (docs/spec/equipe.md).
        val team = runBlocking {
            DesktopServices.open(dataDir, inMemory = true).also { s ->
                val settings = s.repository.snapshot.value.settings
                s.repository.updateSettings(
                    settings.copy(team = TeamSettings(enabled = true, name = "Équipe Plateforme", managerName = "Claire", lastSpace = TeamSettings.SPACE_TEAM)),
                )
            }
        }
        // Quatrième base : l'écran Équipe (jalon E2) avec trois membres, dont « moi », un absent bientôt et un archivé.
        val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
        val members = runBlocking {
            DesktopServices.open(dataDir, inMemory = true).also { s ->
                val repository = s.repository
                val current = repository.snapshot.value.settings
                repository.updateSettings(
                    current.copy(team = TeamSettings(enabled = true, name = "Équipe Plateforme", managerName = "Claire", lastSpace = TeamSettings.SPACE_TEAM)),
                )
                repository.createMember("Claire Martin", "Responsable d’équipe", 100, 7.0, true)
                val alex = repository.createMember("Alex Dupont", "Développeur back-end", 80, 7.0, false)!!
                val sam = repository.createMember("Sam Bernard", "Designer", 60, 6.5, false)!!
                val leave = today.plus(10, DateTimeUnit.DAY)
                repository.addAbsence(alex, leave, leave.plus(4, DateTimeUnit.DAY), "Congés")
                repository.addAbsence(alex, today.plus(60, DateTimeUnit.DAY), today.plus(60, DateTimeUnit.DAY), "Formation")
                repository.archiveMember(sam)
            }
        }
        val membersScreen: @Composable () -> Unit = { KairosTheme { Surface { TeamMembersScreen(members, initialFormerExpanded = true) } } }
        val alexSnapshot = members.repository.snapshot.value
        val alexMember = alexSnapshot.members.first { it.name == "Alex Dupont" }
        val alexAbsences = alexSnapshot.absences.filter { it.memberId == alexMember.id }
        fun sheet(compact: Boolean): @Composable () -> Unit = {
            KairosTheme {
                // Fond : l'écran voilé par le rideau du dialogue (32 % de la couleur « scrim »).
                Box(
                    Modifier.fillMaxSize().background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f).compositeOver(MaterialTheme.colorScheme.surface)),
                    contentAlignment = Alignment.Center,
                ) {
                    MemberSheetContent(alexMember, alexAbsences, alexSnapshot.settings, today, openTaskCount = 3, canDelete = true, compact = compact)
                }
            }
        }
        fun absenceEditor(compact: Boolean): @Composable () -> Unit = {
            KairosTheme {
                Box(
                    Modifier.fillMaxSize().background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f).compositeOver(MaterialTheme.colorScheme.surface)),
                    contentAlignment = Alignment.Center,
                ) { AbsenceEditorContent(alexAbsences.first(), today, compact) }
            }
        }
        // Cinquième base : l'espace Équipe du jalon E3 (docs/spec/equipe-backlog-suivi.md) avec trois membres et une vingtaine de tâches.
        val seeded = runBlocking { TeamSeed.open(english = java.util.Locale.getDefault().language == "en") }
        val board = seeded.services
        val billing = seeded.ids.getValue("billing")
        val alexId = board.repository.snapshot.value.members.first { it.name.startsWith("Alex") }.id
        fun atWidth(width: Dp, content: @Composable () -> Unit): @Composable () -> Unit = {
            CompositionLocalProvider(LocalWindowWidth provides width) { KairosTheme { Surface { content() } } }
        }
        fun taskSheet(width: Dp, history: Boolean = true): @Composable () -> Unit = {
            CompositionLocalProvider(LocalWindowWidth provides width) {
                KairosTheme {
                    Box(
                        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f).compositeOver(MaterialTheme.colorScheme.surface)),
                        contentAlignment = Alignment.Center,
                    ) { TeamTaskDialog(board, billing, onDismiss = {}, initialHistory = history) }
                }
            }
        }
        // Jalon E5 (docs/spec/equipe-simulation.md) : mêmes données, état d'interface à part (la sélection du Backlog et les
        // résultats des Prévisions ne débordent pas sur les captures précédentes), graine fixe et calcul d'un trait.
        fun withOwnUi() = AppServices(board.repository, board.files, board.backups, clock = board.clock, teamUi = TeamUiState(seed = { FORECAST_SEED }))
        val selectionServices = withOwnUi()
        val zone = TimeZone.currentSystemDefault()
        val forecastSnapshot = board.repository.snapshot.value
        val forecastSpec = ForecastSpec(ForecastScope.Assigned)
        val forecastServices = withOwnUi().also {
            it.teamUi.forecast = ForecastRun.computeNow(forecastSnapshot, board.clock.now(), zone, forecastSpec, FORECAST_SEED)
        }
        val comparisonServices = withOwnUi().also { s ->
            val scenarios = forecastSnapshot.teamScenarios
            s.teamUi.compared = scenarios.mapTo(HashSet()) { it.id }
            s.teamUi.spec = ForecastSpec(ForecastScope.AssignedAndBacklog, options = ForecastOptions())
            s.teamUi.comparison = ComparisonRun.computeNow(forecastSnapshot, board.clock.now(), zone, s.teamUi.spec, scenarios, FORECAST_SEED)
        }
        val reinforcement = forecastSnapshot.teamScenarios.first { it.id == seeded.ids.getValue("scenario-reinforcement") }
        fun scenarioEditor(compact: Boolean): @Composable () -> Unit = {
            KairosTheme {
                Box(
                    Modifier.fillMaxSize().background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f).compositeOver(MaterialTheme.colorScheme.surface)),
                    contentAlignment = Alignment.Center,
                ) { ScenarioEditorContent(forecastSnapshot, reinforcement, seeded.today, compact) }
            }
        }
        // Jalon E6 (docs/spec/equipe-echanges.md) : aperçus de réception et d'intégration, fiche membre avec ses échanges, vue Jour
        // d'un membre qui a reçu des tâches (marque « de Claire », « retirée par Claire »), Réglages avec « Renvoyer l'avancement… ».
        val exchange = runBlocking { exchangeSeed(dataDir, english = java.util.Locale.getDefault().language == "en") }
        fun exchangeCard(preview: ExchangePreview): @Composable () -> Unit = {
            KairosTheme {
                Box(
                    Modifier.fillMaxSize().background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f).compositeOver(MaterialTheme.colorScheme.surface)),
                    contentAlignment = Alignment.Center,
                ) { ExchangePreviewCard(preview, onConfirm = {}, onDismiss = {}) }
            }
        }
        // Accueil, visite guidée, aide (docs/spec/accueil.md) et onglet « Échanges » de l'écran Équipe (docs/spec/equipe-echanges.md).
        fun overScrim(content: @Composable () -> Unit): @Composable () -> Unit = {
            KairosTheme {
                Box(
                    Modifier.fillMaxSize().background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f).compositeOver(MaterialTheme.colorScheme.surface)),
                    contentAlignment = Alignment.Center,
                ) { content() }
            }
        }
        val sampleTip = Tip(TipId.STATS_CORRECT, count = 7, ratio = 1.4, name = "Development")
        val exchangesTab = NavState().apply { exchangesTab = true }
        val memberApp: @Composable () -> Unit = { KairosApp(Platform.DESKTOP, Destination.DAY) { exchange.member } }
        val memberSettings = settingsIn(exchange.member, SettingsCategory.DATA)
        val teamApp: @Composable () -> Unit = { KairosApp(Platform.DESKTOP, initialTeamDestination = TeamDestination.BOARD) { team } }
        val teamSettings = settingsIn(team, SettingsCategory.TEAM)
        val notes: @Composable () -> Unit = { KairosTheme { Surface { NotesScreen(services) {} } } }
        val week: @Composable () -> Unit = { KairosTheme { Surface { WeekScreen(services, NavState()) {} } } }
        // Le bilan avec de quoi le remplir (docs/spec/bilan.md) : la base à sessions chronométrées des Stats.
        val weekRecap: @Composable () -> Unit = { KairosTheme { Surface { WeekScreen(hoursServices, NavState()) {} } } }
        val month: @Composable () -> Unit = { KairosTheme { Surface { MonthScreen(services, NavState().apply { recapMode = RecapMode.MONTH }) {} } } }
        val stats: @Composable () -> Unit = { KairosTheme { Surface { StatsScreen(timed) } } }
        // Style Cadran (docs/spec/style-cadran.md) : bases d'exemple réglées en Cadran (une avec un chrono en marche, une avec
        // des sessions pour les Stats, une avec l'espace Équipe), en clair et en sombre.
        fun cadran(base: AppServices): AppServices = base.also { s ->
            runBlocking { s.repository.updateSettings(s.repository.snapshot.value.settings.copy(uiStyle = Settings.UI_STYLE_CADRAN)) }
        }
        val cadranServices = cadran(runBlocking { DesktopServices.open(dataDir, inMemory = true) })
        val cadranTimed = cadran(runBlocking {
            DesktopServices.open(dataDir, inMemory = true).also { s ->
                s.repository.snapshot.value.tasks.firstOrNull { !it.needsProcessing(s.repository.snapshot.value.settings.typeRequired) }?.let { s.repository.startTimer(it.id) }
            }
        })
        fun inCadran(s: AppServices, dark: Boolean = false, destination: Destination = Destination.DAY, secondary: Secondary? = null, team: TeamDestination = TeamDestination.HOME): @Composable () -> Unit =
            { KairosApp(Platform.DESKTOP, destination, team, secondary, systemDark = dark) { s } }
        fun cadranSettings(dark: Boolean): @Composable () -> Unit = {
            KairosTheme(ThemeColors.schemeFor(Settings.DEFAULT_THEME_COLOR, null, dark), dark, style = KairosStyle.CADRAN, accent = 0x2F6FED) {
                Surface { SettingsScreen(cadranServices, remember { SettingsNav().apply { this.category = SettingsCategory.GENERAL } }) {} }
            }
        }
        // Thème sombre (docs/spec/apparence.md § Thème sombre, issue #72) : système en sombre, rien de réglé.
        fun dark(s: AppServices, destination: Destination = Destination.DAY, secondary: Secondary? = null, team: TeamDestination = TeamDestination.HOME): @Composable () -> Unit =
            { KairosApp(Platform.DESKTOP, destination, team, secondary, systemDark = true) { s } }
        // Les deux dernières, très hautes, montrent toute la vue Jour (agenda, sections, frise).
        // Fiche de « moi » : ses tâches perso d'exemple comptent dans sa charge (pastille « Perso »), ses créneaux
        // réduisent sa capacité, et une récurrence hebdomadaire projette ses occurrences (docs/spec/equipe-moi.md).
        val claireId = members.repository.snapshot.value.members.first { it.isSelf }.id
        runBlocking {
            val weekly = members.repository.createTask("Rapport hebdomadaire")!!
            members.repository.updateTask(
                weekly,
                TaskEdit(title = "Rapport hebdomadaire", priority = 1, points = 1, estimatedMinutes = 60, deadline = today.plus(2, DateTimeUnit.DAY), recurrence = TaskRecurrence.WEEKLY, pinDay = today),
            )
        }
        val myLoad: (Dp) -> @Composable () -> Unit = { width -> atWidth(width) { TeamMembersScreen(members, initialSheetMemberId = claireId) } }
        val shots = listOf(
            Shot("wide", 1200, 1000, app),
            Shot("narrow", 420, 1000, app),
            // Ouverture réelle : l'Accueil, première destination ; Réglages dans la barre du haut (docs/spec/navigation-theme.md).
            Shot("launch", 1200, 1000, launch),
            Shot("launch-narrow", 360, 800, launch),
            Shot("mini-timer", 320, 160, miniTimer(dark = false, KairosStyle.MATERIAL, over = false)),
            Shot("mini-timer-over-dark", 320, 140, miniTimer(dark = true, KairosStyle.MATERIAL, over = true)),
            Shot("mini-timer-cadran-over", 320, 140, miniTimer(dark = false, KairosStyle.CADRAN, over = true)),
            Shot("mini-timer-cadran-dark", 320, 160, miniTimer(dark = true, KairosStyle.CADRAN, over = false)),
            // Réglages par catégories : deux volets (« Général » d'office), la liste seule à 360 dp, puis une catégorie par capture.
            Shot("settings", 900, 1000, settings),
            Shot("settings-narrow", 360, 1000, settings),
            Shot("settings-tracking-narrow", 360, 1200, settingsIn(services, SettingsCategory.TRACKING)),
            // « À propos » : « Revoir le guide depuis le début » (issue #94), inactif sur une base qui n'a rien retenu, puis
            // l'interrupteur « Conseils » (docs/spec/conseils.md).
            Shot("settings-about-narrow", 360, 1100, settingsIn(services, SettingsCategory.ABOUT)),
            Shot("sync-data", 900, 1300, settingsIn(synced, SettingsCategory.DATA)),
            Shot("sync-data-narrow", 360, 1600, settingsIn(synced, SettingsCategory.DATA)),
            Shot("sync-review", 900, 800, overScrim { SyncReviewDialog(synced) {} }),
            Shot("sync-review-narrow", 360, 800, overScrim { SyncReviewDialog(synced) {} }),
            Shot("sync-day-narrow", 360, 900, { KairosApp(Platform.DESKTOP, Destination.DAY) { synced } }),
            Shot("settings-advanced", 900, 2600, settingsIn(services, SettingsCategory.PLANNING)),
            Shot("settings-planning", 900, 5000, plannedSettings),
            Shot("settings-planning-narrow", 360, 8500, plannedSettings),
            Shot("settings-besthours", 900, 2600, settingsIn(planned, SettingsCategory.PLANNING)),
            // Section montrée par une carte du guide, figée (docs/spec/visite-guidee.md, issue #95) : contour et « Ici ».
            Shot("guide-spot", 900, 2600, spotted(settingsIn(services, SettingsCategory.PLANNING))),
            Shot("guide-spot-narrow", 360, 3400, spotted(settingsIn(services, SettingsCategory.PLANNING))),
            // Conseil au bon moment (docs/spec/conseils.md) : le plus long texte (type, nombre, rapport) et les trois boutons.
            Shot("tip", 900, 800, overScrim { TipDialog(sampleTip, onShow = {}, onLater = {}, onNever = {}) }),
            Shot("tip-narrow", 360, 800, overScrim { TipDialog(sampleTip, onShow = {}, onLater = {}, onNever = {}) }),
            Shot("day-windows", 1200, 1400, plannedDay),
            Shot("calendar-preview", 900, 1000, overScrim { CalendarImportDialog(calendar, calendarPlan, onDone = {}) }),
            Shot("calendar-preview-narrow", 360, 1200, overScrim { CalendarImportDialog(calendar, calendarPlan, onDone = {}) }),
            Shot("calendar-day", 1200, 1400, { KairosApp(Platform.DESKTOP, Destination.DAY) { calendar } }),
            Shot("calendar-week", 1200, 1100, { KairosTheme { Surface { WeekScreen(calendar, NavState()) {} } } }),
            Shot("calendar-month-narrow", 360, 1600, { KairosTheme { Surface { MonthScreen(calendar, NavState().apply { recapMode = RecapMode.MONTH }) {} } } }),
            Shot("calendar-settings", 900, 1600, settingsIn(calendar, SettingsCategory.DATA)),
            Shot("about", 900, 1000, about),
            // Page de démarrage figée : aiguille à mi-course, puis sur le logo avec « Chargement… » (docs/spec/demarrage.md).
            Shot("startup-splash", 900, 700) { KairosTheme { SplashFrame(progress = 0.5f) } },
            Shot("startup-splash-loading", 360, 700) { KairosTheme { SplashFrame(progress = 1f, loading = true) } },
            Shot("day-full", 1200, 3000, app),
            Shot("day-full-narrow", 420, 5000, app),
            Shot("day-chrono", 1200, 1000, chrono),
            Shot("notes", 900, 1000, notes),
            Shot("notes-images", 900, 1400, notesImages),
            Shot("notes-images-narrow", 360, 1600, atWidth(360.dp) { NotesScreen(imaged) {} }),
            Shot("notes-voice", 900, 1400, { KairosTheme { Surface { NotesScreen(voiced) {} } } }),
            Shot("notes-voice-narrow", 360, 1600, atWidth(360.dp) { NotesScreen(voiced) {} }),
            Shot("week", 1200, 1000, week),
            Shot("week-narrow", 420, 2400, week),
            Shot("edit-sheet", 1200, 2000, editSheet),
            Shot("edit-sheet-narrow", 360, 2400, editSheet),
            Shot("dark-edit-sheet", 1200, 2000, { KairosApp(Platform.DESKTOP, Destination.DAY, systemDark = true, showcaseTaskId = sheetTask) { sheetServices } }),
            Shot("week-recap", 1200, 1100, weekRecap),
            Shot("week-recap-narrow", 360, 2600, weekRecap),
            // Mode « Période » du Bilan (docs/spec/bilan.md) : les 7 derniers jours, puces et plage.
            Shot("recap-period", 1200, 1300, { KairosTheme { Surface { PeriodScreen(hoursServices, NavState().apply { recapMode = RecapMode.PERIOD }) } } }),
            Shot("recap-period-narrow", 360, 2200, { KairosTheme { Surface { PeriodScreen(hoursServices, NavState().apply { recapMode = RecapMode.PERIOD }) } } }),
            // Semaine passée : le détail du bilan s'ouvre d'office.
            Shot("week-recap-past", 1200, 1100, { KairosTheme { Surface { WeekScreen(hoursServices, NavState().apply { this.week = today.plus(-7, DateTimeUnit.DAY) }) {} } } }),
            Shot("month", 1200, 1100, month),
            Shot("month-narrow", 360, 1600, month),
            Shot("stats", 1200, 1600, stats),
            Shot("stats-hours", 1200, 2600, hoursStats),
            Shot("stats-hours-narrow", 360, 4200, hoursStats),
            Shot("cadran", 1200, 1000, inCadran(cadranServices)),
            Shot("cadran-full", 1200, 3000, inCadran(cadranServices)),
            Shot("cadran-narrow", 420, 1600, inCadran(cadranServices)),
            Shot("cadran-chrono", 1200, 1000, inCadran(cadranTimed)),
            Shot("cadran-dark", 1200, 1000, inCadran(cadranTimed, dark = true)),
            Shot("cadran-dark-narrow", 420, 1600, inCadran(cadranServices, dark = true)),
            Shot("cadran-home", 1200, 1000, inCadran(cadranServices, destination = Destination.HOME)),
            Shot("cadran-week", 1200, 1000, inCadran(cadranServices, destination = Destination.WEEK)),
            Shot("cadran-stats", 1200, 1600, inCadran(cadranTimed, destination = Destination.STATS)),
            Shot("cadran-notes", 900, 1000, inCadran(cadranServices, destination = Destination.NOTES)),
            Shot("cadran-settings", 1200, 1000, inCadran(cadranServices, secondary = Secondary.SETTINGS)),
            Shot("cadran-settings-general", 420, 1800, cadranSettings(dark = false)),
            Shot("cadran-settings-general-dark", 420, 1800, cadranSettings(dark = true)),
            Shot("dark", 1200, 1000, dark(services)),
            Shot("dark-narrow", 420, 1600, dark(services)),
            Shot("dark-chrono", 1200, 1000, dark(timed)),
            Shot("dark-week", 1200, 1000, dark(services, Destination.WEEK)),
            Shot("dark-stats", 1200, 2600, dark(hoursServices, Destination.STATS)),
            Shot("dark-notes", 900, 1000, dark(services, Destination.NOTES)),
            Shot("dark-settings", 1200, 1000, dark(services, secondary = Secondary.SETTINGS)),
            Shot("dark-team", 1200, 1000, dark(team, team = TeamDestination.BOARD)),
            // Espace Équipe (état vide du jalon E1) : large, puis 360 dp (téléphone) avec le sélecteur dans la barre.
            Shot("team", 1200, 1000, teamApp),
            Shot("team-narrow", 360, 800, teamApp),
            Shot("team-settings", 900, 2600, teamSettings),
            // Jalon E6 : échanges par fichier (aperçu d'un paquet, d'un rapport ; fiche membre ; vue Jour du membre ; Réglages du membre).
            Shot("team-exchange-pack", 900, 1100, exchangeCard(exchange.packPreview)),
            Shot("team-exchange-pack-narrow", 360, 1300, exchangeCard(exchange.packPreview)),
            Shot("team-exchange-report", 900, 1000, exchangeCard(exchange.reportPreview)),
            Shot("team-exchange-report-narrow", 360, 1300, exchangeCard(exchange.reportPreview)),
            Shot("team-exchange-sheet", 900, 1950, atWidth(900.dp) { TeamMembersScreen(exchange.manager, initialSheetMemberId = exchange.alexId) }),
            Shot("team-exchange-sheet-narrow", 360, 2100, atWidth(360.dp) { TeamMembersScreen(exchange.manager, initialSheetMemberId = exchange.alexId) }),
            Shot("exchange-day", 1200, 1700, memberApp),
            Shot("exchange-day-narrow", 420, 2600, memberApp),
            Shot("exchange-settings", 900, 1400, memberSettings),
            // Écran Équipe du jalon E2 : large, puis 360 dp ; fiche membre (dialogue, plein écran) et éditeur d'absence.
            Shot("home", 900, 1500, atWidth(900.dp) { HomeScreen(teamEnabled = false, onOpen = {}, onTour = {}, onAbout = {}) }),
            Shot("home-narrow", 360, 2300, atWidth(360.dp) { HomeScreen(teamEnabled = false, onOpen = {}, onTour = {}, onAbout = {}) }),
            Shot("home-team", 900, 1500, atWidth(900.dp) { HomeScreen(teamEnabled = true, onOpen = {}, onTour = {}, onAbout = {}) }),
            Shot("home-new", 900, 1900, atWidth(900.dp) { HomeScreen(teamEnabled = false, onOpen = {}, onTour = {}, onAbout = {}, version = "3.4.0") }),
            Shot("home-new-narrow", 360, 2900, atWidth(360.dp) { HomeScreen(teamEnabled = false, onOpen = {}, onTour = {}, onAbout = {}, version = "3.4.0") }),
            // Liste des fonctionnalités (docs/spec/liste-fonctionnalites.md, issue #153).
            Shot("features", 900, 1400, atWidth(900.dp) { FeatureListScreen(teamEnabled = true, onOpen = {}) }),
            Shot("features-narrow", 360, 1400, atWidth(360.dp) { FeatureListScreen(teamEnabled = false, onOpen = {}) }),
            // Avis des mois sautés (docs/spec/recurrence.md R13-R16, issue #111) : à 360 dp, les boutons passent sous le texte.
            Shot("demo", 1200, 1000, demoShell(NavigationLayout.RAIL)),
            Shot("demo-narrow", 360, 1000, demoShell(NavigationLayout.BOTTOM_BAR)),
            Shot("skipped-months", 900, 300, atWidth(900.dp) { SkippedSeriesNotice(skippedSample, onRecreate = {}, onIgnore = {}) }),
            Shot("skipped-months-narrow", 360, 300, atWidth(360.dp) { SkippedSeriesNotice(skippedSample, onRecreate = {}, onIgnore = {}) }),
            // Un chapitre parcouru jusqu'au bout : coché, « · lu » (issue #94).
            Shot("discover", 900, 800, overScrim { DiscoverDialog(teamEnabled = true, onFirstTask = {}, onChapter = {}, onDismiss = {}, read = setOf(GuideChapter.PLAN)) }),
            Shot("discover-narrow", 360, 800, overScrim { DiscoverDialog(teamEnabled = false, onFirstTask = {}, onChapter = {}, onDismiss = {}) }),
            Shot("first-task-coach", 900, 1000, atWidth(900.dp) { DayScreen(services, firstTaskRequest = true) }),
            Shot("first-task-coach-narrow", 360, 900, atWidth(360.dp) { DayScreen(services, firstTaskRequest = true) }),
            Shot("guide-step", 900, 700, overScrim { GuideDialog(GuideKind.PERSONAL, onOpen = {}, onDismiss = {}) }),
            Shot("guide-step-narrow", 360, 800, overScrim { GuideDialog(GuideKind.TEAM, onOpen = {}, onDismiss = {}) }),
            Shot("help", 900, 700, overScrim { HelpDialog(HelpTopic.DAY, team = false, onOpenHome = {}, onStartTour = {}, onDismiss = {}) }),
            Shot("help-narrow", 360, 900, overScrim { HelpDialog(HelpTopic.DAY, team = false, onOpenHome = {}, onStartTour = {}, onDismiss = {}) }),
            // « Donner un avis » (docs/spec/retours.md) : le dialogue vide, et à 360 dp.
            Shot("feedback", 900, 900, overScrim { FeedbackDialog("4.1.0", "Linux", onDismiss = {}, openLink = { false }) }),
            Shot("feedback-narrow", 360, 900, overScrim { FeedbackDialog("4.1.0", "Linux", onDismiss = {}, openLink = { false }) }),
            Shot("team-exchanges", 900, 1500, atWidth(900.dp) { TeamMembersScreen(exchange.manager, nav = exchangesTab) }),
            Shot("team-exchanges-narrow", 360, 2300, atWidth(360.dp) { TeamMembersScreen(exchange.manager, nav = exchangesTab) }),
            Shot("team-members", 1200, 1000, membersScreen),
            Shot("team-members-narrow", 360, 1000, membersScreen),
            Shot("team-my-load", 900, 2200, myLoad(900.dp)),
            Shot("team-my-load-narrow", 360, 2600, myLoad(360.dp)),
            Shot("team-member-sheet", 900, 1100, sheet(compact = false)),
            Shot("team-member-sheet-narrow", 360, 1100, sheet(compact = true)),
            Shot("team-absence", 900, 900, absenceEditor(compact = false)),
            Shot("team-absence-narrow", 360, 900, absenceEditor(compact = true)),
            // Jalon E3 : Backlog, Suivi (colonnes puis sections empilées), sélection multiple, fiche d'une tâche avec historique.
            Shot("team-backlog", 1200, 1300, atWidth(1200.dp) { TeamBacklogScreen(board) }),
            // Première tâche d'équipe accompagnée (issue #97), à l'étape « Qui la porte ».
            Shot("team-first-task-coach", 900, 1000, overScrim { TeamTaskCreateDialog(board, 1, {}, {}, {}) }),
            Shot("team-first-task-coach-narrow", 360, 900, overScrim { TeamTaskCreateDialog(board, 1, {}, {}, {}) }),
            Shot("team-backlog-narrow", 360, 2000, atWidth(360.dp) { TeamBacklogScreen(board) }),
            Shot("team-backlog-selection", 1200, 900, atWidth(1200.dp) { TeamBacklogScreen(selectionServices, initialSelection = setOf(seeded.ids.getValue("vat"), seeded.ids.getValue("demo"))) }),
            Shot("team-board", 1200, 1700, atWidth(1200.dp) { TeamBoardScreen(board) }),
            Shot("team-board-narrow", 360, 3000, atWidth(360.dp) { TeamBoardScreen(board) }),
            Shot("team-member-activity", 900, 1400, atWidth(900.dp) { TeamMembersScreen(board, initialSheetMemberId = board.repository.snapshot.value.members.first { it.name.startsWith("Alex") }.id) }),
            Shot("team-member-activity-narrow", 360, 1800, atWidth(360.dp) { TeamMembersScreen(board, initialSheetMemberId = board.repository.snapshot.value.members.first { it.name.startsWith("Alex") }.id) }),
            // Jalon E4 : la destination Équipe avec la charge (tuiles, barres, panneaux), la fiche d'un membre avec sa charge, la suggestion.
            Shot("team-load", 1200, 1350, atWidth(1200.dp) { TeamMembersScreen(board) }),
            Shot("team-load-narrow", 360, 1900, atWidth(360.dp) { TeamMembersScreen(board) }),
            Shot("team-member-load", 900, 1950, atWidth(900.dp) { TeamMembersScreen(board, initialSheetMemberId = alexId) }),
            Shot("team-member-load-narrow", 360, 1950, atWidth(360.dp) { TeamMembersScreen(board, initialSheetMemberId = alexId) }),
            Shot("team-suggestion", 1200, 1300, atWidth(1200.dp) { TeamBacklogScreen(board, initialSuggestion = true) }),
            Shot("team-suggestion-narrow", 360, 900, atWidth(360.dp) { TeamBacklogScreen(board, initialSuggestion = true) }),
            Shot("team-task-sheet", 900, 1100, taskSheet(900.dp)),
            Shot("team-task-sheet-narrow", 360, 1100, taskSheet(360.dp)),
            Shot("team-task-sheet-details", 900, 1500, taskSheet(900.dp, history = false)),
            Shot("team-task-sheet-details-narrow", 360, 1800, taskSheet(360.dp, history = false)),
            // Jalon E5 : Prévisions avec un résultat (périmètre, modèle, options, panneaux, scénarios), éditeur de scénario, comparaison.
            Shot("team-forecast", 1200, 2700, atWidth(1200.dp) { ForecastScreen(forecastServices) }),
            Shot("team-forecast-narrow", 360, 3000, atWidth(360.dp) { ForecastScreen(forecastServices) }),
            Shot("team-scenario-editor", 900, 1000, atWidth(900.dp) { scenarioEditor(compact = false)() }),
            Shot("team-scenario-editor-narrow", 360, 1000, atWidth(360.dp) { scenarioEditor(compact = true)() }),
            Shot("team-comparison", 1200, 1700, atWidth(1200.dp) { ForecastScreen(comparisonServices) }),
            Shot("team-comparison-narrow", 360, 2000, atWidth(360.dp) { ForecastScreen(comparisonServices) }),
        )
        for ((name, width, height, content) in shots) {
            val png = render(width, height, content)
            output?.let { it.mkdirs(); File(it, "desktop-$name.png").writeBytes(png) }
        }
        // Les appels natifs des espaces de travail, sur le système qui lance l'auto-test (docs/spec/chrono-visible.md R10 à R12).
        val workspaces = AllWorkspaces.probe()
        output?.let { File(it, "workspaces.txt").writeText("$workspaces\n") }
        println("Espaces de travail : $workspaces")
        println("Kairos ${KairosBuild.VERSION_NAME} : auto-test réussi")
        0
    } catch (e: Throwable) {
        System.err.println("Kairos : auto-test en échec")
        e.printStackTrace()
        1
    }

    /** Graine fixe des captures de Prévisions : mêmes chiffres à chaque exécution (docs/spec/equipe-simulation.md). */
    private const val FORECAST_SEED = 20_261_001L

    /** Nombre maximal d'images (de 100 ms) attendues après le rendu initial pour que les calculs asynchrones aboutissent. */
    private const val MAX_SETTLE_FRAMES = 80

    private data class Shot(val name: String, val width: Int, val height: Int, val content: @Composable () -> Unit)

    private fun render(width: Int, height: Int, content: @Composable () -> Unit): ByteArray {
        val scene = ImageComposeScene(width, height, Density(1f), content = content)
        try {
            // Plusieurs images : laisse le temps aux ressources (polices, chaînes) de se charger.
            var image = scene.render(0)
            for (frame in 1..10) image = scene.render(frame * 100_000_000L)
            var png = requireNotNull(image.encodeToData(EncodedImageFormat.PNG)) { "encodage PNG" }.bytes
            // Les calculs lourds de l'espace Équipe (charge, suggestion) se font hors composition, en temps réel :
            // on attend que l'image ne change plus (l'indicateur de progression, animé, la fait changer tant que ça calcule).
            var stable = 0
            var frame = 11
            while (stable < 2 && frame < 11 + MAX_SETTLE_FRAMES) {
                Thread.sleep(100)
                val next = requireNotNull(scene.render(frame++ * 100_000_000L).encodeToData(EncodedImageFormat.PNG)) { "encodage PNG" }.bytes
                stable = if (next.contentEquals(png)) stable + 1 else 0
                png = next
            }
            return png
        } finally {
            scene.close()
        }
    }
}

/** Micro et lecteur simulés des captures (docs/spec/notes-vocales.md) : rien n'est lu ni joué, l'écran a ce qu'il faut. */
private object SelfTestVoice : com.skohscripts.kairos.ui.notes.VoiceService {
    override val canRecord = true
    override suspend fun record(): com.skohscripts.kairos.ui.notes.VoiceRecording? = null
    override fun player(data: String, durationMs: Long) = object : com.skohscripts.kairos.ui.notes.VoicePlayer {
        override val durationMs = durationMs
        override val positionMs = kotlinx.coroutines.flow.MutableStateFlow(durationMs / 3)
        override val playing = kotlinx.coroutines.flow.MutableStateFlow(false)
        override fun play() = Unit
        override fun pause() = Unit
        override fun seek(ms: Long) = Unit
        override fun release() = Unit
    }
}
