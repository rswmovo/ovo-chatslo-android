package com.ovo.chats;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

/** 注册：必须邮箱收验证码，账号 ID 只能是字母数字下划线 */
public class RegisterActivity extends Activity {
    private static int BG() { return Ui.DARK ? 0xFF0E0E11 : 0xFFFBF8FF; }
    private static int CARD() { return Ui.DARK ? 0xFF17171B : 0xFFFFFFFF; }
    private static int FIELD() { return Ui.DARK ? 0xFF232329 : 0xFFF2EFF8; }
    private static int TEXT() { return Ui.DARK ? 0xFFFFFFFF : 0xFF17141F; }
    private static int SUB() { return Ui.DARK ? 0xFF9A9AA2 : 0xFF6B6579; }
    private static int BLUE() { return Ui.DARK ? 0xFF2F6BFF : 0xFF2E5CF0; }
    private static int ON_BLUE() { return 0xFF0B0B0F; }

    private EditText emailField, codeField, nameField, passField;
    private TextView codeBtn, status;
    private int countdown = 0;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(BG());
        getWindow().getDecorView().setSystemUiVisibility(Ui.DARK ? 0 : View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        getWindow().getDecorView().setSystemUiVisibility(0);

        FrameLayout host = new FrameLayout(this);
        host.setBackgroundColor(BG());
        setContentView(host);

        android.widget.ScrollView scroll = new android.widget.ScrollView(this);
        scroll.setFillViewport(true);
        host.addView(scroll, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout col = Ui.column(this);
        col.setPadding(Ui.dp(this, 22), Ui.dp(this, 52), Ui.dp(this, 22), Ui.dp(this, 28));
        scroll.addView(col, new android.widget.ScrollView.LayoutParams(-1, -2));

        TextView back = Ui.text(this, "←  返回", 14, SUB(), false);
        back.setPadding(0, 0, 0, Ui.dp(this, 16));
        back.setOnClickListener(v -> finish());
        col.addView(back);

        TextView title = Ui.text(this, "注册新账号", 28, TEXT(), true);
        col.addView(title);

        TextView sub = Ui.text(this, "需要邮箱接收验证码，账号 ID 之后用于登录", 13, SUB(), false);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        slp.topMargin = Ui.dp(this, 6);
        col.addView(sub, slp);

        LinearLayout card = Ui.column(this);
        card.setBackground(Ui.shape(CARD(), Ui.dp(this, 28)));
        card.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 18));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-1, -2);
        clp.topMargin = Ui.dp(this, 20);
        col.addView(card, clp);

        card.addView(label("邮箱"));
        emailField = input("name@example.com", false);
        card.addView(emailField, boxLp(0));

        card.addView(label("验证码"));
        LinearLayout codeRow = Ui.row(this);
        codeField = input("6 位验证码", false);
        codeField.setInputType(InputType.TYPE_CLASS_NUMBER);
        LinearLayout.LayoutParams cflp = new LinearLayout.LayoutParams(0, Ui.dp(this, 56), 1f);
        codeRow.addView(codeField, cflp);
        codeBtn = Ui.text(this, "获取验证码", 13, Color.WHITE, true);
        codeBtn.setGravity(Gravity.CENTER);
        codeBtn.setBackground(Ui.ripple(BLUE(), Ui.dp(this, 18)));
        LinearLayout.LayoutParams cblp = new LinearLayout.LayoutParams(Ui.dp(this, 108), Ui.dp(this, 56));
        cblp.leftMargin = Ui.dp(this, 10);
        codeRow.addView(codeBtn, cblp);
        codeBtn.setOnClickListener(v -> sendCode());
        LinearLayout.LayoutParams crlp = boxLp(8);
        card.addView(codeRow, crlp);

        card.addView(label("账号 ID"));
        nameField = input("4-20 位字母、数字或下划线", false);
        card.addView(nameField, boxLp(8));

        card.addView(label("密码"));
        passField = input("至少 3 位", true);
        card.addView(passField, boxLp(8));

        TextView submit = Ui.text(this, "→  注册", 17, ON_BLUE(), true);
        submit.setGravity(Gravity.CENTER);
        submit.setBackground(Ui.ripple(BLUE(), Ui.dp(this, 30)));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 60));
        blp.topMargin = Ui.dp(this, 22);
        col.addView(submit, blp);
        submit.setOnClickListener(v -> doRegister());

        status = Ui.text(this, "", 12, SUB(), false);
        status.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams stp = new LinearLayout.LayoutParams(-1, -2);
        stp.topMargin = Ui.dp(this, 12);
        col.addView(status, stp);
    }

    private TextView label(String s) {
        TextView t = Ui.text(this, s, 13.5f, TEXT(), false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = Ui.dp(this, 6);
        t.setLayoutParams(lp);
        return t;
    }

    private LinearLayout.LayoutParams boxLp(int top) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 56));
        lp.topMargin = Ui.dp(this, 8 + top);
        return lp;
    }

    private EditText input(String hint, boolean password) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setHintTextColor(0xFF6E6E78);
        e.setTextColor(TEXT());
        e.setTextSize(15);
        e.setSingleLine(true);
        e.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        e.setBackground(Ui.shape(FIELD(), Ui.dp(this, 20)));
        e.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 16), 0);
        if (password) e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        return e;
    }

    private void sendCode() {
        String email = emailField.getText().toString().trim();
        if (!email.contains("@")) { status.setText("先填常用邮箱"); return; }
        codeBtn.setEnabled(false);
        codeBtn.setText("发送中…");
        try {
            JSONObject body = new JSONObject();
            body.put("email", email).put("scene", "register");
            Api.post("/email_code", body, (json, error) -> {
                if (error != null) { status.setText("发送失败：" + error); resetCodeBtn(); return; }
                if (json == null || !Api.ok(json)) {
                    status.setText(Api.error(json, "发送失败"));
                    resetCodeBtn();
                    return;
                }
                status.setText("验证码已发到 " + email);
                countdown = 60;
                tick();
            });
        } catch (Exception e) { resetCodeBtn(); }
    }

    private void resetCodeBtn() {
        codeBtn.setEnabled(true);
        codeBtn.setText("获取验证码");
    }

    private void tick() {
        if (countdown <= 0) { resetCodeBtn(); return; }
        codeBtn.setText(countdown + " 秒后重发");
        countdown--;
        codeBtn.postDelayed(this::tick, 1000);
    }

    private void doRegister() {
        String email = emailField.getText().toString().trim();
        String code = codeField.getText().toString().trim();
        String name = nameField.getText().toString().trim();
        String pass = passField.getText().toString();
        if (email.isEmpty() || code.isEmpty()) { status.setText("邮箱和验证码要填完整"); return; }
        if (!name.matches("[A-Za-z0-9_]{4,20}")) { status.setText("账号 ID 需 4-20 位字母、数字或下划线"); return; }
        if (pass.length() < 3) { status.setText("密码至少 3 位"); return; }
        status.setText("正在注册…");
        try {
            JSONObject body = new JSONObject();
            body.put("email", email).put("code", code).put("name", name).put("password", pass);
            Api.post("/register", body, (json, error) -> {
                if (error != null) { status.setText("网络错误：" + error); return; }
                if (json == null || !Api.ok(json)) { status.setText(Api.error(json, "注册失败")); return; }
                String token = json.optString("token", "");
                if (token.isEmpty()) { status.setText("注册响应异常"); return; }
                App.saveSession(token, json.optJSONObject("user"));
                ToastCompat.show(RegisterActivity.this, "注册成功，已加入官方群");
                startActivity(new android.content.Intent(RegisterActivity.this, MainActivity.class));
                finishAffinity();
            });
        } catch (Exception e) { status.setText("请求失败"); }
    }
}