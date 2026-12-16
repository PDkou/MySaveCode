# 09. 이 코드베이스를 공부하는 법

## 9.1 추천 읽는 순서

처음 보는 사람이라면 이 순서를 추천한다 — "게임 룰 → 저장 → 생명주기
→ 브릿지 → 그리기 두 벌(공유/화면) → 그림으로 복습" 순서로, 추상적인
것에서 구체적인 것으로 내려간다.

1. `01_architecture_overview.md` — 전체 그림, "왜 웹뷰+Kotlin인가"
2. `02_core_detection_engine.md` — 게임의 진짜 룰 (가장 재미있는 부분)
3. `03_data_persistence_layer.md` — 그 결과가 어디 저장되는지
4. `04_app_lifecycle_and_background_jobs.md` — 앱이 안 켜져 있을 때
5. `05_native_bridge_reference.md` — JS↔Kotlin 전체 접점
6. `06_share_card_rendering.md` / `07_frontend_index_html.md` — 같은
   디자인이 두 번 구현된 두 곳 (순서 상관없음, 서로 참조하면서 봐도 됨)
7. `08_flowcharts.md` — 지금까지 읽은 걸 그림으로 복습

실제로 코드를 고치고 싶다면, 위 순서로 한 번 훑은 다음 아래 9.2~9.4
섹션을 꼭 읽고 시작할 것.

## 9.2 이 코드베이스에서 반복되는 패턴들

### "유일한 원본이 어디인지" 찾는 습관
이 앱 전체에서 가장 중요한 질문은 **"이 값/텍스트/판정을 누가 처음
계산하는가"**다. 같은 정보가 여러 곳에 나타나 보여도, 대부분 "진짜
원본 하나 + 그걸 받아서 포맷팅만 하는 나머지"구조다:
- 사건 판정/점수/등급 → 원본은 `core/IncidentDetector.kt` **단 하나**.
- 카드에 적히는 문장 → 원본은 `index.html`의 `names`/`punch`/`detail()`
  **단 하나** (Kotlin은 이걸 받아서 쓰기만 함).
- 예외: 알림 문구는 WebView 없이도 떠야 해서 `DailyReminderReceiver.kt`가
  이름 테이블을 **손으로 복제**해서 가지고 있다. "손으로 복제된 테이블"을
  발견하면 그게 원본과 어긋나 있을 가능성부터 의심할 것(9.3절 참고).

### "같은 디자인, 두 벌의 독립된 구현"
카드 디자인(색상, 배지, 레이아웃)은 `index.html`(JS, 인앱 화면용)과
`ShareCardRenderer.kt`/`CardStyle.kt`(Kotlin Canvas, 공유 이미지용)
**둘 다에 독립적으로 구현되어 있다** — 하나가 캡처본이 아니다. 디자인을
바꿀 땐 "다른 쪽도 맞춰야 하나?"를 항상 먼저 물을 것.

### exhaustive `when`을 믿어라, 손으로 쓴 `Map`/`object`는 의심하라
Kotlin의 `when(rarity){...}`/`when(type){...}`가 `is` 분기 없이 모든
케이스를 나열하는 **exhaustive** 형태면, 새 `Rarity`/`IncidentType`
값을 추가했을 때 **컴파일이 깨져서** 빠뜨린 걸 바로 알 수 있다 — 안전.
반대로 `mapOf(...)`나 리스트(`IncidentCatalog.all`, `DailyReminderReceiver.
INCIDENT_NAMES`, index.html의 `ICON_FOR`/`SCENE_MARK_KEY` 등)는
**컴파일러가 지켜주지 않는다** — 새 타입을 추가할 때 이런 손으로
유지되는 목록에 넣는 걸 깜빡해도 아무 경고 없이 조용히 누락된다.

### "JS 숫자는 전부 Double로 들어온다"
`@JavascriptInterface` 메서드가 숫자를 받을 땐 **항상 `Double`로 받고
나서 Int/Float로 좁혀라** — JS는 숫자 타입을 하나(배정밀도 부동소수점)만
갖고 있어서, Kotlin 쪽 파라미터를 Float 등으로 바로 선언하면 실기기
브릿지 호출이 조용히 깨질 수 있다(과거에 실제로 겪은 문제).

