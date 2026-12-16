# 04. 앱 생명주기 + "앱이 안 켜져 있을 때" 동작하는 것들

> 대상 파일: `MainActivity.kt`, `BootReceiver.kt`, `ReminderScheduler.kt`,
> `IncidentCheckScheduler.kt`, `IncidentCheckWorker.kt`,
> `ReviewPromptManager.kt`, `AdManager.kt`, `BillingManager.kt`

## 4.1 `MainActivity` — WebView 하나를 띄우는 유일한 액티비티

이 앱엔 액티비티가 **이거 하나뿐**이고, Fragment도 전혀 없다.
`class MainActivity : Activity()` — `AppCompatActivity`도 아니고, 이
프로젝트엔 AndroidX AppCompat 의존성 자체가 없다.

`onCreate()`가 하는 일, 순서대로:

1. **시스템 바 색상 처리** (SDK 버전별 분기): API 35+(targetSdk)는
   투명 엣지투엣지(`setDecorFitsSystemWindows(false)`), 그 아래는 전부
   `#FAF6ED`(`AppTheme`/`index.html`의 `.app` 배경색과 동일)로 불투명
   —API 35가 "불투명 바 옵션 자체를 허용 안 하는" 유일한 구간이라서
   이런 분기가 생김.
2. `billingManager`(ads-removed 콜백 → `adManager.onAdsRemoved()`),
   `adManager`(`billingManager.isAdsRemoved()`를 **람다로** 읽어서 항상
   최신값 반영), `reviewPromptManager` — 이 순서로 생성.
3. **WebView 구성**: `javaScriptEnabled=true`, `domStorageEnabled=true`,
   `allowFileAccess=true`, `textZoom=100`(기기 접근성 글꼴 크기 설정이
   고정 px 아이콘은 안 키우면서 텍스트만 키워서 비율이 깨지는 걸 막음),
   `overScrollMode=OVER_SCROLL_NEVER`, 그리고 결정적으로:
   ```kotlin
   webView.addJavascriptInterface(NativeBridge(...), "OpenedAgainNative")
   ```
   이 한 줄이 JS에서 `window.OpenedAgainNative`(= `N`)로 접근하는 그
   객체를 만든다. 마지막으로 `loadUrl("file:///android_asset/index.html")`.
4. **네이티브 뷰 계층 구성**: 세로 `LinearLayout` 루트 = WebView를 담은
   `FrameLayout`(weight=1) + 그 아래 `bannerContainer`(처음엔 GONE).
   WebView 위에 겹쳐진 `nativeAdOverlay`는 `AdManager.showExitAd()`가
   HTML placeholder `<div>`와 정확히 같은 위치에 네이티브 광고 뷰를
   올리기 위한 투명 레이어.
5. **윈도우 인셋 리스너**: 시스템 바 하단 인셋을 읽어서 (a)
   `bannerContainer`에 패딩, (b) `webView.requestLayout()`(형제 뷰 크기
   변경에 WebView가 안 알아서 반응하는 문제 — WebView의 알려진
   특이사항), (c) `adManager.onSystemBarsBottomChanged(...)`(아래
   4.4절의 "이중 여백" 문제 참고).
6. 뷰 붙이고 `adManager.init()`/`billingManager.start()` 호출.
7. **API 33+에서 진짜 `OnBackInvokedCallback` 등록** — 구식
   `onBackPressed()` 오버라이드는 33 미만에서만 쓰이는 폴백(33+에선
   조건부로 no-op).
8. `onResume()`: `window.onNativeResume&&window.onNativeResume()`을 JS에
   평가시켜서, "설정 화면에서 사용량 접근 권한 켜고 돌아옴" 같은 걸 JS가
   감지하게 해줌.
9. `handleBackPress()`: 먼저 JS한테 물어봄
   (`window.onNativeBackPressed?.()??false`) — JS가 처리할 게 있으면
   `true` 리턴(보통 종료-확인 시트를 염). JS가 `false`를 리턴해야만
   `webView.canGoBack()`/`goBack()`/`finish()`로 진행.

> **뒤로가기 버튼은 3라운드에 걸쳐 고쳐진 기능**(v0.43→v0.44→v0.48)이다
> — Playwright로는 JS의 `onNativeBackPressed()` 호출 경로만 테스트할 수
> 있어서 "고쳐진 것처럼" 보였지만, API 33+에서 진짜 `OnBackInvokedCallback`을
> 등록하지 않으면 실기기에서 여전히 깨져 있었다. 배너/광고 레이아웃도
> 비슷하게 3번의 실기기 전용 수정(v0.73 네비바 겹침 → v0.75 WebView
> 형제뷰 리사이즈 반응 안 함 → v0.77 세이프에어리어 인셋 이중 예약)을
> 거쳤다 — **"네이티브 레이아웃 버그는 실기기 없이는 검증이 안 된다"의
> 좋은 예시들.**

