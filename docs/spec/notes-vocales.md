# Notes vocales

_Rôle : une note peut porter jusqu'à quatre enregistrements de voix de deux minutes, pris dans Notes sur toutes les plateformes
ou, sur Android, d'un toucher depuis une tuile des réglages rapides ; écoutés partout, synchronisés comme les images.
Fichiers couverts : `kmp/core/.../core/model/NoteAudio.kt` et `KairosSnapshot.kt`, `core/notes/AudioBudget.kt` (`EncodedAudio`),
`core/notes/OggOpus.kt` (`OpusStream`), `core/sync/SyncScope.kt`, `SyncRecords.kt`, `SnapshotMerge.kt`, `SyncReconcile.kt`,
`SyncEdit.kt` (genre `noteAudio`), `kmp/data/.../ExportCodec.kt` (`noteAudios`), `18.sqm`, `Kairos.sq`, `KairosStore.kt` (marqueur
du schéma 19), `Mappers.kt`, `KairosRepository.kt` (`createNote`, `editNote`, `deleteNote`), module `kmp/audio` (`OpusCodec.kt` :
`OpusStreamEncoder`, `OpusCodec` ; `PcmRecording.kt`), `kmp/gradle/libs.versions.toml` (Concentus), `kmp/ui/.../app/AppServices.kt`
(`voice`, `quickTile`) et `Demo.kt`, `ui/notes/VoiceService.kt`, `VoiceNotes.kt`, `NotesScreen.kt`, `ui/day/EditTaskDialog.kt` et
`DayScreen.kt`, `ui/settings/SettingsScreen.kt` (`VoiceTileCard`), `ui/guide/FeatureCatalog.kt` (carte `voice-notes`),
`kmp/androidApp/.../AndroidVoice.kt` (`AndroidVoice`, `AndroidRecording`, `AndroidQuickTile`), `VoiceNoteTileService.kt`,
`VoiceNoteActivity.kt`, `MainActivity.kt`, `AndroidServices.kt`, `AndroidManifest.xml`, `res/values*/strings.xml`
(`voice_tile_label`), `res/values/themes.xml` (`Theme.Kairos.Panel`), `res/drawable/ic_tile_mic.xml`,
`kmp/desktopApp/.../DesktopVoice.kt`, `DesktopServices.kt`, `SelfTest.kt` (captures `notes-voice`), `build.gradle.kts` (macOS),
`kmp/webApp/.../WebVoice.kt`, `WebInterop.kt`, `WebServices.kt` et `kairos-web.js`, `packaging/msix/AppxManifest.xml`,
`site/en/privacy/index.html`, `make_icons.py` et `KairosIcons` (`Mic`, `Pause`), `values*/strings.xml`, `README.md` et
`README.fr.md`. Tests : `OggOpusTest` et `AudioBudgetTest` (core), `OpusCodecTest` (audio), `NoteAudioRepositoryTest` (data, et
les tests de migration qui retirent aussi `note_audio`), `VoiceNotesUiTest` (desktopApp), `VoiceTileManifestTest` et
`ShareTargetManifestTest` (ui), `test_make_msix.py`, `StringsParityTest`, `AndroidStringsParityTest`, `FeatureCatalogTest`._

État : issue #299, spécifiée le 2026-11-30 et **implémentée le même jour**, pour la 4.6.0. Choix du propriétaire du 2026-11-30 :
tuile des réglages rapides, enregistrement sur toutes les plateformes, audio seul (sans transcription), quatre enregistrements de
deux minutes au plus par note. Vérifié : flux Ogg Opus relus par ffmpeg (bureau) et lus par Chromium ; enregistrement web dans
Chromium avec un micro simulé. **Restent à vérifier à la main** (voir Critères de succès) : Android (tuile, panneau, écran
verrouillé), le micro sous Windows, macOS et Linux.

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
- La carte « Notes vocales » du catalogue (« Découvrir Kairos », chapitre Premiers pas) mène à l'écran Notes, comme celle des
  images.

#### Enregistrer dans Notes (toutes les plateformes)

- Dans la carte de capture de Notes et dans le dialogue « Modifier », un bouton **« Enregistrer une note vocale »** (micro), à côté
  de « Ajouter une image », sur Android, le bureau et le web.
- Pendant l'enregistrement, une ligne apparaît sous les notes vocales : point d'enregistrement, « 0:12 / 2:00 », niveau de la
  voix, **« Arrêter »** et **« Annuler »** ; le bouton micro est inactif (un enregistrement à la fois), « Capturer » attend
  « Arrêter », et « Enregistrer » du dialogue est inactif. À 2:00, l'enregistrement s'arrête de lui-même et reste en attente.
