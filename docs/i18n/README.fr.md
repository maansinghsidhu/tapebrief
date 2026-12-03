# TapeBrief : Voix vers Texte Hors Ligne

> **Enregistreur vocal hors ligne anti-crash et studio local de synthèses IA — zéro pub, zéro quota de minutes, zéro mur de connexion.**

> **Langues :** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | **Français** | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-TapeBrief-E84A27?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.tapebrief)
[![F-Droid](https://img.shields.io/badge/F--Droid-TapeBrief-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.tapebrief/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-TapeBrief-7FB7A6?logo=android&logoColor=111317)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.tapebrief)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-FOSS%20APK-1D2128?logo=github&logoColor=white)](https://github.com/maansinghsidhu/tapebrief/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-D9B26F.svg)](../../LICENSE)

TapeBrief est une application Android native en Kotlin + Jetpack Compose conçue autour d'une identité visuelle **Bande Analogique & Studio de Précision** (`io.appfactory.tapebrief`). Pensée pour les cours, réunions, entretiens et mémos nocturnes au calme, elle capture l'audio de manière fiable via un service au premier plan écrivant sur disque toutes les 5 secondes, transcrit entièrement sur l'appareil et distille de longs enregistrements en synthèses structurées sans envoi dans le cloud ni abonnement obligatoire.

---

## Capacités clés : Gratuit vs Pro

TapeBrief offre **l'enregistrement illimité et la transcription hors ligne** dans le niveau gratuit et intègre un sélecteur d'aperçu Pro dans les **Paramètres** afin que chaque fonction Pro puisse être testée librement sans barrière de paiement.

| Capacité | Niveau Gratuit | Niveau Pro |
| :--- | :--- | :--- |
| **Enregistreur en arrière-plan anti-crash** | ForegroundService (`microphone|dataSync`) avec **écriture disque toutes les 5 s**, forme d'onde en direct et signets horodatés | Inclus |
| **Modèles vocaux sur l'appareil** | Modèles hors ligne **Vosk (Kaldi)** via un Centre des modèles adapté à la RAM + moteur optionnel **whisper.cpp** | Inclus |
| **Lecture et synchronisation de transcription** | Lignes de transcription `[MM:SS]` cliquables pour aller au repère, tête de lecture sarcelle phosphore, crans haptiques et saut des silences | Inclus |
| **Recherche dans le Coffre** | Recherche plein texte Room **FTS** instantanée avec saut temporel | **Coffre vocal sémantique local Q&R** avec citations audio cliquables `[MM:SS]` |
| **Exports ouverts** | Export en 1 geste en **Markdown (`.md`)**, **Sous-titres (`.srt`)**, **Texte (`.txt`)** ou **WAV (`.wav`)** | Inclus + **export calendrier `.ics` en 1 geste** pour les actions à mener |
| **Synthèses IA et outils d'étude** | Banc de démo cours et réunion intégré au premier lancement | **Synthèses IA sur l'appareil** : synthèses exécutives, chapitres de cours, fiches de définitions clés et actions datées |
| **File de nuit** | Transcription sur l'appareil immédiate ou manuelle | **Traitement par lots de nuit sur secteur uniquement** pour les longs enregistrements |

---

## Architecture Dual-Flavor et Services

TapeBrief impose une séparation stricte à la compilation entre ses variantes de produit `foss` et `play` :

| Garantie | Variante `foss` (F-Droid / IzzyOnDroid / GitHub) | Variante `play` (Google Play) |
| :--- | :--- | :--- |
| **Accès Internet / Réseau** | Capture audio et transcription 100 % hors ligne ; `INTERNET` sert uniquement au téléchargement explicite de modèles lancé par l'utilisateur | Même capture/transcription hors ligne ; réseau optionnel pour le téléchargement de modèles, Google Credential Manager et la synchronisation cloud |
| **Analytique, pubs et traceurs** | Zéro pub, zéro analytique, zéro télémétrie | Zéro pub, zéro SDK publicitaire tiers |
| **Backend et tenant d'authentification** | Aucun | Tenant Firebase Auth isolé (`tapebrief-a4gqx`), base Firestore dédiée (`tapebrief`) et Google Play Billing / Abonnements |
| **Binaires propriétaires / GMS** | Zéro Play Services, zéro Firebase, zéro SDK propriétaire | Google Credential Manager et Firebase Auth/Sync strictement isolés sous `src/play/` |
| **Compilations reproductibles** | `dependenciesInfo` exclu ; Maven Central et Google Maven uniquement | Plugin conditionnel `google-services` avec bascule automatique sur l'Aperçu local si non provisionné |

---

## Atouts natifs Android

- **Tuile Réglages rapides (`InstantMemoTileService`)** : Ajoutez *Mémo privé instantané* au volet de notifications pour lancer l'enregistreur anti-crash d'un geste, même depuis l'écran verrouillé.
- **Actions dans la notification d'enregistrement (`RecorderService`)** : Ajoutez **`+ Signet`**, **`Pause` / `Reprendre`** ou **`Arrêter`** directement depuis la notification persistante sans changer d'application.
- **Widget d'écran d'accueil Jetpack Glance (`BriefBoardWidgetReceiver`)** : Le *Tableau des synthèses* affiche bandes récentes et actions en attente dans une carte studio obsidienne sur votre écran d'accueil.
- **Raccourcis statiques (`shortcuts.xml`)** : Appuyez longuement sur l'icône du lanceur pour *Nouveau mémo privé* ou *Interroger le Coffre vocal*.
- **Cible de partage Android (`ACTION_SEND` / `ACTION_VIEW`)** : Partagez ou ouvrez des fichiers `audio/*` directement depuis des fichiers, mémos vocaux ou messageries dans TapeBrief pour les transcrire et synthétiser hors ligne.

---

## Compiler depuis les sources

Nécessite **JDK 17** et **Android SDK Platform 35** (`minSdk = 26`, `targetSdk = 35`).

```bash
# Compiler l'APK de débogage FOSS 100 % open source (zéro Play Services / Firebase)
./gradlew assembleFossDebug

# Lancer les tests unitaires JVM et Robolectric/Compose pour FOSS
./gradlew testFossDebugUnitTest

# Compiler l'APK de débogage Google Play (bascule automatiquement en Aperçu local si google-services.json est absent)
./gradlew assemblePlayDebug
```

Pour exécuter le contrôle complet d'analyse statique, de formatage et de tests :

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest assembleFossDebug
```

---

## Licence

TapeBrief est distribué sous licence [Apache License, Version 2.0](../../LICENSE).
