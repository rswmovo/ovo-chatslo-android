package com.ovo.chats;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import android.view.animation.LinearInterpolator;

/** 语音气泡里的波形，五根竖条；播放时是动的，不是静止图 */
public class VoiceWaveView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int color;
    private boolean playing = false;
    private ValueAnimator animator;
    private float phase = 0f;

    public VoiceWaveView(Context c, int color) {
        super(c);
        this.color = color;
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(dp(2.2f));
    }

    public void setWaveColor(int c) {
        color = c;
        invalidate();
    }

    public void setPlaying(boolean p) {
        if (playing == p) return;
        playing = p;
        if (p) startLoop(); else stopLoop();
        invalidate();
    }

    private void startLoop() {
        stopLoop();
        animator = ValueAnimator.ofFloat(0f, (float) Math.PI * 2f);
        animator.setDuration(900);
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(a -> {
            phase = (float) a.getAnimatedValue();
            invalidate();
        });
        animator.start();
    }

    private void stopLoop() {
        if (animator != null) {
            animator.cancel();
            animator = null;
        }
        phase = 0f;
    }

    @Override protected void onDetachedFromWindow() {
        stopLoop();
        super.onDetachedFromWindow();
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        paint.setColor(color);
        paint.setAlpha(playing ? 255 : 210);
        float[] base = {0.35f, 0.68f, 1f, 0.72f, 0.42f};
        float gap = getWidth() / (base.length + 1f);
        float mid = getHeight() / 2f;
        for (int i = 0; i < base.length; i++) {
            float h = base[i];
            if (playing) {
                double wave = 0.55 + 0.45 * Math.sin(phase + i * 1.1);
                h = (float) Math.max(0.22, Math.min(1.0, h * wave + 0.18));
            }
            float cx = gap * (i + 1);
            float px = (getHeight() - dp(2f)) * h;
            canvas.drawLine(cx, mid - px / 2f, cx, mid + px / 2f, paint);
        }
    }
}