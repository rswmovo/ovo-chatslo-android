package com.ovo.chats;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONObject;

public class CommentsSheet {
    public interface Listener { void onComment(String text); }
    private final Context context;
    private final JSONObject moment;
    private final Listener listener;
    private Dialog dialog;
    private LinearLayout sheet, listBox, emojiPanel;
    private EditText input;
    private boolean emojiOpen = false;
    private static final String[] EMOJIS = {
        "😀","😂","🥰","😎","🤔","😭","👍","🎉","❤️","🔥","👏","🙏","😅","😳","🥺","🤩",
        "😴","😇","🤯","😤","😋","🤗","🫶","💯","✨","🌿","☀️","🌙","🍀","🎵","📷","🎬"
    };

    public CommentsSheet(Context c, JSONObject m, Listener l) {
        context = c; moment = m; listener = l;
    }

    public void show() {
        dialog = new Dialog(context);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        FrameLayout root = new FrameLayout(context);
        root.setBackgroundColor(0x66000000);
        root.setOnClickListener(v -> dismiss());

        sheet = Ui.column(context);
        sheet.setBackground(Ui.topShape(Ui.WHITE, Ui.dp(context, 24)));
        sheet.setPadding(0, 0, 0, 0);
        FrameLayout.LayoutParams slp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
        root.addView(sheet, slp);

        LinearLayout head = Ui.row(context);
        head.setPadding(Ui.dp(context, 18), Ui.dp(context, 14), Ui.dp(context, 10), Ui.dp(context, 6));
        TextView title = Ui.title(context, "评论", 17);
        head.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        TextView close = Ui.text(context, "关闭", 12, Ui.MUTED, false);
        close.setPadding(Ui.dp(context, 10), Ui.dp(context, 6), Ui.dp(context, 4), Ui.dp(context, 6));
        close.setOnClickListener(v -> dismiss());
        head.addView(close);
        sheet.addView(head);
        sheet.addView(Ui.divider(context));

        listBox = Ui.column(context);
        listBox.setPadding(Ui.dp(context, 16), Ui.dp(context, 6), Ui.dp(context, 16), Ui.dp(context, 8));
        ScrollView sc = new ScrollView(context);
        sc.setVerticalScrollBarEnabled(false);
        sc.addView(listBox);
        sheet.addView(sc, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(context, 230)));
        loadComments();

