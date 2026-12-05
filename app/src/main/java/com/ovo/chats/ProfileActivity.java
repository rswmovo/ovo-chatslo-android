package com.ovo.chats;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/** 用户主页 / 视频号主页 */
public class ProfileActivity extends Activity {
    private int uid;
    private LinearLayout grid, statsRow;
    private TextView nameLabel, signLabel, followBtn;
    private ImageView avatar;
    private boolean following = false;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        uid = getIntent().getIntExtra("uid", 0);
        if (uid <= 0) uid = App.myId();
        Window w = getWindow();
        w.setStatusBarColor(Color.TRANSPARENT);
        w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);

        LinearLayout col = Ui.column(this);
        col.setBackgroundColor(Ui.CREAM);
        setContentView(col);

        LinearLayout head = Ui.row(this);
        head.setPadding(Ui.dp(this, 16), Ui.dp(this, 40), Ui.dp(this, 16), Ui.dp(this, 4));
        col.addView(head);
        TextView back = MIcon.make(this, "back", 26, Ui.INK);
        back.setGravity(Gravity.CENTER);
        head.addView(back, new LinearLayout.LayoutParams(Ui.dp(this, 36), Ui.dp(this, 36)));
        back.setOnClickListener(v -> finish());
        head.addView(Ui.title(this, "个人主页", 17), new LinearLayout.LayoutParams(0, -2, 1f));

        ScrollView scroll = new ScrollView(this);
        scroll.setClipToPadding(false);
        scroll.setPadding(0, 0, 0, Ui.dp(this, 24));
        col.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
        LinearLayout body = Ui.column(this);
        body.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 16), 0);
        scroll.addView(body);

        LinearLayout card = Ui.row(this);
        card.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 22)));
        card.setPadding(Ui.dp(this, 16), Ui.dp(this, 18), Ui.dp(this, 16), Ui.dp(this, 18));
        body.addView(card);

        avatar = new ImageView(this);
        avatar.setBackground(Ui.shape(0xFFE7DEFF, Ui.dp(this, 34)));
        Ui.circle(avatar);
        card.addView(avatar, new LinearLayout.LayoutParams(Ui.dp(this, 68), Ui.dp(this, 68)));

        LinearLayout who = Ui.column(this);
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(0, -2, 1f);
        wlp.leftMargin = Ui.dp(this, 14);
        card.addView(who, wlp);
        nameLabel = Ui.text(this, "加载中…", 20, Ui.INK, true);
        who.addView(nameLabel);
        signLabel = Ui.text(this, "", 12, Ui.MUTED, false);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        slp.topMargin = Ui.dp(this, 4);
        who.addView(signLabel, slp);

        followBtn = Ui.pill(this, "关注", Ui.GREEN, Color.WHITE);
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(Ui.dp(this, 76), Ui.dp(this, 34));
        card.addView(followBtn, flp);
        followBtn.setVisibility(uid == App.myId() ? View.GONE : View.VISIBLE);
        followBtn.setOnClickListener(v -> toggleFollow());

        statsRow = Ui.row(this);
        LinearLayout.LayoutParams stlp = new LinearLayout.LayoutParams(-1, -2);
        stlp.topMargin = Ui.dp(this, 14);
        body.addView(statsRow, stlp);

        TextView works = Ui.text(this, "作品", 16, Ui.INK, true);
        LinearLayout.LayoutParams wklp = new LinearLayout.LayoutParams(-1, -2);
        wklp.topMargin = Ui.dp(this, 18);
        body.addView(works, wklp);

        grid = Ui.column(this);
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(-1, -2);
        glp.topMargin = Ui.dp(this, 10);
        body.addView(grid, glp);

        load();
    }

    private void load() {
        Api.get("/profile?id=" + uid, (json, error) -> {
            if (json == null) return;
            JSONObject u = json.optJSONObject("user");
            if (u == null) return;
            nameLabel.setText(u.optString("name", "用户"));
            String sign = u.optString("signature", "");
            signLabel.setText(sign.isEmpty() ? "这个人很安静" : sign);
            String av = u.optString("avatar", "");
            if (!av.isEmpty()) ImageLoader.load(av, avatar);
        });
        Api.get("/vacc_of?id=" + uid, (json, error) -> {
            if (json == null) return;
            JSONObject acc = json.optJSONObject("account");
            if (acc != null) {
                String name = acc.optString("name", "");
                if (!name.isEmpty()) nameLabel.setText(name);
                String bio = acc.optString("bio", "");
                if (!bio.isEmpty()) signLabel.setText(bio);
                String av = acc.optString("avatar", "");
                if (!av.isEmpty()) ImageLoader.load(av, avatar);
            }
            following = json.optBoolean("isFollowing", false);
            refreshFollow();
            statsRow.removeAllViews();
            statsRow.addView(stat("关注", json.optInt("following", 0)), new LinearLayout.LayoutParams(0, -2, 1f));
            statsRow.addView(stat("粉丝", json.optInt("followers", 0)), new LinearLayout.LayoutParams(0, -2, 1f));
        });
        Api.get("/videos_of?id=" + uid, (json, error) -> {
            if (json == null) return;
            renderGrid(json.optJSONArray("moments"));
        });
    }

    private View stat(String label, int value) {
        LinearLayout box = Ui.column(this);
        box.setGravity(Gravity.CENTER);
        box.addView(Ui.text(this, String.valueOf(value), 18, Ui.INK, true));
        TextView l = Ui.text(this, label, 11, Ui.MUTED, false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.topMargin = Ui.dp(this, 2);
        box.addView(l, lp);
        return box;
    }

    private void refreshFollow() {
        followBtn.setText(following ? "已关注" : "关注");
        followBtn.setBackground(Ui.shape(following ? Ui.SOFT : Ui.GREEN, Ui.dp(this, 17)));
        followBtn.setTextColor(following ? Ui.INK : Color.WHITE);
    }

    private void toggleFollow() {
        try {
            JSONObject body = new JSONObject();
            body.put("uid", uid);
            Api.post("/follow", body, (json, error) -> {
                if (error != null || !Api.ok(json)) { ToastCompat.show(this, "操作失败"); return; }
                following = json.optBoolean("following", !following);
                refreshFollow();
            });
        } catch (Exception ignored) {}
    }

    private void renderGrid(JSONArray moments) {
        grid.removeAllViews();
        if (moments == null || moments.length() == 0) {
            TextView empty = Ui.text(this, "还没有作品", 13, Ui.MUTED, false);
            empty.setGravity(Gravity.CENTER);
            grid.addView(empty, new LinearLayout.LayoutParams(-1, Ui.dp(this, 120)));
            return;
        }
        LinearLayout row = null;
        for (int i = 0; i < moments.length(); i++) {
            if (i % 3 == 0) {
                row = Ui.row(this);
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
                rlp.bottomMargin = Ui.dp(this, 8);
                grid.addView(row, rlp);
            }
            final JSONObject m = moments.optJSONObject(i);
            FrameLayout cell = new FrameLayout(this);
            cell.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 12)));
            ImageView iv = new ImageView(this);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setClipToOutline(true);
            Ui.circle(iv);
            JSONObject video = m != null ? m.optJSONObject("video") : null;
            String thumb = video != null ? video.optString("thumb", "") : "";
            if (thumb.isEmpty() && m != null) thumb = m.optString("image", "");
            if (!thumb.isEmpty()) ImageLoader.load(thumb, iv);
            cell.addView(iv, new FrameLayout.LayoutParams(-1, -1));
            TextView cnt = MIcon.make(this, "play.fill", 13, Color.WHITE);
            cnt.setGravity(Gravity.CENTER);
            cnt.setShadowLayer(Ui.dp(this, 4), 0, 1, 0x99000000);
            FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(-2, -2);
            clp.gravity = Gravity.BOTTOM | Gravity.END;
            clp.rightMargin = Ui.dp(this, 6);
            clp.bottomMargin = Ui.dp(this, 4);
            cell.addView(cnt, clp);
            LinearLayout.LayoutParams cellLp = new LinearLayout.LayoutParams(0, Ui.dp(this, 112), 1f);
            cellLp.rightMargin = Ui.dp(this, 8);
            row.addView(cell, cellLp);
            if (m != null) cell.setOnClickListener(v -> {
                String url = video != null ? video.optString("url", "") : "";
                if (url.isEmpty()) return;
                Intent it = new Intent(this, VideoPlayerActivity.class);
                it.putExtra("url", url);
                it.putExtra("title", m.optString("content", "视频"));
                it.putExtra("moment", m.toString());
                startActivity(it);
            });
        }
    }
}