- « Arrêter » ajoute l'enregistrement **en attente**, comme une image en attente : un lecteur avec « Retirer ». « Capturer » (ou
  « Enregistrer » du dialogue) enregistre texte, images et notes vocales ensemble.
- Mettre Kairos en arrière-plan sur Android arrête l'enregistrement, qui reste en attente. Quitter l'écran Notes (ou fermer le
  dialogue) l'annule, et les notes vocales en attente se perdent, comme une image en attente.
- La première fois, le système demande l'autorisation du micro (Android, navigateur, macOS ; Windows selon ses réglages de
  confidentialité). Refusée ou micro qui ne s'ouvre pas : « Micro indisponible : vérifie l’autorisation de Kairos dans les
  réglages du système. » ; sur le web : « … du navigateur ». Une machine sans entrée audio (bureau) n'a pas de bouton.
- Sur le web, un navigateur qui ne sait pas encoder l'Opus (WebCodecs) n'affiche pas le bouton ; les notes vocales existantes se
  lisent si le navigateur lit l'Ogg Opus.

#### Limites

- **Quatre notes vocales au plus par note**, de **deux minutes** chacune. Au-delà, toucher le micro dit « 4 notes vocales au
  plus par note. » et n'enregistre rien.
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
- Écran (bureau, hors écran, avec un enregistreur simulé) : « Enregistrer une note vocale », la ligne d'enregistrement et le
  micro inactif, « Arrêter » puis le lecteur en attente (lecture, pause), « Retirer », « Annuler » qui ne garde rien ; une note
  faite d'une note vocale seule montre « → Tâche » inactif ; la fiche d'une tâche née d'une note à deux notes vocales montre
  « Notes vocales de la note d’origine (2) », qui ouvre leurs lecteurs (`VoiceNotesUiTest`). À 360 dp, la carte de capture et
  les lecteurs tiennent sans débordement (captures `notes-voice` et `notes-voice-narrow` de `--self-test`).
- Le manifeste Android déclare le service de la tuile (protégé par `BIND_QUICK_SETTINGS_TILE`) et ajoute la seule permission
  `RECORD_AUDIO` à l'ensemble actuel (`VoiceTileManifestTest`).
- Le paquet MSIX déclare la capacité `microphone` (`test_make_msix.py`). Les libellés de la tuile existent dans les six langues
  (`AndroidStringsParityTest`).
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

- Module Kotlin multiplateforme à **cible JVM seule**, sans Compose, dépendance de `androidApp` et de `desktopApp` (Android
  consomme une bibliothèque JVM comme une bibliothèque Java ordinaire) ; il expose `core` et `kotlinx-coroutines-core`.
