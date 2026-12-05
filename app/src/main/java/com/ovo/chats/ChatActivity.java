package com.ovo.chats;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.OpenableColumns;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

public class ChatActivity extends Activity {
    private int peer, gid;
    private String titleName = "";
    private String pendingShare;
    private LinearLayout messageBox, root, inputBar, quoteBar, emojiPanel;
    private ScrollView scroll;
    private EditText input;
    private TextView subtitle, quoteText, noticeBanner;
    private boolean emojiOpen = false;
    private String quoteValue = "", quoteLabel = "";
    private final Handler handler = new Handler(Looper.getMainLooper());
    private static final int REQ_IMAGE = 11, REQ_VIDEO = 12;
    private Runnable typingRunnable;

    private TextView titleView;

    private static final String[] EMOJIS = {
        "😀","😄","😁","😆","😅","😂","🤣","😊","😇","🙂","🙃","😉","😌","😍","🥰","😘",
        "😗","😙","😚","😋","😛","😝","😜","🤪","🤨","🧐","🤓","😎","🥸","🤩","🥳","😏",
        "😒","😞","😔","😟","😕","🙁","☹️","😣","😖","😫","😩","🥺","😢","😭","😤","😠",
        "😡","🤬","🤯","😳","🥵","🥶","😱","😨","😰","😥","😓","🤗","🤔","🤭","🤫","🤥",
        "😶","😐","😑","😬","🙄","😯","😦","😧","😮","😲","🥱","😴","🤤","😪","😵","🤐",
        "🥴","🤢","🤮","🤧","😷","🤒","🤕","🤑","🤠","😈","👿","👻","💀","☠️","👽","🤖",
        "💩","😺","😸","😹","😻","😼","😽","🙀","😿","😾","👍","👎","👏","🙌","🤝","🙏",
        "💪","👀","❤️","🧡","💛","💚","💙","💜","🖤","🤍","💔","❣️","💕","💞","💓","💗"
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        peer = getIntent().getIntExtra("peer", 0);
        gid = getIntent().getIntExtra("gid", 0);
        titleName = getIntent().getStringExtra("name");
        if (titleName == null || titleName.isEmpty()) titleName = gid > 0 ? "群聊" : "聊天";
        pendingShare = getIntent().getStringExtra("shareImagePath");
        if (peer > 0) titleName = Remarks.get(this, peer, titleName);
        Window w = getWindow();
        w.setStatusBarColor(Ui.CREAM); w.setNavigationBarColor(Ui.CREAM);
        w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);

