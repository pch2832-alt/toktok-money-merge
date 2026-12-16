package com.toktok.moneymerge;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.FrameLayout;

import androidx.annotation.Nullable;
import androidx.webkit.WebViewAssetLoader;
import androidx.webkit.WebViewClientCompat;

/**
 * 톡톡머니머지 — 앱 안에 들어 있는 웹 게임을 띄우는 단일 액티비티.
 *
 * <p>게임 파일은 APK 의 {@code assets/www/} 에 있고, WebViewAssetLoader 가
 * {@code https://appassets.androidplatform.net/assets/www/index.html} 로 서빙한다.
 * (file:// 로 열면 ES 모듈 스크립트와 localStorage 가 오리진 제약으로 막히기 때문에,
 * 같은 로컬 파일을 https 오리진으로 제공하는 AssetLoader 방식을 쓴다. 네트워크는 쓰지 않는다.)
 */
public class MainActivity extends Activity {

    private static final String START_URL =
            "https://appassets.androidplatform.net/assets/www/index.html";

    @Nullable
    private WebView webView;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 게임 플레이 중 화면이 꺼지지 않게
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        webView = new WebView(this);
        configure(webView);

        final WebViewAssetLoader assetLoader = new WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this))
                .build();

        webView.setWebViewClient(new WebViewClientCompat() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                return assetLoader.shouldInterceptRequest(request.getUrl());
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                // 앱 내부 에셋만 허용하고, 외부 링크로 앱 화면이 바뀌는 것은 막는다.
                return request.getUrl() == null
                        || !"appassets.androidplatform.net".equals(request.getUrl().getHost());
            }
        });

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
        s.setJavaScriptEnabled(true);          // 게임 본체
        s.setDomStorageEnabled(true);          // localStorage 최고점수 저장
        s.setAllowFileAccess(true);            // 로컬 에셋 접근
        s.setAllowContentAccess(false);
        s.setMediaPlaybackRequiresUserGesture(false); // BGM·효과음 자동 재생
        s.setTextZoom(100);                    // 시스템 글자 크기 확대가 레이아웃을 깨지 않게
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setDisplayZoomControls(false);
        s.setJavaScriptCanOpenWindowsAutomatically(false);
        s.setGeolocationEnabled(false);
        s.setSaveFormData(false);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        if (BuildConfig.DEBUG) {
            WebView.setWebContentsDebuggingEnabled(true);
        }

        view.setBackgroundColor(0xFFFFF7EF); // --bg 와 동일 (로딩 중 흰 화면 방지)
        view.setOverScrollMode(View.OVER_SCROLL_NEVER);
        view.setVerticalScrollBarEnabled(false);
        view.setHorizontalScrollBarEnabled(false);
        view.setLongClickable(false);
        view.setHapticFeedbackEnabled(false);
        view.setLayerType(View.LAYER_TYPE_HARDWARE, null);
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