- `OpusStreamEncoder(sampleRate = 48 000)` : Concentus `OpusEncoder`, mono, `OPUS_APPLICATION_VOIP`, 16 kbit/s, VBR, signal
  voix, complexité 5 ; reçoit le PCM au fil de l'eau (`write`), ne garde que les paquets ; `finish()` complète de silence jusqu'à
  ce que les trames couvrent l'enregistrement **et** l'amorce (`lookahead` de l'encodeur, ramené à 48 kHz), sans quoi les
  dernières millisecondes manquaient au décodage, puis `OggOpus.write` avec la position finale = échantillons réels. Fréquences
  acceptées : 8, 12, 16, 24, 48 kHz.
- `OpusCodec.encode(pcm, sampleRate)` (d'un bloc) et `OpusCodec.decode(data)` : `OggOpus.read`, Concentus `OpusDecoder` à 48 kHz,
  amorce retirée, coupé à la durée du flux ; `null` si illisible.
- `PcmRecording(sampleRate)` : un enregistrement commun à Android et au bureau ; `feed(bloc)` encode, publie `elapsedMs` et
  `level` (moyenne quadratique du bloc ×4, bornée à 1 : la parole tourne autour de −20 dBFS), et rend `false` à deux minutes
  (`full`).
- Dépendance : **Concentus** (`io.github.jaredmdobson:concentus:1.0.2`, Maven Central, portage Java pur de libopus, licence BSD de
  libopus, sans dépendance, bytecode Java 8), version figée dans `libs.versions.toml`.

### Services des plateformes

- `ui/notes/VoiceService.kt` : `VoiceService` (`canRecord`, `record(): VoiceRecording?`, `player(data, durationMs)`),
  `VoiceRecording` (`elapsedMs`, `level`, `ended` : arrêté de lui-même, deux minutes ou arrière-plan ; `stop(): EncodedAudio?`,
  `cancel()`), `VoicePlayer` (`durationMs`, `positionMs`, `playing`, `play`, `pause`, `seek`, `release`), `QuickTileService`
  (`canRequest`, `request(): TileRequestResult` : `ADDED`, `ALREADY_ADDED`, `NOT_ADDED`). `AppServices.voice` et `quickTile` sont
  `null` dans les tests d'un écran seul et dans la démonstration (`AppServices.forDemo`).
- **Android** (`AndroidVoice.kt`) :
  - `AndroidVoice(context)` : `canRecord` = `FEATURE_MICROPHONE` ; `record()` demande `RECORD_AUDIO` par
    `MainActivity.requestPermission` si besoin, puis `start()` : `AudioRecord` (`MediaRecorder.AudioSource.MIC`, 48 kHz mono PCM
    16 bits, repli 16 kHz) lu par un fil vers `PcmRecording` (`AndroidRecording`) ; `stopInBackground()`, appelé par
    `MainActivity.onStop`, met fin à l'enregistrement en cours (`ended`) : l'écran l'arrête alors en gardant ce qu'il a.
  - Lecture (`AndroidPlayer`) : décodée au premier « Lire », écrite par un fil, par blocs de 100 ms, dans un `AudioTrack` en
    flux (`USAGE_MEDIA`, `CONTENT_TYPE_SPEECH`).
  - **Tuile** : `VoiceNoteTileService` (`TileService`, exporté, `android.permission.BIND_QUICK_SETTINGS_TILE`, libellé
    `@string/voice_tile_label` dans les six langues, icône `ic_tile_mic` générée par `make_icons.py`), toujours
    `STATE_INACTIVE` ; `onClick` : `unlockAndRun` si l'écran est verrouillé, puis `startActivityAndCollapse(PendingIntent)`
    (API 34 et plus) ou `startActivityAndCollapse(Intent)` (avant) vers `VoiceNoteActivity`.
  - **Panneau** : `VoiceNoteActivity` (`ComponentActivity` non exportée, `excludeFromRecents`, `noHistory`, `taskAffinity` vide,
    thème transparent `Theme.Kairos.Panel`) ; Compose pose `VoicePanel` (commun, `ui/notes/VoiceNotes.kt`) sur un voile `scrim`
    à 32 %, après avoir appliqué la langue de Kairos comme la cible de partage. `onStart` : autorisation (`RequestPermission`) puis
    `AndroidVoice.start()` ; refus ou micro qui ne s'ouvre pas : l'explication et « Ouvrir les réglages »
    (`ACTION_APPLICATION_DETAILS_SETTINGS`). « Enregistrer », la fin des deux minutes ou `onStop` : `createNote("", audios)` si
    l'enregistrement fait au moins `MIN_DURATION_MS`, puis le message `voice_note_added` ou, en échec, celui de la cible de
    partage (`ShareTexts.failed`), et fermeture. Un plantage au lancement précédent ferme le panneau avec ce même message.
  - **Ajouter la tuile** (`AndroidQuickTile`) : `StatusBarManager.requestAddTileService` (API 33) ; `TILE_ADDED`,
    `TILE_ALREADY_ADDED`, tout le reste (refus, erreur) = `NOT_ADDED`, sans message.
- **Bureau** (`DesktopVoice.kt`) : `TargetDataLine` en 48 kHz mono PCM 16 bits signé petit-boutiste (repli 16 kHz), lu par un fil
  par blocs de 20 ms vers `PcmRecording` ; `canRecord` vrai si l'une des deux lignes existe. Lecture : décodée au premier « Lire »,
  écrite par blocs de 100 ms dans une `SourceDataLine` à 48 kHz ; « Pause » arrête et vide la ligne, « Déplacer » change le
  curseur. `DesktopServices` ne le branche pas pour une base en mémoire (auto-test) : les captures ne dépendent pas du micro de la
  machine ; l'auto-test pose un lecteur simulé (`SelfTestVoice`) pour ses captures `notes-voice`. macOS : clé
  `NSMicrophoneUsageDescription` dans l'`Info.plist` (`infoPlist { extraKeysRawXml }`). Windows (MSIX) :
  `<DeviceCapability Name="microphone" />`.
- **Web** (`WebVoice.kt`, `kairos-web.js`) : `voiceSupported` (contexte sécurisé, `getUserMedia`, `AudioEncoder`,
  `AudioWorkletNode`) ; `voiceStart(maxMs)` vérifie `AudioEncoder.isConfigSupported` (`opus`, 48 kHz, mono, 16 kbit/s,
  `application: "voip"`, `frameDuration: 20000`), ouvre le micro (`channelCount: 1`, annulation d'écho, réduction de bruit ;
  refus : `denied`), un `AudioContext` à 48 kHz et un `AudioWorklet` (module en ligne, URL de Blob) qui remet les trames, encodées
  en `AudioData` `f32` ; l'amorce est lue dans la description du décodeur (en-tête `OpusHead`, 312 par défaut). Kotlin interroge
  `voiceElapsedMs`, `voiceLevel` et `voiceEnded` toutes les 100 ms ; `voiceStop` complète de silence (amorce + deux trames),
  vide l'encodeur et rend les paquets en Base64 avec le nombre d'échantillons, que Kotlin enveloppe par `OggOpus.write`. Lecture :
  `voicePlay` (élément `<audio>` sur un Blob `audio/ogg`), `voicePause`, `voiceSeek`, `voicePositionMs`, `voicePlaying`,
  `voiceRelease`, interrogés toutes les 100 ms.

### Stockage (`data`)

- Migration `18.sqm` (schéma 18 → 19) : table `note_audio` (`id INTEGER PRIMARY KEY AUTOINCREMENT`, `note_id INTEGER NOT NULL`,
  `created_at TEXT`, `mime TEXT`, `duration_ms INTEGER`, `data TEXT`, tous `NOT NULL`), index `note_audio_note` ; référence molle
  vers la note. `KairosStore.MARKERS` reconnaît le schéma 19 à cette table ; les tests de migration vers un schéma plus ancien la
  retirent d'abord, comme `note_image`.
- `Kairos.sq` : `allNoteAudios`, `insertNoteAudio`, `insertNoteAudioWithId`, `deleteNoteAudio`, `deleteAudiosOfNote`,
  `deleteAllNoteAudios`.
- Dépôt, sur le modèle des images (`notes-images.md` § Stockage) : `createNote(body, images, audios)` (accepté avec un texte, une
  image **ou** une note vocale ; plafond `MAX_AUDIOS`) ; `editNote(noteId, body, keep, add, keepAudios, addAudios)` (`keepAudios`
  nul garde tout ; `updated_at` n'avance que si quelque chose change) ; `insertAudios` donne une milliseconde de plus à chaque
  ajout ; tri par `createdAt` puis `id` en Kotlin ; `deleteNote` et `replaceRows` retirent les notes vocales de la note ou les
  orphelines.

### Interface (`ui`)

- `VoiceNotes.kt` :
  - `ShownAudio(key, data, durationMs)` : une note vocale enregistrée (`audio-<id>`) ou en attente ;
  - `VoicePlayers` (`rememberVoicePlayers`) : un lecteur par note vocale, créé à la demande, libérés à la sortie de l'écran ;
    lancer une lecture met les autres en pause ;
  - `VoiceRecorder` (`rememberVoiceRecorder`) : l'enregistrement d'un formulaire ; `start(room)` (plafond : `voice_limit` ;
    micro refusé : `voice_mic_unavailable` ou `voice_mic_unavailable_web`), `stop()` (garde), `cancel()`, annulé à la sortie du
    formulaire ; `null` si `canRecord` est faux ;
  - `RecordVoiceButton` (`Mic`, inactif pendant un enregistrement) et `RecorderRow` / `RecordingRow` : point `primary` (le rouge
    est réservé aux P0, aux erreurs et aux dépassements), « 0:12 / 2:00 » en chiffres tabulaires (`tnum`), niveau en
    `LinearProgressIndicator` (« Niveau de la voix »), « Arrêter » (`KairosButton`) et « Annuler » ; `ended` appelle « Arrêter » ;
  - `VoiceNotesList` et le lecteur : lecture/pause en `KairosRowIconButton` (`PlayArrow` « Lire la note vocale N », `Pause`),
    `Slider` Material 3, « 0:34 / 1:12 » sur 72 dp, « Retirer » ; ligne `surfaceContainerHigh` en `shapes.medium`, sans ombre ;
  - `VoicePanel` (panneau de la tuile) : `surfaceContainerHigh`, `shapes.extraLarge`, ombre (élément flottant), titre « Note
    vocale », minuteur, niveau, « Annuler » et « Enregistrer » ; refus : `voice_panel_permission` et « Ouvrir les réglages » ;
  - `OriginVoiceNotes` : le dialogue des notes vocales de la note d'origine d'une tâche.
- `NotesScreen.kt` : notes vocales en attente comme les images ; micro à côté de « Ajouter une image » (capture et dialogue) ;
  « Capturer » ignoré pendant un enregistrement ; lecteurs sous le texte et les vignettes de chaque note.
- Fiche (`DayScreen`, `EditTaskDialog(originAudios = …, voice = …)`) : `KairosTextButton` (`Mic`) « Notes vocales de la note
  d’origine (N) », absent sans `voice`.
- Réglages → Général : `VoiceTileCard` (`Mic`), si `AppServices.quickTile` existe (Android) : « Ajouter la tuile »
  (`KairosOutlinedButton`) à partir d'Android 13, sinon le texte `voice_tile_howto` ; messages `voice_tile_added`,
  `voice_tile_already`.
- Textes (six langues, apostrophe `’`, registre de chaque langue) : `voice_record`, `voice_stop`, `voice_elapsed`, `voice_level`,
  `voice_play`, `voice_pause`, `voice_remove`, `voice_limit`, `voice_mic_unavailable`, `voice_mic_unavailable_web`,
  `voice_note_added`, `voice_tile_label`, `voice_tile_title`, `voice_tile_body`, `voice_tile_add`, `voice_tile_added`,
  `voice_tile_already`, `voice_tile_howto`, `voice_panel_permission`, `voice_open_settings`, `task_origin_voice`,
  `card_voice_notes_title`, `card_voice_notes_body` ; « Annuler » et « Enregistrer » reprennent `action_cancel` et `action_save`.
- Icônes `Mic` et `Pause` ajoutées à `make_icons.py` (`PlayArrow` existait).
- Carte `voice-notes` (« Premiers pas », après `note-images`, toutes plateformes, `since = "4.6.0"`, ouvre Notes) ; puce « Voice
  notes » / « Notes vocales » dans « Notes (capture) » des deux README, et sa ligne dans le tableau.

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

- **Piège : l'amorce de l'encodeur** (2026-11-30, `OpusCodecTest.oneSecondKeepsItsLengthAndItsLevel`) : sans trames de silence
  au-delà de l'enregistrement, le flux d'une seconde ne durait que 993 ms, l'encodeur rendant le son avec `lookahead` de retard.
  `finish()` (bureau, Android) et `voiceStop` (web) complètent donc jusqu'à couvrir l'enregistrement et l'amorce.
- **Plafond au toucher plutôt que bouton inactif** : le micro reste actif à quatre notes vocales pour que le message dise
  pourquoi rien ne s'enregistre ; il n'est inactif que pendant un enregistrement (un seul à la fois).
- **La carte du catalogue mène à Notes**, comme celle des images, plutôt qu'à la carte des Réglages : le geste se découvre là où
  il sert, et la carte vaut pour toutes les plateformes ; la tuile se décrit dans le texte de la carte et dans Réglages → Général.
- **Libellé de la tuile en ressource Android** (`voice_tile_label`, six langues) : le système lit le libellé du service dans le
  manifeste, pas les ressources Compose. Même raison que les noms des widgets (`widgets-android.md`).
- **Pas de micro dans l'auto-test du bureau** (`DesktopServices`, base en mémoire) : les captures ne doivent pas changer selon
  la machine ; `SelfTestVoice` pose des lecteurs simulés pour les captures `notes-voice`.
- **Web : l'état interrogé toutes les 100 ms** plutôt qu'un rappel de JavaScript vers le wasm : même façon que le reste de
  `kairos-web.js`, et 100 ms suffisent au minuteur et au niveau.
- **Module `audio` à cible JVM seule** plutôt qu'un ensemble de sources partagé JVM et Android : Android consomme une
  bibliothèque JVM sans configuration de plus, et Concentus n'a rien de propre à Android.
- **Impacts reportés** (2026-11-30) dans `notes-capture.md`, `notes-images.md`, `modele-donnees.md`, `export-import.md`,
  `synchronisation.md`, `architecture.md`, `distribution.md`, `publication.md`, `partage-android.md`, `reglages.md`,
  `fiche-tache.md`, `visite-guidee.md` et l'index. Concentus (BSD) ne demande rien de plus à `licence.md`, qui ne tient pas de
  liste des dépendances.
