# 01. 전체 아키텍처 개요

> 이 문서가 설명하는 앱: **"또 열었네?" (Opened Again)** — 스마트폰 사용 습관을
> 탐정 고양이 모니가 분석해서 "사건 카드"로 보여주는 Android 앱.
> 패키지: `com.howlingcreativestudio.openedagain`. `minSdk 29 / targetSdk 36`.

## 한 문장 요약

> **Android의 실제 사용량 데이터(UsageStatsManager)를 Kotlin이 분석해서,
> 그 결과를 하나의 WebView(`index.html`, 순수 HTML/CSS/JS)가 그려주는 앱.**
> 게임 로직(사건이 뭔지, 등급이 뭔지)은 Kotlin에, 화면(카드 디자인, 탭,
> 설정)은 JS에 있고, 둘은 "네이티브 브릿지" 하나로 이어져 있다.

## 왜 이런 구조인가

이 프로젝트의 가장 중요한 설계 결정은 **"게임 화면을 안드로이드 네이티브
UI(XML 레이아웃/Compose)로 만들지 않고, 웹뷰 하나에 HTML/CSS/JS로 전부
만들었다"**는 점이다. `app/src/main/assets/index.html` 한 파일이 사실상
이 앱의 "프론트엔드 전체"다 (2,700여 줄, 탭/설정/카드 렌더링/애니메이션
모두 포함).

이유를 코드 주석에서 추적할 수 있다 (`CLAUDE.md`, `art/ADAPTIVE_ICON_SPEC.md`
등 여러 곳에 반복 등장):

- 이 레포가 개발되는 샌드박스 환경엔 **안드로이드 에디터/에뮬레이터가 없다**.
  네이티브 `.xml` 레이아웃은 실제로 띄워보지 않고는 디버깅이 매우 어렵지만,
  HTML/CSS는 **헤드리스 Chromium(Playwright)으로 그 자리에서 스크린샷을
  찍어 검증**할 수 있다. 그래서 "화면"에 해당하는 모든 것은 전부 JS 쪽에
  있고, Kotlin `.tscn`/액티비티 쪽은 최대한 얇게 유지된다.
- 결과적으로 `Main.tscn`/`activity_main.xml`에 해당하는 것이 거의 없다 —
  `MainActivity.kt`는 WebView 하나를 채우고 `NativeBridge`를 연결하는
  일만 한다 (자세한 내용은 `04_app_lifecycle_and_background_jobs.md`).

## 레이어 구조 (위에서 아래로)

```
┌─────────────────────────────────────────────────────────────┐
│  index.html  (WebView 안에서 실행되는 순수 JS)                  │
│  - 화면: 탭(홈/기록/보관함/설정), 카드 상세, 공유, 온보딩           │
│  - state 객체 하나가 전체 UI 상태를 들고, render()가 매번 다시 그림 │
│  - 네이티브 기능이 필요하면 전부 `N.메서드명(...)` 형태로 호출       │
└───────────────────────────┬─────────────────────────────────┘
                            │  window.OpenedAgainNative (= N)
┌───────────────────────────▼─────────────────────────────────┐
│  NativeBridge.kt  (@JavascriptInterface 메서드 모음)            │
│  - JS가 부를 수 있는 모든 네이티브 기능의 "현관문"                 │
│  - 실제 작업은 대부분 아래 app/ 모듈의 다른 클래스로 위임           │
└───────────────────────────┬─────────────────────────────────┘
                            │
        ┌───────────────────┼───────────────────┐
        ▼                   ▼                   ▼
┌───────────────┐  ┌─────────────────┐  ┌──────────────────┐
│ data/*.kt      │  │ ui/*.kt          │  │ (Ad/Billing/     │
│ 사용량 수집 +   │  │ ShareCardRenderer│  │  Review/Reminder) │
│ Room DB 영속화  │  │ 네이티브 카드    │  │  부가 기능들       │
└───────┬────────┘  │ PNG 렌더링       │  └──────────────────┘
        │           └──────────────────┘
        ▼
┌─────────────────────────────────────────────────────────────┐
│  core/  (순수 Kotlin/JVM 모듈, 안드로이드 의존성 0)              │
│  - "게임 룰" 그 자체: 뭐가 사건이고, 점수/등급이 어떻게 매겨지는지   │
│  - SessionBuilder -> IncidentDetector -> DailyReportEngine     │
│  - 안드로이드가 없어도 `gradle :core:test`로 단위 테스트 가능     │
└─────────────────────────────────────────────────────────────┘
```

## 모듈 2개: `core` vs `app`

`settings.gradle.kts`: `include(":app", ":core")`.

| | `core` | `app` |
|---|---|---|
| 언어/플랫폼 | 순수 Kotlin/JVM (`kotlin("jvm")`) | Kotlin + Android (`com.android.application`) |
| 안드로이드 의존성 | **전혀 없음** | WebView, SharedPreferences, Room, WorkManager, AdMob, Billing 등 |
| 들어있는 것 | "게임 로직" (감지 알고리즘, 점수식, 등급 분류) | "이 게임 로직을 실제 기기에서 돌리는 모든 배선" |
| 테스트 | `core/src/test/...`의 진짜 JVM 단위 테스트 (빠르고, 실기기/에뮬레이터 불필요) | 없음 (아래 "테스트 전략" 참고) |

이렇게 나눈 이유: **이 레포의 실제 개발 환경에는 Android SDK/에뮬레이터가
없다.** `core`만 안드로이드 의존성이 0이면 `gradle :core:test`가 평범한
JVM 프로세스로 돌아가므로, 로컬(샌드박스)에서도 감지 알고리즘의 정확성을
검증할 수 있다. `app` 쪽 코드(Room, WorkManager, WebView 등 진짜 안드로이드
API를 쓰는 부분)는 로컬에서 컴파일조차 할 수 없고, **GitHub Actions
CI(`build-opened-again-gradle.yml`)가 유일한 자동 컴파일 검증 수단**이다.

