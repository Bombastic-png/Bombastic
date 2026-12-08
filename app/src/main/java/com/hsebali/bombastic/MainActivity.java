package com.hsebali.bombastic;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

/**
 * Bombastic for Android.
 * uiView   = the Bombastic menu (HTML in assets): categories, add/import websites, contacts.
 * siteView = a real WebView that shows the website you tapped, under a small native top bar.
 */
public class MainActivity extends Activity {

    private static final String HOME = "file:///android_asset/index.html";
    private static final String ERROR_HTML =
            "<html><head><meta name='viewport' content='width=device-width, initial-scale=1'></head>"
            + "<body style='margin:0;background:#06080b;color:#e8f0fa;font-family:sans-serif;"
            + "display:flex;align-items:center;justify-content:center;height:100vh;text-align:center;padding:24px'>"
            + "<div><h2>Could not load this website</h2>"
            + "<p style='color:#8b99ab'>Check your internet connection, then tap the reload button at the top.</p>"
            + "</div></body></html>";

    private FrameLayout root;
    private LinearLayout siteBox;
    private WebView uiView;
    private WebView siteView;
    private TextView nameText;
    private TextView urlText;
    private ProgressBar progress;
    private View customView;
    private WebChromeClient.CustomViewCallback customCallback;
    private String currentUrl = null;
    private boolean errorShown = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        root = new FrameLayout(this);

