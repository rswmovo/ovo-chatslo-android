package com.ovo.chats;

import android.app.Activity;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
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
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** 论坛发帖：文字 + 最多 9 张图片（与 iOS 一致，不支持视频） */
public class ForumComposeActivity extends Activity {
    private static final int REQ_PICK = 31;
    private static final int REQ_VIDEO = 32;
    private static final int MAX_IMAGES = 9;

    private EditText body;
    private LinearLayout grid;
    private TextView addTile, status, submit;
    private final List<Uri> picks = new ArrayList<>();
    private boolean busy = false;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Window w = getWindow();
        w.setStatusBarColor(Color.TRANSPARENT);
        w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);

        LinearLayout col = Ui.column(this);
        col.setBackgroundColor(Ui.CREAM);
        setContentView(col);

        LinearLayout head = Ui.row(this);
        head.setPadding(Ui.dp(this, 16), Ui.dp(this, 40), Ui.dp(this, 16), Ui.dp(this, 8));
        col.addView(head);
        TextView cancel = Ui.text(this, "取消", 15, Ui.MUTED, false);
        cancel.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(cancel, new LinearLayout.LayoutParams(0, Ui.dp(this, 34), 1f));
        cancel.setOnClickListener(v -> { if (!busy) finish(); });
        TextView title = Ui.title(this, "发帖", 17);
        title.setGravity(Gravity.CENTER);
        head.addView(title, new LinearLayout.LayoutParams(0, Ui.dp(this, 34), 1f));
        submit = Ui.text(this, "发布", 15, Ui.GREEN, true);
        submit.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
        head.addView(submit, new LinearLayout.LayoutParams(0, Ui.dp(this, 34), 1f));
        submit.setOnClickListener(v -> publish());



        ScrollView scroll = new ScrollView(this);
        col.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
        LinearLayout box = Ui.column(this);
        box.setPadding(Ui.dp(this, 16), Ui.dp(this, 4), Ui.dp(this, 16), Ui.dp(this, 20));
        scroll.addView(box);

        body = new EditText(this);
        body.setHint("说点什么…");
        body.setHintTextColor(Ui.MUTED);
        body.setTextColor(Ui.INK);
        body.setTextSize(15);
        body.setGravity(Gravity.TOP);
        body.setMinLines(6);
        body.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 16)));
        body.setPadding(Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14));
        box.addView(body, new LinearLayout.LayoutParams(-1, -2));
        String savedDraft = getSharedPreferences("ovo_drafts", MODE_PRIVATE).getString("forum_draft", "");
        if (!savedDraft.isEmpty()) { body.setText(savedDraft); body.setSelection(savedDraft.length()); ToastCompat.show(this, "已恢复上次的草稿"); }
        /* 草稿：恢复上次没发完的内容 */

        TextView videoBtn = Ui.text(this, "＋ 视频", 13, Ui.GREEN_DARK, true);
        videoBtn.setGravity(Gravity.CENTER);
        videoBtn.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 12)));
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(Ui.dp(this, 96), Ui.dp(this, 40));
        vlp.topMargin = Ui.dp(this, 12);
        box.addView(videoBtn, vlp);
        videoBtn.setOnClickListener(v -> pickVideo());

        grid = Ui.row(this);
        grid.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams glp0 = new LinearLayout.LayoutParams(-1, -2);
        glp0.topMargin = Ui.dp(this, 10);
        box.addView(grid, glp0);

        status = Ui.text(this, "", 12, Ui.MUTED, false);
        status.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams stp = new LinearLayout.LayoutParams(-1, -2);
        stp.topMargin = Ui.dp(this, 14);
        box.addView(status, stp);

        refreshGrid();
    }

    private void refreshGrid() {
        grid.removeAllViews();
        int size = Ui.dp(this, 82), gap = Ui.dp(this, 8);
        for (int i = 0; i < picks.size(); i++) {
            final int idx = i;
            FrameLayout box = new FrameLayout(this);
            ImageView iv = new ImageView(this);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setBackground(Ui.shape(0xFFE8E4F3, Ui.dp(this, 12)));
            iv.setClipToOutline(true);
            box.addView(iv, new FrameLayout.LayoutParams(-1, -1));
            try { iv.setImageURI(picks.get(i)); } catch (Exception ignored) {}
            TextView del = Ui.text(this, "×", 12, Color.WHITE, true);
            del.setGravity(Gravity.CENTER);
            del.setBackground(Ui.shape(0xCC000000, Ui.dp(this, 9)));
            FrameLayout.LayoutParams dlp = new FrameLayout.LayoutParams(Ui.dp(this, 18), Ui.dp(this, 18));
            dlp.gravity = Gravity.TOP | Gravity.END;
            dlp.topMargin = Ui.dp(this, 3);
            dlp.rightMargin = Ui.dp(this, 3);
            box.addView(del, dlp);
            del.setOnClickListener(v -> { if (!busy) { picks.remove(idx); refreshGrid(); } });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
            lp.rightMargin = gap;
            grid.addView(box, lp);
        }
        if (picks.size() < MAX_IMAGES) {
            addTile = Ui.text(this, "＋", 26, Ui.MUTED, false);
            addTile.setGravity(Gravity.CENTER);
            addTile.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 12)));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
            addTile.setOnClickListener(v -> pickImages());
            grid.addView(addTile, lp);
        }
        LinearLayout.LayoutParams glp = grid.getLayoutParams() instanceof LinearLayout.LayoutParams
                ? (LinearLayout.LayoutParams) grid.getLayoutParams() : new LinearLayout.LayoutParams(-1, -2);
        glp.topMargin = Ui.dp(this, 12);
        grid.setLayoutParams(glp);
    }

    private String videoUrl = "";

    private void pickVideo() {
        if (!videoUrl.isEmpty()) { ToastCompat.show(this, "一个帖子只能带一个视频"); return; }
        Intent it = new Intent(Intent.ACTION_GET_CONTENT);
        it.setType("video/*");
        it.addCategory(Intent.CATEGORY_OPENABLE);
        try { startActivityForResult(Intent.createChooser(it, "选择视频"), REQ_VIDEO); } catch (Exception e) { ToastCompat.show(this, "无法打开选择器"); }
    }

    private void uploadVideo(android.net.Uri uri) {
        status.setText("视频上传中…");
        new Thread(() -> {
            File f = null;
            try { f = copyToCache(uri); } catch (Exception ignored) {}
            if (f == null) { runOnUiThread(() -> status.setText("读取视频失败")); return; }
            final File file = f;
            Api.upload(file, (json, error) -> runOnUiThread(() -> {
                String url = json == null ? "" : json.optString("url", "");
                if (error != null || url.isEmpty()) { status.setText("视频上传失败"); return; }
                videoUrl = url;
                status.setText("视频已上传");
            }));
        }).start();
    }

    private void pickImages() {
        Intent it = new Intent(Intent.ACTION_GET_CONTENT);
        it.setType("image/*");
        it.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        it.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(Intent.createChooser(it, "选择图片"), REQ_PICK);
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_VIDEO) {
            if (res == RESULT_OK && data != null && data.getData() != null) uploadVideo(data.getData());
            return;
        }
        if (req != REQ_PICK || res != RESULT_OK || data == null) return;
        if (data.getClipData() != null) {
            int n = data.getClipData().getItemCount();
            for (int i = 0; i < n && picks.size() < MAX_IMAGES; i++) {
                picks.add(data.getClipData().getItemAt(i).getUri());
            }
        } else if (data.getData() != null) {
            if (picks.size() < MAX_IMAGES) picks.add(data.getData());
        }
        refreshGrid();
    }

    @Override protected void onPause() {
        if (body != null) {
            String text = body.getText() == null ? "" : body.getText().toString();
            android.content.SharedPreferences sp = getSharedPreferences("ovo_drafts", MODE_PRIVATE);
            if (text.trim().isEmpty()) sp.edit().remove("forum_draft").apply();
            else sp.edit().putString("forum_draft", text).apply();
        }
        super.onPause();
    }

    private void publish() {
        if (busy) return;
        String text = body.getText().toString().trim();
        if (text.isEmpty() && picks.isEmpty()) { status.setText("写点什么或选张图片"); return; }
        busy = true;
        submit.setEnabled(false);
        submit.setText("发布中…");
        final JSONArray uploaded = new JSONArray();
        uploadNext(text, uploaded, 0);
    }

    private void uploadNext(final String text, final JSONArray uploaded, final int index) {
        if (index >= picks.size()) { sendPost(text, uploaded); return; }
        status.setText("图片上传中 " + (index + 1) + "/" + picks.size() + "…");
        new Thread(() -> {
            File f = null;
            try { f = copyToCache(picks.get(index)); } catch (Exception ignored) {}
            if (f == null) { fail("读取图片失败"); return; }
            final File file = f;
            Api.upload(file, (json, error) -> {
                if (error != null) { fail("上传失败：" + error); return; }
                String url = json != null ? json.optString("url", "") : "";
                if (url.isEmpty()) { fail("上传返回异常"); return; }
                uploaded.put(url);
                uploadNext(text, uploaded, index + 1);
            });
        }).start();
    }

    private void sendPost(String text, JSONArray images) {
        status.setText("正在发布…");
        try {
            JSONObject req = new JSONObject();
            req.put("text", text);
            req.put("images", images);
            req.put("tags", new JSONArray());
            if (!videoUrl.isEmpty()) req.put("video", videoUrl);
            Api.post("/forum_post", req, (json, error) -> {
                if (error != null) { fail(error); return; }
                if (!Api.ok(json)) {
                    String msg = Api.error(json, "发布失败");
                    if (ForumAccountActivity.needsAccountError(msg)) {
                        fail("");
                        ForumAccountActivity.promptCreate(this, "发帖");
                        return;
                    }
                    fail(msg);
                    return;
                }
                status.setText("已发布");
                ForumCache.needReload = true;
                setResult(RESULT_OK);
                finish();
            });
        } catch (Exception e) { fail("发布失败"); }
    }

    private void fail(String msg) {
        busy = false;
        submit.setEnabled(true);
        submit.setText("发布");
        status.setText(msg);
    }

    private File copyToCache(Uri uri) throws Exception {
        String type = "";
        try { type = String.valueOf(getContentResolver().getType(uri)); } catch (Exception ignored) {}
        String ext = type.contains("video") ? ".mp4" : ".jpg";
        String name = "forum-" + UUID.randomUUID().toString() + ext;
        File out = new File(getCacheDir(), name);
        InputStream in = getContentResolver().openInputStream(uri);
        if (in == null) throw new Exception("no stream");
        FileOutputStream fos = new FileOutputStream(out);
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) fos.write(buf, 0, n);
        fos.close();
        in.close();
        return out;
    }
}