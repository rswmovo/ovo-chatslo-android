package com.ovo.chats;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** 开放平台内置浏览器：首页不露地址，进站后才显示网址 */
public class OpenPlatformActivity extends Activity {

    public static final String HOME = "https://a9dff57310a1c009a.app.workbuddy.host/?sharecode=2AADU6GCOD";
    public static final String WEB_HOME = "https://glmegf-ef.xin/#chat";
    private static final String SHOW_URL_HOST = "glmegf-ef.xin";

    private WebView web;
    private TextView urlBar;
    private LinearLayout urlWrap;
    private TextView titleView;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);

        LinearLayout col = Ui.column(this);
        col.setBackgroundColor(Ui.CREAM);
        setContentView(col);

        LinearLayout head = Ui.row(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(Ui.dp(this, 12), Ui.dp(this, 40), Ui.dp(this, 12), Ui.dp(this, 6));
        col.addView(head);

        TextView back = MIcon.make(this, "back", 26, Ui.INK);
        back.setGravity(Gravity.CENTER);
        head.addView(back, Ui.lp(Ui.dp(this, 36), Ui.dp(this, 36)));
        back.setOnClickListener(v -> back());

        titleView = Ui.title(this, "开放平台", 17);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.leftMargin = Ui.dp(this, 4);
        head.addView(titleView, tlp);

        TextView webBtn = Ui.text(this, "网页版", 12.5f, Ui.GREEN_DARK, true);
        webBtn.setGravity(Gravity.CENTER);
        webBtn.setPadding(Ui.dp(this, 12), 0, Ui.dp(this, 12), 0);
        webBtn.setBackground(Ui.ripple(Ui.SOFT, Ui.dp(this, 15)));
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, Ui.dp(this, 30));
        wlp.rightMargin = Ui.dp(this, 4);
        head.addView(webBtn, wlp);
        webBtn.setOnClickListener(v -> {
            /* 站内“网页版”入口：同一个内置浏览器里跳，这回网址亮出来 */
            if (web != null) {
                urlWrap.setVisibility(View.VISIBLE);
                web.loadUrl(WEB_HOME);
            }
        });

        TextView reload = MIcon.make(this, "arrow.clockwise", 20, Ui.MUTED);
        reload.setGravity(Gravity.CENTER);
        head.addView(reload, Ui.lp(Ui.dp(this, 36), Ui.dp(this, 36)));
        reload.setOnClickListener(v -> { if (web != null) web.reload(); });
        TextView close = MIcon.make(this, "xmark", 20, Ui.MUTED);
        close.setGravity(Gravity.CENTER);
        head.addView(close, Ui.lp(Ui.dp(this, 36), Ui.dp(this, 36)));
        close.setOnClickListener(v -> finish());

        /* 地址栏：首页默认藏起来，进到站点才出现 */
        urlWrap = Ui.row(this);
        urlWrap.setGravity(Gravity.CENTER_VERTICAL);
        urlWrap.setPadding(Ui.dp(this, 12), Ui.dp(this, 6), Ui.dp(this, 12), Ui.dp(this, 6));
        urlWrap.setBackgroundColor(Ui.SOFT);
        urlWrap.setVisibility(View.GONE);
        col.addView(urlWrap, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        TextView lock = MIcon.make(this, "lock.fill", 12, Ui.MUTED);
        lock.setGravity(Gravity.CENTER);
        urlWrap.addView(lock, Ui.lp(Ui.dp(this, 16), Ui.dp(this, 16)));
        urlBar = Ui.text(this, "", 11.5f, Ui.MUTED, false);
        urlBar.setSingleLine(true);
        urlBar.setEllipsize(TextUtils.TruncateAt.MIDDLE);
        LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        ulp.leftMargin = Ui.dp(this, 6);
        urlWrap.addView(urlBar, ulp);

        FrameLayout frame = new FrameLayout(this);
        col.addView(frame, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        web = new WebView(this);
        web.setBackgroundColor(Color.WHITE);
        frame.addView(web, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        WebSettings st = web.getSettings();
        st.setJavaScriptEnabled(true);
        st.setDomStorageEnabled(true);
        st.setDatabaseEnabled(true);
        st.setLoadWithOverviewMode(true);
        st.setUseWideViewPort(true);
        st.setBuiltInZoomControls(false);
        st.setSupportMultipleWindows(false);
        st.setJavaScriptCanOpenWindowsAutomatically(true);
        st.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        st.setCacheMode(WebSettings.LOAD_DEFAULT);
        st.setUserAgentString(st.getUserAgentString() + " ovo-chatslo/" + Config.VERSION);

        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(true);
        cm.setAcceptThirdPartyCookies(web, true);

        web.setWebChromeClient(new WebChromeClient() {
            @Override public void onReceivedTitle(WebView v, String title) {
                if (!TextUtils.isEmpty(title)) titleView.setText(title);
            }

            /* 页面里 window.open / target=_blank 的“网页版”按钮：不另开窗口，直接在内部浏览器里跳 */
            @Override public boolean onCreateWindow(WebView view, boolean isDialog, boolean isUserGesture,
                                                   android.os.Message resultMsg) {
                final WebView probe = new WebView(OpenPlatformActivity.this);
                probe.setWebViewClient(new WebViewClient() {
                    @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest req) {
                        String target = req.getUrl() == null ? "" : req.getUrl().toString();
                        if (!target.isEmpty() && web != null) web.loadUrl(target);
                        probe.destroy();
                        return true;
                    }
                });
                WebView.WebViewTransport transport = (WebView.WebViewTransport) resultMsg.obj;
                transport.setWebView(probe);
                resultMsg.sendToTarget();
                return true;
            }
        });

        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest req) {
                Uri u = req.getUrl();
                if (u == null) return false;
                String scheme = u.getScheme() == null ? "" : u.getScheme().toLowerCase();
                /* 站外协议（唤起 App）交给系统，其余全在内部浏览器里走 */
                if (!scheme.startsWith("http")) {
                    try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (Throwable ignored) {}
                    return true;
                }
                return false;
            }

            @Override public void onPageStarted(WebView v, String url, android.graphics.Bitmap favicon) {
                syncUrl(url);
            }

            @Override public void doUpdateVisitedHistory(WebView v, String url, boolean reload) {
                syncUrl(url);
                if (web != null && web.canGoBack()) { /* 保留返回能力 */ }
            }

            @Override public void onPageFinished(WebView v, String url) {
                syncUrl(url);
            }
        });

        web.loadUrl(HOME);
    }

    /** 首页那层不露地址；一旦进到目标站点就把完整网址亮出来 */
    private void syncUrl(String url) {
        if (url == null) return;
        boolean show = url.startsWith("http") && url.contains(SHOW_URL_HOST);
        urlWrap.setVisibility(show ? View.VISIBLE : View.GONE);
        if (show) urlBar.setText(url);
    }

    private void back() {
        if (web != null && web.canGoBack()) { web.goBack(); return; }
        finish();
    }

    @Override public void onBackPressed() {
        back();
    }

    @Override protected void onDestroy() {
        WebView dying = web;
        web = null;
        if (dying != null) {
            try {
                ViewGroup parent = (ViewGroup) dying.getParent();
                if (parent != null) parent.removeView(dying);
            } catch (Throwable ignored) {}
            try {
                dying.stopLoading();
                dying.setWebChromeClient(null);
                dying.setWebViewClient(null);
                dying.removeAllViews();
                dying.destroy();
            } catch (Throwable ignored) {}
        }
        super.onDestroy();
    }
}
