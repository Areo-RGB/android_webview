package com.example.webviewlite;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {

    // Hardcoded start page.
    private static final String START_URL = "https://aistudio.google.com/apps?source=user&tag=recently-viewed";

    private static final String PREFS = "webviewlite";
    private static final String KEY_PINNED = "pinned_tabs";

    private static class Tab {
        WebView web;
        String title = "New Tab";
        boolean pinned;
        LinearLayout chip;
        TextView label;
    }

    private final List<Tab> tabs = new ArrayList<>();
    private int current = -1;

    private HorizontalScrollView scrollView;
    private LinearLayout tabBar;
    private FrameLayout content;
    private TextView addButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        scrollView = new HorizontalScrollView(this);
        scrollView.setBackgroundColor(0xFFE8EAED);
        scrollView.setHorizontalScrollBarEnabled(false);
        tabBar = new LinearLayout(this);
        tabBar.setOrientation(LinearLayout.HORIZONTAL);
        scrollView.addView(tabBar);
        root.addView(scrollView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        content = new FrameLayout(this);
        root.addView(content, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);

        restoreTabs();
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    private Tab addTab(String url) {
        final Tab tab = new Tab();
        tab.web = new WebView(this);
        tab.web.setBackgroundColor(0xFFFFFFFF);

        WebSettings s = tab.web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setBuiltInZoomControls(true);
        s.setDisplayZoomControls(false);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        s.setMediaPlaybackRequiresUserGesture(false);

        // Keep all navigation inside this tab's WebView.
        tab.web.setWebViewClient(new WebViewClient());
        tab.web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onReceivedTitle(WebView view, String title) {
                tab.title = (title == null || title.isEmpty()) ? "New Tab" : title;
                if (tab.label != null) updateChip(tab);
            }
        });

        // Tab chip: [ title ][ x ]
        tab.chip = new LinearLayout(this);
        tab.chip.setOrientation(LinearLayout.HORIZONTAL);
        tab.chip.setGravity(Gravity.CENTER_VERTICAL);
        tab.chip.setPadding(dp(12), dp(10), dp(4), dp(10));

        tab.label = new TextView(this);
        tab.label.setText(tab.title);
        tab.label.setSingleLine(true);
        tab.label.setEllipsize(TextUtils.TruncateAt.END);
        tab.label.setTextColor(0xFF202124);
        tab.label.setTextSize(13);
        tab.label.setLayoutParams(new LinearLayout.LayoutParams(dp(120), ViewGroup.LayoutParams.WRAP_CONTENT));
        tab.label.setOnClickListener(v -> selectTab(tabs.indexOf(tab)));
        tab.label.setOnLongClickListener(v -> { togglePin(tab); return true; });
        updateChip(tab);
        tab.chip.addView(tab.label);

        TextView close = new TextView(this);
        close.setText("×");
        close.setTextSize(16);
        close.setTextColor(0xFF5F6368);
        close.setGravity(Gravity.CENTER);
        close.setPadding(dp(6), 0, dp(6), 0);
        close.setContentDescription("Close tab");
        close.setOnClickListener(v -> closeTab(tab));
        tab.chip.addView(close);

        tabs.add(tab);

        if (addButton != null) tabBar.removeView(addButton);
        tabBar.addView(tab.chip);
        if (addButton == null) {
            addButton = new TextView(this);
            addButton.setText("+");
            addButton.setTextSize(20);
            addButton.setTextColor(0xFF202124);
            addButton.setGravity(Gravity.CENTER);
            addButton.setPadding(dp(14), 0, dp(14), 0);
            addButton.setContentDescription("New tab");
            addButton.setMinimumHeight(0);
            addButton.setOnClickListener(v -> addTab(START_URL));
        }
        tabBar.addView(addButton);

        tab.web.loadUrl(url);
        selectTab(tabs.size() - 1);
        return tab;
    }

    // Only pinned tabs survive a restart; unpinned tabs are in-memory only.
    private void restoreTabs() {
        List<String[]> pinned = loadPinned();
        if (pinned.isEmpty()) {
            addTab(START_URL);
            return;
        }
        for (String[] p : pinned) {
            Tab t = addTab(p[0]);
            t.pinned = true;
            if (p[1] != null && !p[1].isEmpty()) t.title = p[1];
            updateChip(t);
        }
        selectTab(0);
    }

    private void togglePin(Tab tab) {
        tab.pinned = !tab.pinned;
        updateChip(tab);
        renderTabs();
        savePinned();
    }

    private void updateChip(Tab tab) {
        tab.label.setText((tab.pinned ? "\uD83D\uDCCC " : "") + tab.title);
        tab.label.setContentDescription(tab.pinned
                ? "Pinned tab. Long press to unpin"
                : "Tab. Long press to pin");
    }

    private void savePinned() {
        try {
            JSONArray arr = new JSONArray();
            for (Tab t : tabs) {
                if (!t.pinned) continue;
                String url = t.web.getUrl();
                if (url == null || url.isEmpty()) url = START_URL;
                JSONObject o = new JSONObject();
                o.put("url", url);
                o.put("title", t.title);
                arr.put(o);
            }
            SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
            prefs.edit().putString(KEY_PINNED, arr.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    private List<String[]> loadPinned() {
        List<String[]> result = new ArrayList<>();
        try {
            String json = getSharedPreferences(PREFS, MODE_PRIVATE).getString(KEY_PINNED, null);
            if (json == null) return result;
            JSONArray arr = new JSONArray(json);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                String url = o.optString("url", "");
                if (!url.isEmpty()) result.add(new String[]{url, o.optString("title", "")});
            }
        } catch (Exception ignored) {
        }
        return result;
    }

    private void selectTab(int index) {
        if (index < 0 || index >= tabs.size()) return;
        current = index;
        for (Tab t : tabs) {
            if (t.web.getParent() != null) content.removeView(t.web);
            t.web.onPause();
        }
        Tab tab = tabs.get(current);
        content.addView(tab.web, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        tab.web.onResume();
        tab.web.requestFocus();
        renderTabs();
        scrollView.post(() -> scrollView.scrollTo(Math.max(0, tab.chip.getLeft() - dp(8)), 0));
    }

    private void closeTab(Tab tab) {
        int idx = tabs.indexOf(tab);
        if (idx < 0) return;
        boolean wasCurrent = idx == current;
        tabs.remove(idx);
        tabBar.removeView(tab.chip);
        if (tab.web.getParent() != null) content.removeView(tab.web);
        tab.web.destroy();
        savePinned();
        if (tabs.isEmpty()) {
            finish();
            return;
        }
        if (idx < current) current--;
        if (wasCurrent) selectTab(Math.min(idx, tabs.size() - 1));
        else renderTabs();
    }

    private void renderTabs() {
        for (int i = 0; i < tabs.size(); i++) {
            Tab t = tabs.get(i);
            boolean selected = i == current;
            t.chip.setBackgroundColor(selected ? 0xFFFFFFFF
                    : (t.pinned ? 0xFFDADCE0 : 0x00000000));
            t.label.setTypeface(null, selected ? Typeface.BOLD : Typeface.NORMAL);
        }
    }

    private Tab currentTab() {
        return (current >= 0 && current < tabs.size()) ? tabs.get(current) : null;
    }

    @Override
    public void onBackPressed() {
        Tab tab = currentTab();
        if (tab != null && tab.web.canGoBack()) tab.web.goBack();
        else super.onBackPressed();
    }

    @Override
    protected void onPause() {
        savePinned();
        Tab tab = currentTab();
        if (tab != null) tab.web.onPause();
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        Tab tab = currentTab();
        if (tab != null) tab.web.onResume();
    }

    @Override
    protected void onDestroy() {
        for (Tab t : tabs) t.web.destroy();
        tabs.clear();
        super.onDestroy();
    }
}
