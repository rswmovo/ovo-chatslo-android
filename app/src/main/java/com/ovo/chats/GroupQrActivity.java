package com.ovo.chats;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

public class GroupQrActivity extends Activity {
    private LinearLayout card;
    private TextView linkLabel;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        int gid = getIntent().getIntExtra("gid", 0);
        String name = getIntent().getStringExtra("name");
        String link = getIntent().getStringExtra("join_link");
        if (name == null) name = "群聊";
        if (link == null) link = "";

        LinearLayout root = Ui.column(this);
        root.setBackgroundColor(Ui.CREAM);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            v.setPadding(0, insets.getSystemWindowInsetTop(), 0, 0);
            return insets;
        });

        LinearLayout head = Ui.row(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(Ui.dp(this, 18), Ui.dp(this, 8), Ui.dp(this, 18), Ui.dp(this, 8));
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 52));
        root.addView(head, hlp);
        TextView title = Ui.title(this, "群二维码", 18);
        head.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView close = Ui.text(this, "✕  关闭", 13, Ui.GREEN, true);
        close.setGravity(Gravity.CENTER);
        close.setBackground(Ui.ripple(Ui.SOFT, Ui.dp(this, 17)));
        head.addView(close, new LinearLayout.LayoutParams(Ui.dp(this, 74), Ui.dp(this, 34)));
        close.setOnClickListener(v -> finish());

        card = Ui.column(this);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setBackground(Ui.shape(Color.WHITE, Ui.dp(this, 22)));
        card.setPadding(Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(Ui.dp(this, 260), Ui.dp(this, 260));
        clp.topMargin = Ui.dp(this, 24);
        root.addView(card, clp);

        TextView tip = Ui.text(this, name, 15, Ui.INK, true);
        tip.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-1, -2);
        tlp.topMargin = Ui.dp(this, 20);
        root.addView(tip, tlp);

        linkLabel = Ui.text(this, link, 11, Ui.MUTED, false);
        linkLabel.setGravity(Gravity.CENTER);
        linkLabel.setPadding(Ui.dp(this, 28), Ui.dp(this, 8), Ui.dp(this, 28), 0);
        root.addView(linkLabel, new LinearLayout.LayoutParams(-1, -2));

        TextView note = Ui.text(this, "让对方用 ovo-chatslo 扫一扫，直接进群", 12, Ui.MUTED, false);
        note.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(-1, -2);
        nlp.topMargin = Ui.dp(this, 18);
        root.addView(note, nlp);

        setContentView(root);
        if (link.isEmpty() && gid > 0) {
            Api.get("/group_info?gid=" + gid, (json, error) -> {
                if (json == null) return;
                org.json.JSONObject group = json.optJSONObject("group");
                String l = group == null ? "" : group.optString("join_link", "");
                if (!l.isEmpty()) {
                    linkLabel.setText(l);
                    draw(l);
                }
            });
        } else {
            draw(link);
        }
    }

    private void draw(String content) {
        if (card == null) return;
        card.removeAllViews();
        if (content == null || content.isEmpty()) {
            TextView empty = Ui.text(this, "这个群还没有二维码", 13, Ui.MUTED, false);
            empty.setGravity(Gravity.CENTER);
            card.addView(empty, new LinearLayout.LayoutParams(-1, -1));
            return;
        }
        try {
            BitMatrix matrix = new QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, 600, 600);
            Bitmap bmp = Bitmap.createBitmap(600, 600, Bitmap.Config.ARGB_8888);
            for (int y = 0; y < 600; y++) {
                for (int x = 0; x < 600; x++) {
                    bmp.setPixel(x, y, matrix.get(x, y) ? 0xFF111111 : 0xFFFFFFFF);
                }
            }
            ImageView iv = new ImageView(this);
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            iv.setImageBitmap(bmp);
            card.addView(iv, new LinearLayout.LayoutParams(-1, -1));
        } catch (Exception e) {
            TextView err = Ui.text(this, "二维码生成失败", 13, Ui.MUTED, false);
            err.setGravity(Gravity.CENTER);
            card.addView(err, new LinearLayout.LayoutParams(-1, -1));
        }
    }
}