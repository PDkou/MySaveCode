설 연휴(새해) 한정 홈 아이콘 소스팩 -- 2026-12-22 준비, v1.0.3(versionCode 150)
기준.

director 지시: "12/26일날 홈아이콘을 (크리스마스판으로도, 원래판으로도
되돌리지 말고) 이걸로 변경, 1/7까지 사용 예정."

- moni_master_1024_lny.png: director가 준 원본 마스터 (4.webp, 1024x1024,
  풀블리드 정사각형, 코너 둥글림 없음 -- v3 크리스마스 소스와 같은 성격).
- moni_play_store_512_lny.png: director가 같이 준 512 사이즈본 (5.png).
  Play 콘솔 스토어 아이콘은 director가 직접 올리는 영역이라 앱에는
  번들하지 않음 -- 기록용으로만 보관.
- moni_adaptive_safe_flat_1024_lny.png: 마스터를 66/108 안전영역 비율(61%,
  625px)로 축소해 1024 캔버스 중앙에 배치하고 코너 톤(srgb(16,2,89))으로
  나머지를 채운 플랫 합성본 -> ic_launcher_foreground 전체 밀도.
- moni_adaptive_background_1024_lny.png: 같은 코너 톤 계열의 radial
  gradient(중앙 밝은 쪽 srgb(48,20,150) -> 가장자리 srgb(16,2,89)) ->
  ic_launcher_background 전체 밀도. 평상시엔 foreground가 완전히 덮어서
  런처의 눌림/패럴랙스 애니메이션 중에만 잠깐 보임 (v2/v3와 동일 패턴).
- moni_app_icon_master_1024_lny.png: 마스터에 rounded-rect 마스크를 직접
  적용한 버전 -> 레거시 ic_launcher (minSdk=29라 실기기에선 안 쓰임, 툴링
  호환용). ic_launcher_round는 같은 마스터에 circle 마스크를 적용해서
  별도 생성(이 디렉터리엔 미포함, mipmap_out/*/ic_launcher_round.png 참고).
- mipmap_out/{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}/: 위 네 종류를 실제 안드로이드
  밀도별 치수로 리사이즈해 둔, 12/26에 app/src/main/res/mipmap-*/로 그대로
  복사해 넣을 완성본.
- preview_circle_mask_contrast.png / preview_squircle_mask_contrast.png:
  마젠타 배경에 circle/squircle 마스크를 적용해 OEM 크롭 상황을 미리 본
  QA용 이미지. 모니 얼굴/탐정모자/돋보기/양 말풍선/스카프 전부 여유 있게
  안쪽에 들어오는 것 확인함(눈으로 직접 확인, 1024/432 기준). 절대
  런처 아이콘으로 쓰지 않음.

**아직 app/src/main/res/mipmap-*/에는 반영 안 함** -- director 지시대로
12/26에 반영 예정. 그 전까지는 기존 크리스마스 아이콘(v3, 2026-11-24)이
그대로 유지됨. 1/7 이후 무엇으로 바꿀지는 아직 안 정해져서 추측하지
않음 -- 그 시점에 다시 확인 필요.
