# DEVELOPMENT_HISTORY

## v0.1 — 코어 MVP
- 순수 Kotlin core 모듈 생성
- Usage event 모델/세션 빌더/사건 탐지기 기본 구현
- 간단한 Android MainActivity
- KR/JP/EN 문자열 리소스
- smoke test JAR 생성

## v0.2 — WebView 파이프라인 전환
- Hello, Today 계열 WebView 파이프라인 방향을 참고해 구조 전환
- `MainActivity`를 얇은 WebView 셸로 변경
- `NativeBridge` 단일 브리지 도입
- UsageEventCollector / DiscoveryRepository / ShareCardRenderer 추가
- DailySummaryEngine / DailyReportEngine / IncidentCatalog 추가
- detector regression test 추가
- GitHub Actions 빌드/릴리스 워크플로 추가

## v0.3 — UI/카드 프로토타입 확장
- 홈/보관함/기록/카드 상세 구조 확장
- 등급별 카드 표현
- HIDDEN 2종 표현
- WebView preview 모드 및 UI 프리뷰 파일 추가
- 이후 디자인이 원래 합의한 세계관과 다르게 흐른 부분을 발견해 디자인 기준을 재정리

## v0.4 — 에셋 적용 실험
- 분리 에셋을 실제 UI에 적용해 문제점 확인
- 소스 구조는 유지하면서 visual asset path를 확장
- 단순 시트 크롭 에셋은 실제 앱용으로 부적절하다는 결론

## 이후 에셋 작업
- 독립 PNG 에셋 팩을 별도로 반복 생성/검증
- 최종 에셋은 이번 개발 인수인계 ZIP에서 제외됨
- UI 아이콘은 무라벨 + locale text 구조로 최종 정리

## v0.5 — 최종 에셋 팩(v1.2) 연결
- 인수인계 소스(v0.4, 에셋 제외본)를 모노레포(`MySaveCode`)에 `opened-again-android/`로 편입
- 독립 검증된 최종 에셋 팩(v1.2, QA 105/105 PASS)을 `app/src/main/assets/visual/`에 배치
- `index.html`의 모든 `visual/...` 경로 참조(배지, 카드 템플릿, 카드 예시 썸네일, 캐릭터 포즈, 배경, 로고, 앱 아이콘)를 v0.4 시절의 임시 파일명에서 v1.2 실제 파일명으로 재매핑
  - 예: `pose_observe_phone.png` → `character/basic/moni_phone.png`, `card_normal_blank.png` → `cards/templates/template_normal.png`
- 일본어 라벨이 박힌 참고용 아이콘(`ui/icons/labeled/jp/`)과 아이콘-라벨 매핑 JSON은 빌드 자산에서 제외하고 `art/reference/`로 이동 (실제 텍스트는 계속 `l(ko, ja, en)` 인라인 패턴 사용)
- CI 워크플로를 모노레포 루트 `.github/workflows/`로 이동, `working-directory: opened-again-android` 지정
- `node --check`(JS 문법), XML 파싱, 괄호 균형 검증 통과. Gradle 실빌드는 여전히 CI에서만 확인 가능(샌드박스에 Android SDK/kotlinc 없음)
- **CI에서 실제로 Gradle/AGP 컴파일을 처음 돌려보니, v0.4 소스에 원래 있던 버그 3개가 연달아 드러남** (이 v0.5 에셋 작업이 만든 버그 아님, 전부 build-opened-again-gradle.yml run #1~#3에서 순서대로 발견/수정):
  1. `app/build.gradle.kts`의 `java.util.Properties()` — Android/Kotlin 플러그인이 만드는 최상위 `java` accessor가 `java.*` 패키지 접두사를 가려서 미해결 참조 에러. `import java.util.Properties` + bare `Properties()`로 수정.
  2. `values/strings.xml`의 `today_representative` — 이스케이프 안 된 어퍼스트로피(`TODAY'S`)로 AAPT 리소스 컴파일 실패. `\'`로 수정.
  3. `app/build.gradle.kts`에 JVM 타겟 미지정 — javac는 1.8, kotlinc는 17로 서로 다르게 잡혀 컴파일 실패. `compileOptions` + `kotlin { jvmToolchain(17) }`로 통일.
  - run #4 (https://github.com/PDkou/MySaveCode/actions/runs/34182266931)에서 **최초로 실제 Gradle/AGP 빌드 성공**, `opened-again-debug-apk` 아티팩트 생성 확인.

## v0.6 — ShareCardRenderer 실제 에셋 반영
- 네이티브 공유 카드(`ShareCardRenderer`)가 도형/텍스트만 그리던 것을 실제 v1.2 에셋으로 교체:
  - 캔버스 전체 배경: `backgrounds/share_template_square.png` / `share_template_vertical.png` (포맷별)
  - 카드 본문: 등급별 `cards/templates/template_*.png` 위에 반투명 틴트(index.html의
    `.card.<rarity>` CSS와 동일한 불투명도) — 실제 아트 + 텍스트 가독성 둘 다 확보
  - 등급 라벨: 텍스트 대신 `badges/badge_*.png` 이미지
  - MONI 캐릭터: 사건 종류별 포즈 매핑(`index.html`의 `incidentVisual()`과 동일 대응표를
    Kotlin에도 포팅) — 카드 오른쪽 "scene" 영역에 배치
  - 로고: 텍스트 앱 이름 대신 `logo/logo_ko.png` / `logo_jp.png`
- HIDDEN 등급은 ANOMALY(어두운 네이비, 밝은 글자)/DREAM·opal(밝은 라벤더, 어두운 글자) 두
  비주얼 패밀리를 `CardStyle`에서 구분 (`HIDDEN_NIGHT_ACTIVITY`만 opal, 나머지 HIDDEN은 anomaly)
- `NativeBridge.shareIncident()`/JS `share()`에 `lang` 파라미터 추가 — 공유 카드 로고 언어가
  기기 로케일이 아니라 **앱 안에서 실제로 선택된 언어**(`state.settings.language`)를 따르도록 수정
  (기존 코드는 `R.string.app_name`이 기기 로케일 기준이라 텍스트-로케일 불일치 가능성이 있었음)
- 모든 에셋 경로를 스크립트로 실재 여부 검증(22개 전부 OK), JS 문법/괄호 균형 검증 통과.
  `IncidentType` 14종 전부 캐릭터 매핑에 exhaustive하게 커버됨(컴파일 타임에 `when` 강제).
- 알려진 제약: 카드 제목(title)은 여전히 줄바꿈 미지원(단일 줄) — 매우 긴 사건명은 캐릭터
  이미지와 겹칠 수 있음. detail/punchline은 줄바꿈 처리됨.

## v0.7 — 잘못 연결된 카드 에셋 수정 (에셋 폴더 오선택 → 잘림 버그)
사용자가 실제로 확인해보고 "에셋이 제대로 분리 안 돼서 잘린 것 같다"고 지적. 원인 확인 결과
v0.6에서 카드 배경에 잘못된 폴더를 썼던 것으로 확인:

- **문제**: `cards/templates/template_*.png`를 카드 배경으로 썼는데, 이 이미지들은 실제로는
  "사건 제목"/"서브타이틀" 같은 **플레이스홀더 텍스트가 이미 박제된 목업**이었음(빈 배경 아님).
  `PROJECT_HANDOFF.md`에 원래 "`assets/cards/frames` + `assets/badges`로 등급 표현"이라고
  명시돼 있었는데(v1.1 최초 검토 때 이미 이렇게 요약해뒀었음) 실제 구현 때 `frames` 대신
  `templates`를 잘못 골랐음. 게다가 프레임류 이미지는 고정 비율(가로:세로 ≈0.8)인데 이걸
  다른 비율의 박스에 `cover`(꽉 채우기 위해 크롭)로 넣어서 테두리 장식이 잘려나갔음.
  보관함 그리드도 `cards/examples/*.png`(완성된 참고용 목업, 마찬가지로 텍스트 박제됨)를
  `object-fit:cover`로 썼다가 같은 이유로 잘림.
- **수정**:
  - `ShareCardRenderer.kt`: `templates/` → `cards/frames/frame_*.png`로 교체. 프레임의 실제
    비율(~0.8)에 맞춰 카드 rect 크기를 계산해서(`frameAlignedRect()`) cover로 그려도 사실상
    크롭이 발생하지 않도록 수정. 프레임 내부 아트 자체가 이미 등급별 명암 대비를 제공하므로
    기존의 반투명 틴트 오버레이는 제거. 제목(title)도 이제 `drawWrapped`로 줄바꿈 처리(카드
    폭이 좁아진 만큼 필요해짐).
  - `index.html`: `.card.<rarity>` CSS를 `frames/`로 교체하고 `background-size:contain` +
    `top center`로 변경 (전체를 감싸는 9-patch 테두리는 아니고, 카드 상단에 프레임 장식이
    잘리지 않고 온전히 보이는 배너 형태). `.archive-card img`도 `object-fit:cover`→`contain`.
- **검증**: 이번엔 추측하지 않고 Playwright로 `index.html?preview=1&tab=cases|archive|records`를
  실제 헤드리스 크로미움에 렌더링해서 스크린샷으로 잘림이 사라졌는지 직접 눈으로 확인함
  (네이티브 `ShareCardRenderer`는 브라우저로 확인 불가능해 로직 대칭 검토로 대체 — 실제 확인은
  CI 빌드 + 추후 실기기 확인 필요).
- v0.7 커밋 자체에도 새 버그가 있었음: 클래스 KDoc 주석 설명문에 `cards/templates/*` 같은 문구를
  썼는데, Kotlin 블록 주석은 **중첩**되기 때문에 그 안의 `/*`가 중첩 주석 시작으로 해석돼 파일
  끝까지 주석 처리되어 컴파일 실패(`Unresolved reference 'ShareCardRenderer'`로 연쇄 발생). CI가
  바로 잡아줘서 문구를 수정하고, 모든 `.kt` 파일의 `/*`/`*/` 개수가 맞는지 전수 확인 후 재푸시,
  CI 그린 확인.

## v0.8 — preview-board.html / preview-hidden.html 정리
- `preview-hidden.html`이 존재하지 않는 `moni_avatar.png`를 참조하던 것을 실제 캐릭터 에셋으로
  교체(ANOMALY → `character/expressions/exp_suspicious.png`, DREAM/opal →
  `character/basic/moni_sleep.png`), `object-fit:cover`→`contain`으로도 변경.
- `preview-board.html`은 실제로 깨진 파일 참조는 없었으나(아이프레임만 사용) 버전 라벨이
  v0.3으로 낡아 있어 v0.8로 갱신하고, 5번째 등급(HIDDEN) 스와치를 추가.
- HIDDEN 스와치를 추가하는 과정에서 `.side` 컬럼이 `.board`의 고정 높이(1200px)를 넘겨서
  하단 푸터 텍스트와 겹치는 오버플로가 실제로 발생했다가, Playwright 스크린샷으로 바로 확인되어
  스와치 높이를 210px→168px로 줄여서 해결 — 오늘 반복해서 지적된 "잘림/겹침" 계열 실수를
  이번에는 커밋 전에 직접 잡아냄.
- 검증: Playwright로 두 파일 모두 렌더링해서 스크린샷 확인, `<div>` 개수 균형 체크.

## v0.9 — 기록 화면 "수사 보고서" 대비 개선
사용자가 실기기/화면에서 확인해보고 기록(Records) 탭의 "오늘의 수사 보고서" 글씨가 잘 안
보인다고 지적. `.record-decor`가 흰 글씨(`color:#fff`)였는데, 배경이 실제로는 어두운
`bg_home_night.png` 위에 밝은 크림색 그라데이션(`rgba(255,249,240,.92→.72)`)이 덮인
형태라 배경이 전체적으로 밝아서 흰 글씨와 대비가 거의 없었음. `color:var(--ink)`(제목)/
`var(--muted)`(부제목)로 변경해 어두운 글씨로 수정. Playwright 스크린샷으로 가독성 확인.

## v0.10 — 런처 아이콘 추가 (AndroidManifest에 icon 자체가 없었음)
사용자가 설치된 APK를 보고 "아이콘 없었나?"라고 질문 — 확인해보니 실제로
`AndroidManifest.xml`의 `<application>`에 `android:icon`/`android:roundIcon` 속성 자체가
없었고, `res/mipmap-*` 폴더도 아예 존재하지 않았음. v0.1부터 지금까지 한 번도 런처 아이콘이
설정된 적이 없었던 것 — 그래서 설치하면 시스템 기본 아이콘으로 표시됐을 것.
- `visual/app-icon/app_icon_phone.png`(이미 둥근 사각형 배경+캐릭터로 완성된 레거시 스타일
  아이콘)를 Pillow로 mdpi(48)/hdpi(72)/xhdpi(96)/xxhdpi(144)/xxxhdpi(192) 5개 밀도로
  리사이즈해서 `res/mipmap-*/ic_launcher.png`·`ic_launcher_round.png`로 저장 (라운드 변형은
  이미 둥근 사각형이라 별도 원형 크롭 없이 동일 파일 재사용).
- `AndroidManifest.xml`의 `<application>`에 `android:icon="@mipmap/ic_launcher"`,
  `android:roundIcon="@mipmap/ic_launcher_round"` 추가.
- **알려진 한계**: Android 8+ 적응형 아이콘(포그라운드/배경 분리, 세이프존 패딩)은 아직
  안 만듦 — 이 소스 이미지는 캐릭터가 프레임 가장자리에 거의 닿아 있어서 그대로 적응형
  포그라운드로 쓰면 원형/스퀴클 마스크에 귀·손이 잘릴 위험이 있음. 지금은 레거시(비적응형)
  아이콘만 제공 — 대부분의 런처에서 정상 표시되지만, 최신 런처의 적응형 아이콘 애니메이션/
  다이나믹 컬러는 못 받음. 나중에 캐릭터만 분리된 투명 배경 버전이 생기면 제대로 만들 것.

## v0.11 — 엣지투엣지 대응 (상태바/제스처 내비게이션 겹침 우려)
사용자가 "화면이 커서 상단 알림바/하단 물리버튼 영역과 겹칠 것 같다"고 지적. 확인해보니
실제로 근거 있는 우려였음:

- `MainActivity`는 예전 방식(`window.statusBarColor`/`navigationBarColor`를 배경색과 맞춰
  칠하는 것)만 쓰고 있었는데, **Android 15(API 35, 이 앱의 targetSdk)부터는 OS가 앱 의사와
  무관하게 엣지투엣지를 강제**하고 이 두 API는 무시됨(deprecated, no-op). 즉 targetSdk 35+
  기기에서는 이미 WebView 콘텐츠가 상태바/제스처 내비게이션 뒤까지 그려지고 있었을 가능성이
  높고, 네이티브 쪽에서 이 상태를 제대로 다루도록 준비가 안 돼 있었음.
- 다행히 `index.html`은 이미 `viewport-fit=cover` + `.app`의
  `padding:calc(16px + env(safe-area-inset-top)) ... calc(90px + env(safe-area-inset-bottom))`,
  `.toast`도 `env(safe-area-inset-bottom)`을 쓰고 있어서 CSS 쪽 준비는 돼 있었음 — 다만
  `.modal`(카드 상세 바텀시트)의 하단 패딩은 고정 18px라 "닫기" 버튼이 제스처 바에 가려질
  위험이 있어서 `calc(18px + env(safe-area-inset-bottom))`으로 같이 수정.
- `MainActivity.kt`: API 30(R) 이상에서는 `window.setDecorFitsSystemWindows(false)` +
  상태바/내비게이션바를 투명하게 설정해서 명시적으로 엣지투엣지를 켜고, WebView가 실제
  윈도우 인셋을 받아 `env(safe-area-inset-*)`가 올바른 값으로 채워지게 함. API 29(이 앱의
  minSdk, OS가 엣지투엣지를 강제하지 않는 마지막 버전)만 기존 방식(불투명 색칠, 시스템이
  자동으로 공간 확보) 유지 — AndroidX 없이 순수 프레임워크 API로만 구현(이 프로젝트는
  `android.useAndroidX=false`).
- 검증: Playwright로 렌더링해 콘솔 에러 없음 확인, 카드 상세 모달도 정상 렌더링 확인. 다만
  `env(safe-area-inset-*)`가 실제 기기에서 정확한 값으로 채워지는지는 브라우저 시뮬레이션으로
  확인 불가 — 실기기(특히 제스처 내비게이션 기기)에서 최종 확인 필요.

## v0.12 — 실기기 스크린샷으로 드러난 3중 에셋 겹침 버그
사용자가 debug APK를 실제 기기에 설치하고 스크린샷 6장을 보내옴 — "이미지가 제대로 적용
안 되고 UI가 엉망이고 카드도 제대로 안 합쳐져 있고 잘려있다"는 지적. 실기기 스크린샷 덕에
오늘 반복됐던 것과 같은 계열의 실수 세 가지를 한 번에 확인:

1. **`ShareCardRenderer`의 "배경"이 사실은 완성된 카드였음**: `backgrounds/
   share_template_square.png`/`share_template_vertical.png`는 "빈 배경"이 아니라
   **자체 프레임 + 모서리에 모니 캐릭터까지 이미 박제된, 그 자체로 완성된 카드 디자인**이었음.
   이걸 "배경"으로 깔고 그 위에 또 별도로 `cards/frames/frame_X.png`(등급별 프레임)를
   겹쳐 그리다 보니, 공유 이미지에 프레임 두 겹 + 고양이 캐릭터 두 마리가 겹쳐 보이는
   버그가 실기기 스크린샷에서 확인됨. `cards/templates/`·`cards/examples/`에 이미 당했던
   "이 폴더는 레이어링용 원본이 아니라 완성품이다" 함정에 세 번째로 걸림.
   → 배경을 `backgrounds/bg_pattern_beige.png`(프레임/캐릭터 없는 타일 패턴)로 교체.
   → 등급 배지(`badges/badge_X.png`)도 프레임 자체의 코너 장식(탐정모자/돋보기/발자국)과
     같은 자리에서 겹쳐서 제거 — 프레임 색상 자체가 이미 등급을 표현하고 있음.
2. **웹 `.card` 배경으로 `cards/frames/*.png`를 쓴 게 애초에 잘못된 접근**: `.card`의 실제
   높이는 제목/본문 길이·공유 버튼 유무에 따라 계속 달라지는데, 프레임 이미지는 고정 비율
   (~0.8)이라 `contain`으로는 카드 위쪽 일부만 채워지고 나머지는 빈 배경으로 남아 "잘려
   있다"는 인상을 줌. → 프레임 이미지 배경을 완전히 제거하고, 원래 있던(높이 제약이 없는)
   `.card:before{background:var(--glow)}` 그라데이션 틴트 방식으로 복귀. 프레임 아트는
   비율을 직접 통제할 수 있는 `ShareCardRenderer`에서만 사용.
3. **보관함에서 여러 등급을 발견한 사건은 `LEGENDARY · EPIC`처럼 다 이어 붙어 나옴**: 실제
   여러 날 사용하며 같은 사건을 다른 등급으로 여러 번 발견하면 배열이 계속 누적되는데,
   `rar.join(' · ')`가 전부 이어 붙여서 지저분해 보임. → `bestRarity()`로 가장 높은 등급
   하나만 표시하도록 수정.

검증: JS 문법/Kotlin 괄호·주석 균형 확인, Playwright로 사건/보관함/카드 상세 모달 렌더링해
프레임 제거 후 카드가 다시 완전하게 채워지는지, 보관함 라벨이 단일 등급으로 나오는지 확인.
`ShareCardRenderer`는 여전히 브라우저로 확인 불가 — 다음 실기기 확인에서 배경/캐릭터 겹침이
실제로 사라졌는지 봐야 함.

## v0.13 — 보관함이 "참고용" 폴더를 실사용하던 문제 + 원본 에셋 자체의 크롭 결함 확인
v0.12 조사 중 사용자가 "폴더 이름 자체가 카드 예시(examples)인데 그걸 왜 쓰냐"고 직접 지적.
맞는 말이었음 — `PROJECT_HANDOFF.md`에 이미 "향후 인시던트 아트 참고용"이라고 명시돼 있었고
저 스스로도 v0.7/v0.8에서 이 사실을 문서에 적어놓고도, 보관함 썸네일에는 계속 그 폴더를
실사용하고 있었음(원인 파악과 실제 조치가 따로 놀았음).

- 대표 파일들을 직접 열어서 확인한 결과, `cards/examples/`와 `badges/`는 실제로 **원본 PNG
  자체가 시트에서 잘못 잘려나온 상태**였음(예: `card_daily.png`/`card_escape_failed.png`/
  `card_hidden01_locked.png` 하단에 다른 카드/로고 조각이 그대로 삐져나와 있음, `badge_epic/
  rare/legendary/hidden_01`은 좌우에 인접 뱃지 조각이 섞여 있음). 반면 `cards/frames/`,
  `character/`, `backgrounds/`, `logo/`는 표본 확인 결과 전부 깨끗함 — 여러 개를 촘촘한
  시트로 배치해 자른 두 폴더(`examples`, `badges`)에서만 발생한 문제로 보임.
- **`cards/examples/` 사용 중단**: `archiveThumb()`를 없애고, 보관함 썸네일을
  `incidentVisual()`의 캐릭터 포즈 + 등급별 `--scene` 그라데이션 틴트(이미 `.normal/.rare/
  .epic/.legendary/.hidden[.opal]`에 정의돼 있던 것)로 직접 합성하도록 교체
  (`archiveRarityClass()` 추가). examples/ 폴더는 이제 앱 어디에서도 런타임에 참조하지 않음
  (정말로 참고용으로만 남김).
- **`badges/`는 여전히 사용 중** (`rarityBadge()`, 카드 등급 표시) — 이건 코드로 고칠 수 없는
  원본 파일 결함이라 재작업 요청 필요. `docs/OPEN_ISSUES_AND_NEXT.md`에 기록.
- 검증: JS 문법 통과, Playwright로 보관함 탭 렌더링해 새 캐릭터 기반 썸네일이 등급별 색상과
  함께 깨끗하게 나오는 것 확인.

## v0.14 — 디자인팀 회신 에셋 팩(v0.13 clean pack) 전체 반영: 뱃지 재크롭, 정식 적응형 아이콘, 캐릭터/배경/UI 아이콘 전면 재정리
`docs/ASSET_REQUESTS_FOR_DESIGN.md`로 보낸 3건(뱃지 재크롭, 적응형 아이콘용 캐릭터 컷아웃,
`share_template_*` 사용 스펙 확인)에 대한 회신으로 `openedagainassetsv0.13currentclean.zip`을
받음. 요청한 3건 외에 훨씬 큰 범위의 전체 재정리가 함께 왔음 — 해시 비교로 확인한 결과 거의
모든 파일이 새로 익스포트됨(캐릭터/배경/UI 아이콘/프롭 전부 포함, 프레임도 시각적으로는
동일하지만 재익스포트됨). 새 팩은 자체 정책 문서(`CURRENT_ASSET_POLICY.md`,
`EXCLUDED_ASSETS.md`, `DYNAMIC_SHARE_RENDERING_SPEC.md`, `ADAPTIVE_ICON_SPEC.md`)를
동봉했고, 전부 `art/`로 복사해 현재 기준 문서로 삼음 (`art/PROJECT_HANDOFF.md`에는 낡은
지침 위에 상단 경고를 추가).

### 1. 뱃지 6종 재크롭 (요청 #1 해결)
`badge_normal.png`을 제외한 5종을 새 파일로 전량 교체. 해시 비교로 `badge_normal.png`은
기존과 동일(원래도 정상이었음), 나머지 5종은 전부 새 콘텐츠임을 확인.

### 2. 정식 적응형 런처 아이콘 (요청 #2 해결)
디자인팀이 캐릭터 단독 투명 배경 컷아웃(`adaptive_foreground_moni_1080.png`, 108dp 캔버스
기준 세이프존 (210,210)-(870,870) 안에 배치됨)과 단색 배경(`adaptive_background_blue_1080.png`)
을 회신. Pillow로 5개 밀도(mdpi 108/hdpi 162/xhdpi 216/xxhdpi 324/xxxhdpi 432px)로 리사이즈해
`res/mipmap-<density>/ic_launcher_{foreground,background}.png`로 배치하고,
`res/mipmap-anydpi-v26/ic_launcher.xml`·`ic_launcher_round.xml`(`<adaptive-icon>`으로 두
레이어 참조)을 새로 추가. `AndroidManifest.xml`은 이미 `@mipmap/ic_launcher`를 참조하고
있어서 매니페스트 변경 없이 그대로 적용됨(API 26+ 기기는 anydpi-v26 XML을, 그 미만은 v0.10의
레거시 비트맵을 사용 — 이 앱의 minSdk가 29라 실제로는 항상 새 적응형 아이콘이 적용됨).

### 3. `share_template_*` 사용 스펙 확정 (요청 #3 해결)
디자인팀이 `share_template_square/vertical.png`은 정적 프로모션/스토어 스크린샷 전용이고
사건별 동적 렌더링에는 쓰면 안 된다고 공식 확인(`SHARE_TEMPLATE_USAGE_SPEC.md`) — v0.12에서
이미 그렇게 고쳐둔 현재 방식(무늬 배경 + 프레임 + 캐릭터 + 텍스트 + 뱃지를 동적으로 합성)이
맞는 방향이었음이 확인됨. 두 이미지 자체는 `art/reference/static-share-templates/`로 옮기고
런타임 에셋에서는 제거.

### 4. 그 외 전면 재정리 (요청하지 않았지만 함께 온 것)
- **오염 파일 3개 추가 발견 및 제거**: `moni_sit_phone.png`, `moni_sleep.png`,
  `moni_thinking.png`에 인접 에셋 조각이 남아있는 것을 디자인팀이 재확인 과정에서 추가로
  발견해 제외함. 이 세 파일은 `incidentVisual()`/`characterAsset()`/`preview-hidden.html`에서
  전부 실사용 중이었음 — 대체 포즈로 교체:
  - QUICK_EXIT → `character/expressions/exp_side_eye_phone.png`
  - RETURN_TO_START → `character/expressions/exp_thinking_phone.png`
  - NIGHT_PATROL/DAWN_SURVIVOR/HIDDEN_NIGHT_ACTIVITY → `character/expressions/exp_sleepy_phone.png`
  - HIDDEN_LOOP(구 `exp_suspicious.png`) → `character/expressions/exp_side_eye_phone.png`
- **폴더 구조 변경**: `character/additional/` → `character/basic/`으로 통합(`moni_under_
  blanket_phone.png`, `moni_read_file.png` 등). `character/expressions/`는 이름 규칙이
  전부 바뀐 새 세트(`exp_*_phone.png`, 10종)로 완전 교체. `effects/` + `speech/` →
  `props/`로 통합(`prop_*.png` / `bubble_*.png` 접두사로 정리). `app-icon/`은
  `legacy/`(기존 앱아이콘, 내용 동일)와 `adaptive/`(신규)로 분리. `backgrounds/bg_home_
  {day,night}.png` → `bg_room_{day,night}.png`로 개명(내용은 새로 익스포트됨).
  `logo/paw_symbol.png`(미사용)는 `brand/logo_paw.png`로 대체(현재도 미사용, 추후 대비).
- **런타임에서 완전히 제거**: `cards/examples/`, `cards/templates/`, `cards/share/`,
  `backgrounds/share_template_*.png` — 전부 코드에서 이미 미사용이었거나(examples는 v0.13에서
  제거) 이번에 참고용으로 격리됨.
- `logo/logo_ko.png`, `logo/logo_jp.png`(헤더 로고, 공유카드 로고)는 이번 팩에 포함되지 않아
  기존 파일 그대로 유지 — 디자인팀 요청 3건에 로고가 없었기 때문에 범위 밖으로 보임.

### 코드 변경
- `index.html`: `.hero`/`.record-decor`의 배경 경로, `incidentVisual()`의 캐릭터+배경 맵
  전체, `header()`의 앱 아이콘 경로(`app-icon/legacy/...`), `records()`의 `moni_read_file.png`
  경로를 전부 새 경로/새 대체 포즈로 갱신.
- `ShareCardRenderer.kt`: `characterAsset()`을 동일한 새 매핑으로 갱신.
- `preview-hidden.html`: HIDDEN 두 카드의 캐릭터를 `exp_side_eye_phone.png`/
  `exp_sleepy_phone.png`로 교체.

### 검증
- JS 문법(`node --check`), 모든 `.xml` 파싱(신규 적응형 아이콘 XML 포함), 모든 `.kt` 파일
  중괄호/괄호/주석 중첩 균형 확인.
- `index.html`/`preview-hidden.html`/`ShareCardRenderer.kt`가 참조하는 `visual/...` 경로
  21개 전부 디스크 상의 실제 파일로 해석되는지 스크립트로 확인.
- 옛 경로(`character/additional`, `moni_sit_phone`, `moni_sleep.png`, `moni_thinking`,
  `exp_suspicious`, `bg_home_day/night`, `cards/templates`, `cards/examples`, `effects/`,
  `speech/` 등)가 코드에 더 이상 살아있는 참조로 남아있지 않은지 grep으로 재확인(설명용
  주석 안의 언급만 남음).
- 실제 컴파일/실기기 확인은 이번에도 CI + 다음 실기기 테스트에서.

## v0.15 — 공유카드 텍스트가 프레임 밖(모자 장식 위)으로 흘러나오던 버그
v0.14 배포 후 실기기에서 내보낸 1:1 공유카드 스크린샷을 받음: 제목("재입장 사건")과
서브텍스트가 카드 프레임 안이 아니라 왼쪽 위 탐정모자 장식과 겹치면서 프레임 경계
밖으로 삐져나와 있었음.

**원인**: `ShareCardRenderer.render()`의 `contentTop = rect.top + rect.height() * 0.12f`가
프레임 아트(`cards/frames/frame_*.png`) 안에 실제로 얼마나 큰 장식(왼쪽 위 탐정모자,
상단 중앙 발바닥 메달리온)이 카드 경계 안쪽까지 들어와 있는지를 반영하지 못했음.
`frame_normal.png`를 픽셀 단위로 직접 분석(모자/메달리온이 불투명하게 차지하는
영역의 최대 y값 측정)한 결과, 두 장식 모두 카드 높이의 약 15~17%까지 내려와 있었음
— 즉 0.12는 애초에 장식 아래로 내려가기에 부족한 값이었음(다른 5개 등급 프레임도
동일한 템플릿을 재색상한 것이라 위치가 동일함을 확인). `contentTop` 비율을 0.22로
올려 충분한 여유를 두고 장식 아래에서 시작하도록 수정.

같은 픽셀 분석 과정에서 두 번째 문제도 함께 발견: 우측 하단의 "MONI CASE FILE" 캡션이
`rect.right - pad`(카드 우측 끝에서 56px)에 고정돼 있었는데, 프레임의 돋보기 장식이
바로 그 자리(대략 카드의 우측 24% × 하단 28% 영역)를 차지하고 있어서 텍스트가 돋보기
그림 밑에 깔려 잘려 보였음. `leftColRight`(캐릭터 그림이 시작되는 좌측 경계, 카드
너비의 56% 지점)로 앵커를 옮겨 돋보기 영역을 완전히 벗어나도록 수정.

**검증**: 실제 Kotlin Canvas API를 이 샌드박스에서 실행할 수 없어서, 동일한 레이아웃
수식(margin/contentTop/leftColRight 등)을 Python+Pillow로 그대로 재현하고 실제
`frame_normal.png` 에셋 위에 겹쳐 그려 확인 — 수정 전에는 시뮬레이션에서도 동일하게
제목이 모자와 겹치고 "MONI CASE FILE"이 돋보기와 겹치는 것을 재현했고, 수정 후에는
둘 다 깨끗하게 프레임 안쪽에 위치하는 것을 확인함. Kotlin 파일 괄호/주석 균형도
재확인. `ShareCardRenderer`는 이번에도 CI 컴파일 + 다음 실기기 공유카드 내보내기로
최종 확인 필요.

## v0.16 — v0.15 실기기 재확인 중 발견된 배경 확대·문구 우측 넘침 추가 수정
v0.15를 실기기에서 다시 테스트한 스크린샷을 받음: 모자 겹침 버그는 해결됐지만
"아직도 이래 그리고 너무 카드가 작아졌음 배경도 이상함"이라는 피드백과 함께 새로운
문제가 보임 — 배경의 발바닥/모자 무늬가 부자연스럽게 크고 흐릿했고, 그 때문에 상대적으로
카드가 작아 보였음. 문구("종료되었습니다" 줄)도 카드 테두리를 살짝 넘어가 있었음.

**원인 1 — 배경 확대**: `backgrounds/bg_pattern_beige.png`는 445x535px짜리 **반복
타일** 이미지(문양이 이음매 없이 이어지도록 디자인된 패턴)인데, `render()`가 이걸
`drawCover()`로 그려서 1080px 캔버스 전체를 덮도록 다이렉트로 늘리고 있었음 — 세로
기준 스케일이 약 2.4배였고, 그 결과 패턴 속 모자/발바닥 아이콘이 원래 디자인보다
2.4배 커지고 흐릿해짐(원본이 445px인 이미지를 그만큼 확대했으니 당연한 결과). "패턴"
이라는 이름이 이미 알려주는 용도(타일링)와 실제 사용 방식(단일 이미지 확대)이 어긋난
경우 — 이번 세션에 반복됐던 "폴더/파일 용도 오판" 패턴과 본질적으로 같은 종류의 실수.
`BitmapShader(backdrop, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)`로 교체해
CSS의 `background-repeat`처럼 원본 해상도 그대로 반복되게 수정.

**원인 2 — 문구 우측 넘침**: v0.15에서 짧은 테스트 문구("방금 나온 곳 맞습니다")로만
검증했던 게 화근 — 실제로는 더 긴 문구("본인의 목적을 찾지 못한 채 종료되었습니다"
등)가 줄바꿈 폭 `rect.width()-pad-32`(카드 너비의 약 95% 지점까지)를 거의 다 채우면서
프레임의 실제 테두리(픽셀 분석 결과 카드 너비의 약 87% 지점에서 시작)를 넘어감.
줄바꿈 최대 폭을 `rect.width()-pad-rect.width()*0.16f`로 좁혀 테두리 안쪽에서
확실히 끝나도록 수정.

**검증**: Chromium+Playwright로 실제 `bg_pattern_beige.png`/`frame_normal.png` 에셋을
불러와 동일한 레이아웃 수식으로 캔버스에 그려 확인(이번엔 시스템 한글 폰트가 있어서
텍스트도 정확히 렌더링됨) — 수정 전 재현본은 실기기 스크린샷과 동일하게 배경이 확대돼
보이고 문구가 테두리를 넘어가는 것을 확인했고, 수정 후에는 패턴이 자연스러운 크기로
반복되고 문구도 테두리 안에 들어오는 것을 확인. Kotlin 괄호/주석 균형 재확인.

## v0.17 — 배경 타일이 사실 이음매 없는(seamless) 파일이 아니었음 + 문구가 캐릭터와 겹치던 진짜 원인
v0.16을 실기기에서 다시 테스트한 스크린샷과 함께 "배경을 나누는게 아니라 전체적인
배경이 적용돼야 한다고 생각해, 아직도 문구나 캐릭터가 카드 안에 다 들어가지 않는다,
카드 배경과 바깥 배경도 다르다"는 피드백을 받음. 스크린샷을 보니 v0.16의 타일 반복
지점마다 뚜렷한 흰 이음매 선이 격자로 보였고, 문구 마지막 글자가 MONI 캐릭터의 다리와
겹쳐 있었음.

**원인 1 — 타일 이음매**: `bg_pattern_beige.png`만 따로 반복 타일링해서 렌더링해보니
실기기와 동일하게 격자 이음매가 나타남 — v0.16에서 "패턴이니까 타일일 것"이라고
가정했던 게 틀렸음. 파일 자체를 직접 확인한 결과 좌우/상하 가장자리 픽셀이 서로
맞물리지 않는, **애초에 seamless가 아닌 파일**이었음. 코드로 고칠 수 있는 문제가
아니라서(어떻게 반복 배치해도 이음매는 계속 보임), 재작업 전까지는 이 파일의 바탕색만
추출한 단색(`rgb(250,245,232)`)으로 채우도록 임시 조치 — 이음매가 아예 없고, 카드
안쪽의 따뜻한 크림/골드 톤과도 더 잘 어울림. `docs/ASSET_REQUESTS_FOR_DESIGN.md`에
디자인팀 재작업 요청 4번으로 추가(진짜 seamless 타일이나 1080x1080/1080x1920 전용
단일 배경 중 하나 요청).

**원인 2 — 문구·캐릭터 겹침**: v0.15/v0.16에서는 "문구가 테두리를 넘는다"로만 봤는데,
실제로는 그 전에 **MONI 캐릭터의 다리/발이 문구 자리까지 내려와 있어서 서로 겹치는
것**이었음. `footerTop`(MONI 그림 박스의 아래쪽 경계)이 고정값(`rect.bottom - 120f`)
이었는데, MONI 이미지들은 대부분 가로 폭 기준으로 크기가 정해져서(`drawContain`이
`min(scale_w, scale_h)`로 폭에 맞춰 축소) 세로로 남는 공간을 그대로 다 채우고, 그
결과 문구가 그려지는 자리(`rect.bottom - 165`)까지 캐릭터 그림이 내려와 있었음.
`footerTop`을 카드 높이의 28% 지점으로 끌어올려 MONI의 박스를 줄이고(캐릭터가 대부분
폭 기준 크기라 실제 렌더링 크기는 그대로 유지됨 — 7개 포즈 전부 확인), 문구는 그
`footerTop` 바로 아래에서 시작하도록 변경. 로고/"MONI CASE FILE" 캡션도 더 이상 카드
아래쪽 끝에서부터 고정 오프셋으로 그리지 않고, `drawWrapped()`가 반환하는 문구의 실제
줄바꿈 결과(1~2줄) 바로 아래에 이어 그리도록 바꿔서, 문구가 몇 줄이 되든 겹치지 않게 함.

**검증**: `index.html`의 punch{} 14개 문구 전부를 실제 캔버스 폰트로 줄바꿈 수를
측정 — 이번 카드 폭 기준 전부 최대 2줄 이내로 확인. 문구 2줄 기준으로도 로고/캡션까지
카드 하단 여백 안에 충분히 들어가는지 좌표로 계산. MONI 캐릭터 7개 포즈 전부 폭 기준
크기 조절임을 확인해 박스 높이를 줄여도 실제 렌더링 크기는 변하지 않음을 확인.
Chromium으로 실제 문제가 재현됐던 LEGENDARY 프레임 + 긴 문구 조합을 다시 렌더링해
수정 전/후를 비교 — 수정 후 배경은 이음매 없는 단색, 문구는 캐릭터와 겹치지 않고
테두리 안에, "MONI CASE FILE"도 완전히 보이는 것을 확인. Kotlin 괄호/주석/미사용
import 정리 확인.

## v0.18 — v0.17의 단색 배경을 되돌리고, 문구가 실제로 걸리던 대상(돋보기 장식)을 정확히 재측정
v0.17을 보여드렸더니 "단색 배경으로 바꾼 거 자체가 싫다(무늬가 사라지는 게 아니라
유지되면서 문제만 고쳐지길 원함), 그리고 지금도 문구가 카드 안에 제대로 안 들어가
있다"는 피드백을 받음.

**배경**: `bg_pattern_beige.png`를 단색으로 대체하는 대신, `BitmapShader`의
`TileMode.REPEAT` 대신 `TileMode.MIRROR`로 교체 — 반복할 때마다 좌우/상하로 뒤집은
사본을 번갈아 배치하는 방식이라, 원본이 seamless가 아니어도(가장자리 픽셀이 서로 안
맞아도) 뒤집힌 사본의 가장자리는 항상 원본 가장자리를 그대로 반사한 값이라 이웃 타일과
반드시 색이 일치함 — 실제로 2x2 반전 합성본을 만들어 경계 픽셀을 직접 대조해서 모든
경계가 정확히 일치하는 것을 확인. 코드 한 줄(REPEAT→MIRROR) 수정만으로 원본 파일을
그대로 쓰면서 이음매를 완전히 없앰. `docs/ASSET_REQUESTS_FOR_DESIGN.md` 4번은 "코드로
우회 완료, 더 이상 급하지 않지만 진짜 seamless 에셋이 있으면 더 좋음" 정도로 다운그레이드.

**문구 겹침의 진짜 원인**: v0.15~v0.17에서 계속 "일반 테두리를 넘는다"로 보고 여백을
조정해왔는데, 실제로 문구와 겹치던 건 일반 테두리가 아니라 **우측 하단 돋보기
장식**이었음. `frame_normal.png`를 다시 정밀하게 픽셀 분석한 결과, 돋보기는 일반
테두리(카드 폭의 약 87% 지점)보다 훨씬 안쪽까지 파고들어서, 문구가 위치하는 높이
구간(카드 세로의 약 75~85% 지점)에서는 카드 폭의 약 64%까지도 침범하고 있었음(더
아래로 갈수록 더 깊이 침범). 기존 여백(16% 인셋, 폭의 약 84%까지 허용)은 이 실제
경계보다 한참 바깥쪽이라 전혀 안전하지 않았던 것.

- `footerTop`(MONI 박스 하단 경계)을 카드 높이의 28%→34% 지점으로 더 끌어올려 문구
  구역에 더 여유를 확보(캐릭터 7개 포즈 전부 이번에도 폭 기준 크기 조절이라 실제
  렌더링 크기는 그대로).
- 문구 글자 크기를 44→38, 줄간격을 56→46으로 줄이고, 최대 폭을 카드 폭의 55%로
  좁혀서 돋보기가 도달하는 가장 깊은 지점(약 64%)보다 충분히 안쪽에서 끝나도록 함.
- `index.html`의 punch{} 14개 문구를 이 새 크기/폭 기준으로 다시 측정 — 최악의 경우
  3줄까지 나오는 것을 확인하고, `footerTop` 34% 여유 안에 3줄 + 로고/캡션까지 전부
  들어가는지 좌표로 재계산해 확인.

**검증**: Chromium으로 2x2 반전 합성 배경 이미지를 만들어 실제 `TileMode.MIRROR`와
동일한 결과를 시뮬레이션하고, 실제 문제가 재현됐던 LEGENDARY 프레임 + 긴 문구
조합으로 다시 렌더링 — 배경은 무늬가 살아있으면서 이음매 없이 자연스럽게 반복되고,
문구 3줄이 돋보기와 겹치지 않고 테두리 안에 들어오는 것을 확인. Kotlin 괄호/주석
균형 재확인.

## v0.19 — 왼쪽 여백(`pad`) 자체가 처음부터 잘못돼 있었음(에셋 문제 아님)
v0.18을 보여드렸더니 "글씨가 아직도 카드 안이 아니라 프레임에 걸쳐있다"는 지적을
받음("에셋이 필요하냐"는 질문도 함께 — 결론적으로 아님, 순수 코드 버그였음).

`pad`(제목/상세/문구/로고가 전부 공유해서 쓰는 왼쪽 시작 x좌표 오프셋)가 v0.15부터
지금까지 계속 고정값 `56f`(카드 폭의 8.1%)였는데, 이번에 `frame_normal.png`와
`frame_legendary.png`의 **왼쪽 테두리**를 처음으로 직접 픽셀 측정해보니 테두리 선이
끝나고 실제 크림/골드 내부가 시작되는 지점은 카드 폭의 약 13.5%였음. 지금까지
top(모자)/right(돋보기)/bottom(장식) 여백은 여러 차례 재측정하면서 정작 이 기본
좌측 오프셋 자체는 한 번도 재검증하지 않고 있었던 것 — 그래서 제목이 골드 테두리
선 바로 위/걸친 자리에서 시작되고 있었음.

`pad`를 카드 폭의 14%로 변경(고정 픽셀값 대신 카드 폭 비율로, 포맷마다 일관되게).
이 값을 쓰는 문구(punchline)의 최대 폭도 우측 안전 경계(카드 폭의 62% 지점, 돋보기
회피용)에서 새 `pad`를 뺀 값으로 다시 계산해서, 왼쪽 여백을 넓힌 만큼 오른쪽이
다시 돋보기 쪽으로 밀려나지 않도록 함.

**검증**: 실제 프레임 이미지 위에 "왼쪽 내부 경계선(13.5%)"을 파란 점선으로 그려
넣고 Chromium으로 렌더링 — 수정 전에는 제목/상세/문구가 전부 그 선에 걸치거나
선 왼쪽(테두리 위)에서 시작하는 게 재현됐고, 수정 후에는 전부 선 오른쪽(내부)에서
분명하게 시작하는 것을 확인. Kotlin 괄호/주석 균형 재확인.

## v0.20 — 카드 자체가 캔버스에 비해 작았던 문제 (배경 확대 문제와는 별개)
"카드 크기가 작다"는 지적을 다시 받음 — v0.16에서는 배경 패턴이 2.4배 확대돼서
카드가 상대적으로 작아 보이는 거라고 진단해 배경 문제를 고쳤지만, 그건 카드 자체의
실제 크기 문제와는 별개였음. `render()`의 `margin`(78f)과 `outerTop/outerBottom`
(110f, SQUARE 기준)을 다시 보니, SQUARE 포맷(1080x1080 정사각 캔버스)에 프레임의
고정 종횡비(~0.8, 세로가 긴 카드)를 맞추다 보니 **세로 여백이 실제 병목**이었음 —
1080 높이에서 위아래 110px씩 빼고 나면 카드 폭도 그 종횡비에 맞춰 줄어들어서,
결과적으로 카드가 1080x1080 캔버스의 가로 64%·세로 80%만 차지하고 좌우로 18%씩
빈 배경이 남았음.

SQUARE 포맷만 `margin`/`outerTop`/`outerBottom`을 50f로 줄임(카드가 커지는 만큼
가로세로 모두 비례해서 채워짐). STORY 포맷의 큰 여백(330f)은 그대로 유지 — 이건
버그가 아니라 의도된 것: 인스타그램 스토리는 상단(진행바)/하단(답장 입력창) 쪽에
자체 UI를 올려서, 그 자리를 비워두지 않으면 앱이 그린 내용이 플랫폼 UI에 가려짐.

카드 내부 레이아웃(`contentTop`/`footerTop`/`pad`/`punchWidth` 등)은 전부 이미
`rect.width()`/`rect.height()`의 비율로 계산돼 있어서, 카드 자체가 커져도 비율은
그대로 유지되고 별도 수정 없이 자동으로 함께 커짐(모자/돋보기/왼쪽 테두리 회피
여백 전부 그대로 안전).

**검증**: Chromium으로 이전 여백값(78/110)과 새 여백값(50/50)을 나란히 렌더링해
카드가 명확히 커지고 좌우 빈 배경이 줄어드는 것을 확인. Kotlin 괄호/주석 균형
재확인.

## v0.21 — 헤더 로고(`logo_ko.png`/`logo_jp.png`) 발바닥 크롭 결함, 디자인팀 재출력으로 해결
"화면 맨 위 타이틀 배너도 짤려있다"는 지적을 받고 실기기 헤더 스크린샷을 확인 —
CSS 레이아웃 문제인 줄 알았는데, 파일을 직접 열어보니 `logo_ko.png`(471x150)는
우측 발바닥 아이콘이, `logo_jp.png`(575x130)는 좌우 양쪽 발바닥 아이콘이 각각
이미지 캔버스 가장자리에서 잘린 채로 저장돼 있었음(`badges/*.png` 때와 같은 종류의
원본 크롭 결함, 코드로 못 고침 — `docs/ASSET_REQUESTS_FOR_DESIGN.md` 5번 참고).

감독 요청대로 "새로 그리지 말고 기존 파일 그대로 기준으로" 크롭만 다시 잡아달라고
현재 파일 2개를 디자인팀에 전달, `lastgeneratedimages.zip`으로 재출력본 회신받음.
새 파일(둘 다 2172x724, RGBA)을 Python으로 검증:
- 네 변(좌/우/상/하) 전부 완전 투명(alpha=0)인 픽셀만 캔버스 경계에 닿아있음 —
  발바닥이 더 이상 잘리지 않고 여백 안쪽에 완전히 들어옴.
- 기존 파일과 동일한 크림색 배경 위에 같은 높이로 맞춰 나란히 렌더링한 비교
  이미지로 글꼴/자간을 직접 대조 — 텍스트("또 열었네?" / "また開いた？") 디자인은
  실질적으로 그대로이고, 발바닥 아이콘만 완전한 형태로 나오면서 텍스트와 같은
  흰색 스티커 테두리 처리로 통일됨. (처음엔 폰트가 바뀐 것처럼 보여 디자인팀이
  새로 그린 게 아닌지 의심했으나, 서로 다른 배경 위에서 비교한 착시였음 — 같은
  배경에 놓고 다시 보니 오해였음을 확인.)

`app/src/main/assets/visual/logo/logo_ko.png`, `logo_jp.png` 두 파일을 새 버전으로
교체(경로/파일명은 그대로라 `index.html` 헤더와 `ShareCardRenderer.kt` 양쪽 다
코드 수정 없이 자동으로 새 에셋을 씀).

**검증**: 실제 `index.html`을 Playwright/Chromium으로 렌더링(시뮬레이션이 아니라
프로덕션 파일 그대로) — KO 상태와 `.lang` 클릭으로 전환한 JP 상태 양쪽 모두
`document.images`에 깨진 이미지가 0개이고, 헤더에 발바닥 아이콘이 잘리지 않고
완전하게 나오는 것을 스크린샷으로 확인(`header_ko.png`, `header_jp.png`). 다만
이번 수정은 원본 이미지 파일 교체이지 Canvas 레이아웃 코드 변경이 아니므로,
`ShareCardRenderer`가 그리는 공유카드 쪽 로고도 실기기로 별도 확인 필요.

## v0.22 — 공유카드 배경 요청(4번) 해결: 등급별 "타일 아닌 하나의" 배경으로 전면 교체
감독이 "이 로고 zip 말고 `openedagainsharebackgroundsandlogosv0.19.zip`가 진짜"라고
정정 — 열어보니 로고 재수정본뿐 아니라 `docs/ASSET_REQUESTS_FOR_DESIGN.md` 4번에서
요청한 공유카드 배경까지 통째로 회신받은 팩이었음(README/QA_REPORT 포함, 총 20개
파일).

- **배경**: 정사각(1080x1080)/스토리(1080x1920) 각각 7종 — `common` +
  NORMAL/RARE/EPIC/LEGENDARY/HIDDEN_01/HIDDEN_02. QA_REPORT로 전부 정확히
  요청 사이즈(size_ok=True)임을 먼저 확인. 미리보기 시트로 직접 확인한 결과:
  캐릭터/프레임 없이 순수 배경만, 발바닥+탐정모자 무늬 유지, 등급별 톤이
  요청 스펙의 프레임 안쪽 색과 맞음(RARE=하늘색, EPIC=라벤더, LEGENDARY=
  골드, NORMAL=따뜻한 크림, HIDDEN_01=옅은 무지개빛 오팔, HIDDEN_02=짙은
  남색 별밤) — `CardStyle.isOpalHidden()`의 두 HIDDEN 계열과 색으로 대조해서
  opal=true → `hidden_01`, opal=false(anomaly) → `hidden_02`로 매핑(주의:
  `frameAsset()`의 기존 hidden_01/02 프레임 파일 인덱스와는 반대 방향이라
  각자 자기 파일의 실제 톤 기준으로 따로 매핑함, 헷갈리지 않게 주석에 명시).
  `common`은 특정 등급 파일이 없을 때의 폴백.
- **로고**: 이번 팩의 `logo_ko.png`/`logo_jp.png`는 v0.21에서 반영한
  2172x724 버전과 발바닥/글꼴이 사실상 동일한 디자인이지만, 원래 요청한
  레거시 캔버스 크기(471x150 / 575x130)로 다시 맞춰 회신됨(QA_REPORT 기준
  안전 여백 19px/24px 확보) — 감독이 지정한 "진짜" 파일이라 이걸로 교체.
- `ShareCardRenderer.kt`: `BitmapShader`/`TileMode.MIRROR` 타일링 코드를
  완전히 제거하고, `backgroundAsset(rarity, opal, format)`이 등급/포맷에 맞는
  파일 경로를 반환 → 없으면 `commonBackgroundAsset(format)` 폴백 → 그것도
  없으면 기존 단색 폴백. 새 배경은 캔버스와 정확히 같은 크기라 별도 스케일링이
  불필요하지만, 방어적으로 `drawCover()`로 그림(향후 크기가 안 맞는 자산이
  와도 안전). 이제 안 쓰는 `BitmapShader`/`Shader` import 제거.
- `bg_pattern_beige.png` 파일 자체는 삭제하지 않고 유지(다른 문서에서 여전히
  참조 중이라 그대로 둠) — 공유카드 렌더러만 새 배경으로 전환.

**검증**: 실제 자산으로 Python/Pillow에서 `frameAlignedRect`/`drawCover` 로직을
그대로 재현해 NORMAL/LEGENDARY/HIDDEN(오팔)/HIDDEN(어노말리)/EPIC(스토리)
5개 조합을 렌더링 — 캐릭터/프레임 없는 순수 배경이 이음매 없이 캔버스
전체를 채우고, 프레임이 그 위에 올바른 비율로 얹히는 것을 확인. 14개 배경
경로(등급 6종 × 포맷 2 + common × 포맷 2)가 실제 asset 디렉터리에 전부
존재하는지도 스크립트로 확인. Kotlin 괄호 균형 재확인(모두 일치). 실기기
Canvas 렌더링 확인은 이번에도 필요.

## v0.23 — 최종 비주얼 에셋 팩 통합: 사건별 전용 일러스트 14종 + 등급 알약 뱃지 + 상태 아트
`docs/UI_VISUAL_DIRECTION_REQUEST.md`(목업 3장 기준 격차 분석)에 대한
디자인팀 정식 회신 — `openedagainfinalvisualassets20260909` 4-part zip
(전체 매니페스트: `art/handoff/2026-09-09-final-visual-assets/`). "지금
작업하고 있어" 이후 받은 실제 결과물이며, 캐릭터/props/frame/ui 아이콘(라벨
없는 버전)/공유배경/로고는 바이트 단위로 v0.22까지 있던 것과 동일함을 직접
diff로 확인(= 그대로 캐리포워드, 재작업 불필요) — 진짜 새 콘텐츠만 골라서
반영:

- **사건별 전용 일러스트 14종** (`incidents/card_ready/incident_*.png`,
  1200×675): `IncidentType` 14종이 캐릭터 포즈 6~7종을 공유하던 것을
  전부 대체. 각 파일은 매니페스트의 `render_mode`가 `overlay`(투명 배경
  위 캐릭터+소품 구성, 기존 방 사진 위에 얹는 용도) 또는
  `scene`(캐릭터까지 포함된 완성된 배경, 그 자체로 전체 배경) 중 하나 —
  `index.html`의 `incidentVisual()`이 이제 `[art, fallbackBg, mode]` 3튜플을
  반환하고 `card()`/`archive()`가 모드에 따라 분기: overlay는 기존처럼
  방/도시 배경 위에 일러스트를 얹고, scene은 일러스트 자체를
  `.scene`(또는 `.archive-visual`)의 배경으로 직접 사용(캐릭터 오버레이
  없음, 코너의 이모지 장식도 `scene-illustrated` 클래스로 숨김 처리).
- **`ShareCardRenderer.kt`도 같은 14개 파일로 교체**
  (`characterAsset()`→`incidentIllustrationAsset()`). 다만 첫 렌더링에서
  실제 문제 발견: 공유카드의 캐릭터 박스는 세로로 긴(~0.7 비율) 모양인데
  일러스트는 전부 가로로 넓음(~1.78 비율, 1200×675/1672×941) — 그냥
  `drawContain`하면 캔버스 폭 기준으로 축소되면서 `overlay` 이미지는(투명
  여백이 넓어서) 실제 캐릭터가 아주 작게 나오고, `scene` 이미지는 박스
  세로 공간의 대부분이 빈 채로 남았음(Python/Pillow로 실제 자산 그대로
  재현해서 확인). 수정: `overlay`는 알파 채널 기준으로 실제 그려진 픽셀의
  바운딩 박스만 잘라낸(`opaqueBounds()`, 투명 여백만 제거하고 실제 그림은
  전혀 자르지 않음) 뒤 `drawContain`; `scene`은 투명 여백이 없는 완성된
  배경이라(= index.html의 `background-size:cover`와 동일 취급)
  `drawCover`로 박스를 꽉 채우도록 크롭. 14개 전부 300×420 박스 기준으로
  다시 렌더링해서 크롭 후에도 주요 피사체가 잘리지 않는지 눈으로 확인.
- **등급 뱃지를 원형 PNG에서 CSS 알약(pill)+아이콘으로 교체**
  (`rarity_symbols/rarity_*.png`, 6종: 발바닥/달/별/왕관/물음표 아이콘).
  디자인팀의 명시적 요청("Build pill background/label in CSS/Canvas; do
  not bake the old round badge into the pill")에 따라, 이미 정의돼 있었지만
  실제로는 안 쓰이고 있던 `.rarity` CSS 클래스(핑크색 배경+텍스트, 등급별
  `--border`/`--badgeText` 변수까지 이미 준비돼 있었음)를 되살려서
  `rarityBadge()`가 `<img class="rarity-img">` 대신
  `<span class="rarity"><img class="rarity-symbol">라벨</span>`을 반환하도록
  교체. `HIDDEN.opal`(오팔/DREAM 계열, 옅은 배경)에 `--badgeText`가
  정의돼 있지 않아 흰 텍스트가 옅은 배경 위에서 거의 안 보이던 대비 문제도
  같이 발견해서 수정. `rarity_hidden_01/02`의 방향은
  `frameAsset()`(카드 프레임)과 같은 방향(hidden_01=짙은 어노말리,
  hidden_02=옅은 오팔) — v0.22의 공유카드 **배경** 팩과는 반대 방향이니
  섞어 쓰지 않도록 각 자산군마다 프리뷰 시트로 직접 확인해서 매핑.
- **빈 상태/잠금 카드 아트** (`states/empty_state.png`,
  `states/locked_card.png`): "오늘의 사건" 탭에 사건이 없을 때의 빈 상태
  문구에 캐릭터 일러스트를 추가(`.empty` CSS를 flex 레이아웃으로 변경).
  보관함의 잠긴(미발견) 슬롯도 빈 칸 대신 자물쇠+발바닥 카드 아트로 표시.
- **보류(이번엔 반영 안 함, 자산만 받아둠)**: 온보딩 화면 2종×KO/JP
  (`onboarding/{ko,jp}/onboarding_0{1,2}_*.png`)과 라벨 있는 UI 아이콘
  20종(`ui/icons/labeled/{ko,jp}/`, `ui/labels/{ko,jp}.json`)은 자산만
  `app/src/main/assets/visual/`에 복사해두고 코드 연결은 다음 작업으로
  미룸 — 매니페스트 자체가 "Onboarding images are full-screen localized
  compositions... implement touch controls in code rather than relying on
  rasterized button artwork"라고 명시했는데, 이 앱엔 애초에 온보딩 플로우
  자체가 없어서(권한 요청 화면이 `render()` 안에 인라인으로만 있음) 이건
  순수 자산 교체가 아니라 새 기능 구현(화면 전환, 버튼 히트 영역, 언어별
  이미지 전환)이 필요해서 별도 커밋으로 분리하는 게 맞다고 판단. 라벨
  아이콘도 현재 탭바/헤더가 텍스트 기반이라 아이콘 기반으로 바꾸려면
  구조 변경이 필요 — 같은 이유로 분리.
- 런처 아이콘은 매니페스트가 "NOT FINAL — retain project current icon"이라고
  명시했으므로 손대지 않음.
- `source_master/`(원본 대용량 마스터 파일, 파트당 최대 17MB대)는 앱에서
  전혀 쓰지 않고 디자인팀 내부 수정용이라 저장소에 커밋하지 않음 — 대신
  매니페스트/QA 리포트/READ ME만 `art/handoff/2026-09-09-final-visual-assets/`에
  보관.

**검증**: 실제 `index.html`을 Playwright로 렌더링 — "사건"/"보관함" 탭,
카드 상세 모달, KO→JP 언어 전환까지 전부 `document.images`에 깨진 이미지
0개 확인. 새 등급 알약 뱃지가 6개 등급(HIDDEN 01/02 포함) 전부 적절한
배경색+대비로 렌더링되는 것을 스크린샷으로 확인. `ShareCardRenderer.kt`는
Python/Pillow로 실제 프레임+배경+새 일러스트 조합을 재현해서 스퀘어/스토리,
overlay/scene 각각 크롭 후에도 캐릭터가 박스 안에 적절한 크기로 들어오는
것을 확인(수정 전: overlay는 캐릭터가 콩알만 하게, scene은 박스 대부분이
빈 배경으로 나오는 버그를 먼저 재현하고 나서 고침). 14개 일러스트 전체를
한 번에 렌더링한 대조 시트로 크롭 후 주요 피사체가 프레임을 벗어나지 않는지
전수 확인. Kotlin 괄호/파운드 균형 재확인.

## v0.24 — 온보딩 화면 2종×KO/JP 연결 (v0.23에서 자산만 받아두고 미룬 항목)
`docs/UI_VISUAL_DIRECTION_REQUEST.md` 4번(온보딩 전용 일러스트)을 실제로
화면에 연결. v0.23 정리 때 밝힌 대로, 이건 자산 교체가 아니라 화면 전환/버튼
히트 영역이 필요한 새 기능이라 별도 커밋으로 분리해뒀던 것.

- **온보딩 이미지 자체가 941x1672 전체화면 완성 컴포지션**(1/2, 2/2, KO/JP
  각각)이고 "다음"/"알림 허용"/"나중에" 버튼과 진행 점(1/2, 2/2)까지 전부
  그림 안에 그려져 있음 — 매니페스트가 명시한 대로 "이 그림을 그대로 배경으로
  쓰고, 실제 탭 인터랙션은 투명 버튼을 코드로 얹어서 만들라"는 방식 그대로
  구현. 두 버튼의 실제 픽셀 좌표를 Python으로 직접 측정해서(색상 기반 경계
  탐지) 이미지 폭/높이 대비 %로 환산 — `.onboard-box`가 `aspect-ratio:
  941/1672`로 항상 원본 이미지 비율을 유지한 채 화면 높이에 맞춰지므로
  (`height:100%`, 가로는 넘치는 만큼 좌우 대칭으로 잘림 — `object-fit:cover`와
  동일한 효과를 순수 CSS로 재현), 버튼의 % 좌표가 기기 화면 비율과 무관하게
  항상 그림 위 버튼과 정확히 겹침. 실제 폰 화면 비율(예: 0.45)이 이미지
  자체 비율(0.5628)보다 세로로 더 길어서 가로만 살짝 잘리는데, 두 버튼 다
  가로 10~90%(중앙 80% 폭)라 여유 있게 안 잘림 — Playwright로 412x915
  뷰포트(실제 폰 화면 비율에 가까움)로 렌더링해서 버튼이 이미지의 실제
  버튼 위치와 정확히 겹치는 것을 확인.
- `state.settings.onboardingSeen`(기존 `save()`/`restore()`가 이미 통째로
  직렬화하는 `settings` 객체에 필드 하나 추가한 것뿐이라 영속화 코드 변경
  없음)이 `false`인 동안 `render()`가 헤더/탭 없이 온보딩 화면만 전체
  출력 — `.app.onboard` 클래스로 평소 페이지 패딩 제거하고 엣지투엣지로.
  두 화면 모두 완료하면 `onboardingSeen=true`로 저장하고 평소 앱(사용정보
  접근 권한 화면 또는 메인 탭)으로 넘어감. `?onboarding=0` 쿼리 파라미터로
  강제 스킵 가능(테스트/스크린샷용 — 실제 기본 동작은 `preview=1`이어도
  최초 실행 시 온보딩이 뜨도록 그대로 둠).
- **"알림 허용" 버튼이 실제로 하는 일**: 이 앱엔 아직 알림 기능 자체가 전혀
  없음(매니페스트에 관련 권한도, `NotificationManager` 사용도 전무했음을
  먼저 확인). 그림이 약속하는 걸 거짓으로 만들지 않기 위해, 실제로 Android
  런타임 알림 권한(`POST_NOTIFICATIONS`, API 33+)을 요청하도록
  `NativeBridge.requestNotificationPermission()`을 추가하고 매니페스트에
  권한 선언 추가. 결과를 기다리거나 분기하지 않는 fire-and-forget 방식 —
  아직 이 권한을 실제로 쓸 알림 기능이 없어서 허용/거부에 따라 앱이 다르게
  동작할 이유가 없고, 화면 문구 자체도 "나중에도 설정에서 바꿀 수 있어요"라
  이 방식과 맞음. "나중에" 버튼은 권한 요청 없이 그냥 온보딩만 완료 처리.
- 이 앱은 `androidx.core` 등 AndroidX 의존성이 전혀 없는(순수 프레임워크
  API만 쓰는) 프로젝트라, `ActivityCompat.requestPermissions()` 대신 API 23+에
  이미 존재하는 프레임워크 `Activity.requestPermissions()`를 직접 호출 —
  minSdk 29라 버전 문제 없음, 새 의존성 추가할 필요도 없음.

**검증**: 실제 `index.html`을 Playwright로 렌더링 — KO 온보딩 1번 화면
스크린샷, "다음" 탭(좌표가 실제 버튼 위치와 일치하는지 `getBoundingClientRect()`로
직접 확인) → 2번 화면 → "나중에" 탭 → `localStorage`에 `onboardingSeen:true`가
저장되고 메인 "사건" 탭으로 정상 전환되는 것을 확인, 페이지 새로고침 후
온보딩이 다시 뜨지 않는 것도 확인(영속화 검증). `navigator.language`를
`ja-JP`로 설정한 별도 브라우저 컨텍스트로 렌더링해서 일본어 온보딩 이미지가
자동으로 뜨는 것도 확인. 두 화면 모두 `document.images` 깨진 이미지 0개.
Kotlin(`NativeBridge.kt`)/매니페스트 XML 문법, 괄호 균형 재확인.

## v0.25 — 사건 카드 배경이 단조롭다는 지적, 등급별 무늬 텍스처 추가
"사건 화면에 사건 카드 배경 너무 단조롭지 않아?" 피드백. 카드 왼쪽(제목/상세/
문구가 있는 텍스트 영역)은 등급별 `--glow` 그라데이션 틴트(`.card:before`,
불투명도 .33)만 깔려 있어서 밋밋했음 — 오른쪽 `scene` 영역은 v0.23에서
일러스트가 들어가 화려해진 반면 왼쪽은 그대로라 대비가 더 두드러졌음.

새 이미지를 따로 만들지 않고 v0.22에서 이미 반영된 공유카드 배경
(`backgrounds/share/1080x1080/bg_*_square.png` — 등급별 톤의 발바닥+
탐정모자 무늬)을 재사용: `.card` 안에 `.card-pattern`이라는 새 레이어를
추가해서(`z-index:-1`, 글로우 틴트 위·본문 내용 아래) 배경 이미지를 낮은
불투명도(기본 .16, HIDDEN은 어두운 배경이라 무늬가 덜 도드라져서 .3)로
깔았음. 등급별 파일 선택은 `cardPatternBg()`로, HIDDEN의 opal/anomaly
매핑은 이 배경 파일들 자체의 방향(`ShareCardRenderer.kt`의
`backgroundAsset()`과 동일: opal=true→hidden_01, opal=false→hidden_02)을
따름 — 바로 위 `rarityBadge()`의 hidden_01/02(심볼 계열, 반대 방향)와
헷갈리지 않게 주석으로 명시.

부수 효과: 공유카드와 웹 카드가 이제 같은 등급별 배경 무늬를 공유해서
비주얼 언어가 더 일관됨.

**검증**: 실제 `index.html`을 Playwright로 렌더링, 5개 등급(NORMAL/RARE/
EPIC/LEGENDARY/HIDDEN) 카드 전부 텍스트 영역에 은은한 무늬가 보이면서도
제목/상세/문구 텍스트 가독성이 그대로 유지되는지 확대 스크린샷으로 확인 —
특히 HIDDEN(어두운 남색 배경 + 흰 텍스트)에서도 무늬가 과하게 튀거나 글자를
가리지 않는 것을 확인. `document.images` 깨진 이미지 0개.

## v0.26 — v0.24 CI 빌드 실패 수정: AndroidManifest.xml 주석 안에 `--`
v0.24 GitHub Actions 빌드가 `com.android.manifmerger.ManifestMerger2$
MergeFailureException: Error parsing AndroidManifest.xml`로 실패. 원인은
v0.24에서 `POST_NOTIFICATIONS` 권한 위에 달아둔 XML 주석 문장 안에 "for --
see that method's own comment"처럼 이중 하이픈(`--`)이 들어있었던 것 — XML
스펙상 주석 본문에는 `-->`로 닫는 부분 말고는 어디에도 `--`가 올 수 없음
(HTML 주석과 달리 엄격하게 금지됨). Python `xml.etree.ElementTree`로
직접 파싱해서 재현 확인 후, 문장을 "for, see that method's own
comment"로 바꿔 이중 하이픈을 제거. 같은 파일 안에 다른 `--` 등장이
없는지 grep으로 재확인, 파싱 성공까지 확인.

이 버그는 이 세션에서 실제로 CI가 실패한 첫 사례 — 지금까지는 전부 로컬
시뮬레이션/Playwright로만 검증하고 실제 GitHub Actions 빌드는 매번 통과했으나,
이번엔 Kotlin/HTML 문법은 다 확인했지만 XML 주석 자체의 스펙 제약(이중 하이픈
금지)은 미처 검증하지 못했음 — 앞으로 XML 파일에 인라인 주석을 달 때는
`--`가 섞여 있지 않은지 직접 확인하는 습관 필요.

**검증**: Python `xml.etree.ElementTree.parse()`로 수정 후 파일이 정상
파싱됨을 확인. v0.25(카드 배경 무늬) 커밋에는 `AndroidManifest.xml` 변경이
없어서 이 버그를 그대로 물려받아 v0.25 CI도 같은 이유로 실패할 상황이었음 —
이 커밋으로 같이 해결.

## v0.27 — "노멀/레어는 됐고 에픽/레전더리는 더 임팩트 있어야 한다" 피드백
v0.25에서 등급별 무늬 텍스처를 추가했더니, 감독이 이번엔 "에픽/레전더리는
그걸로 부족하다"고 콕 집어서 피드백. 지금까지 등급 차이는 색상
(`--border`/`--glow`/`--scene`)뿐이라 상위 등급이라는 느낌이 약했음.

새 에셋을 요청하지 않고 이미 갖고 있는 것만으로 해결:
- **`.card-emblem`**: `brand/rarity_symbols/rarity_epic.png`(별)/
  `rarity_legendary.png`(왕관) 심볼을 카드 우하단에 120px 크게, 아주
  옅은 불투명도(.16)로 회전시켜 깔아서 "각인" 느낌을 줌. `.card-pattern`과
  같은 음수 z-index 레이어라 본문 텍스트 가독성에 영향 없음.
- **`.card-shine`**: 카드 전체를 대각선으로 은은하게 스치는 흰색 하이라이트
  띠를 `@keyframes`로 왕복 애니메이션(4.5초 주기) — 가챠/카드게임에서 상위
  등급 카드에 흔히 쓰는 광택 스침 연출. 카드 맨 위 레이어(z-index:6)라 텍스트
  위도 잠깐 스쳐 지나가지만 순간적이라 가독성 문제 없음.
- **등급별 색상 `box-shadow` 블룸**: EPIC은 은은한 보라색, LEGENDARY는
  금색 그림자를 카드 테두리 밖으로 은은하게 퍼뜨려서 카드가 화면에서 살짝
  떠 보이게 함(기존 공통 `--shadow` 위에 색상 그림자를 추가로 얹는 방식이라
  기존 그림자도 그대로 유지됨).
- NORMAL/RARE/HIDDEN은 감독이 "그대로 괜찮다"고 확인해줘서 손대지 않음 —
  HIDDEN은 이미 전용 다크 테마로 별도 차별화돼 있어서 애초에 대상 밖.
  `card()`의 `impact` 플래그는 `rarityClass(i)` 문자열이 아니라 `i.rarity`를
  직접 검사해서 판단(HIDDEN의 "hidden opal" 두 클래스 케이스와 안 헷갈리게).

**검증**: 실제 `index.html`을 Playwright로 렌더링, EPIC/LEGENDARY 카드를
확대해서 별/왕관 워터마크와 광택 스침, 색상 그림자가 전부 보이면서 텍스트가
그대로 읽히는 것을 확인. NORMAL/RARE/HIDDEN 카드는 시각적으로 변화 없음을
확인. `document.images` 깨진 이미지 0개.

## v0.28 — "그정도로는 특별한 감이 없다": EPIC/LEGENDARY 정적 효과를 애니메이션으로
v0.27의 정적인 색상 그림자+워터마크+한 방향 스침으로는 부족하다는 피드백.
"카드가 가만히 있다"는 인상 자체가 문제라고 판단해서, 이번엔 정적인 값들을
전부 시간에 따라 살아있는 애니메이션으로 바꿈:

- **호흡하는 글로우**: 기존 고정 `box-shadow`를 `@keyframes epicPulse`/
  `legendaryPulse`로 교체 — 링 두께(0~5px)와 그림자 번짐/불투명도가 2.6초
  주기로 커졌다 작아졌다 반복. 최고점에서 링이 눈에 띄게 두꺼워지고 밝아져서
  카드가 "숨쉬는" 느낌.
- **워터마크 회전**: 별(EPIC)/왕관(LEGENDARY) 심볼에 16초 주기의 아주 느린
  연속 회전을 추가(같은 각도로 멈춰있지 않게), 불투명도도 .16→.22로 살짝
  올리고 크기도 120px→130px로 키움.
- **색이 들어간 반짝임**: 기존엔 흰색 한 가지였던 `.card-shine` 스침을
  등급별 색(EPIC=보라, LEGENDARY=금)이 섞인 그라데이션으로 바꾸고 주기도
  4.5초→3.4초로 좀 더 자주 스치게 함.

**검증**: 실제 `index.html`을 Playwright로 렌더링, 같은 카드를 1.3초 간격으로
두 번 캡처해서 나란히 비교 — 글로우 링 두께/밝기가 눈에 띄게 달라지는 것을
확인(펄스 애니메이션이 실제로 동작 중임을 정적 스크린샷 두 장의 차이로
검증). 워터마크 회전 각도도 두 프레임 사이에 달라짐을 확인. `document.images`
깨진 이미지 0개, 텍스트 가독성 유지 확인.

## v0.29 — 실기기 4건 피드백: 상세화면 가독성, 렉, 보관함 배경 누락
v0.28을 실기기에 올려본 뒤 감독이 4가지를 지적:

1. **"사건 카드 상세 화면의 카드 빛때문에 문구가 안보임"** — `.card-shine`이
   카드 전체(제목/상세/문구가 있는 왼쪽 텍스트 컬럼까지)를 거의 불투명한
   흰빛으로 스치고 지나가서, 카드 상세 모달(`openDetail()`이 `card(i,true)`를
   그대로 재사용)에서 실제로 글자가 안 보이는 순간이 있었음. `.card-shine`에
   `clip-path:inset(0 0 0 58%)`를 걸어서 카드 오른쪽(그림/버튼 구역)에만
   스침이 나타나게 하고, 왼쪽 텍스트 컬럼(대략 58% 지점 왼쪽)은 절대 덮지
   않도록 함.
2. **"애니메이션 효과때문에 렉걸림"** — 원인은 v0.28에서 추가한 두 애니메이션:
   `box-shadow`의 번짐/두께 값 자체를 매 프레임 바꾸는 `epicPulse`/
   `legendaryPulse`, 그리고 `background-position`을 매 프레임 바꾸는 스침
   애니메이션. 이 둘은 GPU 합성이 안 되고 브라우저가 매 프레임 실제로
   다시 그려야 해서(리페인트) 카드가 여러 장 스크롤되는 리스트에서 버벅임의
   실제 원인이었을 가능성이 높음 — 반면 워터마크 회전(`transform:rotate()`)은
   원래도 GPU 합성 전용 속성이라 문제 없었을 것. 그림자 펄스는 애니메이션을
   완전히 제거하고 v0.27 수준의 고정값으로 되돌림(렉 해결이 화려함보다 우선).
   스침도 `background-position` 대신 `transform:translateX()`로 슬라이드하는
   막대 자식 요소(`.card-shine-bar`)로 다시 구현 — 시각적으로는 비슷하지만
   GPU 합성만으로 처리되어 리페인트가 없음. 이 두 수정이 위 1번(clip-path로
   텍스트 보호)과도 자연스럽게 맞물림.
3. **"보관함 안에 있는 5초컷/재입장 사건 등이 캐릭터만 있어서 이상함"** —
   실제 원인 파악: `archive()`가 `incidentVisual()`의 3튜플에서
   `[art,,mode]`로 배경(`bg`)을 아예 버리고 있었음. `scene` 모드는 일러스트
   자체가 배경이라 상관없었지만, `overlay` 모드(QUICK_EXIT/REENTRY 등 9종)는
   투명 배경 위에 작게 그려진 캐릭터라 `bg`(방/도시 사진) 없이는 밋밋한
   등급색 배경 위에 캐릭터만 둥둥 떠 있는 것처럼 보였음 — `card()`에서는
   `bg`를 정상적으로 썼는데 `archive()`에서만 빠뜨린 것. `[art,bg,mode]`로
   전부 받아서 overlay 모드도 `bg`를 배경으로 채우도록 수정 — 이제 "사건" 탭
   카드와 보관함 썸네일이 같은 방식으로 보임.
4. **"보관함 일러스트 리메이크 필요해 보임"** — 3번 원인(배경 누락)이 실제
   문제였을 가능성이 높아 3번 수정으로 상당 부분 해소될 것으로 예상 — 수정
   후에도 여전히 리메이크가 필요하다고 느껴지면 구체적으로 어떤 부분이
   아쉬운지 추가 피드백 필요(디자인팀 재요청 여부는 그 다음 판단).

**검증**: 실제 `index.html`을 Playwright로 렌더링 — EPIC 카드 상세 모달을
1.7초 간격으로 두 번 캡처해서 스침이 오른쪽에만 나타나고 제목/상세/문구
텍스트가 두 프레임 모두에서 완전히 읽히는 것을 확인. 보관함 탭에서
QUICK_EXIT/REENTRY 등 overlay 타입 전부가 방 사진 배경을 갖게 된 것을
스크린샷으로 확인. `document.images` 깨진 이미지 0개. 렉 자체는 이 샌드박스에
실기기 프로파일러가 없어 실측은 못했고, box-shadow/background-position
애니메이션 제거·전환이라는 근본 원인 조치만 함 — 실기기 재확인 필요.

## v0.30 — "보관함 배경 돌려쓰는 걸로는 부족하다, 제대로 된 일러스트가 필요"
v0.29에서 overlay 타입(5초컷/재입장 사건 등 9종)에 방/도시 사진 배경을
채워준 것에 대해 "배경 돌려쓰는 걸로는 재미없다"는 재지적. 배경 재사용
자체는 유지하되, 더 근본적인 문제를 찾아서 고침: overlay 타입 일러스트는
1200x675 캔버스에 실제로 그려진 내용(캐릭터+소품)이 캔버스 가운데 작은
영역뿐이라(투명 여백이 큼 — `ShareCardRenderer.kt`의 `opaqueBounds()`
코멘트에 적어둔 것과 동일한 문제), 지금까지 `object-fit:contain`으로
그렸더니 캐릭터가 실제보다 훨씬 작게 나와서 "그림이 부실하다"는 인상을
더 키웠음.

Kotlin 쪽처럼 알파 채널 픽셀을 읽어 바운딩박스를 잘라내는 건 웹뷰
자바스크립트에서 이미지마다 캔버스에 그려서 픽셀을 읽어야 해서 번거로움 —
대신 `object-fit:cover`로 바꿔서 이미지를 확대한 뒤 중앙(캐릭터가 있는
자리) 기준으로 crop하는 방식으로 같은 효과를 훨씬 간단하게 얻음. 잠금
카드(`locked_card.png`)는 카드 전체가 의미 있는 그림이라 그대로
`contain` 유지 — `overlay-fill` 클래스로 overlay 타입에만 적용.

**검증**: 실제 `index.html`을 Playwright로 렌더링, 보관함 탭 14칸 전체를
수정 전/후로 비교 — 5초컷/재입장 사건/단골손님/원점 회귀/목적불명 순찰/
탈출 실패/오늘의 첫 상대/심야 순찰/디지털 미아/새벽 생존자/100회 방문
전부 캐릭터가 눈에 띄게 커지고 타일을 훨씬 잘 채우는 것을 확인.
`document.images` 깨진 이미지 0개. 이 정도로 충분한지, 아니면 9종 전부
"scene" 타입처럼 완전히 새로 그린 배경 일러스트가 필요한지는 감독 확인
필요 — 후자라면 디자인팀에 정식 요청 넣을 예정.

## v0.31 — 등급별 사건 일러스트 인프라 (아직 화면 변화 없음, 파일 도착 대비)
감독이 사건 일러스트 재작업 요청 범위를 최종 확정: HIDDEN 2종 포함 전체
14종 중 12종은 **등급별(NORMAL/RARE/EPIC/LEGENDARY)로 각각 다른 그림**을
받기로 함(`docs/ASSET_REQUESTS_FOR_DESIGN.md` 6번, 총 50장 요청). 문제는
`Rarity`가 `IncidentType`에 고정된 값이 아니라 실사용 점수로 매번 다르게
매겨진다는 것(`IncidentDetector.kt`) — 그래서 지금처럼 타입 하나당 그림
하나만 있는 구조로는 "등급별로 다르게"를 반영할 방법 자체가 없었음. 아직
디자인팀 회신(50장)이 오지 않았지만, 파일이 도착하자마자 바로 꽂아 쓸 수
있도록 인프라만 먼저 준비:

- `index.html`: `RARITY_ILLUSTRATION_VARIANTS`(빈 `Set`으로 시작)와
  `incidentArt(basePath, type, rarity)` 추가 — `${type}_${rarity}` 키가
  이 Set에 있으면 파일명에 `_<등급 소문자>`를 붙인 변형 파일을 쓰고, 없으면
  지금까지 쓰던 단일 기본 파일로 그대로 폴백. `card()`는 `i.rarity`(그
  사건이 실제로 뜬 등급)를, `archive()`는 `top||'NORMAL'`(그 타입으로
  발견한 것 중 가장 높았던 등급)을 넘겨서 각자 맥락에 맞는 등급으로 조회.
- `ShareCardRenderer.kt`: 같은 패턴으로 `rarityIllustrationVariants`(빈
  `Set`)와 `incidentIllustrationAsset(type, rarity)` 추가 — 기존
  `incidentIllustrationAsset(type)`은 `incidentIllustrationBase(type)`으로
  이름만 바꿔서 유지. `render()`가 `incident.rarity`를 넘기도록 호출부 수정.
- 지금은 두 Set이 전부 비어 있어서 **실제 화면은 v0.30과 완전히 동일** —
  50장이 오면 각 언어(웹/Kotlin) Set에 `"QUICK_EXIT_LEGENDARY"` 같은 키만
  추가하고 정해진 파일명(`incident_<기존파일명>_<등급>.png`)으로 에셋
  폴더에 넣으면 그걸로 끝, 추가 코드 변경 불필요.

**검증**: 실제 `index.html`을 Playwright로 렌더링 — "사건"/"보관함" 탭 모두
`document.images` 깨진 이미지 0개, v0.30 스크린샷과 시각적으로 동일함을
확인(폴백 경로가 제대로 동작). Kotlin 괄호 균형 재확인, 호출부가
`incidentIllustrationAsset(incident.type, incident.rarity)` 2-인자로
정확히 바뀐 것도 확인.

## v0.32 — 사건 일러스트 50장 전량 반영, overlay 모드 소멸
v0.31에서 준비해둔 인프라에 실제 파일을 꽂아 넣는 작업. 그 사이 "디자인팀"이
실제로는 감독이 직접 GPT에 이미지를 생성시키는 것이라는 게 드러나서
(`docs/GPT_IMAGE_PROMPTS.md` 참고), 스펙 문서 대신 바로 붙여넣는 프롬프트
50개를 만들어 전달 → 감독이 QUICK_EXIT LEGENDARY 1차 결과를 미리보기로
공유했는데 "5초컷" 장면이 아니라 성벽/깃발/월계관이 나오는 정복 영웅 그림이
나옴. 원인은 LEGENDARY 등급 지시문이 "epic celebratory mood",
"heroically" 같은 추상적인 화려함 지시만 하다 보니 모델이 알아서 무관한
배경 요소를 끌어다 붙인 것 — `GPT_IMAGE_PROMPTS.md`를 전면 개정(등급이
올라가도 원래 장면/설정은 유지하라는 명시적 제약 추가, "heroically"→
"dramatically" 등 판타지/시상식 연상 단어 순화)한 뒤 재생성해서 통과,
ESCAPE_FAILED LEGENDARY도 같은 방식으로 확인받음. 이후 12종×4등급(48장) +
HIDDEN 2종(2장) = 50장 전부를 4개 zip(`MONI_FINAL_50_PART1~4`)으로 회신
받음.

- 파일을 `incidents/card_ready/incident_<타입>_<등급 소문자>.png`(48개)와
  `incident_hidden_loop.png`/`incident_hidden_night_activity.png`(HIDDEN
  2종은 접미사 없이 기존 파일 덮어쓰기)로 배치.
- `index.html`의 `RARITY_ILLUSTRATION_VARIANTS`와 `ShareCardRenderer.kt`의
  `rarityIllustrationVariants`에 12종×4등급 = 48개 `"TYPE_RARITY"` 키를
  전부 추가 — v0.31에서 준비해둔 인프라라 이 두 Set 채우는 것 외에 조회
  로직 변경은 없음.
- **부수 효과(예정돼 있던 정리)**: 새로 받은 50장은 전부 "완성된 배경
  포함" 일러스트(투명 배경 캐릭터 컷아웃이 아님)라, 기존에 overlay
  모드였던 9종(QUICK_EXIT/REENTRY/RETURN_TO_START/PATROL/ESCAPE_FAILED/
  FIRST_CONTACT/NIGHT_PATROL/HUNDRED_VISITS/DIGITAL_LOST)도 이제 나머지
  5종과 똑같이 `scene` 모드가 됨. `index.html`의 `incidentVisual()` 맵과
  `ShareCardRenderer.kt`의 `isSceneIllustration()`(이제 타입 무관하게
  항상 `true`)을 그에 맞춰 갱신 — 결과적으로 v0.29의 overlay 배경 합성
  코드와 v0.30의 `overlay-fill`/`opaqueBounds()`+`drawContain()` 크롭
  경로가 전부 죽은 코드가 됨. 완전히 지우지는 않고(향후 overlay 타입이
  다시 생길 가능성 대비) 주석으로 "더는 어디서도 타지 않음"을 명시해둠.
- 새로 받은 원본이 스펙으로 요청한 1200x675가 아니라 1672x941(같은 16:9
  비율)로 옴 — 종횡비가 같아서 `drawCover`/`background-size:cover` 크롭
  방식에는 영향 없음, 문제 없이 그대로 사용.

**검증**: Playwright로 `index.html?preview=1&onboarding=0` 렌더링 —
"사건" 탭 5장(HIDDEN/EPIC/RARE/NORMAL/LEGENDARY 각 1장)과 "보관함" 탭
14칸 전부 스크린샷 확인, 깨진 이미지 없이 새 일러스트가 각 카드/타일의
배경 전체를 채우는 것 확인(이전엔 overlay 타입이 좁은 캐릭터 하나만 뜨고
나머지는 밋밋한 색 배경이었음). LEGENDARY 카드 상세 모달도 별도로 열어서
`card-shine`/`card-emblem` 이펙트가 새 배경 위에서도 텍스트를 가리지
않고 정상 작동하는 것 확인(v0.29의 `clip-path` 수정이 계속 유효함). JS
문법(`node --check`)과 Kotlin 중괄호/괄호 균형 확인. 실제 Kotlin Canvas
렌더링(`ShareCardRenderer`)은 이번에도 로직 검토로만 확인, 실기기 확인은
아직 필요.

**남은 것**: `incidents/card_ready/` 전체 용량이 91MB로 증가(신규 50장
평균 장당 ~1.5MB) — APK 크기에 영향이 커서 WebP 변환/해상도 축소 여부는
감독 확인 후 별도로 처리하기로 함.

## v0.33 — 보관함 카드 클릭 시 등급별 수집 현황 모달
감독 요청: "보관함에서 습득한 것을 클릭하면 각 등급별로 습득한 것들을
표시하는 모달을 띄워줬으면 좋겠다." v0.32까지는 보관함 타일을 클릭해도
아무 반응이 없었음 — 이번에 `openArchiveDetail(type)`을 추가해서
`.archive-card`(잠긴 카드 제외)에 클릭 핸들러를 연결.

- 일반 12종: NORMAL/RARE/EPIC/LEGENDARY 2x2 그리드 모달. 각 셀은
  `state.history.discoveries[type]`(그 타입으로 실제 발견한 등급 배열,
  `persistSnapshot()`가 채움)에 있으면 그 등급의 실제 일러스트를
  `incidentArt()`로 가져와 표시하고, 없으면 회색 "?" 자리표시자를 표시.
  헤더에 "N/4 등급 수집" 진행도도 같이 보여줌.
- HIDDEN 2종: 등급이 항상 HIDDEN 고정이라 등급별 그리드가 의미 없음 —
  대신 발견한 일러스트 원본 크게 + 이름 + 펀치라인을 보여주는 단일 히어로
  뷰. 아직 발견 못 한 HIDDEN 타입은 애초에 카드가 잠겨 있어 클릭 자체가
  안 되지만, 스포일러 방지 차원에서 함수 안에도 한 번 더 방어 처리.
- 기존 보관함 구조상 일반 12종은 `x.hidden`이 false라 실제 발견 이력이
  하나도 없어도 항상 "발견됨"으로 표시되는 특성이 있음(HIDDEN 2종만
  `locked` 처리 대상) — 그래서 진짜 발견 이력이 0개인 타입을 클릭해도
  아무 반응 없는 "먹통 클릭"이 되지 않도록, 모달은 발견 이력이 비어 있어도
  항상 뜨고 4칸 전부 "?"로 표시되게 함(HIDDEN 타입만 발견 전엔 아예 안 뜸).

**검증**: Playwright로 (1) 실제로 발견 이력이 있는 QUICK_EXIT(NORMAL만
발견) 클릭 → NORMAL 칸만 그림, 나머지 3칸 "?" 확인, (2) HIDDEN_LOOP
클릭 → 히어로 뷰로 그림+이름+펀치라인 확인, (3) 발견 이력이 전혀 없는
DIGITAL_LOST 클릭 → 모달은 뜨되 0/4, 4칸 전부 "?" 확인, (4) 실제 DOM
클릭(함수 직접 호출이 아니라)으로도 모달이 열리는 것 확인, (5) 깨진
이미지 0개. JS 문법(`node --check`) 확인.

## v0.34 — 사건 일러스트 PNG → WebP 전환 (용량 92% 절감)
v0.32에서 반영한 50장(+ 이제 안 쓰이는 구버전 12장)이 전부 PNG라
`incidents/card_ready/` 용량이 91MB까지 늘어난 문제(`docs/OPEN_ISSUES_
AND_NEXT.md` 참고)를 감독이 지적, 실제로 줄일 방법이 있는지 검토 요청.

샘플 3장으로 PNG 재압축/JPEG/WebP를 비교: PNG는 재압축해도 56~57%까지만
줄어듦(그라데이션·사진 느낌 일러스트엔 원래 안 맞는 포맷), WebP q80~85는
원본 대비 5~11%까지 줄어듦 — 육안상 차이 없음을 실제 변환본으로 확인받고
승인받아 전체 62개 파일(활성 50장 + 비활성 구버전 12장)을 WebP q85로
일괄 재인코딩.

- `index.html`의 `incidentVisual()` 14개 base 경로를 `.webp`로 변경,
  `incidentArt()`의 등급 접미사 교체 정규식을 `.png`/`.webp` 둘 다
  처리하도록 일반화(`/\.(png|webp)$/`)
- `ShareCardRenderer.kt`의 `incidentIllustrationBase()` 14개 경로를
  `.webp`로 변경, `incidentIllustrationAsset()`의 접미사 교체 로직도
  확장자에 의존하지 않도록 `lastIndexOf('.')` 기반으로 일반화
- `assetBitmap()`(`BitmapFactory.decodeStream()`)과 WebView `<img>`/
  `background-image`는 원래 포맷 비의존적/WebP 기본 지원이라 디코딩 쪽
  코드 변경은 필요 없었음(순수 데이터 교체)

용량: 94.3MB → 7.2MB(파일 62개 기준, 7.6%). **검증**: Playwright로
사건/보관함 탭 + 보관함 등급별 모달까지 다시 스크린샷 확인, 깨진 이미지
0개, 이전 v0.32/v0.33 스크린샷과 시각적으로 동일함 확인. JS 문법
(`node --check`)과 Kotlin 중괄호/괄호 균형 재확인.

## v0.35 — 하단 탭바 + 설정 화면 + 홈 화면 재구성 + 카드 상세 전체화면화
`docs/ASSET_REQUESTS_FOR_DESIGN.md`/에셋 작업이 일단락된 뒤, 감독이 "우리
아이콘 만든 것들 있잖아? 그건 왜 안 쓰는 거야?"라고 질문 → `ui/icons/`
10종(뒤로/닫기/필터/언어/알림/공유/홈/보관함/기록/설정)이 자산만 받아두고
미반영 상태였다고 답변. 이어서 감독이 "원래 탭바가 아니라 밑에다 탭을
두려고 하지 않았나?"라고 재질문 → `art/reference/target-visual-direction`
목업을 다시 픽셀 단위로 대조해보니, 아이콘 미반영뿐 아니라 **탭바 위치
자체(상단→하단)**, **홈 화면 카드 목록 구조**, **사건 카드 상세가 바텀시트가
아니라 전체화면 페이지**라는 것까지 놓치고 있었던 게 드러남. 목업 3장
전체를 다시 훑어 차이점을 정리해서 우선순위를 확인받은 뒤 반영.

### 1. 하단 탭바 (`tabs()`)
상단 텍스트 3버튼(사건/보관함/기록)을 하단 고정 아이콘+라벨 4버튼(홈/기록/
보관함/설정)으로 전면 교체. `ui/icons/unlabeled/`의 흑백 스티커 아이콘 +
실시간 텍스트 라벨 조합(라벨까지 이미지에 박힌 `labeled/ko,jp/` 세트 대신) —
언어 전환 시 별도 이미지 스와핑 없이 기존 `l()` 패턴으로 바로 처리되고,
활성/비활성 상태도 라이브 텍스트라 CSS만으로 제어 가능. `position:fixed`로
화면 하단에 고정, `.app`의 기존 `padding-bottom:90px`(이전부터 있었지만
안 쓰이던 여백 — 아마 원래 하단 탭바를 염두에 두고 잡아둔 값으로 추정)를
그대로 활용.

**부수 발견**: `ui/icons/unlabeled/*.png` 10종 전부 512x512 캔버스에 실제
글자/심볼은 가운데 110px 정도만 차지(같은 "여백 낭비" 문제를
`incident_*`/`ShareCardRenderer.kt`의 `opaqueBounds()`에서 이미 두 번
겪었음) — 탭바/설정 화면처럼 20~26px로 작게 쓰는 자리에선 점처럼 보여서
알아보기 어려웠음. Python으로 10종 전부 불투명 픽셀 경계 + 12% 여백만
남기고 잘라서 해결.

### 2. 설정 화면 (신규)
이전엔 설정 화면 자체가 없었음(테마/데이터관리/도움말 같은 기능 없음).
언어(기존 `cycleLang()` 재사용)/알림 권한(`N.requestNotificationPermission()`)
/사용정보 접근(`N.hasUsageAccess()`+`N.openUsageSettings()`, 실기기 상태를
실제로 물어봐서 표시)은 실제로 동작하는 행/버튼으로, 테마·데이터 관리·
도움말·앱 정보는 아직 실제 기능이 없어서 정적 정보 행으로만 구현(허위로
토글 가능한 척하지 않음). 사용정보 접근 항목이 있는 화면이 없어서 usage
access 상태를 앱 어디서도 확인할 수 없었는데, 이번에 설정 화면이 그 창구
역할도 겸함. 권한 화면 진입 여부와 무관하게(`state.tab==='settings'`를
usage-access 게이트보다 먼저 체크) 항상 하단 탭으로 도달 가능.

### 3. 홈 화면: 대표 카드 + 압축 리스트
전에는 오늘의 사건 전부를 큰 카드로 나열했는데, 목업은 첫 번째(가장 눈에
띄는) 사건만 큰 카드로 보여주고 나머지는 아이콘+제목+한줄설명+등급 알약의
압축된 한 줄짜리 행(`compactCase()`, `.case-row`)으로 보여줌. `cards`
배열을 `[featured, ...rest]`로 분리해서 반영. 목업엔 각 행에 시간
("19:41")도 있었지만 사건 객체엔 타임스탬프 필드 자체가 없어서(
`IncidentDetector.kt`/`demo()` 둘 다) 없는 데이터를 지어내지 않고 시간
표시는 생략, 대신 이미 있는 `detail()` 설명 문장을 그대로 재사용.

### 4. 사건 카드 상세: 바텀시트 → 전체화면 페이지
`openDetail()`이 `#overlay`에 바텀시트를 그리던 방식에서, `state.detailItem`
을 설정하고 `render()`를 다시 부르는 "페이지 전환" 방식으로 교체 —
`render()`는 `state.detailItem`이 있으면 브랜드 헤더/하단 탭바 없이
`detailPage()`만 그림(뒤로가기/등급 알약/공유 아이콘으로 된 전용 헤더).
통계 박스("이 사건의 기록")는 목업처럼 고정 3줄(합계횟수/평균시청시간/
주요시간대)을 흉내내지 않고, `i.metrics`에 실제로 있는 필드만큼만
동적으로 행을 만듦(`metricRow()`) — 없는 지표를 지어내지 않으면서도
목업의 "통계 박스" 형식은 유지.

**실제로 발견한 버그 2건**(둘 다 이 작업 도중 자체 검증 과정에서 발견):
1. HIDDEN 등급의 `.hidden{background:#071C29;color:#E9FBFF}`가 카드
   전용으로 만들어진 규칙인데, `detailPage()` 루트 div에 그대로 재사용하니
   페이지 전체가 남색 배경+거의 흰색 글자가 되어, 흰 배경인 통계 박스
   안 텍스트가 안 보이게 되는 회귀가 생김. `.detail-page{background:
   var(--bg) !important;color:var(--ink) !important}`로 고정하고, `--border`/
   `--scene` 커스텀 프로퍼티(배경색에 안 걸림)만 물려받게 해서 해결 —
   목업도 카드 상세 화면은 등급과 무관하게 항상 밝은 배경이었음.
2. 통계 박스 라벨(`METRIC_LABELS`)을 처음에 모듈 최상단 `const` 객체로
   만들면서 `l(...)` 호출을 그 안에서 즉시 평가해버림 — `l()` 자체는
   호출 시점의 언어를 읽지만, "그 결과를 담은 객체"는 페이지 로드 시점(항상
   한국어) 값으로 굳어버려서 언어를 일본어로 바꿔도 통계 라벨만 한국어로
   남는 버그. Playwright로 실제 언어 전환 후 DOM 텍스트를 직접 읽어서
   발견. `metricLabel(k)` 함수로 바꿔서 호출할 때마다 새로 평가되게 수정.

**검증**: Playwright로 4개 탭 전체(사건/기록/보관함/설정) + 대표카드 실제
클릭 + 압축 리스트 행 실제 클릭 + 뒤로가기 버튼 + 보관함 등급별 모달(v0.33,
`closeOverlay()`로 함수명 분리 후에도 정상 동작) + 언어 전환(한국어↔일본어,
탭바 라벨/설정 화면/상세 페이지 통계 라벨까지 전부) + 공유 버튼 클릭 시
상세 페이지가 실수로 열리지 않는지(`event.stopPropagation()` 유지 확인)
까지 전부 확인, 깨진 이미지 0개.

## v0.36 — 실기기 피드백 7건 일괄 수정
감독의 실기기 피드백 7건을 하나씩 재현/원인 확인 후 수정.

1. **온보딩 화면 잘림**: `.onboard-box`가 `height:100%` + `aspect-ratio:
   941/1672`로만 크기를 정해서, 이 비율보다 좁고 긴(거의 모든 최신
   안드로이드 폰) 화면에서는 박스 너비가 화면 너비를 초과해 `.onboard-
   frame`의 `overflow:hidden`에 잘려나감 — Playwright로 393x851 뷰포트를
   재현해서 실측: 박스 폭 479px인데 화면은 393px, 좌우 각 43px씩 잘림
   확인. `width:min(100vw,100vh*941/1672);height:min(100vh,100vw*1672/941)`
   로 교체 — 화면 비율에 따라 너비/높이 중 실제로 제약이 되는 쪽을 CSS
   `min()`만으로 골라써서(JS 없이) 어떤 기기에서도 전체 디자인이 잘리지
   않고(레터박스만 생김, 크롭 없음) 다 보이게 수정.
2. **안드로이드 16 출시 고려 부족**: `AndroidManifest.xml`에
   `android:enableOnBackInvokedCallback="true"` 추가 — targetSdk 36에서
   예측형 뒤로가기(predictive back) 제스처를 쓰려면 명시적으로 옵트인
   해야 하는데 안 돼 있었음. `MainActivity`의 기존 `onBackPressed()`
   오버라이드는 이 플래그를 켜도 시스템의 호환 경로를 통해 그대로
   호출되므로 동작 변경 없이 안전하게 추가 가능.
3. **빛나는 애니메이션이 부자연스러움**: `.card-shine`을 애니메이션 정지
   프레임으로 캡처해서 원인 특정 — (a) 키프레임이 `0%,100%→translateX(0)`
   `50%→translateX(260%)`라서 오른쪽으로 쓸고 지나간 뒤 매 사이클마다
   다시 왼쪽으로 되돌아오는 "와이퍼" 왕복 운동이었음(빛이 이렇게 움직이는
   경우는 없음) — `0%→시작, 35%~100%→화면 밖 끝 위치 유지`로 바꿔서 한
   방향으로만 쓸고 지나간 뒤(양 끝 다 클립 영역 밖이라) 안 보이게 대기,
   자연스러운 단방향 반복으로 수정. (b) 정점 밝기가 `rgba(255,255,255,
   .82)`로 너무 강해서 지나가는 순간 공유 버튼 글자/일러스트 숫자가
   완전히 하얗게 지워짐 — `.4~.42`로 낮춰서 내용은 그대로 보이는 은은한
   틴트로 조정.
4. **버튼 크기/모양이 들쭉날쭉함(뒤로가기 버튼 등)**: `.lang`/`.icon-btn`/
   `.share`/`.sheet-close`/`.primary`/`.tabbtn`이 각자 다른 radius(13~
   16px)와 padding으로 따로 만들어져서 실제 렌더링 높이가 32~48px로
   들쑥날쑥했고, 특히 `.icon-btn`(뒤로가기/공유 아이콘)은 42x42px로
   안드로이드 권장 최소 터치 타깃(48dp)에 못 미쳤음. `:root`에
   `--btn-radius:16px`/`--btn-min:46px` 공통 토큰을 추가하고 위 버튼
   클래스 전부를 여기에 맞춤 — 시각적 통일성 + 터치 타깃 크기 둘 다 해결.
5. **헤더 타이틀이 아이콘과 동떨어짐(일본어 특히 심함)**: `logo_ko.png`/
   `logo_jp.png` 원본 파일 자체에 투명 여백이 크게 박혀있었음(불투명
   픽셀 기준 ko는 캔버스의 7.8%, jp는 무려 20%가 좌측 여백) —
   `object-position:left center`로 그리다 보니 이 여백만큼 아바타
   아이콘과 로고 텍스트 사이가 벌어져 보였고, jp가 훨씬 심했던 게 정확히
   이 수치 차이 때문이었음. 두 파일 모두 불투명 픽셀 경계로 재크롭(다른
   자산들과 동일한 패턴)해서 해결.
6. **공유 카드가 프레임+일러스트를 그냥 합성한 느낌**: `ShareCardRenderer.
   kt`의 sceneBox가 예전(캐릭터 투명 컷아웃이 프레임 배경 위에 얹히던
   시절) 설계 그대로 남아있었음 — v0.32부터 일러스트가 전부 완성된
   배경 있는 그림으로 바뀌면서, 각자 다른 배경/색감을 가진 사각형
   그림이 카드 프레임 위에 각지고 밋밋하게 얹히는 모양이 됨(웹 버전은
   'scene' 타입에서 일러스트 자체가 카드의 배경이 되므로 이 문제가 없음).
   sceneBox에 (a) 둥근 모서리 클리핑, (b) `BlurMaskFilter` 기반 은은한
   그림자, (c) 등급 팔레트의 `border` 색으로 테두리 스트로크를 추가해서
   "따로 붙인 사각형"이 아니라 "카드 안에 자연스럽게 놓인 사진" 느낌으로
   조정. 이 세션에서는 실제 기기/JVM으로 Kotlin Canvas를 실행할 수 없어
   Python/PIL로 동일한 좌표·연산을 재현해 전후 비교 이미지로 확인(기존
   방식대로 실기기 최종 확인은 아직 필요).
7. **전체적인 재구성/자연스러운 조정 요청**: 위 1~6번이 이 요청의 구체적인
   항목들 — 개별 수정으로 커버.

**검증**: 1/3/4/5번은 Playwright로 실측(온보딩 박스 rect 좌표, 애니메이션
프레임 캡처+픽셀 diff, 버튼 bounding box 크기, 헤더 KO/JA 스크린샷)까지
전부 확인. 2번은 매니페스트 XML 파싱 확인(v0.26 때 겪었던 "XML 주석 안에
`--` 금지" 실수를 이번엔 작성 중에 미리 피함). 6번은 Python 시뮬레이션.
기존 4개 탭 + 보관함 모달 + 언어 전환 회귀 스위트 전부 재확인, 깨진 이미지
없음.

## v0.37 — 공유 카드 TCG 스타일 전면 재설계, Kotlin 포팅
v0.36 item 6의 "프레임+일러스트 합성 느낌" 수정으로는 부족하다는 감독
판단 — "포켓몬카드나 유희왕카드 참고해서" TCG 트레이딩카드 스타일로
완전히 새로 설계하자는 요청. 실기기/에디터가 없는 이 샌드박스에서는
Kotlin Canvas를 직접 실행해 확인할 수 없어, Python/PIL로 동일한 좌표·
연산을 재현하는 목업(`sim_tcg_v5.py`~`v16.py`)을 만들어 감독과 여러
라운드 반복한 뒤("좋아 일단 이걸로 확정지어보자") 확정된 v16 디자인을
실제 `ShareCardRenderer.kt`/`CardStyle.kt`로 포팅.

**핵심 아키텍처 전환**: 이전 시도들은 GPT에게 "카드 한 장 전체"(헤더/
아트/정보 패널 좌표까지 포함)를 통짜 이미지로 요청했는데, 등급별로 5번
따로 생성하다 보니 내부 패널 위치가 매번 미묘하게 달라지는 문제
("카드마다 사이즈가 다 틀리다")가 반복됨. 해결책: `cards/frame_bg/
<rarity>.webp`는 이제 순수 분위기 배경 + 테두리 장식만 담당(내부 패널
요구조건 완전히 제거), 실제 콘텐츠(아트창, 헤더/정보 패널, 등급 칩,
제목, 엠블럼, 케이스 태그, 로고)는 전부 `ShareCardRenderer.kt`가 고정
좌표(`CardLayout`, 1024×1536 기준, 5등급 전부 동일)로 직접 그리고
`Format.SQUARE`/`STORY`마다 하나의 배율로만 통일 스케일링 — 좌표
스펙은 `docs/CARD_LAYOUT_SPEC.md`에 단일 진실 공급원으로 문서화.

세부 폴리시 라운드(전부 감독 피드백 순서대로):
1. 히든 엠블럼/타이틀을 "좀 더 히든스럽게" — 평범한 금색 "?" 대신
   이중 글로우 링 + 궤도를 도는 작은 점 10개 + 글로우 처리된 글리프로
   교체.
2. EPIC 이상에 fx(반짝임/글로우) 추가 — 엠블럼 주위에 8각 반짝이 별
   escalation(EPIC 6개, LEGENDARY는 이중 글로우 + 9개).
3. 일러스트 창을 살짝 축소(높이 935px) — 소스 일러스트의 16:9 비율에
   더 가까워져서 cover 크롭도 덜 공격적이 됨(작아졌는데 더 많이 보임).
4. 등급 표시를 밋밋한 문구가 아니라 등급별 색이 있는 칩(pill)으로 —
   처음엔 EPIC 이상만 했다가 "노멀도 레어도 해줘"로 전 등급 확대.
5. 카드 이름(제목)에 TCG식 foil 처리(글로우+아웃라인+그라디언트 채움)
   추가 — 첫 시도는 가로 그라디언트라 밝은 EPIC/LEGENDARY 패널 위에서
   글자 위치에 따라 일부 글자가 거의 안 보이는 가독성 문제 발견 →
   세로 그라디언트로 교체해서 모든 글자가 동일하게 음영지도록 수정
   (`draw_foil_text`/`drawFoilText` 참고).
6. HIDDEN 칩을 가장 화려하게(그라디언트+반짝이 2개) — "가장 얻기
   힘든거니까".
7. HIDDEN 제목은 "아예 무지개색으로" — 가로 7색 무지개 그라디언트.
   HIDDEN 패널이 어두운 남색이라 가로 방향이어도 모든 색이 배경과
   충분히 대비돼 5번의 가독성 문제가 재발하지 않음.

**Kotlin 포팅 시 발견한 실제 버그**: `Paint(...).apply { }` 블록 안에서
`color = color`/`this.alpha = alpha`/`strokeWidth = strokeWidth`처럼
우변이 Paint 자신의 프로퍼티명과 겹치는 파라미터를 그대로 대입하면,
Kotlin이 우변도 리시버(Paint)의 프로퍼티로 해석해버려서 의도한 바깥
파라미터 값이 조용히 무시됨(원인 파악 전엔 별/글로우가 전부 검은색
또는 기본값으로 나올 뻔한 버그). `drawFoilText`의 그라디언트 shader
설정도 동일 패턴으로 로컬 변수명이 겹쳐서 그라디언트 자체가 무시될
뻔함. 모든 헬퍼 함수의 파라미터/로컬 변수명을 Paint 프로퍼티명과
절대 겹치지 않게(`tint`/`fillColor`/`outlineWidth`/`gradientShader`
등) 고쳐서 해결.

프레임 배경 5종(`cards/frame_bg/*.webp`)과 메달리온 셸 5종
(`cards/medallions/*.webp`)은 PNG에서 WebP(q85)로 변환해 추가(15.3MB
→ 1.4MB), 기존 프로젝트의 용량 절감 관례(v0.34 참고) 그대로 적용.

**검증**: 이 세션에는 로컬 JVM/kotlinc/Gradle이 없어 실제 컴파일은
불가능(`which kotlinc kotlin` 빈 결과로 확인) — 대신 괄호/중괄호 균형
스크립트 검사와 전체 코드 수동 재검토(특히 위에서 발견한 Paint
shadowing 버그 패턴을 전 파일에 걸쳐 재검색해 전부 수정)로 정적
검증. 좌표/색상/레이어 순서는 감독이 실제로 확정한 `sim_tcg_v16.py`
렌더 결과와 1:1 대응하도록 맞춤. 실기기 최종 확인은 아직 필요(v0.36
item 6와 동일한 검증 공백 — 이 렌더러는 매번 이 한계를 안고 감).

## v0.38 — 실기기 피드백 8건 일괄 수정
감독이 v0.37 APK를 실기기에 설치해보고 스크린샷 5장과 함께 준 피드백
8건을 하나씩 수정.

1. **공유 버튼이 자동으로 갤러리 저장**: `ShareCardRenderer.saveAndShare()`가
   공유 시트를 열기도 전에 `MediaStore.Images.Media`로 항상 Pictures 갤러리에
   영구 저장부터 하고 있었음 -- 사용자가 실제로 공유를 완료했는지와 무관하게.
   캐시 전용 파일(`cacheDir/shares/share_card.png`, 매번 덮어씀)에 쓰고
   `FileProvider`로 `content://` Uri를 공유 시트에 넘기도록 교체 -- 사용자가
   시트 안에서 직접 "저장" 대상을 고르지 않는 한 갤러리에 아무것도 남지 않음.
   `androidx.core:core` 의존성 신규 추가(이 앱의 유일한 AndroidX 의존성),
   매니페스트에 `FileProvider` provider 선언 + `res/xml/file_paths.xml` 신규.
2. **모달이 한 화면에 안 들어가고 스크롤 시 닫기 버튼이 사라짐**: `.sheet`가
   `overflow:auto`로 손잡이/제목/닫기 버튼을 전부 한 덩어리로 스크롤시켜서,
   내용이 길면(또는 화면이 작으면) 닫기 버튼 자체가 스크롤해야 보이는 경우가
   있었음. `.sheet`를 flex column으로 바꿔 손잡이/닫기 버튼은 고정, 중간
   콘텐츠만 `.sheet-scroll`로 감싸 필요할 때만 자체 스크롤 -- 닫기 버튼은
   항상 화면 안에 보임(Playwright로 `getBoundingClientRect()` 검증).
3. **일본어로 전환해도 공유 카드 로고가 한국어**: v0.37 TCG 재설계 때
   `drawTcgCard()`의 로고 조회가 `render()`가 받는 `lang` 파라미터를 아예
   안 쓰고 `"logo/logo_ko.png"`를 하드코딩하고 있던 회귀 -- 감독이 보낸
   일본어 카드 스크린샷에서 로고만 한글로 나온 것으로 확인. `lang`을
   `drawTcgCard()`까지 관통시켜 `ja`일 때 `logo_jp.png`를 쓰도록 수정
   (index.html의 `header()` 로고 교체와 동일한 `lang` 소스).
4. **상태표시줄까지 화면이 표시됨**: `MainActivity.kt`가 API 30+ 전부에서
   `setDecorFitsSystemWindows(false)` + 투명 바로 스스로 edge-to-edge를 켜고
   있었음 -- 정작 강제되는 건 Android 15(API 35)부터뿐. API 30-34는 원래
   불필요했던 선택이라 상태표시줄 영역에 콘텐츠가 번져 보이는 원인이 됨.
   API 35+ (targetSdk 36에서 실제로 피할 수 없는 구간)에서만 edge-to-edge를
   유지하고, 그 아래는 `AppTheme`의 불투명 상태/내비게이션 바(`#FAF6ED`)로
   되돌림.
5. **오늘의 사건 카드 빛 애니메이션이 여전히 부자연스러움**: v0.36에서
   왕복 운동(wiper)은 고쳤지만, `ease-in-out` 타이밍이 스침 구간(0%→35%)
   전체에 걸려서 빛이 "천천히 감아 올렸다가" 움직이는 인위적인 도입부가
   남아있었음 -- 실제 빛 반사는 그렇게 시작하지 않음. `ease-out`(즉시 최고
   속도로 시작해서 빠져나갈 때만 감속)으로 바꾸고, 스침 구간을 전체 주기의
   35%에서 18%로 줄이고 주기 자체도 4.5s→6s로 늘려서 반짝임 사이 여백이
   더 차분하게 느껴지도록 조정.
6. **전반적인 가독성**: `--muted`(통계 라벨/상세 설명/설정 부제 등 앱
   전체의 보조 텍스트 색)가 배경 대비 3.36:1(흰 카드 배경 대비로도
   3.7~3.8:1)로 WCAG AA 최소 기준(4.5:1) 미달이었음 -- 같은 색조를
   유지하면서 어둡게 조정(`#6B5F54`, 실측 대비 5.5:1 이상). 가장 작았던
   10~11px 라벨류(탭바 라벨, 미니 통계, 케이스 ID, 필, 압축 리스트 부제,
   설정 부제, 보관함 카드 라벨 등)를 1px씩 상향.
7. **탭 이동 시 스크롤 위치가 유지돼 빈 화면이 보임**: `#app` innerHTML을
   통째로 교체하는 SPA 구조라 브라우저가 스크롤을 알아서 리셋하지 않음 --
   홈에서 스크롤한 채로 기록/보관함 등으로 이동하면 새 탭이 그 위치에서
   시작해 내용이 짧으면 아래가 비어 보임. `setTab()`/`openDetail()`/
   `closeDetail()`(전체화면 사건 상세도 같은 문제) 전부에
   `window.scrollTo(0,0)` 추가.
8. **보관함 카드 탭 시 파란 하이라이트 잔상**: WebView 기본
   `-webkit-tap-highlight-color`가 탭 후 바로 안 사라지고 남아있던 문제 --
   `*{-webkit-tap-highlight-color:transparent}`로 앱 전체에서 비활성화
   (`.share:active` 등 명시적으로 정의된 눌림 효과는 그대로 유지).

작업 중 감독 스크린샷에서 추가로 발견한 실제 버그 1건도 같이 수정:
사건 상세 페이지의 ESCAPE_FAILED 통계에 `windowMs` 라벨이 없어서 원시
JS 키 이름이 그대로 노출되고 있었음(`metricLabel()`의 `default` 폴백) --
`재실행 구간`/`再起動の時間幅`/`Reopen window` 케이스 추가.

버전 38/0.38.0. Playwright(393x851)로 검증: `-webkit-tap-highlight-color`
전역 적용 확인, 홈/보관함 탭 가로 스크롤 없음, 탭 전환 전후
`window.scrollY` 0으로 리셋, 보관함 상세 모달의 `.sheet-close`가 항상
뷰포트 안(스크롤 불필요), `windowMs` 라벨 정상 출력, 설정 화면 버전
문자열 갱신 확인, `@keyframes cardShine`의 실제 CSSOM 값(`18%,100%`/
`ease-out`/`6s`) 확인. Kotlin 쪽(FileProvider, edge-to-edge 분기, lang
로고)은 로컬 JVM/kotlinc 부재로 실제 컴파일은 이번에도 CI에 의존 --
괄호 균형 검사와 전체 수동 리뷰로 정적 검증.

## v0.39 — 카드 빛 효과, 감독이 직접 만든 프로토타입으로 교체
v0.38에서 타이밍(ease-in-out→ease-out, 스침 비율/주기)만 조정했는데도
감독이 "그냥 한줄 경계선으로 빛이 생기는 효과잖아"라고 재차 지적 -- 실제로
`.card-shine-bar`는 회전된 사각형 DIV에 세로 그라디언트를 입힌 것뿐이라,
타이밍을 아무리 만져도 빛의 생김새(각지고 균일한 띠) 자체는 그대로였음.

감독이 이 대화에서 보낸 v0.38 확인용 영상(`shine_v038_cropped.webm`)을
직접 화면 녹화 → 다른 AI 도구로 재구성 → `card_shine_soft.mp4` +
`card-shine.css` + `card_preview_base.png` + `README.txt`로 묶은
`card_shine_soft_pack.zip`을 만들어 보내줌. 받은 mp4가 실제로 감독이
보낸 게 맞는지(같은 카드/케이스번호였음) 먼저 확인차 되물었고, 확인 후
아래처럼 검증·반영:

- **육안으로는 효과가 거의 안 보여서** (피크 알파가 0.18로 아주 은은함)
  프레임을 정지 이미지와 픽셀 diff로 비교해 실제로 대각선 띠가 이동하며
  나타난다는 걸 정량적으로 확인 (diff 최댓값 프레임에서 로컬 픽셀 차이
  199/765 확인, 카드 배경이 압축된 mp4라 원본 대비 실제 렌더링에서는 더
  또렷할 것으로 판단).
- 기술적 차이: 기존 방식은 회전된 고정폭 DIV(`.card-shine-bar`, rotate+
  translateX)였는데, 새 방식은 `.card` 자체의 `::after` 의사요소 하나에
  이미 108도로 기울어진 대각선 그라디언트를 넣고 그 안에서만 슬라이드시켜
  "각진 박스가 지나가는" 느낌 자체가 원천적으로 없음. 여기에 위치 이동뿐
  아니라 opacity까지 같이 페이드 인/아웃(0%~8% 숨김 → 13%~43% 표시 →
  49%부터 다시 숨김, 4.8s linear)시켜서 "슥 나타났다 슥 사라지는" 자연스러운
  느낌 추가. `prefers-reduced-motion` 대응도 새로 포함.
- 등급별 색조(보라/금색) 구분은 의도적으로 버림 -- 실제 홀로그램/유리
  반사는 카드 고유색과 무관하게 대체로 흰색이라, 색을 안 넣는 쪽이 더
  사실적이라고 판단(감독에게 별도 확인 없이 진행한 판단 사항이라 보고
  필요).
- `.card`가 이미 `border-radius`/`overflow:hidden`/`isolation:isolate`를
  갖고 있어서, 새 클래스를 자식 DIV 2개(`.card-shine`+`.card-shine-bar`)
  대신 `.card` 자체에 바로 얹는 구조로 단순화 -- `card()` 함수의 `cls`
  조합에 `card-shine`을 추가하고 `impactLayers`에서 옛 shine 마크업 제거.
- **텍스트 가독성 재확인**: 새 효과는 v0.29가 걱정했던 clip-path 텍스트
  보호가 없는 구조라, 스침이 대사/제목 텍스트 위를 지나가도 안전한지
  Playwright로 애니메이션을 여러 위상(phase)에 고정시켜 캡처 -- 피크
  알파가 워낙 낮아(0.18) 어느 프레임에서도 텍스트가 전혀 안 씻겨나감을
  확인.

버전 39/0.39.0. Playwright로 클래스 조합(`card epic featured card-shine`),
`@keyframes card-soft-shine` CSSOM 값, `prefers-reduced-motion:reduce` 시
애니메이션 비활성화, 여러 애니메이션 위상에서의 텍스트 가독성, 가로
오버플로 없음까지 전부 확인.

## v0.40 — 카드 빛 효과, "선처럼 보임" 근본 원인 재수정
v0.39에서 감독이 만든 프로토타입(card-shine.css)을 그대로 반영했는데,
실기기에서 "뭐야 선이 지나가는데?"라는 지적 -- v0.39 CSS도 결국 "선"으로
보였음. 처음엔 가장자리가 안 부드러워서 그런가 싶어 `filter:blur(16px)`를
추가했다가, 실제로 픽셀 단위 스캔(카드 배경과 분리한 순수 그라디언트를
평평한 배경 위에 놓고 모든 translateX 오프셋에서 스크린샷 후 픽셀 값
비교)으로 검증해보니 **가장자리는 이미 충분히 부드러웠음**(인접 픽셀
최대 밝기 차 2/255) -- 블러는 애초에 문제가 아닌 걸 고치려던 것.

진짜 원인: 그라디언트의 투명→피크→투명 구간이 전체 그라디언트 길이의
43%~57%, 단 14%에만 몰려있어서, 가장자리를 아무리 부드럽게 해도 결국
"양쪽이 어둡고 가운데만 밝은 좁은 띠(획)" 모양 자체는 그대로였음 --
6배 명암 대비로 증폭해서 시각적으로 직접 확인해보니 명백한 대각선
"선"이었음(실물 유리/홀로 반사는 이런 좁은 띠가 아니라 넓게 퍼지는
은은한 빛임).

수정: 투명→피크→투명 구간을 그라디언트 전체(0%~100%)로 넓혀서 밝기가
스침 내내 완만하게 올라갔다 내려가게 만듦 -- "좁은 띠"라는 구조 자체를
없앤 것. 같은 방식(순수 그라디언트만 분리해서 매 오프셋 스캔 + 6배 증폭
시각 비교)으로 재검증, 이제는 넓고 부드러운 사선 광택으로 보임을 확인.
블러는 필요 없어져서 제거 -- 애초에 "좁은 띠"가 없으면 부드러움을 만들
필요가 없고, 이 정도로 큰(카드의 2.3배) 의사요소에 매 프레임 실시간
블러를 돌리는 실기기 성능 부담도 덤으로 피함. 실제 카드 위에서 여러
애니메이션 시점을 캡처해 텍스트 가독성도 재확인(넓어진 빛이 순간적으로
카드의 더 많은 부분을 동시에 비추게 됐지만, 피크 알파를 낮춰서(0.18→
0.15) 문제 없음 확인).

버전 40/0.40.0.

## v0.41 — 카드 빛 효과, CSS 스침 완전 폐기 → 아트창 전용 Canvas 홀로그램
v0.38~v0.40 세 차례 모두 CSS 그라디언트로 시도했지만 실기기에서 결국
"선이 지나간다"는 지적을 벗어나지 못함(v0.40 문서 참고). 감독이 세 번째로
보낸 팩(`card_holo_v2_pack.zip`)은 접근 자체를 바꾼 프로토타입 --
포켓몬 카드 CSS 프로젝트(https://poke-holo.simey.me/)를 참고한 순수
Canvas 2D 렌더러(`card-holo.js`)로, 무지개 회절광 + 유리 클리어코트
타원형 글레어 + 고정된 반짝이 조각(빛 각도에 따라 반짝이지만 이동하지
않음) + 테두리 rim light를 하나의 가상 광원 각도로 전부 묶어서 그림.

**CSS 3연속 실패의 근본 이유가 이번에 명확해짐**: CSS 오버레이는 카드
전체(또는 그 일부) 위에 얹는 구조라 결국 "직사각형/띠" 형태를 벗어날 수
없었음. 이 Canvas 방식은 효과 자체를 아트창(`.scene`) 내부 픽셀에만
가둬서 텍스트 영역에 구조적으로 닿을 수 없음 -- 마스크나 clip-path로
"피하는" 게 아니라 애초에 다른 요소라 물리적으로 못 건드림.

**원본 프로토타입을 그대로 못 쓴 이유와 일반화 작업**:
- 원본은 이 화면의 특정 스크린샷(380x326)에 정확히 맞춘 하드코딩
  좌표로 "달빛 근처는 더 밝게", "고양이 얼굴은 보호" 같은 보정을
  넣어뒀음 -- 실제 앱은 카드마다 완전히 다른 일러스트를 쓰고 아트창
  크기도 기기 화면 폭에 따라 달라지므로, 이 좌표들은 이 카드 한 장에만
  들어맞고 다른 조합에서는 틀린 위치를 가리키게 됨. 캔버스를 `.scene`의
  실제 렌더링 크기(`getBoundingClientRect()`)에 맞춰 동적으로 잡고,
  일러스트별 하드코딩 보정은 전부 제거 -- 남은 건 반경 기반 그라디언트
  게이트뿐이라 어떤 일러스트에도 자연스럽게 적용됨.
- 원본은 `getImageData()`로 밝기 기반 알파 마스크(밝은 부분이 더 반짝)를
  만들었는데, **테스트 중 실제로 재현되는 치명적 버그를 발견**:
  `file://`로 불러온 이미지를 그린 캔버스에서 `getImageData()`를
  호출하면 크로미움 계열 브라우저가 "cross-origin으로 오염된 캔버스"로
  간주해 SecurityError를 던짐(Playwright로 이 WebView와 동일한 file://
  로딩 방식을 재현해서 확인 -- 실제 WebView도 크로미움 계열이라 같은
  문제가 날 가능성이 높다고 판단). 카드마다 무조건 크래시하는 셈이라,
  `getImageData`/`putImageData`를 이 파일에서 아예 전부 제거하고 밝기
  마스크는 균일한 마스크로 대체 -- 남은 연산(drawImage/그라디언트/
  compositing)은 전부 "쓰기" 연산이라 캔버스 오염과 무관하게 항상 허용됨.
- 반짝이 조각 클립/테두리 rim light도 "카드 전체 기준" 하드코딩 좌표에서
  "캔버스 자기 자신의 크기" 기준으로 바꿔서, 아트창을 벗어나거나 카드
  테두리를 넘어가는 일이 구조적으로 불가능하게 함.

`render()`에 매 호출 시작 시 `stopHolo()`(이전 애니메이션 루프 취소) +
`cases` 탭 렌더 직후 `mountHolo()`(새 캔버스 마운트) 훅 추가. 캔버스가
DOM에서 사라지면(다음 render() 호출로 #app이 통째로 교체됨) 루프가
스스로 멈추도록(`document.body.contains(canvas)` 확인) 이중 안전장치.
`prefers-reduced-motion`에서는 아예 마운트하지 않고 `.scene`의 원래
배경 이미지만 보이도록 유지.

버전 41/0.41.0. Playwright로 검증: 캔버스는 오늘의 대표 카드가 EPIC/
LEGENDARY일 때만 정확히 1개 생성(압축 리스트 행/NORMAL 카드는 0개),
탭을 5회 왕복해도 캔버스가 누적되지 않고 항상 1개 유지(rAF 루프 누수
없음), 콘솔 에러 0건(getImageData 수정 전에는 카드마다 SecurityError가
찍혔던 것 확인 후 수정), reduced-motion에서 애니메이션 루프가 아예 안
도는 것 확인, EPIC/LEGENDARY 둘 다 실제 스크린샷으로 무지개 셰인/글레어/
반짝이가 텍스트를 전혀 침범하지 않고 아트창 안에서만 나타나는 것 확인.

## v0.42 — v0.41 코드 리뷰 발견 버그 3건 수정
`/code-review` 스킬로 v0.41의 홀로그램 Canvas 코드를 검토, 실제 버그
2건 + 화질 저하 1건 발견 및 수정.

1. **일러스트 비율 무시(왜곡)**: `createCardHolo()`의 기준 캔버스가
   `drawImage(image,0,0,W,H)`로 원본 이미지를 캔버스 크기에 그냥
   늘려서 그리고 있었음 -- 바로 아래 깔린 `.scene`의 CSS
   `background-size:cover`(비율 유지하며 크롭)와 다른 동작. 실제
   일러스트는 전부 ~1.78:1 가로 사진인데 `.scene` 박스는 거의 정사각형
   비율이라, 캔버스가 매 프레임 불투명하게 다시 그리는 그림이 눈에 띄게
   찌그러져 있었음(현재 배포된 14종 사건 타입 전부가 이 경로를 타므로
   예외적 상황이 아니라 EPIC/LEGENDARY 카드 전부에서 항상 발생).
   `background-size:cover`와 동일한 계산(더 큰 배율로 확대 후 중앙
   크롭)으로 교체.
2. **디바이스 픽셀 비율 미반영으로 인한 화질 저하**: 캔버스 버퍼 크기를
   `getBoundingClientRect()`의 CSS 픽셀 값 그대로 설정하면서
   `.holo-canvas{width:100%;height:100%}`로 같은 CSS 픽셀 박스에
   늘려 표시하고 있었음 -- 실기기(대부분 devicePixelRatio 2.5~3배)에서
   브라우저가 저해상도 버퍼를 업스케일링하면서, 바로 옆의 또렷한
   이미지/텍스트와 달리 홀로그램 레이어만 눈에 띄게 흐릿하게 보임.
   버퍼 크기를 `CSS크기 * devicePixelRatio`로 키우고, 함수 안의 절대
   픽셀 상수(테두리 반경, 선 굵기, 반짝이 크기)에도 `dpr` 배율 적용
   -- 나머지 연산은 이미 W/H 대비 비율로 계산돼 있어서 자동으로 맞음.
3. **(잠재) 스태킹 순서 버그, 현재는 도달 불가능한 경로**: `.holo-canvas`
   (position:absolute)가 `.moni-asset`(포지션 없는 flex 아이템) 위에
   DOM 순서와 무관하게 항상 위에 그려지는 CSS 스태킹 규칙 확인 --
   'overlay' 모드가 실제로 쓰이면(현재는 12종 사건 타입이 전부 'scene'
   모드라 도달 안 함, 코드에 이미 "지금은 죽은 경로"라고 문서화돼
   있음) MONI 캐릭터 그림이 캔버스에 완전히 가려질 뻔했음. `.moni-asset`
   에 `z-index:1`을 명시해서 방어적으로 고침 -- 지금 당장 눈에 보이는
   변화는 없지만, 이 경로가 다시 쓰이게 될 미래를 대비.

버전 42/0.42.0. Playwright(deviceScaleFactor:3 포함)로 캔버스 버퍼가
CSS 크기*3에 정확히 맞는지, 일러스트 비율이 찌그러지지 않는지 스크린샷,
기존 v0.41 회귀 스위트(캔버스 개수/콘솔 에러/탭 왕복 누수/reduced-motion)
전부 재확인.

## v0.43 — 실기기 피드백 5건: 뒤로가기가 앱을 꺼버림, 초기화 기능 없음, 설정 무반응
디렉터가 v0.42.0 APK를 직접 설치해 보낸 5건 피드백을 수정.

1. **뒤로가기를 누르면 앱이 꺼짐(1/2/4번)**: 근본 원인은 이 앱이
   단일 페이지 WebView 앱이라는 구조 자체 -- 탭 전환(`state.tab`),
   사건 상세 페이지(`state.detailItem`), 보관함 모달(`#overlay`)이
   전부 같은 `file:///android_asset/index.html` URL 위에서 JS 상태만
   바꾸고 다시 렌더링하는 것이지 실제 페이지 이동이 아님. 그래서
   `MainActivity.onBackPressed()`가 의존하던 `webView.canGoBack()`은
   구조적으로 항상 `false`였고, 뒤로가기를 누를 때마다 곧바로
   `super.onBackPressed()`(액티비티 종료)로 빠졌음 -- 앱을 켠 직후든
   사건 상세 화면이든 예외 없이 재현됨.
   `index.html`에 `window.onNativeBackPressed()`를 새로 추가해 JS
   레이어가 "지금 닫을 화면이 있는지"를 먼저 판단하도록 하고
   (열려 있는 `#overlay` 모달 → 사건 상세 페이지 → 홈이 아닌 탭, 이
   순서로 한 겹씩만 닫음), `MainActivity.onBackPressed()`는
   `webView.evaluateJavascript()`로 이 함수를 먼저 호출해 그 결과가
   `true`가 아닐 때만(=닫을 화면이 이제 없을 때만) 기존
   `canGoBack()`/`super.onBackPressed()` 경로로 넘어가도록 수정.
   (`evaluateJavascript`의 콜백 결과값은 따옴표가 포함된 JSON 문자열로
   오므로 비교 전에 트림 처리.)
2. **데이터 초기화 기능이 없음(3번)**: 설정 화면에 파괴적 동작이
   아예 없었음. "데이터 관리" 행을 실제 초기화 액션으로 바꾸고, 실수
   방지를 위해 보관함 상세와 같은 `#overlay` 시트 패턴으로 확인
   모달(`openResetConfirm()`)을 먼저 띄운 뒤 확정해야 실행되게 함.
   이 앱은 "발견한 카드" 상태를 세 곳에 따로 들고 있어서
   (JS `localStorage`의 `opened_again_state`, 네이티브 백업 파일
   `opened_again_backup.json`, `DiscoveryRepository`의
   `SharedPreferences`) 셋 다 같이 지워야 보관함이 실제로 빈 상태로
   보임 -- `NativeBridge.resetAllData()`(백업 파일 삭제 +
   `DiscoveryRepository.reset()`)를 새로 추가하고, JS의
   `resetAllData()`가 `localStorage.removeItem()` +
   `N.resetAllData()` + 메모리상 `state.history` 초기화를 한 번에
   처리하도록 구성. 초기화 직후 `refresh()`를 호출해 오늘 하루치는
   자연스럽게 다시 분석되도록 함(이미 사용한 오늘 기록까지 지우는 건
   "초기화"의 취지에 안 맞음).
3. **설정 화면 버튼들이 눌러도 반응 없음(5번)**: 두 가지 원인이 겹쳐
   있었음. (a) 실제로 아무 동작도 없던 행이 있었음 -- 테마/데이터
   관리/도움말/앱 정보 4개 행이 전부 `clickable=false`(온클릭 없음,
   화살표 없음)로 만들어져 있었는데, 이는 "아직 요청받은 기능이 없어서"
   그런 것이었지 디자인 의도가 아니었음. 데이터 관리는 위 2번 초기화로,
   도움말/앱 정보는 보관함 상세와 같은 시트 패턴의 안내 모달
   (`openHelpSheet()`/`openAboutSheet()`)로, 테마는 아직 전환할 대상이
   없어 대신 안내 토스트("다른 테마는 준비 중입니다")로 눌렀을 때
   반드시 어떤 반응이 오도록 수정. (b) 더 근본적인 원인은 설정 화면에만
   있는 게 아니었음 -- 앱 전역에서 `-webkit-tap-highlight-color`를
   꺼뒀는데(v0.38 잔상 버그 수정) 대부분의 버튼(`.settings-row`,
   `.case-row`, `.archive-card`, `.card`, `.icon-btn`, `.primary`,
   `.tabbtn`, `.sheet-close`)에 자체 `:active` 스타일이 없어서, 터치 시
   다음 렌더링이 끝날 때까지 아무 시각적 피드백이 없었음 -- 온클릭
   핸들러는 정상 실행되고 있어도 실기기에서는 "안 눌린다"로 느껴짐.
   기존에 이미 이 처리가 돼 있던 `.share:active{transform:scale(.98)}`
   와 같은 패턴으로 위 요소들에 눌렀을 때 즉시 축소되는 `:active` 피드백
   을 공통으로 추가.

버전 43/0.43.0. Playwright로 검증: `preview=1` 데모 모드에서
`window.onNativeBackPressed()`가 보관함/도움말/초기화 확인 모달이 열려
있을 때 닫기만 하고 `true` 반환, 사건 상세 페이지가 열려 있을 때 닫고
`true` 반환, 홈이 아닌 탭에서 홈으로 이동 후 `true` 반환, 그 다음(닫을
화면이 없을 때) `false` 반환하는 것까지 4단계 전부 확인. 설정 화면의
7개 행 전부가 화살표(`.settings-chevron`)를 갖고 `static` 클래스가
없는 것 확인. `resetAllData()` 호출 전후로 `localStorage`에 심어둔
가짜 발견 기록이 실제로 지워지는 것과 초기화 확인 시트/도움말 시트/앱
정보 시트가 올바른 버전 문자열(v0.43.0)과 함께 렌더링되는 것을
스크린샷으로 확인, 콘솔 에러 0건. `MainActivity.kt`/`NativeBridge.kt`/
`DiscoveryRepository.kt`는 이번에도 실제 컴파일은 CI에 의존(중괄호/
괄호 균형만 로컬에서 확인).

## v0.44 — 홈 탭에서 뒤로가기 시 "종료하시겠습니까?" 확인 추가
v0.43에서 뒤로가기 처리를 고친 직후 디렉터가 이어서 준 피드백: 닫을
화면이 더 없는 상태(홈 탭)에서 뒤로가기를 누르면 여전히 아무 확인 없이
바로 앱이 꺼지는데, "종료하시겠습니까?" 문구를 넣는 게 낫지 않겠냐는
제안.

`window.onNativeBackPressed()`가 "닫을 화면 없음"일 때 `false`를
반환해 `MainActivity`가 곧바로 `super.onBackPressed()`로 넘어가던
경로를 없애고, 대신 `openExitConfirm()`(보관함 상세/초기화 확인과 같은
`#overlay` 시트 패턴)을 띄운 뒤 항상 `true`를 반환하도록 변경 -- 이제
"닫을 화면이 없어서 그냥 종료"라는 경로 자체가 없고, 실제 종료는 이
확인 시트의 "종료" 버튼이 새로 추가한 `NativeBridge.exitApp()`
(`Activity.finish()`)를 호출할 때만 일어남. 시트가 떠 있는 동안 다시
뒤로가기를 누르면 `onNativeBackPressed()`의 `#overlay` 분기가 먼저
걸려서 시트를 닫기만 함(취소) -- 네이티브 다이얼로그에서 뒤로가기가
확인이 아니라 닫기로 동작하는 것과 같은 동작. 확인 버튼은 데이터
초기화처럼 되돌릴 수 없는 파괴적 동작이 아니라서 빨간 `.danger` 대신
`.primary`와 같은 보라색 `.confirm` 스타일을 새로 추가해 덜 위협적으로
보이게 함. `MainActivity.onBackPressed()`의 `canGoBack()`/
`super.onBackPressed()` 폴백 분기는 이제 정상 동작에서는 절대 타지
않고, `evaluateJavascript` 콜백이 실패하거나 페이지 로드 전에 뒤로가기가
눌리는 것 같은 예외 상황만을 위한 안전망으로 남김.

버전 44/0.44.0. Playwright로 검증: 홈 탭·닫을 화면 없음 상태에서
`onNativeBackPressed()` 호출 시 종료 확인 시트가 뜨고 `true` 반환, 그
상태에서 한 번 더 호출(시트가 열린 채 뒤로가기)하면 시트만 닫히고
`true` 반환(네이티브 쪽에서 종료되지 않음), 취소 버튼 클릭 시 시트가
닫히는 것, `N`이 없는 프리뷰 환경에서 종료 버튼을 눌러도 크래시 없이
안전하게 무시되는 것까지 확인, 콘솔 에러 0건. `NativeBridge.kt`는
이번에도 중괄호/괄호 균형만 로컬 확인, 실제 컴파일은 CI 의존.

## v0.45 — 뒤로가기 커버리지 자체 점검으로 발견한 잔여 2건 마무리
디렉터가 "또 뭐 해야되는거 있는지 확인해봐"라고 물어봐서, v0.43의 "전체적으로
수정바람"(4번 항목)이 실제로 앱 전체를 커버하는지 다시 훑어보다가 발견한
2건을 마저 수정. 새로운 디렉터 피드백이 아니라 자체 점검 결과.

1. **온보딩 화면에서 뒤로가기가 빠져 있었음**: `onNativeBackPressed()`가
   확인하는 세 가지(`#overlay`/`state.detailItem`/`state.tab`)는 전부
   온보딩 중엔 기본값 그대로라 하나도 안 걸리고, 곧바로 v0.44의 종료
   확인 시트로 빠졌음 -- 두 번째 온보딩 화면에서 뒤로가기를 눌러도
   첫 화면으로 안 돌아가고 "종료하시겠습니까?"가 뜨는 셈이라, "전체적으로"
   라는 요청에 비춰보면 빠뜨린 화면이었음. 온보딩 중이고 두 번째 화면일
   때는 첫 화면으로 되돌리는 분기를 맨 앞에 추가(온보딩은 `#app` 전체를
   대체하는 화면이라 다른 분기보다 먼저 검사).
2. **헤더의 언어 전환 배지(`KO`/`JA`)에도 눌림 피드백이 없었음**: 5번
   항목("설정에 모든 버튼들 눌러도 반응안하는것들이 많음")과 같은 근본
   원인(`:active` 스타일 부재)이 설정 화면 밖에도 남아있던 사례 -- `cycleLang()`
   자체는 정상 동작하지만 탭해도 아무 시각적 반응이 없었음. v0.43에서 추가한
   `:active{transform:scale(.97)}` 공통 규칙에 `.lang`을 추가.

버전 45/0.45.0. Playwright로 검증: `onboarding=0` 파라미터 없이(실제
첫 실행과 동일하게) 온보딩 2번째 화면까지 진행한 뒤 `onNativeBackPressed()`
호출 시 1번째 화면으로 돌아가고(`true` 반환, 종료 확인 시트는 안 뜸),
그 상태에서 다시 호출하면 이번엔 종료 확인 시트가 뜨는 것 확인. v0.44의
홈 탭 종료 확인 회귀 스위트도 재확인, 콘솔 에러 0건.

## v0.46 — 언어 변경 위치 중복 정리 (헤더 배지 제거)
디렉터 피드백: "언어 변경이 두개나 있을 필요가 있을까?" -- 헤더의
`KO`/`JA` 배지(모든 화면 상단, `cycleLang()` 호출)와 설정 → 언어 행이
완전히 같은 동작을 하는 두 개의 진입점이었음. 어느 쪽을 남길지 확인한
결과 설정 쪽을 유지하기로 함.

`header()`에서 `.lang` 버튼을 제거(로고/부제 영역만 남김), 이제 쓰이지
않는 `.lang` CSS 규칙과 v0.45에서 추가했던 `.lang:active` 눌림 피드백도
같이 정리. 실제 언어 전환 로직(`cycleLang()`)은 그대로 두고 설정의
"언어" 행에서만 호출하도록 남김 -- 로직 자체를 건드린 게 아니라 중복
진입점 하나를 없앤 것.

버전 46/0.46.0. Playwright로 검증: 헤더에 `.lang` 요소가 더 이상
존재하지 않는 것, 설정 → 언어 행을 눌렀을 때 `state.settings.language`
가 여전히 정상적으로 전환되는 것(ko→ja), `.brand` 레이아웃이 배지 없이도
안 깨지는 것을 스크린샷으로 확인, 콘솔 에러 0건.

## v0.47 — 제안 6건 중 5건 구현 (주간 요약/백업 내보내기/제목 줄바꿈/개인정보방침/일일 알림)
디렉터가 "필요하면 다 만들어줘"라고 해서, 직전에 제안했던 6개 항목 중
5개를 실제로 구현. (실기기에서만 확인 가능한 "HIDDEN 등급 실기기 확인"은
코드로 만들 수 있는 게 아니라서 QA 체크리스트 항목으로만 남겨둠.)

1. **기록 탭에 "최근 7일" 요약 추가**: `state.history.days`는 v0.35부터
   매일 `persistSnapshot()`으로 계속 쌓이고 있었는데, 정작 어느 화면도
   이걸 읽어서 보여주지 않는 순수 쓰기 전용 데이터였음. `weekRecap()`을
   새로 만들어 최근 7일(오늘 포함)의 일별 사건 수를 막대 그래프로
   보여주고, 저장된 기록이 없는 날(설치 전/미사용)은 0건이 아니라
   회색의 "데이터 없음" 막대로 구분해서 "그날 진짜 0건"과 헷갈리지
   않게 함. 기존 `.share:active` 패턴처럼 앱 자체 보라색(`#6758F5`)
   단일 색상만 써서 새 팔레트를 끌어들이지 않음.
2. **데이터 내보내기 기능 추가**: v0.43의 "데이터 초기화"와 짝을 이루는
   기능 — `NativeBridge.exportBackup()`이 `{settings,history}` JSON을
   캐시 파일(`cacheDir/exports/`, 기존 공유 카드와 같은 방식으로
   `FileProvider` 경유)로 써서 OS 공유 시트로 넘김. `file_paths.xml`에
   새 `<cache-path name="exports">` 항목 추가. 설정에 "데이터 내보내기"
   행을 새로 추가(비파괴적 동작이라 초기화와 달리 확인 절차 없이 바로 실행).
3. **공유 카드 긴 제목 처리**: `docs/OPEN_ISSUES_AND_NEXT.md`에 남아있던
   "제목이 줄바꿈 없이 한 줄이라 아주 긴 사건명은 헤더 패널을 넘어갈 수
   있음" 항목 해결. stat/quote처럼 줄바꿈시키는 대신(헤더 패널이 두 줄을
   담을 만큼 높지 않아서 넘칠 위험이 더 큼), 패널 폭에 들어올 때까지
   폰트 크기를 2px씩 줄이는 방식 채택 — 최소 28f 아래로는 안 줄어들게
   바닥을 둠. `titleTop`이 텍스트 크기와 무관한 고정 앵커라 크기가
   줄어도 위치가 흐트러지지 않음.
4. **개인정보처리방침 초안 추가**: `PACKAGE_USAGE_STATS`를 쓰는 앱이라
   스토어 등록 전 필요(`docs/BUILD_RELEASE_GUIDE.md`에 이미 체크리스트로
   있던 항목). 설정에 새 행을 추가해 시트로 열리는 초안 작성 — 이번
   세션에서 직접 확인한 실제 코드 동작(사용정보 접근으로 읽는 정보의
   범위, 서버 미전송, 세 곳의 로컬 저장, 초기화 기능)을 기준으로 정직하게
   서술했지만 법무 검토를 거친 문서는 아님. 문의 이메일/최종 수정일은
   `[...]` 자리표시자로 의도적으로 비워둠 — **실제 스토어 등록 전 반드시
   채워야 함.**
5. **일일 리마인더 알림 기능 신규 구현** (가장 큰 작업): v0.24부터
   온보딩에서 `POST_NOTIFICATIONS` 권한을 요청해왔지만 실제로 쓰는 알림
   기능이 하나도 없었던 것(`NativeBridge.kt`/`docs/OPEN_ISSUES_AND_NEXT.md`
   에 이미 남아있던 지적)을 마침내 해결. `ReminderScheduler`(신규) 객체가
   `AlarmManager.setInexactRepeating()`으로 매일 저녁 9시 알람을 걸고,
   `SharedPreferences`에 켜짐/꺼짐 상태를 저장(재부팅으로 알람 자체는
   사라지므로 `BootReceiver`(신규)가 `BOOT_COMPLETED`를 받아 재등록).
   `DailyReminderReceiver`(신규)가 실제 알림을 만들어 띄우고, 탭하면
   `MainActivity`가 열리도록 `PendingIntent` 연결. `WorkManager`(새
   Gradle 의존성 필요) 대신 순정 `AlarmManager`를 택해서 의존성 추가
   없이 구현 — `setInexactRepeating`은 정확 알람 권한도 필요 없어서
   API 31+ 알람 권한 복잡도도 피함. 설정에 "일일 리마인더" 켬/끔 토글
   행을 새로 추가(눌러서 켤 때 알림 권한도 같이 요청, 실제 표시 여부는
   `DailyReminderReceiver`가 `NotificationManagerCompat.areNotificationsEnabled()`
   로 다시 확인). 알림 문구는 기기 언어가 아니라 **앱 안에서 실제로 보고
   있는 언어**를 따라가야 해서, `index.html`이 언어를 바꿀 때마다
   `NativeBridge.setLanguage()`로 네이티브 `SharedPreferences`(`app_prefs`)
   에 동기화해두고(`syncLanguageToNative()`, 시작 시 1회 + 언어 전환마다
   호출) `DailyReminderReceiver`가 그 값을 읽어 한국어/일본어 문구를
   고름 — WebView가 안 떠 있는 상태(리시버가 실행되는 시점)에서도 JS
   쪽 언어 설정을 읽을 방법이 이것뿐이라 필요했던 우회.
   `AndroidManifest.xml`에 `RECEIVE_BOOT_COMPLETED` 권한과 두 리시버
   등록 추가. 알림 아이콘은 전용 모노크롬 에셋이 아직 없어서 런처
   mipmap을 그대로 재사용(동작은 하지만 상태표시줄 가이드라인상 이상적인
   모양은 아님 — 나중에 전용 에셋으로 교체 여지 있음).

버전 47/0.47.0. Playwright로 검증: 최근 7일 막대가 채워진 날/빈 날을
올바르게 구분하고 합계가 정확한 것(가짜 데이터 3일치 삽입 후 확인),
설정에 10개 행이 전부 올바른 순서로 렌더링되는 것, 일일 리마인더 토글이
`N`이 없는 프리뷰 환경에서도 안전하게 두 번 눌러 원상복구되는 것,
데이터 내보내기 함수가 올바른 JSON 페이로드를 만들고 `N` 없이도 예외
없이 끝나는 것, 개인정보처리방침 시트가 자리표시자를 포함해 렌더링되는
것, 기존 v0.43~v0.46의 뒤로가기/초기화/설정 회귀 스위트 전부 재확인,
콘솔 에러 0건. `ReminderScheduler.kt`/`DailyReminderReceiver.kt`/
`BootReceiver.kt`(신규 3파일)와 `NativeBridge.kt`/`ShareCardRenderer.kt`
변경분은 중괄호/괄호 균형만 로컬 확인, 실제 컴파일과 알림 동작 자체의
실기기 확인은 이번에도 CI/실기기에 의존(특히 AlarmManager/
NotificationChannel처럼 Android 프레임워크에 직접 의존하는 코드는 이
세션의 JVM 전용 테스트 하네스로도 검증 불가능한 영역).

**CI 1차 실패 및 즉시 수정**: 첫 푸시가 `:app:processDebugMainManifest`
에서 `ManifestMerger2$MergeFailureException: Error parsing
AndroidManifest.xml`로 실패. 원인은 이번에 새로 추가한 매니페스트
주석 2군데에 `--`(더블 하이픈)를 구두점처럼 썼던 것 -- XML 명세상
주석 본문 안에는 `-->` 종료 부분을 제외하면 `--`가 전혀 올 수 없어서
파서가 주석을 못 닫고 있었음(기존 매니페스트 주석들은 전부 세미콜론/
쉼표만 쓰고 있어서 이 문제가 없었는데, 이번 신규 주석에서만 `--`를
구분자로 썼다가 걸림). `--`를 세미콜론/쉼표로 바꿔서 즉시 재푸시,
`python3 -c "import xml.etree.ElementTree as ET; ET.parse(...)"`로
사전에 XML 파싱 자체가 되는지, 정규식으로 모든 `<!-- ... -->` 주석
본문에 `--`가 안 남아있는지 재확인 후 푸시.

## v0.48 — 뒤로가기가 여전히 앱을 꺼버림(실기기), 화면 오버스크롤 튕김
디렉터가 v0.47.0 APK를 실기기에 설치해서 알려준 피드백 2건.

1. **뒤로가기를 눌러도 여전히 그냥 앱이 꺼짐**: v0.43~v0.45에 걸쳐 JS
   쪽 로직(`window.onNativeBackPressed()`)은 Playwright로 4단계 시나리오
   전부 통과시켰는데, 정작 실기기에서는 하나도 안 먹힌 것으로 확인됨.
   원인을 다시 파보니, 그 Playwright 테스트들은 전부 `window.onNativeBackPressed()`
   라는 **JS 함수 자체의 로직**만 브라우저에서 직접 호출해서 검증한 것이지,
   실제 하드웨어 뒤로가기 버튼이 안드로이드 프레임워크를 거쳐
   `MainActivity.onBackPressed()`까지 도달하는 **네이티브 디스패치 경로**는
   애초에 검증할 방법이 없었음(헤드리스 크로미움에는 안드로이드의 뒤로가기
   디스패치 시스템 자체가 없음) — 이 세션 통틀어 남아있던 진짜 사각지대.
   실제 원인: `onBackPressed()`는 API 33부터 공식적으로 deprecated고,
   v0.36에서 켠 `enableOnBackInvokedCallback="true"` + 이 앱의 targetSdk
   36 조합에서는, "앱이 자체 콜백을 등록 안 하면 시스템이 호환성 차원에서
   `onBackPressed()`를 계속 호출해준다"는 v0.36 매니페스트 주석의 전제가
   실제 기기/OS 빌드에서는 충분히 안정적으로 동작하지 않았던 것으로 보임.
   공식적으로 맞는 해결책은 deprecated 메서드에 기대는 대신 진짜
   `OnBackInvokedCallback`을 직접 등록하는 것 — `MainActivity.onCreate()`
   에서 API 33+일 때 `onBackInvokedDispatcher.registerOnBackInvokedCallback()`
   으로 동일한 로직(`handleBackPress()`로 분리)을 등록하고, 기존
   `onBackPressed()` 오버라이드는 API 29~32 전용 경로로만 남김(33+에서는
   콜백이 등록된 순간부터 시스템이 그쪽으로만 디스패치하므로 이 메서드
   자체가 호출 안 됨 — 방어적으로 조기 return 추가). `super.onBackPressed()`
   호출은 `finish()`로 통일(이 앱엔 프래그먼트 백스택이 없어서 둘의 실제
   동작은 동일하고, 콜백 쪽에서는 애초에 `onBackPressed()`를 오버라이드한
   게 아니라서 `super` 호출 자체가 불가능함).
2. **화면이 계속 스크롤(튕김)됨**: 사건 상세 페이지처럼 스크롤이 필요
   없을 만큼 짧은 화면에서도 안드로이드 WebView 기본 오버스크롤
   글로우/러버밴드 효과가 발생하고 있었음 — CSS가 아니라 View 레벨
   동작이라 `MainActivity`의 `WebView`에 `overScrollMode =
   View.OVER_SCROLL_NEVER`를 직접 설정해서 끔. 크로미움 자체의 스크롤
   체이닝 대비로 `html,body`에 `overscroll-behavior:none`도 방어적으로
   추가.

버전 48/0.48.0. **중요한 한계**: 뒤로가기 수정은 Playwright/헤드리스
크로미움으로 검증할 방법이 구조적으로 없음(브레이스/괄호 균형만 로컬
확인) — `OnBackInvokedCallback` 등록과 실제 하드웨어 버튼 동작은 이번에도
실기기 확인에 전적으로 의존. 오버스크롤 수정도 마찬가지로 실제 튕김
효과 자체는 실기기에서만 눈으로 확인 가능. JS 쪽(CSS 변경, 문법)만
`node --check`로 재확인, 기존 v0.43~v0.47 회귀 스위트는 이번 변경과
무관해서(둘 다 네이티브 Kotlin/CSS 변경) 재실행하지 않음.

## v0.49 — 화면 비율/여백/텍스트-아이콘 비율 조정 (UI 구조는 안 건드림)
디렉터 피드백: "화면 비율좀 다른 휴대폰들 참고해서 제대로 맞추고 보기
편한 화면으로 바꿔줘, UI 자체를 바꾸는게 아니라 비율같은거 (한국꺼
위주로)". 무엇이 불편한지 구체적으로 확인한 결과 3가지: (1) 홈화면
사용 시간 비율, (2) 좌우 여백·카드/버튼 사이 간격, (3) 글씨/아이콘
크기. 구조/색상/아이콘 종류는 그대로 두고 수치만 조정.

1. **홈화면 "사용 시간" 칸 비율**: `.daily-strip`(앱 실행/사용/잠금해제/
   사건 4칸)이 전부 동일한 `1fr`씩 나눠 갖고 있었는데, "사용" 칸만
   `fmtMs()`가 만드는 "2시간 23분" 같은 훨씬 긴 문자열을 담아야 해서
   실제로는 그 칸만 2줄로 줄바꿈되고 나머지 세 칸은 한 줄로 남아
   행 전체가 삐뚤빼뚤해 보였음(Playwright로 390px 폭에서 직접 측정
   확인 — "사용" 칸 텍스트 높이가 다른 칸의 2배). 4칸을 동일 비율 대신
   `0.85fr 1.5fr 0.85fr 0.7fr`로 재분배해서 "사용" 칸에 실제 필요한
   폭을 주고, `white-space:nowrap`으로 재발 방지. 360/390/412px(흔한
   한국 안드로이드 폰 폭 범위) 전부에서 4칸 다 한 줄로 확인.
2. **좌우 여백/카드 간격**: `.app` 좌우 패딩이 18px(좁은 화면 14px)로
   카카오톡(16px)/토스(~20px)/당근마켓(16px) 같은 잘 알려진 한국 앱들
   기준보다 타이트한 쪽이었음 -- 20px(좁은 화면 16px)로 소폭 상향.
   `.case-list`/`.settings-list`/`.stats`의 카드·행 사이 간격도
   8-10px에서 10-12px로 소폭 상향해서 숨 쉴 공간 확보(레이아웃 구조나
   카드 크기 자체는 안 바꿈, 간격 수치만).
3. **글씨/아이콘 크기 비율**: 코드 자체의 폰트 크기 값들은 화면별로
   다시 봐도 뚜렷한 이상은 없었는데, 안드로이드 WebView는 기본적으로
   기기의 "시스템 글자 크기"(접근성) 설정에 맞춰 텍스트를 전부
   확대/축소하면서 PNG/이모지 아이콘은 그대로 두는 특성이 있음 --
   그 설정이 100%가 아닌 기기(글자 크게 보기는 흔한 접근성 설정)에서는
   이 앱이 설계한 텍스트:아이콘 비율이 기기마다 조용히 달라짐.
   `MainActivity`의 `WebView.settings.textZoom`을 100으로 고정해서
   시스템 설정과 무관하게 항상 의도한 폰트 크기로만 렌더링되도록 함.

버전 49/0.49.0. Playwright로 검증: 360/390/412px 폭에서 daily-strip
4칸 전부 한 줄 유지·오버플로 없음(문자열 폭 직접 측정), 늘어난 여백/
간격이 반영된 홈·기록·보관함·설정 화면 스크린샷 확인, 기존
v0.43~v0.48 뒤로가기/초기화/알림 토글/내보내기 회귀 스위트 전부
재확인(콘솔 에러 0건). `textZoom` 고정은 안드로이드 WebView 접근성
동작이라 이 세션 도구로는 검증 불가 -- 실기기에서 시스템 글자 크기를
바꿔가며 확인 필요.

## v0.50 — 사건 상세 화면이 여전히 스크롤됨(진짜 원인 발견), 카드 그림 간헐적 깨짐 완화
v0.49.0 실기기 확인 중 디렉터가 스크린샷 두 장으로 알려준 문제 2건.

1. **사건 상세 화면이 여전히 스크롤됨**: v0.48의 오버스크롤/글로우
   수정은 "짧은 콘텐츠에서도 튕기는 느낌"이라는 다른 가설에 대한
   수정이었고, 이번엔 실제 컴퓨티드 높이를 직접 측정해서 진짜 원인을
   찾음 -- `render()`가 상세 화면에서 `root.className='app detail-mode'`
   로만 바꾸고 `tabs()`는 아예 안 그리는데, `.app`의 기본 규칙이
   하단 탭바 자리로 예약해두는 `calc(90px + safe-area-inset-bottom)`
   패딩은 `.detail-mode`에서도 그대로 상속되고 있었음. `.detail-page`
   자신도 이미 적절한 하단 패딩을 따로 갖고 있어서, 실제로는 필요
   없는 90px가 이중으로 얹혀 전체 페이지 높이를 불필요하게 늘리고
   있었음 -- Playwright로 뷰포트 높이 844/780/700px 전부에서 확인한
   결과 이 수정 하나로 실제 콘텐츠 높이가 736px→646px로 줄어 700px
   짜리 좁은 화면에서도 여유 있게 들어감(이전엔 디렉터 실기기의
   상태바+제스처 내비게이션이 잡아먹는 실사용 높이에서 아슬아슬하게
   넘쳤을 것으로 추정). `.app.detail-mode{padding-bottom:0}` 추가로 해결.
2. **홈 화면 대표 카드 그림이 가끔 깨져서(가로 줄무늬) 보임**: 첨부
   스크린샷상 완전히 스크램블된 가로 색상 띠 형태 -- `createCardHolo()`
   자체의 그리기 로직에는 이런 모양이 나올 만한 버그가 안 보이고,
   이미지도 `img.onload` 이후에만 그려지므로 "안 불러와진 이미지를
   그림" 문제도 아님. 가장 유력한 설명: 캔버스 크기를 새로 설정
   (`canvas.width=...`)한 직후, 스펙상으로는 완전 투명으로 초기화돼야
   하지만 일부 안드로이드 기기/GPU 드라이버 조합에서 실제로 뭔가
   그려지기 전까지 잠깐 이전 GPU 텍스처 메모리 잔재가 비치는 알려진
   부류의 렌더링 버그. 리사이즈 직후 `clearRect()`를 명시적으로 호출
   -- 스펙 준수 브라우저에서는 아무 효과 없는 안전한 방어 코드고, 만약
   진짜 원인이 맞다면 저비용으로 막아줌. **다만 이건 이 샌드박스에서
   재현/검증이 원천적으로 불가능한 기기별 GPU 렌더링 버그라 확실한
   근본 수정이라고 장담할 수 없음** -- 실기기에서 카드를 여러 번
   열어보면서 계속 재현되는지 재확인 필요.

버전 50/0.50.0. Playwright로 검증: 상세 화면의 `document.body.scrollHeight`
가 여러 뷰포트 높이(844/780/700px)에서 전부 뷰포트보다 작아진 것을
실측 확인, 콘솔 에러 0건, 기존 회귀 스위트(종료 확인/온보딩 뒤로가기)
재확인. 캔버스 clearRect 추가는 문법 확인만 가능하고 실제 GPU 렌더링
버그 재현/수정 여부는 실기기 확인 필요.

## v0.51 — 피드백 8건 중 5건 구현 (앱 이름, 레전더리 남발, 잠금해제 카운트, 리마인더 시간 선택, 홈 화면 문구 다양화)
디렉터가 한 번에 8개 피드백을 줌. 코드로 바로 해결 가능한 5건을 구현,
새 아트 에셋이 필요하거나(3번) 방향 확인이 필요한 것들(2번, 8번,
7번의 "중복" 절반)은 아래 "다음에 확인이 필요한 것" 참고.

1. **"가장 오래 본 앱" 이름이 프로그램 이름으로 나옴**: `compactPkg()`가
   지금까지 패키지명의 마지막 점 구간만 잘라 보여주고 있었음(예:
   `com.kakao.talk` → "talk"). `NativeBridge.appLabel(packageName)`을
   새로 추가해 `PackageManager`로 실제 설치된 앱 이름을 가져오도록 하고,
   `compactPkg()`가 이걸 우선 쓰고 실패(삭제된 앱 등)하면 기존 방식으로
   폴백. 기록 탭의 "가장 오래 본 앱" 목록과 사건 카드의 패키지 알약
   둘 다 같은 함수를 쓰고 있어서 한 번에 같이 고쳐짐.
2. **잠금해제 카운트가 전혀 안 됨**: `SessionBuilder`가 `unlockStarted`를
   순전히 `EventType.UNLOCK`(안드로이드 `KEYGUARD_HIDDEN` 이벤트)에만
   의존하고 있었는데, 여러 실기기/OEM 사례(특히 삼성)에서
   `KEYGUARD_HIDDEN`이 `queryEvents()`로 아예 안 잡히거나 불안정하게
   잡히는 것으로 알려진 안드로이드 플랫폼 자체의 한계임(매핑 코드 자체는
   맞게 짜여 있었음). 모든 OEM에서 안정적으로 잡히는 `SCREEN_ON`
   (화면 켜짐)을 잠금해제의 대체 신호로 같이 인정하도록 수정 -- 실제
   잠금해제는 거의 항상 화면 켜짐과 함께 일어나므로 타당한 대체
   신호. JVM 전용 테스트 하네스로 별도 검증 스크립트를 만들어
   "SCREEN_ON만 있고 UNLOCK 이벤트가 하나도 없어도 unlockStarted=true"
   / "아무 신호도 없으면 여전히 false" 둘 다 확인.
3. **레전더리 등급이 너무 쉽게 나와서 도배됨**: `IncidentDetector`의
   REENTRY(재입장) 레전더리 조건 중 `count>=3 && avg<=10_000`(3회, 평균
   10초 이하) 분기가 실제로는 전혀 희귀하지 않은 일상적 패턴(알림 3번
   빠르게 확인 등)이라 다른 사건들의 실제 레전더리 기준(퀵엑싯 40회,
   단골손님 100회 등)에 비해 압도적으로 쉬웠음. `count>=10 &&
   avg<=5_000`으로 상향(10회 이상, 평균 5초 이하만 인정). JVM 테스트
   하네스로 재확인하던 중 흥미로운 부작용 발견: 이 임계값을 올리면서
   REENTRY가 LEGENDARY(무제한 노출)에서 벗어나 일반 등급들과 함께
   "하루 최대 3건" 경쟁에 들어가게 되고, 그 결과 기존
   `DetectorSmoke.kt`가 항상 나온다고 가정했던 QUICK_EXIT이 이 경쟁에서
   밀려날 수 있게 됨 -- 이건 회귀가 아니라 "하루에 가장 주목할 3건만
   보여준다"는 기존 설계가 의도대로 작동하는 것이었으므로, 그 가정에
   맞춰 스모크 테스트 주석과 단언문을 갱신.
4. **일일 리마인더 시간을 유저가 직접 정하고 싶음**: 고정 저녁 9시
   대신, 설정 행을 누르면 시트가 뜨고 그 안의 `<input type="time">`을
   누르면 안드로이드 자체 시간 선택 다이얼로그가 뜨도록 구현(WebView
   표준 동작이라 커스텀 UI를 새로 만들 필요 없음). 저장 시
   `NativeBridge.scheduleDailyReminder(hour,minute)`으로 넘겨서
   `ReminderScheduler`가 그 시간에 알람을 걸고 `SharedPreferences`에도
   저장해, 재부팅 후 `BootReceiver`가 재등록할 때도 마지막으로 고른
   시간을 그대로 씀(v0.47 때는 시간이 고정 상수였음).
5. **홈 화면이 매일 똑같은 문구라 재미없음**: "오늘도 수고했어요."가
   항상 고정 문구였던 것을, 오늘 리포트 내용에 반응하는 문구로 교체 --
   사건이 하나도 없는 날/HIDDEN이 나온 날/레전더리가 2건 이상인 날은
   각각 전용 문구, 그 외엔 날짜 기반으로 5개 문구 풀을 순환(같은 날
   재렌더링해도 안 바뀌게 날짜로 고정, 다음 날엔 다른 문구).

**다음에 확인이 필요한 것** (코드만으로 판단하기 애매하거나 새 에셋이
필요해서 보류):
- (3번, 이 항목의 원 번호 아님) 설정 아이콘을 이모지 대신 통일된
  에셋으로 바꾸는 건 -- 지금 테마/데이터/내보내기/도움말/개인정보/
  앱정보/리마인더에 쓸 만한 기존 아이콘 에셋이 하나도 없음(언어/알림
  권한만 있음). 이 프로젝트 관례상 새 아이콘은 디렉터가 직접
  GPT로 생성해서 회신하는 방식(`docs/GPT_IMAGE_PROMPTS.md`)이라
  코드만으로는 진행 불가.
- (2번) "발견된 것도 굳이 보관함에 표시 안 해도 된다"는 게 정확히
  어떤 뜻인지(발견 진행도 %를 없애자는 건지, 발견된 카드 자체 정보를
  더 줄이자는 건지) 확실치 않아서 보류.
- (7번의 "중복") 같은 사건 타입이 다른 앱에서 각각 감지되면 지금은
  둘 다 카드로 뜸(예: 인스타그램 재입장 + 유튜브 재입장). 하나로
  합쳐서 더 강한 쪽만 보여주는 건 게임 밸런스에 영향을 주는 결정이라
  임의로 바꾸지 않음.
- (8번) "재미 요소가 부족함"은 방향을 좁히기엔 너무 포괄적이라 보류.

## v0.52 — 보류했던 3건 마저 처리 (아이콘 생성 프롬프트 제안, 보관함 미발견 숨기기, 카드 인터랙티브 애니메이션)
v0.51에서 보류했던 4건 중 방향을 확인받은 3건 처리. "중복 표시"는
디렉터가 그대로 두라고 확정해서 코드 변경 없음.

1. **설정 아이콘 통일 -- 생성 방법 제안**: 코드 변경이 아니라
   `docs/GPT_IMAGE_PROMPTS.md`에 새 섹션을 추가해 실제로 GPT에 복붙할
   프롬프트 7개(테마/데이터 관리/데이터 내보내기/도움말/개인정보처리방침/
   일일 리마인더/앱 정보)를 작성. 기존 언어/알림권한 아이콘 파일
   (`icon_language.png`/`icon_notification.png`)을 직접 열어서 스타일을
   확인(굵은 검은 윤곽선 + 흰 채우기 + 완전 투명 배경 + 아이콘 전체를
   감싸는 얇은 흰 "스티커" 테두리, 128~145px 정사각형)하고 그 스타일을
   그대로 따라가도록 공통 고정 문구를 만들어 각 프롬프트에 넣음 --
   사건 일러스트 프롬프트 문서와 같은 패턴(참고 이미지 첨부 + 고정
   문구 + 개별 지시). 파일이 도착하면 `settings()`의 해당
   `iconEmoji('...')` 호출을 `iconImg('<이름>')`으로 바꾸는 코드 작업만
   남음(이미 그런 용도로 존재하는 헬퍼라 새 코드 불필요).
2. **보관함에서 미발견 항목 숨기기**: "발견되지 않은건 굳이 표시 안
   해도 된다, 수집하지않았는데 표시되는게 거슬림"이라는 명확한 확인을
   받음. 실제로 확인해보니 `locked`(=="???" 처리)가 HIDDEN 등급 2종
   에만 걸려 있어서, 나머지 12개 일반 사건 타입은 한 번도 발견 안 됐어도
   실제 이름/그림이 그대로 보이고 있었음(심지어 `top||'발견됨'`
   폴백 때문에 "발견됨"이라고까지 표시되고 있었음 -- 사실상 이 12종은
   "수집"이라는 게임성이 전혀 없었던 것). `locked` 조건을 `x.hidden&&
   !foundAny`에서 `!foundAny`로 단순화해서 모든 미발견 타입이 똑같이
   "???" 처리되도록 통일. Playwright로 데모 데이터 기준 발견 안 된
   4개 타입이 전부 "???"로 바뀌고 발견된 8개+HIDDEN 1개는 그대로
   실제 이름이 보이는 것 확인.
3. **카드에 Pocket 스타일 인터랙티브 애니메이션**: "카드 수집요소가
   우리의 강점인데 Pocket처럼 카드에 애니메이션이 있었으면 좋겠음"
   (포켓몬 TCG Pocket의 카드 기울임 홀로그램 연출 참고). 기존
   `createCardHolo()`의 `render(t,px,py)`가 이미 빛 위치를 외부에서
   받을 수 있게 만들어져 있었는데 지금까지 자동 사인/코사인 스윕만
   넣어주고 있었던 걸 활용 -- `mountHolo()`에 포인터 드래그 리스너를
   추가해서, 아트창을 드래그하면 그 방향으로 홀로그램 빛이 따라오고
   (Pocket의 카드 기울임 인터랙션과 같은 언어), 손을 떼면 다시 자동
   스윕으로 복귀. 드래그 중엔 `touch-action:none`으로 페이지 스크롤을
   막고, 8px 이상 움직였을 때만 "드래그"로 간주해서(그 미만은 그냥
   탭) 드래그 후 발생하는 클릭 이벤트를 캡처 단계에서 한 번만 삼켜
   사건 상세 페이지로 실수로 넘어가지 않게 함(탭은 평소처럼 정상
   작동). Playwright로 실제 마우스 드래그 시뮬레이션 후 (a) 드래그
   시 상세 페이지로 안 넘어가는 것, (b) 드래그 없는 순수 탭은 정상적으로
   상세 페이지가 열리는 것, (c) 드래그 위치에 따라 실제로 렌더링
   결과가 바뀌는 것(좌상단 vs 우하단 드래그 시 아트창 픽셀의 43%가
   유의미하게 달라짐, 픽셀 diff로 확인)까지 세 가지 다 확인.

버전 52/0.52.0. Playwright로 위 2/3번 항목 전부 검증(콘솔 에러 0건),
기존 v0.43~v0.51 회귀 스위트(뒤로가기/초기화/리마인더/내보내기) 재확인.
1번은 코드 변경이 없어 별도 검증 대상 없음 -- 실제 아이콘 파일이 오면
그때 반영 및 재확인.

## v0.53 — 사건 상세 페이지를 공유카드 스타일 "카드 화면"으로 전면 재설계 + Pocket 효과 위치 정정
v0.52에서 만든 Pocket 스타일 인터랙티브 홀로그램 효과를 홈 화면 피처드
카드에 넣었었는데, 디렉터가 그건 잘못된 위치라고 정정: "홈화면에 있는
사건을 눌렀을 때 [나오는] 카드 화면과 그거에 걸맞는 효과를 줬으면 함".
추가로 "사건을 눌렀을때 가장 뒤 백그라운드는 흰색 배경이고 중간레이어는
다른 색인것이 별로임 -- 차라리 공유카드와 같은 배경에 같은 느낌을 주고
거기에 Pocket과 같은 효과를 넣는게 좋음"이라고 명확히 지적. "일단 이게
가장 거슬렸어"로 최우선 순위 표시.

1. **사건 상세 페이지 전면 재설계**: 기존 `.detail-page`는 어떤 등급
   클래스가 붙어도 무조건 흰 배경/잉크색으로 강제(`!important`, v0.35
   설계 -- 카드 자체의 어두운 테마가 페이지 전체에 번지지 않게 하려던
   의도)했던 걸 정반대로 뒤집음. `ShareCardRenderer.kt`/`CardStyle.kt`가
   공유용 PNG를 그릴 때 쓰는 것과 **완전히 동일한 에셋과 색상표**를
   재사용: 전체 화면 뒤에 고정된 `backgrounds/share/1080x1920/
   bg_<등급>_vertical.png`(공유 카드와 같은 분위기의 배경, HIDDEN은
   opal 여부에 따라 hidden_01/02로 분기하는 기존 `cardPatternBg()`와
   같은 로직 재사용) + 위에 스크림 그라디언트, 그 앞에 `frame_bg/
   <등급>.webp`를 배경으로 쓰는 실제 "TCG 카드" 컴포넌트(`.tcg-card`,
   `aspect-ratio:1024/1536`로 `CardStyle.kt`의 네이티브 캔버스 비율과
   동일) -- 헤더(제목)/아트창/정보패널(대사+케이스 번호)/메달 엠블럼을
   `CardLayout`의 실제 픽셀 좌표(HEADER (97,200)-(925,309), ART
   (103,315)-(919,935), INFO (97,1116)-(925,1385), EMBLEM cx=508,
   cy=125, d=162, 전부 1024x1536 기준)를 %로 환산해 절대 위치. 색상은
   `CardStyle.kt`의 `tcgPalette()`/`foilTitle()` 테이블을 JS로 1:1
   그대로 옮긴 `tcgPalette()`/`foilTitleStyle()`로 -- EPIC/LEGENDARY/
   HIDDEN 타이틀은 실제 카드처럼 그라디언트+외곽선+글로우가 있는
   "foil" 텍스트(`background-clip:text`)로 렌더링.
2. **Pocket 스타일 인터랙티브 홀로그램 효과를 상세 페이지로 이동**:
   `card()`(홈 화면 피처드 카드)에서 `.holo-canvas`를 완전히 제거하고,
   대신 `detailPage()`의 아트창(`.tcg-art`)에 추가. `mountHolo()`/
   `createCardHolo()` 자체는 특정 부모 클래스명을 가정하지 않고
   `.holo-canvas`를 찾아 그 부모 요소 크기에 맞춰 동작하도록 이미
   설계돼 있었기 때문에 이 함수들 자체는 코드 변경 없이 그대로 재사용
   -- `render()`에서 `mountHolo()` 호출 위치만 cases 탭 브랜치에서
   `state.detailItem` 브랜치로 옮김. EPIC/LEGENDARY 등급에만 붙는
   기존 게이팅(`impact`, v0.27부터 있던 설계 의도)은 그대로 유지.
   원형 라운드 클립 반지름 상수도 이전 `.scene`의 21px에서 새 위치인
   `.tcg-art`의 16px로 맞춰 수정.
3. **아이콘 버튼 시행착오**: 처음엔 어두운 배경에 맞춰 뒤로가기/공유
   아이콘 버튼도 반투명 검정 칩 + `brightness(0) invert(1)` 필터로
   흰색 반전을 시도했는데, Playwright 스크린샷으로 확인해보니 화살표가
   사라지고 그냥 흰 점만 남음 -- 원인은 `icon_back.png`/`icon_share.png`
   가 투명 배경 위 단색 글리프가 아니라 흰 원+검은 화살표의 2색
   에셋이라, `brightness(0)`이 두 색을 전부 검정으로 뭉개고
   `invert(1)`이 다시 전부 흰색으로 뒤집어서 화살표 구분이 통째로
   사라짐. 그냥 앱 다른 화면과 똑같은 흰색 `.icon-btn`을 그대로 써서
   해결(어두운 배경 위에 떠 있어도 그 자체로 잘 보임).

버전 53/0.53.0. Playwright로 데모 데이터의 5개 등급(NORMAL/RARE/EPIC/
LEGENDARY/HIDDEN) 전부 상세 페이지를 열어 배경/카드/제목/홀로그램
캔버스 유무를 스크린샷+DOM 검사로 확인(콘솔 에러 0건, `file://` 404를
빼면 requestfailed도 0건); EPIC 카드 아트창에서 실제 마우스 드래그로
홀로그램 기울임 인터랙션까지 재확인(크래시/canvas taint 에러 없음).
홈 화면 피처드 카드에는 더 이상 `.holo-canvas`가 없는 것도 확인. 뒤로가기
버튼으로 상세 페이지가 정상적으로 닫히는 것(`window.onNativeBackPressed()`)
과 기존 v0.43~v0.52 회귀 스위트(초기화/리마인더/내보내기) 재확인.

## v0.54 — v0.53 카드 화면 재설계에 대한 3가지 추가 피드백 (카드 기울임, 배경, 한 화면 안착) + CSS 주석 버그 발견
디렉터가 v0.53을 실기기에서 써보고 연달아 세 가지 지적:
"카드 자체가 움직이지는 않네...", "배경도 검은 배경이네;; 그냥 저
고양이발바닥 무늬 배경으로 하지", "그리고 스크롤 되네? 어떻게든 한
화면에 담아주지".

1. **카드 자체가 안 움직이는 문제**: 지금까지 드래그는 홀로그램 "빛"의
   위치만 옮겼지, 카드 프레임 자체는 한 번도 안 움직였음. `mountHolo()`
   에 실제 3D 기울임(`rotateX`/`rotateY`, 최대 14도)을 추가 -- 같은
   드래그 좌표를 카드 전체에도 적용해서 실제로 카드를 들고 기울이는
   듯한 느낌을 줌. 드래그 중엔 `.tilting` 클래스로 트랜지션을 꺼서
   손가락을 지연 없이 따라가게 하고, 손을 떼면 트랜지션이 다시 평평하게
   되돌림.
2. **배경이 검은색인 문제**: v0.53의 배경이 공유카드용 세로 배경
   이미지(`backgrounds/share/1080x1920/bg_<등급>_vertical.png`) + 검은
   스크림이라 전체적으로 어두웠음. "그냥 저 고양이발바닥 무늬 배경으로
   하지" 지적을 반영해 홈 화면 피처드 카드의 `.card-pattern`이 이미
   쓰고 있는 것과 완전히 같은 텍스처(`cardPatternBg()`, 밝고 따뜻한
   느낌의 발바닥+탐정모자 패턴)로 교체. HIDDEN 등급의 같은 에셋
   변형본은 이미 그 자체로 어두운 밤하늘 분위기라 등급별 분기 없이
   하나로 양쪽 무드를 다 처리함.
3. **한 화면에 안 담기는 문제**: `.app.detail-mode`/`.detail-page`를
   고정 높이(`height:100dvh`, 구형 WebView 대비 `100vh` 폴백) +
   `overflow:hidden`의 flex 컬럼으로 바꾸고, 카드 영역(`.tcg-card-wrap`)
   만 `flex:1`로 유동적으로 남는 공간을 차지하게 함. 실제 카드 크기는
   JS `fitTcgCard()`가 매 렌더링마다 남는 공간을 측정해서 필요할 때만
   줄이는 방식(작은 화면에서만 축소, 넉넉한 화면에서는 기존 최대
   360px 유지) -- 고정 max-width 때문에 카드가 화면보다 커져서
   스크롤되던 근본 원인을 제거.

**부수적으로 발견한 버그**: 2번 작업 중 새로 단 주석에
"backgrounds/share/*/bg_<등급>_vertical.png"처럼 경로를 와일드카드로
줄여 쓴 부분이 있었는데, 이 안의 "/*"가 우연히 그 앞의 CSS 주석을
여는 "/*"와 짝지어 "*/"로 읽혀서 주석이 예상보다 훨씬 일찍 끝나버림
-- 그 뒤에 이어지던 진짜 주석 텍스트와 코멘트가 전부 순수 CSS로
잘못 해석되면서 스타일시트 전체의 약 40%(217개 규칙 중 81개)가
파싱 실패로 통째로 날아감(`.icon-btn`/`.tcg-card`/`.detail-page-head`
등 다수 규칙 무효화 -- 실기기에서 봤다면 레이아웃이 완전히 깨져
보였을 심각한 버그). Playwright로 `document.styleSheets`의
실제 파싱된 규칙 수를 세어보다가 발견(137개뿐, 정상이면 200개
이상이어야 함). 경로를 와일드카드 없이 전체 스펠아웃
(`backgrounds/share/1080x1920/bg_...`)으로 바꿔 해결 -- v0.47의
AndroidManifest.xml 주석 안 `--` 버그와 같은 종류(주석 안에 그
언어의 특수 종결 기호가 우연히 섞여 들어가는 문제)라, 앞으로
CSS/XML 주석에 파일 경로나 코드 스니펫을 적을 때 각별히 주의하기로.
같은 세션에서 두 번째로 겪은 버그라 이제 습관적으로 편집 직후
`document.styleSheets`로 파싱된 규칙 수를 확인하는 걸 CSS 작업
검증 루틴에 추가.

**또 하나 발견한 레이아웃 버그**: `.tcg-card-wrap{flex:1 1 auto}`로
처음 만들었더니 카드 높이가 60px까지 찌그러지는 현상 발견 -- 원인은
`flex-basis:auto`가 이 wrap의 "본래 크기"를 자기 자식(`.tcg-card`)의
높이로 계산하는데, 그 자식의 높이는 `aspect-ratio`로 자기 너비(=이
wrap의 너비)에서 유도되는 순환 의존 관계라 브라우저가 자기 일관적이지만
터무니없이 작은 값으로 수렴해버림. `flex:1 1 auto`를 `flex:1`
(`flex-basis:0`)로 바꿔서 wrap의 크기가 자식 크기와 무관하게 "부모
안에 실제로 남는 공간"만으로 결정되게 해서 해결.

**세 번째 발견한 버그**: 위 두 버그를 고친 뒤에도 HIDDEN 등급 배경이
크림색(밝은 배경)으로 보이는 문제가 남아 있었음 -- `computed style`을
직접 찍어보니 `.detail-backdrop`의 이미지 URL/z-index/position 전부
정상인데도 시각적으로는 안 보임. 원인은 v0.53에서 `.app.detail-mode`에
걸려 있던 명시적 어두운 배경(`#0A0A0C`)이 body의 크림색 배경을
가려주던 역할을 겸하고 있었는데, v0.54에서 그 배경을 지우면서
`.detail-backdrop`(`position:fixed;z-index:-2`)가 새로운 스태킹
컨텍스트 없이 문서 루트 기준으로 쌓이게 됐고, 그 결과 body 자신의
배경(포지션 없는 일반 흐름 레이어)보다 더 아래로 가라앉아 버림.
`.app.detail-mode`에 `isolation:isolate`를 추가해서 `.detail-backdrop`의
z-index가 `.app` 내부로 국한되도록 해서 해결.

버전 54/0.54.0. Playwright로 5개 등급 전부 재검증(배경 이미지 정상
표시, 카드+헤드+텍스트 요소 크기 정상, `scrollHeight`가 `innerHeight`와
정확히 같아서 스크롤 없음 확인, 콘솔 에러 0건) -- 851px(일반 폰)과
640px(작은/구형 폰) 두 가지 화면 높이에서 모두 확인. EPIC 카드에서
실제 드래그로 `.tcg-card`의 `transform`이 `matrix3d(...)`로 바뀌는 것과
손을 뗀 뒤 `none`으로 복귀하는 것까지 확인. 기존 뒤로가기/홈 화면
회귀 스위트 재확인.

## v0.55 — 사용정보 접근 허용 화면에서 앱 위치 찾기 지원
디렉터 피드백: "또 알림 허용 하는거 누를때 이 앱이 어디에 있는지
표시하는 기능도 있음 좋겠내". 문구만으로는 온보딩의 "알림 허용"
버튼인지, 설정의 리마인더 알림 켜기인지, 사용정보 접근 허용인지
모호해서 확인 질문 후 "사용정보 접근 허용" 쪽임을 확인.

실제 문제: `N.openUsageSettings()`가 여는
`Settings.ACTION_USAGE_ACCESS_SETTINGS`는 설치된 앱을 전부 나열하는
긴 시스템 목록 화면이라, 그 안에서 "또 열었네?"를 찾기가 쉽지 않음
(v0.51에서 이미 "가장 오래 본 앱 이름이 패키지명으로 나온다"는 비슷한
"내 앱을 못 알아본다" 계열 피드백이 있었던 것과 같은 맥락).

두 가지로 대응(`NativeBridge.openUsageSettings()`):
1. `ACTION_USAGE_ACCESS_SETTINGS` 인텐트에 `data =
   "package:<우리 패키지명>"`을 실어서, 이 데이터 URI를 인식하는
   일부 안드로이드 버전/제조사 롬에서는 전체 목록이 아니라 바로 이
   앱 자신의 토글 화면으로 이동하도록 시도(비공식이지만 여러 앱이
   의존하는 동작 -- 해당 인텐트를 처리할 액티비티가 없는 기기에서는
   `runCatching`으로 감지해 원래의 목록형 인텐트로 자동 폴백).
2. 어느 경우든 시스템 설정 화면으로 전환되기 직전에 네이티브
   `Toast`(웹뷰 안 HTML 토스트와 달리 앱 전환 후에도 화면에 남아
   있음)로 "\"또 열었네?\"를 찾아 켜주세요"를 띄워서, 1번이 직행하지
   못하는 기기에서도 최소한 무엇을 찾아야 하는지는 알려줌. 문구
   언어는 `DailyReminderReceiver`가 이미 쓰고 있는 것과 같은 네이티브
   `SharedPreferences("app_prefs")`의 `language` 값(`setLanguage()`가
   JS 쪽 언어 설정과 동기화해둔 값)을 그대로 사용.

버전 55/0.55.0. 이 세션 도구로는 Android 프레임워크 클래스(Toast/
Settings/Uri)를 쓰는 코드를 JVM만으로 실행 검증할 수 없어(기존
core 모듈 JVM 하네스는 Android 의존성이 없는 순수 Kotlin 로직 전용) 코드
리뷰 + CI 컴파일 통과로 검증. 실제로 목록 화면으로 바로 점프하는지,
제조사별로 어떻게 다르게 동작하는지는 실기기 확인이 필요.

## v0.56 — v0.55의 "앱 목록 직행" 시도가 실기기 회귀를 일으켜 되돌림
디렉터가 v0.55를 실기기에서 써보고: "처음 시작할때 사용정보 접근
허용을 눌러도 그 화면으로 안가고 앱이 시작되고 다시한번 허용을
눌러야되는 불편함이 없지않아 있음".

원인은 v0.55에서 같이 넣었던 두 가지 대응 중 첫 번째("`package:`
data URI로 앱 자신의 토글 화면 직행 시도")로 추정. 그 데이터 URI를
지원하지 않는 기기에서 인텐트가 던지는 예외를 잡아 원래 방식으로
폴백하도록 짰었는데, 실제로는 지원하지 않는 기기가 예외를 던지는
대신 그 인텐트를 (제대로 동작하지 않는 채로) 조용히 소비하고 바로
앱으로 되돌아오는 경우가 있었던 것으로 보임 -- `startActivity()`는
호출이 "성공"했는지만 알려줄 뿐 실제로 의도한 화면이 떴는지는
보장하지 않기 때문에, `runCatching`의 폴백이 아예 발동하지 않고
"버튼을 눌렀는데 아무 일도 안 일어난 것처럼 보이는" 상태가 됨 --
사용자 입장에서는 정확히 "그 화면으로 안 가고 앱이 시작되고 다시
눌러야 하는" 것으로 체감됨.

미확인/비공식 동작에 기댄 최적화라 이번엔 안전하게 되돌림 --
`package:` data URI를 완전히 제거하고 원래의 평범한
`Settings.ACTION_USAGE_ACCESS_SETTINGS` 단순 인텐트(모든 기기에서
보장되는 표준 동작)만 사용. v0.55의 나머지 절반(네이티브 Toast로
"또 열었네?"를 찾아 켜달라고 안내하는 것)은 그대로 유지 -- 이건
직행 여부와 무관하게 항상 안전하게 동작하는 부분이라 남겨둠.

버전 56/0.56.0. 이번에도 Android 프레임워크 코드라 이 세션에서
직접 실행 검증은 불가 -- 되돌린 변경 자체는 v0.54 이전까지 오래
쓰이던 코드와 동일한 한 줄이라 리스크가 낮다고 판단했고, CI
컴파일 통과로 확인. 실제 개선 여부는 실기기 재확인 필요.

## v0.57 — 온보딩 알림 허용 → 사용정보 접근, 두 번 안 물어보게 이어붙임
디렉터가 온보딩 "알림 허용" 화면과 홈 화면의 "사용정보 접근 허용"
화면 스크린샷 두 장을 같이 보내며: "첫번째화면에서 눌렀는데
두번째 사진에서도 또 눌러야된다는거야 그냥 통합하면되는데".
v0.55/v0.56에서 다룬 "사용정보 접근 목록에서 앱 찾기" 피드백과는
결이 다른, 별개의 실제 문제였음 -- 두 권한 요청이 완전히 분리된
두 화면(온보딩 마지막 스텝 / 온보딩 끝난 뒤 홈 탭 진입 시 뜨는
별도 게이트)이라 사용자가 두 번 따로 눈치채고 눌러야 했던 것.

안드로이드에는 알림 권한(런타임 다이얼로그)과 사용정보 접근 권한
(설정 앱 화면에서만 부여 가능)을 한 번에 묻는 시스템 다이얼로그가
없어서 완전히 한 번의 탭으로 합칠 수는 없음. 대신 `onboardFinish()`
가 온보딩을 끝내는 시점에 `N.hasUsageAccess()`로 사용정보 접근이
아직 없으면 바로 이어서 `N.openUsageSettings()`까지 호출하도록 체이닝
-- "알림 허용"이든 "나중에"든 상관없이(사용정보 접근은 알림과 달리
앱이 동작하는 데 필수라 알림 선택과 무관하게 필요하면 이어붙임),
사용자가 홈 화면에서 별도 게이트를 다시 찾아 누를 필요 없이 온보딩의
자연스러운 연장으로 이어짐. 이미 권한이 있으면(재실행/이미 허용한
경우) 당연히 다시 부르지 않음.

버전 57/0.57.0. Playwright로 `window.OpenedAgainNative`(index.html이
`N`으로 캡처하는 실제 전역 이름 -- `window.N`이 아님, 처음엔 이걸로
착각해서 테스트가 거짓으로 통과한 걸 한 번 잡아냄) 스텁을
`addInitScript()`로 페이지 스크립트 실행 전에 주입해서 3가지 경우
모두 확인: (1) 사용정보 접근 미허용 + "알림 허용" 탭 → 알림 권한
요청과 `openUsageSettings()` 둘 다 호출됨, (2) 이미 허용된 상태에서
"나중에" 탭 → 둘 다 호출 안 됨(중복 호출 없음), (3) N이 아예 없는
프리뷰 모드 → 에러 없이 온보딩 정상 종료. 기존 상세 페이지/뒤로가기
회귀 스위트도 재확인, 콘솔 에러 0건.

## v0.58 — 사용정보 접근 목록에서 "우리 앱 위치 표시" 요청, 플랫폼 한계 확인 후 대안 적용
디렉터: "그리고 이제 수많은 앱들중에 우리 앱이 어디있는지 알려주는
것까지 기능으로 넣으면 좋겟지" -- v0.55/v0.56의 "이름을 찾아라"
토스트 안내만으로는 부족하다는 후속 요청.

실제로 뭐가 가능한지 검토함: 안드로이드는 앱 샌드박싱 때문에 우리
앱에서 시스템 설정 앱(사용정보 접근 목록) 화면 위에 화살표나
하이라이트를 그려서 "여기예요"라고 가리키는 게 원천적으로 불가능함.
그러려면 다른 앱 위에 그리기(`SYSTEM_ALERT_WINDOW`) 권한 + 화면
요소를 찾아내는 접근성 서비스(`AccessibilityService`)가 둘 다
필요한데, 둘 다 이 기능 하나를 위해 쓰기엔 지나치게 무겁고
사생활 침해 소지가 크며, 플레이스토어 정책상 접근성 서비스를
비접근성 목적(이런 용도)으로 쓰는 건 명확히 금지/반려 대상임 --
무엇보다 "권한 요청을 줄이자"는 이번 v0.55~v0.57의 취지 자체와
정반대로 권한을 하나 더 요구하게 되는 모순이 생김. 그래서 이건
새 권한을 추가하지 않는 선에서는 넘을 수 없는 실제 플랫폼 한계로
판단하고, 그 안에서 할 수 있는 걸 개선함.

`NativeBridge.openUsageSettings()`의 안내 토스트에 "검색 아이콘이
있다면 이름으로 검색해보세요" 문구를 추가 -- 삼성 One UI의 "특별
접근" 목록을 포함해 여러 안드로이드 스킨이 이 화면에 실제로 검색
기능을 제공하는데, 있으면 목록을 눈으로 훑는 것보다 훨씬 빠르게
찾을 수 있고 없는 기기에서도 그냥 무시되니 손해가 없음.

버전 58/0.58.0. 문자열만 바꾼 네이티브 코드 변경이라 CI 컴파일
통과로 확인 -- 실제로 검색 아이콘이 있는 기기/롬 조합인지, 안내가
충분히 도움이 되는지는 실기기 확인 필요. 디렉터에게는 플랫폼 한계
자체를 있는 그대로 설명하고, "완전히 가리키는 기능"은 불가능하다는
점을 솔직하게 전달함.

## v0.59 — Pocket 효과가 아트창에만 갇혀 있던 걸 카드 전체로 확장
디렉터가 실기기에서 확인: "카드가 3d처럼 움직이는 것을 확인했는데
일러스트있는 부분을 드래그해야 움직이는 것을 확인했어 카드 전체가
드래그 되게 하고 프리즘 효과도 카드 전체에 되게 해야된다고 생각해".
v0.54에서 카드 3D 기울임 자체는 잘 작동했지만, 드래그 감지 영역과
홀로그램 캔버스 둘 다 여전히 `.tcg-art`(일러스트 창) 안에만 갇혀
있었던 게 원인.

**구조 변경**: `.holo-canvas`를 `.tcg-art`의 자식에서 `.tcg-card`
자체의 (마지막) 자식으로 옮김. `mountHolo()`의 모든 드래그 감지/기울임
로직이 `scene`(=`canvas.parentElement`)을 기준으로 동작하도록 이미
범용적으로 짜여 있었기 때문에, 캔버스가 어디 붙는지만 바꾸면 드래그
감지 영역과 캔버스 크기 둘 다 자동으로 카드 전체로 넓어짐 -- JS
로직 자체는 변경 불필요.

**캔버스 알고리즘 변경**: 캔버스가 이제 카드 전체(프레임 배경 +
헤더 패널 + 아트 사진 + 정보 패널 + 메달)를 덮게 됐는데, 기존
`createCardHolo()`는 캔버스 안에 사진을 직접 다시 그려 넣고 그 위에
색/스크린 블렌드로 홀로그램을 합성하는 방식이었음 -- 카드 전체를
캔버스에 다시 그리려면 사실상 카드 렌더링 전체를 Canvas 2D로
재구현해야 해서 배보다 배꼽이 커짐. 대신 캔버스를 완전히 투명한
오버레이로 바꾸고(사진/프레임 등 어떤 것도 다시 그리지 않음), CSS
`mix-blend-mode:screen`을 캔버스 엘리먼트 자체에 걸어서 브라우저가
알아서 진짜 카드 내용(등급 무관하게 프레임/패널/아트/메달 전부)과
합성하도록 함 -- 기존에도 가장 두드러진 레이어들(스펙트럼 2차 패스,
글레어, 림 라이트)이 이미 'screen' 블렌드를 쓰고 있었어서 전체
캔버스를 screen으로 바꿔도 전체적인 느낌은 유지됨. 이 변경으로
`image`/`makeCanvas`의 커버-핏 크롭 로직 전체가 필요 없어져서
`createCardHolo()`가 꽤 단순해짐(이미지 로딩 대기도 필요 없어져서
`mountHolo()`도 `img.onload` 콜백 없이 즉시 시작하도록 단순화).

버전 59/0.59.0. Playwright로 확인: `.holo-canvas`의 부모가 이제
`.tcg-card`이고 캔버스 크기가 정확히 카드 전체 크기와 일치, 헤더
패널 위에서 시작한 드래그와 정보 패널 위에서 시작한 드래그 둘 다
`.tcg-card`의 `transform`이 `matrix3d(...)`로 바뀌는 것(아트창이
아닌 다른 영역에서 드래그해도 카드 전체가 기울어짐) 확인,
`mix-blend-mode:screen`이 실제로 적용된 것 확인. 기존 5개 등급
전체 화면 검증/스크롤 없음/뒤로가기/온보딩 이어붙임 회귀 스위트도
전부 재확인, 콘솔 에러 0건.

## v0.60 — 등급별 프리즘 색상 + Pocket 스타일 "오늘의 사건 발견!" 리빌 화면
디렉터가 v0.59를 실기기에서 확인하고 만족("카드가 잘 기울여지는거
너무좋아") 후 두 가지 추가 요청:
1. "레전더리는 금색 에픽은 보라색으로 프리즘효과를 주고 히든은
   레인보우로 효과를 주는게 더 좋을꺼같아"
2. "저녁9시?에 통계로 알려줄때 앱을 열때 가장 많이 접근된 카드를
   뙇하고 보여주면 더 좋을꺼같아 어떤어떤 사건 발견됨! 하면서 카드가
   휘리릭 돌아가면서 ... 대충 무슨느낌인지 알겠니? 모르겠으면 아까
   참고한 pocket을 참고해도 될듯"

**1. 등급별 프리즘 색상**: `createCardHolo()`의 무지개 스펙트럼
그라디언트가 지금까지 모든 등급에 똑같은 팔레트 하나를 썼음 --
새 `holoSpectrum(rarity)` 함수가 LEGENDARY(금색 계열), EPIC(보라
계열), HIDDEN(레인보우) 각각 다른 7색 팔레트를 반환하도록 분리.
HIDDEN은 새 팔레트를 따로 만들지 않고 카드 타이틀 foil 효과가 이미
쓰고 있는 `foilTitleStyle('HIDDEN').colors`를 그대로 재사용해서
타이틀과 카드 전체 홀로그램이 항상 같은 무지개를 쓰도록 함. 색상
배열은 캔버스 엘리먼트의 `data-spectrum` 속성으로 전달(mountHolo()
자체는 여전히 등급을 몰라도 되는 범용 함수로 유지). 이 김에 HIDDEN도
"impact"(홀로그램 적용) 등급에 포함시킴 -- v0.27 당시엔 HIDDEN이 이미
전용 다크 테마가 있다고 제외했었지만, 이제 전용 무지개 팔레트까지
생기면서 그 판단을 뒤집을 근거가 명확해짐.

**2. "오늘의 사건 발견!" 리빌 화면**: 하루 최초로(달력 날짜 기준
1회, `state.history.revealShownDate`) 앱을 열었을 때, 오늘 리포트의
"대표" 사건(`cases()`가 이미 "featured"로 취급하는 것과 동일하게
`cards[0]`)을 Pocket 카드팩 개봉 연출로 극적으로 보여주는 새 화면
(`revealScreen()`). `detailPage()`의 `.tcg-card` 마크업/홀로그램
효과를 그대로 재사용(새 시각 시스템을 또 만들지 않음)하고, 카드
자체에 "face-down에서 뒤집히며 확대되는" 1회성 스핀인 애니메이션
(`.reveal-anim`)과 원형 플래시 버스트(`.reveal-flash`)를 추가. 뒤로가기
버튼도 다른 전체화면 오버레이들과 동일하게 이 화면을 닫도록 연결.

**구현 중 발견한 버그**: `fitTcgCard()`/`mountHolo()`가 카드 크기를
잴 때 `getBoundingClientRect()`를 쓰고 있었는데, 이건 CSS
`transform`(리빌의 스핀인 애니메이션이나 드래그 중 기울임)이 적용된
"현재 보이는" 크기를 반환함 -- 리빌 애니메이션이 아직 진행 중인
순간(스케일 40%)에 이 값으로 카드 크기를 재면 실제 레이아웃 크기가
아니라 일시적으로 쪼그라든 값을 기준으로 잘못된 크기 계산을 할 위험이
있었음. 둘 다 `offsetWidth`/`offsetHeight`(transform에 영향받지 않는
실제 레이아웃 크기)로 교체해서 해결 -- 리빌 기능이 없었어도 잠재적
문제였을 부분이라 일반적인 견고성 개선이기도 함.

**테스트용 이스케이프 해치 추가**: 기존 `?onboarding=0`과 같은 패턴으로
`?reveal=0`을 추가 -- 로컬스토리지가 없는 새 프리뷰/테스트 로드마다
리빌이 매번 무장되면서 그 아래 실제 사건 상세/홈 화면을 겨냥한 기존
Playwright 테스트들을 전부 가려버렸기 때문(실서비스 동작에는 영향 없음,
테스트 전용 파라미터).

버전 60/0.60.0. Playwright로: 등급별 `data-spectrum` 값이 실제로
다른 것과 화면 스크린샷으로 색감 차이 확인, 리빌 화면이 첫 로드에
무장되고 카드가 완전한 크기(애니메이션 종료 후 `transform:none`)로
자리잡는 것, "확인" 버튼으로 닫으면 `revealShownDate`가 오늘 날짜로
저장되고 같은 날 `refresh()`를 다시 불러도 재무장되지 않는 것까지
확인. 기존 5개 등급/스크롤 없음/카드 전체 드래그/온보딩 이어붙임/
뒤로가기 회귀 스위트 전부(`?reveal=0`로 리빌을 끄고) 재확인, 콘솔
에러 0건.

## v0.61 — 레전더리/에픽 남발, 노멀/레어 실종의 진짜 원인 발견 (resolve()의 등급별 상한 부재)
디렉터: "근데 아직도 레전더리랑 에픽이 잘나오네;; 역으로 노멀이랑
레어는 잘 안나오는거아니야?" -- v0.51에서 REENTRY 하나의 임계값만
올렸던 게 근본 해결이 아니었음을 확인시켜준 피드백.

`IncidentDetector.resolve()`를 다시 읽어보니 실제로 구조적 버그였음
(단순 임계값 튜닝 문제가 아님):
```kotlin
val special = sorted.filter { it.rarity == HIDDEN || it.rarity == LEGENDARY }
val ordinary = sorted.filterNot { it in special }.take(3)
```
HIDDEN/LEGENDARY는 **상한이 아예 없어서** 그날 감지된 모든
LEGENDARY/HIDDEN 사건이 하나도 빠짐없이 리포트에 실렸고, NORMAL/RARE/
EPIC은 **한 풀에 섞여서 점수 상위 3개만** 뽑혔는데 EPIC의 baseScore
(60)가 RARE(30)/NORMAL(10)보다 훨씬 높아서 그날 EPIC 사건이 하나만
있어도 NORMAL/RARE를 그 3자리 경쟁에서 밀어내기 충분했음 -- 정확히
디렉터가 체감한 "레전더리/에픽만 잘 나오고 노멀/레어는 실종" 현상의
근본 원인.

JVM 전용 검증 스크립트(`core_test_harness_verify/VerifyRarityCaps.kt`,
QUICK_EXIT의 결정적 임계값을 이용해 8개 앱에 걸쳐 LEGENDARY 1개/
EPIC 2개/RARE 2개/NORMAL 3개가 감지되도록 구성)로 수정 전후를
`git stash`로 직접 비교:
- **수정 전**: LEGENDARY 2개(상한 없음, DAWN_SURVIVOR까지 우연히 겹쳐
  둘 다 실림), EPIC 2개, RARE 1개, **NORMAL 0개(완전히 실종)**
- **수정 후**: LEGENDARY 1개, EPIC 2개, RARE 2개, NORMAL 3개(전부 유지)

**수정 내용**: `resolve()`의 "special(무제한) + ordinary(공유 3자리)"
2분할 구조를 폐기하고, 등급마다 독립된 상한을 두는 방식으로 교체 --
HIDDEN 1 / LEGENDARY 1 / EPIC 2 / RARE 2 / NORMAL 3 (등급이 희귀할수록
상한이 작아지는 피라미드 구조). 이제 어느 한 등급이 다른 등급의
자리를 잠식할 수 없음 -- 각 등급은 그날 실제로 감지된 게 있으면
자기 상한만큼은 반드시 자리를 보장받음(상한은 "최대치"일 뿐 "보장
출현"은 아님 -- 그 등급이 아예 감지 안 된 날은 여전히 0개).

버전 61/0.61.0. JVM 하네스(core_test_harness/`runSmoke`+`runRegression`,
core_test_harness_verify/`run3`)로 검증 -- 기존 스모크/회귀 테스트
그대로 통과(다른 감지 로직은 손대지 않음), 새 검증 스크립트로
수정 전(버그 재현)/후(정상) 대조 확인. 이번 건은 Android 프레임워크
의존성이 전혀 없는 순수 Kotlin 로직이라 이 세션에서 JVM으로 실제
동작까지 완전히 검증 가능했음(v0.55~v0.58의 NativeBridge.kt
변경들과 달리 CI 컴파일 통과만으로 확인해야 했던 게 아님).

## v0.62 — "가장 오래 본 앱" 이름이 여전히 안 나오는 진짜 원인 (패키지 가시성 제한, 매니페스트 누락)
디렉터: "그 앱이름 보여주는거 말이야 ... 그건 알아보기 힘든 이름이
아니라 앱자체이름을 가지고 올 수는 없는거야?" -- v0.51에서 이미
`NativeBridge.appLabel()`(PackageManager로 실제 앱 이름 조회)을
만들어뒀는데도 디렉터 실기기에서는 여전히 안 되고 있었다는 뜻이라,
"코드는 맞는데 왜 실제로는 안 되는가"부터 다시 확인함.

원인은 안드로이드 11(API 30)부터 생긴 **패키지 가시성 제한
(package visibility)**: targetSdk 30 이상인 앱(이 앱은 36)이
`PackageManager.getApplicationInfo()`로 다른 앱을 조회하려면, 그
다른 앱이 매니페스트의 `<queries>`에 미리 선언돼 있거나 몇 가지
예외 조건에 해당해야 함. 아무 선언도 없으면 대부분의 실제 설치
앱 조회가 `NameNotFoundException`으로 실패 -- `appLabel()`은 이미
`runCatching{...}.getOrDefault("")`로 이 실패를 조용히 삼키고
있었고, `compactPkg()`도 결과가 비어 있으면 예전의 읽기 힘든
패키지명 기반 표시로 조용히 폴백하고 있었기 때문에, v0.51 코드
자체는 정상 동작인데도 매니페스트에 이 선언 하나가 빠져 있어서
실기기에서는 항상 폴백 경로만 타고 있었던 것.

전체 앱 조회 권한(`QUERY_ALL_PACKAGES`)은 플레이스토어 심사에서
별도 소명이 필요한 민감 권한이라 쓰지 않고, 구글이 이런 용도로
공식 권장하는 방식대로 `<queries><intent><action ...MAIN/><category
...LAUNCHER/></intent></queries>`를 추가 -- "홈 화면에 아이콘이
있는 앱들"(=사용자가 실제로 알아보는 앱 전부)만 조회 가능하게
열어주는, 최소 범위의 선언.

**주석 작성 중 또 한 번 잡은 실수**: 이번 주석 초안에도 `--`(더블
하이픈)를 구두점으로 세 군데 썼다가 v0.47과 똑같은 XML 주석 조기
종료 버그를 스스로 만들 뻔함 -- 이번엔 작성 직후 바로
`python3 -c "import xml.etree.ElementTree as ET; ET.parse(...)"` +
주석 본문에 리터럴 `--`가 있는지 정규식으로 검사하는 루틴을 돌려서
푸시 전에 잡아냄(`;`로 교체).

버전 62/0.62.0. 매니페스트/권한 선언만 바뀌는 변경이라 이 세션
도구로 실행 검증은 불가 -- XML 파싱 통과 확인 + CI 빌드 통과로
확인, 실제로 앱 이름이 제대로 나오는지는 실기기 확인 필요.

## v0.63 — 디렉터 요청으로 전체 훑어보기 (사건 상세 통계 라벨 미번역 버그 발견/수정, 백업 스키마 버전 추가)
디렉터: "또 따로 필요한거나 이런것도 있으면 더 좋겠다 라던가 수정할
것이라던가 등등 찾아보렴". `docs/OPEN_ISSUES_AND_NEXT.md`를 다시
훑어보고, 코드 전체에서 비슷한 종류의 버그가 더 있는지 능동적으로
찾아본 결과 두 가지 처리:

**1. 사건 상세 페이지 통계 라벨 미번역 버그 (발견)**: v0.38에서
`windowMs` 하나가 라벨 케이스 누락으로 원본 영문 키가 그대로
노출됐던 것과 같은 종류의 버그가 더 남아있는지, `IncidentDetector.kt`
가 실제로 만드는 모든 `metrics` 맵 키(`mapOf(...)`에 쓰인 키 전부)를
`metricLabel()`의 케이스와 전수 대조함. 실제로 5개나 더 있었음:
`afterUnlockMs`(FIRST_CONTACT), `avgStayMs`(APP_WANDERING),
`totalUsageMs`(HIDDEN_NIGHT_ACTIVITY), `visits`(RETURN_TO_START --
이번 세션 v0.53 작업 중 스크린샷으로 실제로 본 적 있었는데 그때는
범위 밖이라고 넘어갔던 바로 그 버그)는 케이스 자체가 아예 없었고,
`unlockSessions`(HIDDEN_NIGHT_ACTIVITY)는 케이스 이름이 `unlocks`로
잘못 붙어있어서 절대 매칭 안 되는 죽은 코드였음. 5개 다 추가/수정.
Playwright로 실제 13개 키 전부 넣어서 `metricLabel()` 결과를 확인(전부
번역된 라벨, 원본 키 그대로 노출되는 것 0건), RETURN_TO_START 카드
상세 페이지 스크린샷으로 "visits"가 "방문 횟수"로 바뀐 것도 직접 확인.

**2. 백업 스키마 버전 추가**: `docs/OPEN_ISSUES_AND_NEXT.md`에 오래
남아있던 항목. `save()`(로컬스토리지/네이티브 백업)와
`exportBackupData()`(설정 → 데이터 내보내기) 페이로드에
`schemaVersion:1`을 추가 -- `restore()`는 여전히 `settings`/`history`
만 읽으므로 기존 동작에 영향 없이, 앞으로 저장 형태가 바뀔 때
`restore()`가 버전을 보고 분기할 수 있는 발판만 마련.

**director 확인이 필요해서 코드로 처리 못한 것**: 설정의
개인정보처리방침 시트에 아직 남아있는 `[문의 이메일 주소를
입력하세요]`/`[출시 전 날짜를 입력하세요]` 자리표시자 -- 실제 연락처
이메일과 출시 예정일은 디렉터가 알려줘야 채울 수 있음(스토어 등록
전 필수).

버전 63/0.63.0. 두 항목 다 Playwright로 검증(신규 라벨 13개 전부
확인, 백업 스키마 버전 필드 저장/복원 정상 확인), 기존
회귀 스위트(뒤로가기/온보딩 이어붙임/상세 페이지 5개 등급) 전부
재확인, 콘솔 에러 0건. `docs/OPEN_ISSUES_AND_NEXT.md`도 두 항목
해결 처리로 갱신.

## v0.64 — 개인정보처리방침 자리표시자 채움 (감독 확인)
v0.63에서 플래그했던 개인정보처리방침 시트의 `[문의 이메일 주소를
입력하세요]`/`[출시 전 날짜를 입력하세요]` 자리표시자를 감독이 직접
확인해줌: "이메일은 헬로우 투데이와 같고 출시 전 날짜는 오늘날짜라도
상관없으면 그렇게 해줘".

- 문의 이메일: `db5704@gmail.com` -- 이 모노레포의 다른 앱
  "Hello, Today"(`hellotoday-app/`, `HelloToday` 브랜치)가 이미 자기
  개인정보처리방침/特定商取引法 표시에서 같은 용도로 쓰고 있는 주소인지
  직접 그 브랜치의 `index.html`을 열어 확인 후 그대로 재사용.
- 최종 수정일: 오늘 날짜(2026년 9월 14일 / 2026年9月14日 / September
  14, 2026, 3개 언어 각각 자연스러운 표기로).

한국어/일본어/영어 3개 버전 전부 반영, 코드 자체 주석도 "왜 이
값인지(감독 지시 + Hello Today와 동일)"를 남겨서 나중에 실제 법무
검토 시 근거를 알 수 있게 함. 이 문구 자체는 여전히 법무 검토를
거친 게 아니라는 경고는 그대로 유지 -- 자리표시자만 채워졌을 뿐 법적
검토 완료는 아님.

버전 64/0.64.0. Playwright로 시트를 열어서 대괄호 자리표시자가
하나도 안 남아있는 것, 이메일/날짜가 정확히 들어간 것 확인. 기존
회귀 스위트 재확인, 콘솔 에러 0건. `docs/OPEN_ISSUES_AND_NEXT.md`도
갱신(체크리스트의 "법무 검토" 부분만 남기고 자리표시자 항목은 해결
처리).

## v0.65 — 수익화 1단계: 광고 제거 인앱결제 + 배너/전면 광고 (감독 지시)
감독의 명시적 지시: "1번으로 하는데 2번도 적용해 그리고 보관이랑
기록만이아니라 스마트폰 물리적인 뒤로가기 버튼누를 때 나오는 앱
종료하시겠습니까 에도 넣으면 좋을듯 좀 커지면 3번도 생각해보는것도
나쁘지 않다고 생가갛ㅁ" -- 앞서 제시한 4가지 수익화안 중 1번(광고
제거 + 소소한 코스메틱 보너스 1회성 인앱결제)과 2번(배너 광고)을
함께 적용하되, 배너는 기록/보관함 탭뿐 아니라 뒤로가기 종료 확인
화면에도 광고를 넣고, 3번(개별 코스메틱 인앱결제)은 "앱이 좀
커지면" 나중에 고려하기로 명확히 보류.

이 앱은 v0.64까지 완전히 오프라인이었던 첫 네트워크 권한 추가라
아키텍처적으로 이번 세션 중 가장 큰 변화. 광고망은 감독과 별도로
확정한 이름은 아니지만 업계 표준인 Google AdMob으로, 결제는 Google
Play Billing으로 진행(둘 다 안드로이드에서 사실상 유일하게 합리적인
선택).

**1. 배너 광고 (기록/보관함 탭 전용)**: `AdManager.kt`(신규) -- AdMob
SDK 초기화, 배너 `AdView` 생성/부착. `MainActivity.kt`의
`setContentView(webView)`(WebView 하나만 전체 화면을 차지하던 구조)를
수직 `LinearLayout`(WebView weight=1 + 배너용 `FrameLayout`, 기본
GONE)으로 재구성 -- 네이티브 배너는 WebView의 HTML/JS 안에 넣을 수
없는 진짜 Android View라 이 구조 변경이 필요했음. index.html의
`render()`에 `syncBannerVisibility()` 헬퍼를 추가해서 매 렌더링마다
"현재 탭이 기록/보관함이면서 상세페이지/리빌/온보딩 오버레이가 아무
것도 안 덮여 있을 때"만 `N.setBannerVisible(true)`를 호출 --
`setTab()`만 훅으로 쓰면 온보딩/리빌/상세페이지처럼 `setTab()`을
거치지 않고 `#app`을 통째로 갈아치우는 화면 전환을 놓치므로 `render()`
자체에 넣음(디테일 페이지를 열고 닫는 왕복까지 Playwright로 직접
검증).

**2. 뒤로가기 종료 확인 화면의 전면 광고**: `NativeBridge.kt`의
`exitApp()`을 바로 `finish()`하던 것에서
`AdManager.showExitInterstitialThenFinish { activity.finish() }`로
변경 -- 로드된 전면 광고가 있으면 보여주고 닫힌 뒤에, 없거나(오프라인,
아직 로드 전) 광고 제거를 구매했으면 즉시 `finish()`. index.html의
`openExitConfirm()` 자체는 변경 없음(네이티브 쪽에서만 처리).

**3. "광고 제거" 1회성 인앱결제**: `BillingManager.kt`(신규) -- Google
Play Billing으로 `remove_ads` 상품(1회성/non-consumable)을 조회 →
구매 → 승인(acknowledge, 3일 내 필수) → `SharedPreferences`("app_prefs",
기존 언어 설정과 같은 파일)에 `ads_removed` 플래그로 영구 저장 → 앱
시작 시 `queryPurchasesAsync`로 재설치/기기 변경 시에도 복원. 설정
화면에 "광고 제거"(미구매 시 탭해서 구매, 구매 완료 시 정적 행으로
전환)와 "구매 복원" 행 추가 -- 구매 결과는 네이티브 Play 결제창을
거쳐 비동기로 오므로 JS에 직접 콜백을 만들지 않고, 기존
`onNativeResume=refresh()`가 앱 복귀 시 어차피 다시 렌더링하는 흐름을
그대로 활용(설정 탭이 열려 있으면 `N.isAdsRemoved()`를 매번 새로
읽음). 코스메틱 보너스 자체 내용은 이번 버전에 포함 안 함(디자인
결정이 더 필요, 별도 후속 작업).

**4. 개인정보처리방침 갱신**: v0.64까지의 "모든 기록은 이 기기 안에만
저장되고 외부 서버로 전송되지 않는다"는 문구가 광고 SDK/결제 SDK의
네트워크 통신 때문에 더 이상 정확하지 않게 되어, "광고 및
인앱결제" 섹션을 새로 추가(AdMob/Play Billing이 별도의 구글 서비스이며
인터넷 연결과 광고 식별자 등 기기 정보를 다룰 수 있다는 점을 명시,
단 이 앱이 직접 만드는 사용 기록 자체는 여전히 기기 밖으로 나가지
않는다는 점은 구분해서 명확히 함). 한국어/일본어/영어 3개 언어 모두
반영.

**아직 실제 코드로 처리할 수 없는 것 (director가 직접 준비해야 함)**:
- 실제 AdMob 계정 + App ID + 배너/전면 광고 단위 ID (admob.google.com
  에서 앱 등록 후 발급) -- 지금은 구글 공식 테스트 ID
  (`ca-app-pub-3940256099942544~3347511713` 등)로 개발/검증만 해둠,
  테스트 모드라 실제 광고도 실제 수익도 발생하지 않음.
- Play Console에 `remove_ads`라는 이름의 1회성 인앱상품을 실제로
  만들어야 구매 플로우가 실제로 동작함(그전까지는 "상품 없음" 오류로
  실패).

매니페스트에 `INTERNET`/`ACCESS_NETWORK_STATE` 권한과 AdMob
`APPLICATION_ID` 메타데이터 추가, `app/build.gradle.kts`에
`play-services-ads`/`billing-ktx` 의존성 추가. XML 주석에 리터럴
`--`가 들어가는 걸 이번에도 초안 작성 중 두 번 발견해서(v0.62와 같은
종류의 실수) `python3 -c "import xml.etree.ElementTree..."` +
리터럴 `--` 정규식 스캔으로 push 전에 잡아서 수정.

버전 65/0.65.0. 검증: (a) JS 쪽은 Playwright로 전부 확인 --
기록/보관함 탭 전환 시 배너 표시(true/false), 상세페이지 진입/이탈
시 배너 숨김/재표시, 설정 탭의 "광고 제거"/"구매 복원" 행 렌더링,
`purchaseRemoveAds()`/`restorePurchases()`가 네이티브 브릿지를
정확히 1회씩 호출하는 것, 구매 완료 상태로 전환 시 행이 "구매
완료"로 바뀌고 "구매 복원" 행이 사라지는 것, 개인정보처리방침 새
섹션 노출, 기존 종료 확인 시트 정상 동작(네이티브 전용 변경이라 JS는
그대로) -- 콘솔 에러 0건. CSS 룰 개수도 재확인(213개, 기존 기준선
유지, 이번엔 CSS 자체를 안 건드렸지만 회귀 확인 습관상 재확인).
(b) Kotlin(AdManager/BillingManager/MainActivity/NativeBridge)은 이
샌드박스에 Android SDK/Gradle 의존성 접근이 없어(기존에 문서화된
제약) 로컬 컴파일은 불가 -- 중괄호/괄호 균형 확인 + 코드 리뷰로
직접 검토 후, `.github/workflows/build-opened-again-gradle.yml`(실제
`gradle :core:test :app:assembleDebug`를 수행하는 유일한 곳) CI로
최종 컴파일 검증.

**v0.65 후속 수정 2건 (같은 버전, CI/감독 질문 대응)**:

1. **CI 컴파일 에러 수정**: 첫 push한 CI(run 34822098028)가
   `BillingManager.kt:86: Unresolved reference 'productDetailsList'`로
   실패. `queryProductDetailsAsync()`의 콜백 두 번째 파라미터에
   `.productDetailsList`로 접근하는 코드를 짰는데, 실제 의존성 버전을
   `billing-ktx:7.1.1`로 선언해서 옛날 콜백 시그니처(파라미터가 이미
   `List<ProductDetails>` 그 자체)가 적용된 게 원인.

2. **감독 질문 "구글스토어 최신 정보를 기준으로 만들어진 앱이 맞지?"에
   대응해 실제로 웹 검색으로 재확인** -- 1번을 그냥 옛날 API 문법으로
   되돌려 고치는 대신, 애초에 의존성 버전 자체가 최신 정책 기준에
   못 미쳤던 게 진짜 원인임을 확인:
   - **Google Play Billing Library**: 2026년 8월 31일부터(연장 시
     11월 1일까지) 신규 앱/업데이트 전부 Billing Library **8 이상
     필수**로 정책이 바뀜(현재 최신 9.x). 원래 쓴 7.1.1은 이미 정책
     미달 -- **8.3.0**(현재 최신 8.x)으로 올림. 다행히
     `enablePendingPurchases(PendingPurchasesParams...)` 호출은 v8이
     요구하는 명시적 형태로 이미 맞게 짜여 있었고(구버전의 인자 없는
     `enablePendingPurchases()`는 v8에서 아예 제거됨), 실제 코드
     변경은 `queryProductDetailsAsync()` 콜백 부분(원래 짰던
     `.productDetailsList` 접근이 v8 기준으로는 오히려 맞는 코드였음)
     하나뿐 -- 즉 1번 CI 에러는 "코드가 최신 API를 잘못 씀"이 아니라
     "의존성 버전 선언이 최신 API를 못 따라감"이 진짜 원인.
   - **AdMob(Google Mobile Ads SDK)**: 원래 쓴 `play-services-ads:23.6.0`
     보다 최신인 **25.0.0**(2026년 2월)으로 올림. 다만 구글이 2026년
     7월부터 신규 통합에는 별도의 "GMA Next-Gen SDK"를 공식
     권장하기 시작했음을 확인 -- 기존("legacy") SDK는 2027년 6월
     지원 종료 예고, 2028년 6월 완전 종료(sunset)로 아직 시간
     여유가 충분하고, 발표된 지 2개월 남짓밖에 안 된 Next-Gen SDK로
     첫 광고 통합을 바로 가는 것보다 검증된 legacy 라인의 최신
     버전을 쓰는 게 지금 시점엔 더 안전하다고 판단해 legacy를
     유지 -- `docs/OPEN_ISSUES_AND_NEXT.md`에 2027년 지원 종료 전
     Next-Gen SDK 이전을 검토할 항목으로 별도 기록.
   - `targetSdk 36`(안드로이드 16)은 2026년 8월 31일부터 신규
     앱/업데이트에 요구되는 최소 기준과 이미 일치 -- 별도 조치 불필요.

두 수정 다 버전 번호는 그대로 0.65.0 유지(원래 push가 CI를 아직 한 번도
통과하지 못한 상태에서의 연속 수정이라 새 버전 대신 같은 버전 안에서
반복 수정). 감독이 스스로 확인 요청을 하지 않았다면 라이브러리 버전이
정책 기준에 못 미친 채로 나갈 뻔했던 사례 -- 이후 서드파티 SDK를
추가할 일이 있으면 매번 "지금 시점 최신/필수 버전이 맞는지"를
먼저 검색해서 확인하는 습관을 들일 것.

## v0.66 — 사건 카드 설명을 실제 앱 이름이 들어간 서술형으로 개선 (감독 지시)
감독 피드백: "그 사건 카드들 설명이 너무 불친절한거같아 무슨앱을
들어갔는지 어떤일이일어나서 이걸얻었는지 자세히 알려줬음 좋겠음".

기존 `detail(i)`는 "5회의 짧은 실행이 발견됨"처럼 숫자만 있고 어떤
앱인지는 전혀 말하지 않았음 -- `card()`의 메타 스트립에 `i.primaryPackage`
필(앱 이름 pill)이 이미 따로 있긴 했지만, 설명 문장 자체와는 분리돼
있어서 "무슨 일이 일어났는지"를 한 문장으로 읽을 수 없었음.

**1. 앱 이름이 이미 있던 7개 사건 타입** (QUICK_EXIT/REENTRY/
ESCAPE_FAILED/REGULAR/HUNDRED_VISITS/FIRST_CONTACT/RETURN_TO_START --
전부 `IncidentDetector.kt`가 이미 `primaryPackage`로 특정 앱 하나를
채워서 내려주고 있었음): `detail(i)`를 실제 문장으로 재작성 --
예) "5초컷" → "'카카오톡' 앱을 7번이나 짧게 열었다가 바로 닫았어요".
한국어 조사(을/를) 문제는 앱 이름이 아니라 고정 단어 "앱"에 붙게
문장을 짜서 회피(예: "'{앱}' 앱을 ~" -- 조사는 항상 "앱"에 붙음,
실제 세계 아무 앱 이름에나 안전하게 적용됨).

**2. 앱 이름이 아예 없던 6개 타입** (PATROL/APP_WANDERING/
NIGHT_PATROL/DIGITAL_LOST/DAWN_SURVIVOR/HIDDEN_NIGHT_ACTIVITY --
"여러 앱을 오간" 세션 단위 사건이라 `primaryPackage`가 원래
`null`이었음): `core`(Kotlin) 쪽에 새 필드 `DetectedIncident.topPackage`
를 추가 -- 그 사건이 벌어진 세션/구간 안에서 실제로 가장 많이 방문한
앱 하나를 뽑아서(`mostVisitedPackage()`) 설명 문장에만 씀. **중요**:
`resolve()`의 하루-당-사건-개수 중복제거는 여전히 `primaryPackage`
(변경 안 함) 기준이라 이 필드는 그날 카드가 몇 개 뜨는지, 등급 배분이
어떻게 되는지에 전혀 영향을 안 줌 -- 순수하게 설명 텍스트만 좋아짐.
예) "심야 순찰" → "심야에 '카카오톡' 앱 등 8개 앱을 오가며 35분 동안
깨어있었어요".

**3. HIDDEN_LOOP** (정확히 두 앱이 번갈아 나오는 사건인데 지금까지
"두 앱 사이 전환 8회"처럼 어느 두 앱인지 전혀 안 알려줬던, 가장
눈에 띄는 정보 누락 사례): 새 필드 `secondaryPackage` 추가, 감지
시점에 `primaryPackage`=첫 번째 앱, `secondaryPackage`=두 번째 앱으로
채움. 예) "무한루프" → "'인스타그램' 앱과 '유튜브' 앱 사이를 8번이나
오갔어요". (`primaryPackage`가 `null`에서 실제 앱 이름으로 바뀌는 게
`resolve()`의 그룹핑 키에 영향은 주지만, HIDDEN 등급은 하루 최대
1장으로 이미 캡이 걸려 있어서 -- v0.61 참고 -- 최종적으로 뜨는 카드
개수에는 아무 변화 없음을 별도 JVM 검증 스크립트로 확인.)

두 신규 필드(`topPackage`/`secondaryPackage`) 모두 표시 전용, 기본값
`null`이라 기존 저장된 백업/기록 형식과도 호환. `NativeBridge.kt`의
`incidentToJson()`에 두 필드 JSON 직렬화 추가.

앱 이름/사건 데이터가 아예 없는 예외 상황(예: 방문 목록이 비어
`mostVisitedPackage()`가 `null`을 반환하는 극단적인 경우)을 대비해
14개 타입 전부 "이름 없이도 뜻이 통하는" 기존 문구로 폴백하도록
`detail(i)`를 작성 -- 즉 이번 변경은 순수 추가(additive)이지 예외
상황을 깨는 변경이 아님.

버전 66/0.66.0. 검증: (a) `core` 모듈은 JVM 전용 하네스(기존
DetectorSmoke/DetectorRegression 재실행 -- 둘 다 그대로 통과, 필드
추가가 기존 로직/테스트에 영향 없음 확인)에 더해, PATROL이 실제로
가장 많이 방문한 앱을 `topPackage`로 뽑는지, HIDDEN_LOOP이 두 앱
이름을 정확히 채우는지 확인하는 새 검증 스크립트(`VerifyTopPkg.kt`)
작성해서 통과 확인. (b) JS 쪽은 Playwright로 14개 타입 전부(+ 이름이
없는 2가지 폴백 케이스) `detail()` 출력이 비어있지 않고 앱 이름이
들어가는 것 확인, 홈 탭 피처드 카드/사건 상세 페이지 스크린샷으로
실제 렌더링 확인(피처드 카드의 `.detail`은 여러 줄로 자연스럽게
줄바꿈, 상세 페이지의 한 줄짜리 `.detail-sub`도 안 깨지고 표시됨),
기록 리스트(`.case-row-text span`)처럼 원래도 한 줄로 말줄임(ellipsis)
처리되는 자리는 긴 문장이 "..."로 잘리지만 앱 이름이 문장 맨 앞
가까이 오도록 짜서 잘려도 어떤 앱인지는 보이게 함 -- 이건 UI
구조상 원래도 있던 한 줄 제한이라 이번에 새로 생긴 문제는 아님. CSS
룰 개수 재확인(213개, 변동 없음), 기존 회귀 스위트(뒤로가기/온보딩/
리빌/카드 3종/드래그/백업 스키마/메트릭 라벨) 전부 재확인, 콘솔
에러 0건.

## v0.67 — 앱 용량 대폭 축소: 사용하지 않는 이미지 삭제 + PNG를 WebP로 전환 (감독 지시)
감독 피드백: "슬슬 내부테스트를 abb로 변환해서 해볼까? 앱이 너무
용량이 큰데 어떻게 안돼나?" (내부 테스트를 위해 AAB 빌드도 검토하고,
앱 용량이 너무 큰 것도 어떻게 좀 해줄 수 있는지).

`app/src/main/assets/visual/` 폴더(당시 43MB, 앱 전체 용량의 사실상
전부)를 전수 조사 -- 두 가지 원인 발견:

**1. 완전히 사용되지 않는 이미지 파일 (5.7MB, 코드 변경 없이 그냥 삭제)**:
`index.html`/모든 Kotlin 파일을 대상으로 모든 이미지 폴더의 참조
여부를 하나하나 대조(템플릿 문자열로 동적 조합되는 경로는 별도로
직접 확인 -- 예: `incidents/card_ready/*_normal.webp` 같은 등급별
변형은 실제로 `incidentArt()`가 런타임에 조합해서 쓰고 있어서 살려둠).
확인 결과 완전히 죽은 파일들:
- `visual/badges/*` (6개, v0.23에서 이미 CSS 배지로 대체하고 안 지운
  옛날 배지 이미지)
- `visual/cards/frames/*` (6개) -- 코드 주석에 "Deliberately NOT
  using cards/frames/*.png"라고 명시까지 돼 있던 파일
- `visual/app-icon/adaptive/*`, `app_icon_magnifier.png` -- 실제
  런처 아이콘은 `res/mipmap-*/`에 별도로 있고, 이 파일들은 그
  소스로 쓰였을 원본이 실수로 assets에도 같이 들어간 것으로 보임
- `visual/ui/icons/labeled/*`(한/일 19개) -- 코드 주석에 "Uses the
  unlabeled icon set"이라고 이미 적혀 있던, 안 쓰는 라벨형 아이콘 세트
- `visual/ui/icons/unlabeled/icon_close.png`, `icon_filter.png` --
  닫기 버튼은 텍스트("닫기") 버튼이라 아이콘이 필요 없었고, 필터
  기능 자체가 앱에 없음
- `visual/props/*` 전체(17개), `visual/character/expressions/*`
  전체(10개), `visual/character/basic/*`의 3개(default/phone/
  read_file)를 제외한 나머지 10개 -- 어디에서도 참조되지 않는
  캐릭터 소품/표정 시트
- `visual/brand/logo_paw.png`, `visual/backgrounds/bg_pattern_beige.png`

**2. 실제 쓰이는 이미지가 전부 무손실 PNG였던 것 (27.5MB -> 1.7MB,
WebP로 전환)**: 공유카드 배경(`backgrounds/share/`, 1080x1080/
1080x1920, 14개 파일이 1~2MB씩 -- 19MB), 온보딩 일러스트(4개,
6.2MB), 상태 이미지(잠금/빈 상태, 1MB), 실내/야외 배경 3종,
캐릭터 3종, 등급 심볼 6종, 로고 2종, 헤더 아바타 1종까지 전부
PNG였음. 전부 부드러운 그라데이션/일러스트 계열이라 무손실일
필요가 없는데도 무손실 포맷을 쓰고 있었던 것 -- Python
Pillow로 quality=90 WebP 변환 테스트 결과 파일당 90~98% 용량
감소(예: 전설 등급 공유배경 1.2MB -> 54KB)를 확인했고, 원본과
실제로 나란히 놓고 비교(배경 텍스처, 온보딩 캐릭터 라인아트를
3~4배 확대까지 해서 확인)해도 육안으로 차이를 못 느낄 정도라
전부 quality=90으로 일괄 전환. `assets/` 안의 WebP는 v0.32/v0.53
때부터 이미 다른 자산(카드 프레임/메달리온, 사건 일러스트)에
써오던 포맷이라 안드로이드 `BitmapFactory`/WebView 양쪽 다 새
디코딩 코드가 필요 없음 -- `ShareCardRenderer.kt`(공유카드를
실제로 렌더링하는 네이티브 코드)의 해당 확장자 문자열들과
`index.html`의 경로 참조(하드코딩된 것과 템플릿 리터럴로 조합되는
것 모두)를 전부 `.png` -> `.webp`로 맞춰서 갱신.

결과: `visual/` 폴더가 43MB -> 11MB(약 74% 감소). 남은 11MB의
대부분은 사건 일러스트(`incidents/`, 7MB, 이미 v0.32부터 WebP)와
카드 프레임/메달리온(`cards/`, 1.5MB, 이미 v0.53부터 WebP)이라 더
줄일 여지는 크지 않음.

검증: (a) Playwright로 홈/기록/보관함/설정 4개 탭, 5개 등급의 상세
페이지, 온보딩 2단계 x 한/일 전체를 순회하면서 모든 `<img>`와 CSS
`background-image`가 실제로 로드되는지(깨진 이미지 0건) 확인,
기존 회귀 스위트(뒤로가기/온보딩 체이닝/리빌/카드 3종/드래그/백업
스키마/메트릭 라벨/광고 배너 가시성) 전부 재확인 -- 콘솔 에러 0건,
CSS 룰 개수 불변(213개). 스크린샷으로 홈/온보딩/기록/보관함 화면
직접 육안 확인(원본과 구분 안 됨). (b) `ShareCardRenderer.kt`의
네이티브 공유카드 렌더링 자체는 이 샌드박스에서 실행할 수 없어
코드 리뷰로만 확인 -- 다만 같은 `assetBitmap()` 헬퍼가 `frame_bg`/
`medallions`/사건 일러스트의 WebP를 v0.32/v0.53부터 이미 문제없이
읽어 왔으므로 새 디코딩 경로가 아님. 그래도 실제 공유 이미지
내보내기 결과는 다음 실기기 확인 때 한 번 더 봐야 함(다른
Kotlin/네이티브 전용 변경들과 같은 이유).

**AAB(내부 테스트) 관련**: 이 저장소에는 서명된 릴리즈 AAB를 만드는
`build-opened-again-release.yml` 워크플로가 이미 있음(`gradle
:app:bundleRelease`, `workflow_dispatch`로 수동 실행) -- 다만
`ANDROID_KEYSTORE_B64`/`ANDROID_STORE_PASSWORD`/`ANDROID_KEY_ALIAS`/
`ANDROID_KEY_PASSWORD` 4개 GitHub Actions 시크릿이 설정돼 있어야
실제로 돌아감. 용량 축소가 반영된 이번 버전으로 실행해서 실제로
동작하는지 확인 예정.

버전 67/0.67.0.

## v0.68 — 오늘의 사건 리빌 카드 애니메이션 미동작 (실기기, 원인 후보 수정)
감독 피드백(실기기): "앱 키고 오늘의 사건 나올때 그 카드는 안
움직이던데 왜 그런거야?" -- v0.60에서 만든 "카드가 휘리릭 돌아가면서"
리빌 연출(`revealScreen()`의 `.tcg-card.reveal-anim`,
`@keyframes revealCardIn`: 작고 뒤집힌 상태 -> 커지면서 정면으로)이
실기기에서 안 움직이고 카드가 정지해 있었다는 리포트.

Playwright로 `.tcg-card`의 computed transform 값을 리빌이 뜬 직후부터
80ms 간격으로 찍어봤더니, 이 샌드박스의 헤드리스 크로미움에서는
애니메이션 자체가 매 프레임 정상적으로 진행됨(회전+축소된
`matrix3d(...)` 값에서 `matrix(1,0,0,1,0,0)`(정면/원래 크기)까지
부드럽게 보간) -- 즉 keyframe 정의나 클래스 부착 로직 자체가
망가진 건 아님.

다만 코드에서 실제로 있을 법한 원인 하나는 찾음: `.tcg-card` 기본
규칙에 `transition:transform .5s`가 걸려 있는데(드래그로 카드를
기울이는 v0.54 기능이 이 transition으로 손을 뗐을 때 자연스럽게
평평해지도록 함), `.reveal-anim`이 추가하는 `animation:revealCardIn`도
같은 `transform` 속성을 건드림 -- 정확히 이 클래스의 충돌 때문에
이미 `.tcg-card.tilting{transition:none}`으로 한 번 우회해놓은
전례가 있는 문제 유형인데, `.reveal-anim`에는 그 우회가 빠져 있었음.
스펙상으로는 animation이 transition보다 우선해야 하고 이 샌드박스의
크로미움에서는 실제로 문제없이 재현됐지만, 실기기의 특정 WebView
빌드에서 이 조합을 다르게 처리해 애니메이션이 얼려 보일 가능성은
남아있어 `.reveal-anim`에도 `transition:none`을 추가(기존 `.tilting`
패턴과 동일). 위험 없는 방어적 수정 -- 이 샌드박스에서는 적용 전후
차이가 없었으므로(둘 다 정상 재생), 이게 실기기 증상의 진짜 원인인지는
다음 실기기 확인에서 재확인 필요.

버전 68/0.68.0. 검증: Playwright로 애니메이션 진행 중 여러 시점의
computed transform을 샘플링해서 수정 전/후 모두 매끄럽게 재생됨을
확인(고정/멈춤 없음), CSS 룰 개수 재확인(213개, 변동 없음), 기존
회귀 스위트(뒤로가기/온보딩/리빌/카드 3종/드래그/백업 스키마/메트릭
라벨) 전부 재확인, 콘솔 에러 0건. 실기기에서 정말 이 원인이었는지는
다음 확인 때 봐야 함 -- 만약 이 수정 후에도 그대로라면 실제
원인은 다른 곳(예: 안드로이드 시스템의 "애니메이션 제거" 접근성
설정이 이 WebView 빌드에서 실제로 CSS 애니메이션까지 억제하는
경우 등)일 수 있어 director가 리빌 화면을 볼 때 정확히 어떻게
보였는지(카드가 처음부터 완성된 크기로 바로 나타났는지, 뒤집힌
채로 멈춰 있었는지 등) 추가로 확인이 필요.

## v0.69 — 종료 확인 모달의 광고를 전면광고에서 배너로 정정 (감독 지시)
감독 피드백: "광고 제거에 관해서 얘기하고싶은데 스마트폰 물리버튼이랑
겹치는것과 종료할때 광고 띄어달라는게 아니라 종료 메시지 모달에 탭
광고를 놔두면 좋겠다는 뜻이였음". v0.65에서 "뒤로가기 종료 확인
화면에도 광고를 넣으면 좋겠다"는 요청을 "종료" 버튼을 누르는 순간
전면(interstitial) 광고를 띄우는 것으로 구현했는데, 실제로는 그런
뜻이 아니었음 -- (1) 물리 뒤로가기 버튼으로 뜨는 전면광고가 폰의
물리 버튼/제스처 영역과 시각적으로 겹치는 문제가 있었고, (2)애초에
원했던 건 "종료할 때 광고가 뜨는 것"이 아니라 "종료 확인 모달
자체에 배너 광고가 얹혀 있는 것" — 기록/보관함 탭처럼 항상 떠 있는
배너를 이 모달에도 확장해달라는 뜻이었음.

**수정 내용**:
- `NativeBridge.exitApp()`이 전면광고를 거치지 않고 바로
  `activity.finish()`하도록 원복.
- `AdManager.kt`에서 인터스티셜 관련 코드(로드/표시, 관련 import)를
  전량 제거 -- 이 변경 후 호출하는 곳이 아예 없어지는 죽은 코드라
  남겨두지 않고 완전히 삭제. 초기화 시 매번 인터스티셜을 미리
  로드하려고 네트워크 요청을 하나 더 날리던 것도 같이 없어짐.
- `index.html`: `state.exitConfirmOpen` 플래그 신규 추가.
  `openExitConfirm()`이 이 플래그를 켜고, `closeOverlay()`가 끄도록
  하고, `syncBannerVisibility()`의 배너 노출 조건에 `state.tab`이
  기록/보관함일 때와 동일하게 OR로 추가 -- 이제 종료 확인 모달이
  열려 있는 동안은 (어느 탭에서 열렸든) 항상 기존 배너가 그 아래에
  표시됨. `openExitConfirm()`/`closeOverlay()`는 둘 다 `render()`의
  일반 파이프라인을 거치지 않고 `#overlay`를 직접 조작하는 함수라
  (다른 시트 열기 함수들과 동일한 패턴), `syncBannerVisibility()`를
  두 곳에서 명시적으로 다시 호출해줘야 했음.

버전 69/0.69.0. 검증: Playwright로 (a) 홈 탭에서 종료 확인 모달을
열면 배너가 켜지고, 취소로 닫으면 다시 꺼지는 것, (b) 기록 탭에서
열어도 동일하게 배너가 유지되는 것, (c) "종료" 확정 버튼이
`N.exitApp()`만 호출하고 인터스티셜 관련 훅은 전혀 안 타는 것을
확인. 기존 회귀 스위트(뒤로가기/온보딩/리빌/카드 3종/드래그/백업
스키마/메트릭 라벨/광고 배너) 전부 재확인, CSS 룰 개수 불변(213개),
콘솔 에러 0건. Kotlin 쪽(`AdManager`/`NativeBridge`)은 중괄호/괄호
균형 확인 + 코드 리뷰로 검토, 최종 컴파일은 CI로 확인.

## v0.70 — 저장구조를 Room DB로 전면 교체 (감독 지시, "큰 범위로 가자")
"다른거 부터 해결좀 하자 뭐 만들어야되지?"라는 질문에 코스메틱
보너스/저장구조 업그레이드/스토어 문구 정리/HIDDEN 발견 전후
상태 전환 네 가지를 제시했고, 감독이 "저장구조는 업그레이드하고
코스메틱 보너스는 나중에"로 저장구조 업그레이드를 선택. "서버를
팔 필요는 없는 거라는거네?"(100% 기기 내부, 서버 불필요 맞음)와
"왜 큰 범위로 가는지"(작게 가면 발견 여부만 옮기고 하루 기록은
그대로 남아 두 저장소로 쪼개진 어중간한 상태가 되고, 앞으로
날짜 범위 조회/통계 화면을 만들 때 Room 쪽 쿼리 능력을 못 쓰게
되며, 아직 정식 출시 전이라 지금이 데이터 마이그레이션 리스크
없이 저장 구조를 바꿀 수 있는 마지막 타이밍이라는 설명)를 확인한
뒤 "큰 범위로 가자"로 최종 확정 — 발견 여부(`discoveries`)와
하루 요약 기록(`state.history.days`) 둘 다 Room으로 옮기는
전면 교체.

기존에는 두 군데에 따로 저장되고 있었음: (1) 발견 여부는
`DiscoveryRepository`가 SharedPreferences `Set<String>`에
"TYPE|RARITY" 문자열로, (2) 하루 기록은 `index.html`의
`state.history`가 WebView `localStorage`에만(네이티브
백업파일로 미러링만 됨) 저장. 둘 다 지우고 `HistoryRepository`
하나로 통합 — Room 테이블 `day_history`(날짜별 사용량/오픈수/
사건수 요약, `DayHistoryEntity.kt`)와 `discovery`(타입+등급,
`DiscoveryEntity.kt`) 신규 작성, `HistoryDao.kt`가 두 테이블의
쿼리를 전부 담당. JS 브릿지 호출은 이 코드베이스에서 이미
메인 스레드 밖에서 도는 것으로 확인돼 있어(`@JavascriptInterface`
메서드들이 UI를 건드리는 부분만 선택적으로
`activity.runOnUiThread{}`로 감싸는 기존 패턴 자체가 그 증거)
Room DAO는 코루틴/Flow 없이 평범한 블로킹 호출로 작성. 어노테이션
프로세서는 KSP 대신 kapt 선택 — 이 프로젝트에 이미 고정돼 있는
Kotlin Gradle 플러그인 버전(2.1.21)과 같은 그룹에 번들로
딸려오는 쪽이라 별도로 KSP-Kotlin 버전 궁합을 인터넷 없이
찾아야 하는 수고를 피할 수 있음.

`NativeBridge.kt`: 생성자의 `discovery` 파라미터를 `history`로
교체, `analyzeToday()`가 오늘 판정 결과를 `history.recordDay()`로
바로 Room에 적재하도록 변경, 신규 `getHistory()`/
`getRevealShownDate()`/`setRevealShownDate()` 3개
`@JavascriptInterface` 메서드 추가. `getHistory()`가 반환하는
JSON은 기존 `state.history` 객체와 완전히 같은 모양
(`{"days":{...},"discoveries":{...}}`)으로 맞춰서 `index.html`의
`weekRecap()`/보관함 화면 소비 코드는 손댈 필요가 없었음. 날짜
키는 UTC 기준 "YYYY-MM-DD"로 통일 — `index.html`의 `todayKey()`가
`toISOString()`(UTC) 기반인 것과 맞추기 위해 신규
`utcDateKey()`(`Instant.now().toString()`의 앞 10글자) 헬퍼를
추가. 기존에 리빌/백업 복원력을 위해 쓰던
`saveBackupJson()`/`loadBackupJson()`과 그 백업 파일은 완전히
삭제 — 이제 Room 자체가 신뢰 가능한 저장소라 별도 JSON 미러가
필요 없음. `resetAllData()`는 `history.reset()`(두 테이블 모두
비움) + 리빌 표시 날짜 플래그 삭제로 재작성.

`index.html`: `save()`/`restore()`를 설정값만 다루도록 축소
(`history` 필드를 더 이상 로컬스토리지에 쓰지도 읽지도 않음).
기존 `persistSnapshot()`을 없애고, 네이티브 브릿지가 있을 때는
`loadHistoryFromNative()`로 `N.getHistory()`를 그대로 캐시에
반영하고, 브릿지가 없는 미리보기 모드에서만
`persistSnapshotForPreview()`로 예전처럼 메모리에만 쌓는 방식으로
분기. `refresh()`가 매번 `loadHistoryFromNative()`를 호출해
캐시를 최신 상태로 유지하므로 `state.history`는 이제 Room의
읽기 전용 캐시일 뿐, 독립적으로 영속화되는 두 번째 저장소가
아님 — 예전에 있었던 두 저장소 간 드리프트 위험이 구조적으로
사라짐. `dismissReveal()`은 `N.setRevealShownDate()`도 함께
호출. `exportBackupData()`는 코드 변경 없음 — `state.history`
캐시가 매 `refresh()`마다 최신으로 유지되니 내보내기 시점에
추가 네이티브 호출이 필요 없었음.

기존 앱 미출시 상태(정식 출시 전)라는 점을 확인하고, 기존
테스터의 v0.70 이전 localStorage/백업파일 데이터를 Room으로
옮기는 마이그레이션 코드는 만들지 않기로 결정 — 곧 사라질
데이터 형식을 위한 일회성 이관 코드를 짜는 비용이 이득보다
크다고 판단.

이번 작업 중 관련 없는 버그 하나를 우연히 발견해 같이 고침:
설정 화면 "광고 제거" 항목의 미구매 상태 안내 문구가 여전히
"배너·전면 광고 제거"라고 돼 있었음 — v0.69에서 전면광고 자체를
완전히 없앴는데 그 문구만 안 고쳐진 채 남아 있었던 것. "배너
광고 제거"로 정정.

버전 70/0.70.0. 검증: (1) 신규 Playwright 테스트로
`N.getHistory()`/`getRevealShownDate()`/`setRevealShownDate()`/
`resetAllData()`/`analyzeToday()`를 스텁으로 재현한 전체 네이티브
브릿지 계약을 시뮬레이션 — 이전 하루 기록/발견 목록이 네이티브에서
로드됨, `analyzeToday()` 호출 후 재조회로 오늘 기록이 캐시에
반영됨, 기록 탭 "최근 7일" 요약과 보관함 진행도가 렌더링됨,
`dismissReveal()`/`resetAllData()`가 각각 올바른 네이티브 메서드를
호출함, 내보내기 페이로드가 `{settings, history}` 모양을 유지함 —
전부 통과. (2) 기존 회귀 스위트 전체(뒤로가기/메트릭 라벨/온보딩
체인/리빌/카드 3종/드래그/백업 스키마/광고 배너/CSS 룰 개수)
재실행 — 전부 통과, 콘솔 에러 0건, CSS 룰 개수 불변(213개).
(3) Kotlin 쪽은 주석을 제외하고 중괄호/괄호 균형을 다시 세는
개선된 스크립트로 신규/수정 파일 전체 확인(첫 번째 단순 버전이
주석 안의 JSON 예시/괄호 때문에 오탐 2건을 냈던 것을 원인
분석 후 재확인) + 직접 코드 리뷰로 검토했지만, kapt로 Room
어노테이션 프로세서를 돌리는 것은 이 프로젝트에서 처음이라
로컬에서 전혀 컴파일해볼 수 없었던 새로운 위험 영역 — 실제
컴파일 성공 여부는 CI(`build-opened-again-gradle.yml`)로만
확인 가능.

## v0.71 — 카드 드래그 렉/멈춤 수정 (실기기 리포트, 감독 지시 "절충안으로 가자")
감독 피드백(실기기): "카드움직일때 렉걸려서 가끔 안움직일때가
있는데 그건 왜그럴까?" 코드를 뜯어본 결과 원인은 `createCardHolo()`
(사건 상세 페이지에서 카드를 드래그하면 기울어지는 홀로그램
반짝임 효과)가 **매 프레임(초당 60번) 캔버스 전체를 처음부터
다시 그리고 있었던 것** — 그라디언트 2회 생성·전체 채우기,
레이어 합성 3회, 그리고 화면 크기에 비례해 최대 수천 개까지
늘어나는 반짝이(flake) 개별 위치·밝기 계산까지 전부 매 프레임
반복. 캔버스 해상도도 실제 폰의 `devicePixelRatio`(보통 2.5~3배)를
그대로 반영해서, 실기기 기준 카드 한 장에 flake 약 2,400~4,500개를
초당 60번 재계산하는 구조였음. 이 샌드박스(헤드리스 크로미움)는
발열/스로틀링 같은 실기기 부하 변수가 없어서 직접 재현은 못 했지만,
같은 알고리즘을 그대로 가져온 별도 벤치마크 페이지로 측정한 결과
평범한 데스크톱 브라우저에서도 프레임당 10ms 안팎(16.6ms 예산의
60%대)이 나와, 실기기의 더 느린 CPU나 발열 스로틀링이 끼면 예산을
넘기고도 남는다는 걸 확인 — "가끔"이라는 표현과 정확히 들어맞는
디바이스 부하 의존적 증상.

원인을 설명하면서 감독이 "포켓몬 TCG 포켓을 다시 참고해달라 — 거긴
그런 렉이 없다"고 요청. 실제 게임의 홀로그램 효과는 대개 반짝이
패턴을 고정 텍스처로 한 번만 만들어두고 셰이더로 그 텍스처를
이동/회전만 시키는 방식(GPU 병렬 처리라 사실상 공짜)이라는 점을
설명하고, 같은 원리를 적용한 완전 경량화 버전(고정 텍스처 +
`transform`만 이동)을 별도 Playwright 데모 페이지로 만들어
실시간 프레임 비용/버벅임 비율을 눈으로 비교할 수 있게 제공.
감독이 직접 드래그해보고 "지금 방식이 더 예쁜데 살짝 과하고,
안 만졌는데도 빛이 도는 느낌은 별로다"라는 피드백을 줌 — 시각적
완성도는 지금 방식을 선호하되 (1) 연산 비용은 줄이고 (2) 드래그하지
않을 때 자동으로 빛이 도는 연출(오토 스윕)은 없앴으면 좋겠다는
뜻으로 파악. 데모 페이지에 원본과 동일한 반짝임 알고리즘을 쓰면서
예산만 줄인 "절충안"을 세 번째 옵션으로 추가해서 다시 비교 제공
(드래그 중 평균 비용: 지금 방식 10.6ms → 절충안 2.4ms, 저사양
10배 시뮬레이션 시 지금 방식 101.8ms/버벅임 100% → 절충안
23.2ms/버벅임 50%). 감독이 "절충안으로 가자"로 최종 확정.

**실제 앱에 반영한 3가지 조치** (모두 `createCardHolo()`/`mountHolo()`,
알고리즘 자체는 그대로 유지):
1. **해상도 캡** — 캔버스 해상도를 실제 `devicePixelRatio`(2.5~3배)
   그대로 쓰지 않고 최대 2배로 제한. 픽셀 수가 최대 약 44%까지
   줄어들어 캔버스 작업(clear/그라디언트/합성) 비용이 그만큼 감소.
   반짝이 효과는 원래 선명한 디테일이 없는 층이라 화질 손실은
   체감상 없음.
2. **반짝이 밀도 축소** — flake 개수 공식을 `W*H/380`에서
   `W*H/650`으로 낮춰 면적당 개수를 약 절반으로.
3. **드래그할 때만 다시 그리고, 2프레임에 한 번만** — 기존에는
   드래그 여부와 무관하게 항상 `requestAnimationFrame` 루프가 돌면서
   안 만지고 있을 때도 자동으로 빛이 도는(오토 스윕) 연출을 계속
   렌더링하고 있었음. 이제는 드래그가 시작될 때만 렌더 루프를
   켜고, 드래그가 끝나면 즉시 끄면서 중립 포즈로 한 번만 다시
   그려서 정지 상태로 둠(`effect.render(0,0,0)`) — 감독이 지적한
   "안 만졌는데도 빛이 도는 느낌"이 완전히 사라지고, 카드가 화면에
   떠 있는 시간 대부분(드래그하지 않는 시간)의 비용이 사실상
   0이 됨. 드래그 중에도 매 프레임이 아니라 2프레임에 한 번만
   다시 그리도록 해서 남은 비용을 절반 더 줄임 — 손가락으로
   기울이는 정도의 상호작용은 30fps로도 충분히 부드럽게 느껴짐.

버전 71/0.71.0. 검증: (1) 실제 프로덕션 코드를 대상으로 한
Playwright 테스트로 드래그하지 않는 30프레임 동안 홀로그램 렌더
루프(`holoRaf`)가 단 한 번도 켜지지 않는 것(자동 스윕 완전 제거
확인), 드래그를 시작하면 루프가 켜지고 드래그가 끝나면 즉시
꺼지는 것을 확인. (2) 기존 회귀 스위트 전체(뒤로가기/메트릭
라벨/온보딩 체인/리빌/카드 3종/드래그·기울임 3종/백업 스키마)
재실행 — 전부 통과, 콘솔 에러 0건. (3) 별도 벤치마크 페이지로
같은 알고리즘의 드래그 중 평균 프레임 비용이 눈에 띄게 줄어드는
것을 측정 확인(위 수치 참고) — 다만 이 샌드박스는 실기기의
발열/스로틀링을 완벽히 재현하지는 못하므로, 실제로 "가끔 안
움직이는" 증상이 충분히 줄었는지는 다음 실기기 확인이 필요.

## v0.72 — 참여 유도 알림 (오늘의 카드 + 여러 사건 발생, 감독 지시)
감독 피드백: "1. 알림으로 오늘의 카드를 알려주기 2. 알림으로 여러
사건 발생한것을 알려주기 3. 유저가 앱을 열어보도록 유도하는
기능들이 추가되어야 됨 4. 아마 알림 아이콘도 필요하겟지..?"

기존 상태부터 점검: 이미 "일일 리마인더"라는 설정(v0.47/v0.51)이
있었지만 알림 내용이 항상 똑같은 뻔한 문구("오늘의 당신의 사건,
아직 확인 안 하셨죠?")였음 — 실제로 오늘 무슨 사건이 있었는지는
전혀 모른 채 그냥 시간 되면 울리는 알림이었던 것. 원인은 이
앱이 지금까지 일부러 "앱을 열었을 때만" 사용 기록을 분석하도록
설계돼 있었기 때문(코드 주석에도 "일부러 백그라운드 서비스
없음"이라고 명시돼 있었음) — 감독의 요청 1/2번을 구현하려면 이
앱 역사상 처음으로 백그라운드에서 스스로 분석하는 기능이
필요하다는 점을 먼저 설명하고, "1번(오늘의 카드)/2번(여러 사건)을
한 번에 다 구현" + "2번의 백그라운드 체크 주기는 3~4시간마다"로
감독의 결정을 받아 진행.

**신규 아키텍처**: `NativeBridge.analyzeToday()`가 하던 실제 분석
파이프라인(사용 이벤트 수집 → 세션 구성 → 사건 탐지 → Room
기록 → 리포트/요약 생성)을 새 `data/IncidentAnalyzer.kt`로 분리
— `Context`만 있으면 되는 순수 로직이라(액티비티 불필요) 포그라운드
(WebView가 호출)와 백그라운드(새 워커) 양쪽에서 완전히 같은 코드를
재사용, 둘이 따로 관리되다 어긋나는 일이 없음. `NativeBridge`는
이제 이 분석기를 호출하고 JS용 JSON만 조립.

이 앱 최초의 백그라운드 작업으로 `androidx.work:work-runtime-ktx`
도입(신규 `IncidentCheckScheduler.kt`가 4시간 주기
`PeriodicWorkRequest` 등록/해제, 배터리 부족 시 실행 안 하도록
`setRequiresBatteryNotLow` 제약 추가). 기존 "일일 리마인더" 알람은
계속 `AlarmManager`(재부팅 시 `BootReceiver`가 재등록) 그대로 두고
— 이건 정확히 하루 한 번이면 충분한 용도라 그대로가 더 단순함 —
새 주기적 배경 체크만 `WorkManager`로 만듦(주기적 CPU 작업을
Doze/절전 모드와 맞춰 올바르게 스케줄링해주는 것이 원래
WorkManager의 존재 이유). WorkManager는 자체 DB로 재부팅 후에도
스스로 복구되므로 `BootReceiver` 쪽은 손댈 필요 없었음. 별도
설정 UI를 새로 만드는 대신, 기존 "일일 리마인더" 토글 하나가
저녁 알림과 새 배경 체크를 함께 켜고 끄도록 연결(사용자 입장에서는
"이 앱 알림을 받을지 말지" 하나의 결정이라 토글을 두 개로
나누면 오히려 헷갈릴 것으로 판단) — 대신 리마인더 설정 시트의
설명 문구를 "이 시간에 오늘의 사건을 알려드리고, 하루 중 사건이
여러 건 쌓이면 따로도 알려드려요"로 갱신해서 무엇을 켜는 건지
투명하게 안내.

**신규 `IncidentCheckWorker.kt`**: 4시간마다 `IncidentAnalyzer`로
당일 전체를 다시 분석(사용권한 없거나 알림이 꺼져 있으면 그냥
종료, 재시도 대상 실패로 취급 안 함) — `detectDay()`가 매번
자정부터 지금까지 전체를 다시 스캔하는 기존 설계 덕분에 하루에
여러 번 호출해도 항상 최신 전체 그림이라 안전. 오늘 이미 알려준
사건 수보다 늘어났고 2건 이상이면 "오늘 벌써 N건의 사건이
발생했어요. 확인해보세요." 알림을 새로 띄움(SharedPreferences에
날짜+마지막 알림 개수 기록해서 같은 개수로는 중복 알림 안 함,
날짜 바뀌면 자동 리셋).

**"오늘의 카드" 알림**: 사건 이름을 자연어로 보여주려면 어느 앱
사건인지 이름표가 필요한데, 그 이름표(`names` 맵)는 지금까지
`index.html`의 JS에만 있었고 알림은 WebView가 꺼진 채로 울리므로
JS에 접근할 방법이 없음. `IncidentAnalyzer.analyzeToday()`가 매번
그날의 대표 사건(`report.representative`, 이미 점수/등급/길이
기준으로 가장 눈에 띄는 걸 고르도록 돼 있던 기존 로직)을
SharedPreferences에 (그날 날짜, 사건 타입, 등급) 형태로 남기고,
`DailyReminderReceiver`가 그 값을 읽어 "오늘의 사건: 무한루프
(HIDDEN 등급) — 확인해보세요!" 같은 실제 문구를 조립하도록 변경
(오늘 기록된 게 없으면 기존 일반 문구로 폴백). `index.html`의
`names` 맵을 그대로 옮긴 작은 한/일 번역 테이블을
`DailyReminderReceiver.kt`에 새로 둠 — WebView 없이 네이티브에서
울리는 알림이라 공유 소스가 없어 수동 복제, 새 사건 타입이
추가되면 두 곳 다 갱신해야 함.

**알림 아이콘**: 지금까지 `DailyReminderReceiver`가 런처
아이콘(다색 탐정 고양이 일러스트) 그대로를 상태바 아이콘으로
쓰고 있었음 — 안드로이드는 알림 아이콘을 무조건 단색 실루엣으로
강제 변환하기 때문에 복잡한 일러스트는 알아볼 수 없는 흰 덩어리로
보임(코드 주석에도 이미 "제대로 된 모노크롬 아이콘 없음"이라고
적혀 있던 상태). 새 자산을 따로 요청하는 대신 발바닥 무늬(패드
하나 + 발가락 4개, 전부 단순한 타원)로 직접 그린
`res/drawable/ic_notification.xml` 벡터 드로어블 추가 — 24dp
크기에서도 또렷하게 발바닥으로 읽힘(Playwright로 실제 크기
렌더링해서 눈으로 확인). `DailyReminderReceiver`/`IncidentCheckWorker`
둘 다 이 아이콘으로 교체. XML 주석 작성 중 이 프로젝트에서 이미
여러 번 있었던 것과 같은 실수(문장 안의 " -- "가 XML 주석을
조기 종료시키는 문제)를 또 만들 뻔했는데, 이번에도 `ET.parse()`
검증으로 즉시 잡아서 전부 "—"(em dash)로 교체.

버전 72/0.72.0. 검증: (1) 신규/수정 Kotlin 파일 전체(주석 제외
중괄호/괄호 균형) 확인. (2) `ic_notification.xml`을 `ET.parse()`로
XML 파싱 검증 + Playwright로 실제 SVG 렌더링해서 24×24 크기에서도
발바닥으로 읽히는지 육안 확인. (3) 기존 Playwright 회귀 스위트
전체(뒤로가기/메트릭 라벨/온보딩 체인/리빌/카드 3종/드래그
3종/백업 스키마) 재실행 — 전부 통과, 콘솔 에러 0건. (4) 리마인더
설정 시트를 열어 새 안내 문구가 정확히 렌더링되는지 확인. Kotlin
쪽(`IncidentAnalyzer`/`IncidentCheckWorker`/`IncidentCheckScheduler`/
`DailyReminderReceiver`/`NativeBridge`)은 이 프로젝트 최초의
`WorkManager` 사용이라 로컬 컴파일 검증이 안 되는 새 위험 영역 —
실제 컴파일 성공 여부는 CI(`build-opened-again-gradle.yml`)로만
확인 가능. `IncidentCheckWorker`가 실제로 백그라운드에서 몇 시간
간격으로 잘 발동하는지, "여러 사건 발생" 알림이 배터리 최적화가
공격적인 제조사(삼성/샤오미 등)에서도 안정적으로 오는지는 이
샌드박스에서 확인 불가 — 다음 실기기 확인 때 반드시 봐야 할
항목.

## v0.73 — 배너 광고가 물리 내비게이션 버튼과 겹치는 문제 수정 (실기기 리포트)
감독 피드백(실기기): "광고건은 내가 앱종료 정말종료하시겠습니까?
에 광고 넣어달라고 했고 기록보관함탭 광고가 스마트폰 물리버튼이랑
겹친다고 말하지않았니?" — v0.69에서 종료 확인 모달에 배너를
넣고 물리 버튼과 겹치는 문제(당시엔 전면광고 얘기)를 고쳤다고
생각했는데, 실기기에서 보니 여전히 해결이 안 됐다는 지적.

먼저 리빌 화면 카드가 손으로 안 움직인다는 별도 리포트("오늘의
사건 발견! 화면 카드 역시 안움직이는데")도 같이 들어와서 확인
— 이건 버그가 아니라 원래 설계대로였음: 홀로그램 반짝임+드래그
기울이기 효과는 EPIC/LEGENDARY/HIDDEN 등급 카드에만 붙어있고
(사건 상세 페이지도 동일), NORMAL/RARE 등급은 캔버스 자체가
없어 원래 정적. 감독이 "에픽이상만"으로 확답 — 현재 동작 유지,
수정 사항 없음.

광고 겹침 문제는 실제 원인 발견: `MainActivity.kt`가 안드로이드
15+(이 앱의 targetSdk)에서 `setDecorFitsSystemWindows(false)`로
엣지투엣지를 켜는데(v0.38), 배너 광고를 담는 네이티브
`bannerContainer`(WebView 밖에 있는 별도 안드로이드 View)에는
하단 시스템 바 inset을 피하는 처리가 전혀 없었음. `index.html`의
`.app` CSS는 `env(safe-area-inset-bottom)`으로 WebView **자기 자신의**
콘텐츠는 안전하게 처리하고 있었지만, 그건 WebView 내부 렌더링에만
적용되는 것이라 WebView 바깥의 네이티브 배너 뷰에는 아무 도움이
안 됐던 것. 그 결과 안드로이드 15+ 실기기(제스처 내비게이션 또는
3버튼 내비게이션)에서는 배너 광고가 하단 내비게이션 바/제스처
영역에 반쯤 가려지거나 완전히 그 뒤에 렌더링되고 있었음 — 이
배너는 기록/보관함 탭과 (v0.69부터) 종료 확인 모달 양쪽에서 다
쓰이는 같은 뷰라서, 감독이 지적한 두 가지 문제("종료 확인 모달의
광고"와 "기록/보관함 탭 광고가 물리 버튼과 겹침")가 사실 같은
근본 원인 하나였던 것으로 확인됨.

**수정**: `root`(WebView + bannerContainer를 담은 최상위
LinearLayout)에 `ViewCompat.setOnApplyWindowInsetsListener`를
달아서, 시스템 바(`WindowInsetsCompat.Type.systemBars()`)의 하단
inset만큼 `bannerContainer`에 하단 패딩을 줌 — 이제 배너가 내비게이션
바/제스처 영역 위쪽에 안전하게 뜸. 안드로이드 15 미만 기기에서는
시스템이 이미 내비게이션 바를 위한 공간을 앱 밖에 따로 확보해주므로
전달되는 inset이 0이라 이 코드가 그냥 아무 일도 안 함(무해). 리스너를
`bannerContainer` 자체가 아니라 `root`에 붙인 이유: `bannerContainer`는
시작 시 `View.GONE` 상태라 일부 안드로이드 버전에서 최초 inset
전달을 못 받을 수 있어서, 항상 보이는 `root`에서 받아 `bannerContainer`에
패딩만 적용하도록 함.

버전 73/0.73.0. 검증: (1) 신규/수정 Kotlin 파일 주석 제외 중괄호/괄호
균형 확인 — `MainActivity.kt`는 이전부터 있던 특정 문자열 이스케이프
패턴 때문에 이 프로젝트의 단순 괄호 카운팅 스크립트 자체가 원래도
불일치를 내는 파일이었음을 직전 커밋(v0.72, 이미 CI 통과)과 비교해서
확인 — 내가 추가한 코드 블록 자체는 육안 검토로 괄호가 맞음. (2)
기존 Playwright 회귀 스위트 핵심 항목(뒤로가기/리빌/카드 3종/백업
스키마) 재실행 — 이번 수정은 순수 네이티브 레이아웃 변경이라 JS
쪽 영향은 없지만 안전차 재확인, 전부 통과. (3) `WindowInsetsCompat`
API 자체는 실제 안드로이드 런타임에서만 진짜로 검증되는 부분이라
(이 샌드박스는 안드로이드 SDK/에뮬레이터 없음) 최종 확인은
CI 컴파일 통과 + 다음 실기기 확인 필요.

## v0.74 — 앱 아이콘 전면 교체 (감독 제공 최종 에셋)
감독이 "MONI_app_icon_final_pack.zip" 파일을 전달하며 "앱아이콘이야"로
새 앱 아이콘 적용 지시. 기존 아이콘(연한 하늘색 배경 + 심플한 고양이,
`art/ADAPTIVE_ICON_SPEC.md` v1)에서 탐정 컨셉을 훨씬 진하게 살린
새 디자인(짙은 인디고/퍼플 배경, 셜록 모자를 쓴 MONI가 폰과 돋보기를
들고 있고, 주변에 인터넷/메시지 아이콘과 연결선 장식)으로 전면 교체.

전달받은 팩(`art/icon_pack_2026-09-17/`에 원본 보관) 구성: 1024px
마스터 아이콘, "안전 플랫" 버전(OEM 마스크 크롭을 고려해 구도를
안쪽으로 당긴 버전), 배경 전용 그라디언트 레이어, Play 스토어
등록용 512px, 소형 가독성 미리보기, 원형/라운드/스쿼클 마스크
크롭 미리보기, 그리고 앱에 넣으면 안 되는 안전영역 가이드 이미지.
README에 이미 "이건 진짜 분리형 foreground/background XML이
아니라 안전영역 검토용/플랫 후보"라고 명시돼 있어서, 이 팩에는
투명 배경의 순수 캐릭터 컷아웃이 없다는 걸 확인 — 그래서
"안전 플랫" 이미지(캐릭터+배경이 이미 합쳐진 완전 불투명 이미지)를
`ic_launcher_foreground`로, 별도 그라디언트를 `ic_launcher_background`로
매핑. 포그라운드가 완전 불투명이라 평상시엔 배경 레이어를 완전히
덮어버리지만, 일부 런처가 아이콘 눌림/시차 애니메이션 중 아주
잠깐 배경만 보여주는 경우가 있어서 단색 대신 같은 톤의 그라디언트를
넣어둠. 레거시 `ic_launcher`/`ic_launcher_round`(API 26 미만 전용
폴백)는 1024px 마스터 아이콘에서 직접 리사이즈(round는 원형
알파 마스크 추가) — 이 앱은 `minSdk 29`라 이 두 파일은 실제
기기에서는 절대 안 보이지만(항상 어댑티브 아이콘 경로로 감),
툴체인 완결성을 위해 그대로 생성.

전 밀도(mdpi/hdpi/xhdpi/xxhdpi/xxxhdpi, 어댑티브 108~432px·레거시
48~192px) 전부 Pillow로 고품질 리샘플링해서 일괄 재생성 — 총 20개
PNG 파일 교체. `art/ADAPTIVE_ICON_SPEC.md`에 새 팩(v2)의 출처,
파일 매핑, "진짜 레이어드 아이콘이 아니다"라는 제약을 문서화하고
기존 v1 스펙은 "superseded"로 표시해 남겨둠. Play 스토어 등록용
512px 아이콘은 앱 리소스에는 안 들어가고 나중에 Play Console
스토어 등록 화면에 직접 업로드해야 하는 것이라 별도로 안내.

버전 74/0.74.0. 검증: 배경+포그라운드를 실제로 합성한 뒤 정사각형/
원형/둥근 사각형 세 가지 마스크를 전부 씌워서 렌더링 — 가장
빡빡하게 잘리는 원형 마스크에서도 돋보기/모자/귀 등 핵심 요소가
전혀 잘리지 않는 것을 육안으로 확인(팩 자체가 이미 이 안전영역을
고려해서 만들어졌다고 설명돼 있던 것과 일치). 레거시 아이콘도
동일하게 렌더링 확인. 전부 밀도의 파일 크기/모드(RGBA)/픽셀
크기가 기존 규격과 정확히 일치하는지 확인. 이건 리소스(PNG)만
바뀐 변경이라 Kotlin/JS 코드는 전혀 안 건드림 — 코드 쪽 회귀
위험은 없음, 실제 아이콘이 기기 런처에서 어떻게 보이는지는
다음 실기기 확인 때 봐야 함(특히 이 세션에서 검증한 원형 마스크
외에 삼성 원UI 등 실제 OEM 스킨의 자체 마스크 모양에서도 잘리는
곳 없는지).

## v0.75 — 광고 위 빈 여백 + 리빌 카드 드래그 완전 미동작 수정 (실기기 리포트, 스크린샷 3장)
감독이 실기기 스크린샷 3장과 함께 두 가지 리포트: "광고텝위에
여백이 너무많음 앱종료 모달에넣어달라고했는데 반영안됨" /
"오늘의사건 보여줄때 탭으로 움직여도 카드안움직임".

**① 광고 위 여백**: v0.73에서 배너 광고 컨테이너에 하단 시스템 바
inset만큼 패딩을 추가했는데, 실기기 스크린샷을 보니 WebView
콘텐츠(하단 탭바)와 광고 사이에 앱 배경색의 빈 공간이 생겨
있었음. 원인: 이 WebView는 `LinearLayout`에서
`layout_height=0dp + weight=1`로 옆의 `bannerContainer`와 공간을
나눠 쓰는 구조인데, **안드로이드 WebView가 형제 뷰의 크기/표시
상태가 바뀔 때 자기 자신의 렌더링을 항상 즉시 다시 반영하지는
않는 알려진 동작**이 있음 — 안드로이드 레이아웃 자체는 새 크기를
정확히 계산하지만, WebView 내부 컴포지터가 그 변화를 스스로
알아채지 못하는 경우가 있음. `AdManager.kt`에 `attachWebView()`를
추가해서 `MainActivity`가 생성한 WebView 참조를 넘겨주고,
`setBannerVisible()`/`onAdsRemoved()`가 광고 표시 상태를 바꿀 때마다
`webView.requestLayout()`을 명시적으로 호출하도록 수정. v0.73에서
추가한 시스템 바 inset 리스너도 패딩을 바꿀 때마다 같은 방식으로
`webView.requestLayout()`을 호출하도록 보강(회전이나 내비게이션
모드 전환으로 inset이 다시 전달될 때도 커버).

**② 리빌 카드 드래그 완전 미동작 (실제 버그, v0.68 미스터리 해결)**:
감독이 확인해준 대로 "오늘의 사건 발견!" 팝업 화면에서, 등급이
LEGENDARY(스크린샷의 "재입장 사건")인데도 카드를 눌러서 움직이는
게 전혀 안 됐다는 리포트. 실제 원인이 뭔지 추측 대신 Playwright로
직접 재현: LEGENDARY 리빌 카드를 강제로 띄우고 드래그해보니
`mountHolo()`의 드래그 로직 자체는 정상 동작해서 `cardEl.style.transform`에
올바른 회전값을 인라인으로 넣고 있었지만, **실제 화면에 계산되는
computed transform은 항상 `matrix(1,0,0,1,0,0)`(회전 없음)로 완전히
고정**돼 있는 걸 확인. 원인은 `.tcg-card.reveal-anim{animation:revealCardIn
.8s ... both}`의 `both` fill mode — 이 옵션은 애니메이션이 재생을
끝낸 뒤에도 그 요소에 계속 "붙어있는" 상태를 유지시켜서,
`transform` 속성에 대해서는 인라인 스타일보다 항상 우선권을
영원히 가져가 버림. `reveal-anim` 클래스가 등장 애니메이션이
끝난 뒤에도 전혀 제거되지 않고 그대로 남아있었던 게 진짜 원인 —
그래서 카드가 "얼어붙은" 것처럼 손으로 아무리 움직여도 반응이
없었던 것. v0.68에서 이 증상을 처음 리포트 받았을 때는
`transition`과 `animation`의 충돌로 추정하고 `transition:none`을
방어적으로 추가했었는데(당시엔 이 샌드박스에서 재현이 안 돼서
확신 없이 넘어갔던 항목), 이번에 실제 진짜 원인을 찾아서 해결—
그 방어적 수정 자체는 무해하니 그대로 둠. 상세 페이지의 카드는
애초에 `reveal-anim` 클래스를 쓴 적이 없어서 이 문제와 무관했고,
그래서 이전 v0.71 드래그 성능 작업 때는 전혀 발견되지 않았음.

**수정**: `render()`의 `state.revealItem` 분기에서, 카드 엘리먼트에
`animationend` 이벤트를 한 번(`{once:true}`) 걸어서 등장 애니메이션이
실제로 끝나는 순간 `reveal-anim` 클래스를 제거하도록 추가. 애니메이션의
마지막 키프레임 자체가 이미 `scale(1) rotateY(0deg)`(사실상 무변형)라서,
클래스를 떼어내도 화면상 아무 점프 없이 그대로 이어짐 — 그 다음부터는
`transform`이 평범한 CSS 캐스케이드 규칙(기본 `.tcg-card` transition +
`mountHolo()`의 드래그 로직)을 따르게 되어 정상적으로 반응함.

버전 75/0.75.0. 검증: (1) Playwright로 LEGENDARY 리빌 카드를 강제
생성해서 드래그 재현 — 수정 전에는 인라인 스타일은 정상인데
computed transform이 고정(`matrix(1,0,0,1,0,0)`)돼 있음을 확인,
수정 후에는 실제 회전이 반영된 `matrix3d(...)` 값으로 정상 변경되는
것 확인. (2) 기존 회귀 스위트 전체(뒤로가기/메트릭 라벨/온보딩
체인/리빌/카드 3종/드래그 3종/백업 스키마) 재실행 — 전부 통과,
콘솔 에러 0건, 리빌 카드의 정지 상태 transform 값도 시각적으로
동일(`matrix(1,0,0,1,0,0)` -> `none`, 둘 다 "변형 없음"을 뜻하는
동등한 표현이라 실제 차이 없음). (3) 광고 여백 수정은 순수 네이티브
레이아웃 타이밍 이슈라 이 샌드박스(안드로이드 런타임 없음)에서는
`requestLayout()` 호출이 실제로 그 간격을 없애는지 직접 확인은
불가 — 다음 실기기 확인에서 광고 위 여백이 사라졌는지 재확인
필요.

## v0.76 — 앱 종료 확인 모달에 네이티브 광고 카드 임베드 + 알림 권한 설정 라벨 오표시 수정 (감독 지시/리포트)

**요청 배경**: 다른 앱("바로숭")의 종료 확인 다이얼로그 스크린샷을 보내며
"이런 느낌으로 하고싶다는거임 종료할때는" — 아이콘+제목+설명+CTA 버튼이
다이얼로그 안에 카드 형태로 박혀있는 모습. v0.69까지는 "종료 확인 모달이
열려있는 동안 기존 배너 광고를 그대로 보여주는" 방식이었는데, 이번 요청은
그것과 달리 광고 자체가 모달 레이아웃 안의 한 요소처럼 보이길 원하는 것.

**왜 단순한 배너로는 안 되는가**: AdMob 정책상 진짜 클릭/노출 집계가
되는 "네이티브 광고" 형태(아이콘/제목/설명/CTA를 광고주가 각각 따로
제공하고, 퍼블리셔가 자기 디자인으로 배치)는 반드시 `NativeAdView`라는
실제 안드로이드 네이티브 뷰를 통해서만 렌더링해야 함 — HTML/CSS로
그 모양만 흉내내서 그리면 정책 위반. 이 앱의 종료 확인 모달은
`index.html`이 WebView 안에 그리는 HTML이라, "HTML 모달 안에 진짜
네이티브 뷰를 자리 맞춰 겹쳐놓는" 다리를 놔야 함 — WebView 좌표계와
네이티브 좌표계를 동기화하는 작업이 이 기능 비용의 대부분. 구현 전
감독에게 이 복잡도/비용을 설명하고 진행 여부를 확인받음 ("아니 저게
좋은거같음").

**구현**:
- `index.html`의 `openExitConfirm()`이 시트 안에 빈 자리표시자
  `<div id="exitAdSlot">`를 하나 더 그림(실제 광고 내용은 전혀 없음,
  순수 레이아웃 공간 예약용) — 렌더 다음 프레임(`requestAnimationFrame`,
  innerHTML 직후엔 아직 레이아웃 전이라 `getBoundingClientRect()`가
  0을 반환할 수 있어서)에 그 rect(WebView CSS px — 이 앱은
  `device-width, initial-scale=1` 뷰포트라 dp와 1:1)를 새 브릿지
  `N.showExitAd(x,y,w,h)`로 네이티브에 전달하는 `syncExitAd()` 추가.
  시트가 닫힐 때(`closeOverlay()`)는 `N.hideExitAd()` 호출.
- `AdManager.kt`: `MainActivity`가 WebView 위에 겹쳐 쌓은 빈
  `FrameLayout`(`nativeAdOverlay` — 광고 카드가 없을 땐 터치가 그대로
  WebView로 통과함)에, `showExitAd()`가 매번 새로 `AdLoader`로
  `NativeAd`를 로드해서 코드로 직접 만든 카드(둥근 흰 배경+테두리,
  "Ad" 라벨, 아이콘/제목/설명/CTA 버튼 — 색상은 `index.html`의
  `--ink`/`--muted`/`--line`/시트 confirm 버튼 색을 그대로 맞춤)를
  `getBoundingClientRect()`가 알려준 정확한 위치에 dp→px 환산해서
  올림. 시트가 열릴 때마다 새로 로드(캐싱/재사용 안 함 — 노출 집계가
  더 단순하고 정확함, 이 시트를 연속으로 여러 번 여는 경우는 드물어서
  비용 대비 이득이 작음). `NativeBridge.kt`에 `showExitAd`/`hideExitAd`
  두 브릿지 메서드 추가.
- v0.69의 "종료 확인 모달에도 기존 배너를 보여준다" 동작은 제거
  (`syncBannerVisibility()`에서 `exitConfirmOpen` 조건 삭제) — 이제
  이 화면의 광고는 새 네이티브 카드 하나뿐, 기록/보관함 탭의 배너는
  그대로 유지.
- 테스트용 광고 단위 ID는 구글 공식 "Native Advanced"
  샘플 ID(`ca-app-pub-3940256099942544/2247696110`) 사용 — 검색 결과
  중 하나가 이 ID를 "Native Video"용이라고 잘못 설명하는 경우도 있어서
  혼동 주의 (`.../1044960115` 쪽이 실제 Native Video용, 이 기능은
  비디오 에셋을 쓰지 않으므로 무관).

**추가로 같은 버전에 포함 — 알림 권한 설정 행이 항상 "허용 안 됨"으로
보이는 문제 (감독 리포트)**: "처음에 알림에 동의하는데 왜 설정에
들어가서 또 알림 권한을 탭해야되는걸까". 원인 확인: 설정 화면의
"알림 권한" 행(`settings()`)이 바로 아래 "사용정보 접근" 행과 달리
실제 권한 상태를 전혀 확인하지 않고 "탭해서 허용하기"를 무조건
하드코딩하고 있었음 — 온보딩에서 이미 허용했어도 설정에 들어가면
항상 "아직 허용 안 됨"처럼 보였던 것. `NativeBridge.kt`에
`hasNotificationPermission()` 추가(`NotificationManagerCompat.
areNotificationsEnabled()` 사용 — 단순 POST_NOTIFICATIONS 권한
체크가 아닌 이유는, 이 체크는 33 미만에서도 사용자가 나중에 시스템
설정에서 알림을 꺼버린 경우까지 정확히 반영하기 때문, 33 미만엔
애초에 그 권한 자체가 없어서 단순 권한 체크로는 항상 true로 고정됨).
`index.html`의 `settings()`가 "사용정보 접근" 행의 `accessLabel`과
같은 패턴으로 `notifLabel`을 계산하도록 수정.

버전 76/0.76.0. 검증: (0) Playwright로 알림 권한 브릿지 값을
true/false/브릿지 없음 세 가지로 바꿔가며 설정 화면을 리렌더 —
라벨이 각각 "허용됨"/"허용 필요 · 탭해서 허용"/"탭해서 확인"으로
정확히 바뀌는 것 확인. (1) Playwright로 `#exitAdSlot`의
`getBoundingClientRect()`가 0이 아닌 실제 rect를 반환하는지, 시트를
열 때 브릿지의 `showExitAd(x,y,w,h)`가 그 rect로 정확히 호출되는지,
취소 버튼/백드롭 탭/반복 열고 닫기 각각에서 `hideExitAd()`가
호출되는지, 브릿지가 아예 없는 순수 브라우저 프리뷰에서도 에러 없이
동작하는지 확인 — 전부 통과. (2) 기존 회귀(리빌 카드 드래그,
기록/보관함 탭 배너 표시 조건) 재실행 — 영향 없음, 전부 통과. (3) 실제
`NativeAdView` 렌더링/포지셔닝/터치는 네이티브 뷰이므로 이 샌드박스
(안드로이드 런타임 없음)에서는 직접 확인 불가 — CI의 Gradle 빌드
통과만으로 컴파일 정합성 확인, 실기기에서 카드가 자리표시자 위치에
정확히 겹치는지/CTA 클릭이 실제로 동작하는지는 다음 실기기 확인
필요.

## v0.77 — 광고 위 빈 여백, 세 번째 시도 만에 진짜 원인 발견 (감독 실기기 재확인)

**배경**: v0.73(내비게이션 바 겹침 padding)과 v0.75(`webView.requestLayout()`
명시 호출)를 거쳤는데도 "광고 배너 확인해봤는데 역시 여백이 아직도
존재하는거같음"이라는 재확인 리포트. v0.73/v0.75는 각각 실제로 존재하던
다른 버그(내비게이션 바와 배너 겹침 / WebView가 형제 뷰 크기 변화를
스스로 반영 못 하는 리플로우 타이밍 문제)를 제대로 고친 게 맞지만,
"광고 위 여백" 자체의 진짜 원인은 아니었던 것으로 보임 — CSS를 다시
찬찬히 살펴보고 세 번째 원인 후보를 발견.

**진짜 원인**: `index.html`의 `.app`/`.tabbar`/`.modal`/`.detail-page`/
`.toast` 등 여러 CSS 규칙이 전부 `env(safe-area-inset-bottom)`을
무조건 예약해서 하단 여백을 잡고 있음(내비게이션 바에 콘텐츠가 가려지지
않도록). 문제는 **안드로이드의 WindowInsets 전달 방식은 형제 뷰가 이미
화면 하단 공간을 차지하고 있어도 그만큼 줄여서 전달해주지 않는다**는
것 — `MainActivity.kt`의 `root` 레벨 insets 리스너가 시스템 바
하단 inset 값을 읽어서 `bannerContainer`에 패딩으로 적용하는데, 정확히
같은 inset 값이 WebView 쪽에도 별도로 그대로 전달됨. 그 결과 배너
광고가 실제로 화면에 보이고 있는 동안에도, WebView는 "내비게이션
바 회피용 여백"을 **한 번 더** 예약해버려서 — 진짜 배너 바로 위에
앱 배경색과 똑같은 색의 빈 공간이 생기는 것. 배너가 꺼져 있을 때는
WebView가 실제로 화면 맨 아래까지 닿으므로 이 예약이 정확히 필요한
만큼임 — 그래서 "배너 없을 때는 멀쩡한데 배너 켜지면 그 위에 여백이
생긴다"는 리포트와 정확히 들어맞음.

**수정 방식**: 안드로이드의 WindowInsets 소비/재전달 메커니즘을
WebView 한 곳에만 직접 손대는 방식(기기/OS 버전별로 동작이 미묘하게
다를 수 있어 이 샌드박스에서 검증이 특히 어려움) 대신, 네이티브 쪽이
이미 정확히 알고 있는 "지금 예약해야 할 진짜 값"(배너가 보이는 동안엔
0, 숨겨져 있을 땐 실제 inset 값)을 계산해서 `evaluateJavascript()`로
JS에 그대로 넘겨주는 방식을 택함. `AdManager.kt`에
`onSystemBarsBottomChanged(px)`(원본 inset 캐싱)와
`syncWebViewNavInset()`(배너 표시 상태와 조합해서 dp 변환 후 JS로
푸시) 추가, `setBannerVisible()`/`onAdsRemoved()`가 배너 표시 상태를
바꿀 때마다 재계산하도록 연결. `MainActivity.kt`의 기존 insets
리스너가 이 값을 `AdManager`에 전달. `index.html`에는 새
`window.setNativeNavInset(px)`가 `:root`에 CSS 커스텀 프로퍼티
`--native-nav-bottom`을 설정하고, 위 5개 CSS 규칙 전부
`env(safe-area-inset-bottom)` 대신
`var(--native-nav-bottom, env(safe-area-inset-bottom))`을 참조하도록
변경 — 네이티브가 아직 한 번도 값을 안 밀어준 초기 프레임이나 순수
브라우저 프리뷰에서는 그대로 `env()` 값으로 안전하게 폴백됨.

버전 77/0.77.0. 검증: Playwright로 `window.setNativeNavInset(0)`/`(48)`을
직접 호출해서 `.app`/`.tabbar`의 실제 computed padding-bottom이 각각
정확히 (기존값+0)과 (기존값+48px)로 바뀌는 것 확인 — CSS 커스텀
프로퍼티 오버라이드 자체는 정상 동작. 다만 이번 수정의 핵심은
"안드로이드 WindowInsets가 실제 기기에서 정확히 어떤 값으로 전달되고,
그 값이 배너 표시/숨김 시점과 올바르게 맞물려 재계산되는지"라 이
샌드박스(안드로이드 런타임 없음)에서는 근본적으로 직접 확인이 불가능함
— v0.73/v0.75도 이론상 맞는 것 같았지만 실기기에서 여백이 남아있었던
전례가 있어서, 이번에도 실기기 재확인 결과를 기다려야 확정 지을 수
있음. 만약 이번에도 여백이 남아있다면, 다음엔 여백의 정확한 크기(px)와
어느 화면(기록/보관함/종료 모달)에서 나타나는지 스크린샷과 함께
알려주시면 훨씬 빠르게 좁혀갈 수 있음.

## v0.78 — applicationId를 Hello Today와 통일 (Play Console 최초 등록 직전, 감독 지적)

Play Console에 앱을 처음 만드는 중 패키지명 입력란을 보고 감독이
"Hello, Today랑 역도메인이 좀 다른데? 중간이?"라고 확인 — 실제로
Hello Today는 `com.howlingcreativestudio.hellotoday`인데 이 앱은
`com.howling.openedagain`으로 회사명 부분(`howlingcreativestudio` vs
`howling`)이 서로 다르게 시작됐던 것. `applicationId`는 Play Console에
한 번 등록하면 앱 수명 내내 절대 바꿀 수 없는 값이라, 이 시점(아직
등록 전)이 통일할 수 있는 마지막 기회였음 — 감독에게 "지금 그대로"와
"Hello Today와 통일" 중 선택하게 하여 후자로 결정.

`app/build.gradle.kts`의 `applicationId`만
`com.howlingcreativestudio.openedagain`으로 변경. `namespace`(R/BuildConfig
클래스가 생성되는 패키지)와 모든 Kotlin 파일의 실제 `package
com.howling.openedagain...` 선언은 그대로 유지 — AGP(Android Gradle
Plugin)는 애초에 `applicationId`(Play 스토어/설치 식별자)와
`namespace`(소스 코드 조직 패키지)를 서로 독립된 개념으로 취급하도록
설계돼 있어서, 이 방식이 공식적으로 지원되는 정상 패턴이고 소스
파일/디렉터리를 하나도 옮기거나 고칠 필요가 없었음. 리포지토리 전체를
`com.howling.openedagain` 문자열로 재검색해서 이 값을 실제로 참조하는
곳이 `app/build.gradle.kts`의 `namespace`와 Kotlin 소스 파일들의
`package`/`import` 선언, `scripts/test-core.sh`(별개인 `core` 모듈의
네임스페이스 `com.howling.openedagain.core`를 참조 — 이것도 무관하게
그대로 둠)뿐임을 확인 — 다른 하드코딩된 참조는 없었음.

방금 v0.76에서 발행한 개인정보처리방침 Artifact 페이지(Play Console
"개인정보처리방침" URL로 쓸 예정)에도 앱 패키지명이 한/일/영 3곳에
그대로 적혀 있었던 걸 발견해서 새 값으로 갱신 후 같은 URL로 재발행함
(URL 자체는 안 바뀜).

버전 78/0.78.0. 실제 서명된 릴리즈 AAB는 이전 버전(v0.77 기준, 옛
applicationId로 빌드됨)이 이미 한 번 만들어졌었지만 패키지명이 달라져서
그 파일은 이제 못 쓰게 됨 — 이 버전 기준으로 다시 빌드해서 director가
Play Console에 새 패키지명으로 앱을 만든 뒤 그쪽에 업로드할 예정.

## v0.79 — 새 릴리즈 AAB용 버전 코드 증가 + "Howling" 브랜드명 표기 마저 수정

**배경**: v0.78 AAB를 이미 Play Console 내부 테스트에 한 번 업로드함 —
Play Console은 같은 versionCode의 AAB를 두 번 못 올리게 막아서, director가
"새로운버전으로 aab 생성" 요청. 기능 변경은 없고 순수하게 다음 업로드를
위한 versionCode/versionName 증가.

겸사겸사, 감독이 스토어 애셋 작업 중 지적했던 "Howling Creative Studio"
브랜드명 표기 문제(줄여서 "Howling"만 쓰면 안 됨)가 앱 정보 시트
(`openAboutSheet()`)에도 그대로 남아있던 걸 발견해서 같이 수정 —
`v${APP_VERSION} · Howling` -> `v${APP_VERSION} · Howling Creative Studio`.

버전 79/0.79.0.

## v0.80 — Play Console 사전 출시 보고서 경고: androidx.fragment 오래된 버전

Play Console이 v0.79 업로드 후 "사용 중인 SDK 버전이 오래됨" 경고:
"androidx.fragment:fragment님이 fragment:1.1.0을(를) 오래된 버전으로
신고했습니다." 이 앱은 `androidx.fragment`를 직접 선언한 적이 없음 —
`play-services-ads`(AdMob SDK, 전면 광고/동의 화면 등에서 내부적으로
Fragment를 씀)가 전이 의존성으로 끌어온 2019년대 버전이 그대로 잡힌 것.

`app/build.gradle.kts`에 `androidx.fragment:fragment:1.8.5`를 명시적으로
추가 -- Gradle은 같은 아티팩트가 여러 경로로 선언되면 그중 가장 높은
버전으로 해석하므로, 직접 최신 안정 버전을 선언해두면 전이 의존성 쪽의
오래된 버전을 그냥 덮어씀 (다른 파일 변경 불필요).

버전 80/0.80.0. 검증: Gradle 의존성 해석 자체는 이 샌드박스에서 로컬
빌드로 확인할 수 없어 CI 빌드 통과로 확인 -- 이 경고가 실제로 사라지는지는
다음 Play Console 업로드 후 사전 출시 보고서를 다시 확인해야 함.

## v0.81 — 연속 기록(스트릭) 표시 추가

감독이 다음 아이디어 목록 중 "스트릭부터 만들어줘"로 선택. 오늘을 포함해서
`state.history.days`에 기록이 있는 날짜가 며칠 연속으로 이어지는지 계산해서
헤더의 날짜 옆에 배지로 보여줌 — `weekRecap()`이 이미 쓰던 것과 같은
날짜 키(`YYYY-MM-DD`) 역순 순회 방식을 그대로 재사용, 7일로 끊지 않고
끊길 때까지 무제한으로 셈. 새 네이티브 코드는 전혀 필요 없었음(이미
기기 내 Room에 날짜별 기록이 쌓이고 있었고, JS가 시작 시 `getHistory()`로
그걸 전부 읽어오는 구조라 순수 JS 레이어 작업).

2일 이상부터만 배지를 보여줌(첫날부터 "1일 연속"을 보여주는 건 딱히
성취감이 없어서). `header()`가 홈/기록/보관함 탭 전부에서 공유되는
함수라 별도 배선 없이 세 탭 모두에 자동으로 적용됨.

버전 81/0.81.0. 검증: Playwright로 (1) 오늘 기록만 있을 때 스트릭 1,
배지 안 뜸 (2) 4일 연속 기록 주입 시 스트릭 4, "🔥 4일 연속" 배지 정상
표시 (3) 어제 기록을 지워서 연속을 끊었을 때 스트릭이 1로 리셋되고
배지 사라짐 (4) 사용정보 접근 권한이 없어 기록 자체가 없는 경우
`computeStreak()`가 에러 없이 0을 반환하는 엣지 케이스까지 확인. 기존
회귀 스위트(탭 4개 전환, 콘솔 에러 0건) 재실행 — 전부 통과.

## v0.82 — 도감 완성 보상 추가

같은 아이디어 목록에서 이어서 "도감 완성 보상도 만들어줘". 보관함
(`archive()`)의 발견 개수가 카탈로그 전체 개수와 같아지면(`found>=items.length`,
`items.length>0`으로 빈 카탈로그일 때 오탐 방지) 기존의 "발견 진행도 X%"
막대바 대신 금색 톤(`--legend`, LEGENDARY 카드가 이미 쓰는 것과 같은
강조색) 축하 배너로 교체 — "🏆 도감 완성! 모든 사건을 전부 찾아냈어요."
새로 저장해야 하는 상태는 없음(이미 계산하던 `found`/`items.length`를
재사용하는 순수 렌더링 분기라 네이티브 코드도, 새 SharedPreferences
플래그도 필요 없었음 — "한 번만 보여주는 축하 팝업"이 아니라 "100%인
동안 항상 보이는 배너"로 범위를 좁혀서 이렇게 간단해짐).

버전 82/0.82.0. 검증: Playwright로 (1) 기본 상태(일부만 발견)에서는
막대바만 보이고 배너는 없음 (2) 카탈로그 14개 항목을 전부 발견 처리하면
막대바가 사라지고 배너로 교체, 카운트도 "14/14"로 정상 표시 (3) 카탈로그
자체가 비어있는 극단적 케이스에서 배너가 잘못 뜨지 않는 것까지 확인.
기존 회귀 스위트(탭 4개 전환, 콘솔 에러 0건) 재실행 — 전부 통과.

## v0.83 — 주간 하이라이트 카드 추가

브레인스토밍 목록에서 "주간 하이라이트 카드 기능 만들어줘"로 선택. 원래
구상은 "이번 주 발생한 사건 중 가장 좋은 카드를 공유"였는데, 실제 저장
구조를 확인해보니 `HistoryRepository.recordDay()`가 날짜별로 남기는 건
집계 수치(총 사건 수/HIDDEN 수/LEGENDARY 수)뿐이고 그날 실제로 어떤
사건들이 있었는지(개별 DetectedIncident)는 저장되지 않음 -- 오늘 하루치만
`report.cards`로 살아있고, 앱을 껐다 켜면 사라짐. 대신 `DiscoveryEntity`가
type+rarity 조합별 `firstSeenAt`(최초 발견 시각)을 v0.70부터 이미 갖고
있었지만("isn't surfaced anywhere yet"이라는 그 당시 주석 그대로) 어디서도
쓰이지 않고 있었음.

그래서 범위를 정직하게 좁힘: "이번 주 하이라이트" = 최근 약 7일 안에
**새로** 발견한(=난생처음 발견한) type+rarity 조합 중 가장 희귀한 것.
`insertDiscoveryIfNew()`가 재발견 시 덮어쓰지 않으므로, 이미 예전에
발견한 사건을 이번 주에 또 만나도 하이라이트로 잡히지 않음 -- 신규
발견이 하나도 없으면 섹션 자체를 아예 숨김(억지로 예전 걸 재활용해서
보여주지 않음).

**네이티브 추가(최소)**: `HistoryDao.discoveriesSince(sinceMs)`
(firstSeenAt 기준 최신순 조회) → `HistoryRepository.weeklyHighlight(sinceMs)`
(등급(rarity) 최고값, 동률이면 최신순 -- 리스트가 이미 최신순 정렬이라
`maxByOrNull`이 자연히 그렇게 동작) → `NativeBridge.getWeeklyHighlight()`
(현재 시각 기준 롤링 7*24시간 창, `{type, rarity}` JSON 또는 빈 객체 반환).
`weekRecap()`처럼 로컬 날짜 키를 순회하는 대신 그냥 "지금부터 7일 전"
롤링 윈도우로 계산 -- JS의 UTC 날짜 키 계산과 타임존을 맞출 필요가 없어
훨씬 단순함.

**공유 파이프라인은 정말로 손 안 댐**: `ShareCardRenderer.render()`가
실제로 그리는 데는 `incident.type`/`incident.rarity`만 쓰고
score/startTime/endTime/primaryPackage는 전혀 참조하지 않는다는 걸
코드로 확인 -- 그래서 index.html이 `{type, rarity}`만 채운 최소한의
가짜 incident 객체를 만들어 기존 `share(i, format)` -> `N.shareIncident()`
경로에 그대로 흘려보내면 끝. `detail(i)`도 `i.primaryPackage`가 없을 때
쓰는 "이름 없이" 대체 문장이 모든 타입에 이미 있어서(v0.66) 에러 없이
자연스러운 카드가 나옴. `ShareCardRenderer.kt`/`shareIncident()` 양쪽 다
단 한 줄도 안 건드림.

**JS 쪽**: `state.weeklyHighlight`(신규 필드, `{type,rarity}` 또는 null)를
`loadHistoryFromNative()`에서 `N.getWeeklyHighlight()`로 채움; 프리뷰(네이티브
브리지 없음)에서는 오늘의 카드 중 최고 등급으로 대체 표시
(`persistSnapshotForPreview()`). 새 `weeklyHighlightBlock()`은
`compactCase()`가 쓰던 것과 완전히 같은 마크업(`case-row`/`case-row-icon`/
`case-row-text` + `rarityBadge()`)을 재사용하고, 탭하면 기존 `openDetail()`로
바로 진입 -- `detailPage()`가 원래부터 `{type,rarity}`만 있는 최소
객체를 견디도록 되어 있어서(모든 필드가 `||{}`/optional chaining으로
안전) 진짜 사건 상세 페이지와 완전히 같은 화면(공유 버튼 포함)이 그대로
열림. `records()` 화면의 `weekRecap()` 바로 아래에 배치. `resetAllData()`도
`state.weeklyHighlight`를 함께 초기화.

버전 83/0.83.0. 검증: Playwright로 (1) 프리뷰에서 "이번 주 하이라이트"
섹션이 뜨고 그 항목(이번 데모 데이터에서는 HIDDEN 등급 -- primaryPackage/
secondaryPackage가 둘 다 없는 최소 객체로 detail()의 폴백 문장까지
실제로 확인된 가장 까다로운 케이스)을 탭하면 정상적으로 사건 상세
페이지로 진입하고 공유 버튼도 존재 (2) 그 공유 버튼을 눌렀을 때 프리뷰
모드 특유의 "미리보기에서는 공유가 실행되지 않습니다" 토스트만 뜨고
콘솔 에러 없음 (3) `state.weeklyHighlight=null`로 직접 바꾸면 하이라이트
섹션이 완전히 사라짐(다른 섹션은 그대로) (4) 사건/보관함/설정 탭을
연달아 전환해도 콘솔 에러 없음. 새 Kotlin 파일들은 주석 제거 후
중괄호/괄호 개수 균형 확인; 실제 컴파일 성공 여부는 다른 Room/kapt
변경들과 마찬가지로 CI(`build-opened-again-gradle.yml`)로만 확인됨.

## v0.84 — 기록 탭 필터 추가

브레인스토밍 목록에서 "기록 탭 필터 기능도 만들어줘"로 선택. 정확히
뭘 필터링할지가 애매해서(앱별 필터인지, 기간 필터인지) 미리 director에게
확인 -- "오늘 사건을 앱별로 필터"로 확정. v0.83과 같은 저장 구조 한계:
앱별 상세 기록은 오늘 것만 실제로 살아있고(과거 날짜는 집계 수치만
남음) 그래서 이번에도 오늘 데이터로만 범위를 좁힘.

기존에 아무 동작도 없던 "가장 오래 본 앱" 목록의 각 행에 탭 핸들러를
추가 -- 탭하면 `state.recordsFilter`에 그 packageName이 저장되고, 기록
탭 맨 아래 새로 추가된 "오늘의 사건" 목록(`compactCase()` 재사용, 사건
탭의 카드 목록과 완전히 같은 행 마크업)이 그 앱과 연관된 사건만 걸러서
보여줌. "연관"의 기준(`matchesRecordsFilter()`): `primaryPackage`가 일치하는
단일 앱 사건은 물론, PATROL/DIGITAL_LOST류의 다중 앱 사건은 `topPackage`로,
HIDDEN_LOOP은 두 앱 중 아무 쪽(`primaryPackage`/`secondaryPackage`)으로도
걸리게 함. 같은 앱을 다시 탭하거나 섹션 제목 옆에 뜨는 "필터 해제" 칩을
누르면 해제. 탭을 벗어났다 돌아오면(`setTab()`) 필터가 자동으로 풀림 --
다른 탭 갔다 온 뒤에도 필터가 남아있으면 왜 목록이 줄어있는지 헷갈릴
수 있어서, 탭 안에서만 유효한 임시 UI 상태로 취급.

순수 JS 레이어 작업 -- 새 네이티브 코드나 새로 저장해야 하는 상태 없음
(이미 `d.report.cards`로 오늘 데이터가 다 있고, `compactCase()`/`compactPkg()`
등 기존 함수를 그대로 재사용). CSS도 기존 `.record-app`/`.section-title`에
`.active`/`.filter-clear` 두 규칙만 추가.

버전 84/0.84.0. 검증: Playwright로 (1) 필터 없을 때 "오늘의 사건" 섹션에
오늘 카드 전체(데모 기준 5건)가 표시 (2) "가장 오래 본 앱" 첫 번째 행을
탭하면 그 행에 활성 표시(`.active`)가 붙고 제목이 "'{앱}' 관련 사건"으로
바뀌며 목록이 실제로 연관된 사건 수(데모 기준 instagram -> 2건: HIDDEN_LOOP
+ RETURN_TO_START)로 좁혀짐, "필터 해제" 칩도 나타남 (3) 같은 행을 다시
탭하면 필터가 풀리고 전체 목록으로 복귀 (4) "필터 해제" 칩을 눌러도 동일하게
해제됨 (5) 필터를 켠 채 다른 탭으로 갔다가 기록 탭으로 돌아오면 필터가
자동으로 풀려 있음 (6) 존재하지 않는 앱으로 필터링하면 "이 앱과 관련된
사건이 없습니다" 빈 상태가 뜨고 에러 없음 (7) 오늘 사건이 아예 0건이면
"오늘의 사건" 섹션 자체가 안 뜸. 전체 탭(사건/보관함/설정/기록) 스윕도
콘솔 에러 0건.

## v0.85 — 실제 AdMob App ID / 광고 단위 ID로 교체

director가 admob.google.com에서 실제 앱("또 열었네?")을 등록하고
배너/네이티브 광고 단위를 각각 만들어 발급받은 진짜 ID를 전달 —
Hello Today 앱과 같은 AdMob 계정/publisher ID(`4220607528679200`),
다른 app suffix. `AndroidManifest.xml`의 `com.google.android.gms.ads.APPLICATION_ID`
메타데이터(`ca-app-pub-4220607528679200~7720965469`), `AdManager.kt`의
`BANNER_UNIT_ID`(`.../3954120009`)/`NATIVE_UNIT_ID`(`.../3267724295`)를
v0.65/v0.76부터 쓰던 구글 공식 테스트 ID에서 교체. 이제 실제 광고가
노출되고 수익이 발생할 수 있음(테스트 기기 등록 전까지는 director
본인 폰에서 반복 확인 시 계정 정지 위험이 있어 별도 안내함).

교체하면서 두 가지를 같이 확인/기록:
1. `AndroidManifest.xml`의 새 주석에 실수로 `--`(더블 하이픈)이
   들어가서 XML 주석이 중간에 끊기는, 이 프로젝트가 v0.26/v0.72에서
   이미 겪었던 것과 같은 종류의 버그를 작성 직후 `ET.parse()`로
   바로 잡아서 커밋 전에 수정함.
2. 코드 전체를 grep해서 확인한 결과 이 앱에는 UMP(동의 양식/GDPR)
   처리 로직이 전혀 없음 — Hello Today는 `ConsentManager.java`로
   따로 구현했는데 여긴 없음. 지금 당장 뭘 막는 건 아니지만
   `docs/OPEN_ISSUES_AND_NEXT.md`에 남은 일로 기록.

버전 85/0.85.0. 검증: 변경한 Kotlin 파일 주석 제거 후 중괄호/괄호
개수 균형 확인, `AndroidManifest.xml`은 `ET.parse()`로 유효성 확인
(위 1번 버그를 여기서 잡음). 실제 광고 노출/수익 발생 여부, 테스트
기기 등록 여부는 director가 AdMob 콘솔/실기기에서 직접 확인해야
하는 부분이라 이 세션에서는 확인 불가.

## v0.86 — HIDDEN 카드 실기기 확인용 디버그 도구 추가

director가 실제 폰에서 카카오톡↔라인을 10번 넘게 번갈아가며 직접
HIDDEN_LOOP을 만들어보려 했으나 계속 실패 — `IncidentDetector.kt`의
실제 조건(`detectHiddenLoop`)을 다시 확인해보니 "5분 이내 정확히
두 앱만 오가며 7번 이상 열기(switches>=6, switches=방문수-1이라
6번이면 7번 열어야 함), 그 사이에 다른 앱 완전히 0개"로 의도적으로
꽤 까다롭게 설계돼 있었음 — 일부러 만들려고 해도 실수하기 쉬운
수준. 감지 임계값을 낮추는 건 밸런스 결정이라 이 작업 범위가
아니라고 판단, 대신 실제 감지 로직은 전혀 안 건드리고 "가짜 HIDDEN
사건을 강제로 띄워서 카드/홀로 효과/네이티브 공유 내보내기만
확인"하는 디버그 전용 도구를 추가.

**네이티브**: AGP 8+는 `BuildConfig` 생성이 기본 비활성이라
`app/build.gradle.kts`에 `buildFeatures{buildConfig=true}` 추가.
`NativeBridge.isDebugBuild(): Boolean = BuildConfig.DEBUG` 신설 --
이 값은 `assembleDebug`(이 프로젝트 CI 산출물)에서만 true, 실제
`bundleRelease`(Play 스토어용) 빌드에서는 항상 false라 이 도구가
실제 테스터나 스토어에 노출될 일이 구조적으로 없음.

**JS**: `state.debugBuild`를 `loadHistoryFromNative()`에서
`N.isDebugBuild()`로 채움(프리뷰 등 브리지 없는 환경은 항상 false).
설정 화면 맨 아래에 `state.debugBuild`일 때만 보이는 "Debug" 섹션을
추가 -- "HIDDEN_LOOP 미리보기"/"HIDDEN_NIGHT_ACTIVITY 미리보기" 두
행. 새 `debugPreviewHidden(type)`이 `{type,rarity:'HIDDEN',...}` 최소
객체를 만들어 기존 `openDetail(i)`에 그대로 흘려보내므로,
`detailPage()`/TCG 카드/홀로 캔버스/"공유하기" 버튼까지 실제
사건과 완전히 동일한 경로 그대로 탐(탐지 로직·저장 데이터는
전혀 건드리지 않음).

작성 중 실수를 하나 찾아 바로 고침: `row()` 헬퍼가 onclick 값을
항상 큰따옴표로 감싸는데, 처음 작성한 `'debugPreviewHidden("HIDDEN_LOOP")'`
문자열 안에 큰따옴표를 또 써서 HTML이 깨지는(`onclick="debugPreviewHidden("...`)
바람에 "Unexpected end of input" 콘솔 에러가 났음 -- Playwright로
바로 재현/확인 후 작은따옴표로 바꿔서 해결.

버전 86/0.86.0. 검증: Playwright로 (1) `debugBuild=false`(프리뷰
기본값)일 때 Debug 섹션 자체가 안 보임 (2) `debugBuild=true`로
바꾸면 두 행이 나타나고 (3) HIDDEN_LOOP 행 클릭 시 상세 페이지로
정상 진입, 등급 배지 "HIDDEN 01", 공유 버튼 존재 (4) 공유 버튼
클릭 시 프리뷰 모드 특유의 토스트만 뜨고 에러 없음 (5)
HIDDEN_NIGHT_ACTIVITY 행도 동일하게 "HIDDEN 02" 배지로 정상 진입.
전부 콘솔 에러 0건 (수정 전 재현했던 구문 오류 포함). 새
`buildFeatures`/`BuildConfig` 사용은 이 프로젝트 첫 사례라 실제
컴파일 성공은 CI로만 확인됨.

## v0.87 — 오늘 세션 로그 디버그 도구 추가

v0.86의 HIDDEN 카드 미리보기로는 "카드가 잘 뜨는지"만 확인되지,
"실제로 이 등급이 유저에게 뜨긴 하는지"는 여전히 알 수 없다는
director의 타당한 지적 -- 카카오톡/라인 왕복(뒤로가기 경유, 최근 앱
카드 직접 전환 등 여러 방식으로 15번 이상)을 반복해도 HIDDEN_LOOP이
전혀 안 뜬 게 재현 안 된 채로 남아있었음. 이 샌드박스에는 실기기
로그를 볼 방법이 전혀 없어서 계속 코드만 보고 추측(홈 화면 경유로
세 번째 앱 끼어듦, 인접한 다른 사용 기록과 세션이 합쳐짐 등)을
쌓아가던 상황 -- 더 추측하는 대신, **기기 스스로 원인을 보여주는
진단 도구**를 만들기로 함.

**네이티브**: `IncidentAnalyzer.debugSessionsToday()` 신설 --
`analyzeToday()`와 똑같은 수집 창(오늘 자정~지금)으로 `UsageEventCollector`
+ `SessionBuilder`만 돌리고 감지/저장은 전혀 안 하는 읽기 전용 함수.
`NativeBridge.debugSessionsToday(): String`이 이걸 JSON으로 감싸서
JS에 노출 (세션별 시작/끝 시각, 전환 횟수, 고유 앱 수, 방문한 앱
순서 전부 포함).

**JS**: 기존 v0.86 Debug 섹션에 "오늘 세션 로그 보기" 행 추가.
`openDebugSessionsSheet()`가 오늘 실제로 감지된 세션을 전부 최신순으로
나열하면서, 세션마다 HIDDEN_LOOP의 세 조건(정확히 2개 앱 / 전환
6회 이상 / 5분 이내)을 각각 ✅/❌로 직접 판정해서 보여줌 -- 어떤
세션이 정확히 어느 조건에서 떨어졌는지 눈으로 바로 확인 가능.
조건을 전부 통과한 세션이 있으면 "HIDDEN_LOOP 조건 충족!"도 표시.
읽기 전용이라 감지/저장 데이터에는 전혀 영향 없음.

버전 87/0.87.0. 검증: Playwright로 가짜 `OpenedAgainNative` 브리지를
`addInitScript()`로 주입해서 3개의 가상 세션(고유 앱 3개로 조건
불충족/전환 4회로 불충족/조건 전부 충족)을 만들어 확인 -- 각 세션의
✅/❌ 판정이 실제 조건과 정확히 일치하고, 조건 충족 세션에만
"HIDDEN_LOOP 조건 충족!" 문구가 뜸. 콘솔 에러 0건. 새 네이티브
메서드는 CI 컴파일 성공으로만 확인됨(v0.80 이후 매 버전과 동일한
한계).

## v0.88 — 홈 런처가 "세 번째 앱"으로 잘못 카운트되던 문제 수정

v0.87 세션 로그 도구로 director가 실제 기기(삼성, One UI)에서 데이터를
직접 확인 -- 44번이나 전환했는데도(전환 6회 이상, 5분 이내 조건은
넉넉히 통과) HIDDEN_LOOP이 안 뜬 이유가 정확히 드러남: 실제 방문
순서가 `카카오톡 → One UI 홈 → LINE → One UI 홈 → 카카오톡 → ...`였음.
전환할 때마다 삼성 홈 화면이 매번 껴서 uniqueApps가 4로 잡혔음
(넥슨플레이/LINE/카카오톡/One UI 홈).

이건 감지 코드의 버그가 아니라 설계가 깔고 있던 전제 자체가 실기기
현실과 다른 경우였음: 안드로이드에서 뒤로가기든 최근 앱 화면(보통
런처 패키지 안에 같이 들어있음)이든, 앱 A에서 앱 B로 가려면 사실상
항상 홈 화면을 거치게 되어 있어서, 지금까지 "고유 앱 개수"를 세는
모든 사건 타입(HIDDEN_LOOP의 "정확히 2개"뿐 아니라 PATROL/
NIGHT_PATROL/APP_WANDERING/DIGITAL_LOST/RETURN_TO_START도 전부
uniqueApps/switches를 씀)이 원래 의도보다 항상 1개씩 더 많게
카운트되고 있었을 가능성이 높음.

**수정 범위를 director에게 먼저 확인**: 이 필터가 HIDDEN_LOOP뿐
아니라 다른 사건 타입 판정에도 전부 영향을 준다는 걸 미리 설명하고
진행 승인을 받은 뒤 작업.

**구현**: `core`는 순수 Kotlin/JVM 모듈이라 `PackageManager`를 쓸 수
없어서(그 반대의 `androidx`/Android 프레임워크 의존성이 전혀 없음 --
`core/build.gradle.kts` 참고), 실제 안드로이드 API 경계인
`UsageEventCollector.kt`(app 모듈)에 필터를 넣음. `defaultLauncherPackage()`가
`Intent(ACTION_MAIN)+CATEGORY_HOME`을 `PackageManager.resolveActivity()`로
조회해서 "이 기기의 실제 기본 홈 런처가 뭔지"를 하드코딩 없이 알아내고,
`collect()`가 그 패키지의 FOREGROUND/BACKGROUND 이벤트를 원본 스트림에서
아예 제거함 -- `SessionBuilder`/`IncidentDetector` 등 `core`의 순수
로직은 전혀 안 건드림(애초에 그 이벤트를 못 본 것처럼 처리). 짧은
홈 화면 체류가 사라지면서 앞뒤 두 방문 사이에 작은 시간 간격만 남는데,
`SessionBuilder`의 세션 분리 기준(2분)보다 훨씬 짧아서 세션이 끊기지도
않음.

**남은 한계 (정직하게 기록)**: director가 실제로 캡처한 그 세션
데이터 자체는 이 수정 이후에도 HIDDEN_LOOP이 안 됨 -- 시퀀스 맨
앞에 "넥슨플레이"가 한 번 끼어 있었는데, 이건 테스트 직전 사용이
2분 세션 병합 기준 안에 들어와서 같은 세션으로 합쳐진 것(런처
문제와는 별개의 원인). 홈 런처 필터는 "정확히 2개 중 하나가 사실은
런처였던" 문제만 고침 -- 진짜 무관한 세 번째 앱이 섞여 들어오는
문제는 그대로 남아있고, 이건 애초에 코드가 의도한 대로 동작하는
것(진짜 세 번째 앱을 쓴 게 맞으니까)이라 버그가 아님. 다음 실기기
재검증 때는 테스트 시작 전에 다른 앱을 만지지 않도록 안내함.

버전 88/0.88.0. 검증: 새 `defaultLauncherPackage()`/`collect()` 로직은
`PackageManager` 등 안드로이드 프레임워크 의존이라 이 샌드박스에서
직접 실행 확인 불가 -- 주석 제거 후 중괄호/괄호 개수 균형만 확인,
실제 동작 여부는 CI 컴파일 성공 + 다음 실기기 재검증으로만 확인
가능. `IncidentDetector.kt`/`SessionBuilder.kt` 등 `core`의 순수
로직 자체는 이번에 한 줄도 안 건드림.

## v0.89 — HIDDEN_LOOP "정확히 두 앱" 조건 완화

v0.88 배포 후 director가 실기기에서 재시도 → 홈 런처 문제는 확실히
사라졌음을 확인(세션 로그에 "One UI 홈"이 더 이상 안 나타남, 카카오톡/
LINE만 깔끔하게 반복되는 구간이 실제로 찍힘). 하지만 이번엔 새 APK
설치 과정(패키지 설치 프로그램/권한 관리자/Google Play 스토어 등)이
테스트와 같은 세션으로 합쳐지면서 uniqueApps=12로 여전히 실패 --
director 판단: "완벽하게 격리된 2-앱 전용 세션"을 실사용에서 우연히도,
심지어 의도적으로도 만들기가 사실상 불가능하니 "정확히 2개" 조건
자체를 없애자는 결정.

**변경 내용**: `IncidentDetector.kt`의 `detectHiddenLoop` 해당 분기에서
"세션 전체가 정확히 2개 패키지로만 구성"이라는 요구를 제거. 대신 새
`topTwoVisitedPackages()`가 그 세션에서 실제로 가장 많이 오간(방문
횟수 기준) 두 앱을 골라 대표 앱(primaryPackage/secondaryPackage)으로
씀 -- 다른 앱이 몇 개 섞여 들어와도 문제없음. `switches>=6`/`5분 이내`
두 조건은 그대로 유지(희귀도 유지 목적). 기존에 있던
`pkgs.zipWithNext().all{it.first!=it.second}` 체크는 애초에
`SessionBuilder.mergeAdjacentSameApp()`이 인접한 동일 패키지 방문을
이미 항상 병합해주고 있어서 원래도 상시 true였던 죽은 체크였다는 것도
이번에 확인 -- 제거.

v0.87의 디버그 세션 로그 도구(`openDebugSessionsSheet()`)도 같이
갱신: 더 이상 존재하지 않는 "uniqueApps==2" 판정을 빼고, 실제 로직과
똑같은 방식(방문 횟수 상위 2개)으로 어떤 두 앱이 대표로 뽑힐지 직접
계산해서 보여주도록 수정 -- 디버그 도구 자체가 낡은 조건 기준으로
안내하면 오히려 혼란을 주므로 로직이 바뀔 때마다 같이 맞춰야 함.

버전 89/0.89.0. 검증: (1) 이 샌드박스는 네트워크 제한으로 로컬
Gradle 빌드가 안 되는 게 이 프로젝트의 기존 제약(`./gradlew :core:test
--offline` 재시도해봤으나 역시 플러그인 리졸브 실패로 확인)이라, 주석
제거 후 중괄호/괄호 개수 균형만 확인 (2) Playwright로 v0.87 디버그
시트 갱신분을 실제로 확인 -- 넥슨플레이/유튜브/설정 등이 섞인 가짜
세션에서도 카카오톡/LINE이 가장 많이 오간 두 앱으로 정확히 뽑혀
"HIDDEN_LOOP 조건 충족!"이 표시되고, 전환 횟수가 부족한 세션은 여전히
실패로 표시됨을 확인, 콘솔 에러 0건. `core` 로직 자체의 실제 동작은
CI 컴파일 성공 + 다음 실기기 재검증으로만 최종 확인 가능.

## v0.90 — HIDDEN_LOOP 전환 횟수 기준 6 → 12로 상향

v0.89 배포 직후 director가 비공개 테스트 빌드에서 "일부러 왕복한 것도
아닌데" 넥슨플레이/LINE/Gmail/통역/Claude를 평소처럼 오가기만 했는데도
HIDDEN_LOOP이 떴다고 확인(디버그 세션 로그로 전환 7회 확인) -- v0.89가
"정확히 2개 앱" 조건을 없앤 효과가 기대 이상으로 커서, 단 5분 남짓한
평범한 멀티태스킹만으로도 조건을 넘기는 경우가 생김. director 판단:
이러면 "숨겨진 희귀 사건"이라기엔 너무 쉽게 나오니, 그만큼 전환 횟수
기준을 올려서 다시 희귀하게 만들자는 결정.

**변경**: `DetectionConfig.hiddenLoopSwitches`를 6 → 12로 상향. 그 외
조건(5분 이내 윈도우, v0.89의 "가장 많이 오간 두 앱" 선정 방식)은
그대로. v0.87의 디버그 세션 로그 도구(`openDebugSessionsSheet()`)도
새 기준(12회)에 맞춰 판정/안내 문구 동기화 -- 로직이 바뀔 때마다 디버그
도구도 같이 갱신해야 한다는 v0.89의 교훈을 그대로 적용.

버전 90/0.90.0. 검증: (1) `core`/`app` 양쪽 모두 주석 제거 후
중괄호/괄호 개수 균형 확인 (2) Playwright로 v0.87 디버그 시트가 전환
7회 세션은 이제 ❌(12+ 필요)로, 13회 세션은 ✅로 정확히 판정하고
헤더 문구도 "전환 12회 이상"으로 바뀐 것 확인, 콘솔 에러 0건. 이
샌드박스는 네트워크 제한으로 로컬 Gradle 빌드가 안 되는 기존 제약이라
`core` 로직 자체의 실제 동작은 CI 컴파일 성공으로만 확인.

## v0.91 — 알림 설정 변경 불가 수정 + 백업 비활성화

director가 실기기 테스트 체크리스트 결과를 공유 (1 확인함 괜찮음 / 2
백그라운드 알림 안옴 / 3 종료모달 광고 뜸 / 4 괜찮음 / 5 발열 없음,
드래그 버벅임도 해결 / 6 온보딩에서는 허용 가능하나 설정에서 변경
불가능 / 7 Android 16 백업 규칙 검토 요청 / 8 UMP는 보류). 이 중 실제
코드 버그로 확인된 두 가지를 수정.

**(1) 설정 화면에서 알림 권한 변경 불가 (#6)**: 온보딩에서 알림
권한을 한번 거부하면, 이후 설정 화면의 "알림 허용" 버튼을 눌러도
권한 요청 다이얼로그 자체가 다시 뜨지 않는 문제. 원인은 앱 버그가
아니라 표준 안드로이드 동작: `Activity.requestPermissions()`는
`ActivityCompat.shouldShowRequestPermissionRationale()`가 false를
반환하는 상태에서 권한이 아직 미승인이면 조용히 아무 일도 하지 않음
(다이얼로그가 뜨지 않음) -- 그리고 이 false 값만으로는 "아직 한번도
요청한 적 없음"과 "영구 거부됨"을 구분할 수 없음.

**수정**: `NativeBridge.requestNotificationPermission()`이
SharedPreferences에 "한번이라도 요청한 적 있는지" 플래그를 직접
추적하도록 변경. 이미 요청한 적이 있고 `shouldShowRequestPermissionRationale()`도
false라면 (= OS가 더 이상 다이얼로그를 보여주지 않을 상태) 대신 새로
추가한 `openNotificationSettings()`를 호출해 `Settings.ACTION_APP_NOTIFICATION_SETTINGS`로
딥링크. JS 쪽 변경은 전혀 필요 없음 -- 기존 온보딩/설정 화면의 버튼이
이미 이 네이티브 메서드를 그대로 호출하고 있어서, 다이얼로그/설정
딥링크 분기 전부가 네이티브 쪽에서만 처리됨.

**(2) Android 16 백업 규칙 (#7)**: `AndroidManifest.xml`의
`android:allowBackup="true"`에 `dataExtractionRules`/`fullBackupContent`가
전혀 없어서, Android의 Auto Backup이 Room 사용 기록 DB를 포함한 앱
전체 내부 저장소를 사용자 구글 계정으로 자동 백업하고 있었음 --
"모든 기록은 기기 안에만 저장된다"는 프라이버시 정책 문구와 실제
동작이 어긋나는 문제. 3가지 선택지(백업 완전 비활성화 / 백업은
유지하되 민감 데이터 제외 규칙 작성 / 그대로 두기)를 제시했고,
director가 1번(완전 비활성화)으로 결정 -- 이 앱은 애초에 "100% 기기
내부" 원칙이 핵심이고 재설치 시 보존할 가치가 있는 설정값도 거의
없어서, 제외 규칙을 따로 작성하느니 아예 끄는 쪽이 원칙과 가장 깔끔하게
일치한다는 판단. `allowBackup`을 `false`로 변경.

이 매니페스트 주석을 작성하다가 이 프로젝트에서 반복적으로 발생하는
"XML 주석 안에 리터럴 `--`가 들어가면 주석이 조기 종료되는" 버그를
또 한번 직접 만들어냄 (v0.26/v0.72/v0.85와 같은 버그 종류) -- `ET.parse()`로
커밋 전에 발견하고 `--`를 쓰지 않는 문장으로 고쳐씀.

버전 91/0.91.0. 검증: (1) `NativeBridge.kt` 주석 제거 후 중괄호/괄호
개수 균형 확인 (47/47, 186/186 -- 이상 없음) (2) `AndroidManifest.xml`을
`ET.parse()`로 재검증해 XML이 올바른 형식임을 확인. 이 샌드박스는
네트워크 제한으로 로컬 Gradle 빌드가 안 되는 기존 제약이라 실제 컴파일
성공 여부는 CI로만 확인 가능하며, 알림 설정 변경/백업 비활성화 둘 다
실기기에서의 실제 동작은 아직 director의 다음 테스트로만 최종 확인
가능 (현재는 추측이 아니라 코드 로직과 표준 OS 문서상 동작을 근거로 한
수정임을 명확히 함).

## v0.92 — 백그라운드 "여러 사건 발생" 알림 진단 도구 추가

v0.91 업로드 전, director의 테스트 체크리스트 중 #2 "백그라운드 알림
안옴"을 조사. `IncidentCheckWorker`/`IncidentCheckScheduler` 코드를
다시 읽어봐도 뚜렷한 버그는 안 보여서, 가장 유력한 세 가지 원인을
director에게 직접 확인 요청: (1) "일일 리마인더" 토글이 켜져 있었는지
→ 켜져 있었음, (2) 그 날 실제로 사건이 2건 이상 발생했는지 (코드상
`currentCount>=2` 조건이 있어 2건 미만이면 알림이 안 뜨는 게 정상
동작) → 2건 이상 확실함, (3) 기기 자체 배터리 최적화가 이 앱을
제한하고 있는지 (Samsung One UI 등 일부 제조사가 WorkManager 백그라운드
작업을 강하게 제한하는 경우가 흔함) → 제한 없음 확인함. 세 가지 모두
배제되어 코드만 다시 읽어서는 더 이상 확실한 원인을 좁힐 수 없었음.

HIDDEN_LOOP 때(v0.87)와 같은 접근 -- 추측 대신 실기기 데이터를 직접
보는 디버그 도구를 추가하기로 director와 합의.

**구현**: `IncidentCheckWorker.doWork()`가 이제 실행될 때마다 (권한/
알림 체크로 조기 리턴하기 전에) `debug_last_run_at` 타임스탬프를
무조건 기록 -- "OS가 이 작업을 아예 깨우지 않는지" vs "깨우긴 하는데
뭔가 다른 이유로 조용히 끝나는지"를 구분하기 위함. 실제 분석까지
실행되면 그때 본 사건 수(`debug_last_run_count`)도 별도 기록. 두 상수
모두 기존 `last_notified_date`/`last_notified_count`와 같은
SharedPreferences 파일(`incident_check_prefs`)에 저장 -- 이 알림
notify 임계값(2건)을 못 넘긴 날에도 "작업 자체는 돌았다"는 신호를
남기기 위한 순수 진단용 필드로, 실제 알림 발송 로직에는 전혀 관여하지
않음. `IncidentCheckWorker`/`IncidentCheckScheduler`의 `companion
object`/`UNIQUE_WORK_NAME`을 `private`에서 풀어 `NativeBridge`가 직접
참조하도록 함 (키 문자열을 두 번 중복 정의하지 않기 위함).

새 `NativeBridge.debugIncidentCheckStatus(): String`이 다음을 한번에
JSON으로 반환: `WorkManager.getWorkInfosForUniqueWork()`로 조회한 실제
작업 상태(예약됨/실행중/없음), 마지막 실행 시각과 그때 본 사건 수,
사용정보 접근 권한, 앱 알림 권한(전체), 그리고 -- 지금까지 조사에서
빠져 있던 한 가지 -- **알림 채널 자체의 차단 여부**
(`NotificationManagerCompat.getNotificationChannelCompat()`로 조회,
`IMPORTANCE_NONE`이면 "차단됨"). 이 채널 상태는 앱 전체 알림 권한과는
별개의 시스템 설정이라, 기존에 확인했던 것들과 달리 아직 director가
직접 확인해본 적 없는 경로임 -- 이번 조사에서 새로 식별한, 코드만
읽어서는 알 수 없었던 유력 후보.

v0.86부터 이어진 패턴대로 `state.debugBuild` 게이트 아래 Settings의
Debug 섹션에 "백그라운드 체크 상태 보기" 행 추가, 탭하면
`openDebugIncidentCheckSheet()`가 위 JSON을 사람이 읽기 쉬운 형태로
보여주는 시트를 띄움 (작업 상태/마지막 실행 시각/채널 상태 등을 한
화면에 표/✅❌ 로 정리).

버전 92/0.92.0. 검증: (1) 변경된 Kotlin 3개 파일 모두 주석 제거 후
중괄호/괄호 개수 균형 확인 (`NativeBridge.kt` 52/52, 213/213 ;
`IncidentCheckWorker.kt` 9/9, 54/54 ; `IncidentCheckScheduler.kt` 3/3,
12/12) (2) 새로 추가한 JS를 `node --check`로 구문 검증 -- 통과. 이
샌드박스는 네트워크 제한으로 로컬 Gradle 빌드가 안 되는 기존 제약이라
`WorkManager`/`NotificationManagerCompat` API 실제 동작과 컴파일
성공은 CI로만 확인 가능하며, 이 진단 도구 자체가 보여줄 실제 원인은
아직 알 수 없음 -- director가 디버그 빌드에서 이 화면을 확인해야
다음 단계(원인 확정)로 넘어갈 수 있음.

**첫 CI 빌드 실패 및 수정**: 위 검증은 로컬에서 할 수 있는 선에서는
전부 통과했지만, 실제 CI(`compileDebugKotlin`)는 실패함 -- `e: Cannot
access class 'ListenableFuture'. Check your module classpath for
missing or conflicting dependencies.` 브레이스/괄호 균형 체크나
`node --check`로는애초에 잡을 수 없는 종류의 실패(타입 자체가 이
프로젝트 클래스패스에서 안 보이는 문제)였음 -- 이 프로젝트가 처음으로
`WorkManager`의 `ListenableFuture` 반환 API(`getWorkInfosForUniqueWork().get()`)를
쓰면서 드러난, 이전엔 한 번도 노출된 적 없던 의존성 문제.

추측으로 수정하지 않고 CI에 `gradle :app:dependencies --configuration
debugCompileClasspath | grep -i guava` 임시 진단 스텝을 추가해 실제
의존성 해석 결과를 직접 확인 (androidx 버전 감사 때 썼던 것과 같은
방법). 결과: `com.google.guava:listenablefuture:1.0 ->
9999.0-empty-to-avoid-conflict-with-guava` -- Guava가 자체 모듈
메타데이터로 강제하는 "listenablefuture 스텁을 빈 깡통 아티팩트로
치환" 규칙이 적용된 것. 이 치환은 원래 진짜 `com.google.guava:guava`가
클래스패스 어딘가에 같이 있어서 실제 `ListenableFuture` 클래스를
제공해줄 때만 안전한데, 이 프로젝트는 Guava 의존성이 전혀 없어서
치환 후 그 클래스를 제공하는 아티팩트가 아예 없어진 것이 근본 원인.

Guava를 새로 추가하는 대신(버전 하나를 더 관리해야 하고, "최신
버전"을 추측해서 박아넣는 것도 피하고 싶었음), 이미 의존성에 있는
`work-runtime-ktx`의 코루틴 Flow 확장 함수
(`getWorkInfosForUniqueWorkFlow()`)로 교체 -- `ListenableFuture`를
전혀 참조하지 않는 경로라 이 문제 자체를 우회함.
`kotlinx.coroutines.runBlocking { ... .first() }`로 감싸 기존과
동일하게 동기 호출 형태 유지. `work-runtime-ktx`가 이미
`kotlinx-coroutines-android`를 (이 확장 함수의 반환 타입을 위해) api
의존성으로 가져오고 있어서 새 라이브러리 추가는 전혀 없음. 진단용으로
추가했던 CI 스텝은 확인 후 제거.

재검증: 중괄호/괄호 균형 재확인 (53/53, 213/213) 후 CI 재트리거 --
`gradle :core:test :app:bundleDebug` 성공, 디버그 AAB 아티팩트 정상
생성 확인 (run 36987830302).

## v0.93 — 설정 화면 아이콘 통일

director 피드백: "그 우리 설정화면 말인데 전체적으로 손봐야될 필요가
있어." 어느 부분이 가장 문제인지 확인 요청 -- "시각적 디자인/아이콘"
선택.

현재 상태 점검: 설정 목록 11개 행 중 2개(언어/알림 권한)만 브랜드 PNG
아이콘(`icon_language.png`/`icon_notification.png` -- 흰 배경 위 굵은
검은 라인 글리프)을 쓰고, 나머지 9개(일일 리마인더/사용정보 접근/
테마/광고 제거/구매 복원/데이터 관리/데이터 내보내기/도움말/개인정보
처리방침/앱 정보)는 맨 OS 이모지(⏰📊🎨🚫♻️💾📤❓🔒ℹ️)를 그대로
쓰고 있었음. 단순히 "안 예쁘다"를 넘어서는 실제 일관성 문제이기도 함 --
같은 이모지도 제조사/OS 버전마다 다르게 렌더링됨(플랫, 스큐어모픽 등
제각각).

이 샌드박스는 새 PNG 아트를 생성할 방법이 없어서(이미지 생성 도구
없음), 기존 두 브랜드 PNG를 똑같이 다시 그리려 하기보다 이 앱이 이미
카드/행 전반에 쓰고 있는 "따뜻한 종이 느낌 + 1px 옅은 테두리" 디자인
언어(`.settings-row`/`.case-row`의 `border:1px solid var(--line)`,
`var(--paper)` 배경)를 아이콘에도 그대로 적용하는 방향으로 결정 --
글리프가 기존 브랜드 PNG든 새로 만든 라인 아이콘이든 똑같은 틀(40px
둥근 사각형 칩) 안에 들어가게 해서 "아이콘 하나하나의 그림체"가 아니라
"하나의 통일된 틀"로 일관성을 만듦.

**구현**: 새 CSS `.settings-icon`(40×40, `border-radius:13px`,
`var(--paper)` 배경, `1px solid var(--line)` 테두리)이 모든 아이콘의
공통 틀. 기존 `.settings-row img`/`.settings-emoji` 룰 제거(후자는
Debug 섹션 전용으로 아래에서 다시 좁게 추가). `settings()` 내부에
`imgIcon(name)`(기존 PNG를 칩에 넣음)과 `svgIcon(key)`(새 인라인 SVG
라인 아이콘을 칩에 넣음) 두 헬퍼 추가, `ICONS` 객체에 9개 아이콘을
24×24 viewBox 기준 손으로 작성(`stroke=var(--ink)`, `stroke-width=2`,
`round` cap/join, `fill=none` -- 시계(일일 리마인더), 막대그래프
(사용정보 접근), 해(테마), 슬래시 친 배너(광고 제거), 순환 화살표
(구매 복원), 보관함 박스(데이터 관리), 트레이로 올라가는 화살표
(데이터 내보내기), 물음표 원(도움말), 자물쇠(개인정보처리방침), 정보
원(앱 정보)). 11개 행 전부 `imgIcon`/`svgIcon`으로 교체.

Debug 섹션(디버그 빌드 전용, `state.debugBuild` 게이트, 실제 스토어
빌드에는 전혀 노출되지 않음)은 이번 통일 대상에서 제외 -- director가
지적한 건 실사용자가 보는 화면이고, 개발용 디버그 도구까지 새로
아이콘화하는 건 우선순위가 낮다고 판단. 대신 `settings()` 반환문
안에 즉시실행함수(IIFE)로 범위를 좁힌 `dbgIcon()` 헬퍼를 남겨 기존
이모지(🐛🐛🔍📡) 그대로 유지, `.settings-emoji` CSS 룰도 이 용도로만
주석을 바꿔 남김.

버전 93/0.93.0. 검증: (1) `node --check`로 수정된 JS 구문 검증 통과
(2) Playwright로 실제 렌더링 확인 -- `?preview=1&onboarding=0`로 온보딩
우회, 첫 로드 시 뜨는 "오늘의 사건 발견!" 카드 리빌 오버레이는
`dismissReveal()`을 직접 호출해 넘긴 뒤 설정 탭으로 이동해 스크린샷.
11개 행 모두 동일한 흰색 둥근 사각형 칩 안에 아이콘이 들어간 모습을
확인(언어/알림 권한의 기존 PNG와 새 SVG 라인 아이콘이 같은 틀 안에서
위화감 없이 어울림), 콘솔 에러 0건. `window.OpenedAgainNative`를
`addInitScript()`로 가짜 주입해 `isDebugBuild:()=>true`로 설정한
뒤 Debug 섹션도 확인 -- 이모지 그대로 정상 노출, 마찬가지로 콘솔 에러
0건. 이 작업은 순수 JS/CSS 변경이라 네이티브 빌드와 무관 -- Gradle
쪽 영향 없음.

## v0.94 — 설정 화면 2차 다듬기: 그룹핑/언어 모달/테마 정리/타이포그래피

v0.93 직후 director: "아직 설정화면은 더 다듬어야되." 무엇을 다듬을지
복수 선택 가능한 질문으로 확인 -- 4개 모두 선택됨: (1) 탭하면 바로
바뀌는 방식이 아닌 모달 적용 방식으로 변경, (2) 항목 그룹핑, (3) 작동
안 하는 "테마" 항목 정리, (4) 여백/타이포그래피 조정.

**(1) 언어 설정 -- 즉시 전환 -> 선택 후 적용 모달**: 기존 `cycleLang()`는
탭할 때마다 한국어/日本語를 즉시 순환 전환, 확인 절차가 전혀 없었음 --
"설정이 실제로 동작을 바꾸는 항목은 탭 한 번에 바로 적용되면 안
된다"는 지적. `cycleLang()` 제거, 새 `openLanguageSheet()`가 라디오
버튼 2개(한국어/日本語)로 된 시트를 띄우고 `적용` 버튼을 눌러야 실제로
반영(`applyLangSelection()`). 라디오 input이 선택 상태를 자체적으로
들고 있어서 별도 JS 상태 변수 없이 `document.querySelector('input
[name="langPick"]:checked')`로 적용 시점에 한 번만 읽으면 됨 -- v0.51의
리마인더 시트가 네이티브 `<input type="time">`을 그대로 쓴 것과 같은
패턴.

**(2) 항목 그룹핑**: 11개 행을 5개 그룹으로 재배치 -- 일반(언어/테마/
사용정보 접근), 알림(알림 권한/일일 리마인더), 구매(광고 제거/구매
복원), 데이터(데이터 관리/데이터 내보내기), 정보(도움말/개인정보
처리방침/앱 정보). 새 `.settings-group-label`은 페이지 전체에 하나뿐인
"설정" `<h2>`(24px)와는 분리된, 훨씬 가벼운 반복 소제목 스타일
(12px/뮤트 컬러) -- iOS/Android의 그룹형 설정 화면 관례를 따름.

**(3) "테마" 항목 정리**: 아직 전환할 다른 테마가 없는데 탭하면
"준비 중입니다" 토스트만 뜨는 게 "고장난 버튼처럼 보인다"는 문제.
`row(...,null,false)`로 탭 불가능한 정적 행으로 바꾸고, 제목 옆에 작은
"준비 중" 배지(`.soon-badge`)를 붙여 왜 탭이 안 되는지 바로 보이게 함.

**(4) 여백/타이포그래피**: 행 패딩 13px 14px -> 14px 16px, 제목
14px -> 15px, 부제 12px -> 12.5px(줄간격 1.4)로 소폭 조정 -- 그룹으로
나뉘면서 한 그룹당 행 수가 줄어든 만큼 행 하나하나에 숨 쉴 공간을 조금
더 줌.

**실제로 발견한 버그 (추측 아님, Playwright 렌더링으로 직접 확인)**:
"준비 중" 배지가 거의 카드 전체 너비를 채우는 회색 막대로 렌더링됨.
원인: 기존 `.settings-row-text span{display:block;...}`가 자손
선택자(descendant selector)라 `<b>` 안에 중첩된 `.soon-badge`
스팬까지 덮어씀 -- 디자인 의도는 `<b>`와 형제 관계인 부제용 `<span>`만
노리는 것이었는데, CSS 선택자가 그 구분을 못 함. `.settings-row-text
span`을 `.settings-row-text>span`(직계 자식 결합자)으로 바꿔서 해결.
Playwright로 배지 요소의 `getBoundingClientRect()`/
`getComputedStyle()`을 직접 찍어 `display:block`/`width:287px`였던 게
수정 후 `display:inline-block`/`width:49px`로 바뀐 것까지 확인.

버전 94/0.94.0. 검증: (1) `node --check`로 수정된 JS 구문 검증 통과
(2) Playwright로 그룹 5개 모두 올바른 순서/소제목으로 렌더링되는지,
Debug 섹션이 여전히 별도로 정상 노출되는지 스크린샷 확인 (3) 언어
모달을 실제로 열고-日本語 선택-적용까지 전체 플로우를 Playwright로
실행, `localStorage`에 저장된 `settings.language`가 실제로 `'ja'`로
바뀐 것까지 확인 (4) 배지 CSS 버그는 위 설명대로 computed style 직접
비교로 확인. 콘솔 에러 0건. 순수 JS/CSS 변경이라 네이티브 빌드와 무관.

## v0.95 — 아이콘 재제작, 데이터 내보내기 확인 모달, 리마인더 라디오 재구성

v0.94 직후 director: "1. 테마, 광고제거, 아이콘 수정 / 2. 일일
리마인더도 모달로 변경 왠만하면 다 모달이 뜨도록 변경."

**(1) 테마/광고 제거 아이콘 수정**: 실제로 21px 크기로 렌더링된 걸
확대해서 직접 확인 -- 테마의 기존 4방향 점 아이콘은 십자가/타겟처럼
보이고, 광고 제거의 슬래시 친 사각형은 "비디오 금지" 아이콘처럼
보여서 둘 다 즉각 알아보기 힘들다는 지적이 타당함을 직접 확인.
테마는 8방향 광선이 있는 정석적인 해 모양으로, 광고 제거는 방패+
체크마크(대부분의 광고 차단 도구가 쓰는 "보호됨" 조합, 작은
크기에서도 읽기 쉬움)로 교체.

**(2) "왠만하면 다 모달" -- 범위 확인**: 일일 리마인더가 이미 시트+
버튼 적용 방식이었는데 director가 재지적한 이유를 직접 물어봄 --
"애시당초 저걸 끈다고 알림을 물리적으로 끌 수 있음? 할라면 라디오
버튼으로 하던가, 설정이 너무 복잡해 보이니까 그룹별로 모달을 만들던가
해야되지 않을까?" 두 갈래 질문이라 director에게 방향을 확인: (a)
리마인더 시트를 라디오 버튼 on/off로 명확하게 재구성 (b) 그룹 전체를
하나의 모달로 묶는 더 큰 재구성 -- "둘 다 (라디오 먼저, 그룹 모달은
다음에)"로 결정, 이번 버전은 (a)만 적용.

끄면 실제로 알림이 꺼지는지도 코드로 직접 확인(추측 아님):
`ReminderScheduler.cancel()`은 `AlarmManager.cancel()`, 
`IncidentCheckScheduler.cancel()`은 `WorkManager.cancelUniqueWork()`를
호출 -- 끄면 이 앱이 예약한 알림(매일 알림 + 백그라운드 다건 사건
체크)이 전부 실제로 취소됨. 다만 이건 "이 앱이 스스로 거는 알림"만
제어하는 것이고, OS 자체의 알림 권한(기기 설정에서 전체 차단)은
별개("알림 권한" 행이 다룸) -- 이 구분을 시트 설명 문구에도 추가.

**리마인더 시트 재구성**: 기존엔 켜짐 상태에 따라 버튼 라벨만
"켜기"/"저장"으로 바뀌고 "끄기" 버튼이 조건부로 나타나는 구조라 on/off
상태가 명시적이지 않았음. `openLanguageSheet()`와 같은 라디오 패턴으로
교체 -- "알림 켜기"/"알림 끄기" 라디오 2개, 선택에 따라
`toggleReminderTimeEnabled()`가 시간 입력을 즉시 활성/비활성화,
"적용" 버튼 하나로 통일(`applyReminderSettings()`가 라디오 상태를 읽어
켜기/끄기 로직 분기). 기존 `saveReminderTime()`/`turnOffReminder()`
두 함수를 하나로 통합, 더 이상 쓰이지 않는 이름 정리.

**(3) 데이터 내보내기도 확인 모달 추가**: director가 복수 선택으로
지정 (광고 제거/구매 복원/알림 권한 등은 제외, 데이터 내보내기만
선택). `openResetConfirm()`과 같은 시트 틀을 재사용하되 위험 경고가
아닌 안내 문구 + `confirm` 버튼으로 구성. 기존 `exportBackupData()`는
그대로 두고 호출 지점만 `openExportConfirm()`을 거치도록 변경, 성공 후
`closeOverlay()` 추가.

**실제로 발견한 버그 (Playwright로 직접 확인)**: 리마인더 시트의 시간
입력창이 `disabled`가 돼도(JS로 `.disabled===true` 확인됨) 시각적으로
전혀 달라 보이지 않음 -- 인라인 `background:#fff`가 브라우저 기본
disabled 흐림 효과를 덮어쓰고 있었음. "켜기"/"끄기" 전환 전후
스크린샷을 나란히 보고 나서야 발견, `.reminder-time-input:disabled
{opacity:.45}` 추가로 해결.

버전 95/0.95.0. 검증: (1) `node --check`로 구문 검증 통과 (2)
Playwright로 테마/광고 제거 아이콘을 3배 확대해 실제로 더 선명하게
보이는지 확인 (3) 데이터 내보내기 탭 -> 확인 시트 -> 내보내기까지
전체 플로우 확인 (4) 리마인더 시트: "알림 켜기"/"알림 끄기" 라디오
전환 시 시간 입력 활성/비활성이 올바르게 바뀌는지, "끄기" 적용 후
`localStorage`의 `dailyReminder`가 실제로 `false`가 되는지 확인, 활성/
비활성 상태의 시각적 차이(흐림 효과)도 스크린샷으로 대조 확인. 콘솔
에러 0건 전 구간. 순수 JS/CSS 변경이라 네이티브 빌드와 무관.

## v0.96 — "테마" 항목 완전 제거

v0.95 아이콘 교체 직후 director: "테마가 굳이 필요할까?" -- 다른
테마로 전환할 계획이 없는 상태에서 "준비 중" 배지만 달린 죽은 행을
계속 노출시키는 게 의미가 있는지 질문. 직접 의견 제시: 당장 전환할
테마가 없다면 빼는 쪽이 설정 화면을 더 깔끔하게 만들고, 나중에 실제
테마 기능이 생기면 그때 다시 추가하면 된다고 답변. director 확정:
"일단 제거해줘 지금은 필요없을꺼같고 나중에 업뎃해달라고 하면
해주면되지."

**제거 범위**: `settings()`의 일반 그룹에서 테마 행 자체(`svgIcon
('theme')` 호출) 삭제. 더 이상 쓰이지 않게 된 `ICONS.theme`(v0.95에서
막 새로 그린 8방향 해 아이콘), `const soon`(배지 라벨 변수), `.soon-
badge` CSS 규칙까지 전부 정리 -- 쓰이지 않는 코드를 남겨두지 않음.
v0.94에서 추가했던 `.settings-row-text>span`의 자식 결합자(child
combinator) CSS 수정 자체는 그대로 유지(이제 `.soon-badge`라는 구체적
사례는 없어졌지만, `<b>` 안에 다른 배지가 또 들어갈 미래에도 같은
버그를 막아주는 더 안전한 선택자라 유지할 가치가 있음) -- 다만 그
근처 주석에서 더 이상 존재하지 않는 `.soon-badge`를 현재형으로
언급하던 부분을 과거형/정리된 설명으로 고쳐씀.

버전 96/0.96.0. 검증: (1) `node --check`로 구문 검증 통과 (2)
`ICONS.theme`/`.soon-badge`/`svgIcon('theme')` 등 관련 코드가 완전히
제거됐는지 grep으로 확인 (3) Playwright로 설정 화면 전체를 다시
스크린샷 -- "일반" 그룹이 언어/사용정보 접근 2개 행으로 줄어든 것,
나머지 그룹(알림/구매/데이터/정보)은 그대로인 것, 콘솔 에러 0건 확인.
순수 JS/CSS 변경이라 네이티브 빌드와 무관.

## v0.97 — 설정 화면 마지막 다듬기: 남은 PNG 아이콘 2개도 선 아이콘으로 통일

v0.96 직후 director: "좋아 괜찮은거같네 마지막으로 설정을 다듬고싶거든?
좀 깔끔하게." 열린 질문이라 추측으로 바로 손대지 않고, 먼저 현재
화면을 고해상도로 다시 스크린샷해서 직접 눈으로 검토.

실제로 발견한 문제: `언어`/`알림 권한` 두 행만 여전히 기존 브랜드
PNG(`icon_language.png`/`icon_notification.png`)를 쓰고 있었는데, 이
두 PNG는 자체적으로 굵은 원형 테두리 + 두꺼운 선을 갖고 있어서, v0.93
이후 추가된 나머지 8개의 얇은 선(2px stroke) SVG 아이콘과 나란히 놓고
확대해서 보니 눈에 띄게 더 "무거워" 보임 -- 테마 행이 빠지면서 이
불일치가 더 도드라짐. 사진으로 직접 확인한 구체적 문제라 추가 질문
없이 바로 수정.

**수정**: `ICONS` 객체에 `language`(원+적도선+세로 타원 자오선)와
`notification`(종 모양+아래쪽 추 곡선) 두 개를 같은 2px 선 스타일로
새로 추가, `imgIcon()` 헬퍼와 그 호출(`imgIcon('language')`/
`imgIcon('notification')`)을 전부 `svgIcon(...)`으로 교체. 더 이상
쓰이지 않는 `imgIcon()` 함수 자체도 삭제. 기존 PNG 파일
(`icon_language.png`/`icon_notification.png`)은 그대로 둠 -- 다른
곳(언어 토글 등)에서 참조하지 않는지 확인 후, 설정 화면에서만 참조를
끊음.

결과: 설정 화면의 모든 아이콘(10개 행 전부)이 완전히 같은 선 굵기/
스타일로 통일됨 -- PNG와 SVG가 섞여있던 마지막 흔적 제거.

버전 97/0.97.0. 검증: (1) `node --check`로 구문 검증 통과 (2)
Playwright로 설정 화면 전체를 다시 고해상도 스크린샷, 언어/사용정보
접근 두 아이콘을 나란히 확대해서 선 굵기가 실제로 같아졌는지 육안
확인 (3) 전체 화면 재스크린샷으로 10개 행 전부 일관된 스타일인지
최종 확인, 콘솔 에러 0건. 순수 JS/CSS 변경이라 네이티브 빌드와 무관.

## v0.98 (되돌려짐, v0.99 참고) — 홈 화면 사건 아이콘 14종 시도

director가 "화면 하나하나 gui를 맞춰서가보자"고 한 뒤, 홈 화면에서
`iconFor()`가 14개 사건 타입 중 8개를 전부 같은 🐾 이모지로 뭉뚱그리는
문제를 발견하고, Settings 때와 같은 방식(2px 선 스타일 SVG)으로 14개
전부 새로 아이콘을 만들어 적용 -- 작업 중 HIDDEN 등급 배경에서 아이콘이
안 보이는 실제 대비 버그도 발견해 같이 고침. 스크린샷으로 director에게
공유하고 커밋까지 했으나, director가 바로 "이건 니가 임의로 만든
아이콘아니야?"라고 지적. "정확히 어떤 부분이 마음에 안 드세요?"라고
확인한 결과 -- "제가 임의로 아이콘을 만든 것 자체"가 문제라는 답변.

**받아들인 지적**: Settings의 언어/알림 같은 범용 UI 유틸리티 아이콘과
달리, 사건 타입 아이콘은 이 앱의 핵심 콘텐츠/브랜드 요소(TCG 카드
수집이라는 게임성의 정체성과 직결)라서, 코드 세션에서 손으로 뚝딱
만들어 넣고 판단을 구하는 방식 자체가 적절하지 않았음 -- 이런 종류의
결정은 director(또는 실제 아트 파이프라인)가 먼저 방향을 정해야 할
사안이었음. v0.98 커밋 전체를 `git revert`로 되돌림(코드/CSS/이 문서
항목까지 전부 원상 복구, `iconFor()`는 다시 6개 이모지 매핑 +
🐾 폴백으로).

**교훈**: 디자인/콘텐츠 성격의 결정은 "일단 만들어서 보여주고 판단을
구하는" 접근이 범용 UI 요소(아이콘 스타일 통일, 여백 조정 등)에는
맞았지만, 브랜드/게임 정체성에 가까운 요소(사건 타입을 상징하는
아이콘 자체)에는 맞지 않음 -- 다음부터는 이런 종류는 구현 전에 먼저
방향을 묻기.

버전 99/0.99.0 (코드 변경 없음, v0.98 되돌림 + 버전 번호만 전진).
검증: `node --check`로 구문 검증 통과, `iconFor()`가 정확히 v0.97
시점의 이모지 기반 구현으로 복원됐는지 확인.

## v0.100 — 홈 화면 상단 통계 4카드 꾸미기

v0.99 되돌림 직후 director: "홈화면 뭔가 허전해 보인단말이지." v0.98의
교훈을 바로 적용 -- 막연한 피드백을 추측으로 처리하지 않고 어느
부분인지, 어떤 방향인지 먼저 구체적으로 확인. "상단 통계 카드 4개
영역"과 "귀여운 앱인데 홈화면이 귀엽지 않다"는 두 가지를 지목.

방향을 고를 때도 "새 이미지를 만드는 것은 제외하고 이미 앱에 있는
요소만 써서"라고 명시적으로 제한을 걸고 복수 선택 질문 -- director가
(1) 등급별 색상툴 입히기 (2) 발자국(🐾) 장식 추가 둘 다 선택.

**구현**: 새 그림/아이콘을 만들지 않고 기존 요소만 재사용.
`.normal`/`.rare`/`.epic`/`.legendary` 카드가 이미 쓰는 `--glow`
그라디언트 4개(각 카드의 은은한 하이라이트 오버레이용으로 이미
정의돼 있던 것)를 `:root`에 `--glow-normal`/`--glow-rare`/
`--glow-epic`/`--glow-legend`로 그대로 복사해 `.mini-stat` 4장에
순서대로 적용(앱 실행=normal 톤, 사용=rare 톤, 잠금해제=epic 톤,
사건=legend 톤 -- 사건 등급과는 무관한 순수 장식용 매핑). 각 카드
우측 상단에 헤더("또 열었네?🐾")가 이미 쓰고 있는 🐾 이모지를 작게,
흐리게(`opacity:.35`) 장식으로 추가.

**예방한 버그**: 발자국 장식 span을 `.mini-stat`의 직계 자식으로
추가하면서, 바로 전 v0.94에서 겪었던 것과 똑같은 CSS 명시도 문제가
또 발생할 뻔함 -- 기존 `.mini-stat>span{font-size:11px;color:var(
--muted)}` 규칙(자식 결합자, 명시도 0,1,1)이 단일 클래스
`.mini-paw`(명시도 0,1,0)보다 높아서 발자국의 `font-size:13px`를
덮어씀. 이번엔 실제로 깨지는 걸 보고 나서 고친 게 아니라, 같은 실수
패턴임을 미리 알아채고 `.mini-stat .mini-paw`(클래스 2개, 명시도
0,2,0)로 미리 좁혀서 예방.

버전 100/0.100.0. 검증: (1) `node --check`로 구문 검증 통과 (2)
Playwright로 통계 4카드만 확대 스크린샷 -- 4가지 파스텔 톤과 발자국
장식이 의도대로 보이는지, 숫자/라벨 가독성에 문제 없는지 확인 (3)
홈 화면 전체 재스크린샷으로 레이아웃 회귀 없음 확인, 콘솔 에러 0건.
director에게 스크린샷 공유, 피드백 반영해 커밋. 순수 JS/CSS 변경이라
네이티브 빌드와 무관.

## v0.101 — 히어로 배너 제목 단어 중간 줄바꿈 버그 수정

director: "오늘, 뭔가 수상한걸 찾았어요 가써져있는 배너도
수정하고싶은데." 어느 부분을 고치고 싶은지 확인한 결과 -- "문자의
크기, 똑같은 배경, 모니가 매일 똑같은 자세 등등 뭔가 상호작용도
되면 좋겠고 아이디어가 있으면 제안해줬으면 함." 여러 항목이 섞여
있어서, 실제 화면을 다시 살펴보고 에셋 폴더를 확인해 구체적인 재료를
찾음: `visual/backgrounds/`에 `bg_room_day.webp`(현재 사용 중)
외에도 `bg_room_night.webp`/`bg_city_night.webp`가 이미 있지만 전혀
안 쓰이고 있었고, `visual/character/basic/`의 모니 포즈 3종
(default/phone/read_file) 중 히어로는 항상 phone 포즈로 고정돼
있었음. 새 그림을 만들지 않고도 시간대별 배경 전환, 모니 포즈 순환,
`heroGreeting()`에 이미 있는 랜덤 멘트 풀을 탭 상호작용에 재사용하는
등 몇 가지 구체적인 제안을 director에게 전달, 결정 대기 중.

그 중 "문자의 크기" 지적은 바로 눈으로 확인 가능한 실제 버그였음 --
히어로 제목 "오늘, 뭔가 수상한 걸 찾았어요."가 좁은 텍스트 컬럼
(모니 이미지+패딩이 공간을 많이 차지)에서 단어 경계가 아니라
음절 중간에서 줄바꿈돼 "찾았\n어요."처럼 부자연스럽게 쪼개짐 --
브라우저가 한글/일본어 같은 CJK 텍스트를 기본적으로 음절 단위로
줄바꿈하기 때문. `word-break:keep-all`(한글/일본어 텍스트의 표준
해결책 -- 실제 띄어쓰기가 있는 지점에서만 줄바꿈)을 `.hero h2`/
`.hero p`에 추가해 해결. 이건 director의 결정이 필요한 콘텐츠/
상호작용 아이디어와 무관한 순수 타이포그래피 버그라 바로 수정.

버전 101/0.101.0. 검증: (1) `node --check`로 구문 검증 통과 (2)
Playwright로 히어로 배너를 확대 스크린샷 -- "오늘, 뭔가 수상한 걸"
"찾았어요."로 올바른 단어 경계에서 줄바꿈되는 것 확인, 콘솔 에러
0건. 순수 CSS 변경이라 네이티브 빌드와 무관. 배경/포즈/상호작용
제안은 director 결정 대기 중, 이번 버전에는 미포함.

## v0.102 — 히어로 배너: 시간대별 배경, 모니 포즈 순환, 탭 상호작용

v0.101에서 제안한 세 가지(배경 전환/모니 포즈 순환/탭 상호작용)에
director: "좋네 그렇게 해줘" -- 전부 승인, 구현.

**시간대별 배경**: `heroBgClass()`가 `new Date().getHours()`로 낮
(06-17시)/저녁(18-21시)/심야(22-05시) 3구간을 판정해 `.hero-day`/
`.hero-dusk`/`.hero-night` 클래스를 반환, 각각 기존에 안 쓰이고
있던 `bg_room_day.webp`/`bg_room_night.webp`/`bg_city_night.webp`를
연결. 기존 하드코딩된 `.hero{background-image:...bg_room_day...}`
단일 규칙을 3개 클래스 기반 규칙으로 분리.

**모니 포즈 순환**: `heroPose()`가 `heroGreeting()`과 같은 날짜 기반
인덱스(`Math.floor(Date.now()/86400000)`)로 기존 3개 포즈
(moni_phone/moni_default/moni_read_file)를 순환 -- 하루 안에서는
고정(재렌더링 시 깜빡임 없음), 날짜가 바뀌면 자동으로 달라짐. 히어로가
항상 phone 포즈로 하드코딩돼 있던 것을 교체.

**탭 상호작용**: 히어로의 모니 이미지에 `onclick="tapMoni()"` 추가,
탭하면 `heroGreeting()`의 일반 멘트 풀(`HERO_QUIP_POOL`로 분리해
공용화 -- 배너 자체가 쓰는 것과 똑같은 소스)에서 무작위로 한 줄을
뽑아 기존 `toast()`로 보여줌. 새 문구를 따로 쓰지 않고 이미 있는
문구 풀을 재사용(director가 "새 이미지 말고 기존 요소로"라고 했던
v0.100의 원칙을 텍스트에도 그대로 적용). 탭 피드백은 기존
`:active{transform:scale(.97)}` 공용 선택자 목록에 `.hero-moni`를
추가해 다른 탭 가능 요소들과 동일한 눌림 효과를 받도록 함.

버전 102/0.102.0. 검증: (1) `node --check`로 구문 검증 통과 (2)
Playwright에서 `Date`를 모킹해 10시/19시/1시 세 시간대로 각각
렌더링 -- 낮(방 안, 밝음)/저녁(방 안, 창밖 야경)/심야(도시 야경)
배경이 올바르게 갈리는 것을 스크린샷으로 확인 (3) 모니 이미지를
실제로 클릭해 `HERO_QUIP_POOL`의 한 줄이 토스트로 뜨는 것까지 확인,
콘솔 에러 0건. 순수 JS/CSS 변경이라 네이티브 빌드와 무관.

## v0.103 — 모니 포즈: 날짜 기준 → 앱 열 때마다

v0.102 스크린샷을 본 director: "캐릭터는 다 똑같은데?" -- 세
스크린샷을 전부 같은 날(시간만 다르게) 찍어서 보여준 탓에 실제로는
날짜 기준으로 도는 포즈 로직이 안 바뀌는 것처럼 보였음. 날짜를
바꿔가며 다시 테스트해 phone→default→read_file로 정상 순환하는 걸
스크린샷으로 증명. 그 뒤 director: "열때 마다 바뀌는게 좋을껄" --
하루에 한 번이 아니라 앱을 열 때마다 바뀌었으면 함.

`heroPose()`의 날짜 기반 인덱스(`Math.floor(Date.now()/86400000)%3`)를
제거하고, 스크립트가 평가되는 시점(=앱/웹뷰가 새로 로드될 때, 매
리렌더링마다가 아님)에 한 번만 무작위로 포즈를 고르는
`HERO_POSE_SESSION` 최상위 상수로 교체. `cases()`는 여러 이유로 자주
재렌더링되는데(다른 탭 전환 후 복귀, 토스트 등 무관한 상태 변화),
매 재렌더링마다 새로 뽑으면 포즈가 제멋대로 깜빡이는 것처럼 보일
것이므로, "앱을 세션 동안 열어두는 중에는 고정, 다음에 다시 열 때
바뀜"으로 설계.

버전 103/0.103.0. 검증: (1) `node --check`로 구문 검증 통과 (2)
Playwright로 브라우저 탭을 6번 새로 열어 매번 `.hero-moni` 이미지
src를 확인 -- 3가지 포즈가 골고루 무작위로 나오는 것 확인 (3) 같은
로드 안에서 탭을 records로 갔다가 cases로 돌아와도 포즈가 그대로
유지되는지 확인(세션 내 고정 동작 검증), 콘솔 에러 0건. 순수 JS
변경이라 네이티브 빌드와 무관.

## v0.104 — 화면별 GUI 점검 2차: 기록 화면 통계 6칸 꾸미기

홈 화면 작업을 마친 뒤 director: "기록쪽 화면도 점검 할까." 기록
화면을 스크린샷으로 점검한 결과 -- 홈의 통계 4칸은 v0.100에서 막
색상+발자국 처리를 했는데, 기록 화면의 통계 6칸(사용 시간/앱 실행/
앱 전환/잠금 해제 세션/사용 앱/심야 사용)은 여전히 흰 배경 그대로라
두 화면이 서로 안 어울리는 것을 발견. "가장 오래 본 앱" 목록도
아이콘 없이 텍스트만 있어 밋밋하다는 점도 같이 지적했으나, 어느 걸
먼저 할지 확인 -- director가 통계 6칸 쪽을 선택.

**구현**: v0.100에서 만든 `--glow-normal`/`--glow-rare`/`--glow-epic`/
`--glow-legend` 4개를 그대로 재사용 -- 6칸이라 4색을 순환
(index%4번째 색, 5/6번째 칸은 1/2번째 색 재사용). 각 칸에 동일한
🐾 장식도 추가. `.stats`/`.stat` CSS와 `records()`의 `rows.map(...)`
렌더링 부분을 수정.

**예방한 버그**: 이번에도 기존 `.stat span{font-size:11px;color:var(
--muted)}`가 자손 선택자라 새로 추가한 발자국 span까지 덮어쓸 뻔함 --
v0.94/v0.100에서 두 번 겪은 것과 똑같은 패턴. 이번엔 CSS를 작성하는
단계에서 바로 `.stat>span`(자식 결합자)과 `.stat .stat-paw`(클래스 2개)
로 명시도를 미리 맞춰서 전혀 깨지지 않고 한 번에 통과.

버전 104/0.104.0. 검증: (1) `node --check`로 구문 검증 통과 (2)
Playwright로 통계 6칸만 확대 스크린샷 -- 4가지 톤이 번갈아 적용되고
발자국이 전부 제대로 보이는지 확인 (3) 기록 화면 전체 재스크린샷으로
레이아웃 회귀 없음 확인, 콘솔 에러 0건. 순수 JS/CSS 변경이라 네이티브
빌드와 무관. "가장 오래 본 앱" 목록 꾸미기는 다음 차례로 남겨둠.

## v0.105 — "가장 오래 본 앱" 목록: 순위 메달 + 상대 막대그래프

v0.104 다음, director: "가장 오래 본 앱도 좀 꾸미고 싶은데 아이디어
있음?" 새 이미지 없이 가능한 안 3개(순위 메달/상대 막대그래프/카드형+
통계카드 색상 통일)를 제시, director가 메달+막대그래프를 선택하면서
"색상을 주는것도 좋은데 굳이 통계카드와 통일은 안시켜도 됨 그대신
앱에 분위기와는 맞게 해줬으면 해"라고 구체화 -- 즉 v0.100/v0.104의
rarity 색 팔레트를 그대로 가져오지 말고, 앱의 기본 톤에 맞는 새로운
선택을 하라는 주문.

**구현**: 순위 1~3위는 숫자 대신 🥇🥈🥉 메달 이모지로 표시(4위부터는
기존처럼 "4." 숫자). 각 행에 `.record-app-bar`(절대 위치, 텍스트
뒤에 깔리는 막대)를 추가 -- 너비는 그 앱의 사용시간을 1위 앱 사용시간
대비 비율로 계산(최소 6%로 하한을 둬서 아주 작은 값도 완전히
사라지지 않게 함). 색은 통계카드의 rarity 팔레트 대신, 앱이 이미
`:root`에 갖고 있는 `--brown`(#9C7A5D, 핵심 브랜드 액센트 컬러)을
반투명 그라디언트(왼쪽 22% 불투명 -> 오른쪽 3%)로 재사용 -- 새 색을
전혀 만들지 않음.

**사소한 디버깅**: 첫 스크린샷에서는 막대가 거의 안 보였는데, 실제
버그가 아니라 전체 화면 축소 스크린샷의 해상도가 낮아서 22% 불투명도
수준의 미세한 그라디언트가 육안으로 잘 안 보였던 것 -- 해당 영역만
3배 확대해서 크롭해보니 1/2/3위 막대가 각각 올바른 비율
(100%/약 70%/약 34%)로 정확히 그려지고 있음을 확인.

버전 105/0.105.0. 검증: (1) `node --check`로 구문 검증 통과 (2)
`.record-app-bar`의 실제 렌더링 좌표/크기를 `getBoundingClientRect()`로
직접 확인 (3) 해당 영역만 3배 확대 크롭한 스크린샷으로 메달과 막대
비율이 데이터와 일치하는지 육안 확인, 콘솔 에러 0건. 순수 JS/CSS
변경이라 네이티브 빌드와 무관.

## v0.106 — "가장 오래 본 앱" 막대그래프 색상 재작업: 홀로그램 레인보우 그라디언트

v0.105 공유 후 director: "메달 좋은데 막대그래프도 좋은데 색상이
역시 별로다 뭔가 좀 더 이펙트나 화려하게 했으면 좋겠는데" -- `--brown`
기반의 수수한 그라디언트가 기대만큼 화려하지 않다는 피드백.

**검토**: 기존에 이미 존재하는 `.holo-canvas`/`createCardHolo()`
(TCG 카드 상세뷰에서 기울기/드래그로 반응하는 인터랙티브 Canvas 2D
홀로그램 이펙트)를 그대로 재사용할지 검토했으나, 작은 목록 행 하나를
꾸미기엔 과한 시스템이라 판단 -- 그 대신 같은 홀로그램 비주얼
언어에서 색상 데이터만 가져오기로 함.

**구현**: `holoSpectrum()`의 default 케이스가 쓰는 7색 배열
(`#7542DD`/`#48B4ED`/`#89E6D7`/`#D78CE4`/`#9770E8`/`#5BD2DF` 등, 카드
홀로포일 이펙트에 이미 쓰이던 기존 팔레트)을 그대로 가져와
`.record-app-bar`의 배경을 단색 `--brown` 그라디언트에서 레인보우
`linear-gradient`로 교체. `background-size:300% 100%`에 `animation:
recordBarShine 5s linear infinite`로 배경 위치를 좌->우로 순환시켜
움직이는 홀로그램 느낌을 줌. 새 색상은 전혀 만들지 않고 앱이 이미
갖고 있는 팔레트만 재사용.

**검증한 가독성 문제**: 애니메이션을 고정 프레임(`animation:none`,
`background-position:0% 0%`)으로 멈춘 뒤 그라디언트의 가장 짙은
보라색 구간 위에서도 막대 위에 겹쳐지는 텍스트(앱 이름/사용시간)가
잘 읽히는지 확인 -- `opacity:.5`로 텍스트 대비가 유지됨을 확인.

버전 106/0.106.0. 검증: (1) `node --check`로 구문 검증 통과 (2)
Playwright로 애니메이션이 재생 중인 상태와, 고정 프레임으로 멈춘
상태 양쪽을 확대 스크린샷으로 확인 (3) director에게 스크린샷을
먼저 공유해 강도/속도가 적절한지 확인 후 "그래 괜찮은거 같아" 승인
받음, 콘솔 에러 0건. 순수 JS/CSS 변경이라 네이티브 빌드와 무관.
director의 "빌드는 괜찮다고 할 때까지 하지 마" / "한 번에 묶어서
진행, 토큰 아깝다" 지시에 따라 이번 버전은 커밋/푸시만 하고 CI
빌드(`actions_run_trigger`)는 트리거하지 않음.

## v0.107 — 화면별 GUI 점검 3차: 보관함 화면 (잠금 카드 장식)

Settings/Home/Records에 이어 director: "다음 화면도 점검해보자".
보관함(사건 보관함) 화면을 스크린샷으로 점검 -- 예전에 "카드 아트가
비어 보인다"고 의심했던 이슈는 실제로는 재현되지 않음을 확인(발견된
카드는 전부 실제 일러스트가 정상적으로 들어감). 대신 director가 직접
짚은 두 포인트: (1) 상단 "발견 진행도" 바가 밋밋한 단색 그라디언트
그대로, (2) 미발견 "???" 카드가 아무 장식 없는 평범한 회색 박스.

**잠금 카드 (이번 버전에서 적용, 둘 다 적용 확정)**:
- `.lock-paw`: 기존 통계 카드(`.mini-paw`/`.stat-paw`)에 쓰던 것과
  동일한 🐾 글자를 잠금 카드 우측 상단에 추가, 은은한 pulse 애니메이션
  (`lockPawPulse`)으로 살짝 움직이게 함 -- 새 이미지/색상 전혀 없이
  기존 장식 모티프만 재사용.
- `lockShimmer`: 기존 `.archive-card.locked:after`의 반투명 어두운
  오버레이를 대각선으로 지나가는 밝은 빛 그라디언트로 바꿔서, 3.6초
  주기로 은은한 반짝임이 스쳐 지나가도록 함 -- "뭔가 숨겨져 있다"는
  느낌을 주는 순수 CSS 애니메이션, 새 이미지 없음.
- v0.94/v0.100/v0.104에서 반복됐던 CSS 명시도 버그 패턴을 이번에도
  선제적으로 방지: `.archive-card span{font-size:11px;color:var(
  --muted)}`라는 기존 자손 선택자가 새 `.lock-paw`를 덮어쓸 수 있어서,
  처음부터 `.archive-card .lock-paw`(클래스 2개, 명시도 0,2,0)로
  작성해 자손 선택자(0,1,1)를 이김.

**발견 진행도 바 (보류)**: 레인보우 샤인(v0.106 막대그래프 재사용)과
골드 스윕(기존 블루-퍼플-골드 그라디언트 위에 대각선 하이라이트
스윕 추가) 두 안을 만들어 director에게 비교 스크린샷으로 공유,
어느 쪽으로 갈지 아직 답변 대기 중 -- 이번 버전에는 포함하지 않음.

버전 107/0.107.0. 검증: (1) `node --check`로 구문 검증 통과 (2)
Playwright로 보관함 전체 화면 재스크린샷 + 잠금 카드 영역만 확대
크롭해 발자국/반짝임이 의도대로 렌더링되는지 확인, 콘솔 에러 0건.
순수 JS/CSS 변경이라 네이티브 빌드와 무관. director의 standing
지시에 따라 커밋/푸시만 하고 CI 빌드는 트리거하지 않음.

## v0.108 — 발견 진행도 바: 골드 스윕 확정 적용

v0.107에서 보류했던 "발견 진행도" 바 건. 레인보우 샤인(A)과 골드
스윕(B) 두 안을 비교 스크린샷으로 공유, director가 "B로 가자"로
선택.

**구현**: 기존 블루-퍼플-골드(`#7ABEFF`→`#A56CFF`→`#FFD166`)
그라디언트는 그대로 유지 -- 바의 정체성 자체는 바꾸지 않음. 대신
`.bar>i`에 `position:relative;overflow:hidden`을 추가하고, 그 위에
`:after` 의사요소로 대각선 흰 하이라이트(`barSheen`)가 2.6초 주기로
왼쪽에서 오른쪽으로 스쳐 지나가도록 함. 바가 이미 골드(#FFD166)로
끝나는 점이 100% 완성 배너(--legend, 같은 골드 계열)를 은은히
예고하는 느낌과 잘 맞아 레인보우보다 이 바에 더 어울린다고 판단.
새 색상은 전혀 만들지 않고, 흰색 반짝임만 추가.

버전 108/0.108.0. 검증: (1) `node --check`로 구문 검증 통과 (2)
Playwright로 애니메이션 중 서로 다른 두 프레임을 스크린샷해 반짝임이
실제로 움직이는지 확인, 콘솔 에러 0건. 순수 JS/CSS 변경이라 네이티브
빌드와 무관. director standing 지시에 따라 커밋/푸시만 하고 CI
빌드는 트리거하지 않음. 이것으로 보관함 화면 점검 완료.

## v0.109 — 화면별 GUI 점검 4차: 카드 상세 화면 "CASE #" 태그 대비 버그 수정

director: "카드 상세 화면도 점검해보자". HIDDEN/EPIC/NORMAL 세 등급
스크린샷을 먼저 공유 -- 이 화면은 이미 등급별 프레임/메달리온/홀로
캔버스/foil 타이틀까지 다 갖춰진 가장 완성도 높은 화면이라 판단해
director에게 "특별히 거슬리는 곳 있냐"고 확인. director가 정확히
짚은 버그: "case가 히든은 없고 에픽은 하얀색이고 등등?" -- EPIC/
HIDDEN 카드의 "CASE #xxxx" 태그가 거의 안 보임.

**원인 분석**: `.tcg-info`(카드 하단 정보 패널) 안의 "CASE #" 텍스트가
`--tcg-chip:${pal.chip}`를 글자색으로 쓰고 있었음. 그런데
`pal.chip`(`tcgPalette()`)은 원래 이 디자인의 소스 오브 트루스인
네이티브 `ShareCardRenderer.kt`에서 "등급 배지 알약(필 배경)" 위에만
올라가는 전용 텍스트색으로 설계된 값 -- 예를 들어 EPIC의
`chipTextColor`는 흰색인데, 이건 EPIC 전용의 보라색 필 배경(`pal.glow`)
위에 올라갈 때만 읽히는 색임. 웹 버전은 그 배경 필 없이 `pal.chip`
색만 그대로 `.tcg-info` 패널(연보라) 위에 얹어서 썼기 때문에 흰 글자가
거의 안 보였고, HIDDEN은 `chip`값(#061C22, 거의 검정)이 HIDDEN 패널
자체(#0A1E30, 짙은 남색)와 명도가 거의 같아 사실상 안 보였음.

정작 `ShareCardRenderer.kt`의 진짜 "CASE #" 태그(`caseBox` 블록,
line 308-329)는 전혀 다른 색 조합을 씀: 배경 없는 외곽선 박스(테두리색
= `pal.glow`), 글자색 = `pal.text`(각 패널과 항상 대비되도록 설계된
값). 웹 버전이 이 설계를 따르지 않고 엉뚱한 변수(`pal.chip`)를 가져다
쓴 게 버그의 본질.

**수정**: `.tcg-chip`을 네이티브와 동일하게 맞춤 -- 글자색은 이미
`.tcg-info`에 내려오고 있는 `--tcg-text`(=`pal.text`)를 그대로
상속받게 하고, `--tcg-chip` 변수는 텍스트색에서 테두리색으로 역할을
바꿔 `pal.glow`를 흘려보냄. CSS에 `border:1.5px solid var(--tcg-chip)`
+ `padding`/`border-radius`를 추가해 외곽선 알약 모양으로 변경(기존엔
테두리도 배경도 없는 맨 텍스트였음). `align-self:flex-start`/
`width:fit-content`로 flex 부모(`.tcg-info`) 안에서 전체 폭으로
늘어나지 않고 원래 알약 크기만큼만 차지하도록 함.

버전 109/0.109.0. 검증: (1) `node --check`로 구문 검증 통과 (2)
Playwright로 NORMAL/RARE/EPIC/LEGENDARY/HIDDEN 5개 등급 전부
`.tcg-info` 영역만 스크린샷해 모든 등급에서 "CASE #" 태그가 패널과
대비되는 테두리 알약으로 또렷이 보이는지 확인, 콘솔 에러 0건. 순수
JS/CSS 변경이라 네이티브 빌드와 무관 -- 네이티브 `ShareCardRenderer.kt`
자체는 원래부터 버그가 없었으므로 Kotlin 코드는 건드리지 않음.
director standing 지시에 따라 커밋/푸시만 하고 CI 빌드는 트리거하지
않음.

## v0.110 — 카드 상세: 그림-텍스트박스 사이 여백 축소 (웹만 우선 수정)

director: "전체적으로 그림과 텍스트박스에 여백이 안생기게 할수는
없나?" -- 상세화면 전체 재스크린샷을 보고 다시 확인한 지적.

**조사**: `.tcg-art`(top:20.5%, height:40.4%, bottom 60.9%)와
`.tcg-info`(top:72.7%)의 퍼센티지 값을 네이티브 `ShareCardRenderer.kt`
의 `CardLayout.ART`/`CardLayout.INFO` 픽셀 좌표(1536 높이 기준
315-935 / 1116-1385)와 대조한 결과 정확히 일치 -- 지금 보이는 약
11.8% 여백은 웹만의 실수가 아니라, 실제 공유되는 카드 PNG에도 이미
똑같이 들어가 있는 "확정된" 공식 카드 레이아웃이었음. v0.109의
CASE# 칩 버그와 달리 이번 것은 "웹이 네이티브 디자인에서 벗어난
사례"가 아니라는 점을 director에게 먼저 설명.

**director 결정**: 웹(앱 내 상세화면)만 우선 고치고, 네이티브 공유
이미지는 나중에 별도로 맞추기로 함 -- 그 동안은 앱에서 보는 카드와
실제 공유되는 이미지가 서로 다르게 보일 수 있다는 점을 인지한 상태.
그래서 `ShareCardRenderer.kt`의 `CardLayout.ART`/`INFO`는 이번
버전에서 의도적으로 건드리지 않음 (추후 후속 작업으로 남김).

**구현**: `.tcg-info`의 위치/크기는 그대로 두고, `.tcg-art`의 height만
40.4% → 49.5%로 늘려서(바닥 60.9% → 70%) 예전의 11.8% 여백을 약
2.7%의 작은 간격으로 줄임 -- 그림이 더 커지고 빈 공간이 대부분
그림으로 채워짐. `revealScreen()`(앱 켤 때 뜨는 "오늘의 사건 발견!"
카드)도 동일한 `.tcg-art`/`.tcg-info` 클래스를 그대로 재사용하는
구조라 이 CSS 한 번의 수정으로 두 화면 모두에 반영됨.

버전 110/0.110.0. 검증: (1) `node --check`로 구문 검증 통과 (2)
Playwright로 5개 등급(NORMAL/RARE/EPIC/LEGENDARY/HIDDEN) 전체 상세
화면 재스크린샷, 그림이 커지고 여백이 줄어든 것을 확인, 콘솔 에러
0건. 순수 JS/CSS 변경, 네이티브 Kotlin 코드는 건드리지 않음(의도적).
director standing 지시에 따라 커밋/푸시만 하고 CI 빌드는 트리거하지
않음. 네이티브 공유카드 레이아웃을 맞추는 후속 작업이 남아있음.

## v0.111 — 네이티브 공유카드 레이아웃을 v0.110 웹 수정에 맞춤

director: "공유카드도 다 적용시켜주고". v0.110에서 웹만 먼저 고치고
의도적으로 남겨뒀던 네이티브 공유카드(`ShareCardRenderer.kt`) 레이아웃
후속 작업.

**구현**: `CardLayout.ART`(`RectF(103f, 315f, 919f, 935f)`)의 `bottom`
값만 1075로 변경 -- `left`/`top`/`right`와 `CardLayout.INFO`는 그대로.
계산: 웹 CSS `.tcg-art{height:49.5%}`(bottom 70%)를 1536 높이 기준
픽셀로 환산하면 `315 + 1536*0.495 ≈ 1075`로 웹과 정확히 일치. 이
rect는 아트 일러스트 cover-fit 클리핑에만 쓰이고 다른 하드코딩된
의존(예: 935라는 숫자를 다시 참조하는 코드)이 없음을 먼저 grep으로
확인한 뒤 수정.

**검증의 한계(투명하게 기록)**: 이 샌드박스는 Android SDK/Google
Maven 저장소에 네트워크 접근이 막혀 있어(`gradle :app:compileDebugKotlin`
시도 결과 AGP 플러그인 자체를 못 받아옴) 로컬 컴파일 확인이
불가능했음. 한 줄짜리 숫자 리터럴 변경이라 육안 검토로는 문법 오류
가능성이 낮다고 판단했지만, 실제 컴파일 성공 여부는 다음 번 CI
빌드(director 승인 후)에서만 확정적으로 확인 가능 -- "확인됨"이
아니라 "육안 검토만 했고 아직 컴파일 미확인"이라고 명시해 둠.

버전 111/0.111.0. 네이티브 Kotlin 변경 1건(주석 포함), 웹 파일은
APP_VERSION 숫자만 갱신. director standing 지시에 따라 커밋/푸시만
하고 CI 빌드는 트리거하지 않음 -- 따라서 이 변경의 실제 컴파일 검증은
미완료 상태로 남아있고, 다음 CI 실행 시 반드시 확인 필요.

## v0.112 — 앱 전체 폰트를 메이플스토리체로 교체 (웹 + 네이티브 공유카드)

director: "폰트좀 귀여운폰트로 교체해주면 안될까?" -- v0.98 때 확립된
"브랜드/콘텐츠 비주얼 요소는 임의로 정하지 않고 먼저 묻는다" 원칙에
따라 바로 고르지 않고 한/일 한글 다 지원되는 무료 상업용 폰트 후보
4개(메이플스토리체/배민 주아체/카페24 써라운드체/개구체)를 실제 앱
문구로 렌더링한 미리보기를 만들어 공유, director가 "A가 제일
나은거같은데"로 메이플스토리체 선택.

**폰트 소싱**: 넥슨이 무료 상업용으로 공식 배포하는 폰트(noonnu.cc
확인), `fonts-archive/Maplestory` GitHub 미러에서 Light/Bold 두
웨이트를 받음 -- 웹용 woff2와 네이티브용 ttf 둘 다 받아둠.

**웹 적용**: `fonts/Maplestory-{Light,Bold}.woff2`를 에셋으로 번들
(런타임에 구글 폰트 CDN을 불러오는 방식이 아님 -- 이 앱은 오프라인
우선으로 `file://`에서 index.html을 로드하므로, 네트워크로 폰트를
받아오면 네트워크 없을 때 첫 렌더링이 깨지거나 느려짐). `@font-face`
2개 선언 후 `html,body`의 `font-family`를 `'Maplestory'` 우선으로
교체, 기존 Noto Sans KR/JP는 폴백으로 유지 -- 메이플스토리체가
한글/라틴 위주라 일본어 글리프가 없는데, 폰트 폴백은 글리프 단위로
자동 적용되므로 일본어 로케일 텍스트는 자동으로 Noto Sans JP로
그려져 별도 분기 코드 없이 정상 동작. 앱 곳곳의 `font-weight:800/900/
1000` 선언은 그대로 둠 -- 메이플스토리체가 정적 웨이트 2개(400/700)뿐이라
전부 다시 쓰는 대신 가장 가까운 실제 얼굴(Bold)에 매핑되도록 둠.
카드 상세/리빌 화면(`.tcg-title`/`.tcg-punch`/`.tcg-chip`)은 별도
font-family 지정이 없어 body 상속만으로 자동 적용 확인.

**네이티브 공유카드도 함께 적용**: director가 "공유카드도 다
적용되는거지?"라고 재확인 -- 실제 공유되는 PNG는 `ShareCardRenderer.kt`
가 Canvas로 직접 그리는 완전히 별도 파이프라인이라 CSS를 전혀 읽지
않음을 설명하고 바로 맞춤. `app/src/main/res/font/maplestory_{bold,
light}.ttf`로 ttf 버전을 추가하고, 기존 `Typeface.create(Typeface.
SERIF/SANS_SERIF, ...)` 3곳을 `ResourcesCompat.getFont(context, R.font.
maplestory_bold/light)`로 교체(폰트 로드 실패 시에만 기존 시스템
폰트로 안전하게 폴백). 광고(`AdManager.kt`)의 `Typeface.BOLD` 설정은
서드파티 광고 콘텐츠 영역이라 건드리지 않음.

**검증의 한계(투명하게 기록, v0.111과 동일한 사유)**: 네이티브 Kotlin
변경(`ResourcesCompat`/`R.font` 참조)은 이 샌드박스에 Android SDK
접근이 없어 로컬 컴파일 확인이 불가능 -- 리소스 파일명 규칙(소문자+
언더스코어)과 import 경로를 육안으로 재확인했지만, 실제 컴파일
성공은 다음 CI 빌드에서 확정 필요.

버전 112/0.112.0. 검증: (1) `node --check`로 웹 스크립트 구문 검증
통과 (2) Playwright로 홈/설정 화면 재스크린샷, 메이플스토리체가
타이틀/본문 전반에 제대로 적용되고 레이아웃 깨짐이나 글자 잘림 없는
것을 확인, 콘솔 에러 0건 (3) 네이티브 쪽은 위 "검증의 한계" 항목대로
컴파일 미확인 상태. director standing 지시에 따라 커밋/푸시만 하고
CI 빌드는 트리거하지 않음.

## v0.113 — 화면별 GUI 점검 5차: 리빌 카드 배경 보강

director: "리빌 카드 화면도 보자" -- 폰트 적용된 리빌 화면("오늘의
사건 발견!")을 스크린샷으로 공유. 카드 자체는 좋다는 반응이었으나
"좋긴한데 뭔가 허~해"라는 지적. 어디가 허전한지 물으니 "전체적으로
배경이 심심함"으로 구체화.

**제안 3가지를 실제 스크린샷으로 비교**: (1) 기존 🐾/✨ 모티프를
여기저기 뿌려 둥실둥실 떠다니게 하는 장식 (2) 정지해 있던 배경
텍스처에 Ken Burns식 천천히 줌/팬 애니메이션 추가 (3) 홈 히어로에
이미 쓰는 MONI 포즈 이미지를 카드 아래쪽에 등장시키기. director가
"MONI등장은 필요없을듯"으로 (3)을 제외하고, 남은 (1)+(2) 둘 다
적용("발자국/스파클 장식 적용 (추천),배경 줄엽/판닝 적용")을 선택.

**구현**: `revealScreen()`의 배경 div에 `reveal-backdrop` 클래스를
추가(일반 카드 상세 페이지의 `.detail-backdrop`는 이 불만 대상이
아니었으므로 건드리지 않고, 리빌 전용 클래스로 범위를 좁힘) --
`revealBgPan` 애니메이션으로 9초 주기로 천천히 확대/이동을 반복.
`.reveal-deco` 6개(🐾 3개, ✨ 3개)를 화면 곳곳에 좌표 지정해 배치하고
`revealDecoFloat`로 각자 다른 지연 시간을 두고 둥실둥실 위아래로
떠다니게 함 -- 새 이미지/색상 전혀 없이 기존 모티프와 기존 배경
텍스처만 재사용.

버전 113/0.113.0. 검증: (1) `node --check`로 구문 검증 통과 (2)
Playwright로 리빌 화면 재스크린샷, 배경이 확대/이동된 상태와 장식
요소들이 올바른 위치에 렌더링되는 것을 확인, 콘솔 에러 0건. 순수
JS/CSS 변경이라 네이티브 빌드와 무관. director standing 지시에 따라
커밋/푸시만 하고 CI 빌드는 트리거하지 않음.

## v0.114 — 화면별 GUI 점검 6차: 사용정보 접근 권한 화면

v0.113 이후 director가 "이제 빌드 돌려도 될듯"이라고 해 빌드 중단
standing 지시가 해제됨 -- v0.93부터 쌓인 변경사항을 CI로 돌려 전부
정상 컴파일 확인(run 37280290528, success). 이어서 "다음 화면도
점검해보자"로 계속 진행, "사용정보 접근" 권한 게이트 화면
(`!d.permission`일 때 뜨는 "모니가 사건을 조사하려면" 카드)을
스크린샷으로 확인 -- 카드 하나만 있고 화면의 2/3가 완전히 빈 여백,
다른 화면들과 달리 MONI 캐릭터/일러스트가 전혀 없는 점을 지적.

director에게 기존 요소만 활용하는 3가지 아이디어(MONI 일러스트 추가/
안심 포인트 3개 추가/발자국·스파클 배경 장식)를 제시, "발자국/스파클
배경 장식"만 선택.

**구현**: v0.113에서 리빌 화면에 추가한 `.reveal-deco`/`revealDecoFloat`
와 똑같은 패턴을 재사용 -- 다만 리빌 화면은 어두운 배경이라
`.permission-deco`로 별도 클래스를 만들어 밝은 크림색 배경에 맞는
opacity(.3)로 재조정. 🐾 3개 + ✨ 4개를 카드 아래쪽 빈 공간에만
배치(처음엔 카드 하단 모서리와 살짝 겹쳐서 위치를 카드 바깥쪽으로
재조정).

버전 114/0.114.0. 검증: (1) `node --check`로 구문 검증 통과 (2)
Playwright로 권한 화면 재스크린샷(전역 `read()` 함수를 패치해
`permission:false` 상태를 강제로 재현) -- 장식이 카드와 안 겹치고
빈 공간에 고르게 배치된 것을 확인, 콘솔 에러 0건. 순수 JS/CSS 변경.
director가 빌드를 다시 허용했으므로 이번 버전부터는 커밋/푸시 후
CI 빌드도 함께 트리거.

## v0.115 — 보관함 진행도 바 재확인 + "등급별 수집 현황" 모달 잠금 셀 통일

director: "보관함 발견 진행도 바도 다시 한번 보자" -- v0.108에서 적용한
골드 스윕 그라디언트(폰트는 이후 메이플스토리체로 갱신된 상태)를
재스크린샷으로 공유, "괜찮아"로 확정. 이어서 "다음 화면 보자"로
보관함 카드를 탭하면 뜨는 "등급별 수집 현황" 모달을 점검 -- 모달
자체는 잘 작동했으나, 미발견 "???" 셀이 메인 보관함 그리드의 잠금
카드(v0.107에서 발자국+반짝임 장식 추가)와 달리 아무 장식 없는 민짜
회색 칸이라 스타일이 달랐음. director가 "통일시켜줘"로 확정.

**구현**: `openArchiveDetail()`의 `rarity-cell` 마크업에 미발견 셀일
때만 `<span class="lock-paw">🐾</span>`를 추가하고, CSS에
`.rarity-cell .lock-paw`(v0.107의 `.archive-card .lock-paw`와 동일한
두 클래스 명시도 가드, `.rarity-cell>span`의 자식 결합자 규칙을
이기기 위함)와 `.rarity-cell.locked .rarity-cell-visual`에 기존
`lockShimmer` 키프레임을 그대로 재사용해 똑같은 대각선 반짝임을 적용.
새 애니메이션/색상 전혀 만들지 않고 v0.107에서 이미 정의해 둔 것만
재사용.

버전 115/0.115.0. 검증: (1) `node --check`로 구문 검증 통과 (2)
Playwright로 "5초컷" 모달을 열어 미발견 3칸 모두에 발자국+반짝임이
렌더링되는지 확대 크롭으로 확인, 콘솔 에러 0건. 순수 JS/CSS 변경이라
네이티브 빌드와 무관. 커밋/푸시 후 CI 빌드도 함께 트리거.

## v0.116 — 일본어 전용 귀여운 폰트(Zen Maru Gothic) 추가 (웹 + 네이티브)

director: "왜이렇게 한자랑 히라가나랑 글시굵기가 틀릴까" 로 시작된
긴 조사 끝에 확정된 작업. 경위:

1. director가 "지금 일본어는 어떤 폰트야?"라고 물어 테스트한 결과,
   메이플스토리체엔 가나/한자 글리프가 전혀 없어서 일본어는 그냥
   Noto Sans JP 폴백으로 렌더링되고 있었음을 확인.
2. "귀여운 일본어 폰트 10개 제안해봐" + "미리보기도 더불어서" ->
   구글 폰트 등에서 무료 상업용 후보 10개(Mochiy Pop One, Hachi Maru
   Pop, Yusei Magic, M PLUS Rounded 1c, Zen Maru Gothic, Kiwi Maru,
   RocknRoll One, Stick, Kaisei Decol, Kosugi Maru)를 받아 실제 앱
   문구로 미리보기 제작.
3. "뭐가 제일 잘 어울리는거같아?" -> Mochiy Pop One 추천 -> "너무
   글씨가 굵어" 반려 -> 가벼운 굵기 위주로 좁혀 M PLUS Rounded 1c
   (Medium)/Zen Maru Gothic(Medium)/Kosugi Maru 3개로 압축, 실제 홈
   화면에 적용해서 비교.
4. 비교 중 director가 날카롭게 포착: "存在し て라고 되어있지않아?" /
   "し랑 て랑 스페이스가 들어간거같지" -- 조사해보니 1차 조사 원인은
   내 실수: 미리보기 폰트 파일을 구글 폰트 `text=` 서브셋 파라미터로
   짧은 샘플 문구 글자만 받아놔서, 실제 앱의 다른 한자/가나(深夜巡回,
   記録, 設定 등)는 폰트에 아예 없어 Noto Sans JP로 조용히 폴백되며
   굵기가 섞여 보였던 것 -- fontTools로 cmap 전수 확인 후 전체 글리프
   포함 버전으로 재발급해 수정. 이어진 "스페이스" 의혹은 fontTools로
   glyf 테이블의 실제 윤곽선 바운딩박스를 까봐서 해소 -- し라는
   글자가 이 계열(동글동글한) 폰트들에서 공통적으로 칸 안에 작게/
   왼쪽으로 치우쳐 그려지는 디자인 특성 때문이었고 세 후보 모두
   동일 현상이 있음을 확인. 직접 코드포인트를 한 글자씩 출력해
   공백 문자가 전혀 없음을 최종 확인.
5. director가 Zen Maru Gothic(Medium)을 스크린샷으로 지목, 확정.

**웹 구현**: `fonts/ZenMaruGothic-Medium.woff2`(전체 글리프 포함,
7864 glyphs -- fontTools로 직접 ttf를 woff2로 압축)를 에셋 번들,
`html,body`의 font-family를 `'Maplestory','ZenMaruGothic',...`로
확장 -- 한국어는 메이플스토리체 그대로, 일본어만 자동으로 Zen Maru
Gothic으로 폴백(글리프 단위 자동 전환, 언어 분기 코드 불필요).

**네이티브 공유카드도 동기화**: v0.112에서 확립한 패턴 그대로
`ShareCardRenderer.kt`의 `drawTcgCard()`에 이미 있던 `lang` 파라미터를
활용 -- `lang=="ja"`일 때 title/sansBold/stat 세 타이프페이스 전부
`R.font.zen_maru_gothic_medium`을 쓰도록 분기. `res/font/
zen_maru_gothic_medium.ttf` 추가.

버전 116/0.116.0. 검증: (1) `node --check`로 구문 검증 통과 (2)
Playwright로 일본어 홈 화면 전체 재스크린샷(실제 번들 파일로, 테스트용
서브셋 아님) -- 모든 한자/가나가 균일한 굵기로 렌더링되는 것을 확인,
한국어 화면도 별도로 재스크린샷해 메이플스토리체가 그대로 유지되는지
확인, 콘솔 에러 0건 (3) fontTools로 두 ttf(웹 소스/네이티브) 모두
실사용 문자 전수 커버리지 확인. 네이티브 변경은 이 샌드박스에 Android
SDK 접근이 없어 로컬 컴파일 확인 불가 -- 육안 검토만 완료, 실제
컴파일은 CI에서 확정 필요. 커밋/푸시 후 CI 빌드도 함께 트리거.

## v0.117 — 인앱 리뷰 요청 기능 추가 (구글 플레이 In-App Review API)

director: "리뷰는 어떻게 남기지?" -- 처음엔 (화면 점검 도중 나온 질문
이라) 의미가 모호해 확인 질문으로 의도를 좁힘 -- "앱에 리뷰 요청
기능을 넣고 싶음"으로 확정. 구글 플레이 공식 In-App Review API를
설명(구글 고정 디자인 팝업만 가능, 커스터마이징 불가, 구글 내부
쿼터로 실제 노출 빈도는 보장 안 됨)한 뒤 트리거 시점을 물어 director가
3가지 전부 선택: 앱 종료 모달 / LEGENDARY·HIDDEN 카드 발견 직후 /
설정 수동 버튼.

**구현**:
- `app/build.gradle.kts`에 `com.google.android.play:review-ktx:2.0.2`
  추가 (샌드박스에 Google Maven 저장소 접근이 없어 이게 최신 버전인지는
  확인 못함 -- 출시 전 재확인 필요하다고 코드 주석에 명시).
- `ReviewPromptManager.kt` 신규 -- `maybeRequestReview()`(자동 트리거
  2곳용, "app_prefs" SharedPreferences에 마지막 요청 시각을 저장해
  30일 쿨다운 적용)와 `requestReviewNow()`(수동 버튼용, 쿨다운 없이
  항상 실행) 두 메서드. `AdManager`/`BillingManager`와 동일하게
  `MainActivity`에서 생성해 `NativeBridge`로 주입.
- `NativeBridge.kt`: 기존 `exitApp()`을 수정해 `activity.finish()`
  전에 `maybeRequestReview()`를 먼저 실행하고 그 콜백 안에서 finish
  하도록 변경(리뷰 팝업이 뜨는 도중 Activity가 사라지며 잘리는 것
  방지). 신규 `requestReviewIfLegendary()`(자동, fire-and-forget),
  `requestReviewManual()`(수동, 쿨다운 무시) 2개 추가.
- `index.html`: `dismissReveal()`에서 리빌 카드를 지우기 직전에
  `state.revealItem.rarity`가 LEGENDARY/HIDDEN이면
  `N.requestReviewIfLegendary()` 호출. 설정 "정보" 그룹 맨 위에
  "리뷰 남기기" 행 추가(별 모양 아웃라인 아이콘, 기존 v0.93/v0.97
  라인아이콘 스타일 그대로 재사용), `requestReviewManual()` JS 래퍼는
  다른 네이티브 전용 액션들과 동일하게 미리보기 모드 토스트 가드 포함.

버전 117/0.117.0. 검증: (1) `node --check`로 구문 검증 통과 (2)
Playwright로 설정 화면에 새 "리뷰 남기기" 행이 올바르게 렌더링되는
것과, 미리보기 모드에서 탭했을 때 "미리보기에서는 실행되지 않습니다"
토스트가 정상적으로 뜨는 것(= 가드 로직이 실제로 동작)을 확인, 콘솔
에러 0건 (3) 네이티브 Kotlin 변경(새 파일 1개 + 기존 2개 파일 수정)은
이 샌드박스에 Android SDK 접근이 없어 로컬 컴파일 확인 불가 -- 육안
검토만 완료, 실제 컴파일/실기기에서 리뷰 팝업이 실제로 뜨는지는 CI
빌드 및 추후 실기기 테스트에서 확정 필요. 커밋/푸시 후 CI 빌드도
함께 트리거.

## v0.118 — 종료 모달 리뷰 트리거 정정: 자동 발동 → 버튼 방식

v0.117 배포 직후 director: "종료모달에도 들어가있어?" -> "네, 종료
버튼 누르면 리뷰 플로우가 먼저 뜨고 끝나면 종료됩니다"라고 답했더니
"아니아니 종료모달에 종료 버튼을누르면 계속 뜰꺼아니야 그러면;;;".
30일 쿨다운이 있어 실제로 "매번"은 아니라고 설명하면서도, 종료를
누른 바로 그 타이밍에 리뷰 팝업이 끼어들어 앱 종료 자체가 지연되는
점은 쿨다운과 무관하게 매번 발생하는 진짜 UX 문제라고 먼저 인정하고
3가지 조정안을 제시 -- director 답변으로 애초 의도 자체가 달랐음이
드러남: "종료버튼을 누르는걸로 하는게 아니라 종료 모달에도 앱
리뷰하기 혹은 평가하기라는 버튼을 설치해달라는 것이었음". v0.69의
"배너 광고는 종료 때 자동으로 뜨는 게 아니라 종료 모달 안에 들어간
카드였다"는 정정 사례와 정확히 같은 종류의 오해.

**정정**: `NativeBridge.kt`의 `exitApp()`을 원래대로(즉시
`activity.finish()`)로 되돌림 -- `maybeRequestReview()` 선호출 로직
제거. `index.html`의 `openExitConfirm()`에 "⭐ 앱 평가하기" 버튼을
광고 슬롯과 취소/종료 버튼 사이에 추가 -- 홈 카드의 "1:1 공유"/
"스토리" 버튼과 동일한 `.share` 아웃라인 스타일 재사용(새 CSS 없음).
이 버튼은 설정의 "리뷰 남기기" 행과 동일하게 `requestReviewManual()`
(쿨다운 없이 항상 실행)을 호출하고, 눌러도 모달 자체는 닫히지
않아서(`closeOverlay()` 호출 안 함) 취소/종료를 그대로 이어서 선택할
수 있음. LEGENDARY/HIDDEN 카드 발견 직후 자동 트리거(쿨다운 적용)는
이번 정정 대상이 아니라서 그대로 유지.

버전 118/0.118.0. 검증: (1) `node --check`로 구문 검증 통과 (2)
Playwright로 종료 모달 재스크린샷, 새 버튼이 광고 슬롯과 취소/종료
사이에 올바르게 렌더링되는 것을 확인, 콘솔 에러 0건 (3) 네이티브
`exitApp()` 되돌림은 단순 로직 축소(원래 1줄로 복귀)라 육안 검토로
충분하다고 판단했지만, 다른 네이티브 변경과 마찬가지로 실제 컴파일은
CI에서 확정. 커밋/푸시 후 CI 빌드도 함께 트리거.

## v0.119 — 자동 리뷰 트리거에 "한 번만 보여주기" 안전장치 추가

v0.118 직후 director: "안전장치로 앱평가 한사람을 위해 다음부터
표시하지 않기 라는 기능도 넣어놓자 히든등등 발견햇을때" -- 이미
한 번 평가 플로우를 거친 사용자에게 LEGENDARY/HIDDEN 카드를 발견할
때마다 계속 자동으로 또 뜨는 걸 막아달라는 요청.

**구현**: `ReviewPromptManager.kt`의 자동 트리거(`maybeRequestReview()`)
를 기존 30일 시간 쿨다운(`review_last_requested_at` 타임스탬프)에서
**영구 1회 플래그**(`review_auto_prompted` boolean, 같은 "app_prefs"
SharedPreferences)로 교체 -- 자동 플로우가 한 번이라도 끝까지 실행되면
그 이후로는 LEGENDARY/HIDDEN을 아무리 더 발견해도 자동 팝업은 영원히
안 뜸. 수동 트리거(설정의 "리뷰 남기기" 행, 종료 모달의 "⭐ 앱
평가하기" 버튼)는 이 플래그와 완전히 무관하게 항상 동작 -- 이미
자동으로 한 번 본 사람도 나중에 다시 평가하고 싶으면 수동 버튼으로는
언제든 갈 수 있음. `NativeBridge.kt`의 관련 주석들도 "쿨다운"에서
"한 번만"으로 표현을 맞춰 갱신.

버전 119/0.119.0. 이번 변경은 네이티브 Kotlin 로직만 수정(시간 기반
→ boolean 플래그, 저장 키 이름만 교체)이라 웹 화면에는 아무 변화
없음 -- 스크린샷 검증 대상 없음. `node --check`로 구문 검증만 통과
확인, 콘솔 에러 0건. 네이티브 변경은 이 샌드박스에 Android SDK 접근이
없어 로컬 컴파일 확인 불가 -- 육안 검토만 완료, 실제 컴파일은 CI에서
확정 필요. 커밋/푸시 후 CI 빌드도 함께 트리거.

## v0.120 — 리뷰 안전장치 재설계: 조용한 플래그 → 실제 확인 팝업 + 체크박스

v0.119 직후 director: "아니 그 리뷰남기시겠습니까 라는 팝업화면이
뜨면 거기에 다음부터 표시하지 않기라는 체크를 말한건데". v0.119까지는
LEGENDARY/HIDDEN 발견 시 앱 자체 화면 없이 곧장 구글 플레이
리뷰 API를 백그라운드로 호출하고, "한 번 호출되면 다시는 자동으로
안 부름"이라는 보이지 않는 플래그로만 안전장치를 걸었었음 --
director가 원한 건 그게 아니라, 실제로 앱 자체의 "리뷰를
남겨주실래요?" 확인 팝업이 먼저 뜨고, 그 팝업 안에 사용자가 직접
체크할 수 있는 "다음부터 표시하지 않기" 체크박스가 있는 구조였음.

**재설계**: `ReviewPromptManager.kt`를 단순화 -- `shouldShowAutoPrompt()`
(이 팝업을 아직 보여줘도 되는지 읽기 전용으로 확인)와
`setAutoPromptOptedOut()`(체크박스/확정 버튼에서 영구 비활성화),
그리고 실제로 구글 플레이 리뷰 플로우를 호출하는 `requestReviewNow()`
세 개로 교체 -- v0.119의 "한 번 호출되면 플래그"였던 자동 트리거
로직은 전부 제거.

`index.html`의 `dismissReveal()`은 LEGENDARY/HIDDEN 발견 시 이제
`N.shouldShowAutoReviewPrompt()`로 아직 보여줘도 되는지 동기 확인한
뒤에만 새 `openAutoReviewPrompt()` 시트를 띄움(예전처럼 바로 네이티브
API를 부르지 않음). 이 시트는 "리뷰를 남겨주실래요?" 제목 +
설명문 + `.lang-option`(언어/리마인더 라디오 옵션과 동일한 기존
스타일 재사용) 체크박스 "다음부터 표시하지 않기" + "나중에"/"⭐ 리뷰
남기기" 버튼 2개로 구성. 체크박스는 순수 HTML 체크박스(앱 상태 바인딩
없음)라 닫는 시점(`closeAutoReviewPrompt()`)에 한 번만 읽어서, 체크돼
있으면 `N.dismissAutoReviewPromptForever()` 호출. "⭐ 리뷰 남기기"를
눌러 실제로 플로우까지 진행한 경우도 체크박스와 무관하게 자동으로
영구 비활성화 처리(다시 보여줄 이유가 없다고 판단) 후
`requestReviewManual()`로 실제 구글 리뷰 API 호출.

`NativeBridge.kt`도 맞춰 정리: `requestReviewIfLegendary()`(자동 호출)
제거, `shouldShowAutoReviewPrompt()`(동기 읽기)/
`dismissAutoReviewPromptForever()`(영구 비활성화 쓰기) 신규 추가,
`requestReviewManual()`은 그대로 유지(이 새 시트의 확정 버튼 +
설정 행 + 종료 모달 버튼 셋 다 공유).

버전 120/0.120.0. 검증: (1) `node --check`로 구문 검증 통과 (2)
Playwright로 새 확인 시트를 직접 열어 체크박스 포함 레이아웃이 의도
대로 렌더링되는 것과, 체크박스 클릭 → "나중에" 닫기 흐름이 에러 없이
동작하는 것을 확인(미리보기에선 `N`이 없어 실제 네이티브 호출은
try/catch로 조용히 스킵되지만 그 경로 자체는 에러 없이 통과), 콘솔
에러 0건. 네이티브 변경은 이 샌드박스에 Android SDK 접근이 없어
로컬 컴파일 확인 불가 -- 육안 검토만 완료, 실제 컴파일은 CI에서
확정 필요. 커밋/푸시 후 CI 빌드도 함께 트리거.

## v0.121 — UI 아이콘 18개 전체 교체: 범용 스톡 아이콘 → 탐정 고양이 일러스트

v0.120 화면 점검 마무리 후 director: "난 지금 앱을 구성하는 에셋이 더
잇어야 된다고 생각하는데 어때" -> 캐릭터 포즈(3개)/배경(3종)이 체감상
빈약하다는 제 의견에 director가 "다른 부분"이라며 본론을 꺼냄: "앱의
아이콘이나 카드안에 아이콘들이 너무 짜쳐". 실제 확인 결과 앱 런처
아이콘, 카드 등급 심볼(`brand/rarity_symbols/`), 캐릭터는 전부 색을
입힌 손그림 일러스트인 반면, 탭바 4개·카드 상세 2개(`icon_back.png`/
`icon_share.png`)·설정 12개(v0.93/v0.97에서 만든 인라인 SVG 선
아이콘)까지 총 18개 UI 아이콘은 전부 무채색 선 아이콘이라 다른
브랜드 요소와 완성도 차이가 뚜렷했음. director: "다 바꿔야지".

**스펙 작성**: 저는 이미지 생성 도구가 없어 직접 일러스트를 그릴 수
없다는 점을 먼저 밝히고, Claude Docs로 교체 스펙 문서(18개 아이콘
전체 목록 표, 참고 스타일 = 등급 심볼 레퍼런스, 기술 스펙: 512×512px
RGBA 투명 webp)를 작성해 공유. director 요청으로 현재 아이콘 6개
실물 + 등급 심볼/캐릭터 참고 이미지 + 스펙을 담은 README.txt를
zip으로 패키징해 전달 -- director가 이 zip을 GPT에 의뢰해 18개
전체를 받아옴(`matat_opened_UI_icons_18_assets.zip`, 프리뷰
몽타주 + 18개 webp 전부 스펙과 정확히 동일한 파일명/사이즈/포맷으로
도착).

**통합**: 기존 `visual/ui/icons/unlabeled/`의 PNG 8개(탭바/카드상세용
6개 + v0.97 이후 미사용으로 남아있던 `icon_language.png`/
`icon_notification.png` 2개) 전부 삭제(director 지시: "기존의 것은
새로운것이 들어오면 백업도 하지말고 버려" -- 백업 없이 즉시 폐기),
신규 18개 webp를 같은 폴더에 추가. `tabBar()`/카드 상세
`detail-page-head`의 `<img>` src를 `.png`→`.webp`로 변경. 설정 12개
행은 `ICONS` 객체 + `svgIcon()`(인라인 SVG) 체계를 완전히 제거하고
`imgIcon(key)`(`<img src="visual/ui/icons/unlabeled/icon_${key}.webp">`)로
교체 -- `.settings-icon img` CSS가 이미 있어 추가 CSS 없이 그대로
재사용, 이제 쓰이지 않는 `.settings-icon svg` 규칙만 제거. v0.53
주석(아이콘이 이중톤이라 다크 배경 리컬러링이 안 된다는 설명)도 새
일러스트 아이콘 기준으로 갱신.

1차 스크린샷 확인 직후 director: "야 아이콘 너무 작아서 보이지도
않는다" -- 기존 단순 선 아이콘 기준으로 잡혀있던 표시 크기(탭바
23px/카드상세 19px/설정 칩 40px·안쪽 22px)가 디테일이 많은 새
일러스트에는 너무 작았음. 1차로 탭바 23→30px, 카드 상세
`.icon-btn img` 19→27px, 설정 칩 40→48px·안쪽 img 22→32px로 키워
재스크린샷했으나 director: "야 크게 크게 키우라고" -- 아직도 부족
하다는 반응. 2차로 훨씬 과감하게 확대: 탭바 아이콘 23→40px, 카드 상세
`.icon-btn`은 버튼 자체를 공용 `--btn-min`(46px) 대신 전용 고정값
58px로 키우고 안쪽 img도 19→42px, 설정 `.settings-icon` 칩은
40→64px(둘레 radius 13→18px)·안쪽 img 22→48px. 전부 해당 아이콘
전용 CSS 셀렉터만 수정해 다른 버튼/칩이 쓰는 공용 `--btn-min` 변수
자체는 건드리지 않음 -- 탭바 라벨 텍스트, 설정 행 레이아웃 모두 칩이
커진 만큼만 자연스럽게 늘어날 뿐 깨지지 않는 것을 재확인.

버전 121/0.121.0. 검증: (1) 인라인 스크립트를 추출해 `node --check`로
구문 검증 통과 (2) Playwright로 홈 탭바, 카드 상세(뒤로가기/공유
버튼), 설정 화면 3곳을 1차/2차 확대 각 단계마다 스크린샷 -- 최종
단계까지 18개 아이콘이 깨짐이나 레이아웃 밀림 없이 렌더링되는 것을
육안으로 확인, 콘솔 에러 0건. 전부 웹 에셋(이미지 파일 + HTML/CSS)
교체라 네이티브 Kotlin 변경은 없음 -- 별도 CI 컴파일 확인 불필요.
커밋/푸시 후 CI 빌드도 함께 트리거.

## v0.122 — UI 아이콘 크기 3차 확대: 눈에 확실히 띄도록

v0.121 배포 직후에도 director가 두 차례 더 "야 크게 크게 키우라고",
"아 답답하네 더 키워 확실히 잘보이게"라며 계속 더 키워달라고 요청.
v0.121 커밋 시점 기준(탭바 40px/카드상세 버튼 58px·아이콘 42px/설정
칩 64px·아이콘 48px)에서 한 단계 더 확대: 탭바 아이콘 40→52px, 카드
상세 `.icon-btn` 버튼 58→74px·안쪽 img 42→56px, 설정
`.settings-icon` 칩 64→84px(둘레 radius 18→22px)·안쪽 img 48→64px.
전부 해당 아이콘 전용 CSS 셀렉터만 수정했고, 다른 버튼/칩이 공유하는
`--btn-min` 변수 자체는 건드리지 않음. 설정 화면에서 도움말 등 설명이
긴 일부 행의 서브텍스트가 칩이 커진 만큼 2줄로 줄바꿈되는 것 외에는
레이아웃이 깨지지 않음을 확인.

버전 122/0.122.0. 검증: (1) 인라인 스크립트를 추출해 `node --check`로
구문 검증 통과 (2) Playwright로 홈 탭바, 카드 상세(뒤로가기/공유
버튼), 설정 화면 3곳을 재스크린샷 -- 18개 아이콘 전부 깨짐 없이, 이전
버전보다 눈에 띄게 크게 렌더링되는 것을 육안으로 확인, 콘솔 에러
0건. 전부 웹 에셋(CSS) 교체라 네이티브 Kotlin 변경은 없음 -- 별도 CI
컴파일 확인 불필요. 커밋/푸시 후 CI 빌드도 함께 트리거.

## v0.123 — 아이콘 확대 방향 정정: 버튼이 아니라 그림 자체를 키움

v0.122 빌드 트리거 직후 director: "버튼을 키우라는게 아니라 ...
아이콘을 키우라는 의미야" -- v0.121/v0.122의 3차례 확대가 전부
"흰색 버튼/칩 컨테이너 크기"(카드 상세 `.icon-btn` 46→58→74px, 설정
`.settings-icon` 칩 40→48→64→84px)를 계속 키우는 방향이었는데,
director가 원한 건 버튼/칩은 적당한 크기를 유지하면서 그 안의
아이콘 그림 자체가 꽉 차 보이게 하는 것이었음 -- 매번 그림(img)도
함께 키우긴 했지만 버튼 자체가 그보다 더 크게 자라서 흰 여백만
두꺼워지는 쪽으로 체감됐던 것.

**정정**: 카드 상세 `.icon-btn`은 74px(그림 56px, 채움비 76%)에서
54px(그림 46px, 채움비 85%)로 버튼 자체를 되돌리고 그림이 거의 꽉
차게 축소. 설정 `.settings-icon` 칩은 84px(그림 64px, 76%)에서
56px(그림 48px, 86%)로 동일하게 정정. 이 스크린샷을 보여준 직후
director: "안쪽그림만 더 키워줘" -- 버튼/칩 크기는 그대로 두고
그림만 한 단계 더 확대해달라는 요청. 카드 상세 `.icon-btn img`
46→50px(채움비 85%→93%), 설정 `.settings-icon img` 48→52px(채움비
86%→93%)로 추가 확대. 탭바 아이콘(`.tabbtn img`)은 애초에 별도
버튼/칩 없이 그림 크기 자체가 곧 표시 크기였던 부분이라 이번 정정과
무관하지만, 같은 요청 취지로 52→58px까지 함께 키움.

버전 123/0.123.0. 검증: (1) 인라인 스크립트를 추출해 `node --check`로
구문 검증 통과 (2) Playwright로 홈 탭바, 카드 상세(뒤로가기/공유
버튼), 설정 화면 3곳을 매 수정 단계마다 재스크린샷 -- 최종적으로
버튼/칩은 작고 안쪽 그림은 거의 꽉 채워진 의도대로의 결과를 육안으로
확인, 콘솔 에러 0건. 전부 웹 에셋(CSS) 교체라 네이티브 Kotlin 변경은
없음 -- 별도 CI 컴파일 확인 불필요. 커밋/푸시 후 CI 빌드도 함께
트리거.

## v0.124 — 아이콘 크기 4차 확대: 컨테이너+그림 비율 유지한 채 대폭 확대

v0.123 빌드 트리거 직후에도 director: "더 크게 더 크게 더 크ㅔ" --
v0.123에서 채움비(그림/컨테이너)를 93%까지 올려놓은 상태라 그림만
더는 거의 못 키우는 한계에 도달, 이번엔 컨테이너와 그림을 같은
비율로 함께 키우는 방식으로 대폭 확대. 카드 상세 `.icon-btn`
54→92px(그림 50→84px, 채움비 91% 유지), 설정 `.settings-icon` 칩
56→98px(둘레 radius 16→24px, 그림 52→90px, 채움비 92% 유지), 탭바
`.tabbtn img` 58→80px(컨테이너 없음, 그림 직접 확대). v0.123에서
정립한 "흰 여백 최소화" 원칙은 유지하면서 전체 크기 자체를 크게
키워 버튼이 커진 게 아니라 아이콘이 커졌다는 인상을 유지함.

버전 124/0.124.0. 검증: (1) 인라인 스크립트를 추출해 `node --check`로
구문 검증 통과 (2) Playwright로 홈 탭바, 카드 상세(뒤로가기/공유
버튼), 설정 화면 3곳을 재스크린샷 -- 18개 아이콘이 이전 버전보다
눈에 띄게 크면서도 레이아웃이 깨지지 않는 것을 육안으로 확인, 콘솔
에러 0건. 전부 웹 에셋(CSS) 교체라 네이티브 Kotlin 변경은 없음 --
별도 CI 컴파일 확인 불필요. 커밋/푸시 후 CI 빌드도 함께 트리거.

## v0.125 — 카드상세 칩 제거 + 설정 칩/탭바 크기 재조정

v0.124 CI 빌드 확인 직후 director: "카드상세에 저 칩은 필요없음
그림만 나둬주고 설정의 칩은 좀 줄여줘 하단 바에 탭은 영역이 너무
크니까 조금만 줄여주고" -- 세 화면 각각에 대한 서로 다른 요청.

**카드 상세**: `.icon-btn`의 흰색 원형 배경(테두리+배경+고정
92×92px)을 전부 제거 -- `border:0;background:transparent;padding:0`
으로 바꾸고 width/height 고정값도 없애 그림(`icon_back.webp`/
`icon_share.webp`, 76px)만 배경 없이 그대로 떠 있게 함. v0.53부터
있던 "흰 칩을 다크 배경용으로 리컬러링" 관련 주석도 이제 칩 자체가
없어져 무의미해져 갱신.

**설정**: `.settings-icon` 칩을 v0.124의 98px(그림 90px)에서
68px(그림 60px)로 축소 -- 채움비(88%)는 비슷하게 유지한 채 전체
크기만 줄임.

**탭바**: `.tabbtn img`를 v0.124의 80px에서 64px로 축소(탭바는 칩
없이 그림 크기가 곧 탭 영역 크기라, 그림을 줄이는 것이 곧 영역을
줄이는 것).

버전 125/0.125.0. 검증: (1) 인라인 스크립트를 추출해 `node --check`로
구문 검증 통과 (2) Playwright로 홈 탭바, 카드 상세(뒤로가기/공유),
설정 화면 3곳을 재스크린샷 -- 카드 상세 아이콘이 칩 없이 배경 위에
자연스럽게 떠 있고, 설정/탭바는 이전보다 작아진 것을 육안으로 확인,
콘솔 에러 0건. 전부 웹 에셋(CSS) 교체라 네이티브 Kotlin 변경은 없음
-- 별도 CI 컴파일 확인 불필요. 커밋/푸시 후 CI 빌드도 함께 트리거.

## v0.126 — 카드상세 아이콘 바깥 배치+축소, 탭바 아이콘 재확대

v0.125 CI 빌드 트리거 직후 director: "카드에 아이콘을 좀더 바깥쪽으로
배치하고 살짝만 줄여주고 하단쪽은 좀더 그림만 좀더 크게해줘" -- 카드
상세와 탭바에 대한 서로 다른 미세 조정 요청.

**카드 상세**: `.detail-page-head`(뒤로가기/공유 버튼이 든 행)에
`margin:0 -10px`를 추가해 `.detail-page`의 좌우 18px 패딩을 부분
상쇄, 양쪽 버튼을 화면 가장자리 쪽으로 10px씩 더 밀어냄(가운데
등급 배지는 `justify-content:space-between`이라 폭이 넓어져도 계속
중앙 정렬 유지). `.icon-btn img`는 76→68px로 살짝 축소.

**탭바**: `.tabbtn img`를 v0.125의 64px에서 72px로 다시 키움.

버전 126/0.126.0. 검증: (1) 인라인 스크립트를 추출해 `node --check`로
구문 검증 통과 (2) Playwright로 카드 상세(뒤로가기/공유)와 홈 탭바를
재스크린샷 -- 카드 상세 아이콘이 가장자리 쪽으로 이동하고 살짝
작아진 것, 탭바 아이콘이 다시 커진 것을 육안으로 확인, 레이아웃
밀림이나 클리핑 없음, 콘솔 에러 0건. 전부 웹 에셋(CSS) 교체라
네이티브 Kotlin 변경은 없음 -- 별도 CI 컴파일 확인 불필요. 커밋/푸시
후 CI 빌드도 함께 트리거.

## v0.127 — 카드 메달 중앙에 등급 심볼 채움 (웹/네이티브 드리프트 수정)

director가 카드 상세 스크린샷에 빨간 원으로 메달(상단 중앙 원형
장식) 자리와 달 뱃지(카드 아트 우상단)를 표시하며 "카드에 위 쪽에
빨간색에 뭔가 채워넣고싶음... 예를들어 저 달이라던가... 좀 뭔가
심심해보이잖아" -- 메달 중앙이 비어 보인다는 지적, 아트 쪽 달 뱃지는
예시로 든 것.

**원인 조사**: `ShareCardRenderer.kt`를 확인해보니 네이티브 공유카드는
이미 "9. Emblem" 단계에서 메달 셸을 그린 뒤 `brand/rarity_symbols/`의
등급별 심볼(일반/레어/에픽/레전더리)을 중앙에 합성하고, HIDDEN은
캔버스로 직접 그리는 "?" 글로우 연출을 쓰고 있었음 -- 즉 director가
느낀 "심심함"은 새로 디자인해야 할 문제가 아니라, 웹 쪽 `.tcg-emblem`
이 애초에 이 합성을 빼먹은 순수한 네이티브/웹 드리프트였음(이번
세션에서 반복된 패턴).

**구현**: `.tcg-emblem` 안에 `.tcg-emblem-symbol`(메달 박스의 62%
크기, 중앙 정렬) 자식 엘리먼트를 추가하고, `openDetail()`의 카드 상세
렌더와 `revealScreen()` 양쪽에 `symbolUrl`(HIDDEN은
`rarity_hidden_01.webp`, 나머지는 `rarity_${rarity}.webp`)을 계산해
적용. HIDDEN만 네이티브의 "?" 글로우 캔버스 연출 대신 기존 히든 등급
심볼 이미지를 그대로 재사용 -- 완전한 네이티브 패리티는 아니지만
"비어 보임" 문제 자체는 해결되고, CSS만으로 네이티브와 동일한 글로우
연출을 재현하는 건 범위가 커서 director에게 이 차이를 솔직히 공유.

버전 127/0.127.0. 검증: (1) 인라인 스크립트를 추출해 `node --check`로
구문 검증 통과 (2) Playwright로 카드 상세 전체 화면 + 5개 등급(일반/
레어/에픽/레전더리/히든) 메달을 각각 확대 캡처 -- 모두 빈 원 없이
해당 등급 심볼이 중앙에 올바르게 표시되는 것을 육안으로 확인, 콘솔
에러 0건. 전부 웹 에셋(CSS/JS) 교체라 네이티브 Kotlin 변경은 없음 --
별도 CI 컴파일 확인 불필요. 커밋/푸시 후 CI 빌드도 함께 트리거.

## v0.128 — 카드 아트 사건 타입 배지 이모지 → 일러스트 아이콘 교체

v0.127 직후 director가 자신이 빨갛게 표시했던 두 번째 자리(카드 아트
우상단의 달 배지)를 가리키며 "두번째 빨간색 동그라미의 달은 아마
그냥 이모지잖아?" -- 확인해보니 정확함. `iconFor(i)`가 사건 타입별로
🌙/👑/↩️/⏱️/♾️/✨/🐾 순수 OS 이모지를 반환하고 `.scene-mark` span에
그대로 박혀 있었음(`font-size:22px`, 배경/테두리 CSS 전혀 없음) --
v0.93에서 설정 아이콘을 손봤던 "이모지는 기기마다 다르게 렌더링된다"
문제와 동일한 원인. director: "일러스트 아이콘으로 당연히 바꾸고
싶지".

**스펙+제작**: v0.121 아이콘 스펙 문서에 7개 이모지→아이콘 매핑 표를
추가(이모지, 사건 타입, 제안 파일명), 참고 이미지(등급 심볼·캐릭터·
이미 승인된 UI 아이콘 2개)와 README를 담은 zip으로 패키징해 전달 --
director가 GPT에 의뢰해 7개 전체(`icon_scene_night_patrol.webp` 등,
512×512 RGBA webp, 스펙과 파일명 정확히 일치)를 받아옴. 흰 테두리가
있는 스티커 스타일이라 카드 아트 위에서도 잘 읽힘.

**통합**: `visual/ui/icons/unlabeled/`에 7개 파일 추가. 기존
`iconFor(i)`(이모지 반환)는 그대로 두고 -- `.case-row-icon`(홈 화면
사건 목록 줄의 작은 아이콘)에 계속 쓰이는데 이번 요청 범위가 아니라서
-- 새 `sceneMarkUrl(i)` 함수를 추가해 사건 타입을 파일명으로 매핑,
`openDetail()`/`revealScreen()` 양쪽의 `.tcg-art` 안 `.scene-mark`만
`<span class="scene-mark">${iconFor(i)}</span>`에서
`<span class="scene-mark"><img src="${sceneMarkUrl(i)}"></span>`로
교체. CSS도 텍스트 글리프 전제였던 `font-size:22px`만으로는
`<img>`에 적용 안 되므로 `.scene-mark img{width:28px;height:28px;
object-fit:contain;filter:drop-shadow(...)}`를 추가 -- 그림자는 카드
아트 색이 배지와 섞여도 읽히게 하기 위함.

스크린샷 확인 직후 director: "너무 작아 지금의 한 3배로 키워봐" --
28px는 카드 아트 위에서 존재감이 없었다는 지적. `.scene-mark img`를
28→84px(정확히 3배)로 확대.

버전 128/0.128.0. 검증: (1) 인라인 스크립트를 추출해 `node --check`로
구문 검증 통과 (2) Playwright로 심야순찰/100회방문/무한루프/빠른종료/
히든야간활동/원점복귀/기본값(던 서바이버 등) 등 서로 다른 사건
타입으로 카드를 렌더링해 각각 우상단 배지를 확대 전/후 캡처 -- 7종
모두 의도한 일러스트 아이콘이 깨짐이나 카드 모서리 밖으로 넘치는 것
없이, 3배 확대 후에도 다양한 배경색 위에서 또렷하게 표시되는 것을
육안으로 확인, 콘솔 에러 0건. 전부 웹 에셋(이미지+JS/CSS) 교체라
네이티브 Kotlin 변경은 없음 -- 별도 CI 컴파일 확인 불필요. 커밋/푸시
후 CI 빌드도 함께 트리거.

## v0.129 — 카드 아트 배지 위치 조정 + 크기 소폭 축소

director가 카드 상세 스크린샷에 흰 박스로 원하는 배지 위치를
표시하며 "아냐 이렇게 옮기고 좀만 작게해줘" -- 기존 우상단 코너(모서리
바로 안쪽, right/top 8px)가 아니라 캐릭터 머리 왼쪽, 달/하늘 영역
쪽으로 더 들어온 자리를 원함.

director 스크린샷을 그리드 오버레이로 정밀 측정(아트 박스 경계 대비
목표 박스의 상대 위치)해 `right:25px;top:35px`로 산출 -- 기존
`right:8px;top:8px`보다 안쪽/아래로 이동. 이 `.scene-mark` 위치
규칙은 원래 `card()`의 홈 목록 카드(`.scene .scene-mark`)와도
공유되는 셀렉터였는데, 이번 요청은 `.tcg-art`(카드 상세/리빌)
쪽에만 해당되므로 `.tcg-art .scene-mark{right:25px;top:35px}` 전용
오버라이드를 추가해 홈 목록 카드는 건드리지 않음. 크기도 "좀만
작게" 요청대로 84px→60px(`.tcg-art .scene-mark img`만 별도 오버라이드)
로 소폭 축소.

버전 129/0.129.0. 검증: (1) 인라인 스크립트를 추출해 `node --check`로
구문 검증 통과 (2) Playwright로 심야순찰(director가 스크린샷 찍었던
바로 그 카드)과 100회방문/무한루프 등 다른 타입도 함께 재스크린샷 --
새 위치가 캐릭터를 가리지 않고 director가 표시한 자리와 가깝게
배치되는 것, 다른 사건 타입에서도 레이아웃이 자연스러운 것을 육안으로
확인, 콘솔 에러 0건. 전부 웹 에셋(CSS) 교체라 네이티브 Kotlin 변경은
없음 -- 별도 CI 컴파일 확인 불필요. 커밋/푸시 후 CI 빌드도 함께
트리거.

## v0.130 — 카드 아트 배지 위치 재정정: 우측 상단으로 복귀

v0.129 배포 직후 director: "카드 일러스트에 우측 상단에 위치하게
해달라구" -- v0.129에서 흰 박스 스크린샷을 "안쪽으로 옮겨달라"는
의미로 읽고 `right:25px;top:35px`로 옮긴 게 잘못된 해석이었음이
드러남. 실제로는 카드 일러스트의 우측 상단 코너에 그대로 두길
원했음.

**정정**: v0.129에서 추가한 `.tcg-art .scene-mark{right:25px;
top:35px}` 위치 오버라이드를 제거 -- 기본 `.scene-mark{right:8px;
top:8px}` 코너 규칙으로 되돌아감. v0.129/v0.128에서 요청받은 크기
축소(`.tcg-art .scene-mark img{width:60px;height:60px}`)는 이번
정정과 무관해 그대로 유지.

버전 130/0.130.0. 검증: (1) 인라인 스크립트를 추출해 `node --check`로
구문 검증 통과 (2) Playwright로 심야순찰 카드를 재스크린샷 -- 배지가
다시 카드 일러스트 우측 상단 코너에 위치하면서 60px 크기는 유지되는
것을 육안으로 확인, 콘솔 에러 0건. 전부 웹 에셋(CSS) 교체라 네이티브
Kotlin 변경은 없음 -- 별도 CI 컴파일 확인 불필요. 커밋/푸시 후 CI
빌드도 함께 트리거.

## v0.131 — 카드 아트 배지 위치 미세 조정: 더 위로

v0.130 배포 직후 director: "아니야 좀더 상단의 우측이야" -- 기본
`right:8px;top:8px` 코너 위치도 충분히 위가 아니었다는 지적. `.tcg-art`
자체가 `overflow:hidden`이라 음수 top은 잘릴 수 있어(실제로 처음
`top:-6px`로 시도했다가 클리핑 위험을 발견하고) `.tcg-art
.scene-mark{top:0}`로 박스 맨 위까지 바짝 붙임(right는 기존 8px
그대로).

버전 131/0.131.0. 검증: (1) 인라인 스크립트를 추출해 `node --check`로
구문 검증 통과 (2) Playwright로 심야순찰 카드를 재스크린샷 -- 배지가
카드 아트 상단 가장자리에 바짝 붙으면서도 둥근 모서리에 잘리지 않는
것을 육안으로 확인, 콘솔 에러 0건. 전부 웹 에셋(CSS) 교체라 네이티브
Kotlin 변경은 없음 -- 별도 CI 컴파일 확인 불필요. 커밋/푸시 후 CI
빌드도 함께 트리거.

## v0.132 — 사건 배지 위치 근본 원인 수정: 이미지 자체 여백 제거

v0.131 배포 직후에도 director: "좀 더 위쪽이고 일러스트 오른쪽 끝에
붙여달라고" -- CSS를 `top:0`까지 밀었는데도 여전히 안 붙어 보인다는
지적. `top:0`/`right:0`을 넣어도 안 붙는다면 CSS 문제가 아니라 이미지
자체에 원인이 있을 거라 보고 `icon_scene_night_patrol.webp` 등 7개
파일의 알파 채널 바운딩 박스를 직접 측정 -- 512×512 캔버스 안에 실제
그림은 가운데 쪽에 작게 들어있고 상하좌우 약 9~14%가 투명 여백이었음
(AI 이미지 생성 도구가 스티커 형태로 만들 때 흔히 남기는 여백). CSS를
아무리 0으로 밀어도 눈에 보이는 그림 자체가 그 여백만큼 안쪽에 있어
"안 붙어 보이는" 게 당연했던 것.

**수정**: 7개 파일 전부 PIL로 알파 바운딩 박스 기준(여유 4px만 남기고)
크롭해 투명 여백을 제거, 같은 경로에 그대로 덮어씀. 이제 `.tcg-art
.scene-mark{top:0;right:0}`가 실제로 그림 가장자리와 일치. 크기
60px/드롭섀도는 그대로 유지.

버전 132/0.132.0. 검증: (1) 인라인 스크립트를 추출해 `node --check`로
구문 검증 통과 (2) Playwright로 심야순찰/100회방문/무한루프/빠른종료
등 여러 사건 타입을 재스크린샷 -- 전부 일러스트 우측 상단 모서리에
그림이 실제로 딱 붙어 보이는 것을 육안으로 확인, 클리핑/깨짐 없음,
콘솔 에러 0건. 이미지 파일 수정 + CSS 변경이라 네이티브 Kotlin
변경은 없음 -- 별도 CI 컴파일 확인 불필요. 커밋/푸시 후 CI 빌드도
함께 트리거.

## v0.133 — 앱 용량 축소: 네이티브 폰트 서브셋 + UI 아이콘 해상도 축소

director가 Play Console에 서명된 AAB를 올리다가 "모든 번들에 서명
해야된다고 나오는데;;" → 실제로는 "앱 크기가 크다"는 경고와 "가독화
파일 없음" 경고 2개였음(둘 다 업로드를 막는 에러는 아님). 크기 경고의
실제 원인을 찾아서 공유: `assets/` 15MB + 네이티브 폰트(`res/font/`)
6.4MB 중, Zen Maru Gothic 폰트 하나가 3.8MB(풀 글립셋)였고 UI 아이콘
25개가 전부 512×512 원본(실제 표시는 최대 72px)이었음. director가
"얼마나 줄일 수 있는데?"라고 묻길래 실제로 fontTools 서브셋/PIL
리사이즈를 돌려서 정확한 수치로 보고(폰트 6.56MB→0.55MB, 아이콘
1.76MB→0.35MB 추정), 리스크(글자 누락 가능성, 아이콘 해상도 여유)도
솔직히 공유 후 "백업하고 진행한 후에 결과를 보여줘"로 승인받음.

**백업**: 저장소 루트에 `asset-backups/2026-10-13-font-icon-optimization/`
새로 만들어 폰트 3개(풀 글립셋) + UI 아이콘 25개(512px 원본)를 그대로
복사해둠 -- 안드로이드 앱 모듈 밖이라 APK/AAB에는 포함 안 됨. 복원
방법은 그 폴더 README.md에 기록.

**폰트 서브셋**: `index.html`에서 실제 쓰이는 한글 490자(+기본
ASCII+전각부호)/일본어 가나·한자 363자를 추출해 `python3 -m
fontTools.subset --layout-features='*'`로 Maplestory Bold/Light,
Zen Maru Gothic 세 파일을 서브셋. 네이티브 `ShareCardRenderer.kt`/
`CardStyle.kt`에 주석 아닌 실제 문자열 리터럴이 없는지(= 공유카드가
그리는 한/일 텍스트가 전부 index.html의 템플릿에서 온다는 것)
직접 grep으로 확인해 "숨은 글자" 리스크를 줄임. 1차 서브셋 후
`fontTools` cmap 비교로 커버리지는 통과했지만, PIL로 실제 문장
("심야에 'talk' 앱과...", "深夜に「talk」アプリと...")을 렌더링해보니
일본어 문장부호(「」、。！？, CJK 기호/전각 폼 유니코드 범위)가
글자 추출 때 빠져있던 걸 발견 -- 원본 백업에서 문장부호 포함해
재서브셋, 재검증 후 정상 렌더링 확인. 최종: 6.56MB → 0.55MB.

**UI 아이콘 리사이즈**: 처음 제안한 200px는 탭바 최대 표시
크기(72px)에 3배 고밀도 디스플레이를 곱하면(216px) 살짝 부족할 수
있어 director에게 솔직히 알리고 300px로 올려 재계산. `visual/ui/
icons/unlabeled/`의 25개 파일(UI 아이콘 18개 + 사건 배지 7개) 전부
PIL로 300×300 리사이즈해 덮어씀. 1.76MB → 0.35MB.

버전 133/0.133.0. 검증: (1) `node --check` 구문 검증 통과(이 변경은
바이너리 에셋뿐이라 스크립트 자체는 무변경) (2) `fontTools` cmap으로
세 폰트 전부 필요 글자 100% 커버 확인(누락 0개) (3) PIL로 실제 문장
렌더링 테스트, 1차 시도에서 일본어 문장부호 누락 발견 → 재서브셋 →
재렌더링 통과 (4) Playwright로 홈 탭바/설정/카드 상세 화면 재스크린샷,
300px로 줄인 아이콘이 현재 표시 크기에서 전혀 흐려 보이지 않는 것을
육안으로 확인, 콘솔 에러 0건. 네이티브 `res/font/*.ttf` 변경이
포함돼 있어 실제 컴파일/렌더링 확인은 CI(debug)와 director가 직접
올릴 release AAB 양쪽에서 재확인 필요 -- 이 샌드박스는 Android SDK가
없어 로컬 컴파일 불가. 커밋/푸시 후 CI 빌드도 함께 트리거.

## v0.134 — 탭바 영역 축소 + 설정 칩 축소

Play Console 서명 문제가 해결된 뒤 director가 "하단바가 영역이 너무
큰가..?"라고 운을 뗐다가, 이어서 명확히 "하단바 영역줄이고 하단바
아이콘 칩 영역도 줄여줘 너무커서 아이콘그림이 눈에 안띔 이건
설정에서도 일어나는 문제임" -- 탭바 전체 높이와 설정 아이콘 칩이
아이콘 그림 자체보다 커서 그림이 묻혀 보인다는 지적. v0.121~v0.126
사이 수차례 키웠다 줄였다 했던 바로 그 자리들이 이번엔 "그림 대비
칩이 너무 크다"는 방향으로 다시 지적받음.

**탭바**: `.tabbar` 패딩 7px→4px, `.tabbtn` 패딩 6px 2px→3px 2px·
gap 3px→2px로 줄여 탭 버튼 자체의 세로 여백을 압축. `.tabbtn img`도
72px→52px로 축소 -- 아이콘+라벨+패딩 다 합친 탭바 전체 높이가
눈에 띄게 줄어듦.

**설정**: `.settings-icon` 칩을 68px(radius 17px)→50px(radius 14px),
안쪽 `.settings-icon img`를 60px→44px로 같이 축소(채움비 88%
유지) -- 칩만 작아지는 게 아니라 그림도 비례해서 작아지되, 칩이
그림보다 과하게 크게 남지 않도록 비율은 유지.

버전 134/0.134.0. 검증: (1) 인라인 스크립트를 추출해 `node --check`로
구문 검증 통과 (2) Playwright로 홈 탭바, 설정 화면을 재스크린샷 --
탭바가 이전보다 확연히 컴팩트해지고 설정 칩도 작아지면서 아이콘
그림이 묻히지 않고 잘 보이는 것을 육안으로 확인, 레이아웃 밀림/
클리핑 없음, 콘솔 에러 0건. 전부 웹 에셋(CSS) 교체라 네이티브
Kotlin 변경은 없음 -- 별도 CI 컴파일 확인 불필요. 커밋/푸시 후 CI
빌드도 함께 트리거.

## v0.135 — 설정 칩 추가 축소/아이콘 확대 + 탭바 추가 축소

v0.134 CI 빌드 트리거 직후 director: "너무 꽉차보이거든? 칩을 더
줄여도 되고 아이콘 그림의 크기는 키워줘" + "하단바영역도 더
줄여도되" -- v0.134에서 줄인 정도로도 아직 칩이 그림보다 여유
없이 꽉 차 보였고(채움비 88%라 역설적으로 더 좁아 보임), 탭바도
더 줄일 여지가 있다는 추가 요청.

**설정**: 칩을 50px(radius 14px)→42px(radius 12px)로 더 줄이고,
안쪽 그림은 44px→38px로 줄이되 비율상 칩에 더 꽉 차게(채움비
88%→90%) 조정 -- 칩 자체는 작아지면서 그림은 칩 대비 더 크게
보이게.

**탭바**: `.tabbar` 패딩 4px→2px, `.tabbtn` 패딩 3px 2px→2px 2px·
gap 2px→1px로 추가 축소(아이콘 자체 52px는 이번엔 유지 -- director가
이번엔 칩/영역 쪽만 지적했고 탭바 아이콘은 그림 크기 언급이 없었음).

버전 135/0.135.0. 검증: (1) 인라인 스크립트를 추출해 `node --check`로
구문 검증 통과 (2) Playwright로 홈 탭바, 설정 화면을 재스크린샷 --
탭바가 더 컴팩트해지고 설정 아이콘이 칩을 거의 꽉 채워 또렷하게
보이는 것을 육안으로 확인, 레이아웃 밀림/클리핑 없음, 콘솔 에러
0건. 전부 웹 에셋(CSS) 교체라 네이티브 Kotlin 변경은 없음 -- 별도
CI 컴파일 확인 불필요. 커밋/푸시 후 CI 빌드도 함께 트리거.

## v0.136 — 탭바 아이콘 60px + 활성 배경 정사각형화 + 라벨 18px

v0.135 CI 빌드 트리거 직후 director가 현재 치수를 하나씩 캐물음
("지금 아이콘 그림의 사이즈가 어떻게 되니" → "탭바 칩크기도
알려줘" → "그럼 활성배경의 크기는?"). 답변 과정에서 두 가지가
드러남: 탭바는 설정과 달리 칩(배경 박스) 자체가 없다는 것, 그리고
활성 탭 배경(`.tabbtn.active`)이 고정 크기가 아니라 버튼 전체
박스(아이콘+라벨+패딩, 가로로 넓은 직사각형)를 그대로 칠하고
있었다는 것. 이어서 director: "탭바 이미지를 60px로 맞추고 활성
탭 배경은 정사각형에 모서리 둥글기 16px로 수정" + "라벨 글자는
18px로".

**구조 변경**: 활성 배경을 정사각형으로 만들려면 아이콘만 감싸는
별도 박스가 필요해서, `tabBar()`의 마크업을 `<img>`를 `<span
class="tabbtn-icon">`로 한 번 더 감싸는 구조로 바꿈. 새
`.tabbtn-icon{width:66px;height:66px;border-radius:16px}`을 만들고
`.tabbtn.active{background:...}`이던 규칙을 `.tabbtn.active
.tabbtn-icon{background:#F3EBDE}`로 옮겨 아이콘 전용 정사각형
배지만 칠하도록 정정 -- 라벨 텍스트는 더 이상 배경에 안 걸림.
`.tabbtn img`는 52→60px, `.tabbtn span`(라벨)은 11→18px로 변경.
기존 `.tabbtn.active img{opacity:1}` 활성 강조 규칙은 그대로 유지.

버전 136/0.136.0. 검증: (1) 인라인 스크립트를 추출해 `node --check`로
구문 검증 통과 (2) Playwright로 홈 탭바를 재스크린샷 -- 아이콘이
60px로 커지고, 활성 탭(홈)의 배경이 라벨까지 번지지 않고 아이콘
둘레에만 정사각형으로 깔끔하게 표시되는 것, 라벨 글자가 커진 것을
육안으로 확인, 레이아웃 밀림/클리핑 없음, 콘솔 에러 0건. 전부 웹
에셋(HTML/CSS) 교체라 네이티브 Kotlin 변경은 없음 -- 별도 CI
컴파일 확인 불필요. 커밋/푸시 후 CI 빌드도 함께 트리거.

## v0.137 — 설정 아이콘 그림/칩 치수 직접 지정

director가 설정 화면 스크린샷을 보고 "여기 아이콘이미지 크기는?"
(그림 38px/칩 42px로 답변) 물어본 뒤 "그림을 48 칩을 52로
변경해볼래"로 정확한 수치를 바로 지정. `.settings-icon` 칩
42→52px(radius 12px 유지), `.settings-icon img` 38→48px로 변경
-- 채움비는 90%대로 거의 그대로 유지한 채 전체적으로 한 단계 더
키움.

버전 137/0.137.0. 검증: (1) 인라인 스크립트를 추출해 `node --check`로
구문 검증 통과 (2) Playwright로 설정 화면을 재스크린샷 -- 아이콘과
칩이 요청한 치수대로 커진 것을 육안으로 확인, 레이아웃 밀림/클리핑
없음, 콘솔 에러 0건. 전부 웹 에셋(CSS) 교체라 네이티브 Kotlin
변경은 없음 -- 별도 CI 컴파일 확인 불필요. 커밋/푸시 후 CI 빌드도
함께 트리거.

## v0.138 — R8 코드 축소 활성화 (DEX 최적화)

director: "DEX코드 최적화를 해야될꺼같은데 방안있음?" -- 앱 크기
경고에 이어 코드 쪽도 줄일 수 있는지 질문. `isMinifyEnabled = false`
상태였고(출시 이후 계속 꺼져있었음) `proguard-rules.pro` 자체가
없었음.

**리스크 먼저 공유**: 이 앱은 `index.html`의 JS가 `N.메서드이름()`
형태로 `NativeBridge.kt`의 `@JavascriptInterface` 메서드(31개)를
이름으로 직접 호출하는 구조라, R8을 규칙 없이 그냥 켜면 그 메서드들이
난독화로 이름이 바뀌거나 제거될 수 있음 -- 크래시가 아니라
`try{N.xxx()}catch(e){}`로 감싸진 호출부가 조용히 아무 일도 안
일어나는 형태로 고장나서 발견하기 어려움. director가 "WebView
런타임을 너에게 제공해서 검증할 수 있는 방법은 있어?"라고 물어서,
이 샌드박스엔 Android SDK/에뮬레이터가 없고 `@JavascriptInterface`는
Playwright의 일반 Chromium으로는 애초에 재현 불가능한 안드로이드
전용 메커니즘이라 실제 런타임 검증은 불가능함을 솔직히 밝힘 -- 대신
R8이 빌드 시 생성하는 `mapping.txt`(이름 변경 기록)로 31개 메서드가
keep 규칙대로 살아남았는지 정적으로 확인하는 방법을 제안, 승인받고
진행.

**구현**: `app/proguard-rules.pro` 신규 생성 --
`-keepclassmembers class com.howling.openedagain.NativeBridge {
@android.webkit.JavascriptInterface <methods>; }`로 JS 노출 메서드를
보호하고, `-keep class ... NativeBridge`로 클래스 자체도 추가 보호.
Room/Play Services Ads/Billing/WorkManager/Play Review는 전부 자체
consumer proguard 규칙을 AAR에 번들해서 제공하므로 별도 규칙 불필요
-- `NativeBridge.kt`에서 `org.json.JSONObject`/`JSONArray`만 수동
사용(리플렉션 기반 직렬화 없음)하는 것도 확인해 추가 리스크 없음을
검증. `build.gradle.kts` release 빌드타입에 `isMinifyEnabled = true`,
`isShrinkResources = true`, `proguardFiles(...)` 추가.
`build-opened-again-release.yml`에 `mapping.txt`를
`opened-again-release-mapping` 아티팩트로 업로드하는 스텝 추가 --
다음 릴리즈 빌드 후 이 파일로 keep 규칙이 실제로 적용됐는지 확인
예정.

버전 138/0.138.0. 검증: 이 변경은 네이티브 빌드 설정 자체라
`node --check`/Playwright로는 검증 불가 -- CI(debug+release) 양쪽
실제 컴파일 성공 여부, 그리고 release 빌드의 `mapping.txt`에서 31개
`@JavascriptInterface` 메서드 이름이 그대로 남아있는지가 핵심 검증
단계. 이 샌드박스는 Android SDK/WebView 런타임이 전혀 없어 로컬
컴파일도, 실제 기능 동작 확인도 불가능 -- director에게 이미 명시적
으로 공유한 한계이며, mapping.txt 정적 확인 이후에도 실기기에서의
최종 기능 테스트(설정 화면 버튼들, 카드 공유, 리뷰 요청 등)는
director 쪽에서 필요. 커밋/푸시 후 CI 빌드(debug+release) 함께
트리거.

## v0.139 — 일본어 전환 시 홈 히어로 배너에 한국어 남는 버그 수정

**배경**: director가 "일본어로 언어 변환 했을때 홈화면에서 한국어가
남아있는 버그임"이라고 제보. 재현해보니 홈 탭 상단 히어로 배너
(MONI 인사말)가 특정 조건에서만 한국어로 고정돼 있었음.

**원인**: `heroGreeting()`은 "조용한 날"/"HIDDEN 포함"/"레전더리
2건+" 세 가지 특수 케이스는 함수 본문 안에서 `l(ko,ja,en)`을 직접
호출해서 매 렌더마다 `state.settings.language`를 다시 읽지만, 이
세 조건에 해당하지 않는 평범한 날(실제로 가장 흔한 케이스)엔
`HERO_QUIP_POOL`이라는 모듈 최상위 `const` 배열에서 문구를 그대로
꺼내 썼음. 그런데 이 배열 리터럴 안의 `l(...)` 호출들은 스크립트가
처음 로드될 때 딱 한 번만 평가되고 그 결과(문자열)가 배열에 박혀버려서,
이후 `applyLangSelection()`으로 언어를 바꿔도 (앱을 완전히 재시작하지
않는 한) 절대 다시 평가되지 않음 -- 즉 WebView가 처음 열렸을 때의
언어(대부분 한국어)로 영구히 고정됨. `tapMoni()`(히어로 캐릭터 탭 시
토스트)도 같은 배열을 직접 읽어서 같은 문제를 겸함.

**수정**: `HERO_QUIP_POOL`의 각 항목을 미리 평가된 문자열이 아니라
원본 `[ko,ja,en]` 트리플로 저장하도록 변경하고, 실제로 쓰는 시점
(`heroGreeting()`의 반환 직전, `tapMoni()`의 toast 호출 직전)에
`l(...title)`/`l(...pick[1])`로 그때그때 현재 언어를 반영하도록 수정.
이걸로 이 배열을 쓰는 모든 경로가 다른 문구들과 동일하게 "매 호출마다
현재 언어를 읽는" 방식으로 통일됨.

버전 139/0.139.0. 검증: Playwright로 `heroGreeting()`을 "평범한 날"
조건(`hiddenCount:0, legendaryCount:0`, 카드 1개 이상)으로 직접
호출해 ko/ja/en 세 언어 모두 정상적으로 바뀐 문구가 나오는지 확인
(수정 전에는 이 분기가 재현 조건이라 실제로 한국어 고정 버그를 먼저
재현 후 수정 확인). `node --check`로 스크립트 블록 문법도 확인.
`tapMoni()`도 같은 방식으로 ja 전환 후 문구가 바뀌는지 직접 호출해서
확인.

## v0.140 — scheduleDailyReminder 브릿지 타입 선제 수정

**배경**: director가 "다른 안좋은 코드등등 버그 일으키는것이나 그런건
없는지 확인해봐"라고 요청. 서브에이전트로 `index.html` 전체와
`NativeBridge.kt`를 정적으로 리드스루해서 두 가지를 찾음 -- (1)
`IncidentAnalyzer.kt`의 하루 집계 윈도우는 로컬 자정 기준인데 저장
키(`utcDateKey()`)는 UTC 날짜라, 한국 기준 매일 00시~09시 사이 앱을
열면 전날 기록 전체가 그날 새벽의 소량 데이터로 덮어써지는 실제
데이터 손실 버그(네이티브 DB 마이그레이션이 걸려서 director 확인 후
별도 처리 예정), (2) `scheduleDailyReminder(hour: Int, minute: Int)`가
`showExitAd`와 똑같은 모양으로 JS 숫자를 바로 `Int`로 받고 있어서,
`showExitAd`가 과거에 실제로 겪었던 "`@JavascriptInterface`는 JS
숫자를 Float로 못 받는다"는 문제와 같은 패턴이 Int에도 해당하는지
불확실한 상태로 남아있었음. director가 "2번 먼저 안전하게 고쳐줘"로
먼저 처리 지시.

**구현**: `NativeBridge.kt`의 `scheduleDailyReminder`를
`showExitAd(x: Double, ...)`와 같은 모양으로 `hour: Double, minute:
Double`로 받고 내부에서 `.toInt()`로 narrowing -- `ReminderScheduler.
schedule()`/`IncidentCheckScheduler.schedule()`은 원래 `Int` 파라미터라
호출부는 그대로 둠. index.html의 호출부(`N.scheduleDailyReminder(h,m)`)
는 원래부터 순수 JS 숫자를 넘기고 있어서 변경 불필요. 주석에는 "Int가
실제로 브릿지에서 깨지는지는 기기로 확인한 적 없고, Float처럼 실제
확인된 문제는 아니다"라고 솔직하게 불확실성을 남겨둠 -- 고치는 비용이
거의 없어서 확인 여부와 무관하게 선제적으로 맞춘 것.

버전 140/0.140.0. 검증: 네이티브 Kotlin 변경이라 이 샌드박스(Android
SDK 없음)에서는 로컬 컴파일/실기기 동작 확인 둘 다 불가능 -- CI
디버그 빌드가 실제 컴파일 성공 여부의 유일한 검증 수단. 커밋/푸시 후
CI 트리거.

## v0.141 — 자정~오전9시 사이 전날 기록이 덮어써지는 UTC/로컬 날짜 키 불일치 수정

**배경**: v0.140에서 찾은 두 버그 중 뒤로 미뤄뒀던 (1)번. director에게
"12시땡하면 다음날로 판정지을까 아니면 이대로 놔둘까"라고 의견을
물어봤고, 답변: 하루 집계 윈도우(`analyzeToday()`의
`LocalDate.now().atStartOfDay(zone)`)는 이미 "로컬 자정 = 새 하루"로
설계된 의도이고 사용자도 그렇게 생각하니 경계 자체는 그대로 두고,
저장 키 쪽을 그 의도에 맞게 로컬 날짜로 고치는 게 맞다고 제안.
기존 데이터 마이그레이션 부담도 적다고 설명(한국시간 09:00~24:00에
기록된 날은 UTC 날짜와 로컬 날짜가 어차피 같아서 키가 안 바뀜,
영향받는 건 이미 버그가 터진 날짜들뿐). director가 "그럼 그렇게
고쳐줘"로 승인.

**구현**: UTC 날짜 키를 쓰던 4곳을 전부 로컬 날짜 키로 통일.
- `IncidentAnalyzer.kt`: `utcDateKey()`(`Instant.now().toString().
  substring(0,10)`)를 `localDateKey()`(`LocalDate.now().toString()`)로
  교체, `recordDay()`/`rememberTodaysCard()` 호출부 갱신, 미사용된
  `Instant` import 제거.
- `DailyReminderReceiver.kt`: `todaysCardBody()`가 `rememberTodaysCard()`
  가 저장한 날짜와 비교하는 `today` 변수도 같은 방식(UTC)으로 계산하고
  있어서, `IncidentAnalyzer`만 고치면 이 비교가 깨짐 -- 같이
  `LocalDate.now().toString()`으로 교체.
- `IncidentCheckWorker.kt`: "오늘 이미 알림 보냈는지" 카운터용
  `todayKey()`도 같은 UTC 방식이라 자정이 아니라 오전 9시에 리셋되던
  문제 -- 같이 교체.
- `index.html`: `todayKey()`가 쓰던 `new Date().toISOString().
  slice(0,10)`(UTC)을 로컬 `getFullYear()/getMonth()/getDate()` 기반의
  새 `dateKey(d)` 헬퍼로 교체. `computeStreak()`/`weekRecap()` 둘 다
  내부에서 직접 `dt.toISOString().slice(0,10)`로 조회 키를 만들고
  있었는데, 그 옆의 표시용 라벨(`dt.getMonth()+1/getDate()`)은 원래부터
  로컬 기준이라 둘이 서로 다른 날을 가리킬 수 있었음(새벽 시간대에
  그래프 막대가 엉뚱한 날 데이터를 보여주는 부수 증상의 직접 원인) --
  두 곳 다 `dateKey(dt)`로 교체해서 라벨과 키가 항상 같은 날을 가리키게
  통일.
- `HistoryRepository.kt`/`DayHistoryEntity.kt`의 "date는 UTC
  YYYY-MM-DD" 주석도 로컬 날짜 기준으로 갱신.
- `NativeBridge.kt`의 `getRevealShownDate()`/`setRevealShownDate()`는
  JS가 만든 문자열을 그대로 저장/반환만 하는 pass-through라 변경 불필요
  (`index.html`의 `todayKey()`만 고치면 자동으로 맞음).

버전 141/0.141.0. 검증: Playwright에 `timezoneId:'Asia/Seoul'`을 줘서
실제로 KST 새벽 2시(2026-01-02 02:00 로컬)에 수정 전 코드라면
`d.toISOString().slice(0,10)`이 "2026-01-01"(전날)을 반환했을 것을
확인 -- 새 `dateKey(d)`는 같은 입력에서 "2026-01-02"(올바른 로컬
날짜)를 반환함을 직접 비교해서 검증. `weekRecap()`의 라벨과 키가 같은
로컬 날짜 필드에서 나와 항상 일치하는지도 확인. `node --check`로
스크립트 블록 문법 확인. 네이티브 Kotlin 쪽(IncidentAnalyzer/
DailyReminderReceiver/IncidentCheckWorker)은 이 샌드박스에 Android
SDK가 없어 로컬 컴파일/실기기 확인 둘 다 불가능 -- CI 디버그 빌드
컴파일 성공 여부가 유일한 검증 수단이고, 실제 자정 전후 동작의 최종
확인은 director 쪽 실기기 테스트가 필요함을 공유. 기존에 이미 버그로
깨진 날짜의 과거 기록은 (설계상 이미 손실된 데이터라) 복구 대상이
아님도 함께 안내. 커밋/푸시 후 CI 트리거.

## v0.142 — 하단 탭바 세로 높이 대폭 축소

**배경**: 실기기 설정 화면 스크린샷을 보고 director가 "역시 하단바가
너무 세로로 넓어서 전체적인 ui가 부자연스러운거 같아 많이 줄여야겠는데"
라고 지적. v0.136에서 director 본인 지정으로 아이콘 60px/라벨 18px로
키웠었지만, 실기기에서 보니 탭바 전체 세로 높이가 과도하게 크게
느껴진다는 피드백.

**구현**: `.tabbtn-icon`(칩) 66px→50px(모서리 16px→14px),
`.tabbtn img`(아이콘 그림) 60px→44px, `.tabbtn span`(라벨) 18px→12px로
축소. `.tabbar`/`.tabbtn`의 패딩(2px)과 gap(1px)은 이미 최소치라 추가로
줄이지 않음.

버전 142/0.142.0. 검증: Playwright로 설정 화면 스크린샷 찍고
`.tabbar` 엘리먼트의 실제 높이를 측정 -- 97px -> 75px로 약 23%
축소 확인. 아이콘/라벨 둘 다 44px/12px에서도 또렷하게 읽히는 것도
스크린샷으로 확인. `node --check`로 스크립트 블록 문법 확인. 순수
CSS 변경이라 네이티브 컴파일 검증은 필요 없음. 커밋/푸시 후 CI
트리거.

## v0.143 — 탭바 아이콘 그림 다시 소폭 확대

**배경**: v0.142로 탭바를 확 줄인 직후 director가 "아이콘 그림은 좀
더 커도 될듯한데"라고 피드백 -- 칩을 다시 많이 키우면 v0.142에서
줄인 효과가 사라지니, 칩은 최소한만 키우고 그림만 상대적으로 크게
키우는 절충.

**구현**: `.tabbtn-icon`(칩) 50px→56px(모서리 14px 유지), `.tabbtn
img`(아이콘 그림) 44px→50px. 칩 대비 그림 채움비는 88%→89%로 거의
그대로 유지하면서 그림 자체만 눈에 띄게 커짐.

버전 143/0.143.0. 검증: Playwright로 설정 화면 스크린샷 재측정 --
`.tabbar` 높이 75px→81px (원래 v0.142 이전 97px 대비 여전히 16%
작음). 스크린샷으로 아이콘이 확실히 커진 것과 바 전체가 과도하게
다시 커지지 않은 것 둘 다 확인. `node --check`로 스크립트 블록 문법
확인. 순수 CSS 변경이라 네이티브 컴파일 검증은 필요 없음. 커밋/푸시
후 CI 트리거.

## v0.144 — 탭바 칩 크기 그대로, 그림만 확대 (overflow)

**배경**: v0.143에서 칩도 같이 키웠더니 director가 "아니아니 칩은
안키워도되 그림만 키워주면되" / "칩, 바높이는 키우지말고 그림만
크게해줘"로 정정. 칩(및 그로 인한 바 전체 높이)은 v0.142의 축소
효과를 그대로 유지하고, 아이콘 그림만 커지길 원함.

**구현**: `.tabbtn-icon`(칩)을 v0.143 이전인 50px로 되돌리고,
`.tabbtn img`(그림)는 52px로 키움 -- 칩(50px)보다 그림(52px)이
더 커서 칩 바깥으로 살짝 넘치는 형태. `.tabbtn-icon`에 `overflow:
hidden`이 없어서(단순 flex 중앙정렬 박스) 그림이 잘리지 않고
자연스럽게 칩 영역보다 조금 크게 보임 -- 칩 자체의 레이아웃 크기는
그대로라 탭바 전체 높이에는 영향 없음.

버전 144/0.144.0. 검증: Playwright로 설정 화면 스크린샷 재측정 --
`.tabbar` 높이가 v0.142와 동일한 75px임을 확인(칩/바 높이 변화 없음
확인), 스크린샷으로 그림이 커진 게 보이면서도 잘리거나 어색하게
겹치지 않는 것도 확인. `node --check`로 스크립트 블록 문법 확인.
순수 CSS 변경이라 네이티브 컴파일 검증은 필요 없음. 커밋/푸시 후 CI
트리거.

## v0.145 — 앱별 추적 토글 (시스템 앱 기본 꺼짐)

**배경**: 이전에 director가 "넥슨플레이나 스마트폰을 켜는것으로만
집계되는 데이터들... 시계앱이라던가... 순수 자기가 열어본 앱만을
대상으로 할 수 있나?"라고 물었던 것의 구현. 패키지명을 개발자가 미리
하드코딩하는 방식은 "내폰은 그러한데 다른 폰은 다른게 떠있고 다들
각자니까 힘든거야"라는 이유로 기각하고, 대신 "시스템 앱은 기본
꺼짐으로 시작하되 전부 토글로 켜고 끌 수 있게" 하는 방향으로 합의 --
"비공개 테스트 시작하면 알려줄게"로 미뤄뒀다가, 비공개 테스트 트랙
출시 및 도플리 등록을 마친 지금 "지금 그거 하자"로 착수.

**설계**: `AppTrackingPrefs`(신규) -- SharedPreferences에 사용자가
명시적으로 켠/끈 패키지 두 세트(`app_toggle_included`/
`app_toggle_excluded`)만 저장하고, 둘 다에 없는 패키지는 매번
`PackageManager`의 `FLAG_SYSTEM`/`FLAG_UPDATED_SYSTEM_APP`로 계산한
기본값(시스템 앱 -> 제외, 그 외 -> 포함)을 그대로 따름 -- 그래서
새로 설치되거나 업데이트된 앱도 마이그레이션 없이 항상 올바른
기본값으로 시작함.

**구현**:
- `AppTrackingPrefs.kt`(신규): `isSystemApp()`/`isExcluded()`/
  `setOverride()`.
- `UsageEventCollector.collect()`에 `applyUserExcludes` 파라미터 추가
  (기본 true) -- 실제 분석 경로(`analyzeToday()` 등)는 그대로 제외
  필터를 적용하지만, 설정 화면의 토글 목록(`IncidentAnalyzer.
  knownPackages()`)은 `false`로 호출 -- 이미 제외한 앱도 목록에 계속
  보여야 다시 켤 수 있기 때문. 기존 홈 런처 필터는 두 경우 모두
  무조건 적용(사용자가 토글할 대상이 아니었던 노이즈라 그대로 둠).
- `IncidentAnalyzer.knownPackages(lookbackDays=30)`: 최근 30일 사용
  이벤트에서 패키지명만 중복 제거해서 뽑음(`applyUserExcludes=false`
  로 수집).
- `NativeBridge.kt`: `getTrackedApps(): String`(패키지명/라벨/
  시스템여부/현재포함여부 JSON 배열), `setAppTracked(packageName,
  included: Boolean)` 추가. 둘 다 기존 `-keepclassmembers`
  proguard 규칙이 클래스 전체를 대상으로 하므로 별도 규칙 추가 불필요.
- `index.html`: 설정 "데이터" 그룹에 "추적 앱 관리" 행 추가 ->
  `openAppTrackingSheet()` -- 앱 라벨/패키지명 + 토글 스위치 목록.
  새 `.switch`/`.app-track-row` CSS(필 스위치 컴포넌트, 기존
  --line/--muted/#6758F5 팔레트 재사용). `toggleAppTracked()`가
  `N.setAppTracked()`로 바로 반영, 체크박스 자체 상태관리라 별도
  리렌더 불필요.

버전 145/0.145.0. 검증: Playwright로 (1) `N` 없는 프리뷰 모드에서
빈 상태("아직 기록된 앱이 없어요") 정상 렌더 확인, (2)
`page.addInitScript()`로 `window.OpenedAgainNative`를 페이지 스크립트
평가 전에 주입해 가짜 앱 3개(일반 앱 2개 켜짐, 시스템 앱 1개 꺼짐)로
목록이 라벨/패키지명/스위치 상태 모두 정확히 렌더되는지 스크린샷으로
확인, (3) 스위치 클릭 시 `N.setAppTracked('com.kakao.talk', false)`가
정확한 인자로 호출되는 것까지 확인. `node --check`로 스크립트 블록
문법 확인. 네이티브 Kotlin 변경(AppTrackingPrefs/UsageEventCollector/
IncidentAnalyzer/NativeBridge)은 이 샌드박스에 Android SDK가 없어
로컬 컴파일/실기기 확인 둘 다 불가능 -- CI 디버그 빌드 컴파일 성공
여부가 유일한 검증 수단이고, 실제 시스템 앱 분류가 기기별로 의도대로
동작하는지와 토글 UI 전체 플로우의 최종 확인은 director 쪽 실기기
테스트가 필요함을 공유. 커밋/푸시 후 CI 트리거.

## v0.146 — 전체 코드 검수 24건 수정

**배경**: director 요청으로 `code-review` 스킬(high effort, 8개
관점 병렬 서브에이전트: 라인별/불변조건제거/크로스파일 교차검증 3종 +
재사용/단순화/효율/altitude/컨벤션)을 opened-again-android 전체
코드베이스(`app/`/`core/`/`index.html`)에 대해 돌려 24건을 찾아
`ReportFindings`로 보고. director가 "다 고쳐줘"로 전부 수정 지시.

**구현** (실제 버그 6건):
- `NativeBridge.resetAllData()`: 리셋해도 `ReminderScheduler`/
  `IncidentCheckScheduler`가 계속 armed 상태로 남아있던 것과,
  `todays_card_date/type/rarity` 플래그가 `reveal_shown_date`처럼
  같이 지워지지 않던 것(삭제된 사건을 계속 가리키는 알림이 뜰 수
  있었음) 수정.
- `NativeBridge.shareIncident()`: 유일하게 `runCatching` 가드가
  없던 JSON 파싱 브리지 메서드 -- 잘못된 enum 값/JSON이면 브리지
  스레드에서 그대로 크래시.
- `ShareCardRenderer.kt`: 공유 카드에 항상 고정 `"CASE #4821"`
  플레이스홀더가 박혀 있어서(5개 등급 전부 동일), 인앱에서 보여주는
  실제 번호와 늘 달랐던 것을 index.html의 `caseNo(i)` 공식과 동일한
  `caseNo()`를 네이티브에 포팅해 해결(sum of char codes × 17 mod
  10000 -- 순수 함수라 JS 브리지로 새 데이터를 넘길 필요 없음).
  `wrapLines()`가 공백으로만 분리해서 일본어처럼 띄어쓰기 없는
  텍스트는 폭 체크 없이 통째로 한 줄에 그려지던 버그(`cur.isEmpty()`
  예외 처리가 첫 "단어"를 무조건 통과시켰음) -- 단어 단위로도 안
  맞으면 문자 단위로 쪼개는 `breakByChar()`로 대체. `stat`(사건
  상세 설명) 텍스트가 폭 체크 없이 한 줄로만 그려져 길면 패널
  밖으로 흘러나가던 것 -- `wrapLines()`로 줄바꿈 적용하고, 그 아래
  `quote`의 시작 Y좌표도 고정값 대신 `stat`이 실제로 몇 줄을
  차지했는지에 맞춰 동적으로 계산.
- `index.html`'s `read()`: `N.analyzeToday()`가 실기기에서 예외를
  던지면(Room/UsageStatsManager 오류, JSON 깨짐 등) 프리뷰 모드와
  똑같이 `demo()`의 가짜 샘플 사건을 보여주던 것 -- 실제 기기
  오류와 "그냥 N이 없는 프리뷰"를 구분해서, 실패 시에는 새 `{error:
  true}` 빈 상태("오늘의 기록을 불러오지 못했습니다" + 다시 시도
  버튼)를 보여주도록 분리. 권한 미허용 화면과도 별개임(권한은 있는데
  다른 게 깨진 경우).

**구현** (성능 4건):
- `SessionBuilder.kt`: 방문마다 `screenOffTimes.any{}`로 전체
  리스트를 재스캔하던 O(N×M) -- 양쪽 다 정렬돼 있고 하한값이 단조
  증가하므로 포인터 하나로 O(N+M)로 축소.
- `AppTrackingPrefs`/`UsageEventCollector`: `collect()`의 이벤트
  루프 안에서 매 이벤트마다 include/exclude StringSet 두 개를
  SharedPreferences에서 다시 읽던 것 -- `loadOverrides()`로 호출당
  한 번만 읽어 재사용하는 오버로드 추가(`systemAppCache`가 이미
  하던 방식과 동일).
- `HistoryRepository.record()`: 사건 하나당 `insertDiscoveryIfNew()`
  한 번씩 호출(암묵적 트랜잭션 N개) -- `List<Entity>`를 받는
  `insertDiscoveriesIfNew()`로 바꿔 단일 트랜잭션으로.
- `index.html`'s `computeStreak()`: `header()`가 호출될 때마다(=매
  `render()`) 매번 처음부터 다시 걸어서 계산 -- `state.history.days`가
  실제로 갈아끼워지는 `refresh()` 안에서만 `state.streak`로 캐시,
  `header()`는 그 캐시만 읽음. `compactPkg()`가 `N.appLabel()`
  브리지를 호출마다 다시 타던 것 -- `render()`마다 비우는
  패키지명 캐시로 메모이즈.

**정리/중복 제거**: `localDateKey()`/`"app_prefs"`+`"language"`
읽기/`appLabel()` 조회/`archiveRarityClass()`/`backgroundAsset()`의
size·suffix 도출이 각각 3곳 이상 따로 구현돼 있던 것을 공용 함수
하나씩으로 통합(`IncidentAnalyzer.localDateKey()`를 companion으로
공개, 신규 `Context.appPrefs()` 확장 함수, `getTrackedApps()`가
`appLabel()` 재사용, `archiveRarityClass()`가 `rarityClass()` 호출,
`ShareCardRenderer`의 `backgroundSizeSuffix()` 분리). index.html의
`isOpalHidden()` 헬퍼로 `i.type==='HIDDEN_NIGHT_ACTIVITY'` 중복 체크
통합(단, `rarityBadge()`/`cardPatternBg()`가 그 값으로 하는 일 자체는
의도적으로 서로 반대 방향이라 그대로 둠), `iconFor()`/
`sceneMarkUrl()`의 6단 삼항연산자 체인을 `names`/`punch` 테이블과
같은 룩업 객체 방식으로 교체. 가장 큰 정리는 index.html 전역에
흩어진 `try{N&&N.X&&N.X(args)}catch(e){}` 형태 20곳 전부를 `callNative()`
한 함수로, `open*Sheet()`/`open*Confirm()` 12곳이 각자 다시 쓰던
`#overlay`/`.modal`/`.sheet` 셸을 `sheetModal(bodyHtml, footerHtml)`
하나로, `requestReviewManual`/`purchaseRemoveAds`/`restorePurchases`
세 개의 거의 동일한 "프리뷰면 토스트, 아니면 네이티브 호출" 함수를
`previewGuardedNativeCall()`로 통합.

**검토 후 변경 안 함**: `demo()`의 `type.startsWith('HIDDEN')` 네이밍
컨벤션은 `IncidentDetector.kt`를 확인한 결과 HIDDEN_LOOP/
HIDDEN_NIGHT_ACTIVITY가 항상 Rarity.HIDDEN이라는 이미 문서화된
불변조건과 정확히 일치하는 것을 확인 -- 프리뷰 전용 샘플 데이터라
실제 위험도도 낮고, 추측이 아니라 검증된 전제라 그대로 둠(주석으로
근거만 남김).

버전 146/0.146.0. 검증: `node --check`로 추출한 스크립트 블록 문법
확인. Playwright로 (1) 리팩터 전/후 12개 sheet 모달 각각의 렌더
HTML을 직접 diff -- `exitApp` 버튼의 `onclick`이 의도한 대로
`callNative('exitApp')`로 바뀐 것 한 곳만 다르고 나머지는 바이트
단위로 동일함을 확인, (2) `callNative`/`sheetModal`로 바뀐 호출
지점들이 실제로 올바른 인자로 네이티브 메서드를 호출하는지
(`resetAllData`, `setAppTracked('com.test.app', false)`,
`exitApp` 클릭 시 호출됨) 직접 확인, (3) `N.analyzeToday()`가
예외를 던지는 경우와 프리뷰(N 없음) 두 시나리오를 각각 띄워 전자는
새 에러 상태를, 후자는 기존 `demo()` 가짜 데이터를 그대로 보여주는
것으로 분기가 올바름을 확인, (4) 전체 탭(cases/records/archive/
settings) 순회 + 모든 설정 시트를 열었을 때 콘솔/페이지 에러 0건.
네이티브 Kotlin 변경은 이 샌드박스에 Android SDK가 없어 로컬
컴파일/실기기 확인 둘 다 불가능 -- 각 diff를 직접 다시 읽으며
타입/시그니처가 호출부와 일치하는지 수동 검토했지만, CI 디버그 빌드
컴파일 성공 여부가 유일한 자동 검증 수단임. 커밋/푸시 후 CI 트리거.

## v1.0.0 — 프로덕션 승격 (버전 네이밍만 변경)

**배경**: v0.146.0 릴리스 빌드가 성공한 날, director가 "오늘
프로덕션 신청일임"이라며 Play Console 프로덕션 신청을 진행하다가
"지금 빌드되어있는걸 1.0.0으로 승격시킬수있음?"이라고 요청.

**구현**: 코드 변경 없음, 버전 식별자만 변경 -- `versionName`을
`"0.146.0"` -> `"1.0.0"`(최초 프로덕션 릴리스다운 네이밍)으로,
`versionCode`는 `146` -> `147`로 1 증가(Play Console은 업로드마다
versionCode가 반드시 증가해야 하므로, 이미 빌드됐던 146과 구분되는
새 빌드를 만들기 위해 증가시킴 -- 재사용/되돌리기 불가능한 값이라
증가만 함). `index.html`의 `APP_VERSION` 상수도 동일하게 `'1.0.0'`
으로 동기화.

버전 147/1.0.0. 검증: `node --check`로 스크립트 블록 문법 확인 --
순수 버전 문자열 변경이라 로직 자체에 대한 추가 검증은 필요 없음.
커밋/푸시 후 릴리스(서명) 빌드 트리거.

## v1.0.1 — 출시 전 정리 2건 (개인정보방침 초안 문구, 리뷰 버튼)

**배경**: director가 프로덕션 신청 이후 다음 빌드에 반영할 두 가지를
지적: (1) 설정의 개인정보처리방침 화면 맨 아래에 "이 화면은 코드
동작 기준 초안이며 스토어 등록 전 검토가 필요합니다" 같은 개발용
안내 문구가 그대로 실사용자에게 보이고 있었음 -- 릴리스 버전답게
정리 필요. (2) "리뷰 남기기"(설정 행 / 앱종료 모달의 "⭐ 앱 평가하기"
버튼 / LEGENDARY·HIDDEN 발견 후 자동 안내 시트)를 탭해도 아무
팝업도 뜨지 않음 -- Google Play In-App Review API 자체의 알려진
동작(자체 쿼터가 대부분의 요청을 조용히 건너뛰며, 앱 쪽에서는 그걸
감지하거나 재시도할 방법이 없음)이라 코드 버그로 고칠 수 있는
부분이 아니었음. director 의견: 그냥 스토어 페이지로 이동시켜서
직접 남기게 하는 편이 낫겠다는 판단.

**구현**:
- `index.html`'s `openPrivacySheet()`: ko/ja/en 세 버전 모두에서
  "최종 수정: ..." 뒤에 붙어있던 "이 화면은 초안이며 검토가
  필요합니다" 류의 문구를 제거하고 날짜만 오늘(2026-11-11)로 갱신.
  문의 이메일(`db5704@gmail.com`)은 개인정보처리방침에 실제로
  필요한 연락처라 그대로 유지.
- `ReviewPromptManager.kt`: Play In-App Review API
  (`ReviewManagerFactory`/`requestReviewFlow`/`launchReviewFlow`)를
  완전히 걷어내고, 패키지명으로 `market://details?id=...` 인텐트를
  직접 여는 `openStoreListing()`으로 교체(Play 스토어 앱이 없으면
  `https://play.google.com/store/apps/details?id=...` 웹 링크로
  폴백). `shouldShowAutoPrompt()`/`setAutoPromptOptedOut()`(LEGENDARY/
  HIDDEN 발견 후 앱 자체 확인 시트를 또 보여줄지 여부)는 그대로 둠 --
  director가 지적한 건 "탭했을 때 실제로 일어나는 일"이지, 그 전의
  확인 시트 UX 자체가 아니었음.
- `NativeBridge.kt`'s `requestReviewManual()`: `reviewPromptManager.
  requestReviewNow{}` 호출을 `reviewPromptManager.openStoreListing()`
  로 교체. 세 호출부(설정 행/앱종료 모달/자동 확인 시트의 확인 버튼)
  모두 JS 쪽 함수명(`requestReviewManual()`)은 그대로라 index.html
  변경 없이 네이티브 구현만 바뀜.
- `app/build.gradle.kts`: 더 이상 쓰지 않는
  `com.google.android.play:review-ktx` 의존성 제거.

버전 148/1.0.1. 검증: Playwright로 `requestReviewManual()` 호출 시
네이티브 브리지가 (목으로) 정상 호출되는 것과, 개인정보처리방침
시트 텍스트에 "검토가 필요"/"초안" 문구가 더 이상 없고 "최종 수정"
날짜가 갱신된 것을 확인. `node --check`로 스크립트 블록 문법 확인.
네이티브 Kotlin 변경(ReviewPromptManager/NativeBridge)은 이 샌드박스에
Android SDK가 없어 로컬 컴파일/실기기 확인 둘 다 불가능 -- diff를
직접 다시 읽으며 타입/시그니처 확인, `market://` 인텐트가 실제
Play 스토어 앱으로 연결되는지는 director 쪽 실기기 확인이 필요함.
커밋/푸시 후 CI(디버그) + 릴리스(서명) 빌드 모두 트리거.

## v1.0.2 — 홈 배너 MONI 잘림 버그

**배경**: director가 실기기 스크린샷을 보내며 "저 통계 위에 모니가
짤렸잖아" -- 홈 화면 배너(`.hero`) 안의 MONI 캐릭터 이미지가 오른쪽이
잘린 채로 보임. 처음엔 화면에 보인 "넥슨플레이 21회 5초컷 EPIC/
SCORE 80" 사건 카드 쪽이 이상한가 싶어 점수/등급 공식을 먼저
검산했는데(`baseScore(EPIC)=60 + min(21,20)=20 = 80`, 등급 기준도
20~39회 구간 EPIC 맞음 -- 정상) director가 진짜로 말한 건 그게
아니라 배너의 MONI 잘림이었음.

**원인**: Playwright로 실제 기기와 비슷한 뷰포트(412px)에서 재현
성공. `.hero`는 `display:flex`인데 텍스트를 감싼 `<div>`가 flex
기본값인 `min-width:auto`라서, 긴 제목 한 줄이 들어오면 그 줄의
"줄바꿈 없는 최소 너비"보다 더 줄어들길 거부하고, 대신 옆의
`.hero-moni`(MONI 이미지, 원래 120x108 고정)가 flex 계산상
찌그러지면서 박스가 `.hero`의 오른쪽 경계를 넘어가 버리고, `.hero`의
`overflow:hidden`이 그 넘어간 부분을 그대로 잘라버렸음. 이어서 그걸
고치고 나니 두 번째 버그가 드러남: `MONIの本日の報告書が届きました。`
처럼 라틴 문자 "MONI"가 공백 없이 일본어와 바로 붙은 문장은, 지금 쓰고
있는 `word-break:keep-all`이 전체를 "띄어쓰기 없는 한 단어"로 취급해서
아예 줄바꿈을 포기하고 — 좁아진 박스 폭(224px)보다 실제 텍스트 폭
(311px)이 넘치는데도 줄바꿈 안 되고 그대로 MONI 이미지 밑에
깔려버림(두 버그가 순서대로 겹쳐서 같은 자리에서 다른 방식으로
터진 것).

**구현**:
- `.hero .hero-moni`에 `flex-shrink:0` 추가 -- MONI 이미지가 항상
  120x108 고정 크기/위치를 유지하도록.
- `.hero>div:first-child`(제목+부제 텍스트를 감싸는 div)에
  `min-width:0;flex:1 1 0` 추가 -- flex 기본 동작 때문에 줄어들길
  거부하던 걸 풀어줌.
- `.hero h2`/`.hero p`에 `overflow-wrap:anywhere` 추가 -- `word-break:
  keep-all`이 라틴+CJK 혼용 문장을 통째로 안 쪼개는 극단적인 경우의
  안전장치(다른 멀쩡히 줄바꿈되던 문구들의 동작은 그대로 유지, 정말
  박스보다 넘치는 경우에만 강제로 쪼갬).

버전 149/1.0.2. 검증: Playwright로 HERO_QUIP_POOL의 5개 문구 전부
ko/ja 두 언어, 360px/412px 두 뷰포트에서 `h2.scrollWidth>clientWidth`
(줄바꿈 실패)와 MONI 이미지가 `.hero` 오른쪽 경계를 넘는지
(`getBoundingClientRect` 비교) 둘 다 0건 확인, 실제 director가 겪은
그 문구("MONIの本日の報告書が届きました。")를 강제로 주입해 수정
전/후 스크린샷으로 직접 비교(수정 전: 잘림+겹침, 수정 후: 2줄로
자연스럽게 줄바꿈되고 MONI 전체가 카드 안에 들어옴). 전체 탭 순회
콘솔 에러 0건. `node --check` 통과. 순수 CSS 변경이라 네이티브 컴파일
검증은 필요 없음. 커밋/푸시 후 CI(디버그) + 릴리스(서명) 빌드 모두
트리거.

## v1.0.3 — 크리스마스 SPECIAL 카드 + 홀리데이 앱 아이콘

**배경**: director가 레전더리 카드 샘플을 보여달라고 한 뒤 "이걸
토대로 크리스마스 카드를 만들어야겠어 스페셜등급으로"라며 자체 제작
목업 이미지를 공유. 확인 질문에 "특정 기간(12/24~25) 동안 자동 지급"
방식과 "GPT용 핸드오프 패킷"을 director가 직접 만들 테니 코드 쪽은
미리 준비해달라는 데 합의("응 미리 준비해줘"). 이후 director가 실제
GPT로 생성한 6장의 에셋(프레임/메달리온/레어도 심볼/사건 일러스트/
공유용 정사각형·세로 배경)을 전달, 카드 문구도 director 쪽 레퍼런스로
확정("굴뚝 침입 사건" / "선물은 고맙지만, 신분증부터다냥!"). 마지막으로
director가 Play 콘솔 스토어 등록 아이콘을 같은 톤의 새 크리스마스
이미지로 직접 교체한 뒤, 앱 내 런처 아이콘도 맞춰야 하지 않겠냐고
물어 함께 교체.

**구현**:
- `core/Models.kt`: `Rarity` enum 맨 뒤에 `SPECIAL` 추가(기존
  `DetectorRegression.kt`의 `>= Rarity.EPIC` 비교가 선언 순서에
  의존하므로 반드시 끝에 추가), `IncidentType`에 `CHRISTMAS_SPECIAL`
  추가.
- `core/IncidentDetector.kt`/`core/DailyReportEngine.kt`: `baseScore`/
  `rarityWeight`에 `Rarity.SPECIAL` 분기 추가(exhaustive `when` 유지).
- `core/IncidentCatalog.kt`: `IncidentType.CHRISTMAS_SPECIAL` 항목
  추가 -- 이게 빠지면 `NativeBridge.analyzeToday()`의 `archive.items`에
  아예 안 잡혀서, 코드가 다 맞아도 실기기 보관함 화면엔 칸 자체가
  영원히 안 뜨는 상태였음(director의 "보관함이나 홈화면에도 잘
  나옴?" 질문으로 직접 찾아서 고침).
- `app/.../IncidentAnalyzer.kt`: `christmasSpecialIncident(zone)` 추가
  -- 매일 호출되는 `analyzeToday()`에서 기기 로컬 날짜가 12/24~25일
  때만 고정 점수(300) SPECIAL 카드를 끼워 넣음. `IncidentDetector.
  detectDay()` 안이 아니라 여기 둔 이유: 그쪽은 core 모듈 자체
  테스트(`DetectorRegression.kt`/`DetectorSmoke.kt`)가 직접 호출하는
  경로라, 날짜 분기가 거기 있으면 매년 12/24~25에만 테스트가
  flaky해짐.
- `app/.../ShareCardRenderer.kt`/`CardStyle.kt`: 기존 등급별 애셋 경로
  함수(`raritySymbolAsset`/`backgroundAsset`/`incidentIllustrationBase`)
  대부분이 `rarity.name.lowercase()` 식으로 이미 일반화돼 있어서
  `SPECIAL` 분기만 추가하면 끝났음. `CASE #${caseNo(...)}` 생성부만
  `CHRISTMAS_SPECIAL`일 때 해시 대신 고정 문자열 `"CASE #XMAS"`를
  내보내도록 분기 추가. `CardStyle`에 크리스마스 톤(진홍/숲녹색)
  `TcgPalette`/`FoilTitleStyle` 추가.
- `index.html`: `names`/`punch`/`detail()`에 director 확정 문구 반영,
  `RARITY_RANK`/`rarityBadge()`의 맵(실제 함수 공백이었음 -- 없으면
  `<img>` src가 `undefined`)/`incidentVisual()`/`caseNo()`(`CASE #XMAS`
  미러링)/CSS `.special` 룰 추가, `tcgPalette()`/`foilTitleStyle()`/
  `holoSpectrum()`의 JS 미러에도 동일한 크리스마스 톤 추가하고
  `impact`(홀로 이펙트) 플래그에 SPECIAL 포함. `openArchiveDetail()`의
  "등급 하나뿐인 타입" 분기 조건을 `type.startsWith('HIDDEN')`에서
  `||type==='CHRISTMAS_SPECIAL'`로 확장하고 하드코딩된 `'HIDDEN'`
  인자를 타입별로 분기하도록 일반화. 디버그 빌드 전용
  `debugPreviewChristmas()`/설정 행 추가(12/24~25 기간 외에도 실기기
  확인 가능). director 피드백으로 두 차례 더 수정: (1) 카드 아트
  우상단 "scene-mark" 배지가 전용 아이콘이 없어 기본값(돋보기+발바닥
  탐정 배지)으로 떨어지던 것을 director 지정 눈꽃 이미지로 교체,
  (2) 1차 임시 문구를 director 최종 확정 문구로 교체.
- 앱 런처 아이콘: `art/ADAPTIVE_ICON_SPEC.md` v2가 문서화한 것과 같은
  공정으로 v3 세트 생성 -- 어댑티브 아이콘 foreground를 Android
  66/108 안전영역 비율로 축소해 중앙 배치하고, 소스 이미지 모서리
  톤에서 뽑은 짙은 소나무색 방사형 그라데이션을 배경 레이어로 사용.
  레거시 `ic_launcher`/`ic_launcher_round`(minSdk=29라 실기기에
  실제로는 절대 안 쓰임, 툴링 완결성용)는 소스에 둥근 모서리가 미리
  없어서 라운드사각형/원형 마스크를 직접 적용해 생성. 원형/스쿼클
  마스크 합성 테스트로 모니/폰/돋보기가 두 크롭 모두에서 안 잘리는 것
  확인.

버전 150/1.0.3. 검증: Playwright로 실제 `render()` 전체 파이프라인을
구동해 홈 화면("오늘의 사건" 카드), 보관함 그리드(15칸, 발견 후
카드 표시 확인), 보관함 단일 카드 상세 시트, 공유 텍스트(`CASE
#XMAS`)까지 전부 깨진 이미지/콘솔 에러 0건으로 확인. `node --check`
통과. 네이티브 Kotlin 변경(core 5개 파일 + app 2개 파일)은 CI 디버그
빌드가 두 차례 모두 성공(enum 끝에 추가한 `Rarity.SPECIAL`로 인해
`core`의 기존 ordinal 비교 테스트가 깨지지 않는 것 포함)하는 것으로
컴파일 검증, 이 샌드박스엔 Android SDK가 없어 로컬 컴파일/실기기
테스트는 불가능. 아이콘 교체는 리소스 전용 변경이라 별도 네이티브
로직 검증 불필요, CI로 빌드만 재확인. 실기기에서의 최종 모양/12월
24~25일 실제 동작 확인은 director 쪽 몫으로 남음. 커밋/푸시 후
CI(디버그) + 릴리스(서명) 빌드 모두 트리거.

## v1.0.4 — 설 연휴 한정 홈 아이콘 (버전업 필요성 포함)

director가 12/22에 홈 화면 런처 아이콘을 크리스마스 v3에서 설 연휴
(새해) MONI 아이콘으로 바로 바꿔달라고 요청 (v3 이전 기본 아이콘으로도
되돌리지 말고), 1/7까지 사용 예정(그 이후는 아직 미정).

- `art/icon_pack_2026-12-22/`: director가 준 1024x1024 마스터로
  `ADAPTIVE_ICON_SPEC.md` v3와 동일한 공정으로 전체 밀도별 세트 생성 —
  foreground는 66/108 안전영역 비율(61%, 625px)로 축소 후 코너 톤으로
  플랫 패딩, background는 같은 톤 계열의 radial gradient, 레거시
  `ic_launcher`/`ic_launcher_round`는 마스터에 rounded-rect/circle
  마스크를 직접 적용 (minSdk=29라 실기기 미사용, 툴링 호환용).
  circle/squircle 마스크 합성으로 모니 얼굴/탐정모자/돋보기/양 말풍선/
  스카프가 전부 여유 있게 크롭 안쪽에 들어오는 것 확인(이미지 확인,
  실기기 확인 아님).
- 처음엔 director가 지정한 시각(12/26 새벽 2시 KST)에 맞춰 소스팩만
  먼저 커밋/푸시해두고, 실제 `mipmap-*` 반영은 예약된 스케줄 작업으로
  미뤄뒀음. director가 "지금 바로 교체해줘"라고 해서 예약을 끄고 즉시
  반영.
- **버전을 왜 올려야 하는지**: 처음엔 과거 아이콘 교체 선례(353865b,
  당시엔 버전 안 올림)를 그대로 따라 버전을 안 올렸는데, director가
  "왜 그대로임?" / "같은건 못올린다니까?"로 지적함 — 그 선례는 다음
  기능 출시(크리스마스 SPECIAL 카드, 결국 1.0.3/150) 때 같이 묶여서
  버전이 올라간 경우였고, 이번엔 묶을 다음 기능이 없어 이 아이콘
  교체 자체가 출시 단위임. Play 콘솔은 이미 배포된 versionCode(150,
  크리스마스 아이콘으로 라이브)를 재업로드할 수 없어서, 버전을 안
  올리면 이 아이콘 교체는 레포에만 존재하고 실제 사용자에게는 절대
  전달되지 않음.
- `versionCode` 150->151, `versionName` "1.0.3"->"1.0.4",
  `index.html`의 `APP_VERSION` 동기화, 출시노트 3개 언어(ko/ja/en)를
  아이콘 교체 내용으로 새로 작성.
- 네이티브 변경은 아이콘 리소스뿐(Kotlin/JS 로직 변경 없음), CI(디버그)
  빌드 성공으로 확인. 이 샌드박스엔 Android SDK가 없어 로컬 컴파일/
  실기기 테스트는 불가능 — 실기기에서의 최종 모양은 director 쪽 몫.
  커밋/푸시 후 CI(디버그) 트리거, 서명 릴리스 빌드는 아직 미트리거.
