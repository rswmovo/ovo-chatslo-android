package com.ovo.chats;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Path;
import android.util.AttributeSet;
import android.widget.ImageView;

public class CircleImageView extends ImageView {
    private final Path path = new Path();
    public CircleImageView(Context c) { super(c); }
    public CircleImageView(Context c, AttributeSet a) { super(c, a); }
    @Override protected void onDraw(Canvas canvas) {
        float r = Math.min(getWidth(), getHeight()) / 2f;
        path.reset();
        path.addCircle(getWidth() / 2f, getHeight() / 2f, r, Path.Direction.CW);
        canvas.save();
        canvas.clipPath(path);
        super.onDraw(canvas);
        canvas.restore();
    }
}
