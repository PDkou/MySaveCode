# 08. 플로우차트 모음

> GitHub에서 이 파일을 열면 아래 ```mermaid``` 블록들이 자동으로 그림으로
> 렌더링된다. 로컬에서 안 보이면 mermaid.live 같은 뷰어에 블록 내용을
> 붙여넣으면 된다.

## 8.1 데이터 흐름: 원시 사용량 → 카드 한 장

```mermaid
flowchart TD
    A["Android UsageStatsManager\n(OS가 계속 기록하는 원시 이벤트)"] -->|"UsageEventCollector.collect()"| B["List&lt;AppUsageEvent&gt;\n(FOREGROUND/BACKGROUND/SCREEN_ON/\nSCREEN_OFF/UNLOCK)"]
    B -->|"필터: 홈런처 제외 +\nAppTrackingPrefs 제외 목록"| B
    B -->|"core.SessionBuilder.build()"| C["List&lt;UsageSession&gt;\n(방문을 세션 단위로 묶음)"]
    C -->|"core.IncidentDetector.detectDay()"| D["원시 판정들\n(14종 감지 함수가 각자 후보를 냄)"]
    D -->|"resolve(): 중복제거 + 등급별 캡(HIDDEN1/LEGENDARY1/EPIC2/RARE2/NORMAL3)"| E["List&lt;DetectedIncident&gt;\n(오늘의 최종 카드 목록)"]
    E -->|"core.DailyReportEngine.build()"| F["DailyReport\n(대표 카드 + 통계)"]
    F -->|"HistoryRepository.record() + recordDay()"| G[("Room DB\ndiscovery / day_history")]
    F -->|"JSON 직렬화"| H["NativeBridge.analyzeToday()\n리턴 JSON"]
    H -->|"N.analyzeToday()"| I["index.html의 read()"]
    I -->|"state.data = ..."| J["render() → 화면에 카드 표시"]
```

## 8.2 앱 화면 흐름

```mermaid
flowchart LR
    Start(["앱 실행"]) --> Onboard{"온보딩\n완료?"}
    Onboard -- 아니오 --> OnboardScreen["onboardScreen()\n권한 요청(사용량 접근/알림)"]
    OnboardScreen --> Onboard
    Onboard -- 예 --> Reveal{"오늘\n리빌을\n이미 봤나?"}
    Reveal -- 아니오 --> RevealScreen["revealScreen()\n오늘의 대표 카드 극적 공개"]
    RevealScreen -->|"dismissReveal()"| Tabs
    Reveal -- 예 --> Tabs["탭 바: 홈 / 기록 / 보관함 / 설정"]
    Tabs --> Home["cases(d): 홈 탭\n(히어로 배너 + 카드 목록)"]
    Tabs --> Records["records(d): 기록 탭\n(순수 통계)"]
    Tabs --> Archive["archive(d): 보관함 탭\n(발견 진행도 + 그리드)"]
    Tabs --> Settings["settings(): 설정 탭"]
    Home -->|"카드 클릭 openDetail(i)"| Detail["detailPage(i)\nTCG 카드 상세"]
    Archive -->|"칸 클릭 openArchiveDetail(type)"| ArchiveDetail["단일/등급별 상세 모달"]
    Detail -->|"공유 버튼 share(i,format)"| ShareFlow["06_share_card_rendering.md\n네이티브 렌더링 + OS 공유 시트"]
    Detail -->|"뒤로가기 closeDetail()"| Tabs
```

## 8.3 공유 카드 생성 순서

```mermaid
sequenceDiagram
    participant JS as index.html (JS)
    participant NB as NativeBridge.kt
    participant SCR as ShareCardRenderer.kt
    participant CS as CardStyle.kt
    participant OS as Android 공유 시트

    JS->>JS: share(i, format)
    JS->>JS: title = txt(names, i.type)<br/>punchline = txt(punch, i.type)<br/>detail = detail(i)
    JS->>NB: N.shareIncident(JSON.stringify(i), title, punchline, detail, format, lang)
    NB->>NB: JSON → DetectedIncident 파싱 (runCatching)
    NB->>SCR: render(incident, title, punchline, detail, format, lang)
    SCR->>CS: tcgPalette(rarity), foilTitle(rarity), isOpalHidden(type)
    SCR->>SCR: drawTcgCard(): 프레임→아트→헤더→배지→타이틀→정보패널→CASE#→엠블럼\n순서로 Canvas에 그림
    SCR-->>NB: Bitmap
    NB->>NB: saveAndShare(bitmap): 캐시 파일로 저장
    NB->>OS: FileProvider content:// Uri + ACTION_SEND
    OS-->>JS: (사용자가 공유 앱 선택)
```

## 8.4 "앱이 안 켜져 있을 때" 세 메커니즘

```mermaid
flowchart TD
    subgraph "설정 화면의 토글 하나"
        Toggle["N.scheduleDailyReminder(hour,minute)\n/ cancelDailyReminder()"]
    end
    Toggle --> RS["ReminderScheduler\n(AlarmManager, 하루 1회)"]
    Toggle --> ICS["IncidentCheckScheduler\n(WorkManager, 4시간마다)"]

    Boot(["기기 재부팅"]) --> BootR["BootReceiver"]
    BootR -->|"재예약만 함"| RS
    BootR -.->|"할 일 없음\n(WorkManager는 자동 생존)"| ICS

    RS -->|"알람 발화"| DRR["DailyReminderReceiver"]
    DRR -->|"분석은 다시 안 돌림,\n이미 캐시된 todays_card_* 플래그만 읽음"| Notif1["알림: 오늘의 사건 X"]

    ICS -->|"주기 발화"| ICW["IncidentCheckWorker.doWork()"]
    ICW -->|"analyzeToday() 전체 파이프라인 재실행"| Pipeline["8.1절 파이프라인"]
    ICW -->|"건수가 이전 알림보다 늘었으면"| Notif2["알림: 오늘 N건 발생"]
```

## 8.5 `core` ↔ `app` ↔ `index.html` 모듈 경계

```mermaid
flowchart LR
    subgraph core["core (순수 Kotlin/JVM, 안드로이드 의존성 0)"]
        Models["Models.kt\n(Rarity, IncidentType, DetectedIncident...)"]
        SB["SessionBuilder"]
        ID["IncidentDetector"]
        DRE["DailyReportEngine"]
        DSE["DailySummaryEngine"]
        IC["IncidentCatalog"]
    end
    subgraph app["app (Android)"]
        UEC["UsageEventCollector"]
        ATP["AppTrackingPrefs"]
        IA["IncidentAnalyzer"]
        HR["HistoryRepository / Room"]
        NB2["NativeBridge"]
        SCR2["ShareCardRenderer / CardStyle"]
        BG["백그라운드: Scheduler들 + Worker + Receiver들"]
        MON["AdManager / BillingManager / ReviewPromptManager"]
    end
    subgraph web["index.html (WebView 안의 JS)"]
        State["state + render()"]
    end

    UEC --> SB --> ID --> DRE
    SB --> DSE
    IA --> UEC
    IA --> HR
    IA --> IC
    NB2 --> IA
    NB2 --> HR
    NB2 --> SCR2
    NB2 --> MON
    BG --> IA
    BG --> HR
    State <-->|"window.OpenedAgainNative (= N)"| NB2
```

## 다음

그림으로 전체 그림을 봤으니, 실제로 "어떤 순서로 코드를 읽어야
하는지" / "이 코드베이스에서 자주 나오는 패턴과 버그 유형"은
`09_how_to_study_this_codebase.md`에서 정리한다.
