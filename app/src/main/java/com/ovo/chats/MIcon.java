package com.ovo.chats;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.HashMap;
import java.util.Map;

/** 与 iOS 同一套 Material Icons 字形，避免用表情包冒充图标 */
public final class MIcon {
    private static Typeface TYPEFACE;
    private static final Map<String, Integer> MAP = new HashMap<>();

    static {
        MAP.put("chat", 0xe0cb);
        MAP.put("play", 0xe037);
        MAP.put("sparkles", 0xe65f);
        MAP.put("forum", 0xe0bf);
        MAP.put("person", 0xe7fd);
        MAP.put("search", 0xe8b6);
        MAP.put("bell", 0xe7f5);
        MAP.put("emoji", 0xe87c);
        MAP.put("photo", 0xe412);
        MAP.put("video", 0xe04b);
        MAP.put("mic", 0xe029);
        MAP.put("more", 0xe5d3);
        MAP.put("back", 0xe5cb);
        MAP.put("close", 0xe5cd);
        MAP.put("share", 0xe163);
        MAP.put("heart", 0xe25b);
        MAP.put("fillheart", 0xe87d);
        MAP.put("info", 0xe88e);
        MAP.put("wifi", 0xe63e);
        MAP.put("storage", 0xe2c7);
        MAP.put("account", 0xe853);
        MAP.put("lock", 0xe899);
        MAP.put("qrcode", 0xe00a);
        MAP.put("shield", 0xe32a);
        MAP.put("logout", 0xe9ba);
        MAP.put("bottom", 0xe1a5);
        MAP.put("font", 0xe1a1);
        MAP.put("check", 0xe86b);
        MAP.put("megaphone", 0xe0e2);
        MAP.put("block", 0xe567);
        MAP.put("download", 0xe2c4);
        MAP.put("wave", 0xe188);
        MAP.put("send", 0xe163);
        MAP.put("comment", 0xe0b9);
        MAP.put("plus", 0xe145);
        MAP.put("settings", 0xe8b8);
        MAP.put("next", 0xe5cc);
        MAP.put("prev", 0xe5cb);
        MAP.put("update", 0xe5d5);
    }

    private MIcon() {}

    public static Typeface typeface(Context c) {
        if (TYPEFACE == null) {
            try { TYPEFACE = Typeface.createFromAsset(c.getAssets(), "MaterialIcons.otf"); }
            catch (Exception e) { TYPEFACE = Typeface.DEFAULT; }
        }
        return TYPEFACE;
    }

    public static String glyph(String name) {
        Integer code = MAP.get(name);
        if (code == null) code = MAP.get("info");
        return new String(Character.toChars(code));
    }

    public static TextView make(Context c, String name, float sizeSp, int color) {
        TextView t = new TextView(c);
        t.setText(glyph(name));
        t.setTypeface(typeface(c));
        t.setTextSize(sizeSp);
        t.setTextColor(color);
        t.setIncludeFontPadding(false);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    /** 图标 + 文字（例如 💬 12 → 图标 12） */
    public static TextView labeled(Context c, String name, String label, float sizeSp, int color) {
        TextView t = new TextView(c);
        String body = glyph(name);
        if (label != null && !label.isEmpty()) body = body + " " + label;
        t.setText(body);
        t.setTypeface(typeface(c));
        t.setTextSize(sizeSp);
        t.setTextColor(color);
        t.setIncludeFontPadding(false);
        t.setGravity(Gravity.CENTER_VERTICAL);
        return t;
    }

    public static LinearLayout row(Context c, String name, float iconSp, int color, TextView label) {
        LinearLayout r = new LinearLayout(c);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.addView(make(c, name, iconSp, color));
        if (label != null) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.leftMargin = Ui.dp(c, 6);
            r.addView(label, lp);
        }
        return r;
    }

    public static int white() { return Color.WHITE; }
}