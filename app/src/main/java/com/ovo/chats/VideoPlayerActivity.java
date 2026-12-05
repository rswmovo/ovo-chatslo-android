package com.ovo.chats;

import android.app.Activity;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.MediaController;
import android.widget.TextView;
import android.widget.VideoView;
import org.json.JSONArray;
import org.json.JSONObject;

public class VideoPlayerActivity extends Activity {
    private VideoView video;
    private FrameLayout videoFrame;
    private LinearLayout toolbar, meta;
    private TextView fullBtn, titleView, subView;
    private String videoUrl, title, sub;
    private boolean landscapeVideo = false;
    private boolean fullscreen = false;
    private int vw = 0, vh = 0;
    private MediaController controller;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        videoUrl = getIntent().getStringExtra("url");
        title = getIntent().getStringExtra("title");
        sub = getIntent().getStringExtra("sub");
        if (videoUrl == null) videoUrl = "android.resource://" + getPackageName() + "/" + R.raw.demo_video;
        if (title == null) title = "视频";
        if (sub == null) sub = "OVO 视频号";
        Window w = getWindow();
        w.setStatusBarColor(Color.BLACK); w.setNavigationBarColor(Color.BLACK);
        w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        root.setOnApplyWindowInsetsListener((v, insets) -> { v.setPadding(0, 0, 0, 0); return insets; });

