package com.ovo.chats;

import android.app.Activity;
import android.app.AlertDialog;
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
    private TextView clearRow;
    private ImageView avatar, coverPhoto;
    private LinearLayout actionBox, pointsCard, momentsBox;
    private TextView momentsCount;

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

        /* 清除这个好友的本地聊天记录：两级确认才动手 */
        clearRow = Ui.text(this, "清除聊天记录", 13, Ui.MUTED, false);
        clearRow.setGravity(Gravity.CENTER);
        clearRow.setPadding(Ui.dp(this, 16), Ui.dp(this, 10), Ui.dp(this, 16), Ui.dp(this, 10));
        clearRow.setBackground(Ui.ripple(Ui.SOFT, Ui.dp(this, 18)));
        LinearLayout.LayoutParams crlp = new LinearLayout.LayoutParams(-2, -2);
        crlp.topMargin = Ui.dp(this, 12);
        clearRow.setLayoutParams(crlp);
        clearRow.setOnClickListener(v -> askClearHistory());
        clearRow.setVisibility(View.GONE);
        actionBox.addView(clearRow);

        LinearLayout mhead = Ui.row(this);
        mhead.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams mhlp = new LinearLayout.LayoutParams(-1, -2);
        mhlp.topMargin = Ui.dp(this, 26);
        body.addView(mhead, mhlp);
        mhead.addView(Ui.text(this, "动态", 16, Ui.INK, true), new LinearLayout.LayoutParams(0, -2, 1f));
        momentsCount = Ui.text(this, "", 11.5f, Ui.MUTED, false);
        mhead.addView(momentsCount);

        momentsBox = Ui.column(this);
        LinearLayout.LayoutParams mblp = new LinearLayout.LayoutParams(-1, -2);
        mblp.topMargin = Ui.dp(this, 8);
        body.addView(momentsBox, mblp);

        load();
        loadMoments();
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
                clearRow.setVisibility(View.VISIBLE);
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

    /** 两级确认：说明影响范围 → 再确认一次才真删 */
    private void askClearHistory() {
        new AlertDialog.Builder(this)
                .setTitle("清除聊天记录")
                .setMessage("只清空本机和这个好友的聊天记录，对方那边不受影响，服务器也不删。")
                .setNegativeButton("取消", null)
                .setPositiveButton("继续", (d, w) -> askClearHistoryAgain())
                .show();
    }

    private void askClearHistoryAgain() {
        new AlertDialog.Builder(this)
                .setTitle("再确认一次")
                .setMessage("清除后本机看不到和他的历史消息；再进会话会从服务器重新拉一份。")
                .setNegativeButton("取消", null)
                .setPositiveButton("清除", (d, w) -> {
                    ConversationCleaner.clear(uid, 0);
                    ToastCompat.show(this, "聊天记录已清除");
                })
                .show();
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


    /** 资料页动态：拉全站动态，只留这个人的 */
    private void loadMoments() {
        if (App.guest) { renderMoments(new JSONArray()); return; }
        Api.get("/moments", (json, error) -> {
            JSONArray all = json == null ? new JSONArray() : Api.arr(json, "moments");
            JSONArray mine = new JSONArray();
            for (int i = 0; i < all.length(); i++) {
                JSONObject m = all.optJSONObject(i);
                if (m == null) continue;
                JSONObject author = m.optJSONObject("author");
                int aid = author != null ? author.optInt("id", 0) : m.optInt("uid", 0);
                if (aid == uid) mine.put(m);
            }
            renderMoments(mine);
        });
    }

    private void renderMoments(JSONArray list) {
        if (momentsBox == null) return;
        momentsBox.removeAllViews();
        momentsCount.setText(list.length() > 0 ? list.length() + " 条" : "");
        if (list.length() == 0) {
            TextView empty = Ui.text(this, "还没有发过动态", 12.5f, Ui.MUTED, false);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, Ui.dp(this, 22), 0, Ui.dp(this, 22));
            momentsBox.addView(empty);
            return;
        }
        for (int i = 0; i < list.length() && i < 30; i++) {
            JSONObject m = list.optJSONObject(i);
            if (m == null) continue;
            LinearLayout card = Ui.column(this);
            card.setBackground(Ui.shape(Ui.WHITE, Ui.dp(this, 16)));
            card.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-1, -2);
            clp.bottomMargin = Ui.dp(this, 8);
            TextView bodyText = Ui.text(this, m.optString("content", ""), 13.5f, Ui.INK, false);
            bodyText.setMaxLines(4);
            bodyText.setEllipsize(android.text.TextUtils.TruncateAt.END);
            card.addView(bodyText);
            TextView time = Ui.text(this, LGTime.string(m.optLong("ts", 0)), 11, Ui.MUTED, false);
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-2, -2);
            tlp.topMargin = Ui.dp(this, 6);
            card.addView(time, tlp);
            momentsBox.addView(card, clp);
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