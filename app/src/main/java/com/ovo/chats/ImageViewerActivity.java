package com.ovo.chats;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import java.io.File;

/** 全屏看图：黑底、双指缩放、拖动、单击关闭 */
public class ImageViewerActivity extends Activity {
    private ImageView image;
    private final Matrix matrix = new Matrix();
    private float scale = 1f, baseScale = 1f, tx = 0, ty = 0;
    private float lastX, lastY;
    private ScaleGestureDetector scaleDetector;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xFF000000);
        image = new ImageView(this);
        image.setScaleType(ImageView.ScaleType.MATRIX);
        root.addView(image, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER));
        TextView hint = Ui.text(this, "双指缩放 · 单击关闭", 11, 0x88FFFFFF, false);
        FrameLayout.LayoutParams hlp = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        hlp.bottomMargin = Ui.dp(this, 42);
        root.addView(hint, hlp);
        setContentView(root);

        String url = getIntent().getStringExtra("url");
        String local = getIntent().getStringExtra("local");
        if (local != null && !local.isEmpty() && new File(local).exists()) {
            image.setImageBitmap(BitmapFactory.decodeFile(local));
            resetMatrix(false);
        } else if (url != null && !url.isEmpty()) {
            ImageLoader.loadFull(url, bitmap -> runOnUiThread(() -> {
                if (bitmap != null) { image.setImageBitmap(bitmap); resetMatrix(false); }
            }));
        }

        scaleDetector = new ScaleGestureDetector(this, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override public boolean onScale(ScaleGestureDetector d) {
                float next = Math.max(1f, Math.min(4f, scale * d.getScaleFactor()));
                float factor = next / scale;
                scale = next;
                matrix.postScale(factor, factor, d.getFocusX(), d.getFocusY());
                image.setImageMatrix(matrix);
                return true;
            }
        });

        root.setOnTouchListener((v, e) -> {
            scaleDetector.onTouchEvent(e);
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    lastX = e.getX(); lastY = e.getY();
                    break;
                case MotionEvent.ACTION_MOVE:
                    if (scale > 1.02f && e.getPointerCount() == 1) {
                        float dx = e.getX() - lastX, dy = e.getY() - lastY;
                        matrix.postTranslate(dx, dy);
                        image.setImageMatrix(matrix);
                        lastX = e.getX(); lastY = e.getY();
                    }
                    break;
                case MotionEvent.ACTION_UP:
                    if (scale <= 1.02f) {
                        float dx = Math.abs(e.getX() - lastX), dy = Math.abs(e.getY() - lastY);
                        if (dx < Ui.dp(this, 10) && dy < Ui.dp(this, 10)) finish();
                    }
                    break;
            }
            return true;
        });
    }

    private void resetMatrix(boolean animate) {
        image.post(() -> {
            float iw = image.getDrawable() == null ? 1 : image.getDrawable().getIntrinsicWidth();
            float ih = image.getDrawable() == null ? 1 : image.getDrawable().getIntrinsicHeight();
            float vw = image.getWidth(), vh = image.getHeight();
            if (iw <= 0 || ih <= 0 || vw <= 0 || vh <= 0) return;
            baseScale = Math.min(vw / iw, vh / ih);
            baseScale = Math.min(baseScale, 3f);
            scale = 1f;
            matrix.reset();
            matrix.postScale(baseScale, baseScale, vw / 2f, vh / 2f);
            matrix.postTranslate((vw - iw * baseScale) / 2f, (vh - ih * baseScale) / 2f);
            image.setImageMatrix(matrix);
            if (animate) image.animate().alpha(1f).setDuration(120).start();
        });
    }

    @Override public void onBackPressed() { finish(); }
}
