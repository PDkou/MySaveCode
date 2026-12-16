# 06. 공유 카드가 그려지는 법 — `ShareCardRenderer.kt` + `CardStyle.kt`

> 대상 파일: `app/src/main/java/com/howling/openedagain/ui/ShareCardRenderer.kt`
> (814줄), `CardStyle.kt` (141줄)

## 6.0 가장 먼저 알아야 할 것: 이건 "캡처"가 아니라 "재구현"이다

사용자가 카드 공유 버튼을 누르면, **index.html의 CSS 카드를 스크린샷
찍는 게 아니다.** 완전히 별도의 **Android `Canvas` 기반 그리기
파이프라인**이 처음부터 다시 카드를 그린다. 이유: 공유 이미지는
WebView 화면 해상도와 무관하게 고정된 고해상도(1080×1080 또는
1080×1920)로 나와야 하고, Instagram 스토리 공유 같은 포맷별 요구사항도
맞춰야 하기 때문.

**이게 의미하는 것**: `index.html`의 카드 디자인과 `ShareCardRenderer`의
카드 디자인은 **두 사람이 독립적으로 구현한 것 같은 두 벌의 코드**다.
하나를 고치면 보통 다른 쪽도 맞춰 고쳐야 하고, 둘이 어긋나면 "인앱
화면엔 맞는데 공유 이미지엔 틀리다" 같은 버그가 생긴다 — **실제로 이번
세션에서 정확히 이런 버그를 2건 발견해서 고쳤다** (HIDDEN 등급 배지가
공유 이미지에선 "HIDDEN 01/02" 구분 없이 그냥 "HIDDEN"으로만 나오던
것, 그리고 알림 문구에도 같은 문제가 있던 것). 이 코드를 고칠 때 항상
"JS 쪽의 대응되는 함수도 같이 봐야 하나?"를 먼저 물어야 한다.

## 6.1 호출 경로

```
NativeBridge.shareIncident(incidentJson, title, punchline, detail, format, lang)
  → DetectedIncident로 파싱
  → ShareCardRenderer(activity).render(incident, title, punchline, detail, format, lang)
      → drawTcgCard(...) 가 실제로 Canvas에 그림
  → saveAndShare(bitmap, chooserTitle)
      → 캐시 전용 파일 + FileProvider content:// Uri로 OS 공유 시트 호출
      (갤러리에 영구 저장하지 않음 — 사용자가 공유 시트에서 직접
       "저장"을 선택하지 않는 한)
```

`title`/`punchline`/`detail` 세 문자열은 **전부 JS가 이미 계산해서
넘겨준 완성된 문장**이다 — Kotlin은 이 문장을 스스로 다시 만들지
않는다 (01_architecture_overview.md의 "소스 오브 트루스" 절 참고).
Kotlin이 독립적으로 계산하는 건 **배지 텍스트, CASE#, 에셋 경로,
색상/팔레트** 뿐이다.

## 6.2 `CardLayout` — 고정 좌표계

카드 자체는 네이티브 해상도 `1024×1536`(세로 TCG 카드 비율)로 정의된
고정 좌표들(`HEADER`, `ART`, `INFO`, `EMBLEM_CX/CY/D` 등)을 갖고,
`scale = rect.width() / CardLayout.W` 하나로 전체를 균일하게 확대/축소
한다 — 요소 하나하나를 따로 재계산하지 않는다는 게 이 레이어 설계의
핵심 원칙(코드 주석: "절대 요소별로 따로 계산하지 말 것").

## 6.3 그리는 순서 (레이어, 아래→위)

1. **프레임 배경** (`frameBgAsset(rarity)` = `cards/frame_bg/<rarity>.webp`)
   — 네이티브 비율이 이미 1024:1536이라 그냥 늘려 붙이면 안 잘림.
2. **아트 윈도우**: 사건 일러스트(`incidentIllustrationAsset`)를 둥근
   사각형으로 클립해서 cover-fit, 테두리는 등급색 스트로크.
3. **엠블럼 글로우** (헤더보다 먼저 그려야 블러가 헤더 영역까지 자연스럽게
   번짐).
4. **헤더 패널** (반투명, HIDDEN만 알파값이 조금 다름 — 210 vs 235).
5. **등급 라벨 칩**: 모든 등급이 자기 색의 채워진 알약 모양을 받음.
   **HIDDEN만** 그라데이션 + 양옆 반짝이 별 장식이 추가되는 특별
   처리 (director: "가장 얻기 힘든거니까 좀 더 화려하게").
   → **라벨 텍스트는 `rarity.name`이 아니라, HIDDEN일 땐 opal
   플래그로 "HIDDEN 01"/"HIDDEN 02"를 직접 조립한다** (이번 세션에
   고친 버그가 바로 이 지점이었다 — `opal` 값을 `render()`에서
   계산해놓고 `drawTcgCard()`로 전달을 안 해서 그냥 `rarity.name`
   ("HIDDEN")만 쓰고 있었다).
6. **타이틀**: EPIC 이상은 foil(그라데이션+외곽선+글로우), 그 외는
   단색. 패널 폭보다 길면 **줄바꿈하지 않고 글자 크기를 줄여서**
   맞춘다(최소 크기 바닥 있음) — 헤더 패널이 두 줄을 수용할 만큼
   높지 않아서.
