package com.skohscripts.kairos.ui.guide

import com.skohscripts.kairos.ui.generated.resources.card_online_connections_title
import com.skohscripts.kairos.ui.generated.resources.card_online_connections_body
import com.skohscripts.kairos.ui.generated.resources.card_caldav_body
import com.skohscripts.kairos.ui.generated.resources.card_caldav_title
import com.skohscripts.kairos.ui.generated.resources.card_caldav_tasks_body
import com.skohscripts.kairos.ui.generated.resources.card_caldav_tasks_title
import com.skohscripts.kairos.ui.generated.resources.card_gtd_title
import com.skohscripts.kairos.ui.generated.resources.card_note_images_body
import com.skohscripts.kairos.ui.generated.resources.card_note_images_title
import com.skohscripts.kairos.ui.generated.resources.card_voice_notes_body
import com.skohscripts.kairos.ui.generated.resources.card_voice_notes_title
import com.skohscripts.kairos.ui.generated.resources.card_share_body
import com.skohscripts.kairos.ui.generated.resources.card_share_title
import com.skohscripts.kairos.ui.generated.resources.card_gtd_body
import androidx.compose.ui.graphics.vector.ImageVector
import com.skohscripts.kairos.ui.Platform
import com.skohscripts.kairos.ui.generated.resources.Res
import com.skohscripts.kairos.ui.generated.resources.card_shortcuts_title
import com.skohscripts.kairos.ui.generated.resources.card_shortcuts_body
import com.skohscripts.kairos.ui.generated.resources.card_placement_title
import com.skohscripts.kairos.ui.generated.resources.card_placement_body
import com.skohscripts.kairos.ui.generated.resources.card_afternoon_dip_title
import com.skohscripts.kairos.ui.generated.resources.card_afternoon_dip_body
import com.skohscripts.kairos.ui.generated.resources.card_holidays_title
import com.skohscripts.kairos.ui.generated.resources.card_holidays_body
import com.skohscripts.kairos.ui.generated.resources.card_holiday_countries_title
import com.skohscripts.kairos.ui.generated.resources.card_holiday_countries_body
import com.skohscripts.kairos.ui.generated.resources.card_holiday_calendars_title
import com.skohscripts.kairos.ui.generated.resources.card_holiday_calendars_body
import com.skohscripts.kairos.ui.generated.resources.card_timeline_title
import com.skohscripts.kairos.ui.generated.resources.card_timeline_body
import com.skohscripts.kairos.ui.generated.resources.card_alerts_title
import com.skohscripts.kairos.ui.generated.resources.card_timer_guard_body
import com.skohscripts.kairos.ui.generated.resources.card_timer_guard_title
import com.skohscripts.kairos.ui.generated.resources.card_chrono_bells_title
import com.skohscripts.kairos.ui.generated.resources.card_chrono_bells_body
import com.skohscripts.kairos.ui.generated.resources.card_pomodoro_breaks_body
import com.skohscripts.kairos.ui.generated.resources.card_pomodoro_breaks_title
import com.skohscripts.kairos.ui.generated.resources.card_time_spent_title
import com.skohscripts.kairos.ui.generated.resources.card_time_spent_body
import com.skohscripts.kairos.ui.generated.resources.card_interruptions_title
import com.skohscripts.kairos.ui.generated.resources.card_mini_timer_body
import com.skohscripts.kairos.ui.generated.resources.card_mini_timer_title
import com.skohscripts.kairos.ui.generated.resources.card_recap_period_body
import com.skohscripts.kairos.ui.generated.resources.card_recap_period_title
import com.skohscripts.kairos.ui.generated.resources.card_interruptions_body
import com.skohscripts.kairos.ui.generated.resources.card_day_brief_title
import com.skohscripts.kairos.ui.generated.resources.card_day_brief_body
import com.skohscripts.kairos.ui.generated.resources.card_alerts_body
import com.skohscripts.kairos.ui.generated.resources.card_subtasks_edit_title
import com.skohscripts.kairos.ui.generated.resources.card_subtasks_edit_body
import com.skohscripts.kairos.ui.generated.resources.card_snooze_title
import com.skohscripts.kairos.ui.generated.resources.card_snooze_body
import com.skohscripts.kairos.ui.generated.resources.card_deep_work_title
import com.skohscripts.kairos.ui.generated.resources.card_deep_work_body
import com.skohscripts.kairos.ui.generated.resources.card_phone_calendars_title
import com.skohscripts.kairos.ui.generated.resources.card_phone_calendars_body
import com.skohscripts.kairos.ui.generated.resources.card_team_first_task_title
import com.skohscripts.kairos.ui.generated.resources.card_team_first_task_body
import com.skohscripts.kairos.ui.generated.resources.card_team_my_work_title
import com.skohscripts.kairos.ui.generated.resources.card_team_my_work_body
import com.skohscripts.kairos.ui.generated.resources.card_team_load_title
import com.skohscripts.kairos.ui.generated.resources.card_team_load_body
import com.skohscripts.kairos.ui.generated.resources.card_theme_color_title
import com.skohscripts.kairos.ui.generated.resources.card_theme_color_body
import com.skohscripts.kairos.ui.generated.resources.card_web_version_title
import com.skohscripts.kairos.ui.generated.resources.card_web_version_body
import com.skohscripts.kairos.ui.generated.resources.card_self_hosted_title
import com.skohscripts.kairos.ui.generated.resources.card_self_hosted_body
import com.skohscripts.kairos.ui.generated.resources.card_guide_memory_title
import com.skohscripts.kairos.ui.generated.resources.card_guide_memory_body
import com.skohscripts.kairos.ui.generated.resources.card_week_move_title
import com.skohscripts.kairos.ui.generated.resources.card_week_move_body
import com.skohscripts.kairos.ui.generated.resources.card_stats_explore_title
import com.skohscripts.kairos.ui.generated.resources.card_stats_explore_body
import com.skohscripts.kairos.ui.generated.resources.card_holidays_slots_title
import com.skohscripts.kairos.ui.generated.resources.card_holidays_slots_body
import com.skohscripts.kairos.ui.generated.resources.card_slots_month_body
import com.skohscripts.kairos.ui.generated.resources.card_calendar_import_body
import com.skohscripts.kairos.ui.generated.resources.card_calendar_import_title
import com.skohscripts.kairos.ui.generated.resources.card_linked_file_body
import com.skohscripts.kairos.ui.generated.resources.card_linked_file_title
import com.skohscripts.kairos.ui.generated.resources.card_sync_body
import com.skohscripts.kairos.ui.generated.resources.card_sync_title
import com.skohscripts.kairos.ui.generated.resources.card_month_body
import com.skohscripts.kairos.ui.generated.resources.card_correct_body
import com.skohscripts.kairos.ui.generated.resources.card_trends_body
import com.skohscripts.kairos.ui.generated.resources.card_reminders_body
import com.skohscripts.kairos.ui.generated.resources.card_besthours_eff_body
import com.skohscripts.kairos.ui.generated.resources.card_besthours_eff_title
import com.skohscripts.kairos.ui.generated.resources.card_guided_walks_body
import com.skohscripts.kairos.ui.generated.resources.card_guided_walks_title
import com.skohscripts.kairos.ui.generated.resources.card_languages_body
import com.skohscripts.kairos.ui.generated.resources.card_languages_title
import com.skohscripts.kairos.ui.generated.resources.card_level_names_body
import com.skohscripts.kairos.ui.generated.resources.card_level_names_title
import com.skohscripts.kairos.ui.generated.resources.card_reminders_title
import com.skohscripts.kairos.ui.generated.resources.card_trends_title
import com.skohscripts.kairos.ui.generated.resources.card_correct_title
import com.skohscripts.kairos.ui.generated.resources.card_month_title
import com.skohscripts.kairos.ui.generated.resources.card_slots_month_title
import com.skohscripts.kairos.ui.generated.resources.card_settings_categories_title
import com.skohscripts.kairos.ui.generated.resources.card_settings_categories_body
import com.skohscripts.kairos.ui.generated.resources.card_darktheme_title
import com.skohscripts.kairos.ui.generated.resources.card_text_zoom_title
import com.skohscripts.kairos.ui.generated.resources.card_text_zoom_body
import com.skohscripts.kairos.ui.generated.resources.card_ui_style_body
import com.skohscripts.kairos.ui.generated.resources.card_ui_style_title
import com.skohscripts.kairos.ui.generated.resources.card_daily_summary_body
import com.skohscripts.kairos.ui.generated.resources.card_daily_summary_title
import com.skohscripts.kairos.ui.generated.resources.card_darktheme_body
import com.skohscripts.kairos.ui.generated.resources.card_besthours_apply_body
import com.skohscripts.kairos.ui.generated.resources.card_besthours_apply_title
import com.skohscripts.kairos.ui.generated.resources.card_besthours_body
import com.skohscripts.kairos.ui.generated.resources.card_besthours_title
import com.skohscripts.kairos.ui.generated.resources.card_contexts_body
import com.skohscripts.kairos.ui.generated.resources.card_contexts_title
import com.skohscripts.kairos.ui.generated.resources.card_dependencies_body
import com.skohscripts.kairos.ui.generated.resources.card_dependencies_title
import com.skohscripts.kairos.ui.generated.resources.card_discover_body
import com.skohscripts.kairos.ui.generated.resources.card_demo_title
import com.skohscripts.kairos.ui.generated.resources.card_demo_body
import com.skohscripts.kairos.ui.generated.resources.card_discover_title
import com.skohscripts.kairos.ui.generated.resources.card_feedback_body
import com.skohscripts.kairos.ui.generated.resources.card_feedback_title
import com.skohscripts.kairos.ui.generated.resources.card_tips_body
import com.skohscripts.kairos.ui.generated.resources.card_tips_title
import com.skohscripts.kairos.ui.generated.resources.card_first_task_body
import com.skohscripts.kairos.ui.generated.resources.card_first_task_title
import com.skohscripts.kairos.ui.generated.resources.card_hours_body
import com.skohscripts.kairos.ui.generated.resources.card_hours_title
import com.skohscripts.kairos.ui.generated.resources.card_learned_body
import com.skohscripts.kairos.ui.generated.resources.card_learned_title
import com.skohscripts.kairos.ui.generated.resources.card_model_body
import com.skohscripts.kairos.ui.generated.resources.card_model_title
import com.skohscripts.kairos.ui.generated.resources.card_model_review_body
import com.skohscripts.kairos.ui.generated.resources.card_model_review_title
import com.skohscripts.kairos.ui.generated.resources.card_lingering_body
import com.skohscripts.kairos.ui.generated.resources.card_lingering_title
import com.skohscripts.kairos.ui.generated.resources.card_recap_body
import com.skohscripts.kairos.ui.generated.resources.card_recap_title
import com.skohscripts.kairos.ui.generated.resources.card_suspect_timers_body
import com.skohscripts.kairos.ui.generated.resources.card_suspect_timers_title
import com.skohscripts.kairos.ui.generated.resources.card_task_forecast_body
import com.skohscripts.kairos.ui.generated.resources.card_task_forecast_title
import com.skohscripts.kairos.ui.generated.resources.card_points_body
import com.skohscripts.kairos.ui.generated.resources.card_points_title
import com.skohscripts.kairos.ui.generated.resources.card_recurrence_body
import com.skohscripts.kairos.ui.generated.resources.card_recurrence_custom_body
import com.skohscripts.kairos.ui.generated.resources.card_recurrence_custom_title
import com.skohscripts.kairos.ui.generated.resources.card_recurrence_title
import com.skohscripts.kairos.ui.generated.resources.card_skipped_months_body
import com.skohscripts.kairos.ui.generated.resources.card_skipped_months_title
import com.skohscripts.kairos.ui.generated.resources.card_score_body
import com.skohscripts.kairos.ui.generated.resources.card_score_title
import com.skohscripts.kairos.ui.generated.resources.card_settings_body
import com.skohscripts.kairos.ui.generated.resources.card_settings_title
import com.skohscripts.kairos.ui.generated.resources.card_slots_body
import com.skohscripts.kairos.ui.generated.resources.card_slots_title
import com.skohscripts.kairos.ui.generated.resources.card_split_advice_body
import com.skohscripts.kairos.ui.generated.resources.card_split_advice_title
import com.skohscripts.kairos.ui.generated.resources.card_subtasks_body
import com.skohscripts.kairos.ui.generated.resources.card_subtasks_title
import com.skohscripts.kairos.ui.generated.resources.card_week_body
import com.skohscripts.kairos.ui.generated.resources.card_week_title
import com.skohscripts.kairos.ui.generated.resources.card_widgets_body
import com.skohscripts.kairos.ui.generated.resources.card_widgets_title
import com.skohscripts.kairos.ui.generated.resources.chapter_first_steps
import com.skohscripts.kairos.ui.generated.resources.chapter_follow
import com.skohscripts.kairos.ui.generated.resources.chapter_organize
import com.skohscripts.kairos.ui.generated.resources.chapter_plan
import com.skohscripts.kairos.ui.generated.resources.chapter_settings
import com.skohscripts.kairos.ui.generated.resources.chapter_team
import com.skohscripts.kairos.ui.generated.resources.guide_team_assign_body
import com.skohscripts.kairos.ui.generated.resources.guide_team_assign_title
import com.skohscripts.kairos.ui.generated.resources.guide_team_backlog_body
import com.skohscripts.kairos.ui.generated.resources.guide_team_backlog_title
import com.skohscripts.kairos.ui.generated.resources.guide_team_board_body
import com.skohscripts.kairos.ui.generated.resources.guide_team_board_title
import com.skohscripts.kairos.ui.generated.resources.guide_team_exchanges_body
import com.skohscripts.kairos.ui.generated.resources.guide_team_exchanges_title
import com.skohscripts.kairos.ui.generated.resources.guide_team_forecast_body
import com.skohscripts.kairos.ui.generated.resources.guide_team_forecast_title
import com.skohscripts.kairos.ui.generated.resources.guide_team_members_body
import com.skohscripts.kairos.ui.generated.resources.guide_team_members_title
import com.skohscripts.kairos.ui.generated.resources.guide_you_capture_body
import com.skohscripts.kairos.ui.generated.resources.guide_you_capture_title
import com.skohscripts.kairos.ui.generated.resources.guide_you_data_body
import com.skohscripts.kairos.ui.generated.resources.guide_you_data_title
import com.skohscripts.kairos.ui.generated.resources.guide_you_do_body
import com.skohscripts.kairos.ui.generated.resources.guide_you_do_title
import com.skohscripts.kairos.ui.generated.resources.guide_you_qualify_body
import com.skohscripts.kairos.ui.generated.resources.guide_you_qualify_title
import com.skohscripts.kairos.ui.generated.resources.guide_you_stats_body
import com.skohscripts.kairos.ui.generated.resources.guide_you_stats_title
import com.skohscripts.kairos.ui.generated.resources.guide_you_time_body
import com.skohscripts.kairos.ui.generated.resources.guide_you_time_title
import com.skohscripts.kairos.ui.icons.KairosIcons
import com.skohscripts.kairos.ui.navigation.Destination
import com.skohscripts.kairos.ui.navigation.TeamDestination
import org.jetbrains.compose.resources.StringResource
import com.skohscripts.kairos.ui.generated.resources.card_habits_title
import com.skohscripts.kairos.ui.generated.resources.card_habits_body

