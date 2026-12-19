package com.ovo.chats;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** 长按底栏「好友」弹出的半屏未读面板：列出本地标记未读的会话，点一下直接进聊天 */
public final class UnreadSheet {

    private UnreadSheet() {}

    private static final class Item {
        String name; String desc; String avatar; String key; boolean group; int id;
    }

    public static void show(final Activity act) {
        if (act == null || act.isFinishing()) return;
        final List<Item> items = collect(act);

        LinearLayout panel = Ui.column(act);
        float topR = Ui.dp(act, 20);
        android.graphics.drawable.GradientDrawable panelBg = new android.graphics.drawable.GradientDrawable();
        panelBg.setColor(Ui.WHITE);
        panelBg.setCornerRadii(new float[]{topR, topR, topR, topR, 0, 0, 0, 0});
        panel.setBackground(panelBg);
        panel.setPadding(0, Ui.dp(act, 8), 0, Ui.dp(act, 10));

        View grabber = new View(act);
        grabber.setBackground(Ui.shape(0x33000000, Ui.dp(act, 2)));
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(Ui.dp(act, 36), Ui.dp(act, 4));
        glp.gravity = Gravity.CENTER_HORIZONTAL;
        panel.addView(grabber, glp);

        LinearLayout head = Ui.row(act);
        head.setPadding(Ui.dp(act, 20), Ui.dp(act, 14), Ui.dp(act, 12), Ui.dp(act, 8));
        TextView title = Ui.title(act, items.isEmpty() ? "未读消息" : "未读消息 (" + items.size() + ")", 17);
        head.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView close = Ui.text(act, "关闭", 13, Ui.MUTED, false);
        close.setPadding(Ui.dp(act, 10), Ui.dp(act, 4), Ui.dp(act, 6), Ui.dp(act, 4));
        head.addView(close, new LinearLayout.LayoutParams(-2, -2));
        panel.addView(head);

        ScrollView scroll = new ScrollView(act);
        scroll.setClipToPadding(false);
        LinearLayout list = Ui.column(act);
        scroll.addView(list);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, 0, 1f);
        panel.addView(scroll, slp);

