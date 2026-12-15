package com.ovo.chats;

import android.app.Activity;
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
    private FrameLayout root;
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
    private TextView chatBtn;
    private LinearLayout panel, panelMsgs;
    private EditText panelInput;
    private android.widget.ScrollView panelScroll;
    private boolean panelOpen = false;
    private final java.util.List<JSONObject> chatMsgs = new java.util.ArrayList<>();
    private final Set<String> chatSeen = new HashSet<>();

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
        @Override public void run() { poll(); handler.postDelayed(this, 2000); }
    };

    /** 半屏群聊每 3 秒补一次新消息，不用退出去再进来 */
    private final Runnable chatPoller = new Runnable() {
        @Override public void run() {
            if (panelOpen) pullChat(80);
            handler.postDelayed(this, 3000);
        }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);

        root = new FrameLayout(this);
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

        chatBtn = Ui.text(this, "看看大家在说什么", 12, Color.WHITE, true);
        chatBtn.setGravity(Gravity.CENTER);
        chatBtn.setBackground(Ui.ripple(0x24FFFFFF, Ui.dp(this, 16)));
        FrameLayout.LayoutParams clp2 = new FrameLayout.LayoutParams(Ui.dp(this, 126), Ui.dp(this, 32), Gravity.TOP | Gravity.END);
        clp2.rightMargin = Ui.dp(this, 120); clp2.topMargin = Ui.dp(this, 14);
        root.addView(chatBtn, clp2);
        chatBtn.setOnClickListener(v -> togglePanel());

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


    /* ===== 半屏群聊（群 114514） ===== */

    private void togglePanel() {
        if (panelOpen) { hidePanel(); return; }
        showPanel();
    }

    private void buildPanel() {
        if (panel != null) return;
        panel = Ui.column(this);
        panel.setBackground(Ui.shape(0xFF14121A, Ui.dp(this, 22)));

        LinearLayout head = Ui.row(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(Ui.dp(this, 10), 0, Ui.dp(this, 16), 0);
        panel.addView(head, new LinearLayout.LayoutParams(-1, Ui.dp(this, 44)));

        TextView back = MIcon.make(this, "chevron.down", 18, Color.WHITE);
        back.setGravity(Gravity.CENTER);
        back.setBackground(Ui.ripple(0x1FFFFFFF, Ui.dp(this, 14)));
        head.addView(back, new LinearLayout.LayoutParams(Ui.dp(this, 34), Ui.dp(this, 30)));
        back.setOnClickListener(v -> hidePanel());

        TextView title = Ui.text(this, "2027 跨年群 · 114514", 13, Color.WHITE, true);
        title.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, -2, 1f);
        tlp.leftMargin = Ui.dp(this, 8);
        head.addView(title, tlp);

        head.addView(Ui.text(this, "2027-01-07 解散", 10, 0x73FFFFFF, false));

        panelScroll = new android.widget.ScrollView(this);
        panelScroll.setVerticalScrollBarEnabled(false);
        panelMsgs = Ui.column(this);
        panelMsgs.setPadding(Ui.dp(this, 14), Ui.dp(this, 4), Ui.dp(this, 14), Ui.dp(this, 8));
        panelScroll.addView(panelMsgs);
        panel.addView(panelScroll, new LinearLayout.LayoutParams(-1, 0, 1f));

        LinearLayout bar = Ui.row(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackgroundColor(0x14FFFFFF);
        bar.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8));
        panel.addView(bar, new LinearLayout.LayoutParams(-1, Ui.dp(this, 52)));

        panelInput = Ui.field(this, "说点什么…");
        panelInput.setTextSize(14);
        panelInput.setTextColor(Color.WHITE);
        panelInput.setHintTextColor(0x66FFFFFF);
        panelInput.setSingleLine(true);
        panelInput.setBackground(Ui.shape(0x1FFFFFFF, Ui.dp(this, 17)));
        panelInput.setPadding(Ui.dp(this, 14), 0, Ui.dp(this, 14), 0);
        panelInput.setOnEditorActionListener((v, actionId, e) -> {
            if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_SEND
                    || actionId == android.view.inputmethod.EditorInfo.IME_ACTION_DONE) {
                sendChat();
                hideKeyboard();
                return true;
            }
            return false;
        });
        bar.addView(panelInput, new LinearLayout.LayoutParams(0, Ui.dp(this, 34), 1f));

        /* 草稿：退出再进来还在 */
        String nyDraft = getSharedPreferences("ovo_drafts", MODE_PRIVATE).getString("ny_draft", "");
        if (nyDraft != null && !nyDraft.isEmpty()) panelInput.setText(nyDraft);
        panelInput.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence c, int a2, int b2, int d2) {}
            @Override public void onTextChanged(CharSequence c, int a2, int b2, int d2) {}
            @Override public void afterTextChanged(android.text.Editable e) {
                String t = e.toString();
                android.content.SharedPreferences sp = getSharedPreferences("ovo_drafts", MODE_PRIVATE);
                if (t.trim().isEmpty()) sp.edit().remove("ny_draft").apply();
                else sp.edit().putString("ny_draft", t).apply();
            }
        });

        TextView send = Ui.text(this, "发送", 12, 0xFF000000, true);
        send.setGravity(Gravity.CENTER);
        send.setBackground(Ui.shape(0xFFFFFFFF, Ui.dp(this, 15)));
        LinearLayout.LayoutParams slp2 = new LinearLayout.LayoutParams(Ui.dp(this, 48), Ui.dp(this, 30));
        slp2.leftMargin = Ui.dp(this, 6);
        bar.addView(send, slp2);
        send.setOnClickListener(v -> { sendChat(); hideKeyboard(); });
    }

    private void hideKeyboard() {
        android.view.View focus = getCurrentFocus();
        if (focus != null) {
            android.view.inputmethod.InputMethodManager imm =
                    (android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            imm.hideSoftInputFromWindow(focus.getWindowToken(), 0);
        }
    }

    private void showPanel() {
        buildPanel();
        panelOpen = true;
        int rootW = ((android.widget.FrameLayout) root).getWidth();
        if (rootW == 0) rootW = getResources().getDisplayMetrics().widthPixels;
        int rootH = ((android.widget.FrameLayout) root).getHeight();
        if (rootH == 0) rootH = getResources().getDisplayMetrics().heightPixels;
        if (panel.getParent() == null) {
            FrameLayout.LayoutParams plp = new FrameLayout.LayoutParams((int) (rootW * 0.44f), rootH);
            plp.gravity = Gravity.END;
            root.addView(panel, plp);
        }
        panel.setTranslationX(rootW);
        panel.setVisibility(View.VISIBLE);
        panel.animate().translationX(0).setDuration(280).start();
        stage.animate().scaleX(0.72f).scaleY(0.72f).translationX(-rootW * 0.14f).setDuration(280).start();
        if (chatMsgs.isEmpty()) pullChat(400); else pullChat(80);
        handler.removeCallbacks(chatPoller);
        handler.postDelayed(chatPoller, 3000);
    }

    private void hidePanel() {
        if (panel == null) return;
        panelOpen = false;
        int rootW = ((android.widget.FrameLayout) root).getWidth();
        panel.animate().translationX(rootW).setDuration(240)
                .withEndAction(() -> panel.setVisibility(View.GONE)).start();
        stage.animate().scaleX(1f).scaleY(1f).translationX(0f).setDuration(240).start();
        handler.removeCallbacks(chatPoller);
    }

    private void pullChat(int limit) {
        Api.get("/history?gid=114514&limit=" + limit, (json, error) -> {
            if (json == null) return;
            JSONArray arr = json.optJSONArray("messages");
            if (arr == null) return;
            final java.util.List<JSONObject> fresh = new java.util.ArrayList<>();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject m = arr.optJSONObject(i);
                if (m == null) continue;
                String type = m.optString("type", "text");
                if (!type.isEmpty() && !type.equals("text")) continue;
                String id = m.optString("id", "");
                if (!id.isEmpty() && chatSeen.contains(id)) continue;
                if (!id.isEmpty()) chatSeen.add(id);
                chatMsgs.add(m);
                fresh.add(m);
            }
            if (fresh.isEmpty()) return;
            handler.post(() -> {
                if (panelMsgs == null) return;
                /* 第一次灌满用全量，之后只往尾巴追加，不整块重建 */
                if (panelMsgs.getChildCount() == 0) { renderChat(); return; }
                boolean atBottom = nearBottom();
                for (JSONObject m : fresh) panelMsgs.addView(chatRow(m));
                if (atBottom) panelScroll.post(() -> panelScroll.fullScroll(View.FOCUS_DOWN));
            });
        });
    }

    private boolean nearBottom() {
        if (panelScroll == null) return true;
        View child = panelScroll.getChildAt(0);
        if (child == null) return true;
        return panelScroll.getScrollY() + panelScroll.getHeight() >= child.getHeight() - Ui.dp(this, 80);
    }

    private void renderChat() {
        if (panelMsgs == null) return;
        panelMsgs.removeAllViews();
        for (JSONObject m : chatMsgs) {
            View one = chatRow(m);
            if (one != null) panelMsgs.addView(one);
        }
        panelScroll.post(() -> panelScroll.fullScroll(View.FOCUS_DOWN));
    }

    /** 单条群聊消息，增量刷新和全量重建共用 */
    private View chatRow(JSONObject m) {
            String text = m.optString("content", "");
            if (text.isEmpty()) text = m.optString("text", "");
            if (text.isEmpty()) return null;
            String from = m.optString("from", "");
            String name = m.optString("from_name", "");
            if (name.isEmpty()) name = from.equals(App.myId() + "") ? "我" : ("用户 " + from);

            LinearLayout item = Ui.row(this);
            item.setGravity(Gravity.TOP);
            item.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 6));

            android.widget.FrameLayout av = new android.widget.FrameLayout(this);
            av.setBackground(Ui.shape(0x24FFFFFF, Ui.dp(this, 16)));
            TextView letter = Ui.text(this, name.isEmpty() ? "?" : name.substring(0, 1), 12, Color.WHITE, true);
            letter.setGravity(Gravity.CENTER);
            av.addView(letter, new android.widget.FrameLayout.LayoutParams(-1, -1));
            String aurl = Avatars.of(m.optInt("from", 0));
            if (aurl.isEmpty()) aurl = m.optString("from_avatar", m.optString("avatar", ""));
            if (!aurl.isEmpty()) {
                android.widget.ImageView portrait = new android.widget.ImageView(this);
                portrait.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
                portrait.setOutlineProvider(new android.view.ViewOutlineProvider() {
                    @Override public void getOutline(View v, android.graphics.Outline o) {
                        o.setOval(0, 0, v.getWidth(), v.getHeight());
                    }
                });
                portrait.setClipToOutline(true);
                av.addView(portrait, new android.widget.FrameLayout.LayoutParams(-1, -1));
                ImageLoader.load(aurl, portrait);
            }
            LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(Ui.dp(this, 32), Ui.dp(this, 32));
            alp.rightMargin = Ui.dp(this, 8);
            item.addView(av, alp);

            LinearLayout colBox = Ui.column(this);
            colBox.addView(Ui.text(this, name, 10, 0x66FFFFFF, false));
            TextView body = Ui.text(this, text, 14, Color.WHITE, false);
            body.setBackground(Ui.shape(0x1FFFFFFF, Ui.dp(this, 12)));
            body.setPadding(Ui.dp(this, 12), Ui.dp(this, 7), Ui.dp(this, 12), Ui.dp(this, 7));
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-2, -2);
            blp.topMargin = Ui.dp(this, 3);
            colBox.addView(body, blp);
            item.addView(colBox, new LinearLayout.LayoutParams(0, -2, 1f));
            return item;
    }

    private void sendChat() {
        if (panelInput == null) return;
        String text = panelInput.getText().toString().trim();
        if (text.isEmpty()) return;
        panelInput.setText("");
        getSharedPreferences("ovo_drafts", MODE_PRIVATE).edit().remove("ny_draft").apply();
        JSONObject local = new JSONObject();
        try {
            local.put("id", "tmp-" + System.currentTimeMillis());
            local.put("type", "text");
            local.put("content", text);
            local.put("from", App.myId() + "");
            local.put("from_name", "我");
        } catch (Exception ignored) {}
        chatMsgs.add(local);
        renderChat();
        JSONObject body = new JSONObject();
        try {
            body.put("gid", 114514);
            body.put("type", "text");
            body.put("content", text);
        } catch (Exception ignored) {}
        Api.post("/send", body, (json, error) -> {
            if (error != null || json == null || !Api.ok(json)) {
                handler.post(() -> ToastCompat.show(this, "发送失败"));
                return;
            }
            handler.post(() -> {
                chatMsgs.remove(local);
                renderChat();
                pullChat(80);
            });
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
