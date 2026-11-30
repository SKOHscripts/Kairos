# Notes vocales

_Rôle : une note peut porter jusqu'à quatre enregistrements de voix de deux minutes, pris dans Notes sur toutes les plateformes
ou, sur Android, d'un toucher depuis une tuile des réglages rapides ; écoutés partout, synchronisés comme les images.
Fichiers prévus : `kmp/core/.../core/model/NoteAudio.kt` et `KairosSnapshot.kt`, `core/notes/AudioBudget.kt`, `core/notes/OggOpus.kt`
(pur), `core/sync/` (genre `noteAudio`), `kmp/data/.../ExportCodec.kt` (`noteAudios`), `18.sqm`, `Kairos.sq`, `KairosStore.kt`,
`Mappers.kt`, `KairosRepository.kt`, nouveau module `kmp/audio` (`OpusCodec`, sur Concentus), `kmp/ui/.../app/AppServices.kt`
(`voice`), `ui/notes/VoiceService.kt`, `VoiceNotes.kt`, `NotesScreen.kt`, `ui/day/EditTaskDialog.kt`, `ui/settings/` (carte de la
tuile), `kmp/androidApp/.../AndroidVoice.kt`, `VoiceNoteTileService.kt`, `VoiceNoteActivity.kt`, `AndroidManifest.xml`,
`kmp/desktopApp/.../DesktopVoice.kt`, `build.gradle.kts` (macOS), `kmp/webApp/.../WebVoice.kt` et `kairos-web.js`,
`packaging/msix/AppxManifest.xml`, `site/en/privacy/index.html`, `make_icons.py`, `values*/strings.xml`, `FeatureCatalog.kt`,
`README.md` et `README.fr.md`. Tests prévus : `OggOpusTest` et `AudioBudgetTest` (core), `OpusCodecTest` (audio),
`NoteAudioRepositoryTest` (data), `VoiceNotesUiTest` (desktopApp), `VoiceTileManifestTest` (ui), `test_make_msix.py`,
`StringsParityTest`, `FeatureCatalogTest`._

État : issue #299, **spécifiée le 2026-11-30, non implémentée**. Choix du propriétaire du 2026-11-30 : tuile des réglages
rapides, enregistrement sur toutes les plateformes, audio seul (sans transcription), quatre enregistrements de deux minutes au plus
par note.

## 1. Besoin métier (cahier des charges)

### Objectif / problème

Une idée vient en marchant, en conduisant, les mains prises : la taper est trop lent, et elle se perd. Les Notes reçoivent du
texte et des images (`notes-capture.md`, `notes-images.md`), pas la voix. La boîte de réception GTD doit tout recevoir au même
endroit (`methode-gtd.md`), et la capture doit coûter un geste.

Les applications de reconnaissance musicale (Audile et ses dérivés, comme Audio-Identifier-Downloader) montrent le geste juste :
une **tuile des réglages rapides** qui lance l'écoute d'un toucher, et une option de leurs réglages qui demande à Android
d'ajouter cette tuile. Kairos reprend ce principe pour la note vocale.

### Comportement attendu (utilisateur)

#### Enregistrer depuis la tuile (Android)

- Une tuile **« Note vocale »** (icône micro) dans les réglages rapides. La toucher ouvre, par-dessus l'écran en cours, un petit
  panneau **« Note vocale »** qui enregistre aussitôt : le temps écoulé sur 2:00 (« 0:12 / 2:00 »), un indicateur du niveau de
  la voix, **« Annuler »** et **« Enregistrer »**.
- « Enregistrer » crée une note qui porte l'enregistrement, sans ouvrir Kairos, et le dit : « Note vocale ajoutée à Kairos. ».
  « Annuler » ne garde rien.
- À 2:00, l'enregistrement s'arrête et la note est créée.
- **Quitter le panneau, ou verrouiller l'écran, arrête l'enregistrement et garde ce qui est enregistré** (note créée, même
  message). Un enregistrement de moins d'une seconde n'est pas gardé (toucher par erreur).
