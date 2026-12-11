package com.ovo.chats;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class MomentsActivity extends Activity {
    private LinearLayout listBox;
    private final List<JSONObject> moments = new ArrayList<>();
    private ScrollView scroll;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Window w = getWindow();
        w.setStatusBarColor(Ui.CREAM); w.setNavigationBarColor(Ui.CREAM);
        w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);

        LinearLayout root = Ui.column(this);
        root.setBackgroundColor(Ui.CREAM);
        root.setOnApplyWindowInsetsListener((v, insets) -> { v.setPadding(0, insets.getSystemWindowInsetTop(), 0, 0); return insets; });

        LinearLayout bar = Ui.row(this);
        bar.setPadding(Ui.dp(this, 8), 0, Ui.dp(this, 8), 0);
        FrameLayout back = new FrameLayout(this);
        back.setBackground(Ui.ripple(Ui.SOFT, Ui.dp(this, 12)));
        LineIcon bi = new LineIcon(this); bi.setMode(LineIcon.BACK);
        back.addView(bi, new FrameLayout.LayoutParams(Ui.dp(this, 20), Ui.dp(this, 20), Gravity.CENTER));
        back.setOnClickListener(v -> finish());
        bar.addView(back, Ui.lp(Ui.dp(this, 40), Ui.dp(this, 44)));
        bar.addView(Ui.title(this, "朋友圈", 19), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        FrameLayout plus = new FrameLayout(this);
        plus.setBackground(Ui.ripple(Ui.SOFT, Ui.dp(this, 12)));
        LineIcon pi = new LineIcon(this); pi.setMode(LineIcon.PLUS); pi.setIconColor(Ui.GREEN_DARK);
        plus.addView(pi, new FrameLayout.LayoutParams(Ui.dp(this, 20), Ui.dp(this, 20), Gravity.CENTER));
        plus.setOnClickListener(v -> compose());
        bar.addView(plus, Ui.lp(Ui.dp(this, 40), Ui.dp(this, 44)));
        root.addView(bar, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 50)));
        root.addView(Ui.divider(this));

        scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        listBox = Ui.column(this);
        listBox.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 24));
        scroll.addView(listBox);
        root.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        setContentView(root);
        seed();
        render();
        load();
    }

    private void seed() {
        if (!moments.isEmpty()) return;
        moments.add(moment("小风", "把安卓版写完了，原生视图，滑动比套壳轻很多。", "12", 3));
        moments.add(moment("薯条", "新的绿色图标，两个气泡叠在一起，简单但不单薄。", "18", 5));
        moments.add(moment("OVO 团队", "视频评论区改成半屏，输入框会跟着键盘走，不会再够不到发送。", "36", 8));
    }

    private JSONObject moment(String author, String text, String ago, int likes) {
        JSONObject m = new JSONObject();
        try {
            m.put("id", "demo_" + System.currentTimeMillis() + "_" + likes);
            m.put("author_name", author);
            m.put("content", text);
            m.put("ago", ago);
            m.put("likes_count", likes);
            m.put("liked", false);
            JSONArray c = new JSONArray();
            if (author.equals("小风")) {
                JSONObject c1 = new JSONObject(); c1.put("user_name", "薯条"); c1.put("content", "原生版手感确实不一样。"); c.put(c1);
                JSONObject c2 = new JSONObject(); c2.put("user_name", "阿柴"); c2.put("content", "图标好看。"); c.put(c2);
            }
            m.put("comments", c);
        } catch (Exception ignored) {}
        return m;
    }

    private void load() {
        if (App.guest) return;
        Api.get("/vfeed", (json, error) -> {
            if (error != null || !Api.ok(json)) return;
            JSONArray a = Api.arr(json, "moments");
            if (a.length() == 0) return;
            moments.clear();
            for (int i = 0; i < a.length(); i++) { JSONObject o = a.optJSONObject(i); if (o != null) moments.add(o); }
            render();
        });
    }

    private void render() {
        listBox.removeAllViews();
        for (JSONObject m : moments) listBox.addView(card(m));
        if (moments.isEmpty()) {
            TextView e = Ui.text(this, "还没有动态", 13, Ui.MUTED, false);
            e.setGravity(Gravity.CENTER); e.setPadding(0, Ui.dp(this, 80), 0, Ui.dp(this, 80)); listBox.addView(e);
        }
    }

    private View card(JSONObject m) {
        LinearLayout card = Ui.column(this);
        card.setBackground(Ui.shape(Ui.WHITE, Ui.dp(this, 18)));
        card.setPadding(Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 10));
        LinearLayout.LayoutParams clp = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.bottomMargin = Ui.dp(this, 12);
        card.setLayoutParams(clp);

        LinearLayout head = Ui.row(this);
        String author = m.optString("author_name", "OVO 用户");
        FrameLayout av = new FrameLayout(this);
        av.setBackground(Ui.shape(Ui.GREEN, Ui.dp(this, 999)));
        TextView a = Ui.text(this, author.substring(0, 1), 14, Color.WHITE, true); a.setGravity(Gravity.CENTER);
        av.addView(a, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        head.addView(av, Ui.lp(Ui.dp(this, 40), Ui.dp(this, 40)));
        LinearLayout names = Ui.column(this); names.setPadding(Ui.dp(this, 10), 0, 0, 0);
        names.addView(Ui.text(this, author, 14, Ui.INK, true));
        names.addView(Ui.text(this, m.optString("ago", "刚刚"), 10, Ui.MUTED, false));
        head.addView(names, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        card.addView(head);

        TextView content = Ui.text(this, m.optString("content", ""), 14.5f, Ui.INK, false);
        content.setText(Ui.tagText(m.optString("content", "")));
        content.setLineSpacing(Ui.dp(this, 2), 1.15f);
        LinearLayout.LayoutParams tlp = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = Ui.dp(this, 10);
        card.addView(content, tlp);

        String cover = m.optString("cover", m.optString("image", ""));
        if (!cover.isEmpty() || true) {
            FrameLayout imgBox = new FrameLayout(this);
            imgBox.setBackground(Ui.shape(0xFFF1EEF9, Ui.dp(this, 12)));
            ImageView img = new ImageView(this);
            img.setScaleType(ImageView.ScaleType.CENTER_CROP);
            img.setClipToOutline(true);
            LinearLayout.LayoutParams ilp = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 180));
            ilp.topMargin = Ui.dp(this, 10);
            card.addView(imgBox, ilp);
            TextView ph = Ui.text(this, "OVO", 24, Ui.GREEN_DARK, true); ph.setGravity(Gravity.CENTER);
            imgBox.addView(ph, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            imgBox.addView(img, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            if (!cover.isEmpty()) {
                ImageLoader.load(cover, img);
                final String fCover = cover;
                img.setOnClickListener(v -> {
                    android.content.Intent it = new android.content.Intent(MomentsActivity.this, ImageViewerActivity.class);
                    it.putExtra("url", fCover);
                    startActivity(it);
                });
            }
        }

        LinearLayout actions = Ui.row(this);
        actions.setPadding(0, Ui.dp(this, 10), 0, 0);
        final int likes = m.optInt("likes_count", 0);
        boolean likedNow = m.optBoolean("liked", false);
        int coins = m.optInt("coins", 0);
        LinearLayout coin = Ui.row(this);
        coin.setGravity(Gravity.CENTER_VERTICAL);
        coin.addView(CoinTip.coinIcon(this, 16), Ui.lp(Ui.dp(this, 16), Ui.dp(this, 16)));
        TextView coinLabel = Ui.text(this, coins > 0 ? String.valueOf(coins) : "投币", 13, 0xFFE0A32E, true);
        LinearLayout.LayoutParams coinLp = Ui.lp(-2, -2);
        coinLp.leftMargin = Ui.dp(this, 4);
        coin.addView(coinLabel, coinLp);
        coin.setPadding(Ui.dp(this, 2), Ui.dp(this, 6), Ui.dp(this, 10), Ui.dp(this, 6));
        coin.setOnClickListener(v -> {
            if (App.guest) { ToastCompat.show(this, "登录后才能投币"); return; }
            CoinTip.show(this, m, (total, left) -> render());
        });
        actions.addView(coin);
        TextView like = MIcon.labeled(this, likedNow ? "fillheart" : "heart", String.valueOf(likes), 13,
                likedNow ? Ui.GREEN_DARK : Ui.MUTED);
        like.setPadding(Ui.dp(this, 2), Ui.dp(this, 6), Ui.dp(this, 16), Ui.dp(this, 6));
        like.setOnClickListener(v -> {
            boolean liked = !m.optBoolean("liked", false);
            try {
                m.put("liked", liked);
                m.put("likes_count", Math.max(0, likes + (liked ? 1 : -1)));
            } catch (Exception ignored) {}
            render();
            if (!App.guest && !m.optString("id", "").startsWith("demo_")) {
                JSONObject body = new JSONObject(); try { body.put("moment_id", m.optString("id")); } catch (Exception ignored) {}
                Api.post("/like", body, (j, e) -> {});
            }
        });
        actions.addView(like, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        int count = m.optJSONArray("comments") == null ? 0 : m.optJSONArray("comments").length();
        TextView comment = Ui.text(this, "评论 " + count, 12, Ui.MUTED, false);
        comment.setPadding(Ui.dp(this, 12), Ui.dp(this, 6), Ui.dp(this, 2), Ui.dp(this, 6));
        comment.setOnClickListener(v -> new CommentsSheet(this, m, text -> render()).show());
        actions.addView(comment);
        card.addView(actions);
        card.setOnClickListener(v -> new CommentsSheet(this, m, text -> render()).show());
        return card;
    }

    private void compose() {
        EditText e = Ui.field(this, "这一刻的想法…");
        e.setSingleLine(false);
        e.setMinLines(3);
        e.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 14)));
        Ui.liveTags(e);
        new AlertDialog.Builder(this).setTitle("发表动态").setView(e)
            .setPositiveButton("发布", (d, w) -> {
                String text = e.getText().toString().trim();
                if (text.isEmpty()) return;
                JSONObject m = moment(App.myName(), text, "刚刚", 0);
                moments.add(0, m);
                render();
                if (!App.guest) {
                    JSONObject body = new JSONObject(); try { body.put("content", text); } catch (Exception ignored) {}
                    Api.post("/moments", body, (j, er) -> {});
                }
            }).setNegativeButton("取消", null).show();
    }
}
