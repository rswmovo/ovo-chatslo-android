package com.ovo.chats;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

/**
 * 启动加载动画：Material 3 风格的 Circular Wavy Progress Indicator。
 * 一条细圆弧当轨道，一条沿轨道起伏的粗波浪弧当进度，同径、上下留缺口，整体匀速旋转。
 * 图形只在尺寸变化时画一次并缓存成位图，onDraw 只做旋转，避免每帧重算路径。
 */
public class ArcLoaderView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bitmapPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Matrix matrix = new Matrix();
    private Bitmap cache;
    private float angle = 0f;
    private long lastFrame = 0L;
    private boolean running = false;

    public ArcLoaderView(Context c) {
        super(c);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
    }

    public void start() {
        if (running) return;
        running = true;
        lastFrame = 0L;
        postInvalidateOnAnimation();
    }

    public void stop() { running = false; }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        start();
    }

    @Override protected void onDetachedFromWindow() {
        stop();
        super.onDetachedFromWindow();
    }

    @Override protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (cache != null && !cache.isRecycled()) { cache.recycle(); }
        cache = null;
        buildCache(Math.min(w, h));
    }

    private void buildCache(int size) {
        if (size <= 0) return;
        try {
            Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(bmp);
            float cx = size / 2f, cy = size / 2f;
            float r = size * 0.30f;

            paint.setStrokeWidth(size * 0.072f);
            paint.setColor(0xFFC0ADF0);
            Path light = new Path();
            sampleArc(light, cx, cy, r, 288f, -196f, 0f, 0f, 220);
            c.drawPath(light, paint);

            paint.setStrokeWidth(size * 0.078f);
            paint.setColor(0xFF6A4CB5);
            Path wave = new Path();
            sampleArc(wave, cx, cy, r, 302f, 148f, size * 0.05f, 0f, 300);
            c.drawPath(wave, paint);

            cache = bmp;
        } catch (Throwable ignored) {
            cache = null;
        }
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

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        long now = System.nanoTime();
        if (lastFrame != 0L) {
            float delta = (now - lastFrame) / 1000000000f;
            angle = (angle + delta * 240f) % 360f;
        }
        lastFrame = now;

        if (cache == null || cache.isRecycled()) {
            buildCache(Math.min(getWidth(), getHeight()));
        }
        if (cache == null) return;
        if (getWidth() <= 0 || getHeight() <= 0) return;

        matrix.reset();
        matrix.postRotate(angle, getWidth() / 2f, getHeight() / 2f);
        canvas.drawBitmap(cache, matrix, bitmapPaint);

        if (running) postInvalidateOnAnimation();
    }
}