- Téléphone verrouillé : Android demande d'abord de le déverrouiller.
- La première fois, Android demande l'autorisation du micro. Refusée : le panneau dit « Kairos a besoin du micro pour enregistrer
  une note vocale. » avec « Ouvrir les réglages » (les réglages de l'application) ; rien n'est enregistré.

#### Ajouter la tuile (Android)

- **Réglages → Général**, carte **« Tuile Note vocale »** (Android seulement) : « Enregistre une note vocale d’un toucher depuis
  les réglages rapides. » et le bouton **« Ajouter la tuile »**.
  - Android 13 et plus : le bouton demande à Android d'ajouter la tuile (fenêtre du système). Selon la réponse : « Tuile
    ajoutée. », « La tuile est déjà dans les réglages rapides. » ou rien (refus).
  - Avant Android 13 : la carte explique le geste : « Ouvre les réglages rapides, touche le crayon, puis fais glisser « Note
    vocale » parmi les tuiles. » (pas de bouton).
- La carte « Notes vocales » du catalogue (« Découvrir Kairos ») mène à cette carte des Réglages sur Android.

#### Enregistrer dans Notes (toutes les plateformes)

- Dans la carte de capture de Notes et dans le dialogue « Modifier », un bouton **« Enregistrer une note vocale »** (micro), à côté
  de « Ajouter une image », sur Android, le bureau et le web.
- Pendant l'enregistrement, une ligne remplace le bouton : point d'enregistrement, « 0:12 / 2:00 », **« Arrêter »** et
  **« Annuler »**. À 2:00, l'enregistrement s'arrête de lui-même.
- « Arrêter » ajoute l'enregistrement **en attente**, comme une image en attente : un lecteur avec « Retirer ». « Capturer » (ou
  « Enregistrer » du dialogue) enregistre texte, images et notes vocales ensemble.
- Quitter l'écran Notes, ou mettre Kairos en arrière-plan sur Android, arrête l'enregistrement ; ce qui était enregistré reste en
  attente tant que l'écran est ouvert, et se perd si on le quitte avant « Capturer », comme une image en attente.
- La première fois, le système demande l'autorisation du micro (Android, navigateur, macOS ; Windows selon ses réglages de
  confidentialité). Refusée ou micro absent : « Micro indisponible : vérifie l’autorisation de Kairos dans les réglages du
  système. » ; sur le web : « … du navigateur ».
- Sur le web, un navigateur qui ne sait pas encoder l'Opus (WebCodecs) n'affiche pas le bouton ; les notes vocales existantes se
  lisent si le navigateur lit l'Ogg Opus.

#### Limites

- **Quatre notes vocales au plus par note**, de **deux minutes** chacune. Au-delà, le bouton est inactif et le message dit
  « 4 notes vocales au plus par note. ».
- Une note peut n'avoir que des notes vocales, sans texte ni image. « → Tâche » est alors inactif, avec l'aide existante
  « Ajoute un texte pour en faire une tâche » (`notes-images.md`).
