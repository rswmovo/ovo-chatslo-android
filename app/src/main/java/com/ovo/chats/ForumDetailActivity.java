package com.ovo.chats;

import android.content.Intent;
import android.app.Activity;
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

import java.util.Locale;

import org.json.JSONArray;
import org.json.JSONObject;

/** 帖子详情：楼主评论带红色 UP，楼主可置顶 */
public class ForumDetailActivity extends Activity {
    private JSONObject post;
    private TextView emptyHint;
    private LinearLayout listBox;
    private EditText input;
    private ScrollView scroll;
    private int page = 0;
    private boolean hasMore = false;
    private boolean loading = false;
    private View footer;
    private static final int PAGE_SIZE = 9;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Window w = getWindow();
        w.setStatusBarColor(Color.TRANSPARENT);
        w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        try { post = new JSONObject(getIntent().getStringExtra("post")); } catch (Exception e) { post = new JSONObject(); }

        FrameLayout root = new FrameLayout(this);
        rootView = root;
        root.setBackgroundColor(Ui.CREAM);

        /* 返回：浮在帖子上的圆形箭头，不单独占一栏 */
        TextView backBtn = MIcon.make(this, "back", 24, Ui.INK);
        backBtn.setGravity(Gravity.CENTER);
        backBtn.setBackground(null);
        FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(Ui.dp(this, 38), Ui.dp(this, 38));
        blp.leftMargin = Ui.dp(this, 12);
        blp.topMargin = Ui.dp(this, 8);
        root.addView(backBtn, blp);
        backBtn.setOnClickListener(v -> finish());

        LinearLayout col = Ui.column(this);
        root.addView(col, new FrameLayout.LayoutParams(-1, -1));
        col.setOnApplyWindowInsetsListener((v, insets) -> {
            v.setPadding(0, insets.getSystemWindowInsetTop(), 0, 0);
            return insets;
        });


        scroll = new ScrollView(this);
        col.addView(scroll, new LinearLayout.LayoutParams(-1, 1, 1f));
        listBox = Ui.column(this);
        listBox.setPadding(Ui.dp(this, 16), Ui.dp(this, 40), Ui.dp(this, 16), Ui.dp(this, 12));
        scroll.addView(listBox);

