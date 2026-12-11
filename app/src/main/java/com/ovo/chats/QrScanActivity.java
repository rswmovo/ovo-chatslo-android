package com.ovo.chats;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.hardware.Camera;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.PlanarYUVLuminanceSource;
import com.google.zxing.common.HybridBinarizer;

import org.json.JSONObject;

/** 相机扫码进群：Camera 预览 + ZXing 解码，扫到群链接直接进群 */
@SuppressWarnings("deprecation")
public class QrScanActivity extends Activity implements SurfaceHolder.Callback, Camera.PreviewCallback {
    private static final int REQ_CAMERA = 71;
    private SurfaceView surface;
    private Camera camera;
    private TextView tip;
    private final Handler main = new Handler(Looper.getMainLooper());
    private volatile boolean decoding = false;
    private volatile boolean handled = false;
    private boolean joining = false;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        setContentView(root);

        surface = new SurfaceView(this);
        root.addView(surface, new FrameLayout.LayoutParams(-1, -1));
        surface.getHolder().addCallback(this);

        TextView back = Ui.text(this, "✕  关闭", 14, Color.WHITE, true);
        back.setGravity(Gravity.CENTER);
        back.setBackground(Ui.shape(0x73000000, Ui.dp(this, 19)));
        FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(Ui.dp(this, 88), Ui.dp(this, 38), Gravity.TOP | Gravity.START);
        blp.leftMargin = Ui.dp(this, 16); blp.topMargin = Ui.dp(this, 46);
        root.addView(back, blp);
        back.setOnClickListener(v -> finish());