        root = Ui.column(this);
        root.setBackgroundColor(Ui.CREAM);
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            v.setPadding(0, insets.getSystemWindowInsetTop(), 0, 0);
            return insets;
        });

        LinearLayout toolbar = Ui.row(this);
        toolbar.setPadding(Ui.dp(this, 8), 0, Ui.dp(this, 8), 0);
        toolbar.setBackgroundColor(Ui.CREAM);
        FrameLayout back = iconBox(LineIcon.BACK, v -> finishWithAnim());
        toolbar.addView(back, Ui.lp(Ui.dp(this, 40), Ui.dp(this, 44)));
        LinearLayout titles = Ui.column(this);
        TextView name = Ui.title(this, titleName, 17);
        titleView = name;
        name.setSingleLine(true);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        titles.addView(name);
        subtitle = Ui.text(this, gid > 0 ? "群聊" : "在线", 10.5f, Ui.MUTED, false);
        titles.addView(subtitle);
        toolbar.addView(titles, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        if (gid > 0) toolbar.addView(iconBox(LineIcon.MORE, v -> groupTools()), Ui.lp(Ui.dp(this, 40), Ui.dp(this, 44)));
        else if (peer > 0) toolbar.addView(iconBox(LineIcon.MORE, v -> peerTools()), Ui.lp(Ui.dp(this, 40), Ui.dp(this, 44)));
        root.addView(toolbar, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 54)));
        root.addView(Ui.divider(this));

        noticeBanner = Ui.text(this, "", 12, Ui.GREEN_DARK, false);
        noticeBanner.setBackground(Ui.shape(0xFFEDE7FF, Ui.dp(this, 10)));
        noticeBanner.setPadding(Ui.dp(this, 14), Ui.dp(this, 8), Ui.dp(this, 14), Ui.dp(this, 8));
        noticeBanner.setVisibility(View.GONE);
        LinearLayout.LayoutParams nlp = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nlp.leftMargin = Ui.dp(this, 16); nlp.rightMargin = Ui.dp(this, 16); nlp.topMargin = Ui.dp(this, 6);
        root.addView(noticeBanner, nlp);
        refreshNotice();
        if (gid > 0) { GroupCache.prefetch(gid); }

        scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setFillViewport(true);
        messageBox = Ui.column(this);
        messageBox.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        scroll.addView(messageBox);
        root.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        quoteBar = Ui.row(this);
        quoteBar.setPadding(Ui.dp(this, 14), Ui.dp(this, 7), Ui.dp(this, 8), Ui.dp(this, 7));
        quoteBar.setBackgroundColor(Ui.SOFT);
        quoteBar.setVisibility(View.GONE);
        quoteText = Ui.text(this, "", 11.5f, Ui.MUTED, false);
        quoteText.setSingleLine(true);
        quoteText.setEllipsize(android.text.TextUtils.TruncateAt.END);
        quoteBar.addView(quoteText, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        TextView cancelQuote = Ui.text(this, "取消", 11, Ui.GREEN_DARK, false);
        cancelQuote.setPadding(Ui.dp(this, 10), 0, Ui.dp(this, 10), 0);
        cancelQuote.setOnClickListener(v -> clearQuote());
        quoteBar.addView(cancelQuote);
        root.addView(quoteBar, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // 对照 iOS ChatViewController 的 composer：一个 24 圆角容器，图标在左、输入居中、发送在右
        FrameLayout composerWrap = new FrameLayout(this);
        composerWrap.setPadding(Ui.dp(this, 12), Ui.dp(this, 6), Ui.dp(this, 12), Ui.dp(this, 8));
        inputBar = Ui.row(this);
        inputBar.setGravity(Gravity.CENTER_VERTICAL);
        inputBar.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 24)));
        inputBar.setPadding(Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 6));
        composerWrap.addView(inputBar, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 48)));

        inputBar.addView(iconBox(LineIcon.EMOJI, v -> toggleEmoji()), Ui.lp(Ui.dp(this, 36), Ui.dp(this, 36)));
        FrameLayout photoBtn = iconBox(LineIcon.CAMERA, v -> pickMedia("image/*", REQ_IMAGE));
        LinearLayout.LayoutParams plp = Ui.lp(Ui.dp(this, 36), Ui.dp(this, 36));
        plp.leftMargin = Ui.dp(this, 4);
        inputBar.addView(photoBtn, plp);
        FrameLayout plusBtn = iconBox(LineIcon.PLUS, v -> attachMenu());
        LinearLayout.LayoutParams qlp = Ui.lp(Ui.dp(this, 36), Ui.dp(this, 36));
        qlp.leftMargin = Ui.dp(this, 4);
        inputBar.addView(plusBtn, qlp);
        if (input != null) input.setText(draftGet());

        input = Ui.field(this, "发消息…");
        input.setBackground(null);
        input.setPadding(Ui.dp(this, 8), 0, Ui.dp(this, 8), 0);
        input.setMaxLines(4);
        input.setSingleLine(false);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        LinearLayout.LayoutParams ilp = Ui.lp(0, Ui.dp(this, 36), 1);
        ilp.leftMargin = Ui.dp(this, 4); ilp.rightMargin = Ui.dp(this, 4);
        inputBar.addView(input, ilp);
        TextView send = Ui.text(this, "发送", 13, Color.WHITE, true);
        send.setGravity(Gravity.CENTER);
        send.setBackground(Ui.ripple(Ui.GREEN, Ui.dp(this, 18)));
        send.setPadding(0, 0, 0, 0);
        inputBar.addView(send, Ui.lp(Ui.dp(this, 60), Ui.dp(this, 36)));
        send.setOnClickListener(v -> sendText());
        input.setOnFocusChangeListener((v, hasFocus) -> { if (hasFocus) hideEmoji(); });
        input.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {}
            public void afterTextChanged(Editable s) { if (s != null && s.length() > 0) reportTyping(); }
        });
        root.addView(composerWrap, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        emojiPanel = buildEmojiPanel();
        emojiPanel.setVisibility(View.GONE);
        root.addView(emojiPanel, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 222)));

        setContentView(root);
        renderMessages();
        markRead();

        if (pendingShare != null && !pendingShare.isEmpty()) {
            final String p = pendingShare;
            pendingShare = null;
            new android.os.Handler(getMainLooper()).postDelayed(() -> {
                File f = new File(p);
                if (!f.exists()) { ToastCompat.show(this, "图片已失效"); return; }
                uploadMedia(Uri.fromFile(f), "image");
            }, 350);
        }
    }

    private FrameLayout iconBox(int mode, View.OnClickListener click) {
        FrameLayout holder = new FrameLayout(this);
        holder.setBackground(Ui.ripple(Ui.SOFT, Ui.dp(this, 12)));
        LineIcon ic = new LineIcon(this); ic.setMode(mode); ic.setIconColor(Ui.INK);
        holder.addView(ic, new FrameLayout.LayoutParams(Ui.dp(this, 20), Ui.dp(this, 20), Gravity.CENTER));
        holder.setOnClickListener(click);
        return holder;
    }

    private LinearLayout buildEmojiPanel() {
        LinearLayout panel = Ui.column(this);
        panel.setBackgroundColor(Ui.SOFT);
        ScrollView sc = new ScrollView(this);
        sc.setVerticalScrollBarEnabled(false);
        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(8);
        grid.setPadding(Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 4));
        for (String e : EMOJIS) {
            TextView t = Ui.text(this, e, 21, Ui.INK, false);
            t.setGravity(Gravity.CENTER);
            t.setBackground(Ui.ripple(Color.TRANSPARENT, Ui.dp(this, 8)));
            t.setOnClickListener(v -> {
                int start = input.getSelectionStart();
                input.getText().insert(start, e);
            });
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = Ui.dp(this, 42); lp.height = Ui.dp(this, 40);
            grid.addView(t, lp);
        }
        sc.addView(grid);
        panel.addView(sc, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        LinearLayout bottom = Ui.row(this);
        bottom.setPadding(Ui.dp(this, 10), Ui.dp(this, 4), Ui.dp(this, 10), Ui.dp(this, 6));
        TextView del = Ui.text(this, "⌫", 18, Ui.INK, false);
        del.setGravity(Gravity.CENTER);
        del.setBackground(Ui.ripple(Ui.WHITE, Ui.dp(this, 10)));
        del.setOnClickListener(v -> {
            Editable ed = input.getText();
            int s = input.getSelectionStart();
            if (s > 0) ed.delete(s - 1, s);
        });
        bottom.addView(del, Ui.lp(Ui.dp(this, 48), Ui.dp(this, 32)));
        TextView hint = Ui.text(this, "OVO 表情", 11, Ui.MUTED, false);
        hint.setGravity(Gravity.CENTER);
        bottom.addView(hint, new LinearLayout.LayoutParams(0, Ui.dp(this, 32), 1));
        panel.addView(bottom, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 36)));
        return panel;
    }

    private void toggleEmoji() {
        if (emojiOpen) {
            hideEmoji();
            input.requestFocus();
            showKeyboard();
            return;
        }
        hideKeyboard();
        emojiOpen = true;
        emojiPanel.setVisibility(View.VISIBLE);
        emojiPanel.setAlpha(0f);
        emojiPanel.setTranslationY(Ui.dp(this, 14));
        emojiPanel.animate().alpha(1f).translationY(0f).setDuration(220).start();
    }

    private void hideEmoji() {
        emojiOpen = false;
        if (emojiPanel == null) return;
        emojiPanel.animate().alpha(0f).translationY(Ui.dp(this, 10)).setDuration(160)
            .withEndAction(() -> emojiPanel.setVisibility(View.GONE)).start();
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(input.getWindowToken(), 0);
        input.clearFocus();
    }

    private void showKeyboard() {
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) imm.showSoftInput(input, InputMethodManager.SHOW_IMPLICIT);
    }

    // ---------- 消息长轮询 ----------
    private String cursor = "0";
    private boolean streaming = false, alive = true;

    @Override protected void onResume() {
        super.onResume();
        alive = true;
        startStream();
    }

    @Override protected void onPause() {
        draftSave();
        super.onPause();
        alive = false;
    }

    private String draftKey() { return gid > 0 ? ("g" + gid) : ("u" + peer); }

    private void draftSave() {
        if (input == null) return;
        String text = input.getText() == null ? "" : input.getText().toString();
        android.content.SharedPreferences sp = getSharedPreferences("ovo_drafts", MODE_PRIVATE);
        if (text.trim().isEmpty()) sp.edit().remove(draftKey()).apply();
        else sp.edit().putString(draftKey(), text).apply();
    }

    private String draftGet() {
        return getSharedPreferences("ovo_drafts", MODE_PRIVATE).getString(draftKey(), "");
    }

    private void draftClear() {
        getSharedPreferences("ovo_drafts", MODE_PRIVATE).edit().remove(draftKey()).apply();
    }

    @Override protected void onDestroy() {
        alive = false;
        super.onDestroy();
    }

    private void startStream() {
        if (streaming || App.guest) return;
        streaming = true;
        if (!alive) { streaming = false; return; }
        Api.stream(cursor, (json, error) -> {
            streaming = false;
            if (!alive) return;
            if (json != null) {
                String next = json.optString("cursor", "");
                if (!next.isEmpty()) cursor = next;
                handleEvents(json);
            }
            handler.postDelayed(this::startStream, error == null ? 300 : 4000);
        });
    }

    private void handleEvents(JSONObject json) {
        JSONArray events = json.optJSONArray("events");
        boolean changed = false;
        if (events != null) {
            for (int i = 0; i < events.length(); i++) {
                JSONObject e = events.optJSONObject(i);
                if (e == null) continue;
                String type = e.optString("type", "");
                if (type.equals("typing")) {
                    int from = e.optInt("from", 0);
                    if (from != 0 && from != App.myId()) {
                        subtitle.setText("对方正在输入…");
                        if (typingRunnable != null) handler.removeCallbacks(typingRunnable);
                        typingRunnable = () -> subtitle.setText(gid > 0 ? "群聊" : "");
                        handler.postDelayed(typingRunnable, 2600);
                    }
                } else if (type.equals("read")) {
                    String id = e.optString("id", "");
                    if (!id.isEmpty()) {
                        JSONObject patch = new JSONObject();
                        try { patch.put("read", true); } catch (Exception ignored) {}
                        MessageStore.update(peer, gid, id, patch);
                        changed = true;
                    }
                } else {
                    JSONObject msg = e.optJSONObject("message");
                    if (msg == null && (type.equals("message") || type.equals("msg") || type.equals("chat"))) msg = e;
                    if (msg != null) {
                        int from = msg.optInt("from", msg.optInt("from_uid", 0));
                        int msgGid = msg.optInt("gid", 0);
                        boolean sameConv = gid > 0 ? msgGid == gid : (msgGid == 0 && from == peer);
                        if (from == App.myId()) continue;
                        if (!sameConv) continue;
                        JSONObject copy = new JSONObject();
                        try {
                            java.util.Iterator<String> it = msg.keys();
                            while (it.hasNext()) { String k = it.next(); copy.put(k, msg.opt(k)); }
                            copy.put("mine", false);
                            if (copy.optString("id", "").isEmpty()) copy.put("id", "s" + System.currentTimeMillis() + i);
                            if (copy.optLong("ts", 0) == 0) copy.put("ts", System.currentTimeMillis() / 1000);
                        } catch (Exception ignored) {}
                        if (!alreadyStored(copy.optString("id", ""))) {
                            MessageStore.append(peer, gid, copy);
                            changed = true;
                        }
                    }
                }
            }
        }
        if (changed) {
            renderMessages();
            markRead();
        }
    }

    private boolean alreadyStored(String id) {
        if (id.isEmpty()) return false;
        JSONArray list = MessageStore.load(peer, gid);
        for (int i = 0; i < list.length(); i++) {
            JSONObject m = list.optJSONObject(i);
            if (m != null && id.equals(m.optString("id"))) return true;
        }
        return false;
    }

    // ---------- Messages ----------
    private void renderMessages() {
        messageBox.removeAllViews();
        JSONArray list = MessageStore.load(peer, gid);
        long lastTs = 0;
        for (int i = 0; i < list.length(); i++) {
            JSONObject m = list.optJSONObject(i); if (m == null) continue;
            long ts = m.optLong("ts", 0);
            if (lastTs > 0 && Math.abs(ts - lastTs) > 300) {
                TextView day = Ui.text(this, MessageStore.dayLabel(ts), 10.5f, Ui.MUTED, false);
                day.setGravity(Gravity.CENTER);
                day.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 8));
                messageBox.addView(day);
            }
            lastTs = ts;
            messageBox.addView(messageRow(m, list.length()));
        }
        if (list.length() == 0) {
            TextView empty = Ui.text(this, "还没有消息，打个招呼吧", 12, Ui.MUTED, false);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, Ui.dp(this, 80), 0, Ui.dp(this, 80));
            messageBox.addView(empty);
        }
        if (messageBox.getChildCount() > 0) {
            View last = messageBox.getChildAt(messageBox.getChildCount() - 1);
            last.setAlpha(0f);
            last.setTranslationY(Ui.dp(this, 10));
            last.animate().alpha(1f).translationY(0f).setDuration(200).start();
        }
        scroll.post(() -> scroll.fullScroll(View.FOCUS_DOWN));
    }

    private boolean isMine(JSONObject m) { return m.optBoolean("mine", false); }

    private View messageRow(JSONObject m, int total) {
        boolean mine = isMine(m);
        String type = m.optString("type", "text");
        LinearLayout row = Ui.row(this);
        row.setGravity(mine ? Gravity.RIGHT : Gravity.LEFT);
        row.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 4));
        if (!mine) row.addView(avatar(m), Ui.lp(Ui.dp(this, 34), Ui.dp(this, 34)));

        LinearLayout col = Ui.column(this);
        col.setPadding(mine ? 0 : Ui.dp(this, 8), 0, mine ? Ui.dp(this, 8) : 0, 0);
        if (gid > 0 && !mine) {
            TextView who = Ui.text(this, m.optString("from_name", titleName), 10, Ui.MUTED, false);
            who.setPadding(0, 0, 0, Ui.dp(this, 2));
            col.addView(who);
        }

        LinearLayout bubble = Ui.column(this);
        bubble.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8));
        int bg = mine ? Ui.BUBBLE_ME : Ui.WHITE;
        bubble.setBackground(mine ? Ui.shape(bg, Ui.dp(this, 14)) : Ui.stroke(bg, Ui.dp(this, 14), Ui.LINE, 1));

        String quote = m.optString("quote", "");
        if (!quote.isEmpty()) {
            LinearLayout q = Ui.column(this);
            q.setPadding(Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 4));
            q.setBackground(Ui.shape(mine ? 0xFFC5EBD8 : Ui.SOFT, Ui.dp(this, 8)));
            TextView qt = Ui.text(this, quote, 10.5f, Ui.MUTED, false);
            qt.setMaxLines(2);
            qt.setEllipsize(android.text.TextUtils.TruncateAt.END);
            q.addView(qt);
            LinearLayout.LayoutParams qlp = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            qlp.bottomMargin = Ui.dp(this, 4);
            bubble.addView(q, qlp);
        }

        if (type.equals("image")) {
            ImageView img = new ImageView(this);
            img.setScaleType(ImageView.ScaleType.CENTER_CROP);
            img.setClipToOutline(true);
            img.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 10)));
            String local = m.optString("local", "");
            String url = m.optString("image", m.optString("content", ""));
            if (!local.isEmpty() && new File(local).exists()) img.setImageBitmap(BitmapFactory.decodeFile(local));
            else ImageLoader.load(url, img);
            bubble.addView(img, Ui.lp(Ui.dp(this, 210), Ui.dp(this, 170)));
        } else if (type.equals("video")) {
            FrameLayout vid = new FrameLayout(this);
            vid.setBackground(Ui.shape(0xFF16241D, Ui.dp(this, 10)));
            ImageView thumb = new ImageView(this);
            thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
            thumb.setClipToOutline(true);
            String local = m.optString("local", "");
            if (!local.isEmpty()) thumb.setImageBitmap(videoFrame(local));
            vid.addView(thumb, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            LineIcon play = new LineIcon(this); play.setMode(LineIcon.PLAY); play.setIconColor(Color.WHITE);
            vid.addView(play, new FrameLayout.LayoutParams(Ui.dp(this, 40), Ui.dp(this, 40), Gravity.CENTER));
            TextView dur = Ui.text(this, "视频", 10.5f, Color.WHITE, false);
            dur.setPadding(Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 4));
            vid.addView(dur, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.START));
            bubble.addView(vid, Ui.lp(Ui.dp(this, 210), Ui.dp(this, 132)));
        } else if (type.equals("dice")) {
            String face = "⚀⚁⚂⚃⚄⚅";
            int n = Math.max(1, Math.min(6, m.optInt("dice", m.optInt("content", 1))));
            TextView die = Ui.text(this, String.valueOf(face.charAt(n - 1)), 46, Ui.INK, false);
            die.setGravity(Gravity.CENTER);
            die.setPadding(Ui.dp(this, 6), 0, Ui.dp(this, 6), 0);
            bubble.addView(die);
            TextView info = Ui.text(this, "掷出了 " + n + " 点", 10, Ui.MUTED, false);
            info.setGravity(Gravity.CENTER);
            bubble.addView(info);
        } else if (type.equals("poll")) {
            bubble.removeAllViews();
            bubble.setBackground(Ui.shape(0xFFFFFFFF, Ui.dp(this, 14)));
            TextView head = Ui.title(this, "群投票 · " + m.optString("content", ""), 13);
            bubble.addView(head);
            JSONArray opts = m.optJSONArray("options");
            if (opts != null) for (int i = 0; i < opts.length(); i++) {
                TextView o = Ui.text(this, "○  " + opts.optString(i), 12, Ui.INK, false);
                o.setPadding(0, Ui.dp(this, 6), 0, 0);
                bubble.addView(o);
            }
        } else if (type.equals("todo") || type.equals("chain") || type.equals("system")) {
            bubble.removeAllViews();
            bubble.setBackground(Ui.shape(0xFFFFFFFF, Ui.dp(this, 14)));
            String tag = type.equals("todo") ? "群待办" : type.equals("chain") ? "@接龙" : "系统消息";
            bubble.addView(Ui.text(this, tag, 10, Ui.GREEN_DARK, true));
            TextView body = Ui.text(this, m.optString("content", ""), 13, Ui.INK, false);
            body.setPadding(0, Ui.dp(this, 4), 0, 0);
            bubble.addView(body);
        } else {
            TextView body = Ui.text(this, m.optString("content", ""), 15, Ui.INK, false);
            body.setMaxWidth((int)(getResources().getDisplayMetrics().widthPixels * 0.68f));
            body.setTextIsSelectable(true);
            bubble.addView(body);
        }

        if (m.optBoolean("edited", false)) {
            TextView edited = Ui.text(this, "已修改", 9.5f, Ui.MUTED, false);
            edited.setPadding(0, Ui.dp(this, 2), 0, 0);
            bubble.addView(edited);
        }

        JSONArray reactions = m.optJSONArray("reactions");
        if (reactions != null && reactions.length() > 0) {
            TextView react = Ui.text(this, reactions.optString(0, "👍") + " " + reactions.length(), 10.5f, Ui.GREEN_DARK, false);
            react.setBackground(Ui.shape(0xFFEDE7FF, Ui.dp(this, 10)));
            react.setPadding(Ui.dp(this, 7), Ui.dp(this, 2), Ui.dp(this, 7), Ui.dp(this, 2));
            LinearLayout.LayoutParams rlp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rlp.topMargin = Ui.dp(this, 4); react.setLayoutParams(rlp);
            bubble.addView(react);
            react.setOnClickListener(v -> toggleReaction(m));
        }

        col.addView(bubble);

        String status = m.optString("status", "");
        if (mine) {
            TextView receipt = Ui.text(this, "", 9.5f, Ui.MUTED, false);
            if (status.equals("failed")) { receipt.setText("发送失败 · 点按重试"); receipt.setTextColor(Ui.DANGER); receipt.setOnClickListener(v -> retry(m)); }
            else if (status.equals("sending")) receipt.setText("发送中…");
            else receipt.setText(m.optBoolean("read", false) ? "已读" : "");
            receipt.setGravity(Gravity.RIGHT);
            receipt.setPadding(0, Ui.dp(this, 2), Ui.dp(this, 2), 0);
            col.addView(receipt);
        }
        row.addView(col, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        if (mine) row.addView(avatar(m), Ui.lp(Ui.dp(this, 34), Ui.dp(this, 34)));

        row.setOnLongClickListener(v -> { messageMenu(m); return true; });
        bubble.setOnLongClickListener(v -> { messageMenu(m); return true; });
        if (type.equals("video")) bubble.setOnClickListener(v -> openVideo(m));
        return row;
    }

    private View avatar(JSONObject m) {
        String n = m.optString("from_name", titleName);
        FrameLayout f = new FrameLayout(this);
        f.setBackground(Ui.shape(palette(m.optInt("from", peer)), Ui.dp(this, 999)));
        TextView t = Ui.text(this, (n.isEmpty() ? "O" : n.substring(0, 1)), 14, Color.WHITE, true);
        t.setGravity(Gravity.CENTER);
        f.addView(t, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        return f;
    }

    private int palette(int seed) {
        int[] c = {0xFF3D8BFF, 0xFF12B76A, 0xFFF79009, 0xFF7A5AF8, 0xFFEE6A5F};
        return c[Math.abs(seed) % c.length];
    }

    private Bitmap videoFrame(String path) {
        try {
            MediaMetadataRetriever r = new MediaMetadataRetriever();
            r.setDataSource(path);
            Bitmap b = r.getFrameAtTime(0);
            r.release();
            return b;
        } catch (Exception e) { return null; }
    }

    private void openVideo(JSONObject m) {
        String local = m.optString("local", "");
        String url = m.optString("video", m.optString("content", ""));
        if (local.isEmpty() && url.isEmpty()) return;
        Intent i = new Intent(this, VideoPlayerActivity.class);
        i.putExtra("url", local.isEmpty() ? url : local);
        i.putExtra("title", titleName);
        i.putExtra("sub", "来自聊天");
        startActivity(i);
    }

    private void toggleReaction(JSONObject m) {
        JSONArray r = m.optJSONArray("reactions");
        if (r == null) r = new JSONArray();
        if (r.length() > 0) r = new JSONArray(); else r.put("👍");
        try { m.put("reactions", r); } catch (Exception ignored) {}
        MessageStore.update(peer, gid, m.optString("id"), m);
        if (!App.guest) {
            JSONObject body = new JSONObject();
            try { body.put("id", m.optString("id")); body.put("emoji", "👍"); } catch (Exception ignored) {}
            Api.post("/react", body, (j, e) -> {});
        }
        renderMessages();
    }

    /** 转发：选一位好友，直接把这条消息的文字发过去 */
    private void forwardMessage(JSONObject m) {
        String text = m.optString("content", "");
        if (text.isEmpty()) { ToastCompat.show(this, "这条消息没有可转发的文字"); return; }
        final Dialog d = new Dialog(this);
        final LinearLayout box = Ui.column(this);
        box.setBackgroundColor(Ui.WHITE);
        box.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 10));
        TextView title = Ui.title(this, "转发给…", 15);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 0, 0, Ui.dp(this, 8));
        box.addView(title);
        final android.widget.ScrollView sv = new android.widget.ScrollView(this);
        final LinearLayout list = Ui.column(this);
        sv.addView(list);
        box.addView(sv, Ui.lp(-1, Ui.dp(this, 300)));
        d.setContentView(box);
        d.show();
        Api.get("/friends", (json, error) -> {
            if (json == null) return;
            JSONArray arr = Api.arr(json, "friends");
            for (int i = 0; i < arr.length(); i++) {
                JSONObject u = arr.optJSONObject(i);
                if (u == null) continue;
                final int uid = u.optInt("id", 0);
                if (uid <= 0) continue;
                TextView row = Ui.text(this, Remarks.get(this, uid, u.optString("name", "用户")), 15, Ui.INK, false);
                row.setPadding(Ui.dp(this, 20), Ui.dp(this, 13), Ui.dp(this, 20), Ui.dp(this, 13));
                row.setBackground(Ui.ripple(Ui.SOFT, 0));
                row.setOnClickListener(v -> {
                    d.dismiss();
                    JSONObject body = new JSONObject();
                    try { body.put("to", uid); body.put("content", text); body.put("type", "text"); } catch (Exception ignored) {}
                    Api.post("/send", body, (j2, e2) -> {
                        boolean ok = e2 == null && Api.ok(j2);
                        ToastCompat.show(this, ok ? "已转发" : "转发失败");
                        if (ok) {
                            JSONObject nm = MessageStore.make(text, "text", true);
                            try { nm.put("from", App.myId()); nm.put("from_name", App.myName()); } catch (Exception ignored) {}
                            MessageStore.append(uid, 0, nm);
                        }
                    });
                });
                list.addView(row);
            }
            if (list.getChildCount() == 0) list.addView(Ui.text(this, "还没有好友", 13, Ui.MUTED, false));
        });
    }

    private void messageMenu(JSONObject m) {
        Dialog d = new Dialog(this);
        LinearLayout box = Ui.column(this);
        box.setBackground(Ui.shape(Ui.WHITE, 0));
        box.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 10));
        addMenuItem(box, "引用", () -> { setQuote(m); d.dismiss(); });
        addMenuItem(box, "回复", () -> { setQuote(m); d.dismiss(); });
        addMenuItem(box, "复制", () -> {
            android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            cm.setPrimaryClip(android.content.ClipData.newPlainText("OVO", m.optString("content", "")));
            Toast.makeText(this, "已复制", Toast.LENGTH_SHORT).show(); d.dismiss();
        });
        addMenuItem(box, "加表情", () -> { toggleReaction(m); d.dismiss(); });
        addMenuItem(box, "转发", () -> { d.dismiss(); forwardMessage(m); });
        addMenuItem(box, "删除本条", () -> {
            d.dismiss();
            new android.app.AlertDialog.Builder(this)
                    .setTitle("删除这条消息")
                    .setMessage("只从本机删除，对方那边不受影响。")
                    .setNegativeButton("取消", null)
                    .setPositiveButton("删除", (dl, w2) -> {
                        MessageStore.remove(peer, gid, m.optString("id"));
                        renderMessages();
                        ToastCompat.show(this, "已删除");
                    })
                    .show();
        });
        if (isMine(m)) {
            addMenuItem(box, "编辑", () -> { editMessage(m); d.dismiss(); });
            addMenuItem(box, "撤回", () -> { recallMessage(m); d.dismiss(); });
        }
        addMenuItem(box, "取消", d::dismiss);
        d.setContentView(box);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setGravity(Gravity.BOTTOM);
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            w.setDimAmount(0.25f); w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        }
        d.show();
    }

    private void addMenuItem(LinearLayout box, String label, Runnable action) {
        TextView t = Ui.text(this, label, 15, Ui.INK, label.equals("撤回") || label.equals("取消"));
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, Ui.dp(this, 13), 0, Ui.dp(this, 13));
        t.setBackground(Ui.ripple(Ui.WHITE, 0));
        t.setOnClickListener(v -> action.run());
        box.addView(t, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        box.addView(Ui.divider(this));
    }

    private void setQuote(JSONObject m) {
        String c = m.optString("content", "");
        if (c.isEmpty()) c = m.optString("type", "").equals("image") ? "[图片]" : "[消息]";
        quoteValue = c; quoteLabel = c;
        quoteText.setText("引用：" + Ui.ellipsize(c, 40));
        quoteBar.setVisibility(View.VISIBLE);
        input.requestFocus();
        showKeyboard();
    }

    private void clearQuote() { quoteValue = ""; quoteLabel = ""; quoteBar.setVisibility(View.GONE); }

    private void editMessage(JSONObject m) {
        EditText ed = Ui.field(this, "修改消息");
        ed.setText(m.optString("content", ""));
        ed.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 14)));
        new AlertDialog.Builder(this).setTitle("修改消息").setView(ed)
            .setPositiveButton("保存", (d, w) -> {
                String text = ed.getText().toString().trim();
                if (text.isEmpty()) return;
                try { m.put("content", text); m.put("edited", true); } catch (Exception ignored) {}
                MessageStore.update(peer, gid, m.optString("id"), m);
                renderMessages();
                if (!App.guest) {
                    JSONObject body = new JSONObject();
                    try { body.put("id", m.optString("id")); body.put("content", text); } catch (Exception ignored) {}
                    Api.post("/msg_edit", body, (j, e) -> {});
                }
            }).setNegativeButton("取消", null).show();
    }

    private void recallMessage(JSONObject m) {
        MessageStore.remove(peer, gid, m.optString("id"));
        renderMessages();
        if (!App.guest) {
            JSONObject body = new JSONObject(); try { body.put("id", m.optString("id")); } catch (Exception ignored) {}
            Api.post("/recall", body, (j, e) -> {});
        }
    }

    // ---------- Send ----------
    private void sendText() {
        String text = input.getText().toString().trim();
        if (text.isEmpty()) return;
        input.setText("");
        draftClear();
        clearQuote();
        JSONObject m = MessageStore.make(text, "text", true);
        try { m.put("from", App.myId()); m.put("from_name", App.myName()); } catch (Exception ignored) {}
        if (!quoteValue.isEmpty()) try { m.put("quote", quoteValue); } catch (Exception ignored) {}
        MessageStore.append(peer, gid, m);
        renderMessages();
        sendToServer(m, "text", text, null);
    }

    private void sendToServer(JSONObject m, String type, String content, JSONObject extra) {
        if (App.guest) {
            JSONObject patch = new JSONObject();
            try { patch.put("status", "sent"); } catch (Exception ignored) {}
            MessageStore.update(peer, gid, m.optString("id"), patch);
            renderMessages(); return;
        }
        JSONObject body = new JSONObject();
        try {
            body.put("type", type);
            body.put("content", content);
            if (gid > 0) body.put("gid", gid); else body.put("to", peer);
            String q = m.optString("quote", ""); if (!q.isEmpty()) body.put("quote", q);
            if (extra != null) {
                java.util.Iterator<String> it = extra.keys();
                while (it.hasNext()) { String k = it.next(); body.put(k, extra.opt(k)); }
            }
        } catch (Exception ignored) {}
        Api.post("/send", body, (json, error) -> {
            JSONObject patch = new JSONObject();
            try {
                if (error != null) patch.put("status", "failed");
                else if (!Api.ok(json)) patch.put("status", "failed");
                else {
                    patch.put("status", "sent");
                    String id = Api.str(json, "id", "");
                    if (!id.isEmpty()) patch.put("id", id);
                    JSONObject msg = Api.obj(json, "message");
                    if (msg != null && msg.optInt("dice", 0) > 0) patch.put("dice", msg.optInt("dice"));
                }
            } catch (Exception ignored) {}
            MessageStore.update(peer, gid, m.optString("id"), patch);
            renderMessages();
        });
    }

    private void retry(JSONObject m) {
        JSONObject patch = new JSONObject(); try { patch.put("status", "sending"); } catch (Exception ignored) {}
        MessageStore.update(peer, gid, m.optString("id"), patch);
        renderMessages();
        String type = m.optString("type", "text");
        JSONObject extra = new JSONObject();
        try {
            if (type.equals("image")) extra.put("image", m.optString("image", ""));
            if (type.equals("video")) extra.put("video", m.optString("video", ""));
        } catch (Exception ignored) {}
        sendToServer(m, type, m.optString("content", ""), extra);
    }

    private long lastTypingSent = 0;

    private void reportTyping() {
        if (App.guest) return;
        long now = System.currentTimeMillis();
        if (now - lastTypingSent < 1200) return;
        lastTypingSent = now;
        try {
            JSONObject body = new JSONObject();
            if (gid > 0) body.put("gid", gid); else body.put("to", peer);
            Api.post("/typing", body, (j, e) -> {});
        } catch (Exception ignored) {}
    }

    private void showTyping() {
        subtitle.setText("对方正在输入…");
        if (typingRunnable != null) handler.removeCallbacks(typingRunnable);
        typingRunnable = () -> subtitle.setText(gid > 0 ? "群聊" : "在线");
        handler.postDelayed(typingRunnable, 1600);
    }

    private void markRead() {
        JSONArray list = MessageStore.load(peer, gid);
        for (int i = 0; i < list.length(); i++) {
            JSONObject m = list.optJSONObject(i);
            if (m != null && !isMine(m) && !m.optBoolean("read", false)) {
                try { m.put("read", true); } catch (Exception ignored) {}
            }
        }
        MessageStore.save(peer, gid, list);
        if (!App.guest) {
            JSONObject body = new JSONObject();
            try { if (gid > 0) body.put("gid", gid); else body.put("peer", peer); } catch (Exception ignored) {}
            Api.post("/read", body, (j, e) -> {});
        }
    }

    // ---------- Attach ----------
    private void attachMenu() {
        Dialog d = new Dialog(this);
        LinearLayout box = Ui.column(this);
        box.setBackgroundColor(Ui.WHITE);
        box.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 10));
        TextView title = Ui.title(this, "发送内容", 15);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 0, 0, Ui.dp(this, 8));
        box.addView(title);
        LinearLayout grid = Ui.row(this);
        grid.setGravity(Gravity.CENTER);
        String[] labels = {"图片", "视频", "骰子"};
        int[] icons = {LineIcon.CAMERA, LineIcon.VIDEO, LineIcon.GRID};
        for (int i = 0; i < labels.length; i++) {
            final int which = i;
            LinearLayout item = Ui.column(this); item.setGravity(Gravity.CENTER);
            FrameLayout ib = new FrameLayout(this); ib.setBackground(Ui.shape(0xFFF1EEF9, Ui.dp(this, 16)));
            LineIcon ic = new LineIcon(this); ic.setMode(icons[i]); ic.setIconColor(Ui.GREEN_DARK);
            ib.addView(ic, new FrameLayout.LayoutParams(Ui.dp(this, 26), Ui.dp(this, 26), Gravity.CENTER));
            item.addView(ib, Ui.lp(Ui.dp(this, 54), Ui.dp(this, 54)));
            TextView l = Ui.text(this, labels[i], 10.5f, Ui.MUTED, false); l.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams llp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT); llp.topMargin = Ui.dp(this, 4); item.addView(l, llp);
            item.setOnClickListener(v -> {
                d.dismiss();
                if (which == 0) pickMedia("image/*", REQ_IMAGE);
                else if (which == 1) pickMedia("video/*", REQ_VIDEO);
                else sendDice();
            });
            grid.addView(item, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        }
        box.addView(grid, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        d.setContentView(box);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setGravity(Gravity.BOTTOM);
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            w.setDimAmount(0.25f); w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        }
        d.show();
    }

    private void pickMedia(String type, int req) {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType(type);
        try { startActivityForResult(i, req); } catch (Exception e) { Toast.makeText(this, "无法打开选择器", Toast.LENGTH_SHORT).show(); }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        if (requestCode == REQ_IMAGE) uploadMedia(uri, "image");
        else if (requestCode == REQ_VIDEO) uploadMedia(uri, "video");
    }

    private void uploadMedia(Uri uri, String type) {
        File f = copyUri(uri, type);
        if (f == null) { Toast.makeText(this, "读取文件失败", Toast.LENGTH_SHORT).show(); return; }
        JSONObject m = MessageStore.make(type.equals("image") ? "[图片]" : "[视频]", type, true);
        try { m.put("local", f.getAbsolutePath()); m.put("from", App.myId()); m.put("from_name", App.myName()); } catch (Exception ignored) {}
        MessageStore.append(peer, gid, m);
        renderMessages();
        if (App.guest) {
            JSONObject patch = new JSONObject(); try { patch.put("status", "sent"); } catch (Exception ignored) {}
            MessageStore.update(peer, gid, m.optString("id"), patch); renderMessages(); return;
        }
        Api.upload(f, (json, error) -> {
            if (error != null || !Api.ok(json)) {
                JSONObject patch = new JSONObject(); try { patch.put("status", "failed"); } catch (Exception ignored) {}
                MessageStore.update(peer, gid, m.optString("id"), patch); renderMessages(); return;
            }
            String url = Api.str(json, "url", "");
            JSONObject data = Api.obj(json, "data");
            if (url.isEmpty() && data != null) url = Api.str(data, "url", Api.str(data, "path", ""));
            if (url.isEmpty()) { JSONObject patch = new JSONObject(); try { patch.put("status", "failed"); } catch (Exception ignored) {} MessageStore.update(peer, gid, m.optString("id"), patch); renderMessages(); return; }
            JSONObject patch = new JSONObject();
            try { patch.put(type.equals("image") ? "image" : "video", url); patch.put("status", "sending"); } catch (Exception ignored) {}
            MessageStore.update(peer, gid, m.optString("id"), patch);
            JSONObject extra = new JSONObject(); try { extra.put(type.equals("image") ? "image" : "video", url); } catch (Exception ignored) {}
            sendToServer(m, type, "", extra);
        });
    }

    private File copyUri(Uri uri, String type) {
        try {
            String name = "media_" + System.currentTimeMillis() + (type.equals("image") ? ".jpg" : ".mp4");
            File out = new File(getCacheDir(), name);
            InputStream in = getContentResolver().openInputStream(uri);
            FileOutputStream fos = new FileOutputStream(out);
            byte[] buf = new byte[8192]; int n;
            while ((n = in.read(buf)) > 0) fos.write(buf, 0, n);
            in.close(); fos.close();
            return out;
        } catch (Exception e) { return null; }
    }

    private void sendDice() {
        int n = 1 + (int)(Math.random() * 6);
        JSONObject m = MessageStore.make(String.valueOf(n), "dice", true);
        try { m.put("dice", n); m.put("from_name", App.myName()); } catch (Exception ignored) {}
        MessageStore.append(peer, gid, m);
        renderMessages();
        JSONObject extra = new JSONObject(); try { extra.put("dice", n); } catch (Exception ignored) {}
        sendToServer(m, "dice", "", extra);
    }

    private void sendPat() {
        String target = gid > 0 ? "群里的人" : titleName;
        JSONObject m = MessageStore.make("你拍了拍 " + target, "system", true);
        try { m.put("from_name", App.myName()); } catch (Exception ignored) {}
        MessageStore.append(peer, gid, m);
        renderMessages();
        if (!App.guest) {
            JSONObject body = new JSONObject();
            try { if (gid > 0) body.put("gid", gid); else body.put("to", peer); } catch (Exception ignored) {}
            Api.post("/pat", body, (j, e) -> {});
        }
    }

    // ---------- Group ----------
    /** 单聊右上角三个点：设置备注等 */
    private void peerTools() {
        final Dialog d = new Dialog(this);
        LinearLayout box = Ui.column(this);
        box.setBackgroundColor(Ui.WHITE);
        box.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 10));
        TextView title = Ui.title(this, titleName, 15);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 0, 0, Ui.dp(this, 8));
        box.addView(title);

        TextView remark = Ui.text(this, "设置备注", 15, Ui.INK, false);
        remark.setPadding(Ui.dp(this, 20), Ui.dp(this, 14), Ui.dp(this, 20), Ui.dp(this, 14));
        remark.setBackground(Ui.ripple(Ui.SOFT, 0));
        box.addView(remark);
        remark.setOnClickListener(v -> { d.dismiss(); askRemark(); });

        TextView block = Ui.text(this, "拉入黑名单", 15, 0xFFD93A3A, false);
        block.setPadding(Ui.dp(this, 20), Ui.dp(this, 14), Ui.dp(this, 20), Ui.dp(this, 14));
        block.setBackground(Ui.ripple(Ui.SOFT, 0));
        box.addView(block);
        block.setOnClickListener(v -> {
            d.dismiss();
            new android.app.AlertDialog.Builder(this)
                    .setTitle("拉入黑名单")
                    .setMessage("拉黑后对方无法再给你发消息，可在「黑名单」里解除。")
                    .setNegativeButton("取消", null)
                    .setPositiveButton("确定拉黑", (dl, w) -> {
                        org.json.JSONObject body = new org.json.JSONObject();
                        try { body.put("uid", peer); } catch (Exception ignored) {}
                        Api.post("/block", body, (json, error) -> ToastCompat.show(this, error == null ? "已拉入黑名单" : error));
                    })
                    .show();
        });

        d.setContentView(box);
        android.view.Window win = d.getWindow();
        if (win != null) {
            win.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
            win.setLayout((int) (getResources().getDisplayMetrics().widthPixels * 0.86f),
                    android.view.WindowManager.LayoutParams.WRAP_CONTENT);
            win.setGravity(Gravity.BOTTOM);
        }
        d.show();
    }

    /** 设置备注：留空保存即恢复原名 */
    private void askRemark() {
        final android.widget.EditText input = Ui.field(this, "给个备注名");
        input.setText(Remarks.raw(this, peer));
        int pad = Ui.dp(this, 20);
        FrameLayout wrap = new FrameLayout(this);
        wrap.setPadding(pad, Ui.dp(this, 8), pad, 0);
        wrap.addView(input, new FrameLayout.LayoutParams(-1, Ui.dp(this, 48)));
        new android.app.AlertDialog.Builder(this)
                .setTitle("备注 " + titleName)
                .setView(wrap)
                .setNegativeButton("取消", null)
                .setNeutralButton("清除", (d, w) -> { Remarks.set(this, peer, ""); applyRemarkTitle(); })
                .setPositiveButton("保存", (d, w) -> { Remarks.set(this, peer, input.getText().toString()); applyRemarkTitle(); })
                .show();
    }

    private void applyRemarkTitle() {
        String raw = getIntent().getStringExtra("name");
        if (raw == null || raw.isEmpty()) raw = "聊天";
        titleName = Remarks.get(this, peer, raw);
        if (titleView != null) titleView.setText(titleName);
    }

    private void groupTools() {
        Dialog d = new Dialog(this);
        LinearLayout box = Ui.column(this);
        box.setBackgroundColor(Ui.WHITE);
        box.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 10));
        TextView title = Ui.title(this, "群工具", 15); title.setGravity(Gravity.CENTER); title.setPadding(0, 0, 0, Ui.dp(this, 8)); box.addView(title);

        JSONObject cached = GroupCache.getAny(gid);
        if (cached != null) {
            String gname = Api.str(cached, "name", "群聊");
            int members = Api.arr(cached, "members").length();
            TextView info = Ui.text(this, gname + (members > 0 ? " · " + members + " 人" : ""), 12, Ui.MUTED, false);
            info.setGravity(Gravity.CENTER);
            info.setPadding(0, 0, 0, Ui.dp(this, 8));
            box.addView(info, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            String notice = Api.str(cached, "notice", "");
            if (!notice.isEmpty()) { App.prefs().edit().putString("notice_" + gid, notice).apply(); refreshNotice(); }
        }
        String[] items = {"群公告置顶", "群投票", "群待办", "@接龙"};
        for (String it : items) {
            TextView t = Ui.text(this, it, 14, Ui.INK, false);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, Ui.dp(this, 13), 0, Ui.dp(this, 13));
            t.setBackground(Ui.ripple(Ui.WHITE, 0));
            t.setOnClickListener(v -> {
                d.dismiss();
                if (it.equals("群公告置顶")) editNotice();
                else if (it.equals("群投票")) createPoll();
                else if (it.equals("群待办")) createTodo();
                else if (it.equals("@接龙")) createChain();
                else sendPat();
            });
            box.addView(t, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            box.addView(Ui.divider(this));
        }
        d.setContentView(box);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setGravity(Gravity.BOTTOM);
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            w.setDimAmount(0.25f); w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        }
        d.show();
    }

    @Override public boolean dispatchTouchEvent(android.view.MotionEvent ev) {
        if (ev.getAction() == android.view.MotionEvent.ACTION_DOWN && input != null) {
            android.graphics.Rect r = new android.graphics.Rect();
            input.getGlobalVisibleRect(r);
            if (!r.contains((int) ev.getRawX(), (int) ev.getRawY())) {
                try {
                    android.view.inputmethod.InputMethodManager imm =
                            (android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
                    if (imm != null) imm.hideSoftInputFromWindow(getWindow().getDecorView().getWindowToken(), 0);
                    input.clearFocus();
                } catch (Exception ignored) {}
            }
        }
        return super.dispatchTouchEvent(ev);
    }

    private void refreshNotice() {
        if (gid <= 0) { noticeBanner.setVisibility(View.GONE); return; }
        String n = App.prefs().getString("notice_" + gid, "");
        if (n.isEmpty()) { noticeBanner.setVisibility(View.GONE); }
        else { noticeBanner.setText("群公告 · " + n); noticeBanner.setVisibility(View.VISIBLE); }
    }

    private void editNotice() {
        EditText e = Ui.field(this, "群公告内容");
        e.setText(App.prefs().getString("notice_" + gid, ""));
        e.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 14)));
        new AlertDialog.Builder(this).setTitle("群公告置顶").setView(e)
            .setPositiveButton("保存", (d, w) -> {
                String n = e.getText().toString().trim();
                App.prefs().edit().putString("notice_" + gid, n).apply();
                refreshNotice();
                if (!App.guest) {
                    JSONObject body = new JSONObject(); try { body.put("gid", gid); body.put("notice", n); } catch (Exception ignored) {}
                    Api.post("/group_notice", body, (j, er) -> {});
                }
            }).setNeutralButton("清除", (d, w) -> {
                App.prefs().edit().remove("notice_" + gid).apply(); refreshNotice();
            }).setNegativeButton("取消", null).show();
    }

    private void createPoll() {
        LinearLayout box = Ui.column(this); box.setPadding(Ui.dp(this, 20), 0, Ui.dp(this, 20), 0);
        EditText title = Ui.field(this, "投票标题"); title.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 12)));
        EditText opts = Ui.field(this, "选项，用逗号分隔"); opts.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 12)));
        box.addView(title, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 46)));
        LinearLayout.LayoutParams lp = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 46)); lp.topMargin = Ui.dp(this, 8); box.addView(opts, lp);
        new AlertDialog.Builder(this).setTitle("群投票").setView(box)
            .setPositiveButton("发起", (d, w) -> {
                JSONArray arr = new JSONArray();
                for (String s : opts.getText().toString().split("[,，]")) if (!s.trim().isEmpty()) arr.put(s.trim());
                if (arr.length() < 2) { Toast.makeText(this, "至少两个选项", Toast.LENGTH_SHORT).show(); return; }
                JSONObject m = MessageStore.make(title.getText().toString().trim(), "poll", true);
                try { m.put("options", arr); m.put("from_name", App.myName()); } catch (Exception ignored) {}
                MessageStore.append(peer, gid, m); renderMessages();
                if (!App.guest) {
                    JSONObject body = new JSONObject();
                    try { body.put("gid", gid); body.put("title", title.getText().toString().trim()); body.put("options", arr); } catch (Exception ignored) {}
                    Api.post("/group_poll", body, (j, e) -> {});
                }
            }).setNegativeButton("取消", null).show();
    }

    private void createTodo() {
        EditText e = Ui.field(this, "待办内容");
        e.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 14)));
        new AlertDialog.Builder(this).setTitle("群待办").setView(e)
            .setPositiveButton("发布", (d, w) -> {
                String text = e.getText().toString().trim();
                if (text.isEmpty()) return;
                JSONObject m = MessageStore.make(text, "todo", true);
                try { m.put("from_name", App.myName()); } catch (Exception ignored) {}
                MessageStore.append(peer, gid, m); renderMessages();
                if (!App.guest) {
                    JSONObject body = new JSONObject(); try { body.put("gid", gid); body.put("content", text); } catch (Exception ignored) {}
                    Api.post("/group_todo", body, (j, er) -> {});
                }
            }).setNegativeButton("取消", null).show();
    }

    private void createChain() {
        EditText e = Ui.field(this, "接龙主题");
        e.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 14)));
        new AlertDialog.Builder(this).setTitle("@接龙").setView(e)
            .setPositiveButton("发起", (d, w) -> {
                String text = e.getText().toString().trim();
                if (text.isEmpty()) return;
                JSONObject m = MessageStore.make(text, "chain", true);
                try { m.put("from_name", App.myName()); } catch (Exception ignored) {}
                MessageStore.append(peer, gid, m); renderMessages();
                if (!App.guest) {
                    JSONObject body = new JSONObject(); try { body.put("type", "chain"); body.put("gid", gid); body.put("title", text); body.put("content", text); } catch (Exception ignored) {}
                    Api.post("/send", body, (j, er) -> {});
                }
            }).setNegativeButton("取消", null).show();
    }

    private void finishWithAnim() {
        finish();
        overridePendingTransition(R.anim.fade_in, R.anim.slide_out_right);
    }

    @Override public void onBackPressed() {
        if (emojiOpen) { hideEmoji(); return; }
        finishWithAnim();
    }
}
