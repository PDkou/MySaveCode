# 05. `NativeBridge.kt` — JS ↔ Kotlin 사이의 "현관문" 전체 목록

> 대상 파일: `app/src/main/java/com/howling/openedagain/NativeBridge.kt`

`index.html`에서 `N.메서드이름(...)`으로 호출하는 **모든** 것은 결국 이
클래스의 `@JavascriptInterface` 메서드다. JS 쪽에서 이 호출들이 어떻게
감싸지는지는 `07_frontend_index_html.md`의 `callNative()` 섹션 참고.

```kotlin
class NativeBridge(
    activity: Activity,
    history: HistoryRepository,
    adManager: AdManager,
    billingManager: BillingManager,
    reviewPromptManager: ReviewPromptManager
)
```
생성자 안에서 `analyzer = IncidentAnalyzer(activity, history)`를 자체
생성한다. 클래스 자체 주석: "여기에 네이티브 전용 기능을 계속 추가해라,
브릿지 객체를 여러 개 만들지 말고."

## 전체 31개 메서드 (파일 순서대로)

| # | 시그니처 | 하는 일 |
|---|---|---|
| 1 | `hasUsageAccess(): Boolean` | `IncidentAnalyzer.hasUsageAccess(activity)`로 위임 |
| 2 | `openUsageSettings()` | 찾아야 할 앱 이름을 알려주는 Toast 표시 후 `ACTION_USAGE_ACCESS_SETTINGS` 실행 (이 설정 화면은 모든 앱을 정렬 없이 한 리스트로 보여줘서, 특정 행을 직접 가리킬 방법이 없음) |
| 3 | `hasNotificationPermission(): Boolean` | `NotificationManagerCompat.areNotificationsEnabled()` — 런타임 권한 체크가 아니라 "실제로 알림이 보이는가"를 물음 (33 미만에서도, 나중에 설정에서 끈 경우도 정확) |
| 4 | `isDebugBuild(): Boolean` | `BuildConfig.DEBUG` — 디버그 전용 "HIDDEN 카드 미리보기" 도구를 켜는 용도 |
| 5 | `debugSessionsToday(): String` | `analyzer.debugSessionsToday()`의 세션 분해 JSON (읽기 전용, 왜 HIDDEN_LOOP가 안 터지는지 직접 보여주는 디버그 도구) |
| 6 | `debugIncidentCheckStatus(): String` | 사용량접근/알림권한/알림채널상태/WorkManager 상태/워커의 마지막 실행 타임스탬프 등 종합 진단 JSON |
| 7 | `requestNotificationPermission()` | API 33+ 전용. "한 번도 안 물어봤는지" 추적해서 처음/재시도 가능할 땐 시스템 다이얼로그, 영구 거부 이후엔 앱 알림 설정으로 딥링크 |
| 8 | `openNotificationSettings()` | `ACTION_APP_NOTIFICATION_SETTINGS` 딥링크 |
| 9 | `analyzeToday(): String` | **메인 분석 호출.** 권한 없으면 `{permission:false}`, 있으면 `{permission:true, summary, report:{...}, archive:{...}}`. `archive.items`는 `IncidentCatalog.all`을 순회해서 만듦 (02_core_detection_engine.md 2.7절의 "손으로 유지되는 목록" 버그가 여기서 터졌었음) |
| 10 | `getHistory(): String` | `history.toHistoryJson()` — JS의 `state.history` 메모리 캐시를 시작 시 채움 |
| 11 | `getRevealShownDate(): String` | "오늘 이미 리빌 애니메이션을 보여줬는지" 플래그 읽기 |
| 11b | `setRevealShownDate(date: String)` | 같은 플래그 쓰기 |
| 12 | `getWeeklyHighlight(): String` | 최근 롤링 7×24시간(달력 주 아님 — 타임존 보정 회피) 내 최고 등급 발견 |
| 13 | `shareIncident(incidentJson, title, punchline, detail, format, lang)` | JSON → `DetectedIncident` 파싱, `ShareCardRenderer.render(...)` 호출 후 공유 (06_share_card_rendering.md 참고). `runCatching`으로 감쌈 |
| 14 | `resetAllData()` | `history.reset()` + 관련 SharedPreferences 플래그 전부 클리어 + `ReminderScheduler`/`IncidentCheckScheduler` **취소까지** (예전엔 리셋해도 알람/워커가 계속 살아있던 버그가 있었음) |
| 15 | `exitApp()` | `activity.finish()` — 종료-확인 시트에서 명시적으로 확인한 뒤에만 도달 |
| 16 | `setBannerVisible(visible: Boolean)` | `adManager.setBannerVisible(visible)` |
| 17 | `isAdsRemoved(): Boolean` | `billingManager.isAdsRemoved()` |
| 18 | `showExitAd(x, y, width, height: Double)` | Double→Float 변환 후 `adManager.showExitAd(...)` |
| 19 | `hideExitAd()` | `adManager.hideExitAd()` |
| 20 | `purchaseRemoveAds()` | `billingManager.purchaseRemoveAds()` |
| 21 | `restorePurchases()` | `billingManager.restorePurchases()` |
| 22 | `exportBackup(json: String)` | JS가 만든 백업 JSON(설정 + 방금 다시 받은 getHistory())을 캐시 파일로 써서 `FileProvider` + 공유 시트 |
| 23 | `scheduleDailyReminder(hour, minute: Double)` | Int로 변환 후 `ReminderScheduler`+`IncidentCheckScheduler` **둘 다** 예약 |
| 24 | `cancelDailyReminder()` | 둘 다 취소 |
| 25 | `shouldShowAutoReviewPrompt(): Boolean` | `reviewPromptManager.shouldShowAutoPrompt()` — 순수 읽기, 뭘 띄우거나 하지 않음 |
| 26 | `dismissAutoReviewPromptForever()` | `reviewPromptManager.setAutoPromptOptedOut()` |
| 27 | `requestReviewManual()` | `reviewPromptManager.openStoreListing()` — 자동 프롬프트 확인 버튼/설정 행/종료모달 버튼 3곳에서 다 이걸 호출 |
| 28 | `setLanguage(lang: String)` | JS의 `state.settings.language`를 네이티브 SharedPreferences로 미러링 (백그라운드 리시버가 JS 상태를 못 읽으므로) |
| 29 | `appLabel(packageName: String): String` | `PackageManager.getApplicationLabel(...)`, 실패 시 빈 문자열 |
| 30 | `getTrackedApps(): String` | "앱 관리" 설정 목록: `{packageName, label, isSystem, included}` 리스트 |
| 31 | `setAppTracked(packageName, included: Boolean)` | `AppTrackingPrefs.setOverride(...)` |

