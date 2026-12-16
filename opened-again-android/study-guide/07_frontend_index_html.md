# 07. `index.html` — 이 앱의 "화면" 전체

> 대상 파일: `app/src/main/assets/index.html` (2,762줄, 함수 101개)
> 하나의 파일 안에 HTML 구조 + `<style>` CSS + `<script>` JS가 전부
> 들어있다. 별도 `.js`/`.css` 파일 없음 — WebView가 `file:///android_
> asset/index.html` 하나만 로드하기 때문에 이렇게 합쳐놓은 것.

## 7.0 이 파일을 보는 기본 틀

**React/Vue 같은 프레임워크가 전혀 없다.** 패턴은 아주 단순한
"**state 객체 하나 + render() 함수 하나**" — 뭔가 바뀌면 `state`의
필드를 직접 바꾸고 `render()`를 다시 부른다. `render()`는 현재 state를
보고 전체 HTML 문자열을 다시 만들어서 `#app` 엘리먼트의 `innerHTML`에
통째로 집어넣는다(가상 DOM 없음, diff 없음 — 매번 전체를 다시 그림).

```js
const state = {
  settings: {...}, onboardStep: 1, tab: 'cases', data: null,
  detailItem: null, revealItem: null, exitConfirmOpen: false,
  history: {days:{}, discoveries:{}, revealShownDate:null},
  weeklyHighlight: null, recordsFilter: null, debugBuild: false, streak: 0
};
function render(){ /* state를 보고 #app.innerHTML을 통째로 재생성 */ }
```

## 7.1 네이티브 브릿지 호출 패턴

```js
function callNative(method, ...args) {
  try { if (N && typeof N[method] === 'function') return N[method](...args) } catch(e) {}
}
```

모든 `N.메서드(...)` 직접 호출을 이 헬퍼 하나로 통일했다 — 예전엔
`try{N&&N.X&&N.X(args)}catch(e){}`가 20곳 가까이 반복돼 있었음. `N`이
없을 수 있는 이유: **미리보기 모드**(`?preview=1` 쿼리 파라미터로
실행될 때, 예를 들어 이 세션에서 스토어 스크린샷을 찍을 때 쓰는
Playwright 헤드리스 브라우저)에선 `window.OpenedAgainNative` 자체가
없다. `preview` 플래그 체크는 `read()` 등 여러 곳에 흩어져 있고,
`N`이 없을 때 쓰는 가짜 데이터가 `demo()` 함수다.

## 7.2 데이터를 받아오는 길

```js
function demo(){ /* 고정된 샘플 데이터 하나 (미리보기/프리뷰 전용) */ }
function read(){
  if (preview || !N) return demo();
  try { return JSON.parse(N.analyzeToday()) }
  catch(e) { return {permission:true, error:true, ...} }  // 네이티브 예외를 demo()와 다르게 표시
}
function loadHistoryFromNative(){ /* N.getHistory()를 state.history에 채움, 시작 시 1회 */ }
```

`read()`가 `demo()`로 폴백하는 건 **미리보기/N 없음**일 때뿐이고,
실제 네이티브 호출이 예외를 던지면 `demo()`와 똑같은 가짜 데이터를
보여주는 게 아니라 **구분되는 에러 상태**를 리턴한다 — "진짜 에러"를
"그냥 미리보기"처럼 숨기지 않기 위한 설계(v0.146 수정 사항).

## 7.3 사건 타입별 텍스트 테이블 — **이 파일이 유일한 원본**

```js
const names  = { QUICK_EXIT: ['5초컷','5秒撤退','5-second exit'], ... };
const punch  = { QUICK_EXIT: ['무엇을 확인했는지는...', ...], ... };
function detail(i){ switch(i.type){ case 'QUICK_EXIT': return l(...문장 조립...); ... } }
```

`names`/`punch`는 `[ko, ja, en]` 3개 언어 고정 배열, `l(ko,ja,en)`
헬퍼가 `state.settings.language`를 보고 하나를 고른다. `detail(i)`는
`i.metrics`(Kotlin이 계산해서 보내준 숫자들)를 가지고 "앱 X를 5번
열었다 닫았다 했어요" 같은 완성된 문장을 **매 호출마다 즉석에서**
조립한다 — 저장된 문자열이 아니다.

> **이 테이블들이 이 앱 전체에서 유일한 텍스트 원본이다.** Kotlin
> 쪽은 이 문자열들을 다시 만들지 않고 JS가 완성해서 넘겨준 걸 그대로
> 쓴다(`NativeBridge.shareIncident(title, punchline, detail, ...)`).
> 유일한 예외: `DailyReminderReceiver.kt`의 알림 문구는 WebView가 꺼져
> 있을 때도 떠야 해서, **이 테이블을 손으로 한 번 더 복제**해서
> 가지고 있다(`INCIDENT_NAMES` 맵). 새 사건 타입을 추가할 때 이
> 맵에 넣는 걸 깜빡하면 — 실제로 `CHRISTMAS_SPECIAL` 추가할 때
> 그랬던 것처럼 — 조용히 누락된다(09_how_to_study_this_codebase.md
> "흔한 버그 패턴" 참고).

## 7.4 등급(Rarity) 관련 헬퍼 — Kotlin `CardStyle.kt`의 거울상