        sheet.addView(Ui.divider(context));
        LinearLayout bar = Ui.row(context);
        bar.setPadding(Ui.dp(context, 8), Ui.dp(context, 7), Ui.dp(context, 8), Ui.dp(context, 7));
        FrameLayout emoji = icon(LineIcon.EMOJI, v -> toggleEmoji());
        bar.addView(emoji, Ui.lp(Ui.dp(context, 38), Ui.dp(context, 40)));
        input = Ui.field(context, "说点什么…");
        input.setBackground(Ui.shape(Ui.SOFT, Ui.dp(context, 18)));
        input.setPadding(Ui.dp(context, 14), 0, Ui.dp(context, 14), 0);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        LinearLayout.LayoutParams ilp = Ui.lp(0, Ui.dp(context, 40), 1);
        ilp.leftMargin = Ui.dp(context, 4); ilp.rightMargin = Ui.dp(context, 6);
        bar.addView(input, ilp);
        TextView send = Ui.text(context, "发送", 12.5f, Color.WHITE, true);
        send.setGravity(Gravity.CENTER);
        send.setBackground(Ui.ripple(Ui.GREEN, Ui.dp(context, 20)));
        send.setPadding(Ui.dp(context, 12), 0, Ui.dp(context, 12), 0);
        bar.addView(send, Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT, Ui.dp(context, 40)));
        send.setOnClickListener(v -> send());
        final TextView sendRef = send;
        send.setEnabled(false);
        send.setAlpha(0.45f);
        input.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {
                boolean on = s != null && s.toString().trim().length() > 0;
                sendRef.setEnabled(on);
                sendRef.setAlpha(on ? 1f : 0.45f);
            }
            @Override public void afterTextChanged(android.text.Editable s) {}
        });
        input.setOnFocusChangeListener((v, hasFocus) -> { if (hasFocus) hideEmoji(); });
        sheet.addView(bar);

        emojiPanel = buildEmoji();
        emojiPanel.setVisibility(View.GONE);
        sheet.addView(emojiPanel, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(context, 178)));

        dialog.setContentView(root);
        Window w = dialog.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            w.setGravity(Gravity.BOTTOM);
            w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE | WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN);
            w.setDimAmount(0f);
        }
        dialog.show();
        root.setAlpha(0f);
        sheet.setTranslationY(Ui.dp(context, 260));
        root.animate().alpha(1f).setDuration(240).start();
        sheet.animate().translationY(0f).setDuration(320)
            .setInterpolator(new android.view.animation.DecelerateInterpolator(1.6f)).start();
    }

    private FrameLayout icon(int mode, View.OnClickListener click) {
        FrameLayout f = new FrameLayout(context);
        f.setBackground(Ui.ripple(Ui.SOFT, Ui.dp(context, 12)));
        LineIcon ic = new LineIcon(context); ic.setMode(mode); ic.setIconColor(Ui.INK);
        f.addView(ic, new FrameLayout.LayoutParams(Ui.dp(context, 20), Ui.dp(context, 20), Gravity.CENTER));
        f.setOnClickListener(click);
        return f;
    }

    private void loadComments() {
        listBox.removeAllViews();
        JSONArray comments = moment.optJSONArray("comments");
        if (comments == null) comments = new JSONArray();
        if (comments.length() == 0) {
            TextView empty = Ui.text(context, "还没有评论，来坐第一排", 12, Ui.MUTED, false);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, Ui.dp(context, 72), 0, Ui.dp(context, 72));
            listBox.addView(empty);
            return;
        }
        for (int i = 0; i < comments.length(); i++) {
            JSONObject c = comments.optJSONObject(i); if (c == null) continue;
            LinearLayout row = Ui.row(context);
            row.setPadding(0, Ui.dp(context, 7), 0, Ui.dp(context, 7));
            FrameLayout av = new FrameLayout(context);
            av.setBackground(Ui.shape(0xFFE7DEFF, Ui.dp(context, 999)));
            TextView a = Ui.text(context, "O", 12, Ui.GREEN_DARK, true); a.setGravity(Gravity.CENTER);
            av.addView(a, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            String avUrl = c.optString("user_avatar", "");
            if (avUrl.isEmpty()) {
                JSONObject au = c.optJSONObject("author");
                if (au != null) avUrl = au.optString("avatar", "");
            }
            if (avUrl.isEmpty()) avUrl = Avatars.of(c.optInt("user_id", 0));
            if (!avUrl.isEmpty()) {
                android.widget.ImageView portrait = new android.widget.ImageView(context);
                portrait.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
                av.addView(portrait, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
                ImageLoader.load(avUrl, portrait);
            }
            row.addView(av, Ui.lp(Ui.dp(context, 30), Ui.dp(context, 30)));
            LinearLayout col = Ui.column(context); col.setPadding(Ui.dp(context, 10), 0, 0, 0);
            TextView name = Ui.text(context, c.optString("user_name", "OVO 用户"), 11.5f, Ui.GREEN_DARK, true);
            col.addView(name);
            TextView text = Ui.text(context, c.optString("content", ""), 13, Ui.INK, false);
            text.setPadding(0, Ui.dp(context, 2), 0, 0);
            col.addView(text);
            row.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            TextView like = MIcon.make(context, "heart", 15, Ui.MUTED);
            like.setPadding(Ui.dp(context, 8), 0, 0, 0);
            row.addView(like);
            listBox.addView(row);
        }
    }

    private void toggleEmoji() {
        if (emojiOpen) { hideEmoji(); input.requestFocus(); showKeyboard(); }
        else {
            hideKeyboard();
            emojiPanel.setVisibility(View.VISIBLE);
            emojiOpen = true;
            sheet.post(() -> { });
        }
    }

    private void hideEmoji() {
        if (emojiPanel != null) emojiPanel.setVisibility(View.GONE);
        emojiOpen = false;
    }

    private LinearLayout buildEmoji() {
        LinearLayout panel = Ui.column(context);
        panel.setBackgroundColor(Ui.SOFT);
        GridLayout grid = new GridLayout(context);
        grid.setColumnCount(8);
        grid.setPadding(Ui.dp(context, 6), Ui.dp(context, 6), Ui.dp(context, 6), Ui.dp(context, 6));
        for (String e : EMOJIS) {
            TextView t = Ui.text(context, e, 21, Ui.INK, false);
            t.setGravity(Gravity.CENTER);
            t.setBackground(Ui.ripple(Color.TRANSPARENT, Ui.dp(context, 8)));
            t.setOnClickListener(v -> {
                int s = input.getSelectionStart();
                input.getText().insert(s, e);
            });
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = Ui.dp(context, 42); lp.height = Ui.dp(context, 38);
            grid.addView(t, lp);
        }
        ScrollView sc = new ScrollView(context);
        sc.addView(grid);
        panel.addView(sc, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        TextView del = Ui.text(context, "⌫  删除", 11, Ui.MUTED, false);
        del.setGravity(Gravity.CENTER);
        del.setPadding(0, Ui.dp(context, 6), 0, Ui.dp(context, 6));
        del.setOnClickListener(v -> {
            int s = input.getSelectionStart();
            if (s > 0) input.getText().delete(s - 1, s);
        });
        panel.addView(del, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(context, 30)));
        return panel;
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) context.getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(input.getWindowToken(), 0);
        input.clearFocus();
    }

    private void showKeyboard() {
        InputMethodManager imm = (InputMethodManager) context.getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) imm.showSoftInput(input, InputMethodManager.SHOW_IMPLICIT);
    }

    private void send() {
        String text = input.getText().toString().trim();
        if (text.isEmpty()) return;
        JSONArray comments = moment.optJSONArray("comments");
        if (comments == null) comments = new JSONArray();
        JSONObject c = new JSONObject();
        try {
            c.put("user_name", App.myName());
            c.put("content", text);
            c.put("ts", System.currentTimeMillis() / 1000);
            comments.put(c);
            moment.put("comments", comments);
        } catch (Exception ignored) {}
        input.setText("");
        loadComments();
        if (listener != null) listener.onComment(text);
        String mid = moment.optString("id", "");
        if (!mid.isEmpty() && !App.guest) {
            JSONObject body = new JSONObject();
            try { body.put("moment_id", mid); body.put("content", text); } catch (Exception ignored) {}
            Api.post("/comment", body, (j, e) -> {});
        }
    }

    private void dismiss() {
        if (dialog == null) return;
        sheet.animate().translationY(Ui.dp(context, 260)).setDuration(220)
            .setInterpolator(new android.view.animation.AccelerateInterpolator()).start();
        sheet.postDelayed(() -> { if (dialog != null) dialog.dismiss(); }, 210);
    }
}
