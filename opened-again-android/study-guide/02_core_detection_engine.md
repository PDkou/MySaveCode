# 02. `core` 모듈 — 사건 감지 엔진 (게임의 진짜 룰)

> 대상 파일: `core/src/main/kotlin/com/howling/openedagain/core/`의
> `Models.kt`, `SessionBuilder.kt`, `DetectionConfig.kt`, `IncidentDetector.kt`,
> `DailyReportEngine.kt`, `DailySummaryEngine.kt`, `IncidentCatalog.kt`
> + `core/src/test/.../DetectorRegression.kt`, `DetectorSmoke.kt`

이 모듈은 **안드로이드 의존성이 전혀 없는 순수 Kotlin/JVM 코드**다. "이 폰
사용 패턴이 어떤 사건이고 몇 점/몇 등급인지"를 결정하는 **게임의 진짜
룰북**이 여기 있다. `app` 모듈은 이 결과를 "어떻게 보여줄지"만 다룬다.

## 2.0 데이터가 여기로 들어오기 전 모양

`app/data/UsageEventCollector`가 안드로이드 `UsageStatsManager`에서 읽은
원시 이벤트를 이미 `core.AppUsageEvent(packageName, EventType, timeStamp)`
형태(안드로이드 타입이 전혀 섞이지 않은 순수 데이터)로 바꿔서 넘겨준다.
`EventType`은 `FOREGROUND`/`BACKGROUND`/`SCREEN_ON`/`SCREEN_OFF`/`UNLOCK`
5종류.

## 2.1 `SessionBuilder` — "세션"이 뭔지 정의하는 곳

```
List<AppUsageEvent>  --[SessionBuilder.build()]-->  List<UsageSession>
```

1단계로 이벤트들을 **`AppVisit`**(한 앱에 머문 한 구간: packageName,
startTime, endTime)으로 묶고, 2단계로 그 `AppVisit`들을 **`UsageSession`**
(연속된 "한 번의 폰 사용"으로 볼 수 있는 묶음)으로 더 크게 묶는다.

알고리즘 순서:
1. 이벤트를 시간순 정렬.
2. `FOREGROUND`는 새 방문 시작, `BACKGROUND`/`SCREEN_OFF`는 현재 방문을
   닫음 — 단, 길이가 `minimumVisitMs`(250ms) 미만이면 노이즈로 버림.
3. **같은 앱으로의 연속 방문을 병합**: 갭이 `sameAppMergeGapMs`(1.5초)
   이하면 하나로 합침. (같은 앱 안에서 화면 전환할 때 OS가 pause/resume
   쌍을 만드는 걸 "앱을 나갔다 온 것"으로 오인하지 않기 위함.)
4. 병합된 방문들을 세션으로 묶음: 이전 방문과의 갭이 `sessionGapMs`
   (2분) 이하이고 그 사이에 `SCREEN_OFF`가 없었으면 같은 세션, 아니면
   새 세션 시작.
5. 각 세션에 `unlockTime`을 붙임 — 세션 시작 직전(`unlockAssociationMs`,
   10초 이내)의 가장 최근 "잠금 해제로 볼 수 있는 시각"을 찾아서.

> **중요한 설계 결정 (주석 인용)**: `UNLOCK` 이벤트(`KEYGUARD_HIDDEN`)는
> 실기기에서 **"신뢰할 수 없거나 아예 안 들어올 때가 있다"**는 게
> director의 실기기 테스트로 확인됨. 그래서 `unlockTimes`는 `UNLOCK`
> *또는* `SCREEN_ON`을 둘 다 "잠금 해제로 간주"한다 — `SCREEN_ON`은
> 모든 OEM에서 안정적으로 들어오고, 실제 잠금 해제는 거의 항상 화면
> 켜짐과 동시에 일어나기 때문. 이게 `FIRST_CONTACT` 판정의 기반이 된다.

> **성능 참고**: 세션마다 "이 사이에 화면 꺼짐이 있었나?"를 매번
> 전체 리스트 재스캔(O(N×M))하던 걸, 정렬된 리스트에 단조증가 포인터
> 하나(O(N+M))로 바꾼 적이 있다 — 세션/이벤트 수가 많아지면 체감되는
> 종류의 최적화.

## 2.2 `DetectionConfig` — 모든 숫자 다이얼이 모인 곳

하나의 `data class`에 모든 임계값 기본값이 들어있다. 이 숫자들을 바꾸면
"어느 정도 써야 RARE/EPIC/LEGENDARY가 되는지"가 바로 바뀐다.

