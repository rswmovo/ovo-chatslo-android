package com.ovo.chats;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Rect;
import android.view.MotionEvent;
import android.view.inputmethod.InputMethodManager;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONObject;

/** AI 问答页 */
public class AiPage extends FrameLayout {

    private LinearLayout messages;
    private ScrollView scroll;
    private EditText input;

    public AiPage(Context c) {
        super(c);
        setBackgroundColor(Ui.CREAM);

        LinearLayout col = Ui.column(c);
        addView(col, new LayoutParams(-1, -1));
        col.setOnApplyWindowInsetsListener((v, insets) -> {
            v.setPadding(0, insets.getSystemWindowInsetTop(), 0, 0);
            return insets;
        });

        LinearLayout head = Ui.row(c);
        head.setPadding(Ui.dp(c, 20), Ui.dp(c, 10), Ui.dp(c, 20), Ui.dp(c, 8));
        col.addView(head);
        head.addView(Ui.title(c, "AI", 24), new LinearLayout.LayoutParams(0, -2, 1f));
        LinearLayout brand = Ui.column(c);
        brand.setGravity(Gravity.END);
        TextView tag = Ui.text(c, "lmovol v1", 13, Ui.INK, true);
        tag.setGravity(Gravity.END);
        brand.addView(tag);
        TextView sub = Ui.text(c, "官方自研模型", 10, Ui.MUTED, false);
        sub.setGravity(Gravity.END);
        brand.addView(sub);
        head.addView(brand);

        scroll = new ScrollView(c);
        col.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
        messages = Ui.column(c);
        messages.setPadding(Ui.dp(c, 16), Ui.dp(c, 4), Ui.dp(c, 16), Ui.dp(c, 12));
        scroll.addView(messages);

        hints(c, col);

        LinearLayout bar = Ui.row(c);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(Ui.dp(c, 14), Ui.dp(c, 8), Ui.dp(c, 14), Ui.dp(c, 96));
        col.addView(bar);

        FrameLayout shell = new FrameLayout(c);
        shell.setBackground(Ui.stroke(Ui.WHITE, Ui.dp(c, 26), Ui.LINE, Ui.dp(c, 1)));
        bar.addView(shell, new LinearLayout.LayoutParams(0, Ui.dp(c, 52), 1f));
        input = Ui.field(c, "问我任何问题…");
        input.setBackground(null);
        input.setTextSize(14);
        input.setPadding(Ui.dp(c, 18), 0, Ui.dp(c, 52), 0);
        shell.addView(input, new FrameLayout.LayoutParams(-1, -1));

        FrameLayout send = new FrameLayout(c);
        send.setBackground(Ui.ripple(Ui.GREEN, Ui.dp(c, 20)));
        FrameLayout.LayoutParams sfp = new FrameLayout.LayoutParams(Ui.dp(c, 40), Ui.dp(c, 40));
        sfp.gravity = Gravity.END | Gravity.CENTER_VERTICAL;
        sfp.rightMargin = Ui.dp(c, 6);
        shell.addView(send, sfp);
        LineIcon sendIcon = new LineIcon(c);
        sendIcon.setMode(LineIcon.SEND);
        sendIcon.setIconColor(Color.WHITE);
        send.addView(sendIcon, new FrameLayout.LayoutParams(-1, -1));
        send.setOnClickListener(v -> ask());

        emptyState();
    }

    /** 空对话时的建议问题 */
    private void hints(Context c, LinearLayout col) {
        LinearLayout wrap = Ui.row(c);
        wrap.setPadding(Ui.dp(c, 14), 0, Ui.dp(c, 14), Ui.dp(c, 10));
        String[] ideas = {"解释概念", "写段代码", "润色文字"};
        for (String idea : ideas) {
            TextView chip = Ui.text(c, idea, 12, Ui.GREEN_DARK, true);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(Ui.dp(c, 14), Ui.dp(c, 7), Ui.dp(c, 14), Ui.dp(c, 7));
            chip.setBackground(Ui.stroke(Ui.WHITE, Ui.dp(c, 16), Ui.LINE, Ui.dp(c, 1)));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.rightMargin = Ui.dp(c, 8);
            chip.setOnClickListener(v -> { input.setText(idea + "："); input.setSelection(input.getText().length()); });
            wrap.addView(chip, lp);
        }
        col.addView(wrap);
    }

    private void hideKeyboard() {
        try {
            InputMethodManager imm = (InputMethodManager) getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.hideSoftInputFromWindow(getWindowToken(), 0);
            input.clearFocus();
        } catch (Exception ignored) {}
    }

    @Override public boolean dispatchTouchEvent(MotionEvent ev) {
        if (ev.getAction() == MotionEvent.ACTION_DOWN && input != null) {
            Rect r = new Rect();
            input.getGlobalVisibleRect(r);
            if (!r.contains((int) ev.getRawX(), (int) ev.getRawY())) { hideKeyboard(); }
        }
        return super.dispatchTouchEvent(ev);
    }

