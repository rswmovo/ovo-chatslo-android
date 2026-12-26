package com.ovo.chats;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import java.util.ArrayList;
import java.util.List;

/** 复刻 iOS 版 LGBar：悬浮胶囊 + 指示器 + 图标文字 */
public class TabBarView extends View {

    public interface OnSelect { void onSelect(int index); }

    private final String[] titles = {"好友", "通讯录", "我的"};
    private final String[] ICONS = {
            MIcon.glyph("bubble.left.and.bubble.right.fill"),
            MIcon.glyph("person.2.fill"),
            MIcon.glyph("person.crop.circle.fill")
    };
    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint indPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint iconPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rect = new RectF();
    private final List<Float> animPos = new ArrayList<>();
    private int selected = 0;
    private final int[] badges = {0, 0, 0};
    private final Paint badgePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint badgeText = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float indicatorX;
    private OnSelect listener;
    private android.graphics.Bitmap[] iconBitmaps;
    private final android.graphics.Paint iconBmpPaint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG | android.graphics.Paint.FILTER_BITMAP_FLAG);
    private static final String[] ICON_FILES = {"ic_friend.png", "ic_group.png", "ic_me.png"};

    public TabBarView(Context c) {
        super(c);
        applyPalette();
        setLayerType(LAYER_TYPE_SOFTWARE, null);
        indPaint.setColor(Ui.BUBBLE_ME);
        iconPaint.setStyle(Paint.Style.FILL);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTypeface(android.graphics.Typeface.create("sans-serif-medium", 0));
        indicatorX = 0;
    }

    /** 浅色主题下阴影要收敛，否则胶囊外会有一圈黑边 */
    public void applyPalette() {
        if (Kawaii.ON) {
            bgPaint.setColor(0xF2FFFFFF);
            bgPaint.setShadowLayer(dp(14), 0, dp(5), 0x2EB59090);
            indPaint.setColor(0x59FFD9E4);
            invalidate();
            return;
        }
        bgPaint.setColor(Ui.SOFT);
        boolean dark = Ui.DARK;
        int shadow = dark ? 0x66000000 : 0x1F2A2140;
        bgPaint.setShadowLayer(dp(dark ? 14 : 10), 0, dp(dark ? 6 : 4), shadow);
        indPaint.setColor(Ui.BUBBLE_ME);
        invalidate();
    }

    public void setBadge(int index, int count) {
        if (index < 0 || index >= badges.length) return;
        if (badges[index] == count) return;
        badges[index] = count;
        invalidate();
    }

    /** 用户提供的图标库（assets/icons），黑色线性图标，用 ColorFilter 上色 */
    private android.graphics.Bitmap[] icons() {
        if (iconBitmaps == null) {
            iconBitmaps = new android.graphics.Bitmap[ICON_FILES.length];
            for (int i = 0; i < ICON_FILES.length && i < ICON_FILES.length; i++) {
                try {
                    java.io.InputStream in = getContext().getAssets().open("icons/" + ICON_FILES[i]);
                    iconBitmaps[i] = android.graphics.BitmapFactory.decodeStream(in);
                    if (in != null) in.close();
                } catch (Exception e) {
                    iconBitmaps[i] = null;
                }
            }
        }
        return iconBitmaps;
    }

    private void drawBadges(Canvas canvas, float slot, float top) {
        for (int i = 0; i < badges.length; i++) {
            int n = badges[i];
            if (n <= 0) continue;
            String text = n > 99 ? "99+" : String.valueOf(n);
            float cx = slot * i + slot / 2f + dp(12);
            float cy = top + dp(3);
            badgePaint.setColor(0xFFF0303D);
            badgeText.setTextAlign(Paint.Align.CENTER);
            badgeText.setTypeface(android.graphics.Typeface.create("sans-serif-medium", 0));
            badgeText.setTextSize(dp(9));
            badgeText.setColor(Color.WHITE);
            float halfW = dp(text.length() > 1 ? 9.5f : 7.5f);
            rect.set(cx - halfW, cy - dp(7), cx + halfW, cy + dp(7));
            canvas.drawRoundRect(rect, dp(7), dp(7), badgePaint);
            canvas.drawText(text, cx, cy + dp(3.4f), badgeText);
        }
    }

    public void setOnSelect(OnSelect l) { listener = l; }
    public int getSelected() { return selected; }

    public void setSelected(int index, boolean animated) {
        if (index < 0 || index >= titles.length) return;
        selected = index;
        float slot = getWidth() / (float) titles.length;
        float target = slot * index + dp(8);
        if (animated) {
            animate().setDuration(1).start();
            startIndicatorAnim(target);
        } else {
            indicatorX = target;
        }
        invalidate();
    }

    private void startIndicatorAnim(final float target) {
        final float from = indicatorX;
        final long start = System.currentTimeMillis();
        post(new Runnable() {
            @Override public void run() {
                float t = Math.min(1f, (System.currentTimeMillis() - start) / 340f);
                float e = new DecelerateInterpolator().getInterpolation(t);
                indicatorX = from + (target - from) * e;
                invalidate();
                if (t < 1f) post(this);
            }
        });
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        float slot = w / (float) titles.length;
        indicatorX = slot * selected + dp(8);
    }

    private int dp(float v) { return Ui.dp(getContext(), v); }

    @Override protected void onDraw(Canvas canvas) {
        float w = getWidth(), h = getHeight();
        float r = dp(28);
        rect.set(dp(2), dp(2), w - dp(2), h - dp(2));
        canvas.drawRoundRect(rect, r, r, bgPaint);

        float slot = w / (float) titles.length;
        rect.set(indicatorX, dp(7), indicatorX + slot - dp(16), h - dp(7));
        canvas.drawRoundRect(rect, dp(18), dp(18), indPaint);

        android.graphics.Typeface iconType = MIcon.typeface(getContext());
        iconPaint.setTypeface(iconType);
        iconPaint.setTextAlign(Paint.Align.CENTER);
        float iconSize = dp(23);
        iconPaint.setTextSize(iconSize);
        float labelSize = dp(10.5f);
        textPaint.setTextSize(labelSize);

        float labelH = labelSize * 1.15f;
        float gap = dp(2);
        float blockH = iconSize + gap + labelH;
        float top = (h - blockH) / 2f + dp(3);
        float iconBaseline = top + iconSize * 0.78f;
        float labelBaseline = top + iconSize + gap + labelH * 0.78f;

        if (Kawaii.ON) {
            android.graphics.Paint bp = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG | android.graphics.Paint.FILTER_BITMAP_FLAG);
            float baseSide = dp(27);
            textPaint.setTextSize(labelSize);
            textPaint.setTextAlign(Paint.Align.CENTER);
            float labelY = labelBaseline + dp(2);
            for (int i = 0; i < titles.length; i++) {
                boolean on = i == selected;
                float cx = slot * i + slot / 2f;
                android.graphics.Bitmap bm = Kawaii.icon(getContext(), i);
                float side = on ? baseSide * 1.12f : baseSide * 0.94f;
                if (bm != null) {
                    float centerY = top + iconSize * 0.5f;
                    rect.set(cx - side / 2f, centerY - side / 2f, cx + side / 2f, centerY + side / 2f);
                    canvas.drawBitmap(bm, null, rect, bp);
                }
                textPaint.setTypeface(android.graphics.Typeface.create(Kawaii.typeface(getContext()), on ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL));
                textPaint.setColor(on ? Kawaii.INK : Kawaii.MUTED);
                canvas.drawText(titles[i], cx, labelY, textPaint);
            }
            drawBadges(canvas, slot, top);
            return;
        }

        for (int i = 0; i < titles.length; i++) {
            boolean on = i == selected;
            int tint = on ? Ui.GREEN : Ui.MUTED;
            float cx = slot * i + slot / 2f;
            android.graphics.Bitmap bm = icons()[i];
            if (bm != null) {
                android.graphics.PorterDuffColorFilter cf = new android.graphics.PorterDuffColorFilter(tint, android.graphics.PorterDuff.Mode.SRC_IN);
                iconBmpPaint.setColorFilter(cf);
                float side = dp(23);
                float cy = iconBaseline - iconSize * 0.30f;
                rect.set(cx - side / 2f, cy - side / 2f, cx + side / 2f, cy + side / 2f);
                canvas.drawBitmap(bm, null, rect, iconBmpPaint);
            } else {
                iconPaint.setColor(tint);
                canvas.drawText(ICONS[i], cx, iconBaseline, iconPaint);
            }
            textPaint.setColor(tint);
            textPaint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText(titles[i], cx, labelBaseline, textPaint);
        }
        drawBadges(canvas, slot, top);
    }

    public int indexAt(float x) {
        float slot = getWidth() / (float) titles.length;
        int i = (int) (x / slot);
        return Math.max(0, Math.min(titles.length - 1, i));
    }
}