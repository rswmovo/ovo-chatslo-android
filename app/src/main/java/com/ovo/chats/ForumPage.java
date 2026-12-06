package com.ovo.chats;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** 论坛列表 */
public class ForumPage extends FrameLayout {

    private LinearLayout listBox;
    private final List<JSONObject> posts = new ArrayList<>();
    private boolean loaded = false;

    public ForumPage(Context c) {
        super(c);
        setBackgroundColor(Ui.CREAM);

        LinearLayout col = Ui.column(c);
        addView(col, new LayoutParams(-1, -1));
        col.setOnApplyWindowInsetsListener((v, insets) -> {
            v.setPadding(0, insets.getSystemWindowInsetTop(), 0, 0);
            return insets;
        });

        LinearLayout head = Ui.row(c);
        head.setPadding(Ui.dp(c, 20), Ui.dp(c, 10), Ui.dp(c, 20), Ui.dp(c, 10));
        col.addView(head);
        head.addView(Ui.title(c, "论坛", 24), new LinearLayout.LayoutParams(0, -2, 1f));
        TextView search = MIcon.make(c, "search", 20, Ui.MUTED);
        head.addView(search, new LinearLayout.LayoutParams(Ui.dp(c, 36), Ui.dp(c, 36)));
        search.setOnClickListener(v -> {
            if (c instanceof android.app.Activity) { c.startActivity(new android.content.Intent(c, SearchActivity.class)); }
        });

        ScrollView scroll = new ScrollView(c);
        scroll.setClipToPadding(false);
        scroll.setPadding(0, 0, 0, Ui.dp(c, 100));
        col.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
        listBox = Ui.column(c);
        listBox.setPadding(Ui.dp(c, 16), 0, Ui.dp(c, 16), 0);
        scroll.addView(listBox);

        LinearLayout fab = new LinearLayout(c);
        fab.setOrientation(LinearLayout.HORIZONTAL);
        fab.setGravity(Gravity.CENTER_VERTICAL);
        fab.setBackground(Ui.ripple(0xFFE7DEFF, Ui.dp(c, 18)));
        fab.setElevation(Ui.dp(c, 8));
        fab.setPadding(Ui.dp(c, 20), 0, Ui.dp(c, 20), 0);
        View plus = MIcon.make(c, "edit", 19, Ui.GREEN);
        fab.addView(plus, new LinearLayout.LayoutParams(Ui.dp(c, 19), Ui.dp(c, 19)));
        android.widget.TextView fabText = Ui.text(c, "发动态", 14.5f, Ui.GREEN, true);
        LinearLayout.LayoutParams ftp = new LinearLayout.LayoutParams(-2, -2);
        ftp.leftMargin = Ui.dp(c, 8);
        fab.addView(fabText, ftp);
        LayoutParams flp = new LayoutParams(-2, Ui.dp(c, 56));
        flp.gravity = Gravity.BOTTOM | Gravity.END;
        flp.rightMargin = Ui.dp(c, 20);
        flp.bottomMargin = Ui.dp(c, 118);
        addView(fab, flp);
        fab.setOnClickListener(v -> compose());
    }

    public void onShow() {
        if (ForumCache.needReload) { ForumCache.needReload = false; loaded = true; load(); return; }
        if (!loaded) { loaded = true; load(); }
    }