/** Les chapitres du hub « Découvrir Kairos » (docs/spec/visite-guidee.md). [TEAM] n'est proposé que si l'espace Équipe est activé. */
enum class GuideChapter(val title: StringResource, val icon: () -> ImageVector) {
    FIRST_STEPS(Res.string.chapter_first_steps, { KairosIcons.PlayArrow }),
    PLAN(Res.string.chapter_plan, { KairosIcons.Today }),
    FOLLOW(Res.string.chapter_follow, { KairosIcons.Schedule }),
    ORGANIZE(Res.string.chapter_organize, { KairosIcons.Layers }),
    TEAM(Res.string.chapter_team, { KairosIcons.Groups }),
    SETTINGS(Res.string.chapter_settings, { KairosIcons.Settings }),
}

/**
 * Une fonctionnalité de Kairos décrite une seule fois (docs/spec/visite-guidee.md § Catalogue piloté par les données) : la
 * visite, le hub « Découvrir Kairos » et la section « Nouveau dans cette version » de l'Accueil la lisent. [since] : version
 * de livraison (`"3.4.0"`) ; [tour] : l'étape fait partie de la visite initiale de l'espace Perso.
 */
data class FeatureCard(
    val id: String,
    val chapter: GuideChapter,
    val icon: () -> ImageVector,
    val title: StringResource,
    val body: StringResource,
    val target: GuideTarget,
    val since: String = "3.0.0",
    val tour: Boolean = false,
    /** Plateformes où la fonctionnalité existe (docs/spec/liste-fonctionnalites.md) ; toutes par défaut, pastille sinon. */
    val platforms: Set<Platform> = ALL_PLATFORMS,
) {
    /** La fonctionnalité n'existe pas partout : la liste et la page Fonctionnalités du site le disent. */
    val limited: Boolean get() = platforms != ALL_PLATFORMS

    companion object {
        val ALL_PLATFORMS: Set<Platform> = Platform.entries.toSet()
    }
}

