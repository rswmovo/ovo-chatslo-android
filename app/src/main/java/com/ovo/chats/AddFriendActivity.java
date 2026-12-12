package com.ovo.chats;

import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONObject;

/** 加好友：搜索昵称或 UID，下方实时出结果，点添加发请求 */
public class AddFriendActivity extends PageBase {
    private EditText search;
    private LinearLayout results;
    private JSONArray people = new JSONArray();
    private java.util.HashSet<Integer> sent = new java.util.HashSet<>();

    @Override protected void onBuild() {
        setTitle2("添加好友");
        search = Ui.field(this, "搜索昵称或 UID");
        body.addView(search, Ui.lp(-1, Ui.dp(this, 46)));
        results = Ui.column(this);
        LinearLayout.LayoutParams rlp = Ui.lp(-1, -2);
        rlp.topMargin = Ui.dp(this, 12);
        body.addView(results, rlp);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { render(); }
            @Override public void afterTextChanged(Editable s) {}
        });
        load();
    }

    private void load() {
        Api.get("/users", (json, error) -> {
            if (json == null) return;
            JSONArray arr = Api.arr(json, "users");
            if (arr.length() == 0) arr = Api.arr(json, "data");
            people = arr;
            render();
        });
    }

    private void render() {
        results.removeAllViews();
        String q = search.getText().toString().trim().toLowerCase();
        if (q.isEmpty()) {
            results.addView(Ui.text(this, "输入昵称或 UID 搜索用户", 13, Ui.MUTED, false));
            return;
        }
        int shown = 0;
        for (int i = 0; i < people.length(); i++) {
            JSONObject u = people.optJSONObject(i);
            if (u == null) continue;
            int uid = u.optInt("id", 0);
            if (uid <= 0 || uid == App.myId()) continue;
            String name = u.optString("name", "");
            if (!q.isEmpty() && !name.toLowerCase().contains(q) && !String.valueOf(uid).contains(q)) continue;
            if (shown >= 40) break;
            shown++;
            results.addView(rowOf(u, uid, name));
        }
        if (shown == 0) results.addView(Ui.text(this, "没有匹配的用户", 13, Ui.MUTED, false));
    }

    private LinearLayout rowOf(JSONObject u, int uid, String name) {
        LinearLayout row = Ui.row(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 8));

        CircleImageView av = new CircleImageView(this);
        av.setBackground(Ui.shape(0xFFEDE7FF, Ui.dp(this, 20)));
        String avUrl = u.optString("avatar", "");
        if (avUrl.isEmpty()) avUrl = Avatars.of(uid);
        if (!avUrl.isEmpty()) ImageLoader.load(avUrl, av);
        row.addView(av, Ui.lp(Ui.dp(this, 40), Ui.dp(this, 40)));

        LinearLayout col = Ui.column(this);
        col.addView(Ui.text(this, name.isEmpty() ? ("用户 " + uid) : name, 15, Ui.INK, true));
        col.addView(Ui.text(this, "UID " + uid, 11, Ui.MUTED, false));
        LinearLayout.LayoutParams clp = Ui.lp(0, -2, 1f);
        clp.leftMargin = Ui.dp(this, 10);
        row.addView(col, clp);

        boolean already = sent.contains(uid);
        TextView add = Ui.text(this, already ? "已发送" : "添加", 12.5f, already ? Ui.MUTED : 0xFFFFFFFF, true);
        add.setGravity(Gravity.CENTER);
        add.setBackground(Ui.shape(already ? Ui.SOFT : Ui.GREEN, Ui.dp(this, 16)));
        add.setPadding(Ui.dp(this, 14), Ui.dp(this, 7), Ui.dp(this, 14), Ui.dp(this, 7));
        add.setOnClickListener(v -> {
            if (sent.contains(uid)) return;
            send(uid, add);
        });
        row.addView(add);
        return row;
    }

    private void send(int uid, TextView btn) {
        try {
            JSONObject b = new JSONObject();
            b.put("to", uid);
            b.put("msg", "");
            Api.post("/friend_req", b, (json, error) -> {
                boolean ok = error == null && Api.ok(json);
                ToastCompat.show(this, ok ? "请求已发送" : Api.error(json, "发送失败"));
                if (ok) {
                    sent.add(uid);
                    btn.setText("已发送");
                    btn.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 16)));
                    btn.setTextColor(Ui.MUTED);
                }
            });
        } catch (Exception ignored) {}
    }
}