| 필드 | 기본값 | 어디 쓰이는지 |
|---|---:|---|
| `quickReentryMs` | 30초 | REENTRY: "빠른 재입장"으로 칠 최대 간격 |
| `shortOpenMs` | 5초 | QUICK_EXIT: 이보다 짧으면 "짧은 실행" |
| `patrolWindowMs` | 3분 | PATROL: 이 시간 안에 들어와야 함 |
| `patrolRareApps`/`patrolEpicApps` | 5 / 8 | PATROL 등급 경계(앱 개수) |
| `wanderingWindowMs` | 5분(×2=10분로 사용) | APP_WANDERING 윈도우 |
| `wanderingRareSwitches`/`wanderingEpicSwitches` | 8 / 12 | APP_WANDERING 전환 수 경계 |
| `hiddenLoopWindowMs` | 5분 | HIDDEN_LOOP 윈도우 |
| `hiddenLoopSwitches` | **12** | HIDDEN_LOOP 최소 전환 수 (⚠ 2.6절 참고) |
| `sessionGapMs` | 2분 | SessionBuilder: 세션을 끊는 기준 갭 |
| `unlockAssociationMs` | 10초 | "방금 잠금 해제했다"로 칠 최대 간격 |
| `sameAppMergeGapMs` | 1.5초 | SessionBuilder: 같은 앱 방문 병합 기준 |
| `nightStartHour`/`nightEndHour` | 1 / 5 | NIGHT_PATROL의 "심야" 범위 |
| `dawnStartHour`/`dawnEndHour` | 3 / 5 | DAWN_SURVIVOR의 "새벽" 범위 |
| `hiddenNightMinUnlocks` | 5 | HIDDEN_NIGHT_ACTIVITY: 최소 잠금해제 세션 수 |
| `hiddenNightMaxTotalUsageMs` | 15분 | HIDDEN_NIGHT_ACTIVITY: 총 사용시간 상한 |
| `hiddenNightMaxSessionMs` | 2분 | HIDDEN_NIGHT_ACTIVITY: "짧은 세션"의 기준 |
| `minimumVisitMs` | 250ms | SessionBuilder: 노이즈 필터 |

> 참고(사소한 비일관성, 버그는 아님): `HIDDEN_NIGHT_ACTIVITY`의 "심야"
> 시간대는 실제 코드에서 `config`를 참조하지 않고 2~5시를 하드코딩하고
> 있다. `DailySummaryEngine`의 "심야 사용시간" 집계도 마찬가지로 1~5시를
> 하드코딩. `config.nightStartHour/nightEndHour`를 바꿔도 이 두 곳엔
> 반영되지 않는다 — 코드를 고칠 때 주의.

## 2.3 `IncidentDetector` — 14가지 사건 판정표

`class IncidentDetector(config, zoneId)`, 공개 메서드는 딱 하나:
`fun detectDay(sessions: List<UsageSession>): List<DetectedIncident>`.

내부적으로 모든 세션을 쭉 훑으며 아래 각 판정 함수를 실행하고, 전부 모은
뒤 `resolve()`(2.5절)로 걸러서 최종 리스트를 만든다.

