package com.ovo.chats;

import android.app.Activity;
import android.app.AlertDialog;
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

        int theme = App.prefs().getInt("lg.theme", 0);
        body.addView(row("主题", theme == 0 ? "跟随系统" : (theme == 1 ? "浅色" : "深色"), () -> {
            new AlertDialog.Builder(this)
                    .setTitle("主题")
                    .setItems(new String[]{"跟随系统", "浅色", "深色"}, (d, which) -> {
                        App.prefs().edit().putInt("lg.theme", which).apply();
                        Ui.applyPalette(which, App.prefs().getInt("lg.accent", 0xFF6D4CC8));
                        ToastCompat.show(this, "已切换主题");
                        recreate();
                    }).show();
        }));
        final TextView[] bgValue = new TextView[1];
        LinearLayout bgRow = Ui.row(this);
        bgRow.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 16)));
        bgRow.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 14));
        LinearLayout.LayoutParams brlp = new LinearLayout.LayoutParams(-1, -2);
        brlp.bottomMargin = Ui.dp(this, 10);
        bgRow.setLayoutParams(brlp);
        bgRow.addView(Ui.text(this, "好友背景", 15, Ui.INK, true), new LinearLayout.LayoutParams(0, -2, 1f));
        bgValue[0] = Ui.text(this, FriendBg.name(FriendBg.value()), 12, Ui.MUTED, false);
        bgRow.addView(bgValue[0]);
        TextView bgArrow = MIcon.make(this, "next", 20, Ui.MUTED);
        LinearLayout.LayoutParams balp = new LinearLayout.LayoutParams(-2, -2);
        balp.leftMargin = Ui.dp(this, 8);
        bgRow.addView(bgArrow, balp);
        bgRow.setOnClickListener(v -> startActivity(new Intent(this, FriendBgActivity.class)));
        body.addView(bgRow);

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
