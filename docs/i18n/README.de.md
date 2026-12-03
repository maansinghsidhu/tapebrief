# TapeBrief: Offline Voice Text

> **Absturzsicherer Offline-Sprachtext-Rekorder und lokales KI-Brief-Studio — keine Werbung, keine Minutenlimits, kein Anmeldezwang.**

> **Sprachen:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | **Deutsch** | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-TapeBrief-E84A27?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.tapebrief)
[![F-Droid](https://img.shields.io/badge/F--Droid-TapeBrief-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.tapebrief/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-TapeBrief-7FB7A6?logo=android&logoColor=111317)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.tapebrief)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-FOSS%20APK-1D2128?logo=github&logoColor=white)](https://github.com/maansinghsidhu/tapebrief/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-D9B26F.svg)](../../LICENSE)

TapeBrief ist eine native Kotlin- und Jetpack-Compose-Android-App mit einer **Analog-Tape- & Präzisionsstudio**-Designidentität (`io.appfactory.tapebrief`). Entwickelt für Vorlesungen, Meetings, Interviews und ruhige späte Memos, nimmt die App Audio zuverlässig über einen Vordergrunddienst auf, der alle 5 Sekunden auf den Speicher schreibt, transkribiert vollständig auf dem Gerät und verdichtet lange Aufnahmen ohne Cloud-Uploads oder Abo-Zwang zu strukturierten Briefs.

---

## Kernfunktionen: Free vs. Pro

TapeBrief bietet **unbegrenzte Aufnahmen und Offline-Transkription** in der kostenlosen Stufe sowie einen Umschalter für die Pro-Vorschau zur Laufzeit in den **Einstellungen**, sodass jede Pro-Funktion ohne Bezahlschranke getestet werden kann.

| Funktion | Free-Stufe | Pro-Stufe |
| :--- | :--- | :--- |
| **Absturzsicherer Hintergrund-Rekorder** | ForegroundService (`microphone\|dataSync`) mit **5s-Datensicherung**, Live-Wellenform & zeitgestempelten Lesezeichen | Enthalten |
| **Lokale Sprachmodelle** | **Vosk (Kaldi)** Offlinemodelle über RAM-gestaffelten Modell-Hub + optionales **whisper.cpp**-Modul | Enthalten |
| **Wiedergabe & Transkript-Sync** | Tippen-zum-Springen in `[MM:SS]`-Transkriptzeilen, phosphor-türkiser Abspielregler, haptische Lesezeichen-Rasten & Stille-Überspringen | Enthalten |
| **Tresor-Suche** | Sofortige Room-**FTS**-Volltextsuche mit Zeitstempelsprung | **Lokales semantisches Sprachtresor-Q&A** mit klickbaren `[MM:SS]`-Audio-Quellen |
| **Offene Exporte** | 1-Tap-Export als **Markdown (`.md`)**, **Untertitel (`.srt`)**, **Klartext (`.txt`)** oder **WAV (`.wav`)** | Enthalten + **1-Tap-`.ics`-Kalenderexport** für Aufgaben |
| **KI-Briefs & Lernwerkzeuge** | Integrierter Demo-Vorlesungs- & Meeting-Prüfstand beim ersten Start | **Lokale KI-Briefs**: Kurzzusammenfassungen, Vorlesungskapitel, Lernkarten & terminierte Aufgaben |
| **Nacht-Warteschlange** | Sofortige oder manuelle lokale Transkription | **Nächtliche Lade-Stapelverarbeitung** für lange Aufnahmen |

---

## Dual-Flavor-Architektur & Dienste

TapeBrief erzwingt eine strikte Trennung zur Kompilierzeit zwischen den Produkt-Flavors `foss` und `play`:

| Garantie | `foss`-Flavor (F-Droid / IzzyOnDroid / GitHub) | `play`-Flavor (Google Play) |
| :--- | :--- | :--- |
| **Internet- / Netzwerkzugriff** | Audioaufnahme & Transkription sind 100 % offline; `INTERNET` wird ausschließlich für explizit vom Nutzer gestartete Modell-Downloads verwendet | Gleiche Offline-Aufnahme/-Transkription; optionales Netzwerk für Modell-Downloads, Google Credential Manager und Cloud-Sync |
| **Analysen, Werbung & Tracker** | Keine Werbung, keine Analysen, keine Telemetrie | Keine Werbung, keine Drittanbieter-Werbe-SDKs |
| **Backend & Auth-Mandant** | Keiner | Isolierter Firebase-Auth-Mandant (`tapebrief-a4gqx`), benannte Firestore-DB (`tapebrief`) und Google Play Billing / Abonnements |
| **Proprietäre Binärdateien / GMS** | Keine Play Services, kein Firebase, keine proprietären SDKs | Google Credential Manager & Firebase Auth/Sync strikt unter `src/play/` isoliert |
| **Reproduzierbare Builds** | `dependenciesInfo` ausgeschlossen; nur Maven Central & Google Maven | Bedingtes `google-services`-Plugin mit automatischem Local-Preview-Fallback ohne Konfiguration |

---

## Native Android-Superkräfte

- **Schnelleinstellungen-Kachel (`InstantMemoTileService`)**: Füge *Sofort-Privatmemo* zu den Schnelleinstellungen hinzu, um den absturzsicheren Rekorder mit einem Tipp sogar vom Sperrbildschirm aus zu starten.
- **Aktionen in der laufenden Aufnahmebenachrichtigung (`RecorderService`)**: Setze **`+ Lesezeichen`**, **`Pause` / `Fortsetzen`** oder **`Stopp`** direkt aus der dauerhaften Aufnahmebenachrichtigung, ohne die App zu wechseln.
- **Jetpack-Glance-Startbildschirm-Widget (`BriefBoardWidgetReceiver`)**: *Brief-Übersicht* zeigt aktuelle Tapes und offene Aufgaben auf einer Obsidian-Studio-Karte direkt auf dem Startbildschirm.
- **Statische App-Shortcuts (`shortcuts.xml`)**: Drücke lange auf das App-Symbol für *Neues privates Memo* oder *Sprachtresor fragen*.
- **Android-Audio-Share-Ziel (`ACTION_SEND` / `ACTION_VIEW`)**: Teile oder öffne `audio/*`-Dateien direkt aus Dateimanagern, Sprachmemos oder Messengern in TapeBrief zur Offline-Transkription und Brief-Erstellung.

---

## Aus dem Quellcode kompilieren

Erfordert **JDK 17** und **Android SDK Platform 35** (`minSdk = 26`, `targetSdk = 35`).

```bash
# 100 % Open-Source-FOSS-Debug-APK bauen (ohne Play Services / Firebase)
./gradlew assembleFossDebug

# Lokale JVM- & Robolectric/Compose-Unit-Tests für FOSS ausführen
./gradlew testFossDebugUnitTest

# Google-Play-Flavor-Debug-APK bauen (fällt ohne google-services.json automatisch auf Local Preview zurück)
./gradlew assemblePlayDebug
```

Um die vollständige Prüfung für statische Analyse, Formatierung und Tests auszuführen:

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest assembleFossDebug
```

---

## Lizenz

TapeBrief ist lizenziert unter der [Apache License, Version 2.0](../../LICENSE).
