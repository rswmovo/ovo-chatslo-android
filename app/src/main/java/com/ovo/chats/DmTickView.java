package com.ovo.chats;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

/** 私信回执对号：未读一勾，已读在勾后面叠一勾成双勾（矢量画，不是两个字符） */
public class DmTickView extends View {
    private final boolean read;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public DmTickView(Context c, boolean read) {
        super(c);
        this.read = read;
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setStrokeWidth(1.5f * c.getResources().getDisplayMetrics().density);
        paint.setColor(read ? Ui.GREEN : Ui.MUTED);
    }

    private static Path check(float ux, float uy, float dx) {
        Path p = new Path();
        p.moveTo((dx + 0.6f) * ux, 6.6f * uy);
        p.lineTo((dx + 3.4f) * ux, 9.8f * uy);
        p.lineTo((dx + 9.6f) * ux, 2.0f * uy);
        return p;
    }

    @Override protected void onMeasure(int wSpec, int hSpec) {
        float d = getResources().getDisplayMetrics().density;
        setMeasuredDimension((int) (15f * d), (int) (12f * d));
    }

    @Override protected void onDraw(Canvas canvas) {
        float ux = getWidth() / 15f, uy = getHeight() / 12f;
        if (read) canvas.drawPath(check(ux, uy, 3.4f), paint);
        canvas.drawPath(check(ux, uy, 0f), paint);
    }
}
