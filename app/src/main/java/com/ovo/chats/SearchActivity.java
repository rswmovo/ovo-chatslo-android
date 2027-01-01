package com.ovo.chats;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/** 搜索：用户 + 帖子 */
public class SearchActivity extends Activity {
    private LinearLayout results;
    private EditText input;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Window w = getWindow();
        w.setStatusBarColor(Color.TRANSPARENT);
        w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);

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
        head.addView(Ui.title(this, "搜索", 18), new LinearLayout.LayoutParams(0, -2, 1f));

        input = Ui.field(this, "搜人、搜帖子");
        input.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 20)));
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 44));
        ilp.leftMargin = Ui.dp(this, 16);
        ilp.rightMargin = Ui.dp(this, 16);
        col.addView(input, ilp);
        input.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) { search(s.toString().trim()); }
            public void afterTextChanged(Editable s) {}
        });

        ScrollView scroll = new ScrollView(this);
        col.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
        results = Ui.column(this);
        results.setPadding(Ui.dp(this, 16), Ui.dp(this, 10), Ui.dp(this, 16), Ui.dp(this, 20));
        scroll.addView(results);
    }

    private int seq = 0;

    private void search(final String q) {
        results.removeAllViews();
        if (q.isEmpty()) return;
        final int mySeq = ++seq;
        postTip("正在翻查帖子…");
        Api.get("/users", (json, error) -> {
            if (json == null || mySeq != seq) return;
            JSONArray users = json.optJSONArray("users");
            if (users != null) {
                int shown = 0;
                for (int i = 0; i < users.length(); i++) {
                    JSONObject u = users.optJSONObject(i);
                    if (u == null) continue;
                    String name = u.optString("name", "");
                    if (!name.toLowerCase().contains(q.toLowerCase())) continue;
                    results.addView(userRow(u));
                    shown++;
                }
                if (shown > 0) results.addView(sectionTitle("用户"));
            }
            searchPosts(q, mySeq, 1, 0);
        });
    }

    /** 帖子搜索：服务端没有搜索接口，按页翻论坛列表在本地匹配，最多翻 25 页 */
    private void searchPosts(final String q, final int mySeq, final int page, final int scanned) {
        if (mySeq != seq) return;
        Api.get("/forum_posts?page=" + page + "&size=20", (json, error) -> {
            if (mySeq != seq) return;
            if (error != null || json == null) { finishSearch(scanned); return; }
            JSONArray posts = json.optJSONArray("posts");
            int total = scanned;
            if (posts != null) {
                String lower = q.toLowerCase();
                for (int i = 0; i < posts.length(); i++) {
                    JSONObject p = posts.optJSONObject(i);
                    if (p == null) continue;
                    total++;
                    String hay = (p.optString("text", "") + " " + p.optString("name", "")
                            + " " + p.optJSONArray("tags")).toLowerCase();
                    if (hay.contains(lower)) results.addView(postRow(p));
                }
            }
            boolean more = posts != null && posts.length() > 0 && json.optBoolean("hasMore", false);
            if (more && page < 25) searchPosts(q, mySeq, page + 1, total);
            else finishSearch(total);
        });
    }

    private void finishSearch(int scanned) {
        if (scanned <= 0) { postTip("没有找到，换个词试试"); return; }
        postTip("翻查了 " + scanned + " 条帖子");
    }

    private void postTip(String s) {
        TextView t = Ui.text(this, s, 12, Ui.MUTED, false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(this, 8);
        results.addView(t, lp);
    }

    private View postRow(final JSONObject p) {
        LinearLayout row = Ui.column(this);
        row.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 14)));
        row.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
        rlp.bottomMargin = Ui.dp(this, 8);
        row.setLayoutParams(rlp);
        row.addView(Ui.text(this, p.optString("text", ""), 13, Ui.INK, false));
        row.addView(Ui.text(this, p.optString("name", ""), 11, Ui.MUTED, false));
        row.setOnClickListener(v -> {
            Intent it = new Intent(this, ForumDetailActivity.class);
            it.putExtra("post", p.toString());
            startActivity(it);
        });
        return row;
    }

    private View sectionTitle(String s) {
        TextView t = Ui.text(this, s, 13, Ui.MUTED, true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = Ui.dp(this, 14);
        lp.bottomMargin = Ui.dp(this, 6);
        t.setLayoutParams(lp);
        return t;
    }

    private View userRow(JSONObject u) {
        LinearLayout row = Ui.row(this);
        row.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 8));
        int uid = u.optInt("id", 0);
        String name = u.optString("name", "用户");
        TextView av = Ui.text(this, name.isEmpty() ? "?" : name.substring(0, 1), 15, Ui.GREEN, true);
        av.setGravity(Gravity.CENTER);
        av.setBackground(Ui.shape(0xFFE7DEFF, Ui.dp(this, 20)));
        row.addView(av, new LinearLayout.LayoutParams(Ui.dp(this, 40), Ui.dp(this, 40)));
        LinearLayout who = Ui.column(this);
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(0, -2, 1f);
        wlp.leftMargin = Ui.dp(this, 10);
        row.addView(who, wlp);
        who.addView(Ui.text(this, name, 15, Ui.INK, true));
        who.addView(Ui.text(this, u.optString("signature", ""), 11, Ui.MUTED, false));
        row.setOnClickListener(v -> {
            Intent it = new Intent(this, ProfileActivity.class);
            it.putExtra("uid", uid);
            startActivity(it);
        });
        return row;
    }
}