    private void emptyState() {
        LinearLayout box = Ui.column(getContext());
        box.setGravity(Gravity.CENTER);
        box.setPadding(0, Ui.dp(getContext(), 60), 0, 0);
        TextView mark = Ui.text(getContext(), "AI", 20, 0xFFFFFFFF, true);
        mark.setGravity(Gravity.CENTER);
        mark.setBackground(Ui.shape(Ui.GREEN, Ui.dp(getContext(), 26)));
        box.addView(mark, new LinearLayout.LayoutParams(Ui.dp(getContext(), 56), Ui.dp(getContext(), 56)));
        TextView tip = Ui.text(getContext(), "问点什么吧\n比如：帮我解释一下 HTTP 和 HTTPS 的区别", 14, Ui.MUTED, false);
        tip.setGravity(Gravity.CENTER);
        tip.setLineSpacing(Ui.dp(getContext(), 5), 1f);
        tip.setPadding(0, Ui.dp(getContext(), 16), 0, 0);
        box.addView(tip);
        messages.addView(box);
    }

    private void ask() {
        String text = input.getText().toString().trim();
        if (text.isEmpty()) return;
        input.setText("");
        hideKeyboard();
        bubble(text, true);
        final View loadingRow = thinking();
        try {
            JSONObject body = new JSONObject();
            body.put("content", text);
            Api.post("/ai", body, (json, error) -> {
                messages.removeView(loadingRow);
                if (error != null) { bubble("网络错误：" + error, false); return; }
                String answer = json != null ? json.optString("answer", "") : "";
                if (answer.isEmpty() && json != null) answer = json.optString("text", "");
                if (answer.isEmpty()) answer = Api.error(json, "没有拿到回答");
                bubble(answer, false);
            });
        } catch (Exception e) {
            messages.removeView(loadingRow);
        }
    }

    private View thinking() {
        Context c = getContext();
        LinearLayout row = Ui.row(c);
        row.setGravity(Gravity.START);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
        rlp.topMargin = Ui.dp(c, 8);
        row.setLayoutParams(rlp);
        LinearLayout box = Ui.row(c);
        box.setGravity(Gravity.CENTER_VERTICAL);
        box.setPadding(Ui.dp(c, 12), Ui.dp(c, 8), Ui.dp(c, 14), Ui.dp(c, 8));
        box.setBackground(Ui.shape(Ui.SOFT, Ui.dp(c, 18)));
        android.widget.ProgressBar pb = new android.widget.ProgressBar(c);
        pb.setIndeterminate(true);
        box.addView(pb, new LinearLayout.LayoutParams(Ui.dp(c, 16), Ui.dp(c, 16)));
        TextView label = Ui.text(c, "思考中…", 13, Ui.MUTED, false);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(-2, -2);
        llp.leftMargin = Ui.dp(c, 8);
        box.addView(label, llp);
        row.addView(box);
        messages.addView(row);
        scroll.post(() -> scroll.fullScroll(View.FOCUS_DOWN));
        return row;
    }

    private TextView bubble(String text, boolean mine) {
        Context c = getContext();
        int max = getResources().getDisplayMetrics().widthPixels - Ui.dp(c, 120);
        TextView t = Ui.text(c, text, 14, mine ? Color.WHITE : Ui.INK, false);
        t.setLineSpacing(Ui.dp(c, 3), 1f);
        t.setPadding(Ui.dp(c, 14), Ui.dp(c, 11), Ui.dp(c, 14), Ui.dp(c, 11));
        if (mine) {
            t.setBackground(Ui.shape(Ui.GREEN, Ui.dp(c, 18)));
        } else {
            t.setBackground(Ui.stroke(Ui.WHITE, Ui.dp(c, 18), Ui.LINE, Ui.dp(c, 1)));
        }
        t.setMaxWidth(max);
        t.setOnLongClickListener(v -> {
            android.content.ClipboardManager cm = (android.content.ClipboardManager) getContext().getSystemService(Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(android.content.ClipData.newPlainText("ai", text));
            ToastCompat.show(getContext(), "已复制");
            return true;
        });
        LinearLayout row = Ui.row(c);
        row.setGravity(mine ? Gravity.END : Gravity.START);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
        rlp.topMargin = Ui.dp(c, 10);
        row.setLayoutParams(rlp);
        if (!mine) {
            TextView face = Ui.text(c, "AI", 9.5f, Color.WHITE, true);
            face.setGravity(Gravity.CENTER);
            face.setBackground(Ui.shape(Ui.GREEN_DARK, Ui.dp(c, 12)));
            LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(Ui.dp(c, 24), Ui.dp(c, 24));
            fp.rightMargin = Ui.dp(c, 8);
            fp.gravity = Gravity.TOP;
            row.addView(face, fp);
        }
        row.addView(t);
        messages.addView(row);
        scroll.post(() -> scroll.fullScroll(View.FOCUS_DOWN));
        return t;
    }
}