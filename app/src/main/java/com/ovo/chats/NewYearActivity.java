package com.ovo.chats;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.pm.ActivityInfo;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.HashSet;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

/** 2027 跨年（横屏）：倒计时 + 观看人数 + 弹幕 */
public class NewYearActivity extends Activity {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Random random = new Random();
    private final Set<Integer> shown = new HashSet<>();
    private FrameLayout stage;
    private TextView dayLabel, hourLabel, minLabel, secLabel, watchLabel, sendBtn;
    private TextView syncLabel, syncDots;
    private LinearLayout numsRow;
    private TextView hintLabel;
    private int dotPhase = 0;
    private long targetTs = 0;
    private long serverTs = 0;
    private long serverBase = 0;
    private int latestId = 0;
    private boolean sending = false;

    private final Runnable ticker = new Runnable() {
        @Override public void run() { tick(); handler.postDelayed(this, 1000); }
    };
    private final Runnable dotRunner = new Runnable() {
        @Override public void run() {
            String[] frames = {"●  ○  ○", "○  ●  ○", "○  ○  ●"};
            syncDots.setText(frames[dotPhase % 3]);
            dotPhase++;
            handler.postDelayed(this, 380);
        }
    };

    private final Runnable poller = new Runnable() {
        @Override public void run() { poll(); handler.postDelayed(this, 3000); }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);