7. **정보 패널**: `stat`(detail 문장) → `quote`(punchline) → 다이아몬드
   구분자 → `CASE #` 칩 + 로고, 이 순서로 **위에서부터 동적으로 쌓임**.
   `stat`/`quote` 둘 다 `wrapLines()`로 줄바꿈되고, 그 다음 요소의
   y좌표는 **앞 요소가 실제로 몇 줄을 썼는지**에 따라 밀려 내려간다.
   단, `CASE #` 칩 자체는 `INFO.bottom`에서 고정 오프셋으로 배치되는
   별개 로직이라, stat/quote가 너무 길어지면 이론적으로 겹칠 수 있는
   지점 — 실제 콘텐츠 길이로는 아직 겹친 적이 확인되지 않았다(이
   문서 작성 중 수치로 검산해봄).
8. **CASE# 칩 + 로고 워드마크**: `caseNo(incident.type.name)` —
   아래 6.5절. 로고는 `lang`에 따라 `logo_ko.webp`/`logo_jp.webp`.
9. **엠블럼 메달리온 + 심볼**: 메달리온 쉘 이미지 위에 등급 심볼을
   얹음. **HIDDEN만 심볼 이미지가 없고**(`raritySymbolAsset()`이
   `null` 리턴), 대신 전용 코드로 "흐릿한 이중 글로우 링 + 빛나는
   점 10개 + 블러 처리된 '?' 글리프"를 직접 그린다 — director:
   "히든 앰블렘이랑 타이틀은 좀 더 히든스럽게" (다른 등급의
   화려한-스파클 느낌이 아니라 "조용하고 신비로운" 느낌으로).

## 6.4 `CardStyle.kt` — 등급별 색상 테이블

```kotlin
data class TcgPalette(border, glow, text, panel, medalFix, fx, chipTextColor)
data class FoilTitleStyle(colors: IntArray, outline, glow, vertical: Boolean)

object CardStyle {
    fun tcgPalette(rarity: Rarity): TcgPalette       // 6개 등급 전부 분기 (exhaustive when)
    fun foilTitle(rarity: Rarity): FoilTitleStyle?   // EPIC/LEGENDARY/HIDDEN/SPECIAL만 non-null
    fun isOpalHidden(type: IncidentType) = type == IncidentType.HIDDEN_NIGHT_ACTIVITY
}
```

`medalFix`는 메달리온 쉘 PNG들이 저마다 "자기 캔버스 안에서 링이 차지하는
비율"이 달라서(EPIC/LEGENDARY 쪽 장식이 더 가장자리까지 뻗어있음) 생긴
보정값 — 없으면 같은 리터럴 크기로 그려도 등급마다 링 두께가 달라
보인다.

`isOpalHidden(type)`이 바로 "HIDDEN 01 vs HIDDEN 02"를 가르는 기준이다
— **타입이 `HIDDEN_NIGHT_ACTIVITY`인지만** 본다(다른 HIDDEN 타입인
`HIDDEN_LOOP`는 opal=false=01). `vertical` 플래그는 그라데이션 방향
문제: 밝은 패널(EPIC/LEGENDARY/SPECIAL) 위에서 **가로** 그라데이션을
쓰면 글자 위치에 따라 어떤 글자는 가장 밝은(=거의 안 보이는) 구간에
걸릴 수 있어서, 세로 그라데이션(모든 글자가 똑같은 그라데이션 단계를
받음)을 쓴다. HIDDEN만 패널이 어두워서 가로 무지개 스윕이 안전하다.

## 6.5 `caseNo()` — index.html과 반드시 1:1 일치해야 하는 해시

```kotlin
private fun caseNo(type: String): String {
    val sum = type.sumOf { it.code } * 17
    return (sum % 10000).toString().padStart(4, '0')
}
```

index.html의 `caseNo(i)`를 그대로 포트한 것 — "타입 이름 문자열의 각
문자 코드 합 × 17 mod 10000"이라는 **순수 함수**라서, 같은
`incident.type.name` 문자열에 대해선 **항상 똑같은 4자리 숫자**가
나온다(날짜/시간과 무관, 매번 똑같음 — "사건 번호"라기보다 "타입
번호"에 가깝다는 뜻이기도 함). `CHRISTMAS_SPECIAL`만 이 해시 대신
고정 문자열 `"CASE #XMAS"`를 쓰도록 양쪽(JS/Kotlin)에 분기가 따로
들어가 있다 — 하나만 고치면 어긋난다.

## 6.6 자주 헷갈리는 "반대 방향" 규칙 하나

HIDDEN의 opal(01/02) ↔ 에셋 파일명 매핑은 에셋 **종류별로 방향이
반대**다:

| 에셋 종류 | opal=true | opal=false |
|---|---|---|
| `brand/rarity_symbols/rarity_hidden_*.webp` (배지 아이콘) | `_02` | `_01` |
| `backgrounds/share/.../bg_hidden_*.webp` (배경, `backgroundAsset()`) | `_01` | `_02` |

index.html 쪽 주석에 "절대 두 쪽이 같은 방향일 거라고 가정하지 말 것"
이라고 명시적으로 경고되어 있다 — 실제로 둘이 반대 방향이고, 둘 다
의도된 것(각 에셋 묶음을 만든 시점의 파일명 규칙이 서로 달랐을 뿐).
`ShareCardRenderer.kt`의 `backgroundAsset()`도 이 "배경 쪽" 방향
(opal=true→hidden_01)을 따른다 — JS와 Kotlin이 이 특정 규칙에 한해서는
**일치**한다.

## 다음

- 이 렌더러가 호출되는 입구(`NativeBridge.shareIncident`) → `05_native_bridge_reference.md`
- 같은 디자인의 JS 쪽 구현(`tcgPalette()`/`foilTitleStyle()`/`rarityBadge()`
  등)과 정확히 어디가 대응되는지 → `07_frontend_index_html.md`