        TextView album = Ui.text(this, "从相册选择二维码", 14, Color.WHITE, true);
        album.setGravity(Gravity.CENTER);
        album.setBackground(Ui.ripple(0x33FFFFFF, Ui.dp(this, 22)));
        FrameLayout.LayoutParams alp = new FrameLayout.LayoutParams(Ui.dp(this, 180), Ui.dp(this, 44), Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        alp.bottomMargin = Ui.dp(this, 24);
        root.addView(album, alp);
        album.setOnClickListener(v -> pickFromAlbum());

        tip = Ui.text(this, "对准群二维码，自动进群", 13, Color.WHITE, false);
        tip.setGravity(Gravity.CENTER);
        tip.setBackground(Ui.shape(0x66000000, Ui.dp(this, 14)));
        FrameLayout.LayoutParams tlp = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        tlp.bottomMargin = Ui.dp(this, 84);
        tip.setPadding(Ui.dp(this, 18), Ui.dp(this, 8), Ui.dp(this, 18), Ui.dp(this, 8));
        root.addView(tip, tlp);

        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.CAMERA}, REQ_CAMERA);
        }
    }

    @Override public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(code, permissions, results);
        if (code == REQ_CAMERA && (results.length == 0 || results[0] != PackageManager.PERMISSION_GRANTED)) {
            tip.setText("没有相机权限，无法扫码");
        }
    }

    @Override public void surfaceCreated(SurfaceHolder holder) {
        openCamera(holder);
    }

    private void openCamera(SurfaceHolder holder) {
        if (camera != null) return;
        try {
            camera = Camera.open();
            Camera.Parameters p = camera.getParameters();
            p.setPreviewSize(1280, 720);
            p.setFocusMode(Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE);
            camera.setParameters(p);
            camera.setDisplayOrientation(90);
            camera.setPreviewDisplay(holder);
            camera.setPreviewCallback(this);
            camera.startPreview();
        } catch (Exception e) {
            tip.setText("相机打开失败：" + e.getClass().getSimpleName());
        }
    }

    @Override public void surfaceChanged(SurfaceHolder holder, int format, int w, int h) {
        if (camera == null) openCamera(holder);
    }

    @Override public void surfaceDestroyed(SurfaceHolder holder) {
        releaseCamera();
    }

    private void releaseCamera() {
        if (camera != null) {
            try { camera.setPreviewCallback(null); } catch (Exception ignored) {}
            try { camera.stopPreview(); } catch (Exception ignored) {}
            try { camera.release(); } catch (Exception ignored) {}
            camera = null;
        }
    }

    @Override public void onPreviewFrame(final byte[] data, Camera cam) {
        if (decoding || handled || camera == null) return;
        Camera.Size size = camera.getParameters().getPreviewSize();
        if (size == null || data == null) return;
        decoding = true;
        final int width = size.width, height = size.height;
        new Thread(() -> {
            String text = null;
            try {
                PlanarYUVLuminanceSource source = new PlanarYUVLuminanceSource(
                        data, width, height, 0, 0, width, height, false);
                BinaryBitmap bitmap = new BinaryBitmap(new HybridBinarizer(source));
                text = new MultiFormatReader().decode(bitmap).getText();
            } catch (Exception ignored) {
            } finally {
                decoding = false;
            }
            if (text != null && !text.isEmpty()) {
                final String code = text;
                main.post(() -> {
                    if (handled) return;
                    handled = true;
                    tip.setText("已识别，正在进群…");
                    joinGroup(code);
                });
            }
        }).start();
    }

    private static final int REQ_ALBUM = 72;

    private void pickFromAlbum() {
        try {
            Intent it = new Intent(Intent.ACTION_PICK, android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
            it.setType("image/*");
            startActivityForResult(it, REQ_ALBUM);
        } catch (Exception e) {
            tip.setText("相册打不开");
        }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQ_ALBUM || resultCode != RESULT_OK || data == null || data.getData() == null) return;
        try {
            android.graphics.Bitmap bmp = android.provider.MediaStore.Images.Media.getBitmap(getContentResolver(), data.getData());
            if (bmp == null) { tip.setText("图片读不出来"); return; }
            int bw = bmp.getWidth(), bh = bmp.getHeight();
            int[] pixels = new int[bw * bh];
            bmp.getPixels(pixels, 0, bw, 0, 0, bw, bh);
            com.google.zxing.RGBLuminanceSource src = new com.google.zxing.RGBLuminanceSource(bw, bh, pixels);
            BinaryBitmap bb = new BinaryBitmap(new HybridBinarizer(src));
            String text = null;
            try { text = new MultiFormatReader().decode(bb).getText(); } catch (Exception ignored) {}
            if (text == null || text.isEmpty()) { tip.setText("这张图里没找到二维码"); return; }
            if (handled) return;
            handled = true;
            tip.setText("已识别，正在进群…");
            joinGroup(text);
        } catch (Exception e) {
            tip.setText("识别失败");
        }
    }

    private String parseGid(String raw) {
        if (raw == null) return "";
        String text = raw.trim();
        int idx = text.indexOf("g=");
        if (idx < 0) idx = text.indexOf("gid=");
        String gid = "";
        if (idx >= 0) {
            String rest = text.substring(idx + (text.startsWith("gid=", idx) ? 4 : 2));
            int end = rest.length();
            for (int i = 0; i < rest.length(); i++) {
                char ch = rest.charAt(i);
                if (ch < '0' || ch > '9') { end = i; break; }
            }
            gid = rest.substring(0, end);
        } else if (text.matches("[0-9]{1,12}")) {
            gid = text;
        }
        return gid;
    }

    private void joinGroup(String code) {
        String gid = parseGid(code);
        if (gid.isEmpty()) {
            handled = false;
            tip.setText("这不是群二维码，换个试试");
            return;
        }
        if (joining) return;
        joining = true;
        Api.get("/group_qr_join?gid=" + gid, (json, error) -> {
            joining = false;
            if (error != null || json == null || !Api.ok(json)) {
                handled = false;
                tip.setText(Api.error(json, "进群失败"));
                return;
            }
            JSONObject group = json.optJSONObject("group");
            int id = group == null ? Integer.parseInt(gid) : group.optInt("gid", group.optInt("id", Integer.parseInt(gid)));
            String name = group == null ? "群聊" : group.optString("name", "群聊");
            ToastCompat.show(this, json.optInt("joined", 0) == 1 ? "已加入群聊" : "你已经在群里了");
            startActivity(new Intent(this, ChatActivity.class).putExtra("gid", id).putExtra("name", name));
            finish();
        });
    }

    @Override protected void onPause() {
        super.onPause();
        releaseCamera();
    }

    @Override protected void onResume() {
        super.onResume();
        if (surface != null && surface.getHolder().getSurface() != null && surface.getHolder().getSurface().isValid()) {
            openCamera(surface.getHolder());
        }
    }

    @Override protected void onDestroy() {
        releaseCamera();
        super.onDestroy();
    }
}
