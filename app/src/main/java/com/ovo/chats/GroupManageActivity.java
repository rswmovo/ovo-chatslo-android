package com.ovo.chats;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/** 群成员管理：搜索 + 全体禁言 + 逐人禁言/解禁/移出/恢复/设管理员，全部按钮直露 */
public class GroupManageActivity extends Activity {

    private int gid;
    private LinearLayout body;
    private JSONObject group;
    private String keyword = "";
    private Switch muteSwitch;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        gid = getIntent().getIntExtra("gid", 0);
        getWindow().setStatusBarColor(Ui.CREAM);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);

        LinearLayout col = Ui.column(this);
        col.setBackgroundColor(Ui.CREAM);
        setContentView(col);

        LinearLayout head = Ui.row(this);
        head.setPadding(Ui.dp(this, 14), Ui.dp(this, 36), Ui.dp(this, 16), Ui.dp(this, 6));
        TextView back = Ui.text(this, "←", 22, Ui.INK, false);
        back.setGravity(Gravity.CENTER);
        back.setOnClickListener(v -> finish());
        head.addView(back, Ui.lp(Ui.dp(this, 40), Ui.dp(this, 40)));
        head.addView(Ui.title(this, "群成员管理", 17), Ui.lp(0, -2, 1f));
        col.addView(head);

        // 全体禁言
        LinearLayout muteCard = Ui.row(this);
        muteCard.setGravity(Gravity.CENTER_VERTICAL);
        muteCard.setBackground(Ui.shape(Ui.WHITE, Ui.dp(this, 18)));
        muteCard.setPadding(Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 8));
        muteCard.addView(Ui.text(this, "全体禁言", 14.5f, Ui.INK, true), Ui.lp(0, -2, 1f));
        muteSwitch = new Switch(this);
        muteCard.addView(muteSwitch);
        LinearLayout.LayoutParams mlp = Ui.lp(-1, -2);
        mlp.setMargins(Ui.dp(this, 14), Ui.dp(this, 6), Ui.dp(this, 14), 0);
        col.addView(muteCard, mlp);

        TextView clearAll = Ui.text(this, "解除全部成员禁言", 13, Ui.GREEN_DARK, true);
        clearAll.setGravity(Gravity.CENTER);
        clearAll.setBackground(Ui.ripple(Ui.WHITE, Ui.dp(this, 20)));
        LinearLayout.LayoutParams calp = Ui.lp(-1, Ui.dp(this, 40));
        calp.setMargins(Ui.dp(this, 14), Ui.dp(this, 6), Ui.dp(this, 14), 0);
        col.addView(clearAll, calp);
        clearAll.setOnClickListener(v -> clearAllMutes());

        // 搜索
        EditText search = Ui.field(this, "搜索昵称或 UID");
        LinearLayout.LayoutParams slp = Ui.lp(-1, Ui.dp(this, 44));
        slp.setMargins(Ui.dp(this, 14), Ui.dp(this, 8), Ui.dp(this, 14), Ui.dp(this, 8));
        col.addView(search, slp);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) {
                keyword = s == null ? "" : s.toString().trim();
                render();
            }
        });

        ScrollView scroll = new ScrollView(this);
        col.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
        body = Ui.column(this);
        body.setPadding(Ui.dp(this, 14), Ui.dp(this, 4), Ui.dp(this, 14), Ui.dp(this, 28));
        scroll.addView(body, new ScrollView.LayoutParams(-1, -2));

        group = GroupCache.getAny(gid);
        bindMuteSwitch();
        render();
        load();
    }

    private void load() {
        Api.get("/group_info?gid=" + gid, (json, error) -> {
            if (json == null || error != null) return;
            JSONObject g = Api.obj(json, "group");
            if (g == null) return;
            group = g;
            GroupCache.put(gid, g);
            String role = g.optString("my_role", "");
            if (role.isEmpty()) {
                String me = String.valueOf(App.myId());
                if (me.equals(g.optString("owner", ""))) role = "owner";
                else {
                    JSONArray mem = Api.arr(g, "members");
                    for (int i = 0; i < mem.length(); i++) {
                        JSONObject one = mem.optJSONObject(i);
                        if (one != null && me.equals(one.optString("id", ""))) { role = one.optString("role", ""); break; }
                    }
                }
            }
            if (!role.isEmpty()) GroupCache.setMyRole(this, gid, role);
            bindMuteSwitch();
            render();
        });
    }

    private void bindMuteSwitch() {
        if (muteSwitch == null || group == null) return;
        boolean on = group.optBoolean("mute_all", false);
        muteSwitch.setOnCheckedChangeListener(null);
        muteSwitch.setChecked(on);
        muteSwitch.setEnabled(canManage());
        muteSwitch.setOnCheckedChangeListener((btn, checked) -> setMuteAll(checked));
    }

    private void setMuteAll(boolean on) {
        if (!canManage()) {
            bindMuteSwitch();
            ToastCompat.show(this, "仅群主/管理员可设置");
            return;
        }
        JSONObject b = new JSONObject();
        try { b.put("gid", gid).put("on", on); } catch (Exception ignored) { }
        Api.post("/group_mute", b, (json, error) -> {
            if (error != null || json == null || !Api.ok(json)) {
                bindMuteSwitch();
                ToastCompat.show(this, Api.error(json, error != null ? error : "设置失败"));
                return;
            }
            try {
                JSONObject patched = new JSONObject(group.toString());
                patched.put("mute_all", on);
                group = patched;
                GroupCache.put(gid, patched);
            } catch (Exception ignored) { }
            ToastCompat.show(this, on ? "已开启全体禁言" : "已关闭全体禁言");
            render();
        });
    }

    private String myRole() {
        if (group == null) return "member";
        String role = group.optString("my_role", "");
        if (!role.isEmpty()) return role;
        String stored = GroupCache.myRole(this, gid);
        if (!stored.isEmpty()) return stored;
        String me = String.valueOf(App.myId());
        if (me.equals(group.optString("owner", ""))) return "owner";
        JSONArray mem = Api.arr(group, "members");
        for (int i = 0; i < mem.length(); i++) {
            JSONObject one = mem.optJSONObject(i);
            if (one != null && me.equals(one.optString("id", ""))) return one.optString("role", "member");
        }
        return "member";
    }

    private boolean isOwner() { return "owner".equals(myRole()); }
    private boolean canManage() { String r = myRole(); return "owner".equals(r) || "admin".equals(r); }

    private void render() {
        if (body == null) return;
        body.removeAllViews();
        if (group == null) { body.addView(Ui.text(this, "加载中…", 13, Ui.MUTED, false)); return; }

        TextView tip = Ui.text(this, isOwner() ? "你是群主：可管所有人（自己除外）" : "你是管理员：只能管普通成员",
                11.5f, Ui.MUTED, false);
        body.addView(tip);

        JSONArray members = Api.arr(group, "members");
        JSONArray kicked = group.optJSONArray("kicked");
        String kw = keyword.toLowerCase();

        LinearLayout card = Ui.column(this);
        card.setBackground(Ui.shape(Ui.WHITE, Ui.dp(this, 20)));
        LinearLayout.LayoutParams clp = Ui.lp(-1, -2);
        clp.topMargin = Ui.dp(this, 8);
        body.addView(card, clp);

        int shown = 0;
        for (int i = 0; i < members.length(); i++) {
            JSONObject one = members.optJSONObject(i);
            if (one == null) continue;
            if (!match(one, kw)) continue;
            card.addView(memberRow(one, false));
            shown++;
        }
        if (kicked != null) {
            for (int i = 0; i < kicked.length(); i++) {
                JSONObject one = kicked.optJSONObject(i);
                if (one == null) continue;
                if (!match(one, kw)) continue;
                card.addView(memberRow(one, true));
                shown++;
            }
        }
        if (shown == 0) {
            card.addView(Ui.text(this, kw.isEmpty() ? "还没有成员" : "没有匹配的成员", 13, Ui.MUTED, false));
        }
    }

    private boolean match(JSONObject one, String kw) {
        if (kw == null || kw.isEmpty()) return true;
        String name = one.optString("name", "").toLowerCase();
        String uid = one.optString("id", "");
        return name.contains(kw) || uid.contains(kw);
    }

    private View memberRow(JSONObject one, boolean fromKicked) {
        final int uid = one.optInt("id", 0);
        final String name = one.optString("name", "UID " + uid);
        final String role = one.optString("role", "member");
        final boolean kicked = fromKicked || one.optBoolean("kicked", false);
        final boolean muted = one.optBoolean("muted", false) || one.optBoolean("mute", false);
        final boolean isMe = uid == App.myId();
        boolean targetOwner = "owner".equals(role) || String.valueOf(uid).equals(group.optString("owner", ""));
        boolean targetAdmin = "admin".equals(role);

        LinearLayout wrap = Ui.column(this);
        wrap.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 4));
        LinearLayout row = Ui.row(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.dp(this, 14), Ui.dp(this, 8), Ui.dp(this, 14), Ui.dp(this, 4));

        CircleImageView av = new CircleImageView(this);
        av.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 22)));
        row.addView(av, Ui.lp(Ui.dp(this, 44), Ui.dp(this, 44)));
        ImageLoader.load(one.optString("avatar", ""), av);

        LinearLayout info = Ui.column(this);
        LinearLayout.LayoutParams ilp = Ui.lp(0, -2, 1f);
        ilp.leftMargin = Ui.dp(this, 12);
        info.addView(Ui.text(this, name, 15, Ui.INK, true));
        StringBuilder tags = new StringBuilder();
        if (uid == Config.WEBMASTER) tags.append("站长");
        if (targetOwner || (isMe && isOwner())) { if (tags.length() > 0) tags.append(" · "); tags.append("群主"); }
        else if (targetAdmin) { if (tags.length() > 0) tags.append(" · "); tags.append("管理员"); }
        if (kicked) { if (tags.length() > 0) tags.append(" · "); tags.append("已移除"); }
        else if (muted) { if (tags.length() > 0) tags.append(" · "); tags.append("已禁言"); }
        if (isMe) { if (tags.length() > 0) tags.append(" · "); tags.append("我"); }
        info.addView(Ui.text(this, tags.length() == 0 ? "普通成员" : tags.toString(), 11.5f, Ui.MUTED, false));
        row.addView(info, ilp);
        wrap.addView(row);

        boolean canTouch = canManage() && !isMe && (isOwner() ? !targetOwner : (!targetOwner && !targetAdmin));
        if (canTouch) {
            LinearLayout actions = Ui.row(this);
            actions.setPadding(Ui.dp(this, 70), 0, Ui.dp(this, 14), Ui.dp(this, 8));
            if (kicked) {
                actions.addView(smallButton("恢复成员", 0xFF9A9AA0, v -> groupOp("/group_unkick", uid)));
            } else {
                actions.addView(smallButton("禁言", 0xFFF2994A, v -> muteMember(uid, true)));
                LinearLayout.LayoutParams gap0 = Ui.lp(-2, -2);
                gap0.leftMargin = Ui.dp(this, 8);
                actions.addView(smallButton("解除禁言", 0xFF9A9AA0, v -> muteMember(uid, false)), gap0);
                LinearLayout.LayoutParams gap = Ui.lp(-2, -2);
                gap.leftMargin = Ui.dp(this, 8);
                actions.addView(smallButton("移出", 0xFFE86A6A, v -> groupOp("/group_kick", uid)), gap);
                if (isOwner()) {
                    LinearLayout.LayoutParams gap2 = Ui.lp(-2, -2);
                    gap2.leftMargin = Ui.dp(this, 8);
                    actions.addView(smallButton(targetAdmin ? "取消管理员" : "设为管理员", 0xFF2A70F0,
                            v -> groupOp(targetAdmin ? "/group_unset_admin" : "/group_set_admin", uid)), gap2);
                }
            }
            wrap.addView(actions);
        }

        View line = new View(this);
        line.setBackgroundColor(Ui.LINE);
        wrap.addView(line, Ui.lp(-1, 1));
        return wrap;
    }

    private TextView smallButton(String text, int color, View.OnClickListener click) {
        TextView button = Ui.text(this, text, 11.5f, Color.WHITE, true);
        button.setGravity(Gravity.CENTER);
        button.setBackground(Ui.ripple(color, Ui.dp(this, 11)));
        button.setPadding(Ui.dp(this, 10), Ui.dp(this, 4), Ui.dp(this, 10), Ui.dp(this, 4));
        button.setOnClickListener(click);
        return button;
    }

    /** 把这群所有被单人禁言的人一次性放开 */
    private void clearAllMutes() {
        if (group == null) return;
        java.util.ArrayList<Integer> targets = new java.util.ArrayList<>();
        JSONArray all = Api.arr(group, "members");
        for (int i = 0; i < all.length(); i++) {
            JSONObject one = all.optJSONObject(i);
            if (one == null) continue;
            String role = one.optString("role", "member");
            if ("owner".equals(role) || "admin".equals(role)) continue;
            if (one.optBoolean("muted", false) || one.optBoolean("mute", false)) {
                int uid = one.optInt("id", 0);
                if (uid > 0) targets.add(uid);
            }
        }
        if (targets.isEmpty()) {
            ToastCompat.show(this, "当前没有单人禁言");
            return;
        }
        ToastCompat.show(this, "正在解除 " + targets.size() + " 人…");
        final int[] left = {targets.size()};
        for (int uid : targets) {
            JSONObject b = new JSONObject();
            try { b.put("gid", gid).put("uid", uid).put("on", false); } catch (Exception ignored) { }
            Api.post("/group_mute_member", b, (json, error) -> {
                left[0]--;
                if (left[0] <= 0) {
                    ToastCompat.show(this, "已解除全部禁言");
                    load();
                }
            });
        }
    }

    private void muteMember(int uid, boolean on) {
        JSONObject b = new JSONObject();
        try { b.put("gid", gid).put("uid", uid).put("on", on); } catch (Exception ignored) { }
        Api.post("/group_mute_member", b, (json, error) -> {
            if (error != null || json == null || !Api.ok(json)) {
                ToastCompat.show(this, Api.error(json, error != null ? error : "设置失败"));
                return;
            }
            ToastCompat.show(this, on ? "已禁言" : "已解除禁言");
            load();
        });
    }

    private void groupOp(String path, int uid) {
        JSONObject b = new JSONObject();
        try { b.put("gid", gid).put("uid", uid); } catch (Exception ignored) { }
        Api.post(path, b, (json, error) -> {
            if (error != null || json == null || !Api.ok(json)) {
                ToastCompat.show(this, Api.error(json, error != null ? error : "操作失败"));
                return;
            }
            ToastCompat.show(this, "已处理");
            load();
        });
    }
}
