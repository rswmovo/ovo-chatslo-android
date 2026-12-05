package com.ovo.chats;

import android.widget.LinearLayout;
import org.json.JSONArray;
import org.json.JSONObject;

public class BlockListActivity extends PageBase {
    private LinearLayout box;

    @Override protected void onBuild() {
        setTitle2("黑名单");
        box = Ui.column(this);
        body.addView(box);
        load();
    }

    private void load() {
        Api.get("/blocks", (json, error) -> {
            box.removeAllViews();
            if (json == null) { box.addView(hint(error == null ? "加载失败" : error)); return; }
            JSONArray arr = Api.arr(json, "blocks");
            if (arr.length() == 0) { box.addView(hint("黑名单为空")); return; }
            for (int i = 0; i < arr.length(); i++) {
                final int uid = arr.optInt(i, 0);
                if (uid == 0) continue;
                LinearLayout r = Ui.row(this);
                r.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14));
                r.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 16)));
                LinearLayout.LayoutParams lp = Ui.lp(-1, -2);
                lp.bottomMargin = Ui.dp(this, 8);
                r.setLayoutParams(lp);
                r.addView(Ui.text(this, "UID " + uid, 14, Ui.INK, true), Ui.lp(0, -2, 1f));
                android.widget.TextView btn = Ui.text(this, "解除", 13, Ui.GREEN_DARK, true);
                r.addView(btn);
                btn.setOnClickListener(v -> {
                    try {
                        JSONObject b = new JSONObject();
                        b.put("uid", uid);
                        Api.post("/unblock", b, (j2, e2) -> { toastDone(j2, "已解除"); load(); });
                    } catch (Exception ignored) {}
                });
                box.addView(r);
            }
        });
    }

    private void toastDone(JSONObject j, String msg) {
        ToastCompat.show(this, j != null && Api.ok(j) ? msg : "操作失败");
    }
}
