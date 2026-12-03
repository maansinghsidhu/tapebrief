# TapeBrief: Voz para Texto Offline

> **Gravador de voz para texto offline à prova de falhas e estúdio local de resumos com IA — zero anúncios, zero limites de minutos, zero muro de login.**

> **Idiomas:** [English](../../README.md) | [Español](README.es.md) | **Português (Brasil)** | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-TapeBrief-E84A27?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.tapebrief)
[![F-Droid](https://img.shields.io/badge/F--Droid-TapeBrief-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.tapebrief/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-TapeBrief-7FB7A6?logo=android&logoColor=111317)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.tapebrief)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-FOSS%20APK-1D2128?logo=github&logoColor=white)](https://github.com/maansinghsidhu/tapebrief/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-D9B26F.svg)](../../LICENSE)

TapeBrief é um aplicativo Android nativo em Kotlin + Jetpack Compose projetado em torno de uma identidade visual de **Fita Analógica e Estúdio de Precisão** (`io.appfactory.tapebrief`). Feito para aulas, reuniões, entrevistas e notas noturnas tranquilas, ele captura áudio com confiabilidade por meio de um serviço em primeiro plano que grava no disco a cada 5 segundos, transcreve totalmente no dispositivo e transforma gravações longas em resumos estruturados sem envios para a nuvem ou assinaturas obrigatórias.

---

## Principais Recursos: Grátis vs. Pro

O TapeBrief oferece **gravação ilimitada e transcrição offline** no nível gratuito e inclui um seletor de prévia Pro em tempo de execução em **Configurações** para que cada recurso Pro possa ser testado antecipadamente sem barreiras de pagamento.

| Recurso | Nível Grátis | Nível Pro |
| :--- | :--- | :--- |
| **Gravador em segundo plano à prova de falhas** | ForegroundService (`microphone|dataSync`) com **salvamento em disco a cada 5 s**, forma de onda ao vivo e marcadores com horário | Incluído |
| **Modelos de voz no dispositivo** | Modelos offline **Vosk (Kaldi)** via Central de Modelos adaptada à RAM + motor opcional **whisper.cpp** | Incluído |
| **Reprodução e sincronização de transcrição** | Linhas de transcrição `[MM:SS]` com toque para buscar, cursor verde-fósforo, vibração tátil nos marcadores e pular silêncios | Incluído |
| **Busca no Cofre** | Busca instantânea Room **FTS** de texto completo com salto para o horário | **Perguntas e respostas no Cofre de Voz semântico local** com citações clicáveis `[MM:SS]` |
| **Exportações abertas** | Exportação em 1 toque como **Markdown (`.md`)**, **Legendas (`.srt`)**, **Texto (`.txt`)** ou **WAV (`.wav`)** | Incluído + **exportação `.ics` para agenda em 1 toque** para itens de ação |
| **Resumos com IA e ferramentas de estudo** | Bancada de demonstração integrada de aula e reunião na primeira abertura | **Resumos com IA no dispositivo**: resumos executivos, capítulos de aula, flashcards de definições e itens de ação com prazo |
| **Fila noturna** | Transcrição no dispositivo imediata ou manual | **Lote noturno apenas carregando** para gravações longas |

---

## Arquitetura Dual-Flavor e Serviços

O TapeBrief impõe separação estrita em tempo de compilação entre suas variantes de produto `foss` e `play`:

| Garantia | Variante `foss` (F-Droid / IzzyOnDroid / GitHub) | Variante `play` (Google Play) |
| :--- | :--- | :--- |
| **Acesso à Internet / Rede** | Captura de áudio e transcrição 100% offline; `INTERNET` é usada exclusivamente para downloads explícitos de modelos iniciados pelo usuário | Mesma captura/transcrição offline; rede opcional para downloads de modelos, Google Credential Manager e sincronização na nuvem |
| **Analíticas, anúncios e rastreadores** | Zero anúncios, zero analíticas, zero telemetria | Zero anúncios, zero SDKs de anúncios de terceiros |
| **Backend e tenant de autenticação** | Nenhum | Tenant isolado do Firebase Auth (`tapebrief-a4gqx`), banco Firestore dedicado (`tapebrief`) e Google Play Billing / Assinaturas |
| **Binários proprietários / GMS** | Zero Play Services, zero Firebase, zero SDKs proprietários | Google Credential Manager e Firebase Auth/Sync estritamente isolados em `src/play/` |
| **Compilações reproduzíveis** | `dependenciesInfo` excluído; apenas Maven Central e Google Maven | Plugin condicional `google-services` com fallback automático para Prévia Local quando não provisionado |

---

## Superpoderes Nativos do Android

- **Bloco de Configurações Rápidas (`InstantMemoTileService`)**: Adicione *Nota Privada Instantânea* à central de notificações para iniciar o gravador à prova de falhas em um toque, até na tela de bloqueio.
- **Ações na notificação de gravação contínua (`RecorderService`)**: Acione **`+ Marcador`**, **`Pausar` / `Retomar`** ou **`Parar`** diretamente na notificação persistente sem trocar de aplicativo.
- **Widget na tela inicial Jetpack Glance (`BriefBoardWidgetReceiver`)**: O *Painel de Resumos* exibe fitas recentes e ações pendentes em um card obsidiana de estúdio na sua tela inicial.
- **Atalhos estáticos do app (`shortcuts.xml`)**: Pressione e segure o ícone do app para *Nova nota privada* ou *Perguntar ao Cofre de Voz*.
- **Destino de compartilhamento do Android (`ACTION_SEND` / `ACTION_VIEW`)**: Compartilhe ou abra arquivos `audio/*` diretamente de gerenciadores de arquivos, notas de voz ou mensageiros no TapeBrief para transcrição e resumo offline.

---

## Compilar a partir do Código-Fonte

Requer **JDK 17** e **Android SDK Platform 35** (`minSdk = 26`, `targetSdk = 35`).

```bash
# Compilar APK de depuração FOSS 100% código aberto (zero Play Services / Firebase)
./gradlew assembleFossDebug

# Executar testes unitários JVM e Robolectric/Compose para FOSS
./gradlew testFossDebugUnitTest

# Compilar APK de depuração Google Play (usa Prévia Local automaticamente se faltar google-services.json)
./gradlew assemblePlayDebug
```

Para executar a verificação completa de análise estática, formatação e testes:

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest assembleFossDebug
```

---

## Licença

O TapeBrief é licenciado sob a [Licença Apache, Versão 2.0](../../LICENSE).
