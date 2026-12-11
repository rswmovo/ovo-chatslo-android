package com.ovo.chats;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/** 个人主页：头像、名字、简介、积分，居中排列 */
public class ProfileActivity extends Activity {

    private int uid;
    private TextView nameLabel, signLabel, pointsLabel, actionBtn;
    private ImageView avatar, coverPhoto;
    private LinearLayout actionBox, pointsCard;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        uid = getIntent().getIntExtra("uid", 0);
        if (uid <= 0) uid = App.myId();
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Ui.CREAM);
        setContentView(root);

        /* 封面：头像模糊铺底 + 主色叠加 + 底部融进底色 */
        FrameLayout cover = new FrameLayout(this);
        cover.setBackgroundColor(Ui.BUBBLE_ME);
        final ImageView coverPhoto = new ImageView(this);
        coverPhoto.setScaleType(ImageView.ScaleType.CENTER_CROP);
        cover.addView(coverPhoto, new FrameLayout.LayoutParams(-1, -1));
        View coverTint = new View(this);
        coverTint.setBackgroundColor(0x666D4CC8);
        cover.addView(coverTint, new FrameLayout.LayoutParams(-1, -1));
        View coverFade = new View(this);
        coverFade.setBackground(new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0x00F9F6FE, 0xB3F9F6FE, Ui.CREAM}));
        FrameLayout.LayoutParams flp = new FrameLayout.LayoutParams(-1, Ui.dp(this, 110));
        flp.gravity = Gravity.BOTTOM;
        cover.addView(coverFade, flp);
        root.addView(cover, new FrameLayout.LayoutParams(-1, Ui.dp(this, 232)));

        LinearLayout col = Ui.column(this);
        col.setBackgroundColor(Color.TRANSPARENT);
        root.addView(col, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout head = Ui.row(this);
        head.setPadding(Ui.dp(this, 16), Ui.dp(this, 40), Ui.dp(this, 16), Ui.dp(this, 4));
        col.addView(head);
        TextView back = MIcon.make(this, "back", 26, 0xFFFFFFFF);
        back.setGravity(Gravity.CENTER);
        head.addView(back, new LinearLayout.LayoutParams(Ui.dp(this, 36), Ui.dp(this, 36)));
        back.setOnClickListener(v -> finish());
        head.addView(Ui.text(this, "个人主页", 17, 0xFFFFFFFF, true), new LinearLayout.LayoutParams(0, -2, 1f));

        ScrollView scroll = new ScrollView(this);
        scroll.setClipToPadding(false);
        col.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));

        LinearLayout body = Ui.column(this);
        body.setGravity(Gravity.CENTER_HORIZONTAL);
        body.setPadding(Ui.dp(this, 24), 0, Ui.dp(this, 24), Ui.dp(this, 32));
        scroll.addView(body);

        FrameLayout avatarRing = new FrameLayout(this);
        avatarRing.setBackground(Ui.shape(0xFFFFFFFF, Ui.dp(this, 47)));
        avatar = new ImageView(this);
        avatar.setBackground(Ui.shape(0xFFE7DEFF, Ui.dp(this, 44)));
        Ui.circle(avatar);
        FrameLayout.LayoutParams albp = new FrameLayout.LayoutParams(Ui.dp(this, 88), Ui.dp(this, 88));
        albp.gravity = Gravity.CENTER;
        avatarRing.addView(avatar, albp);
        LinearLayout.LayoutParams ringLp = new LinearLayout.LayoutParams(Ui.dp(this, 94), Ui.dp(this, 94));
        ringLp.topMargin = Ui.dp(this, 152);
        body.addView(avatarRing, ringLp);

        nameLabel = Ui.text(this, "加载中…", 21, Ui.INK, true);
        nameLabel.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(-1, -2);
        nlp.topMargin = Ui.dp(this, 14);
        body.addView(nameLabel, nlp);

        signLabel = Ui.text(this, "", 13, Ui.MUTED, false);
        signLabel.setGravity(Gravity.CENTER);
        signLabel.setLineSpacing(Ui.dp(this, 3), 1f);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        slp.topMargin = Ui.dp(this, 6);
        body.addView(signLabel, slp);

        pointsCard = Ui.row(this);
        pointsCard.setGravity(Gravity.CENTER_VERTICAL);
        pointsCard.setPadding(Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 16), Ui.dp(this, 12));
        pointsCard.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 18)));
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(-2, -2);
        plp.topMargin = Ui.dp(this, 18);
        body.addView(pointsCard, plp);
        TextView coinIcon = MIcon.make(this, "star.fill", 16, Ui.GREEN);
        coinIcon.setGravity(Gravity.CENTER);
        pointsCard.addView(coinIcon, Ui.lp(Ui.dp(this, 20), Ui.dp(this, 20)));
        pointsLabel = Ui.text(this, "积分 0", 14, Ui.INK, true);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-2, -2);
        clp.leftMargin = Ui.dp(this, 8);
        pointsCard.addView(pointsLabel, clp);

        actionBox = Ui.column(this);
        actionBox.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(-1, -2);
        alp.topMargin = Ui.dp(this, 20);
        body.addView(actionBox, alp);
        actionBtn = Ui.pill(this, "加好友", Ui.GREEN, Color.WHITE);
        actionBtn.setGravity(Gravity.CENTER);
        actionBox.addView(actionBtn, Ui.lp(Ui.dp(this, 168), Ui.dp(this, 44)));

        load();
    }

    private void checkFriendThenShow() {
        Api.get("/friends", (json, error) -> {
            if (json == null || error != null) return;
            JSONArray arr = Api.arr(json, "friends");
            boolean friend = false;
            for (int i = 0; i < arr.length(); i++) {
                JSONObject u = arr.optJSONObject(i);
                if (u != null && u.optInt("id", 0) == uid) { friend = true; break; }
            }
            if (friend) {
                actionBtn.setText("发消息");
                actionBtn.setOnClickListener(v -> {
                    android.content.Intent it = new android.content.Intent(this, ChatActivity.class);
                    it.putExtra("peer", uid);
                    startActivity(it);
                });
            } else {
                actionBtn.setText("加好友");
                actionBtn.setOnClickListener(v -> addFriend());
            }
        });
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
            if (!av.isEmpty()) {
                ImageLoader.load(av, avatar);
                ImageLoader.loadBlurred(av, coverPhoto);
            }
        });
        if (uid == App.myId()) {
            Api.get("/coin_my", (json, error) -> {
                if (json == null) return;
                pointsLabel.setText("积分 " + json.optInt("coins", 0));
            });
            actionBox.setVisibility(View.GONE);
        } else {
            /* 别人积分服务端不公开，整块不显示 */
            pointsCard.setVisibility(View.GONE);
            actionBox.setVisibility(View.VISIBLE);
            actionBtn.setText("加好友");
            actionBtn.setOnClickListener(v -> addFriend());
            checkFriendThenShow();
        }
    }

    private void addFriend() {
        try {
            JSONObject body = new JSONObject();
            body.put("to", uid);
            Api.post("/friend_req", body, (json, error) -> {
                boolean ok = error == null && Api.ok(json);
                ToastCompat.show(this, ok ? "好友请求已发送" : Api.error(json, "发送失败"));
                if (ok) { actionBtn.setText("已发送"); actionBtn.setEnabled(false); }
            });
        } catch (Exception ignored) {}
    }
}