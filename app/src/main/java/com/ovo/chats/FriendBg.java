package com.ovo.chats;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.view.Gravity;
import android.widget.LinearLayout;

/** 好友背景：默认 / 五套渐变 / 自定义图片，存在本地偏好里 */
public class FriendBg {
    public static final String KEY = "friends_bg";

    public static String value() {
        String v = App.prefs().getString(KEY, "default");
        return v == null ? "default" : v;
    }

    public static void save(String v) {
        App.prefs().edit().putString(KEY, v == null || v.isEmpty() ? "default" : v).apply();
    }

    public static String name(String v) {
        if ("p1".equals(v)) return "霞光";
        if ("p2".equals(v)) return "晴空";
        if ("p3".equals(v)) return "薄荷";
        if ("p4".equals(v)) return "落日";
        if ("p5".equals(v)) return "夜色";
        if (v != null && !v.isEmpty() && !"default".equals(v)) return "自定义图片";
        return "默认";
    }

    public static int[] colors(String v) {
        if ("p1".equals(v)) return new int[]{0xFFDDBBFF, 0xFFFFCCE0};
        if ("p2".equals(v)) return new int[]{0xFF9ECCFF, 0xFFCCBDFF};
        if ("p3".equals(v)) return new int[]{0xFFB5F0DB, 0xFFE0F5CC};
        if ("p4".equals(v)) return new int[]{0xFFFFDBB3, 0xFFFFBDBD};
        if ("p5".equals(v)) return new int[]{0xFF383352, 0xFF735499};
        return null;
    }

    /** 铺到页面根容器上；自定义图片压一层浅色蒙版，字才看得清 */
    public static void apply(Activity a, LinearLayout root) {
        if (root == null) return;
        String v = value();
        int[] cs = colors(v);
        if (cs != null) {
            GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, cs);
            root.setBackground(g);
            return;
        }
        if ("default".equals(v)) {
            root.setBackgroundColor(Ui.CREAM);
            return;
        }
        root.setBackgroundColor(Ui.CREAM);
        ImageLoader.loadFull(v, bmp -> {
            if (bmp == null) return;
            BitmapDrawable bd = new BitmapDrawable(a.getResources(), bmp);
            bd.setGravity(Gravity.FILL);
            Drawable[] layers = {bd, new ColorDrawable(0x57FFFFFF)};
            LayerDrawable ld = new LayerDrawable(layers);
            root.setBackground(ld);
        });
    }
}