| 타입 | 트리거 조건(정확한 로직) | 등급 경계 | 저장되는 metrics |
|---|---|---|---|
| **QUICK_EXIT** | 앱별: `durationMs <= shortOpenMs`(5초)인 방문이 3회 이상 | count≥40 LEGENDARY, ≥20 EPIC, ≥10 RARE, 그 외 NORMAL | `count` |
| **REENTRY** | 앱별: 연속 방문 쌍의 갭이 `0~30초` | `count≥30` 또는 `(count≥10 && 평균갭≤5초)` → LEGENDARY; count≥15 EPIC; count≥5 RARE; 그 외 NORMAL | `count`, `avgGapMs` |
| **ESCAPE_FAILED** | 앱별: 15분 윈도우 안에서 재실행(reopens)이 3회 이상 연속 | reopens≥10 & 윈도우≤15분 LEGENDARY; reopens≥6 & 윈도우≤10분 EPIC; 그 외 RARE | `reopens`, `windowMs` |
| **REGULAR** | 앱별: 하루 총 방문 30회 이상 | 100회+ LEGENDARY, 60회+ EPIC, 그 외 RARE | `opens` |
| **HUNDRED_VISITS** | REGULAR와 같은 앱별 루프에서 80회 이상일 때 추가 발생(REGULAR의 "잭팟" 버전) | 100회+ LEGENDARY, 그 외 EPIC | `opens` |
| **FIRST_CONTACT** | 오늘 가장 이른 "잠금해제 세션"의 첫 방문이 잠금해제 10초 이내 시작 | 3초 이내 EPIC; 5초 이내 RARE; 그 외 NORMAL | `afterUnlockMs` |
| **RETURN_TO_START** | 세션별: 방문 4개 이상, 첫 앱==마지막 앱, 서로 다른 앱 3개 이상, 세션 10분 이하 | 방문 10회+ LEGENDARY, 7회+ EPIC, 그 외 RARE | `visits`, `uniqueApps` |
| **PATROL** | 세션별: 3분 이내, 앱 종류 5개(`patrolRareApps`) 이상 | 앱 12개+ LEGENDARY, 8개+(`patrolEpicApps`) EPIC, 그 외 RARE | `uniqueApps`, `switches`, topPackage |
| **APP_WANDERING** | 세션별: 10분 이내, 전환 8회(`wanderingRareSwitches`) 이상 | 전환 20회+ LEGENDARY; 12회+ & 평균체류≤30초 EPIC; 그 외 RARE | `switches`, `avgStayMs`, topPackage |
| **NIGHT_PATROL** | 세션별: 시작 시각이 1~5시, 앱 3개 이상 | 앱8+ & 30분+ LEGENDARY; 앱5+ & 15분+ EPIC; 그 외 RARE | `uniqueApps`, `durationMs`, topPackage |
| **DIGITAL_LOST** | RETURN_TO_START와 같은 "제자리 복귀" 모양 + 앱8개+, 전환12+, 10분 이하 (**더 복잡한 버전의 RETURN_TO_START**) | 앱10+ & 전환18+ LEGENDARY, 그 외 EPIC (RARE 단계 없음) | `uniqueApps`, `switches`, topPackage |
| **HIDDEN_LOOP** | 세션별: 5분 이내, 전환 12회(`hiddenLoopSwitches`) 이상, 세션 내 가장 많이 오간 "상위 2개 앱"을 자동 선정 | 항상 `Rarity.HIDDEN` (등급 단계 없음) | `switches`; primary/secondaryPackage = 그 2개 앱 |
| **DAWN_SURVIVOR** | 세션별: 시작 시각 3~5시, 20분 이상 지속 | 30분+ 또는 끝난 시각이 4시+ → LEGENDARY, 그 외 EPIC (더 낮은 단계 없음) | `durationMs`, topPackage |
| **HIDDEN_NIGHT_ACTIVITY** | 하루 전체: 2~5시 시작 잠금해제 세션 5개 이상, 그 중 80%가 2분 이하로 짧음, 총 사용시간 15분 이하, 서로 다른 앱 3개 이상 | 항상 `Rarity.HIDDEN` | `unlockSessions`, `totalUsageMs`, `uniqueApps`, topPackage |

### 점수 공식

```
score = baseScore(등급) + metricBonus
baseScore: NORMAL 10 / RARE 30 / EPIC 60 / LEGENDARY 100 / HIDDEN 200
           (SPECIAL 300은 여기선 죽은 코드 -- IncidentAnalyzer가 직접 점수를 매김,
            exhaustive when을 컴파일시키기 위해서만 존재)
metricBonus: 각 metric 값을
             - 60,000(ms) 넘으면 "분 단위"로 보고 value/60000, 최대 20
             - 아니면 "횟수"로 보고 value 그대로, 최대 20
             이렇게 변환한 값들을 다 더해서, 최종 합을 최대 50으로 캡
```

즉 **같은 등급이라도 수치가 극단적일수록 점수가 더 높아서**, 등급 캡에
걸릴 때 어느 사건이 살아남는지에 영향을 준다.

### HIDDEN_LOOP의 "상위 2개 앱" 완화 (실기기 피드백 이력)

원래는 "세션 전체가 정확히 2개 앱으로만 이루어져야 함"이었는데, director가
실기기에서 일부러 두 앱을 번갈아 켜봐도 거의 안 터진다고 보고 — 이유는
**백 버튼/최근 앱 전환으로 돌아갈 때마다 기기 홈런처가 순간적으로
foreground에 잡혀서, 2개 앱 패턴이 실제론 "앱 A → 런처 → 앱 B → 런처 →..."
형태의 4개 앱 패턴으로 보였기 때문** (이건 `UsageEventCollector`에서 홈런처
자체를 필터링해서 해결 — 2.0절 이전 단계). 그 다음 조건 자체도 "세션에서
가장 많이 오간 상위 2개 앱"을 고르는 걸로 완화했고, 최소 전환 수도 처음엔
6이었다가 "평범한 멀티태스킹에서도 너무 쉽게 터진다"는 이유로 12로 올라감.

