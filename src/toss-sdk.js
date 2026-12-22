/* =====================================================================
   졸부되기톡톡 — 앱인토스 SDK v3 브릿지 (ES 모듈)
   ---------------------------------------------------------------------
   index.html(게임 본체)은 이 파일을 <script type="module"> 로 불러오기만 하고,
   SDK 호출은 전부 window.__TOKTOK_TOSS_SDK 를 거쳐서만 한다.

   이렇게 나눠 둔 이유
   · index.html 을 node_modules 없이 그냥 열어도(이 모듈 로드 실패) 게임은 그대로 동작
   · 토스 앱 웹뷰에서는 아래 도메인 객체가 실제 네이티브 브릿지로 연결
   · import 실패·패키지 미설치·구버전 패키지 어느 경우에도 게임 스크립트에 영향 없음

   사용하는 v3 도메인 API
     Game.setLeaderboardScore({ score })   점수 제출
     Game.openLeaderboard()                토스게임센터 리더보드 열기
     Ads.loadFullScreenAd / Ads.showFullScreenAd   보상형·전면 광고 (v1.2.0)
     GoogleAdMob                           구버전 호환 폴백
     User.getAnonymousKey()                익명 사용자 키
     Screen.close()                        미니앱 닫기
     SafeArea.get() / SafeArea.subscribe() safe area 여백
   ===================================================================== */
import * as framework from '@apps-in-toss/web-framework';

/* 네임스페이스에서 도메인 객체를 안전하게 꺼낸다 (없으면 undefined) */
function pick(name) {
  try {
    return framework ? framework[name] : undefined;
  } catch (e) {
    return undefined;
  }
}

try {
  window.__TOKTOK_TOSS_SDK = {
    ok: true,
    version: '3.x',
    Game: pick('Game'),
    User: pick('User'),
    Screen: pick('Screen'),
    /* 3.x 는 SafeArea, 2.x 호환 별칭은 SafeAreaInsets — 같은 객체 */
    SafeArea: pick('SafeArea') || pick('SafeAreaInsets'),
    Device: pick('Device'),
    Environment: pick('Environment'),
    /* v1.2.0 — 보상형 광고 v3 도메인 (GoogleAdMob 은 구버전 호환 폴백) */
    Ads: pick('Ads'),
    GoogleAdMob: pick('GoogleAdMob'),
  };
  try { window.dispatchEvent(new Event('toktok:toss-sdk-ready')); } catch (e) {}
} catch (e) {
  window.__TOKTOK_TOSS_SDK = { ok: false, error: String((e && e.message) || e) };
}
