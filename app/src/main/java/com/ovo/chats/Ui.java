package com.ovo.chats;

import android.content.Context;
import android.content.SharedPreferences;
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
    public static int CREAM = 0xFFF9F6FE;
    public static int GREEN = 0xFF6D4CC8;
    public static int GREEN_DARK = 0xFF5B3EAF;
    public static int INK = 0xFF1B1729;
    public static int MUTED = 0xFF605A72;
    public static int LINE = 0xFFE7E0F2;
    public static int WHITE = 0xFFFFFFFF;
    public static int SOFT = 0xFFF1EEF9;
    /* 气泡配色：取自参考实现的主色容器 / 高层面，不跟强调色走 */
    public static int BUBBLE_ME = 0xFF81A0EB;
    public static int BUBBLE_OTHER = 0xFFDBDFE9;
    public static int BUBBLE_INK_ME = 0xFF091533;
    public static int BUBBLE_INK_OTHER = 0xFF1C1C1F;
    public static int DANGER = 0xFFE24C4C;
    public static boolean DARK = false;

    /** 主题 + 强调色：由 App 启动时按偏好写入，切换后立即生效 */
    public static void applyPalette(int theme, int accent) {
        if (Kawaii.ON) {
            DARK = false;
            CREAM = Kawaii.BG;
            INK = Kawaii.INK;
            MUTED = Kawaii.MUTED;
            LINE = Kawaii.LINE;
            WHITE = 0xFFFFFFFF;
            SOFT = Kawaii.CARD;
            GREEN = Kawaii.PINK;
            GREEN_DARK = Kawaii.PINK_DEEP;
            BUBBLE_ME = Kawaii.BUBBLE_ME;
            BUBBLE_OTHER = Kawaii.BUBBLE_OTHER;
            BUBBLE_INK_ME = Kawaii.INK;
            BUBBLE_INK_OTHER = Kawaii.INK;
            return;
        }
        boolean dark = theme == 2;
        if (theme == 0) {
            int mode = android.content.res.Resources.getSystem().getConfiguration().uiMode
                    & android.content.res.Configuration.UI_MODE_NIGHT_MASK;
            dark = mode == android.content.res.Configuration.UI_MODE_NIGHT_YES;
        }
        DARK = dark;
        CREAM = dark ? 0xFF121016 : 0xFFF9F6FE;
        INK = dark ? 0xFFF2EFF7 : 0xFF1B1729;
        MUTED = dark ? 0xFFA9A2B8 : 0xFF605A72;
        LINE = dark ? 0xFF2C2733 : 0xFFE7E0F2;
        WHITE = dark ? 0xFF1B1720 : 0xFFFFFFFF;
        SOFT = dark ? 0xFF232029 : 0xFFF1EEF9;
        GREEN = accent;
        GREEN_DARK = shade(accent, dark ? 1.25f : 0.82f);
        BUBBLE_ME = dark ? 0xFF394257 : 0xFF81A0EB;
        BUBBLE_OTHER = dark ? 0xFF252628 : 0xFFDBDFE9;
        BUBBLE_INK_ME = dark ? 0xFF8BA8F0 : 0xFF091533;
        BUBBLE_INK_OTHER = dark ? 0xFFE6E9F0 : 0xFF1C1C1F;
    }

    private static int mix(int a, int b, float wa) {
        float wb = 1f - wa;
        int r = Math.round(((a >> 16) & 0xFF) * wa + ((b >> 16) & 0xFF) * wb);
        int g = Math.round(((a >> 8) & 0xFF) * wa + ((b >> 8) & 0xFF) * wb);
        int bl = Math.round((a & 0xFF) * wa + (b & 0xFF) * wb);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    private static int shade(int color, float k) {
        int r = Math.min(255, Math.round(((color >> 16) & 0xFF) * k));
        int g = Math.min(255, Math.round(((color >> 8) & 0xFF) * k));
        int b = Math.min(255, Math.round((color & 0xFF) * k));
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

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
        if (Kawaii.ON && radius > 0) {
            Context c = App.get();
            if (c != null) d.setStroke(dp(c, 2), 0xFFFFFFFF);
        }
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

    /** M3 FAB：纯色 primary、圆角 16dp、56dp 见方 */
    public static RippleDrawable m3Fab(int color, float radius) {
        GradientDrawable bg = shape(color, radius);
        return new RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), bg, null);
    }

    public static RippleDrawable ripple(int color, float radius) {
        GradientDrawable bg = shape(color, radius);
        return new RippleDrawable(ColorStateList.valueOf(0x22000000), bg, null);
    }

    /** 字体大小档位：0 小 / 1 标准 / 2 大 / 3 特大 */
    public static float fontScale(Context c) {
        int level = 1;
        try {
            SharedPreferences sp = c.getApplicationContext().getSharedPreferences("ovo_font", Context.MODE_PRIVATE);
            level = sp.contains("level") ? sp.getInt("level", 1) : App.prefs().getInt("ovo_font_level", 1);
        } catch (Throwable ignored) {}
        switch (level) {
            case 0: return 0.9f;
            case 2: return 1.15f;
            case 3: return 1.3f;
            default: return 1f;
        }
    }

    /** 皮肤开启时全局走圆体 */
    public static Typeface face(boolean bold) {
        if (Kawaii.ON) {
            Context c = App.get();
            Typeface base = c == null ? Typeface.DEFAULT : Kawaii.typeface(c);
            return Typeface.create(base, bold ? Typeface.BOLD : Typeface.NORMAL);
        }
        return Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL);
    }

    public static TextView text(Context c, String s, float size, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(Math.max(9f, size * fontScale(c)));
        t.setTextColor(color);
        t.setTypeface(face(bold));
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
        b.setTypeface(face(true));
        b.setGravity(Gravity.CENTER);
        b.setMinHeight(0);
        b.setMinimumHeight(0);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setPadding(dp(c, 18), 0, dp(c, 18), 0);
        if (filled) {
            if (Kawaii.ON) {
                /* 吉伊卡哇版：主按钮做成贴纸片，浅粉底 + 白描边 */
                b.setTextColor(Kawaii.INK);
                b.setBackground(ripple(Kawaii.PINK_SOFT, dp(c, 24)));
                b.setPadding(dp(c, 18), 0, dp(c, 18), 0);
                if (b.getBackground() instanceof RippleDrawable) {
                    b.setBackground(stickerButton(c));
                }
                return b;
            }
            b.setTextColor(Color.WHITE);
            b.setBackground(ripple(GREEN, dp(c, 24)));
        } else {
            b.setTextColor(GREEN_DARK);
            b.setBackground(ripple(SOFT, dp(c, 24)));
        }
        return b;
    }

    /** 贴纸按钮底：浅粉圆角 + 白色描边 */
    public static GradientDrawable stickerButton(Context c) {
        GradientDrawable d = new GradientDrawable();
        d.setCornerRadius(dp(c, 22));
        d.setColor(Kawaii.PINK_SOFT);
        d.setStroke(dp(c, 2), 0xFFFFFFFF);
        return d;
    }

    public static EditText field(Context c, String hint) {
        EditText e = new EditText(c);
        e.setHint(hint);
        e.setHintTextColor(0xFFA2AAA4);
        e.setTextColor(INK);
        e.setTextSize(15);
        e.setTypeface(face(false));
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

    /** 正文里的 #标签 变蓝：静态文本用这个 */
    public static CharSequence tagText(String src) {
        String raw = src == null ? "" : src;
        android.text.SpannableString sp = new android.text.SpannableString(raw);
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("#[^\\s#]+").matcher(raw);
        while (m.find()) {
            sp.setSpan(new android.text.style.ForegroundColorSpan(0xFF4F7CF7), m.start(), m.end(),
                    android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            sp.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), m.start(), m.end(),
                    android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return sp;
    }

    /** 输入时实时把 #标签 标蓝，不打断光标 */
    public static void liveTags(final android.widget.EditText e) {
        e.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {}
            public void afterTextChanged(android.text.Editable s) {
                if (s == null) return;
                for (TagSpan old : s.getSpans(0, s.length(), TagSpan.class)) { s.removeSpan(old); }
                java.util.regex.Matcher m = java.util.regex.Pattern.compile("#[^\\s#]+").matcher(s.toString());
                while (m.find()) { s.setSpan(new TagSpan(), m.start(), m.end(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE); }
            }
        });
    }

    static class TagSpan extends android.text.style.ForegroundColorSpan {
        TagSpan() { super(0xFF4F7CF7); }
    }
}