        if (items.isEmpty()) {
            TextView empty = Ui.text(act, "没有未读的消息", 13, Ui.MUTED, false);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, Ui.dp(act, 30), 0, Ui.dp(act, 30));
            list.addView(empty, new LinearLayout.LayoutParams(-1, -2));
        }

        final Dialog dialog = new Dialog(act, android.R.style.Theme_Translucent_NoTitleBar);
        for (final Item it : items) {
            LinearLayout r = Ui.row(act);
            r.setPadding(Ui.dp(act, 20), Ui.dp(act, 9), Ui.dp(act, 20), Ui.dp(act, 9));
            r.setBackground(Ui.ripple(Ui.SOFT, 0));

            FrameLayout av = new FrameLayout(act);
            av.setBackground(Ui.shape(it.group ? 0xFFDCE9FF : 0xFFE7DEFF, Ui.dp(act, 22)));
            String letter = it.name == null || it.name.isEmpty() ? "?" : it.name.substring(0, 1);
            TextView lt = Ui.text(act, letter, 16, Ui.GREEN, true);
            lt.setGravity(Gravity.CENTER);
            av.addView(lt, new FrameLayout.LayoutParams(-1, -1));
            if (it.avatar != null && !it.avatar.trim().isEmpty()) {
                ImageView portrait = new ImageView(act);
                portrait.setScaleType(ImageView.ScaleType.CENTER_CROP);
                portrait.setClipToOutline(true);
                portrait.setOutlineProvider(new android.view.ViewOutlineProvider() {
                    @Override public void getOutline(View v, android.graphics.Outline o) {
                        o.setOval(0, 0, v.getWidth(), v.getHeight());
                    }
                });
                av.addView(portrait, new FrameLayout.LayoutParams(-1, -1));
                ImageLoader.load(it.avatar, portrait);
            }
            r.addView(av, new LinearLayout.LayoutParams(Ui.dp(act, 44), Ui.dp(act, 44)));

            LinearLayout mid = Ui.column(act);
            LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, -2, 1f);
            mlp.leftMargin = Ui.dp(act, 12);
            TextView nm = Ui.text(act, it.name == null ? "" : it.name, 15, Ui.INK, true);
            nm.setSingleLine(true);
            nm.setEllipsize(android.text.TextUtils.TruncateAt.END);
            mid.addView(nm);
            if (it.desc != null && !it.desc.isEmpty()) {
                TextView sub = Ui.text(act, it.desc, 12, Ui.MUTED, false);
                sub.setSingleLine(true);
                sub.setEllipsize(android.text.TextUtils.TruncateAt.END);
                LinearLayout.LayoutParams slp2 = new LinearLayout.LayoutParams(-1, -2);
                slp2.topMargin = Ui.dp(act, 3);
                mid.addView(sub, slp2);
            }
            r.addView(mid, mlp);

            TextView dot = Ui.text(act, "未读", 10, Color.WHITE, true);
            dot.setGravity(Gravity.CENTER);
            dot.setBackground(Ui.shape(0xFFF0303D, Ui.dp(act, 8)));
            dot.setPadding(Ui.dp(act, 6), Ui.dp(act, 1), Ui.dp(act, 6), Ui.dp(act, 1));
            r.addView(dot, new LinearLayout.LayoutParams(-2, -2));

            r.setOnClickListener(v -> {
                Unread.mark(it.key, false);
                Intent go = new Intent(act, ChatActivity.class);
                if (it.group) go.putExtra("gid", it.id); else go.putExtra("peer", it.id);
                go.putExtra("name", it.name == null ? "" : it.name);
                act.startActivity(go);
                dialog.dismiss();
            });
            list.addView(r, new LinearLayout.LayoutParams(-1, -2));
            list.addView(Ui.divider(act));
        }

        dialog.setContentView(panel);
        Window w = dialog.getWindow();
        if (w != null) {
            w.setGravity(Gravity.BOTTOM);
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setDimAmount(0.35f);
            w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            int h = (int) (act.getResources().getDisplayMetrics().heightPixels * 0.46f);
            panel.setMinimumHeight(h);
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        }

        close.setOnClickListener(v -> dialog.dismiss());

        dialog.show();
        Window win = dialog.getWindow();
        if (win != null) {
            int h = (int) (act.getResources().getDisplayMetrics().heightPixels * 0.46f);
            win.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, h);
        }
        /* 从底部滑上来 */
        panel.setTranslationY(Ui.dp(act, 320));
        panel.animate().translationY(0).setDuration(230).start();
    }

    /** 从本地快照里把标记过未读的会话捞出来 */
    private static List<Item> collect(Context c) {
        List<Item> out = new ArrayList<>();
        java.util.Set<String> seen = new java.util.HashSet<>();
        readSnap(out, seen, "friends", false);
        readSnap(out, seen, "groups", true);
        /* 缓存里没有但本地还标着未读的，也要露出来 */
        try {
            for (java.util.Map.Entry<String, ?> e : App.prefs().getAll().entrySet()) {
                String k = e.getKey();
                if (!k.startsWith("unread_") || !Boolean.TRUE.equals(e.getValue())) continue;
                String conv = k.substring("unread_".length());
                if (seen.contains(conv)) continue;
                Item it = new Item();
                it.key = conv;
                it.group = conv.startsWith("g");
                try { it.id = Integer.parseInt(conv.substring(1)); } catch (Exception ignored) { it.id = 0; }
                it.name = (it.group ? "群聊 " : "用户 ") + it.id;
                out.add(it);
                seen.add(conv);
            }
        } catch (Exception ignored) {}
        return out;
    }

    private static void readSnap(List<Item> out, java.util.Set<String> seen, String snapKey, boolean group) {
        String raw = Snap.get(snapKey);
        if (raw == null || raw.isEmpty()) return;
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                int id = o.optInt("id", o.optInt("gid", 0));
                if (id <= 0) continue;
                String key = (group ? "g" : "u") + id;
                if (seen.contains(key)) continue;
                if (!Unread.has(key)) continue;
                Item it = new Item();
                it.key = key;
                it.group = group;
                it.id = id;
                String nm = o.optString("name", o.optString("nickname", ""));
                if (nm.isEmpty()) nm = o.optString("username", "");
                it.name = nm.isEmpty() ? (group ? "群聊 " : "用户 ") + id : nm;
                it.desc = group ? o.optString("desc", "") : o.optString("sign", o.optString("signature", ""));
                it.avatar = o.optString("avatar", o.optString("avatarUrl", ""));
                out.add(it);
                seen.add(key);
            }
        } catch (Exception ignored) {}
    }
}
