package com.ovo.chats;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 邀请好友进群：只列自己的好友，带头像，点纸飞机才发邀请 */
public final class InvitePicker {

    private InvitePicker() {}

    public static void show(final Activity act, final int gid, final Runnable onChanged) {
        if (act == null || act.isFinishing()) return;

        LinearLayout panel = Ui.column(act);
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setColor(Ui.WHITE);
        float r = Ui.dp(act, 20);
        bg.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        panel.setBackground(bg);
        panel.setPadding(0, Ui.dp(act, 8), 0, Ui.dp(act, 12));

        View grab = new View(act);
        grab.setBackground(Ui.shape(0x33000000, Ui.dp(act, 2)));
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(Ui.dp(act, 36), Ui.dp(act, 4));
        glp.gravity = Gravity.CENTER_HORIZONTAL;
        panel.addView(grab, glp);

        LinearLayout head = Ui.row(act);
        head.setPadding(Ui.dp(act, 20), Ui.dp(act, 12), Ui.dp(act, 16), Ui.dp(act, 6));
        head.addView(Ui.title(act, "邀请好友进群", 16), new LinearLayout.LayoutParams(0, -2, 1f));
        TextView close = Ui.text(act, "关闭", 13, Ui.MUTED, false);
        head.addView(close, new LinearLayout.LayoutParams(-2, -2));
        panel.addView(head);

        ScrollView scroll = new ScrollView(act);
        final LinearLayout list = Ui.column(act);
        scroll.addView(list);
        panel.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));

        final TextView tip = Ui.text(act, "加载好友…", 12, Ui.MUTED, false);
        tip.setGravity(Gravity.CENTER);
        tip.setPadding(0, Ui.dp(act, 18), 0, Ui.dp(act, 18));
        list.addView(tip);

        final Dialog dialog = new Dialog(act, android.R.style.Theme_Translucent_NoTitleBar);
        dialog.setContentView(panel);
        Window w = dialog.getWindow();
        if (w != null) {
            w.setGravity(Gravity.BOTTOM);
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setDimAmount(0.35f);
            w.addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT,
                    (int) (act.getResources().getDisplayMetrics().heightPixels * 0.55f));
        }
        close.setOnClickListener(v -> dialog.dismiss());
        dialog.show();

        Api.get("/friends", (json, error) -> {
            list.removeAllViews();
            if (json == null) {
                list.addView(hint(act, "好友列表加载失败"));
                return;
            }
            JSONArray arr = Api.arr(json, "friends");
            /* 只留本地确认过的好友，过滤掉接口里混进来的陌生人 */
            Set<Integer> known = knownFriendIds();
            List<JSONObject> rows = new ArrayList<>();
            Set<Integer> seen = new HashSet<>();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject u = arr.optJSONObject(i);
                if (u == null) continue;
                int uid = u.optInt("id", 0);
                if (uid <= 0 || uid == App.myId()) continue;
                if (!seen.add(uid)) continue;
                if (!known.isEmpty() && !known.contains(uid)) continue;
                rows.add(u);
            }
            if (rows.isEmpty()) {
                list.addView(hint(act, "还没有好友，先去加好友"));
                return;
            }
            for (final JSONObject u : rows) {
                list.addView(friendRow(act, u, gid, dialog, onChanged));
                list.addView(Ui.divider(act));
            }
        });
    }

    private static TextView hint(Context c, String text) {
        TextView t = Ui.text(c, text, 13, Ui.MUTED, false);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, Ui.dp(c, 24), 0, Ui.dp(c, 24));
        return t;
    }

    /** 本地缓存的好友 id；拿不到就返回空集，不做过滤 */
    private static Set<Integer> knownFriendIds() {
        Set<Integer> out = new HashSet<>();
        String raw = Snap.get("friends");
        if (raw == null || raw.isEmpty()) return out;
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o != null) out.add(o.optInt("id", 0));
            }
        } catch (Exception ignored) {}
        return out;
    }

    private static View friendRow(final Activity act, final JSONObject u, final int gid,
                                  final Dialog dialog, final Runnable onChanged) {
        final int uid = u.optInt("id", 0);
        final String name = Remarks.get(act, uid, u.optString("name", "用户"));
        String avatar = u.optString("avatar", u.optString("avatarUrl", ""));

        LinearLayout row = Ui.row(act);
        row.setPadding(Ui.dp(act, 20), Ui.dp(act, 8), Ui.dp(act, 16), Ui.dp(act, 8));

        FrameLayout av = new FrameLayout(act);
        av.setBackground(Ui.shape(0xFFE7DEFF, Ui.dp(act, 21)));
        TextView letter = Ui.text(act, name.isEmpty() ? "?" : name.substring(0, 1), 16, Ui.GREEN, true);
        letter.setGravity(Gravity.CENTER);
        av.addView(letter, new FrameLayout.LayoutParams(-1, -1));
        if (!avatar.trim().isEmpty()) {
            ImageView portrait = new ImageView(act);
            portrait.setScaleType(ImageView.ScaleType.CENTER_CROP);
            portrait.setClipToOutline(true);
            portrait.setOutlineProvider(new android.view.ViewOutlineProvider() {
                @Override public void getOutline(View v, android.graphics.Outline o) {
                    o.setOval(0, 0, v.getWidth(), v.getHeight());
                }
            });
            av.addView(portrait, new FrameLayout.LayoutParams(-1, -1));
            ImageLoader.load(avatar, portrait);
        }
        row.addView(av, new LinearLayout.LayoutParams(Ui.dp(act, 42), Ui.dp(act, 42)));

        LinearLayout mid = Ui.column(act);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, -2, 1f);
        mlp.leftMargin = Ui.dp(act, 12);
        TextView nm = Ui.text(act, name, 15, Ui.INK, true);
        nm.setSingleLine(true);
        nm.setEllipsize(android.text.TextUtils.TruncateAt.END);
        mid.addView(nm);
        String sign = u.optString("sign", u.optString("signature", ""));
        if (!sign.isEmpty()) {
            TextView sub = Ui.text(act, sign, 12, Ui.MUTED, false);
            sub.setSingleLine(true);
            sub.setEllipsize(android.text.TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
            slp.topMargin = Ui.dp(act, 2);
            mid.addView(sub, slp);
        }
        row.addView(mid, mlp);

        /* 纸飞机：点了才真正邀请 */
        String plane = MIcon.glyph("paperplane.fill");
        if (plane == null || plane.trim().isEmpty()) plane = MIcon.glyph("send");
        if (plane == null || plane.trim().isEmpty()) plane = "➤";
        final TextView send = Ui.text(act, plane, 17, Color.WHITE, false);
        send.setTypeface(MIcon.typeface(act));
        send.setGravity(Gravity.CENTER);
        send.setBackground(Ui.ripple(Ui.GREEN, Ui.dp(act, 19)));
        row.addView(send, new LinearLayout.LayoutParams(Ui.dp(act, 38), Ui.dp(act, 38)));

        send.setOnClickListener(v -> {
            send.setEnabled(false);
            send.setBackground(Ui.shape(Ui.SOFT, Ui.dp(act, 19)));
            send.setTextColor(Ui.MUTED);
            JSONObject body = new JSONObject();
            try { body.put("gid", gid); body.put("uid", uid); } catch (Exception ignored) {}
            Api.post("/group_add", body, (j2, e2) -> {
                if (e2 != null || j2 == null || !Api.ok(j2)) {
                    send.setEnabled(true);
                    send.setBackground(Ui.ripple(Ui.GREEN, Ui.dp(act, 19)));
                    send.setTextColor(Color.WHITE);
                    ToastCompat.show(act, Api.error(j2, e2 != null ? e2 : "邀请失败"));
                    return;
                }
                ToastCompat.show(act, name + " 已进群");
                GroupCache.clear(gid);
                GroupCache.prefetch(gid);
                if (onChanged != null) onChanged.run();
            });
        });
        return row;
    }
}