    private void load() {
        Api.post("/forum_posts", new JSONObject(), (json, error) -> {
            posts.clear();
            if (json != null) {
                JSONArray arr = json.optJSONArray("posts");
                if (arr != null) for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.optJSONObject(i);
                    if (o != null) posts.add(o);
                }
            }
            render();
        });
    }

    private void render() {
        listBox.removeAllViews();
        if (posts.isEmpty()) {
            TextView empty = Ui.text(getContext(), "还没有帖子，发第一条", 13, Ui.MUTED, false);
            empty.setGravity(Gravity.CENTER);
            listBox.addView(empty, new LinearLayout.LayoutParams(-1, Ui.dp(getContext(), 200)));
            return;
        }
        for (JSONObject p : posts) listBox.addView(card(p));
    }

    private View card(JSONObject p) {
        Context c = getContext();
        LinearLayout card = Ui.column(c);
        card.setBackground(Ui.shape(Ui.SOFT, Ui.dp(c, 20)));
        card.setPadding(Ui.dp(c, 14), Ui.dp(c, 14), Ui.dp(c, 14), Ui.dp(c, 12));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-1, -2);
        clp.bottomMargin = Ui.dp(c, 12);
        card.setLayoutParams(clp);

        LinearLayout head = Ui.row(c);
        card.addView(head);
        String name = p.optString("name", "用户");
        FrameLayout av = new FrameLayout(c);
        av.setBackground(Ui.shape(0xFFE7DEFF, Ui.dp(c, 20)));
        TextView letter = Ui.text(c, name.isEmpty() ? "?" : name.substring(0, 1), 15, Ui.GREEN, true);
        letter.setGravity(Gravity.CENTER);
        av.addView(letter, new LayoutParams(-1, -1));

        String avatarUrl = Api.str(p, "avatar", "");
        if (avatarUrl.isEmpty()) {
            JSONObject author = Api.obj(p, "author");
            if (author != null) avatarUrl = Api.str(author, "avatar", "");
        }
        if (!avatarUrl.isEmpty() && !avatarUrl.equals("null")) {
            ImageView portrait = new ImageView(c);
            portrait.setScaleType(ImageView.ScaleType.CENTER_CROP);
            portrait.setClipToOutline(true);
            android.graphics.drawable.GradientDrawable circle = Ui.shape(0xFFE7DEFF, Ui.dp(c, 20));
            portrait.setBackground(circle);
            portrait.setOutlineProvider(new android.view.ViewOutlineProvider() {
                @Override public void getOutline(View v, android.graphics.Outline outline) {
                    outline.setOval(0, 0, v.getWidth(), v.getHeight());
                }
            });
            av.addView(portrait, new LayoutParams(-1, -1));
            letter.setVisibility(View.GONE);
            ImageLoader.load(avatarUrl, portrait);
        }
        head.addView(av, new LinearLayout.LayoutParams(Ui.dp(c, 40), Ui.dp(c, 40)));

        LinearLayout who = Ui.column(c);
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(0, -2, 1f);
        wlp.leftMargin = Ui.dp(c, 10);
        head.addView(who, wlp);
        who.addView(Ui.text(c, name, 15, Ui.INK, true));
        who.addView(Ui.text(c, LGTime.string(p.optLong("ts", 0)), 11, Ui.MUTED, false));

        TextView text = Ui.text(c, p.optString("text", ""), 15, Ui.INK, false);
        text.setLineSpacing(Ui.dp(c, 3), 1f);
        text.setMaxLines(6);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-1, -2);
        tlp.topMargin = Ui.dp(c, 10);
        card.addView(text, tlp);

        JSONArray tags = p.optJSONArray("tags");
        if (tags != null && tags.length() > 0) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < tags.length() && i < 4; i++) sb.append("#").append(tags.optString(i)).append("  ");
            TextView t = Ui.text(c, sb.toString().trim(), 12, Ui.GREEN, true);
            LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-1, -2);
            tp.topMargin = Ui.dp(c, 8);
            card.addView(t, tp);
        }

        JSONArray images = p.optJSONArray("images");
        if (images != null && images.length() > 0) {
            LinearLayout pics = Ui.row(c);
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(-1, -2);
            plp.topMargin = Ui.dp(c, 10);
            card.addView(pics, plp);
            for (int i = 0; i < images.length() && i < 2; i++) {
                ImageView iv = new ImageView(c);
                iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                iv.setBackground(Ui.shape(0xFFE8E4F3, Ui.dp(c, 12)));
                iv.setClipToOutline(true);
                ImageLoader.load(images.optString(i), iv);
                LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(0, Ui.dp(c, 120), 1f);
                ilp.rightMargin = i == 0 ? Ui.dp(c, 8) : 0;
                pics.addView(iv, ilp);
            }
        }

        LinearLayout foot = Ui.row(c);
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(-1, -2);
        flp.topMargin = Ui.dp(c, 10);
        card.addView(foot, flp);
        final TextView likeBtn = MIcon.labeled(c, p.optBoolean("liked", false) ? "heart.fill" : "heart",
                String.valueOf(p.optInt("likeCount", 0)), 13,
                p.optBoolean("liked", false) ? 0xFFE24C4C : Ui.MUTED);
        likeBtn.setPadding(Ui.dp(c, 10), Ui.dp(c, 4), Ui.dp(c, 10), Ui.dp(c, 4));
        likeBtn.setBackground(Ui.ripple(Ui.SOFT, Ui.dp(c, 12)));
        likeBtn.setOnClickListener(v -> {
            likeBtn.setEnabled(false);
            try {
                JSONObject b = new JSONObject();
                b.put("pid", p.optInt("id", 0));
                Api.post("/forum_like", b, (json, error) -> {
                    likeBtn.setEnabled(true);
                    if (error != null || json == null || !Api.ok(json)) {
                        ToastCompat.show(c, Api.error(json, "点赞失败"));
                        return;
                    }
                    boolean liked = json.optBoolean("liked", false);
                    int n = json.optInt("likeCount", p.optInt("likeCount", 0));
                    likeBtn.setText(MIcon.glyph(liked ? "heart.fill" : "heart") + " " + n);
                    likeBtn.setTextColor(liked ? 0xFFE24C4C : Ui.MUTED);
                });
            } catch (Exception e) { likeBtn.setEnabled(true); }
        });
        foot.addView(likeBtn);
        TextView cmt = MIcon.labeled(c, "comment", String.valueOf(p.optInt("replyCount", 0)), 13, Ui.MUTED);
        LinearLayout.LayoutParams cmlp = new LinearLayout.LayoutParams(-2, -2);
        cmlp.leftMargin = Ui.dp(c, 12);
        foot.addView(cmt, cmlp);

        card.setOnClickListener(v -> {
            ForumCache.prefetch(p);
            Intent it = new Intent(c, ForumDetailActivity.class);
            it.putExtra("post", p.toString());
            c.startActivity(it);
        });
        return card;
    }

    private void compose() {
        Intent it = new Intent(getContext(), ForumComposeActivity.class);
        getContext().startActivity(it);
    }
}