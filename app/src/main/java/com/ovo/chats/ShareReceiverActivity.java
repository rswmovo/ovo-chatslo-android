package com.ovo.chats;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.Window;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

/**
 * 接收系统分享：相册里点“分享”选到本应用后，先把图片落到缓存，
 * 再跳到“分享给好友”页面。本页本身不显示界面。
 */
public class ShareReceiverActivity extends Activity {

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Window w = getWindow();
        w.setStatusBarColor(Color.TRANSPARENT);
        handle(getIntent());
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handle(intent);
    }

    private void handle(Intent intent) {
        if (intent == null || !Intent.ACTION_SEND.equals(intent.getAction())) { finish(); return; }
        Uri uri = intent.getParcelableExtra(Intent.EXTRA_STREAM);
        if (uri == null) { finish(); return; }

        if (App.myId() <= 0) {
            Toast.makeText(this, "登录后才能分享给好友", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        File saved = save(uri);
        if (saved == null) {
            Toast.makeText(this, "读取图片失败", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        startActivity(new Intent(this, ShareToFriendActivity.class)
                .putExtra("path", saved.getAbsolutePath()));
        overridePendingTransition(0, 0);
        finish();
    }

    private File save(Uri uri) {
        try {
            String name = "share_" + System.currentTimeMillis() + ".jpg";
            File out = new File(getCacheDir(), name);
            InputStream in = getContentResolver().openInputStream(uri);
            if (in == null) return null;
            FileOutputStream fos = new FileOutputStream(out);
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) fos.write(buf, 0, n);
            in.close();
            fos.close();
            return out;
        } catch (Exception e) {
            return null;
        }
    }
}