package com.ovo.chats;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;
import android.view.animation.LinearInterpolator;

/** 翻页时钟的一位数字：白卡上下对开，换数字时上半翻下去、下半展开新值 */
public class FlipDigit extends View {

    private final Paint cardPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF card = new RectF();
    private String text = "--";
    private String previous = "--";
    private float progress = 0f;
    private ValueAnimator anim;

    public FlipDigit(Context c) {
        super(c);
        cardPaint.setColor(0xFFFFFFFF);
        linePaint.setColor(0x1A000000);
        textPaint.setColor(0xFF111111);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        textPaint.setTextSize(Ui.dp(c, 34));
    }

    public void setText(String value) {
        if (value == null) { return; }
        if (value.equals(text)) { return; }
        previous = text;
        text = value;
        if (anim != null) { anim.cancel(); }
        anim = ValueAnimator.ofFloat(0f, 1f);
        anim.setDuration(320);
        anim.setInterpolator(new LinearInterpolator());
        anim.addUpdateListener(a -> {
            progress = (float) a.getAnimatedValue();
            invalidate();
        });
        anim.start();
    }

    public String getText() { return text; }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        setMeasuredDimension(resolve(widthSpec, (int) Ui.dp(getContext(), 64)),
                resolve(heightSpec, (int) Ui.dp(getContext(), 78)));
    }

    private int resolve(int spec, int fallback) {
        int size = MeasureSpec.getSize(spec);
        return size > 0 ? size : fallback;
    }

    @Override protected void onDraw(Canvas canvas) {
        float w = getWidth(), h = getHeight();
        float mid = h / 2f;
        float r = Ui.dp(getContext(), 14);

        card.set(0, 0, w, h);
        canvas.drawRoundRect(card, r, r, cardPaint);

        boolean turning = progress > 0f && progress < 1f;
        boolean firstHalf = turning && progress < 0.5f;
        String topText = turning ? (firstHalf ? previous : text) : text;
        String bottomText = turning ? (firstHalf ? previous : text) : text;

        /* 上半 */
        canvas.save();
        canvas.clipRect(0, 0, w, mid);
        if (firstHalf) {
            /* 旧数字的上半页向下翻折 */
            canvas.scale(1f, 1f - progress * 2f, 0, mid);
        }
        drawNumber(canvas, topText, w, mid);
        canvas.restore();

        /* 下半 */
        canvas.save();
        canvas.clipRect(0, mid, w, h);
        if (turning && !firstHalf) {
            /* 新数字的下半页从折缝展开 */
            canvas.scale(1f, (progress - 0.5f) * 2f, 0, mid);
        }
        drawNumber(canvas, bottomText, w, mid);
        canvas.restore();

        /* 折缝 */
        canvas.drawRect(0, mid - Ui.dp(getContext(), 0.5f), w, mid + Ui.dp(getContext(), 0.5f), linePaint);
    }

    /** 数字按整张卡片居中画，上下两半各裁一半 */
    private void drawNumber(Canvas canvas, String value, float w, float mid) {
        Paint.FontMetrics fm = textPaint.getFontMetrics();
        float baseline = mid - (fm.ascent + fm.descent) / 2f;
        canvas.drawText(value == null ? "" : value, w / 2f, baseline, textPaint);
    }

    @Override protected void onDetachedFromWindow() {
        if (anim != null) { anim.cancel(); anim = null; }
        super.onDetachedFromWindow();
    }
}
