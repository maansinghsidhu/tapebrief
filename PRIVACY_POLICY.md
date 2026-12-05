# TapeBrief — Privacy Policy

**Last Updated:** 2026-12-02 · **Package IDs:** `com.tapebrief` (Google Play) · `io.appfactory.tapebrief` (FOSS)

> **Languages:** English | [Español](docs/i18n/PRIVACY_POLICY.es.md) | [Português (Brasil)](docs/i18n/PRIVACY_POLICY.pt-BR.md) | [Français](docs/i18n/PRIVACY_POLICY.fr.md) | [Deutsch](docs/i18n/PRIVACY_POLICY.de.md) | [Italiano](docs/i18n/PRIVACY_POLICY.it.md) | [日本語](docs/i18n/PRIVACY_POLICY.ja.md) | [한국어](docs/i18n/PRIVACY_POLICY.ko.md) | [简体中文](docs/i18n/PRIVACY_POLICY.zh-CN.md) | [हिन्दी](docs/i18n/PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](docs/i18n/PRIVACY_POLICY.id.md) | [Türkçe](docs/i18n/PRIVACY_POLICY.tr.md) | [العربية](docs/i18n/PRIVACY_POLICY.ar.md)

## 1. On-Device Audio Capture & Transcription
All microphone recording, 5-second crash-safe PCM disk flushes, waveform analysis, and Vosk (Kaldi) or optional `whisper.cpp` speech transcription run **100% locally on your device**. TapeBrief never uploads raw audio recordings.

## 2. Zero Ads & Zero Trackers
TapeBrief contains **no advertising SDKs**, **no behavioral analytics**, and **no third-party tracking libraries**.

## 3. Open-Source Offline Mode (`foss` Flavor)
The open-source `foss` build (distributed on F-Droid, IzzyOnDroid, and GitHub Releases) contains zero Google Play Services, zero Firebase SDKs, and zero user accounts. Network access (`INTERNET`) is used solely when you explicitly choose to download an offline speech model in Model Hub.

## 4. Optional Cloud Sync & BYOK Gemini (`play` Flavor)
Account sign-in is strictly optional. If you choose to sign in with Google or Email in the Google Play build, authentication uses TapeBrief's isolated Firebase Auth tenant (`tapebrief-a4gqx`) and only your transcript text, bookmarks, and AI briefs are backed up (protected in transit via TLS and encrypted at rest by Google Cloud Firestore) to your isolated TapeBrief cloud workspace (`tapebrief` Firestore database) when you tap **Sync Now**. Raw audio files stay strictly on your device. TapeBrief contains **zero advertising SDKs**, **zero analytics**, and strips Advertising ID (`AD_ID`) and AdServices permissions. If you enable optional BYOK Gemini brief refinement with your own API key, transcript excerpts are sent directly to the Gemini API. You can sign out with one tap or permanently delete your cloud account and synced backups anytime from **Settings** or via our [Account Deletion Portal](https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#tapebrief). See also the unified [Northfield Software Ltd Privacy Policy](https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#tapebrief).

## 5. Local Storage Control & Data Portability
You remain in complete control of your data at all times:
- Export transcripts, bookmarks, and briefs as **Markdown (`.md`)**, **Subtitles (`.srt`)**, **Plain Text (`.txt`)**, **WAV (`.wav`)**, **Calendar Events (`.ics`)**, or portable **JSON Studio Backups (`.json`)**.
- Clear temporary export and import scratch files with one tap from **Settings**.
- Permanently delete your cloud account and synced backups directly inside **Settings** without touching local device recordings.

## 6. Recording Consent Notice
You are responsible for complying with applicable local recording consent and privacy laws when recording lectures, meetings, or conversations.