## 4.2 "앱이 안 켜져 있을 때" 돌아가는 3가지 독립 메커니즘

전부 결국 같은 `IncidentAnalyzer`/`HistoryRepository` 파이프라인으로
수렴하지만, OS 레벨에서는 서로 완전히 다른 장치다.

```
┌──────────────────────────────────────────────────────────────┐
│ ① ReminderScheduler (AlarmManager, 하루 1회, 사용자가 고른 시각)│
│    → DailyReminderReceiver 발화                               │
│    → 이미 캐시된 "오늘의 카드" 이름만 읽어서 알림 (분석 자체를   │
│      다시 돌리지 않음!)                                        │
│    → 재부팅 시 꺼짐 → BootReceiver가 재예약해야 함              │
├──────────────────────────────────────────────────────────────┤
│ ② IncidentCheckScheduler (WorkManager, 4시간마다 주기 실행)    │
│    → IncidentCheckWorker 발화                                 │
│    → analyzeToday() 파이프라인을 "진짜로" 다시 돌리는 유일한    │
│      백그라운드 경로                                            │
│    → 오늘 사건 수가 전에 알린 것보다 늘었으면 별도 알림 발화     │
│    → WorkManager 자체 DB가 재부팅 생존 → BootReceiver 불필요    │
├──────────────────────────────────────────────────────────────┤
│ ③ BootReceiver (BOOT_COMPLETED)                                │
│    → ①만 재예약(ReminderScheduler.rescheduleIfEnabled)         │
│    → ②는 재부팅에도 알아서 살아남으므로 할 일 없음              │
└──────────────────────────────────────────────────────────────┘
```

**①과 ②는 설정 화면의 토글 하나로 같이 켜지고 같이 꺼진다** —
`NativeBridge.scheduleDailyReminder()`/`cancelDailyReminder()`가 둘 다
한꺼번에 호출. "알림을 원하는가"는 사용자 입장에서 하나의 결정이지,
두 개의 헷갈리는 설정 항목으로 나눌 일이 아니라는 director의 판단.

### `ReminderScheduler.kt`

```kotlin
const val CHANNEL_ID = "daily_reminder"  // ②의 알림과도 채널 공유(시스템 설정에서 하나로 관리)
fun isEnabled(context): Boolean
fun ensureChannel(context)               // 멱등
fun schedule(context, hour=21, minute=0)
fun cancel(context)
fun rescheduleIfEnabled(context)         // BootReceiver 전용
```