        buildSiteBox();
        siteBox.setVisibility(View.GONE);
        root.addView(siteBox, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        buildUiView();
        root.addView(uiView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        setContentView(root);
        uiView.loadUrl(HOME);
    }

    /* ---------------- menu (HTML) ---------------- */

    @SuppressLint({"SetJavaScriptEnabled", "AddJavascriptInterface"})
    private void buildUiView() {
        uiView = new WebView(this);
        uiView.setBackgroundColor(Color.parseColor("#06080B"));
        uiView.setOverScrollMode(View.OVER_SCROLL_NEVER);
        WebSettings s = uiView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setTextZoom(100);
        uiView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideLoading(WebView view, WebResourceRequest request) {
                return !request.getUrl().toString().startsWith("file:///android_asset/");
            }
        });
        uiView.addJavascriptInterface(new Bridge(), "Android");
    }

    /** Methods the menu page can call. */
    public class Bridge {
        @JavascriptInterface
        public String getSites() {
            return prefs().getString("sites", "[]");
        }

        @JavascriptInterface
        public void saveSites(String json) {
            prefs().edit().putString("sites", json).apply();
        }

        @JavascriptInterface
        public void openSite(final String name, final String url) {
            runOnUiThread(() -> loadSite(name, url));
        }

        @JavascriptInterface
        public void returnToSite() {
            runOnUiThread(() -> showSite());
        }

        @JavascriptInterface
        public void setSiteInfo(final String name, final String url) {
            runOnUiThread(() -> {
                nameText.setText(name);
                urlText.setText(url);
            });
        }

        @JavascriptInterface
        public void clearSite() {
            runOnUiThread(() -> closeSite());
        }

        @JavascriptInterface
        public void openExternal(final String url, final String fallback) {
            runOnUiThread(() -> openExternalUrl(url, fallback));
        }
    }

    private SharedPreferences prefs() {
        return getSharedPreferences("bombastic", MODE_PRIVATE);
    }

    /* ---------------- website viewer ---------------- */

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private TextView barButton(String glyph, String description) {
        TextView t = new TextView(this);
        t.setText(glyph);
        t.setTextColor(Color.parseColor("#E8F0FA"));
        t.setTextSize(22);
        t.setGravity(Gravity.CENTER);
        t.setContentDescription(description);
        return t;
    }

    private void buildSiteBox() {
        siteBox = new LinearLayout(this);
        siteBox.setOrientation(LinearLayout.VERTICAL);
        siteBox.setBackgroundColor(Color.parseColor("#06080B"));

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackgroundColor(Color.parseColor("#0D1116"));

        TextView menu = barButton("\u2630", "Menu");
        menu.setOnClickListener(v -> showMenu());

        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setPadding(dp(4), 0, dp(4), 0);

        nameText = new TextView(this);
        nameText.setTextColor(Color.parseColor("#E8F0FA"));
        nameText.setTextSize(16);
        nameText.setTypeface(Typeface.DEFAULT_BOLD);
        nameText.setSingleLine(true);
        nameText.setEllipsize(TextUtils.TruncateAt.END);

        urlText = new TextView(this);
        urlText.setTextColor(Color.parseColor("#8B99AB"));
        urlText.setTextSize(11);
        urlText.setSingleLine(true);
        urlText.setEllipsize(TextUtils.TruncateAt.END);

        titles.addView(nameText);
        titles.addView(urlText);

        TextView back = barButton("\u2190", "Back");
        back.setOnClickListener(v -> {
            if (siteView.canGoBack()) {
                siteView.goBack();
            }
        });

        TextView reload = barButton("\u21BB", "Reload");
        reload.setOnClickListener(v -> reloadSite());

        bar.addView(menu, new LinearLayout.LayoutParams(dp(48), dp(52)));
        bar.addView(titles, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        bar.addView(back, new LinearLayout.LayoutParams(dp(44), dp(52)));
        bar.addView(reload, new LinearLayout.LayoutParams(dp(44), dp(52)));
        siteBox.addView(bar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(52)));

        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100);
        progress.setProgressTintList(ColorStateList.valueOf(Color.parseColor("#FF3B30")));
        progress.setVisibility(View.INVISIBLE);
        siteBox.addView(progress, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(3)));

        buildSiteView();
        siteBox.addView(siteView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void buildSiteView() {
        siteView = new WebView(this);
        siteView.setBackgroundColor(Color.WHITE);

        WebSettings ws = siteView.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setUseWideViewPort(true);
        ws.setLoadWithOverviewMode(true);
        ws.setBuiltInZoomControls(true);
        ws.setDisplayZoomControls(false);
        ws.setSupportMultipleWindows(false);
        ws.setMediaPlaybackRequiresUserGesture(false);
        ws.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        // Look like normal Chrome instead of an app WebView, so more sites (and logins) work.
        String ua = ws.getUserAgentString();
        ws.setUserAgentString(ua.replace("; wv", "").replaceAll("Version/\\d+\\.\\d+ ", ""));

        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(true);
        cm.setAcceptThirdPartyCookies(siteView, true);

        siteView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideLoading(WebView view, WebResourceRequest request) {
                Uri u = request.getUrl();
                String scheme = u.getScheme();
                if ("http".equals(scheme) || "https".equals(scheme)) {
                    return false;
                }
                if (!"intent".equals(scheme)) {
                    openExternalUrl(u.toString(), null);
                }
                return true;
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request.isForMainFrame()) {
                    errorShown = true;
                    view.loadDataWithBaseURL(null, ERROR_HTML, "text/html", "UTF-8", null);
                }
            }

            @Override
            public void doUpdateVisitedHistory(WebView view, String url, boolean isReload) {
                if (url != null && url.startsWith("http")) {
                    urlText.setText(url);
                }
            }
        });

        siteView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                progress.setProgress(newProgress);
                progress.setVisibility(newProgress >= 100 ? View.INVISIBLE : View.VISIBLE);
            }

            @Override
            public void onShowCustomView(View view, CustomViewCallback callback) {
                if (customView != null) {
                    callback.onCustomViewHidden();
                    return;
                }
                customView = view;
                customCallback = callback;
                root.addView(view, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
                siteBox.setVisibility(View.GONE);
                getWindow().getDecorView().setSystemUiVisibility(
                        View.SYSTEM_UI_FLAG_FULLSCREEN
                                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
            }

            @Override
            public void onHideCustomView() {
                hideCustom();
            }
        });

        siteView.setDownloadListener((url, userAgent, contentDisposition, mimetype, contentLength) ->
                openExternalUrl(url, null));
    }

    private void hideCustom() {
        if (customView == null) {
            return;
        }
        root.removeView(customView);
        customView = null;
        siteBox.setVisibility(View.VISIBLE);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_VISIBLE);
        if (customCallback != null) {
            WebChromeClient.CustomViewCallback cb = customCallback;
            customCallback = null;
            cb.onCustomViewHidden();
        }
    }

    private void loadSite(String name, String url) {
        nameText.setText(name);
        urlText.setText(url);
        if (!url.equals(currentUrl) || errorShown) {
            currentUrl = url;
            errorShown = false;
            siteView.loadUrl(url);
        }
        showSite();
    }

    private void reloadSite() {
        if (currentUrl == null) {
            return;
        }
        if (errorShown) {
            errorShown = false;
            siteView.loadUrl(currentUrl);
        } else {
            siteView.reload();
        }
    }

    private void closeSite() {
        currentUrl = null;
        errorShown = false;
        siteView.loadUrl("about:blank");
        siteView.clearHistory();
        nameText.setText("");
        urlText.setText("");
        showMenu();
    }

    private void showSite() {
        if (currentUrl == null) {
            return;
        }
        uiView.setVisibility(View.GONE);
        siteBox.setVisibility(View.VISIBLE);
        siteView.onResume();
    }

    private void showMenu() {
        siteView.onPause();
        siteBox.setVisibility(View.GONE);
        uiView.setVisibility(View.VISIBLE);
        uiView.requestFocus();
    }

    private void openExternalUrl(String url, String fallback) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
            if (fallback != null) {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(fallback)));
                } catch (Exception ignored) {
                    // nothing can open it
                }
            }
        }
    }

    /* ---------------- lifecycle ---------------- */

    @Override
    public void onBackPressed() {
        if (customView != null) {
            hideCustom();
            return;
        }
        if (uiView.getVisibility() == View.VISIBLE) {
            uiView.evaluateJavascript("window.onAndroidBack ? window.onAndroidBack() : false", value -> {
                if ("true".equals(value)) {
                    return;
                }
                if (currentUrl != null) {
                    showSite();
                } else {
                    finish();
                }
            });
            return;
        }
        if (siteView.canGoBack()) {
            siteView.goBack();
        } else {
            finish();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        siteView.onPause();
        CookieManager.getInstance().flush();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (siteBox.getVisibility() == View.VISIBLE) {
            siteView.onResume();
        }
    }

    @Override
    protected void onDestroy() {
        root.removeAllViews();
        siteView.destroy();
        uiView.destroy();
        super.onDestroy();
    }
}