### "둘 다 같이" 묶기
사용자 입장에서 하나의 결정(예: "알림 받을래 말래")이 내부적으로는
여러 하위 시스템(AlarmManager 알람 + WorkManager 작업)을 건드려야
할 때, 그 둘을 **항상 묶어서 하나의 브릿지 메서드/설정 토글**로
노출한다 — "왜 토글이 두 개로 안 나뉘어 있지?"라고 묻기 전에, 이게
의도된 설계임을 먼저 확인할 것.

## 9.3 흔한 버그 패턴 (실제로 이 세션에서 발견된 것들)

이 레포 자체의 역사에서 실제로 반복됐던 버그 유형들 — 코드를 고칠 때
특히 이 체크리스트를 의식할 것:

1. **"손으로 복제된 테이블에 새 항목을 넣는 걸 깜빡함"** — 가장 흔한
   패턴. `CHRISTMAS_SPECIAL`을 추가할 때 `IncidentCatalog.all`(→
   보관함 화면에 칸 자체가 안 뜸)과 `DailyReminderReceiver.
   INCIDENT_NAMES`(→ 알림에 이름이 안 뜨고 일반 문구로 대체됨) 둘 다
   빠뜨렸다가 나중에 발견/수정.
2. **"opal(HIDDEN 01/02) 구분을 깜빡함"** — `ShareCardRenderer.kt`의
   등급 배지가 `rarity.name`(그냥 "HIDDEN")만 쓰고 있어서, 인앱
   화면은 "HIDDEN 01"로 정확히 나오는데 공유 이미지는 "HIDDEN"으로만
   나오는 어긋남이 있었다. 같은 버그가 `DailyReminderReceiver.kt`의
   알림 문구에도 똑같이 있었다 — **한 군데서 발견한 버그 패턴은
   비슷한 다른 파일에도 있는지 꼭 다시 찾아봐라.**
3. **"JS/Kotlin 두 벌 구현 중 한쪽만 고침"** — 카드 디자인이나 텍스트를
   바꿀 때 `index.html` 쪽만 고치고 `ShareCardRenderer.kt`/
   `CardStyle.kt` 쪽을 안 맞추는 식(또는 그 반대).
4. **"테스트가 실제로 도는지 확인 안 하고 넘어감"** —
   `02_core_detection_engine.md` 2.6절 참고: 이 레포도 한동안
   `gradle :core:test`가 `DetectorRegression`/`DetectorSmoke`를 **전혀
   실행하지 않고** 컴파일만 하고 있었다(JUnit 애노테이션이 없는 평범한
   `main()` 함수였어서) — 그 사이 `testHiddenLoop()`의 시나리오가 실제
   임계값과 어긋나 실패 상태로 방치되고 있었는데도 CI는 계속 그린이었다.
   v0.150에서 둘 다 고쳤지만(진짜 `@Test` 클래스로 전환 + 시나리오
   갱신), 교훈은 일반적이다 — **"CI가 그린"과 "테스트 검증 로직이
   실제로 실행됐다"는 서로 다른 주장이다.** 새 테스트 파일을 추가하거나
   테스트 프레임워크 설정을 건드렸다면, 테스트 리포트
   (`build/reports/tests/.../index.html`)를 열어 "몇 개의 테스트가
   실행됐는지" 숫자를 직접 확인하는 습관을 들일 것 — 0이어도 빌드
   자체는 성공으로 끝날 수 있다.
5. **"실기기에서만 드러나는 레이아웃/권한 버그"** — 뒤로가기 버튼
   처리, 배너 광고의 세이프에어리어 인셋, `UsageEvents.KEYGUARD_HIDDEN`
   이벤트의 불안정한 전달 등. 이 샌드박스엔 안드로이드 에뮬레이터가
   없어서 Playwright로는 index.html의 JS 로직만 검증 가능하고, 네이티브
   레이아웃/권한 흐름은 **director의 실기기 확인이 유일한 검증
   수단**이다 — Kotlin 코드가 "컴파일됨"과 "실기기에서 의도대로
   동작함"은 별개임을 항상 기억할 것.

## 9.4 이 코드를 안전하게 고치는 법

