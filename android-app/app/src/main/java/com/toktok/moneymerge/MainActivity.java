package com.toktok.moneymerge;

import android.app.Activity;
import android.content.pm.ApplicationInfo;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * 톡톡머니머지 — 앱 안에 들어 있는 웹 게임을 띄우는 단일 액티비티.
 *
 * <p>게임 파일은 APK 의 {@code assets/www/} 에 있고, WebView 는 그 파일들을
 * {@code https://appassets.androidplatform.net/assets/www/index.html} 로 읽는다.
 * {@link #shouldInterceptRequest} 가 이 호스트의 요청을 가로채 APK 안의 파일을 그대로 돌려주므로
 * 네트워크는 전혀 쓰지 않는다(앱에 INTERNET 권한도 없다).
 *
 * <p>왜 {@code file://} 이 아니라 https 오리진인가: 이 앱의 게임은 ES 모듈 스크립트로 로드되고
 * localStorage 에 최고점수를 저장한다. {@code file://}(origin null) 에서는 모듈 스크립트가
 * CORS 로 막히고 저장소도 제약을 받기 때문에, 같은 로컬 파일을 https 오리진으로 제공한다.
 */
public class MainActivity extends Activity {

    /** APK 내부 파일을 서빙할 때 쓰는 가상 호스트 (실제 네트워크로 나가지 않는다). */
    private static final String LOCAL_HOST = "appassets.androidplatform.net";
    private static final String START_URL = "https://" + LOCAL_HOST + "/assets/www/index.html";

    private static final Map<String, String> MIME = new HashMap<String, String>();

    static {
        MIME.put("html", "text/html");
        MIME.put("htm", "text/html");
        MIME.put("js", "application/javascript");
        MIME.put("mjs", "application/javascript");
        MIME.put("css", "text/css");
        MIME.put("json", "application/json");
        MIME.put("svg", "image/svg+xml");
        MIME.put("png", "image/png");
        MIME.put("jpg", "image/jpeg");
        MIME.put("jpeg", "image/jpeg");
        MIME.put("webp", "image/webp");
        MIME.put("gif", "image/gif");
        MIME.put("ico", "image/x-icon");
        MIME.put("ttf", "font/ttf");
        MIME.put("otf", "font/otf");
        MIME.put("woff", "font/woff");
        MIME.put("woff2", "font/woff2");
        MIME.put("mp3", "audio/mpeg");
        MIME.put("ogg", "audio/ogg");
        MIME.put("wav", "audio/wav");
        MIME.put("map", "application/json");
        MIME.put("txt", "text/plain");
    }

    private WebView webView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 게임 플레이 중 화면이 꺼지지 않게
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        webView = new WebView(this);
        configure(webView);
        webView.setWebViewClient(new LocalAssetClient());

        setContentView(webView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));

        if (savedInstanceState != null) {
            webView.restoreState(savedInstanceState);
        } else {
            webView.loadUrl(START_URL);
        }
    }

    private void configure(WebView view) {
        WebSettings s = view.getSettings();
        s.setJavaScriptEnabled(true);                  // 게임 본체
        s.setDomStorageEnabled(true);                  // localStorage 최고점수 저장
        s.setAllowFileAccess(true);                    // 로컬 에셋 접근
        s.setAllowContentAccess(false);
        s.setMediaPlaybackRequiresUserGesture(false);  // 칩튠 BGM·효과음 자동 재생
        s.setTextZoom(100);                            // 시스템 글자 크기가 레이아웃을 깨지 않게
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setDisplayZoomControls(false);
        s.setJavaScriptCanOpenWindowsAutomatically(false);
        s.setGeolocationEnabled(false);
        s.setSaveFormData(false);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        boolean debuggable = (getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0;
        if (debuggable) {
            WebView.setWebContentsDebuggingEnabled(true);
        }

        view.setBackgroundColor(Color.rgb(0xFF, 0xF7, 0xEF)); // 게임 --bg 와 동일(로딩 중 흰 화면 방지)
        view.setOverScrollMode(View.OVER_SCROLL_NEVER);
        view.setVerticalScrollBarEnabled(false);
        view.setHorizontalScrollBarEnabled(false);
        view.setLongClickable(false);
        view.setHapticFeedbackEnabled(false);
        view.setLayerType(View.LAYER_TYPE_HARDWARE, null);
    }

    /** APK 의 assets/www 이하 파일을 https 오리진 요청에 그대로 매핑한다. */
    private final class LocalAssetClient extends WebViewClient {

        @Override
        public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
            if (request == null || request.getUrl() == null) {
                return null;
            }
            if (!LOCAL_HOST.equalsIgnoreCase(request.getUrl().getHost())) {
                return null; // 외부 요청은 원래대로(권한이 없으므로 네트워크로 나가지 않는다)
            }
            String path = request.getUrl().getPath();
            if (path == null || path.isEmpty() || "/".equals(path)) {
                path = "/assets/www/index.html";
            }
            if (path.startsWith("/") && !path.startsWith("/assets/www/")) {
                // 우리가 서빙하는 범위 밖(예: /favicon.ico)은 조용히 빈 응답
                return empty("text/plain");
            }
            String assetPath = path.substring(1); // "assets/www/..."

            try {
                InputStream in = getAssets().open(assetPath);
                return new WebResourceResponse(mimeOf(assetPath), null, in);
            } catch (IOException e) {
                return empty("text/plain");
            }
        }

        @Override
        public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
            // 앱 내부 에셋만 허용하고, 외부 링크로 앱 화면이 바뀌는 것은 막는다.
            return request == null || request.getUrl() == null
                    || !LOCAL_HOST.equalsIgnoreCase(request.getUrl().getHost());
        }
    }

    private static WebResourceResponse empty(String mime) {
        return new WebResourceResponse(mime, "utf-8", new ByteArrayInputStream(new byte[0]));
    }

    private static String mimeOf(String path) {
        int dot = path.lastIndexOf('.');
        String ext = dot >= 0 ? path.substring(dot + 1).toLowerCase(Locale.US) : "";
        String mime = MIME.get(ext);
        if (mime == null) {
            mime = "application/octet-stream";
        }
        return mime;
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (webView != null) {
            webView.saveState(outState);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (webView != null) {
            webView.onResume();
            webView.resumeTimers();
        }
    }

    @Override
    protected void onPause() {
        if (webView != null) {
            webView.onPause();
        }
        super.onPause();
    }

    @Override
    public void onBackPressed() {
        // 게임 안에서 이동한 기록이 있으면 뒤로, 없으면 앱 종료
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
            return;
        }
        super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.stopLoading();
            webView.loadUrl("about:blank");
            webView.removeAllViews();
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }
}
