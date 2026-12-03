# TapeBrief: Offline Voice Text

![TapeBrief Feature Graphic](fastlane/metadata/android/en-US/images/featureGraphic.png)

<!-- SCREENSHOTS:START -->
## Screenshots

| Screen 1 | Screen 2 | Screen 3 | Screen 4 |
| :---: | :---: | :---: | :---: |
| <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="210" alt="tapebrief screenshot 1" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="210" alt="tapebrief screenshot 2" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="210" alt="tapebrief screenshot 3" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" width="210" alt="tapebrief screenshot 4" /> |
<!-- SCREENSHOTS:END -->

> **Crash-safe offline voice-to-text recorder and local AI brief studio — zero ads, zero minute caps, zero login wall.**

> **Languages:** English | [Español](docs/i18n/README.es.md) | [Português (Brasil)](docs/i18n/README.pt-BR.md) | [Français](docs/i18n/README.fr.md) | [Deutsch](docs/i18n/README.de.md) | [Italiano](docs/i18n/README.it.md) | [日本語](docs/i18n/README.ja.md) | [한국어](docs/i18n/README.ko.md) | [简体中文](docs/i18n/README.zh-CN.md) | [हिन्दी](docs/i18n/README.hi.md) | [Bahasa Indonesia](docs/i18n/README.id.md) | [Türkçe](docs/i18n/README.tr.md) | [العربية](docs/i18n/README.ar.md)

[![App Website](https://img.shields.io/badge/Website-TapeBrief-0F766E?logo=googlechrome&logoColor=white)](https://maansinghsidhu.github.io/northfield-software-ltd/apps/tapebrief.html)
[![Google Play](https://img.shields.io/badge/Google%20Play-TapeBrief-E84A27?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.tapebrief)
[![F-Droid](https://img.shields.io/badge/F--Droid-TapeBrief-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.tapebrief/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-TapeBrief-7FB7A6?logo=android&logoColor=111317)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.tapebrief)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-FOSS%20APK-1D2128?logo=github&logoColor=white)](https://github.com/maansinghsidhu/tapebrief/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-D9B26F.svg)](LICENSE)

Explore the [TapeBrief App Page](https://maansinghsidhu.github.io/northfield-software-ltd/apps/tapebrief.html) or download the latest signed FOSS APK from [GitHub Releases](https://github.com/maansinghsidhu/tapebrief/releases).

TapeBrief is a native Kotlin + Jetpack Compose Android app engineered around an **Analog Tape & Precision Studio** design identity (`io.appfactory.tapebrief`). Built for lectures, meetings, interviews, and quiet late-night memos, it captures audio reliably via a foreground service that flushes to disk every 5 seconds, transcribes completely on-device, and distills long recordings into structured briefs without cloud uploads or subscriptions.

---

## Key Capabilities: Free vs. Pro

TapeBrief provides **unlimited recording and offline transcription** in the free tier and includes a runtime Pro preview switcher in **Settings** so every Pro capability can be tested upfront without paywalls.

| Capability | Free Tier | Pro Tier |
| :--- | :--- | :--- |
| **Crash-Safe Background Recorder** | ForegroundService (`microphone|dataSync`) with **5s disk flush**, live waveform & timestamped bookmarks | Included |
| **On-Device Speech Models** | **Vosk (Kaldi)** offline models via RAM-tiered Model Hub + optional **whisper.cpp** engine | Included |
| **Playback & Transcript Sync** | Tap-to-seek `[MM:SS]` transcript rows, phosphor-teal playhead scrubber, haptic bookmark detents & silence skipping | Included |
| **Vault Search** | Instant Room **FTS** full-text keyword search with timestamp jump | **Local Semantic Voice Vault Q&A** grounded in clickable `[MM:SS]` audio citations |
| **Open Exports** | 1-tap export as **Markdown (`.md`)**, **Subtitles (`.srt`)**, **Text (`.txt`)**, or **WAV (`.wav`)** | Included + **1-tap `.ics` calendar export** for action items |
| **AI Briefs & Study Tools** | Built-in demo lecture & meeting bench on first launch | **On-Device AI Briefs**: executive summaries, lecture chapters, key-definition flashcards & dated action items |
| **Overnight Queue** | Immediate or manual on-device transcription | **Overnight Charging-Only Batching** for long recordings |

---

## Dual-Flavor Architecture & Services

TapeBrief enforces strict compile-time separation between its `foss` and `play` product flavors:

| Guarantee | `foss` Flavor (F-Droid / IzzyOnDroid / GitHub) | `play` Flavor (Google Play) |
| :--- | :--- | :--- |
| **Internet / Network Access** | Audio capture & transcription are 100% offline; `INTERNET` is used solely for explicit, user-started speech model downloads | Same offline audio/transcription; optional network for model downloads, Google Credential Manager, and cloud sync |
| **Analytics, Ads & Trackers** | Zero ads, zero analytics, zero telemetry | Zero ads, zero third-party ad SDKs |
| **Backend & Auth Tenant** | None | Isolated Firebase Auth tenant (`tapebrief-a4gqx`), Named Firestore DB (`tapebrief`), and Google Play Billing / Subscriptions |
| **Proprietary Binaries / GMS** | Zero Play Services, zero Firebase, zero proprietary SDKs | Google Credential Manager & Firebase Auth/Sync strictly isolated under `src/play/` |
| **Reproducible Builds** | `dependenciesInfo` excluded; Maven Central & Google Maven only | Conditional `google-services` plugin with automatic Local Preview fallback when unprovisioned |

---

## Native Android Superpowers

- **Quick Settings Tile (`InstantMemoTileService`)**: Add *Instant Private Memo* to your notification shade to launch the crash-safe recorder in one tap, even from the lockscreen.
- **Ongoing Recording Notification Actions (`RecorderService`)**: Drop a **`+ Bookmark`**, **`Pause` / `Resume`**, or **`Stop`** action directly from the persistent recording notification without switching apps.
- **Jetpack Glance Home-Screen Widget (`BriefBoardWidgetReceiver`)**: *Brief Board* surfaces recent tapes and pending action items in an obsidian studio card on your home screen.
- **Static App Shortcuts (`shortcuts.xml`)**: Long-press the launcher icon for *New private memo* or *Ask the Voice Vault*.
- **Android Audio Share Target (`ACTION_SEND` / `ACTION_VIEW`)**: Share or open `audio/*` files directly from files, voice memos, or messaging apps into TapeBrief for offline transcription and briefing.

---

## Build from Source

Requires **JDK 17** and **Android SDK Platform 35** (`minSdk = 26`, `targetSdk = 35`).

```bash
# Build 100% open-source FOSS debug APK (zero Play Services / Firebase)
./gradlew assembleFossDebug

# Run local JVM & Robolectric/Compose unit tests for FOSS
./gradlew testFossDebugUnitTest

# Build Google Play flavor debug APK (auto-falls back to Local Preview if google-services.json is absent)
./gradlew assemblePlayDebug
```

To run the full static analysis, formatting, and test quality gate:

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest assembleFossDebug
```

---

## License

TapeBrief is licensed under the [Apache License, Version 2.0](LICENSE).