package com.ovo.chats;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

/** 语音气泡里的波形，五根竖条，播放时由外部换颜色 */
public class VoiceWaveView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int color;
    private boolean playing = false;

    public VoiceWaveView(Context c, int color) {
        super(c);
        this.color = color;
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(dp(2.2f));
    }

    public void setWaveColor(int c) { color = c; invalidate(); }

    public void setPlaying(boolean p) { playing = p; invalidate(); }

    private float dp(float v) { return v * getResources().getDisplayMetrics().density; }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        paint.setColor(color);
        paint.setAlpha(playing ? 255 : 210);
        float[] hs = playing
                ? new float[]{0.5f, 1f, 0.7f, 1f, 0.55f}
                : new float[]{0.35f, 0.68f, 1f, 0.72f, 0.42f};
        float gap = getWidth() / (hs.length + 1f);
        float mid = getHeight() / 2f;
        for (int i = 0; i < hs.length; i++) {
            float cx = gap * (i + 1);
            float h = (getHeight() - dp(2f)) * hs[i];
            canvas.drawLine(cx, mid - h / 2f, cx, mid + h / 2f, paint);
        }
    }
}