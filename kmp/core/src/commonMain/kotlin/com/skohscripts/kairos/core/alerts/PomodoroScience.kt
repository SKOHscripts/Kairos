package com.skohscripts.kairos.core.alerts

import com.skohscripts.kairos.core.science.Claim
import com.skohscripts.kairos.core.science.EvidenceLevel
import com.skohscripts.kairos.core.science.Reference
import com.skohscripts.kairos.core.science.ScienceBase

/**
 * Base scientifique des pauses du pomodoro (docs/spec/pauses-pomodoro.md § Ce que dit la recherche) : source unique de l'écran
 * « Sources scientifiques » de la carte « Alertes du chrono » et de la page « Pomodoro » du site (`make_science_pages.py`).
 * Chaque référence a été vérifiée le 2026-12-13 (DOI résolu par Crossref, résultat relu dans le résumé). Les textes des
 * affirmations vivent dans les six langues des ressources (`pomodoro_claim_p1` …). `PomodoroScienceTest` garde les liens.
 */
object PomodoroScience : ScienceBase {
    val REFERENCES: List<Reference> = listOf(
        Reference(
            "R1",
            "Albulescu, P., Macsinga, I., Rusu, A., Sulea, C., Bodnaru, A., & Tulbure, B. T. (2022). \"Give me a break!\" A systematic review and meta-analysis on the efficacy of micro-breaks for increasing well-being and performance. PLOS ONE, 17(8), e0272460.",
            "10.1371/journal.pone.0272460",
        ),
        Reference(
            "R2",
            "Ariga, A., & Lleras, A. (2011). Brief and rare mental \"breaks\" keep you focused: Deactivation and reactivation of task goals preempt vigilance decrements. Cognition, 118(3), 439–443.",
            "10.1016/j.cognition.2010.12.007",
        ),
        Reference(
            "R3",
            "Biwer, F., Wiradhany, W., oude Egbrink, M. G. A., & de Bruin, A. B. H. (2023). Understanding effort regulation: Comparing \"Pomodoro\" breaks and self-regulated breaks. British Journal of Educational Psychology, 93(S2), 353–367.",
            "10.1111/bjep.12593",
        ),
        Reference(
            "R4",
            "Smits, E. J. C., Wenzel, N., & de Bruin, A. (2025). Investigating the effectiveness of self-regulated, Pomodoro, and Flowtime break-taking techniques among students. Behavioral Sciences, 15(7), 861.",
            "10.3390/bs15070861",
        ),
        Reference(
            "R5",
            "Göksu, A., Wiradhany, W., & de Bruin, A. B. H. (2026). When to take a break: Comparing effects of systematic short (Pomodoro) and self-regulated breaks on subjective experience and actual learning. Behavioral Sciences, 16(7), 1158.",
            "10.3390/bs16071158",
        ),
        Reference(
            "R6",
            "Ogut, E. (2025). Assessing the efficacy of the Pomodoro technique in enhancing anatomy lesson retention during study sessions: A scoping review. BMC Medical Education, 25, 1440.",
            "10.1186/s12909-025-08001-0",
        ),
        Reference(
            "R7",
            "Sievertsen, H. H., Gino, F., & Piovesan, M. (2016). Cognitive fatigue influences students’ performance on standardized tests. Proceedings of the National Academy of Sciences, 113(10), 2621–2624.",
            "10.1073/pnas.1516947113",
        ),
        Reference(
            "R8",
            "Steinborn, M. B., & Huestegge, L. (2016). A walk down the lane gives wings to your brain: Restorative benefits of rest breaks on cognition and self-control. Applied Cognitive Psychology, 30(5), 795–805.",
            "10.1002/acp.3255",
        ),
        Reference(
            "R9",
            "Gilsoul, J., Libertiaux, V., & Collette, F. (2022). Cognitive fatigue in young, middle-aged, and older: Breaks as a way to recover. Applied Psychology, 71(4), 1565–1597.",
            "10.1111/apps.12358",
        ),
        Reference(
            "R10",
            "Chavaillaz, A., Schwaninger, A., Michel, S., & Sauer, J. (2019). Work design for airport security officers: Effects of rest break schedules and adaptable automation. Applied Ergonomics, 79, 66–75.",
            "10.1016/j.apergo.2019.04.004",
        ),
        Reference(
            "R11",
            "McLean, L., Tingley, M., Scott, R. N., & Rickards, J. (2001). Computer terminal work and the benefit of microbreaks. Applied Ergonomics, 32(3), 225–237.",
            "10.1016/S0003-6870(00)00071-5",
        ),
        Reference(
            "R12",
            "Galinsky, T. L., Swanson, N. G., Sauter, S. L., Hurrell, J. J., & Schleifer, L. M. (2000). A field study of supplementary rest breaks for data-entry operators. Ergonomics, 43(5), 622–638.",
            "10.1080/001401300184297",
        ),
        Reference(
            "R13",
            "Iqbal, S. T., & Bailey, B. P. (2008). Effects of intelligent notification management on users and their tasks. Proceedings of CHI ’08, 93–102.",
            "10.1145/1357054.1357070",
        ),
        Reference(
            "R14",
            "Powers, S. A., & Scerbo, M. W. (2023). Examining the effect of interruptions at different breakpoints and frequencies within a task. Human Factors, 65(1), 22–36.",
            "10.1177/00187208211009010",
        ),
        Reference(
            "R15",
            "Monk, C. A., Trafton, J. G., & Boehm-Davis, D. A. (2008). The effect of interruption duration and demand on resuming suspended goals. Journal of Experimental Psychology: Applied, 14(4), 299–313.",
            "10.1037/a0014402",
        ),
        Reference(
            "R16",
            "Mark, G., Gudith, D., & Klocke, U. (2008). The cost of interrupted work: More speed and stress. Proceedings of CHI ’08, 107–110.",
            "10.1145/1357054.1357072",
        ),
        Reference(
            "R17",
            "Leroy, S., & Glomb, T. M. (2018). Tasks interrupted: How anticipating time pressure on resumption of an interrupted task causes attention residue and low performance on interrupting tasks and how a \"ready-to-resume\" plan mitigates the effects. Organization Science, 29(3), 380–397.",
            "10.1287/orsc.2017.1184",
        ),
        Reference(
            "R18",
            "van Zoonen, W., & Scharp, Y. S. (2025). Managing daily work intrusions: An intervention to reduce attention residue and exhaustion. International Journal of Stress Management, 32(4), 395–407.",
            "10.1037/str0000362",
        ),
        Reference(
            "R19",
            "Masicampo, E. J., & Baumeister, R. F. (2011). Consider it done! Plan making can eliminate the cognitive effects of unfulfilled goals. Journal of Personality and Social Psychology, 101(4), 667–683.",
            "10.1037/a0024192",
        ),
        Reference(
            "R20",
            "Buehler, R., Griffin, D., & Ross, M. (1994). Exploring the \"planning fallacy\": Why people underestimate their task completion times. Journal of Personality and Social Psychology, 67(3), 366–381.",
            "10.1037/0022-3514.67.3.366",
        ),
        Reference(
            "R21",
            "Roy, M. M., Christenfeld, N. J. S., & McKenzie, C. R. M. (2005). Underestimating the duration of future events: Memory incorrectly used or memory bias? Psychological Bulletin, 131(5), 738–756.",
            "10.1037/0033-2909.131.5.738",
        ),
        Reference(
            "R22",
            "Kim, S., Park, Y., & Niu, Q. (2017). Micro-break activities at work to recover from daily work demands. Journal of Organizational Behavior, 38(1), 28–44.",
            "10.1002/job.2109",
        ),
        Reference(
            "R23",
            "Bennett, A. A., Gabriel, A. S., & Calderwood, C. (2020). Examining the interplay of micro-break durations and activities for employee recovery: A mixed-methods investigation. Journal of Occupational Health Psychology, 25(2), 126–142.",
            "10.1037/ocp0000168",
        ),
        Reference(
            "R24",
            "Dunstan, D. W., Kingwell, B. A., Larsen, R., Healy, G. N., Cerin, E., Hamilton, M. T., Shaw, J. E., Bertovic, D. A., Zimmet, P. Z., Salmon, J., & Owen, N. (2012). Breaking up prolonged sitting reduces postprandial glucose and insulin responses. Diabetes Care, 35(5), 976–983.",
            "10.2337/dc11-1931",
        ),
        Reference(
            "R25",
            "Lyubykh, Z., Gulseren, D., Premji, Z., Wingate, T. G., Deng, C., Bélanger, L. J., & Turner, N. (2022). Role of work breaks in well-being and performance: A systematic review and future research agenda. Journal of Occupational Health Psychology, 27(5), 470–487.",
            "10.1037/ocp0000337",
        ),
        Reference(
            "R26",
            "Hunter, E. M., & Wu, C. (2016). Give me a better break: Choosing workday break activities to maximize resource recovery. Journal of Applied Psychology, 101(2), 302–311.",
            "10.1037/apl0000045",
        ),
    )

