package com.ovo.chats;

import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONObject;

public class AddFriendActivity extends PageBase {
    private EditText search;
    private LinearLayout result;
    private JSONArray all = new JSONArray();

    @Override protected void onBuild() {
        setTitle2("加好友");
        search = new EditText(this);
        search.setHint("搜索昵称或 UID");
        search.setSingleLine(true);
        search.setTextSize(14);
        search.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 14)));
        search.setPadding(Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 16), Ui.dp(this, 12));
        body.addView(search, Ui.lp(-1, Ui.dp(this, 48)));
        search.addTextChangedListener(new android.text.TextWatcher() {
            public void afterTextChanged(android.text.Editable s) { render(); }
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {}
        });
        result = Ui.column(this);
        body.addView(result);
        Api.get("/users", (json, error) -> {
            if (json == null) return;
            all = Api.arr(json, "users");
            render();
        });
    }

    private void render() {
        result.removeAllViews();
        String q = search.getText().toString().trim().toLowerCase();
        int shown = 0;
        for (int i = 0; i < all.length(); i++) {
            JSONObject u = all.optJSONObject(i);
            if (u == null) continue;
            String name = u.optString("name", "");
            int uid = u.optInt("id", 0);
            if (!q.isEmpty() && !name.toLowerCase().contains(q) && !String.valueOf(uid).contains(q)) continue;
            if (seen(uid)) continue;
            shown++;
            if (shown > 40) break;
            LinearLayout row = Ui.row(this);
            row.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
            row.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 14)));
            LinearLayout.LayoutParams lp = Ui.lp(-1, -2);
            lp.bottomMargin = Ui.dp(this, 8);
            row.setLayoutParams(lp);
            CircleImageView av = new CircleImageView(this);
            av.setBackground(Ui.shape(Ui.GREEN, Ui.dp(this, 20)));
            row.addView(av, Ui.lp(Ui.dp(this, 40), Ui.dp(this, 40)));
            ImageLoader.load(u.optString("avatar", ""), av);
            LinearLayout col = Ui.column(this);
            col.addView(Ui.text(this, name, 14, Ui.INK, true));
            col.addView(Ui.text(this, "UID " + uid, 11, Ui.MUTED, false));
            LinearLayout.LayoutParams clp = Ui.lp(0, -2, 1f);
            clp.leftMargin = Ui.dp(this, 10);
            row.addView(col, clp);
            row.setOnClickListener(v -> startActivity(new android.content.Intent(this, ProfileActivity.class).putExtra("uid", uid)));
            if (!isMe(u)) {
                TextView add = Ui.text(this, "添加", 13, Ui.GREEN_DARK, true);
                row.addView(add);
                final int target = uid;
                add.setOnClickListener(v -> {
                    try {
                        JSONObject b = new JSONObject();
                        b.put("to", target);
                        Api.post("/friend_req", b, (j2, e2) -> ToastCompat.show(this,
                                e2 == null && Api.ok(j2) ? "请求已发送" : Api.error(j2, "发送失败")));
                    } catch (Exception ignored) {}
                });
            }
            result.addView(row);
        }
        if (shown == 0) result.addView(hint("没有找到这个人"));
    }

    private boolean seen(int uid) { return uid == App.myId(); }
    private boolean isMe(JSONObject u) { return u.optInt("id", 0) == App.myId(); }
}
