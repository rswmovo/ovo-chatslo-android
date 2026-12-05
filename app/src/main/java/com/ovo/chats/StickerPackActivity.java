package com.ovo.chats;

import android.widget.ImageView;
import android.widget.LinearLayout;
import org.json.JSONArray;
import org.json.JSONObject;

public class StickerPackActivity extends PageBase {
    private JSONObject pack;
    private LinearLayout box;

    @Override protected void onBuild() {
        String raw = getIntent().getStringExtra("pack");
        try { pack = new JSONObject(raw == null ? "{}" : raw); } catch (Exception e) { pack = new JSONObject(); }
        setTitle2(pack.optString("name", "表情包"));
        box = Ui.column(this);
        body.addView(box);
        JSONArray items = pack.optJSONArray("items");
        if (items == null || items.length() == 0) { box.addView(hint("这个表情包是空的")); return; }
        LinearLayout line = Ui.row(this);
        LinearLayout wrap = Ui.column(this);
        for (int i = 0; i < items.length(); i++) {
            JSONObject s = items.optJSONObject(i);
            if (s == null) continue;
            ImageView iv = new ImageView(this);
            iv.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 12)));
            int size = Ui.dp(this, 76);
            LinearLayout.LayoutParams lp = Ui.lp(size, size);
            lp.rightMargin = Ui.dp(this, 8);
            lp.bottomMargin = Ui.dp(this, 8);
            line.addView(iv, lp);
            ImageLoader.load(s.optString("url", ""), iv);
            final String url = s.optString("url", "");
            iv.setOnClickListener(v -> startActivity(new android.content.Intent(this, PhotoBrowserActivity.class)
                    .putExtra("url", url)));
            if ((i + 1) % 4 == 0) { wrap.addView(line); line = Ui.row(this); }
        }
        if (line.getChildCount() > 0) wrap.addView(line);
        box.addView(wrap);
    }
}