    /** Les affirmations affichées, dans l'ordre (texte validé par le propriétaire le 2026-12-13). */
    val CLAIMS: List<Claim> = listOf(
        Claim("P1", EvidenceLevel.SOLID, listOf("R1", "R25")),
        Claim("P2", EvidenceLevel.SOLID, listOf("R7", "R8", "R9")),
        Claim("P3", EvidenceLevel.MODERATE, listOf("R2")),
        Claim("P4", EvidenceLevel.MODERATE, listOf("R3", "R4", "R5", "R10")),
        Claim("P5", EvidenceLevel.MODERATE, listOf("R3", "R6", "R9", "R11", "R12")),
        Claim("P6", EvidenceLevel.MODERATE, listOf("R13", "R14", "R15", "R16")),
        Claim("P7", EvidenceLevel.MODERATE, listOf("R17", "R18", "R19")),
        Claim("P8", EvidenceLevel.SOLID, listOf("R20", "R21")),
        Claim("P9", EvidenceLevel.WEAK, listOf("R22", "R23", "R8", "R24")),
        Claim("P10", EvidenceLevel.MODERATE, listOf("R1", "R7", "R26")),
    )

    override val references: List<Reference> get() = REFERENCES
    override val claims: List<Claim> get() = CLAIMS
}
