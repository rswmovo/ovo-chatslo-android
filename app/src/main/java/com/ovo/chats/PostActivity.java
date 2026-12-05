package com.ovo.chats;

import android.app.Activity;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.UUID;

/** 发布动态 / 视频 */
public class PostActivity extends Activity {
    private static final int REQ_PICK = 21;
    private Uri picked;
    private String pickedName = "";
    private long pickedMs = 0;
    private TextView fileLabel, status;
    private EditText caption;
    private boolean isPublic = true;
    private TextView pubBtn, privBtn;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Window w = getWindow();
        w.setStatusBarColor(Color.TRANSPARENT);
        w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);

        LinearLayout col = Ui.column(this);
        col.setBackgroundColor(Ui.CREAM);
        col.setPadding(Ui.dp(this, 20), Ui.dp(this, 40), Ui.dp(this, 20), Ui.dp(this, 20));
        setContentView(col);

        LinearLayout head = Ui.row(this);
        col.addView(head);
        TextView cancel = Ui.text(this, "取消", 15, Ui.MUTED, false);
        head.addView(cancel, new LinearLayout.LayoutParams(0, -2, 1f));
        cancel.setOnClickListener(v -> finish());
        head.addView(Ui.title(this, "发布", 17));

        TextView pick = Ui.pill(this, "选择视频 / 图片", Ui.SOFT, Ui.INK);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 52));
        plp.topMargin = Ui.dp(this, 20);
        col.addView(pick, plp);
        pick.setOnClickListener(v -> pickFile());

        fileLabel = Ui.text(this, "未选择文件", 12, Ui.MUTED, false);
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(-1, -2);
        flp.topMargin = Ui.dp(this, 10);
        col.addView(fileLabel, flp);

        caption = new EditText(this);
        caption.setHint("说点什么…");
        caption.setHintTextColor(Ui.MUTED);
        caption.setTextColor(Ui.INK);
        caption.setTextSize(15);
        caption.setGravity(Gravity.TOP);
        caption.setMinLines(4);
        caption.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 16)));
        caption.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-1, -2);
        clp.topMargin = Ui.dp(this, 12);
        col.addView(caption, clp);

        LinearLayout vis = Ui.row(this);
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(-1, -2);
        vlp.topMargin = Ui.dp(this, 12);
        col.addView(vis, vlp);
        pubBtn = chip("公开", true);
        privBtn = chip("仅好友", false);
        vis.addView(pubBtn, new LinearLayout.LayoutParams(0, Ui.dp(this, 38), 1f));
        LinearLayout.LayoutParams v2 = new LinearLayout.LayoutParams(0, Ui.dp(this, 38), 1f);
        v2.leftMargin = Ui.dp(this, 10);
        vis.addView(privBtn, v2);
        pubBtn.setOnClickListener(v -> { isPublic = true; refreshVis(); });
        privBtn.setOnClickListener(v -> { isPublic = false; refreshVis(); });

        final TextView submit = Ui.pill(this, "发布", Ui.GREEN, Color.WHITE);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 52));
        slp.topMargin = Ui.dp(this, 18);
        col.addView(submit, slp);
        submit.setOnClickListener(v -> upload(submit));

        status = Ui.text(this, "", 12, Ui.MUTED, false);
        status.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams stp = new LinearLayout.LayoutParams(-1, -2);
        stp.topMargin = Ui.dp(this, 12);
        col.addView(status, stp);
    }

    private TextView chip(String text, boolean on) {
        TextView t = Ui.text(this, text, 13, on ? Color.WHITE : Ui.INK, true);
        t.setGravity(Gravity.CENTER);
        t.setBackground(Ui.shape(on ? Ui.GREEN : Ui.SOFT, Ui.dp(this, 19)));
        return t;
    }

    private void refreshVis() {
        pubBtn.setBackground(Ui.shape(isPublic ? Ui.GREEN : Ui.SOFT, Ui.dp(this, 19)));
        pubBtn.setTextColor(isPublic ? Color.WHITE : Ui.INK);
        privBtn.setBackground(Ui.shape(!isPublic ? Ui.GREEN : Ui.SOFT, Ui.dp(this, 19)));
        privBtn.setTextColor(!isPublic ? Color.WHITE : Ui.INK);
    }

    private void pickFile() {
        Intent it = new Intent(Intent.ACTION_GET_CONTENT);
        it.setType("video/*");
        it.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(Intent.createChooser(it, "选择视频"), REQ_PICK);
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != REQ_PICK || res != RESULT_OK || data == null || data.getData() == null) return;
        picked = data.getData();
        pickedName = "video.mp4";
        Cursor c = getContentResolver().query(picked, null, null, null, null);
        if (c != null) {
            int idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
            if (c.moveToFirst() && idx >= 0) pickedName = c.getString(idx);
            c.close();
        }
        MediaMetadataRetriever r = new MediaMetadataRetriever();
        try {
            r.setDataSource(this, picked);
            pickedMs = Long.parseLong(r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION));
        } catch (Exception ignored) {}
        fileLabel.setText(pickedName + " · " + (pickedMs / 1000) + "s");
    }

    private File copyToCache(Uri uri) throws Exception {
        InputStream in = getContentResolver().openInputStream(uri);
        File out = new File(getCacheDir(), "post-" + UUID.randomUUID().toString() + ".mp4");
        FileOutputStream fos = new FileOutputStream(out);
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) fos.write(buf, 0, n);
        fos.close(); in.close();
        return out;
    }

    private void upload(final TextView submit) {
        if (picked == null) { status.setText("先选一个视频"); return; }
        submit.setEnabled(false);
        submit.setText("上传中…");
        status.setText("正在上传视频…");
        new Thread(() -> {
            try {
                File f = copyToCache(picked);
                Api.upload(f, (json, error) -> {
                    if (error != null) { fail(submit, "上传失败：" + error); return; }
                    String url = json != null ? json.optString("url", "") : "";
                    if (url.isEmpty()) { fail(submit, "上传返回异常"); return; }
                    postMoment(url, submit);
                });
            } catch (Exception e) {
                fail(submit, "读取文件失败");
            }
        }).start();
    }

    private void postMoment(String url, final TextView submit) {
        status.setText("正在发布…");
        try {
            JSONObject video = new JSONObject();
            video.put("url", url);
            video.put("duration", pickedMs / 1000.0);
            JSONObject body = new JSONObject();
            body.put("content", caption.getText().toString().trim());
            body.put("video", video);
            body.put("visibility", isPublic ? "public" : "friends");
            body.put("client_id", UUID.randomUUID().toString());
            Api.post("/moments", body, (json, error) -> {
                if (error != null) { fail(submit, error); return; }
                if (!Api.ok(json)) {
                    String msg = Api.error(json, "发布失败");
                    if (msg.contains("视频号")) msg = "发布前需要先开通视频号";
                    fail(submit, msg);
                    return;
                }
                status.setText("已发布");
                setResult(RESULT_OK);
                finish();
            });
        } catch (Exception e) {
            fail(submit, "发布失败");
        }
    }

    private void fail(TextView submit, String msg) {
        submit.setEnabled(true);
        submit.setText("发布");
        status.setText(msg);
    }
}