- Une seule chose enregistre à la fois ; une seule note vocale se lit à la fois (en lancer une arrête l'autre).

#### Écouter

- Sous le texte et les images d'une note, chaque note vocale est un **lecteur compact** : lecture/pause (48 dp), « 0:34 / 1:12 »,
  une barre de progression qu'on peut déplacer. Même lecteur pour les notes vocales en attente et dans « Modifier », avec
  « Retirer ».
- La lecture marche sur Android, le bureau et le web, quel que soit l'appareil qui a enregistré.
- **« → Tâche »** : les notes vocales restent sur la note, archivée et liée à la tâche. La fiche de la tâche montre « Notes
  vocales de la note d’origine (N) », qui ouvre un dialogue avec leurs lecteurs. Absente si la note d'origine n'en a pas ou
  n'existe plus.
- **Archiver** garde les notes vocales ; **Supprimer** une note les supprime.

#### Données

- Les notes vocales voyagent avec les données, comme les images : export, import, sauvegardes, synchronisation par fichier lié.
  Une version plus ancienne de Kairos les ignore sans rien perdre d'autre.
- Aucune transcription, aucun envoi : l'enregistrement est encodé sur l'appareil et ne quitte l'appareil que par les fichiers de
  l'utilisateur (export, fichier lié).
- L'espace Équipe n'en voit rien : les notes sont personnelles, les fichiers d'échange d'équipe ne portent pas de son.

### Critères de succès

- Écriture puis lecture d'un flux Ogg Opus : en-têtes `OpusHead` et `OpusTags`, pages de 255 segments au plus, numéros de page et
  CRC justes, position de fin donnant la durée ; un flux tronqué, au CRC faux ou qui n'est pas de l'Opus est refusé
  (`OggOpusTest`).
- Plafonds : une cinquième note vocale refusée ; un enregistrement arrêté à 2:00 exactement ; un fichier importé de plus de
  2 min 01 s ignoré (`AudioBudgetTest`, `NoteAudioRepositoryTest`).
- Un signal de 1 s (sinusoïde à 440 Hz, 48 kHz mono) encodé puis décodé garde sa durée à 20 ms près et son niveau à 3 dB près ;
  2 min de signal font moins de 300 Ko (`OpusCodecTest`).
- Dépôt : une note avec seulement une note vocale est acceptée ; « Modifier » garde, retire et ajoute dans le plafond ; supprimer
  une note supprime ses notes vocales ; l'archiver ou la convertir les garde ; une base du schéma 18 gagne une table vide
  (`NoteAudioRepositoryTest`).
- L'export porte `noteAudios` seulement s'il y en a, et l'import les rend à l'identique ; une note vocale orpheline, illisible,
  trop longue ou de trop est ignorée, le reste s'importe ; par le fichier lié, elles arrivent sur l'autre appareil et partent
  avec leur note (`NoteAudioRepositoryTest`).
- Écran (bureau, hors écran, avec un enregistreur simulé) : « Enregistrer une note vocale », la ligne d'enregistrement, « Arrêter »
  puis le lecteur en attente, « Retirer » ; une note faite d'une note vocale seule montre « → Tâche » inactif ; la fiche d'une
  tâche née d'une note à deux notes vocales montre « Notes vocales de la note d’origine (2) » ; à 360 dp, la carte de capture,
  la ligne d'enregistrement et quatre lecteurs tiennent sans débordement (`VoiceNotesUiTest`, captures `--self-test`).
- Le manifeste Android déclare le service de la tuile (protégé par `BIND_QUICK_SETTINGS_TILE`) et ajoute la seule permission
  `RECORD_AUDIO` à l'ensemble actuel (`VoiceTileManifestTest`).
- Le paquet MSIX déclare la capacité `microphone` (`test_make_msix.py`).
- Vérification manuelle, notée dans la PR : tuile, « Ajouter la tuile » sur Android 13+ et la marche à suivre avant ; écran
  verrouillé pendant l'enregistrement ; refus du micro ; une note vocale enregistrée sur Android lue sur le bureau et dans Chromium
  par le fichier lié, et l'inverse ; autorisation du micro sous Windows (MSIX et `.msi`), macOS et Linux.

### Hors périmètre / différé

- **Transcription** (parole vers texte) : le moteur d'Android passe souvent par Google, en ligne ; un modèle libre sur l'appareil
  (Vosk, Whisper) pèse des dizaines de Mo. À rouvrir à part.
- Partager un fichier audio vers Kairos (cible de partage), importer un fichier audio, enregistrer une note vocale hors de Kairos.
- Notes vocales sur les **tâches** (comme les images, elles restent sur la note d'origine).
- Couper, découper ou réenregistrer une partie d'un enregistrement ; vitesse de lecture.
- Widget d'écran d'accueil pour enregistrer ; enregistrer depuis l'écran verrouillé ; enregistrer en arrière-plan (service de
  premier plan).
- Safari : enregistrement et lecture non garantis (Kairos web vise les Edge et Chrome récents).
- Limite globale de l'espace occupé (comme pour les images, à reprendre si les fichiers liés deviennent trop lourds).

## 2. Solution technique

### Modèle et plafonds (`core`, pur)

- `NoteAudio(id, noteId, createdAt, mime, durationMs, data: String)` (`core/model/NoteAudio.kt`) : `data` est le flux **Ogg Opus**
  en Base64 standard, tel qu'il est stocké, exporté et synchronisé ; `mime` vaut `audio/ogg; codecs=opus`. Immuable ; ordre d'une
  note : `createdAt`, puis `id`. `KairosSnapshot.noteAudios: List<NoteAudio>` ; `Note` ne change pas.
- `core/notes/AudioBudget.kt` : `MAX_AUDIOS` = 4, `MAX_DURATION_MS` = 120 000, `MIN_DURATION_MS` = 1 000 (tuile),
  `IMPORT_TOLERANCE_MS` = 1 000, `SAMPLE_RATE` = 48 000, `FRAME_MS` = 20, `BITRATE` = 16 000 ; `EncodedAudio(mime, durationMs,
  data)` : un enregistrement encodé, produit par la plateforme, écrit tel quel par le dépôt.
- `core/notes/OggOpus.kt` (RFC 7845, Ogg RFC 3533) :
  - `write(packets: List<ByteArray>, preSkip: Int, inputRate: Int): ByteArray` : page 1 `OpusHead` (version 1, mono, `preSkip`,
    `inputRate`, gain 0, famille 0), page 2 `OpusTags` (fournisseur « Kairos », aucun commentaire), puis les paquets, au plus
    255 segments par page, position de granule = échantillons à 48 kHz à la fin de la page, drapeau de fin sur la dernière, CRC
    Ogg (polynôme `0x04C11DB7`, sans réflexion), numéro de série tiré par l'appelant ;
  - `read(bytes): OpusStream?` : vérifie la capture `OggS`, les CRC, la suite des numéros de page, `OpusHead` et `OpusTags`, et
    rend les paquets, `preSkip` et `durationMs` = (granule final − `preSkip`) / 48 ; `null` sinon.
  Pur et commun : le web s'en sert pour envelopper les paquets de WebCodecs, et l'import pour vérifier une note vocale.

### Codec (module `kmp/audio`, JVM)

- Nouveau module Kotlin/JVM sans Compose, dépendance de `androidApp` et de `desktopApp` : `OpusCodec.encode(pcm: ShortArray,
  sampleRate = 48 000): EncodedAudio` (Concentus `OpusEncoder`, mono, `OPUS_APPLICATION_VOIP`, 16 kbit/s, trames de 20 ms,
  `preSkip` lu sur l'encodeur, puis `OggOpus.write`) et `OpusCodec.decode(data): ShortArray` (`OggOpus.read`, Concentus
  `OpusDecoder` à 48 kHz). Un encodeur incrémental (`OpusStreamEncoder`) reçoit les trames au fil de l'enregistrement pour ne pas
  garder 2 min de PCM.
- Dépendance : **Concentus** (`io.github.jaredmdobson:concentus:1.0.2`, Maven Central, portage Java pur de libopus, licence BSD
  de libopus, sans dépendance), version figée dans `libs.versions.toml`.

### Services des plateformes

- `ui/notes/VoiceService.kt` : `VoiceService` avec `canRecord`, `record(): VoiceRecording?` (`null` : micro indisponible ou
  refusé), et `player(audio): VoicePlayer` ; `VoiceRecording` expose `elapsedMs` et `level` (flux d'état), `stop():
  EncodedAudio?` (moins d'une trame : `null`) et `cancel()` ; `VoicePlayer` expose `positionMs`, `playing`, `play()`, `pause()`,
  `seek(ms)`, `release()`. `AppServices.voice` est `null` dans les tests d'un écran seul et dans la démonstration
  (`visite-guidee.md`) : ni bouton ni lecture.
- **Android** (`AndroidVoice.kt`) : `AudioRecord` (`MediaRecorder.AudioSource.MIC`, 48 kHz, mono, PCM 16 bits) lu sur un fil
  d'arrière-plan vers `OpusStreamEncoder` ; lecture par `OpusCodec.decode` puis `AudioTrack` (48 kHz, mono, `USAGE_MEDIA`).
  `RECORD_AUDIO` demandée par `MainActivity` (ou le panneau) à la première utilisation.
  - **Tuile** : `VoiceNoteTileService` (`TileService`, `android.permission.BIND_QUICK_SETTINGS_TILE`, exporté, libellé et icône
    `mic`), état toujours `STATE_INACTIVE`. `onClick` : `unlockAndRun` si l'écran est verrouillé, puis
    `startActivityAndCollapse(PendingIntent)` (API 34 et plus) ou `startActivityAndCollapse(Intent)` (avant) vers
    `VoiceNoteActivity`.
  - **Panneau** : `VoiceNoteActivity`, comme `ShareNoteActivity` (`excludeFromRecents`, `noHistory`, `taskAffinity` vide, thème
    translucide de dialogue), contenu Compose sous `KairosTheme` ; démarre l'enregistrement dans `onStart`, l'arrête et crée la
    note dans `onStop` (si au moins `MIN_DURATION_MS`) ; `createNote("", audios = listOf(…))` par le dépôt de l'application
    (`KairosApplication`), toast `voice_note_added`.
  - **Ajouter la tuile** : `StatusBarManager.requestAddTileService(ComponentName, libellé, Icon, exécuteur, rappel)` (API 33) ;
    résultats `TILE_ADD_REQUEST_RESULT_TILE_ADDED`, `…_TILE_ALREADY_ADDED`, `…_TILE_NOT_ADDED` ; une erreur
    (`TILE_ADD_REQUEST_ERROR_*`) est traitée comme un refus silencieux.
- **Bureau** (`DesktopVoice.kt`) : `javax.sound.sampled.TargetDataLine` en 48 kHz mono PCM 16 bits signé (repli 16 kHz si la ligne
  le refuse, Concentus acceptant les deux), `SourceDataLine` à 48 kHz pour la lecture. macOS : clé `NSMicrophoneUsageDescription`
  dans l'`Info.plist` (`compose.desktop … macOS { infoPlist { extraKeysRawXml } }`), sans laquelle macOS refuse le micro. Windows
  (MSIX) : `<DeviceCapability Name="microphone" />` dans `packaging/msix/AppxManifest.xml`, pour que Kairos apparaisse dans les
  réglages de confidentialité du micro.
- **Web** (`WebVoice.kt`, `kairos-web.js`) : `getUserMedia({ audio: { channelCount: 1, echoCancellation: true,
  noiseSuppression: true } })`, `AudioContext({ sampleRate: 48000 })`, un `AudioWorklet` (module en ligne, URL de Blob) qui remet
  les trames PCM, encodées par WebCodecs `AudioEncoder` (`codec: "opus"`, 48 kHz, mono, 16 kbit/s, `opus: { application:
  "voip", frameDuration: 20000 }`) ; les paquets reviennent à Kotlin, qui les enveloppe par `OggOpus.write`. `canRecord` est faux
  sans `AudioEncoder` ni `AudioWorklet`. Lecture : un élément `<audio>` sur un Blob `audio/ogg`.

### Stockage (`data`)

- Migration `18.sqm` (schéma 18 → 19) : table `note_audio` (`id INTEGER PRIMARY KEY AUTOINCREMENT`, `note_id INTEGER NOT NULL`,
  `created_at TEXT`, `mime TEXT`, `duration_ms INTEGER`, `data TEXT`, tous `NOT NULL`), index `note_audio_note` ; référence molle
  vers la note. `KairosStore.MARKERS` reconnaît le schéma 19 à cette table.
- Requêtes (`Kairos.sq`) et dépôt sur le modèle des images (`notes-images.md` § Stockage) : `createNote(body, images, audios)`,
  `editNote(noteId, body, keep, add, keepAudios, addAudios)`, tri par `createdAt` puis `id` en Kotlin, une milliseconde de plus
  par enregistrement ajouté pour garder l'ordre, plafond `MAX_AUDIOS` ; une note est acceptée si elle a un texte, une image **ou**
  une note vocale ; `deleteNote` et `replaceRows` retirent les notes vocales de la note ou les orphelines.

### Interface (`ui`)

- `VoiceNotes.kt` :
  - `RecordVoiceButton(enabled, onRecord)` : `KairosRowIconButton` « Enregistrer une note vocale » (`Mic`) ;
  - `RecordingRow(elapsedMs, level, onStop, onCancel)` : point `primary` (pas de rouge : il est réservé aux P0, aux erreurs et aux
    dépassements), « 0:12 / 2:00 » en chiffres tabulaires, niveau en `LinearProgressIndicator`, « Arrêter » (`KairosButton`
    plein) et « Annuler » (texte) ;
  - `VoicePlayerRow(audio, onRemove?)` : lecture/pause en `KairosRowIconButton` (`PlayArrow`, `Pause`), `Slider` Material 3,
    « 0:34 / 1:12 », « Retirer » ; ligne de 12 dp d'arrondi sur `surfaceContainerHigh`, sans ombre ; libellés d'accessibilité
    « Lire la note vocale N », « Pause ».
- `NotesScreen.kt` : enregistrements en attente comme les images en attente ; « Capturer » actif avec un texte, une image ou une
  note vocale ; `DisposableEffect` arrête l'enregistrement en quittant l'écran ; un seul lecteur actif (`VoicePlayback` partagé).
- Fiche (`DayScreen`, `EditTaskDialog(originAudios = …)`) : `KairosTextButton` (`Mic`) « Notes vocales de la note d’origine (N) »
  ouvre un dialogue de lecteurs.
- Réglages → Général (Android, `LocalPlatform`) : carte « Tuile Note vocale » ; `AppServices.quickTile: QuickTileService?`
  (`canRequest` : API 33 et plus ; `request(): TileRequestResult`).
- Textes (six langues, apostrophe `’`) : `voice_record`, `voice_stop`, `voice_cancel`, `voice_elapsed`, `voice_play`,
  `voice_pause`, `voice_remove`, `voice_limit`, `voice_mic_unavailable`, `voice_mic_unavailable_web`, `voice_note_added`,
  `voice_tile_label`, `voice_tile_title`, `voice_tile_body`, `voice_tile_add`, `voice_tile_added`, `voice_tile_already`,
  `voice_tile_howto`, `voice_panel_title`, `voice_panel_permission`, `voice_open_settings`, `task_origin_voice`, carte
  `card_voice_notes_*`.
- Icônes `mic`, `pause` (et `play_arrow` s'il manque) ajoutées à `make_icons.py`.
- Carte `voice-notes` (« Premiers pas », après `note-images`, toutes plateformes, `since` = version de livraison) ; puce et ligne
  du tableau dans les deux README.

### Export, import et synchronisation

- `ExportCodec` : tableau `noteAudios` (`id`, `noteId`, `createdAt`, `mime`, `durationMs`, `data`, et `uid`, `born`, `base`,
  `stamps`), omis s'il est vide ; `formatVersion` inchangée (un champ de plus, ignoré des anciens lecteurs, comme `noteImages`).
  À la lecture : ignorée si la note manque, si `OggOpus.read` échoue, si la durée lue dépasse `MAX_DURATION_MS` +
  `IMPORT_TOLERANCE_MS`, ou au-delà des quatre premières d'une note.
- Synchronisation : `RecordKind.NOTE_AUDIO("noteAudio")`, après `NOTE_IMAGE` (sa note est construite avant lui), toujours dans la
  portée. Champs levés : `noteId` (en `uid`), `mime`, `durationMs`, `data`, immuables. `buildNoteAudio` rend `null` pour une
  orpheline ou un contenu vide. `SyncEdit.remove` d'une note emporte ses notes vocales.

### Décisions et pièges tracés

- **Tuile des réglages rapides plutôt qu'un widget** (propriétaire, 2026-11-30) : accessible depuis n'importe quel écran sans
  revenir à l'accueil, comme les applications de reconnaissance musicale qui ont inspiré l'idée. Écartés : un troisième widget ;
  les deux (plus de surfaces à tenir pour le même geste).
- **Enregistrer partout** (propriétaire, 2026-11-30) : une note doit être la même partout, et le bureau est aussi un lieu de
  capture. Écarté : Android seul.
- **Audio seul, sans transcription** (propriétaire, 2026-11-30) : la reconnaissance d'Android dépend du moteur installé, souvent
  Google et en ligne ; un modèle libre embarqué pèse des dizaines de Mo. La note sans texte est déjà permise (images).
- **4 × 2 min par note** (propriétaire, 2026-11-30), comme les quatre images : plusieurs idées courtes plutôt qu'un long monologue.
  Écartés : une seule de 5 min ; une seule de 2 min.
- **Opus dans Ogg, partout** : un seul format lisible par les trois plateformes, très efficace pour la voix (16 kbit/s : environ
  240 Ko pour 2 min, 320 Ko en Base64, soit à peu près une image réduite). Écartés : AAC (encodeur d'Android, mais ni Java Sound
  ni un décodeur libre simple sur le bureau) ; WAV (près de 6 Mo pour 2 min à 24 kHz) ; l'Opus en WebM que produit `MediaRecorder`
  dans Chrome (un second conteneur à lire sur le bureau) ; `MediaRecorder` d'Android en Ogg Opus (API 29, au-dessus du
  `minSdk` 26).
- **Concentus sur Android et le bureau** : un seul code d'encodage et de décodage, Java pur, sans bibliothèque native à construire
  pour F-Droid. Écartés : `MediaCodec` (pas d'encodeur Opus avant l'API 29) ; libopus en JNI (binaires à compiler pour chaque
  architecture, build reproductible plus lourd).
- **WebCodecs sur le web** : le navigateur encode déjà l'Opus ; seul l'emballage Ogg est fait en Kotlin commun, partagé avec la
  vérification de l'import. Écarté : un encodeur Opus en wasm (des centaines de Ko pour ce que le navigateur sait faire).
- **Module `kmp/audio`** plutôt que dupliquer le codec dans `androidApp` et `desktopApp` : `core` reste pur et commun (wasm
  compris) et ne peut pas dépendre d'une bibliothèque JVM ; `ui` n'a pas de partie JVM partagée.
- **Base64 en `TEXT`, table à part `note_audio`** : mêmes raisons que les images (égalité des instantanés, export sans
  réencodage). Table à part plutôt que `note_image` avec un autre `mime` : plafonds et champs différents (durée contre
  dimensions), et une image reste une image partout où elle s'affiche.
- **Pas de service de premier plan** : quitter le panneau ou verrouiller l'écran arrête et garde l'enregistrement. Deux minutes au
  plus ne justifient pas une notification permanente ni les permissions `FOREGROUND_SERVICE_MICROPHONE` ; Android coupe de toute
  façon le micro d'une application en arrière-plan sans ce service. Écarté : continuer écran éteint.
- **Déverrouiller avant d'enregistrer** depuis la tuile (`unlockAndRun`) : la note entre dans les données de Kairos ; un
  téléphone verrouillé ne doit pas y écrire. À rouvrir si le geste s'avère trop lent.
- **Moins d'une seconde, rien** (tuile) : un toucher par erreur ne doit pas créer de note vide. Dans Notes, l'enregistrement reste
  en attente et se retire d'un toucher, d'où pas de seuil.
- **Point d'enregistrement en `primary`**, pas en rouge : la charte réserve le rouge aux P0, aux erreurs et aux dépassements
  (`DESIGN_SYSTEM.md`).
- **Permission Android `RECORD_AUDIO` seulement**, demandée à l'usage : l'APK reste acceptable par F-Droid ; la tuile n'en demande
  aucune (`BIND_QUICK_SETTINGS_TILE` protège le service, ce n'est pas une permission demandée).

### Impacts sur les specs existantes (à reporter à l'implémentation)

- `notes-capture.md` : bouton micro, note faite de notes vocales seules, « Capturer » actif avec une note vocale.
- `notes-images.md` : lecteurs sous les vignettes, lien de la fiche à côté de celui des images, `editNote` élargi.
- `modele-donnees.md` : `NoteAudio`, table `note_audio`, schéma 19.
- `export-import.md` et `synchronisation.md` : `noteAudios`, genre `noteAudio`, poids du fichier lié.
- `architecture.md` : module `kmp/audio`, dépendance Concentus.
- `distribution.md` : permission `RECORD_AUDIO` (§ Android), capacité `microphone` du MSIX (§ Microsoft Store), clé
  `NSMicrophoneUsageDescription` (§ Bureau).
- `publication.md` et `site/en/privacy/index.html` : la politique de confidentialité dit le micro (enregistré seulement à la
  demande, encodé et gardé sur l'appareil, jamais envoyé) et la permission Android.
- `partage-android.md` : le partage de fichiers audio reste hors périmètre.
- `reglages.md` : carte « Tuile Note vocale » de Réglages → Général (Android).
- `fiche-tache.md` : « Notes vocales de la note d’origine (N) ».
- `visite-guidee.md` : `AppServices.forDemo` sans `voice`.
- `accessibilite.md` et `i18n.md` : libellés des lecteurs et de l'enregistrement, six langues.
- `liste-fonctionnalites.md`, `README.md`, `README.fr.md`, `FeatureCatalog` : carte, puce et ligne « Voice notes » / « Notes
  vocales ».
- `licence.md` : Concentus (BSD) parmi les licences des dépendances, si une liste en est tenue.
