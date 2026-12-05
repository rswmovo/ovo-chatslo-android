package com.ovo.chats;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    private FrameLayout content;
    private TabBarView bar;
    private FrameLayout loader;
    private final View[] pages = new View[5];

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Window w = getWindow();
        w.setStatusBarColor(Color.TRANSPARENT);
        w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Ui.CREAM);

        content = new FrameLayout(this);
        root.addView(content, new FrameLayout.LayoutParams(-1, -1));

        if (App.guest) {
            TextView banner = Ui.text(this, "游客模式 · 仅可浏览界面，联网功能需登录后使用", 11, Color.WHITE, true);
            banner.setGravity(Gravity.CENTER);
            banner.setBackgroundColor(0xFFD97326);
            FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(-1, Ui.dp(this, 30));
            blp.gravity = Gravity.TOP;
            root.addView(banner, blp);
        }

        bar = new TabBarView(this);
        FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(-1, Ui.dp(this, 62));
        blp.gravity = Gravity.BOTTOM;
        blp.leftMargin = Ui.dp(this, 16);
        blp.rightMargin = Ui.dp(this, 16);
        blp.bottomMargin = Ui.dp(this, 18);
        root.addView(bar, blp);
        bar.setOnSelect(this::select);
        bar.setOnTouchListener((v, e) -> {
            if (e.getAction() == MotionEvent.ACTION_UP) {
                int i = bar.indexAt(e.getX());
                if (i != bar.getSelected()) select(i);
            }
            return true;
        });

        setContentView(root);
        showStartupLoader(root);
        select(0);
        App.maybeAutoUpdate(this);
    }

    /** 启动加载页：纯黑背景 + 双弧旋转动画，主页数据到齐后再淡出 */
    private void showStartupLoader(FrameLayout root) {
        try {
            buildStartupLoader(root);
        } catch (Throwable ignored) {
            loader = null;
        }
    }

    private void buildStartupLoader(FrameLayout root) {
        loader = new FrameLayout(this);
        loader.setBackgroundColor(Color.BLACK);
        loader.setClickable(true);
        ArcLoaderView arc = new ArcLoaderView(this);
        int size = Ui.dp(this, 132);
        FrameLayout.LayoutParams alp = new FrameLayout.LayoutParams(size, size, Gravity.CENTER);
        loader.addView(arc, alp);
        root.addView(loader, new FrameLayout.LayoutParams(-1, -1));

        final long start = System.currentTimeMillis();
        final Runnable dismiss = () -> {
            if (loader == null) return;
            long spent = System.currentTimeMillis() - start;
            long wait = Math.max(0, 700 - spent);
            loader.postDelayed(() -> {
                if (loader == null) return;
                loader.animate().alpha(0f).setDuration(260).withEndAction(() -> {
                    if (loader != null) {
                        loader.removeAllViews();
                        if (loader.getParent() instanceof FrameLayout) ((FrameLayout) loader.getParent()).removeView(loader);
                        loader = null;
                    }
                }).start();
            }, wait);
        };

        View feed = buildPage(1);
        pages[1] = feed;
        if (feed instanceof FeedPage) ((FeedPage) feed).setOnFirstLoad(dismiss);
        /* 兜底：最迟 6 秒也要进去，不能一直卡着 */
        loader.postDelayed(dismiss, 6000);
    }

    private void hideKeyboard() {
        try {
            android.view.inputmethod.InputMethodManager imm =
                    (android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (imm != null) imm.hideSoftInputFromWindow(getWindow().getDecorView().getWindowToken(), 0);
            View focus = getCurrentFocus();
            if (focus != null) focus.clearFocus();
        } catch (Exception ignored) {}
    }

    private void select(int index) {
        if (pages[index] == null) pages[index] = buildPage(index);
        for (int i = 0; i < pages.length; i++) {
            if (pages[i] != null) pages[i].setVisibility(i == index ? View.VISIBLE : View.GONE);
        }
        bar.setSelected(index, true);
        hideKeyboard();
        View page = pages[index];
        if (page.getParent() == null) content.addView(page, new FrameLayout.LayoutParams(-1, -1));
        page.bringToFront();
        if (page instanceof FeedPage) ((FeedPage) page).onShow();
        if (page instanceof ForumPage) ((ForumPage) page).onShow();
    }

    private View buildPage(int index) {
        switch (index) {
            case 0: return new ChatPage(this);
            case 1: return pages[1] != null ? pages[1] : new FeedPage(this);
            case 2: return new AiPage(this);
            case 3: return new ForumPage(this);
            default: return new MePage(this);
        }
    }

    @Override protected void onResume() {
        super.onResume();
        if (pages[1] instanceof FeedPage) ((FeedPage) pages[1]).onShow();
    }

    @Override protected void onPause() {
        super.onPause();
        if (pages[1] instanceof FeedPage) ((FeedPage) pages[1]).onHide();
    }

    public void logout() {
        App.logout();
        startActivity(new Intent(this, LoginActivity.class));
        finish();
    }
}