        LinearLayout page = Ui.column(this);
        page.setBackgroundColor(Color.BLACK);
        page.setPadding(Ui.dp(this, 0), 0, Ui.dp(this, 0), 0);
        root.addView(page, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        toolbar = Ui.row(this);
        toolbar.setPadding(Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 4));
        FrameLayout back = icon(LineIcon.BACK, Color.WHITE, v -> onBackPressed());
        toolbar.addView(back, Ui.lp(Ui.dp(this, 40), Ui.dp(this, 40)));
        titleView = Ui.text(this, title, 16, Color.WHITE, true);
        titleView.setSingleLine(true);
        titleView.setEllipsize(android.text.TextUtils.TruncateAt.END);
        toolbar.addView(titleView, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        FrameLayout comment = icon(LineIcon.COMMENT, Color.WHITE, v -> openComments());
        toolbar.addView(comment, Ui.lp(Ui.dp(this, 40), Ui.dp(this, 40)));
        page.addView(toolbar, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 52)));

        videoFrame = new FrameLayout(this);
        videoFrame.setBackgroundColor(Color.BLACK);
        page.addView(videoFrame, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        video = new VideoView(this);
        videoFrame.addView(video, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER));
        controller = new MediaController(this);
        controller.setAnchorView(video);
        video.setMediaController(controller);
        video.setVideoURI(Uri.parse(videoUrl));
        video.setOnPreparedListener(mp -> {
            vw = mp.getVideoWidth(); vh = mp.getVideoHeight();
            landscapeVideo = vw > 0 && vh > 0 && vw > vh;
            video.start();
            layoutVideo();
        });
        video.setOnCompletionListener(mp -> {});
        video.setOnClickListener(v -> { if (video.isPlaying()) video.pause(); else video.start(); });

        meta = Ui.column(this);
        meta.setPadding(Ui.dp(this, 20), Ui.dp(this, 8), Ui.dp(this, 20), Ui.dp(this, 12));
        subView = Ui.text(this, sub, 12, 0xFFB8C2BB, false);
        meta.addView(subView);
        LinearLayout row = Ui.row(this); row.setGravity(Gravity.CENTER);
        fullBtn = Ui.text(this, "全屏观看", 13, Color.WHITE, true);
        fullBtn.setGravity(Gravity.CENTER);
        fullBtn.setBackground(Ui.ripple(0xFF23352B, Ui.dp(this, 18)));
        fullBtn.setPadding(Ui.dp(this, 22), 0, Ui.dp(this, 22), 0);
        fullBtn.setOnClickListener(v -> enterFullscreen());
        LinearLayout.LayoutParams flp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT, Ui.dp(this, 38));
        flp.topMargin = Ui.dp(this, 8);
        row.addView(fullBtn, flp);
        meta.addView(row, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        page.addView(meta, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        fullBtn.setVisibility(View.GONE);
        setContentView(root);
    }

    private FrameLayout icon(int mode, int color, View.OnClickListener click) {
        FrameLayout f = new FrameLayout(this);
        f.setBackground(Ui.ripple(0x22FFFFFF, Ui.dp(this, 12)));
        LineIcon ic = new LineIcon(this); ic.setMode(mode); ic.setIconColor(color);
        f.addView(ic, new FrameLayout.LayoutParams(Ui.dp(this, 20), Ui.dp(this, 20), Gravity.CENTER));
        f.setOnClickListener(click);
        return f;
    }

    private void layoutVideo() {
        if (videoFrame == null) return;
        if (fullscreen) {
            videoFrame.setPadding(0, 0, 0, 0);
            ViewGroup.LayoutParams lp = video.getLayoutParams();
            lp.width = ViewGroup.LayoutParams.MATCH_PARENT;
            lp.height = ViewGroup.LayoutParams.MATCH_PARENT;
            video.setLayoutParams(lp);
            return;
        }
        int screenW = getResources().getDisplayMetrics().widthPixels;
        int maxH = (int)(getResources().getDisplayMetrics().heightPixels * 0.62f);
        int w = screenW;
        int h = maxH;
        if (vw > 0 && vh > 0) {
            if (landscapeVideo) {
                w = screenW;
                h = (int)(w * (float) vh / vw);
                if (h > maxH) { h = maxH; w = (int)(h * (float) vw / vh); }
            } else {
                h = maxH;
                w = (int)(h * (float) vw / vh);
                if (w > screenW) { w = screenW; h = (int)(w * (float) vh / vw); }
            }
        } else if (landscapeVideo) {
            w = screenW;
            h = (int)(w * 9f / 16f);
        }
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(w, h, Gravity.CENTER);
        video.setLayoutParams(lp);
        fullBtn.setVisibility(landscapeVideo ? View.VISIBLE : View.GONE);
    }

    private void enterFullscreen() {
        fullscreen = true;
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        toolbar.animate().alpha(0f).setDuration(180).withEndAction(() -> toolbar.setVisibility(View.GONE)).start();
        meta.animate().alpha(0f).setDuration(180).withEndAction(() -> meta.setVisibility(View.GONE)).start();
        layoutVideo();
    }

    private void exitFullscreen() {
        fullscreen = false;
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_VISIBLE);
        toolbar.setVisibility(View.VISIBLE);
        meta.setVisibility(View.VISIBLE);
        layoutVideo();
    }

    @Override public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        if (newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE) {
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
            toolbar.setVisibility(View.GONE); meta.setVisibility(View.GONE);
        } else if (!fullscreen) {
            toolbar.setVisibility(View.VISIBLE); meta.setVisibility(View.VISIBLE);
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_VISIBLE);
        }
        layoutVideo();
    }

    private void openComments() {
        JSONObject m = new JSONObject();
        try {
            m.put("id", "");
            m.put("content", sub);
            JSONArray c = new JSONArray();
            JSONObject o = new JSONObject(); o.put("user_name", "小风"); o.put("content", "原生播放器，横屏会自动居中。"); c.put(o);
            JSONObject o2 = new JSONObject(); o2.put("user_name", "薯条"); o2.put("content", "评论框这次跟键盘走了。"); c.put(o2);
            m.put("comments", c);
        } catch (Exception ignored) {}
        new CommentsSheet(this, m, text -> {}).show();
    }

    @Override public void onBackPressed() {
        if (fullscreen) { exitFullscreen(); return; }
        super.onBackPressed();
    }
}
