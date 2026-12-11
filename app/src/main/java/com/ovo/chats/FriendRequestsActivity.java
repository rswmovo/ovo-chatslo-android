package com.ovo.chats;

import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/** 好友请求 */
public class FriendRequestsActivity extends PageBase {

    private LinearLayout box;

    @Override protected void onBuild() {
        setTitle2("好友请求");
        box = Ui.column(this);
        body.addView(box);
    }

    @Override protected void onResume() { super.onResume(); load(); }

    private void load() {
        box.removeAllViews();
        Api.get("/friend_reqs", (json, error) -> {
            box.removeAllViews();
            if (json == null) {
                box.addView(hint("连不上服务器，下拉重进试试"));
                return;
            }
            JSONArray arr = Api.arr(json, "requests");
            if (arr.length() == 0) {
                TextView empty = Ui.text(this, "没有新的好友请求", 13, Ui.MUTED, false);
                empty.setGravity(Gravity.CENTER);
                box.addView(empty, Ui.lp(-1, Ui.dp(this, 160)));
                return;
            }
            for (int i = 0; i < arr.length(); i++) {
                JSONObject r = arr.optJSONObject(i);
                if (r == null) continue;
                box.addView(row(r));
            }
        });
    }

    private LinearLayout row(JSONObject r) {
        final int from = r.optInt("from", 0);
        JSONObject u = r.optJSONObject("user");
        LinearLayout card = Ui.row(this);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12));
        card.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 16)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(this, 8);
        card.setLayoutParams(lp);

        CircleImageView av = new CircleImageView(this);
        av.setBackground(Ui.shape(0xFFE7DEFF, Ui.dp(this, 22)));
        card.addView(av, Ui.lp(Ui.dp(this, 44), Ui.dp(this, 44)));
        if (u != null) ImageLoader.load(u.optString("avatar", ""), av);

        LinearLayout col = Ui.column(this);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, -2, 1f);
        clp.leftMargin = Ui.dp(this, 12);
        col.addView(Ui.text(this, u == null ? ("UID " + from) : u.optString("name", "用户"), 15, Ui.INK, true));
        String msg = r.optString("msg", "");
        col.addView(Ui.text(this, msg.isEmpty() ? "请求加你为好友" : msg, 12, Ui.MUTED, false));
        card.addView(col, clp);

        TextView accept = Ui.pill(this, "接受", Ui.GREEN, 0xFFFFFFFF);
        card.addView(accept, Ui.lp(Ui.dp(this, 62), Ui.dp(this, 34)));
        accept.setOnClickListener(v -> respond("/friend_accept", from, "已添加"));
        TextView reject = MIcon.make(this, "xmark", 16, Ui.MUTED);
        reject.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams rlp = Ui.lp(Ui.dp(this, 34), Ui.dp(this, 34));
        rlp.leftMargin = Ui.dp(this, 4);
        card.addView(reject, rlp);
        reject.setOnClickListener(v -> respond("/friend_reject", from, "已拒绝"));
        return card;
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