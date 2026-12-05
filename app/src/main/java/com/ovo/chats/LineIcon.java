package com.ovo.chats;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

public class LineIcon extends View {
    public static final int CHAT = 1, CONTACTS = 2, COMPASS = 3, PERSON = 4, PLUS = 5,
        SEARCH = 6, BACK = 7, MORE = 8, PLAY = 9, SEND = 10, EMOJI = 11, VIDEO = 12,
        CAMERA = 13, COMMENT = 14, CLOSE = 15, EDIT = 16, CHECK = 17, BELL = 18, LOCK = 19, GRID = 20;
    private int mode = CHAT;
    private int color = Ui.INK;
    private float stroke = 2f;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();

    public LineIcon(Context c) { super(c); }
    public LineIcon(Context c, AttributeSet a) { super(c, a); }

    public void setMode(int m) { mode = m; invalidate(); }
    public void setIconColor(int c) { color = c; invalidate(); }
    public void setStroke(float s) { stroke = s; invalidate(); }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth(), h = getHeight();
        float s = Math.min(w, h);
        float cx = w / 2f, cy = h / 2f;
        paint.setColor(color);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(stroke * getResources().getDisplayMetrics().density);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        path.reset();
        switch (mode) {
            case CHAT: {
                RectF r = new RectF(cx - s * .34f, cy - s * .27f, cx + s * .34f, cy + s * .24f);
                path.addRoundRect(r, s * .12f, s * .12f, Path.Direction.CW);
                canvas.drawPath(path, paint);
                path.reset();
                path.moveTo(cx - s * .12f, cy + s * .22f);
                path.lineTo(cx - s * .18f, cy + s * .37f);
                path.lineTo(cx + s * .02f, cy + s * .24f);
                canvas.drawPath(path, paint);
                paint.setStyle(Paint.Style.FILL);
                for (int i = -1; i <= 1; i++) canvas.drawCircle(cx + i * s * .15f, cy - s * .02f, s * .035f, paint);
                break;
            }
            case CONTACTS: {
                canvas.drawCircle(cx - s * .16f, cy - s * .12f, s * .12f, paint);
                canvas.drawCircle(cx + s * .19f, cy - s * .06f, s * .09f, paint);
                RectF r1 = new RectF(cx - s * .37f, cy + s * .10f, cx + s * .05f, cy + s * .38f);
                canvas.drawArc(r1, 180, 180, false, paint);
                RectF r2 = new RectF(cx + s * .06f, cy + s * .13f, cx + s * .37f, cy + s * .34f);
                canvas.drawArc(r2, 180, 180, false, paint);
                break;
            }
            case COMPASS: {
                canvas.drawCircle(cx, cy, s * .32f, paint);
                path.moveTo(cx + s * .13f, cy - s * .18f);
                path.lineTo(cx - s * .04f, cy + s * .02f);
                path.lineTo(cx - s * .13f, cy + s * .18f);
                path.lineTo(cx + s * .04f, cy - s * .02f);
                path.close();
                paint.setStyle(Paint.Style.FILL);
                canvas.drawPath(path, paint);
                break;
            }
            case PERSON: {
                canvas.drawCircle(cx, cy - s * .12f, s * .13f, paint);
                RectF r = new RectF(cx - s * .30f, cy + s * .06f, cx + s * .30f, cy + s * .48f);
                canvas.drawArc(r, 190, 160, false, paint);
                break;
            }
            case PLUS: {
                canvas.drawLine(cx, cy - s * .24f, cx, cy + s * .24f, paint);
                canvas.drawLine(cx - s * .24f, cy, cx + s * .24f, cy, paint);
                break;
            }
            case SEARCH: {
                canvas.drawCircle(cx - s * .06f, cy - s * .06f, s * .20f, paint);
                canvas.drawLine(cx + s * .08f, cy + s * .08f, cx + s * .26f, cy + s * .26f, paint);
                break;
            }
            case BACK: {
                path.moveTo(cx + s * .16f, cy - s * .24f);
                path.lineTo(cx - s * .10f, cy);
                path.lineTo(cx + s * .16f, cy + s * .24f);
                canvas.drawPath(path, paint);
                break;
            }
            case MORE: {
                paint.setStyle(Paint.Style.FILL);
                for (int i = -1; i <= 1; i++) canvas.drawCircle(cx + i * s * .18f, cy, s * .045f, paint);
                break;
            }
            case PLAY: {
                path.moveTo(cx - s * .13f, cy - s * .22f);
                path.lineTo(cx + s * .22f, cy);
                path.lineTo(cx - s * .13f, cy + s * .22f);
                path.close();
                paint.setStyle(Paint.Style.FILL);
                canvas.drawPath(path, paint);
                break;
            }
            case SEND: {
                path.moveTo(cx - s * .28f, cy - s * .26f);
                path.lineTo(cx + s * .30f, cy);
                path.lineTo(cx - s * .28f, cy + s * .26f);
                path.lineTo(cx - s * .17f, cy + s * .03f);
                path.lineTo(cx - s * .28f, cy - s * .26f);
                path.close();
                paint.setStyle(Paint.Style.FILL);
                canvas.drawPath(path, paint);
                break;
            }
            case EMOJI: {
                canvas.drawCircle(cx, cy, s * .30f, paint);
                paint.setStyle(Paint.Style.FILL);
                canvas.drawCircle(cx - s * .10f, cy - s * .06f, s * .035f, paint);
                canvas.drawCircle(cx + s * .10f, cy - s * .06f, s * .035f, paint);
                paint.setStyle(Paint.Style.STROKE);
                RectF r = new RectF(cx - s * .15f, cy - s * .08f, cx + s * .15f, cy + s * .15f);
                canvas.drawArc(r, 20, 140, false, paint);
                break;
            }
            case VIDEO: {
                RectF r = new RectF(cx - s * .32f, cy - s * .22f, cx + s * .18f, cy + s * .22f);
                canvas.drawRoundRect(r, s * .06f, s * .06f, paint);
                path.moveTo(cx + s * .18f, cy - s * .10f);
                path.lineTo(cx + s * .32f, cy - s * .18f);
                path.lineTo(cx + s * .32f, cy + s * .18f);
                path.lineTo(cx + s * .18f, cy + s * .10f);
                canvas.drawPath(path, paint);
                break;
            }
            case CAMERA: {
                RectF r = new RectF(cx - s * .30f, cy - s * .18f, cx + s * .30f, cy + s * .24f);
                canvas.drawRoundRect(r, s * .08f, s * .08f, paint);
                canvas.drawCircle(cx, cy + s * .03f, s * .12f, paint);
                path.addRect(cx - s * .10f, cy - s * .27f, cx + s * .10f, cy - s * .18f, Path.Direction.CW);
                canvas.drawPath(path, paint);
                break;
            }
            case COMMENT: {
                RectF r = new RectF(cx - s * .32f, cy - s * .26f, cx + s * .32f, cy + s * .20f);
                canvas.drawRoundRect(r, s * .12f, s * .12f, paint);
                path.moveTo(cx - s * .10f, cy + s * .19f);
                path.lineTo(cx - s * .16f, cy + s * .34f);
                path.lineTo(cx + s * .04f, cy + s * .20f);
                canvas.drawPath(path, paint);
                break;
            }
            case CLOSE: {
                canvas.drawLine(cx - s * .18f, cy - s * .18f, cx + s * .18f, cy + s * .18f, paint);
                canvas.drawLine(cx + s * .18f, cy - s * .18f, cx - s * .18f, cy + s * .18f, paint);
                break;
            }
            case EDIT: {
                path.moveTo(cx - s * .22f, cy + s * .20f);
                path.lineTo(cx - s * .16f, cy + s * .02f);
                path.lineTo(cx + s * .12f, cy - s * .26f);
                path.lineTo(cx + s * .24f, cy - s * .14f);
                path.lineTo(cx - s * .04f, cy + s * .14f);
                path.close();
                canvas.drawPath(path, paint);
                break;
            }
            case CHECK: {
                path.moveTo(cx - s * .22f, cy);
                path.lineTo(cx - s * .06f, cy + s * .16f);
                path.lineTo(cx + s * .24f, cy - s * .18f);
                canvas.drawPath(path, paint);
                break;
            }
            case BELL: {
                path.moveTo(cx - s * .20f, cy + s * .12f);
                path.lineTo(cx - s * .14f, cy - s * .02f);
                path.lineTo(cx - s * .14f, cy - s * .13f);
                path.quadTo(cx, cy - s * .34f, cx + s * .14f, cy - s * .13f);
                path.lineTo(cx + s * .14f, cy - s * .02f);
                path.lineTo(cx + s * .20f, cy + s * .12f);
                path.close();
                canvas.drawPath(path, paint);
                canvas.drawCircle(cx, cy + s * .22f, s * .045f, paint);
                break;
            }
            case LOCK: {
                RectF r = new RectF(cx - s * .22f, cy - s * .02f, cx + s * .22f, cy + s * .28f);
                canvas.drawRoundRect(r, s * .06f, s * .06f, paint);
                RectF a = new RectF(cx - s * .14f, cy - s * .26f, cx + s * .14f, cy + s * .06f);
                canvas.drawArc(a, 180, 180, false, paint);
                break;
            }
            case GRID: {
                for (int i = 0; i < 4; i++) {
                    float x = cx + (i % 2 == 0 ? -s * .22f : s * .03f);
                    float y = cy + (i < 2 ? -s * .22f : s * .03f);
                    canvas.drawRoundRect(new RectF(x, y, x + s * .18f, y + s * .18f), s * .04f, s * .04f, paint);
                }
                break;
            }
        }
    }
}
