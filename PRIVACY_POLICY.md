# TapeBrief — Privacy Policy

**Last Updated:** 2026-12-02 · **Package ID:** `io.appfactory.tapebrief`

> **Languages:** English | [Español](docs/i18n/PRIVACY_POLICY.es.md) | [Português (Brasil)](docs/i18n/PRIVACY_POLICY.pt-BR.md) | [Français](docs/i18n/PRIVACY_POLICY.fr.md) | [Deutsch](docs/i18n/PRIVACY_POLICY.de.md) | [Italiano](docs/i18n/PRIVACY_POLICY.it.md) | [日本語](docs/i18n/PRIVACY_POLICY.ja.md) | [한국어](docs/i18n/PRIVACY_POLICY.ko.md) | [简体中文](docs/i18n/PRIVACY_POLICY.zh-CN.md) | [हिन्दी](docs/i18n/PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](docs/i18n/PRIVACY_POLICY.id.md) | [Türkçe](docs/i18n/PRIVACY_POLICY.tr.md) | [العربية](docs/i18n/PRIVACY_POLICY.ar.md)

## 1. On-Device Audio Capture & Transcription
All microphone recording, 5-second crash-safe PCM disk flushes, waveform analysis, and Vosk (Kaldi) or optional `whisper.cpp` speech transcription run **100% locally on your device**. TapeBrief never uploads raw audio recordings.

## 2. Zero Ads & Zero Trackers
TapeBrief contains **no advertising SDKs**, **no behavioral analytics**, and **no third-party tracking libraries**.

## 3. Open-Source Offline Mode (`foss` Flavor)
The open-source `foss` build (distributed on F-Droid, IzzyOnDroid, and GitHub Releases) contains zero Google Play Services, zero Firebase SDKs, and zero user accounts. Network access (`INTERNET`) is used solely when you explicitly choose to download an offline speech model in Model Hub.

## 4. Optional Cloud Sync & BYOK Gemini (`play` Flavor)
Account sign-in is strictly optional. If you choose to sign in with Google or Email in the Google Play build, only your transcript text, bookmarks, and AI briefs are backed up to your isolated TapeBrief cloud workspace (`tapebrief` Firestore database) when you tap **Sync Now**. Raw audio files stay strictly on your device. If you enable optional BYOK Gemini brief refinement with your own API key, transcript excerpts are sent directly to the Gemini API.

## 5. Local Storage Control & Data Portability
You remain in complete control of your data at all times:
- Export transcripts, bookmarks, and briefs as **Markdown (`.md`)**, **Subtitles (`.srt`)**, **Plain Text (`.txt`)**, **WAV (`.wav`)**, **Calendar Events (`.ics`)**, or portable **JSON Studio Backups (`.json`)**.
- Clear temporary export and import scratch files with one tap from **Settings**.
- Permanently delete your cloud account and synced backups directly inside **Settings** without touching local device recordings.

## 6. Recording Consent Notice
You are responsible for complying with applicable local recording consent and privacy laws when recording lectures, meetings, or conversations.
