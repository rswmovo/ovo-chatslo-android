package com.ovo.chats;

import android.content.Intent;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class GroupCreateActivity extends PageBase {
    private EditText nameField;
    private LinearLayout friendBox;
    private final List<Integer> picked = new ArrayList<>();
    private TextView countView;

    @Override protected void onBuild() {
        setTitle2("创建群聊");
        nameField = new EditText(this);
        nameField.setHint("群名称");
        nameField.setSingleLine(true);
        nameField.setTextSize(14);
        nameField.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 14)));
        nameField.setPadding(Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 16), Ui.dp(this, 12));
        body.addView(nameField, Ui.lp(-1, Ui.dp(this, 48)));

        countView = Ui.text(this, "选择成员（0）", 12, Ui.MUTED, false);
        countView.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 6));
        body.addView(countView);

        friendBox = Ui.column(this);
        body.addView(friendBox);

        TextView create = Ui.text(this, "创建", 15, 0xFFFFFFFF, true);
        create.setGravity(Gravity.CENTER);
        create.setBackground(Ui.ripple(Ui.GREEN, Ui.dp(this, 16)));
        LinearLayout.LayoutParams lp = Ui.lp(-1, Ui.dp(this, 46));
        lp.topMargin = Ui.dp(this, 14);
        body.addView(create, lp);
        create.setOnClickListener(v -> submit());

        Api.get("/friends", (json, error) -> {
            if (json == null) return;
            JSONArray arr = Api.arr(json, "friends");
            if (arr.length() == 0) { friendBox.addView(hint("还没有好友，先去加好友")); return; }
            for (int i = 0; i < arr.length(); i++) {
                final JSONObject u = arr.optJSONObject(i);
                if (u == null) continue;
                final int uid = u.optInt("id", 0);
                final TextView row = Ui.text(this, Remarks.get(this, uid, u.optString("name", "用户")), 14, Ui.INK, false);
                row.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 14)));
                row.setPadding(Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 16), Ui.dp(this, 12));
                LinearLayout.LayoutParams lp2 = Ui.lp(-1, -2);
                lp2.bottomMargin = Ui.dp(this, 8);
                row.setLayoutParams(lp2);
                row.setOnClickListener(v -> {
                    if (picked.contains(uid)) picked.remove(Integer.valueOf(uid));
                    else picked.add(uid);
                    row.setTextColor(picked.contains(uid) ? Ui.GREEN_DARK : Ui.INK);
                    row.setBackground(Ui.shape(picked.contains(uid) ? Ui.BUBBLE_ME : Ui.SOFT, Ui.dp(this, 14)));
                    countView.setText("选择成员（" + picked.size() + "）");
                });
                friendBox.addView(row);
            }
        });
    }

    private void submit() {
        String name = nameField.getText().toString().trim();
        if (name.isEmpty()) { ToastCompat.show(this, "写个群名"); return; }
        if (picked.isEmpty()) { ToastCompat.show(this, "至少选一个成员"); return; }
        try {
            JSONObject b = new JSONObject();
            b.put("name", name);
            JSONArray members = new JSONArray();
            for (int id : picked) members.put(id);
            b.put("members", members);
            Api.post("/group_create", b, (json, error) -> {
                if (error != null || !Api.ok(json)) { ToastCompat.show(this, Api.error(json, "创建失败")); return; }
                JSONObject g = Api.obj(json, "group");
                ToastCompat.show(this, "群已创建");
                if (g != null) {
                    startActivity(new Intent(this, ChatActivity.class)
                            .putExtra("gid", g.optInt("id", 0))
                            .putExtra("name", g.optString("name", name)));
                }
                finish();
            });
        } catch (Exception ignored) {}
    }
}