        FrameLayout root = new FrameLayout(this);
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xFF000000, 0xFF15131C, 0xFF000000});
        root.setBackground(bg);
        setContentView(root);

        stage = new FrameLayout(this);
        root.addView(stage, new FrameLayout.LayoutParams(-1, -1));

        TextView back = MIcon.make(this, "chevron.left", 18, Color.WHITE);
        back.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(Ui.dp(this, 38), Ui.dp(this, 38), Gravity.TOP | Gravity.START);
        blp.leftMargin = Ui.dp(this, 16); blp.topMargin = Ui.dp(this, 12);
        root.addView(back, blp);
        back.setOnClickListener(v -> finish());

        TextView title = Ui.text(this, "2027 跨年", 17, Color.WHITE, true);
        title.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams tlp = new FrameLayout.LayoutParams(-1, Ui.dp(this, 26), Gravity.TOP);
        tlp.topMargin = Ui.dp(this, 18);
        root.addView(title, tlp);

        sendBtn = Ui.text(this, "发送弹幕", 13, 0xFF000000, true);
        sendBtn.setGravity(Gravity.CENTER);
        sendBtn.setBackground(Ui.shape(0xFFFFFFFF, Ui.dp(this, 16)));
        FrameLayout.LayoutParams elp = new FrameLayout.LayoutParams(Ui.dp(this, 92), Ui.dp(this, 32), Gravity.TOP | Gravity.END);
        elp.rightMargin = Ui.dp(this, 20); elp.topMargin = Ui.dp(this, 14);
        root.addView(sendBtn, elp);
        sendBtn.setOnClickListener(v -> compose());

        TextView hint = Ui.text(this, "距离 2027 还有", 12, 0x8CFFFFFF, false);
        hint.setGravity(Gravity.CENTER);
        hintLabel = hint;
        FrameLayout.LayoutParams hlp = new FrameLayout.LayoutParams(-1, -2, Gravity.TOP);
        hlp.topMargin = Ui.dp(this, 92);
        root.addView(hint, hlp);

        LinearLayout nums = Ui.row(this);
        nums.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams nlp = new FrameLayout.LayoutParams(-1, -2, Gravity.TOP);
        nlp.topMargin = Ui.dp(this, 120);
        root.addView(nums, nlp);

        numsRow = nums;
        dayLabel = digit(); hourLabel = digit(); minLabel = digit(); secLabel = digit();
        nums.addView(boxed(dayLabel, "天"));
        nums.addView(boxed(hourLabel, "时"));
        nums.addView(boxed(minLabel, "分"));
        nums.addView(boxed(secLabel, "秒"));

        watchLabel = Ui.text(this, "0 人正在观看", 12, 0xFFFFFFFF, true);
        FrameLayout.LayoutParams wlp = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.START);
        wlp.leftMargin = Ui.dp(this, 24); wlp.bottomMargin = Ui.dp(this, 20);
        root.addView(watchLabel, wlp);

        syncLabel = Ui.text(this, "服务器正在同步中", 13, 0xB3FFFFFF, false);
        syncLabel.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams slp = new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER);
        slp.bottomMargin = Ui.dp(this, 42);
        root.addView(syncLabel, slp);

        syncDots = Ui.text(this, "●  ○  ○", 11, Color.WHITE, true);
        syncDots.setGravity(Gravity.CENTER);
        root.addView(syncDots, new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER));

        setContentVisible(false);
        handler.post(dotRunner);
        syncLabel.setOnClickListener(v -> {
            if (syncLabel.getText().toString().contains("重试")) {
                syncLabel.setText("服务器正在同步中");
                handler.post(dotRunner);
                loadInfo();
            }
        });
        handler.postDelayed(() -> {
            if (syncLabel.getVisibility() == View.VISIBLE && !syncLabel.getText().toString().contains("重试")) {
                syncLabel.setText("同步超时，点击重试");
                handler.removeCallbacks(dotRunner);
                if (syncDots != null) syncDots.setVisibility(View.GONE);
            }
        }, 10000);
        loadInfo();
        handler.post(ticker);
        handler.postDelayed(poller, 3000);
    }

    private void setContentVisible(boolean visible) {
        int v = visible ? View.VISIBLE : View.INVISIBLE;
        if (hintLabel != null) hintLabel.setVisibility(v);
        if (numsRow != null) numsRow.setVisibility(v);
        if (watchLabel != null) watchLabel.setVisibility(v);
        if (syncLabel != null) syncLabel.setVisibility(visible ? View.GONE : View.VISIBLE);
        if (syncDots != null) syncDots.setVisibility(visible ? View.GONE : View.VISIBLE);
        if (!visible) return;
        handler.removeCallbacks(dotRunner);
    }

    private TextView digit() {
        TextView t = Ui.text(this, "--", 34, 0xFF000000, true);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private View boxed(TextView num, String cap) {
        LinearLayout box = Ui.column(this);
        box.setGravity(Gravity.CENTER);
        box.setBackground(Ui.shape(0xFFFFFFFF, Ui.dp(this, 14)));
        box.addView(num, Ui.lp(Ui.dp(this, 74), Ui.dp(this, 58)));
        TextView c = Ui.text(this, cap, 11, 0x80FFFFFF, false);
        c.setGravity(Gravity.CENTER);
        box.addView(c, Ui.lp(Ui.dp(this, 74), Ui.dp(this, 18)));
        LinearLayout.LayoutParams lp = Ui.lp(Ui.dp(this, 78), Ui.dp(this, 84));
        lp.leftMargin = Ui.dp(this, 5); lp.rightMargin = Ui.dp(this, 5);
        box.setLayoutParams(lp);
        return box;
    }

    private void loadInfo() {
        Api.get("/newyear", (json, error) -> {
            if (json == null) return;
            JSONObject target = json.optJSONObject("target");
            if (target != null) targetTs = target.optLong("ts", 0);
            JSONObject server = json.optJSONObject("server");
            if (server != null && server.optLong("ts", 0) > 0) {
                serverTs = server.optLong("ts", 0);
                serverBase = android.os.SystemClock.elapsedRealtime();
            }
            final int watchers = json.optInt("watchers", 0);
            JSONArray msgs = json.optJSONArray("messages");
            runOnUiThread(() -> {
                watchLabel.setText(watchers + " 人正在观看");
                if (msgs != null) {
                    for (int i = 0; i < msgs.length(); i++) {
                        JSONObject m = msgs.optJSONObject(i);
                        if (m == null) continue;
                        latestId = Math.max(latestId, m.optInt("id", 0));
                        fly(m);
                    }
                }
                tick();
                setContentVisible(true);
            });
        });
    }

    private void tick() {
        /* 以服务器时间为准，本地只计单调时钟，改系统时间不影响 */
        long now = serverTs > 0
                ? serverTs + (android.os.SystemClock.elapsedRealtime() - serverBase) / 1000
                : System.currentTimeMillis() / 1000;
        long left = targetTs > 0 ? Math.max(0, targetTs - now) : 0;
        dayLabel.setText(String.valueOf(left / 86400));
        hourLabel.setText(String.format(Locale.US, "%02d", (left % 86400) / 3600));
        minLabel.setText(String.format(Locale.US, "%02d", (left % 3600) / 60));
        secLabel.setText(String.format(Locale.US, "%02d", left % 60));
    }

    private void poll() {
        Api.get("/newyear_messages?after=" + latestId + "&limit=50", (json, error) -> {
            if (json == null) return;
            JSONArray msgs = json.optJSONArray("messages");
            final int watchers = json.optInt("watchers", -1);
            runOnUiThread(() -> {
                if (msgs != null) {
                    for (int i = 0; i < msgs.length(); i++) {
                        JSONObject m = msgs.optJSONObject(i);
                        if (m == null) continue;
                        fly(m);
                        latestId = Math.max(latestId, m.optInt("id", 0));
                    }
                }
                if (watchers >= 0) watchLabel.setText(watchers + " 人正在观看");
            });
        });
    }

    private void fly(JSONObject m) {
        if (m == null) return;
        String text = m.optString("text", "");
        if (text.isEmpty()) return;
        int mid = m.optInt("id", 0);
        if (mid > 0 && shown.contains(mid)) return;
        if (mid > 0) shown.add(mid);

        TextView label = Ui.text(this, text, 15, Color.WHITE, true);
        label.setGravity(Gravity.CENTER);
        label.setBackground(Ui.shape(0x24FFFFFF, Ui.dp(this, 13)));
        label.setPadding(Ui.dp(this, 12), Ui.dp(this, 5), Ui.dp(this, 12), Ui.dp(this, 5));
        String color = m.optString("color", "");
        if (color.matches("#[0-9a-fA-F]{6}")) label.setTextColor(Color.parseColor(color));

        int lane = random.nextInt(3);
        int top = (int) (getResources().getDisplayMetrics().heightPixels * 0.62f) + lane * Ui.dp(this, 30);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-2, -2);
        lp.topMargin = top;
        stage.addView(label, lp);
        label.post(() -> {
            float width = getResources().getDisplayMetrics().widthPixels;
            label.setTranslationX(width);
            label.animate().translationX(-label.getWidth() - Ui.dp(this, 20))
                    .setDuration(9000).withEndAction(() -> stage.removeView(label)).start();
        });
    }

    private void compose() {
        if (sending) return;
        EditText input = Ui.field(this, "说点什么，大家都能看到");
        input.setSingleLine(true);
        new AlertDialog.Builder(this)
                .setTitle("发弹幕")
                .setView(input)
                .setNegativeButton("取消", null)
                .setPositiveButton("发送", (d, w) -> {
                    String text = input.getText().toString().trim();
                    if (text.isEmpty()) return;
                    if (text.length() > 60) text = text.substring(0, 60);
                    sending = true;
                    try {
                        JSONObject body = new JSONObject();
                        body.put("text", text);
                        body.put("cid", java.util.UUID.randomUUID().toString());
                        final String finalText = text;
                        Api.post("/newyear_msg", body, (json, error) -> runOnUiThread(() -> {
                            sending = false;
                            if (error != null || json == null || !Api.ok(json)) {
                                ToastCompat.show(this, Api.error(json, "发送失败"));
                                return;
                            }
                            JSONObject msg = json.optJSONObject("message");
                            if (msg == null) {
                                msg = new JSONObject();
                                try { msg.put("text", finalText); } catch (Exception ignored) {}
                            }
                            latestId = Math.max(latestId, msg.optInt("id", 0));
                            fly(msg);
                        }));
                    } catch (Exception e) { sending = false; }
                }).show();
    }

    @Override protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
