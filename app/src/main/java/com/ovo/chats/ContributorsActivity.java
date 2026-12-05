package com.ovo.chats;

import android.view.Gravity;
import android.widget.LinearLayout;
import org.json.JSONArray;
import org.json.JSONObject;

public class ContributorsActivity extends PageBase {
    private LinearLayout box;

    @Override protected void onBuild() {
        setTitle2("贡献者");
        box = Ui.column(this);
        body.addView(box);
        Api.get("/contributors", (json, error) -> {
            if (json == null) { box.addView(hint(error == null ? "加载失败" : error)); return; }
            JSONArray arr = Api.arr(json, "list");
            if (arr.length() == 0) { box.addView(hint("暂无贡献者")); return; }
            for (int i = 0; i < arr.length(); i++) {
                JSONObject c = arr.optJSONObject(i);
                if (c == null) continue;
                LinearLayout row = Ui.row(this);
                row.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
                row.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 14)));
                LinearLayout.LayoutParams lp = Ui.lp(-1, -2);
                lp.bottomMargin = Ui.dp(this, 8);
                row.setLayoutParams(lp);
                CircleImageView av = new CircleImageView(this);
                av.setBackground(Ui.shape(Ui.GREEN, Ui.dp(this, 22)));
                row.addView(av, Ui.lp(Ui.dp(this, 44), Ui.dp(this, 44)));
                ImageLoader.load(c.optString("avatar", ""), av);
                LinearLayout col = Ui.column(this);
                col.addView(Ui.text(this, c.optString("name", "贡献者"), 14, Ui.INK, true));
                col.addView(Ui.text(this, c.optString("role", c.optString("desc", "")), 11, Ui.MUTED, false));
                LinearLayout.LayoutParams clp = Ui.lp(0, -2, 1f);
                clp.leftMargin = Ui.dp(this, 10);
                row.addView(col, clp);
                box.addView(row);
            }
        });
    }
}
