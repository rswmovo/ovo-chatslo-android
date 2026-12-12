package com.ovo.chats;

import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.JSONObject;

/** 加好友：整页表单，UID + 验证消息 + 发送请求（与 iOS 2.5.4 一致） */
public class AddFriendActivity extends PageBase {
    private EditText uidField;
    private EditText msgField;

    @Override protected void onBuild() {
        setTitle2("添加好友");

        LinearLayout card = Ui.column(this);
        card.setBackground(Ui.shape(Ui.WHITE, Ui.dp(this, 20)));
        card.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16));
        body.addView(card, Ui.lp(-1, -2));

        uidField = Ui.field(this, "对方 UID");
        uidField.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        uidField.setSingleLine(true);
        card.addView(uidField, Ui.lp(-1, Ui.dp(this, 46)));

        LinearLayout.LayoutParams gap = Ui.lp(-1, Ui.dp(this, 46));
        gap.topMargin = Ui.dp(this, 12);
        msgField = Ui.field(this, "验证消息（可留空）");
        msgField.setSingleLine(true);
        card.addView(msgField, gap);

        TextView hint = Ui.text(this, "输入对方 UID 即可发送好友请求，对方同意后出现在好友列表。",
                11.5f, Ui.MUTED, false);
        LinearLayout.LayoutParams hlp = Ui.lp(-1, -2);
        hlp.topMargin = Ui.dp(this, 12);
        card.addView(hint, hlp);

        TextView send = Ui.text(this, "发送好友请求", 15, 0xFFFFFFFF, true);
        send.setGravity(android.view.Gravity.CENTER);
        send.setBackground(Ui.shape(Ui.GREEN, Ui.dp(this, 24)));
        LinearLayout.LayoutParams slp = Ui.lp(-1, Ui.dp(this, 48));
        slp.topMargin = Ui.dp(this, 20);
        body.addView(send, slp);
        send.setOnClickListener(v -> sendRequest());
    }

    private void sendRequest() {
        String uid = uidField.getText().toString().trim();
        if (uid.isEmpty()) { ToastCompat.show(this, "先填对方 UID"); return; }
        int target;
        try { target = Integer.parseInt(uid); }
        catch (Exception e) { ToastCompat.show(this, "UID 只填数字"); return; }
        try {
            JSONObject b = new JSONObject();
            b.put("to", target);
            b.put("msg", msgField.getText().toString().trim());
            Api.post("/friend_req", b, (json, error) -> {
                boolean ok = error == null && Api.ok(json);
                ToastCompat.show(this, ok ? "请求已发送" : Api.error(json, "发送失败"));
                if (ok) finish();
            });
        } catch (Exception ignored) {}
    }
}
