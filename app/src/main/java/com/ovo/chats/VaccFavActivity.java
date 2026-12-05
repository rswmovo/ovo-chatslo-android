package com.ovo.chats;

import android.content.Intent;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONObject;

public class VaccFavActivity extends PageBase {
    private LinearLayout box;

    @Override protected void onBuild() {
        setTitle2("收藏的视频");
        box = Ui.column(this);
        body.addView(box);
        Api.get("/vfav_list", (json, error) -> {
            if (json == null) { box.addView(hint(error == null ? "加载失败" : error)); return; }
            JSONArray arr = Api.arr(json, "moments");
            if (arr.length() == 0) { box.addView(hint("还没有收藏")); return; }
            for (int i = 0; i < arr.length(); i++) {
                JSONObject m = arr.optJSONObject(i);
                if (m == null) continue;
                JSONObject video = Api.obj(m, "video");
                String url = video == null ? "" : video.optString("url", "");
                TextView tv = Ui.text(this, m.optString("content", "视频"), 14, Ui.INK, true);
                LinearLayout card = Ui.column(this);
                card.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 16)));
                card.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 14));
                card.addView(tv);
                card.addView(Ui.text(this, "作者 " + m.optString("authorName", "—"), 11, Ui.MUTED, false));
                LinearLayout.LayoutParams lp = Ui.lp(-1, -2);
                lp.bottomMargin = Ui.dp(this, 8);
                card.setLayoutParams(lp);
                card.setOnClickListener(v -> startActivity(new Intent(this, VideoPlayerActivity.class)
                        .putExtra("url", url).putExtra("title", m.optString("authorName", "视频"))));
                box.addView(card);
            }
        });
    }
}