## 2.4 `DailySummaryEngine` — "기록" 탭의 순수 숫자

`class DailySummaryEngine(zoneId)`, `fun build(sessions): DailyUsageSummary`.

사건 판정과 별개로, 그날 하루의 **담백한 통계**(사건/등급 얘기 없이)를
계산한다: `totalUsageMs`(모든 방문 시간 합), `openCount`(방문 수),
`switchCount`(세션별 switches 합), `uniqueApps`, `unlockSessions`,
`nightUsageMs`(1~5시, 하드코딩), `topPackages`(사용시간 상위 5개).

## 2.5 `resolve()` — "오늘 어떤 카드가 실제로 뜨는가"

`detectDay()`가 모은 원시 판정들을 그대로 다 보여주면 하루에 수십 장이
나올 수 있다. `resolve()`가 이걸 추려서 최종 리스트를 만든다:

1. `(type, primaryPackage)`로 묶어서 가장 점수 높은 것만 남김 (같은
   "인스타그램 QUICK_EXIT"이 중복되지 않게; 다른 앱이면 별개 카드로 유지).
2. 살아남은 각 사건에, 시간대가 겹치면서 점수가 같거나 낮은 다른 사건을
   최대 3개까지 `related`로 붙임(참고 정보, 별도 카드로 보여지진 않음).
3. **등급별로 독립된 캡**을 적용 (공유 풀이 아님!): HIDDEN 1장, LEGENDARY
   1장, EPIC 2장, RARE 2장, NORMAL 3장. 등급별로 따로 정렬 후 자름.
4. 다시 한번 중복 제거 + 점수 내림차순 정렬 → 이게 그날의 최종 카드 목록.

> **이 캡이 "등급별 독립"인 이유 (director 피드백 직접 인용)**:
> "아직도 레전더리랑 에픽이 잘나오네;; 역으로 노멀이랑 레어는 잘
> 안나오는거아니야?" — 원래는 HIDDEN/LEGENDARY를 **캡 없는** "special"
> 버킷에, NORMAL/RARE/EPIC을 하나의 공유 버킷(캡 3)에 넣고 점수로만
> 걸렀었는데, EPIC의 baseScore(60)가 RARE(30)/NORMAL(10)보다 항상
> 압도적으로 높아서 EPIC 하나가 그날의 NORMAL/RARE를 전부 밀어낼 수
> 있었음. 지금처럼 등급별로 독립된 캡을 두면 한 등급이 다른 등급을
> 밀어낼 수 없다(단, "그 등급이 실제로 감지됐을 때"만 — 캡은 상한선이지
> 보장이 아니다).

## 2.6 (v0.150에서 수정됨) `core` 테스트가 한동안 CI에서 전혀 돌지 않고 있었다

이 문서 초안을 쓰던 중 직접 Gradle로 재현해서 발견하고, 같은 작업에서
바로 고친 이슈를 기록으로 남긴다 — 레포 문서들(과거
`releases/MANIFEST.md`/`docs/DEVELOPMENT_HISTORY.md`의 여러 항목 포함)이
암묵적으로 전제하던 것과 실제 동작이 달랐다:

> `gradle :core:test`는 `DetectorRegression.kt`/`DetectorSmoke.kt`의
> `check()` 로직을 전혀 실행하지 않고 있었다.

이유: 두 파일이 `@Test`/JUnit 애노테이션이 전혀 없는 평범한 `main()`
함수였기 때문. `core/build.gradle.kts`엔 테스트 프레임워크 의존성이
아예 없었고, Gradle의 표준 `test` 태스크는 인식 가능한 프레임워크로
애노테이션된 것만 실행하므로 이 두 파일은 컴파일만 되고 절대 실행되지
않는 상태였다.

