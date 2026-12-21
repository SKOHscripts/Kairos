# Spécifications de Kairos : index

Registre de spécification de Kairos (`kmp/`, Kotlin Multiplatform), tenu selon
le workflow de [`CLAUDE.md`](../../CLAUDE.md). Une spec par domaine, en deux
parties (besoin métier, puis solution technique), **bijective** avec le code.

Depuis la bascule `v3.0.0` (jalon M7 de
[`docs/plan-v3-kotlin.md`](../plan-v3-kotlin.md)), ce registre, tenu jusque-là
dans `docs/spec-v3/`, est le seul.

## Domaines

| Spec | Couvre | Jalon |
|---|---|---|
| [`architecture.md`](architecture.md) | Modules Gradle, pile technique, invariants (pureté de `core`, aucune dépendance non libre), versions. | M0 |
| [`navigation-theme.md`](navigation-theme.md) | Thème MD3 « océan » (graine par défaut ; le miel au choix et dans le logo), typographie, icônes, logo, coquille de navigation (rail, barre haute, barre basse Android), écrans, « À propos et guide ». | M0 |
| [`densite.md`](densite.md) | Densité visuelle : boutons de 36 dp, puces de 32 dp, segmentés de 40 dp, aire tactile de 48 dp conservée, échelle d'espacement, cartes et champs des Réglages. | passe design |
| [`i18n.md`](i18n.md) | Langues (français, anglais, espagnol, allemand, russe, italien ; repli anglais), ressources de chaînes, choix de la langue dans les Réglages. | M0, 3.3.0 (#70), 3.11.0 (#75) |
| [`distribution.md`](distribution.md) | Versionnage, APK Android, installeurs et zips portables de bureau, version web, CI, releases (PR de release et `CHANGELOG.md` par Release Please, numéro décidé par Kairos), GitHub Pages. | M0, M1, M6, M7, 4.6.0 (#296) |
| [`web-fonts.md`](web-fonts.md) | Polices de la version web, au format commun de la suite : symboles de l’interface absents de Roboto (`→`, `▷`, `⚠`, `↪`…) dessinés par deux polices Noto réduites servies avec l’application et préchargées ; toute requête de police vers Google refusée dans la page (émojis et écritures non couvertes : carrés vides sur le web). Implémentée le 2026-12-21. | 4.9.0 (#359) |
| [`modele-donnees.md`](modele-donnees.md) | Modèle (tâches, créneaux, dépendances, sessions, notes, réglages), stockage SQLDelight, ouverture et migrations, dépôt, exemples. | M1 |
| [`vue-jour.md`](vue-jour.md) | Vue Jour : capture (tâche, créneau), « À traiter » et « Comment qualifier ? », « Maintenant », agenda ordonné, sections secondaires, « Pourquoi à cette place ? », filtres, backlog, frise, édition complète (guide des points, durées suggérées, sous-tâches existantes), raccourcis, autre jour. | M1, M2, M4, 3.3.0 (#69) |
| [`ordonnancement.md`](ordonnancement.md) | Moteur : score WSJF, placement dans la journée, creux, deep work, jours ouvrés et fériés, ancienneté ; tests sur fichiers d'or figés. | M2 |
| [`jours-feries.md`](jours-feries.md) | Jours fériés : pays intégrés (13 pays, table générée depuis python-holidays et recalculée à chaque version, pays par défaut d'après la région du système, migration de `holidaysFr`) **implémentés pour la 4.4.0** ; calendrier importé compté comme fériés (colonne `counts_as_holidays`, schéma 15) **implémenté pour la 4.4.0** ; table et calcul dans le module partagé de la suite depuis la 4.9.0 (#317). | 4.4.0 (#264) |
| [`taches-qui-trainent.md`](taches-qui-trainent.md) | Ce qui traîne : échéance implicite des tâches sans date (score), revue du backlog dans le Bilan. | 4.1.0 |
| [`dependances.md`](dependances.md) | Blocage, cycles, urgence héritée (chemin critique), bloqueurs dans l'édition. | M2 |
| [`sous-taches.md`](sous-taches.md) | Sous-tâches (découper) face aux dépendances (enchaîner) : fil d'Ariane complet, priorité imposée, durées et échéances agrégées, conseil de découpage, section « Découpage et enchaînement » de la fiche. | #201, 4.1.0 |
| [`recurrence.md`](recurrence.md) | Récurrence des tâches et des créneaux, au format commun de la suite : une seule règle « tous les N jours, semaines, mois ou ans » (plusieurs jours de semaine, Ne jour de semaine, annuel, fin de série), déclencheur « une fois faite » / « à date fixe », menu unifié et éditeur, avis des occurrences sautées, « Décaler » ; un seul moteur depuis la 4.8 : chaque série d’avant la 4.8 est réécrite comme sa règle au lancement, l’export et la synchronisation gardent les anciens codes. | M2, #335, #337, 4.8.0 |
| [`liste-fonctionnalites.md`](liste-fonctionnalites.md) | Liste complète des fonctionnalités : bouton sur l'Accueil, écran secondaire avec recherche et filtre « depuis… », une carte par fonctionnalité de la page Fonctionnalités du site, tableau récapitulatif de la page vérifié par test. | 3.13.0 (#153) |
| [`connexions-en-ligne.md`](connexions-en-ligne.md) | Connexions en ligne facultatives : O1 (lien ICS + socle, Android et bureau) **implémenté en 4.2.0** ; O2 (CalDAV, Android et bureau) **implémenté pour la 4.4.0** (#259) ; lien ICS sur le web, gardé dans le navigateur, **implémenté pour la 4.4.0** (#260) ; O3 (Microsoft 365), O4 (Google par OAuth) **spécifiés, non implémentés** (#139) ; un seul APK avec `INTERNET`, tout désactivé par défaut, secrets hors base et hors export. | 4.2.0 (#139, implémentation #212), 4.4.0 (#259, #260) |
| [`taches-caldav.md`](taches-caldav.md) | Tâches CalDAV sans synchronisation à deux sens (un seul écrivain par liste) : T1 boîte de réception (chaque nouvelle tâche du serveur arrive une fois dans « À traiter », identité `vtodo:<UID>`), puis T2 miroir (Kairos publie ses tâches Perso dans une liste qu'il est seul à écrire et ne relit jamais) ; rouvre le principe 4 de `connexions-en-ligne.md`. **Spécifiée le 2026-12-12, non implémentée.** | #325 |
| [`synchronisation.md`](synchronisation.md) | Synchronisation par fichier lié : fusion automatique à la lecture (dernier écrivain par champ, sans pierres tombales), « À revoir », durées apprises partagées. | 4.0.0 (#88, #100) |
| [`estimateur-modele.md`](estimateur-modele.md) | Estimateur de durées par modèle local et explicable (voisins par ressemblance de titre, intervalle bas–haut), garde par rétro-test, alimentation des prévisions d'équipe. | 4.0.0 (#99) |
| [`fiche-tache.md`](fiche-tache.md) | Fiche d'édition d'une tâche : groupes titrés, sections repliables résumées, « Bloquée par » en puces et recherche. | 4.1.0 (#233) |
| [`bilan.md`](bilan.md) | Bilan de la semaine et du mois : destination « Bilan » (ex-Semaine), carte « Ce que Kairos apprend » (état et convergence du modèle), carte « Bilan » (fait, avancé, réunions, reste, temps par type), « Copier le bilan », en-tête de période sur une ligne ; mode « Période » (7 ou 30 derniers jours, plage choisie, choix retenu). | 4.1.0 (#233), 4.7.0 |
| [`previsions-taches.md`](previsions-taches.md) | Prévisions par tâche : fourchettes vérifiées sur l'historique, date de fin probable d'une tâche (équipe et solo), semaine réaliste, restant quand une tâche dérape. | 4.1.0 (#232) |
| [`widgets-android.md`](widgets-android.md) | Widgets Android « Maintenant » et « Journée » : plan du jour sur l'écran d'accueil, terminer une tâche (double toucher), chrono, capture ; `RemoteViews`, sans permission ni dépendance. | 3.12.0 (#150) |
| [`rappels.md`](rappels.md) | Rappels (désactivés par défaut) : avant une tâche à heure fixe, à la tâche suivante du plan, récapitulatif du jour (3.12.0, #151) ; notifications Android (alarmes inexactes), bureau et web tant que Kairos est ouvert. | 3.8.0 (#103) |
| [`temps-reel-chrono.md`](temps-reel-chrono.md) | Chrono (une session à la fois), temps passé et temps du jour, trois alertes, garde-fou (arrêt automatique après 4 h, #220), notifications Android (permanente, alarmes, redémarrage), bureau (plateau) et web. | M3 |
| [`methode-gtd.md`](methode-gtd.md) | La méthode GTD expliquée : étape de chaque écran, dialogue « La méthode GTD », écarts de Kairos avec GTD. | #235 |
| [`notes-capture.md`](notes-capture.md) | Notes : capture libre, conversion en tâche (titre et description), modification, archivage, suppression. | M4 |
| [`partage-android.md`](partage-android.md) | Partager vers Kairos (Android) : un lien ou un texte partagé devient une note sans ouvrir Kairos (titre fourni puis texte, hors ligne). | 4.6.0 (#293) |
| [`notes-images.md`](notes-images.md) | Images dans les notes : quatre au plus, réduites à l'ajout (1 600 px, JPEG, sans métadonnées), galerie, photo, fichier et presse-papiers, vignettes et visionneuse, sur toutes les plateformes ; dans l'export et le fichier lié ; partage d'images sur Android. | 4.6.0 (#295) |
| [`notes-vocales.md`](notes-vocales.md) | Notes vocales : quatre enregistrements de 2 min au plus par note, en Opus dans Ogg (module `audio`, Concentus ; WebCodecs sur le web), enregistrés dans Notes sur toutes les plateformes et, sur Android, d’un toucher depuis une tuile des réglages rapides ; lecteur compact, export et fichier lié. | 4.6.0 (#299) |
| [`vue-semaine.md`](vue-semaine.md) | Vue Semaine : sept jours (échéances, fait, créneaux), temps réel de la semaine, navigation vers un autre jour. | M4 |
| [`vue-mois.md`](vue-mois.md) | Vue Mois (bascule de la destination Bilan, ex-Semaine) : grille du mois, tâches prévues, échéances, surcharge, fériés et jours libres, listes, ouverture d'un jour. | 3.8.0 (#107) |
| [`statistiques.md`](statistiques.md) | Statistiques : chiffres clés, débit, calibration et biais, temps par type, meilleures heures par type (3.5), flux, complétude ; repères du guide des points ; tests sur fichiers d'or figés. | M4 |
| [`durees-reelles.md`](durees-reelles.md) | Durées réelles : « Temps passé ? » d'un toucher à la coche (activé par défaut, pas pour des coches à moins d'une minute), revue des tâches faites sans temps des 7 derniers jours en tête du Bilan (« Ignorer » = 0 min), ligne du récapitulatif du jour, « Fait, suivante » qui enchaîne le chrono sur la tâche suivante du plan. | 4.5.0 (#271) |
| [`derangements.md`](derangements.md) | Dérangements : signalés après coup en un geste (carte « Maintenant », touche `D`), durée approximative et source facultative, chrono mis en pause après coup, note à la reprise ; statistiques (nombre, temps perdu, heures, jours, sources, plus longue plage, deep work interrompu) et ligne du Bilan ; dérangements attendus (taux par heure, deep work épargné) dans le disponible, la frise et la prévision par tâche. | 4.5.0 (#272, liée à #271) |
| [`ta-journee.md`](ta-journee.md) | Carte « Ta journée » persistante en tête de la vue Jour : tâches, estimation, échéances, disponible effectif (dérangements attendus), verdict et proposition d'un créneau de deep work ; récapitulatif du jour enrichi. | 4.5.0 (#274) |
| [`chrono-visible.md`](chrono-visible.md) | Chrono visible hors de Kairos, au format commun de la suite : mini-fenêtre du bureau toujours au premier plan (temps, Arrêter, Dérangé, Pour reprendre, Revenir à Kairos), ouverte par un bouton et à la réduction, sur l’espace de travail actif (Linux, macOS, Windows, un seul écran ; sa note aussi, sauf sous Windows) ; « Dérangé » dans la notification Android ; réglages du pomodoro clarifiés, sources à l'appui ; pas de minuteur de pause. Implémentée le 2026-12-12 ; espace de travail actif implémenté le 2026-12-18 (vérifié sous Linux, sous macOS par l’auto-test de la release, sous Windows Server 2025 sur un runner GitHub). | 4.7.0 (#324), 4.8.0 (#349) |
| [`pauses-pomodoro.md`](pauses-pomodoro.md) | Pauses du pomodoro fondées sur la recherche : compte du travail continu d'une tâche à l'autre (remis à zéro après 5 min d'arrêt), cloche qui attend la fin proche de la tâche (15 min au plus), pause proposée à la coche « Fait », note « Pour reprendre » en tête de la description, sources scientifiques (P1 à P10, R1 à R26) dans l'application et sur une page du site ; base scientifique partagée avec les habitudes. Spécifiée et implémentée le 2026-12-13. | 4.7.0 |
| [`reglages.md`](reglages.md) | Écran Réglages : catégories (liste puis sous-écrans, deux volets dès 840 dp), sections, champs, bornes, validation par champ et entre champs, un seul « Enregistrer ». | M5, catégories 2026-10-22 |
| [`accueil.md`](accueil.md) | Accueil au premier lancement (présentation, exemples) ; bouton « ? » et aide de l'écran, page Accueil (raison d'être, fonctionnalités), visite guidée. | M5, E6 |
| [`demarrage.md`](demarrage.md) | Page de démarrage commune (Android, bureau, web) : l'aiguille du cadran fait un tour et se pose sur le logo, pause, fondu ; relais natifs (écran de démarrage Android, chargement web) ; rapport de plantage Android. | après 3.2.0, 3.3.0 (#65) |
| [`licence.md`](licence.md) | Licence : code en AGPL v3 ou ultérieure avec mention d'auteur obligatoire (section 7(b)), documentation en CC BY-SA 4.0, ancienne licence MIT, où la licence est affichée. | 4.4.0 |
| [`style-cadran.md`](style-cadran.md) | Style « Cadran » inspiré d'iOS, au choix à côté de Material, au format commun de la suite : gris d'iOS, accent tiré de la graine, rouge, vert et violet lisibles, formes et graisses, boutons qui pâlissent, voile au toucher, segmentés, interrupteurs, cartes groupées, navigation sans pastille ; bouton « Arrêter le chrono » de « En ce moment » lisible (4,5:1) dans les deux styles, carte gardée claire en sombre. | 4.3.0, 4.8.0 (#348) |
| [`apparence.md`](apparence.md) | Couleur du thème : graines proposées, couleur libre, couleurs du système (Android 12 et plus), schéma MD3 dérivé ; thème sombre ; taille du texte. | #45, #72, #229 |
| [`mises-a-jour.md`](mises-a-jour.md) | Vérification des nouvelles versions sur le bureau (GitHub, 6 heures), bandeau, carte des Réglages. | M5 |
| [`mise-a-jour-automatique.md`](mise-a-jour-automatique.md) | Mise à jour automatique du bureau (Windows `.msi`) : téléchargement, contrôle SHA-256 et Authenticode, installation et redémarrage ; bandeau par défaut, désactivable, installation au démarrage en option ; jamais implémentée, abandonnée faute de signature Windows (le Microsoft Store met sa copie à jour). | **Abandonnée le 2026-12-01** (#249) |
| [`bureau-avance.md`](bureau-avance.md) | Bureau : dossier des données choisi (Réglages ou `--data-dir=`, effet au prochain démarrage, copie jamais déplacement), journal de diagnostic local et « Copier le diagnostic », proxy du système. | 3.9.0 (#115) |
| [`raccourci-portable.md`](raccourci-portable.md) | Copies portables du bureau : détection (marqueur de la release), entrée de menu Linux avec icône et classe de fenêtre, raccourcis Windows (menu Démarrer, Bureau), proposés au lancement, carte des Réglages. | #46 |
| [`retours.md`](retours.md) | « Donner un avis » (aide « ? », « À propos », carte du catalogue) : formulaire dans Kairos, puis issue GitHub préremplie (version et plateforme jointes) ouverte dans le navigateur ; aucune permission réseau. | 4.1.0 (#211) |
| [`soutien.md`](soutien.md) | Cœur de la barre du haut et bouton de « À propos » vers la page de don (GitHub Pages). | passe design |
| [`accessibilite.md`](accessibilite.md) | Lecteurs d'écran (boutons, états, titres), cibles de 48 dp, contrastes. | M5 |
| [`publication.md`](publication.md) | Fiches Fastlane FR/EN et leurs captures, recette et vérification F-Droid (APK reproductible signé par nous), page de téléchargement GitHub Pages. | M6 |
| [`site-utilisateur.md`](site-utilisateur.md) | Site utilisateur : fonctionnalités, apprentissage automatique, installation, réglages, feuille de route et histoire passent du README au site (FR, EN) ; les README gardent titres et liens (décision wip 0002). | 4.7.0 (#321) |
| [`export-import.md`](export-import.md) | Export et import JSON, sauvegardes, données de la version web (OPFS, fichier lié). | M1 |
| [`connexions-externes.md`](connexions-externes.md) | Calendriers sans réseau ni compte ; ce que F-Droid permet, décision « pas de permission réseau ». Étape 1 **implémentée en 3.10.0** : import d'un fichier `.ics` en créneaux occupés (lecture seule sauf suppression, réimport à partir d'aujourd'hui, 6 mois, journées entières en badge). Étape 2 **implémentée en 3.10.0** : calendriers du téléphone sur Android (lus en direct). | #136, #138 (suivi #140) |
| [`planning-personnalise.md`](planning-personnalise.md) | Lots A et B1 **implémentés en 3.4.0** (dates, déplacer, blocage, réglages clairs, valeurs par défaut ; horaires par jour de la semaine), lot B2 **implémenté en 3.5.0** (plusieurs plages par jour et contextes), étape C1 du lot C **implémentée en 3.5.0** (carte Statistiques « Quand tu travailles chaque type ») ; détail dans `vue-jour`, `vue-semaine`, `recurrence`, `reglages`, `ordonnancement`, `statistiques` ; étape C2 du lot C **implémentée en 3.6.0** (réglage « Meilleures heures » : le planning préfère, à score voisin, les heures habituelles ou préférées de chaque type). | #64, 3.4-3.6 |
| [`durees-apprises.md`](durees-apprises.md) | **Implémentée en 3.4.0** (durée apprise par série puis par titre, `seriesId` stable, provenance, réglage ; port d'estimation prêt pour un futur modèle d'apprentissage). | #64, 3.4 |
| [`visite-guidee.md`](visite-guidee.md) | **Implémentée en 3.4.0.** Catalogue de fonctionnalités, visites en sélections, hub « Découvrir Kairos », « Nouveau dans cette version ». | #64, 3.4 |
| [`conseils.md`](conseils.md) | **Implémentée en 4.2.0.** Conseils au bon moment : un dialogue propose une chose à regarder (statistiques, réglage, fonctionnalité, espace Équipe) avec les chiffres de l'utilisateur, « Montre-moi », « Plus tard », « Ne plus me le proposer » ; rythme, priorité, interrupteur « Conseils », mémoire dans `Settings.guide`. | #221, 4.2.0 |
| [`habitudes.md`](habitudes.md) | **Besoin validé (2026-11-24), non implémentée.** Habitudes : une série récurrente devient habitude (déclarée, ou proposée par un conseil), heure fixe et « Après… », question validée « … c'est quelque chose que je fais automatiquement » (1 à 7), statut et courbe, carte des Réglages activée par défaut avec les sources scientifiques (base unique). | #284, 4.6.0 |
| [`carte-du-code.md`](carte-du-code.md) | Carte du code : paquets, fichiers, déclarations, dépendances entre paquets et specs qui les décrivent, générées par le générateur de wip (le script make_code_map.py du sous-module `wip`, `code-map.json`) ; index compact pour Claude Code (`--index`), page publique `/code/` régénérée par `pages.yml` depuis le gabarit `kmp/tools/code-map.html`. | outil |
| [`premiere-tache.md`](premiere-tache.md) | **Implémentée en 3.4.0.** Accompagnement de la création de la première tâche (champs, priorité, points, estimation, placement, félicitations). | #64, 3.4 |
| [`retrait-kairos2.md`](retrait-kairos2.md) | Retrait de l'ancienne version (Python) : import, écrans, textes, tests différentiels devenus tests sur fichiers d'or figés, test de garde. | #64, 3.4 |

## Chantier « Espace Équipe »

Specs écrites le 2026-09-30 (jalon E0). **Jalons E1 à E6 implémentés**
(fondations : espaces, vue Perso, migrations, export 2, carte Équipe,
sélecteur, coquille ; membres et absences ; backlog, suivi et journal ;
capacité, charge et répartition ; prévisions et scénarios) et **E6**
(échanges par fichier : paquets et rapports) ; chacune liste en fin de
document ses impacts sur les specs ci-dessus, reportés. Skills Claude Code associées : `.claude/skills/kairos-equipe/` et
`.claude/skills/monte-carlo/`.

| Spec | Couvre | Jalon |
|---|---|---|
| [`equipe.md`](equipe.md) | Spec chapeau : décisions de cadrage, activation, espaces Perso et Équipe, sélecteur, membres et absences, **isolation du mode solo**, modèle et stockage communs, export 2, jalons E0-E6. | E1, E2 |
| [`equipe-backlog-suivi.md`](equipe-backlog-suivi.md) | Backlog d'équipe, catégories (types), assignation, réaffectation, états et avancement, tableau de suivi, signaux, journal, tâches assignées à moi. | E3 |
| [`equipe-charge.md`](equipe-charge.md) | Capacité, effort restant, charge individuelle, globale et par catégorie, plan de charge, suggestion de répartition. | E4 |
| [`equipe-simulation.md`](equipe-simulation.md) | Prévisions Monte Carlo (effort, débit), percentiles, échéances, criticité, goulot, issue la plus probable, scénarios « Et si… ? ». | E5 |
| [`equipe-moi.md`](equipe-moi.md) | Travail perso de « moi » dans la charge et les prévisions (compter, exclure), récurrences projetées, créneaux de « moi », historique perso, temps passé déduit, périmètre « Mon travail ». | après 3.2.0 |
| [`equipe-echanges.md`](equipe-echanges.md) | Paquets de tâches (manager → membre), rapports d'avancement (membre → manager), fusion ciblée par fichier. | E6 |

## Références transverses

- [`docs/DESIGN_SYSTEM.md`](../DESIGN_SYSTEM.md) : la charte (rôles de
  couleur, formes, « où va la couleur »), en version Compose. Ses valeurs
  sont reprises telles quelles par `navigation-theme.md`.
- [`docs/plan-v3-kotlin.md`](../plan-v3-kotlin.md) : feuille de route et
  décisions de la réécriture.
