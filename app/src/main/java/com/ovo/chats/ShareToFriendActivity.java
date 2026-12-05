package com.ovo.chats;

import android.content.Intent;
import android.graphics.BitmapFactory;
import android.view.Gravity;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
/** 分享给好友：只列自己的好友，可多选后一次发出 */
public class ShareToFriendActivity extends PageBase {

    private LinearLayout friendBox;
    private String path;

    @Override protected void onBuild() {
        setTitle2("分享给好友");
        path = getIntent().getStringExtra("path");

        ImageView preview = new ImageView(this);
        preview.setScaleType(ImageView.ScaleType.CENTER_CROP);
        preview.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 16)));
        if (path != null && new File(path).exists()) {
            preview.setImageBitmap(BitmapFactory.decodeFile(path));
        }
        body.addView(preview, Ui.lp(-1, Ui.dp(this, 180)));

        TextView tip = Ui.text(this, "点一个好友，图片会直接发到和 ta 的聊天里", 12, Ui.MUTED, false);
        tip.setPadding(0, Ui.dp(this, 14), 0, Ui.dp(this, 6));
        body.addView(tip);

        friendBox = Ui.column(this);
        body.addView(friendBox);

        Api.get("/friends", (json, error) -> {
            if (json == null) { friendBox.addView(hint("加载失败，检查网络")); return; }
            JSONArray arr = Api.arr(json, "friends");
            if (arr.length() == 0) { friendBox.addView(hint("还没有好友，先去加好友")); return; }
            for (int i = 0; i < arr.length(); i++) {
                JSONObject u = arr.optJSONObject(i);
                if (u == null) continue;
                final int uid = u.optInt("id", 0);
                if (uid <= 0) continue;
                final String realName = u.optString("name", "用户");
                final String name = Remarks.get(this, uid, realName);

                LinearLayout row = Ui.row(this);
                row.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));
                row.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 14)));
                LinearLayout.LayoutParams rlp = Ui.lp(-1, -2);
                rlp.bottomMargin = Ui.dp(this, 8);
                row.setLayoutParams(rlp);

                CircleImageView av = new CircleImageView(this);
                av.setBackground(Ui.shape(Ui.GREEN, Ui.dp(this, 20)));
                row.addView(av, Ui.lp(Ui.dp(this, 40), Ui.dp(this, 40)));
                String avatar = u.optString("avatar", "");
                if (avatar.isEmpty()) avatar = Avatars.of(uid);
                ImageLoader.load(avatar, av);

                TextView label = Ui.text(this, name, 14, Ui.INK, true);
                LinearLayout.LayoutParams nlp = Ui.lp(0, -2, 1f);
                nlp.leftMargin = Ui.dp(this, 10);
                row.addView(label, nlp);

                row.setOnClickListener(v -> open(uid, name));
                friendBox.addView(row);
            }
        });
    }

    private void open(int uid, String name) {
        if (path == null || !new File(path).exists()) { ToastCompat.show(this, "图片已失效"); return; }
        startActivity(new Intent(this, ChatActivity.class)
                .putExtra("peer", uid)
                .putExtra("name", name)
                .putExtra("shareImagePath", path));
        finish();
    }
}
