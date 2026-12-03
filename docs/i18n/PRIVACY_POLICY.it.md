# TapeBrief — Informativa sulla privacy

**Ultimo aggiornamento:** 2026-12-02 · **ID pacchetto:** `io.appfactory.tapebrief`

> **Lingue:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | **Italiano** | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Acquisizione audio e trascrizione sul dispositivo
Tutta la registrazione dal microfono, i salvataggi PCM su disco ogni 5 secondi sicuri dai crash, l'analisi della forma d'onda e la trascrizione vocale con Vosk (Kaldi) o con il modulo opzionale `whisper.cpp` vengono eseguiti **al 100% in locale sul tuo dispositivo**. TapeBrief non carica mai le registrazioni audio grezze.

## 2. Zero pubblicità e zero tracker
TapeBrief non contiene **alcun SDK pubblicitario**, **alcuna analisi comportamentale** e **alcuna libreria di tracciamento di terze parti**.

## 3. Modalità offline open source (Flavor `foss`)
La build open source `foss` (distribuita su F-Droid, IzzyOnDroid e GitHub Releases) non contiene Google Play Services, SDK Firebase né account utente. L'accesso alla rete (`INTERNET`) viene utilizzato esclusivamente quando scegli esplicitamente di scaricare un modello vocale offline nell'Hub modelli.

## 4. Sincronizzazione cloud opzionale e Gemini BYOK (Flavor `play`)
L'accesso all'account è strettamente facoltativo. Se scegli di accedere con Google o e-mail nella versione Google Play, solo il testo delle trascrizioni, i segnalibri e i brief IA vengono salvati nel tuo spazio cloud isolato di TapeBrief (database Firestore `tapebrief`) quando tocchi **Sincronizza ora**. I file audio grezzi restano rigorosamente sul tuo dispositivo. Se attivi il perfezionamento opzionale dei brief con Gemini BYOK usando la tua chiave API, gli estratti della trascrizione vengono inviati direttamente all'API Gemini.

## 5. Controllo dell'archiviazione locale e portabilità dei dati
Mantieni il controllo completo sui tuoi dati in ogni momento:
- Esporta trascrizioni, segnalibri e brief come **Markdown (`.md`)**, **Sottotitoli (`.srt`)**, **Testo semplice (`.txt`)**, **WAV (`.wav`)**, **Eventi calendario (`.ics`)** o **Backup JSON Studio portabili (`.json`)**.
- Svuota i file temporanei di esportazione e importazione con un tocco dalle **Impostazioni**.
- Elimina definitivamente il tuo account cloud e i backup sincronizzati direttamente dalle **Impostazioni** senza toccare le registrazioni locali sul dispositivo.

## 6. Avviso sul consenso alla registrazione
Sei responsabile del rispetto delle leggi locali applicabili in materia di consenso e privacy quando registri lezioni, riunioni o conversazioni.
