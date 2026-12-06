package com.ovo.chats;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONObject;

public class BindEmailActivity extends Activity {

    private EditText mailField;
    private EditText codeField;
    private TextView status;
    private TextView codeBtn;
    private int left = 0;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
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
        head.addView(Ui.title(this, "绑定邮箱", 17), Ui.lp(0, -2, 1f));
        col.addView(head);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        col.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));

        LinearLayout body = Ui.column(this);
        body.setPadding(Ui.dp(this, 18), Ui.dp(this, 8), Ui.dp(this, 18), Ui.dp(this, 28));
        scroll.addView(body, new ScrollView.LayoutParams(-1, -2));

        status = Ui.text(this, "用于找回账号、重置密码", 12.5f, Ui.MUTED, false);
        body.addView(status, Ui.lp(-1, -2));

        LinearLayout card = Ui.column(this);
        card.setBackground(Ui.shape(Ui.WHITE, Ui.dp(this, 22)));
        card.setPadding(Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 18));
        LinearLayout.LayoutParams clp = Ui.lp(-1, -2);
        clp.topMargin = Ui.dp(this, 14);
        body.addView(card, clp);

        card.addView(Ui.text(this, "邮箱", 13, Ui.MUTED, false));
        mailField = Ui.field(this, "name@example.com");
        mailField.setInputType(android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        LinearLayout.LayoutParams fp = Ui.lp(-1, Ui.dp(this, 54));
        fp.topMargin = Ui.dp(this, 6);
        card.addView(mailField, fp);

        card.addView(Ui.text(this, "验证码", 13, Ui.MUTED, false));
        LinearLayout codeRow = Ui.row(this);
        codeField = Ui.field(this, "6 位验证码");
        codeField.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        codeRow.addView(codeField, Ui.lp(0, Ui.dp(this, 54), 1f));
        codeBtn = Ui.text(this, "获取验证码", 13, Color.WHITE, true);
        codeBtn.setGravity(Gravity.CENTER);
        codeBtn.setBackground(Ui.ripple(Ui.GREEN, Ui.dp(this, 16)));
        LinearLayout.LayoutParams cbp = Ui.lp(Ui.dp(this, 104), Ui.dp(this, 54));
        cbp.leftMargin = Ui.dp(this, 8);
        codeRow.addView(codeBtn, cbp);
        codeBtn.setOnClickListener(v -> sendCode());
        LinearLayout.LayoutParams crp = Ui.lp(-1, -2);
        crp.topMargin = Ui.dp(this, 6);
        card.addView(codeRow, crp);

        TextView submit = Ui.text(this, "绑定", 16, Ui.WHITE, true);
        submit.setGravity(Gravity.CENTER);
        submit.setBackground(Ui.ripple(Ui.GREEN, Ui.dp(this, 26)));
        LinearLayout.LayoutParams sbp = Ui.lp(-1, Ui.dp(this, 54));
        sbp.topMargin = Ui.dp(this, 18);
        body.addView(submit, sbp);
        submit.setOnClickListener(v -> save());

        loadMine();
    }

    private void loadMine() {
        Api.get("/email_my", (json, error) -> {
            if (json == null) return;
            String mail = json.optString("email", "");
            if (!mail.isEmpty()) {
                status.setText("当前已绑定 " + mail + "，换绑会覆盖旧邮箱");
                mailField.setText(mail);
            }
        });
    }

    private void toast(String text) {
        status.setText(text);
        ToastCompat.show(this, text);
    }

    private void sendCode() {
        if (left > 0) return;
        String email = mailField.getText().toString().trim();
        if (!email.contains("@")) { toast("先填完整邮箱"); return; }
        status.setText("正在发送验证码…");
        JSONObject body = new JSONObject();
        try { body.put("email", email).put("scene", "bind"); } catch (Exception ignored) {}
        Api.post("/email_code", body, (json, error) -> {
            if (error != null || json == null || !Api.ok(json)) {
                toast(Api.error(json, error != null ? error : "发送失败"));
                return;
            }
            toast("验证码已发送到 " + email + "，10 分钟内有效");
            left = 60;
            tick();
        });
    }

    private void tick() {
        if (left <= 0) {
            codeBtn.setText("获取验证码");
            codeBtn.setAlpha(1f);
            return;
        }
        codeBtn.setText(left + " 秒");
        codeBtn.setAlpha(0.6f);
        left--;
        codeBtn.postDelayed(this::tick, 1000);
    }

    private void save() {
        String email = mailField.getText().toString().trim();
        String code = codeField.getText().toString().trim();
        if (TextUtils.isEmpty(email) || TextUtils.isEmpty(code)) { toast("邮箱和验证码都要填"); return; }
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(mailField.getWindowToken(), 0);
        JSONObject body = new JSONObject();
        try { body.put("email", email).put("code", code); } catch (Exception ignored) {}
        Api.post("/email_bind", body, (json, error) -> {
            if (error != null || json == null || !Api.ok(json)) {
                toast(Api.error(json, error != null ? error : "绑定失败"));
                return;
            }
            toast("邮箱已绑定");
            finish();
        });
    }
}