package com.ovo.chats;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaPlayer;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.VideoView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** 视频流：整屏一页，上下滑动切换 */
public class FeedPage extends FrameLayout {

    private final Handler main = new Handler(Looper.getMainLooper());
    private final List<JSONObject> moments = new ArrayList<>();
    private LinearLayout pagesBox;
    private ScrollView scroller;
    private int current = 0;
    private boolean visible = true;
    private boolean firstLoaded = false;
    private Runnable onFirstLoad;

    public FeedPage(Context c) {
        super(c);
        setBackgroundColor(Color.BLACK);

        scroller = new ScrollView(c);
        scroller.setVerticalScrollBarEnabled(false);
        scroller.setOverScrollMode(OVER_SCROLL_NEVER);
        addView(scroller, new LayoutParams(-1, -1));

        pagesBox = new LinearLayout(c);
        pagesBox.setOrientation(LinearLayout.VERTICAL);
        scroller.addView(pagesBox, new ScrollView.LayoutParams(-1, -2));

        scroller.setOnTouchListener((v, e) -> {
            if (e.getAction() == MotionEvent.ACTION_UP || e.getAction() == MotionEvent.ACTION_CANCEL) {
                snap();
            }
            return false;
        });

        header();
        loadFeed();
    }

    private void header() {
        TextView brand = Ui.text(getContext(), "ovo", 22, Color.WHITE, true);
        brand.setShadowLayer(Ui.dp(getContext(), 6), 0, 2, 0x99000000);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-2, -2);
        lp.leftMargin = Ui.dp(getContext(), 20);
        lp.topMargin = Ui.dp(getContext(), 44);
        addView(brand, lp);