/** Le catalogue, ses sélections et le lien avec la page Fonctionnalités du site. */
object FeatureCatalog {
    /**
     * Toutes les cartes, **dans l'ordre de la visite** : la visite initiale de l'espace Perso en est la sélection [FeatureCard.tour]
     * hors Équipe, celle de l'espace Équipe la sélection [FeatureCard.tour] du chapitre [GuideChapter.TEAM]. Les ids sont stables (ils relient la liste de la page Fonctionnalités du site).
     */
    val cards: List<FeatureCard> = listOf(
        // --- Premiers pas
        FeatureCard("capture", GuideChapter.FIRST_STEPS, { KairosIcons.Notes }, Res.string.guide_you_capture_title, Res.string.guide_you_capture_body, GuideTarget.Personal(Destination.NOTES), tour = true),
        // Partager vers Kairos (docs/spec/partage-android.md, issue #293) : la feuille de partage n'existe que sur Android.
        FeatureCard("share", GuideChapter.FIRST_STEPS, { KairosIcons.Share }, Res.string.card_share_title, Res.string.card_share_body, GuideTarget.Personal(Destination.NOTES), since = "4.6.0", platforms = setOf(Platform.ANDROID)),
        // Images dans les notes (docs/spec/notes-images.md, issue #295) : toutes les plateformes.
        FeatureCard("note-images", GuideChapter.FIRST_STEPS, { KairosIcons.AddPhotoAlternate }, Res.string.card_note_images_title, Res.string.card_note_images_body, GuideTarget.Personal(Destination.NOTES), since = "4.6.0"),
        FeatureCard("voice-notes", GuideChapter.FIRST_STEPS, { KairosIcons.Mic }, Res.string.card_voice_notes_title, Res.string.card_voice_notes_body, GuideTarget.Personal(Destination.NOTES), since = "4.6.0"),
        FeatureCard("gtd", GuideChapter.FIRST_STEPS, { KairosIcons.Help }, Res.string.card_gtd_title, Res.string.card_gtd_body, GuideTarget.Personal(Destination.NOTES), since = "4.1.0"),
        FeatureCard("shortcuts", GuideChapter.FIRST_STEPS, { KairosIcons.Keyboard }, Res.string.card_shortcuts_title, Res.string.card_shortcuts_body, GuideTarget.Personal(Destination.DAY), since = "3.0.0", platforms = setOf(Platform.DESKTOP, Platform.WEB)),
        FeatureCard("qualify", GuideChapter.FIRST_STEPS, { KairosIcons.Edit }, Res.string.guide_you_qualify_title, Res.string.guide_you_qualify_body, GuideTarget.Personal(Destination.DAY, GuideSection.DAY_INBOX), tour = true),
        FeatureCard("do", GuideChapter.FIRST_STEPS, { KairosIcons.Today }, Res.string.guide_you_do_title, Res.string.guide_you_do_body, GuideTarget.Personal(Destination.DAY, GuideSection.DAY_AGENDA), tour = true),
        FeatureCard("discover", GuideChapter.FIRST_STEPS, { KairosIcons.Layers }, Res.string.card_discover_title, Res.string.card_discover_body, GuideTarget.Personal(Destination.HOME), since = "3.4.0"),
        FeatureCard("first_task", GuideChapter.FIRST_STEPS, { KairosIcons.Add }, Res.string.card_first_task_title, Res.string.card_first_task_body, GuideTarget.FirstTask, since = "3.4.0"),
        FeatureCard("demo", GuideChapter.FIRST_STEPS, { KairosIcons.Science }, Res.string.card_demo_title, Res.string.card_demo_body, GuideTarget.Demo, since = "3.13.0"),
        FeatureCard("guide_memory", GuideChapter.FIRST_STEPS, { KairosIcons.Spot }, Res.string.card_guide_memory_title, Res.string.card_guide_memory_body, GuideTarget.Personal(Destination.HOME), since = "3.7.0"),
        FeatureCard("guided_walks", GuideChapter.FIRST_STEPS, { KairosIcons.Repeat }, Res.string.card_guided_walks_title, Res.string.card_guided_walks_body, GuideTarget.Personal(Destination.HOME), since = "3.9.0"),
        FeatureCard("feedback", GuideChapter.FIRST_STEPS, { KairosIcons.Feedback }, Res.string.card_feedback_title, Res.string.card_feedback_body, GuideTarget.Feedback, since = "4.1.0"),
        // Conseils au bon moment (docs/spec/conseils.md, issue #221) : la carte montre l'interrupteur « Conseils ».
        FeatureCard("tips", GuideChapter.FIRST_STEPS, { KairosIcons.Lightbulb }, Res.string.card_tips_title, Res.string.card_tips_body, GuideTarget.Settings(GuideSection.SETTINGS_TIPS), since = "4.2.0"),
        // --- Planifier
        FeatureCard("points", GuideChapter.PLAN, { KairosIcons.Balance }, Res.string.card_points_title, Res.string.card_points_body, GuideTarget.Personal(Destination.DAY, GuideSection.DAY_INBOX)),
        // Conseil de découpage (docs/spec/sous-taches.md § Conseil, issue #201) : dans la fiche, sous les points.
        FeatureCard("split_advice", GuideChapter.PLAN, { KairosIcons.Layers }, Res.string.card_split_advice_title, Res.string.card_split_advice_body, GuideTarget.Personal(Destination.DAY, GuideSection.DAY_INBOX), since = "4.1.0"),
        FeatureCard("level_names", GuideChapter.PLAN, { KairosIcons.Flag }, Res.string.card_level_names_title, Res.string.card_level_names_body, GuideTarget.Settings(GuideSection.SETTINGS_LEVELS), since = "3.9.0"),
        FeatureCard("score", GuideChapter.PLAN, { KairosIcons.Star }, Res.string.card_score_title, Res.string.card_score_body, GuideTarget.Personal(Destination.DAY, GuideSection.DAY_AGENDA)),
        FeatureCard("placement", GuideChapter.PLAN, { KairosIcons.Calculate }, Res.string.card_placement_title, Res.string.card_placement_body, GuideTarget.Personal(Destination.DAY, GuideSection.DAY_AGENDA), since = "3.0.0"),
        FeatureCard("afternoon_dip", GuideChapter.PLAN, { KairosIcons.WbTwilight }, Res.string.card_afternoon_dip_title, Res.string.card_afternoon_dip_body, GuideTarget.Settings(), since = "3.0.0"),
        FeatureCard("contexts", GuideChapter.PLAN, { KairosIcons.Layers }, Res.string.card_contexts_title, Res.string.card_contexts_body, GuideTarget.Settings(GuideSection.SETTINGS_CONTEXTS), since = "3.5.0"),
        FeatureCard("besthours_apply", GuideChapter.PLAN, { KairosIcons.Schedule }, Res.string.card_besthours_apply_title, Res.string.card_besthours_apply_body, GuideTarget.Settings(GuideSection.SETTINGS_BEST_HOURS), since = "3.6.0"),
        FeatureCard("hours", GuideChapter.PLAN, { KairosIcons.Schedule }, Res.string.card_hours_title, Res.string.card_hours_body, GuideTarget.Settings(GuideSection.SETTINGS_HOURS), since = "3.4.0"),
        FeatureCard("holidays", GuideChapter.PLAN, { KairosIcons.EventAvailable }, Res.string.card_holidays_title, Res.string.card_holidays_body, GuideTarget.Settings(GuideSection.SETTINGS_HOLIDAYS), since = "3.0.0"),
        FeatureCard("holiday_countries", GuideChapter.PLAN, { KairosIcons.EventAvailable }, Res.string.card_holiday_countries_title, Res.string.card_holiday_countries_body, GuideTarget.Settings(GuideSection.SETTINGS_HOLIDAYS), since = "4.4.0"),
        FeatureCard("holiday_calendars", GuideChapter.PLAN, { KairosIcons.EventAvailable }, Res.string.card_holiday_calendars_title, Res.string.card_holiday_calendars_body, GuideTarget.Settings(GuideSection.SETTINGS_DATA), since = "4.4.0"),
        // --- Suivre
        FeatureCard("timeline", GuideChapter.FOLLOW, { KairosIcons.Timeline }, Res.string.card_timeline_title, Res.string.card_timeline_body, GuideTarget.Personal(Destination.DAY), since = "3.0.0"),
        FeatureCard("time", GuideChapter.FOLLOW, { KairosIcons.Schedule }, Res.string.guide_you_time_title, Res.string.guide_you_time_body, GuideTarget.Personal(Destination.DAY, GuideSection.DAY_NOW), tour = true),
        FeatureCard("alerts", GuideChapter.FOLLOW, { KairosIcons.NotificationsActive }, Res.string.card_alerts_title, Res.string.card_alerts_body, GuideTarget.Personal(Destination.DAY, GuideSection.DAY_NOW), since = "3.0.0"),
        FeatureCard("timer_guard", GuideChapter.FOLLOW, { KairosIcons.Shield }, Res.string.card_timer_guard_title, Res.string.card_timer_guard_body, GuideTarget.Settings(GuideSection.SETTINGS_CHRONO), since = "4.1.0"),
        FeatureCard("chrono_bells", GuideChapter.FOLLOW, { KairosIcons.NotificationsActive }, Res.string.card_chrono_bells_title, Res.string.card_chrono_bells_body, GuideTarget.Settings(GuideSection.SETTINGS_CHRONO), since = "4.1.0"),
        // Durées réelles (docs/spec/durees-reelles.md, issue #271) : la question à la coche se voit dans la vue Jour.
        FeatureCard("time_spent", GuideChapter.FOLLOW, { KairosIcons.Schedule }, Res.string.card_time_spent_title, Res.string.card_time_spent_body, GuideTarget.Personal(Destination.DAY), since = "4.5.0"),
        // Dérangements (docs/spec/derangements.md, issue #272) : le bouton « Dérangé » de la vue Jour.
        FeatureCard("interruptions", GuideChapter.FOLLOW, { KairosIcons.FrontHand }, Res.string.card_interruptions_title, Res.string.card_interruptions_body, GuideTarget.Personal(Destination.DAY), since = "4.5.0"),
        // Chrono visible (docs/spec/chrono-visible.md, issue #324) : la mini-fenêtre du bureau, ouverte depuis « En ce moment ».
        FeatureCard("mini_timer", GuideChapter.FOLLOW, { KairosIcons.PictureInPictureAlt }, Res.string.card_mini_timer_title, Res.string.card_mini_timer_body, GuideTarget.Personal(Destination.DAY, GuideSection.DAY_NOW), since = "4.7.0", platforms = setOf(Platform.DESKTOP)),
        // Pauses au bon moment (docs/spec/pauses-pomodoro.md) : compte continu, fin de tâche, coche « Fait », note pour reprendre.
        FeatureCard("pomodoro_breaks", GuideChapter.FOLLOW, { KairosIcons.EditNote }, Res.string.card_pomodoro_breaks_title, Res.string.card_pomodoro_breaks_body, GuideTarget.Personal(Destination.DAY, GuideSection.DAY_NOW), since = "4.7.0"),
        // « Ta journée » (docs/spec/ta-journee.md, issue #274) : la carte en tête de la vue Jour.
        FeatureCard("day_brief", GuideChapter.FOLLOW, { KairosIcons.Today }, Res.string.card_day_brief_title, Res.string.card_day_brief_body, GuideTarget.Personal(Destination.DAY), since = "4.5.0"),
        FeatureCard("learned", GuideChapter.FOLLOW, { KairosIcons.TrendingUp }, Res.string.card_learned_title, Res.string.card_learned_body, GuideTarget.Settings(GuideSection.SETTINGS_LEARNED), since = "3.4.0"),
        FeatureCard("model", GuideChapter.FOLLOW, { KairosIcons.Model }, Res.string.card_model_title, Res.string.card_model_body, GuideTarget.Settings(GuideSection.SETTINGS_LEARNED), since = "4.0.0"),
        FeatureCard("task_forecast", GuideChapter.FOLLOW, { KairosIcons.Event }, Res.string.card_task_forecast_title, Res.string.card_task_forecast_body, GuideTarget.Personal(Destination.DAY), since = "4.1.0"),
        FeatureCard("suspect_timers", GuideChapter.FOLLOW, { KairosIcons.Schedule }, Res.string.card_suspect_timers_title, Res.string.card_suspect_timers_body, GuideTarget.Personal(Destination.STATS), since = "4.1.0"),
        FeatureCard("recap", GuideChapter.FOLLOW, { KairosIcons.Checklist }, Res.string.card_recap_title, Res.string.card_recap_body, GuideTarget.Personal(Destination.WEEK), since = "4.1.0"),
        FeatureCard("model_review", GuideChapter.FOLLOW, { KairosIcons.Model }, Res.string.card_model_review_title, Res.string.card_model_review_body, GuideTarget.Personal(Destination.WEEK), since = "4.1.0"),
        // Mode « Période » du Bilan (docs/spec/bilan.md, demande du propriétaire du 2026-12-12).
        FeatureCard("recap_period", GuideChapter.FOLLOW, { KairosIcons.Checklist }, Res.string.card_recap_period_title, Res.string.card_recap_period_body, GuideTarget.Personal(Destination.WEEK), since = "4.7.0"),
        FeatureCard("lingering", GuideChapter.FOLLOW, { KairosIcons.HourglassEmpty }, Res.string.card_lingering_title, Res.string.card_lingering_body, GuideTarget.Personal(Destination.WEEK), since = "4.1.0"),
        FeatureCard("besthours", GuideChapter.FOLLOW, { KairosIcons.Schedule }, Res.string.card_besthours_title, Res.string.card_besthours_body, GuideTarget.Personal(Destination.STATS, GuideSection.STATS_HOURS), since = "3.5.0"),
        FeatureCard("besthours_efficiency", GuideChapter.FOLLOW, { KairosIcons.Timer }, Res.string.card_besthours_eff_title, Res.string.card_besthours_eff_body, GuideTarget.Personal(Destination.STATS, GuideSection.STATS_HOURS), since = "3.9.0"),
        // Widgets Android (docs/spec/widgets-android.md) : la carte mène à la vue Jour, qu'ils reprennent.
        FeatureCard("widgets", GuideChapter.FOLLOW, { KairosIcons.Today }, Res.string.card_widgets_title, Res.string.card_widgets_body, GuideTarget.Personal(Destination.DAY, GuideSection.DAY_NOW), since = "3.12.0", platforms = setOf(Platform.ANDROID)),
        FeatureCard("week", GuideChapter.FOLLOW, { KairosIcons.DateRange }, Res.string.card_week_title, Res.string.card_week_body, GuideTarget.Personal(Destination.WEEK)),
        FeatureCard("month", GuideChapter.FOLLOW, { KairosIcons.CalendarMonth }, Res.string.card_month_title, Res.string.card_month_body, GuideTarget.Personal(Destination.WEEK), since = "3.8.0"),
        FeatureCard("week_move", GuideChapter.FOLLOW, { KairosIcons.SwapHoriz }, Res.string.card_week_move_title, Res.string.card_week_move_body, GuideTarget.Personal(Destination.WEEK), since = "3.7.0"),
        FeatureCard("stats", GuideChapter.FOLLOW, { KairosIcons.BarChart }, Res.string.guide_you_stats_title, Res.string.guide_you_stats_body, GuideTarget.Personal(Destination.STATS), tour = true),
        FeatureCard("stats_trends", GuideChapter.FOLLOW, { KairosIcons.ShowChart }, Res.string.card_trends_title, Res.string.card_trends_body, GuideTarget.Personal(Destination.STATS), since = "3.8.0"),
        FeatureCard("stats_correct", GuideChapter.FOLLOW, { KairosIcons.EditNote }, Res.string.card_correct_title, Res.string.card_correct_body, GuideTarget.Personal(Destination.STATS), since = "3.8.0"),
        FeatureCard("stats_explore", GuideChapter.FOLLOW, { KairosIcons.Download }, Res.string.card_stats_explore_title, Res.string.card_stats_explore_body, GuideTarget.Personal(Destination.STATS), since = "3.7.0"),
        // --- Organiser
        FeatureCard("subtasks", GuideChapter.ORGANIZE, { KairosIcons.Layers }, Res.string.card_subtasks_title, Res.string.card_subtasks_body, GuideTarget.Personal(Destination.DAY, GuideSection.DAY_PARENTS)),
        FeatureCard("subtasks_edit", GuideChapter.ORGANIZE, { KairosIcons.Checklist }, Res.string.card_subtasks_edit_title, Res.string.card_subtasks_edit_body, GuideTarget.Personal(Destination.DAY, GuideSection.DAY_PARENTS), since = "3.3.0"),
        FeatureCard("recurrence", GuideChapter.ORGANIZE, { KairosIcons.Repeat }, Res.string.card_recurrence_title, Res.string.card_recurrence_body, GuideTarget.Personal(Destination.DAY)),
        // Récurrence personnalisée (docs/spec/recurrence.md, issue #335) : une carte à part, qui dit toutes les nouveautés.
        FeatureCard("recurrence_custom", GuideChapter.ORGANIZE, { KairosIcons.EventRepeat }, Res.string.card_recurrence_custom_title, Res.string.card_recurrence_custom_body, GuideTarget.Personal(Destination.DAY), since = "4.8.0"),
        // Habitudes (docs/spec/habitudes.md, issue #284) : la carte lance l'accompagnement de la première habitude.
        FeatureCard("habits", GuideChapter.ORGANIZE, { KairosIcons.SelfImprovement }, Res.string.card_habits_title, Res.string.card_habits_body, GuideTarget.Habit(), since = "4.6.0"),
        FeatureCard("skipped_months", GuideChapter.ORGANIZE, { KairosIcons.EventRepeat }, Res.string.card_skipped_months_title, Res.string.card_skipped_months_body, GuideTarget.Personal(Destination.DAY), since = "3.13.0"),
        FeatureCard("snooze", GuideChapter.ORGANIZE, { KairosIcons.Snooze }, Res.string.card_snooze_title, Res.string.card_snooze_body, GuideTarget.Personal(Destination.DAY, GuideSection.DAY_AGENDA), since = "3.0.0"),
        FeatureCard("dependencies", GuideChapter.ORGANIZE, { KairosIcons.Block }, Res.string.card_dependencies_title, Res.string.card_dependencies_body, GuideTarget.Personal(Destination.DAY, GuideSection.DAY_BLOCKED)),
        FeatureCard("slots", GuideChapter.ORGANIZE, { KairosIcons.PushPin }, Res.string.card_slots_title, Res.string.card_slots_body, GuideTarget.Personal(Destination.DAY)),
        FeatureCard("deep_work", GuideChapter.ORGANIZE, { KairosIcons.CenterFocusStrong }, Res.string.card_deep_work_title, Res.string.card_deep_work_body, GuideTarget.Personal(Destination.DAY), since = "3.0.0"),
        FeatureCard("holidays_slots", GuideChapter.ORGANIZE, { KairosIcons.EventBusy }, Res.string.card_holidays_slots_title, Res.string.card_holidays_slots_body, GuideTarget.Settings(GuideSection.SETTINGS_HOLIDAYS), since = "3.7.0"),
        FeatureCard("slots_month", GuideChapter.ORGANIZE, { KairosIcons.Repeat }, Res.string.card_slots_month_title, Res.string.card_slots_month_body, GuideTarget.Personal(Destination.DAY), since = "3.8.0"),
        FeatureCard("calendar_import", GuideChapter.ORGANIZE, { KairosIcons.Event }, Res.string.card_calendar_import_title, Res.string.card_calendar_import_body, GuideTarget.Settings(GuideSection.SETTINGS_DATA), since = "3.10.0"),
        FeatureCard("phone_calendars", GuideChapter.ORGANIZE, { KairosIcons.Mobile }, Res.string.card_phone_calendars_title, Res.string.card_phone_calendars_body, GuideTarget.Settings(GuideSection.SETTINGS_DATA), since = "3.10.0", platforms = setOf(Platform.ANDROID)),
        FeatureCard("online_connections", GuideChapter.ORGANIZE, { KairosIcons.Sync }, Res.string.card_online_connections_title, Res.string.card_online_connections_body, GuideTarget.Settings(GuideSection.SETTINGS_DATA), since = "4.2.0"),
        FeatureCard("caldav", GuideChapter.ORGANIZE, { KairosIcons.Sync }, Res.string.card_caldav_title, Res.string.card_caldav_body, GuideTarget.Settings(GuideSection.SETTINGS_DATA), since = "4.4.0", platforms = setOf(Platform.ANDROID, Platform.DESKTOP)),
        // Tâches CalDAV (docs/spec/taches-caldav.md R10) : la boîte de réception, puis le miroir, sur la même carte.
        FeatureCard("caldav_tasks", GuideChapter.ORGANIZE, { KairosIcons.Inbox }, Res.string.card_caldav_tasks_title, Res.string.card_caldav_tasks_body, GuideTarget.Settings(GuideSection.SETTINGS_DATA), since = "4.11.0", platforms = setOf(Platform.ANDROID, Platform.DESKTOP)),
        // Synchronisation par fichier (docs/spec/synchronisation.md) : la carte mène à Réglages → Données.
        FeatureCard("sync", GuideChapter.ORGANIZE, { KairosIcons.Sync }, Res.string.card_sync_title, Res.string.card_sync_body, GuideTarget.Settings(GuideSection.SETTINGS_DATA), since = "4.0.0"),
        // --- Équipe
        FeatureCard("team_first_task", GuideChapter.TEAM, { KairosIcons.Assignment }, Res.string.card_team_first_task_title, Res.string.card_team_first_task_body, GuideTarget.Team(TeamDestination.BACKLOG), since = "3.8.0"),
        FeatureCard("team_members", GuideChapter.TEAM, { KairosIcons.Groups }, Res.string.guide_team_members_title, Res.string.guide_team_members_body, GuideTarget.Team(TeamDestination.MEMBERS), since = "3.1.0", tour = true),
        FeatureCard("team_my_work", GuideChapter.TEAM, { KairosIcons.Person }, Res.string.card_team_my_work_title, Res.string.card_team_my_work_body, GuideTarget.Team(TeamDestination.MEMBERS), since = "3.3.0"),
        FeatureCard("team_backlog", GuideChapter.TEAM, { KairosIcons.Stacks }, Res.string.guide_team_backlog_title, Res.string.guide_team_backlog_body, GuideTarget.Team(TeamDestination.BACKLOG), since = "3.1.0", tour = true),
        FeatureCard("team_assign", GuideChapter.TEAM, { KairosIcons.PersonAdd }, Res.string.guide_team_assign_title, Res.string.guide_team_assign_body, GuideTarget.Team(TeamDestination.BACKLOG), since = "3.1.0", tour = true),
        FeatureCard("team_board", GuideChapter.TEAM, { KairosIcons.ViewKanban }, Res.string.guide_team_board_title, Res.string.guide_team_board_body, GuideTarget.Team(TeamDestination.BOARD), since = "3.1.0", tour = true),
        FeatureCard("team_load", GuideChapter.TEAM, { KairosIcons.Speed }, Res.string.card_team_load_title, Res.string.card_team_load_body, GuideTarget.Team(TeamDestination.MEMBERS), since = "3.1.0"),
        FeatureCard("team_forecast", GuideChapter.TEAM, { KairosIcons.Monitoring }, Res.string.guide_team_forecast_title, Res.string.guide_team_forecast_body, GuideTarget.Team(TeamDestination.FORECAST), since = "3.1.0", tour = true),
        FeatureCard("team_exchanges", GuideChapter.TEAM, { KairosIcons.SwapHoriz }, Res.string.guide_team_exchanges_title, Res.string.guide_team_exchanges_body, GuideTarget.Team(TeamDestination.MEMBERS, exchanges = true), since = "3.1.0", tour = true),
        // --- Réglages
        FeatureCard("settings", GuideChapter.SETTINGS, { KairosIcons.Settings }, Res.string.card_settings_title, Res.string.card_settings_body, GuideTarget.Settings(), since = "3.4.0"),
        FeatureCard("settings_categories", GuideChapter.SETTINGS, { KairosIcons.Tune }, Res.string.card_settings_categories_title, Res.string.card_settings_categories_body, GuideTarget.Settings(), since = "3.7.0"),
        FeatureCard("reminders", GuideChapter.SETTINGS, { KairosIcons.Alarm }, Res.string.card_reminders_title, Res.string.card_reminders_body, GuideTarget.Settings(GuideSection.SETTINGS_REMINDERS), since = "3.8.0"),
        FeatureCard("daily_summary", GuideChapter.SETTINGS, { KairosIcons.Alarm }, Res.string.card_daily_summary_title, Res.string.card_daily_summary_body, GuideTarget.Settings(GuideSection.SETTINGS_REMINDERS), since = "3.12.0"),
        FeatureCard("theme_color", GuideChapter.SETTINGS, { KairosIcons.Palette }, Res.string.card_theme_color_title, Res.string.card_theme_color_body, GuideTarget.Settings(GuideSection.SETTINGS_APPEARANCE), since = "3.1.0"),
        FeatureCard("darktheme", GuideChapter.SETTINGS, { KairosIcons.DarkMode }, Res.string.card_darktheme_title, Res.string.card_darktheme_body, GuideTarget.Settings(GuideSection.SETTINGS_APPEARANCE), since = "3.7.0"),
        FeatureCard("text_zoom", GuideChapter.SETTINGS, { KairosIcons.Palette }, Res.string.card_text_zoom_title, Res.string.card_text_zoom_body, GuideTarget.Settings(GuideSection.SETTINGS_APPEARANCE), since = "4.1.0"),
        FeatureCard("ui_style", GuideChapter.SETTINGS, { KairosIcons.Palette }, Res.string.card_ui_style_title, Res.string.card_ui_style_body, GuideTarget.Settings(GuideSection.SETTINGS_APPEARANCE), since = "4.3.0"),
        FeatureCard("languages", GuideChapter.SETTINGS, { KairosIcons.Translate }, Res.string.card_languages_title, Res.string.card_languages_body, GuideTarget.Settings(), since = "3.11.0"),
        FeatureCard("data", GuideChapter.SETTINGS, { KairosIcons.Description }, Res.string.guide_you_data_title, Res.string.guide_you_data_body, GuideTarget.Settings(GuideSection.SETTINGS_DATA), tour = true),
        FeatureCard("linked_file", GuideChapter.SETTINGS, { KairosIcons.Description }, Res.string.card_linked_file_title, Res.string.card_linked_file_body, GuideTarget.Settings(GuideSection.SETTINGS_DATA), since = "3.10.0"),
        FeatureCard("web_version", GuideChapter.SETTINGS, { KairosIcons.Web }, Res.string.card_web_version_title, Res.string.card_web_version_body, GuideTarget.Settings(GuideSection.SETTINGS_DATA), since = "3.0.0", platforms = setOf(Platform.WEB)),
        // Image de conteneur de la version web (docs/spec/container-image.md R12).
        FeatureCard("self_hosted", GuideChapter.SETTINGS, { KairosIcons.Web }, Res.string.card_self_hosted_title, Res.string.card_self_hosted_body, GuideTarget.Settings(GuideSection.SETTINGS_DATA), since = "4.9.0", platforms = setOf(Platform.WEB)),
    )

