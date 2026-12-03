# 테이프브리프 (TapeBrief) — 개인정보 처리방침

**최종 업데이트:** 2026-12-02 · **패키지 ID:** `io.appfactory.tapebrief`

> **언어:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | **한국어** | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. 기기 내 오디오 녹음 및 전사
모든 마이크 녹음, 5초 충돌 안전 PCM 디스크 저장, 파형 분석 및 Vosk(Kaldi) 또는 선택적 `whisper.cpp` 음성 전사는 **100% 사용자의 기기 내에서 로컬로 실행**됩니다. 테이프브리프는 원본 오디오 녹음 파일을 절대 업로드하지 않습니다.

## 2. 광고 없음 및 추적기 없음
테이프브리프에는 **광고 SDK**, **행동 애널리틱스** 및 **서드파티 추적 라이브러리**가 전혀 포함되어 있지 않습니다.

## 3. 오픈소스 오프라인 모드 (`foss` 플레이버)
오픈소스 `foss` 빌드(F-Droid, IzzyOnDroid 및 GitHub Releases를 통해 배포)에는 Google Play 서비스, Firebase SDK 및 사용자 계정이 전혀 포함되어 있지 않습니다. 네트워크 액세스(`INTERNET`)는 사용자가 모델 허브에서 오프라인 음성 모델을 명시적으로 다운로드할 때만 사용됩니다.

## 4. 선택적 클라우드 동기화 및 BYOK Gemini (`play` 플레이버)
계정 로그인은 전적으로 선택 사항입니다. Google Play 빌드에서 Google 또는 이메일로 로그인하기로 선택한 경우, **지금 동기화**를 탭할 때 전사 텍스트, 북마크 및 AI 브리핑만 격리된 TapeBrief 클라우드 작업 공간(`tapebrief` Firestore 데이터베이스)에 백업됩니다. 원본 오디오 파일은 엄격하게 기기에만 보관됩니다. 본인의 API 키를 사용하여 선택적 BYOK Gemini 브리핑 보정을 활성화하면 전사 발췌본이 Gemini API로 직접 전송됩니다.

## 5. 로컬 저장소 제어 및 데이터 이동성
사용자는 언제나 자신의 데이터를 완전히 제어할 수 있습니다:
- 전사 내용, 북마크 및 브리핑을 **Markdown (`.md`)**, **자막 (`.srt`)**, **일반 텍스트 (`.txt`)**, **WAV (`.wav`)**, **캘린더 일정 (`.ics`)** 또는 휴대용 **JSON 스튜디오 백업 (`.json`)**으로 내보낼 수 있습니다.
- **설정**에서 원탭으로 임시 내보내기 및 가져오기 스크래치 파일을 지울 수 있습니다.
- 기기의 로컬 녹음을 건드리지 않고 **설정** 내부에서 직접 클라우드 계정과 동기화된 백업을 영구 삭제할 수 있습니다.

## 6. 녹음 동의 고지
강의, 회의 또는 대화를 녹음할 때 적용되는 현지 녹음 동의 및 개인정보 보호 법률을 준수할 책임은 사용자에게 있습니다.