`AlarmManager.setInexactRepeating`을 쓴다 — WorkManager가 아닌 이유는
별도 의존성이 필요 없고 "하루 한 번"엔 WorkManager의 Doze 인지 배칭이
굳이 필요 없어서. 기본 시각은 21:00이었다가, director 피드백("유저가
정하는게 좋다고 생각함")으로 사용자가 직접 고르는 값으로 바뀌고 21:00은
최초 기본값으로만 남음.

### `IncidentCheckScheduler.kt` / `IncidentCheckWorker.kt`

```kotlin
const val UNIQUE_WORK_NAME = "incident_check"  // private 아님 -- 디버그 진단 도구가 이 이름으로 WorkManager를 조회함
fun schedule(context)  // Constraints(배터리 부족 아닐 때) + 4시간 주기
fun cancel(context)
```

`IncidentCheckWorker.doWork()` 순서:
1. **early-return보다 먼저** 디버그 타임스탬프를 SharedPreferences에
   기록(`KEY_LAST_RUN_AT`) — "워커가 아예 안 불렸다"(Doze에 의해
   연기됨)와 "불렸지만 알림을 안 보냈다"를 구분하기 위한 설계.
2. 사용량 접근 권한이 없거나 알림이 전역으로 꺼져 있으면
   `Result.success()`로 조용히 종료(재시도할 가치 없는 상황).
3. `IncidentAnalyzer(context, history).analyzeToday()` 실행, 결과
   개수를 디버그 prefs에 기록.
4. 오늘 이미 알린 개수(`alreadyNotifiedFor`, 날짜 바뀌면 자동 리셋)보다
   늘었고 2건(`MULTI_THRESHOLD`) 이상이면만 알림 — **같은 숫자로
   4시간마다 반복 알림하지 않음**, 늘어난 만큼만.

> **실기기 버그 사례(v0.92)**: 2건 이상 실제로 쌓였는데도 알림이 한
> 번도 안 옴 — 배터리 제한도 없고 토글도 켜져 있었는데. "워커가
> 아예 안 불렸는지" vs "불렸지만 뭔가에 막혔는지"를 구분할 방법이
> 없어서 못 고치고 있다가, early-return 전에 타임스탬프를 남기는
> 지금 설계가 생긴 계기.

### `BootReceiver.kt`

7줄짜리 `BroadcastReceiver`. `BOOT_COMPLETED`에 반응해서
`ReminderScheduler.rescheduleIfEnabled(context)` 하나만 호출.

## 4.3 `ReviewPromptManager.kt` — "리뷰 남기기"의 실제 동작

```kotlin
fun shouldShowAutoPrompt(): Boolean     // "다음부터 표시 안 함"을 체크 안 했는지
fun setAutoPromptOptedOut()
fun openStoreListing()                 // market://details 시도, 실패하면 웹 URL로 폴백
```

Google Play의 **공식 인앱 리뷰 API**(`ReviewManagerFactory`/
`requestReviewFlow`/`launchReviewFlow`)를 쓰다가, 실기기에서 팝업이
한 번도 안 뜬다는 director 확인을 받고 **완전히 들어냄**. 원인은 이
API 자체의 비공개 쿼터 제한(대부분의 요청을 조용히 스킵) — 이 앱의
버그가 아니었다. 지금은 그냥 Play 스토어 리스팅으로 직접 이동시킨다
(덜 매끄럽지만 항상 작동함).

## 4.4 `AdManager.kt` — 배너 + "종료 모달 안의 네이티브 광고 카드"

두 가지 광고 표면만 있다: (1) 기록/보관함 탭에서만 보이는 작은 배너,
(2) 종료-확인 모달 안에 박힌 네이티브 광고 **카드**(배너 아님).

핵심 메서드:
- `setBannerVisible(visible)` — `isAdsRemoved()`면 무조건 숨김. 보일 때
  마다 `webView.requestLayout()` + `syncWebViewNavInset()` 재호출.
- `onSystemBarsBottomChanged(px)` → `syncWebViewNavInset()`(private) —
  배너가 떠 있으면 0, 아니면 raw 인셋값을 dp로 변환해 JS의
  `window.setNativeNavInset`으로 넘김. **왜 필요한가**: CSS
  `env(safe-area-inset-bottom)`이 예약하는 여백은 네이티브 배너가 이미
  차지한 공간을 자동으로 안 줄여주므로, 이 브릿지 없인 배너 위에
  네비바 높이만큼의 **빈 이중 여백**이 또 생긴다.
- `showExitAd(xDp,yDp,widthDp,heightDp)` — JS가 넘긴 HTML placeholder
  `<div>`의 `getBoundingClientRect()` 좌표에 정확히 맞춰 네이티브
  `NativeAdView`를 겹쳐 그림. **열 때마다 새로 로드**(임프레션 집계를
  단순/정확하게 유지하려고 캐싱 안 함).
- `buildNativeAdView(ad)` — XML 레이아웃 없이 코드로 직접 조립(이
  앱의 전체 UI 컨벤션과 동일), 색상도 index.html의 CSS 변수값을 그대로
  가져다 씀.

> **기능의 모양이 director 피드백으로 바뀐 이력**: v0.65는 종료 시
> 전면(interstitial) 광고였는데, v0.69에서 "종료할때 광고 띄우라는게
> 아니라 종료 메시지 모달에 탭 광고를 놔두면 좋겠다"는 피드백으로
> interstitial 코드를 통째로 들어내고 지금 형태로 교체.

## 4.5 `BillingManager.kt` — "광고 제거" 1회성 구매

```kotlin
const val PRODUCT_ID_REMOVE_ADS = "remove_ads"
fun isAdsRemoved(): Boolean
fun start()                 // BillingClient 연결 → 상품정보 조회 → 기존 구매 복원
fun purchaseRemoveAds()
fun restorePurchases()      // 재설치/새 기기에서도 같은 Play 계정이면 복원
```

Google Play Billing Library **8.x 필수화**(2026년 신규 앱/업데이트
전부 적용) 때문에 7.1.1→8.3.0으로 올라갔고, `queryProductDetailsAsync()`
콜백 모양이 바뀌어서(`.productDetailsList` 프로퍼티 vs 그냥
`List<ProductDetails>`) 코드도 같이 수정됨. **`PRODUCT_ID_REMOVE_ADS`는
Play Console에 똑같은 ID로 상품이 등록되어 있어야 실제 구매가 동작한다**
— 안 그러면 "상품을 사용할 수 없음" 오류.

## 다음

- `NativeBridge`가 노출하는 `@JavascriptInterface` 메서드 전체 목록 →
  `05_native_bridge_reference.md`
