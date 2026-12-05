package com.ovo.chats;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/** 视频/动态评论区，含 UP 标识与作者置顶 */
public class CommentsActivity extends Activity {
    private JSONObject moment;
    private LinearLayout list;
    private TextView title;
    private EditText input;
    private String replyCid = "", replyName = "";

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Window w = getWindow();
        w.setStatusBarColor(Color.TRANSPARENT);
        w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        try { moment = new JSONObject(getIntent().getStringExtra("moment")); } catch (Exception e) { moment = new JSONObject(); }

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.TRANSPARENT);

        LinearLayout sheet = Ui.column(this);
        sheet.setBackground(Ui.shape(Ui.CREAM, Ui.dp(this, 28)));
        FrameLayout.LayoutParams slp = new FrameLayout.LayoutParams(-1, -1);
        slp.topMargin = Ui.dp(this, 90);
        sheet.setOnApplyWindowInsetsListener((v, insets) -> {
            v.setPadding(0, 0, 0, 0);
            return insets;
        });

        LinearLayout head = Ui.row(this);
        head.setPadding(Ui.dp(this, 20), Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 8));
        sheet.addView(head);
        title = Ui.title(this, "评论", 18);
        head.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView close = MIcon.make(this, "xmark", 17, Ui.MUTED);
        close.setGravity(Gravity.CENTER);
        head.addView(close, new LinearLayout.LayoutParams(Ui.dp(this, 34), Ui.dp(this, 34)));
        close.setOnClickListener(v -> finish());

        ScrollView scroll = new ScrollView(this);
        sheet.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
        list = Ui.column(this);
        list.setPadding(Ui.dp(this, 20), 0, Ui.dp(this, 20), Ui.dp(this, 12));
        scroll.addView(list);

        LinearLayout bar = Ui.row(this);
        bar.setPadding(Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 14));
        sheet.addView(bar);
        input = Ui.field(this, "说点什么…");
        input.setTextSize(14);
        input.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 20)));
        bar.addView(input, new LinearLayout.LayoutParams(0, Ui.dp(this, 42), 1f));
        TextView send = Ui.pill(this, "发送", Ui.GREEN, Color.WHITE);
        LinearLayout.LayoutParams splp = new LinearLayout.LayoutParams(Ui.dp(this, 64), Ui.dp(this, 42));
        splp.leftMargin = Ui.dp(this, 8);
        bar.addView(send, splp);
        send.setOnClickListener(v -> submit());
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

        root.addView(sheet, slp);
        setContentView(root);
        render();
    }

    private void render() {
        list.removeAllViews();
        JSONArray comments = moment.optJSONArray("comments");
        if (comments == null || comments.length() == 0) {
            TextView empty = Ui.text(this, "还没有评论，来发第一条", 13, Ui.MUTED, false);
            empty.setGravity(Gravity.CENTER);
            list.addView(empty, new LinearLayout.LayoutParams(-1, Ui.dp(this, 160)));
            return;
        }
        title.setText("评论 · " + comments.length());
        int authorId = moment.optInt("user_id", 0);
        for (int i = 0; i < comments.length(); i++) {
            JSONObject c = comments.optJSONObject(i);
            if (c != null) list.addView(commentRow(c, authorId));
        }
    }

    private View commentRow(JSONObject c, int authorId) {
        LinearLayout row = Ui.row(this);
        row.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 10));
        row.setGravity(Gravity.TOP);

        String rawName = c.optString("user_name", "");
        if (rawName.isEmpty()) {
            JSONObject a = c.optJSONObject("author");
            if (a != null) rawName = a.optString("name", "用户");
        }
        int commentUid = c.optInt("user_id", 0);
        if (commentUid <= 0) { JSONObject a2 = c.optJSONObject("author"); if (a2 != null) commentUid = a2.optInt("id", 0); }
        final String name = Remarks.get(this, commentUid, rawName);
        ImageView av = new ImageView(this);
        av.setBackground(Ui.shape(0xFFE7DEFF, Ui.dp(this, 18)));
        Ui.circle(av);
        row.addView(av, new LinearLayout.LayoutParams(Ui.dp(this, 36), Ui.dp(this, 36)));

        LinearLayout body = Ui.column(this);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(0, -2, 1f);
        blp.leftMargin = Ui.dp(this, 10);
        row.addView(body, blp);

        LinearLayout nameRow = Ui.row(this);
        body.addView(nameRow);
        if (c.optBoolean("pinned", false)) {
            TextView pin = Ui.text(this, "置顶 ", 10, Ui.GREEN, true);
            nameRow.addView(pin);
        }
        nameRow.addView(Ui.text(this, name.isEmpty() ? "用户" : name, 12, Ui.GREEN, true));
        if (authorId > 0 && c.optInt("user_id", 0) == authorId) {
            TextView up = Ui.text(this, " UP ", 9, Color.WHITE, true);
            up.setBackground(Ui.shape(0xFFF0303D, Ui.dp(this, 3)));
            LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(-2, -2);
            ulp.leftMargin = Ui.dp(this, 4);
            nameRow.addView(up, ulp);
        }
        TextView text = Ui.text(this, c.optString("content", ""), 14, Ui.INK, false);
        text.setLineSpacing(Ui.dp(this, 2), 1f);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-1, -2);
        tlp.topMargin = Ui.dp(this, 4);
        body.addView(text, tlp);
        final JSONObject target = c;
        if (authorId > 0 && authorId == App.myId()) {
            row.setOnLongClickListener(v -> {
                boolean pinned = target.optBoolean("pinned", false);
                new android.app.AlertDialog.Builder(this)
                        .setItems(new String[]{pinned ? "取消置顶" : "置顶评论"}, (d, w) -> pinComment(target, !pinned))
                        .show();
                return true;
            });
        }
        LinearLayout foot = Ui.row(this);
        foot.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(-1, -2);
        flp.topMargin = Ui.dp(this, 4);
        body.addView(foot, flp);
        foot.addView(Ui.text(this, LGTime.string(c.optLong("ts", 0)), 10, Ui.MUTED, false));
        if (!c.optString("reply_name", "").isEmpty()) {
            TextView to = Ui.text(this, "  回复 @" + c.optString("reply_name", ""), 10, Ui.MUTED, false);
            foot.addView(to);
        }

        TextView gap = new TextView(this);
        foot.addView(gap, new LinearLayout.LayoutParams(0, 1, 1f));

        final String cid = c.optString("cid", "").isEmpty() ? c.optString("id", "") : c.optString("cid", "");
        final int likeCount = c.optJSONArray("likes") == null ? 0 : c.optJSONArray("likes").length();
        final boolean liked0 = c.optJSONArray("likes") != null && containsLike(c.optJSONArray("likes"));
        final TextView like = MIconText.like(this, liked0, likeCount);
        like.setPadding(Ui.dp(this, 8), Ui.dp(this, 2), Ui.dp(this, 8), Ui.dp(this, 2));
        foot.addView(like);
        like.setOnClickListener(v -> toggleLike(c, cid, like));

        TextView reply = Ui.text(this, "回复", 11, Ui.MUTED, false);
        reply.setPadding(Ui.dp(this, 8), Ui.dp(this, 2), Ui.dp(this, 2), Ui.dp(this, 2));
        foot.addView(reply);
        reply.setOnClickListener(v -> {
            replyCid = cid;
            replyName = name;
            input.setHint("回复：");
            input.requestFocus();
            android.view.inputmethod.InputMethodManager im = (android.view.inputmethod.InputMethodManager)
                    getSystemService(android.content.Context.INPUT_METHOD_SERVICE);
            im.showSoftInput(input, 0);
        });
        return row;
    }

    private boolean containsLike(JSONArray likes) {
        int me = App.myId();
        for (int i = 0; i < likes.length(); i++) if (likes.optInt(i, 0) == me) return true;
        return false;
    }

    private void toggleLike(JSONObject c, String cid, TextView view) {
        try {
            JSONObject body = new JSONObject();
            body.put("moment_id", moment.optInt("id", 0));
            body.put("comment_id", cid);
            Api.post("/comment_like", body, (json, error) -> {
                if (error != null || json == null || !Api.ok(json)) { ToastCompat.show(this, "操作失败"); return; }
                JSONArray likes = c.optJSONArray("likes");
                if (likes == null) likes = new JSONArray();
                boolean wasLiked = containsLike(likes);
                JSONArray next = new JSONArray();
                int me = App.myId();
                for (int i = 0; i < likes.length(); i++) {
                    int id = likes.optInt(i, 0);
                    if (!wasLiked || id != me) next.put(id);
                }
                if (!wasLiked) next.put(me);
                try { c.put("likes", next); } catch (Exception ignored) {}
                int n = json.optInt("count", next.length());
                if (n < 0) n = 0;
                boolean now = !wasLiked;
                view.setText(MIconText.text(this, now, n));
                view.setTextColor(now ? 0xFFF0303D : Ui.MUTED);
            });
        } catch (Exception ignored) {}
    }

    private void pinComment(JSONObject c, boolean pin) {
        try {
            JSONObject body = new JSONObject();
            body.put("moment_id", moment.optInt("id", 0));
            String cid = c.optString("cid", "");
            if (cid.isEmpty()) cid = c.optString("id", "");
            body.put("cid", pin ? cid : "");
            Api.post("/comment_pin", body, (json, error) -> {
                if (error != null || !Api.ok(json)) { ToastCompat.show(this, "置顶失败"); return; }
                ToastCompat.show(this, pin ? "已置顶" : "已取消置顶");
                refreshComments();
            });
        } catch (Exception ignored) {}
    }

    private void refreshComments() {
        Api.get("/moments", (json, error) -> {
            if (json == null) return;
            JSONArray all = json.optJSONArray("moments");
            if (all == null) return;
            for (int i = 0; i < all.length(); i++) {
                JSONObject m = all.optJSONObject(i);
                if (m != null && m.optInt("id", 0) == moment.optInt("id", 0)) {
                    moment = m;
                    render();
                    return;
                }
            }
        });
    }

    private void submit() {
        String text = input.getText().toString().trim();
        if (text.isEmpty()) return;
        try {
            JSONObject body = new JSONObject();
            body.put("moment_id", moment.optInt("id", 0));
            body.put("content", text);
            if (!replyCid.isEmpty()) body.put("comment_id", replyCid);
            input.setText("");
            input.setHint("说点什么…");
            final boolean isReply = !replyCid.isEmpty();
            replyCid = ""; replyName = "";
            Api.post(isReply ? "/comment_reply" : "/comment", body, (json, error) -> {
                if (error != null) { ToastCompat.show(this, error); return; }
                if (!Api.ok(json)) { ToastCompat.show(this, Api.error(json, "发送失败")); return; }
                JSONObject created = json.optJSONObject("comment");
                JSONArray arr = moment.optJSONArray("comments");
                if (arr == null) arr = new JSONArray();
                if (created != null) {
                    if (created.optInt("user_id", 0) == 0) {
                        try {
                            created.put("user_id", App.myId());
                            created.put("user_name", App.myName());
                        } catch (Exception ignored) {}
                    }
                    arr.put(created);
                }
                try { moment.put("comments", arr); } catch (Exception ignored) {}
                render();
            });
        } catch (Exception ignored) {}
    }
}