        View barLine = new View(this);
        barLine.setBackgroundColor(Ui.LINE);
        col.addView(barLine, new LinearLayout.LayoutParams(-1, 1));
        LinearLayout bar = Ui.row(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackgroundColor(Ui.WHITE);
        bar.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 12));
        col.addView(bar);
        input = Ui.field(this, "写评论…");
        input.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 19)));
        input.setTextSize(14);
        input.setPadding(Ui.dp(this, 15), 0, Ui.dp(this, 15), 0);
        input.setSingleLine(true);
        bar.addView(input, new LinearLayout.LayoutParams(0, Ui.dp(this, 38), 1f));

        /* 评论草稿：退出再进来还在 */
        String savedDraft = getSharedPreferences("ovo_drafts", MODE_PRIVATE).getString(forumDraftKey(), "");
        if (savedDraft != null && !savedDraft.isEmpty()) input.setText(savedDraft);
        input.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence c, int a2, int b2, int d2) {}
            @Override public void onTextChanged(CharSequence c, int a2, int b2, int d2) {}
            @Override public void afterTextChanged(android.text.Editable e) {
                String t = e.toString();
                android.content.SharedPreferences sp = getSharedPreferences("ovo_drafts", MODE_PRIVATE);
                if (t.trim().isEmpty()) sp.edit().remove(forumDraftKey()).apply();
                else sp.edit().putString(forumDraftKey(), t).apply();
            }
        });
        TextView send = Ui.pill(this, "发送", Ui.GREEN, Color.WHITE);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(Ui.dp(this, 70), Ui.dp(this, 36));
        slp.leftMargin = Ui.dp(this, 8);
        bar.addView(send, slp);
        send.setOnClickListener(v -> submit(false, 0));

        setContentView(root);
        renderPost();
        /* 缓存也只先铺前 9 条，剩下等滑到底再补 */
        JSONArray cached = ForumCache.replies(PostId());
        if (cached != null) {
            for (int i = 0; i < cached.length() && i < PAGE_SIZE; i++) {
                JSONObject r = cached.optJSONObject(i);
                if (r != null) addReplyRow(r);
            }
        }
        scroll.setOnScrollChangeListener((v, x, y, ox, oy) -> {
            if (loading || !hasMore) return;
            View child = scroll.getChildAt(0);
            if (child == null) return;
            if (y + scroll.getHeight() >= child.getBottom() - Ui.dp(this, 120)) loadPage(page + 1, true);
        });
        loadPage(1, false);
    }

    private TextView followBtn;
    private boolean following = false;

    private void paintFollow(boolean on) {
        following = on;
        if (followBtn == null) return;
        followBtn.setText(on ? "已关注" : "关注");
        followBtn.setTextColor(on ? Ui.MUTED : Ui.GREEN);
        followBtn.setBackground(Ui.shape(on ? Ui.SOFT : 0x1A4F7C4A, Ui.dp(this, 15)));
    }

    private void toggleFollow(int uid) {
        if (followBtn == null) return;
        if (uid == App.myId()) { ToastCompat.show(this, "不能关注自己"); return; }
        try {
            JSONObject b = new JSONObject();
            b.put("to", uid);
            followBtn.setEnabled(false);
            Api.post("/facc_follow", b, (json, error) -> {
                followBtn.setEnabled(true);
                if (error != null || json == null || !Api.ok(json)) {
                    ToastCompat.show(this, Api.error(json, "关注失败"));
                    return;
                }
                boolean on = !following;
                if (json.has("following")) on = json.optBoolean("following", on);
                else if (json.has("isFollowing")) on = json.optBoolean("isFollowing", on);
                paintFollow(on);
                ToastCompat.show(this, on ? "已关注" : "已取消关注");
            });
        } catch (Exception ignored) {}
    }

    private void renderPost() {
        LinearLayout card = Ui.column(this);
        card.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 20)));
        card.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16));
        listBox.addView(card);

        String name = Remarks.get(this, post.optInt("uid", 0), post.optString("name", "用户"));
        LinearLayout head = Ui.row(this);
        card.addView(head);
        FrameLayout av = new FrameLayout(this);
        av.setBackground(Ui.shape(0xFFE7DEFF, Ui.dp(this, 22)));
        TextView letter = Ui.text(this, name.isEmpty() ? "?" : name.substring(0, 1), 17, Ui.GREEN, true);
        letter.setGravity(Gravity.CENTER);
        av.addView(letter, new FrameLayout.LayoutParams(-1, -1));
        String avatarUrl = Api.str(post, "avatar", "");
        if (avatarUrl.isEmpty()) {
            JSONObject author = Api.obj(post, "author");
            if (author != null) avatarUrl = Api.str(author, "avatar", "");
        }
        if (avatarUrl.isEmpty()) avatarUrl = Avatars.of(post.optInt("uid", 0));
        if (!avatarUrl.isEmpty()) {
            android.widget.ImageView portrait = new android.widget.ImageView(this);
            portrait.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
            portrait.setOutlineProvider(new android.view.ViewOutlineProvider() {
                @Override public void getOutline(View v, android.graphics.Outline o) { o.setOval(0, 0, v.getWidth(), v.getHeight()); }
            });
            portrait.setClipToOutline(true);
            av.addView(portrait, new FrameLayout.LayoutParams(-1, -1));
            ImageLoader.load(avatarUrl, portrait);
        }
        head.addView(av, new LinearLayout.LayoutParams(Ui.dp(this, 44), Ui.dp(this, 44)));
        LinearLayout who = Ui.column(this);
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(0, -2, 1f);
        wlp.leftMargin = Ui.dp(this, 10);
        head.addView(who, wlp);
        who.addView(Ui.text(this, name, 16, Ui.INK, true));
        final String stampText = LGTime.string(post.optLong("ts", 0));
        final TextView timeLabel = Ui.text(this, stampText, 11, Ui.MUTED, false);
        who.addView(timeLabel);

        /* 别人发的帖子：名字这一排最右边给一个真关注按钮 */
        final int authorUid = post.optInt("uid", 0);
        if (authorUid > 0 && authorUid != App.myId()) {
            final TextView dmBtn = Ui.pill(this, "私聊", Ui.SOFT, Ui.GREEN);
            dmBtn.setTextSize(12);
            dmBtn.setPadding(Ui.dp(this, 12), 0, Ui.dp(this, 12), 0);
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(-2, Ui.dp(this, 30));
            dlp.rightMargin = Ui.dp(this, 6);
            head.addView(dmBtn, dlp);
            dmBtn.setOnClickListener(v -> ForumChatActivity.open(this, String.valueOf(authorUid), post.optString("name", "")));

            followBtn = Ui.pill(this, "关注", 0x1A4F7C4A, Ui.GREEN);
            followBtn.setTextSize(12);
            followBtn.setPadding(Ui.dp(this, 14), 0, Ui.dp(this, 14), 0);
            LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(-2, Ui.dp(this, 30));
            head.addView(followBtn, flp);
            followBtn.setOnClickListener(v -> toggleFollow(authorUid));
        }
        /* 时间后面挂作者的 IP 归属：/facc_of 带分享码才有 */
        if (authorUid > 0) {
            Api.get("/facc_of?id=" + authorUid + "&sharecode=2AADU6GCOD", (json, error) -> {
                JSONObject acc = json == null ? null : Api.obj(json, "account");
                if (acc == null) return;
                String ip = ipText(acc);
                if (!ip.isEmpty()) timeLabel.setText(stampText + "  " + ip);
                if (followBtn != null) paintFollow(acc.optBoolean("isFollowing", false));
            });
        }

        TextView text = Ui.text(this, post.optString("text", ""), 15, Ui.INK, false);
        text.setLineSpacing(Ui.dp(this, 4), 1f);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-1, -2);
        tlp.topMargin = Ui.dp(this, 12);
        card.addView(text, tlp);

        JSONArray tags = post.optJSONArray("tags");
        if (tags != null && tags.length() > 0) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < tags.length(); i++) sb.append("#").append(tags.optString(i)).append("  ");
            TextView t = Ui.text(this, sb.toString().trim(), 12, Ui.GREEN, true);
            LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-1, -2);
            tp.topMargin = Ui.dp(this, 10);
            card.addView(t, tp);
        }

        final JSONArray imgs = post.optJSONArray("images");
        if (imgs != null && imgs.length() > 0) {
            int shown = Math.min(imgs.length(), 9);
            LinearLayout labels = Ui.row(this);
            LinearLayout.LayoutParams lp0 = new LinearLayout.LayoutParams(-1, -2);
            lp0.topMargin = Ui.dp(this, 12);
            card.addView(labels, lp0);
            for (int i = 0; i < shown; i++) {
                final String raw = imgs.optString(i, "");
                if (raw.isEmpty()) continue;
                ImageView iv = new ImageView(this);
                iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                iv.setBackground(Ui.shape(0xFFE8E4F3, Ui.dp(this, 12)));
                iv.setClipToOutline(true);
                ImageLoader.load(raw, iv);
                LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(0, Ui.dp(this, 110), 1f);
                if (i > 0) ilp.leftMargin = Ui.dp(this, 8);
                labels.addView(iv, ilp);
                iv.setOnClickListener(v -> {
                    Intent it = new Intent(this, PhotoBrowserActivity.class);
                    it.putExtra("url", raw);
                    startActivity(it);
                });
            }
        }

        String videoUrl = "";
        Object vraw = post.opt("video");
        if (vraw instanceof String) videoUrl = (String) vraw;
        else if (vraw instanceof JSONObject) videoUrl = ((JSONObject) vraw).optString("url", "");
        if (videoUrl != null && !videoUrl.isEmpty()) {
            FrameLayout vbox = new FrameLayout(this);
            vbox.setBackground(Ui.shape(0xFF14121C, Ui.dp(this, 14)));
            LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 196));
            vlp.topMargin = Ui.dp(this, 12);
            card.addView(vbox, vlp);
            android.widget.ImageView cover2 = new android.widget.ImageView(this);
            cover2.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
            vbox.addView(cover2, new FrameLayout.LayoutParams(-1, -1));
            String poster2 = post.optString("poster", post.optString("thumb", ""));
            if (poster2.isEmpty() && vraw instanceof JSONObject) {
                JSONObject vo = (JSONObject) vraw;
                poster2 = vo.optString("poster", vo.optString("thumb", vo.optString("cover", "")));
            }
            final String fp2 = poster2.startsWith("http") || poster2.isEmpty() ? poster2
                    : Config.ORIGIN + (poster2.startsWith("/") ? poster2 : "/" + poster2);
            final String fv2 = videoUrl.startsWith("http") ? videoUrl : Config.ORIGIN + (videoUrl.startsWith("/") ? videoUrl : "/" + videoUrl);
            if (!fp2.isEmpty()) {
                new Thread(() -> {
                    try {
                        java.net.HttpURLConnection conn = (java.net.HttpURLConnection) new java.net.URL(fp2).openConnection();
                        conn.setConnectTimeout(10000);
                        conn.setReadTimeout(15000);
                        java.io.InputStream is = conn.getInputStream();
                        android.graphics.Bitmap b = android.graphics.BitmapFactory.decodeStream(is);
                        is.close();
                        conn.disconnect();
                        if (b != null) cover2.post(() -> cover2.setImageBitmap(b));
                    } catch (Throwable ignored) { }
                }).start();
            } else {
                VideoPosters.frameAsync(this, fv2, bmp -> cover2.setImageBitmap(bmp));
            }
            TextView play = Ui.text(this, "▶", 30, Color.WHITE, true);
            play.setGravity(Gravity.CENTER);
            vbox.addView(play, new FrameLayout.LayoutParams(-1, -1));
            final String vurl = videoUrl;
            vbox.setOnClickListener(v -> {
                Intent it = new Intent(this, VideoPlayerActivity.class);
                it.putExtra("url", vurl);
                it.putExtra("title", "论坛视频");
                it.putExtra("sub", name);
                startActivity(it);
            });
        }

        LinearLayout likeRow = Ui.row(this);
        LinearLayout.LayoutParams lrlp = new LinearLayout.LayoutParams(-1, -2);
        lrlp.topMargin = Ui.dp(this, 14);
        card.addView(likeRow, lrlp);
        final TextView likeBtn = MIcon.labeled(this, post.optBoolean("liked", false) ? "heart.fill" : "heart",
                String.valueOf(post.optInt("likeCount", 0)),
                13, post.optBoolean("liked", false) ? 0xFFE24C4C : Ui.MUTED);
        likeBtn.setPadding(Ui.dp(this, 12), Ui.dp(this, 6), Ui.dp(this, 12), Ui.dp(this, 6));
        likeBtn.setBackground(Ui.ripple(Ui.SOFT, Ui.dp(this, 14)));
        likeRow.addView(likeBtn);
        likeBtn.setOnClickListener(v -> {
            likeBtn.setEnabled(false);
            try {
                JSONObject b = new JSONObject();
                b.put("pid", post.optInt("id", 0));
                Api.post("/forum_like", b, (json, error) -> {
                    likeBtn.setEnabled(true);
                    if (error != null || json == null || !Api.ok(json)) {
                        ToastCompat.show(this, Api.error(json, "点赞失败"));
                        return;
                    }
                    boolean liked = json.optBoolean("liked", false);
                    int n = json.optInt("likeCount", post.optInt("likeCount", 0));
                    likeBtn.setText(MIcon.glyph(liked ? "heart.fill" : "heart") + " " + n);
                    likeBtn.setTextColor(liked ? 0xFFE24C4C : Ui.MUTED);
                });
            } catch (Exception e) { likeBtn.setEnabled(true); }
        });

        final boolean mine0 = post.optInt("myCoins", 0) > 0;
        final TextView coinBtn = MIcon.labeled(this, mine0 ? "bitcoinsign.circle.fill" : "bitcoinsign.circle",
                String.valueOf(post.optInt("coinCount", 0)), 13, mine0 ? 0xFFEBA833 : Ui.MUTED);
        coinBtn.setPadding(Ui.dp(this, 12), Ui.dp(this, 6), Ui.dp(this, 12), Ui.dp(this, 6));
        coinBtn.setBackground(Ui.ripple(mine0 ? 0x38EBA833 : 0x1FEBA833, Ui.dp(this, 16)));
        LinearLayout.LayoutParams coinlp = new LinearLayout.LayoutParams(-2, -2);
        coinlp.leftMargin = Ui.dp(this, 8);
        likeRow.addView(coinBtn, coinlp);
        coinBtn.setOnClickListener(v -> askCoin(coinBtn));

        TextView count = Ui.text(this, post.optInt("replyCount", 0) + " 条评论", 12, Ui.MUTED, false);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-1, -2);
        clp.topMargin = Ui.dp(this, 16);
        listBox.addView(count, clp);
    }

    private void askCoin(TextView coinBtn) {
        ForumCoinSheet.show(this, post.optInt("coinCount", 0), post.optInt("myCoins", 0),
                count -> sendCoin(coinBtn, count));
    }

    private void sendCoin(TextView coinBtn, int count) {
        coinBtn.setEnabled(false);
        try {
            JSONObject b = new JSONObject();
            b.put("pid", PostId());
            b.put("count", count);
            Api.post("/forum_coin", b, (json, error) -> {
                coinBtn.setEnabled(true);
                if (error != null || json == null || !Api.ok(json)) {
                    ToastCompat.show(this, Api.error(json, "投币失败"));
                    return;
                }
                int n = json.optInt("coinCount", post.optInt("coinCount", 0));
                int mine = json.optInt("myCoins", post.optInt("myCoins", 0));
                try {
                    post.put("coinCount", n);
                    post.put("myCoins", mine);
                } catch (Exception ignored) { }
                Kawaii.sound(this, "kw_coin");
                coinBtn.setText(MIcon.glyph(mine > 0 ? "bitcoinsign.circle.fill" : "bitcoinsign.circle") + " " + n);
                coinBtn.setTextColor(mine > 0 ? 0xFFEBA833 : Ui.MUTED);
                coinBtn.setBackground(Ui.ripple(mine > 0 ? 0x38EBA833 : 0x1FEBA833, Ui.dp(this, 16)));
                coinBtn.animate().scaleX(1.16f).scaleY(1.16f).setDuration(110).withEndAction(() ->
                        coinBtn.animate().scaleX(1f).scaleY(1f).setDuration(260).start()).start();
            });
        } catch (Exception e) {
            coinBtn.setEnabled(true);
        }
    }

    private int PostId() { return post.optInt("id", 0); }

    private void loadPage(int target, boolean more) {
        if (loading) return;
        loading = true;
        try {
            JSONObject body = new JSONObject();
            body.put("id", PostId());
            body.put("page", target);
            body.put("size", PAGE_SIZE);
            NetRetry.post("/forum_replies", body, (json, error) -> {
                loading = false;
                hideFooter();
                if (json == null) {
                    NetFailDialog.show(this, () -> loadPage(target, more), this::finish);
                    return;
                }
                JSONArray arr = json.optJSONArray("replies");
                if (arr == null) return;
                page = target;
                hasMore = json.optBoolean("hasMore", false);
                if (!more) {
                    clearReplies();
                    JSONArray all = new JSONArray();
                    for (int i = 0; i < arr.length(); i++) all.put(arr.opt(i));
                    ForumCache.putReplies(PostId(), all);
                }
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject r = arr.optJSONObject(i);
                    if (r == null) continue;
                    addReplyRow(r);
                    JSONArray kids = r.optJSONArray("children");
                    if (kids == null) kids = r.optJSONArray("replies");
                    if (kids != null) {
                        for (int k = 0; k < kids.length(); k++) {
                            JSONObject kid = kids.optJSONObject(k);
                            if (kid != null) addReplyRow(kid, true);
                        }
                    }
                }
                if (arr.length() == 0 && !more) showEmptyHint();
                else hideEmptyHint();
            });
        } catch (Exception e) { loading = false; hideFooter(); }
    }

    /** 保留帖子卡片与评论数，清掉旧的评论行 */
    private void clearReplies() {
        int keep = 2;
        while (listBox.getChildCount() > keep) listBox.removeViewAt(listBox.getChildCount() - 1);
        emptyHint = null;
    }

    private void hideFooter() {
        if (footer != null && footer.getParent() != null) listBox.removeView(footer);
    }

    /** 没有评论时，提示排在帖子正文下面，不压正文 */
    private void showEmptyHint() {
        if (emptyHint != null) { emptyHint.setVisibility(View.VISIBLE); return; }
        emptyHint = Ui.text(this, "还没有评论，快来说两句", 13, Ui.MUTED, false);
        emptyHint.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = Ui.dp(this, 26);
        lp.bottomMargin = Ui.dp(this, 26);
        listBox.addView(emptyHint, lp);
    }

    private void hideEmptyHint() {
        if (emptyHint != null) emptyHint.setVisibility(View.GONE);
    }

    /** 归属地：只显示省 / 地区，不带 IP 字样 */
    static String ipText(JSONObject d) {
        if (d == null) return "";
        String[] keys = {"province", "region", "area", "provinceName", "regionName",
                "location", "ipLocation", "ip_area", "ipArea", "city", "addr", "address", "ip"};
        for (String k : keys) {
            String v = d.optString(k, "").trim();
            if (v.isEmpty() || v.equals("null") || v.equals("0") || v.equals("未知")) continue;
            for (String junk : new String[]{"IP属地：", "IP属地:", "IP：", "IP:", "IP "}) {
                if (v.startsWith(junk)) v = v.substring(junk.length()).trim();
            }
            if (v.isEmpty()) continue;
            return v;
        }
        return "";
    }

    private void addReplyRow(JSONObject r) { addReplyRow(r, false); }

    private void addReplyRow(JSONObject r, boolean nested) {
        int postUid = post.optInt("uid", 0);
        boolean owner = postUid > 0 && postUid == App.myId();
        String name = Remarks.get(this, r.optInt("uid", 0), r.optString("name", "用户"));

        LinearLayout row = Ui.row(this);
        row.setGravity(Gravity.TOP);
        row.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
        /* 回复跟主评论连成一块，只靠底色区分，中间不留缝 */
        row.setBackground(Ui.shape(nested ? 0x224F7C4A : Ui.SOFT, Ui.dp(this, 16)));
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(-1, -2);
        if (nested) {
            rowLp.leftMargin = Ui.dp(this, 26);
            rowLp.rightMargin = Ui.dp(this, 4);
            rowLp.topMargin = 0;
        } else {
            rowLp.topMargin = Ui.dp(this, 8);
        }
        listBox.addView(row, rowLp);

        FrameLayout av = new FrameLayout(this);
        av.setBackground(Ui.shape(0xFFE7DEFF, Ui.dp(this, 18)));
        String replyAvatar = Api.str(r, "avatar", "");
        if (replyAvatar.isEmpty()) {
            JSONObject ra = Api.obj(r, "author");
            if (ra != null) replyAvatar = Api.str(ra, "avatar", "");
        }
        if (replyAvatar.isEmpty()) replyAvatar = Avatars.of(r.optInt("uid", 0));
        TextView letter = Ui.text(this, name.isEmpty() ? "?" : name.substring(0, 1), 14, Ui.GREEN, true);
        letter.setGravity(Gravity.CENTER);
        av.addView(letter, new FrameLayout.LayoutParams(-1, -1));
        if (!replyAvatar.isEmpty()) {
            android.widget.ImageView portrait = new android.widget.ImageView(this);
            portrait.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
            portrait.setOutlineProvider(new android.view.ViewOutlineProvider() {
                @Override public void getOutline(View v, android.graphics.Outline o) { o.setOval(0, 0, v.getWidth(), v.getHeight()); }
            });
            portrait.setClipToOutline(true);
            av.addView(portrait, new FrameLayout.LayoutParams(-1, -1));
            ImageLoader.load(replyAvatar, portrait);
        }
        row.addView(av, new LinearLayout.LayoutParams(Ui.dp(this, 36), Ui.dp(this, 36)));

        LinearLayout body = Ui.column(this);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(0, -2, 1f);
        blp.leftMargin = Ui.dp(this, 10);
        row.addView(body, blp);

        LinearLayout nameRow = Ui.row(this);
        body.addView(nameRow);
        if (r.optBoolean("pinned", false)) nameRow.addView(Ui.text(this, "置顶  ", 11, Ui.GREEN, true));
        nameRow.addView(Ui.text(this, name, 13, Ui.GREEN, true));
        if (postUid > 0 && r.optInt("uid", 0) == postUid) {
            TextView up = Ui.text(this, " UP ", 9, Color.WHITE, true);
            up.setBackground(Ui.shape(0xFFF0303D, Ui.dp(this, 3)));
            LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(-2, -2);
            ulp.leftMargin = Ui.dp(this, 5);
            nameRow.addView(up, ulp);
        }

        String toName = r.optString("toName", "");
        String text = toName.isEmpty() ? r.optString("text", "") : ("回复 @" + toName + "：" + r.optString("text", ""));
        TextView bodyText = Ui.text(this, text, 14, Ui.INK, false);
        bodyText.setLineSpacing(Ui.dp(this, 2), 1f);
        /* 长评论先折 4 行，点「展开」再看全文，和 iOS 一致 */
        bodyText.setMaxLines(4);
        bodyText.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-1, -2);
        tp.topMargin = Ui.dp(this, 4);
        body.addView(bodyText, tp);

        final TextView expand = Ui.text(this, "展开", 12.5f, Ui.GREEN_DARK, true);
        expand.setPadding(0, Ui.dp(this, 3), 0, 0);
        expand.setVisibility(View.GONE);
        body.addView(expand);
        bodyText.post(() -> {
            android.text.Layout lay = bodyText.getLayout();
            if (lay == null) return;
            int lastLine = Math.min(lay.getLineCount() - 1, 3);
            if (lastLine >= 0 && lay.getEllipsisCount(lastLine) > 0) {
                expand.setVisibility(View.VISIBLE);
            }
        });
        expand.setOnClickListener(v -> {
            bodyText.setMaxLines(Integer.MAX_VALUE);
            bodyText.setEllipsize(null);
            expand.setVisibility(View.GONE);
        });

        String audioUrl = "";
        Object araw = r.opt("audio");
        if (araw instanceof String) audioUrl = (String) araw;
        else if (araw instanceof JSONObject) audioUrl = ((JSONObject) araw).optString("url", "");
        if (audioUrl != null && !audioUrl.isEmpty()) {
            double dur = 0;
            if (araw instanceof JSONObject) dur = ((JSONObject) araw).optDouble("duration", 0);
            if (dur <= 0) dur = r.optDouble("vdur", 0);
            if (dur <= 0) dur = r.optDouble("audio_duration", 0);
            if (dur <= 0) dur = r.optDouble("duration", 0);
            long secs = (long) Math.ceil(dur);
            if (secs < 1) secs = 1;
            /* 语音条：跟聊天里的样式一致，图标 + 秒数 + 波形 */
            LinearLayout voice = Ui.row(this);
            voice.setGravity(Gravity.CENTER_VERTICAL);
            voice.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 19)));
            voice.setPadding(Ui.dp(this, 11), 0, Ui.dp(this, 12), 0);

            final TextView vIcon = Ui.text(this, MIcon.glyph("play.fill"), 13, Ui.GREEN, false);
            vIcon.setTypeface(MIcon.typeface(this));
            voice.addView(vIcon);

            final TextView vTime = Ui.text(this, secs + "\u2033", 12, Ui.GREEN, true);
            LinearLayout.LayoutParams vtlp = new LinearLayout.LayoutParams(-2, -2);
            vtlp.leftMargin = Ui.dp(this, 6);
            voice.addView(vTime, vtlp);

            final LinearLayout bars = Ui.row(this);
            bars.setGravity(Gravity.BOTTOM);
            final int[] baseH = {10, 16, 20, 13, 18, 11};
            for (int bi = 0; bi < 6; bi++) {
                View bar = new View(this);
                bar.setBackground(Ui.shape(Ui.GREEN, Ui.dp(this, 2)));
                LinearLayout.LayoutParams blp2 = new LinearLayout.LayoutParams(Ui.dp(this, 3), Ui.dp(this, baseH[bi]));
                blp2.leftMargin = Ui.dp(this, 2);
                bars.addView(bar, blp2);
            }
            LinearLayout.LayoutParams barsLp = new LinearLayout.LayoutParams(Ui.dp(this, 28), Ui.dp(this, 22));
            barsLp.leftMargin = Ui.dp(this, 10);
            voice.addView(bars, barsLp);

            int boxW = (int) Math.max(Ui.dp(this, 138), Ui.dp(this, 100) + secs * 3.2f);
            LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(boxW, Ui.dp(this, 38));
            vlp.topMargin = Ui.dp(this, 6);
            body.addView(voice, vlp);

            final String playUrl = audioUrl;
            final long totalSecs = secs;
            voice.setOnClickListener(v -> playVoice(playUrl, voice, vIcon, vTime, bars, baseH, totalSecs));
        }

        LinearLayout foot = Ui.row(this);
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(-1, -2);
        flp.topMargin = Ui.dp(this, 6);
        body.addView(foot, flp);
        String timeLine = LGTime.string(r.optLong("ts", 0));
        String repIP = ipText(r);
        if (!repIP.isEmpty()) timeLine = timeLine + "  " + repIP;
        foot.addView(Ui.text(this, timeLine, 10, Ui.MUTED, false));

        /* 评论点赞：服务端 /forum_like 带 rid 就是给这条评论点的 */
        final TextView like = MIcon.labeled(this, r.optBoolean("liked", false) ? "heart.fill" : "heart",
                String.valueOf(r.optInt("likeCount", 0)), 10.5f,
                r.optBoolean("liked", false) ? 0xFFE24C4C : Ui.MUTED);
        like.setPadding(Ui.dp(this, 10), 0, Ui.dp(this, 10), 0);
        foot.addView(like);
        like.setOnClickListener(v -> toggleReplyLike(r, like));
        TextView reply = Ui.text(this, "  回复", 11, Ui.MUTED, false);
        foot.addView(reply);
        reply.setOnClickListener(v -> {
            input.setHint("回复 @" + name + "…");
            input.requestFocus();
            input.setTag(r.optInt("id", 0));
        });
        if (owner) {
            TextView pin = Ui.text(this, r.optBoolean("pinned", false) ? "  取消置顶" : "  置顶", 11, Ui.GREEN, true);
            foot.addView(pin);
            pin.setOnClickListener(v -> pinReply(r.optInt("id", 0), !r.optBoolean("pinned", false)));
        }
        boolean mineReply = r.optBoolean("is_mine", false)
                || (r.optInt("uid", 0) > 0 && r.optInt("uid", 0) == App.myId());
        if (mineReply) {
            TextView del = Ui.text(this, "  删除", 11, Ui.DANGER, true);
            foot.addView(del);
            del.setOnClickListener(v -> confirmDeleteReply(r.optInt("id", 0)));
        }
    }

    private void toggleReplyLike(JSONObject r, TextView like) {
        final int rid = r.optInt("id", 0);
        if (rid <= 0 || App.guest) return;
        like.setEnabled(false);
        try {
            JSONObject b = new JSONObject();
            b.put("pid", post.optInt("id", 0));
            b.put("rid", rid);
            Api.post("/forum_reply_like", b, (json, error) -> {
                like.setEnabled(true);
                if (error != null || json == null || !Api.ok(json)) {
                    /* 服务端没这个接口就退回 /forum_like（带 rid 表示点评论） */
                    try {
                        JSONObject fb = new JSONObject();
                        fb.put("pid", post.optInt("id", 0));
                        fb.put("rid", rid);
                        Api.post("/forum_like", fb, (j2, e2) -> {});
                    } catch (Exception ignore) {}
                    return;
                }
                boolean liked = json.optBoolean("liked", false);
                int n = json.optInt("likeCount", 0);
                like.setText(MIcon.glyph(liked ? "heart.fill" : "heart") + " " + n);
                like.setTextColor(liked ? 0xFFE24C4C : Ui.MUTED);
            });
        } catch (Exception e) { like.setEnabled(true); }
    }

    private void confirmDeleteReply(int rid) {
        if (rid <= 0) return;
        new AlertDialog.Builder(this)
                .setTitle("删除这条评论？")
                .setMessage("删除后其他人也看不到，不能恢复。")
                .setNegativeButton("取消", null)
                .setPositiveButton("删除", (d, w) -> {
                    try {
                        JSONObject body = new JSONObject();
                        body.put("pid", post.optInt("id", 0));
                        body.put("rid", rid);
                        body.put("id", rid);
                        Api.post("/forum_del_reply", body, (json, error) -> {
                            if (error != null || !Api.ok(json)) { ToastCompat.show(this, "服务器暂不支持删除评论"); return; }
                            listBox.removeAllViews();
                            renderPost();
                            loadPage(1, false);
                            ToastCompat.show(this, "已删除");
                        });
                    } catch (Exception ignored) {}
                })
                .show();
    }

    private void pinReply(int rid, boolean pin) {
        try {
            JSONObject body = new JSONObject();
            body.put("pid", post.optInt("id", 0));
            body.put("rid", pin ? rid : 0);
            Api.post("/forum_pin_reply", body, (json, error) -> {
                if (error != null || !Api.ok(json)) { ToastCompat.show(this, "置顶失败"); return; }
                listBox.removeAllViews();
                renderPost();
                loadPage(1, false);
                ToastCompat.show(this, pin ? "已置顶" : "已取消置顶");
            });
        } catch (Exception ignored) {}
    }

    private android.media.MediaRecorder recorder;
    private FrameLayout rootView;
    private LinearLayout voiceHud;
    private TextView voiceSec;
    private final android.os.Handler voiceHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private Runnable voiceTick;
    private java.io.File voiceFile;
    private long voiceStart;

    private void startVoice() {
        try {
            if (recorder != null) return;
            voiceFile = new java.io.File(getCacheDir(), "forum_" + System.currentTimeMillis() + ".m4a");
            recorder = new android.media.MediaRecorder();
            recorder.setAudioSource(android.media.MediaRecorder.AudioSource.MIC);
            recorder.setOutputFormat(android.media.MediaRecorder.OutputFormat.MPEG_4);
            recorder.setAudioEncoder(android.media.MediaRecorder.AudioEncoder.AAC);
            recorder.setAudioSamplingRate(22050);
            recorder.setAudioEncodingBitRate(64000);
            recorder.setOutputFile(voiceFile.getAbsolutePath());
            recorder.prepare();
            recorder.start();
            voiceStart = System.currentTimeMillis();
            showVoiceHud();
        } catch (Exception e) {
            releaseRecorder();
            ToastCompat.show(this, "麦克风不可用");
        }
    }

    private void showVoiceHud() {
        hideVoiceHud();
        if (rootView == null) return;
        LinearLayout hud = Ui.column(this);
        hud.setGravity(Gravity.CENTER_HORIZONTAL);
        hud.setBackground(Ui.shape(0xD1000000, Ui.dp(this, 20)));
        hud.setPadding(Ui.dp(this, 20), Ui.dp(this, 12), Ui.dp(this, 20), Ui.dp(this, 12));

        voiceSec = Ui.text(this, "0.0\u2033", 17, Color.WHITE, true);
        voiceSec.setGravity(Gravity.CENTER);
        hud.addView(voiceSec, new LinearLayout.LayoutParams(-1, Ui.dp(this, 26)));

        final android.widget.FrameLayout bars = new android.widget.FrameLayout(this);
        hud.addView(bars, new LinearLayout.LayoutParams(Ui.dp(this, 150), Ui.dp(this, 40)));
        final java.util.List<View> barList = new java.util.ArrayList<>();
        for (int i = 0; i < 9; i++) {
            View bar = new View(this);
            bar.setBackground(Ui.shape(0xFFFFFFFF, Ui.dp(this, 2)));
            android.widget.FrameLayout.LayoutParams lp =
                    new android.widget.FrameLayout.LayoutParams(Ui.dp(this, 4), Ui.dp(this, 10));
            lp.leftMargin = Ui.dp(this, i * 16 + 2);
            lp.topMargin = Ui.dp(this, 15);
            bars.addView(bar, lp);
            barList.add(bar);
        }

        TextView tip = Ui.text(this, "松开 发送", 11, 0x99FFFFFF, false);
        tip.setGravity(Gravity.CENTER);
        hud.addView(tip, new LinearLayout.LayoutParams(-1, Ui.dp(this, 18)));

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        lp.bottomMargin = Ui.dp(this, 150);
        rootView.addView(hud, lp);
        voiceHud = hud;

        voiceTick = new Runnable() {
            @Override public void run() {
                if (voiceHud == null) return;
                double sec = (System.currentTimeMillis() - voiceStart) / 1000.0;
                if (voiceSec != null) {
                    voiceSec.setText(String.format(Locale.US, "%.1f\u2033", sec));
                }
                for (int i = 0; i < barList.size(); i++) {
                    View bar = barList.get(i);
                    double k = 0.35 + 0.65 * Math.abs(Math.sin(sec * 6.0 + i * 0.7));
                    int hh = Ui.dp(ForumDetailActivity.this, (float) (6 + k * 26));
                    android.widget.FrameLayout.LayoutParams blp =
                            (android.widget.FrameLayout.LayoutParams) bar.getLayoutParams();
                    blp.height = hh;
                    blp.topMargin = (Ui.dp(ForumDetailActivity.this, 40) - hh) / 2;
                    bar.setLayoutParams(blp);
                }
                voiceHandler.postDelayed(this, 80);
            }
        };
        voiceHandler.post(voiceTick);
    }

    private void hideVoiceHud() {
        if (voiceTick != null) { voiceHandler.removeCallbacks(voiceTick); voiceTick = null; }
        if (voiceHud != null && rootView != null) { rootView.removeView(voiceHud); }
        voiceHud = null;
    }

    private void releaseRecorder() {
        if (recorder != null) {
            try { recorder.stop(); } catch (Exception ignored) {}
            try { recorder.release(); } catch (Exception ignored) {}
            recorder = null;
        }
    }

    private void finishVoice() {
        hideVoiceHud();
        if (recorder == null) return;
        double seconds = (System.currentTimeMillis() - voiceStart) / 1000.0;
        releaseRecorder();
        if (voiceFile == null || !voiceFile.exists()) return;
        if (seconds < 0.6) { ToastCompat.show(this, "说话时间太短"); return; }
        if (seconds > 60) seconds = 60;
        java.io.File f = voiceFile;
        final double voiceSeconds = seconds;
        ToastCompat.show(this, "语音上传中…");
        Api.upload(f, (json, error) -> {
            if (error != null || json == null) { ToastCompat.show(this, "语音上传失败"); return; }
            String url = json.optString("url", "");
            if (url.isEmpty()) { ToastCompat.show(this, "语音上传失败"); return; }
            try {
                JSONObject body = new JSONObject();
                body.put("pid", post.optInt("id", 0));
                body.put("text", input.getText().toString().trim());
                JSONObject audio = new JSONObject();
                audio.put("url", url);
                audio.put("duration", Math.max(1.0, Math.ceil(voiceSeconds)));
                body.put("audio", audio);
                Api.post("/forum_reply", body, (res, err) -> {
                    if (err != null || res == null || !Api.ok(res)) {
                        String msg = Api.error(res, "语音评论失败");
                        if (ForumAccountActivity.needsAccountError(err != null ? err : msg)) {
                            ForumAccountActivity.promptCreate(this, "评论");
                            return;
                        }
                        ToastCompat.show(this, msg);
                        return;
                    }
                    JSONObject fresh = res.optJSONObject("reply");
                    hideEmptyHint();
                    if (fresh != null) addReplyRow(fresh);
                });
            } catch (Exception ignored) {}
        });
    }

    private android.media.MediaPlayer voicePlayer;

    private final android.os.Handler voiceUiHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private Runnable voiceUiTick;
    private View voiceBoxNow;
    private TextView voiceTimeNow;
    private LinearLayout voiceBarsNow;
    private int[] voiceBaseNow;
    private long voiceTotalNow;

    private void stopVoiceUi() {
        if (voiceUiTick != null) { voiceUiHandler.removeCallbacks(voiceUiTick); voiceUiTick = null; }
        if (voiceTimeNow != null) {
            voiceTimeNow.setText(voiceTotalNow > 0 ? String.format(Locale.US, "%d\u2033", voiceTotalNow) : "语音");
        }
        if (voiceBoxNow != null) { voiceBoxNow.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 19))); }
        if (voiceBarsNow != null && voiceBaseNow != null) {
            for (int i = 0; i < voiceBarsNow.getChildCount(); i++) {
                View bar = voiceBarsNow.getChildAt(i);
                LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) bar.getLayoutParams();
                lp.height = Ui.dp(this, voiceBaseNow[i % 6]);
                bar.setLayoutParams(lp);
            }
        }
        voiceBoxNow = null; voiceTimeNow = null; voiceBarsNow = null; voiceBaseNow = null;
    }

    private void playVoice(final String url, final View box, final TextView icon,
                           final TextView time, final LinearLayout bars, final int[] baseH, final long totalSecs) {
        /* 正在播这一条，再点就停 */
        if (voiceBoxNow == box && voicePlayer != null && voicePlayer.isPlaying()) {
            try { voicePlayer.stop(); } catch (Exception ignored) {}
            if (voicePlayer != null) { voicePlayer.release(); voicePlayer = null; }
            stopVoiceUi();
            icon.setText(MIcon.glyph("play.fill"));
            return;
        }
        stopVoiceUi();
        voiceBoxNow = box; voiceTimeNow = time; voiceBarsNow = bars; voiceBaseNow = baseH; voiceTotalNow = totalSecs;
        icon.setText(MIcon.glyph("pause.fill"));
        time.setText("加载中");
        try {
            if (voicePlayer != null) { voicePlayer.release(); voicePlayer = null; }
            android.media.MediaPlayer mp = new android.media.MediaPlayer();
            voicePlayer = mp;
            mp.setAudioAttributes(new android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build());
            mp.setDataSource(this, android.net.Uri.parse(Api.withShare(Config.mediaUrl(url))), VideoCache.headers());
            mp.setOnPreparedListener(p -> {
                p.start();
                icon.setText(MIcon.glyph("pause.fill"));
                final android.media.MediaPlayer player = p;
                voiceUiTick = new Runnable() {
                    @Override public void run() {
                        if (voicePlayer != player) { return; }
                        try {
                            if (!player.isPlaying()) { return; }
                            int cur = player.getCurrentPosition() / 1000;
                            int dur = player.getDuration() / 1000;
                            if (voiceTimeNow != null) voiceTimeNow.setText(cur + "/" + dur + "\u2033");
                            if (voiceBarsNow != null) {
                                for (int i = 0; i < voiceBarsNow.getChildCount(); i++) {
                                    View bar = voiceBarsNow.getChildAt(i);
                                    LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) bar.getLayoutParams();
                                    float k = 0.5f + 0.5f * Math.abs((float) Math.sin(cur * 1.6f + i * 0.75f));
                                    lp.height = (int) Math.max(Ui.dp(ForumDetailActivity.this, 4), voiceBaseNow[i % 6] * k * Ui.dp(ForumDetailActivity.this, 1));
                                    bar.setLayoutParams(lp);
                                }
                            }
                            voiceUiHandler.postDelayed(this, 150);
                        } catch (Exception ignored) {}
                    }
                };
                voiceUiHandler.post(voiceUiTick);
            });
            mp.setOnCompletionListener(p -> {
                p.release();
                if (voicePlayer == p) { voicePlayer = null; }
                stopVoiceUi();
                icon.setText(MIcon.glyph("play.fill"));
            });
            mp.setOnErrorListener((p, what, extra) -> {
                ToastCompat.show(this, "语音播放失败");
                p.release();
                if (voicePlayer == p) voicePlayer = null;
                return true;
            });
            mp.prepareAsync();
        } catch (Exception e) { ToastCompat.show(this, "语音播放失败"); }
    }

    @Override
    protected void onDestroy() {
        if (voicePlayer != null) { voicePlayer.release(); voicePlayer = null; }
        super.onDestroy();
    }

    private String forumDraftKey() { return "forum_comment_" + post.optInt("id", 0); }

    private void draftClear() {
        getSharedPreferences("ovo_drafts", MODE_PRIVATE).edit().remove(forumDraftKey()).apply();
    }

    private void submit(boolean reply, int rid) {
        String text = input.getText().toString().trim();
        if (text.isEmpty()) return;
        try {
            JSONObject body = new JSONObject();
            body.put("pid", post.optInt("id", 0));
            body.put("text", text);
            if (rid > 0) body.put("parent", rid);
            input.setText("");
            draftClear();
            Api.post("/forum_reply", body, (json, error) -> {
                if (error != null) { ToastCompat.show(this, error); return; }
                if (!Api.ok(json)) {
                    String msg = Api.error(json, "发送失败");
                    if (ForumAccountActivity.needsAccountError(msg)) {
                        ForumAccountActivity.promptCreate(this, "评论");
                        return;
                    }
                    ToastCompat.show(this, msg);
                    return;
                }
                JSONObject fresh = json.optJSONObject("reply");
                hideEmptyHint();
                if (fresh != null) addReplyRow(fresh);
            });
        } catch (Exception ignored) {}
    }
}