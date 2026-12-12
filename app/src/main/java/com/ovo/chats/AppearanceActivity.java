package com.ovo.chats;

import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

public class AppearanceActivity extends PageBase {
    private LinearLayout body2;

    /** 主题色是静态常量，页面在创建时就把颜色拷走了，改完必须重开整个界面 */
    private void restartApp() {
        android.content.Intent i = getPackageManager().getLaunchIntentForPackage(getPackageName());
        if (i == null) { recreate(); return; }
        i.addFlags(android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP | android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(i);
        finishAffinity();
    }

    @Override protected void onBuild() {
        setTitle2("外观");
        body2 = body;
        render();
    }

    private void render() {
        body2.removeAllViews();
        body2.addView(section("深浅模式"));
        body2.addView(section("深浅模式"));
        int theme = App.prefs().getInt("lg.theme", 0);
        String[] names = {"跟随系统", "浅色", "深色"};
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            body2.addView(card(row(names[i], theme == i ? "使用中" : "", () -> {
                App.prefs().edit().putInt("lg.theme", idx).apply();
                Ui.applyPalette(idx, App.prefs().getInt("lg.accent", 0xFF6D4CC8));
                ToastCompat.show(this, "已切换主题");
                restartApp();
            })));
        }

        body2.addView(section("底栏样式"));
        String bar = App.prefs().getString("lg.barStyle", "capsule");
        body2.addView(card(row("悬浮胶囊", bar.equals("capsule") ? "使用中" : "圆角悬浮，左右留白", () -> setBar("capsule"))));
        body2.addView(card(row("全宽贴底", bar.equals("full") ? "使用中" : "贴底通栏，经典样式", () -> setBar("full"))));

        body2.addView(section("强调色"));
        LinearLayout colors = Ui.row(this);
        colors.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 10));
        int[] palette = {0xFF6D4CC8, 0xFF2F6BFF, 0xFF12A594, 0xFFE24C4C, 0xFF1B1729};
        int current = App.prefs().getInt("lg.accent", 0xFF6D4CC8);
        for (int c : palette) {
            TextView dot = new TextView(this);
            dot.setBackground(Ui.shape(c, Ui.dp(this, 20)));
            LinearLayout.LayoutParams lp = Ui.lp(Ui.dp(this, 40), Ui.dp(this, 40));
            lp.rightMargin = Ui.dp(this, 12);
            colors.addView(dot, lp);
            if (c == current) dot.setAlpha(1f); else dot.setAlpha(0.55f);
            dot.setOnClickListener(v -> {
                App.prefs().edit().putInt("lg.accent", c).apply();
                Ui.applyPalette(App.prefs().getInt("lg.theme", 0), c);
                ToastCompat.show(this, "已切换强调色");
                restartApp();
            });
        }
        body2.addView(colors);
        body2.addView(hint("强调色影响按钮与高亮，需要重启应用生效。"));

        body2.addView(section("字体大小"));
        String[] sizes = {"小", "标准", "大", "特大"};
        int level = App.prefs().getInt("ovo_font_level", 1);
        for (int i = 0; i < sizes.length; i++) {
            final int idx = i;
            body2.addView(card(row(sizes[i], level == idx ? "使用中" : "", () -> {
                App.prefs().edit().putInt("ovo_font_level", idx).apply();
                getSharedPreferences("ovo_font", MODE_PRIVATE).edit().putInt("level", idx).apply();
                ToastCompat.show(this, "已切换到" + sizes[idx] + "字体");
                recreate();
            })));
        }
        body2.addView(hint("字体大小立即生效，聊天、列表、按钮一起变。"));

        body2.addView(section("安全"));
        body2.addView(card(row("应用锁", AppLock.enabled(this) ? "已开启" : "用锁屏密码或指纹解锁", () -> {
            AppLock.setEnabled(this, !AppLock.enabled(this));
            if (AppLock.enabled(this)) { AppLock.relock(); ToastCompat.show(this, "已开启，下次进入需要解锁"); }
            else ToastCompat.show(this, "已关闭应用锁");
            render();
        })));
    }

    private void setBar(String style) {
        App.prefs().edit().putString("lg.barStyle", style).apply();
        ToastCompat.show(this, "已切换，重启后生效");
        render();
    }
}
