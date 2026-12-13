package com.ovo.chats;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/** 群成员管理：只有群主/管理员能进，逐人禁言、移出、恢复、设/取消管理员 */
public class GroupManageActivity extends Activity {

    private int gid;
    private LinearLayout body;
    private JSONObject group;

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

        ScrollView scroll = new ScrollView(this);
        col.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
        body = Ui.column(this);
        body.setPadding(Ui.dp(this, 14), Ui.dp(this, 8), Ui.dp(this, 14), Ui.dp(this, 28));
        scroll.addView(body, new ScrollView.LayoutParams(-1, -2));

        group = GroupCache.getAny(gid);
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

    private void render() {
        body.removeAllViews();
        if (group == null) { body.addView(Ui.text(this, "加载中…", 13, Ui.MUTED, false)); return; }
        JSONArray members = Api.arr(group, "members");
        JSONArray kicked = group.optJSONArray("kicked");
        TextView tip = Ui.text(this, isOwner() ? "群主：可管所有人（群主除外）" : "管理员：只能管普通成员",
                11.5f, Ui.MUTED, false);
        body.addView(tip);
        LinearLayout.LayoutParams tlp = (LinearLayout.LayoutParams) tip.getLayoutParams();
        if (tlp != null) { tlp.bottomMargin = Ui.dp(this, 8); body.addView(tip); }

        LinearLayout card = Ui.column(this);
        card.setBackground(Ui.shape(Ui.WHITE, Ui.dp(this, 20)));
        body.addView(card, Ui.lp(-1, -2));

        for (int i = 0; i < members.length(); i++) {
            JSONObject one = members.optJSONObject(i);
            if (one != null) card.addView(memberRow(one, false));
        }
        if (kicked != null) {
            for (int i = 0; i < kicked.length(); i++) {
                JSONObject one = kicked.optJSONObject(i);
                if (one != null) card.addView(memberRow(one, true));
            }
        }
    }

    private View memberRow(JSONObject one, boolean fromKicked) {
        final int uid = one.optInt("id", 0);
        final String name = one.optString("name", "UID " + uid);
        final String role = one.optString("role", "member");
        boolean kicked = fromKicked || one.optBoolean("kicked", false);
        boolean muted = one.optBoolean("muted", false) || one.optBoolean("mute", false);
        boolean meOwn = uid == App.myId();

        LinearLayout row = Ui.row(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));

        CircleImageView av = new CircleImageView(this);
        av.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 20)));
        row.addView(av, Ui.lp(Ui.dp(this, 40), Ui.dp(this, 40)));
        ImageLoader.load(one.optString("avatar", ""), av);

        LinearLayout info = Ui.column(this);
        LinearLayout.LayoutParams ilp = Ui.lp(0, -2, 1f);
        ilp.leftMargin = Ui.dp(this, 10);
        info.addView(Ui.text(this, name, 14.5f, Ui.INK, true));
        StringBuilder tags = new StringBuilder();
        if ("owner".equals(role) || (meOwn && isOwner())) tags.append("群主");
        else if ("admin".equals(role)) tags.append("管理员");
        if (kicked) { if (tags.length() > 0) tags.append(" · "); tags.append("已移除"); }
        else if (muted) { if (tags.length() > 0) tags.append(" · "); tags.append("已禁言"); }
        info.addView(Ui.text(this, tags.length() == 0 ? "普通成员" : tags.toString(), 11, Ui.MUTED, false));
        row.addView(info, ilp);

        if (meOwn || "owner".equals(role)) return row;

        final boolean fKicked = kicked;
        final boolean fMuted = muted;
        String label = kicked ? "恢复" : (muted ? "解禁" : "禁言");
        TextView action = Ui.text(this, label, 12, Color.WHITE, true);
        action.setGravity(Gravity.CENTER);
        action.setBackground(Ui.shape(kicked ? Ui.GREEN : (muted ? 0xFF9A9AA0 : 0xFFF2994A), Ui.dp(this, 15)));
        action.setPadding(Ui.dp(this, 12), Ui.dp(this, 5), Ui.dp(this, 12), Ui.dp(this, 5));
        action.setOnClickListener(v -> {
            if (fKicked) groupOp("/group_unkick", uid);
            else muteMember(uid, !fMuted);
        });
        row.addView(action);

        row.setOnClickListener(v -> memberMenu(uid, name, role, fMuted, fKicked));
        return row;
    }

    private void memberMenu(int uid, String name, String role, boolean muted, boolean kicked) {
        java.util.ArrayList<String> items = new java.util.ArrayList<>();
        boolean owner = isOwner();
        boolean targetAdmin = "admin".equals(role);
        if (owner) {
            if (targetAdmin) items.add("取消管理员");
            else items.add("设为管理员");
        }
        if (kicked) items.add("恢复成员");
        else {
            items.add(muted ? "解除禁言" : "禁言");
            items.add("移出群聊");
        }
        final String[] arr = items.toArray(new String[0]);
        new AlertDialog.Builder(this)
                .setTitle(name)
                .setItems(arr, (d, which) -> {
                    String label = arr[which];
                    if (label.equals("取消管理员")) groupOp("/group_unset_admin", uid);
                    else if (label.equals("设为管理员")) groupOp("/group_set_admin", uid);
                    else if (label.equals("禁言")) muteMember(uid, true);
                    else if (label.equals("解除禁言")) muteMember(uid, false);
                    else if (label.equals("移出群聊")) groupOp("/group_kick", uid);
                    else if (label.equals("恢复成员")) groupOp("/group_unkick", uid);
                })
                .setNegativeButton("取消", null)
                .show();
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
