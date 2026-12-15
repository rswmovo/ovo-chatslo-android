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
        MAP.put("bubble.left.and.bubble.right.fill", 0x0e0bf);
        MAP.put("bubble.left", 0x0e0cb);
        MAP.put("bubble.left.fill", 0x0e0ca);
        MAP.put("play.rectangle.fill", 0x0e038);
        MAP.put("play.fill", 0x0e037);
        MAP.put("play.circle.fill", 0x0e038);
        MAP.put("pause.fill", 0x0e034);
        MAP.put("magnifyingglass", 0x0e8b6);
        MAP.put("bell.fill", 0x0e7f4);
        MAP.put("bell", 0x0e7f5);
        MAP.put("person.crop.circle.fill", 0x0e7fd);
        MAP.put("person.crop.circle", 0x0e853);
        MAP.put("person.fill", 0x0e7fd);
        MAP.put("person.badge.plus", 0x0e7fe);
        MAP.put("person.3.fill", 0x0e7ef);
        MAP.put("person.2.fill", 0x0e7ef);
        MAP.put("keyboard.chevron.compact.down", 0x0e313);
        MAP.put("face.smiling.fill", 0x0e813);
        MAP.put("face.smiling", 0x0e87c);
        MAP.put("photo.fill", 0x0e410);
        MAP.put("photo", 0x0e410);
        MAP.put("camera.fill", 0x0e412);
        MAP.put("video.fill", 0x0e04b);
        MAP.put("mic.fill", 0x0e029);
        MAP.put("ellipsis", 0x0e5d3);
        MAP.put("chevron.left", 0x0e5cb);
        MAP.put("chevron.right", 0x0e5cc);
        MAP.put("chevron.down", 0x0e5cf);
        MAP.put("xmark", 0x0e5cd);
        MAP.put("plus", 0x0e145);
        MAP.put("square.and.arrow.up", 0x0e6b8);
        MAP.put("square.and.arrow.down", 0x0f090);
        MAP.put("square.and.pencil", 0x0e150);
        MAP.put("square.grid.2x2.fill", 0x0e9b0);
        MAP.put("bitcoinsign.circle", 0x0ebc5);
        MAP.put("bitcoinsign", 0x0ebc5);
        MAP.put("heart", 0x0e07f);
        MAP.put("heart.fill", 0x0e87d);
        MAP.put("info.circle", 0x0e88e);
        MAP.put("wifi", 0x0e63e);
        MAP.put("internaldrive", 0x0e1db);
        MAP.put("lock.rotation", 0x0e1c0);
        MAP.put("lock.fill", 0x0e897);
        MAP.put("qrcode", 0x0ef6b);
        MAP.put("qrcode.viewfinder", 0x0f206);
        MAP.put("shield.lefthalf.fill", 0x0e32a);
        MAP.put("checkmark.shield.fill", 0x0e8e8);
        MAP.put("checkmark.seal", 0x0ef76);
        MAP.put("checkmark", 0x0e5ca);
        MAP.put("rectangle.portrait.and.arrow.right", 0x0e9ba);
        MAP.put("rectangle.bottomthird.inset.filled", 0x0e1a5);
        MAP.put("textformat.size", 0x0e245);
        MAP.put("megaphone", 0x0ef49);
        MAP.put("hand.raised", 0x0e925);
        MAP.put("waveform", 0x0e1b8);
        MAP.put("phone.fill", 0x0e0b0);
        MAP.put("paid", 0x0f041);
        MAP.put("coins", 0x0f041);
        MAP.put("calendar", 0x0e935);
        MAP.put("calendar.badge.checkmark", 0x0e614);
        MAP.put("text.bubble.fill", 0x0e0b9);
        MAP.put("text.bubble", 0x0e0b9);
        MAP.put("arrow.up.left.and.arrow.down.right", 0x0e5d0);
        MAP.put("arrow.clockwise", 0x0e5d5);
        MAP.put("arrow.backward", 0x0e5c4);
        MAP.put("trash.fill", 0x0e872);
        MAP.put("delete", 0x0e872);
        MAP.put("star.fill", 0x0e838);
        MAP.put("star", 0x0e83a);
        MAP.put("bookmark.fill", 0x0e866);
        MAP.put("bookmark", 0x0e867);
        MAP.put("tag.fill", 0x0e892);
        MAP.put("tag", 0x0e54e);
        MAP.put("reply", 0x0e15e);
        MAP.put("nosign", 0x0e14b);
        MAP.put("flag.fill", 0x0e153);
        MAP.put("exclamationmark.bubble.fill", 0x0e160);
        MAP.put("plus.circle.fill", 0x0e147);
        MAP.put("checkmark.circle.fill", 0x0e86c);
        MAP.put("arrow.forward", 0x0e5c8);
        MAP.put("eye.fill", 0x0e8f4);
        MAP.put("envelope.fill", 0x0e158);
        MAP.put("bubble.right.fill", 0x0e0b7);
        MAP.put("photo.on.rectangle", 0x0e3f4);
        MAP.put("film.fill", 0x0e02c);
        MAP.put("translate", 0x0e8e2);
        MAP.put("moon.fill", 0x0e51c);
        MAP.put("paintpalette.fill", 0x0e40a);
        MAP.put("globe", 0x0e894);
        MAP.put("questionmark.circle", 0x0e887);
        MAP.put("arrow.right.square", 0x0ea77);
        MAP.put("headphones", 0x0f01f);
        MAP.put("speaker.wave.2.fill", 0x0e050);
        MAP.put("video.slash.fill", 0x0e04c);
        MAP.put("paperclip", 0x0e226);
        MAP.put("face.smiling.inverse", 0x0ea22);
        MAP.put("pin.fill", 0x0f10d);
        MAP.put("line.3.horizontal.decrease", 0x0e152);
        MAP.put("arrow.up.arrow.down", 0x0e164);
        MAP.put("slider.horizontal.3", 0x0e429);
        MAP.put("chevron.up", 0x0e316);
        MAP.put("sparkles", 0x0e65f);
        MAP.put("house.fill", 0x0e88a);
        MAP.put("safari", 0x0e87a);
        MAP.put("trash", 0x0e872);
        MAP.put("minus.circle", 0x0e15d);
        MAP.put("checkmark.rectangle", 0x0e86c);
        MAP.put("wrench.fill", 0x0e8b8);
        MAP.put("bolt.fill", 0x0ea0b);
        MAP.put("party.popper.fill", 0x0ea65);
        MAP.put("hand.thumbsup.fill", 0x0e8dc);
        MAP.put("folder", 0x0e2c7);
        MAP.put("externaldrive", 0x0e1db);
        MAP.put("send", MAP.get("square.and.arrow.up"));
        MAP.put("chat", MAP.get("bubble.left.and.bubble.right.fill"));
        MAP.put("play", MAP.get("play.rectangle.fill"));
        MAP.put("forum", MAP.get("bubble.left.fill"));
        MAP.put("person", MAP.get("person.crop.circle.fill"));
        MAP.put("search", MAP.get("magnifyingglass"));
        MAP.put("bell", MAP.get("bell.fill"));
        MAP.put("emoji", MAP.get("face.smiling.fill"));
        MAP.put("photo", MAP.get("photo.fill"));
        MAP.put("video", MAP.get("video.fill"));
        MAP.put("mic", MAP.get("mic.fill"));
        MAP.put("more", MAP.get("ellipsis"));
        MAP.put("back", MAP.get("chevron.left"));
        MAP.put("close", MAP.get("xmark"));
        MAP.put("share", MAP.get("square.and.arrow.up"));
        MAP.put("heart", MAP.get("heart"));
        MAP.put("fillheart", MAP.get("heart.fill"));
        MAP.put("info", MAP.get("info.circle"));
        MAP.put("doc", 0x0e24d);          // Material insert_drive_file
        MAP.put("doc.fill", 0x0e24d);
        MAP.put("person.crop.rectangle", 0x0e851);
        MAP.put("storage", MAP.get("internaldrive"));
        MAP.put("account", MAP.get("person.crop.circle"));
        MAP.put("lock", MAP.get("lock.rotation"));
        MAP.put("qrcode", MAP.get("qrcode"));
        MAP.put("shield", MAP.get("shield.lefthalf.fill"));
        MAP.put("logout", MAP.get("rectangle.portrait.and.arrow.right"));
        MAP.put("bottom", MAP.get("rectangle.bottomthird.inset.filled"));
        MAP.put("font", MAP.get("textformat.size"));
        MAP.put("check", MAP.get("checkmark.seal"));
        MAP.put("megaphone", MAP.get("megaphone"));
        MAP.put("block", MAP.get("hand.raised"));
        MAP.put("download", MAP.get("square.and.arrow.down"));
        MAP.put("wave", MAP.get("waveform"));
        MAP.put("send", MAP.get("send"));
        MAP.put("comment", MAP.get("text.bubble.fill"));
        MAP.put("plus", MAP.get("plus"));
        MAP.put("settings", MAP.get("wrench.fill"));
        MAP.put("next", MAP.get("chevron.right"));
        MAP.put("prev", MAP.get("chevron.left"));
        MAP.put("update", MAP.get("arrow.clockwise"));
        MAP.put("add", MAP.get("plus"));
        MAP.put("edit", MAP.get("square.and.pencil"));
        MAP.put("grid", MAP.get("square.grid.2x2.fill"));
        MAP.put("pause", MAP.get("pause.fill"));
        MAP.put("call", MAP.get("phone.fill"));
        MAP.put("group", MAP.get("person.3.fill"));
        MAP.put("addperson", MAP.get("person.badge.plus"));
        MAP.put("delete", MAP.get("trash.fill"));
        MAP.put("reply", MAP.get("reply"));
        MAP.put("star", MAP.get("star.fill"));
        MAP.put("tag", MAP.get("tag.fill"));
        MAP.put("calendar", MAP.get("calendar"));
        MAP.put("today", MAP.get("calendar"));
        MAP.put("fullscreen", MAP.get("arrow.up.left.and.arrow.down.right"));
        MAP.put("like", MAP.get("heart"));
        MAP.put("unlike", MAP.get("heart.fill"));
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

    public static android.view.View view(final Context c, final String name, final float sizeDp, final int color, final Runnable onClick) {
        android.view.View v = new android.view.View(c) {
            private final TextView t;
            private final TextView inner;
            {
                t = make(c, name, sizeDp, color);
                inner = t;
            }
            @Override protected void onDraw(android.graphics.Canvas canvas) {
                super.onDraw(canvas);
                int save = canvas.save();
                float s = Math.min(getWidth(), getHeight());
                inner.measure(android.view.View.MeasureSpec.makeMeasureSpec((int) s, android.view.View.MeasureSpec.AT_MOST),
                        android.view.View.MeasureSpec.makeMeasureSpec((int) s, android.view.View.MeasureSpec.AT_MOST));
                canvas.translate((getWidth() - inner.getMeasuredWidth()) / 2f, (getHeight() - inner.getMeasuredHeight()) / 2f);
                inner.layout(0, 0, inner.getMeasuredWidth(), inner.getMeasuredHeight());
                inner.draw(canvas);
                canvas.restoreToCount(save);
            }
        };
        if (onClick != null) v.setOnClickListener(x -> onClick.run());
        return v;
    }

    public static int white() { return Color.WHITE; }
}