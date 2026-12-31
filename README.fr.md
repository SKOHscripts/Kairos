# Kairos

<img align="right" src="site/icon.png" width="140" alt="Logo Kairos">

[![CI](https://img.shields.io/github/actions/workflow/status/SKOHscripts/Kairos/kmp.yml?label=CI&branch=main&logo=githubactions&logoColor=white)](https://github.com/SKOHscripts/Kairos/actions/workflows/kmp.yml)
[![Build reproductible](https://img.shields.io/github/actions/workflow/status/SKOHscripts/Kairos/fdroid-check.yml?label=build%20reproductible&branch=main&logo=fdroid&logoColor=white)](https://github.com/SKOHscripts/Kairos/actions/workflows/fdroid-check.yml)
[![Release](https://img.shields.io/github/v/release/SKOHscripts/Kairos?label=version&logo=github&logoColor=white)](https://github.com/SKOHscripts/Kairos/releases/latest)
[![Beta](https://img.shields.io/github/v/release/SKOHscripts/Kairos?label=derni%C3%A8re%20%28beta%20comprise%29&include_prereleases)](https://github.com/SKOHscripts/Kairos/releases)
[![F-Droid](https://img.shields.io/f-droid/v/com.skohscripts.kairos?label=F-Droid&logo=fdroid&logoColor=white)](https://f-droid.org/packages/com.skohscripts.kairos/)
[![Téléchargements](https://img.shields.io/github/downloads/SKOHscripts/Kairos/total?label=t%C3%A9l%C3%A9chargements)](https://github.com/SKOHscripts/Kairos/releases)
[![Activité](https://img.shields.io/github/commit-activity/m/SKOHscripts/Kairos?label=commits)](https://github.com/SKOHscripts/Kairos/commits/main)
[![Licence : AGPL-3.0-or-later](https://img.shields.io/github/license/SKOHscripts/Kairos?label=licence)](LICENSE)

[![vie privée: sans compte · sans pub · sans pistage](https://img.shields.io/badge/vie%20priv%C3%A9e-sans%20compte%20%C2%B7%20sans%20pub%20%C2%B7%20sans%20pistage-2F6FED?labelColor=1C2F59)](https://skohscripts.github.io/Kairos/fonctionnalites/#données)
[![données: sur ton appareil, hors ligne](https://img.shields.io/badge/donn%C3%A9es-sur%20ton%20appareil%2C%20hors%20ligne-2F6FED?labelColor=1C2F59)](https://skohscripts.github.io/Kairos/fonctionnalites/#données)
[![machine learning: sur l’appareil](https://img.shields.io/badge/machine%20learning-sur%20l%E2%80%99appareil-2F6FED?labelColor=1C2F59)](https://skohscripts.github.io/Kairos/apprentissage/)
[![habitudes: repère stable · sources scientifiques](https://img.shields.io/badge/habitudes-rep%C3%A8re%20stable%20%C2%B7%20sources%20scientifiques-2F6FED?labelColor=1C2F59)](https://skohscripts.github.io/Kairos/habitudes/)
[![méthodes: WSJF · GTD · time blocking](https://img.shields.io/badge/m%C3%A9thodes-WSJF%20%C2%B7%20GTD%20%C2%B7%20time%20blocking-2F6FED?labelColor=1C2F59)](https://skohscripts.github.io/Kairos/fonctionnalites/#ordonnancement)
[![plateformes: Android · Windows · Linux · macOS · Web](https://img.shields.io/badge/plateformes-Android%20%C2%B7%20Windows%20%C2%B7%20Linux%20%C2%B7%20macOS%20%C2%B7%20Web-2F6FED?labelColor=1C2F59)](https://skohscripts.github.io/Kairos/installer/)
[![langues: EN · FR · ES · DE · RU · IT](https://img.shields.io/badge/langues-EN%20%C2%B7%20FR%20%C2%B7%20ES%20%C2%B7%20DE%20%C2%B7%20RU%20%C2%B7%20IT-2F6FED?labelColor=1C2F59)](#traduire-kairos)
[![Kotlin: Multiplatform + Compose](https://img.shields.io/badge/Kotlin-Multiplatform%20%2B%20Compose-2F6FED?labelColor=1C2F59&logo=kotlin&logoColor=white)](#développement)
[![specs: d’abord, bijectives](https://img.shields.io/badge/specs-d%E2%80%99abord%2C%20bijectives-2F6FED?labelColor=1C2F59)](docs/spec/)

[English](README.md) · **Français**

**Le bon moment pour chaque tâche.** Kairos répond à une question concrète :
« qu’est-ce que je fais maintenant, et dans quel ordre, sachant qu’une réunion
de 13 h à 14 h m’empêche de traiter le sujet urgent avant 14 h 05 ? » Il range
tes tâches dans l’ordre où les faire, les place dans les trous de ta journée,
et apprend par **machine learning, sur ton appareil,** combien de temps elles
prennent vraiment. Il t’aide aussi à ancrer des **habitudes** : une heure
stable, une phrase « Après… » et une question validée, avec les sources
scientifiques dans l’appli. Sans compte, sans publicité, sans pistage : tes données
restent sur ton appareil. Le réseau ne sert qu’aux
[connexions de calendrier en ligne](https://skohscripts.github.io/Kairos/fonctionnalites/#données) facultatives, désactivées par défaut,
et à la vérification des mises à jour sur le bureau
([politique de confidentialité](https://skohscripts.github.io/Kairos/en/privacy/), en anglais).

**Android, Windows, Linux, macOS, et dans le navigateur.**

<p>
  <a href="https://f-droid.org/packages/com.skohscripts.kairos/"><img src="site/badges/fr/fdroid.svg" alt="Disponible sur F-Droid" height="56"></a>
  <a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/SKOHscripts/Kairos"><img src="site/badges/fr/obtainium.svg" alt="Disponible sur Obtainium" height="56"></a>
  <a href="https://github.com/SKOHscripts/Kairos/releases/latest/download/Kairos-android.apk"><img src="site/badges/fr/apk.svg" alt="Télécharger l’APK (GitHub)" height="56"></a>
  <a href="https://apps.microsoft.com/detail/9MX45HFZ42TF"><img src="site/badges/fr/msstore.svg" alt="Disponible sur Microsoft Store" height="56"></a>
  <a href="https://github.com/SKOHscripts/Kairos/releases/latest/download/Kairos-windows-x64.msi"><img src="site/badges/fr/windows.svg" alt="Télécharger pour Windows" height="56"></a>
  <a href="https://github.com/SKOHscripts/Kairos/releases/latest/download/Kairos-linux-x64.deb"><img src="site/badges/fr/linux.svg" alt="Télécharger pour Linux" height="56"></a>
  <a href="https://github.com/SKOHscripts/Kairos/releases/latest/download/Kairos-macos-arm64.dmg"><img src="site/badges/fr/macos.svg" alt="Télécharger pour macOS" height="56"></a>
  <a href="https://skohscripts.github.io/Kairos/app/"><img src="site/badges/fr/web.svg" alt="Utiliser dans le Navigateur" height="56"></a>
</p>

[Plus d’options sur la page de téléchargement](https://skohscripts.github.io/Kairos/)

[![Kairos en une minute : voir le film (en anglais)](site/film-play.jpg)](https://skohscripts.github.io/Kairos/#film)

## En bref

Ce que fait Kairos en quelques lignes, et comment se calcule son score de priorité : [Fonctionnalités](https://skohscripts.github.io/Kairos/fonctionnalites/#en-bref).

## Pourquoi j’ai construit Kairos

**Tu captures. Kairos décide.** Comment un script Python dans un terminal est devenu une application pour toutes les plateformes : [l’histoire de Kairos](https://skohscripts.github.io/Kairos/histoire/).

## Machine learning sur l’appareil, pour la vraie durée de tes tâches

Comment Kairos apprend de tes tâches faites, sur ton appareil, et comment chaque estimation est choisie : [Apprentissage](https://skohscripts.github.io/Kairos/apprentissage/).

## Installer

Chaque système, le premier lancement et les mises à jour : [Installer](https://skohscripts.github.io/Kairos/installer/).

## Fonctionnalités

Toutes les fonctionnalités, chapitre par chapitre : [Fonctionnalités](https://skohscripts.github.io/Kairos/fonctionnalites/#fonctionnalités-en-détail).

## Liste des fonctionnalités

Chaque fonctionnalité, avec la version qui l’a apportée et ses plateformes : [Liste des fonctionnalités](https://skohscripts.github.io/Kairos/fonctionnalites/#liste-des-fonctionnalités).

## Réglages

Tous les réglages, section par section : [Réglages](https://skohscripts.github.io/Kairos/reglages/).

## Feuille de route

Les prochaines versions et les issues que chacune prend : [Feuille de route](https://skohscripts.github.io/Kairos/feuille-de-route/).

## Traduire Kairos

L’interface existe en anglais, français, espagnol, allemand, russe et italien.
L’anglais et le français font référence ; l’espagnol, l’allemand, le russe et
l’italien ont été produits avec l’aide d’un modèle d’IA et n’ont pas été relus
par des locuteurs natifs : **les corrections sont les bienvenues**, de même qu’une
nouvelle langue écrite en alphabet latin ou cyrillique (portugais, néerlandais,
polonais, ukrainien…).

- Tous les textes sont dans
  [`kmp/ui/src/commonMain/composeResources/values-xx/strings.xml`](kmp/ui/src/commonMain/composeResources/values-es/strings.xml)
  (`values/` est l’anglais, la langue de repli) : un fichier par langue, les mêmes
  clés partout. Corrige un texte dans le fichier de ta langue, ou copie
  `values/strings.xml` dans `values-xx/` et traduis-le. Garde les paramètres
  (`%1$s`, `%1$d`) et l’apostrophe typographique `’` ; le test `StringsParityTest`
  le vérifie.
- Une nouvelle langue demande aussi quelques lignes de code (noms des mois, tâches
  d’exemple, nom dans la liste des langues) et une fiche de magasin : la liste
  des étapes est dans [`docs/spec/i18n.md`](docs/spec/i18n.md), section « Ajouter une langue ».
- Ouvre une pull request en anglais, ou une issue si tu préfères ne pas toucher au
  code : envoyer le fichier traduit suffit.
- Les langues dont l’écriture n’est pas couverte par la police embarquée (chinois,
  japonais, coréen, arabe, hébreu, hindi…) demandent plus de travail : voir
  l’[issue #147](https://github.com/SKOHscripts/Kairos/issues/147).

## Développement

Kairos 3 est écrit en **Kotlin Multiplatform** et **Compose Multiplatform**
(dossier `kmp/`) : un seul code pour Android, le bureau (JVM) et le web
(Kotlin/Wasm). Dépendances libres uniquement, versions figées dans
`kmp/gradle/libs.versions.toml`.

```bash
cd kmp
./gradlew :core:jvmTest :data:jvmTest :ui:jvmTest :desktopApp:jvmTest   # tests
./gradlew :desktopApp:run                                                 # application de bureau
./gradlew :desktopApp:run --args=--self-test=/tmp/captures                # rendu hors écran
./gradlew :androidApp:assembleRelease                                     # APK
./gradlew :webApp:wasmJsBrowserDistribution                               # version web
```

- Architecture, modules et décisions : [`docs/spec/architecture.md`](docs/spec/architecture.md) ;
  une spécification par domaine dans [`docs/spec/`](docs/spec/README.md).
- Carte du code, régénérée depuis `main` : paquets, fichiers, dépendances et
  specs qui les décrivent, sur [skohscripts.github.io/Kairos/code](https://skohscripts.github.io/Kairos/code/).
- Charte graphique (Material Design 3, thème « océan ») :
  [`docs/DESIGN_SYSTEM.md`](docs/DESIGN_SYSTEM.md).
- Versions, releases et paquets : [`docs/spec/distribution.md`](docs/spec/distribution.md) ;
  F-Droid et page de téléchargement :
  [`docs/spec/publication.md`](docs/spec/publication.md).
- Règles de contribution : [`CLAUDE.md`](CLAUDE.md).

## On en parle

Où Kairos est référencé et où l’on en parle : [On en parle](https://skohscripts.github.io/Kairos/histoire/#on-en-parle).

## Licence

- **Code** : [GNU AGPL v3 ou ultérieure](LICENSE) (AGPL-3.0-or-later). Un
  logiciel qui reprend le code de Kairos et qui est distribué, ou proposé à des
  utilisateurs à travers un réseau, publie ses sources sous la même licence.
- **Attribution** (condition additionnelle de la section 7(b), voir
  [NOTICE](NOTICE), en anglais) : une œuvre fondée sur Kairos garde dans ses
  mentions légales (son écran « À propos ») la ligne « Based on Kairos, by
  Corentin Michel — https://github.com/SKOHscripts/Kairos ».
- **Documentation** (ce README, `docs/`, textes des fiches et de la page,
  captures) : [CC BY-SA 4.0](LICENSES/CC-BY-SA-4.0.txt), avec la mention
  « Kairos documentation, by Corentin Michel ».
- Les versions publiées jusqu’au 2026-11-20 (v4.3.0 comprise) l’ont été sous
  licence MIT.
