package com.ovo.chats;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.os.Bundle;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/** 全屏图片查看：双击缩放 + 双指缩放 + 拖动 */
public class PhotoBrowserActivity extends Activity {
    private float scale = 1f, baseScale = 1f, dx = 0, dy = 0, lastX = 0, lastY = 0;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xFF000000);
        setContentView(root);
        final ImageView iv = new ImageView(this);
        iv.setAdjustViewBounds(true);
        root.addView(iv, new FrameLayout.LayoutParams(-1, -1));

        String url = getIntent().getStringExtra("url");
        new Thread(() -> {
            Bitmap bmp = null;
            try {
                String full = url.startsWith("http") ? url : "https://chatluo.rf.gd" + url;
                HttpURLConnection c = (HttpURLConnection) new URL(full).openConnection();
                c.setConnectTimeout(8000);
                InputStream in = c.getInputStream();
                bmp = BitmapFactory.decodeStream(in);
                in.close();
            } catch (Exception ignored) {}
            final Bitmap f = bmp;
            runOnUiThread(() -> { if (f != null) iv.setImageBitmap(f); });
        }).start();

        final ScaleGestureDetector scaleDetector = new ScaleGestureDetector(this, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override public boolean onScale(ScaleGestureDetector d) {
                scale = Math.max(1f, Math.min(4f, scale * d.getScaleFactor()));
                apply(iv);
                return true;
            }
        });
        final GestureDetector tap = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onDoubleTap(MotionEvent e) {
                scale = scale > 1.2f ? 1f : 2f;
                if (scale == 1f) { dx = 0; dy = 0; }
                apply(iv);
                return true;
            }
            @Override public boolean onSingleTapConfirmed(MotionEvent e) { finish(); return true; }
        });
        iv.setOnTouchListener((v, e) -> {
            scaleDetector.onTouchEvent(e);
            tap.onTouchEvent(e);
            if (e.getAction() == MotionEvent.ACTION_DOWN) { lastX = e.getX(); lastY = e.getY(); }
            if (e.getAction() == MotionEvent.ACTION_MOVE && scale > 1.05f) {
                dx += e.getX() - lastX;
                dy += e.getY() - lastY;
                lastX = e.getX(); lastY = e.getY();
                apply(iv);
            }
            return true;
        });
    }

    private void apply(ImageView iv) {
        Matrix m = new Matrix();
        m.setScale(scale, scale, iv.getWidth() / 2f, iv.getHeight() / 2f);
        m.postTranslate(dx, dy);
        iv.setImageMatrix(m);
        iv.setScaleType(ImageView.ScaleType.MATRIX);
    }
}
