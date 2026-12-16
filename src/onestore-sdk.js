/* =====================================================================
   톡톡머니머지 — 원스토어 H5 Game SDK 브릿지 (ES 모듈)
   ---------------------------------------------------------------------
   원스토어(ONE store) Web 상품으로 등록하려면 게임 문서 최상위에서
   H5 SDK 를 ESM 으로 불러오고 createSDK → initializeAsync →
   setLoadingProgress → startGameAsync 순서를 지켜야 한다.
   (https://onestore-dev.gitbook.io/dev/tools/web-sdk/lifecycle)

   이 파일은 그 역할만 담당한다.
   · 원스토어 앱 웹뷰 / 등록 검증 도구 : SDK 핸드셰이크 후 startGameAsync 까지 진행
   · 일반 브라우저 · 토스 앱 웹뷰      : initializeAsync 가
                                        { err: 'Platform Not Supported' } 를 주므로
                                        아무 것도 하지 않고 조용히 끝난다.
   · 어떤 경우에도 예외가 게임 스크립트로 새지 않도록 전부 try/catch 로 감싼다.
   · SDK 는 동적 import 로 불러와서, CDN 차단·오프라인에서도 게임은 그대로 뜬다.
   ===================================================================== */

const SDK_URL = 'https://h5sdk.onestore.net/lib/v1.2.0/onestore-h5-sdk.min.js';

/* 검증·디버깅용 상태 (index.html 의 게임 로직과는 독립) */
const state = {
  ok: false,            // SDK 모듈 로드 성공
  version: '',          // SDK 버전 (getSDKVersion)
  platform: '',         // 브릿지 어댑터 플랫폼 (없으면 BROWSER)
  supported: false,     // 원스토어 환경인지
  initialized: false,   // initializeAsync 완료
  err: '',              // 미지원·초기화 실패 사유
  playerId: '',
  locale: '',
  started: false,       // startGameAsync 성공
  startErr: '',
};
try { window.__MM_ONESTORE = state; } catch (e) {}

function log(where, e) {
  try {
    const arr = window.__MM_ONESTORE_LOG || (window.__MM_ONESTORE_LOG = []);
    arr.push({ at: Date.now(), where, error: String((e && (e.reason || e.message)) || e) });
  } catch (_) {}
}

/* 게임 화면이 실제로 그려진 뒤에 startGameAsync 를 부른다.
   load 가 이미 지났으면 다음 프레임에 바로 진행. */
function whenGameReady(cb) {
  let done = false;
  const run = () => {
    if (done) return;
    done = true;
    /* 게임 boot() 는 DOMContentLoaded 에서 돌고, 그 뒤 첫 렌더까지 두 프레임 기다린다 */
    requestAnimationFrame(() => requestAnimationFrame(cb));
  };
  if (document.readyState === 'complete') run();
  else window.addEventListener('load', run, { once: true });
  /* load 가 어떤 이유로 늦어져도 등록 검증이 멈추지 않도록 안전장치 */
  setTimeout(run, 4000);
}

(async () => {
  let sdk = null;
  try {
    const mod = await import(/* @vite-ignore */ SDK_URL);
    const createSDK = mod && (mod.createSDK || (mod.default && mod.default.createSDK));
    if (typeof createSDK !== 'function') {
      state.err = 'createSDK export 없음';
      return;
    }

    sdk = createSDK();
    state.ok = true;
    try { state.version = typeof sdk.getSDKVersion === 'function' ? sdk.getSDKVersion() : ''; } catch (e) {}
    try { state.platform = typeof sdk.getPlatform === 'function' ? sdk.getPlatform() : ''; } catch (e) {}
    try { state.supported = !!sdk.isSupported(); } catch (e) {}

    /* 이벤트 리스너는 initializeAsync 이전에 등록하는 것을 권장 */
    try {
      sdk.on('pause', (ev) => {
        try {
          if (window.__MM && window.__MM.Sound) window.__MM.Sound.suspend();
        } catch (e) {}
        try { window.dispatchEvent(new CustomEvent('mm:host-pause', { detail: ev || {} })); } catch (e) {}
      });
      sdk.on('resume', (ev) => {
        try {
          if (window.__MM && window.__MM.Sound) window.__MM.Sound.resume();
        } catch (e) {}
        try { window.dispatchEvent(new CustomEvent('mm:host-resume', { detail: ev || {} })); } catch (e) {}
      });
      sdk.on('exit', () => {
        /* 최고 기록은 게임오버 때마다 localStorage 에 이미 저장된다 (서버 전송 없음) */
        try { window.dispatchEvent(new CustomEvent('mm:host-exit')); } catch (e) {}
      });
    } catch (e) { log('sdk.on', e); }

    const info = await sdk.initializeAsync();
    state.initialized = true;

    if (!info || info.err) {
      /* 일반 브라우저·토스 앱 웹뷰: 미지원 환경이므로 로딩 UI 처리도 하지 않는다 */
      state.err = (info && info.err) || 'initializeAsync 응답 없음';
      return;
    }

    state.playerId = info.playerId || '';
    state.locale = info.locale || '';
    /* safeArea 를 CSS 변수로 반영 (게임의 기존 --sat/--sab 규약과 동일) */
    try {
      const sa = info.safeArea || {};
      const st = document.documentElement.style;
      st.setProperty('--sat', (+sa.top || 0) + 'px');
      st.setProperty('--sab', (+sa.bottom || 0) + 'px');
      st.setProperty('--sal', (+sa.left || 0) + 'px');
      st.setProperty('--sar', (+sa.right || 0) + 'px');
    } catch (e) { log('safeArea', e); }

    /* 로딩 진행률 보고 → 로딩 완료 선언 */
    let progress = 10;
    try { sdk.setLoadingProgress(progress); } catch (e) { log('setLoadingProgress', e); }
    const timer = setInterval(() => {
      progress = Math.min(100, progress + 30);
      try { sdk.setLoadingProgress(progress); } catch (e) { log('setLoadingProgress', e); }
      if (progress >= 100) clearInterval(timer);
    }, 150);

    whenGameReady(async () => {
      try { sdk.setLoadingProgress(100); } catch (e) { log('setLoadingProgress', e); }
      clearInterval(timer);
      try {
        await sdk.startGameAsync();
        state.started = true;
      } catch (e) {
        state.startErr = String((e && (e.reason || e.message)) || e);
        log('startGameAsync', e);
      }
    });
  } catch (e) {
    /* CDN 차단 · 오프라인 · 미지원 브라우저: 게임은 그대로 동작한다 */
    state.err = String((e && (e.reason || e.message)) || e);
    log('load', e);
  }
})();
