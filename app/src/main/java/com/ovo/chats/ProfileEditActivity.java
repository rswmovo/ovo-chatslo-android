package com.ovo.chats;

import android.content.Intent;
import android.net.Uri;
import android.provider.MediaStore;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

public class ProfileEditActivity extends PageBase {
    private EditText nameField, signField;
    private CircleImageView avatarView;
    private String avatarUrl = "";
    private TextView avatarState;

    @Override protected void onBuild() {
        setTitle2("我的资料");
        LinearLayout box = Ui.column(this);
        box.setGravity(android.view.Gravity.CENTER);
        box.setPadding(0, Ui.dp(this, 18), 0, Ui.dp(this, 18));
        avatarView = new CircleImageView(this);
        avatarView.setBackground(Ui.shape(Ui.GREEN, Ui.dp(this, 42)));
        box.addView(avatarView, Ui.lp(Ui.dp(this, 84), Ui.dp(this, 84)));
        TextView change = Ui.text(this, "更换头像", 12, Ui.GREEN_DARK, true);
        change.setPadding(0, Ui.dp(this, 10), 0, 0);
        box.addView(change);
        change.setOnClickListener(v -> pickImage());
        avatarState = Ui.text(this, "", 11, Ui.MUTED, false);
        avatarState.setPadding(0, Ui.dp(this, 4), 0, 0);
        box.addView(avatarState);
        avatarView.setOnClickListener(v -> pickImage());
        body.addView(box);

        nameField = input("昵称");
        signField = input("个性签名");
        body.addView(nameField);
        body.addView(signField);

        TextView save = Ui.text(this, "保存", 15, 0xFFFFFFFF, true);
        save.setGravity(android.view.Gravity.CENTER);
        save.setBackground(Ui.ripple(Ui.GREEN, Ui.dp(this, 16)));
        LinearLayout.LayoutParams lp = Ui.lp(-1, Ui.dp(this, 46));
        lp.topMargin = Ui.dp(this, 10);
        body.addView(save, lp);
        save.setOnClickListener(v -> save());
        load();
    }

    private EditText input(String hintText) {
        EditText e = new EditText(this);
        e.setHint(hintText);
        e.setSingleLine(true);
        e.setTextSize(14);
        e.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 14)));
        e.setPadding(Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 16), Ui.dp(this, 12));
        LinearLayout.LayoutParams lp = Ui.lp(-1, Ui.dp(this, 48));
        lp.bottomMargin = Ui.dp(this, 10);
        e.setLayoutParams(lp);
        return e;
    }

    private void load() {
        Api.get("/profile", (json, error) -> {
            if (json == null) return;
            JSONObject u = Api.obj(json, "user");
            if (u == null) return;
            nameField.setText(u.optString("name", ""));
            signField.setText(u.optString("signature", ""));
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
            avatarState.setText("上传中…");
            avatarState.setTextColor(Ui.GREEN_DARK);
            Api.upload(f, (json, error) -> {
                if (error != null || !Api.ok(json)) {
                    avatarState.setText("上传失败，点头像重试");
                    avatarState.setTextColor(Ui.DANGER);
                    ToastCompat.show(this, "头像上传失败");
                    return;
                }
                avatarUrl = json.optString("url", "");
                ImageLoader.load(avatarUrl, avatarView);
                avatarState.setText("头像已上传，点保存生效");
                avatarState.setTextColor(Ui.GREEN_DARK);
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
