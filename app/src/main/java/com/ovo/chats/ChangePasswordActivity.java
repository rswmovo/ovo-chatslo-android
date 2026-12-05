package com.ovo.chats;

import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import org.json.JSONObject;

public class ChangePasswordActivity extends PageBase {
    private EditText oldPwd, newPwd, again;

    @Override protected void onBuild() {
        setTitle2("修改密码");
        body.addView(hint("修改后所有设备将退出登录，需要用新密码重新登录。"));
        oldPwd = field("原密码");
        newPwd = field("新密码（至少 6 位）");
        again = field("再次输入新密码");
        body.addView(oldPwd);
        body.addView(newPwd);
        body.addView(again);
        android.widget.TextView btn = Ui.text(this, "确认修改", 15, 0xFFFFFFFF, true);
        btn.setGravity(android.view.Gravity.CENTER);
        btn.setBackground(Ui.ripple(Ui.GREEN, Ui.dp(this, 16)));
        LinearLayoutAdd(btn);
        btn.setOnClickListener(v -> submit());
    }

    private void LinearLayoutAdd(android.view.View v) {
        LinearLayoutHelper.add(body, v);
    }

    private EditText field(String hintText) {
        EditText e = new EditText(this);
        e.setHint(hintText);
        e.setSingleLine(true);
        e.setTextSize(14);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        e.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 14)));
        e.setPadding(Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 16), Ui.dp(this, 12));
        LinearLayout.LayoutParams lp = Ui.lp(-1, Ui.dp(this, 48));
        lp.bottomMargin = Ui.dp(this, 10);
        e.setLayoutParams(lp);
        return e;
    }

    private void submit() {
        String o = oldPwd.getText().toString(), n = newPwd.getText().toString(), a = again.getText().toString();
        if (o.isEmpty() || n.isEmpty()) { ToastCompat.show(this, "请填写完整"); return; }
        if (n.length() < 6) { ToastCompat.show(this, "新密码至少 6 位"); return; }
        if (!n.equals(a)) { ToastCompat.show(this, "两次输入不一致"); return; }
        try {
            JSONObject b = new JSONObject();
            b.put("old_password", o);
            b.put("new_password", n);
            Api.post("/change_password", b, (json, error) -> {
                if (error != null || !Api.ok(json)) { ToastCompat.show(this, Api.error(json, "修改失败")); return; }
                ToastCompat.show(this, "密码已修改，请重新登录");
                App.logout();
                android.content.Intent it = new android.content.Intent(this, LoginActivity.class);
                it.setFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK | android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(it);
                finish();
            });
        } catch (Exception ignored) {}
    }
}
