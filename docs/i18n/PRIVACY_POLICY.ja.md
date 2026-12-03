# テープブリーフ (TapeBrief) — プライバシーポリシー

**最終更新日:** 2026-12-02 · **パッケージ ID:** `io.appfactory.tapebrief`

> **言語:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | **日本語** | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. オンデバイス音声収録と文字起こし
すべてのマイク録音、5秒ごとのクラッシュ安全 PCM ディスク書き込み、波形解析、および Vosk (Kaldi) またはオプションの `whisper.cpp` 音声文字起こしは、**100% お使いの端末上でローカル実行**されます。テープブリーフが生の音声録音をアップロードすることは決してありません。

## 2. 広告ゼロ・トラッカーゼロ
テープブリーフには、**広告 SDK**、**行動アナリティクス**、**サードパーティ製トラッキングライブラリ**が一切含まれていません。

## 3. オープンソース・オフラインモード（`foss` フレーバー）
オープンソースの `foss` ビルド（F-Droid、IzzyOnDroid、GitHub Releases で配布）には、Google Play開発者サービス、Firebase SDK、ユーザーアカウント機能が一切含まれていません。ネットワークアクセス（`INTERNET`）は、モデルハブでオフライン音声モデルを明示的にダウンロードする場合にのみ使用されます。

## 4. 任意のクラウド同期と BYOK Gemini（`play` フレーバー）
アカウントへのログインは完全に任意です。Google Play ビルドで Google またはメールアドレスでログインすることを選択した場合、「**今すぐ同期**」をタップした際に、文字起こしテキスト、ブックマーク、AI ブリーフのみが独立した TapeBrief クラウドワークスペース（`tapebrief` Firestore データベース）へバックアップされます。生の音声ファイルは厳格にお使いの端末内に留まります。ご自身の API キーを使用して任意の BYOK Gemini ブリーフ補正を有効にした場合、文字起こしの抜粋が Gemini API へ直接送信されます。

## 5. ローカル保存の制御とデータポータビリティ
ユーザーは常に自身のデータを完全に管理できます：
- 文字起こし、ブックマーク、ブリーフを **Markdown (`.md`)**、**字幕 (`.srt`)**、**プレーンテキスト (`.txt`)**、**WAV (`.wav`)**、**カレンダー予定 (`.ics`)**、またはポータブルな **JSON スタジオバックアップ (`.json`)** として書き出せます。
- **設定**から1タップで一時的な書き出しファイルやインポート用スクラッチファイルを削除できます。
- 端末内のローカル録音に触れることなく、**設定**内からクラウドアカウントと同期済みバックアップを直接永久削除できます。

## 6. 録音に関する承諾の注意
講義、会議、会話を録音する際は、適用される現地の録音同意およびプライバシー関連法令を遵守する責任がユーザーにあります。