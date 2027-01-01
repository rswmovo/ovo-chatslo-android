package com.ovo.chats;

import android.app.Activity;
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
    private static final int GOLD = 0xFFEBA833;

    private LinearLayout listBox;
    private ScrollView scroll;
    private final List<JSONObject> posts = new ArrayList<>();
    private boolean loaded = false;
    private int page = 0;
    private boolean hasMore = false;
    private boolean loading = false;
    private static final int PAGE_SIZE = 9;
    private View footer;
    private LinearLayout headRow;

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
        headRow = head;
        col.addView(head);
        head.addView(Ui.title(c, "论坛", 24), new LinearLayout.LayoutParams(0, -2, 1f));
        TextView fav = MIcon.make(c, "bookmark", 20, Ui.MUTED);
        fav.setGravity(Gravity.CENTER);
        fav.setBackground(Ui.ripple(Ui.SOFT, Ui.dp(c, 18)));
        head.addView(fav, new LinearLayout.LayoutParams(Ui.dp(c, 36), Ui.dp(c, 36)));
        fav.setOnClickListener(v -> c.startActivity(new android.content.Intent(c, ForumFavActivity.class)));
        TextView search = MIcon.make(c, "search", 20, Ui.MUTED);
        head.addView(search, new LinearLayout.LayoutParams(Ui.dp(c, 36), Ui.dp(c, 36)));
        search.setOnClickListener(v -> {
            if (c instanceof android.app.Activity) { c.startActivity(new android.content.Intent(c, SearchActivity.class)); }
        });

        // 底部导航：帖子 / 收藏 / 我的主页
        LinearLayout nav = Ui.row(c);
        nav.setBackgroundColor(Ui.WHITE);
        nav.setPadding(0, Ui.dp(c, 6), 0, Ui.dp(c, 6));
        addView(nav, new LayoutParams(-1, Ui.dp(c, 58), Gravity.BOTTOM));
        String[] navIcons = {"text.bubble.fill", "bookmark", "bubble.left.and.bubble.right", "person.crop.circle"};
        String[] navLabels = {"帖子", "收藏", "私聊", "我的主页"};
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            LinearLayout item = Ui.column(c);
            item.setGravity(Gravity.CENTER);
            item.setBackground(Ui.ripple(Ui.SOFT, 0));
            int tint = i == 0 ? Ui.GREEN : Ui.MUTED;
            TextView ic = MIcon.make(c, navIcons[i], 21, tint);
            ic.setGravity(Gravity.CENTER);
            item.addView(ic);
            item.addView(Ui.text(c, navLabels[i], 10, tint, i == 0));
            item.setOnClickListener(v -> {
                if (idx == 0) scroll.smoothScrollTo(0, 0);
                else if (idx == 2) {
                    android.content.Intent it = new android.content.Intent(c, ForumChatListActivity.class);
                    it.addFlags(android.content.Intent.FLAG_ACTIVITY_NO_ANIMATION);
                    c.startActivity(it);
                    if (c instanceof android.app.Activity) ((android.app.Activity) c).overridePendingTransition(0, 0);
                } else if (idx == 1) {
                    android.content.Intent it = new android.content.Intent(c, ForumFavActivity.class);
                    it.addFlags(android.content.Intent.FLAG_ACTIVITY_NO_ANIMATION);
                    c.startActivity(it);
                    if (c instanceof android.app.Activity) ((android.app.Activity) c).overridePendingTransition(0, 0);
                } else {
                    android.content.Intent it = new android.content.Intent(c, ForumAccountActivity.class);
                    it.addFlags(android.content.Intent.FLAG_ACTIVITY_NO_ANIMATION);
                    c.startActivity(it);
                    if (c instanceof android.app.Activity) ((android.app.Activity) c).overridePendingTransition(0, 0);
                }
            });
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(0, -1, 1f);
            nav.addView(item, ilp);
        }

        scroll = new ScrollView(c);
        scroll.setClipToPadding(false);
        scroll.setPadding(0, 0, 0, Ui.dp(c, 100));
        col.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
        listBox = Ui.column(c);
        listBox.setPadding(Ui.dp(c, 16), 0, Ui.dp(c, 16), 0);
        scroll.addView(listBox);
        /* 滑到底部才继续拉下一页，一次只铺 9 条 */
        scroll.setOnScrollChangeListener((v, x, y, ox, oy) -> {
            if (loading || !hasMore) return;
            android.view.View child = scroll.getChildAt(0);
            if (child == null) return;
            if (y + scroll.getHeight() >= child.getBottom() - Ui.dp(c, 120)) loadPage(page + 1, true);
        });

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

    /** 从通讯录整页打开时，返回键放在标题左边，不再浮在标题上面 */
    public void enableBack(Runnable back) {
        if (headRow == null || headRow.getChildCount() == 0) return;
        android.content.Context c = getContext();
        TextView arrow = MIcon.make(c, "back", 22, Ui.INK);
        arrow.setGravity(Gravity.CENTER);
        arrow.setBackground(Ui.ripple(Ui.SOFT, Ui.dp(c, 18)));
        headRow.addView(arrow, 0, new LinearLayout.LayoutParams(Ui.dp(c, 36), Ui.dp(c, 36)));
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) arrow.getLayoutParams();
        lp.rightMargin = Ui.dp(c, 6);
        arrow.setLayoutParams(lp);
        arrow.setOnClickListener(v -> { if (back != null) back.run(); });
    }

    public void onShow() {
        if (ForumCache.needReload) { ForumCache.needReload = false; loaded = true; loadPage(1, false); return; }
        if (!loaded) { loaded = true; loadPage(1, false); }
    }

    private void showNetFail() {
        android.content.Context c = getContext();
        android.app.Activity act = c instanceof android.app.Activity ? (android.app.Activity) c : null;
        NetFailDialog.show(c, () -> loadPage(1, false), () -> { if (act != null) act.finish(); });
    }

    /** page=1 表示重头拉；more=true 表示往下追加，之前的卡片不动 */
    private void loadPage(int target, boolean more) {
        if (loading) return;
        loading = true;
        showFooter(more);
        try {
            JSONObject body = new JSONObject();
            body.put("page", target);
            body.put("size", PAGE_SIZE);
            NetRetry.post("/forum_posts", body, (json, error) -> {
                loading = false;
                hideFooter();
                if (json == null) { showNetFail(); return; }
                JSONArray arr = json.optJSONArray("posts");
                if (!more) { posts.clear(); listBox.removeAllViews(); }
                int before = posts.size();
                if (arr != null) for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.optJSONObject(i);
                    if (o != null) posts.add(o);
                }
                page = target;
                hasMore = json.optBoolean("hasMore", false) && posts.size() > before;
                if (more) {
                    for (int i = before; i < posts.size(); i++) listBox.addView(card(posts.get(i)));
                } else {
                    render();
                }
            });
        } catch (Exception e) { loading = false; hideFooter(); }
    }

    private void showFooter(boolean more) {
        android.content.Context c = getContext();
        if (footer == null) {
            footer = Ui.text(c, more ? "正在加载…" : "", 12, Ui.MUTED, false);
            ((TextView) footer).setGravity(Gravity.CENTER);
            ((TextView) footer).setPadding(0, Ui.dp(c, 12), 0, Ui.dp(c, 12));
        }
        if (!more) return;
        if (footer.getParent() != null) listBox.removeView(footer);
        ((TextView) footer).setText("正在加载…");
        listBox.addView(footer, new LinearLayout.LayoutParams(-1, -2));
    }

    private void hideFooter() {
        if (footer != null && footer.getParent() != null) listBox.removeView(footer);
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
        if (hasMore) {
            TextView tip = Ui.text(getContext(), "继续下滑加载更多", 12, Ui.MUTED, false);
            tip.setGravity(Gravity.CENTER);
            tip.setPadding(0, Ui.dp(getContext(), 6), 0, Ui.dp(getContext(), 16));
            listBox.addView(tip, new LinearLayout.LayoutParams(-1, -2));
        }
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

        /* 点头像或名字进帖子主页 */
        final String authorUid = Api.str(p, "uid", "");
        if (!authorUid.isEmpty() && !"0".equals(authorUid)) {
            View.OnClickListener open = v -> {
                Intent home = new Intent(c, ForumAccountActivity.class);
                home.putExtra("uid", authorUid);
                c.startActivity(home);
            };
            av.setOnClickListener(open);
            who.setOnClickListener(open);
        }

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

        String vurl = "";
        Object vraw = p.opt("video");
        if (vraw instanceof String) vurl = (String) vraw;
        else if (vraw instanceof JSONObject) vurl = ((JSONObject) vraw).optString("url", "");
        if (vurl != null && !vurl.isEmpty()) {
            FrameLayout vbox = new FrameLayout(c);
            vbox.setBackground(Ui.shape(0xFF14121C, Ui.dp(c, 12)));
            LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(-1, Ui.dp(c, 120));
            vlp.topMargin = Ui.dp(c, 8);
            card.addView(vbox, vlp);
            android.widget.ImageView cover = new android.widget.ImageView(c);
            cover.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
            vbox.addView(cover, new FrameLayout.LayoutParams(-1, -1));
            String poster = "";
            if (vraw instanceof JSONObject) {
                JSONObject vo = (JSONObject) vraw;
                poster = vo.optString("poster", vo.optString("thumb", vo.optString("cover", "")));
            }
            if (poster.isEmpty()) poster = p.optString("poster", p.optString("thumb", ""));
            final String fposter = poster.startsWith("http") || poster.isEmpty() ? poster
                    : Config.ORIGIN + (poster.startsWith("/") ? poster : "/" + poster);
            final String fvideo = vurl.startsWith("http") ? vurl : Config.ORIGIN + (vurl.startsWith("/") ? vurl : "/" + vurl);
            if (!fposter.isEmpty()) {
                new Thread(() -> {
                    try {
                        java.net.HttpURLConnection conn = (java.net.HttpURLConnection) new java.net.URL(fposter).openConnection();
                        conn.setConnectTimeout(10000);
                        conn.setReadTimeout(15000);
                        java.io.InputStream is = conn.getInputStream();
                        android.graphics.Bitmap b = android.graphics.BitmapFactory.decodeStream(is);
                        is.close();
                        conn.disconnect();
                        if (b != null) cover.post(() -> cover.setImageBitmap(b));
                    } catch (Throwable ignored) { }
                }).start();
            } else {
                VideoPosters.frameAsync(c, fvideo, bmp -> cover.setImageBitmap(bmp));
            }
            TextView vlabel = Ui.text(c, "▶", 26, Color.WHITE, true);
            vlabel.setGravity(Gravity.CENTER);
            vbox.addView(vlabel, new FrameLayout.LayoutParams(-1, -1));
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
        final boolean tipped0 = p.optInt("myCoins", 0) > 0;
        final TextView coinBtn = MIcon.labeled(c, tipped0 ? "bitcoinsign.circle.fill" : "bitcoinsign.circle",
                String.valueOf(p.optInt("coinCount", 0)), 13, tipped0 ? GOLD : Ui.MUTED);
        coinBtn.setPadding(Ui.dp(c, 10), Ui.dp(c, 5), Ui.dp(c, 10), Ui.dp(c, 5));
        coinBtn.setBackground(Ui.ripple(tipped0 ? 0x38EBA833 : 0x1FEBA833, Ui.dp(c, 16)));
        LinearLayout.LayoutParams coinlp = new LinearLayout.LayoutParams(-2, -2);
        coinlp.leftMargin = Ui.dp(c, 6);
        foot.addView(coinBtn, coinlp);
        coinBtn.setOnClickListener(v -> ForumCoinSheet.show(c, p.optInt("coinCount", 0), p.optInt("myCoins", 0), count -> {
            coinBtn.setEnabled(false);
            try {
                JSONObject b = new JSONObject();
                b.put("pid", p.optInt("id", 0));
                b.put("count", count);
                Api.post("/forum_coin", b, (json, error) -> {
                    coinBtn.setEnabled(true);
                    if (error != null || json == null || !Api.ok(json)) {
                        ToastCompat.show(c, Api.error(json, "投币失败"));
                        return;
                    }
                    int n = json.optInt("coinCount", p.optInt("coinCount", 0));
                    int mine = json.optInt("myCoins", p.optInt("myCoins", 0));
                    try {
                        p.put("coinCount", n);
                        p.put("myCoins", mine);
                    } catch (Exception ignored) { }
                    Kawaii.sound(c, "kw_coin");
                    coinBtn.setText(MIcon.glyph(mine > 0 ? "bitcoinsign.circle.fill" : "bitcoinsign.circle") + " " + n);
                    coinBtn.setTextColor(mine > 0 ? GOLD : Ui.MUTED);
                    coinBtn.setBackground(Ui.ripple(mine > 0 ? 0x38EBA833 : 0x1FEBA833, Ui.dp(c, 16)));
                    coinBtn.animate().scaleX(1.16f).scaleY(1.16f).setDuration(110).withEndAction(() ->
                            coinBtn.animate().scaleX(1f).scaleY(1f).setDuration(260).start()).start();
                });
            } catch (Exception e) { coinBtn.setEnabled(true); }
        }));
        final TextView favBtn = MIcon.labeled(c, ForumFav.has(c, p.optInt("id", 0)) ? "bookmark.fill" : "bookmark",
                ForumFav.has(c, p.optInt("id", 0)) ? "已收藏" : "收藏", 13,
                ForumFav.has(c, p.optInt("id", 0)) ? Ui.GREEN : Ui.MUTED);
        favBtn.setPadding(Ui.dp(c, 10), Ui.dp(c, 4), Ui.dp(c, 10), Ui.dp(c, 4));
        favBtn.setBackground(Ui.ripple(Ui.SOFT, Ui.dp(c, 12)));
        LinearLayout.LayoutParams favlp = new LinearLayout.LayoutParams(-2, -2);
        favlp.leftMargin = Ui.dp(c, 6);
        foot.addView(favBtn, favlp);
        favBtn.setOnClickListener(v -> {
            boolean on = ForumFav.toggle(c, p);
            favBtn.setText(MIcon.glyph(on ? "bookmark.fill" : "bookmark") + " " + (on ? "已收藏" : "收藏"));
            favBtn.setTextColor(on ? Ui.GREEN : Ui.MUTED);
            ToastCompat.show(c, on ? "已收藏" : "已取消收藏");
        });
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