        TextView publish = MIcon.make(getContext(), "plus", 24, Color.WHITE);
        publish.setGravity(Gravity.CENTER);
        publish.setBackground(Ui.ripple(0x33FFFFFF, Ui.dp(getContext(), 20)));
        FrameLayout.LayoutParams plp = new FrameLayout.LayoutParams(Ui.dp(getContext(), 40), Ui.dp(getContext(), 40));
        plp.gravity = Gravity.TOP | Gravity.END;
        plp.rightMargin = Ui.dp(getContext(), 16);
        plp.topMargin = Ui.dp(getContext(), 38);
        addView(publish, plp);
        publish.setOnClickListener(v -> {
            if (getContext() instanceof android.app.Activity) {
                ((android.app.Activity) getContext()).startActivity(
                        new android.content.Intent(getContext(), PostActivity.class));
            }
        });
    }

    /** 视频流第一次真正拿到数据（或空列表）后回调，用于收起启动加载页 */
    public void setOnFirstLoad(Runnable action) {
        onFirstLoad = action;
        if (firstLoaded && action != null) post(action);
    }

    private void loadFeed() {
        Api.get("/moments", (json, error) -> {
            moments.clear();
            if (json != null) {
                JSONArray arr = json.optJSONArray("moments");
                if (arr != null) for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.optJSONObject(i);
                    if (o != null) moments.add(o);
                }
            }
            build();
            if (!firstLoaded) {
                firstLoaded = true;
                if (onFirstLoad != null) post(onFirstLoad);
            }
        });
    }

    private int pageHeight() {
        return getHeight() > 0 ? getHeight() : getResources().getDisplayMetrics().heightPixels;
    }

    private void build() {
        pagesBox.removeAllViews();
        if (moments.isEmpty()) {
            View empty = emptyView("还没有视频，去发布第一条");
            pagesBox.addView(empty, new LinearLayout.LayoutParams(-1, pageHeight()));
            return;
        }
        for (int i = 0; i < moments.size(); i++) {
            View page = new FeedItemView(getContext(), moments.get(i));
            pagesBox.addView(page, new LinearLayout.LayoutParams(-1, pageHeight()));
        }
    }

    private View emptyView(String text) {
        LinearLayout box = Ui.column(getContext());
        box.setGravity(Gravity.CENTER);
        box.setBackgroundColor(Color.BLACK);
        box.addView(Ui.text(getContext(), text, 14, 0xFFAAAAAA, false));
        return box;
    }

    private void snap() {
        int h = pageHeight();
        if (h <= 0) return;
        int y = scroller.getScrollY();
        int index = Math.round(y / (float) h);
        index = Math.max(0, Math.min(pagesBox.getChildCount() - 1, index));
        scroller.smoothScrollTo(0, index * h);
        if (index != current) {
            current = index;
            updateActive();
        }
    }

    private void updateActive() {
        for (int i = 0; i < pagesBox.getChildCount(); i++) {
            View child = pagesBox.getChildAt(i);
            if (child instanceof FeedItemView) {
                ((FeedItemView) child).setActive(visible && i == current);
            }
        }
        /* 预加载后面两条视频，滑动时不用现下 */
        if (visible) {
            for (int i = current + 1; i <= current + 2 && i < pagesBox.getChildCount(); i++) {
                View child = pagesBox.getChildAt(i);
                if (child instanceof FeedItemView) {
                    FeedItemView v = (FeedItemView) child;
                    if (!v.url.isEmpty() && v.url.startsWith("http")) {
                        VideoCache.ensure(getContext(), v.url, (file, err) -> { });
                    }
                }
            }
        }
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        for (int i = 0; i < pagesBox.getChildCount(); i++) {
            View child = pagesBox.getChildAt(i);
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) child.getLayoutParams();
            if (lp != null && lp.height != h) { lp.height = h; child.setLayoutParams(lp); }
        }
    }

    public void onShow() {
        visible = true;
        post(this::updateActive);
    }

    public void onHide() {
        visible = false;
        updateActive();
    }

    /* ---------------- 单个视频页 ---------------- */
    static class FeedItemView extends FrameLayout {
        private VideoView video;
        private final ImageView cover;
        private boolean active;
        private boolean prepared;
        private final String url;
        private final View playBadge;
        private boolean cacheAttempted = false;
        private android.media.MediaPlayer player;
        private TextView soundBadge;
        private android.widget.ProgressBar spinner;

        /* 全局声音状态：任何一个视频开了声音，后面的都开；一个静音，全部静音 */
        static final java.util.List<FeedItemView> LIVE = new java.util.ArrayList<>();

        static void applySoundAll(Context c) {
            boolean on = soundOn(c);
            for (FeedItemView v : new java.util.ArrayList<>(LIVE)) {
                if (v.player != null) v.player.setVolume(on ? 1f : 0f, on ? 1f : 0f);
                if (v.soundBadge != null) v.soundBadge.setText(on ? "🔊 声音开" : "🔇 点击开声音");
            }
        }

        static boolean soundOn(Context c) {
            return c.getSharedPreferences("ovo_feed", Context.MODE_PRIVATE).getBoolean("sound", false);
        }
        static void setSoundOn(Context c, boolean on) {
            c.getSharedPreferences("ovo_feed", Context.MODE_PRIVATE).edit().putBoolean("sound", on).apply();
        }

        FeedItemView(Context c, JSONObject m) {
            super(c);
            setBackgroundColor(Color.BLACK);

            JSONObject videoObj = m.optJSONObject("video");
            String raw = videoObj != null ? videoObj.optString("url", "") : "";
            if (raw.isEmpty()) raw = m.optString("video_url", m.optString("video", ""));
            url = Config.mediaUrl(raw);
            String thumb = videoObj != null ? videoObj.optString("thumb", "") : "";
            if (thumb.isEmpty()) thumb = m.optString("image", "");

            cover = new ImageView(c);
            cover.setScaleType(ImageView.ScaleType.CENTER_CROP);
            addView(cover, new LayoutParams(-1, -1));
            if (!thumb.isEmpty()) ImageLoader.load(thumb, cover);

            GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.BOTTOM_TOP,
                    new int[]{0xE6000000, 0x80000000, 0x00000000, 0x33000000});
            View shade = new View(c);
            shade.setBackground(g);
            addView(shade, new LayoutParams(-1, -1));

            TextView play = MIcon.make(c, "play.fill", 48, 0xCCFFFFFF);
            play.setGravity(Gravity.CENTER);
            playBadge = play;
            LayoutParams plp = new LayoutParams(-2, -2);
            plp.gravity = Gravity.CENTER;
            addView(play, plp);

            buildInfo(c, m);
            buildRail(c, m);
            buildDanmaku(c, m);

            soundBadge = Ui.text(c, soundOn(c) ? "🔊 声音开" : "🔇 点击开声音", 11, Color.WHITE, true);
            soundBadge.setGravity(Gravity.CENTER);
            soundBadge.setBackground(Ui.shape(0x66000000, Ui.dp(c, 14)));
            soundBadge.setPadding(Ui.dp(c, 10), Ui.dp(c, 5), Ui.dp(c, 10), Ui.dp(c, 5));
            LayoutParams sbLp = new LayoutParams(-2, -2);
            sbLp.leftMargin = Ui.dp(c, 18);
            sbLp.bottomMargin = Ui.dp(c, 112);
            sbLp.gravity = Gravity.BOTTOM | Gravity.START;
            addView(soundBadge, sbLp);
            LIVE.add(this);
            soundBadge.setOnClickListener(v -> {
                boolean next = !soundOn(c);
                setSoundOn(c, next);
                applySoundAll(c);
                ToastCompat.show(c, next ? "已开启声音" : "已静音");
            });

            setOnClickListener(v -> {
                if (video != null && video.isPlaying()) { video.pause(); playBadge.setVisibility(VISIBLE); }
                else if (video != null) { video.start(); playBadge.setVisibility(GONE); }
            });
        }

        private void buildDanmaku(Context c, JSONObject m) {
            final int mid = m.optInt("id", 0);
            TextView btn = Ui.text(c, "发弹幕", 12, Color.WHITE, true);
            btn.setGravity(Gravity.CENTER);
            btn.setBackground(Ui.shape(0x4D000000, Ui.dp(c, 14)));
            LayoutParams lp = new LayoutParams(Ui.dp(c, 70), Ui.dp(c, 28));
            lp.leftMargin = Ui.dp(c, 18);
            lp.bottomMargin = Ui.dp(c, 74);
            lp.gravity = Gravity.BOTTOM;
            addView(btn, lp);
            btn.setOnClickListener(v -> {
                final android.widget.EditText input = new android.widget.EditText(c);
                input.setHint("发一条弹幕…");
                new android.app.AlertDialog.Builder(c)
                        .setTitle("弹幕")
                        .setView(input)
                        .setNegativeButton("取消", null)
                        .setPositiveButton("发送", (d, w) -> {
                            String text = input.getText().toString().trim();
                            if (text.isEmpty()) return;
                            try {
                                JSONObject body = new JSONObject();
                                body.put("mid", mid);
                                body.put("text", text);
                                body.put("at", 1.0);
                                body.put("color", "#ffffff");
                                body.put("cid", java.util.UUID.randomUUID().toString());
                                Api.post("/danmaku_send", body, (json, error) -> {
                                    ToastCompat.show(c, error == null && Api.ok(json) ? "弹幕已发送" : "弹幕发送失败");
                                });
                            } catch (Exception ignored) {}
                        }).show();
            });
        }

        private void buildInfo(Context c, JSONObject m) {
            LinearLayout info = Ui.column(c);
            LayoutParams lp = new LayoutParams(-1, -2);
            lp.gravity = Gravity.BOTTOM;
            lp.leftMargin = Ui.dp(c, 18);
            lp.rightMargin = Ui.dp(c, 88);
            lp.bottomMargin = Ui.dp(c, 104);
            addView(info, lp);

            JSONObject author = m.optJSONObject("author");
            String name = author != null ? author.optString("name", "") : m.optString("user_name", "");
            name = Remarks.get(c, author != null ? author.optInt("id", 0) : m.optInt("uid", 0), name);
            info.addView(shadow(Ui.text(c, "@" + (name.isEmpty() ? "用户" : name), 16, Color.WHITE, true)));
            String content = m.optString("content", "");
            if (!content.isEmpty()) {
                TextView cap = Ui.text(c, content, 14, 0xF2FFFFFF, false);
                cap.setLineSpacing(Ui.dp(c, 2), 1f);
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-1, -2);
                clp.topMargin = Ui.dp(c, 6);
                info.addView(cap, clp);
            }
            JSONArray tags = m.optJSONArray("tags");
            if (tags != null && tags.length() > 0) {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < tags.length(); i++) sb.append("#").append(tags.optString(i)).append("  ");
                TextView t = Ui.text(c, sb.toString().trim(), 12, 0xFFD9CCFF, true);
                LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-1, -2);
                tlp.topMargin = Ui.dp(c, 8);
                info.addView(t, tlp);
            }
        }

        private TextView shadow(TextView t) {
            t.setShadowLayer(Ui.dp(getContext(), 6), 0, 1, 0xB3000000);
            return t;
        }

        private void buildRail(Context c, JSONObject m) {
            LinearLayout rail = Ui.column(c);
            rail.setGravity(Gravity.CENTER_HORIZONTAL);
            LayoutParams lp = new LayoutParams(Ui.dp(c, 60), -2);
            lp.gravity = Gravity.BOTTOM | Gravity.END;
            lp.rightMargin = Ui.dp(c, 14);
            lp.bottomMargin = Ui.dp(c, 112);
            addView(rail, lp);

            JSONObject author = m.optJSONObject("author");
            String name = author != null ? author.optString("name", "") : "用户";
            name = Remarks.get(c, author != null ? author.optInt("id", 0) : 0, name.isEmpty() ? "用户" : name);
            String av = author != null ? author.optString("avatar", "") : "";
            ImageView avatar = new ImageView(c);
            avatar.setBackground(Ui.shape(0xFF7A5CE0, Ui.dp(c, 24)));
            Ui.circle(avatar);
            if (!av.isEmpty()) ImageLoader.load(av, avatar);
            LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(Ui.dp(c, 48), Ui.dp(c, 48));
            alp.bottomMargin = Ui.dp(c, 14);
            final int authorId = author != null ? author.optInt("id", 0) : 0;
            avatar.setOnClickListener(v -> {
                if (authorId > 0 && c instanceof android.app.Activity) {
                    ((android.app.Activity) c).startActivity(new android.content.Intent(c, ProfileActivity.class)
                            .putExtra("uid", authorId));
                }
            });
            rail.addView(avatar, alp);

            JSONArray likes = m.optJSONArray("likes");
            int likeCount = likes != null ? likes.length() : m.optInt("like_count", 0);
            JSONArray comments = m.optJSONArray("comments");
            int commentCount = comments != null ? comments.length() : m.optInt("comment_count", 0);

            final TextView likeCountView = new TextView(c);
            rail.addView(action(c, "heart", likeCount, () -> like(m)));
            rail.addView(action(c, "comment", commentCount, () -> {
                if (c instanceof android.app.Activity) {
                    ((android.app.Activity) c).startActivity(new android.content.Intent(c, CommentsActivity.class)
                            .putExtra("moment", m.toString()));
                }
            }));
        }

        private void like(JSONObject m) {
            try {
                JSONObject body = new JSONObject();
                body.put("moment_id", m.optInt("id", 0));
                Api.post("/like", body, (json, error) -> {
                    if (error != null || !Api.ok(json)) { ToastCompat.show(getContext(), "点赞失败"); return; }
                    ToastCompat.show(getContext(), json.optBoolean("liked", false) ? "已点赞" : "已取消");
                });
            } catch (Exception ignored) {}
        }

        private View action(Context c, String glyph, int count, Runnable tap) {
            LinearLayout box = Ui.column(c);
            box.setGravity(Gravity.CENTER_HORIZONTAL);
            TextView icon = MIcon.make(c, glyph, 24, Color.WHITE);
            icon.setShadowLayer(Ui.dp(c, 5), 0, 1, 0x99000000);
            box.addView(icon);
            if (count >= 0) {
                TextView n = Ui.text(c, String.valueOf(count), 11, Color.WHITE, true);
                n.setGravity(Gravity.CENTER);
                n.setShadowLayer(Ui.dp(c, 4), 0, 1, 0x99000000);
                box.addView(n);
            }
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.bottomMargin = Ui.dp(c, 14);
            box.setLayoutParams(lp);
            box.setOnClickListener(v -> tap.run());
            return box;
        }

        public void setActive(boolean on) {
            active = on;
            if (on && !prepared && !url.isEmpty()) {
                prepared = true;
                video = new VideoView(getContext());
                addView(video, 1, new LayoutParams(-1, -1));
                /* 视频没准备好前显示圆形加载圈，别让用户对着黑屏 */
                spinner = new android.widget.ProgressBar(getContext());
                spinner.setIndeterminate(true);
                addView(spinner, new LayoutParams(Ui.dp(getContext(), 38), Ui.dp(getContext(), 38), Gravity.CENTER));
                video.setOnPreparedListener(mp -> {
                    if (spinner != null) spinner.setVisibility(GONE);
                    player = mp;
                    mp.setLooping(true);
                    float v = soundOn(getContext()) ? 1f : 0f;
                    if (soundBadge != null) soundBadge.setText(v > 0 ? "🔊 声音开" : "🔇 点击开声音");
                    mp.setVolume(v, v);
                    if (active) { video.start(); playBadge.setVisibility(GONE); }
                });
                playBadge.setVisibility(VISIBLE);
                VideoCache.play(video, url, () -> {
                    if (spinner != null) spinner.setVisibility(GONE);
                    playBadge.setVisibility(VISIBLE);
                    ToastCompat.show(getContext(), "视频播放失败，链接可能已失效");
                });
            }
            if (video != null) {
                if (on) { video.start(); playBadge.setVisibility(GONE); }
                else { video.pause(); }
            }
        }
    }
}