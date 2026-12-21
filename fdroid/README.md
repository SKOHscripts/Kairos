# Publication de Kairos 3 sur F-Droid

Dossier de soumission, à dérouler par le propriétaire du dépôt **après la release
`v3.0.0`** (une préversion n’y est jamais proposée : la recette ne suit que les tags `vX.Y.Z` ; jusqu’à la 4.1, elle
portait en plus l’identifiant `com.skohscripts.kairos.preview`). État au 2026-09-30 : merge request fdroiddata
acceptée, en test chez F-Droid. Conception et décisions :
`docs/spec/publication.md`.

## Ce que le dépôt fournit déjà

| Élément | Emplacement |
|---|---|
| Recette F-Droid | `fdroid/com.skohscripts.kairos.yml` |
| Fiches FR/EN (titre, descriptions, icône, captures, notes de version) | `fastlane/metadata/android/{fr-FR,en-US}/` |
| APK signé | asset `Kairos-android.apk` de chaque release GitHub `vX.Y.Z` |
| Vérification continue | `.github/workflows/fdroid-check.yml` (lint, construction, et après une release finale comparaison à l’APK publié) |

Fiche d’identité de l’application :

- identifiant : `com.skohscripts.kairos` (inchangé d’une version à l’autre : chaque version s’installe par-dessus la précédente) ;
- certificat de signature, SHA-256 :
  `3885399c1116bea6fed50ce144a1cb10d516bc74d9c9e0773dad23a4e8fa2111` ;
- licence AGPL v3 ou ultérieure (AGPL-3.0-or-later) ; aucune dépendance non libre, aucun service Google, aucun traqueur ;
- permissions : `POST_NOTIFICATIONS` (chrono et alertes),
  `RECEIVE_BOOT_COMPLETED` (reprogrammer les alertes au redémarrage),
  `SCHEDULE_EXACT_ALARM` (alertes du chrono à l’heure, application fermée ;
  à accorder dans les réglages du système sur Android 14 et plus, depuis la 4.1.0),
  `READ_CALENDAR` (facultative : demandée seulement si l’utilisateur active
  les calendriers du téléphone, depuis la 3.10.0) ;
  **pas** d’accès réseau (jusqu’à la 4.0) ;
- anti-fonctionnalités : aucune (jusqu’à la 4.0).

**Rouvert le 2026-10-26** (décision du propriétaire, `docs/spec/connexions-en-ligne.md`, spécifiée et non encore implémentée).
Le propriétaire reporte les connexions en ligne en 4.1.0 le 2026-11-04.
Un seul APK, celui de F-Droid et des releases GitHub, déclarera aussi `INTERNET`, avec toutes les fonctions en ligne désactivées par défaut
(lien ICS, CalDAV, Microsoft 365 et Google par OAuth sans SDK propriétaire).
Pour la fiche F-Droid : `INTERNET` n’est pas une anti-fonctionnalité ; `NonFreeNet` sera déclarée dans la version qui embarque un
connecteur Microsoft ou Google (service non libre) ; aucune étiquette n’est jamais omise.
La fiche d’identité et la recette changent avec les connexions en ligne en 4.1.0.
`AntiFeatures` change dans la version qui embarque un connecteur Microsoft ou Google.

## F-Droid (fdroiddata)

1. Vérifier que le workflow « F-Droid » est vert sur le tag `v3.0.0` (exécution
   déclenchée par la fin de « Kairos release ») : l’APK reconstruit dans l’image
   des serveurs F-Droid est identique à l’APK publié.
2. Forker https://gitlab.com/fdroid/fdroiddata, copier la recette dans
   `metadata/com.skohscripts.kairos.yml`, ouvrir une merge request
   (modèle « App inclusion »). Le champ `commit` de la recette est le **hash
   complet** du commit que désigne le tag (exigence des relecteurs : ni tag ni
   branche, un tag pouvant être déplacé) ; pour `v3.0.0` :
   `f5784cb564d42825d3c71cee45e3ec026d453a08`
   (`git rev-parse v3.0.0^{commit}`).
3. Les versions suivantes sont détectées seules (`UpdateCheckMode: Tags`,
   `AutoUpdateMode: Version`) : le robot de F-Droid ajoute lui-même l'entrée de
   construction dans fdroiddata, rien à refaire à chaque release, tant que le tag
   final `vX.Y.Z` pointe sur un commit où `kmp/gradle.properties` porte cette
   version. La copie de la recette dans ce dépôt garde l'entrée de la 3.0.0 :
   `fdroid_check.sh` réécrit de toute façon la dernière entrée à la version et
   au commit testés.
4. **À partir de la 4.9.0**, Kairos compile le module partagé des fériés depuis le
   sous-module `wip` (`docs/spec/jours-feries.md` § Module partagé) : l'entrée de
   construction de la 4.9.0 dans fdroiddata doit porter `submodules: true` (après
   `subdir`, comme dans la copie de ce dépôt). Sans elle, `wip/` est vide sur le
   serveur de F-Droid et Gradle s'arrête au chargement. L'option se pose entrée par
   entrée, donc version par version, et le robot recopie celles de la dernière
   entrée : une seule merge request suffit, ensuite il la reporte tout seul.
   - **Après le tag** (le cas simple) : écrire l'entrée de la 4.9.0 avec la ligne,
     le `versionCode` et le hash complet du commit du tag, et mettre à jour
     `CurrentVersion` et `CurrentVersionCode`. Si le robot est passé avant, il a
     copié l'entrée de la 4.8.0 sans la ligne et la construction a échoué : la
     merge request ajoute alors seulement la ligne à son entrée.
   - **Avant le tag** : ajouter la ligne à l'entrée de la 4.8.0, que le robot
     copiera. Elle y est sans effet : le commit de la 4.8.0 a déjà le sous-module,
     et F-Droid ne reconstruit pas une version publiée.

Grâce à `Binaries` et `AllowedAPKSigningKeys`, F-Droid distribue **notre** APK
signé : les utilisateurs peuvent passer de GitHub à F-Droid (et inversement) sans
désinstaller.
