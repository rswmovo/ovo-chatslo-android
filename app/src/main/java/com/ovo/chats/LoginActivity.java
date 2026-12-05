package com.ovo.chats;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

public class LoginActivity extends Activity {
    private EditText nameField, passField;
    private TextView status, switchMode, checkBox;
    private boolean register = false;
    private boolean busy = false;
    private boolean checked = false;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        FrameLayout host = new FrameLayout(this);
        host.setBackgroundColor(Ui.CREAM);
        setContentView(host);

        FrameLayout loginLayer = new FrameLayout(this);
        host.addView(loginLayer, new FrameLayout.LayoutParams(-1, -1));
        buildLogin(loginLayer);

        if (!Legal.agreed()) {
            loginLayer.setVisibility(View.INVISIBLE);
            showLegalGate(host, loginLayer);
        }

        if (App.token.isEmpty() && !App.guest) {
            WebGate.ensure(this, ok -> {
                if (status != null && !ok) status.setText("服务器验证中，登录可能稍慢");
            });
        }
    }

    /* ---------- 首次启动协议弹窗 ---------- */
    private void showLegalGate(final FrameLayout host, final FrameLayout loginLayer) {
        FrameLayout gate = new FrameLayout(this);
        gate.setBackgroundColor(Ui.CREAM);
        gate.setClickable(true);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(Ui.dp(this, 20), Ui.dp(this, 52), Ui.dp(this, 20), Ui.dp(this, 24));
        gate.addView(col, new FrameLayout.LayoutParams(-1, -1));

        col.addView(Ui.title(this, "用户守则与隐私政策", 20));
        TextView sub = Ui.text(this, "请阅读并同意以下条款后继续使用", 12, Ui.MUTED, false);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        slp.topMargin = Ui.dp(this, 6);
        col.addView(sub, slp);

        android.widget.ScrollView scroll = new android.widget.ScrollView(this);
        LinearLayout.LayoutParams scp = new LinearLayout.LayoutParams(-1, 0, 1f);
        scp.topMargin = Ui.dp(this, 12);
        col.addView(scroll, scp);
        TextView body = Ui.text(this, Legal.fullText(), 12.5f, Ui.INK, false);
        body.setLineSpacing(Ui.dp(this, 3.5f), 1f);
        body.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 16)));
        body.setPadding(Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 18));
        scroll.addView(body);

        LinearLayout checkRow = Ui.row(this);
        LinearLayout.LayoutParams crp = new LinearLayout.LayoutParams(-1, -2);
        crp.topMargin = Ui.dp(this, 14);
        col.addView(checkRow, crp);

        final TextView gateCheck = Ui.text(this, "", 15, Color.WHITE, true);
        gateCheck.setGravity(Gravity.CENTER);
        gateCheck.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 7)));
        checkRow.addView(gateCheck, new LinearLayout.LayoutParams(Ui.dp(this, 26), Ui.dp(this, 26)));

        TextView label = Ui.text(this, " 我已阅读并同意《用户守则》和《隐私政策》", 12, Ui.INK, false);
        checkRow.addView(label, new LinearLayout.LayoutParams(0, -2, 1f));

        final TextView agree = Ui.pill(this, "同意并继续", Ui.GREEN, Color.WHITE);
        agree.setAlpha(0.45f);
        agree.setEnabled(false);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 48));
        alp.topMargin = Ui.dp(this, 12);
        col.addView(agree, alp);

        TextView no = Ui.text(this, "不同意", 13, Ui.MUTED, false);
        no.setGravity(Gravity.CENTER);
        col.addView(no, new LinearLayout.LayoutParams(-1, Ui.dp(this, 44)));

        final boolean[] on = {false};
        View.OnClickListener toggle = v -> {
            on[0] = !on[0];
            gateCheck.setText(on[0] ? MIcon.glyph("checkmark") : "");gateCheck.setTypeface(MIcon.typeface(this));
            gateCheck.setBackground(Ui.shape(on[0] ? Ui.GREEN : Ui.SOFT, Ui.dp(LoginActivity.this, 7)));
            agree.setAlpha(on[0] ? 1f : 0.45f);
            agree.setEnabled(on[0]);
        };
        gateCheck.setOnClickListener(toggle);
        label.setOnClickListener(toggle);
        agree.setOnClickListener(v -> {
            Legal.setAgreed(true);
            host.removeView(gate);
            loginLayer.setVisibility(View.VISIBLE);
            if (App.token.isEmpty() && !App.guest) {
                if (status != null) status.setText("");
            }
        });
        no.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("需要同意才能使用")
                .setMessage("《用户守则》与《隐私政策》是本应用提供服务的基础，不同意将无法使用。")
                .setNegativeButton("再看一遍", null)
                .setPositiveButton("退出应用", (d, w) -> finishAffinity())
                .show());

        host.addView(gate, new FrameLayout.LayoutParams(-1, -1));
    }

    /* ---------- 登录页 ---------- */
    private void buildLogin(FrameLayout host) {
        Window w = getWindow();
        w.setStatusBarColor(Color.TRANSPARENT);
        w.setNavigationBarColor(Color.TRANSPARENT);
        w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);

        if (!App.token.isEmpty() || App.guest) { openMain(); return; }

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        final int baseTop = Ui.dp(this, 96);
        col.setPadding(Ui.dp(this, 20), baseTop, Ui.dp(this, 20), Ui.dp(this, 20));
        col.setOnApplyWindowInsetsListener((v, insets) -> {
            int top = insets.getSystemWindowInsetTop();
            v.setPadding(Ui.dp(this, 20), baseTop + top, Ui.dp(this, 20), Ui.dp(this, 20));
            return insets;
        });
        host.addView(col, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout head = Ui.row(this);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.logo);
        logo.setBackground(Ui.shape(Ui.BUBBLE_ME, Ui.dp(this, 14)));
        logo.setClipToOutline(true);
        head.addView(logo, new LinearLayout.LayoutParams(Ui.dp(this, 56), Ui.dp(this, 56)));
        LinearLayout nameBox = Ui.column(this);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(-2, -2);
        nlp.leftMargin = Ui.dp(this, 10);
        head.addView(nameBox, nlp);
        nameBox.addView(Ui.title(this, "ovo-chatslo", 22));
        col.addView(head);

        TextView sub = Ui.text(this, "更方便、更安全的聊天", 13, Ui.MUTED, false);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        slp.topMargin = Ui.dp(this, 14);
        col.addView(sub, slp);

        nameField = field("账号");
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 52));
        flp.topMargin = Ui.dp(this, 28);
        col.addView(nameField, flp);

        passField = field("密码");
        passField.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 52));
        plp.topMargin = Ui.dp(this, 12);
        col.addView(passField, plp);

        final TextView primary = Ui.pill(this, "登录", Ui.BUBBLE_ME, Ui.GREEN_DARK);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 52));
        blp.topMargin = Ui.dp(this, 20);
        col.addView(primary, blp);
        primary.setOnClickListener(v -> submit());

        LinearLayout legalRow = Ui.row(this);
        LinearLayout.LayoutParams lrl = new LinearLayout.LayoutParams(-1, -2);
        lrl.topMargin = Ui.dp(this, 16);
        col.addView(legalRow, lrl);

        checkBox = Ui.text(this, "", 13, Color.WHITE, true);
        checkBox.setGravity(Gravity.CENTER);
        checkBox.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 6)));
        legalRow.addView(checkBox, new LinearLayout.LayoutParams(Ui.dp(this, 24), Ui.dp(this, 24)));

        TextView lbl = Ui.text(this, " 我已阅读并同意《用户守则》和《隐私政策》", 11.5f, Ui.INK, false);
        legalRow.addView(lbl, new LinearLayout.LayoutParams(0, -2, 1f));

        TextView look = Ui.text(this, "查看", 11.5f, Ui.GREEN, true);
        look.setPadding(Ui.dp(this, 10), 0, 0, 0);
        legalRow.addView(look);

        View.OnClickListener toggle = v -> {
            checked = !checked;
            checkBox.setText(checked ? MIcon.glyph("checkmark") : "");checkBox.setTypeface(MIcon.typeface(this));
            checkBox.setBackground(Ui.shape(checked ? Ui.GREEN : Ui.SOFT, Ui.dp(LoginActivity.this, 6)));
        };
        checkBox.setOnClickListener(toggle);
        lbl.setOnClickListener(toggle);
        look.setOnClickListener(v -> startActivity(new Intent(this, LegalActivity.class)));

        switchMode = Ui.text(this, "还没有账号？去注册", 14, Ui.MUTED, false);
        switchMode.setGravity(Gravity.CENTER);
        switchMode.setBackground(Ui.ripple(Ui.SOFT, Ui.dp(this, 22)));
        LinearLayout.LayoutParams smp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 44));
        smp.topMargin = Ui.dp(this, 12);
        col.addView(switchMode, smp);
        switchMode.setOnClickListener(v -> {
            register = !register;
            primary.setText(register ? "注册并登录" : "登录");
            switchMode.setText(register ? "已有账号？去登录" : "还没有账号？去注册");
            status.setText("");
        });

        status = Ui.text(this, "", 12, Ui.MUTED, false);
        status.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams stp = new LinearLayout.LayoutParams(-1, -2);
        stp.topMargin = Ui.dp(this, 14);
        col.addView(status, stp);

        TextView guest = Ui.text(this, "游客模式", 14, Ui.INK, true);
        guest.setGravity(Gravity.CENTER);
        guest.setBackground(Ui.ripple(Ui.SOFT, Ui.dp(this, 16)));
        FrameLayout.LayoutParams glp = new FrameLayout.LayoutParams(Ui.dp(this, 96), Ui.dp(this, 34));
        glp.gravity = Gravity.TOP | Gravity.RIGHT;
        glp.topMargin = Ui.dp(this, 48);
        glp.rightMargin = Ui.dp(this, 20);
        host.addView(guest, glp);
        guest.setOnClickListener(v -> {
            if (!checked) { warn(); return; }
            App.enterGuest();
            openMain();
        });
    }

    private EditText field(String hint) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setHintTextColor(Ui.MUTED);
        e.setTextColor(Ui.INK);
        e.setTextSize(16);
        e.setSingleLine(true);
        e.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        e.setBackground(Ui.shape(0xFFE8E4F3, Ui.dp(this, 14)));
        e.setPadding(Ui.dp(this, 14), 0, Ui.dp(this, 14), 0);
        return e;
    }

    private void warn() {
        checked = false;
        checkBox.setText("");
        checkBox.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 6)));
        status.setText("请先勾选并同意《用户守则》和《隐私政策》");
        checkBox.animate().translationX(8).setDuration(60).withEndAction(() ->
                checkBox.animate().translationX(-8).setDuration(60).withEndAction(() ->
                        checkBox.animate().translationX(0).setDuration(60).start()).start()).start();
    }

    private void submit() {
        if (busy) return;
        if (!checked) { warn(); return; }
        String name = nameField.getText().toString().trim();
        String pass = passField.getText().toString();
        if (name.length() < 2) { status.setText("账号至少 2 个字"); return; }
        if (pass.length() < 3) { status.setText("密码至少 3 位"); return; }
        busy = true;
        status.setText(register ? "正在注册…" : "正在登录…");
        try {
            JSONObject body = new JSONObject();
            body.put("name", name).put("password", pass);
            Api.post(register ? "/register" : "/login", body, (json, error) -> {
                busy = false;
                if (error != null) { status.setText("网络错误：" + error); return; }
                if (!Api.ok(json)) {
                    status.setText(Api.error(json, "登录失败"));
                    return;
                }
                String token = json.optString("token", "");
                JSONObject user = json.optJSONObject("user");
                if (token.isEmpty()) { status.setText("登录响应缺少 token"); return; }
                App.saveSession(token, user);
                if (json.optBoolean("is_new", register)) {
                    App.prefs().edit().putBoolean("lg.pendingOnboarding", true).apply();
                }
                openMain();
            });
        } catch (Exception e) {
            busy = false;
            status.setText("请求失败");
        }
    }

    private void openMain() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}