    /** Les cartes d'un chapitre, dans l'ordre. */
    fun chapter(chapter: GuideChapter): List<FeatureCard> = cards.filter { it.chapter == chapter }

    /** Les chapitres proposés : celui de l'équipe seulement si l'espace Équipe est activé. */
    fun chapters(teamEnabled: Boolean): List<GuideChapter> = GuideChapter.entries.filter { it != GuideChapter.TEAM || teamEnabled }

    /**
     * Les cartes que [version] ajoute : celles dont [FeatureCard.since] a les mêmes numéros majeur et mineur (une version corrective
     * `3.4.1` ou une préversion `3.4.0-beta.2` garde la section de la `3.4.0`). « Masquer » la retient pour [newsKey]
     * (docs/spec/visite-guidee.md § Persistance).
     */
    fun newIn(version: String): List<FeatureCard> {
        val minor = minorOf(version) ?: return emptyList()
        return cards.filter { minorOf(it.since) == minor }
    }

    /**
     * Versions du filtre « Nouveau depuis… » de la liste (docs/spec/liste-fonctionnalites.md) : les `since` distincts ramenés à
     * `X.Y.0`, du plus récent au plus ancien.
     */
    fun versions(): List<String> = cards.mapNotNull { minorOf(it.since) }.distinct()
        .sortedWith(compareByDescending<Pair<Int, Int>> { it.first }.thenByDescending { it.second })
        .map { (major, minor) -> "$major.$minor.0" }

