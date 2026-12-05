package com.ovo.chats;

import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.JSONObject;

public class AnnouncementActivity extends PageBase {
    private LinearLayout box;

    @Override protected void onBuild() {
        setTitle2("公告");
        box = Ui.column(this);
        body.addView(box);
        load();
    }

    private void load() {
        Api.get("/announcement", (json, error) -> {
            box.removeAllViews();
            if (json == null) { box.addView(hint(error == null ? "加载失败" : error)); return; }
            JSONObject n = Api.obj(json, "notice");
            String text = n == null ? "" : n.optString("text", "");
            if (text.isEmpty()) { box.addView(hint("暂无公告")); return; }
            LinearLayout c = Ui.column(this);
            c.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 18)));
            c.setPadding(Ui.dp(this, 18), Ui.dp(this, 18), Ui.dp(this, 18), Ui.dp(this, 18));
            TextView t = Ui.text(this, text, 14, Ui.INK, false);
            t.setLineSpacing(Ui.dp(this, 5), 1f);
            c.addView(t);
            String by = n.optString("author", "");
            if (!by.isEmpty()) {
                TextView meta = Ui.text(this, by + " · " + LGTime.string(n.optLong("ts", 0)), 11, Ui.MUTED, false);
                meta.setPadding(0, Ui.dp(this, 10), 0, 0);
                c.addView(meta);
            }
            box.addView(c);
        });
    }
}
