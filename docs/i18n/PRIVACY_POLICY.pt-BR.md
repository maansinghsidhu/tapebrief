# TapeBrief — Política de Privacidade

**Última atualização:** 2026-12-02 · **ID do pacote:** `io.appfactory.tapebrief`

> **Idiomas:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | **Português (Brasil)** | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Captura de Áudio e Transcrição no Dispositivo
Toda gravação pelo microfone, gravações em disco PCM a cada 5 segundos à prova de falhas, análise de forma de onda e transcrição de fala via Vosk (Kaldi) ou opcionalmente `whisper.cpp` rodam **100% localmente no seu dispositivo**. O TapeBrief nunca envia gravações de áudio brutas.

## 2. Zero Anúncios e Zero Rastreadores
O TapeBrief não contém **nenhum SDK de publicidade**, **nenhuma analítica comportamental** e **nenhuma biblioteca de rastreamento de terceiros**.

## 3. Modo Offline de Código Aberto (Variante `foss`)
A compilação de código aberto `foss` (distribuída no F-Droid, IzzyOnDroid e GitHub Releases) contém zero Google Play Services, zero SDKs do Firebase e zero contas de usuário. O acesso à rede (`INTERNET`) é usado exclusivamente quando você escolhe baixar um modelo de voz offline na Central de Modelos.

## 4. Sincronização Opcional na Nuvem e Gemini BYOK (Variante `play`)
O login é estritamente opcional. Se você optar por entrar com Google ou E-mail na versão do Google Play, apenas o texto das suas transcrições, marcadores e resumos com IA serão salvos no seu espaço isolado do TapeBrief na nuvem (banco de dados Firestore `tapebrief`) quando você tocar em **Sincronizar agora**. Os arquivos de áudio brutos permanecem estritamente no seu aparelho. Se você ativar o refinamento opcional de resumos via Gemini BYOK com sua própria chave de API, trechos das transcrições são enviados diretamente à API do Gemini.

## 5. Controle de Armazenamento Local e Portabilidade de Dados
Você mantém controle total sobre seus dados em todos os momentos:
- Exporte transcrições, marcadores e resumos como **Markdown (`.md`)**, **Legendas (`.srt`)**, **Texto simples (`.txt`)**, **WAV (`.wav`)**, **Eventos de agenda (`.ics`)** ou **Backups JSON do Estúdio (`.json`)** portáteis.
- Limpe arquivos temporários de exportação e importação em um toque nas **Configurações**.
- Exclua permanentemente sua conta na nuvem e backups sincronizados diretamente nas **Configurações** sem tocar nas gravações locais do aparelho.

## 6. Aviso de Consentimento de Gravação
Você é responsável por cumprir as leis locais aplicáveis de consentimento e privacidade ao gravar aulas, reuniões ou conversas.
