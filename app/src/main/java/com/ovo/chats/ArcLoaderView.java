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
        float stroke = size * 0.068f;
        float r = size * 0.335f;

        canvas.save();
        canvas.rotate(angle, cx, cy);

        /* 一个圆：几乎闭口的细圆弧，右上留一道缺口 */
        paint.setStrokeWidth(stroke);
        paint.setColor(0xFFC7B5F2);
        box.set(cx - r, cy - r, cx + r, cy + r);
        canvas.drawArc(box, -102f, 310f, false, paint);

        /* 一条波浪：沿同一条圆轨道起伏，相位随时间流动 */
        paint.setStrokeWidth(stroke * 1.35f);
        paint.setColor(0xFF6A4CB5);
        float from = -58f, to = 128f;
        float phase = angle * 0.06f;
        wavy.reset();
        int steps = 96;
        for (int i = 0; i <= steps; i++) {
            float t = i / (float) steps;
            float deg = from + (to - from) * t;
            double rad = Math.toRadians(deg);
            float amp = size * 0.036f;
            float rr = r + (float) Math.sin(t * Math.PI * 2.1 + phase) * amp;
            float x = cx + (float) Math.cos(rad) * rr;
            float y = cy + (float) Math.sin(rad) * rr;
            if (i == 0) wavy.moveTo(x, y); else wavy.lineTo(x, y);
        }
        canvas.drawPath(wavy, paint);

        canvas.restore();
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        int w = MeasureSpec.getSize(widthSpec);
        int h = MeasureSpec.getSize(heightSpec);
        int s = Math.min(w, h);
        setMeasuredDimension(s, s);
    }
}