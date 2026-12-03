# 테이프브리프 (TapeBrief): 오프라인 음성 텍스트 변환

> **충돌 안전 오프라인 음성-텍스트 변환 녹음기 및 로컬 AI 브리핑 스튜디오 — 광고 없음, 녹음 시간 제한 없음, 로그인 장벽 없음.**

> **언어:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | **한국어** | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-TapeBrief-E84A27?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.tapebrief)
[![F-Droid](https://img.shields.io/badge/F--Droid-TapeBrief-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.tapebrief/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-TapeBrief-7FB7A6?logo=android&logoColor=111317)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.tapebrief)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-FOSS%20APK-1D2128?logo=github&logoColor=white)](https://github.com/maansinghsidhu/tapebrief/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-D9B26F.svg)](../../LICENSE)

테이프브리프(TapeBrief)는 **아날로그 테이프 & 정밀 스튜디오(Analog Tape & Precision Studio)** 디자인 정체성을 바탕으로 설계된 네이티브 Kotlin + Jetpack Compose Android 앱(`io.appfactory.tapebrief`)입니다. 강의, 회의, 인터뷰 및 조용한 심야 메모를 위해 제작되었으며, 5초마다 디스크에 저장하는 포그라운드 서비스를 통해 오디오를 안정적으로 녹음하고, 기기 내에서 완전히 전사하며, 클라우드 업로드나 구독 강요 없이 긴 녹음을 구조화된 브리핑으로 정리합니다.

---

## 주요 기능: Free vs. Pro

테이프브리프는 무료 등급에서 **무제한 녹음 및 오프라인 전사**를 제공하며, **설정**에 런타임 Pro 미리보기 전환기를 포함하여 유료 결제 장벽 없이 모든 Pro 기능을 미리 테스트할 수 있습니다.

| 기능 | Free 등급 | Pro 등급 |
| :--- | :--- | :--- |
| **충돌 안전 백그라운드 녹음기** | **5초 디스크 저장**, 실시간 파형 및 타임스탬프 북마크를 갖춘 ForegroundService (`microphone\|dataSync`) | 포함 |
| **기기 내 음성 모델** | RAM 등급별 모델 허브를 통한 **Vosk (Kaldi)** 오프라인 모델 + 선택적 **whisper.cpp** 엔진 | 포함 |
| **재생 및 전사 동기화** | 탭하여 이동하는 `[MM:SS]` 전사 행, 포스포 틸 재생 헤드 스크러버, 햅틱 북마크 멈춤쇠 및 묵음 건너뛰기 | 포함 |
| **볼트 검색** | 타임스탬프 이동을 지원하는 즉시 Room **FTS** 전체 텍스트 키워드 검색 | 클릭 가능한 `[MM:SS]` 오디오 인용에 기반한 **로컬 시맨틱 보이스 볼트 Q&A** |
| **개방형 내보내기** | **Markdown (`.md`)**, **자막 (`.srt`)**, **텍스트 (`.txt`)** 또는 **WAV (`.wav`)** 원탭 내보내기 | 포함 + 실행 항목용 **원탭 `.ics` 캘린더 내보내기** |
| **AI 브리핑 및 학습 도구** | 첫 실행 시 내장 데모 강의 및 회의 벤치 | **기기 내 AI 브리핑**: 핵심 요약, 강의 챕터, 핵심 용어 플래시카드 및 마감일이 있는 실행 항목 |
| **야간 대기열** | 즉시 또는 수동 기기 내 전사 | 긴 녹음을 위한 **야간 충전 전용 일괄 처리** |

---

## 듀얼 플레이버 아키텍처 및 서비스

테이프브리프는 `foss`와 `play` 프로덕트 플레이버 간 엄격한 컴파일 타임 분리를 유지합니다:

| 보장 항목 | `foss` 플레이버 (F-Droid / IzzyOnDroid / GitHub) | `play` 플레이버 (Google Play) |
| :--- | :--- | :--- |
| **인터넷 / 네트워크 액세스** | 오디오 녹음 및 전사는 100% 오프라인; `INTERNET` 권한은 사용자가 직접 시작한 음성 모델 다운로드에만 사용 | 동일한 오프라인 오디오/전사; 모델 다운로드, Google Credential Manager 및 클라우드 동기화 시에만 선택적 네트워크 사용 |
| **애널리틱스, 광고 및 추적기** | 광고 없음, 애널리틱스 없음, 원격 분석 없음 | 광고 없음, 서드파티 광고 SDK 없음 |
| **백엔드 및 인증 테넌트** | 없음 | 격리된 Firebase Auth 테넌트 (`tapebrief-a4gqx`), 명명된 Firestore DB (`tapebrief`) 및 Google Play 결제 / 구독 |
| **독점 바이너리 / GMS** | Play 서비스 없음, Firebase 없음, 독점 SDK 없음 | Google Credential Manager 및 Firebase Auth/Sync는 `src/play/` 아래에 엄격히 격리 |
| **재현 가능한 빌드** | `dependenciesInfo` 제외; Maven Central 및 Google Maven만 사용 | 미구성 시 자동으로 로컬 미리보기로 대체되는 조건부 `google-services` 플러그인 |

---

## 네이티브 Android 슈퍼파워

- **빠른 설정 타일 (`InstantMemoTileService`)**: 알림 창에 *즉시 비공개 메모*를 추가하여 잠금 화면에서도 원탭으로 충돌 안전 녹음기를 실행합니다.
- **진행 중 녹음 알림 작업 (`RecorderService`)**: 앱을 전환하지 않고 상단 녹음 알림에서 바로 **`+ 북마크`**, **`일시정지` / `재개`** 또는 **`중지`** 작업을 수행합니다.
- **Jetpack Glance 홈 화면 위젯 (`BriefBoardWidgetReceiver`)**: *브리핑 보드*가 홈 화면의 옵시디언 스튜디오 카드에 최근 테이프와 대기 중인 실행 항목을 표시합니다.
- **정적 앱 바로가기 (`shortcuts.xml`)**: 런처 아이콘을 길게 눌러 *새 비공개 메모* 또는 *보이스 볼트에 질문*으로 바로 이동합니다.
- **Android 오디오 공유 대상 (`ACTION_SEND` / `ACTION_VIEW`)**: 파일 관리자, 음성 메모 또는 메신저 앱에서 `audio/*` 파일을 테이프브리프로 바로 공유하거나 열어 오프라인 전사 및 브리핑을 진행할 수 있습니다.

---

## 소스에서 빌드하기

**JDK 17** 및 **Android SDK Platform 35** (`minSdk = 26`, `targetSdk = 35`)가 필요합니다.

```bash
# 100% 오픈소스 FOSS 디버그 APK 빌드 (Play 서비스 / Firebase 없음)
./gradlew assembleFossDebug

# FOSS용 로컬 JVM 및 Robolectric/Compose 단위 테스트 실행
./gradlew testFossDebugUnitTest

# Google Play 플레이버 디버그 APK 빌드 (google-services.json이 없으면 자동으로 로컬 미리보기로 대체)
./gradlew assemblePlayDebug
```

전체 정적 분석, 코드 서식 및 테스트 품질 게이트를 실행하려면:

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest assembleFossDebug
```

---

## 라이선스

테이프브리프는 [Apache License, Version 2.0](../../LICENSE)에 따라 라이선스가 부여됩니다.