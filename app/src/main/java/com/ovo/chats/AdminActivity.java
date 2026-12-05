package com.ovo.chats;

import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONObject;

public class AdminActivity extends PageBase {
    private LinearLayout box;

    @Override protected void onBuild() {
        setTitle2("管理员");
        box = Ui.column(this);
        body.addView(box);
        load();
    }

    private void load() {
        Api.get("/admin_list", (json, error) -> {
            box.removeAllViews();
            if (json == null || !Api.ok(json)) {
                box.addView(hint(error != null ? error : Api.error(json, "仅管理员可访问")));
                return;
            }
            JSONArray videos = Api.arr(json, "videos");
            JSONArray comments = Api.arr(json, "comments");
            box.addView(section("视频 · " + videos.length() + " 条"));
            for (int i = 0; i < videos.length(); i++) {
                JSONObject v = videos.optJSONObject(i);
                if (v == null) continue;
                box.addView(item("视频 #" + v.optInt("id", 0), v.optString("author", "") + "：" + v.optString("content", ""),
                        v.optInt("id", 0), "video"));
            }
            box.addView(section("评论 · " + comments.length() + " 条"));
            for (int i = 0; i < comments.length(); i++) {
                JSONObject c = comments.optJSONObject(i);
                if (c == null) continue;
                box.addView(item("评论", c.optString("author", "") + "：" + c.optString("content", ""),
                        0, "comment"));
            }
            box.addView(hint("点右侧“下架”可移除违规内容；封禁请在用户主页操作。"));
        });
    }

    private View item(String title, String desc, int videoId, String kind) {
        LinearLayout card = Ui.column(this);
        card.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 16)));
        card.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        LinearLayout.LayoutParams lp = Ui.lp(-1, -2);
        lp.bottomMargin = Ui.dp(this, 8);
        card.setLayoutParams(lp);
        LinearLayout top = Ui.row(this);
        top.addView(Ui.text(this, title, 13, Ui.INK, true), Ui.lp(0, -2, 1f));
        if (videoId > 0) {
            TextView down = Ui.text(this, "下架", 12, Ui.DANGER, true);
            top.addView(down);
            down.setOnClickListener(v -> takedown(videoId));
        }
        card.addView(top);
        TextView d = Ui.text(this, desc, 12, Ui.MUTED, false);
        d.setMaxLines(3);
        card.addView(d);
        return card;
    }

    private void takedown(int id) {
        try {
            JSONObject b = new JSONObject();
            b.put("kind", "video");
            b.put("id", String.valueOf(id));
            Api.post("/admin_takedown", b, (json, error) -> {
                ToastCompat.show(this, error == null && Api.ok(json) ? "已下架" : "操作失败");
                load();
            });
        } catch (Exception ignored) {}
    }
}
