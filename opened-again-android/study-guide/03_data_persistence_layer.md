# 03. `app/data` — 사용량 수집 + Room 영속화 레이어

> 대상 파일: `app/src/main/java/com/howling/openedagain/data/`의
> `AppDatabase.kt`, `HistoryDao.kt`, `DayHistoryEntity.kt`,
> `DiscoveryEntity.kt`, `HistoryRepository.kt`, `UsageEventCollector.kt`,
> `AppTrackingPrefs.kt`, 그리고 최상위 `AppPrefs.kt`.

이 레이어는 "**안드로이드의 실제 사용량 API를 읽는 유일한 지점**"과
"**결과를 기기에만 영구 저장하는 유일한 지점**" 두 가지 역할을 한다.
`core` 모듈은 안드로이드를 전혀 모르므로, 그 경계가 바로 여기다.

## 3.1 `UsageEventCollector` — 안드로이드 API를 만지는 유일한 곳

```kotlin
class UsageEventCollector(private val context: Context)
fun collect(startMs: Long, endMs: Long, applyUserExcludes: Boolean = true): List<AppUsageEvent>
```

`UsageStatsManager.queryEvents()`로 원시 OS 이벤트를 읽어서 `core.
AppUsageEvent`로 변환한다. 변환 매핑:

| 안드로이드 이벤트 | core `EventType` |
|---|---|
| `ACTIVITY_RESUMED` | `FOREGROUND` |
| `ACTIVITY_PAUSED` | `BACKGROUND` |
| `SCREEN_INTERACTIVE` | `SCREEN_ON` |
| `SCREEN_NON_INTERACTIVE` | `SCREEN_OFF` |
| `KEYGUARD_HIDDEN` | `UNLOCK` |
| 그 외 전부 | 스킵 |

필터링 2종류가 여기서 일어난다:
1. **기기의 기본 홈런처 패키지는 무조건 제외** (toggle 불가) — 앱
   전환 중에 런처가 잠깐 foreground로 잡히는 걸 "앱 전환"으로
   오인하지 않기 위함 (2.3절 HIDDEN_LOOP 완화 이력 참고).
2. `applyUserExcludes=true`일 때만 `AppTrackingPrefs`가 제외하라고
   한 패키지도 제외 (FOREGROUND/BACKGROUND 이벤트에만 적용).

`applyUserExcludes=false`는 **설정의 "추적 앱 관리" 목록을 만들 때만**
쓴다 — 이미 제외된 앱도 그 목록엔 보여야 다시 켤 수 있으니까.

> **실기기에서만 드러난 버그 (v0.88)**: 44번 전환한 진짜 HIDDEN_LOOP
> 시도가 한 번도 안 터짐 → 원인은 백 버튼/최근 앱으로 돌아갈 때마다
> 기기 홈런처가 순간 foreground로 잡혀서, "앱 A ↔ 앱 B" 2개 패턴이
> 내부적으론 "A → 런처 → B → 런처 → ..." 4개 패턴으로 보였기 때문.
> HIDDEN_LOOP뿐 아니라 "정확히 N개 앱" 류 조건을 쓰는 모든 타입
> (PATROL, NIGHT_PATROL, APP_WANDERING, DIGITAL_LOST, RETURN_TO_START)에
> 동시에 영향을 주던 버그라, **한 군데(이 수집기)에서 한 번만 고쳤다** —
> 타입별로 패치하지 않은 것.

## 3.2 `AppTrackingPrefs` — "이 앱은 추적할지 말지" 결정

