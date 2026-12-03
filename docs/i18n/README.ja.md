# テープブリーフ (TapeBrief): オフライン音声文字起こし

> **クラッシュ耐性のあるオフライン音声文字起こしレコーダー＆ローカルAIブリーフスタジオ — 広告なし、時間制限なし、ログイン強制なし。**

> **言語:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | **日本語** | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-TapeBrief-E84A27?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.tapebrief)
[![F-Droid](https://img.shields.io/badge/F--Droid-TapeBrief-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.tapebrief/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-TapeBrief-7FB7A6?logo=android&logoColor=111317)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.tapebrief)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-FOSS%20APK-1D2128?logo=github&logoColor=white)](https://github.com/maansinghsidhu/tapebrief/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-D9B26F.svg)](../../LICENSE)

テープブリーフ（TapeBrief）は、**アナログテープ＆精密スタジオ（Analog Tape & Precision Studio）**のデザインアイデンティティを軸に設計された、ネイティブ Kotlin + Jetpack Compose の Android アプリ（`io.appfactory.tapebrief`）です。講義、会議、インタビュー、静かな深夜のメモ向けに開発されており、5秒ごとにディスクへ書き出すフォアグラウンドサービスで確実に音声を収録し、端末内で完全に文字起こしを行い、クラウドアップロードやサブスクリプション強制なしで長時間の録音を構造化ブリーフへ整理します。

---

## 主な機能：Free vs. Pro

テープブリーフは無料ティアで**無制限の録音とオフライン文字起こし**を提供し、さらに**設定**内に実行時切り替え可能な Pro プレビューを搭載しているため、課金壁なしで Pro のすべての機能を事前に試用できます。

| 機能 | Free ティア | Pro ティア |
| :--- | :--- | :--- |
| **クラッシュ安全バックグラウンド録音** | **5秒ディスクフラッシュ**、ライブ波形、タイムスタンプ付きブックマークを備えた ForegroundService (`microphone\|dataSync`) | 含む |
| **オンデバイス音声モデル** | RAM容量別モデルハブ経由の **Vosk (Kaldi)** オフラインモデル + オプションの **whisper.cpp** エンジン | 含む |
| **再生と文字起こし同期** | タップでシーク可能な `[MM:SS]` 文字起こし行、フォスファーティール再生位置スクラバー、触覚ブックマーククリック、無音スキップ | 含む |
| **ボルト検索** | タイムスタンプジャンプ付きの高速 Room **FTS** 全文キーワード検索 | クリック可能な `[MM:SS]` 音声引用を根拠とした**ローカル意味検索ボイスボルト Q&A** |
| **オープンな書き出し** | **Markdown (`.md`)**、**字幕 (`.srt`)**、**テキスト (`.txt`)**、**WAV (`.wav`)** の1タップ書き出し | 含む + アクション項目の **1タップ `.ics` カレンダー書き出し** |
| **AI ブリーフと学習ツール** | 初回起動時の内蔵デモ講義＆会議ベンチ | **オンデバイス AI ブリーフ**：要旨、講義チャプター、重要用語フラッシュカード、期限付きアクション項目 |
| **夜間キュー** | 即時または手動のオンデバイス文字起こし | 長時間録音向けの**夜間充電時のみの一括処理** |

---

## デュアルフレーバー構成とサービス

テープブリーフは、`foss` と `play` の各プロダクトフレーバー間でコンパイル時の厳格な分離を徹底しています：

| 保証事項 | `foss` フレーバー (F-Droid / IzzyOnDroid / GitHub) | `play` フレーバー (Google Play) |
| :--- | :--- | :--- |
| **インターネット / ネットワークアクセス** | 音声収録と文字起こしは 100% オフライン。`INTERNET` 権限はユーザーが明示的に開始する音声モデルダウンロードにのみ使用 | 同様のオフライン録音・文字起こし。モデルダウンロード、Google Credential Manager、クラウド同期時のみ任意でネットワークを使用 |
| **広告・アナリティクス・トラッカー** | 広告ゼロ、アナリティクスゼロ、テレメトリゼロ | 広告ゼロ、サードパーティ広告SDKゼロ |
| **バックエンドと認証テナント** | なし | 分離された Firebase Auth テナント (`tapebrief-a4gqx`)、名前付き Firestore DB (`tapebrief`)、Google Play Billing / 定期購入 |
| **プロプライエタリバイナリ / GMS** | Play開発者サービスゼロ、Firebaseゼロ、プロプライエタリSDKゼロ | Google Credential Manager と Firebase Auth/Sync は `src/play/` 配下に厳格に隔離 |
| **再現可能ビルド** | `dependenciesInfo` 除外、Maven Central および Google Maven のみ使用 | 未構成時に自動ローカルプレビューへフォールバックする条件付き `google-services` プラグイン |

---

## Android ネイティブ機能

- **クイック設定タイル (`InstantMemoTileService`)**: 通知シェードに「即時プライベートメモ」を追加し、ロック画面からでも1タップでクラッシュ安全レコーダーを起動できます。
- **録音中の常駐通知アクション (`RecorderService`)**: アプリを切り替えずに、常駐録音通知から直接 **`+ ブックマーク`**、**`一時停止` / `再開`**、**`停止`** を操作できます。
- **Jetpack Glance ホーム画面ウィジェット (`BriefBoardWidgetReceiver`)**: *ブリーフボード* が最近のテープと未完了アクション項目をオブシディアン・スタジオカードとしてホーム画面に表示します。
- **静的アプリアイコンショートカット (`shortcuts.xml`)**: ランチャーアイコンを長押しして *新規プライベートメモ* または *ボイスボルトに質問* を起動できます。
- **Android 音声共有ターゲット (`ACTION_SEND` / `ACTION_VIEW`)**: ファイルアプリ、ボイスメモ、メッセージアプリから `audio/*` ファイルを直接テープブリーフへ共有または開いて、オフライン文字起こしとブリーフ作成を行えます。

---

## ソースからのビルド

**JDK 17** および **Android SDK Platform 35** (`minSdk = 26`, `targetSdk = 35`) が必要です。

```bash
# 100% オープンソースの FOSS デバッグ APK をビルド（Play開発者サービス / Firebase なし）
./gradlew assembleFossDebug

# FOSS 向けのローカル JVM および Robolectric/Compose 単体テストを実行
./gradlew testFossDebugUnitTest

# Google Play フレーバーのデバッグ APK をビルド（google-services.json 不在時は自動でローカルプレビューにフォールバック）
./gradlew assemblePlayDebug
```

静的解析、フォーマット、テストを含む品質ゲート全体を実行するには：

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest assembleFossDebug
```

---

## ライセンス

テープブリーフは [Apache License, Version 2.0](../../LICENSE) のもとでライセンスされています。