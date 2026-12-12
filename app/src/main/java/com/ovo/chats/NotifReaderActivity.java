package com.ovo.chats;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.os.Bundle;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;

/** 单条系统消息全屏阅读，可上下滑动看全文、左右翻上一条下一条 */
public class NotifReaderActivity extends Activity {
    private ArrayList<String> texts = new ArrayList<>();
    private ArrayList<String> times = new ArrayList<>();
    private int index;

    private TextView bodyView;
    private TextView counter;
    private TextView prevBtn;
    private TextView nextBtn;
    private GestureDetector gesture;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Window w = getWindow();
        w.setStatusBarColor(Color.TRANSPARENT);
        w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);

        texts = getIntent().getStringArrayListExtra("texts");
        times = getIntent().getStringArrayListExtra("times");
        if (texts == null) texts = new ArrayList<>();
        if (times == null) times = new ArrayList<>();
        index = getIntent().getIntExtra("index", 0);
        if (index < 0 || index >= texts.size()) index = 0;

        LinearLayout col = Ui.column(this);
        col.setBackgroundColor(Ui.CREAM);
        setContentView(col);

        LinearLayout head = Ui.row(this);
        head.setPadding(Ui.dp(this, 16), Ui.dp(this, 40), Ui.dp(this, 16), Ui.dp(this, 8));
        col.addView(head);
        TextView back = MIcon.make(this, "back", 26, Ui.INK);
        back.setGravity(Gravity.CENTER);
        head.addView(back, new LinearLayout.LayoutParams(Ui.dp(this, 36), Ui.dp(this, 36)));
        back.setOnClickListener(v -> finish());
        head.addView(Ui.title(this, "系统消息", 18), new LinearLayout.LayoutParams(0, -2, 1f));
        counter = Ui.text(this, "", 12, Ui.MUTED, false);
        counter.setGravity(Gravity.END);
        head.addView(counter);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, 0, 1f);
        slp.setMargins(Ui.dp(this, 16), Ui.dp(this, 6), Ui.dp(this, 16), Ui.dp(this, 8));
        col.addView(scroll, slp);
        LinearLayout card = Ui.column(this);
        card.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 18)));
        card.setPadding(Ui.dp(this, 18), Ui.dp(this, 18), Ui.dp(this, 18), Ui.dp(this, 18));
        scroll.addView(card);
        bodyView = Ui.text(this, "", 16, Ui.INK, false);
        bodyView.setLineSpacing(Ui.dp(this, 6), 1f);
        bodyView.setTextIsSelectable(true);
        card.addView(bodyView);

        LinearLayout bar = Ui.row(this);
        bar.setPadding(Ui.dp(this, 16), Ui.dp(this, 6), Ui.dp(this, 16), Ui.dp(this, 24));
        col.addView(bar);
        prevBtn = pill("上一条");
        bar.addView(prevBtn, new LinearLayout.LayoutParams(0, Ui.dp(this, 44), 1f));
        LinearLayout mid = new LinearLayout(this);
        mid.setOrientation(LinearLayout.VERTICAL);
        bar.addView(mid, new LinearLayout.LayoutParams(Ui.dp(this, 12), 1));
        TextView copy = pill("复制");
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, Ui.dp(this, 44), 1f);
        clp.leftMargin = Ui.dp(this, 10);
        clp.rightMargin = Ui.dp(this, 10);
        bar.addView(copy, clp);
        nextBtn = pill("下一条");
        bar.addView(nextBtn, new LinearLayout.LayoutParams(0, Ui.dp(this, 44), 1f));
        copy.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText("message", bodyView.getText()));
                ToastCompat.show(this, "已复制");
            }
        });
        prevBtn.setOnClickListener(v -> step(-1));
        nextBtn.setOnClickListener(v -> step(1));

        gesture = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onFling(MotionEvent e1, MotionEvent e2, float vx, float vy) {
                if (e1 == null || e2 == null) return false;
                float dx = e2.getX() - e1.getX();
                if (Math.abs(dx) > Ui.dp(NotifReaderActivity.this, 60) && Math.abs(vx) > Math.abs(vy)) {
                    step(dx < 0 ? 1 : -1);
                    return true;
                }
                return false;
            }
        });
        card.setOnTouchListener((v, e) -> { gesture.onTouchEvent(e); return false; });

        render();
    }

    private TextView pill(String label) {
        TextView t = Ui.text(this, label, 13, Ui.GREEN, true);
        t.setGravity(Gravity.CENTER);
        t.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 22)));
        return t;
    }

    private void step(int delta) {
        int next = index + delta;
        if (next < 0 || next >= texts.size()) return;
        index = next;
        render();
    }

    private void render() {
        if (texts.isEmpty()) { finish(); return; }
        bodyView.setText(texts.get(index));
        final ScrollView parent = (ScrollView) bodyView.getParent().getParent();
        parent.scrollTo(0, 0);
        String time = index < times.size() ? times.get(index) : "";
        String pos = (index + 1) + " / " + texts.size();
        counter.setText(time.isEmpty() ? pos : pos + " · " + time);
        boolean hasPrev = index > 0;
        boolean hasNext = index < texts.size() - 1;
        prevBtn.setAlpha(hasPrev ? 1f : 0.35f);
        nextBtn.setAlpha(hasNext ? 1f : 0.35f);
    }
}
