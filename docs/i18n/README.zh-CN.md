# 磁带简报 (TapeBrief)：离线语音转文字

> **防崩溃离线语音转文字录音机与本地 AI 简报工作室 — 零广告、零时长上限、零登录墙。**

> **语言:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | **简体中文** | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-TapeBrief-E84A27?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.tapebrief)
[![F-Droid](https://img.shields.io/badge/F--Droid-TapeBrief-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.tapebrief/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-TapeBrief-7FB7A6?logo=android&logoColor=111317)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.tapebrief)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-FOSS%20APK-1D2128?logo=github&logoColor=white)](https://github.com/maansinghsidhu/tapebrief/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-D9B26F.svg)](../../LICENSE)

磁带简报（TapeBrief）是一款围绕**模拟磁带与精密工作室（Analog Tape & Precision Studio）**设计语言构建的原生 Kotlin + Jetpack Compose Android 应用（`io.appfactory.tapebrief`）。专为讲座、会议、访谈和深夜静谧备忘打造，它通过每 5 秒刷写磁盘一次的前台服务可靠采集音频，完全在设备端完成语音转写，并在无需云端上传或付费订阅的情况下将长篇录音提炼为结构化简报。

---

## 核心能力：Free 与 Pro 对比

磁带简报在免费版中提供**无限录音与离线转写**，并在**设置**中内置了运行时 Pro 预览切换器，无需付费墙即可提前体验全部 Pro 功能。

| 能力 | Free 免费版 | Pro 专业版 |
| :--- | :--- | :--- |
| **防崩溃后台录音机** | 支持 **5 秒磁盘落盘**、实时波形与时间戳书签的前台服务 (`microphone\|dataSync`) | 已包含 |
| **设备端语音模型** | 按内存分级的模型中心提供的 **Vosk (Kaldi)** 离线模型 + 可选 **whisper.cpp** 引擎 | 已包含 |
| **播放与文本同步** | 点击跳转的 `[MM:SS]` 转录行、磷光青播放头进度条、触感书签棘轮与跳过静音 | 已包含 |
| **语音库检索** | 支持时间戳跳转的即时 Room **FTS** 全文关键词搜索 | 基于可点击 `[MM:SS]` 音频引用的**本地语义语音库问答** |
| **开放导出** | 一键导出为 **Markdown (`.md`)**、**字幕 (`.srt`)**、**纯文本 (`.txt`)** 或 **WAV (`.wav`)** | 已包含 + 行动项**一键 `.ics` 日历导出** |
| **AI 简报与学习工具** | 首次启动内置演示讲座与会议基准 | **设备端 AI 简报**：执行摘要、讲座章节、关键定义抽认卡与带截止日期的行动项 |
| **夜间队列** | 即时或手动设备端转写 | 面向长录音的**仅限夜间充电批处理** |

---

## 双风味架构与服务

磁带简报在 `foss` 与 `play` 两个产品风味之间实施严格的编译期隔离：

| 保障项 | `foss` 风味 (F-Droid / IzzyOnDroid / GitHub) | `play` 风味 (Google Play) |
| :--- | :--- | :--- |
| **网络 / 联网访问** | 音频采集与转写 100% 离线；`INTERNET` 权限仅用于用户主动发起的语音模型下载 | 同样的离线音频与转写；仅在下载模型、Google 凭据管理器及云端同步时按需联网 |
| **统计分析、广告与跟踪器** | 零广告、零统计分析、零遥测 | 零广告、零第三方广告 SDK |
| **后端与身份验证租户** | 无 | 隔离的 Firebase Auth 租户 (`tapebrief-a4gqx`)、命名 Firestore 数据库 (`tapebrief`) 与 Google Play 计费 / 订阅 |
| **专有二进制文件 / GMS** | 零 Play 服务、零 Firebase、零专有 SDK | Google 凭据管理器与 Firebase Auth/Sync 严格隔离在 `src/play/` 下 |
| **可重现构建** | 排除 `dependenciesInfo`；仅使用 Maven Central 与 Google Maven | 条件启用 `google-services` 插件，未配置时自动回退至本地预览 |

---

## 原生 Android 增强特性

- **快捷设置磁贴 (`InstantMemoTileService`)**：将*即时私密备忘*添加到通知栏快捷开关，即使在锁屏状态下也能一键启动防崩溃录音机。
- **常驻录音通知操作 (`RecorderService`)**：无需切换应用，直接从常驻录音通知栏执行 **`+ 书签`**、**`暂停` / `继续`** 或 **`停止`** 操作。
- **Jetpack Glance 主屏幕微件 (`BriefBoardWidgetReceiver`)**：*简报板* 在主屏幕的黑曜石工作室卡片中展示近期磁带与待办行动项。
- **静态应用快捷方式 (`shortcuts.xml`)**：长按桌面图标即可直达*新建私密备忘*或*向语音库提问*。
- **Android 音频分享目标 (`ACTION_SEND` / `ACTION_VIEW`)**：从文件管理、语音备忘或聊天应用中直接将 `audio/*` 文件分享或打开至磁带简报进行离线转写与简报生成。

---

## 从源码构建

需要 **JDK 17** 和 **Android SDK Platform 35** (`minSdk = 26`, `targetSdk = 35`)。

```bash
# 构建 100% 开源 FOSS 调试版 APK（零 Play 服务 / Firebase）
./gradlew assembleFossDebug

# 运行 FOSS 本地 JVM 与 Robolectric/Compose 单元测试
./gradlew testFossDebugUnitTest

# 构建 Google Play 风味调试版 APK（若缺少 google-services.json 将自动回退至本地预览）
./gradlew assemblePlayDebug
```

运行完整的静态分析、代码格式化与测试质量门禁：

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest assembleFossDebug
```

---

## 开源许可

磁带简报基于 [Apache License, Version 2.0](../../LICENSE) 授权开源。