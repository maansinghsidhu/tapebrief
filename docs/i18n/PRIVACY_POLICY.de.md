# TapeBrief — Datenschutzerklärung

**Zuletzt aktualisiert:** 2026-12-02 · **Paket-ID:** `io.appfactory.tapebrief`

> **Sprachen:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | **Deutsch** | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Audioaufnahme & Transkription auf dem Gerät
Sämtliche Mikrofonaufnahmen, absturzsicheren 5-Sekunden-PCM-Datensicherungen, Wellenformanalysen sowie Sprachtranskriptionen mit Vosk (Kaldi) oder optionalem `whisper.cpp` laufen **zu 100 % lokal auf deinem Gerät**. TapeBrief lädt niemals Rohaudio-Aufnahmen hoch.

## 2. Keine Werbung & keine Tracker
TapeBrief enthält **keine Werbe-SDKs**, **keine Verhaltensanalysen** und **keine Tracking-Bibliotheken von Drittanbietern**.

## 3. Open-Source-Offline-Modus (`foss`-Flavor)
Der Open-Source-`foss`-Build (verteilt über F-Droid, IzzyOnDroid und GitHub Releases) enthält keine Google Play Services, keine Firebase-SDKs und keine Benutzerkonten. Der Netzwerkzugriff (`INTERNET`) wird ausschließlich genutzt, wenn du im Modell-Hub ausdrücklich den Download eines Offline-Sprachmodells startest.

## 4. Optionale Cloud-Synchronisation & BYOK Gemini (`play`-Flavor)
Die Kontoanmeldung ist strikt optional. Wenn du dich in der Google-Play-Version mit Google oder E-Mail anmeldest, werden beim Tippen auf **Jetzt synchronisieren** ausschließlich Transkripttexte, Lesezeichen und KI-Briefs in deinem isolierten TapeBrief-Cloud-Arbeitsbereich (`tapebrief`-Firestore-Datenbank) gesichert. Rohaudiodateien verbleiben strikt auf deinem Gerät. Wenn du die optionale BYOK-Gemini-Brief-Verfeinerung mit deinem eigenen API-Schlüssel aktivierst, werden Transkriptauszüge direkt an die Gemini-API gesendet.

## 5. Lokale Speicherkontrolle & Datenportabilität
Du behältst jederzeit die volle Kontrolle über deine Daten:
- Exportiere Transkripte, Lesezeichen und Briefs als **Markdown (`.md`)**, **Untertitel (`.srt`)**, **Klartext (`.txt`)**, **WAV (`.wav`)**, **Kalenderereignisse (`.ics`)** oder portable **JSON-Studio-Sicherungen (`.json`)**.
- Leere temporäre Export- und Import-Zwischendateien mit einem Tipp in den **Einstellungen**.
- Lösche dein Cloud-Konto und synchronisierte Sicherungen dauerhaft direkt in den **Einstellungen**, ohne lokale Aufnahmen auf dem Gerät anzutasten.

## 6. Hinweis zur Einwilligung bei Aufnahmen
Du bist selbst dafür verantwortlich, bei Aufnahmen von Vorlesungen, Meetings oder Gesprächen die geltenden lokalen Einwilligungs- und Datenschutzgesetze einzuhalten.