검증한 방법: `core/`를 격리된 standalone Gradle 프로젝트로 복사해서
(네트워크 정책상 리포 루트에서 바로 `gradle :core:test`를 돌리면
`com.android.application` 플러그인 해석에 `dl.google.com`이 필요해 막힘)
`gradle test`를 실행 → "0 tests, 0 failures"로 성공 처리됨을 확인.
그 다음 `JavaExec` 태스크를 임시로 추가해 `DetectorRegression.main()`/
`DetectorSmokeKt.main()`을 직접 호출해봤더니, `DetectorSmoke`는 통과했지만
`DetectorRegression`은 `testHiddenLoop()`에서 실패했다 — 그 시나리오
(a/b/a/b/a/b/a, 전환 6회)가 이 문서 2.3절의 `hiddenLoopSwitches` 현재
기본값(12)을 만족 못 했다(이 테스트가 작성된 뒤 실제 임계값이 6→12로
올라갔는데 테스트 데이터가 갱신되지 않았던 것). 나머지 4개 체크는 전부
통과.

이게 왜 중요했는가: 이 발견 이전엔 "core의 자체 단위 테스트가
통과했다"는 문장이 CI 성공과 함께 여러 번 언급됐는데, 그건 "컴파일이
성공했다"는 뜻이었을 뿐 "검증 로직이 실행되어 통과했다"는 뜻이
아니었다. `Rarity.SPECIAL`을 enum 끝에 추가하는 것처럼 ordinal 비교에
민감한 변경을 할 때도, 그 상태로는 `DetectorRegression`이 실제로 그
비교를 재검증해주지 않고 있었다.

고친 내용 (`core/build.gradle.kts` + 두 파일):
- `core/build.gradle.kts`에 `testImplementation(kotlin("test"))` 추가 —
  일반 `kotlin("jvm")` 모듈에서 `kotlin("test")`는 별다른 설정 없이도
  JUnit4 기반(`kotlin-test-junit`)으로 해석되므로 `useJUnitPlatform()`
  호출조차 필요 없었다.
- `DetectorRegression.kt`: `object` + `@JvmStatic fun main()`을
  `class DetectorRegressionTest`로 바꾸고, 각 `private fun test*()`를
  공개 `@Test fun ...()`로 전환(로직/`check()` 그대로).
- `DetectorSmoke.kt`: 최상위 `fun main()`을
  `class DetectorSmokeTest { @Test fun detectsReentryAndReturnToStart() }`로
  전환.
- `testHiddenLoop()`의 시나리오를 7개 방문(전환 6회) → 14개 방문(전환
  13회)으로 늘려서, 실제 임계값(12)을 경계선 아슬아슬하게가 아니라
  여유 있게 넘기도록 갱신. 방문 간격은 그대로라 윈도우(5분) 안에도
  충분히 들어간다(13×5초+4초=69초).

재검증: 같은 standalone 복사본에 이 변경을 전부 적용하고 `gradle
test`를 다시 실행 → "6 tests, 0 failures"(`DetectorRegressionTest` 5개
+ `DetectorSmokeTest` 1개) 확인 후, 실제 레포 파일에 동일하게 반영.

## 2.7 `IncidentCatalog` — "존재하는 모든 사건 타입" 목록

`object IncidentCatalog { val all: List<IncidentDefinition> }` — 각
`IncidentDefinition(type, hidden, shareRecommended)`. `NativeBridge.
analyzeToday()`가 보관함 화면의 `archive.items`를 만들 때 이 리스트를
그대로 순회한다. **이 리스트는 `IncidentType` enum과 별개로 손으로
유지되는 목록이라서, enum에 새 타입을 추가해도 자동으로 여기 들어오지
않는다** — 실제로 `CHRISTMAS_SPECIAL`을 추가했을 때 이 목록에 넣는 걸
깜빡해서 보관함 화면에 칸 자체가 안 뜨는 버그가 있었다(이번 세션에
발견/수정). `DailyReportEngine.kt`는 이미 읽은 `02_core_detection_engine.md`
범위 밖이라 `01_architecture_overview.md`에서 다뤘던 대로 "하루 중 대표
카드 + 통계"를 뽑는 아주 작은 클래스다 — `cards.sortedWith(점수
내림차순, 등급 내림차순, 지속시간 내림차순)`로 정렬해서 `representative
= 첫 번째`로 뽑는 게 전부.

## 다음

- 이 `DetectedIncident`들이 실제로 어떻게 수집되고 Room DB에 저장되는지
  → `03_data_persistence_layer.md`
- `Rarity`/`IncidentType` enum 자체의 ordinal 안전성 규칙 → 
  `09_how_to_study_this_codebase.md`의 "흔한 버그 패턴" 섹션