- **`core/IncidentDetector.kt`의 임계값을 바꿀 때**: `DetectionConfig`의
  숫자 하나를 바꾸면 등급 분포 전체가 바뀐다. 가능하면 `02_core_
  detection_engine.md`의 등급 경계 표를 먼저 보고 "이 변화가 다른
  타입에도 영향을 주는지"(같은 세션이 여러 판정 함수에 동시에
  걸릴 수 있음) 확인할 것. 그리고 **9.3절 4번 문제 때문에, 바꾼 뒤
  `DetectorRegression`/`DetectorSmoke`를 수동으로 직접 실행해서
  확인하는 습관을 들일 것** (`gradle :core:test`만 믿지 말 것).
- **`Rarity`/`IncidentType` enum에 새 값을 추가할 때**: `Rarity`는
  **반드시 enum 선언 맨 끝에 추가**해야 한다 —
  `DetectorRegression.kt`의 `testPatrol()`이 `rarity >= Rarity.EPIC`
  같은 **선언 순서(ordinal) 기반 비교**를 쓰기 때문에, 중간에 끼워
  넣으면 기존 비교들이 조용히 틀어진다. 추가한 뒤엔 9.1절에서 설명한
  "손으로 복제된 테이블"들(`IncidentCatalog.all`,
  `DailyReminderReceiver.INCIDENT_NAMES`, index.html의 여러 맵)에
  전부 새 항목을 넣었는지 하나씩 확인할 것.
- **카드 디자인/텍스트를 바꿀 때**: `index.html`과
  `ShareCardRenderer.kt`/`CardStyle.kt` 양쪽에 대응 코드가 있는지
  먼저 찾아보고, 있다면 양쪽 다 고칠 것.
- **네이티브(Kotlin) 변경을 검증하는 법**: 이 개발 환경엔 안드로이드
  SDK가 없어서 **로컬 컴파일이 불가능**하다. 유일한 자동 검증 수단은
  GitHub Actions의 `build-opened-again-gradle.yml`
  (`gradle :core:test :app:bundleDebug`)이고, 디테일한 로직 확인은
  diff를 꼼꼼히 다시 읽는 수밖에 없다. 실기기에서의 실제 동작은 항상
  별도 확인이 필요하다.
- **JS(index.html) 변경을 검증하는 법**: 이 파일은 Playwright로 헤드리스
  크로미움에서 직접 실행/스크린샷/콘솔에러 확인이 가능하다 —
  Kotlin보다 훨씬 빠르게, 훨씬 확실하게 검증할 수 있는 쪽이다.
  `node --check`로 `<script>` 블록만 뽑아 문법 검사도 가능.

## 9.5 용어 미니 사전

| 용어 | 뜻 |
|---|---|
| **사건(Incident)** | 감지된 패턴 하나 — `DetectedIncident(type, rarity, score, metrics, ...)` |
| **등급(Rarity)** | NORMAL/RARE/EPIC/LEGENDARY/HIDDEN/SPECIAL 6단계 |
| **방문(AppVisit)** | 한 앱에 연속으로 머문 한 구간 |
| **세션(UsageSession)** | 여러 방문을 하나의 "폰 사용"으로 묶은 단위 |
| **opal** | HIDDEN 등급의 두 하위 비주얼 중 하나(`HIDDEN_NIGHT_ACTIVITY`일 때 true) — "ANOMALY"(어두운 톤) vs "OPAL/DREAM"(옅은 톤) |
| **대표 카드(representative)** | `DailyReportEngine`이 뽑은, 그날 가장 점수 높은 사건 |
| **보관함(Archive)** | 지금까지 한 번이라도 발견한 (타입,등급) 조합의 모음 화면 |
| **공유 카드** | `ShareCardRenderer.kt`가 Canvas로 그리는, 저장/공유용 고정 해상도 PNG |
| **브릿지(Bridge)** | `NativeBridge.kt` — JS의 `N.*` 호출이 도달하는 곳 |

## 9.6 더 깊이 알고 싶다면

이 study-guide는 "지금 코드가 어떻게 동작하는가"를 설명하는 문서다.
**"왜 지금 이 모양이 됐는가"**(director 피드백 하나하나에 코드가 어떻게
반응해왔는지)가 궁금하면 레포 루트의 `docs/DEVELOPMENT_HISTORY.md`
(한국어, 버전별 상세 서술)와 `releases/MANIFEST.md`(영어, 버전별 요약
표)를 읽어볼 것 — 이 study-guide보다 훨씬 길고 구체적인 "왜"의 역사가
담겨 있다.
