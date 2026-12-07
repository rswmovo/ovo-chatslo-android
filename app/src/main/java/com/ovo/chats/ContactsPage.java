package com.ovo.chats;

import android.content.Context;
import android.content.Intent;
import android.view.Gravity;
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
        add.setOnClickListener(v -> c.startActivity(new Intent(c, AddFriendActivity.class)));

        ScrollView scroll = new ScrollView(c);
        scroll.setClipToPadding(false);
        scroll.setPadding(0, 0, 0, Ui.dp(c, 100));
        col.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));

        listBox = Ui.column(c);
        listBox.setPadding(Ui.dp(c, 16), 0, Ui.dp(c, 16), 0);
        scroll.addView(listBox);

        entry(c, "论坛", "text.bubble.fill", () -> c.startActivity(new Intent(c, ForumActivity.class)));
        entry(c, "消息", "bell.fill", () -> c.startActivity(new Intent(c, NotifActivity.class)));
        listBox.addView(sectionLabel(c, "好友"));
        loadFriends(c);
    }

    private TextView sectionLabel(Context c, String s) {
        TextView t = Ui.text(c, s, 12, Ui.MUTED, true);
        t.setPadding(Ui.dp(c, 6), Ui.dp(c, 14), 0, Ui.dp(c, 4));
        return t;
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

    private void loadFriends(Context c) {
        Api.get("/friends", (json, error) -> {
            if (json == null) return;
            JSONArray arr = Api.arr(json, "friends");
            if (arr.length() == 0) {
                listBox.addView(hint(c, "还没有好友"));
                return;
            }
            java.util.TreeMap<String, java.util.List<JSONObject>> groups = new java.util.TreeMap<>();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject u = arr.optJSONObject(i);
                if (u == null) continue;
                int uid = u.optInt("id", 0);
                String shown = Remarks.get(c, uid, u.optString("name", "用户"));
                String key = Pinyin.initial(shown);
                if (!groups.containsKey(key)) groups.put(key, new java.util.ArrayList<>());
                groups.get(key).add(u);
            }
            for (java.util.Map.Entry<String, java.util.List<JSONObject>> e : groups.entrySet()) {
                listBox.addView(sectionLabel(c, e.getKey()));
                for (JSONObject u : e.getValue()) {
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
                }
            }
        });
    }

    private TextView hint(Context c, String s) {
        TextView t = Ui.text(c, s, 12, Ui.MUTED, false);
        t.setPadding(Ui.dp(c, 4), Ui.dp(c, 16), Ui.dp(c, 4), Ui.dp(c, 6));
        return t;
    }
}