    /** Les cartes arrivées à partir de [version] (même minor ou après), dans l'ordre du catalogue ; toutes si illisible. */
    fun since(version: String): List<FeatureCard> {
        val from = minorOf(version) ?: return cards
        return cards.filter { card -> minorOf(card.since)?.let { compareValuesBy(it, from, { v -> v.first }, { v -> v.second }) >= 0 } ?: true }
    }

    /** « majeur.mineur » de [version] (`3.7.1` → `"3.7"`), sous lequel « Masquer » la section « Nouveau » est retenu ; nul si illisible. */
    fun newsKey(version: String): String? = minorOf(version)?.let { (major, minor) -> "$major.$minor" }

    private fun minorOf(version: String): Pair<Int, Int>? {
        val parts = version.substringBefore('-').split('.')
        val major = parts.getOrNull(0)?.toIntOrNull() ?: return null
        val minor = parts.getOrNull(1)?.toIntOrNull() ?: return null
        return major to minor
    }

    /**
     * Les fonctionnalités en gras de la page Fonctionnalités du site (`site/pages/en/features.md`, « Features in detail » ;
     * elles étaient dans le `README.md` jusqu'au 2026-12-06, d'où le nom), chacune avec la carte qui la décrit : le test
     * `FeatureCatalogTest.readmeFeaturesAreCovered` compare cette table à la page. Ajouter une fonctionnalité à la page oblige
     * donc à la relier à une carte (la créer au besoin), dans le même changement.
     */
    val README_FEATURES: Map<String, String> = mapOf(
        "One-line capture" to "capture",
        "Share to Kairos" to "share",
        "Images in notes" to "note-images",
        "Voice notes" to "voice-notes",
        "GTD explained" to "gtd",
        "Full editing" to "qualify",
        "Editable subtasks" to "subtasks_edit",
        "Keyboard shortcuts" to "shortcuts",
        "Subtasks" to "subtasks",
        "Recurrence" to "recurrence",
        "Custom recurrence" to "recurrence_custom",
        "Skipped months" to "skipped_months",
        "Snooze and move" to "snooze",
        "Blockers" to "dependencies",
        "Score" to "score",
        "Placement" to "placement",
        "Fibonacci points" to "points",
        "Split advice" to "split_advice",
        "Level names" to "level_names",
        "Afternoon dip (14h55)" to "afternoon_dip",
        "Hours by day of the week" to "hours",
        "Several windows and contexts" to "contexts",
        "Learned durations" to "learned",
        "Machine-learning estimates" to "model",
        "Likely finish date" to "task_forecast",
        "Timers to check" to "suspect_timers",
        "Week and month recap" to "recap",
        "What Kairos learns" to "model_review",
        "Recap over a period" to "recap_period",
        "What lingers" to "lingering",
        "Working days and holidays" to "holidays",
        "Public holidays of your country" to "holiday_countries",
        "Holidays from a calendar" to "holiday_calendars",
        "Busy slots" to "slots",
        "Weekday slots skip holidays" to "holidays_slots",
        "Monthly slots, one day apart" to "slots_month",
        "Calendar import" to "calendar_import",
        "Phone calendars" to "phone_calendars",
        "Online connections" to "online_connections",
        "CalDAV calendars" to "caldav",
        "CalDAV tasks" to "caldav_tasks",
        "Deep work" to "deep_work",
        "Timeline" to "timeline",
        "Timer per task" to "time",
        "Three alerts" to "alerts",
        "Timer guard" to "timer_guard",
        "Pomodoro bells" to "chrono_bells",
        "Time spent in one tap" to "time_spent",
        "Interruptions" to "interruptions",
        "Timer mini window" to "mini_timer",
        "Breaks at the right moment" to "pomodoro_breaks",
        "Habits" to "habits",
        "Your day" to "day_brief",
        "Reminders" to "reminders",
        "Daily summary" to "daily_summary",
        "Day" to "do",
        "Home screen widgets" to "widgets",
        "Week" to "week",
        "Move from the week" to "week_move",
        "Month" to "month",
        "Statistics" to "stats",
        "Statistics your way" to "stats_explore",
        "Trends" to "stats_trends",
        "Correct the estimates" to "stats_correct",
        "When you work on each type" to "besthours",
        "Your most efficient hours" to "besthours_efficiency",
        "Best hours" to "besthours_apply",
        "Export and import" to "data",
        "Linked file" to "linked_file",
        "Sync between devices" to "sync",
        "Web version" to "web_version",
        "Your own server (Docker)" to "self_hosted",
        "Languages" to "languages",
        "Settings" to "settings",
        "Settings by category" to "settings_categories",
        "Guided first task" to "first_task",
        "Interactive demo" to "demo",
        "Discover Kairos" to "discover",
        "The guide remembers" to "guide_memory",
        "Recurring task and Settings, step by step" to "guided_walks",
        "Give feedback" to "feedback",
        "Tips at the right time" to "tips",
        "Guided first team task" to "team_first_task",
        "Members" to "team_members",
        "Team backlog" to "team_backlog",
        "Assignment" to "team_assign",
        "Tracking" to "team_board",
        "Load" to "team_load",
        "Forecasts" to "team_forecast",
        "Your personal work counts" to "team_my_work",
        "File exchanges" to "team_exchanges",
        "Theme color" to "theme_color",
        "Dark theme" to "darktheme",
        "Text size" to "text_zoom",
        "Cadran style" to "ui_style",
    )
}

/** Les deux visites de l'ancien accueil, devenues des **sélections** du catalogue (6 étapes chacune). */
object GuideSteps {
    fun of(kind: GuideKind): List<FeatureCard> = when (kind) {
        GuideKind.PERSONAL -> FeatureCatalog.cards.filter { it.tour && it.chapter != GuideChapter.TEAM }
        // Les six cartes d'origine du chapitre : la liste complète en a plus (une carte par fonctionnalité, issue #153).
        GuideKind.TEAM -> FeatureCatalog.chapter(GuideChapter.TEAM).filter { it.tour }
    }
}
