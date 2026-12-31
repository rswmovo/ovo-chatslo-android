package com.ovo.chats;

import android.content.Context;
import android.content.Intent;
import android.view.Gravity;
import android.widget.ImageView;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/** 通讯录：论坛与消息入口 + 好友列表 */
public class ContactsPage extends FrameLayout {

    private final LinearLayout listBox;

    public ContactsPage(Context c) {
        super(c);
        setBackgroundColor(Ui.CREAM);

        LinearLayout col = Ui.column(c);
        addView(col, new LayoutParams(-1, -1));
        col.setOnApplyWindowInsetsListener((v, insets) -> {
            v.setPadding(0, insets.getSystemWindowInsetTop(), 0, 0);
            return insets;
        });

        LinearLayout head = Ui.row(c);
        head.setPadding(Ui.dp(c, 20), Ui.dp(c, 10), Ui.dp(c, 20), Ui.dp(c, 6));
        col.addView(head);
        head.addView(Ui.title(c, "通讯录", 24), new LinearLayout.LayoutParams(0, -2, 1f));
        TextView add = MIcon.make(c, "person.badge.plus", 20, Ui.GREEN);
        add.setGravity(Gravity.CENTER);
        add.setBackground(Ui.ripple(Ui.SOFT, Ui.dp(c, 18)));
        head.addView(add, new LinearLayout.LayoutParams(Ui.dp(c, 36), Ui.dp(c, 36)));
        add.setOnClickListener(v -> {
            LinearLayout card = Ui.column(c);
            card.setBackground(Ui.shape(Ui.WHITE, Ui.dp(c, 16)));
            card.setPadding(Ui.dp(c, 6), Ui.dp(c, 6), Ui.dp(c, 6), Ui.dp(c, 6));
            card.setElevation(Ui.dp(c, 12));

            final android.widget.PopupWindow[] holder = new android.widget.PopupWindow[1];
            String[] items = {"扫一扫加入群聊", "添加好友", "创建群聊"};
            String[] icons = {"qrcode.viewfinder", "person.badge.plus", "person.3.fill"};
            for (int i = 0; i < items.length; i++) {
                final int which = i;
                LinearLayout row = Ui.row(c);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(Ui.dp(c, 12), 0, Ui.dp(c, 12), 0);
                row.setBackground(Ui.ripple(Ui.SOFT, Ui.dp(c, 10)));
                TextView ic = MIcon.make(c, icons[i], 17, Ui.GREEN);
                ic.setGravity(Gravity.CENTER);
                row.addView(ic, new LinearLayout.LayoutParams(Ui.dp(c, 26), Ui.dp(c, 40)));
                TextView label = Ui.text(c, items[i], 14, Ui.INK, false);
                LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(0, Ui.dp(c, 44), 1f);
                llp.leftMargin = Ui.dp(c, 8);
                row.addView(label, llp);
                if (Kawaii.ON) {
                    ImageView friend = new ImageView(c);
                    friend.setImageBitmap(Kawaii.sticker(c, new String[]{"kw_act_usagi", "kw_act_hachi", "kw_act_chii"}[i]));
                    friend.setScaleType(ImageView.ScaleType.FIT_CENTER);
                    row.addView(friend, new LinearLayout.LayoutParams(Ui.dp(c, 26), Ui.dp(c, 24)));
                }
                row.setOnClickListener(x -> {
                    if (holder[0] != null) holder[0].dismiss();
                    if (which == 0) c.startActivity(new Intent(c, QrScanActivity.class));
                    else if (which == 1) c.startActivity(new Intent(c, AddFriendActivity.class));
                    else c.startActivity(new Intent(c, GroupCreateActivity.class));
                });
                card.addView(row, new LinearLayout.LayoutParams(-1, Ui.dp(c, 44)));
            }
            android.widget.PopupWindow pw = new android.widget.PopupWindow(card,
                    Ui.dp(c, 216), android.widget.LinearLayout.LayoutParams.WRAP_CONTENT, true);
            holder[0] = pw;
            pw.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
            pw.setOutsideTouchable(true);
            pw.setElevation(Ui.dp(c, 12));
            pw.showAsDropDown(add, -Ui.dp(c, 164), Ui.dp(c, 6));
        });

        ScrollView scroll = new ScrollView(c);
        scroll.setClipToPadding(false);
        scroll.setPadding(0, 0, 0, Ui.dp(c, 100));
        col.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));

        listBox = Ui.column(c);
        listBox.setPadding(Ui.dp(c, 16), 0, Ui.dp(c, 16), 0);
        scroll.addView(listBox);

        entry(c, "论坛", "text.bubble.fill", () -> c.startActivity(new Intent(c, ForumActivity.class)));
        entry(c, "好友请求", "person.badge.plus", () -> c.startActivity(new Intent(c, FriendRequestsActivity.class)));
        entry(c, "消息", "bell.fill", () -> c.startActivity(new Intent(c, NotifActivity.class)));
        aiEntry(c);
        entryBadge(c, "跨年倒计时", "calendar", "2027", () -> c.startActivity(new Intent(c, NewYearActivity.class)));
        loadFriends(c);
    }

    private TextView sectionLabel(Context c, String s) {
        TextView t = Ui.text(c, s, 12, Ui.MUTED, true);
        t.setPadding(Ui.dp(c, 6), Ui.dp(c, 14), 0, Ui.dp(c, 4));
        return t;
    }

    private void entryBadge(Context c, String name, String icon, String badge, Runnable action) {
        LinearLayout row = Ui.row(c);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.dp(c, 14), Ui.dp(c, 12), Ui.dp(c, 14), Ui.dp(c, 12));
        row.setBackground(Ui.ripple(Ui.SOFT, Ui.dp(c, 16)));
        LinearLayout.LayoutParams lp = Ui.lp(-1, -2);
        lp.bottomMargin = Ui.dp(c, 8);
        row.setLayoutParams(lp);
        TextView ic = MIcon.make(c, icon, 18, Ui.GREEN_DARK);
        ic.setGravity(Gravity.CENTER);
        row.addView(ic, Ui.lp(Ui.dp(c, 26), Ui.dp(c, 26)));
        TextView label = Ui.text(c, name, 15, Ui.INK, true);
        LinearLayout.LayoutParams tlp = Ui.lp(0, -2, 1f);
        tlp.leftMargin = Ui.dp(c, 10);
        row.addView(label, tlp);
        TextView tag = Ui.text(c, badge, 11, android.graphics.Color.WHITE, true);
        tag.setGravity(Gravity.CENTER);
        tag.setBackground(Ui.shape(0xFFE6303C, Ui.dp(c, 11)));
        tag.setPadding(Ui.dp(c, 9), Ui.dp(c, 3), Ui.dp(c, 9), Ui.dp(c, 3));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-2, -2);
        blp.rightMargin = Ui.dp(c, 8);
        row.addView(tag, blp);
        TextView arrow = MIcon.make(c, "chevron.right", 16, Ui.MUTED);
        row.addView(arrow, Ui.lp(Ui.dp(c, 18), Ui.dp(c, 18)));
        row.setOnClickListener(v -> action.run());
        listBox.addView(row);
    }

    /** AI 入口：渐变徽标 + 副标题，别再用一个灰图标糊着 */
    private void aiEntry(Context c) {
        LinearLayout row = Ui.row(c);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.dp(c, 12), Ui.dp(c, 10), Ui.dp(c, 12), Ui.dp(c, 10));
        row.setBackground(Ui.ripple(Ui.SOFT, Ui.dp(c, 16)));
        LinearLayout.LayoutParams lp = Ui.lp(-1, -2);
        lp.bottomMargin = Ui.dp(c, 8);
        row.setLayoutParams(lp);

        android.widget.FrameLayout badge = new android.widget.FrameLayout(c);
        android.graphics.drawable.GradientDrawable gd = new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF7D5CF5, 0xFF42A3FF});
        gd.setCornerRadius(Ui.dp(c, 13));
        badge.setBackground(gd);
        TextView ic = MIcon.make(c, "sparkles", 19, android.graphics.Color.WHITE);
        ic.setGravity(Gravity.CENTER);
        android.widget.FrameLayout.LayoutParams ilp = new android.widget.FrameLayout.LayoutParams(
                Ui.dp(c, 36), Ui.dp(c, 36));
        ilp.gravity = Gravity.CENTER;
        badge.addView(ic, ilp);
        row.addView(badge, Ui.lp(Ui.dp(c, 36), Ui.dp(c, 36)));

        LinearLayout col = Ui.column(c);
        LinearLayout.LayoutParams clp = Ui.lp(0, -2, 1f);
        clp.leftMargin = Ui.dp(c, 10);
        row.addView(col, clp);
        col.addView(Ui.text(c, "AI", 16, Ui.INK, true));
        col.addView(Ui.text(c, "小欧 · 聊天 / 发帖 / 改设置都能干", 11, Ui.MUTED, false));

        TextView arrow = MIcon.make(c, "chevron.right", 16, Ui.MUTED);
        row.addView(arrow, Ui.lp(Ui.dp(c, 18), Ui.dp(c, 18)));
        row.setOnClickListener(v -> c.startActivity(new Intent(c, AiChatActivity.class)));
        listBox.addView(row);
    }

    private void entry(Context c, String name, String icon, Runnable action) {
        LinearLayout row = Ui.row(c);
        row.setPadding(Ui.dp(c, 14), Ui.dp(c, 12), Ui.dp(c, 14), Ui.dp(c, 12));
        row.setBackground(Ui.ripple(Ui.SOFT, Ui.dp(c, 16)));
        LinearLayout.LayoutParams lp = Ui.lp(-1, -2);
        lp.bottomMargin = Ui.dp(c, 8);
        row.setLayoutParams(lp);
        TextView ic = MIcon.make(c, icon, 18, Ui.GREEN_DARK);
        ic.setGravity(Gravity.CENTER);
        row.addView(ic, Ui.lp(Ui.dp(c, 26), Ui.dp(c, 26)));
        TextView label = Ui.text(c, name, 15, Ui.INK, true);
        LinearLayout.LayoutParams tlp = Ui.lp(0, -2, 1f);
        tlp.leftMargin = Ui.dp(c, 10);
        row.addView(label, tlp);
        TextView arrow = MIcon.make(c, "chevron.right", 16, Ui.MUTED);
        row.addView(arrow, Ui.lp(Ui.dp(c, 18), Ui.dp(c, 18)));
        row.setOnClickListener(v -> action.run());
        listBox.addView(row);
    }

    private final java.util.List<android.view.View> friendRows = new java.util.ArrayList<>();
    private boolean renderedCache = false;

    private void loadCachedFriends(Context c) {
        String raw = App.prefs().getString("friends_cache", "");
        if (raw.isEmpty()) return;
        try { renderFriends(c, new JSONArray(raw), false); renderedCache = true; } catch (Exception ignored) {}
    }

    private void clearFriends() {
        for (android.view.View v : friendRows) listBox.removeView(v);
        friendRows.clear();
    }

    private void loadFriends(Context c) {
        Api.get("/friends", (json, error) -> {
            if (json == null) return;
            JSONArray arr = Api.arr(json, "friends");
            if (arr.length() == 0) {
                if (!renderedCache) listBox.addView(hint(c, "还没有好友"));
                return;
            }
            clearFriends();
            renderFriends(c, arr, true);
        });
    }

    private void renderFriends(Context c, JSONArray arr, boolean useInitialGroup) {
        if (arr.length() == 0) return;
            TextView head = sectionLabel(c, "好友");
            listBox.addView(head);
            friendRows.add(head);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject u = arr.optJSONObject(i);
                if (u == null) continue;
                {
                    final int uid = u.optInt("id", 0);
                    LinearLayout row = Ui.row(c);
                    row.setPadding(Ui.dp(c, 8), Ui.dp(c, 10), Ui.dp(c, 8), Ui.dp(c, 10));
                    row.setBackground(Ui.ripple(0x00000000, Ui.dp(c, 14)));
                    CircleImageView av = new CircleImageView(c);
                    av.setBackground(Ui.shape(Ui.SOFT, Ui.dp(c, 22)));
                    row.addView(av, Ui.lp(Ui.dp(c, 44), Ui.dp(c, 44)));
                    ImageLoader.load(u.optString("avatar", ""), av);
                    LinearLayout col = Ui.column(c);
                    final String realName = u.optString("name", "用户");
                    col.addView(Ui.text(c, Remarks.get(c, uid, realName), 15, Ui.INK, true));
                    col.addView(Ui.text(c, u.optString("signature", "UID " + uid), 11.5f, Ui.MUTED, false));
                    LinearLayout.LayoutParams clp = Ui.lp(0, -2, 1f);
                    clp.leftMargin = Ui.dp(c, 12);
                    row.addView(col, clp);
                    row.setOnClickListener(v -> c.startActivity(
                            new Intent(c, ProfileActivity.class).putExtra("uid", uid)));
                    listBox.addView(row);
                    friendRows.add(row);
                }
            }
            if (useInitialGroup) {
                Avatars.saveCache();
                java.util.List<String> urls = new java.util.ArrayList<>();
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject u = arr.optJSONObject(i);
                    if (u == null) continue;
                    Avatars.put(u.optInt("id", 0), u.optString("avatar", ""));
                    if (!u.optString("avatar", "").isEmpty()) urls.add(u.optString("avatar", ""));
                }
                ImageLoader.prefetch(urls, 60);
            }
    }

    private TextView hint(Context c, String s) {
        TextView t = Ui.text(c, s, 12, Ui.MUTED, false);
        t.setPadding(Ui.dp(c, 4), Ui.dp(c, 16), Ui.dp(c, 4), Ui.dp(c, 6));
        return t;
    }
}
