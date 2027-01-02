package com.ovo.chats;

import android.content.Intent;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/** 帖子私聊会话列表：底栏「私聊」那一格 */
public class ForumChatListActivity extends PageBase {

    private LinearLayout box;
    private String lastJson = "";
    private long lastPull = 0;

    @Override protected void onBuild() {
        setTitle2("私聊");
        attachForumTabs(2);
        ScrollView scroll = new ScrollView(this);
        scroll.setClipToPadding(false);
        scroll.setPadding(0, 0, 0, Ui.dp(this, 24));
        body.addView(scroll, Ui.lp(-1, 0, 1f));
        box = Ui.column(this);
        box.setPadding(Ui.dp(this, 14), Ui.dp(this, 4), Ui.dp(this, 14), 0);
        scroll.addView(box);
    }

    @Override protected void onResume() {
        super.onResume();
        reload();
        pullLatest();
    }

    /** 列表不能只是「打开过谁」的痕迹：逐个问服务端要最新一条 */
    private void pullLatest() {
        if (System.currentTimeMillis() - lastPull < 20000) return;
        lastPull = System.currentTimeMillis();
        JSONArray arr = ForumChatActivity.threads(this);
        int cap = Math.min(arr.length(), 8);
        for (int i = 0; i < cap; i++) {
            final JSONObject t = arr.optJSONObject(i);
            if (t == null) continue;
            final String uid = first(t, "uid");
            final String name = first(t, "name");
            if (uid.isEmpty()) continue;
            Api.get("/history?to=" + uid, (json, error) -> {
                if (error != null || json == null || !Api.ok(json)) return;
                JSONArray ms = json.optJSONArray("messages");
                if (ms == null) ms = json.optJSONArray("list");
                if (ms == null) ms = json.optJSONArray("history");
                if (ms == null) ms = json.optJSONArray("data");
                if (ms == null || ms.length() == 0) return;
                JSONObject last = ms.optJSONObject(ms.length() - 1);
                if (last == null) return;
                String txt = Api.str(last, "text", Api.str(last, "content", ""));
                if (txt.isEmpty() && !Api.str(last, "image", "").isEmpty()) txt = "[图片]";
                if (txt.isEmpty()) return;
                double ts = last.optDouble("ts", last.optDouble("time", last.optDouble("createdAt", 0)));
                if (ts > 1e11) ts /= 1000;
                ForumChatActivity.touchThread(this, uid, name, "", txt, ts);
                reload();
            });
        }
    }

    private void reload() {
        box.removeAllViews();
        /* 只列帖子私聊过的会话，主界面聊天和好友一个都不混进来 */
        JSONArray arr = ForumChatActivity.threads(this);
        if (arr.length() == 0) {
            TextView t = Ui.text(this, "还没有帖子私聊，去帖子里点头像旁边的私聊", 13, Ui.MUTED, false);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, Ui.dp(this, 40), 0, 0);
            box.addView(t);
            return;
        }
        for (int i = 0; i < arr.length(); i++) {
            JSONObject c = arr.optJSONObject(i);
            if (c != null) box.addView(row(c), Ui.lp(-1, -2));
        }
    }

    private View row(JSONObject c) {
        final String uid = first(c, "to", "uid", "id", "toUid");
        String name = first(c, "name", "nickname", "username", "toName");
        String avatar = first(c, "avatar", "toAvatar", "face");
        String last = first(c, "last", "content", "text", "msg", "lastMsg");
        String when = ForumChatActivity.stamp(c.opt("ts") != null ? c.opt("ts")
                : c.opt("time") != null ? c.opt("time")
                : c.opt("lastTime") != null ? c.opt("lastTime") : c.opt("updatedAt"));

        LinearLayout card = Ui.row(this);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
        card.setBackground(Ui.ripple(Ui.SOFT, Ui.dp(this, 16)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = Ui.dp(this, 8);
        card.setLayoutParams(lp);

        android.widget.FrameLayout av = new android.widget.FrameLayout(this);
        av.setBackground(Ui.shape(0xFFE7DEFF, Ui.dp(this, 24)));
        String show = name.isEmpty() ? "?" : name.substring(0, 1);
        TextView letter = Ui.text(this, show, 18, Ui.GREEN, true);
        letter.setGravity(Gravity.CENTER);
        av.addView(letter, new android.widget.FrameLayout.LayoutParams(-1, -1));
        if (avatar != null && !avatar.isEmpty() && !"null".equals(avatar)) {
            android.widget.ImageView iv = new android.widget.ImageView(this);
            iv.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
            iv.setOutlineProvider(new android.view.ViewOutlineProvider() {
                @Override public void getOutline(View v, android.graphics.Outline o) { o.setOval(0, 0, v.getWidth(), v.getHeight()); }
            });
            iv.setClipToOutline(true);
            av.addView(iv, new android.widget.FrameLayout.LayoutParams(-1, -1));
            ImageLoader.load(avatar, iv);
        }
        card.addView(av, new LinearLayout.LayoutParams(Ui.dp(this, 48), Ui.dp(this, 48)));

        LinearLayout body = Ui.column(this);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(0, -2, 1f);
        blp.leftMargin = Ui.dp(this, 10);
        card.addView(body, blp);
        body.addView(Ui.text(this, name.isEmpty() ? "用户" : name, 14, Ui.INK, true));
        TextView pv = Ui.text(this, last.isEmpty() ? "还没有消息" : last, 12, Ui.MUTED, false);
        pv.setSingleLine(true);
        pv.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(-1, -2);
        plp.topMargin = Ui.dp(this, 4);
        body.addView(pv, plp);

        if (!when.isEmpty()) {
            TextView t = Ui.text(this, when, 11, Ui.MUTED, false);
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-2, -2);
            tlp.leftMargin = Ui.dp(this, 8);
            card.addView(t, tlp);
        }

        card.setOnClickListener(v -> {
            if (uid.isEmpty()) return;
            ForumChatActivity.open(this, uid, name);
        });
        return card;
    }

    private static String first(JSONObject o, String... keys) {
        for (String k : keys) {
            Object v = o.opt(k);
            if (v == null || v == JSONObject.NULL) continue;
            String s = String.valueOf(v);
            if (!s.isEmpty() && !"null".equals(s)) return s;
        }
        return "";
    }
}
