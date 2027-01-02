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
    private final android.os.Handler poll = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable pollTick = new Runnable() {
        @Override public void run() {
            loadHistory();
            poll.postDelayed(this, 3000);
        }
    };
    private static final String DM_PREFS = "forum_dm";
    private static final String DM_THREADS = "threads";

    @Override protected void onBuild() {
        uid = getIntent() == null ? "" : getIntent().getStringExtra("uid");
        name = getIntent() == null ? "" : getIntent().getStringExtra("name");
        if (uid == null) uid = "";
        if (name == null) name = "";
        setTitle2(name.isEmpty() ? "私聊" : name);
        if (name.isEmpty()) resolveName();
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

    @Override protected void onResume() {
        super.onResume();
        poll.removeCallbacks(pollTick);
        poll.postDelayed(pollTick, 3000);
    }

    @Override protected void onPause() {
        super.onPause();
        poll.removeCallbacks(pollTick);
    }

    private static String timeOf(JSONObject m) {
        return stamp(m.opt("ts") != null ? m.opt("ts") : m.opt("time") != null ? m.opt("time") : m.opt("createdAt"));
    }

    /** 时间戳转 HH:mm，列表页也共用 */
    static String stamp(Object raw) {
        double ts = 0;
        if (raw instanceof Number) ts = ((Number) raw).doubleValue();
        else if (raw instanceof String) { try { ts = Double.parseDouble((String) raw); } catch (Exception ignored) { } }
        if (ts > 1e11) ts /= 1000;
        if (ts <= 0) return "";
        return new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date((long) ts));
    }

    /** 帖子账户名跟主界面好友名是两套，单独问 facc_of */
    private void resolveName() {
        Api.get("/facc_of?id=" + uid + "&sharecode=2AADU6GCOD", (json, error) -> {
            if (error != null || json == null) return;
            JSONObject acc = Api.obj(json, "account");
            if (acc == null) acc = json;
            String nm = Api.str(acc, "name", "");
            if (name.isEmpty() && !nm.isEmpty()) {
                name = nm;
                setTitle2(nm);
            }
        });
    }

    /** 记下这是帖子私聊过的会话，供「私聊」那一格列出来 */
    static void touchThread(android.content.Context ctx, String uid, String name, String avatar, String last, double ts) {
        if (uid == null || uid.isEmpty()) return;
        try {
            android.content.SharedPreferences sp = ctx.getSharedPreferences(DM_PREFS, android.content.Context.MODE_PRIVATE);
            JSONArray old = new JSONArray(sp.getString(DM_THREADS, "[]"));
            JSONArray out = new JSONArray();
            JSONObject hit = null;
            for (int i = 0; i < old.length(); i++) {
                JSONObject t = old.optJSONObject(i);
                if (t == null) continue;
                if (uid.equals(t.optString("uid", ""))) hit = t;
                else out.put(t);
            }
            if (hit == null) hit = new JSONObject();
            hit.put("uid", uid);
            if (name != null && !name.isEmpty()) hit.put("name", name);
            if (avatar != null && !avatar.isEmpty()) hit.put("avatar", avatar);
            if (last != null && !last.isEmpty()) hit.put("last", last);
            hit.put("ts", ts > 0 ? ts : System.currentTimeMillis() / 1000.0);
            JSONArray finalArr = new JSONArray();
            finalArr.put(hit);
            for (int i = 0; i < out.length(); i++) finalArr.put(out.opt(i));
            sp.edit().putString(DM_THREADS, finalArr.toString()).apply();
        } catch (Exception ignored) { }
    }

    static JSONArray threads(android.content.Context ctx) {
        try {
            android.content.SharedPreferences sp = ctx.getSharedPreferences(DM_PREFS, android.content.Context.MODE_PRIVATE);
            return new JSONArray(sp.getString(DM_THREADS, "[]"));
        } catch (Exception e) { return new JSONArray(); }
    }

    private void loadHistory() {
        Api.get("/history?to=" + uid, (json, error) -> {
            if (json != null && !Api.ok(json)) {
                String why = Api.error(json, "");
                if (why.contains("关注") || why.contains("互") || why.contains("好友")) {
                    ToastCompat.show(this, why.isEmpty() ? "互相关注才能私聊" : why);
                    finish();
                    return;
                }
            }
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
            if (!list.isEmpty()) {
                JSONObject lastMsg = list.get(list.size() - 1);
                String txt = Api.str(lastMsg, "text", Api.str(lastMsg, "content", ""));
                if (txt.isEmpty() && !Api.str(lastMsg, "image", "").isEmpty()) txt = "[图片]";
                double ts = lastMsg.optDouble("ts", lastMsg.optDouble("time", lastMsg.optDouble("createdAt", 0)));
                if (ts > 1e11) ts /= 1000;
                touchThread(this, uid, name, "", txt, ts);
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
        for (int i = 0; i < list.size(); i++) addBubble(list.get(i), i);
        scroll.post(() -> scroll.fullScroll(View.FOCUS_DOWN));
    }

    private boolean isMine(JSONObject m) {
        String from = Api.str(m, "from", Api.str(m, "fromUid", Api.str(m, "uid", "")));
        return m.optBoolean("mine", false) || (!from.isEmpty() && from.equals(String.valueOf(App.myId())));
    }

    /** 对方看没看：服务端给了已读字段就用，没给就看后面有没有对方的回话 */
    private boolean isRead(JSONObject m, int idx) {
        if (m.optBoolean("read", false)) return true;
        JSONArray readers = m.optJSONArray("readers");
        if (readers != null && readers.length() > 0) return true;
        Object by = m.opt("read_by");
        if (by instanceof JSONArray && ((JSONArray) by).length() > 0) return true;
        if (by instanceof JSONObject && ((JSONObject) by).length() > 0) return true;
        if (m.optInt("read_count", 0) > 0) return true;
        for (int j = idx + 1; j < list.size(); j++) {
            if (!isMine(list.get(j))) return true;
        }
        return false;
    }

    private void addBubble(JSONObject m, int idx) {
        String from = Api.str(m, "from", Api.str(m, "fromUid", Api.str(m, "uid", "")));
        boolean mine = isMine(m);
        String type = Api.str(m, "type", "");
        String image = Api.str(m, "image", Api.str(m, "img", ""));
        String text = Api.str(m, "text", Api.str(m, "content", Api.str(m, "msg", "")));
        String stamp = timeOf(m);
        boolean isImage = "image".equals(type) || (!image.isEmpty() && text.isEmpty());

        LinearLayout wrap = Ui.column(this);
        wrap.setGravity(mine ? Gravity.END : Gravity.START);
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
            if (mine) addTick(wrap, isRead(m, idx));
            return;
        }
        TextView t = Ui.text(this, text, 14, Ui.INK, false);
        t.setLineSpacing(Ui.dp(this, 3), 1f);
        t.setMaxWidth(Ui.dp(this, 220));
        bubble.addView(t);
        if (mine) addTick(wrap, isRead(m, idx));
    }

    /** 勾挂在气泡右下方 */
    private void addTick(LinearLayout wrap, boolean read) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.topMargin = Ui.dp(this, 3);
        wrap.addView(new DmTickView(this, read), lp);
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
                touchThread(this, uid, name, "", text, System.currentTimeMillis() / 1000.0);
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
                touchThread(this, uid, name, "", "[图片]", System.currentTimeMillis() / 1000.0);
                loadHistory();
            });
        } catch (Exception ignored) {}
    }

    /** 互相关注才让进，跟 iOS 一致 */
    static void open(final android.app.Activity from, final String uid, final String name) {
        if (from == null || uid == null || uid.isEmpty()) return;
        if (uid.equals(String.valueOf(App.myId()))) { ToastCompat.show(from, "不能和自己私聊"); return; }
        /* 本地判互关会把真互关的人挡在门外，交给服务端回话 */
        Intent it = new Intent(from, ForumChatActivity.class);
        it.putExtra("uid", uid);
        it.putExtra("name", name == null ? "" : name);
        from.startActivity(it);
    }
}
