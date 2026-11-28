package com.asciihabits.app;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

/** The full tracker: the same page as the website, running inside the app. */
public class MainActivity extends Activity {
    static final String EXTRA_TAB = "tab";
    static final String EXTRA_RANGE = "range";

    private WebView web;
    private boolean loaded;
    private String pendingTab, pendingRange;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        web = new WebView(this);
        web.setBackgroundColor(0xFF0D0E0C);
        web.setOverScrollMode(WebView.OVER_SCROLL_NEVER);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setTextZoom(100);
        web.addJavascriptInterface(new Bridge(getApplicationContext()), "AndroidHabits");
        web.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                loaded = true;
                openPendingTab();
            }
        });
        setContentView(web);
        takeTab(getIntent());
        web.loadUrl("file:///android_asset/index.html");
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        takeTab(intent);
        if (loaded) openPendingTab();
    }

    private void takeTab(Intent i) {
        if (i == null) return;
        pendingTab = i.getStringExtra(EXTRA_TAB);
        pendingRange = i.getStringExtra(EXTRA_RANGE);
    }

    /** A widget tap opens the matching view: checklist, or progress on month / year. */
    private void openPendingTab() {
        if (web == null || pendingTab == null) return;
        String tab = "prog".equals(pendingTab) ? "prog" : "today";
        String range = "year".equals(pendingRange) ? "year" : "month";
        web.evaluateJavascript("window.__openTab && window.__openTab('" + tab + "','" + range + "')", null);
        pendingTab = null;
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Pick up anything checked on the widget while the app was in the background.
        if (web != null && loaded) web.evaluateJavascript("window.__habitsReload && window.__habitsReload()", null);
    }

    @Override
    protected void onPause() {
        super.onPause();
        Widgets.refreshAll(this);
    }

    @Override
    protected void onDestroy() {
        if (web != null) web.destroy();
        super.onDestroy();
    }

    /** What the page can call as window.AndroidHabits. */
    static final class Bridge {
        private final Context ctx;

        Bridge(Context ctx) { this.ctx = ctx; }

        @JavascriptInterface
        public String load() { return HabitStore.load(ctx); }

        @JavascriptInterface
        public void save(String json) {
            HabitStore.save(ctx, json);
            Widgets.refreshAll(ctx);
        }

        @JavascriptInterface
        public void vibrate(int ms) { Widgets.buzz(ctx, ms); }
    }
}
