# 졸부되기톡톡 (톡톡머니머지) v1.3.1 — 앱인토스 `.ait` 빌드 패키지 (SDK v3 연동)

## v1.3.1 변경 (랙 최적화 — 기능·화면은 v1.3.0 그대로)
- **사운드(HTMLAudio) 재생 폭주 제한**: 첫 터치에 `<audio>` 31개를 한꺼번에 만들지 않고 자주 쓰는 10종(19개)+BGM만 먼저 준비하고, 나머지는 1.2초 뒤부터 150ms 간격으로 하나씩 준비합니다. 같은 효과음은 최소 간격(`bounce 75ms·land 60ms·merge 50ms·drop 45ms·purr 240ms·tick 300ms`) 안에 다시 울리지 않고, 재생 중인 요소를 `currentTime=0`으로 되감지 않고 노는 요소만 골라 재생합니다. `playbackRate`·`volume`은 값이 실제로 다를 때만 씁니다. (iOS WKWebView에서 <audio> 재시작·시크가 잦을 때 프레임이 떨어지는 문제 대응)
- **머지마다 반복되던 DOM/메타 갱신 캐시**: `todayKey()` 1초 캐시, `refreshTodayUI()` 값이 바뀐 항목만 쓰기, `checkDailyMissionsLive()` 변경 없으면 즉시 반환, `applyStageVisual()` 같은 값이면 속성 안 씀, 점수 bump 애니메이션의 `void offsetWidth` 강제 레이아웃 제거.
- **캔버스 매 프레임 비용 감소**: 보드 배경·위험구역 틴트 그라디언트 캐시, 도트 그리드는 `Path2D` 한 번 채우기(프레임당 ~340회 `beginPath/arc/fill` 제거), 첫 판 가이드 문구 폭 `measureText` 캐시.
- **`.ait` 번들 크기 768KB → 421KB**: v1.3.0에서 번들에 함께 들어갔던 `og.png`(349KB, 공유 OG 이미지는 GitHub Pages 루트에서 서빙되고 인앱에서는 안 쓰임)는 `.ait`에서 빼고 `dist`(Pages 배포용)에는 그대로 둡니다(`npm run build` 스크립트가 처리).

## v1.3.0 변경 (첫 10초 "바로 한 판" · 오늘의 졸부 · 친구에게 자랑하기 · 이벤트 계측)
- **[🚀 바로 한 판]**: 첫 방문 시작 화면은 타이틀·한 줄 규칙·큰 CTA 하나뿐(기본=중간·남자 사람·익명 졸부). 닉네임·난이도·캐릭터·상점·순위판은 헤더와 결과 화면, 그리고 설정 펼치기에서 접근. 재방문(2회차~)은 설정을 펼쳐 보여줌.
- **첫 판 가이드**: 첫 2수는 손가락 아이콘+유도선으로 안내하고 두 번째 동전을 첫 동전 바로 위에 떨어뜨려 **첫 머지 100% 성공**. 첫 판은 제한시간 12초·폭탄 0% 완충.
- **[다시 하기] 즉시 새 판**(시작 화면 경유 제거), 하단 다시 시작 버튼 제거 → 헤더 ↺ + 2단계 확인(4초 자동 닫힘, 취소가 안전한 위치). 결과 화면에 "다음 목표" 한 줄.
- **오늘의 졸부**: 일일 미션 3개(한 판 완료·동전 5회 합치기·누적 5,000원, 각 100P + 올클리어 300P), 연속 출석(1일 100P·3일마다 황금 코인 1회·7일마다 3,000P), 졸부 도감 배지 15종(잠긴 배지도 조건·진행도 표시). 전부 게임 재화 P만, 확률·현금 없음.
- **친구에게 자랑하기**: `Share.createLink` + `Share.sendMessage` 래핑(토스 밖에서는 웹 공유/클립보드 폴백), `contactsViral` 공유 리워드 훅(콘솔 moduleId 등록 후 활성), `Review.request()` 세션당 1회(신기록·Stage 5 도달 시).
- **이벤트 계측**: `Analytics` 안전 래퍼로 `start_click·game_start·first_merge·game_over·stage_up·again_click·share_click·mission_claim` 기록.

