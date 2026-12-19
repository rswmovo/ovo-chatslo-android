package com.ovo.chats;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** 聊天列表页 */
public class ChatPage extends FrameLayout {

    private final List<JSONObject> friends = new ArrayList<>();
    private final List<JSONObject> groups = new ArrayList<>();
    private LinearLayout listBox;
    private TextView titleView;
    private boolean loadedOnce = false;
    private String query = "";

    private final android.os.Handler titleHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable titleTask = new Runnable() {
        @Override public void run() { refreshTitle(); titleHandler.postDelayed(this, 2000); }
    };

    public ChatPage(Context c) {
        super(c);
        setBackgroundColor(Ui.CREAM);

        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        addView(col, new LayoutParams(-1, -1));
        col.setOnApplyWindowInsetsListener((v, insets) -> {
            int top = insets.getSystemWindowInsetTop();
            v.setPadding(0, top, 0, 0);
            return insets;
        });

        LinearLayout head = Ui.row(c);
        head.setPadding(Ui.dp(c, 20), Ui.dp(c, 10), Ui.dp(c, 20), Ui.dp(c, 6));
        col.addView(head, new LinearLayout.LayoutParams(-1, -2));

        /* 左边留出和右边加号一样宽的空位，标题才是真正居中 */
        View headGap = new View(c);
        head.addView(headGap, new LinearLayout.LayoutParams(Ui.dp(c, 36), Ui.dp(c, 36)));

        titleView = Ui.title(c, "加载中", 20);
        titleView.setGravity(Gravity.CENTER);
        head.addView(titleView, new LinearLayout.LayoutParams(0, -2, 1f));

        TextView add = MIcon.make(c, "plus", 24, Ui.GREEN);
        add.setGravity(Gravity.CENTER);
        add.setBackground(Ui.ripple(Ui.SOFT, Ui.dp(c, 18)));
        head.addView(add, new LinearLayout.LayoutParams(Ui.dp(c, 36), Ui.dp(c, 36)));
        add.setOnClickListener(v -> PlusMenu.show((android.app.Activity) c, v,
                new String[]{"搜索好友", "搜索聊天记录", "创建群聊", "加好友"}, index -> {
                    if (index == 0) c.startActivity(new Intent(c, SearchActivity.class));
                    else if (index == 1) c.startActivity(new Intent(c, MsgSearchActivity.class));
                    else if (index == 2) c.startActivity(new Intent(c, GroupCreateActivity.class));
                    else c.startActivity(new Intent(c, AddFriendActivity.class));
                }));

        ScrollView scroll = new ScrollView(c);
        scroll.setClipToPadding(false);
        scroll.setPadding(0, 0, 0, Ui.dp(c, 96));
        col.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));

        listBox = new LinearLayout(c);
        listBox.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(listBox);

        load();
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        titleHandler.removeCallbacks(titleTask);
        titleHandler.post(titleTask);
    }

    @Override protected void onDetachedFromWindow() {
        titleHandler.removeCallbacks(titleTask);
        super.onDetachedFromWindow();
    }

    /** 标题：拉取中 → 应用名，有未读就带上括号数量 */
    private void refreshTitle() {
        if (titleView == null || !loadedOnce) return;
        int unread = 0;
        for (java.util.Map.Entry<String, ?> e : App.prefs().getAll().entrySet()) {
            if (e.getKey().startsWith("unread_") && Boolean.TRUE.equals(e.getValue())) unread++;
        }
        String app;
        try { app = getContext().getResources().getString(R.string.app_name); }
        catch (Exception e) { app = "ovo-chatslo"; }
        titleView.setText(unread > 0 ? app + "(" + unread + ")" : app);
    }

    private void markLoaded() {
        loadedOnce = true;
        refreshTitle();
    }

    private void load() {
        if (!loadedOnce && titleView != null) titleView.setText("拉取中");
        /* 先进缓存：上次的好友和群立刻铺上，不用等网络 */
        if (fillFromCache("friends", friends) | fillFromCache("groups", groups)) render();

        Api.get("/friends", (json, error) -> {
            if (json == null) return;
            JSONArray arr = json.optJSONArray("friends");
            if (arr == null) arr = json.optJSONArray("users");
            if (arr == null) return;
            markLoaded();
            String raw = arr.toString();
            java.util.List<JSONObject> next = new java.util.ArrayList<>();
            java.util.Set<Integer> seen = new java.util.HashSet<>();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                int id = o.optInt("id", 0);
                if (id > 0 && !seen.add(id)) continue;
                next.add(o);
            }
            /* 跟缓存不一样才重画，一样就什么都不做 */
            if (!Snap.changed("friends", raw)) return;
            friends.clear();
            friends.addAll(next);
            render();
        });
        Api.get("/group_list", (json, error) -> {
            if (json == null) return;
            JSONArray arr = json.optJSONArray("groups");
            if (arr == null) return;
            String raw = arr.toString();
            markLoaded();
            java.util.List<JSONObject> next = new java.util.ArrayList<>();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                if (isNyGroup(o)) continue;
                next.add(o);
            }
            if (!Snap.changed("groups", raw)) return;
            groups.clear();
            groups.addAll(next);
            render();
        });
    }

    private boolean fillFromCache(String key, java.util.List<JSONObject> into) {
        String raw = Snap.get(key);
        if (raw == null || raw.isEmpty()) return false;
        try {
            JSONArray arr = new JSONArray(raw);
            into.clear();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o != null) into.add(o);
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private void render() {
        if (listBox == null) return;
        listBox.removeAllViews();
        int shown = 0;
        boolean groupHead = false, friendHead = false;
        for (JSONObject g : groups) {
            String name = g.optString("name", "");
            /* 114514 是跨年专用群，只在跨年页半屏里出现 */
            if (isNyGroup(g)) continue;
            if (!matches(name)) continue;
            if (!groupHead) { listBox.addView(section("群聊")); groupHead = true; }
            listBox.addView(row(name, "群聊 · " + groupCount(g) + " 人", true, g.optInt("id", 0), g.optString("avatar", ""), name));
            shown++;
        }
        for (JSONObject f : friends) {
            String name = f.optString("name", "");
            if (!matches(name)) continue;
            if (!friendHead) { listBox.addView(section("好友")); friendHead = true; }
            String fAvatar = f.optString("avatar", "");
            if (fAvatar.isEmpty()) fAvatar = Avatars.of(f.optInt("id", 0));
            Avatars.put(f.optInt("id", 0), fAvatar);
            int fid = f.optInt("id", 0);
            String title = Remarks.get(getContext(), fid, name);
            listBox.addView(row(title, f.optString("signature", "这个人很安静"), false, fid, fAvatar, name));
            shown++;
        }
        if (shown == 0) {
            View empty = Ui.column(getContext());
            ((LinearLayout) empty).setGravity(Gravity.CENTER);
            TextView t = Ui.text(getContext(), friends.isEmpty() && groups.isEmpty() ? "还没有会话，去论坛找找同好" : "没有匹配的结果", 13, Ui.MUTED, false);
            ((LinearLayout) empty).addView(t);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, Ui.dp(getContext(), 220));
            listBox.addView(empty, lp);
        }
    }

    /** 群人数：服务端给的是 member_count，老代码只认 members_count，于是一律显示 0 人 */
    private int groupCount(JSONObject g) {
        int n = g.optInt("member_count", 0);
        if (n <= 0) n = g.optInt("members_count", 0);
        if (n <= 0) n = g.optInt("memberCount", 0);
        if (n <= 0) n = g.optInt("count", 0);
        if (n <= 0) n = g.optInt("members", 0);
        if (n <= 0) {
            JSONArray ms = g.optJSONArray("members");
            if (ms != null) n = ms.length();
        }
        if (n <= 0) {
            JSONObject cached = GroupCache.get(g.optInt("id", 0));
            if (cached != null) n = Api.arr(cached, "members").length();
        }
        return n;
    }

    private View section(String text) {
        Context c = getContext();
        LinearLayout box = Ui.column(c);
        box.setPadding(Ui.dp(c, 20), Ui.dp(c, 12), Ui.dp(c, 20), Ui.dp(c, 4));
        TextView t = Ui.text(c, text, 12, Ui.MUTED, true);
        t.setLetterSpacing(0.04f);
        box.addView(t);
        return box;
    }

    /** 长按好友：给 ta 设一个备注，留空即恢复原名 */
    private void askRemark(int uid, String original) {
        Context c = getContext();
        final android.widget.EditText input = Ui.field(c, "给个备注名");
        input.setText(Remarks.raw(c, uid));
        int pad = Ui.dp(c, 20);
        FrameLayout wrap = new FrameLayout(c);
        wrap.setPadding(pad, Ui.dp(c, 8), pad, 0);
        wrap.addView(input, new FrameLayout.LayoutParams(-1, Ui.dp(c, 48)));
        new AlertDialog.Builder(c)
                .setTitle("备注 " + original)
                .setView(wrap)
                .setNegativeButton("取消", null)
                .setNeutralButton("清除", (d, w) -> { Remarks.set(c, uid, ""); render(); })
                .setPositiveButton("保存", (d, w) -> { Remarks.set(c, uid, input.getText().toString()); render(); })
                .show();
    }

    private boolean isNyGroup(JSONObject o) {
        int gid = o.optInt("id", o.optInt("gid", 0));
        if (gid == 114514) return true;
        return "114514".equals(o.optString("gid", "")) || "114514".equals(o.optString("id", ""));
    }

    private boolean matches(String name) {
        return query.isEmpty() || name.toLowerCase().contains(query.toLowerCase());
    }

    private View row(String name, String desc, boolean group, int id, String avatarUrl, String original) {
        Context c = getContext();
        LinearLayout r = Ui.row(c);
        r.setPadding(Ui.dp(c, 20), Ui.dp(c, 10), Ui.dp(c, 20), Ui.dp(c, 10));
        r.setBackground(Ui.ripple(Color.TRANSPARENT, 0));

        FrameLayout av = new FrameLayout(c);
        av.setBackground(Ui.shape(group ? 0xFFDCE9FF : 0xFFE7DEFF, Ui.dp(c, 24)));
        TextView letter = Ui.text(c, name.isEmpty() ? "?" : name.substring(0, 1), 17, Ui.GREEN, true);
        letter.setGravity(Gravity.CENTER);
        av.addView(letter, new LayoutParams(-1, -1));
        if (avatarUrl != null && !avatarUrl.trim().isEmpty()) {
            ImageView portrait = new ImageView(c);
            portrait.setScaleType(ImageView.ScaleType.CENTER_CROP);
            portrait.setOutlineProvider(new android.view.ViewOutlineProvider() {
                @Override public void getOutline(android.view.View v, android.graphics.Outline o) {
                    o.setOval(0, 0, v.getWidth(), v.getHeight());
                }
            });
            portrait.setClipToOutline(true);
            av.addView(portrait, new LayoutParams(-1, -1));
            ImageLoader.load(avatarUrl, portrait);
        }
        r.addView(av, new LinearLayout.LayoutParams(Ui.dp(c, 48), Ui.dp(c, 48)));

        LinearLayout mid = Ui.column(c);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, -2, 1f);
        mlp.leftMargin = Ui.dp(c, 12);
        r.addView(mid, mlp);
        LinearLayout nameRow = Ui.row(c);
        nameRow.addView(Ui.text(c, name, 15, Ui.INK, true));
        String convKey = group ? ("g" + id) : ("u" + id);
        if (Unread.has(convKey)) {
            TextView dot = Ui.text(c, "未读", 10, Color.WHITE, true);
            dot.setGravity(Gravity.CENTER);
            dot.setBackground(Ui.shape(0xFFF0303D, Ui.dp(c, 8)));
            dot.setPadding(Ui.dp(c, 6), Ui.dp(c, 1), Ui.dp(c, 6), Ui.dp(c, 1));
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(-2, -2);
            dlp.leftMargin = Ui.dp(c, 6);
            nameRow.addView(dot, dlp);
        }
        mid.addView(nameRow);
        TextView sub = Ui.text(c, desc, 12, Ui.MUTED, false);
        sub.setSingleLine(true);
        sub.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        slp.topMargin = Ui.dp(c, 3);
        mid.addView(sub, slp);

        r.setOnClickListener(v -> {
            Unread.mark(convKey, false);
            Intent it = new Intent(c, ChatActivity.class);
            if (group) it.putExtra("gid", id); else it.putExtra("peer", id);
            it.putExtra("name", name);
            c.startActivity(it);
        });
        r.setOnLongClickListener(v -> {
            if (group) return true;
            new AlertDialog.Builder(c)
                    .setItems(new String[]{"设置备注", "标记未读"}, (d, w) -> {
                        if (w == 0) askRemark(id, original);
                        else { Unread.mark(convKey, true); render(); ToastCompat.show(c, "已标记未读"); }
                    }).show();
            return true;
        });
        return r;
    }
}