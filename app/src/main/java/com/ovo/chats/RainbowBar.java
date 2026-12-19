package com.ovo.chats;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;
import android.view.animation.LinearInterpolator;

/**
 * 炫彩进度条：彩虹渐变 + 光带流转，走移动数据下更新时用它。
 */
public class RainbowBar extends View {

    private static final int[] COLORS = {
            0xFFFF5F6D, 0xFFFFC371, 0xFFFFF07A, 0xFF6BE8A5,
            0xFF4FC3F7, 0xFF9B7BFF, 0xFFFF5F6D
    };

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final RectF clip = new RectF();
    private final Matrix matrix = new Matrix();

    private float target = 0f;
    private float shown = 0f;
    private float phase = 0f;
    private LinearGradient gradient;
    private ValueAnimator ticker;

    public RainbowBar(Context ctx) {
        super(ctx);
        trackPaint.setColor(0x1A000000);
        fillPaint.setStyle(Paint.Style.FILL);
        glowPaint.setStyle(Paint.Style.FILL);
        setLayerType(LAYER_TYPE_SOFTWARE, null);
    }

    public void setProgress(float percent01) {
        target = Math.max(0f, Math.min(1f, percent01));
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        float radius = h / 2f;
        rect.set(0, 0, w, h);
        clip.set(0, 0, w, h);
        gradient = new LinearGradient(0, 0, Math.max(1, w), 0, COLORS, null, Shader.TileMode.CLAMP);
        fillPaint.setShader(gradient);
        if (w > 0) { startTicker(); }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        startTicker();
    }

    @Override
    protected void onDetachedFromWindow() {
        stopTicker();
        super.onDetachedFromWindow();
    }

    private void startTicker() {
        if (ticker != null) return;
        ticker = ValueAnimator.ofFloat(0f, 1f);
        ticker.setDuration(1600);
        ticker.setRepeatCount(ValueAnimator.INFINITE);
        ticker.setInterpolator(new LinearInterpolator());
        ticker.addUpdateListener(a -> {
            phase = (float) a.getAnimatedValue();
            /* 进度平滑追上目标值 */
            float gap = target - shown;
            if (Math.abs(gap) > 0.001f) shown += gap * 0.18f; else shown = target;
            invalidate();
        });
        ticker.start();
    }

    private void stopTicker() {
        if (ticker != null) { ticker.cancel(); ticker = null; }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float h = getHeight();
        float w = getWidth();
        if (w <= 0 || h <= 0) return;
        float radius = h / 2f;

        /* 轨道 */
        rect.set(0, 0, w, h);
        canvas.drawRoundRect(rect, radius, radius, trackPaint);

        if (shown <= 0.001f) return;

        float fillW = Math.max(h, w * shown);
        canvas.save();
        clip.set(0, 0, fillW, h);
        canvas.clipRect(clip);

        /* 渐变整体平移，形成彩虹流动 */
        if (gradient != null) {
            float shift = (phase * 2f - 1f) * w * 0.6f;
            matrix.setTranslate(shift, 0);
            gradient.setLocalMatrix(matrix);
        }
        rect.set(0, 0, w, h);
        canvas.drawRoundRect(rect, radius, radius, fillPaint);

        /* 前沿光点 */
        glowPaint.setColor(0x66FFFFFF);
        canvas.drawCircle(fillW - h / 2f, h / 2f, h * 0.85f, glowPaint);
        glowPaint.setColor(0xFFFFFFFF);
        canvas.drawCircle(fillW - h / 2f, h / 2f, h * 0.32f, glowPaint);

        /* 顶部高光 */
        glowPaint.setColor(0x33FFFFFF);
        RectF hl = new RectF(0, 0, fillW, h * 0.5f);
        canvas.drawRoundRect(hl, radius, radius, glowPaint);
        canvas.restore();

        if (shown < 1f || target < 1f) {
            postInvalidateOnAnimation();
        }
    }
}