`톡톡머니머지`(`appName: toktok-money-merge`)를 빌드해 앱인토스 콘솔에 올릴 `.ait` 파일을 만드는 프로젝트입니다.
게임 본체는 `index.html` 한 파일(외부 요청 0)이고, 앱인토스 SDK 3.x 호출만 `src/toss-sdk.js` 모듈로 분리해 두었습니다.

## v1.2.2 변경
- **🔊 사운드 전면 개편 — 배경음·효과음이 안 들리던 문제 수정**
  - **원인 ①**: 기존 배경음은 Web Audio 합성 게인 체인이 `0.32(마스터) × 0.11(BGM) × 0.10(멜로디)` ≈ **0.0035(−49dBFS)** 로 너무 작아 사실상 무음이었습니다. 효과음도 `×0.32` 라 휴대폰 스피커에서 잘 들리지 않았습니다.
  - **원인 ②**: iOS WKWebView(토스 인앱 웹뷰)에서 **Web Audio API 는 무음(매너) 스위치 ON 일 때 통째로 재생되지 않습니다.**
  - **수정**: 138 BPM · 8마디 칩튠 BGM 과 효과음 21종을 실제 오디오 파일(`assets/audio/*.mp3`, `bgm.mp3` 13.9초 루프)로 번들해 **`<audio>` 요소로 재생**합니다. iOS 17+ 는 `navigator.audioSession.type = 'playback'` 으로 무음 스위치를 무시하는 재생 세션으로 전환합니다. 오디오 파일을 못 쓰는 환경에서는 기존 Web Audio 합성으로 자동 폴백합니다.
  - **첫 터치 즉시 잠금 해제**: `pointerdown`·`touchstart`·`touchend`·`click`·`keydown` 을 모두 잡아 시작 화면·인게임·상점·게임오버 어디서든 첫 터치에 바로 소리가 나고, 백그라운드 복귀(`visibilitychange`·`pageshow`·`focus`) 시 자동으로 이어서 재생됩니다. 사운드 ON/OFF 토글·저장값은 그대로입니다.
- **🎨 캐릭터 3종(+코스튬 30종) 디자인 전면 리뉴얼**
  - 2등신 치비 일러스트 스타일: 큰 반짝 눈동자(그라데이션·하이라이트 2개·속눈썹), 발그레한 볼터치, 윤기 밴드가 들어간 헤어, 부드러운 외곽선과 음영·하이라이트.
  - 남자 사람(초코 브라운 스윕 헤어 + 아호게) · 여자 사람(밤색 보브 + 별 머리핀) · 외계인(민트빛 피부 + 발광 안테나) 의 개성 있는 팔레트·실루엣.
  - 표정 6종(기본·던짐·기쁨·놀람·위기·깜빡)을 새로 그림 — 위기는 걱정 눈썹 + 식은땀, 기쁨은 반짝 + 웃는 입.
  - 옷 10 · 신발 10 · 장신구 10 이 새 체형 좌표에 맞춰 얹히도록 레이어를 다시 정렬했고, 시작 화면 초상 SVG 3종(`public/assets/characters/*.svg`)도 같은 화풍으로 교체했습니다.

## v1.2.1 변경
- **순위판 더미 캐릭터 제거**: 인게임 순위판에 임의로 넣었던 라이벌(NPC 기준 기록) 10명을 모두 제거했습니다. 순위판에는 이 기기에 저장된 **내 실제 기록**(난이도별 최고·최근 기록)만 표시되고, 기록이 없으면 "아직 기록이 없어요. 첫 기록에 도전해 보세요!" 안내를 보여 줍니다. 토스 앱 환경에서만 **토스 공식 전체 순위 보기**(`Game.openLeaderboard`) 버튼이 함께 표시됩니다. 게임오버 기록 배지도 순위 대신 이번 난이도의 "내 최고 기록"으로 바뀌었습니다. 버전 표기 `v1.2.1`.

