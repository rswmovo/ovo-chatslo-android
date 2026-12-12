package com.ovo.chats;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/** M3 风格硬币长条：左边「已有的」实心块，右边「空着的」浅色块，两段分开 */
public class CoinBarView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private int coins = 0;
    private boolean infinite = false;
    private int cap = 100;

    public CoinBarView(Context c) {
        super(c);
        setLayerType(LAYER_TYPE_SOFTWARE, null);
    }

    public void setCoins(int value) { coins = Math.max(0, value); invalidate(); }

    public void setInfinite(boolean on) { infinite = on; invalidate(); }

    public void setCap(int value) { cap = Math.max(1, value); invalidate(); }

    private android.graphics.Bitmap peek;

    private void ensurePeek() {
        if (!Kawaii.ON) return;
        if (peek == null) peek = Kawaii.sticker(getContext(), "kw_act_usagi");
    }

    @Override protected void onDraw(Canvas canvas) {
        ensurePeek();
        float w = getWidth();
        float density = getResources().getDisplayMetrics().density;
        float gap = 6 * density;
        float barH = 8 * density;
        float textTop = 0;

        paint.setStyle(Paint.Style.FILL);
        paint.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        paint.setTextSize(12 * density);
        paint.setColor(0xFF9A6B12);
        String label = infinite ? "硬币 ∞" : ("硬币 " + coins);
        canvas.drawText(label, 0, textTop + 12 * density, paint);

        float barTop = 12 * density + 6 * density;
        float ratio = infinite ? 1f : Math.min(1f, coins / (float) cap);
        float corner = barH / 2f;

        float filledW = Math.max(0, (w - gap) * ratio);
        if (coins > 0 && filledW < barH) filledW = barH;

        paint.setColor(0xFFE0A32E);
        rect.set(0, barTop, filledW, barTop + barH);
        canvas.drawRoundRect(rect, corner, corner, paint);

        paint.setColor(0xFFEDE7DA);
        float startX = Math.min(w, filledW + (filledW > 0 ? gap : 0));
        rect.set(startX, barTop, w, barTop + barH);
        if (rect.right > rect.left) canvas.drawRoundRect(rect, corner, corner, paint);

        /* 吉伊卡哇：乌萨奇趴在条子右端，只露上半身 */
        if (peek != null && !peek.isRecycled()) {
            float side = 26 * density;
            float shown = side * 0.62f;
            float px = w - side - 2 * density;
            float py = barTop + 2 * density - shown;
            android.graphics.Rect src = new android.graphics.Rect(0, 0, peek.getWidth(),
                    Math.max(1, (int) (peek.getHeight() * 0.62f)));
            rect.set(px, py, px + side, py + shown);
            paint.setFilterBitmap(true);
            canvas.drawBitmap(peek, src, rect, paint);
        }
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        int w = MeasureSpec.getSize(widthSpec);
        float density = getResources().getDisplayMetrics().density;
        int h = (int) (34 * density);
        setMeasuredDimension(w, h);
    }
}