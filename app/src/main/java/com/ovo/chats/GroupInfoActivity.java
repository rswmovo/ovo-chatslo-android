package com.ovo.chats;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/** 群资料：微信样式 —— 群头像/群名/群号成员数、群公告、全局禁言、成员网格、群设置 */
public class GroupInfoActivity extends Activity {

    private static final int REQ_CHATBG = 31;
    private int gid;
    private ScrollView scroll;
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
        head.addView(Ui.title(this, "群资料", 17), Ui.lp(0, -2, 1f));
        col.addView(head);

        scroll = new ScrollView(this);
        col.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
        body = Ui.column(this);
        body.setPadding(Ui.dp(this, 14), Ui.dp(this, 4), Ui.dp(this, 14), Ui.dp(this, 28));
        scroll.addView(body, new ScrollView.LayoutParams(-1, -2));

        group = GroupCache.getAny(gid);
        render();
        load();
    }

    private void load() {
        Api.get("/group_info?gid=" + gid, (json, error) -> {
            if (json == null || error != null) {
                if (group == null) ToastCompat.show(this, error != null ? error : "群资料加载失败");
                return;
            }
            JSONObject g = Api.obj(json, "group");
            if (g == null) return;
            group = g;
            GroupCache.put(gid, g);
            if (g.optBoolean("i_am_kicked", false)) {
                ToastCompat.show(this, "你已被剔除出该群");
                GroupCache.clear(gid);
                finish();
                return;
            }
            render();
        });
    }

    private LinearLayout card() {
        LinearLayout c = Ui.column(this);
        c.setBackground(Ui.shape(Ui.WHITE, Ui.dp(this, 22)));
        LinearLayout.LayoutParams lp = Ui.lp(-1, -2);
        lp.bottomMargin = Ui.dp(this, 14);
        c.setLayoutParams(lp);
        return c;
    }

    /** my_role 缺失时用 owner 字段和成员表兜底，避免管理入口消失 */
    private String myRole() {
        if (group == null) return "member";
        String role = group.optString("my_role", "");
        if (!role.isEmpty()) { GroupCache.setMyRole(this, gid, role); return role; }
        String stored = GroupCache.myRole(this, gid);
        if (!stored.isEmpty()) return stored;
        String me = String.valueOf(App.myId());
        if (me.equals(group.optString("owner", ""))) return "owner";
        JSONArray mem = Api.arr(group, "members");
        for (int i = 0; i < mem.length(); i++) {
            JSONObject one = mem.optJSONObject(i);
            if (one != null && me.equals(one.optString("id", ""))) {
                role = one.optString("role", "member");
                break;
            }
        }
        return role.isEmpty() ? "member" : role;
    }

    private boolean canManage() {
        String role = myRole();
        return "owner".equals(role) || "admin".equals(role);
    }

    private boolean isOwner() {
        return "owner".equals(myRole());
    }

    private void render() {
        body.removeAllViews();
        if (group == null) {
            body.addView(Ui.text(this, "加载中…", 13, Ui.MUTED, false));
            return;
        }
        String name = group.optString("name", "群聊");
        JSONArray members = Api.arr(group, "members");

        // 1. 群头卡
        LinearLayout head = card();
        head.setGravity(Gravity.CENTER_HORIZONTAL);
        head.setPadding(0, Ui.dp(this, 22), 0, Ui.dp(this, 20));
        CircleImageView av = new CircleImageView(this);
        av.setBackground(Ui.shape(Ui.GREEN, Ui.dp(this, 38)));
        head.addView(av, Ui.lp(Ui.dp(this, 76), Ui.dp(this, 76)));
        String avatar = group.optString("avatar", "");
        if (!avatar.isEmpty()) ImageLoader.load(avatar, av);
        TextView nameView = Ui.text(this, name, 19, Ui.INK, true);
        nameView.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams nlp = Ui.lp(-1, -2);
        nlp.topMargin = Ui.dp(this, 10);
        head.addView(nameView, nlp);
        TextView sub = Ui.text(this, "群号 " + gid + " · " + members.length() + " 位成员", 12, Ui.MUTED, false);
        sub.setGravity(Gravity.CENTER);
        head.addView(sub);
        head.setOnClickListener(v -> rename());
        body.addView(head);

        // 2. 群公告
        String notice = group.optString("notice", "");
        LinearLayout noticeCard = card();
        noticeCard.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 14));
        LinearLayout nrow = Ui.row(this);
        nrow.addView(MIcon.make(this, "bell", 16, Ui.INK), Ui.lp(Ui.dp(this, 18), Ui.dp(this, 18)));
        TextView nt = Ui.text(this, "群公告", 13.5f, Ui.INK, true);
        LinearLayout.LayoutParams ntlp = Ui.lp(0, -2, 1f);
        ntlp.leftMargin = Ui.dp(this, 6);
        nrow.addView(nt, ntlp);
        if (canManage()) {
            TextView edit = Ui.text(this, "编辑", 12, Ui.GREEN_DARK, true);
            edit.setOnClickListener(v -> editNotice());
            nrow.addView(edit);
        }
        noticeCard.addView(nrow);
        TextView noticeText = Ui.text(this, notice.isEmpty() ? "还没有群公告" : notice, 13, Ui.MUTED, false);
        noticeText.setMaxLines(Integer.MAX_VALUE);
        LinearLayout.LayoutParams ntlp2 = Ui.lp(-1, -2);
        ntlp2.topMargin = Ui.dp(this, 6);
        noticeCard.addView(noticeText, ntlp2);
        body.addView(noticeCard);

        // 3. 全体禁言
        LinearLayout muteCard = card();
        muteCard.setPadding(Ui.dp(this, 16), Ui.dp(this, 10), Ui.dp(this, 16), Ui.dp(this, 10));
        LinearLayout muteRow = Ui.row(this);
        muteRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout muteTexts = Ui.column(this);
        muteTexts.addView(Ui.text(this, "全体禁言", 14.5f, Ui.INK, true));
        muteTexts.addView(Ui.text(this, canManage() ? "开启后仅群主/管理员可发言" : "仅群主/管理员可设置", 10.5f, Ui.MUTED, false));
        muteRow.addView(muteTexts, Ui.lp(0, -2, 1f));
        Switch muteSwitch = new Switch(this);
        muteSwitch.setChecked(group.optBoolean("mute_all", false));
        muteSwitch.setEnabled(canManage());
        muteSwitch.setOnCheckedChangeListener((btn, checked) -> setMute(checked, btn));
        muteRow.addView(muteSwitch);
        muteCard.addView(muteRow);
        body.addView(muteCard);

        // 4. 成员网格
        LinearLayout memberCard = card();
        memberCard.setPadding(Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 14));
        LinearLayout mhead = Ui.row(this);
        mhead.setPadding(Ui.dp(this, 4), 0, Ui.dp(this, 4), Ui.dp(this, 8));
        mhead.addView(Ui.text(this, "群成员 (" + members.length() + ")", 14, Ui.INK, true), Ui.lp(0, -2, 1f));
        if (canManage()) {
            TextView invite = Ui.text(this, "邀请", 12.5f, Ui.GREEN_DARK, true);
            invite.setOnClickListener(v -> pickInvite());
            mhead.addView(invite);
        }
        memberCard.addView(mhead);
        int columns = 5;
        LinearLayout gridRow = null;
        int used = 0;
        for (int i = 0; i < members.length(); i++) {
            JSONObject m = members.optJSONObject(i);
            if (m == null) continue;
            if (used % columns == 0) {
                gridRow = Ui.row(this);
                memberCard.addView(gridRow, Ui.lp(-1, -2));
            }
            final int uid = m.optInt("id", 0);
            final String mname = m.optString("name", "用户");
            final String role = m.optString("role", "member");
            LinearLayout cell = Ui.column(this);
            cell.setGravity(Gravity.CENTER_HORIZONTAL);
            cell.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 6));
            CircleImageView mv = new CircleImageView(this);
            mv.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 22)));
            cell.addView(mv, Ui.lp(Ui.dp(this, 44), Ui.dp(this, 44)));
            ImageLoader.load(m.optString("avatar", ""), mv);
            boolean mMuted = m.optBoolean("muted", false) || m.optBoolean("mute", false);
            boolean mKicked = m.optBoolean("kicked", false);
            if (mKicked || mMuted) {
                TextView flag = Ui.pill(this, mKicked ? "已移除" : "已禁言",
                        mKicked ? 0xFFB7B7BC : 0xFFF2994A, Color.WHITE);
                flag.setTextSize(8.5f);
                LinearLayout.LayoutParams flp = Ui.lp(-2, -2);
                flp.topMargin = Ui.dp(this, 3);
                cell.addView(flag, flp);
            }
            if (uid == Config.WEBMASTER) {
                TextView badge = Ui.pill(this, "站长", Config.WEBMASTER_COLOR, Color.WHITE);
                badge.setTextSize(8.5f);
                LinearLayout.LayoutParams blp = Ui.lp(-2, -2);
                blp.topMargin = Ui.dp(this, 3);
                cell.addView(badge, blp);
            }
            {
                String rolePill = "owner".equals(role) ? "群主" : ("admin".equals(role) ? "管理员" : "");
                if (!rolePill.isEmpty()) {
                    TextView badge = Ui.pill(this, rolePill, "owner".equals(role) ? Ui.GREEN : 0xFF7A8AA8, Color.WHITE);
                    badge.setTextSize(8.5f);
                    LinearLayout.LayoutParams blp = Ui.lp(-2, -2);
                    blp.topMargin = Ui.dp(this, 3);
                    cell.addView(badge, blp);
                }
            }
            TextView label = Ui.text(this, mname, 10.5f, Ui.MUTED, false);
            label.setSingleLine(true);
            label.setEllipsize(android.text.TextUtils.TruncateAt.END);
            label.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams llp = Ui.lp(-1, -2);
            llp.topMargin = Ui.dp(this, 3);
            cell.addView(label, llp);
            final boolean fMuted = mMuted;
            final boolean fKicked = mKicked;
            cell.setOnClickListener(v -> memberTap(uid, mname, role, fMuted, fKicked));
            gridRow.addView(cell, Ui.lp(0, -2, 1f));
            used++;
        }
        body.addView(memberCard);

        // 5. 操作
        LinearLayout ops = card();
        ops.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 4));
        if (canManage()) {
            ops.addView(opRow("群成员管理", false, v -> {
                Intent it = new Intent(this, GroupManageActivity.class);
                it.putExtra("gid", gid);
                startActivity(it);
            }));
            ops.addView(opRow("修改群名称", false, v -> rename()));
            ops.addView(opRow("邀请好友入群", false, v -> pickInvite()));
            ops.addView(opRow("设置群头像", false, v -> avatarHint()));
        }
        JSONArray kickedList = group.optJSONArray("kicked");
        if (canManage() && kickedList != null && kickedList.length() > 0) {
            ops.addView(opRow("已移出成员 (" + kickedList.length() + ")", false, v -> showKicked(kickedList)));
        }
        ops.addView(opRow("群二维码", false, v -> {
            Intent it = new Intent(this, GroupQrActivity.class);
            it.putExtra("gid", gid);
            it.putExtra("name", group.optString("name", "群聊"));
            it.putExtra("join_link", group.optString("join_link", ""));
            startActivity(it);
        }));
        ops.addView(opRow("聊天背景", false, v -> ChatBackground.showMenu(this, gid, 0, REQ_CHATBG, null)));
        ops.addView(opRow("清除聊天记录", true, v -> askClearHistory()));
        ops.addView(opRow("退出群聊", true, v -> quit()));
        if (isOwner()) ops.addView(opRow("解散群聊", true, v -> dismiss()));
        body.addView(ops);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQ_CHATBG || resultCode != RESULT_OK || data == null || data.getData() == null) return;
        if (ChatBackground.save(this, ChatBackground.keyFor(gid, 0), data.getData())) {
            ToastCompat.show(this, "磨砂背景已应用");
        } else {
            ToastCompat.show(this, "这张图读不出来，换一张");
        }
    }

    /** 两级确认：先说明影响范围，再确认一次才真删 */
    private void askClearHistory() {
        new AlertDialog.Builder(this)
                .setTitle("清除聊天记录")
                .setMessage("只清空本机这个群的记录，其他成员的聊天不受影响，服务器也不删。")
                .setNegativeButton("取消", null)
                .setPositiveButton("继续", (d, w) -> askClearHistoryAgain())
                .show();
    }

    private void askClearHistoryAgain() {
        new AlertDialog.Builder(this)
                .setTitle("再确认一次")
                .setMessage("清除后本机看不到这个群的历史消息；再进会话会从服务器重新拉一份。")
                .setNegativeButton("取消", null)
                .setPositiveButton("清除", (d, w) -> {
                    ConversationCleaner.clear(0, gid);
                    ToastCompat.show(this, "本群聊天记录已清除");
                })
                .show();
    }

    private void showKicked(JSONArray kickedList) {
        java.util.ArrayList<String> items = new java.util.ArrayList<>();
        final java.util.ArrayList<Integer> uids = new java.util.ArrayList<>();
        for (int i = 0; i < kickedList.length() && i < 8; i++) {
            Object one = kickedList.opt(i);
            int uid = 0;
            String nm = "";
            if (one instanceof JSONObject) {
                JSONObject o = (JSONObject) one;
                uid = o.optInt("id", 0);
                nm = o.optString("name", "");
            } else if (one != null) {
                try { uid = Integer.parseInt(String.valueOf(one)); } catch (Exception ignored) { }
            }
            if (uid <= 0) continue;
            items.add("恢复 " + (nm.isEmpty() ? ("UID " + uid) : nm));
            uids.add(uid);
        }
        if (items.isEmpty()) { ToastCompat.show(this, "没有被移出的成员"); return; }
        final String[] arr = items.toArray(new String[0]);
        new AlertDialog.Builder(this)
                .setTitle("已移出成员")
                .setItems(arr, (d, which) -> groupOp("/group_unkick", uids.get(which)))
                .setNegativeButton("关闭", null)
                .show();
    }

    private View opRow(String title, boolean danger, View.OnClickListener click) {
        LinearLayout row = Ui.row(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.dp(this, 16), Ui.dp(this, 15), Ui.dp(this, 16), Ui.dp(this, 15));
        TextView t = Ui.text(this, title, 14.5f, danger ? Ui.DANGER : Ui.INK, false);
        row.addView(t, Ui.lp(0, -2, 1f));
        if (!danger) row.addView(Ui.text(this, "›", 17, Ui.MUTED, false));
        row.setOnClickListener(click);
        return row;
    }

    /** 底部弹出成员资料：头像、名字、签名、TA 的动态 */
    private void memberTap(final int uid, final String name, final String role, final boolean muted, final boolean kicked) {
        if (uid == 0) return;
        if (uid == App.myId()) return;

        android.app.Dialog sheet = new android.app.Dialog(this);
        LinearLayout box = Ui.column(this);
        box.setBackground(Ui.shape(Ui.WHITE, Ui.dp(this, 22)));
        box.setPadding(Ui.dp(this, 20), Ui.dp(this, 18), Ui.dp(this, 20), Ui.dp(this, 18));

        LinearLayout top = Ui.row(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        CircleImageView avatar = new CircleImageView(this);
        avatar.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 30)));
        top.addView(avatar, Ui.lp(Ui.dp(this, 60), Ui.dp(this, 60)));
        LinearLayout info = Ui.column(this);
        final TextView nameView = Ui.text(this, name, 17, Ui.INK, true);
        final TextView signView = Ui.text(this, "加载中…", 12, Ui.MUTED, false);
        info.addView(nameView);
        LinearLayout.LayoutParams slp = Ui.lp(-1, -2);
        slp.topMargin = Ui.dp(this, 4);
        info.addView(signView, slp);
        info.addView(Ui.text(this, "UID " + uid, 11, Ui.MUTED, false));
        LinearLayout.LayoutParams ilp = Ui.lp(0, -2, 1f);
        ilp.leftMargin = Ui.dp(this, 14);
        top.addView(info, ilp);
        box.addView(top);

        TextView postsTitle = Ui.text(this, "TA 的动态", 13, Ui.INK, true);
        LinearLayout.LayoutParams ptlp = Ui.lp(-1, -2);
        ptlp.topMargin = Ui.dp(this, 16);
        box.addView(postsTitle, ptlp);

        final LinearLayout posts = Ui.column(this);
        LinearLayout.LayoutParams plp = Ui.lp(-1, -2);
        plp.topMargin = Ui.dp(this, 6);
        box.addView(posts, plp);

        LinearLayout actions = Ui.row(this);
        LinearLayout.LayoutParams alp = Ui.lp(-1, -2);
        alp.topMargin = Ui.dp(this, 14);
        box.addView(actions, alp);
        TextView open = Ui.text(this, "查看主页", 13, Ui.GREEN_DARK, true);
        open.setGravity(Gravity.CENTER);
        open.setBackground(Ui.ripple(Ui.SOFT, Ui.dp(this, 12)));
        actions.addView(open, Ui.lp(0, Ui.dp(this, 44), 1f));
        open.setOnClickListener(v -> {
            sheet.dismiss();
            startActivity(new Intent(this, ProfileActivity.class).putExtra("uid", uid));
        });
        TextView addFriend = Ui.text(this, "加好友", 13, Ui.INK, true);
        addFriend.setGravity(Gravity.CENTER);
        addFriend.setBackground(Ui.ripple(Ui.SOFT, Ui.dp(this, 12)));
        LinearLayout.LayoutParams aflp = Ui.lp(0, Ui.dp(this, 44), 1f);
        aflp.leftMargin = Ui.dp(this, 10);
        actions.addView(addFriend, aflp);
        addFriend.setOnClickListener(v -> {
            JSONObject body = new JSONObject();
            try { body.put("to", uid); body.put("msg", "来自群聊的好友请求"); } catch (Exception ignored) {}
            Api.post("/friend_req", body, (json, error) -> {
                if (error != null || json == null || !Api.ok(json)) {
                    ToastCompat.show(this, "好友请求发送失败");
                    return;
                }
                ToastCompat.show(this, "好友请求已发送");
                sheet.dismiss();
            });
        });
        boolean myOwner = isOwner();
        boolean targetOwner = "owner".equals(role);
        boolean targetAdmin = "admin".equals(role);
        boolean canTouch = myOwner ? !targetOwner : (canManage() && !targetOwner && !targetAdmin);
        if (canTouch) {
            TextView manage = Ui.text(this, "管理", 13, Ui.DANGER, true);
            manage.setGravity(Gravity.CENTER);
            manage.setBackground(Ui.ripple(Ui.SOFT, Ui.dp(this, 12)));
            LinearLayout.LayoutParams mlp = Ui.lp(0, Ui.dp(this, 44), 1f);
            mlp.leftMargin = Ui.dp(this, 10);
            actions.addView(manage, mlp);
            manage.setOnClickListener(v -> {
                sheet.dismiss();
                manageMember(uid, name, role, muted, kicked);
            });
        }

        sheet.setContentView(box);
        android.view.Window win = sheet.getWindow();
        if (win != null) {
            win.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
            win.setGravity(Gravity.BOTTOM);
            win.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            win.setDimAmount(0.3f);
            win.addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        }
        sheet.show();

        Api.get("/profile?id=" + uid, (json, error) -> {
            if (json == null) return;
            JSONObject u = Api.obj(json, "user");
            if (u == null) return;
            String realName = u.optString("name", name);
            nameView.setText(realName);
            String sign = u.optString("signature", "");
            signView.setText(sign.isEmpty() ? "这个人很懒，什么都没写" : sign);
            ImageLoader.load(u.optString("avatar", ""), avatar);
        });

        Api.get("/moments", (json, error) -> {
            if (json == null) return;
            JSONArray all = Api.arr(json, "moments");
            int shown = 0;
            for (int i = 0; i < all.length() && shown < 5; i++) {
                JSONObject m = all.optJSONObject(i);
                if (m == null || m.optInt("user_id", 0) != uid) continue;
                String text = m.optString("content", "");
                if (text.isEmpty()) text = "[图片]";
                TextView row = Ui.text(this, text, 12.5f, Ui.INK, false);
                row.setMaxLines(2);
                row.setPadding(0, Ui.dp(this, 5), 0, Ui.dp(this, 5));
                posts.addView(row);
                shown++;
            }
            if (shown == 0) posts.addView(Ui.text(this, "还没有发布过动态", 12, Ui.MUTED, false));
        });
    }

    private void manageMember(int uid, String name, String role, boolean muted, boolean kicked) {
        java.util.ArrayList<String> items = new java.util.ArrayList<>();
        boolean myOwner = isOwner();
        if (myOwner && "member".equals(role)) items.add("设为管理员");
        if (myOwner && "admin".equals(role)) items.add("取消管理员");
        if (kicked) {
            items.add("恢复成员");
        } else {
            items.add(muted ? "解除禁言" : "禁言");
            items.add("移出群聊");
        }
        if (myOwner) items.add("转让群主");
        final String[] arr = items.toArray(new String[0]);
        new AlertDialog.Builder(this)
                .setTitle(name)
                .setItems(arr, (d, which) -> {
                    String label = arr[which];
                    if (label.equals("设为管理员")) groupOp("/group_set_admin", uid);
                    else if (label.equals("取消管理员")) groupOp("/group_unset_admin", uid);
                    else if (label.equals("禁言")) muteMember(uid, true);
                    else if (label.equals("解除禁言")) muteMember(uid, false);
                    else if (label.equals("移出群聊")) groupOp("/group_kick", uid);
                    else if (label.equals("恢复成员")) groupOp("/group_unkick", uid);
                    else if (label.equals("转让群主")) groupOp("/group_transfer", uid);
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void muteMember(int uid, boolean on) {
        JSONObject body = new JSONObject();
        try { body.put("gid", gid).put("uid", uid).put("on", on); } catch (Exception ignored) {}
        Api.post("/group_mute_member", body, (json, error) -> {
            if (error != null || json == null || !Api.ok(json)) {
                ToastCompat.show(this, Api.error(json, error != null ? error : "设置失败"));
                return;
            }
            ToastCompat.show(this, on ? "已禁言该成员" : "已解除禁言");
            GroupCache.clear(gid);
            load();
        });
    }

    private void groupOp(String path, int uid) {
        JSONObject body = new JSONObject();
        try { body.put("gid", gid).put("uid", uid); } catch (Exception ignored) {}
        Api.post(path, body, (json, error) -> {
            if (error != null || json == null || !Api.ok(json)) {
                ToastCompat.show(this, Api.error(json, error != null ? error : "操作失败"));
                return;
            }
            GroupCache.clear(gid);
            load();
        });
    }

    private void rename() {
        if (!canManage()) { ToastCompat.show(this, "仅群主/管理员可改群名"); return; }
        EditText input = Ui.field(this, "新的群名称");
        input.setText(group == null ? "" : group.optString("name", ""));
        LinearLayout box = Ui.column(this);
        box.setPadding(Ui.dp(this, 18), Ui.dp(this, 8), Ui.dp(this, 18), 0);
        box.addView(input, Ui.lp(-1, Ui.dp(this, 52)));
        new AlertDialog.Builder(this)
                .setTitle("修改群名称")
                .setView(box)
                .setNegativeButton("取消", null)
                .setPositiveButton("保存", (d, w) -> {
                    String name = input.getText().toString().trim();
                    if (name.isEmpty()) return;
                    JSONObject body = new JSONObject();
                    try { body.put("gid", gid).put("name", name); } catch (Exception ignored) {}
                    Api.post("/group_rename", body, (json, error) -> {
                        if (error != null || json == null || !Api.ok(json)) {
                            ToastCompat.show(this, Api.error(json, error != null ? error : "改名失败"));
                            return;
                        }
                        GroupCache.clear(gid);
                        load();
                    });
                })
                .show();
    }

    private void editNotice() {
        EditText input = Ui.field(this, "群公告内容");
        input.setText(group == null ? "" : group.optString("notice", ""));
        LinearLayout box = Ui.column(this);
        box.setPadding(Ui.dp(this, 18), Ui.dp(this, 8), Ui.dp(this, 18), 0);
        box.addView(input, Ui.lp(-1, Ui.dp(this, 96)));
        new AlertDialog.Builder(this)
                .setTitle("修改群公告")
                .setView(box)
                .setNegativeButton("取消", null)
                .setPositiveButton("保存", (d, w) -> {
                    JSONObject body = new JSONObject();
                    try { body.put("gid", gid).put("notice", input.getText().toString().trim()); } catch (Exception ignored) {}
                    Api.post("/group_notice", body, (json, error) -> {
                        GroupCache.clear(gid);
                        load();
                    });
                })
                .show();
    }

    private void setMute(boolean on, android.widget.CompoundButton toggle) {
        if (!canManage()) {
            toggle.setChecked(!on);
            ToastCompat.show(this, "仅群主/管理员可设置");
            return;
        }
        JSONObject body = new JSONObject();
        try { body.put("gid", gid).put("on", on); } catch (Exception ignored) {}
        Api.post("/group_mute", body, (json, error) -> {
            if (error != null || json == null || !Api.ok(json)) {
                toggle.setChecked(!on);
                ToastCompat.show(this, Api.error(json, error != null ? error : "设置失败"));
                return;
            }
            try {
                JSONObject patched = new JSONObject(group.toString());
                patched.put("mute_all", on);
                group = patched;
                GroupCache.put(gid, patched);
            } catch (Exception ignored) {}
            ToastCompat.show(this, on ? "已开启全员禁言" : "已关闭全员禁言");
            load();
        });
    }

    private void pickInvite() {
        InvitePicker.show(this, gid, this::load);
    }

    private void avatarHint() {
        if (!canManage()) { ToastCompat.show(this, "仅群主/管理员可改头像"); return; }
        ToastCompat.show(this, "群头像请在群设置里更换");
    }

    private void quit() {
        new AlertDialog.Builder(this)
                .setTitle("退出群聊")
                .setMessage("退出后将不再接收该群消息")
                .setNegativeButton("取消", null)
                .setPositiveButton("退出", (d, w) -> {
                    JSONObject body = new JSONObject();
                    try { body.put("gid", gid); } catch (Exception ignored) {}
                    Api.post("/group_quit", body, (json, error) -> {
                        GroupCache.clear(gid);
                        MessageStore.save(0, gid, new JSONArray());
                        finish();
                    });
                })
                .show();
    }

    private void dismiss() {
        new AlertDialog.Builder(this)
                .setTitle("解散群聊")
                .setMessage("解散后所有成员都会被移出，无法恢复")
                .setNegativeButton("取消", null)
                .setPositiveButton("解散", (d, w) -> {
                    JSONObject body = new JSONObject();
                    try { body.put("gid", gid); } catch (Exception ignored) {}
                    Api.post("/group_delete", body, (json, error) -> {
                        GroupCache.clear(gid);
                        MessageStore.save(0, gid, new JSONArray());
                        finish();
                    });
                })
                .show();
    }
}