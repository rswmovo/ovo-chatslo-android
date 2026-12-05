package com.ovo.chats;

import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import org.json.JSONArray;
import org.json.JSONObject;

public class StickerStoreActivity extends PageBase {
    private LinearLayout grid;

    @Override protected void onBuild() {
        setTitle2("表情商店");
        body.addView(hint("点表情即可复制链接，长按预览大图。"));
        grid = Ui.column(this);
        body.addView(grid);
        load();
    }

    private void load() {
        Api.get("/sticker_list", (json, error) -> {
            grid.removeAllViews();
            if (json == null) { grid.addView(hint(error == null ? "加载失败" : error)); return; }
            JSONArray packs = Api.arr(json, "packs");
            JSONArray singles = Api.arr(json, "stickers");
            if (packs.length() > 0) {
                grid.addView(section("表情包"));
                for (int i = 0; i < packs.length(); i++) {
                    JSONObject pk = packs.optJSONObject(i);
                    if (pk == null) continue;
                    grid.addView(card(row(pk.optString("name", "表情合集"),
                            pk.optInt("count", 0) + " 个表情 · " + pk.optString("authorName", "官方"),
                            () -> startActivity(new android.content.Intent(this, StickerPackActivity.class)
                                    .putExtra("pack", pk.toString())))));
                }
            }
            if (singles.length() > 0) {
                grid.addView(section("单个表情"));
                LinearLayout rowBox = Ui.row(this);
                rowBox.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout wrap = Ui.column(this);
                LinearLayout line = Ui.row(this);
                int per = 4;
                for (int i = 0; i < singles.length(); i++) {
                    JSONObject s = singles.optJSONObject(i);
                    if (s == null) continue;
                    ImageView iv = new ImageView(this);
                    iv.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 12)));
                    int size = Ui.dp(this, 72);
                    LinearLayout.LayoutParams lp = Ui.lp(size, size);
                    lp.rightMargin = Ui.dp(this, 8);
                    lp.bottomMargin = Ui.dp(this, 8);
                    line.addView(iv, lp);
                    ImageLoader.load(s.optString("url", ""), iv);
                    final String url = s.optString("url", "");
                    iv.setOnClickListener(v -> {
                        android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                        cm.setPrimaryClip(android.content.ClipData.newPlainText("sticker", url));
                        ToastCompat.show(this, "表情链接已复制");
                    });
                    if ((i + 1) % per == 0) { wrap.addView(line); line = Ui.row(this); }
                }
                if (line.getChildCount() > 0) wrap.addView(line);
                grid.addView(wrap);
            }
            if (packs.length() == 0 && singles.length() == 0) grid.addView(hint("还没有上架的表情"));
        });
    }
}