(`incidentToJson(i)`는 `@JavascriptInterface`가 아닌 private 헬퍼 —
`analyzeToday()`의 `cards[]`/`representative`를 비롯해 사건이 JSON으로
건너갈 때마다 재사용되는 공통 포맷: `type, rarity, score, startTime,
endTime, primaryPackage, topPackage, secondaryPackage, metrics,
related[]`.)

## 패턴 몇 가지

- **narrow 패턴**: JS 숫자는 항상 Double로 들어온다(`scheduleDailyReminder`,
  `showExitAd`) — Kotlin 쪽에서 Int/Float로 좁혀야 한다. 과거 Float를
  직접 받다가 브릿지 호출이 깨진 적이 있어서, 지금은 전부 Double로
  받고 narrow하는 게 관례.
- **"둘 다 같이" 패턴**: `scheduleDailyReminder`/`cancelDailyReminder`,
  `resetAllData`처럼 사용자에게는 "하나의 결정"인 게 내부적으론 여러
  하위 시스템을 동시에 다뤄야 할 때, 그걸 다 묶어서 하나의 브릿지
  메서드로 노출한다 — JS가 여러 번 호출해야 하는 구조로 만들지 않음.
- **진단용 메서드들**(`debugSessionsToday`, `debugIncidentCheckStatus`)은
  "왜 안 되는지 보여주는" 읽기 전용 도구 — 실기기 없이는 재현이
  어려운 문제를 director가 직접 보고 판단할 수 있게 하는 용도.
- **`runCatching`**: JSON 파싱이 들어가는 메서드(`shareIncident`)는
  감싸져 있다 — 한때 이게 빠진 유일한 메서드였고, 코드 리뷰에서
  발견되어 고쳐졌다.

## 다음

- 공유 이미지가 이 데이터를 받아서 실제로 어떻게 그려지는지 →
  `06_share_card_rendering.md`
- JS 쪽에서 이 메서드들을 호출하는 `callNative()` 래퍼와 구체적 호출
  지점들 → `07_frontend_index_html.md`
