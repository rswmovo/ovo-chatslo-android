package com.ovo.chats;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.ColorDrawable;
import android.content.res.ColorStateList;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

public final class Ui {
    public static final int CREAM = 0xFFF9F6FE;
    public static final int GREEN = 0xFF6D4CC8;
    public static final int GREEN_DARK = 0xFF5B3EAF;
    public static final int INK = 0xFF1B1729;
    public static final int MUTED = 0xFF605A72;
    public static final int LINE = 0xFFE7E0F2;
    public static final int WHITE = 0xFFFFFFFF;
    public static final int SOFT = 0xFFF1EEF9;
    public static final int BUBBLE_ME = 0xFFE7DEFF;
    public static final int DANGER = 0xFFE24C4C;

    private Ui() {}

    public static int dp(Context c, float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, c.getResources().getDisplayMetrics()));
    }

    public static int sp(Context c, float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, c.getResources().getDisplayMetrics()));
    }

    public static GradientDrawable shape(int color, float radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        return d;
    }

    public static GradientDrawable topShape(int color, float radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadii(new float[]{radius, radius, radius, radius, 0, 0, 0, 0});
        return d;
    }

    public static GradientDrawable stroke(int color, float radius, int strokeColor, int sw) {
        GradientDrawable d = shape(color, radius);
        d.setStroke(sw, strokeColor);
        return d;
    }

    public static RippleDrawable ripple(int color, float radius) {
        GradientDrawable bg = shape(color, radius);
        return new RippleDrawable(ColorStateList.valueOf(0x22000000), bg, null);
    }

    public static TextView text(Context c, String s, float size, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        t.setIncludeFontPadding(false);
        return t;
    }

    public static TextView label(Context c, String s, float size) {
        return text(c, s, size, INK, false);
    }

    public static TextView title(Context c, String s, float size) {
        return text(c, s, size, INK, true);
    }

    public static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    public static LinearLayout column(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    public static LinearLayout.LayoutParams lp(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    public static LinearLayout.LayoutParams lp(int w, int h, float weight) {
        return new LinearLayout.LayoutParams(w, h, weight);
    }

    public static Button button(Context c, String s, boolean filled) {
        Button b = new Button(c);
        b.setText(s);
        b.setAllCaps(false);
        b.setTextSize(15);
        b.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        b.setGravity(Gravity.CENTER);
        b.setMinHeight(0);
        b.setMinimumHeight(0);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setPadding(dp(c, 18), 0, dp(c, 18), 0);
        if (filled) {
            b.setTextColor(Color.WHITE);
            b.setBackground(ripple(GREEN, dp(c, 24)));
        } else {
            b.setTextColor(GREEN_DARK);
            b.setBackground(ripple(SOFT, dp(c, 24)));
        }
        return b;
    }

    public static EditText field(Context c, String hint) {
        EditText e = new EditText(c);
        e.setHint(hint);
        e.setHintTextColor(0xFFA2AAA4);
        e.setTextColor(INK);
        e.setTextSize(15);
        e.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        e.setBackground(shape(WHITE, dp(c, 16)));
        e.setPadding(dp(c, 16), 0, dp(c, 16), 0);
        e.setSingleLine(true);
        return e;
    }

    public static View divider(Context c) {
        View v = new View(c);
        v.setBackgroundColor(LINE);
        v.setLayoutParams(lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(c, 1)));
        return v;
    }

    public static void circle(ImageView v) {
        v.setClipToOutline(true);
        v.setBackground(shape(SOFT, 999));
        v.setOutlineProvider(new android.view.ViewOutlineProvider() {
            @Override public void getOutline(View view, android.graphics.Outline outline) {
                outline.setOval(0, 0, view.getWidth(), view.getHeight());
            }
        });
    }


    public static TextView pill(Context c, String s, int bg, int fg) {
        TextView t = text(c, s, 15, fg, true);
        t.setGravity(Gravity.CENTER);
        t.setBackground(ripple(bg, dp(c, 26)));
        return t;
    }

    public static View spacer(Context c, int h) {
        View v = new View(c);
        v.setLayoutParams(lp(1, dp(c, h)));
        return v;
    }

    public static View vline(Context c, int w, int h, int color, float radius) {
        View v = new View(c);
        v.setBackground(shape(color, dp(c, radius)));
        v.setLayoutParams(lp(dp(c, w), dp(c, h)));
        return v;
    }

    public static String ellipsize(String s, int n) {
        if (s == null) return "";
        return s.length() > n ? s.substring(0, n) + "…" : s;
    }
}
