package com.ovo.chats;

import android.content.Intent;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/** 我收藏的帖子 */
public class ForumFavActivity extends PageBase {

    private LinearLayout box;

    @Override protected void onBuild() {
        attachForumTabs(1);
        setTitle2("我的收藏");
        ScrollView scroll = new ScrollView(this);
        scroll.setClipToPadding(false);
        scroll.setPadding(0, 0, 0, Ui.dp(this, 24));
        body.addView(scroll, Ui.lp(-1, 0, 1f));
        box = Ui.column(this);
        box.setPadding(Ui.dp(this, 16), Ui.dp(this, 4), Ui.dp(this, 16), 0);
        scroll.addView(box);
    }

    @Override protected void onResume() { super.onResume(); render(); }

    private void render() {
        box.removeAllViews();
        JSONArray arr = ForumFav.list(this);
        if (arr.length() == 0) {
            TextView empty = Ui.text(this, "还没有收藏的帖子", 13, Ui.MUTED, false);
            empty.setGravity(Gravity.CENTER);
            box.addView(empty, Ui.lp(-1, Ui.dp(this, 160)));
            return;
        }
        for (int i = arr.length() - 1; i >= 0; i--) {
            JSONObject p = arr.optJSONObject(i);
            if (p == null) continue;
            LinearLayout card = Ui.column(this);
            card.setPadding(Ui.dp(this, 14), Ui.dp(this, 13), Ui.dp(this, 14), Ui.dp(this, 13));
            card.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 18)));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.bottomMargin = Ui.dp(this, 10);
            card.addView(cardRow(p));
            box.addView(card, lp);
        }
    }

    private View cardRow(final JSONObject p) {
        LinearLayout row = Ui.row(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout col = Ui.column(this);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, -2, 1f);
        col.addView(Ui.text(this, p.optString("name", "用户"), 13, Ui.GREEN_DARK, true));
        TextView text = Ui.text(this, p.optString("text", ""), 14.5f, Ui.INK, false);
        text.setMaxLines(3);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-1, -2);
        tlp.topMargin = Ui.dp(this, 4);
        col.addView(text, tlp);
        row.addView(col, clp);
        TextView del = MIcon.make(this, "bookmark.fill", 18, Ui.GREEN);
        del.setGravity(Gravity.CENTER);
        del.setPadding(Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8));
        row.addView(del);
        del.setOnClickListener(v -> {
            ForumFav.toggle(this, p);
            render();
        });
        row.setOnClickListener(v -> {
            Intent it = new Intent(this, ForumDetailActivity.class);
            it.putExtra("post", p.toString());
            startActivity(it);
        });
        return row;
    }
}