## v1.2.0 새 기능
- **닉네임(캐릭터 이름) 설정·영구 저장**: 시작 화면·순위판에서 2~10자 닉네임을 정하면 `localStorage`(`toktok_money_merge_nick_v1`)에 저장되어 재접속해도 유지됩니다. 비워 두면 `익명 졸부`로 표시되고 HUD·게임오버·순위판에 보입니다.
- **🏆 순위판**: ① 토스 공식 랭킹(앱인토스 `Game.openLeaderboard()` / `Game.setLeaderboardScore({ score })`로 게임 종료 시 자동 제출 — 토스 앱 환경에서 표시) ② 인게임 순위판(전체·쉬움·중간·어려움·불닭 탭)에는 이 기기에 저장된 내 최고·최근 기록만 표시합니다(v1.2.1에서 라이벌 NPC 기준 기록 제거). 기록이 없으면 빈 상태 안내를 보여 줍니다. 게임오버 시 이번 난이도의 내 최고 기록 배지 표시.
- **보상형 광고 실제 SDK 연동**: `Ads.loadFullScreenAd` → `Ads.showFullScreenAd`. 보상은 `userEarnedReward` 이벤트에서만 지급, 광고 그룹 ID는 부활 `ait.v2.live.4003a53c10ef4e6b` · 황금 코인 `ait.v2.live.7c7531bc7baf4df6`(비토스·개발 테스트는 `ait-ad-test-rewarded-id`/모의 광고 폴백). `1005` 제한된 지면이면 해당 버튼 숨김, `1003` 재고 부족이면 재시도 안내.
- **버그 수정**: `revive()`의 `reviveUsed`는 광고 성공 후에만 설정, `revive()`/`useGoldCoin()`에 `adBusy` 중복 클릭 방지 추가.
- **저장 강화**: 보유 아이템·장착 코스튬·포인트·닉네임·캐릭터·난이도·최고 기록·순위판 기록을 키별 `try/catch` + JSON 손상 방어로 즉시 저장·복원.
- **타이틀 통일**: 인게임 이름 `졸부되기톡톡`, 버전 `v1.2.1`.

## v1.1.0~v1.1.1 새 기능
- **난이도 4단계**: 쉬운 모드 · 중간 모드(기본) · 어려운 모드 · 불닭모드(붉은 불꽃 테마). 시작 화면과 HUD 난이도 배지에서 변경하며 선택은 `localStorage`에 저장됩니다.
- **Stage 1~10 (v1.1.1 기준 3만·7만·12만~110만원)**: 누적 점수 달성 시 자동 승급(배너·효과음·보너스 P). 기준 점수는 0 → 3만 → 7만 → 12만 → 19만 → 29만 → 42만 → 59만 → 81만 → 110만 원이며 후반 스테이지일수록 간격이 가팔라집니다. 배경이 빈민촌 → 구도심 빌라촌 → 아파트 단지 → 번화가 네온 → 초호화 펜트하우스(헬기장·스카이브리지·분수)로 진화하고, 스테이지가 오를수록 머지하기 까다로운 큰 동전(100·500원) 확률이 상승합니다.
- **캐릭터 3종**: 남자 사람 · 여자 사람 · 외계인. 평상시/조준·던짐·놀람·기쁨·위기 표정과 손동작을 캔버스 벡터로 구현했습니다.
- **코스튬 상점 30종**: 옷 10 · 신발 10 · 장신구 10(50P~3,300P). 머지로 모은 P로 구매하며 슬롯별 1개를 캐릭터 위에 실제 레이어로 장착합니다. 썸네일·초상 SVG는 `public/assets/`에 번들되며 `ASSETS_LICENSE.md`에 라이선스를 기록했습니다.
- **제한시간 + 자동 투하**: 동전을 들고 있는 동안 오른쪽 위 원형 게이지가 줄어들고, 0이 되면 현재 X 위치에서 무조건 자동 투하됩니다. Stage 1 중간 모드 9.0초 → Stage 10 3.0초.
- **폭탄공**: 난이도·스테이지에 따라 6~12% 내외로 등장. 착지·충돌 후 0.45~0.7초 점멸하다 폭발해 반경 내 동전을 방사형 충격파와 회전력으로 흩뜨립니다.

