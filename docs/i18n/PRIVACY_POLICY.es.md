# TapeBrief — Política de Privacidad

**Última actualización:** 2026-12-02 · **ID de paquete:** `io.appfactory.tapebrief`

> **Idiomas:** [English](../../PRIVACY_POLICY.md) | **Español** | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Captura de audio y transcripción en el dispositivo
Toda grabación por micrófono, guardado en disco PCM cada 5 segundos a prueba de fallos, análisis de forma de onda y transcripción de voz mediante Vosk (Kaldi) u opcionalmente `whisper.cpp` se ejecutan **100 % de forma local en tu dispositivo**. TapeBrief nunca sube grabaciones de audio sin procesar.

## 2. Cero anuncios y cero rastreadores
TapeBrief no contiene **ningún SDK publicitario**, **ninguna analítica de comportamiento** ni **ninguna biblioteca de rastreo de terceros**.

## 3. Modo sin conexión de código abierto (Variante `foss`)
La compilación de código abierto `foss` (distribuida en F-Droid, IzzyOnDroid y GitHub Releases) no contiene Google Play Services, SDK de Firebase ni cuentas de usuario. El acceso a la red (`INTERNET`) se utiliza únicamente cuando eliges explícitamente descargar un modelo de voz sin conexión en el Centro de Modelos.

## 4. Sincronización en la nube opcional y Gemini BYOK (Variante `play`)
El inicio de sesión es estrictamente opcional. Si eliges iniciar sesión con Google o Correo en la versión de Google Play, solo se respaldan el texto de tus transcripciones, marcadores y resúmenes IA en tu espacio aislado de TapeBrief en la nube (base de datos Firestore `tapebrief`) cuando tocas **Sincronizar ahora**. Los archivos de audio sin procesar permanecen estrictamente en tu dispositivo. Si activas el refinamiento opcional de resúmenes BYOK con Gemini usando tu propia clave API, los extractos de transcripción se envían directamente a la API de Gemini.

## 5. Control del almacenamiento local y portabilidad de datos
Mantienes el control total de tus datos en todo momento:
- Exporta transcripciones, marcadores y resúmenes como **Markdown (`.md`)**, **Subtítulos (`.srt`)**, **Texto plano (`.txt`)**, **WAV (`.wav`)**, **Eventos de calendario (`.ics`)** o **Respaldos JSON del estudio (`.json`)** portátiles.
- Borra los archivos temporales de exportación e importación en un toque desde **Ajustes**.
- Elimina permanentemente tu cuenta en la nube y respaldos sincronizados directamente dentro de **Ajustes** sin tocar las grabaciones locales del dispositivo.

## 6. Aviso de consentimiento de grabación
Eres responsable de cumplir con las leyes locales vigentes sobre consentimiento y privacidad al grabar clases, reuniones o conversaciones.