Director가 하드코딩된 시스템앱 블록리스트를 거부함("내폰은 그러한데
다른 폰은 다른게 떠있고 다들 각자니까 힘든거야") — 대신:

- **기본값**: 안드로이드 `FLAG_SYSTEM`/`FLAG_UPDATED_SYSTEM_APP`으로
  판별되는 시스템 앱은 기본 제외, 나머지는 기본 포함.
- **사용자가 명시적으로 뒤집은 것만** SharedPreferences에 저장
  (`app_toggle_included`/`app_toggle_excluded` 두 개의 `Set<String>`).

```kotlin
object AppTrackingPrefs {
    fun isSystemApp(context, packageName, cache=null): Boolean
    data class Overrides(val included: Set<String>, val excluded: Set<String>)
    fun loadOverrides(context): Overrides
    fun isExcluded(context, packageName, cache=null): Boolean          // 매번 prefs 읽음
    fun isExcluded(overrides, context, packageName, cache=null): Boolean // prefs 한 번만 읽고 재사용 (성능)
    fun setOverride(context, packageName, included: Boolean)
}
```

판정 우선순위: 명시적 `included` > 명시적 `excluded` > `isSystemApp()`
기본값.

> **SharedPreferences 함정 (주석 인용)**: `Set<String>`을 `putStringSet`
> 할 땐 **반드시 새 Set 객체**를 넘겨야 한다 — 기존 Set을 그 자리에서
> `.add()`/`.remove()`해서 재사용하면 **쓰기가 조용히 no-op될 수 있다**
> (SharedPreferences 구현이 레퍼런스 동일성으로 "변경 없음"을 오판).

**성능 패턴**: `UsageEventCollector.collect()`는 이벤트 하나마다
SharedPreferences를 다시 읽지 않도록, `Overrides`를 **collect() 호출당
한 번만** 로드해서 넘겨준다 (`isExcluded(overrides, ...)` 오버로드).

## 3.3 Room 스키마 — 테이블 2개

```kotlin
@Database(entities = [DayHistoryEntity::class, DiscoveryEntity::class], version = 1)
abstract class AppDatabase : RoomDatabase() { abstract fun historyDao(): HistoryDao }
```

### `day_history` 테이블 (`DayHistoryEntity`)
하루에 한 행. **`date`는 기기의 로컬 캘린더 날짜("YYYY-MM-DD")여야
한다 — UTC면 안 됨.** (v0.140 버그: UTC로 키를 만들었더니 한국시간
자정~오전9시 사이엔 아직 UTC로는 "어제"라서, 그 시간에 앱을 열면 짧은
부분 통계가 어제 전체 기록을 덮어써버렸다. 지금은 `IncidentAnalyzer.
localDateKey()`/JS의 `todayKey()`와 반드시 같은 로컬 날짜 규칙을 써야
한다.) `topPackages`는 **일부러 저장 안 함** — "가장 많이 쓴 앱"은
항상 오늘 것만 보여주므로 과거 날짜 조회 시 재계산할 필요가 없다.

### `discovery` 테이블 (`DiscoveryEntity`)
`(type, rarity)` 조합 하나를 한 번이라도 발견했으면 행 하나
(`primaryKeys=["type","rarity"]`). `firstSeenAt` 타임스탬프가 있지만
UI에 아직 안 쓰임(미래용). **같은 조합을 또 발견해도 덮어쓰지 않음**
(`OnConflictStrategy.IGNORE`) — 처음 발견한 시각이 보존됨.

### `HistoryDao`
모든 메서드가 **일반 블로킹 호출**(`suspend` 아님) — Room은 메인/UI
스레드에서의 블로킹만 금지하는데, 이 DAO를 호출하는 쪽(`NativeBridge`의
모든 `@JavascriptInterface` 메서드)은 애초에 WebView의 JS 브릿지
스레드에서 돌아서 UI 스레드가 아니기 때문에 코루틴/Flow가 전혀 필요
없다.

```kotlin
@Upsert fun upsertDay(day: DayHistoryEntity)
@Query("SELECT * FROM day_history ORDER BY date DESC LIMIT :limit") fun recentDays(limit: Int): List<DayHistoryEntity>
@Query("DELETE FROM day_history") fun clearDays()
@Insert(onConflict = OnConflictStrategy.IGNORE) fun insertDiscoveriesIfNew(discoveries: List<DiscoveryEntity>)
@Query("SELECT * FROM discovery WHERE type=:type AND rarity=:rarity LIMIT 1") fun getDiscovery(type, rarity): DiscoveryEntity?
@Query("SELECT COUNT(*) FROM discovery WHERE type=:type") fun countDiscoveriesForType(type): Int
@Query("SELECT COUNT(*) FROM discovery") fun discoveryCount(): Int
@Query("SELECT * FROM discovery") fun allDiscoveries(): List<DiscoveryEntity>
@Query("SELECT * FROM discovery WHERE firstSeenAt >= :sinceMs ORDER BY firstSeenAt DESC") fun discoveriesSince(sinceMs): List<DiscoveryEntity>
@Query("DELETE FROM discovery") fun clearDiscoveries()
```

`insertDiscoveriesIfNew`는 **배치 삽입**(한 트랜잭션) — 예전엔 사건마다
한 번씩 INSERT하던 걸 리스트 통째로 넘기게 고쳤다 (성능 개선).

## 3.4 `HistoryRepository` — 나머지 모든 코드가 쓰는 단일 창구

```kotlin
class HistoryRepository(context: Context) {
    fun record(incidents: List<DetectedIncident>)                 // discovery 테이블에 기록
    fun isDiscovered(type, rarity: Rarity? = null): Boolean
    fun count(): Int
    fun weeklyHighlight(sinceMs: Long): DiscoveryEntity?           // 최근 7일 내 "새로" 발견한 것 중 최고 등급
    fun reset()                                                    // 둘 다 테이블 비움
    fun recordDay(date, summary, totalIncidents, hiddenCount, legendaryCount)
    fun toHistoryJson(dayLimit: Int = 400): JSONObject             // JS가 기대하는 옛 localStorage 모양 그대로 재구성
}
```

`weeklyHighlight()`는 **이번 주에 새로 발견한 것만** 하이라이트로 띄운다
— 베테랑 유저가 이번 주에 새로 찾은 게 없으면 하이라이트 자체가 안
뜸(예전 발견을 재탕해서 보여주지 않음).

`toHistoryJson()`이 중요한 이유: v0.70 이전엔 JS의 `state.history`가
localStorage에 직접 저장됐었는데, 지금은 **Room이 유일한 진짜 저장소**고
JS는 시작할 때 `NativeBridge.getHistory()`로 이 메서드가 만든 JSON을
받아서 메모리에 캐시만 한다. JSON 모양을 예전 localStorage 구조와
**똑같이** 유지했기 때문에, `weekRecap()`/`archive()` 같은 기존 JS
코드는 "데이터를 어디서 받아오는지"만 바뀌고 그 데이터를 다루는 코드는
안 바뀌었다.

## 3.5 호출 그래프 (누가 이 레이어를 쓰는가)

```
MainActivity.onCreate()
  └─ HistoryRepository(this) 생성 (포그라운드 경로 전용 인스턴스)
       └─ NativeBridge(..., history, ...) 생성자에 전달

IncidentCheckWorker.doWork()
  └─ HistoryRepository(context) 를 따로 또 생성 (백그라운드 경로 전용 인스턴스)

IncidentAnalyzer.analyzeToday()/debugSessionsToday()/knownPackages()
  └─ UsageEventCollector(context).collect(...) 호출 (3군데)

NativeBridge.getTrackedApps()/setAppTracked()
  └─ AppTrackingPrefs.loadOverrides/isSystemApp/isExcluded/setOverride 직접 호출
```

즉 `HistoryRepository`는 **생성 지점이 정확히 2곳**이다 — 포그라운드
(MainActivity)용 하나, 백그라운드 워커용 하나. 각자 Room DB 커넥션을
독립적으로 열지만, 같은 물리 DB 파일을 보므로 데이터는 하나로 합쳐진다.

## 3.6 `AppPrefs.kt` — SharedPreferences 파일 이름 통일

```kotlin
fun Context.appPrefs(): SharedPreferences =
    getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
```

`NativeBridge`/`ReviewPromptManager`/`IncidentAnalyzer`/
`IncidentCheckWorker`/`DailyReminderReceiver`에 흩어져 있던
`getSharedPreferences("app_prefs", ...)` 리터럴 3곳 이상을 이 확장
함수 하나로 통일한 것.

> **헷갈리기 쉬운 점**: `AppTrackingPrefs`도 **같은** `"app_prefs"`
> 파일을 쓰지만, 자기만의 별도 `prefs()` 헬퍼로 직접 열어서 쓴다 — 같은
> 파일, 서로 다른 접근 경로 두 개. 키 이름이 겹치지만 않으면 문제는
> 없지만(`app_toggle_included`/`app_toggle_excluded` vs. `language`,
> `todays_card_*` 등), "이 설정이 어디 저장되는지" 추적할 때 이 사실을
> 모르면 왜 두 군데서 같은 파일을 여는지 헷갈릴 수 있다.

## 3.7 전체 흐름 한 번 더 (원시 이벤트 → Room 행)

1. `UsageEventCollector.collect()` → `List<AppUsageEvent>`
2. `core.SessionBuilder.build()` → `List<UsageSession>`
3. `core.IncidentDetector.detectDay()` → `List<DetectedIncident>`
4. `IncidentAnalyzer.analyzeToday()`가 여기에 크리스마스 카드를
   끼워 넣은 뒤 `HistoryRepository.record(incidents)` 호출
   → `discovery` 테이블에 **배치**로 upsert (이미 있던 조합은
   `firstSeenAt`을 안 건드리고 무시)
5. 같은 호출에서 `HistoryRepository.recordDay(...)`도 호출됨
   → `day_history` 테이블에 **그날 행 하나**를 upsert (매번 덮어씀 —
   하루를 여러 번 분석해도 그날의 "지금까지 최선의 결과"로 갱신)

`discovery`와 `day_history`는 **서로 완전히 독립된 테이블**이고,
`analyzeToday()` 한 번 호출에 둘 다 쓰기가 일어난다는 걸 기억해두면
"기록이 어디 저장되는지" 헷갈리지 않는다.

## 다음

- 이 레이어를 "앱이 안 켜져 있을 때" 누가 호출하는지 →
  `04_app_lifecycle_and_background_jobs.md`
- `HistoryRepository.toHistoryJson()`이 만든 JSON을 JS가 정확히 어떻게
  쓰는지 → `07_frontend_index_html.md`
