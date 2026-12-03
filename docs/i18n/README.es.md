# TapeBrief: Texto de Voz Sin Conexión

> **Grabadora de voz a texto sin conexión a prueba de fallos y estudio local de resúmenes IA — cero anuncios, cero límites de minutos, cero muro de inicio de sesión.**

> **Idiomas:** [English](../../README.md) | **Español** | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-TapeBrief-E84A27?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.tapebrief)
[![F-Droid](https://img.shields.io/badge/F--Droid-TapeBrief-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.tapebrief/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-TapeBrief-7FB7A6?logo=android&logoColor=111317)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.tapebrief)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-FOSS%20APK-1D2128?logo=github&logoColor=white)](https://github.com/maansinghsidhu/tapebrief/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-D9B26F.svg)](../../LICENSE)

TapeBrief es una app Android nativa en Kotlin + Jetpack Compose diseñada en torno a una identidad visual de **Cinta Analógica y Estudio de Precisión** (`io.appfactory.tapebrief`). Pensada para clases, reuniones, entrevistas y notas nocturnas tranquilas, captura audio de forma fiable mediante un servicio en primer plano que guarda en disco cada 5 segundos, transcribe completamente en el dispositivo y destila grabaciones largas en resúmenes estructurados sin subidas a la nube ni suscripciones obligatorias.

---

## Capacidades principales: Gratis vs. Pro

TapeBrief ofrece **grabación ilimitada y transcripción sin conexión** en el nivel gratuito e incluye un selector de vista previa Pro en tiempo de ejecución dentro de **Ajustes** para probar cada función Pro de antemano sin muros de pago.

| Capacidad | Nivel Gratis | Nivel Pro |
| :--- | :--- | :--- |
| **Grabadora en segundo plano a prueba de fallos** | ForegroundService (`microphone|dataSync`) con **guardado en disco cada 5 s**, forma de onda en vivo y marcadores con marca de tiempo | Incluido |
| **Modelos de voz en el dispositivo** | Modelos sin conexión **Vosk (Kaldi)** mediante Centro de Modelos adaptado a la RAM + motor opcional **whisper.cpp** | Incluido |
| **Reproducción y sincronización de transcripción** | Filas de transcripción `[MM:SS]` con toque para buscar, cabezal verde fósforo, pulsos hápticos en marcadores y salto de silencios | Incluido |
| **Búsqueda en la Bóveda** | Búsqueda instantánea Room **FTS** de texto completo con salto a marca de tiempo | **Preguntas y respuestas en Bóveda de voz semántica local** con citas clicables `[MM:SS]` |
| **Exportaciones abiertas** | Exportación en 1 toque como **Markdown (`.md`)**, **Subtítulos (`.srt`)**, **Texto (`.txt`)** o **WAV (`.wav`)** | Incluido + **exportación `.ics` al calendario en 1 toque** para tareas pendientes |
| **Resúmenes IA y herramientas de estudio** | Banco de demostración integrado de clase y reunión al abrir por primera vez | **Resúmenes IA en el dispositivo**: resúmenes ejecutivos, capítulos de clase, tarjetas de definiciones y tareas con fecha |
| **Cola nocturna** | Transcripción en el dispositivo inmediata o manual | **Lotes nocturnos solo al cargar** para grabaciones largas |

---

## Arquitectura dual-flavor y servicios

TapeBrief aplica una separación estricta en tiempo de compilación entre sus variantes de producto `foss` y `play`:

| Garantía | Variante `foss` (F-Droid / IzzyOnDroid / GitHub) | Variante `play` (Google Play) |
| :--- | :--- | :--- |
| **Acceso a Internet / Red** | La captura de audio y la transcripción son 100 % sin conexión; `INTERNET` se usa únicamente para descargas explícitas de modelos iniciadas por el usuario | Misma captura/transcripción sin conexión; red opcional para descarga de modelos, Google Credential Manager y sincronización en la nube |
| **Analíticas, anuncios y rastreadores** | Cero anuncios, cero analíticas, cero telemetría | Cero anuncios, cero SDK publicitarios de terceros |
| **Backend y tenant de autenticación** | Ninguno | Tenant aislado de Firebase Auth (`tapebrief-a4gqx`), base Firestore dedicada (`tapebrief`) y Google Play Billing / Suscripciones |
| **Binarios propietarios / GMS** | Cero Play Services, cero Firebase, cero SDK propietarios | Google Credential Manager y Firebase Auth/Sync estrictamente aislados bajo `src/play/` |
| **Compilaciones reproducibles** | `dependenciesInfo` excluido; solo Maven Central y Google Maven | Plugin condicional `google-services` con respaldo automático a Vista previa local cuando no está configurado |

---

## Superpoderes nativos de Android

- **Mosaico de Ajustes Rápidos (`InstantMemoTileService`)**: Añade *Nota privada al instante* a tu panel de notificaciones para iniciar la grabadora a prueba de fallos en un toque, incluso desde la pantalla de bloqueo.
- **Acciones en la notificación de grabación activa (`RecorderService`)**: Añade **`+ Marcador`**, **`Pausar` / `Reanudar`** o **`Detener`** directamente desde la notificación persistente sin cambiar de aplicación.
- **Widget de pantalla de inicio Jetpack Glance (`BriefBoardWidgetReceiver`)**: *Tablero de resúmenes* muestra cintas recientes y tareas pendientes en una tarjeta de estudio obsidiana en tu pantalla de inicio.
- **Accesos directos estáticos (`shortcuts.xml`)**: Mantén pulsado el icono del lanzador para *Nueva nota privada* o *Preguntar a la Bóveda de voz*.
- **Destino de compartir de Android (`ACTION_SEND` / `ACTION_VIEW`)**: Comparte o abre archivos `audio/*` directamente desde archivos, notas de voz o apps de mensajería hacia TapeBrief para transcribir y resumir sin conexión.

---

## Compilar desde el código fuente

Requiere **JDK 17** y **Android SDK Platform 35** (`minSdk = 26`, `targetSdk = 35`).

```bash
# Compilar APK de depuración FOSS 100 % código abierto (cero Play Services / Firebase)
./gradlew assembleFossDebug

# Ejecutar pruebas unitarias JVM y Robolectric/Compose para FOSS
./gradlew testFossDebugUnitTest

# Compilar APK de depuración Google Play (usa Vista previa local automáticamente si falta google-services.json)
./gradlew assemblePlayDebug
```

Para ejecutar la puerta completa de análisis estático, formato y pruebas:

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest assembleFossDebug
```

---

## Licencia

TapeBrief está licenciado bajo la [Licencia Apache, Versión 2.0](../../LICENSE).
