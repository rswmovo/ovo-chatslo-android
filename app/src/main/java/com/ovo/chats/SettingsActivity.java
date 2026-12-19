package com.ovo.chats;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.content.Intent;

/** 设置：主题 / 语言 / 缓存 / 关于 */
public class SettingsActivity extends Activity {
    private static final int REQ_BG = 21;

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != REQ_BG || res != RESULT_OK || data == null || data.getData() == null) return;
        if (ChatBackground.save(this, "all", data.getData())) {
            ToastCompat.show(this, "磨砂背景已应用到所有聊天");
            recreate();
        } else {
            ToastCompat.show(this, "这张图读不出来，换一张");
        }
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Window w = getWindow();
        w.setStatusBarColor(Color.TRANSPARENT);
        w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);

        LinearLayout col = Ui.column(this);
        col.setBackgroundColor(Ui.CREAM);
        setContentView(col);

        LinearLayout head = Ui.row(this);
        head.setPadding(Ui.dp(this, 16), Ui.dp(this, 40), Ui.dp(this, 16), Ui.dp(this, 8));
        col.addView(head);
        TextView back = MIcon.make(this, "back", 26, Ui.INK);
        back.setGravity(Gravity.CENTER);
        head.addView(back, new LinearLayout.LayoutParams(Ui.dp(this, 36), Ui.dp(this, 36)));
        back.setOnClickListener(v -> finish());
        head.addView(Ui.title(this, "设置", 18), new LinearLayout.LayoutParams(0, -2, 1f));

        ScrollView scroll = new ScrollView(this);
        col.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
        LinearLayout body = Ui.column(this);
        body.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 16), Ui.dp(this, 20));
        scroll.addView(body);

        body.addView(row("聊天背景 · 磨砂",
                ChatBackground.pathFor(this, "all") != null ? "已设置" : "未设置",
                () -> {
                    boolean has = ChatBackground.pathFor(this, "all") != null;
                    String[] items = has ? new String[]{"换一张图", "恢复默认"} : new String[]{"从相册选一张"};
                    new AlertDialog.Builder(this)
                            .setTitle("聊天背景 · 磨砂（应用到所有聊天）")
                            .setItems(items, (d, which) -> {
                                if (has && which == 1) {
                                    ChatBackground.clearEverything(this);
                                    ToastCompat.show(this, "已恢复默认背景");
                                    recreate();
                                    return;
                                }
                                android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_GET_CONTENT);
                                i.setType("image/*");
                                i.addCategory(android.content.Intent.CATEGORY_OPENABLE);
                                try { startActivityForResult(i, REQ_BG); }
                                catch (Exception e) { ToastCompat.show(this, "打不开相册"); }
                            }).show();
                }));

        int theme = App.prefs().getInt("lg.theme", 0);
        body.addView(row("外观", theme == 0 ? "跟随系统" : (theme == 1 ? "浅色" : "深色"),
                () -> startActivity(new android.content.Intent(this, AppearanceActivity.class))));
        String lang = App.prefs().getString("lg.lang", "zh-Hans");
        body.addView(row("语言", lang.startsWith("en") ? "English" : "简体中文", () -> {
            new AlertDialog.Builder(this)
                    .setTitle("语言")
                    .setItems(new String[]{"简体中文", "English"}, (d, which) -> {
                        App.prefs().edit().putString("lg.lang", which == 0 ? "zh-Hans" : "en").apply();
                        ToastCompat.show(this, "重启应用后生效");
                    }).show();
        }));
        body.addView(row("动态取色", App.prefs().getBoolean("lg.dynamicColor", false) ? "开" : "关", () -> {
            boolean on = App.prefs().getBoolean("lg.dynamicColor", false);
            App.prefs().edit().putBoolean("lg.dynamicColor", !on).apply();
            ToastCompat.show(this, on ? "已关闭" : "已开启");
        }));
        if (Kawaii.ON) {
            TextView soundValue = Ui.text(this, Kawaii.soundEnabled(this) ? "开" : "关", 12, Ui.MUTED, false);
            body.addView(row("吉伊卡哇音效", "", () -> {
                boolean next = !Kawaii.soundEnabled(this);
                Kawaii.setSound(this, next);
                soundValue.setText(next ? "开" : "关");
                if (next) Kawaii.sound(this, "kw_click");
            }, soundValue));
        }
        body.addView(row("清除图片缓存", "", () -> {
            long freed = clearCache();
            ToastCompat.show(this, freed > 0 ? "已清理 " + Math.max(1, freed / 1024 / 1024) + " MB 缓存" : "缓存已经是空的");
        }));
        body.addView(row("检查更新", "当前 " + Config.VERSION, () -> startActivity(new android.content.Intent(this, CheckUpdateActivity.class))));
        boolean auto = App.prefs().getBoolean("autoUpdate", true);
        TextView autoValue = Ui.text(this, auto ? "开" : "关", 12, Ui.MUTED, false);
        View autoRow = row("自动更新", "", () -> {
            boolean on = App.prefs().getBoolean("autoUpdate", true);
            boolean next = !on;
            App.prefs().edit().putBoolean("autoUpdate", next).apply();
            autoValue.setText(next ? "开" : "关");
            ToastCompat.show(this, next ? "已开启自动更新，启动时自动检查" : "已关闭自动更新");
        });
        LinearLayout autoBox = (LinearLayout) autoRow;
        autoBox.addView(autoValue, autoBox.getChildCount() - 1);
        body.addView(autoRow);
        body.addView(row("用户守则与隐私政策", "", () -> startActivity(new android.content.Intent(this, LegalActivity.class))));
        body.addView(row("关于 ovo-chatslo", Config.VERSION, () -> new AlertDialog.Builder(this)
                .setTitle("ovo-chatslo")
                .setMessage("原生客户端\n安卓版 " + Config.VERSION + "\n聊天 · 视频 · AI · 论坛")
                .setPositiveButton("知道了", null).show()));
        body.addView(row("退出登录", "", () -> {
            App.logout();
            android.content.Intent it = new android.content.Intent(this, LoginActivity.class);
            it.setFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK | android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(it);
            finish();
        }));
    }

    private long clearCache() {
        long freed = 0;
        try {
            java.io.File[] list = getCacheDir().listFiles();
            if (list != null) {
                for (java.io.File f : list) {
                    freed += size(f);
                    deleteRec(f);
                }
            }
        } catch (Exception ignored) {}
        return freed;
    }

    private long size(java.io.File f) {
        if (f == null) return 0;
        if (f.isFile()) return f.length();
        long total = 0;
        java.io.File[] list = f.listFiles();
        if (list != null) for (java.io.File c : list) total += size(c);
        return total;
    }

    private void deleteRec(java.io.File f) {
        if (f == null) return;
        if (f.isDirectory()) {
            java.io.File[] list = f.listFiles();
            if (list != null) for (java.io.File c : list) deleteRec(c);
        }
        f.delete();
    }

    private View row(String title, String value, Runnable tap, TextView valueView) {
        LinearLayout r = Ui.row(this);
        r.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 16)));
        r.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(this, 10);
        r.setLayoutParams(lp);
        r.addView(Ui.text(this, title, 15, Ui.INK, true), new LinearLayout.LayoutParams(0, -2, 1f));
        if (valueView != null) r.addView(valueView);
        else if (!value.isEmpty()) r.addView(Ui.text(this, value, 12, Ui.MUTED, false));
        TextView arrow = MIcon.make(this, "next", 20, Ui.MUTED);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(-2, -2);
        alp.leftMargin = Ui.dp(this, 8);
        r.addView(arrow, alp);
        r.setOnClickListener(v -> tap.run());
        return r;
    }

    private View row(String title, String value, Runnable tap) {
        LinearLayout r = Ui.row(this);
        r.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 16)));
        r.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(this, 10);
        r.setLayoutParams(lp);
        r.addView(Ui.text(this, title, 15, Ui.INK, true), new LinearLayout.LayoutParams(0, -2, 1f));
        if (!value.isEmpty()) r.addView(Ui.text(this, value, 12, Ui.MUTED, false));
        TextView arrow = MIcon.make(this, "next", 20, Ui.MUTED);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(-2, -2);
        alp.leftMargin = Ui.dp(this, 8);
        r.addView(arrow, alp);
        r.setOnClickListener(v -> tap.run());
        return r;
    }
}
