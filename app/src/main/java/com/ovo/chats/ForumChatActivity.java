package com.ovo.chats;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** 帖子私聊：互相关注才能进。方角气泡，时间写在文字最前面 */
public class ForumChatActivity extends PageBase {
    private static final int PICK = 6101;
    private String uid = "";
    private String name = "";
    private LinearLayout msgs;
    private ScrollView scroll;
    private EditText input;
    private final List<JSONObject> list = new ArrayList<>();

    @Override protected void onBuild() {
        uid = getIntent() == null ? "" : getIntent().getStringExtra("uid");
        name = getIntent() == null ? "" : getIntent().getStringExtra("name");
        if (uid == null) uid = "";
        if (name == null) name = "";
        setTitle2(name.isEmpty() ? "私聊" : name);
        body.setPadding(Ui.dp(this, 12), 0, Ui.dp(this, 12), 0);

        scroll = new ScrollView(this);
        body.addView(scroll, Ui.lp(-1, 0, 1f));
        msgs = Ui.column(this);
        msgs.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 10));
        scroll.addView(msgs);

        LinearLayout bar = Ui.row(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 6));
        rootCol.addView(bar, Ui.lp(-1, Ui.dp(this, 56)));

        TextView pic = MIcon.make(this, "photo", 22, Ui.GREEN);
        pic.setGravity(Gravity.CENTER);
        pic.setBackground(Ui.ripple(Ui.SOFT, Ui.dp(this, 19)));
        bar.addView(pic, Ui.lp(Ui.dp(this, 40), Ui.dp(this, 40)));
        pic.setOnClickListener(v -> pickImage());

        input = Ui.field(this, "发消息…");
        input.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 8)));
        input.setTextSize(14);
        input.setSingleLine(true);
        LinearLayout.LayoutParams ilp = Ui.lp(0, Ui.dp(this, 40), 1f);
        ilp.leftMargin = Ui.dp(this, 8);
        bar.addView(input, ilp);

        TextView send = Ui.text(this, "发送", 14, 0xFFFFFFFF, true);
        send.setGravity(Gravity.CENTER);
        send.setBackground(Ui.ripple(Ui.GREEN, Ui.dp(this, 8)));
        LinearLayout.LayoutParams slp = Ui.lp(Ui.dp(this, 66), Ui.dp(this, 40));
        slp.leftMargin = Ui.dp(this, 8);
        bar.addView(send, slp);
        send.setOnClickListener(v -> sendText());

        loadHistory();
    }

    private static String timeOf(JSONObject m) {
        double ts = m.optDouble("ts", m.optDouble("time", m.optDouble("createdAt", 0)));
        if (ts > 1e11) ts /= 1000;
        if (ts <= 0) return "";
        return new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date((long) ts));
    }

    private void loadHistory() {
        Api.get("/history?to=" + uid, (json, error) -> {
            if (error != null || json == null) return;
            JSONArray arr = json.optJSONArray("messages");
            if (arr == null) arr = json.optJSONArray("list");
            if (arr == null) arr = json.optJSONArray("history");
            if (arr == null) arr = json.optJSONArray("data");
            list.clear();
            if (arr != null) {
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject m = arr.optJSONObject(i);
                    if (m != null) list.add(m);
                }
            }
            render();
        });
    }

    private void render() {
        msgs.removeAllViews();
        if (list.isEmpty()) {
            TextView t = Ui.text(this, "还没有消息，打个招呼吧", 13, Ui.MUTED, false);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, Ui.dp(this, 40), 0, 0);
            msgs.addView(t, Ui.lp(-1, -2));
            return;
        }
        for (JSONObject m : list) addBubble(m);
        scroll.post(() -> scroll.fullScroll(View.FOCUS_DOWN));
    }

    private void addBubble(JSONObject m) {
        String from = Api.str(m, "from", Api.str(m, "fromUid", Api.str(m, "uid", "")));
        boolean mine = m.optBoolean("mine", false) || (!from.isEmpty() && from.equals(String.valueOf(App.myId())));
        String type = Api.str(m, "type", "");
        String image = Api.str(m, "image", Api.str(m, "img", ""));
        String text = Api.str(m, "text", Api.str(m, "content", Api.str(m, "msg", "")));
        String stamp = timeOf(m);
        boolean isImage = "image".equals(type) || (!image.isEmpty() && text.isEmpty());

        LinearLayout wrap = Ui.row(this);
        wrap.setGravity(mine ? Gravity.RIGHT : Gravity.LEFT);
        LinearLayout.LayoutParams wlp = Ui.lp(-1, -2);
        wlp.topMargin = Ui.dp(this, 6);
        msgs.addView(wrap, wlp);

        LinearLayout bubble = Ui.column(this);
        bubble.setPadding(Ui.dp(this, 10), Ui.dp(this, 6), Ui.dp(this, 10), Ui.dp(this, 6));
        bubble.setBackground(Ui.shape(mine ? Ui.SOFT : Ui.WHITE, Ui.dp(this, 4)));
        wrap.addView(bubble, Ui.lp(-2, -2));

        bubble.addView(Ui.text(this, stamp.isEmpty() ? "现在" : stamp, 9.5f, Ui.MUTED, false));

        if (isImage) {
            ImageView iv = new ImageView(this);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setBackgroundColor(Ui.SOFT);
            LinearLayout.LayoutParams vlp = Ui.lp(Ui.dp(this, 150), Ui.dp(this, 150));
            vlp.topMargin = Ui.dp(this, 4);
            bubble.addView(iv, vlp);
            if (!image.isEmpty()) ImageLoader.load(Api.withShare(Config.mediaUrl(image)), iv);
            return;
        }
        TextView t = Ui.text(this, text, 14, Ui.INK, false);
        t.setLineSpacing(Ui.dp(this, 3), 1f);
        t.setMaxWidth(Ui.dp(this, 220));
        bubble.addView(t);
    }

    private void sendText() {
        String text = input.getText().toString().trim();
        if (text.isEmpty()) return;
        input.setText("");
        try {
            JSONObject b = new JSONObject();
            b.put("to", uid);
            b.put("type", "text");
            b.put("content", text);
            JSONObject local = new JSONObject();
            local.put("text", text);
            local.put("mine", true);
            local.put("ts", System.currentTimeMillis());
            list.add(local);
            render();
            Api.post("/send", b, (json, error) -> {
                if (error != null || !Api.ok(json)) { ToastCompat.show(this, Api.error(json, "发送失败")); return; }
                loadHistory();
            });
        } catch (Exception ignored) {}
    }

    private void pickImage() {
        Intent it = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        it.setType("image/*");
        try { startActivityForResult(it, PICK); } catch (Exception e) { ToastCompat.show(this, "无法打开相册"); }
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != PICK || res != RESULT_OK || data == null || data.getData() == null) return;
        try {
            Uri uri = data.getData();
            InputStream in = getContentResolver().openInputStream(uri);
            File f = new File(getCacheDir(), "dm_" + System.currentTimeMillis() + ".jpg");
            FileOutputStream out = new FileOutputStream(f);
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            out.close();
            in.close();
            Bitmap bmp = BitmapFactory.decodeFile(f.getAbsolutePath());
            ToastCompat.show(this, "图片上传中…");
            Api.upload(f, (json, error) -> {
                if (error != null || !Api.ok(json)) { ToastCompat.show(this, "图片上传失败"); return; }
                String url = json.optString("url", "");
                if (url.isEmpty()) { ToastCompat.show(this, "图片上传失败"); return; }
                sendImage(url);
            });
        } catch (Exception e) { ToastCompat.show(this, "图片处理失败"); }
    }

    private void sendImage(String url) {
        try {
            JSONObject b = new JSONObject();
            b.put("to", uid);
            b.put("type", "image");
            b.put("image", url);
            JSONObject local = new JSONObject();
            local.put("image", url);
            local.put("type", "image");
            local.put("mine", true);
            local.put("ts", System.currentTimeMillis());
            list.add(local);
            render();
            Api.post("/send", b, (json, error) -> {
                if (error != null || !Api.ok(json)) { ToastCompat.show(this, Api.error(json, "图片发送失败")); return; }
                loadHistory();
            });
        } catch (Exception ignored) {}
    }

    /** 互相关注才让进，跟 iOS 一致 */
    static void open(final android.app.Activity from, final String uid, final String name) {
        if (from == null || uid == null || uid.isEmpty()) return;
        if (uid.equals(String.valueOf(App.myId()))) { ToastCompat.show(from, "不能和自己私聊"); return; }
        Api.get("/facc_of?id=" + uid + "&sharecode=2AADU6GCOD", (json, error) -> {
            if (error != null || json == null) { ToastCompat.show(from, "加载失败，请检查网络"); return; }
            JSONObject acc = Api.obj(json, "account");
            if (acc == null) acc = json;
            boolean following = acc.optBoolean("isFollowing", false);
            boolean back = acc.optBoolean("isFollowingMe", false) || acc.optBoolean("isMutual", false)
                    || acc.optBoolean("mutual", false) || acc.optBoolean("followsMe", false)
                    || acc.optBoolean("isFollower", false);
            if (!following || !back) { ToastCompat.show(from, "互相关注才能私聊"); return; }
            Intent it = new Intent(from, ForumChatActivity.class);
            it.putExtra("uid", uid);
            it.putExtra("name", name == null ? "" : name);
            from.startActivity(it);
        });
    }
}
