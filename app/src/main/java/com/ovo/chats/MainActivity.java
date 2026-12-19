package com.ovo.chats;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.WindowManager;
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
    private final View[] pages = new View[3];

    private static final int REQ_UNLOCK = 77;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (AppLock.needsUnlock(this)) {
            setContentView(new android.widget.FrameLayout(this));
            AppLock.request(this, REQ_UNLOCK);
            return;
        }
        Shortcuts.setup(this);
        Window w = getWindow();
        w.setStatusBarColor(Color.TRANSPARENT);
        w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Ui.CREAM);

        if (Kawaii.ON) {
            android.widget.ImageView wall = new android.widget.ImageView(this);
            wall.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
            wall.setImageBitmap(Kawaii.wallpaper(this));
            root.addView(wall, new FrameLayout.LayoutParams(-1, -1));
        }

        content = new FrameLayout(this);
        root.addView(content, new FrameLayout.LayoutParams(-1, -1));

        root.post(() -> CrashDialog.showIfNeeded(MainActivity.this));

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
        /* 长按第一个「好友」标签：弹出半屏未读面板 */
        final android.os.Handler longHandler = new android.os.Handler(android.os.Looper.getMainLooper());
        final Runnable[] longTask = new Runnable[1];
        final boolean[] longFired = {false};
        bar.setOnTouchListener((v, e) -> {
            if (e.getAction() == MotionEvent.ACTION_DOWN) {
                longFired[0] = false;
                if (longTask[0] != null) longHandler.removeCallbacks(longTask[0]);
                int i = bar.indexAt(e.getX());
                if (i == 0) {
                    longTask[0] = () -> {
                        longFired[0] = true;
                        v.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
                        UnreadSheet.show(MainActivity.this);
                    };
                    longHandler.postDelayed(longTask[0], 420);
                }
            } else {
                if (longTask[0] != null) { longHandler.removeCallbacks(longTask[0]); longTask[0] = null; }
                if (e.getAction() == MotionEvent.ACTION_UP && !longFired[0]) {
                    int i = bar.indexAt(e.getX());
                    if (i != bar.getSelected()) select(i);
                }
            }
            return true;
        });

        setContentView(root);
        select(0);
        refreshBadge();
        Kawaii.askSoundIfNeeded(this);
        App.maybeAutoUpdate(this);
    }

    private final android.os.Handler badgeHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable badgeTask = new Runnable() {
        @Override public void run() {
            refreshBadge();
            badgeHandler.postDelayed(this, 2000);
        }
    };

    /** 底栏「好友」红点：本地未读会话有几个 */
    private void refreshBadge() {
        if (bar == null) return;
        int unread = 0;
        try {
            for (java.util.Map.Entry<String, ?> e : App.prefs().getAll().entrySet()) {
                if (e.getKey().startsWith("unread_") && Boolean.TRUE.equals(e.getValue())) unread++;
            }
        } catch (Exception ignored) {}
        bar.setBadge(0, unread);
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
        if (pages[index] == null) {
            pages[index] = buildPage(index);
            if (Kawaii.ON) pages[index].setBackgroundColor(0x66FFFDF7);
        }
        for (int i = 0; i < pages.length; i++) {
            if (pages[i] != null) pages[i].setVisibility(i == index ? View.VISIBLE : View.GONE);
        }
        bar.setSelected(index, true);
        Kawaii.sound(this, "kw_click");
        hideKeyboard();
        View page = pages[index];
        if (page.getParent() == null) content.addView(page, new FrameLayout.LayoutParams(-1, -1));
        page.bringToFront();
    }

    private View buildPage(int index) {
        switch (index) {
            case 0: return new ChatPage(this);
            case 1: return new ContactsPage(this);
            default: return new MePage(this);
        }
    }

    @Override protected void onActivityResult(int req, int res, android.content.Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_UNLOCK) {
            if (res == RESULT_OK) { AppLock.markUnlocked(); recreate(); }
            else { finish(); }
        }
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        if (isFinishing()) { AppLock.relock(); }
    }

    @Override protected void onResume() {
        super.onResume();
        badgeHandler.removeCallbacks(badgeTask);
        badgeHandler.post(badgeTask);
        MessageService.appForeground = true;
        MessageService.start(this);
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
        Notify.ensureChannel(this);
        if (android.os.Build.VERSION.SDK_INT >= 33
                && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 788);
        }
        if (pages[1] instanceof FeedPage) ((FeedPage) pages[1]).onShow();
    }

    @Override protected void onPause() {
        super.onPause();
        badgeHandler.removeCallbacks(badgeTask);
        MessageService.appForeground = false;
        if (App.prefs().getBoolean("ovo_privacy_blur", true)) {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        }
        if (pages[1] instanceof FeedPage) ((FeedPage) pages[1]).onHide();
    }

    public void logout() {
        App.logout();
        startActivity(new Intent(this, LoginActivity.class));
        finish();
    }
}