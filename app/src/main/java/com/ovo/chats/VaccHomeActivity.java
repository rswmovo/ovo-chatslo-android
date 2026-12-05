package com.ovo.chats;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.os.Bundle;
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

/** 我的视频号：开通 / 管理 / 删视频 */
public class VaccHomeActivity extends Activity {
    private LinearLayout body;
    private JSONObject account;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Window w = getWindow();
        w.setStatusBarColor(Color.TRANSPARENT);
        w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);

        LinearLayout col = Ui.column(this);
        col.setBackgroundColor(Ui.CREAM);
        setContentView(col);

        LinearLayout head = Ui.row(this);
        head.setPadding(Ui.dp(this, 16), Ui.dp(this, 40), Ui.dp(this, 16), Ui.dp(this, 4));
        col.addView(head);
        TextView back = MIcon.make(this, "back", 26, Ui.INK);
        back.setGravity(Gravity.CENTER);
        head.addView(back, new LinearLayout.LayoutParams(Ui.dp(this, 36), Ui.dp(this, 36)));
        back.setOnClickListener(v -> finish());
        head.addView(Ui.title(this, "视频号", 17), new LinearLayout.LayoutParams(0, -2, 1f));

        ScrollView scroll = new ScrollView(this);
        col.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
        body = Ui.column(this);
        body.setPadding(Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 24));
        scroll.addView(body);

        load();
    }

    private void load() {
        Api.get("/vacc", (json, error) -> {
            body.removeAllViews();
            account = json != null ? json.optJSONObject("account") : null;
            if (account == null) { buildCreate(); return; }
            buildHome();
        });
    }

    private void buildCreate() {
        body.addView(Ui.title(this, "开通视频号", 22));
        TextView tip = Ui.text(this, "发布视频和评论前，需要先注册一个视频号名字（全局唯一）。", 13, Ui.MUTED, false);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-1, -2);
        tlp.topMargin = Ui.dp(this, 8);
        body.addView(tip, tlp);

        final EditText name = Ui.field(this, "视频号名字");
        name.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 14)));
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 52));
        nlp.topMargin = Ui.dp(this, 18);
        body.addView(name, nlp);

        final EditText bio = Ui.field(this, "简介（可选）");
        bio.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 14)));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 52));
        blp.topMargin = Ui.dp(this, 12);
        body.addView(bio, blp);

        TextView create = Ui.pill(this, "创建", Ui.GREEN, Color.WHITE);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 50));
        clp.topMargin = Ui.dp(this, 20);
        body.addView(create, clp);
        create.setOnClickListener(v -> {
            String n = name.getText().toString().trim();
            if (n.isEmpty()) { ToastCompat.show(this, "请输入名字"); return; }
            try {
                JSONObject req = new JSONObject();
                req.put("name", n);
                req.put("bio", bio.getText().toString().trim());
                Api.post("/vacc", req, (json, error) -> {
                    if (error != null) { ToastCompat.show(this, error); return; }
                    if (!Api.ok(json)) { ToastCompat.show(this, Api.error(json, "创建失败")); return; }
                    ToastCompat.show(this, "开通成功");
                    load();
                });
            } catch (Exception ignored) {}
        });
    }

    private void buildHome() {
        LinearLayout card = Ui.row(this);
        card.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 20)));
        card.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16));
        body.addView(card);

        ImageView av = new ImageView(this);
        av.setBackground(Ui.shape(0xFFE7DEFF, Ui.dp(this, 30)));
        Ui.circle(av);
        String url = account.optString("avatar", "");
        if (!url.isEmpty()) ImageLoader.load(url, av);
        card.addView(av, new LinearLayout.LayoutParams(Ui.dp(this, 60), Ui.dp(this, 60)));

        LinearLayout who = Ui.column(this);
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(0, -2, 1f);
        wlp.leftMargin = Ui.dp(this, 12);
        card.addView(who, wlp);
        who.addView(Ui.text(this, account.optString("name", "视频号"), 19, Ui.INK, true));
        String bio = account.optString("bio", "");
        who.addView(Ui.text(this, bio.isEmpty() ? "还没有简介" : bio, 12, Ui.MUTED, false));

        TextView post = Ui.pill(this, "发布视频", Ui.GREEN, Color.WHITE);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 48));
        plp.topMargin = Ui.dp(this, 14);
        body.addView(post, plp);
        post.setOnClickListener(v -> startActivity(new android.content.Intent(this, PostActivity.class)));

        TextView worksTitle = Ui.text(this, "我的作品", 16, Ui.INK, true);
        LinearLayout.LayoutParams wtlp = new LinearLayout.LayoutParams(-1, -2);
        wtlp.topMargin = Ui.dp(this, 18);
        body.addView(worksTitle, wtlp);

        final LinearLayout list = Ui.column(this);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(-1, -2);
        llp.topMargin = Ui.dp(this, 8);
        body.addView(list, llp);

        Api.get("/videos_of?id=" + App.myId(), (json, error) -> {
            if (json == null) return;
            JSONArray arr = json.optJSONArray("moments");
            if (arr == null || arr.length() == 0) {
                list.addView(Ui.text(this, "还没有发布视频", 13, Ui.MUTED, false));
                return;
            }
            for (int i = 0; i < arr.length(); i++) {
                JSONObject m = arr.optJSONObject(i);
                if (m != null) list.addView(videoRow(m));
            }
        });
    }

    private View videoRow(final JSONObject m) {
        LinearLayout row = Ui.row(this);
        row.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 14)));
        row.setPadding(Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
        rlp.bottomMargin = Ui.dp(this, 8);
        row.setLayoutParams(rlp);

        ImageView thumb = new ImageView(this);
        thumb.setBackground(Ui.shape(0xFFE8E4F3, Ui.dp(this, 10)));
        thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
        JSONObject video = m.optJSONObject("video");
        String t = video != null ? video.optString("thumb", "") : "";
        if (!t.isEmpty()) ImageLoader.load(t, thumb);
        row.addView(thumb, new LinearLayout.LayoutParams(Ui.dp(this, 74), Ui.dp(this, 56)));

        TextView cap = Ui.text(this, m.optString("content", "无文案"), 13, Ui.INK, false);
        cap.setMaxLines(2);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, -2, 1f);
        clp.leftMargin = Ui.dp(this, 10);
        row.addView(cap, clp);

        TextView more = MIcon.make(this, "ellipsis", 20, Ui.MUTED);
        more.setGravity(Gravity.CENTER);
        row.addView(more, new LinearLayout.LayoutParams(Ui.dp(this, 34), Ui.dp(this, 34)));
        more.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setItems(new String[]{"播放", "删除视频"}, (d, which) -> {
                    if (which == 0) {
                        String u = video != null ? video.optString("url", "") : "";
                        if (!u.isEmpty()) {
                            android.content.Intent it = new android.content.Intent(this, VideoPlayerActivity.class);
                            it.putExtra("url", u);
                            it.putExtra("moment", m.toString());
                            startActivity(it);
                        }
                    } else {
                        deleteVideo(m.optInt("id", 0));
                    }
                }).show());
        return row;
    }

    private void deleteVideo(final int id) {
        new AlertDialog.Builder(this)
                .setTitle("删除视频")
                .setMessage("删除后无法恢复，确定删除？")
                .setNegativeButton("取消", null)
                .setPositiveButton("删除", (d, w) -> {
                    try {
                        JSONObject req = new JSONObject();
                        req.put("id", id);
                        Api.post("/moment_delete", req, (json, error) -> {
                            if (error != null || !Api.ok(json)) { ToastCompat.show(this, "删除失败"); return; }
                            ToastCompat.show(this, "已删除");
                            load();
                        });
                    } catch (Exception ignored) {}
                }).show();
    }
}