```js
const RARITY_RANK = {NORMAL:0,RARE:1,EPIC:2,LEGENDARY:3,HIDDEN:4,SPECIAL:5};
function isOpalHidden(i){ return i.type==='HIDDEN_NIGHT_ACTIVITY' }  // = CardStyle.isOpalHidden 포트
function rarityClass(i){ ... }      // CSS 클래스 이름 결정
function rarityBadge(i){ ... }      // 배지 HTML (아이콘 이미지 + "HIDDEN 01" 등 텍스트)
function cardPatternBg(i){ ... }    // 공유카드와 같은 질감의 배경 재사용
function tcgPalette(rarity){ switch(...) }    // CardStyle.tcgPalette()의 JS 거울상
function foilTitleStyle(rarity){ switch(...) }// CardStyle.foilTitle()의 JS 거울상
function holoSpectrum(rarity){ switch(...) }  // 카드 홀로그램 효과용 무지개/금/보라 스펙트럼
```

`tcgPalette`/`foilTitleStyle`가 왜 Kotlin에도 똑같이 있는지는
`06_share_card_rendering.md` 참고 — **디자인이 두 번 구현되어 있다.**
색상 값을 바꿀 때 한쪽만 고치면 "인앱은 다른데 공유 이미지는 그대로"
같은 어긋남이 생긴다.

## 7.5 카드/화면을 그리는 핵심 함수들

| 함수 | 역할 |
|---|---|
| `card(i, featured=false)` | 홈 탭의 "오늘의 사건" 큰 카드 1장 HTML |
| `compactCase(i)` | 홈 탭의 "나머지 카드들" 한 줄 요약 행 |
| `cases(d)` | 홈 탭 전체(히어로 배너 + 통계 4개 + 카드 목록) |
| `archive(d)` | 보관함 탭(발견 진행도 바 + 그리드) |
| `openArchiveDetail(type)` | 보관함 카드 하나 클릭 시 모달 — HIDDEN과 CHRISTMAS_SPECIAL은 "등급이 하나뿐인 타입"이라 같은 단일-카드 분기를 공유 |
| `records(d)` | 기록 탭(순수 숫자 통계) |
| `settings()` | 설정 탭 전체 |
| `detailPage(i)` | 사건 카드 상세 화면(TCG 카드 모양, 공유 버튼 포함) — `ShareCardRenderer`가 재구현하는 바로 그 디자인 |
| `revealScreen(i)` | 하루 한 번, 앱 열자마자 "오늘의 대표 카드"를 극적으로 보여주는 화면 |
| `onboardScreen()` | 최초 실행 온보딩(권한 요청 포함) |
| `render()` | 이 모든 걸 현재 `state`에 맞게 조합해서 `#app`에 꽂는 최종 진입점 |

### `createCardHolo()` / `mountHolo()` — EPIC/LEGENDARY/HIDDEN/SPECIAL의 홀로그램 효과

순수 CSS 애니메이션이 아니라 **별도 `<canvas>`를 얹어서** 마우스/터치
드래그에 반응하는 홀로그램 반사광을 그린다. `impact` 플래그
(`rarity==='EPIC'||'LEGENDARY'||'HIDDEN'||'SPECIAL'`)가 켜진 카드에만
`.holo-canvas`가 붙는다 — NORMAL/RARE는 이 효과가 없음.

## 7.6 공유 흐름이 JS 쪽에서 시작되는 지점

```js
function share(i, format){
  if (preview || !N) { toast('미리보기에서는 공유가 실행되지 않습니다.'); return }
  callNative('shareIncident', JSON.stringify(i), txt(names,i.type), txt(punch,i.type), detail(i), format, state.settings.language)
}
```

여기서 넘기는 **4개의 문자열**(`JSON.stringify(i)`는 제외) —
`txt(names,...)`(제목), `txt(punch,...)`(대사), `detail(i)`(상세
문장) — 가 바로 `05_native_bridge_reference.md`의 `shareIncident(...)`
파라미터로 그대로 들어간다. `i` 자체(타입/등급/메트릭)는 JSON으로
따로 넘어가서 Kotlin이 에셋 경로/배지/CASE# 계산에 쓴다.

## 7.7 디버그 전용 기능

```js
function debugPreviewHidden(type){ /* 가짜 HIDDEN_LOOP/HIDDEN_NIGHT_ACTIVITY 인시던트를 즉석 조립해 openDetail() */ }
function debugPreviewChristmas(){ /* 같은 패턴, CHRISTMAS_SPECIAL용 -- 12/24~25 아니어도 연중 미리보기 가능 */ }
```

실제 감지 로직을 전혀 거치지 않고 `state.detailItem`에 가짜 객체를
바로 꽂는다. `settings()`의 `state.debugBuild` 블록(이 값은
`N.isDebugBuild()`로 채워짐, 06_...의 `BuildConfig.DEBUG`와 연결)
안에서만 노출되는 행들이 이 함수들을 호출한다.

## 7.8 로컬 날짜 규칙 — `dateKey()`

```js
function dateKey(d){ return `${d.getFullYear()}-${pad(d.getMonth()+1)}-${pad(d.getDate())}` }
function todayKey(){ return dateKey(new Date()) }
```

**반드시 기기의 로컬 날짜**여야 한다(`toISOString()`의 UTC 날짜가
아님) — `03_data_persistence_layer.md`의 `DayHistoryEntity.date`,
`IncidentAnalyzer.localDateKey()`와 전부 같은 규칙으로 맞춰져 있어야
한다. 과거에 이게 어긋나서 자정~오전 9시 사이 기록이 날아간 적이 있다
(v0.140).

## 다음

- 이 파일이 호출하는 네이티브 메서드들의 전체 시그니처 →
  `05_native_bridge_reference.md`
- 전체를 그림으로 한눈에 → `08_flowcharts.md`
