package com.ovo.chats;

import android.content.Intent;
import android.net.Uri;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

/** 我的资料：顶部个人卡 + 资料表单 + 保存 */
public class ProfileEditActivity extends PageBase {
    private EditText nameField, signField;
    private CircleImageView avatarView;
    private TextView heroName, heroSign, uidChip, avatarState;
    private String avatarUrl = "";

    @Override protected void onBuild() {
        setTitle2("我的资料");
        body.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 16), Ui.dp(this, 28));

        /* ── 顶部个人卡：头像 / 昵称 / UID / 签名 ── */
        LinearLayout hero = Ui.column(this);
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        hero.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 22)));
        hero.setPadding(Ui.dp(this, 20), Ui.dp(this, 22), Ui.dp(this, 20), Ui.dp(this, 20));
        LinearLayout.LayoutParams heroLp = Ui.lp(-1, -2);
        heroLp.bottomMargin = Ui.dp(this, 14);
        body.addView(hero, heroLp);

        FrameLayout avWrap = new FrameLayout(this);
        hero.addView(avWrap, Ui.lp(Ui.dp(this, 96), Ui.dp(this, 96)));

        avatarView = new CircleImageView(this);
        Ui.circle(avatarView);
        avatarView.setBackground(Ui.stroke(Ui.GREEN, Ui.dp(this, 44), 0xFFFFFFFF, Ui.dp(this, 3)));
        FrameLayout.LayoutParams avLp = new FrameLayout.LayoutParams(Ui.dp(this, 88), Ui.dp(this, 88));
        avLp.gravity = Gravity.CENTER;
        avWrap.addView(avatarView, avLp);
        avatarView.setOnClickListener(v -> pickImage());

        FrameLayout camWrap = new FrameLayout(this);
        camWrap.setBackground(Ui.stroke(Ui.GREEN, Ui.dp(this, 15), Ui.SOFT, Ui.dp(this, 2)));
        camWrap.addView(MIcon.make(this, "camera.fill", 13, 0xFFFFFFFF),
                new FrameLayout.LayoutParams(-1, -1));
        FrameLayout.LayoutParams camLp = new FrameLayout.LayoutParams(Ui.dp(this, 30), Ui.dp(this, 30));
        camLp.gravity = Gravity.BOTTOM | Gravity.RIGHT;
        avWrap.addView(camWrap, camLp);
        camWrap.setOnClickListener(v -> pickImage());

        heroName = Ui.text(this, "未设置昵称", 19, Ui.INK, true);
        heroName.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams nameLp = Ui.lp(-1, -2);
        nameLp.topMargin = Ui.dp(this, 12);
        hero.addView(heroName, nameLp);

        uidChip = Ui.text(this, "UID —", 11, Ui.MUTED, true);
        uidChip.setGravity(Gravity.CENTER);
        uidChip.setBackground(Ui.shape(Ui.WHITE, Ui.dp(this, 11)));
        uidChip.setPadding(Ui.dp(this, 11), Ui.dp(this, 3), Ui.dp(this, 11), Ui.dp(this, 3));
        LinearLayout.LayoutParams uidLp = Ui.lp(-2, -2);
        uidLp.topMargin = Ui.dp(this, 7);
        hero.addView(uidChip, uidLp);

        heroSign = Ui.text(this, "还没有个性签名", 12, Ui.MUTED, false);
        heroSign.setGravity(Gravity.CENTER);
        heroSign.setMaxLines(2);
        heroSign.setPadding(Ui.dp(this, 4), Ui.dp(this, 10), Ui.dp(this, 4), 0);
        hero.addView(heroSign, Ui.lp(-1, -2));

        avatarState = Ui.text(this, "", 11, Ui.GREEN_DARK, true);
        avatarState.setGravity(Gravity.CENTER);
        avatarState.setVisibility(View.GONE);
        LinearLayout.LayoutParams stateLp = Ui.lp(-1, -2);
        stateLp.topMargin = Ui.dp(this, 6);
        hero.addView(avatarState, stateLp);

        /* ── 资料表单 ── */
        LinearLayout form = Ui.column(this);
        form.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 20)));
        body.addView(form, Ui.lp(-1, -2));

        nameField = fieldRow(form, "昵称", "起个名字");
        View line = Ui.divider(this);
        LinearLayout.LayoutParams lineLp = Ui.lp(-1, Ui.dp(this, 1));
        lineLp.leftMargin = Ui.dp(this, 18);
        lineLp.rightMargin = Ui.dp(this, 18);
        form.addView(line, lineLp);
        signField = fieldRow(form, "个性签名", "一句话介绍自己");

        nameField.addTextChangedListener(watch(heroName, "未设置昵称"));
        signField.addTextChangedListener(watch(heroSign, "还没有个性签名"));

        /* ── 保存 ── */
        TextView save = Ui.text(this, "保存修改", 16, 0xFFFFFFFF, true);
        save.setGravity(Gravity.CENTER);
        save.setBackground(Ui.ripple(Ui.GREEN, Ui.dp(this, 16)));
        LinearLayout.LayoutParams saveLp = Ui.lp(-1, Ui.dp(this, 50));
        saveLp.topMargin = Ui.dp(this, 18);
        body.addView(save, saveLp);
        save.setOnClickListener(v -> save());

        TextView tip = Ui.text(this, "头像、昵称、签名会同步到已登录的设备", 11, Ui.MUTED, false);
        tip.setGravity(Gravity.CENTER);
        tip.setPadding(0, Ui.dp(this, 12), 0, 0);
        body.addView(tip, Ui.lp(-1, -2));

        String myId = App.myId() > 0 ? String.valueOf(App.myId()) : "";
        if (!myId.isEmpty()) uidChip.setText("UID " + myId);
        load();
    }

    private EditText fieldRow(LinearLayout parent, String label, String hintText) {
        LinearLayout row = Ui.column(this);
        row.setPadding(Ui.dp(this, 18), Ui.dp(this, 12), Ui.dp(this, 18), Ui.dp(this, 12));
        parent.addView(row, Ui.lp(-1, -2));
        row.addView(Ui.text(this, label, 11, Ui.MUTED, false));
        EditText e = new EditText(this);
        e.setHint(hintText);
        e.setSingleLine(true);
        e.setTextSize(15);
        e.setTextColor(Ui.INK);
        e.setHintTextColor(Ui.MUTED);
        e.setBackground(null);
        e.setIncludeFontPadding(false);
        e.setPadding(0, Ui.dp(this, 6), 0, 0);
        row.addView(e, Ui.lp(-1, Ui.dp(this, 24)));
        return e;
    }

    private TextWatcher watch(final TextView target, final String empty) {
        return new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) {
                String v = s.toString().trim();
                target.setText(v.isEmpty() ? empty : v);
            }
        };
    }

    private void state(String text, boolean error) {
        if (text == null || text.isEmpty()) {
            avatarState.setVisibility(View.GONE);
            return;
        }
        avatarState.setVisibility(View.VISIBLE);
        avatarState.setText(text);
        avatarState.setTextColor(error ? Ui.DANGER : Ui.GREEN_DARK);
    }

    private void load() {
        Api.get("/profile", (json, error) -> {
            if (json == null) return;
            JSONObject u = Api.obj(json, "user");
            if (u == null) return;
            String name = u.optString("name", "");
            String sign = u.optString("signature", "");
            nameField.setText(name);
            signField.setText(sign);
            String uid = u.optString("id", "");
            if (!uid.isEmpty()) uidChip.setText("UID " + uid);
            heroName.setText(name.trim().isEmpty() ? "未设置昵称" : name.trim());
            heroSign.setText(sign.trim().isEmpty() ? "还没有个性签名" : sign.trim());
            avatarUrl = u.optString("avatar", "");
            if (!avatarUrl.isEmpty()) ImageLoader.load(avatarUrl, avatarView);
        });
    }

    private void pickImage() {
        Intent it = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        it.setType("image/*");
        try { startActivityForResult(it, 77); } catch (Exception e) { ToastCompat.show(this, "无法打开相册"); }
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != 77 || res != RESULT_OK || data == null || data.getData() == null) return;
        try {
            Uri uri = data.getData();
            InputStream in = getContentResolver().openInputStream(uri);
            File f = new File(getCacheDir(), "avatar_" + System.currentTimeMillis() + ".jpg");
            FileOutputStream out = new FileOutputStream(f);
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            out.close();
            in.close();
            android.graphics.Bitmap picked = android.graphics.BitmapFactory.decodeFile(f.getAbsolutePath());
            if (picked != null) avatarView.setImageBitmap(picked);
            state("上传中…", false);
            Api.upload(f, (json, error) -> {
                if (error != null || !Api.ok(json)) {
                    state("上传失败，点保存可重试", true);
                    ToastCompat.show(this, "头像上传失败");
                    return;
                }
                avatarUrl = json.optString("url", "");
                ImageLoader.load(avatarUrl, avatarView);
                state("头像已上传，记得保存", false);
                ToastCompat.show(this, "头像上传成功，记得点保存");
            });
        } catch (Exception e) {
            ToastCompat.show(this, "头像处理失败");
        }
    }

    private void save() {
        try {
            JSONObject b = new JSONObject();
            b.put("name", nameField.getText().toString().trim());
            b.put("signature", signField.getText().toString().trim());
            b.put("avatar", avatarUrl);
            Api.post("/profile", b, (json, error) -> {
                if (error != null || !Api.ok(json)) { ToastCompat.show(this, "保存失败"); return; }
                JSONObject u = Api.obj(json, "user");
                if (u != null) App.saveSession(App.token, u);
                ToastCompat.show(this, "已保存");
                finish();
            });
        } catch (Exception ignored) {}
    }
}