```
toktok-money-merge-ait/
├─ index.html                       게임 본체 + TossBridge 어댑터 (SDK 직접 import 없음)
├─ src/toss-sdk.js                  @apps-in-toss/web-framework 3.x 브릿지 (ES 모듈)
├─ public/assets/audio/             v1.2.2 BGM(bgm.mp3) · 효과음 21종 mp3 (총 ~355KB)
├─ apps-in-toss.config.ts           앱인토스 설정 (appName · 브랜드 색 · 웹 번들 폴더)
├─ vite.config.ts                   Vite + 앱인토스 devtools 플러그인 (base: './')
├─ package.json                     의존성과 빌드 스크립트
├─ .github/workflows/
│  └─ build-and-deploy.yml          push(main) → .ait 아티팩트 + GitHub Pages 배포
└─ README.md                        이 문서
```

## 3단계로 끝내기 (PC에서 직접 빌드)

### 1) Node.js 설치
- <https://nodejs.org> 에서 **LTS(20 이상, 24 권장)** 설치 파일을 받아 실행합니다. (Windows / Mac 동일)
- 설치 확인: 터미널(Windows는 **PowerShell**)을 열고 `node -v` → `v20.x` 이상이 나오면 OK.

### 2) 폴더에서 설치 → 빌드
압축을 푼 `toktok-money-merge-ait` 폴더로 이동한 뒤 아래 두 줄을 차례로 실행합니다.

```bash
npm install
npm run build
```

- `npm install` — 필요한 패키지를 받습니다(처음 한 번, 1~3분).
- `npm run build` — `vite build && ait build` 로 게임을 빌드하고 `.ait` 파일을 만듭니다(1분 내외).
- 빌드가 끝나면 **`package.json` 바로 옆(같은 폴더 안)** 에 `toktok-money-merge.ait` 파일이 생깁니다.

> 빌드 중 빨간 글씨가 잠깐 나와도 `.ait` 파일이 생겼다면 정상입니다.

### 3) 콘솔에 업로드
1. <https://apps-in-toss.toss.im> → 워크스페이스 `mochi_games` → `톡톡머니머지` → **앱 출시**
2. **기본 정보 → 앱 번들** 에서 `toktok-money-merge.ait` 업로드
3. **토스앱 테스트(QR)** 로 한 번 실행하고, 이상 없으면 **검토 요청**

## GitHub Actions 자동 빌드 (PC 없이 `.ait` 받기)

`.github/workflows/build-and-deploy.yml` 이 `main` 에 push 될 때(또는 **Actions → Run workflow** 수동 실행) 자동으로 돌아갑니다.

| 단계 | 하는 일 |
| --- | --- |
| `npm ci \|\| npm install` | 의존성 설치 (lock 파일이 없으면 `npm install`) |
| `npm run build` | `vite build && ait build` → `dist/` + `toktok-money-merge.ait` |
| `actions/upload-artifact@v4` | **`.ait` 파일을 아티팩트로 업로드** (90일 보관) |
| `actions/upload-pages-artifact@v3` + `actions/configure-pages@v5` + `actions/deploy-pages@v4` | `dist/` 를 **GitHub Pages** 에 배포 (Pages 소스도 자동 활성화) |

### `.ait` 파일 내려받기
GitHub 저장소 → **Actions** → 최근 실행 → 페이지 아래 **Artifacts** → `toktok-money-merge-ait` 다운로드.
(압축을 풀면 `toktok-money-merge.ait` 가 들어 있습니다. 이 파일을 콘솔에 업로드하세요.)

### GitHub Pages 사용 설정
- 워크플로우가 `actions/configure-pages@v5`(`enablement: true`) 로 **Pages 소스를 자동 활성화**합니다. 별도 설정 없이 첫 실행이 끝나면 열립니다.
- 만약 권한 문제(auto-enable 실패)로 배포 단계가 막히면, 저장소 → **Settings → Pages → Source: GitHub Actions** 를 한 번만 선택하세요.
- 실행이 끝나면 `https://<계정>.github.io/<저장소>/` 에서 게임이 열립니다.
  이 주소를 원스토어 Web 상품의 **실행 URL** 로 넣으면 됩니다.
- `vite.config.ts` 에 `base: './'` 가 설정되어 있어 하위 경로(`/<저장소>/`)에서도 자산이 깨지지 않습니다.

