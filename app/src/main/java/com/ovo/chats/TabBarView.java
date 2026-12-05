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

    private final String[] titles = {"聊天", "视频", "AI", "论坛", "我的"};
    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint indPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint iconPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rect = new RectF();
    private final List<Float> animPos = new ArrayList<>();
    private int selected = 0;
    private float indicatorX;
    private OnSelect listener;

    public TabBarView(Context c) {
        super(c);
        bgPaint.setColor(Ui.SOFT);
        bgPaint.setShadowLayer(dp(14), 0, dp(6), 0x59000000);
        setLayerType(LAYER_TYPE_SOFTWARE, null);
        indPaint.setColor(Ui.BUBBLE_ME);
        iconPaint.setStyle(Paint.Style.FILL);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTypeface(android.graphics.Typeface.create("sans-serif-medium", 0));
        indicatorX = 0;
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

        for (int i = 0; i < titles.length; i++) {
            boolean on = i == selected;
            int tint = on ? Ui.GREEN : Ui.MUTED;
            float cx = slot * i + slot / 2f;
            iconPaint.setColor(tint);
            drawIcon(canvas, i, cx - dp(11), dp(11), dp(22));
            textPaint.setColor(tint);
            textPaint.setTextSize(dp(10.5f));
            canvas.drawText(titles[i], cx, h - dp(14), textPaint);
        }
    }

    private void drawIcon(Canvas c, int index, float x, float y, float size) {
        float s = size / 24f;
        c.save();
        c.translate(x, y);
        c.scale(s, s);
        path.reset();
        switch (index) {
            case 0: /* 聊天气泡 */
                rect.set(2, 3, 22, 17);
                path.addRoundRect(rect, 5, 5, Path.Direction.CW);
                path.moveTo(7, 16);
                path.lineTo(6, 21);
                path.lineTo(12, 17);
                path.close();
                c.drawPath(path, iconPaint);
                break;
            case 1: /* 播放矩形 */
                rect.set(2, 4, 22, 20);
                path.addRoundRect(rect, 4, 4, Path.Direction.CW);
                c.drawPath(path, iconPaint);
                iconPaint.setColor(0xFFFFFFFF);
                path.reset();
                path.moveTo(10, 9);
                path.lineTo(16, 12);
                path.lineTo(10, 15);
                path.close();
                c.drawPath(path, iconPaint);
                break;
            case 2: /* 星芒 */
                path.moveTo(12, 2);
                path.quadTo(13.4f, 9.5f, 22, 12);
                path.quadTo(13.4f, 14.5f, 12, 22);
                path.quadTo(10.6f, 14.5f, 2, 12);
                path.quadTo(10.6f, 9.5f, 12, 2);
                path.close();
                c.drawPath(path, iconPaint);
                path.reset();
                path.moveTo(19, 2.5f);
                path.quadTo(19.6f, 4.4f, 21.5f, 5);
                path.quadTo(19.6f, 5.6f, 19, 7.5f);
                path.quadTo(18.4f, 5.6f, 16.5f, 5);
                path.quadTo(18.4f, 4.4f, 19, 2.5f);
                path.close();
                c.drawPath(path, iconPaint);
                break;
            case 3: /* 论坛带横线气泡 */
                rect.set(2, 3, 22, 19);
                path.addRoundRect(rect, 5, 5, Path.Direction.CW);
                c.drawPath(path, iconPaint);
                iconPaint.setColor(0xFFFFFFFF);
                for (int i = 0; i < 3; i++) {
                    rect.set(6, 7 + i * 3.4f, i == 2 ? 15 : 18, 8 + i * 3.4f);
                    c.drawRoundRect(rect, 1, 1, iconPaint);
                }
                break;
            default: /* 头像 */
                iconPaint.setStyle(Paint.Style.FILL);
                rect.set(7, 2.5f, 17, 12.5f);
                c.drawOval(rect, iconPaint);
                rect.set(3, 14, 21, 30);
                c.drawOval(rect, iconPaint);
                break;
        }
        c.restore();
    }

    public int indexAt(float x) {
        float slot = getWidth() / (float) titles.length;
        int i = (int) (x / slot);
        return Math.max(0, Math.min(titles.length - 1, i));
    }
}