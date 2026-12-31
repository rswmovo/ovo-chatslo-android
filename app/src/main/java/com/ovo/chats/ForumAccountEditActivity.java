package com.ovo.chats;

import android.content.Intent;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

/** 创建 / 修改帖子主页：名字、头像、背景图、简介 */
public class ForumAccountEditActivity extends PageBase {
    private static final int PICK = 88;

    private EditText nameField, bioField;
    private CircleImageView avatar;
    private ImageView bgView;
    private TextView stateView;
    private String avatarUrl = "";
    private String bgUrl = "";
    private String originName = "";
    private int pickTarget = 1;   /* 1 头像 2 背景 */

    @Override protected void onBuild() {
        setTitle2("帖子主页资料");
        body.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 16), Ui.dp(this, 30));

        FrameLayout hero = new FrameLayout(this);
        body.addView(hero, Ui.lp(-1, Ui.dp(this, 196)));

        bgView = new ImageView(this);
        bgView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        bgView.setBackgroundColor(Ui.SOFT);
        bgView.setClipToOutline(true);
        bgView.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 18)));
        FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(-1, Ui.dp(this, 150));
        hero.addView(bgView, blp);

        TextView bgHint = Ui.text(this, "点这里换背景图", 11.5f, 0xFFFFFFFF, true);
        bgHint.setGravity(Gravity.CENTER);
        bgHint.setBackground(Ui.shape(0x59000000, Ui.dp(this, 10)));
        FrameLayout.LayoutParams hl = new FrameLayout.LayoutParams(Ui.dp(this, 120), Ui.dp(this, 26));
        hl.leftMargin = Ui.dp(this, 12);
        hl.topMargin = Ui.dp(this, 112);
        hero.addView(bgHint, hl);
        bgHint.setOnClickListener(v -> pick(2));
        bgView.setOnClickListener(v -> pick(2));

        avatar = new CircleImageView(this);
        Ui.circle(avatar);
        avatar.setBackground(Ui.stroke(Ui.GREEN, Ui.dp(this, 39), Ui.CREAM, Ui.dp(this, 3)));
        FrameLayout.LayoutParams alp = new FrameLayout.LayoutParams(Ui.dp(this, 78), Ui.dp(this, 78));
        alp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        alp.topMargin = Ui.dp(this, 112);
        hero.addView(avatar, alp);
        avatar.setOnClickListener(v -> pick(1));

        TextView avatarHint = Ui.text(this, "点头像换头像", 11, Ui.MUTED, false);
        avatarHint.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams ahl = new FrameLayout.LayoutParams(-1, -2);
        ahl.topMargin = Ui.dp(this, 192);
        hero.addView(avatarHint, ahl);

        nameField = Ui.field(this, "帖子账户名字（论坛里显示这个）");
        LinearLayout.LayoutParams nlp = Ui.lp(-1, Ui.dp(this, 48));
        nlp.topMargin = Ui.dp(this, 6);
        body.addView(nameField, nlp);

        bioField = Ui.field(this, "简介（一句话就够了）");
        LinearLayout.LayoutParams blp2 = Ui.lp(-1, Ui.dp(this, 48));
        blp2.topMargin = Ui.dp(this, 12);
        body.addView(bioField, blp2);

        stateView = Ui.text(this, "名字和头像只影响论坛，不影响聊天昵称", 11.5f, Ui.MUTED, false);
        LinearLayout.LayoutParams slp = Ui.lp(-1, -2);
        slp.topMargin = Ui.dp(this, 10);
        body.addView(stateView, slp);

        TextView save = Ui.text(this, "保存", 15, 0xFFFFFFFF, true);
        save.setGravity(Gravity.CENTER);
        save.setBackground(Ui.ripple(Ui.GREEN, Ui.dp(this, 24)));
        LinearLayout.LayoutParams svlp = Ui.lp(-1, Ui.dp(this, 48));
        svlp.topMargin = Ui.dp(this, 18);
        body.addView(save, svlp);
        save.setOnClickListener(v -> saveTapped());

        load();
    }

    private void load() {
        Api.get("/facc", (json, error) -> {
            if (error != null || json == null) return;
            JSONObject acc = Api.obj(json, "account");
            if (acc == null) return;
            String name = Api.str(acc, "name", "");
            originName = name;
            if (nameField.getText().toString().trim().isEmpty()) nameField.setText(name);
            bioField.setText(Api.str(acc, "bio", ""));
            avatarUrl = Api.str(acc, "avatar", "");
            bgUrl = Api.str(acc, "bg", "");
            if (!avatarUrl.isEmpty() && !"null".equals(avatarUrl)) ImageLoader.load(avatarUrl, avatar);
            if (!bgUrl.isEmpty() && !"null".equals(bgUrl)) ImageLoader.load(bgUrl, bgView);
        });
    }

    private void pick(int target) {
        pickTarget = target;
        Intent it = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        it.setType("image/*");
        try { startActivityForResult(it, PICK); } catch (Exception e) { ToastCompat.show(this, "无法打开相册"); }
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != PICK || res != RESULT_OK || data == null || data.getData() == null) return;
        final int target = pickTarget;
        try {
            Uri uri = data.getData();
            InputStream in = getContentResolver().openInputStream(uri);
            File f = new File(getCacheDir(), "facc_" + System.currentTimeMillis() + ".jpg");
            FileOutputStream out = new FileOutputStream(f);
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            out.close();
            in.close();
            if (target == 1) {
                android.graphics.Bitmap picked = BitmapFactory.decodeFile(f.getAbsolutePath());
                if (picked != null) avatar.setImageBitmap(picked);
            } else {
                android.graphics.Bitmap picked = BitmapFactory.decodeFile(f.getAbsolutePath());
                if (picked != null) bgView.setImageBitmap(picked);
            }
            stateView.setText("上传中…");
            Api.upload(f, (json, error) -> {
                if (error != null || !Api.ok(json)) {
                    stateView.setText("上传失败，点图重试");
                    ToastCompat.show(this, "图片上传失败");
                    return;
                }
                String url = json.optString("url", "");
                if (target == 1) avatarUrl = url; else bgUrl = url;
                stateView.setText("图片已上传，点保存生效");
            });
        } catch (Exception e) {
            ToastCompat.show(this, "图片处理失败");
        }
    }

    private void saveTapped() {
        final String name = nameField.getText().toString().trim();
        if (name.length() < 2) {
            ToastCompat.show(this, "名字至少 2 个字");
            return;
        }
        stateView.setText("正在检查名字…");
        String enc = Uri.encode(name);
        Api.get("/facc_check?name=" + enc, (json, error) -> {
            if (error != null || json == null) {
                stateView.setText("检查名字失败，再点一次保存");
                return;
            }
            boolean taken = json.optBoolean("taken", false);
            boolean sameAsMine = !originName.isEmpty() && originName.equals(name);
            if (taken && !sameAsMine) {
                stateView.setText("这个名字已经被别人用了，换一个");
                ToastCompat.show(this, "名字已被占用");
                return;
            }
            submit(name);
        });
    }

    private void submit(String name) {
        try {
            JSONObject b = new JSONObject();
            b.put("name", name);
            b.put("bio", bioField.getText().toString().trim());
            if (!avatarUrl.isEmpty()) b.put("avatar", avatarUrl);
            if (!bgUrl.isEmpty()) b.put("bg", bgUrl);
            stateView.setText("保存中…");
            Api.post("/facc", b, (json, error) -> {
                if (error != null || json == null) {
                    stateView.setText("保存失败，再点一次");
                    ToastCompat.show(this, "保存失败");
                    return;
                }
                ToastCompat.show(this, "已保存");
                finish();
            });
        } catch (Exception ignored) {}
    }
}
