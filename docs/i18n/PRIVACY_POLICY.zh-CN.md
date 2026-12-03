# 磁带简报 (TapeBrief) — 隐私政策

**最后更新：** 2026-12-02 · **应用包名：** `io.appfactory.tapebrief`

> **语言:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | **简体中文** | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. 设备端音频采集与转写
所有麦克风录音、每 5 秒防崩溃 PCM 磁盘写入、波形分析以及 Vosk (Kaldi) 或可选的 `whisper.cpp` 语音转写均**100% 在您的设备本地运行**。磁带简报绝不上传原始音频录音。

## 2. 零广告与零跟踪器
磁带简报不包含**任何广告 SDK**、**任何行为分析**，也不包含**任何第三方跟踪库**。

## 3. 开源离线模式（`foss` 风味）
开源 `foss` 构建版本（通过 F-Droid、IzzyOnDroid 和 GitHub Releases 分发）包含零 Google Play 服务、零 Firebase SDK 和零用户账号系统。仅当您在模型中心明确选择下载离线语音模型时才会使用网络访问权限（`INTERNET`）。

## 4. 可选云端同步与 BYOK Gemini（`play` 风味）
账号登录完全可选。如果您选择在 Google Play 版本中使用 Google 或邮箱登录，只有当您点击**立即同步**时，您的转录文本、书签和 AI 简报才会备份到隔离的 TapeBrief 云端工作区（`tapebrief` Firestore 数据库）。原始音频文件始终严格保存在您的设备上。如果您使用自己的 API 密钥启用了可选的 BYOK Gemini 简报润色，转录文本摘录将直接发送至 Gemini API。

## 5. 本地存储控制与数据可移植性
您始终对自己的数据拥有完全控制权：
- 可将转录文本、书签和简报导出为 **Markdown (`.md`)**、**字幕 (`.srt`)**、**纯文本 (`.txt`)**、**WAV (`.wav`)**、**日历事件 (`.ics`)** 或可移植的 **JSON 工作室备份 (`.json`)**。
- 在**设置**中一键清除临时导出和导入草稿文件。
- 直接在**设置**内永久删除您的云端账号和已同步备份，而不会触碰设备本地录音。

## 6. 录音知情同意须知
在录制讲座、会议或对话时，您有责任遵守当地适用的录音知情同意及隐私法律法规。