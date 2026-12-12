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
        CAMERA = 13, COMMENT = 14, CLOSE = 15, EDIT = 16, CHECK = 17, BELL = 18, LOCK = 19, GRID = 20, DOC = 21;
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

    private static String symbolFor(int mode) {
        switch (mode) {
            case CHAT: return "bubble.left.and.bubble.right.fill";
            case CONTACTS: return "person.3.fill";
            case COMPASS: return "safari";
            case PERSON: return "person.crop.circle.fill";
            case PLUS: return "plus";
            case SEARCH: return "magnifyingglass";
            case BACK: return "chevron.left";
            case MORE: return "ellipsis";
            case PLAY: return "play.fill";
            case SEND: return "square.and.arrow.up";
            case EMOJI: return "face.smiling.fill";
            case VIDEO: return "video.fill";
            case CAMERA: return "camera.fill";
            case COMMENT: return "text.bubble.fill";
            case CLOSE: return "xmark";
            case EDIT: return "square.and.pencil";
            case CHECK: return "checkmark";
            case BELL: return "bell.fill";
            case LOCK: return "lock.fill";
            case GRID: return "square.grid.2x2.fill";
            case DOC: return "doc.fill";
            default: return "info.circle";
        }
    }

    private final Paint glyphPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int lastColor = 0xFFFFFFFF;

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float s = Math.min(getWidth(), getHeight());
        if (s <= 0) return;
        glyphPaint.setTypeface(MIcon.typeface(getContext()));
        glyphPaint.setTextAlign(Paint.Align.CENTER);
        glyphPaint.setColor(color);
        glyphPaint.setTextSize(s * 0.82f);
        Paint.FontMetrics fm = glyphPaint.getFontMetrics();
        float baseline = getHeight() / 2f - (fm.ascent + fm.descent) / 2f;
        canvas.drawText(MIcon.glyph(symbolFor(mode)), getWidth() / 2f, baseline, glyphPaint);
    }
}
