package com.ovo.chats;

import android.content.Intent;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

/** 注销账号：输密码确认 → /account_delete → 回登录页 */
public class AccountDeleteActivity extends PageBase {
    private EditText passwordField;
    private TextView stateView;

    @Override protected void onBuild() {
        setTitle2("注销账号");
        body.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 16), Ui.dp(this, 30));

        String text = "注销后会发生这些事：\n\n"
                + "• 这个账号立刻无法登录，所有设备下线\n"
                + "• 昵称、头像、密码、邮箱清空，账号名和邮箱可以重新注册\n"
                + "• 好友、群成员、帖子主页与帖子、点赞收藏投币、推送全部清空\n"
                + "• 你在别人聊天记录里显示为「已注销用户」\n\n"
                + "这个操作不能撤销。只想换号请用「退出登录」。";
        TextView bodyText = Ui.text(this, text, 13, Ui.MUTED, false);
        bodyText.setLineSpacing(Ui.dp(this, 4), 1f);
        body.addView(bodyText, Ui.lp(-1, -2));

        passwordField = Ui.field(this, "输入当前密码确认");
        passwordField.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        LinearLayout.LayoutParams plp = Ui.lp(-1, Ui.dp(this, 48));
        plp.topMargin = Ui.dp(this, 18);
        body.addView(passwordField, plp);

        stateView = Ui.text(this, "", 11.5f, Ui.MUTED, false);
        LinearLayout.LayoutParams slp = Ui.lp(-1, -2);
        slp.topMargin = Ui.dp(this, 8);
        body.addView(stateView, slp);

        TextView confirm = Ui.text(this, "确认注销", 15, 0xFFFFFFFF, true);
        confirm.setGravity(Gravity.CENTER);
        confirm.setBackground(Ui.ripple(Ui.DANGER, Ui.dp(this, 24)));
        LinearLayout.LayoutParams clp = Ui.lp(-1, Ui.dp(this, 48));
        clp.topMargin = Ui.dp(this, 14);
        body.addView(confirm, clp);
        confirm.setOnClickListener(v -> ask());
    }

    private void ask() {
        final String pwd = passwordField.getText().toString();
        if (pwd.isEmpty()) {
            ToastCompat.show(this, "请输入密码");
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("确定注销？")
                .setMessage("账号一旦注销无法恢复，数据全部清空。")
                .setNegativeButton("再想想", null)
                .setPositiveButton("注销", (d, w) -> doDelete(pwd))
                .show();
    }

    private void doDelete(String pwd) {
        stateView.setText("正在注销…");
        try {
            JSONObject b = new JSONObject();
            b.put("password", pwd);
            Api.post("/account_delete", b, (json, error) -> {
                if (error != null || json == null) {
                    stateView.setText(error == null ? "注销失败，请检查密码" : error);
                    return;
                }
                stateView.setText("已注销");
                App.logout();
                Intent it = new Intent(this, LoginActivity.class);
                it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(it);
                finish();
            });
        } catch (Exception ignored) {}
    }
}
