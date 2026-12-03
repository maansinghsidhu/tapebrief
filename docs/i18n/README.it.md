# TapeBrief: Offline Voice Text

> **Registratore vocale offline anti-crash e studio locale di brief IA — zero pubblicità, zero limiti di minuti, nessun accesso obbligatorio.**

> **Lingue:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | **Italiano** | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-TapeBrief-E84A27?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.tapebrief)
[![F-Droid](https://img.shields.io/badge/F--Droid-TapeBrief-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.tapebrief/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-TapeBrief-7FB7A6?logo=android&logoColor=111317)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.tapebrief)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-FOSS%20APK-1D2128?logo=github&logoColor=white)](https://github.com/maansinghsidhu/tapebrief/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-D9B26F.svg)](../../LICENSE)

TapeBrief è un'app Android nativa in Kotlin + Jetpack Compose progettata intorno all'identità visiva **Nastro Analogico e Studio di Precisione** (`io.appfactory.tapebrief`). Pensata per lezioni, riunioni, interviste e memo notturni, registra l'audio in modo affidabile tramite un servizio in primo piano che salva su disco ogni 5 secondi, trascrive interamente sul dispositivo e distilla lunghe registrazioni in brief strutturati senza caricamenti cloud o abbonamenti obbligatori.

---

## Funzionalità principali: Free vs. Pro

TapeBrief offre **registrazione e trascrizione offline illimitate** nel livello gratuito e include un selettore di anteprima Pro in tempo reale nelle **Impostazioni**, così puoi provare ogni funzionalità Pro senza barriere di pagamento.

| Funzionalità | Livello Free | Livello Pro |
| :--- | :--- | :--- |
| **Registratore in background anti-crash** | ForegroundService (`microphone\|dataSync`) con **salvataggio su disco ogni 5s**, forma d'onda live e segnalibri con timestamp | Incluso |
| **Modelli vocali sul dispositivo** | Modelli offline **Vosk (Kaldi)** tramite Hub modelli per fasce di RAM + modulo opzionale **whisper.cpp** | Incluso |
| **Riproduzione e sincronia trascrizione** | Righe di trascrizione `[MM:SS]` tocca-per-cercare, cursore verde acqua fosforo, scatti aptici sui segnalibri e salto silenzi | Incluso |
| **Ricerca nell'archivio** | Ricerca full-text istantanea Room **FTS** con salto al timestamp | **Q&A Archivio vocale semantico locale** basato su citazioni audio cliccabili `[MM:SS]` |
| **Esportazioni aperte** | Esportazione con 1 tocco in **Markdown (`.md`)**, **Sottotitoli (`.srt`)**, **Testo (`.txt`)** o **WAV (`.wav`)** | Incluso + **esportazione calendario `.ics` con 1 tocco** per le attività |
| **Brief IA e strumenti di studio** | Banco demo integrato per lezioni e riunioni al primo avvio | **Brief IA sul dispositivo**: riassunti esecutivi, capitoli della lezione, flashcard di definizioni e attività con scadenza |
| **Coda notturna** | Trascrizione sul dispositivo immediata o manuale | **Batch notturno solo in carica** per registrazioni lunghe |

---

## Architettura Dual-Flavor e servizi

TapeBrief applica una rigorosa separazione a tempo di compilazione tra i product flavor `foss` e `play`:

| Garanzia | Flavor `foss` (F-Droid / IzzyOnDroid / GitHub) | Flavor `play` (Google Play) |
| :--- | :--- | :--- |
| **Accesso Internet / Rete** | Acquisizione audio e trascrizione al 100% offline; `INTERNET` è usato esclusivamente per download espliciti di modelli vocali avviati dall'utente | Stessa acquisizione/trascrizione offline; rete facoltativa per download modelli, Google Credential Manager e sincronizzazione cloud |
| **Analisi, pubblicità e tracker** | Zero pubblicità, zero analisi, zero telemetria | Zero pubblicità, zero SDK pubblicitari di terze parti |
| **Backend e tenant Auth** | Nessuno | Tenant Firebase Auth isolato (`tapebrief-a4gqx`), database Firestore dedicato (`tapebrief`) e Google Play Billing / Abbonamenti |
| **Binari proprietari / GMS** | Zero Play Services, zero Firebase, zero SDK proprietari | Google Credential Manager e Firebase Auth/Sync rigorosamente isolati sotto `src/play/` |
| **Build riproducibili** | `dependenciesInfo` escluso; solo Maven Central e Google Maven | Plugin `google-services` condizionale con fallback automatico su Anteprima locale se non configurato |

---

## Superpoteri nativi Android

- **Riquadro Impostazioni rapide (`InstantMemoTileService`)**: Aggiungi *Memo privato istantaneo* al pannello delle notifiche per avviare il registratore anti-crash con un tocco, anche dalla schermata di blocco.
- **Azioni nella notifica di registrazione attiva (`RecorderService`)**: Inserisci **`+ Segnalibro`**, **`Pausa` / `Riprendi`** o **`Ferma`** direttamente dalla notifica persistente senza cambiare app.
- **Widget Home Jetpack Glance (`BriefBoardWidgetReceiver`)**: *Bacheca Brief* mostra i nastri recenti e le attività in sospeso in una scheda studio ossidiana sulla schermata Home.
- **Scorciatoie app statiche (`shortcuts.xml`)**: Tieni premuta l'icona del launcher per *Nuovo memo privato* o *Chiedi all'Archivio vocale*.
- **Destinazione condivisione audio Android (`ACTION_SEND` / `ACTION_VIEW`)**: Condividi o apri file `audio/*` direttamente da file manager, note vocali o app di messaggistica in TapeBrief per trascrizione e brief offline.

---

## Compilazione dal codice sorgente

Richiede **JDK 17** e **Android SDK Platform 35** (`minSdk = 26`, `targetSdk = 35`).

```bash
# Compila l'APK debug FOSS 100% open source (zero Play Services / Firebase)
./gradlew assembleFossDebug

# Esegui i test unitari locali JVM e Robolectric/Compose per FOSS
./gradlew testFossDebugUnitTest

# Compila l'APK debug Google Play (ricorre automaticamente ad Anteprima locale se manca google-services.json)
./gradlew assemblePlayDebug
```

Per eseguire il controllo completo di analisi statica, formattazione e test:

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest assembleFossDebug
```

---

## Licenza

TapeBrief è distribuito sotto licenza [Apache License, Version 2.0](../../LICENSE).
