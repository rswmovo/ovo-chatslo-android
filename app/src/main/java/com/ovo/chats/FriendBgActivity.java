package com.ovo.chats;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

/** 好友背景选择：六块底图 + 相册自选 */
public class FriendBgActivity extends PageBase {
    private static final int REQ_PICK = 8801;
    private String current;

    @Override protected void onBuild() {
        setTitle2("好友背景");
        current = FriendBg.value();

        TextView tip = Ui.text(this, "给好友列表挑一张底图，好友页立刻生效", 11.5f, Ui.MUTED, false);
        tip.setPadding(0, 0, 0, Ui.dp(this, 12));
        body.addView(tip);

        final String[] keys = {"default", "p1", "p2", "p3", "p4", "p5"};
        int gap = Ui.dp(this, 12);
        int tileH = Ui.dp(this, 92);
        LinearLayout grid = Ui.column(this);
        body.addView(grid);
        for (int r = 0; r < 3; r++) {
            LinearLayout line = Ui.row(this);
            LinearLayout.LayoutParams llp = Ui.lp(-1, tileH);
            llp.bottomMargin = gap;
            grid.addView(line, llp);
            for (int c = 0; c < 2; c++) {
                final String key = keys[r * 2 + c];
                FrameLayout tile = new FrameLayout(this);
                tile.setTag("tile_" + key);
                GradientDrawable d = new GradientDrawable();
                d.setCornerRadius(Ui.dp(this, 16));
                int[] cs = FriendBg.colors(key);
                if (cs != null) d.setColors(cs);
                else d.setColor(Ui.SOFT);
                if (key.equals(current)) d.setStroke(Ui.dp(this, 2.5f), Ui.GREEN);
                tile.setBackground(d);

                TextView label = Ui.text(this, FriendBg.name(key), 12, key.equals("default") ? Ui.INK : 0xFFFFFFFF, true);
                label.setGravity(Gravity.BOTTOM | Gravity.START);
                label.setPadding(Ui.dp(this, 12), 0, Ui.dp(this, 12), Ui.dp(this, 10));
                tile.addView(label, new FrameLayout.LayoutParams(-1, -1));

                TextView tick = Ui.text(this, key.equals(current) ? "✓" : "", 13, 0xFFFFFFFF, true);
                tick.setGravity(Gravity.TOP | Gravity.END);
                tick.setPadding(0, Ui.dp(this, 8), Ui.dp(this, 12), 0);
                tick.setTag("tick_" + key);
                tile.addView(tick, new FrameLayout.LayoutParams(-1, -1));

                LinearLayout.LayoutParams tlp = Ui.lp(0, tileH, 1f);
                if (c == 0) tlp.rightMargin = gap;
                tile.setOnClickListener(v -> {
                    current = key;
                    FriendBg.save(key);
                    ToastCompat.show(this, "好友背景：" + FriendBg.name(key));
                    refreshMarks(keys);
                });
                line.addView(tile, tlp);
            }
        }

        TextView pick = Ui.text(this, "从相册选一张图", 15, 0xFFFFFFFF, true);
        pick.setGravity(Gravity.CENTER);
        pick.setBackground(Ui.ripple(Ui.GREEN, Ui.dp(this, 16)));
        LinearLayout.LayoutParams plp = Ui.lp(-1, Ui.dp(this, 48));
        plp.topMargin = Ui.dp(this, 8);
        body.addView(pick, plp);
        pick.setOnClickListener(v -> pickImage());
    }

    private void refreshMarks(String[] keys) {
        LinearLayout grid = (LinearLayout) body.getChildAt(1);
        for (String key : keys) {
            View tile = body.findViewWithTag("tile_" + key);
            if (tile == null) continue;
            GradientDrawable d = new GradientDrawable();
            d.setCornerRadius(Ui.dp(this, 16));
            int[] cs = FriendBg.colors(key);
            if (cs != null) d.setColors(cs);
            else
                d.setColor(Ui.SOFT);
            if (key.equals(current)) d.setStroke(Ui.dp(this, 2.5f), Ui.GREEN);
            tile.setBackground(d);
            TextView tick = tile.findViewWithTag("tick_" + key);
            if (tick != null) tick.setText(key.equals(current) ? "✓" : "");
        }
    }

    private void pickImage() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("image/*");
        startActivityForResult(intent, REQ_PICK);
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != REQ_PICK || res != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        try {
            InputStream in = getContentResolver().openInputStream(uri);
            Bitmap bmp = BitmapFactory.decodeStream(in);
            if (in != null) in.close();
            if (bmp == null) { ToastCompat.show(this, "这张图读不出来"); return; }
            int w = bmp.getWidth(), h = bmp.getHeight();
            int side = Math.min(w, h);
            Bitmap square = Bitmap.createBitmap(bmp, (w - side) / 2, (h - side) / 2, side, side);
            Bitmap scaled = Bitmap.createScaledBitmap(square, 1080, 1080, true);
            File out = new File(getCacheDir(), "friend_bg.jpg");
            FileOutputStream fos = new FileOutputStream(out);
            scaled.compress(Bitmap.CompressFormat.JPEG, 88, fos);
            fos.close();
            ToastCompat.show(this, "正在上传…");
            Api.upload(out, (json, error) -> {
                String url = json == null ? "" : Api.str(json, "url", "");
                if (url.isEmpty()) { ToastCompat.show(this, "上传失败，换一张试试"); return; }
                current = url;
                FriendBg.save(url);
                ToastCompat.show(this, "已换成这张图");
                finish();
            });
        } catch (Exception e) {
            ToastCompat.show(this, "处理图片失败");
        }
    }
}