## 데이터가 흐르는 길 (한 바퀴)

1. **수집**: `UsageEventCollector`가 Android의 `UsageStatsManager`에서
   "이 앱이 켜졌다/화면이 꺼졌다" 같은 원시 이벤트(`AppUsageEvent`)를 긁어옴.
2. **세션 조립**: `core`의 `SessionBuilder`가 그 원시 이벤트들을 "한 번
   잠금 해제~다음 잠금까지" 같은 의미 있는 단위(`UsageSession`)로 묶음.
3. **사건 감지**: `core`의 `IncidentDetector`가 그 세션들을 보고 "이건
   QUICK_EXIT이다", "이건 HIDDEN_LOOP다" 같은 판정을 내리고 점수를 매김
   (`DetectedIncident`).
4. **리포트 집계**: `core`의 `DailyReportEngine`이 하루치 `DetectedIncident`
   목록 중 가장 좋은 걸 "대표 카드"로 뽑고 통계를 냄.
5. **영속화 + JSON 변환**: `app`의 `IncidentAnalyzer`가 위 파이프라인을
   한 번에 실행시키고, 결과를 Room DB(`HistoryRepository`)에 저장한 뒤
   JSON 문자열로 바꿔서 `NativeBridge.analyzeToday()`를 통해 JS에 건네줌.
6. **그리기**: `index.html`의 `read()`가 그 JSON을 받아 `state.data`에
   넣고, `render()`가 카드/통계 화면을 그림.
7. **공유**: 사용자가 공유 버튼을 누르면 JS가 카드 텍스트(제목/대사/상세)를
   계산해서 `NativeBridge.shareIncident(...)`를 호출하고, `ShareCardRenderer`가
   그 정보를 받아 완전히 별도의 Canvas 기반 파이프라인으로 공유용 PNG를
   그림 (자세한 내용은 `06_share_card_rendering.md` — **이 PNG는
   index.html의 CSS 카드를 "캡처"하는 게 아니라, 똑같은 디자인을 Kotlin
   코드로 다시 한번 구현한 것**이라는 점이 이 앱의 가장 중요한 구조적
   특징 중 하나다. 그래서 "인앱 화면엔 맞는데 공유 이미지엔 틀리다" 같은
   버그가 생길 수 있다 — 실제로 이 세션에서 그런 버그 두 건을 발견해
   고쳤다.)

이 전체 흐름을 그림으로 더 자세히 보려면 `08_flowcharts.md`를 참고.

## "소스 오브 트루스가 어디 있는가"를 헷갈리지 않는 법

이 코드베이스를 읽을 때 가장 먼저 잡아야 할 감각:

- **게임 룰(사건 판정 조건, 점수, 등급 경계)의 유일한 원본은 `core/IncidentDetector.kt`다.**
  `index.html`은 이 판정을 다시 하지 않는다 — 그냥 Kotlin이 이미 계산해서
  JSON으로 보내준 결과(`type`, `rarity`, `score`, `metrics`)를 받아서
  화면에 맞게 포맷팅만 한다.
- **카드에 적히는 텍스트(제목/대사/상세 문장)의 유일한 원본은 `index.html`이다.**
  `names`/`punch`/`detail()`이라는 JS 테이블/함수가 그 소스이고, 이 문자열이
  그대로 `NativeBridge.shareIncident(title, punchline, detail, ...)`를 통해
  Kotlin 쪽으로 "완성된 문자열"로 전달된다. 즉 **Kotlin은 이 문장들을
  스스로 다시 만들지 않는다** (단 하나의 예외: 알림 문구는 WebView가 꺼져
  있을 때도 떠야 해서 `DailyReminderReceiver.kt`가 이름 테이블을 손으로
  한 번 더 복제해 가지고 있다 — 이런 "손으로 복제된 테이블"이 바로 이번
  세션에서 발견된 버그의 근원이었다. `09_how_to_study_this_codebase.md`의
  "흔한 버그 패턴" 참고).
- **카드 디자인(배지 텍스트, 등급별 색상, 레이아웃 좌표)은 JS와 Kotlin
  양쪽에 독립적으로 구현되어 있다** — `index.html`의 `tcgPalette()`/
  `foilTitleStyle()`/`rarityBadge()` 등과 `CardStyle.kt`/
  `ShareCardRenderer.kt`가 "같은 디자인을 의도적으로 두 번 구현"한 것.
  하나를 바꾸면 보통 다른 쪽도 맞춰 바꿔야 한다.

## 다음 읽을 문서

- 게임 룰 자체가 궁금하면 → `02_core_detection_engine.md`
- 사용량을 어떻게 수집/저장하는지 궁금하면 → `03_data_persistence_layer.md`
- 앱이 안 켜져 있을 때도 뭘 하는지 궁금하면 → `04_app_lifecycle_and_background_jobs.md`
- JS가 Kotlin을 어떻게 부르는지 전체 목록이 궁금하면 → `05_native_bridge_reference.md`
- 공유 이미지가 어떻게 그려지는지 궁금하면 → `06_share_card_rendering.md`
- 화면(탭/카드/설정)이 어떻게 그려지는지 궁금하면 → `07_frontend_index_html.md`
- 그림으로 한눈에 보고 싶으면 → `08_flowcharts.md`
- 전체적으로 "어떤 순서로 공부해야 하는지"가 궁금하면 → `09_how_to_study_this_codebase.md`
