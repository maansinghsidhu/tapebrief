# TapeBrief — Politique de confidentialité

**Dernière mise à jour :** 2026-12-02 · **ID du paquet :** `io.appfactory.tapebrief`

> **Langues :** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | **Français** | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Capture audio et transcription sur l'appareil
Tout enregistrement micro, écriture disque PCM anti-crash toutes les 5 secondes, analyse de forme d'onde et transcription vocale via Vosk (Kaldi) ou en option `whisper.cpp` s'exécutent **100 % en local sur votre appareil**. TapeBrief n'envoie jamais d'enregistrements audio bruts.

## 2. Zéro publicité et zéro traceur
TapeBrief ne contient **aucun SDK publicitaire**, **aucune analytique comportementale** et **aucune bibliothèque de suivi tierce**.

## 3. Mode hors ligne open source (Variante `foss`)
La version open source `foss` (distribuée sur F-Droid, IzzyOnDroid et GitHub Releases) ne contient aucun service Google Play, aucun SDK Firebase et aucun compte utilisateur. L'accès réseau (`INTERNET`) est utilisé uniquement lorsque vous choisissez explicitement de télécharger un modèle vocal hors ligne dans le Centre des modèles.

## 4. Synchronisation cloud optionnelle et Gemini BYOK (Variante `play`)
La connexion à un compte est strictement facultative. Si vous choisissez de vous connecter avec Google ou par e-mail dans la version Google Play, seuls le texte de vos transcriptions, vos signets et vos synthèses IA sont sauvegardés dans votre espace cloud TapeBrief isolé (base Firestore `tapebrief`) lorsque vous appuyez sur **Synchroniser**. Les fichiers audio bruts restent strictement sur votre appareil. Si vous activez l'affinage facultatif des synthèses BYOK Gemini avec votre propre clé API, des extraits de transcription sont envoyés directement à l'API Gemini.

## 5. Contrôle du stockage local et portabilité des données
Vous gardez un contrôle total sur vos données à tout moment :
- Exportez transcriptions, signets et synthèses en **Markdown (`.md`)**, **Sous-titres (`.srt`)**, **Texte brut (`.txt`)**, **WAV (`.wav`)**, **Événements calendrier (`.ics`)** ou **Sauvegardes JSON Studio (`.json`)** portables.
- Effacez les fichiers temporaires d'export et d'import en un geste depuis les **Paramètres**.
- Supprimez définitivement votre compte cloud et vos sauvegardes synchronisées directement dans les **Paramètres** sans toucher aux enregistrements locaux de l'appareil.

## 6. Avis de consentement d'enregistrement
Vous êtes responsable du respect des lois locales applicables en matière de consentement et de confidentialité lors de l'enregistrement de cours, de réunions ou de conversations.
