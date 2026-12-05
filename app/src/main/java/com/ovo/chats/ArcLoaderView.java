package com.ovo.chats;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;
import android.view.animation.LinearInterpolator;

/** 启动加载动画：两条紫色弧线绕圈旋转（浅紫细弧 + 深紫波浪弧） */
public class ArcLoaderView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();
    private final Path wavy = new Path();
    private float angle = 0;
    private ValueAnimator animator;

    public ArcLoaderView(Context c) {
        super(c);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        start();
    }

    @Override protected void onDetachedFromWindow() {
        stop();
        super.onDetachedFromWindow();
    }

    public void start() {
        if (animator != null) return;
        animator = ValueAnimator.ofFloat(0f, 360f);
        animator.setDuration(1500);
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(a -> {
            angle = (float) a.getAnimatedValue();
            invalidate();
        });
        animator.start();
    }

    public void stop() {
        if (animator != null) { animator.cancel(); animator = null; }
    }

    @Override protected void onDraw(Canvas canvas) {
        float size = Math.min(getWidth(), getHeight());
        float cx = getWidth() / 2f, cy = getHeight() / 2f;
        float r = size * 0.30f;

        canvas.save();
        canvas.rotate(angle, cx, cy);

        /* 一个圆：从右上绕左侧到右下的细圆弧 */
        paint.setStrokeWidth(size * 0.072f);
        paint.setColor(0xFFC0ADF0);
        wavy.reset();
        sampleArc(wavy, cx, cy, r, 288f, -196f, 0f, 0f, 220);
        canvas.drawPath(wavy, paint);

        /* 一条波浪：右上沿右侧绕到下方，沿轨道上下起伏 */
        paint.setStrokeWidth(size * 0.078f);
        paint.setColor(0xFF6A4CB5);
        wavy.reset();
        sampleArc(wavy, cx, cy, r, 302f, 148f, size * 0.05f, angle * 0.02f, 300);
        canvas.drawPath(wavy, paint);

        canvas.restore();
    }

    private void sampleArc(Path path, float cx, float cy, float r, float fromDeg, float sweepDeg,
                           float amp, float phase, int steps) {
        for (int i = 0; i <= steps; i++) {
            float t = i / (float) steps;
            double rad = Math.toRadians(fromDeg + sweepDeg * t);
            float rr = r + (amp == 0f ? 0f : (float) Math.sin(t * Math.PI * 5.2f + phase) * amp);
            float x = cx + (float) Math.cos(rad) * rr;
            float y = cy + (float) Math.sin(rad) * rr;
            if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
        }
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        int w = MeasureSpec.getSize(widthSpec);
        int h = MeasureSpec.getSize(heightSpec);
        int s = Math.min(w, h);
        setMeasuredDimension(s, s);
    }
}