> 저장소가 **비공개(private)** 면 GitHub Pages 는 유료 플랜에서만 동작합니다. 무료로 쓰려면 저장소를 공개(public)로 두세요.

## 앱인토스 SDK v3 연동 내역

`package.json` 의 `@apps-in-toss/web-framework` 는 `^3.0.0`(3.x) 기준입니다.
`src/toss-sdk.js` 가 아래 도메인 객체를 `window.__TOKTOK_TOSS_SDK` 에 얹고, `index.html` 의 `TossBridge` 가 그것만 호출합니다.

| v3 API | 쓰는 곳 | 동작 |
| --- | --- | --- |
| `Game.setLeaderboardScore({ score: String })` | 게임 오버에서 **최고 기록이 갱신될 때** | 토스게임센터 리더보드에 점수 제출 (`statusCode` 는 `TossBridge.lastScore` 로 확인) |
| `Game.openLeaderboard()` | 게임 오버 화면의 **🏆 랭킹 보기** 버튼 | 리더보드 웹뷰 열기 |
| `User.getAnonymousKey()` | 앱 시작(`TossBridge.init()`) | 익명 키 조회 → 실패·미지원이면 `localStorage['toktok_money_merge_anon_v1']` 사용 |
| `Screen.close()` | 종료 확인 모달의 **종료하기** | 미니앱 닫기 (실패하면 안내 토스트 + 로컬 재시작) |
| `SafeArea.get()` / `SafeArea.subscribe()` | 앱 시작·화면 회전 | 상·하단 여백을 CSS 변수 `--sat/--sab/--sal/--sar` 로 반영 (`env()` 와 `max()` 로 함께 처리) |

### 토스 앱 밖에서도 절대 멈추지 않는 이유
- `index.html` 은 SDK 를 직접 `import` 하지 않습니다. SDK 는 `src/toss-sdk.js` 모듈에만 있어서,
  이 모듈이 로드되지 않는 환경(`node_modules` 없이 `index.html` 만 열기, 파일 프로토콜 등)에서는
  `window.__TOKTOK_TOSS_SDK` 가 없을 뿐 **게임은 그대로 실행**됩니다.
- SDK 호출은 전부 `try/catch` + `fn.isSupported()` 확인으로 감싸고, 실패 시 mock·`localStorage` 로 대체합니다.
- 실패 기록은 `window.__MM_TOSS_LOG` 배열에 쌓입니다(콘솔 열어 확인 가능).
- 브라우저에서 `랭킹 보기`·`종료` 를 누르면 "랭킹은 토스 앱에서 볼 수 있어요" 같은 안내만 뜨고 게임은 계속됩니다.

### 아직 모의(mock)인 것
- **광고**(보상형 부활·황금 코인, 전면 '다시 하기')는 여전히 화면 시뮬레이션입니다.
  실제 연동은 `loadFullScreenAd` → `userEarnedReward`(보상 지급) / `dismissed`(미지급) 이벤트로 교체하면 됩니다.
- 리더보드는 **토스게임센터에 리더보드가 등록되어 있어야** 점수가 쌓입니다(미등록이면 `LEADERBOARD_NOT_FOUND`).

## 참고
- 개발 중 화면 확인: `npm run dev` → 안내되는 `http://localhost:...` 주소를 브라우저로 엽니다.
  (앱인토스 devtools 패널이 함께 떠서 토스 앱 없이도 게임을 확인할 수 있습니다.)
- `ait build` 명령은 `@apps-in-toss/cli` 가 제공합니다. `devDependencies` 에 넣어 두었으니 `npm install` 만 하면 바로 씁니다.
- `appName`은 콘솔에 등록된 값(`toktok-money-merge`)과 반드시 같아야 업로드됩니다.
- 빌드 결과물은 `dist/` 폴더이고, `.ait` 는 그 폴더를 묶은 파일입니다. `dist/` 는 지워도 다시 빌드하면 생깁니다.
- 게임 출시에는 **게임 등급분류**가 필요합니다(자세한 내용은 `work/toss-game-prototype/GAME_SPEC.md` 4장).
