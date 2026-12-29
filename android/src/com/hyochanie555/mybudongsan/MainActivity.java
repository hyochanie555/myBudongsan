package com.hyochanie555.mybudongsan;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Insets;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {

    private static final String APP_URL = "https://hyochanie555.github.io/myBudongsan/";
    private static final String ALLOWED_HOST = "hyochanie555.github.io";
    private static final int BG_NAVY = Color.parseColor("#0F172A");

    private WebView webView;
    private ProgressBar progressBar;
    private long lastBackPressMs = 0L;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(BG_NAVY);

        try {
            webView = new WebView(this);
            webView.setBackgroundColor(BG_NAVY);
            webView.setOverScrollMode(View.OVER_SCROLL_NEVER);

            WebSettings settings = webView.getSettings();
            settings.setJavaScriptEnabled(true);
            settings.setDomStorageEnabled(true);
            settings.setDatabaseEnabled(true);
            settings.setLoadWithOverviewMode(true);
            settings.setUseWideViewPort(true);
            settings.setCacheMode(WebSettings.LOAD_DEFAULT);
            settings.setTextZoom(100);
            settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);

            progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
            progressBar.setMax(100);
            progressBar.setVisibility(View.VISIBLE);
            int barHeightPx = Math.max(4, (int) (3 * getResources().getDisplayMetrics().density));

            FrameLayout.LayoutParams webParams = new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
            );
            FrameLayout.LayoutParams progressParams = new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    barHeightPx,
                    Gravity.TOP
            );

            root.addView(webView, webParams);
            root.addView(progressBar, progressParams);

            setContentView(root);
            applySafeAreaInsets(root);
            configureSystemBarsAfterAttach(root);

            webView.setWebChromeClient(new WebChromeClient() {
                @Override
                public void onProgressChanged(WebView view, int newProgress) {
                    if (progressBar == null) {
                        return;
                    }
                    if (newProgress >= 100) {
                        progressBar.setVisibility(View.GONE);
                    } else {
                        progressBar.setVisibility(View.VISIBLE);
                        progressBar.setProgress(newProgress);
                    }
                }
            });

            webView.setWebViewClient(new WebViewClient() {
                @Override
                public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                    Uri uri = request.getUrl();
                    String host = uri.getHost();
                    if (host != null && ALLOWED_HOST.equalsIgnoreCase(host)) {
                        return false;
                    }
                    try {
                        startActivity(new Intent(Intent.ACTION_VIEW, uri));
                    } catch (Throwable ignored) {
                    }
                    return true;
                }

                @Override
                public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                    if (request != null && request.isForMainFrame()) {
                        showOfflineFallback(view);
                    }
                }
            });

            if (savedInstanceState != null) {
                webView.restoreState(savedInstanceState);
            } else {
                webView.loadUrl(APP_URL);
            }
        } catch (Throwable t) {
            TextView errorView = new TextView(this);
            errorView.setTextColor(Color.WHITE);
            errorView.setBackgroundColor(BG_NAVY);
            errorView.setGravity(Gravity.CENTER);
            errorView.setPadding(48, 96, 48, 96);
            errorView.setTextSize(15f);
            errorView.setText("앱 초기화 중 오류가 발생했습니다.\n\n" + t.getClass().getSimpleName() + ": " + t.getMessage());
            root.removeAllViews();
            root.addView(errorView, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
            ));
            setContentView(root);
            applySafeAreaInsets(root);
        }
    }

    private void applySafeAreaInsets(final FrameLayout root) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
                @Override
                public WindowInsets onApplyWindowInsets(View view, WindowInsets windowInsets) {
                    Insets insets = windowInsets.getInsets(
                            WindowInsets.Type.systemBars()
                                    | WindowInsets.Type.displayCutout()
                                    | WindowInsets.Type.ime()
                    );
                    view.setPadding(insets.left, insets.top, insets.right, insets.bottom);
                    return WindowInsets.CONSUMED;
                }
            });
            root.requestApplyInsets();
        } else {
            root.setFitsSystemWindows(true);
        }
    }

    @SuppressWarnings("deprecation")
    private void configureSystemBarsAfterAttach(final View root) {
        final Window window = getWindow();
        if (window == null) {
            return;
        }
        try {
            window.setStatusBarColor(BG_NAVY);
            window.setNavigationBarColor(BG_NAVY);
        } catch (Throwable ignored) {
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                window.setDecorFitsSystemWindows(false);
            } catch (Throwable ignored) {
            }
            root.post(new Runnable() {
                @Override
                public void run() {
                    try {
                        WindowInsetsController controller = window.getInsetsController();
                        if (controller != null) {
                            int lightMask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                                    | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                            controller.setSystemBarsAppearance(0, lightMask);
                        }
                    } catch (Throwable ignored) {
                    }
                }
            });
        } else {
            try {
                window.getDecorView().setSystemUiVisibility(0);
            } catch (Throwable ignored) {
            }
        }
    }

    private void showOfflineFallback(WebView view) {
        String html = "<!DOCTYPE html><html lang='ko'><head><meta charset='UTF-8'>"
                + "<meta name='viewport' content='width=device-width,initial-scale=1.0'>"
                + "<style>"
                + "body{margin:0;min-height:100vh;display:flex;align-items:center;justify-content:center;"
                + "background:#0f172a;color:#f8fafc;font-family:sans-serif;text-align:center;padding:24px;}"
                + ".box{background:#1e293b;border:1px solid rgba(255,255,255,.12);border-radius:16px;padding:28px;max-width:320px;}"
                + "h2{margin:0 0 10px;font-size:1.25rem;}p{margin:0 0 20px;color:#94a3b8;font-size:.95rem;line-height:1.5;}"
                + "button{background:#3b82f6;color:#fff;border:none;border-radius:10px;padding:12px 22px;font-size:1rem;font-weight:700;}"
                + "</style></head><body><div class='box'>"
                + "<h2>연결할 수 없습니다</h2>"
                + "<p>인터넷 연결을 확인한 뒤<br>다시 시도해 주세요.</p>"
                + "<button onclick=\"location.href='" + APP_URL + "'\">다시 시도</button>"
                + "</div></body></html>";
        view.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (webView != null) {
            webView.saveState(outState);
        }
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
            return;
        }
        long now = SystemClock.elapsedRealtime();
        if (now - lastBackPressMs < 2000L) {
            super.onBackPressed();
        } else {
            lastBackPressMs = now;
            Toast.makeText(this, "한 번 더 누르면 종료됩니다.", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.destroy();
        }
        super.onDestroy();
    }
}
