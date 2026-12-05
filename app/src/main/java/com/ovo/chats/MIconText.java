package com.ovo.chats;

import android.content.Context;
import android.graphics.Typeface;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.style.TypefaceSpan;
import android.widget.TextView;

/** 点赞按钮：iOS 的 heart / heart.fill 字形 + 数字（数字用普通字体） */
public final class MIconText {
    private MIconText() {}

    private static CharSequence build(Context c, boolean liked, int count) {
        String glyph = MIcon.glyph(liked ? "heart.fill" : "heart");
        String tail = count > 0 ? " " + count : "";
        SpannableString s = new SpannableString(glyph + tail);
        if (!tail.isEmpty()) {
            s.setSpan(new TypefaceSpan(MIcon.typeface(c)), 0, glyph.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
            s.setSpan(new TypefaceSpan("sans-serif"), glyph.length(), s.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return s;
    }

    public static CharSequence text(Context c, boolean liked, int count) { return build(c, liked, count); }

    public static String likeText(boolean liked, int count) {
        return MIcon.glyph(liked ? "heart.fill" : "heart") + (count > 0 ? " " + count : "");
    }

    public static TextView like(Context c, boolean liked, int count) {
        TextView t = new TextView(c);
        t.setText(build(c, liked, count));
        t.setTextSize(12);
        t.setTextColor(liked ? 0xFFF0303D : Ui.MUTED);
        t.setIncludeFontPadding(false);
        return t;
    }
}