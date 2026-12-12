package com.ovo.chats;

import android.graphics.Color;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.JSONObject;

/** 修改密码：卡片分组、三行输入、显示隐藏、强度条、条件齐了才能提交 */
public class ChangePasswordActivity extends PageBase {
    private EditText oldPwd, newPwd, again;
    private View strengthFill;
    private TextView strengthLabel;
    private TextView submitBtn;
    private int barWidth = 0;

    @Override protected void onBuild() {
        setTitle2("修改密码");
        body.addView(Ui.text(this, "修改成功后当前账号会自动退出登录", 12, Ui.MUTED, false));

        LinearLayout card = Ui.column(this);
        card.setBackground(Ui.shape(Ui.WHITE, Ui.dp(this, 18)));
        card.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 14));
        LinearLayout.LayoutParams clp = Ui.lp(-1, -2);
        clp.topMargin = Ui.dp(this, 12);
        body.addView(card, clp);

        oldPwd = addField(card, "原密码");
        card.addView(Ui.divider(this), Ui.lp(-1, Ui.dp(this, 1)));
        newPwd = addField(card, "新密码（至少 6 位）");
        card.addView(Ui.divider(this), Ui.lp(-1, Ui.dp(this, 1)));
        again = addField(card, "确认新密码");

        LinearLayout bar = Ui.row(this);
        bar.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 3)));
        LinearLayout.LayoutParams blp = Ui.lp(-1, Ui.dp(this, 6));
        blp.topMargin = Ui.dp(this, 16);
        body.addView(bar, blp);
        strengthFill = new View(this);
        strengthFill.setBackground(Ui.shape(Ui.GREEN, Ui.dp(this, 3)));
        bar.addView(strengthFill, Ui.lp(0, Ui.dp(this, 6)));
        strengthLabel = Ui.text(this, "建议字母加数字，避免与其他平台相同", 11.5f, Ui.MUTED, false);
        LinearLayout.LayoutParams slp0 = Ui.lp(-1, -2);
        slp0.topMargin = Ui.dp(this, 8);
        body.addView(strengthLabel, slp0);

        submitBtn = Ui.text(this, "保存", 15, 0xFFFFFFFF, true);
        submitBtn.setGravity(Gravity.CENTER);
        submitBtn.setBackground(Ui.shape(Ui.GREEN, Ui.dp(this, 24)));
        LinearLayout.LayoutParams sblp = Ui.lp(-1, Ui.dp(this, 48));
        sblp.topMargin = Ui.dp(this, 22);
        body.addView(submitBtn, sblp);
        submitBtn.setOnClickListener(v -> submit());

        TextWatcher watcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { updateStrength(); }
            @Override public void afterTextChanged(Editable s) {}
        };
        oldPwd.addTextChangedListener(watcher);
        newPwd.addTextChangedListener(watcher);
        again.addTextChangedListener(watcher);
        bar.post(() -> { barWidth = bar.getWidth(); updateStrength(); });
    }

    private EditText addField(LinearLayout card, String hint) {
        LinearLayout row = Ui.row(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setHintTextColor(0xFFA2AAA4);
        e.setTextColor(Ui.INK);
        e.setTextSize(15);
        e.setSingleLine(true);
        e.setBackgroundColor(Color.TRANSPARENT);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        row.addView(e, Ui.lp(0, Ui.dp(this, 52), 1f));
        TextView eye = Ui.text(this, "显示", 12, Ui.GREEN_DARK, false);
        eye.setPadding(Ui.dp(this, 8), Ui.dp(this, 10), 0, Ui.dp(this, 10));
        eye.setOnClickListener(v -> {
            boolean secure = (e.getInputType() & InputType.TYPE_TEXT_VARIATION_PASSWORD) != 0;
            e.setInputType(InputType.TYPE_CLASS_TEXT | (secure ? InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                                                             : InputType.TYPE_TEXT_VARIATION_PASSWORD));
            e.setSelection(e.getText().length());
            eye.setText(secure ? "隐藏" : "显示");
        });
        row.addView(eye);
        row.setLayoutParams(Ui.lp(-1, Ui.dp(this, 52)));
        card.addView(row);
        return e;
    }

    private void updateStrength() {
        String s = newPwd.getText().toString();
        int score = 0;
        boolean digit = s.matches(".*\\d.*");
        boolean alpha = s.matches(".*[a-zA-Z].*");
        if (s.length() >= 6) score = 1;
        if (s.length() >= 8 && digit && alpha) score = 2;
        if (s.length() >= 12 && digit && alpha) score = 3;
        int color = score <= 1 ? 0xFFD97A2B : (score == 2 ? Ui.GREEN_DARK : 0xFF2E9E5B);
        strengthFill.setBackground(Ui.shape(color, Ui.dp(this, 3)));
        int w = barWidth > 0 ? barWidth : (getResources().getDisplayMetrics().widthPixels - Ui.dp(this, 60));
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) strengthFill.getLayoutParams();
        lp.width = (int) (w * (score / 3f));
        strengthFill.setLayoutParams(lp);
        strengthLabel.setText(new String[]{"建议字母加数字，避免与其他平台相同", "强度偏弱", "强度中等", "强度不错"}[score]);

        boolean ready = oldPwd.getText().length() > 0 && s.length() >= 6 && again.getText().toString().equals(s);
        submitBtn.setAlpha(ready ? 1f : 0.45f);
        submitBtn.setEnabled(ready);
    }

    private void submit() {
        String o = oldPwd.getText().toString(), n = newPwd.getText().toString(), a = again.getText().toString();
        if (o.isEmpty() || n.isEmpty()) { ToastCompat.show(this, "请填写完整"); return; }
        if (n.length() < 6) { ToastCompat.show(this, "新密码至少 6 位"); return; }
        if (!n.equals(a)) { ToastCompat.show(this, "两次输入不一致"); return; }
        if (o.equals(n)) { ToastCompat.show(this, "新密码不能和原密码相同"); return; }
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
