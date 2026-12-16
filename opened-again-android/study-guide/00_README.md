# study-guide/ — "또 열었네?" 소스코드 공부용 자료

이 폴더는 director의 요청으로 추가됨: **"또열었네에서 썻던 모든
소스코드들을 해설하는 설계서와 플로우차트, 공부용으로 해석하는 법"**.
실제 앱 소스코드(`app/`, `core/`)를 전부 다시 읽고, 일부는 Gradle로
직접 돌려 검증까지 해서 쓴 설계 문서 묶음이다 (2026-12-16 작성 기준).

> 이건 Play Console/출시용 문서가 아니라 **이 코드베이스를 공부하는
> 사람(또는 미래의 director 자신)을 위한 교육 자료**다. 운영/출시
> 기록은 `docs/DEVELOPMENT_HISTORY.md`/`releases/MANIFEST.md`에 별도로
> 있다.

## 읽는 순서

| 파일 | 내용 |
|---|---|
| [`01_architecture_overview.md`](01_architecture_overview.md) | 전체 그림 — 왜 웹뷰+Kotlin 구조인지, 모듈이 어떻게 나뉘는지, 데이터가 한 바퀴 도는 길 |
| [`02_core_detection_engine.md`](02_core_detection_engine.md) | **게임의 진짜 룰.** 14가지 사건이 각각 어떤 조건/숫자로 판정되고 점수/등급이 매겨지는지 표로 정리. 테스트가 CI에서 실제로 돌지 않고 있던 걸 직접 검증해서 찾아 고친 과정도 기록 |
| [`03_data_persistence_layer.md`](03_data_persistence_layer.md) | 사용량 수집(`UsageEventCollector`) + Room DB 2개 테이블 + 추적 제외 앱 설정 |
| [`04_app_lifecycle_and_background_jobs.md`](04_app_lifecycle_and_background_jobs.md) | `MainActivity`의 WebView 배선, 앱이 안 켜져 있을 때 도는 3가지 메커니즘, 광고/결제/리뷰 |
| [`05_native_bridge_reference.md`](05_native_bridge_reference.md) | `NativeBridge.kt`의 `@JavascriptInterface` 31개 메서드 전체 표 |
| [`06_share_card_rendering.md`](06_share_card_rendering.md) | 공유 이미지가 Canvas로 그려지는 전체 레이어 순서 + Kotlin/JS 색상 테이블이 왜 두 벌인지 |
| [`07_frontend_index_html.md`](07_frontend_index_html.md) | `index.html` — state+render() 패턴, 101개 함수 중 핵심 지도 |
| [`08_flowcharts.md`](08_flowcharts.md) | 위 내용을 mermaid 다이어그램 5개로 요약 |
| [`09_how_to_study_this_codebase.md`](09_how_to_study_this_codebase.md) | 추천 순서, 반복되는 설계 패턴, **실제로 발견된 흔한 버그 유형**, 안전하게 고치는 법, 용어 사전 |

**시간이 없으면**: `01` → `08`(그림) → `09`(패턴/버그 유형)만 봐도
전체 그림과 "조심해야 할 지점"은 파악된다. **제대로 공부하려면**
`01`부터 번호 순서대로.

## 이 자료를 만들며 확인한 것 (+ 발견해서 바로 고친 것)

- 소스 전체를 다시 읽고 + `gradle :core:test`가 실제로 무엇을 검증하는지
  **직접 Gradle 실행으로 재현/검증** — 그 결과 `core`의 회귀 테스트
  (`DetectorRegression.kt`/`DetectorSmoke.kt`)가 CI에서 전혀 실행되지
  않고 있었고(평범한 `main()`이라 JUnit이 못 찾음), 그중 하나
  (`testHiddenLoop`)는 돌려보면 실패하는 상태였다는 걸 발견
  (`02_core_detection_engine.md` 2.6절에 전체 경위 기록).
- **이건 문서 작업 중 발견한 별도의 실제 이슈였고, director 확인 후 같은
  세션에서 바로 고쳤다**: `core/build.gradle.kts`에 `kotlin("test")`
  추가 + 두 파일을 진짜 `@Test` 클래스로 전환 + `testHiddenLoop()`의
  낡은 시나리오 갱신. 고친 뒤 같은 방식(격리된 Gradle 복사본)으로
  재검증해서 "6 tests, 0 failures" 확인.
- 이 문서들 자체는 전부 실제 소스를 다시 읽고 쓴 것이지만, 코드가
  계속 바뀌는 프로젝트이므로 시간이 지나면 설명과 실제 코드가 어긋날
  수 있다 — "지금 실제로 그런지" 의심되면 해당 소스 파일을 직접 열어
  대조해볼 것.
