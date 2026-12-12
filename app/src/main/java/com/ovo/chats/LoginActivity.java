package com.ovo.chats;

import android.app.Activity;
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
        if (Kawaii.ON) { addKawaiiFriends(host); }

        FrameLayout loginLayer = new FrameLayout(this);
        host.addView(loginLayer, new FrameLayout.LayoutParams(-1, -1));
        buildLogin(loginLayer);
        loginLayer.post(() -> CrashDialog.showIfNeeded(LoginActivity.this));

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

        android.widget.ScrollView gateScroll = new android.widget.ScrollView(this);
        gateScroll.setFillViewport(true);
        gateScroll.setVerticalScrollBarEnabled(false);
        gate.addView(gateScroll, new FrameLayout.LayoutParams(-1, -1));

        final LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(Ui.dp(this, 20), Ui.dp(this, 30), Ui.dp(this, 20), Ui.dp(this, 20));
        gateScroll.addView(col, new android.widget.ScrollView.LayoutParams(-1, -2));
        col.setOnApplyWindowInsetsListener((v, insets) -> {
            v.setPadding(Ui.dp(LoginActivity.this, 20), Ui.dp(LoginActivity.this, 24) + insets.getSystemWindowInsetTop(),
                    Ui.dp(LoginActivity.this, 20), Ui.dp(LoginActivity.this, 16) + insets.getSystemWindowInsetBottom());
            return insets;
        });

        col.addView(Ui.title(this, "用户守则与隐私政策", 20));
        TextView sub = Ui.text(this, "请阅读并同意以下条款后继续使用", 12, Ui.MUTED, false);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        slp.topMargin = Ui.dp(this, 6);
        col.addView(sub, slp);

        android.widget.ScrollView scroll = new android.widget.ScrollView(this);
        LinearLayout.LayoutParams scp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 300));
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

    /* ---------- 登录页（深色版，参考图风格） ---------- */
    /* 登录 / 注册 / 找回密码：跟随系统深浅色 */
    private static int D_BG() { return Ui.DARK ? 0xFF0E0E11 : 0xFFFBF8FF; }
    private static int D_CARD() { return Ui.DARK ? 0xFF17171B : 0xFFFFFFFF; }
    private static int D_FIELD() { return Ui.DARK ? 0xFF232329 : 0xFFF2EFF8; }
    private static int D_TEXT() { return Ui.DARK ? 0xFFFFFFFF : 0xFF17141F; }
    private static int D_SUB() { return Ui.DARK ? 0xFF9A9AA2 : 0xFF6B6579; }
    private static int D_BLUE() { return Ui.DARK ? 0xFF2F6BFF : 0xFF2E5CF0; }
    private static int D_ON_BLUE() { return 0xFF0B0B0F; }

    private TextView segLogin, segRegister;
    private View segIndicator;
    private TextView primary;

    private void buildLogin(FrameLayout host) {
        Window w = getWindow();
        w.setStatusBarColor(D_BG());
        w.setNavigationBarColor(D_BG());
        w.getDecorView().setSystemUiVisibility(Ui.DARK ? 0 : View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);

        if (!App.token.isEmpty() || App.guest) { openMain(); return; }

        host.setBackgroundColor(D_BG());

        android.widget.ScrollView scroll = new android.widget.ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        host.addView(scroll, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(Ui.dp(this, 22), Ui.dp(this, 56), Ui.dp(this, 22), Ui.dp(this, 28));
        scroll.addView(col, new android.widget.ScrollView.LayoutParams(-1, -2));

        /* 应用图标：圆角方块 + 底部名字条 */
        FrameLayout logoBox = new FrameLayout(this);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.logo);
        logo.setScaleType(ImageView.ScaleType.CENTER_CROP);
        logoBox.setBackground(Ui.shape(0xFF9FC2DE, Ui.dp(this, 30)));
        logoBox.setClipToOutline(true);
        if (Kawaii.ON) {
            logo.setImageBitmap(Kawaii.sticker(this, "kw_big_hug"));
            logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
            logoBox.setBackground(null);
            logoBox.setClipToOutline(false);
        }
        logoBox.addView(logo, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout.LayoutParams logoLp = new LinearLayout.LayoutParams(
                Ui.dp(this, Kawaii.ON ? 148 : 104), Ui.dp(this, Kawaii.ON ? 148 : 104));
        logoLp.gravity = Gravity.CENTER_HORIZONTAL;
        col.addView(logoBox, logoLp);

        TextView title = Ui.text(this, Kawaii.ON ? "ovo-chatslo 吉伊卡哇版" : "ovo-chatslo", Kawaii.ON ? 26 : 32, D_TEXT(), true);
        title.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-1, -2);
        tlp.topMargin = Ui.dp(this, 18);
        col.addView(title, tlp);

        TextView sub = Ui.text(this, "原生客户端 · 端到端加密", 14, D_SUB(), false);
        sub.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        slp.topMargin = Ui.dp(this, 8);
        col.addView(sub, slp);

        /* 表单卡片 */
        LinearLayout card = Ui.column(this);
        card.setBackground(Ui.shape(D_CARD(), Ui.dp(this, 28)));
        card.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 18));
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(-1, -2);
        cardLp.topMargin = Ui.dp(this, 22);
        col.addView(card, cardLp);

        card.addView(fieldLabel("账号"));
        nameField = field("账号 ID 或邮箱", false);
        FrameLayout nBox = inputBox(true, nameField);
        LinearLayout.LayoutParams nfp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 56));
        nfp.topMargin = Ui.dp(this, 8);
        card.addView(nBox, nfp);

        TextView passLabel = fieldLabel("密码");
        LinearLayout.LayoutParams plp0 = new LinearLayout.LayoutParams(-2, -2);
        plp0.topMargin = Ui.dp(this, 14);
        card.addView(passLabel, plp0);
        passField = field("密码", true);
        FrameLayout pBox = inputBox(false, passField);
        LinearLayout.LayoutParams pfp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 56));
        pfp.topMargin = Ui.dp(this, 8);
        card.addView(pBox, pfp);

        /* 协议 */
        LinearLayout legalRow = Ui.row(this);
        legalRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams lrl = new LinearLayout.LayoutParams(-1, -2);
        lrl.topMargin = Ui.dp(this, 16);
        col.addView(legalRow, lrl);

        checkBox = Ui.text(this, "", 11, Color.WHITE, true);
        checkBox.setGravity(Gravity.CENTER);
        checkBox.setBackground(Ui.shape(D_FIELD(), Ui.dp(this, 6)));
        legalRow.addView(checkBox, new LinearLayout.LayoutParams(Ui.dp(this, 22), Ui.dp(this, 22)));

        TextView lbl = Ui.text(this, " 我已阅读并同意《用户守则》和《隐私政策》", 11.5f, D_SUB(), false);
        legalRow.addView(lbl, new LinearLayout.LayoutParams(0, -2, 1f));

        TextView look = Ui.text(this, "查看", 11.5f, D_BLUE(), true);
        look.setPadding(Ui.dp(this, 10), 0, 0, 0);
        legalRow.addView(look);

        View.OnClickListener toggle = v -> {
            checked = !checked;
            checkBox.setText(checked ? MIcon.glyph("checkmark") : "");
            checkBox.setTypeface(MIcon.typeface(this));
            checkBox.setBackground(Ui.shape(checked ? D_BLUE() : 0xFF232329, Ui.dp(LoginActivity.this, 6)));
        };
        checkBox.setOnClickListener(toggle);
        lbl.setOnClickListener(toggle);
        look.setOnClickListener(v -> startActivity(new Intent(this, LegalActivity.class)));

        /* 主按钮 */
        primary = Ui.text(this, "→  登录", 17, D_ON_BLUE(), true);
        primary.setGravity(Gravity.CENTER);
        primary.setBackground(Ui.ripple(D_BLUE(), Ui.dp(this, 30)));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 60));
        blp.topMargin = Ui.dp(this, 22);
        col.addView(primary, blp);
        primary.setOnClickListener(v -> submit());


        LinearLayout links = Ui.row(this);
        links.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams lklp = new LinearLayout.LayoutParams(-1, -2);
        lklp.topMargin = Ui.dp(this, 14);
        col.addView(links, lklp);

        TextView reg = Ui.text(this, "注册新账号", 13, D_BLUE(), true);
        reg.setGravity(Gravity.CENTER);
        reg.setPadding(Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 8));
        reg.setOnClickListener(v -> startActivity(new Intent(this, RegisterActivity.class)));
        links.addView(reg);

        TextView dotSep = Ui.text(this, "·", 13, D_SUB(), false);
        links.addView(dotSep);

        TextView lost = Ui.text(this, "账号丢失？重置密码", 13, D_SUB(), false);
        lost.setGravity(Gravity.CENTER);
        lost.setPadding(Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 8));
        lost.setOnClickListener(v -> startActivity(new Intent(this, ForgotActivity.class)));
        links.addView(lost);

        status = Ui.text(this, "", 12, D_SUB(), false);
        status.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams stp = new LinearLayout.LayoutParams(-1, -2);
        stp.topMargin = Ui.dp(this, 12);
        col.addView(status, stp);

        TextView guest = Ui.text(this, "游客模式", 13, D_SUB(), false);
        guest.setGravity(Gravity.CENTER);
        guest.setBackground(Ui.ripple(D_FIELD(), Ui.dp(this, 18)));
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 42));
        glp.topMargin = Ui.dp(this, 6);
        col.addView(guest, glp);
        guest.setOnClickListener(v -> {
            if (!checked) { warn(); return; }
            App.enterGuest();
            openMain();
        });
    }

    private TextView segText(String label) {
        TextView t = Ui.text(this, label, 15, D_SUB(), true);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private TextView fieldLabel(String label) {
        TextView t = Ui.text(this, label, 13.5f, D_TEXT(), false);
        return t;
    }

    private EditText field(String hint, boolean password) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setHintTextColor(Ui.DARK ? 0xFF6E6E78 : 0xFF8D8798);
        e.setTextColor(D_TEXT());
        e.setTextSize(15);
        e.setSingleLine(true);
        e.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        e.setBackground(null);
        e.setPadding(0, 0, Ui.dp(this, 14), 0);
        if (password) e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        return e;
    }

    /** 输入框外壳：深色圆角框 + 左侧线条图标 + 输入框 */
    private FrameLayout inputBox(boolean atIcon, EditText field) {
        FrameLayout box = new FrameLayout(this);
        box.setBackground(Ui.shape(D_FIELD(), Ui.dp(this, 20)));
        LineBadge iconView = new LineBadge(this, atIcon);
        FrameLayout.LayoutParams ilp = new FrameLayout.LayoutParams(Ui.dp(this, 46), -1, Gravity.START);
        box.addView(iconView, ilp);
        FrameLayout.LayoutParams flp = new FrameLayout.LayoutParams(-1, -1);
        flp.leftMargin = Ui.dp(this, 46);
        box.addView(field, flp);
        return box;
    }

    private void setMode(boolean reg) {
        register = reg;
        try {
            if (primary != null) primary.setText(reg ? "→  注册" : "→  登录");
            if (segLogin != null) segLogin.setTextColor(reg ? D_SUB() : D_TEXT());
            if (segRegister != null) segRegister.setTextColor(reg ? D_TEXT() : D_SUB());
            moveIndicator(reg);
            if (status != null) status.setText("");
        } catch (Throwable ignored) {}
    }

    private void moveIndicator(boolean right) {
        if (segIndicator == null || segIndicator.getParent() == null) return;
        View parent = (View) segIndicator.getParent();
        int wSeg = parent.getWidth();
        if (wSeg <= 0) return;
        int half = (wSeg - Ui.dp(this, 8)) / 2;
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) segIndicator.getLayoutParams();
        lp.width = half;
        lp.leftMargin = Ui.dp(this, 4) + (right ? half : 0);
        segIndicator.setLayoutParams(lp);
    }

    private void warn() {
        checked = false;
        checkBox.setText("");
        checkBox.setBackground(Ui.shape(D_FIELD(), Ui.dp(this, 6)));
        status.setText("请先勾选并同意《用户守则》和《隐私政策》");
        checkBox.animate().translationX(8).setDuration(60).withEndAction(() ->
                checkBox.animate().translationX(-8).setDuration(60).withEndAction(() ->
                        checkBox.animate().translationX(0).setDuration(60).start()).start()).start();
    }

    private void submit() {
        try { submitInner(); } catch (Throwable t) { busy = false; if (status != null) status.setText("出错了，请重试"); }
    }

    private void submitInner() {
        if (busy) return;
        if (!checked) { warn(); return; }
        String name = nameField.getText().toString().trim();
        String pass = passField.getText().toString();
        if (name.length() < 2) { status.setText("请输入账号 ID 或邮箱"); return; }
        if (pass.length() < 3) { status.setText("密码至少 3 位"); return; }
        busy = true;
        status.setText("正在登录…");
        try {
            JSONObject body = new JSONObject();
            body.put("account", name).put("password", pass);
            Api.post("/login", body, (json, error) -> {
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
                AccountStore.remember();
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

    /** 线条风 @ 与锁，跟参考图一致，不用系统字符凑 */
    static class LineBadge extends View {
        private final android.graphics.Paint paint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final boolean atIcon;
        LineBadge(android.content.Context c, boolean at) {
            super(c);
            atIcon = at;
            paint.setStyle(android.graphics.Paint.Style.STROKE);
            paint.setStrokeWidth(Ui.dp(c, 1.6f));
            paint.setStrokeCap(android.graphics.Paint.Cap.ROUND);
            paint.setColor(D_SUB());
        }
        @Override protected void onDraw(android.graphics.Canvas canvas) {
            super.onDraw(canvas);
            float cx = getWidth() / 2f, cy = getHeight() / 2f;
            float r = Ui.dp(getContext(), 7);
            if (atIcon) {
                android.graphics.RectF oval = new android.graphics.RectF(cx - r, cy - r, cx + r, cy + r);
                canvas.drawArc(oval, -50, 330, false, paint);
                canvas.drawCircle(cx, cy, r * 0.34f, paint);
                canvas.drawLine(cx + r * 0.05f, cy + r * 0.34f, cx + r * 0.05f, cy + r, paint);
            } else {
                android.graphics.RectF body = new android.graphics.RectF(cx - r, cy - r * 0.15f, cx + r, cy + r);
                canvas.drawRoundRect(body, Ui.dp(getContext(), 2.4f), Ui.dp(getContext(), 2.4f), paint);
                android.graphics.RectF arc = new android.graphics.RectF(cx - r * 0.62f, cy - r, cx + r * 0.62f, cy + r * 0.55f);
                canvas.drawArc(arc, 180, 180, false, paint);
            }
        }
    }

    /** 登录页角落放几只飘着的角色 */
    private void addKawaiiFriends(final android.widget.FrameLayout host) {
        host.post(new Runnable() {
            @Override public void run() {
                int w = host.getWidth(), h = host.getHeight();
                if (w <= 0 || h <= 0) return;
                placeFriend(host, "kw_act_usagi", w - Ui.dp(LoginActivity.this, 74), Ui.dp(LoginActivity.this, 92), Ui.dp(LoginActivity.this, 54), 0);
                placeFriend(host, "kw_act_hachi", w - Ui.dp(LoginActivity.this, 60), h - Ui.dp(LoginActivity.this, 150), Ui.dp(LoginActivity.this, 46), 260);
            }
        });
    }

    private void placeFriend(android.widget.FrameLayout host, String name, int x, int y, int side, long delay) {
        android.graphics.Bitmap bm = Kawaii.sticker(this, name);
        if (bm == null) return;
        ImageView view = new ImageView(this);
        view.setImageBitmap(bm);
        view.setScaleType(ImageView.ScaleType.FIT_CENTER);
        view.setAlpha(0.95f);
        android.widget.FrameLayout.LayoutParams lp = new android.widget.FrameLayout.LayoutParams(side, side);
        lp.leftMargin = x;
        lp.topMargin = y;
        host.addView(view, lp);
        android.animation.ObjectAnimator float1 = android.animation.ObjectAnimator.ofFloat(view, "translationY", 0f, Ui.dp(this, 7));
        float1.setDuration(1500);
        float1.setStartDelay(delay);
        float1.setRepeatCount(android.animation.ValueAnimator.INFINITE);
        float1.setRepeatMode(android.animation.ValueAnimator.REVERSE);
        float1.start();
    }
}