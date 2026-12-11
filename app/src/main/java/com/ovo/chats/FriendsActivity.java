package com.ovo.chats;

import android.content.Intent;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONObject;

public class FriendsActivity extends PageBase {
    private LinearLayout reqBox, friendBox;

    @Override protected void onBuild() {
        setTitle2("好友");
        FriendBg.apply(this, rootCol);
        android.widget.TextView add = MIcon.make(this, "person.badge.plus", 20, 0xFFFFFFFF);
        add.setGravity(Gravity.CENTER);
        add.setBackground(Ui.ripple(Ui.GREEN, Ui.dp(this, 20)));
        body.addView(add, Ui.lp(-1, Ui.dp(this, 44)));
        add.setOnClickListener(v -> startActivity(new Intent(this, AddFriendActivity.class)));

        body.addView(section("新的好友"));
        reqBox = Ui.column(this);
        body.addView(reqBox);
        body.addView(section("我的好友"));
        friendBox = Ui.column(this);
        body.addView(friendBox);
        load();
    }

    @Override protected void onResume() {
        super.onResume();
        FriendBg.apply(this, rootCol);
        load();
    }

    private void load() {
        Api.get("/friend_reqs", (json, error) -> {
            reqBox.removeAllViews();
            if (json == null) return;
            JSONArray arr = Api.arr(json, "requests");
            if (arr.length() == 0) { reqBox.addView(hint("没有新的请求")); return; }
            for (int i = 0; i < arr.length(); i++) {
                JSONObject r = arr.optJSONObject(i);
                if (r == null) continue;
                final int from = r.optInt("from", 0);
                JSONObject u = r.optJSONObject("user");
                LinearLayout row = Ui.row(this);
                row.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
                row.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 14)));
                LinearLayout.LayoutParams lp = Ui.lp(-1, -2);
                lp.bottomMargin = Ui.dp(this, 8);
                row.setLayoutParams(lp);
                row.addView(Ui.text(this, u == null ? ("UID " + from) : u.optString("name", "用户"), 14, Ui.INK, true), Ui.lp(0, -2, 1f));
                TextView accept = Ui.text(this, "接受", 13, Ui.GREEN_DARK, true);
                TextView reject = Ui.text(this, "拒绝", 13, Ui.MUTED, true);
                LinearLayout.LayoutParams rp = Ui.lp(-2, -2);
                rp.leftMargin = Ui.dp(this, 14);
                row.addView(accept);
                row.addView(reject, rp);
                accept.setOnClickListener(v -> respond("/friend_accept", from, "已添加"));
                reject.setOnClickListener(v -> respond("/friend_reject", from, "已拒绝"));
                reqBox.addView(row);
            }
        });
        Api.get("/friends", (json, error) -> {
            friendBox.removeAllViews();
            if (json == null) return;
            JSONArray arr = Api.arr(json, "friends");
            if (arr.length() == 0) { friendBox.addView(hint("还没有好友，点上面加一个")); return; }
            java.util.TreeMap<String, java.util.List<JSONObject>> groups = new java.util.TreeMap<>();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject u = arr.optJSONObject(i);
                if (u == null) continue;
                int uid = u.optInt("id", 0);
                String shown = Remarks.get(this, uid, u.optString("name", "用户"));
                String key = Pinyin.initial(shown);
                if (!groups.containsKey(key)) groups.put(key, new java.util.ArrayList<>());
                groups.get(key).add(u);
            }
            if (groups.containsKey("#")) {
                java.util.List<JSONObject> rest = groups.remove("#");
                groups.put("#", rest);
            }
            for (java.util.Map.Entry<String, java.util.List<JSONObject>> e : groups.entrySet()) {
                TextView head = Ui.text(this, e.getKey(), 12, Ui.MUTED, true);
                head.setPadding(Ui.dp(this, 6), Ui.dp(this, 12), 0, Ui.dp(this, 4));
                friendBox.addView(head);
                for (JSONObject u : e.getValue()) {
                    final int uid = u.optInt("id", 0);
                    LinearLayout row = Ui.row(this);
                    row.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
                    row.setBackground(Ui.ripple(0x00000000, Ui.dp(this, 14)));
                    LinearLayout.LayoutParams lp = Ui.lp(-1, -2);
                    lp.bottomMargin = Ui.dp(this, 8);
                    row.setLayoutParams(lp);
                    CircleImageView av = new CircleImageView(this);
                    av.setBackground(Ui.shape(Ui.GREEN, Ui.dp(this, 20)));
                    row.addView(av, Ui.lp(Ui.dp(this, 40), Ui.dp(this, 40)));
                    ImageLoader.load(u.optString("avatar", ""), av);
                    LinearLayout col = Ui.column(this);
                    final String realName = u.optString("name", "用户");
                    TextView n = Ui.text(this, Remarks.get(this, uid, realName), 14, Ui.INK, true);
                    TextView sy = Ui.text(this, u.optString("signature", "UID " + uid), 11, Ui.MUTED, false);
                    col.addView(n);
                    col.addView(sy);
                    LinearLayout.LayoutParams clp = Ui.lp(0, -2, 1f);
                    clp.leftMargin = Ui.dp(this, 10);
                    row.addView(col, clp);
                    row.setOnClickListener(v -> startActivity(new Intent(this, ProfileActivity.class).putExtra("uid", uid)));
                    row.setOnLongClickListener(v -> { remarkDialog(uid, realName); return true; });
                    friendBox.addView(row);
                }
            }
        });
    }

    private void remarkDialog(int uid, String original) {
        final android.widget.EditText input = Ui.field(this, "给个备注名");
        input.setText(Remarks.raw(this, uid));
        FrameLayout wrap = new FrameLayout(this);
        wrap.setPadding(Ui.dp(this, 20), Ui.dp(this, 8), Ui.dp(this, 20), 0);
        wrap.addView(input, new FrameLayout.LayoutParams(-1, Ui.dp(this, 48)));
        new android.app.AlertDialog.Builder(this)
                .setTitle("备注 " + original)
                .setView(wrap)
                .setNegativeButton("取消", null)
                .setNeutralButton("清除", (d, w) -> { Remarks.set(this, uid, ""); load(); })
                .setPositiveButton("保存", (d, w) -> { Remarks.set(this, uid, input.getText().toString()); load(); })
                .show();
    }

    private void respond(String path, int from, String msg) {
        try {
            JSONObject b = new JSONObject();
            b.put("from", from);
            Api.post(path, b, (json, error) -> {
                ToastCompat.show(this, error == null && Api.ok(json) ? msg : "操作失败");
                load();
            });
        } catch (Exception ignored) {}
    }
}
