# Kairos

<img align="right" src="site/icon.png" width="140" alt="Kairos logo">

[![CI](https://img.shields.io/github/actions/workflow/status/SKOHscripts/Kairos/kmp.yml?label=CI&branch=main&logo=githubactions&logoColor=white)](https://github.com/SKOHscripts/Kairos/actions/workflows/kmp.yml)
[![Reproducible build](https://img.shields.io/github/actions/workflow/status/SKOHscripts/Kairos/fdroid-check.yml?label=reproducible%20build&branch=main&logo=fdroid&logoColor=white)](https://github.com/SKOHscripts/Kairos/actions/workflows/fdroid-check.yml)
[![Release](https://img.shields.io/github/v/release/SKOHscripts/Kairos?label=release&logo=github&logoColor=white)](https://github.com/SKOHscripts/Kairos/releases/latest)
[![Beta](https://img.shields.io/github/v/release/SKOHscripts/Kairos?label=latest%20incl.%20beta&include_prereleases)](https://github.com/SKOHscripts/Kairos/releases)
[![F-Droid](https://img.shields.io/f-droid/v/com.skohscripts.kairos?label=F-Droid&logo=fdroid&logoColor=white)](https://f-droid.org/packages/com.skohscripts.kairos/)
[![Downloads](https://img.shields.io/github/downloads/SKOHscripts/Kairos/total?label=downloads)](https://github.com/SKOHscripts/Kairos/releases)
[![Commit activity](https://img.shields.io/github/commit-activity/m/SKOHscripts/Kairos?label=commits)](https://github.com/SKOHscripts/Kairos/commits/main)
[![License: AGPL-3.0-or-later](https://img.shields.io/github/license/SKOHscripts/Kairos?label=license)](LICENSE)

[![privacy: no account · no ads · no tracking](https://img.shields.io/badge/privacy-no%20account%20%C2%B7%20no%20ads%20%C2%B7%20no%20tracking-2F6FED?labelColor=1C2F59)](https://skohscripts.github.io/Kairos/en/features/#data)
[![data: on your device, offline-first](https://img.shields.io/badge/data-on%20your%20device%2C%20offline--first-2F6FED?labelColor=1C2F59)](https://skohscripts.github.io/Kairos/en/features/#data)
[![machine learning: on-device](https://img.shields.io/badge/machine%20learning-on--device-2F6FED?labelColor=1C2F59)](https://skohscripts.github.io/Kairos/en/machine-learning/)
[![habits: stable cue · scientific sources](https://img.shields.io/badge/habits-stable%20cue%20%C2%B7%20scientific%20sources-2F6FED?labelColor=1C2F59)](https://skohscripts.github.io/Kairos/en/habits/)
[![methods: WSJF · GTD · time blocking](https://img.shields.io/badge/methods-WSJF%20%C2%B7%20GTD%20%C2%B7%20time%20blocking-2F6FED?labelColor=1C2F59)](https://skohscripts.github.io/Kairos/en/features/#scheduling)
[![platforms: Android · Windows · Linux · macOS · Web](https://img.shields.io/badge/platforms-Android%20%C2%B7%20Windows%20%C2%B7%20Linux%20%C2%B7%20macOS%20%C2%B7%20Web-2F6FED?labelColor=1C2F59)](https://skohscripts.github.io/Kairos/en/install/)
[![languages: EN · FR · ES · DE · RU · IT](https://img.shields.io/badge/languages-EN%20%C2%B7%20FR%20%C2%B7%20ES%20%C2%B7%20DE%20%C2%B7%20RU%20%C2%B7%20IT-2F6FED?labelColor=1C2F59)](#translating-kairos)
[![Kotlin: Multiplatform + Compose](https://img.shields.io/badge/Kotlin-Multiplatform%20%2B%20Compose-2F6FED?labelColor=1C2F59&logo=kotlin&logoColor=white)](#development)
[![specs: first, kept in sync](https://img.shields.io/badge/specs-first%2C%20kept%20in%20sync-2F6FED?labelColor=1C2F59)](docs/spec/)

**English** · [Français](README.fr.md)

**The right time for every task.** Kairos answers a concrete question: "what do
I do now, and in what order, given that a meeting from 1 pm to 2 pm keeps me
from handling the urgent topic before 2:05 pm?" It sorts your tasks into the
order to do them, fits them into the gaps of your day, and uses **on-device
machine learning** to learn how long they really take. It also helps you
anchor **habits**: a stable hour, an "After..." phrase and a validated
question, with the scientific sources in the app. No account, no ads, no
tracking: your data stays on your device. The network serves only the optional
[online calendar connections](https://skohscripts.github.io/Kairos/en/features/#data), off by default, and the update check on
the desktop ([privacy policy](https://skohscripts.github.io/Kairos/en/privacy/)).

**Android, Windows, Linux, macOS, and in the browser.**

<p>
  <a href="https://f-droid.org/packages/com.skohscripts.kairos/"><img src="site/badges/en/fdroid.svg" alt="Get it on F-Droid" height="56"></a>
  <a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/SKOHscripts/Kairos"><img src="site/badges/en/obtainium.svg" alt="Get it on Obtainium" height="56"></a>
  <a href="https://github.com/SKOHscripts/Kairos/releases/latest/download/Kairos-android.apk"><img src="site/badges/en/apk.svg" alt="Download the APK (GitHub)" height="56"></a>
  <a href="https://apps.microsoft.com/detail/9MX45HFZ42TF"><img src="site/badges/en/msstore.svg" alt="Get it on Microsoft Store" height="56"></a>
  <a href="https://github.com/SKOHscripts/Kairos/releases/latest/download/Kairos-windows-x64.msi"><img src="site/badges/en/windows.svg" alt="Download for Windows" height="56"></a>
  <a href="https://github.com/SKOHscripts/Kairos/releases/latest/download/Kairos-linux-x64.deb"><img src="site/badges/en/linux.svg" alt="Download for Linux" height="56"></a>
  <a href="https://github.com/SKOHscripts/Kairos/releases/latest/download/Kairos-macos-arm64.dmg"><img src="site/badges/en/macos.svg" alt="Download for macOS" height="56"></a>
  <a href="https://skohscripts.github.io/Kairos/app/"><img src="site/badges/en/web.svg" alt="Use it in the Browser" height="56"></a>
</p>

[More options on the download page](https://skohscripts.github.io/Kairos/en/)

[![Kairos in one minute: watch the film](site/film-play.jpg)](https://skohscripts.github.io/Kairos/en/#film)

## In short

What Kairos does in a few lines, and how its priority score works: [Features](https://skohscripts.github.io/Kairos/en/features/#in-short).

## Why I built Kairos

**You capture. Kairos decides.** How a Python script in a terminal became an app for every platform: [the story of Kairos](https://skohscripts.github.io/Kairos/en/story/).

## On-device machine learning: how long your tasks really take

How Kairos learns from your finished tasks, on your device, and how each estimate is chosen: [Machine learning](https://skohscripts.github.io/Kairos/en/machine-learning/).

## Install

Each system, the first launch and updates: [Install](https://skohscripts.github.io/Kairos/en/install/).

## Features

Every feature, chapter by chapter: [Features](https://skohscripts.github.io/Kairos/en/features/#features-in-detail).

## Feature list

Every feature with the version that brought it and its platforms: [Feature list](https://skohscripts.github.io/Kairos/en/features/#feature-list).

## Settings

Every setting, section by section: [Settings](https://skohscripts.github.io/Kairos/en/settings/).

## Roadmap

The next versions and the issues each one takes: [Roadmap](https://skohscripts.github.io/Kairos/en/roadmap/).

## Translating Kairos

The interface is available in English, French, Spanish, German, Russian and
Italian. The English and French texts are the reference; the Spanish, German,
Russian and Italian ones were produced with the help of an AI model and have not
been proofread by native speakers: **corrections are very welcome**, and so is a
new language written in the Latin or Cyrillic alphabet (Portuguese, Dutch, Polish,
Ukrainian…).

- All the texts are in
  [`kmp/ui/src/commonMain/composeResources/values-xx/strings.xml`](kmp/ui/src/commonMain/composeResources/values-es/strings.xml)
  (`values/` is English, the fallback): one file per language, the same keys
  everywhere. Fix a text in the file of your language, or copy `values/strings.xml`
  into `values-xx/` and translate it. Keep the placeholders (`%1$s`, `%1$d`) and
  the typographic apostrophe `’`; the `StringsParityTest` test checks it.
- A new language also needs a few lines of code (month names, sample tasks, the
  name in the language list) and a store listing: the checklist is in
  [`docs/spec/i18n.md`](docs/spec/i18n.md) (in French), section “Ajouter une langue”.
- Open a pull request in English, or an issue if you would rather not touch the
  code: it is enough to send the translated file.
- Languages whose script the bundled font cannot display (Chinese, Japanese,
  Korean, Arabic, Hebrew, Hindi…) need more work: see
  [issue #147](https://github.com/SKOHscripts/Kairos/issues/147).

## Development

Kairos 3 is written in **Kotlin Multiplatform** and **Compose Multiplatform**
(`kmp/` folder): one codebase for Android, the desktop (JVM) and the web
(Kotlin/Wasm). Free dependencies only, versions pinned in
`kmp/gradle/libs.versions.toml`.

```bash
git submodule update --init   # once: the shared modules of the [wip] suite are built from the wip/ submodule
cd kmp
./gradlew :core:jvmTest :data:jvmTest :ui:jvmTest :desktopApp:jvmTest   # tests
./gradlew :desktopApp:run                                                 # desktop app
./gradlew :desktopApp:run --args=--self-test=/tmp/captures                # off-screen rendering
./gradlew :androidApp:assembleRelease                                     # APK
./gradlew :webApp:wasmJsBrowserDistribution                               # web version
```

The design and contribution documents are written in French.

- Architecture, modules and decisions: [`docs/spec/architecture.md`](docs/spec/architecture.md);
  one specification per domain in [`docs/spec/`](docs/spec/README.md).
- Code map, regenerated from `main`: packages, files, dependencies and the specs
  that describe them, on [skohscripts.github.io/Kairos/code](https://skohscripts.github.io/Kairos/code/).
- Visual identity (Material Design 3, "ocean" theme):
  [`docs/DESIGN_SYSTEM.md`](docs/DESIGN_SYSTEM.md).
- Versions, releases and packages: [`docs/spec/distribution.md`](docs/spec/distribution.md);
  F-Droid and the download page:
  [`docs/spec/publication.md`](docs/spec/publication.md).
- Contribution rules: [`CLAUDE.md`](CLAUDE.md). Pull requests and issues are
  welcome in English.

## Mentioned on

Where Kairos is listed and talked about: [Mentioned on](https://skohscripts.github.io/Kairos/en/story/#mentioned-on).

## License

- **Code**: [GNU AGPL v3 or later](LICENSE) (AGPL-3.0-or-later). A program that
  reuses Kairos' code and is distributed, or offered to users over a network,
  publishes its source code under the same license.
- **Attribution** (additional term under section 7(b), see [NOTICE](NOTICE)):
  a work based on Kairos keeps in its legal notices (its "About" screen) the
  line "Based on Kairos, by Corentin Michel — https://github.com/SKOHscripts/Kairos".
- **Documentation** (this README, `docs/`, store and website texts, screenshots):
  [CC BY-SA 4.0](LICENSES/CC-BY-SA-4.0.txt), credited as "Kairos documentation,
  by Corentin Michel".
- Versions published until 2026-11-20 (v4.3.0 included) were released under
  the MIT License.
