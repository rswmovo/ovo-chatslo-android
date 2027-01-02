package com.ovo.chats;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.OpenableColumns;
import android.text.Editable;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.MotionEvent;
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
    private LineIcon plusGlyph;
    private ScrollView scroll;
    private EditText input;
    private LinearLayout typingBar;
    private CircleImageView typingAvatar;
    private TextView typingName;
    private LinearLayout typingDots;
    private TextView subtitle, quoteText, noticeBanner;
    private boolean emojiOpen = false;
    private String quoteValue = "", quoteLabel = "";
    private String quoteId = "", quoteName = "";
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean isResumedFlag = false;

    private String previewOf(JSONObject m) {
        String type = m.optString("type", "text");
        if (type.equals("image")) return "[图片]";
        if (type.equals("video")) return "[视频]";
        if (type.equals("audio")) {
            JSONObject a = m.optJSONObject("audio");
            int dur = a == null ? m.optInt("duration", 0) : a.optInt("duration", 0);
            return dur > 0 ? "[语音] " + dur + "″" : "[语音]";
        }
        if (type.equals("sticker")) return "[表情]";
        String c = m.optString("content", "");
        return c.isEmpty() ? "[消息]" : c;
    }
    private static final int REQ_IMAGE = 11, REQ_VIDEO = 12, REQ_FILE = 13, REQ_ALBUM = 14, REQ_CHATBG = 15;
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
        toolbar.setTag(9411);
        FrameLayout back = iconBox(LineIcon.BACK, v -> finishWithAnim());
        toolbar.addView(back, Ui.lp(Ui.dp(this, 40), Ui.dp(this, 44)));
        LinearLayout titles = Ui.column(this);
        TextView name = Ui.title(this, titleName, 17);
        titleView = name;
        name.setSingleLine(true);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        name.setOnLongClickListener(v -> { chatBgMenu(); return true; });
        titles.addView(name);
        subtitle = Ui.text(this, gid > 0 ? "群聊" : "在线", 10.5f, Ui.MUTED, false);
        titles.addView(subtitle);
        toolbar.addView(titles, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        if (gid > 0) {
            toolbar.addView(iconBox(LineIcon.SEARCH, v -> openSearch()), Ui.lp(Ui.dp(this, 40), Ui.dp(this, 44)));
            toolbar.addView(iconBox(LineIcon.MORE, v -> {
                android.content.Intent gi = new android.content.Intent(this, GroupInfoActivity.class);
                gi.putExtra("gid", gid);
                startActivity(gi);
            }), Ui.lp(Ui.dp(this, 40), Ui.dp(this, 44)));
        }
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
        if (gid > 0) {
            GroupCache.onLoaded = () -> handler.post(this::renderMessages);
            GroupCache.prefetch(gid);
        }

        typingBar = Ui.row(this);
        typingBar.setGravity(Gravity.CENTER_VERTICAL);
        typingBar.setPadding(Ui.dp(this, 18), Ui.dp(this, 4), Ui.dp(this, 14), Ui.dp(this, 4));
        typingAvatar = new CircleImageView(this);
        typingAvatar.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 11)));
        typingBar.addView(typingAvatar, Ui.lp(Ui.dp(this, 22), Ui.dp(this, 22)));
        typingName = Ui.text(this, "", 11.5f, Ui.MUTED, false);
        LinearLayout.LayoutParams tnlp = Ui.lp(-2, -2);
        tnlp.leftMargin = Ui.dp(this, 8);
        typingBar.addView(typingName, tnlp);
        typingDots = Ui.row(this);
        typingDots.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams tdlp = Ui.lp(-2, -2);
        tdlp.leftMargin = Ui.dp(this, 6);
        typingBar.addView(typingDots, tdlp);
        for (int i = 0; i < 3; i++) {
            View dot = new View(this);
            dot.setBackground(Ui.shape(0xFF4A7BF7, Ui.dp(this, 2)));
            LinearLayout.LayoutParams dlp = Ui.lp(Ui.dp(this, 4), Ui.dp(this, 4));
            dlp.rightMargin = Ui.dp(this, 3);
            typingDots.addView(dot, dlp);
            final View d = dot;
            final int phase = i * 160;
            dot.postDelayed(() -> animateDot(d, phase), 10);
        }
        TextView typingLabel = Ui.text(this, "正在输入", 11.5f, Ui.MUTED, false);
        LinearLayout.LayoutParams tllp = Ui.lp(-2, -2);
        tllp.leftMargin = Ui.dp(this, 2);
        typingBar.addView(typingLabel, tllp);
        typingBar.setVisibility(View.GONE);
        root.addView(typingBar, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 26)));

        scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setFillViewport(true);
        messageBox = Ui.column(this);
        messageBox.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        scroll.addView(messageBox, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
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

        // 对应 iOS ChatViewController 的 composer：左加号、中间输入、右侧语音与发送
        FrameLayout composerWrap = new FrameLayout(this);
        composerWrap.setTag(9410);
        composerWrap.setPadding(Ui.dp(this, 12), Ui.dp(this, 6), Ui.dp(this, 12), Ui.dp(this, 8));
        inputBar = Ui.row(this);
        inputBar.setGravity(Gravity.CENTER_VERTICAL);
        inputBar.setBackground(null);
        composerWrap.addView(inputBar, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 48)));

        // 左侧圆形 + 按钮，点开往上列出：图片、视频、名片、骰子
        FrameLayout plusCircle = new FrameLayout(this);
        plusGlyph = new LineIcon(this);
        plusGlyph.setMode(LineIcon.PLUS);
        plusGlyph.setIconColor(Ui.INK);
        plusGlyph.setStroke(Ui.dp(this, 2.8f));
        plusCircle.addView(plusGlyph, new FrameLayout.LayoutParams(Ui.dp(this, 23), Ui.dp(this, 23), Gravity.CENTER));
        plusCircle.setOnClickListener(v -> attachMenu());
        plusCircle.setBackground(Ui.ripple(0xFFF1EEF9, Ui.dp(this, 21)));
        inputBar.addView(plusCircle, Ui.lp(Ui.dp(this, 42), Ui.dp(this, 42)));

        input = Ui.field(this, "发消息…");
        input.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 21)));
        input.setPadding(Ui.dp(this, 15), 0, Ui.dp(this, 15), 0);
        input.setMaxLines(4);
        input.setSingleLine(false);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        LinearLayout.LayoutParams ilp = Ui.lp(0, Ui.dp(this, 42), 1);
        ilp.leftMargin = Ui.dp(this, 8); ilp.rightMargin = Ui.dp(this, 8);
        inputBar.addView(input, ilp);
        input.setText(draftGet());

        /* 语音：按住说话，松开发送，上滑取消 */
        final TextView mic = MIcon.make(this, "mic.fill", 20, Ui.INK);
        mic.setTag("micBtn");
        mic.setGravity(Gravity.CENTER);
        mic.setBackground(Ui.ripple(Ui.SOFT, Ui.dp(this, 21)));
        LinearLayout.LayoutParams mlp = Ui.lp(Ui.dp(this, 42), Ui.dp(this, 42));
        mlp.rightMargin = Ui.dp(this, 8);
        inputBar.addView(mic, mlp);
        bindMic(mic);

        /* 键盘弹起时出现的收起按钮 */
        final TextView keyboardDown = MIcon.make(this, "keyboard.chevron.compact.down", 18, Ui.INK);
        keyboardDown.setGravity(Gravity.CENTER);
        keyboardDown.setBackground(Ui.ripple(Ui.SOFT, Ui.dp(this, 21)));
        keyboardDown.setVisibility(View.GONE);
        LinearLayout.LayoutParams klp = Ui.lp(Ui.dp(this, 42), Ui.dp(this, 42));
        klp.rightMargin = Ui.dp(this, 8);
        inputBar.addView(keyboardDown, klp);
        keyboardDown.setOnClickListener(v -> {
            input.clearFocus();
            android.view.inputmethod.InputMethodManager imm = (android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (imm != null) imm.hideSoftInputFromWindow(input.getWindowToken(), 0);
        });

        TextView send = Ui.text(this, "↑", 18, Ui.INK, true);
        send.setGravity(Gravity.CENTER);
        send.setBackground(Ui.ripple(0xFFE4DEF9, Ui.dp(this, 21)));
        send.setPadding(0, 0, 0, 0);
        send.setAlpha(0.45f);
        inputBar.addView(send, Ui.lp(Ui.dp(this, 42), Ui.dp(this, 42)));
        send.setOnClickListener(v -> sendText());

        final TextView sendView = send;
        final Runnable updateSend = () -> sendView.setAlpha(input.getText().toString().trim().isEmpty() ? 0.45f : 1f);
        input.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {}
            public void afterTextChanged(Editable s) { updateSend.run(); }
        });
        updateSend.run();

        root.getViewTreeObserver().addOnGlobalLayoutListener(() -> {
            android.graphics.Rect r = new android.graphics.Rect();
            root.getWindowVisibleDisplayFrame(r);
            int screenH = getResources().getDisplayMetrics().heightPixels;
            boolean open = screenH - r.height() > Ui.dp(this, 160);
            keyboardDown.setVisibility(open ? View.VISIBLE : View.GONE);
        });
        input.setOnFocusChangeListener((v, hasFocus) -> { if (hasFocus) hideEmoji(); });
        input.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {}
            public void afterTextChanged(Editable s) {
                if (s != null && s.length() > 0) reportTyping();
                String now = s == null ? "" : s.toString();
                if (gid > 0 && !mentionPicking && now.endsWith("@")) showMentionPicker();
            }
        });
        root.addView(composerWrap, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        emojiPanel = buildEmojiPanel();
        emojiPanel.setVisibility(View.GONE);
        root.addView(emojiPanel, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 222)));

        setContentView(root);
        renderMessages();
        syncHistory();
        markRead();
        if (gid > 0) {
            handler.post(this::pollTyping);
            handler.postDelayed(new Runnable() {
                @Override public void run() {
                    pollTyping();
                    handler.postDelayed(this, 3000);
                }
            }, 3000);
        }

        applyChatBg();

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

    /** 聊天背景：自定义图 + 磨砂。长按标题栏名字打开 */
    private void applyChatBg() {
        try {
            boolean dark = ChatBackground.isDark(this);
            android.graphics.Bitmap bg = ChatBackground.frosted(this, ChatBackground.keyFor(gid, peer), dark);
            View top = root.findViewWithTag(9411);
            View bottom = root.findViewWithTag(9410);
            if (bg == null) {
                root.setBackgroundColor(Ui.CREAM);
                if (top != null) top.setBackgroundColor(Ui.CREAM);
                if (bottom != null) bottom.setBackgroundColor(0x00000000);
                return;
            }
            ChatBackground.apply(root, top, bottom, bg, dark);
        } catch (Throwable ignored) {}
    }

    private void chatBgMenu() {
        ChatBackground.showMenu(this, gid, peer, REQ_CHATBG, this::applyChatBg);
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
    private boolean selfMuted = false;
    private boolean stickBottom = true;
    private boolean scrollTracked = false;
    private final java.util.ArrayList<Integer> mentionIds = new java.util.ArrayList<>();
    private boolean mentionPicking = false;
    private Runnable liveSyncRunnable;

    @Override protected void onResume() {
        super.onResume();
        /* 从群资料页改过背景回来，重画一次 */
        applyChatBg();
        /* 在详情页清过记录的话，这里要跟着变 */
        if (renderedCount >= 0 && MessageStore.load(peer, gid).length() != renderedCount) {
            renderMessages();
        }
        alive = true;
        isResumedFlag = true;
        MessageService.activeConv = gid > 0 ? ("g:" + gid) : ("u:" + peer);
        if (scroll != null && !scrollTracked) {
            scrollTracked = true;
            scroll.getViewTreeObserver().addOnScrollChangedListener(() -> {
                View child = scroll.getChildAt(0);
                if (child == null) return;
                int distance = child.getBottom() - (scroll.getScrollY() + scroll.getHeight());
                stickBottom = distance < Ui.dp(this, 90);
            });
        }
        Notify.clear(this, peer, gid);
        startStream();
        refreshMuteState();
        /* 会话内定时补拉，保证消息实时进来 */
        if (liveSyncRunnable != null) handler.removeCallbacks(liveSyncRunnable);
        liveSyncRunnable = new Runnable() {
            @Override public void run() {
                if (!isResumedFlag || isFinishing()) return;
                syncHistory();
                handler.postDelayed(this, 2500);
            }
        };
        handler.postDelayed(liveSyncRunnable, 2500);
    }

    /** 全员禁言时，普通成员本地也拦住发送 */
    private void refreshMuteState() {
        if (gid <= 0) { selfMuted = false; return; }
        Api.get("/group_info?gid=" + gid, (json, error) -> {
            if (json == null) return;
            JSONObject g = Api.obj(json, "group");
            if (g == null) return;
            GroupCache.put(gid, g);
            if (g.optBoolean("i_am_kicked", false)) {
                ToastCompat.show(this, "你已被剔除出该群");
                GroupCache.clear(gid);
                MessageStore.save(peer, gid, new JSONArray());
                finish();
                return;
            }
            boolean muted = g.optBoolean("mute_all", false)
                    || g.optBoolean("i_am_muted", false) || g.optBoolean("muted", false);
            boolean allowed = true;
            if (muted) {
                String me = String.valueOf(App.myId());
                allowed = me.equals(Api.str(g, "owner", ""));
                if (!allowed) {
                    String role = Api.str(g, "my_role", "");
                    if (role.isEmpty()) {
                        JSONArray mem = Api.arr(g, "members");
                        for (int i = 0; i < mem.length(); i++) {
                            JSONObject u = mem.optJSONObject(i);
                            if (u != null && me.equals(u.optString("id", ""))) { role = u.optString("role", "member"); break; }
                        }
                    }
                    allowed = "admin".equals(role) || "owner".equals(role);
                }
            }
            String roleNow = Api.str(g, "my_role", "");
            if (roleNow.isEmpty()) {
                String me2 = String.valueOf(App.myId());
                if (me2.equals(g.optString("owner", ""))) roleNow = "owner";
                else {
                    JSONArray mem2 = Api.arr(g, "members");
                    for (int i = 0; i < mem2.length(); i++) {
                        JSONObject u2 = mem2.optJSONObject(i);
                        if (u2 != null && me2.equals(u2.optString("id", ""))) { roleNow = u2.optString("role", ""); break; }
                    }
                }
            }
            if (!roleNow.isEmpty()) GroupCache.setMyRole(this, gid, roleNow);
            selfMuted = !allowed;
            applyMuteState();
            renderMessages();
        });
    }

    /** 被禁言时收起输入栏，改成一条提示 */
    private void applyMuteState() {
        if (root == null) return;
        View composer = root.findViewWithTag(9410);
        if (composer != null) composer.setVisibility(selfMuted ? View.GONE : View.VISIBLE);
        TextView tip = root.findViewWithTag(9411);
        if (!selfMuted) {
            if (tip != null) tip.setVisibility(View.GONE);
            return;
        }
        if (tip == null) {
            tip = Ui.text(this, "你已被禁言，暂时不能发言", 12.5f, Ui.MUTED, false);
            tip.setTag(9411);
            tip.setGravity(Gravity.CENTER);
            tip.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 18)));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 40));
            lp.setMargins(Ui.dp(this, 12), 0, Ui.dp(this, 12), Ui.dp(this, 8));
            root.addView(tip, lp);
        }
        tip.setVisibility(View.VISIBLE);
    }

    @Override protected void onPause() {
        draftSave();
        super.onPause();
        /* 退到后台继续收消息，才有通知可弹；真正销毁时才停 */
        isResumedFlag = false;
        if (liveSyncRunnable != null) handler.removeCallbacks(liveSyncRunnable);
        MessageService.activeConv = "";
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
        /* 退出会话时把语音播放器收干净，否则后台回调打到已销毁的界面上会崩 */
        if (voicePlayer != null) {
            try { voicePlayer.stop(); } catch (Exception ignored) {}
            try { voicePlayer.release(); } catch (Exception ignored) {}
            voicePlayer = null;
        }
        playingVoiceId = "";
        voicePlaying = null;
        playingWave = null;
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
                } else if (type.equals("recall")) {
                    String rid = e.optString("id", e.optString("message_id", e.optString("mid", "")));
                    if (!rid.isEmpty()) {
                        /* 撤回即刻生效：正在播的这条语音要停掉，缓存文件也删掉 */
                        stopVoiceOfMessage(rid);
                        dropVoiceCache(rid);
                        JSONObject patch = new JSONObject();
                        try { patch.put("recalled", true); } catch (Exception ignored) {}
                        MessageStore.update(peer, gid, rid, patch);
                        changed = true;
                    }
                } else if (type.equals("read")) {
                    String id = e.optString("id", "");
                    int by = e.optInt("by", 0);
                    if (!id.isEmpty()) {
                        JSONObject patch = new JSONObject();
                        try { patch.put("read", true); } catch (Exception ignored) {}
                        /* 群里把读的人记到本地，已读头像排和名单能实时跟上 */
                        if (gid > 0 && by > 0 && by != App.myId()) {
                            JSONArray rb = null;
                            JSONArray all = MessageStore.load(peer, gid);
                            for (int k = 0; k < all.length(); k++) {
                                JSONObject one = all.optJSONObject(k);
                                if (one != null && id.equals(one.optString("id", ""))) { rb = one.optJSONArray("read_by"); break; }
                            }
                            java.util.ArrayList<Integer> list = new java.util.ArrayList<>();
                            if (rb != null) for (int k = 0; k < rb.length(); k++) list.add(rb.optInt(k, 0));
                            if (!list.contains(by)) list.add(by);
                            JSONArray fresh = new JSONArray();
                            for (int u : list) fresh.put(u);
                            try {
                                patch.put("read_by", fresh);
                                patch.put("read_count", list.size());
                            } catch (Exception ignored) {}
                        }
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
                        boolean incomingRecalled = copy.optBoolean("recalled", false)
                                || copy.optInt("recalled", 0) == 1
                                || "recalled".equals(copy.optString("type", ""));
                        if (incomingRecalled && alreadyStored(copy.optString("id", ""))) {
                            stopVoiceOfMessage(copy.optString("id", ""));
                            dropVoiceCache(copy.optString("id", ""));
                            JSONObject patch = new JSONObject();
                            try { patch.put("recalled", true); } catch (Exception ignored) {}
                            MessageStore.update(peer, gid, copy.optString("id", ""), patch);
                            changed = true;
                            continue;
                        }
                        if (!alreadyStored(copy.optString("id", ""))) {
                            MessageStore.append(peer, gid, copy);
                            changed = true;
                            /* 用户不在这个聊天页时发通知，支持通知栏直接回复 */
                            if (!hasWindowFocus() || !isResumedFlag) {
                                String preview = previewOf(copy);
                                Notify.show(getApplicationContext(), peer, gid, titleName, preview);
                            }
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
    /** 打开会话先问服务器要一份完整记录，和本地合并 */
    private void syncHistory() {
        if (App.guest || App.token.isEmpty()) return;
        String q = gid > 0 ? ("/history?gid=" + gid + "&limit=400") : ("/history?to=" + peer + "&limit=400");
        Api.get(q, (json, error) -> {
            if (json == null) return;
            JSONArray remote = json.optJSONArray("messages");
            if (remote == null || remote.length() == 0) return;
            JSONArray local = MessageStore.load(peer, gid);
            java.util.LinkedHashMap<String, JSONObject> byId = new java.util.LinkedHashMap<>();
            for (int i = 0; i < local.length(); i++) {
                JSONObject m = local.optJSONObject(i);
                if (m == null) continue;
                byId.put(m.optString("id"), m);
            }
            boolean added = false;
            for (int i = 0; i < remote.length(); i++) {
                JSONObject m = remote.optJSONObject(i);
                if (m == null) continue;
                String id = m.optString("id");
                if (id.isEmpty()) continue;
                boolean remoteRecalled = m.optBoolean("recalled", false)
                        || m.optInt("recalled", 0) == 1
                        || "recalled".equals(m.optString("type", ""));
                if (byId.containsKey(id)) {
                    JSONObject localMsg = byId.get(id);
                    if (remoteRecalled && localMsg != null && !localMsg.optBoolean("recalled", false)) {
                        stopVoiceOfMessage(id);
                        dropVoiceCache(id);
                        JSONObject patch = new JSONObject();
                        try { patch.put("recalled", true); } catch (Exception ignored) {}
                        MessageStore.update(peer, gid, id, patch);
                        try { localMsg.put("recalled", true); } catch (Exception ignored) {}
                    }
                    continue;
                }
                if (remoteRecalled) {
                    stopVoiceOfMessage(id);
                    dropVoiceCache(id);
                    try { m.put("recalled", true); m.put("type", "text"); } catch (Exception ignored) {}
                }
                try {
                    m.put("mine", m.optInt("from", 0) == App.myId());
                    String av = m.optString("from_avatar", "");
                    if (!av.isEmpty()) m.put("avatar", av);
                    /* 服务端可能把媒体地址塞在 extra 里，提到顶层，气泡和播放才认得到 */
                    JSONObject ex = m.optJSONObject("extra");
                    if (ex != null) {
                        String[] keys = {"video", "image", "audio", "url", "duration", "thumb"};
                        for (String k : keys) {
                            if (m.optString(k, "").isEmpty() && !ex.optString(k, "").isEmpty()) m.put(k, ex.opt(k));
                        }
                        if (m.optString("type", "").isEmpty() && !m.optString("video", "").isEmpty()) m.put("type", "video");
                    }
                } catch (Exception ignored) {}
                byId.put(id, m);
                added = true;
            }
            if (!added) return;
            java.util.List<JSONObject> all = new java.util.ArrayList<>(byId.values());
            all.sort((a, b) -> Long.compare(a.optLong("ts", 0), b.optLong("ts", 0)));
            JSONArray merged = new JSONArray();
            for (JSONObject m : all) merged.put(m);
            MessageStore.save(peer, gid, merged);
            renderMessages();
        });
    }

    private android.widget.PopupWindow attachPopup;
    private boolean avatarsWaiting = false;

    private int windowSize = 80;

    private String lastRenderSig = "";

    private int renderedCount = -1;

    private void renderMessages() {
        JSONArray list0 = MessageStore.load(peer, gid);
        /* 内容没变就别整表重建，打字时被事件刷一下会把输入栏和键盘顶掉 */
        StringBuilder sigb = new StringBuilder();
        sigb.append(windowSize).append('#').append(list0.length()).append('#').append(Avatars.version()).append('#');
        int from0 = Math.max(0, list0.length() - windowSize);
        for (int i = from0; i < list0.length(); i++) {
            JSONObject m0 = list0.optJSONObject(i);
            if (m0 == null) continue;
            sigb.append(m0.optString("id")).append(',').append(m0.optLong("ts", 0)).append(',')
                .append(m0.optString("content").length()).append(',').append(m0.optString("content").hashCode()).append(',')
                .append(m0.optBoolean("read", false) ? 1 : 0).append(',')
                .append(m0.optBoolean("failed", false) ? 1 : 0).append(';');
        }
        if (!Avatars.loaded()) {
            if (!avatarsWaiting) {
                avatarsWaiting = true;
                Avatars.whenReady(() -> { avatarsWaiting = false; renderMessages(); });
            }
        }
        String sig = sigb.toString();
        boolean force = !sig.equals(lastRenderSig);
        if (!force) return;
        lastRenderSig = sig;
        renderedCount = list0.length();
        boolean keepBottom = stickBottom;
        int keepY = scroll != null ? scroll.getScrollY() : 0;
        messageBox.removeAllViews();
        JSONArray list = list0;
        long lastTs = 0;
        /* 服务器升级后单个群可能几千条，一次全铺会直接卡死：只渲染最近 80 条 */
        int start = Math.max(0, list.length() - windowSize);
        if (start > 0) {
            TextView more = Ui.text(this, "查看更早消息（还有 " + start + " 条）", 12.5f, Ui.MUTED, false);
            more.setGravity(Gravity.CENTER);
            more.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 10));
            more.setOnClickListener(v -> { windowSize += 80; renderMessages(); });
            messageBox.addView(more, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        for (int i = start; i < list.length(); i++) {
            JSONObject m = list.optJSONObject(i); if (m == null) continue;
            long ts = m.optLong("ts", 0);
            if (lastTs > 0 && Math.abs(ts - lastTs) > 300) {
                TextView day = Ui.text(this, MessageStore.dayLabel(ts), 10.5f, Ui.MUTED, false);
                day.setGravity(Gravity.CENTER);
                day.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 8));
                messageBox.addView(day);
            }
            lastTs = ts;
            JSONObject prev = i > 0 ? list.optJSONObject(i - 1) : null;
            /* 不给 MATCH_PARENT 的话，wrap_content 的 row 会把长文本压成窄条 */
            messageBox.addView(messageRow(e2eView(m), list.length(), prev),
                    new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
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
        if (keepBottom && !suppressScroll) {
            scroll.post(() -> scroll.fullScroll(View.FOCUS_DOWN));
        } else if (!suppressScroll) {
            /* 用户在上方看历史，别每次刷新把他弹回底部或顶部 */
            scroll.post(() -> scroll.scrollTo(0, keepY));
        }
    }

    private final java.util.Set<Integer> e2eAsked = new java.util.HashSet<>();
    private final java.util.Set<String> expandedIds = new java.util.HashSet<>();
    private boolean suppressScroll = false;

    /** 密文消息解成明文副本再画，不动本地存储 */
    private JSONObject e2eView(JSONObject m) {
        String c = m.optString("content", "");
        if (!c.startsWith("E1:")) return m;
        int from = m.optInt("from", 0);
        JSONObject box = E2E.open(c, from);
        if (box == null) {
            if (from > 0 && e2eAsked.add(from)) {
                java.util.List<Integer> one = new java.util.ArrayList<>();
                one.add(from);
                E2E.ensure(one, this::renderMessages);
            }
            JSONObject w = copyOf(m);
            try { w.put("content", "🔒 这条解不开，缺对方公钥"); } catch (Exception ignored) {}
            return w;
        }
        JSONObject w = copyOf(m);
        try {
            w.put("content", box.optString("t", ""));
            String qraw = m.optString("quote", "");
            if (!qraw.isEmpty()) {
                JSONObject q = new JSONObject(qraw);
                String qt = box.optString("qt", "");
                String qn = box.optString("qn", "");
                if (!qt.isEmpty()) q.put("text", qt);
                if (q.optString("name", "").isEmpty() && !qn.isEmpty()) q.put("name", qn);
                w.put("quote", q.toString());
            }
        } catch (Exception ignored) {}
        return w;
    }

    private JSONObject copyOf(JSONObject m) {
        try { return new JSONObject(m.toString()); } catch (Exception e) { return m; }
    }

    private boolean isMine(JSONObject m) { return m.optBoolean("mine", false); }

    private int countLines(String s) {
        if (s == null) return 0;
        int n = 1;
        for (int i = 0; i < s.length(); i++) if (s.charAt(i) == '\n') n++;
        return n;
    }

    private String foldText(String s) {
        if (s == null) return "";
        int limit = Math.min(100, s.length());
        return s.substring(0, limit).trim() + "…";
    }

    /** 引用字段兼容：对象、JSON 字符串、旧的“名字: 内容”纯文本 */
    private JSONObject quoteOf(JSONObject m) {
        Object raw = m.opt("quote");
        if (raw instanceof JSONObject) return (JSONObject) raw;
        if (raw instanceof String) {
            String text = ((String) raw).trim();
            if (text.isEmpty()) return null;
            if (text.startsWith("{")) {
                try { return new JSONObject(text); } catch (Exception ignored) {}
            }
            JSONObject fallback = new JSONObject();
            try {
                int cut = text.indexOf("：");
                if (cut > 0 && cut < 24) {
                    fallback.put("name", text.substring(0, cut));
                    fallback.put("text", text.substring(cut + 1));
                } else {
                    fallback.put("text", text);
                }
            } catch (Exception ignored) {}
            return fallback;
        }
        return null;
    }

    private void jumpToMessage(String id) {
        if (id == null || id.isEmpty()) return;
        if (messageBox == null) return;
        for (int i = 0; i < messageBox.getChildCount(); i++) {
            View child = messageBox.getChildAt(i);
            if (child.getTag() != null && id.equals(child.getTag().toString())) {
                final View target = child;
                scroll.post(() -> scroll.smoothScrollTo(0, Math.max(0, target.getTop() - Ui.dp(this, 40))));
                return;
            }
        }
    }

    /** 群主判定：读群资料里成员的 role，拿不到就当不是 */
    private boolean isGroupOwner(int uid) {
        if (gid <= 0 || uid <= 0) return false;
        JSONObject g = GroupCache.get(gid);
        if (g == null) { GroupCache.prefetch(gid); return false; }
        JSONArray arr = g.optJSONArray("members");
        if (arr != null) {
            for (int i = 0; i < arr.length(); i++) {
                JSONObject mem = arr.optJSONObject(i);
                if (mem != null && mem.optInt("id", 0) == uid) {
                    String role = mem.optString("role", "");
                    if ("owner".equals(role)) return true;
                }
            }
        }
        return g.optInt("owner", 0) == uid;
    }

    private View messageRow(JSONObject m, int total, JSONObject prev) {
        boolean mine = isMine(m);
        String type = m.optString("type", "text");
        int fromId = m.optInt("from", mine ? App.myId() : 0);
        boolean webmaster = gid > 0 && fromId == Config.WEBMASTER;
        boolean ownerSender = gid > 0 && ("owner".equals(m.optString("from_role", "")) || isGroupOwner(fromId));
        if (!ownerSender && mine && gid > 0) {
            JSONObject own = GroupCache.get(gid);
            String cachedRole = GroupCache.myRole(this, gid);
            if ("owner".equals(cachedRole)) ownerSender = true;
            else if (own != null && "owner".equals(own.optString("my_role", ""))) ownerSender = true;
        }
        boolean adminSender = false;
        if (!ownerSender && gid > 0) {
            JSONObject own = GroupCache.get(gid);
            if (mine) adminSender = "admin".equals(GroupCache.myRole(this, gid)) || (own != null && "admin".equals(own.optString("my_role", "")));
            else adminSender = "admin".equals(m.optString("from_role", ""));
        }
        boolean showHeader = true;
        if (prev != null) {
            int prevFrom = prev.optBoolean("mine", false) ? App.myId() : prev.optInt("from", 0);
            boolean sameFrom = prevFrom == fromId && prev.optBoolean("mine", false) == mine;
            long dt = m.optLong("ts", 0) - prev.optLong("ts", 0);
            if (sameFrom && dt >= 0 && dt < 300) showHeader = false;
        }
        /* 同一个人连续发多条只亮第一条，站长/群主也不例外，否则一屏全是标签 */
        boolean showAvatar = showHeader;

        LinearLayout row = Ui.row(this);
        row.setGravity(mine ? Gravity.RIGHT : Gravity.LEFT);
        row.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 6));
        /* 同一个人连续发多条：后面几条不画头像，但要留出同样的空位，气泡才对得齐 */
        if (!mine) {
            if (showAvatar) {
                row.addView(avatar(m), Ui.lp(Ui.dp(this, 34), Ui.dp(this, 34)));
            } else {
                View gap = new View(this);
                row.addView(gap, Ui.lp(Ui.dp(this, 34), Ui.dp(this, 34)));
            }
        }

        LinearLayout col = Ui.column(this);
        col.setPadding(mine ? 0 : Ui.dp(this, 8), 0, mine ? Ui.dp(this, 8) : 0, 0);
        if (showHeader) {
            /* 群主无论谁发的消息都亮名字 + 群主标；其他人只在别人发的消息上显示名字 */
            {
                LinearLayout nameRow = Ui.row(this);
                nameRow.setGravity(mine ? Gravity.END : Gravity.START);
                TextView who = Ui.text(this, m.optString("from_name", mine ? App.myName() : titleName), 10, Ui.MUTED, false);
                nameRow.addView(who);
                if (ownerSender || adminSender || webmaster) {
                    /* 站长和群主/管理员可以同时挂，两个标签并排 */
                    java.util.List<String> labels = new java.util.ArrayList<>();
                    java.util.List<Integer> colors = new java.util.ArrayList<>();
                    if (webmaster) { labels.add("站长"); colors.add(Config.WEBMASTER_COLOR); }
                    if (ownerSender) { labels.add("群主"); colors.add(Ui.GREEN); }
                    else if (adminSender) { labels.add("管理员"); colors.add(0xFF7A8AA8); }
                    for (int bi = 0; bi < labels.size(); bi++) {
                        TextView badge = Ui.text(this, labels.get(bi), 9, Color.WHITE, true);
                        badge.setBackground(Ui.shape(colors.get(bi), Ui.dp(this, 999)));
                        badge.setPadding(Ui.dp(this, 5), Ui.dp(this, 1), Ui.dp(this, 5), Ui.dp(this, 1));
                        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                        blp.leftMargin = Ui.dp(this, 4);
                        nameRow.addView(badge, blp);
                    }
                }
                LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                nlp.bottomMargin = Ui.dp(this, 2);
                col.addView(nameRow, nlp);
            }
        }

        LinearLayout bubble = Ui.column(this);
        bubble.setPadding(Ui.dp(this, 13), Ui.dp(this, 9), Ui.dp(this, 13), Ui.dp(this, 9));
        int bg = mine ? Ui.BUBBLE_ME : Ui.BUBBLE_OTHER;
        bubble.setBackground(Ui.shape(bg, Ui.dp(this, 22)));

        JSONObject quoteObj = quoteOf(m);
        if (quoteObj != null) {
            String qname = quoteObj.optString("name", quoteObj.optString("from_name", ""));
            String qtext = quoteObj.optString("text", quoteObj.optString("content", ""));
            if (qtext.isEmpty()) qtext = "[消息]";
            final String qid = quoteObj.optString("id", "");
            LinearLayout q = Ui.column(this);
            q.setPadding(Ui.dp(this, 8), Ui.dp(this, 5), Ui.dp(this, 8), Ui.dp(this, 5));
            q.setBackground(Ui.shape(mine ? 0x33FFFFFF : 0x33000000, Ui.dp(this, 8)));
            String qshown = qname.isEmpty() ? qtext : qname + "：" + qtext;
            TextView qt = Ui.text(this, qshown, 10.5f, Ui.MUTED, false);
            qt.setMaxLines(1);
            qt.setEllipsize(android.text.TextUtils.TruncateAt.END);
            q.addView(qt);
            /* 引用比正文长时，气泡跟着引用撑开 */
            float qw = qt.getPaint().measureText(qshown) + Ui.dp(this, 16);
            float maxBubble = Ui.dp(this, 260);
            bubble.setMinimumWidth((int) Math.min(maxBubble, Math.max(Ui.dp(this, 60), qw)));
            if (!qid.isEmpty()) q.setOnClickListener(v -> jumpToMessage(qid));
            LinearLayout.LayoutParams qlp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            qlp.bottomMargin = Ui.dp(this, 4);
            bubble.addView(q, qlp);
        }

        if (m.optBoolean("recalled", false)) {
            /* 撤回的消息保留气泡，只把内容换成提示，整块压淡 */
            bubble.removeAllViews();
            bubble.setPadding(Ui.dp(this, 13), Ui.dp(this, 9), Ui.dp(this, 13), Ui.dp(this, 9));
            bubble.setBackground(Ui.shape(mine ? Ui.BUBBLE_ME : Ui.BUBBLE_OTHER, Ui.dp(this, 22)));
            TextView revoked = Ui.text(this, "内容已撤回", 13.5f,
                    mine ? 0xCCFFFFFF : Ui.MUTED, false);
            revoked.setTypeface(revoked.getTypeface(), android.graphics.Typeface.ITALIC);
            bubble.addView(revoked, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            bubble.setAlpha(0.55f);
        } else if (type.equals("image")) {
            ImageView img = new ImageView(this);
            img.setScaleType(ImageView.ScaleType.CENTER_CROP);
            img.setClipToOutline(true);
            img.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 10)));
            String local = m.optString("local", "");
            String url = m.optString("image", m.optString("content", ""));
            if (!local.isEmpty() && new File(local).exists()) {
                img.setImageBitmap(BitmapFactory.decodeFile(local));
                sizeImage(img);
            } else {
                ImageLoader.load(url, img, () -> sizeImage(img));
            }
            final String fUrl = url, fLocal = local;
            img.setOnClickListener(v -> {
                Intent it = new Intent(ChatActivity.this, ImageViewerActivity.class);
                it.putExtra("url", fUrl);
                it.putExtra("local", fLocal);
                startActivity(it);
            });
            bubble.addView(img, Ui.lp(Ui.dp(this, 210), Ui.dp(this, 170)));
        } else if (type.equals("audio")) {
            JSONObject a = m.optJSONObject("audio");
            int dur = a == null ? 0 : a.optInt("duration", m.optInt("duration", 0));
            String transcript = a == null ? m.optString("voice_text", "") : a.optString("text", "");
            int ink = mine ? Color.WHITE : Ui.INK;
            int sub = mine ? 0xCCFFFFFF : Ui.MUTED;
            LinearLayout ab = Ui.row(this);
            ab.setGravity(Gravity.CENTER_VERTICAL);
            TextView play = MIcon.make(this, "play.fill", 13, ink);
            play.setGravity(Gravity.CENTER);
            ab.addView(play, Ui.lp(Ui.dp(this, 16), Ui.dp(this, 16)));
            VoiceWaveView wave = new VoiceWaveView(this, mine ? Color.WHITE : Ui.GREEN_DARK);
            LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(Ui.dp(this, 26), Ui.dp(this, 16));
            wlp.leftMargin = Ui.dp(this, 6);
            ab.addView(wave, wlp);
            TextView label = Ui.text(this, (dur > 0 ? dur + "″" : "语音"), 12, ink, true);
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            tlp.leftMargin = Ui.dp(this, 5);
            ab.addView(label, tlp);
            if (!transcript.isEmpty()) {
                TextView tr = Ui.text(this, transcript, 12.5f, sub, false);
                tr.setMaxLines(2);
                tr.setEllipsize(android.text.TextUtils.TruncateAt.END);
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                rlp.leftMargin = Ui.dp(this, 8);
                tr.setMaxWidth(Ui.dp(this, 150));
                ab.addView(tr, rlp);
            }
            ab.setOnClickListener(v -> {
                boolean on = playAudio(m, play);
                if (playingWave != null && playingWave != wave) playingWave.setPlaying(false);
                wave.setPlaying(on);
                playingWave = on ? wave : null;
            });
            bubble.removeAllViews();
            bubble.setPadding(Ui.dp(this, 13), Ui.dp(this, 9), Ui.dp(this, 13), Ui.dp(this, 9));
            bubble.addView(ab, Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        } else if (type.equals("video")) {
            FrameLayout vid = new FrameLayout(this);
            vid.setBackground(Ui.shape(0xFF16241D, Ui.dp(this, 10)));
            ImageView thumb = new ImageView(this);
            thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
            thumb.setClipToOutline(true);
            String local = m.optString("local", "");
            String posterPath = m.optString("poster_path", "");
            String posterUrl = posterField(m);
            if (!posterPath.isEmpty() && new File(posterPath).exists()) {
                Bitmap pb = android.graphics.BitmapFactory.decodeFile(posterPath);
                if (pb != null) thumb.setImageBitmap(pb);
            } else if (!local.isEmpty()) {
                final ImageView tv = thumb;
                VideoPosters.frameAsync(this, local, tv::setImageBitmap);
            } else {
                final ImageView tv = thumb;
                final String src = videoSource(m);
                if (!src.isEmpty()) VideoPosters.frameAsync(this, src, tv::setImageBitmap);
                else if (!posterUrl.isEmpty()) loadImageInto(thumb, posterUrl);
            }
            vid.addView(thumb, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            LineIcon play = new LineIcon(this); play.setMode(LineIcon.PLAY); play.setIconColor(Color.WHITE);
            vid.addView(play, new FrameLayout.LayoutParams(Ui.dp(this, 40), Ui.dp(this, 40), Gravity.CENTER));
            TextView dur = Ui.text(this, "视频", 10.5f, Color.WHITE, false);
            dur.setPadding(Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 4));
            vid.addView(dur, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.START));
            bubble.addView(vid, Ui.lp(Ui.dp(this, 210), Ui.dp(this, 132)));
            vid.setOnClickListener(v -> openVideo(m));
        } else if (type.equals("card")) {
            final JSONObject cardData = m.optJSONObject("card");
            boolean groupCard = cardData != null && "group".equals(cardData.optString("kind"));
            String cname = cardData == null ? "" : cardData.optString("name", "");
            if (cname.isEmpty()) cname = groupCard ? "群名片" : "个人名片";
            String cdesc = cardData == null ? "" : cardData.optString("desc", "");
            String ctype = groupCard ? "群名片" : "个人名片";
            int ccount = cardData == null ? 0 : cardData.optInt("count", 0);

            bubble.removeAllViews();
            bubble.setBackground(Ui.stroke(Ui.WHITE, Ui.dp(this, 16), Ui.LINE, 1));
            bubble.setPadding(0, 0, 0, 0);

            LinearLayout cc = Ui.column(this);
            cc.setBackground(Ui.topShape(0, Ui.dp(this, 16)));
            cc.setPadding(Ui.dp(this, 14), Ui.dp(this, 13), Ui.dp(this, 14), Ui.dp(this, 12));

            LinearLayout top = Ui.row(this);
            top.setGravity(Gravity.CENTER_VERTICAL);

            FrameLayout cav = new FrameLayout(this);
            cav.setBackground(Ui.shape(palette(cardData == null ? 0 : cardData.optInt("id", 0)),
                    Ui.dp(this, groupCard ? 13 : 22)));
            TextView cl = Ui.text(this, cname.substring(0, 1), 16, Color.WHITE, true);
            cl.setGravity(Gravity.CENTER);
            cav.addView(cl, new FrameLayout.LayoutParams(-1, -1));
            String curl = cardData == null ? "" : cardData.optString("avatar", "");
            if (!curl.isEmpty()) {
                ImageView cimg = new ImageView(this);
                cimg.setScaleType(ImageView.ScaleType.CENTER_CROP);
                cimg.setClipToOutline(true);
                cav.addView(cimg, new FrameLayout.LayoutParams(-1, -1));
                ImageLoader.load(curl, cimg);
            }

            LinearLayout txt = Ui.column(this);
            cname = cname;
            TextView cnameView = Ui.text(this, cname, 15.5f, Ui.INK, true);
            cnameView.setIncludeFontPadding(false);
            cnameView.setSingleLine(true);
            cnameView.setEllipsize(android.text.TextUtils.TruncateAt.END);
            txt.addView(cnameView);
            String sub = ctype + (ccount > 0 ? " · " + ccount + " 人" : "");
            TextView csub = Ui.text(this, sub, 11, Ui.MUTED, false);
            csub.setIncludeFontPadding(false);
            csub.setSingleLine(true);
            txt.addView(csub, Ui.lp(-2, -2));
            TextView chev = Ui.text(this, "›", 19, Ui.MUTED, false);
            chev.setGravity(Gravity.CENTER);

            LinearLayout.LayoutParams avlp = Ui.lp(Ui.dp(this, 44), Ui.dp(this, 44));
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, -2, 1f);
            tlp.leftMargin = Ui.dp(this, 11);
            top.addView(cav, avlp);
            top.addView(txt, tlp);
            top.addView(chev, Ui.lp(Ui.dp(this, 16), Ui.dp(this, 24)));
            cc.addView(top, Ui.lp(-1, -2));

            if (!cdesc.isEmpty()) {
                TextView cdescView = Ui.text(this, cdesc, 11.5f, Ui.MUTED, false);
                cdescView.setMaxLines(2);
                cdescView.setEllipsize(android.text.TextUtils.TruncateAt.END);
                LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(-1, -2);
                dlp.topMargin = Ui.dp(this, 10);
                cc.addView(cdescView, dlp);
            }
            bubble.addView(cc, Ui.lp(Ui.dp(this, 236), -2));

            View div = new View(this);
            div.setBackgroundColor(Ui.LINE);
            bubble.addView(div, Ui.lp(Ui.dp(this, 236), 1));

            LinearLayout foot = Ui.row(this);
            foot.setGravity(Gravity.CENTER_VERTICAL);
            foot.setPadding(Ui.dp(this, 14), 0, Ui.dp(this, 14), 0);
            TextView go = Ui.text(this, groupCard ? "查看群资料" : "查看资料", 12.5f, Ui.GREEN, true);
            TextView gchev = Ui.text(this, "›", 15, Ui.GREEN, true);
            gchev.setGravity(Gravity.CENTER);
            foot.addView(go, new LinearLayout.LayoutParams(0, -2, 1f));
            foot.addView(gchev, Ui.lp(Ui.dp(this, 14), Ui.dp(this, 20)));
            bubble.addView(foot, Ui.lp(Ui.dp(this, 236), Ui.dp(this, 36)));

            bubble.setOnClickListener(v -> { if (cardData != null) showCardDetail(cardData); });
        } else if (type.equals("file")) {
            bubble.removeAllViews();
            bubble.setBackground(Ui.stroke(Ui.WHITE, Ui.dp(this, 16), Ui.LINE, 1));
            bubble.setPadding(0, 0, 0, 0);
            JSONObject fd = m.optJSONObject("file");
            String fname = fd == null ? "文件" : fd.optString("name", "文件");
            long fsize = fd == null ? 0 : fd.optLong("size", 0);
            String fsizeText = fsize >= 1048576 ? String.format("%.1f MB", fsize / 1048576.0)
                              : (fsize >= 1024 ? String.format("%.0f KB", fsize / 1024.0) : fsize + " B");
            LinearLayout frow = Ui.row(this);
            frow.setGravity(Gravity.CENTER_VERTICAL);
            frow.setPadding(Ui.dp(this, 13), Ui.dp(this, 13), Ui.dp(this, 13), Ui.dp(this, 13));
            FrameLayout ib = new FrameLayout(this);
            ib.setBackground(Ui.shape(0xFFEDE7FF, Ui.dp(this, 11)));
            LineIcon doc = new LineIcon(this); doc.setMode(LineIcon.DOC); doc.setIconColor(Ui.GREEN_DARK);
            ib.addView(doc, new FrameLayout.LayoutParams(Ui.dp(this, 22), Ui.dp(this, 22), Gravity.CENTER));
            frow.addView(ib, Ui.lp(Ui.dp(this, 38), Ui.dp(this, 38)));
            LinearLayout fcol = Ui.column(this);
            TextView nm = Ui.text(this, fname, 13.5f, Ui.INK, true);
            nm.setSingleLine(true);
            nm.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
            fcol.addView(nm);
            fcol.addView(Ui.text(this, fsizeText, 11, Ui.MUTED, false));
            LinearLayout.LayoutParams clp = Ui.lp(0, -2, 1f);
            clp.leftMargin = Ui.dp(this, 10);
            frow.addView(fcol, clp);
            boolean gone = m.optBoolean("expired", false);
            View tail;
            if (gone) {
                TextView bang = Ui.text(this, "!", 13, 0xFFFFFFFF, true);
                bang.setGravity(Gravity.CENTER);
                bang.setBackground(Ui.shape(0xFFD93530, Ui.dp(this, 11)));
                tail = bang;
            } else {
                TextView ic = MIcon.make(this, "arrow.down.circle", 20, Ui.GREEN);
                ic.setGravity(Gravity.CENTER);
                tail = ic;
            }
            frow.addView(tail, Ui.lp(Ui.dp(this, 24), Ui.dp(this, 24)));
            bubble.addView(frow, Ui.lp(Ui.dp(this, 236), Ui.dp(this, 64)));
            final String furl = fd == null ? "" : Api.withShare(fd.optString("url", ""));
            final boolean isGone = gone;
            frow.setOnClickListener(v -> {
                if (isGone) {
                    new AlertDialog.Builder(this)
                            .setTitle("文件已过期")
                            .setMessage("这个文件在服务器上的保留期已过，无法再次下载")
                            .setPositiveButton("知道了", null)
                            .show();
                    return;
                }
                if (furl.isEmpty()) return;
                downloadFile(furl, fname, m);
            });
        } else if (type.equals("dice")) {
            String face = "⚀⚁⚂⚃⚄⚅";
            int n = Math.max(1, Math.min(6, m.optInt("dice", m.optInt("content", 1))));
            TextView die = Ui.text(this, String.valueOf(face.charAt(n - 1)), 46, Ui.INK, false);
            die.setGravity(Gravity.CENTER);
            die.setPadding(Ui.dp(this, 6), 0, Ui.dp(this, 6), 0);
            bubble.addView(die, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            TextView info = Ui.text(this, "掷出了 " + n + " 点", 10, Ui.MUTED, false);
            info.setGravity(Gravity.CENTER);
            bubble.addView(info, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        } else if (type.equals("poll")) {
            bubble.removeAllViews();
            bubble.setBackground(Ui.shape(0xFFFFFFFF, Ui.dp(this, 14)));
            TextView head = Ui.title(this, "群投票 · " + m.optString("content", ""), 13);
            bubble.addView(head, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            JSONArray opts = m.optJSONArray("options");
            if (opts != null) for (int i = 0; i < opts.length(); i++) {
                TextView o = Ui.text(this, "○  " + opts.optString(i), 12, Ui.INK, false);
                o.setPadding(0, Ui.dp(this, 6), 0, 0);
                bubble.addView(o, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            }
        } else if (type.equals("todo") || type.equals("chain") || type.equals("system")) {
            bubble.removeAllViews();
            bubble.setBackground(Ui.shape(0xFFFFFFFF, Ui.dp(this, 14)));
            String tag = type.equals("todo") ? "群待办" : type.equals("chain") ? "@接龙" : "系统消息";
            bubble.addView(Ui.text(this, tag, 10, Ui.GREEN_DARK, true), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            TextView body = Ui.text(this, m.optString("content", ""), 13, Ui.INK, false);
            body.setPadding(0, Ui.dp(this, 4), 0, 0);
            bubble.addView(body, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        } else {
            final String fullText = m.optString("content", "");
            String idRaw = m.optString("id", "");
            final String mid = idRaw.isEmpty() ? ("h" + fullText.hashCode()) : idRaw;
            /* 译过且当前看译文时，气泡里直接放译文 */
            String cachedTr = Translator.cached(mid);
            boolean busyTr = Translator.isTranslating(mid);
            boolean translated = cachedTr != null && !Translator.showingOrg(mid);
            final String shownFull = busyTr ? "" : (translated ? cachedTr : fullText);
            /* 超过 100 字自动收起，点“展开”看全文；几千字的消息直接排版会把界面卡死 */
            boolean longText = shownFull.length() > 100;
            boolean expanded = longText && expandedIds.contains(mid);
            String text = (longText && !expanded) ? foldText(shownFull) : shownFull;
            TextView body = Ui.text(this, text, 15, mine ? Ui.BUBBLE_INK_ME : Ui.BUBBLE_INK_OTHER, false);
            int cap = Math.min(Ui.dp(this, 280), getResources().getDisplayMetrics().widthPixels - Ui.dp(this, 112));
            if (cap < Ui.dp(this, 80)) cap = Ui.dp(this, 280);
            body.setMaxWidth(cap);
            body.setTextIsSelectable(true);
            applyMentionStyle(body, text);
            if (longText && !expanded) {
                body.setTextIsSelectable(false);
            }
            /* 自己算宽度：靠 wrap_content 测量时容易被挤成每行两三个字的窄条 */
            try {
                if (!text.isEmpty()) {
                    TextPaint tp = body.getPaint();
                    StaticLayout sl = StaticLayout.Builder
                            .obtain(text, 0, text.length(), tp, cap)
                            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                            .setLineSpacing(0f, 1f)
                            .build();
                    int need = 0;
                    for (int i = 0; i < sl.getLineCount(); i++) {
                        need = Math.max(need, (int) Math.ceil(sl.getLineWidth(i)));
                    }
                    need = Math.min(need, cap);
                    body.setWidth(Math.max(need, Ui.dp(this, 24)));
                }
            } catch (Exception ignored) {}
            bubble.addView(body, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            if (busyTr) {
                /* 翻译期间气泡里转圈，译完再换成文字 */
                body.setVisibility(View.GONE);
                LinearLayout loadRow = Ui.row(this);
                loadRow.setGravity(Gravity.CENTER_VERTICAL);
                android.widget.ProgressBar spin = new android.widget.ProgressBar(this);
                spin.setIndeterminate(true);
                spin.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(mine ? Color.WHITE : Ui.GREEN));
                loadRow.addView(spin, Ui.lp(Ui.dp(this, 18), Ui.dp(this, 18)));
                TextView hint = Ui.text(this, "翻译中", 12.5f, mine ? 0xCCFFFFFF : Ui.MUTED, false);
                LinearLayout.LayoutParams hlp2 = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                hlp2.leftMargin = Ui.dp(this, 8);
                loadRow.addView(hint, hlp2);
                bubble.addView(loadRow, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            }
            if (longText && !busyTr) {
                TextView more = Ui.text(this, expanded ? "收起" : "展开", 11.5f, mine ? Ui.BUBBLE_INK_ME : Ui.GREEN_DARK, true);
                more.setPadding(0, Ui.dp(this, 6), 0, 0);
                more.setOnClickListener(v -> {
                    if (expandedIds.contains(mid)) expandedIds.remove(mid); else expandedIds.add(mid);
                    int keepY = scroll == null ? 0 : scroll.getScrollY();
                    suppressScroll = true;
                    renderMessages();
                    if (scroll != null) scroll.post(() -> { scroll.scrollTo(0, keepY); suppressScroll = false; });
                    else suppressScroll = false;
                });
                bubble.addView(more, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            }
        }

        if (!type.equals("image") && !type.equals("video") && !type.equals("file")
                && !type.equals("card") && !type.equals("poll") && !type.equals("audio")) {
            String idForTr = m.optString("id", "");
            String trKey = idForTr.isEmpty() ? ("h" + m.optString("content", "").hashCode()) : idForTr;
            if (!m.optBoolean("recalled", false) && Translator.cached(trKey) != null
                    && !Translator.showingOrg(trKey)) {
                TextView mark = Ui.text(this, "已翻译", 9.5f, mine ? 0xCCFFFFFF : Ui.MUTED, false);
                mark.setPadding(0, Ui.dp(this, 3), 0, 0);
                mark.setOnClickListener(v -> { Translator.setShowOrg(trKey, true); renderMessages(); });
                bubble.addView(mark, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            }
        }

        if (m.optBoolean("edited", false)) {
            TextView edited = Ui.text(this, "已修改", 9.5f, mine ? Ui.BUBBLE_INK_ME : Ui.MUTED, false);
            edited.setPadding(0, Ui.dp(this, 2), 0, 0);
            bubble.addView(edited, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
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

        /* col 是竖向 LinearLayout，默认子宽是 MATCH_PARENT，必须显式给 WRAP_CONTENT，否则气泡被拉满整行 */
        col.addView(bubble, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        String status = m.optString("status", "");
        if (mine) {
            View receipt = buildReceipt(m, status);
            if (receipt != null) col.addView(receipt);
        }
        /* col 要给足宽度，否则气泡内文本没有可换行的空间 */
        col.setGravity(mine ? Gravity.END : Gravity.START);
        row.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (mine && showAvatar) {
            LinearLayout.LayoutParams alp = Ui.lp(Ui.dp(this, 34), Ui.dp(this, 34));
            alp.leftMargin = Ui.dp(this, 6);
            row.addView(avatar(m), alp);
        }

        /* 气泡左滑 = 引用（拖动跟随，超过 42dp 松手触发） */
        final FrameLayout slideWrap = new FrameLayout(this);
        slideWrap.setClipChildren(false);
        final TextView quoteHint = Ui.text(this, "❝ 引用", 11, Ui.GREEN, true);
        quoteHint.setAlpha(0f);
        FrameLayout.LayoutParams hlp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.gravity = Gravity.RIGHT | Gravity.CENTER_VERTICAL;
        hlp.rightMargin = Ui.dp(this, 18);
        final float[] startX = new float[1];
        final float[] startY = new float[1];
        final boolean[] armed = new boolean[1];
        final boolean[] sliding = new boolean[1];
        /* 手势统一由 GestureDetector 接管：长按出菜单、点击播视频、横拖引用 */
        final android.view.GestureDetector detector = new android.view.GestureDetector(this,
                new android.view.GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onDown(android.view.MotionEvent e) { return true; }
            @Override public void onLongPress(android.view.MotionEvent e) { messageMenu(m, bubble); }
            @Override public boolean onSingleTapUp(android.view.MotionEvent e) {
                if (type.equals("video")) { openVideo(m); return true; }
                return false;
            }
        });
        bubble.setOnTouchListener((v, e) -> {
            detector.onTouchEvent(e);
            switch (e.getActionMasked()) {
                case android.view.MotionEvent.ACTION_DOWN:
                    startX[0] = e.getRawX();
                    startY[0] = e.getRawY();
                    armed[0] = false;
                    sliding[0] = false;
                    return true;
                case android.view.MotionEvent.ACTION_MOVE: {
                    float dx = e.getRawX() - startX[0];
                    float dy = e.getRawY() - startY[0];
                    if (!sliding[0] && Math.abs(dx) > Ui.dp(this, 8) && Math.abs(dx) > Math.abs(dy) * 1.2f) {
                        sliding[0] = true;
                        /* 确认是横拖才拦住父级，否则竖向滚动照常 */
                        v.getParent().requestDisallowInterceptTouchEvent(true);
                    }
                    if (sliding[0]) {
                        float offset = Math.max(-Ui.dp(this, 82), Math.min(0, dx));
                        row.setTranslationX(offset);
                        armed[0] = offset < -Ui.dp(this, 42);
                        quoteHint.setText(armed[0] ? "❝ 松手引用" : "❝ 引用");
                        quoteHint.setAlpha(Math.min(1f, -offset / (float) Ui.dp(this, 40)));
                    }
                    break;
                }
                case android.view.MotionEvent.ACTION_UP:
                case android.view.MotionEvent.ACTION_CANCEL: {
                    row.animate().translationX(0).setDuration(240).start();
                    quoteHint.animate().alpha(0f).setDuration(180).start();
                    if (sliding[0]) {
                        boolean fire = armed[0] && e.getActionMasked() == android.view.MotionEvent.ACTION_UP;
                        sliding[0] = false;
                        if (fire) {
                            v.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);
                            setQuote(m);
                            input.requestFocus();
                            android.view.inputmethod.InputMethodManager imm = (android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
                            if (imm != null) imm.showSoftInput(input, android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT);
                        }
                        return true;
                    }
                    break;
                }
            }
            return true;
        });
        row.setOnLongClickListener(v -> { messageMenu(m, bubble); return true; });
        bubble.setOnLongClickListener(v -> { messageMenu(m, bubble); return true; });

        slideWrap.addView(row, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        slideWrap.addView(quoteHint, hlp);
        slideWrap.setTag(m.optString("id", ""));
        return slideWrap;
    }

    /** 点头像弹资料卡：头像、名字、签名、UID、加好友 */
    private void showUserCard(int uid, String name) {
        if (uid <= 0 || uid == App.myId()) return;
        final android.app.Dialog sheet = new android.app.Dialog(this);
        sheet.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(Ui.topShape(Ui.WHITE, Ui.dp(this, 24)));
        box.setPadding(Ui.dp(this, 20), Ui.dp(this, 22), Ui.dp(this, 20), Ui.dp(this, 20));

        // 封面：头像模糊铺底 + 主色叠加，头像压在封面下沿
        FrameLayout header = new FrameLayout(this);
        FrameLayout cover = new FrameLayout(this);
        cover.setBackground(Ui.shape(Ui.BUBBLE_ME, Ui.dp(this, 18)));
        cover.setClipToOutline(true);
        final ImageView coverPhoto = new ImageView(this);
        coverPhoto.setScaleType(ImageView.ScaleType.CENTER_CROP);
        cover.addView(coverPhoto, new FrameLayout.LayoutParams(-1, -1));
        View coverTint = new View(this);
        coverTint.setBackgroundColor(0x666D4CC8);
        cover.addView(coverTint, new FrameLayout.LayoutParams(-1, -1));
        header.addView(cover, new FrameLayout.LayoutParams(-1, Ui.dp(this, 96)));

        FrameLayout ring = new FrameLayout(this);
        ring.setBackground(Ui.shape(0xFFFFFFFF, Ui.dp(this, 40)));
        TextView initial = Ui.text(this, name == null || name.isEmpty() ? "?" : name.substring(0, 1), 22, Color.WHITE, true);
        initial.setGravity(Gravity.CENTER);
        ring.addView(initial, new FrameLayout.LayoutParams(-1, -1));
        final CircleImageView av = new CircleImageView(this);
        av.setBackground(Ui.shape(palette(uid), Ui.dp(this, 36)));
        ring.addView(av, new FrameLayout.LayoutParams(-1, -1));
        String cardAvatar = Avatars.of(uid);
        if (!cardAvatar.isEmpty()) {
            ImageLoader.load(cardAvatar, av);
            ImageLoader.loadBlurred(cardAvatar, coverPhoto);
        }
        FrameLayout.LayoutParams ringLp = new FrameLayout.LayoutParams(Ui.dp(this, 76), Ui.dp(this, 76));
        ringLp.gravity = Gravity.CENTER_HORIZONTAL;
        ringLp.topMargin = Ui.dp(this, 60);
        header.addView(ring, ringLp);

        final TextView nameView = Ui.text(this, name == null ? "" : name, 17, Ui.INK, true);
        nameView.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams nlp = new FrameLayout.LayoutParams(-1, -2);
        nlp.topMargin = Ui.dp(this, 142);
        header.addView(nameView, nlp);

        final TextView signView = Ui.text(this, "加载中…", 12, Ui.MUTED, false);
        signView.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams slp = new FrameLayout.LayoutParams(-1, -2);
        slp.topMargin = Ui.dp(this, 168);
        header.addView(signView, slp);

        TextView uidView = Ui.text(this, "UID " + uid, 11, Ui.MUTED, false);
        uidView.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams ulp = new FrameLayout.LayoutParams(-1, -2);
        ulp.topMargin = Ui.dp(this, 190);
        header.addView(uidView, ulp);

        box.addView(header, Ui.lp(-1, Ui.dp(this, 214)));

        LinearLayout actions = Ui.row(this);
        LinearLayout.LayoutParams alp = Ui.lp(-1, -2);
        alp.topMargin = Ui.dp(this, 18);
        box.addView(actions, alp);
        TextView open = Ui.text(this, "查看主页", 13, Ui.INK, true);
        open.setGravity(Gravity.CENTER);
        open.setBackground(Ui.ripple(Ui.SOFT, Ui.dp(this, 12)));
        actions.addView(open, Ui.lp(0, Ui.dp(this, 44), 1f));
        open.setOnClickListener(v -> {
            sheet.dismiss();
            startActivity(new Intent(this, ProfileActivity.class).putExtra("uid", uid));
        });
        TextView addFriend = Ui.text(this, "加好友", 13, Ui.GREEN, true);
        addFriend.setGravity(Gravity.CENTER);
        addFriend.setBackground(Ui.ripple(Ui.SOFT, Ui.dp(this, 12)));
        LinearLayout.LayoutParams aflp = Ui.lp(0, Ui.dp(this, 44), 1f);
        aflp.leftMargin = Ui.dp(this, 10);
        actions.addView(addFriend, aflp);
        addFriend.setOnClickListener(v -> {
            JSONObject body = new JSONObject();
            try { body.put("to", uid); body.put("msg", "来自群聊的好友请求"); } catch (Exception ignored) {}
            Api.post("/friend_req", body, (json, error) -> {
                if (error != null || json == null || !Api.ok(json)) {
                    ToastCompat.show(this, Api.error(json, "好友请求发送失败"));
                    return;
                }
                ToastCompat.show(this, "好友请求已发送");
                sheet.dismiss();
            });
        });

        sheet.setContentView(box);
        android.view.Window w = sheet.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
            w.setGravity(Gravity.BOTTOM);
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            w.setDimAmount(0.3f);
            w.addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        }
        sheet.show();

        Api.get("/profile?id=" + uid, (json, error) -> {
            if (json == null) return;
            JSONObject u = Api.obj(json, "user");
            if (u == null) return;
            String realName = u.optString("name", name);
            nameView.setText(realName);
            String sign = u.optString("signature", "");
            signView.setText(sign.isEmpty() ? "这个人很懒，什么都没写" : sign);
            String url = u.optString("avatar", "");
            if (!url.isEmpty()) {
                ImageLoader.load(url, av);
                ImageLoader.loadBlurred(url, coverPhoto);
                initial.setVisibility(View.GONE);
            }
        });
    }

    /** 已读回执：私聊=对方头像+已读；群聊=已读人头像一排，全员读完补「全部已读」 */
    private View buildReceipt(final JSONObject m, String status) {
        if (status.equals("failed")) {
            TextView r = Ui.text(this, "发送失败 · 点按重试", 9.5f, Ui.DANGER, false);
            r.setGravity(Gravity.END);
            r.setPadding(0, Ui.dp(this, 2), Ui.dp(this, 2), 0);
            r.setOnClickListener(v -> retry(m));
            return r;
        }
        if (status.equals("sending")) {
            TextView r = Ui.text(this, "发送中…", 9.5f, Ui.MUTED, false);
            r.setGravity(Gravity.END);
            r.setPadding(0, Ui.dp(this, 2), Ui.dp(this, 2), 0);
            return r;
        }
        JSONArray readers = readersOf(m);
        int n = readers == null ? 0 : readers.length();
        boolean read = m.optBoolean("read", false) || n > 0;
        if (gid <= 0) {
            /* 私信：气泡下面一个对号 —— 未读是单勾，读过之后这个勾变成双勾样式（矢量画的，不是两个字符） */
            View tick = new TickView(this, read);
            tick.setOnClickListener(v -> showReadStatus(m));
            return tick;
        }
        if (!read) return null;

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.HORIZONTAL);
        box.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
        box.setPadding(0, Ui.dp(this, 3), Ui.dp(this, 2), 0);

        int shown = 0;
        for (int i = 0; i < n && shown < 4; i++) {
            JSONObject r = readers.optJSONObject(i);
            if (r == null) continue;
            int uid = r.optInt("uid", 0);
            if (uid == App.myId()) continue;
            View av = miniAvatar(uid, r.optString("name", ""), 14);
            LinearLayout.LayoutParams alp = Ui.lp(Ui.dp(this, 14), Ui.dp(this, 14));
            if (shown > 0) alp.leftMargin = Ui.dp(this, -4);
            box.addView(av, alp);
            shown++;
        }
        final JSONObject msgRef = m;
        TextView t = Ui.text(this, "", 9.5f, Ui.MUTED, false);
        t.setPadding(Ui.dp(this, 3), 0, 0, 0);
        t.setOnClickListener(v -> showReadStatus(msgRef));
        box.setOnClickListener(v -> showReadStatus(msgRef));
        /* 头像重叠成一排，后面跟「· 已读」，让人知道这排头像是干什么的 */
        if (shown > 0) t.setText(allReadInGroup(m, n) ? "· 全部已读" : "· 已读");
        else t.setText("· 已读");
        box.addView(t);
        return box;
    }

    /** 已读名单：服务端给 readers=[{uid,name}] 就用它，只给 read_by=[uid] 就用本地群成员补名字 */
    private JSONArray readersOf(JSONObject m) {
        JSONArray direct = m.optJSONArray("readers");
        if (direct != null && direct.length() > 0) return direct;
        JSONArray by = m.optJSONArray("read_by");
        JSONArray out = new JSONArray();
        if (by == null) return out;
        int me = App.myId();
        JSONObject g = GroupCache.get(gid);
        JSONArray mem = g == null ? null : g.optJSONArray("members");
        for (int i = 0; i < by.length(); i++) {
            int uid = by.optInt(i, 0);
            if (uid <= 0 || uid == me) continue;
            String nm = "";
            if (mem != null) {
                for (int j = 0; j < mem.length(); j++) {
                    JSONObject x = mem.optJSONObject(j);
                    if (x != null && x.optInt("uid", 0) == uid) { nm = x.optString("name", ""); break; }
                }
            }
            JSONObject o = new JSONObject();
            try { o.put("uid", uid); o.put("name", nm); } catch (Exception ignored) {}
            out.put(o);
        }
        return out;
    }

    /** 点已读回执：谁读了、谁没读 */
    private void showReadStatus(JSONObject m) {
        JSONArray readers = readersOf(m);
        java.util.HashSet<Integer> readSet = new java.util.HashSet<>();
        StringBuilder readNames = new StringBuilder();
        for (int i = 0; i < readers.length(); i++) {
            JSONObject r = readers.optJSONObject(i);
            if (r == null) continue;
            int uid = r.optInt("uid", 0);
            if (uid <= 0) continue;
            readSet.add(uid);
            if (readNames.length() > 0) readNames.append("、");
            String nm = r.optString("name", "");
            readNames.append(nm.isEmpty() ? ("用户" + uid) : nm);
        }
        StringBuilder unreadNames = new StringBuilder();
        JSONObject g = GroupCache.get(gid);
        JSONArray mem = g == null ? null : g.optJSONArray("members");
        int me = App.myId();
        if (mem != null) {
            for (int i = 0; i < mem.length(); i++) {
                JSONObject x = mem.optJSONObject(i);
                if (x == null) continue;
                int uid = x.optInt("uid", 0);
                if (uid <= 0 || uid == me || readSet.contains(uid)) continue;
                if (unreadNames.length() > 0) unreadNames.append("、");
                String nm = x.optString("name", "");
                unreadNames.append(nm.isEmpty() ? ("用户" + uid) : nm);
            }
        }
        StringBuilder body = new StringBuilder();
        body.append("已读 ").append(readSet.size()).append(" 人");
        if (readNames.length() > 0) body.append("\n").append(readNames);
        body.append("\n\n未读 ");
        if (unreadNames.length() == 0) body.append("0 人（全部读完）");
        else body.append("\n").append(unreadNames);
        new AlertDialog.Builder(this)
                .setTitle("这条消息的已读情况")
                .setMessage(body.toString())
                .setPositiveButton("知道了", null)
                .show();
    }

    /** 群成员（去掉自己）全部读过才算「全部已读」 */
    private boolean allReadInGroup(JSONObject m, int readers) {
        if (m.optBoolean("read_all", false)) return true;
        if (readers <= 0) return false;
        JSONObject g = GroupCache.get(gid);
        if (g == null) return false;
        JSONArray mem = g.optJSONArray("members");
        if (mem == null) return false;
        int total = 0, me = App.myId();
        for (int i = 0; i < mem.length(); i++) {
            JSONObject x = mem.optJSONObject(i);
            if (x != null && x.optInt("uid", 0) != me) total++;
        }
        return total > 0 && readers >= total;
    }

    /** 已读小头像：白边圆形，无图时用首字母色块 */
    private View miniAvatar(int uid, String name, int sizeDp) {
        int sz = Ui.dp(this, sizeDp);
        final FrameLayout f = new FrameLayout(this);
        f.setBackground(Ui.shape(0xFFFFFFFF, sz / 2f));
        int pad = Ui.dp(this, 1);
        f.setPadding(pad, pad, pad, pad);
        String nm = name == null ? "" : name.trim();
        TextView t = Ui.text(this, nm.isEmpty() ? "?" : nm.substring(0, 1), sizeDp * 0.5f, Color.WHITE, true);
        t.setGravity(Gravity.CENTER);
        t.setBackground(Ui.shape(palette(uid), sz / 2f));
        f.addView(t, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        String url = Avatars.of(uid);
        if (!url.trim().isEmpty()) {
            ImageView pic = new ImageView(this);
            pic.setScaleType(ImageView.ScaleType.CENTER_CROP);
            pic.setOutlineProvider(new android.view.ViewOutlineProvider() {
                @Override public void getOutline(android.view.View v, android.graphics.Outline o) {
                    o.setOval(0, 0, v.getWidth(), v.getHeight());
                }
            });
            pic.setClipToOutline(true);
            f.addView(pic, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            ImageLoader.load(url, pic);
        }
        return f;
    }

    private View avatar(JSONObject m) {
        String n = m.optBoolean("mine") ? App.myName() : m.optString("from_name", titleName);
        FrameLayout f = new FrameLayout(this);
        f.setBackground(Ui.shape(palette(m.optInt("from", peer)), Ui.dp(this, 999)));
        TextView t = Ui.text(this, (n.isEmpty() ? "O" : n.substring(0, 1)), 14, Color.WHITE, true);
        t.setGravity(Gravity.CENTER);
        f.addView(t, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        final int uid = m.optBoolean("mine") ? App.myId() : m.optInt("from", 0);
        /* 群消息里的 avatar 不可信：服务端会把群头像塞进来，于是所有人都变成同一张。
           一律按 uid 查本地头像表，自己用登录资料里的头像。 */
        String raw = m.optBoolean("mine") ? App.myAvatar() : "";
        if (raw.trim().isEmpty()) raw = Avatars.of(uid);
        if (raw.trim().isEmpty() && gid <= 0) raw = m.optString("avatar", "");
        if (!raw.trim().isEmpty()) {
            ImageView pic = new ImageView(this);
            pic.setScaleType(ImageView.ScaleType.CENTER_CROP);
            pic.setOutlineProvider(new android.view.ViewOutlineProvider() {
                @Override public void getOutline(android.view.View v, android.graphics.Outline o) {
                    o.setOval(0, 0, v.getWidth(), v.getHeight());
                }
            });
            pic.setClipToOutline(true);
            f.addView(pic, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            ImageLoader.load(raw, pic);
        }
        f.setOnClickListener(v -> showUserCard(uid, n));
        return f;
    }

    private int palette(int seed) {
        int[] c = {0xFF3D8BFF, 0xFF12B76A, 0xFFF79009, 0xFF7A5AF8, 0xFFEE6A5F};
        return c[Math.abs(seed) % c.length];
    }

    /** 消息里的视频地址（字符串或对象都认） */
    private String videoSource(JSONObject m) {
        Object v = m.opt("video");
        String s = "";
        if (v instanceof String) s = (String) v;
        else if (v instanceof JSONObject) {
            JSONObject o = (JSONObject) v;
            s = o.optString("url", o.optString("src", ""));
        }
        if (s.isEmpty()) s = m.optString("video_url", "");
        if (s.isEmpty()) return "";
        return s.startsWith("http") ? s : Config.ORIGIN + (s.startsWith("/") ? s : "/" + s);
    }

    private String posterField(JSONObject m) {
        String p = m.optString("poster", "");
        if (p.isEmpty()) p = m.optString("thumb", "");
        Object v = m.opt("video");
        if (p.isEmpty() && v instanceof JSONObject) {
            JSONObject o = (JSONObject) v;
            p = o.optString("poster", o.optString("thumb", o.optString("cover", "")));
        }
        if (p.isEmpty()) return "";
        return p.startsWith("http") ? p : Config.ORIGIN + (p.startsWith("/") ? p : "/" + p);
    }

    private void loadImageInto(final ImageView iv, final String url) {
        new Thread(() -> {
            try {
                java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL(url).openConnection();
                c.setConnectTimeout(10000);
                c.setReadTimeout(15000);
                java.io.InputStream is = c.getInputStream();
                Bitmap b = android.graphics.BitmapFactory.decodeStream(is);
                is.close();
                c.disconnect();
                if (b != null) runOnUiThread(() -> iv.setImageBitmap(b));
            } catch (Throwable ignored) { }
        }).start();
    }

    /** 视频发出去前先本地抽一帧，气泡立刻有封面 */
    private String makePosterFile(File video) {
        try {
            Bitmap pb = VideoPosters.frame(this, video.getAbsolutePath());
            if (pb == null) return "";
            File pf = new File(getCacheDir(), "poster_" + System.currentTimeMillis() + ".jpg");
            FileOutputStream fos = new FileOutputStream(pf);
            pb.compress(Bitmap.CompressFormat.JPEG, 88, fos);
            fos.close();
            return pf.getAbsolutePath();
        } catch (Throwable t) { return ""; }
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

    /** 图片气泡按原图比例排，最宽 220dp，最高 260dp，不再固定 210×170 把图压小 */
    private void sizeImage(ImageView img) {
        if (img.getDrawable() == null) return;
        int iw = img.getDrawable().getIntrinsicWidth();
        int ih = img.getDrawable().getIntrinsicHeight();
        if (iw <= 0 || ih <= 0) return;
        int maxW = Ui.dp(this, 220), maxH = Ui.dp(this, 260), minH = Ui.dp(this, 90);
        float ratio = (float) ih / (float) iw;
        int w2 = maxW, h2 = Math.round(maxW * ratio);
        if (h2 > maxH) { h2 = maxH; w2 = Math.round(maxH / ratio); }
        if (h2 < minH) { h2 = minH; }
        ViewGroup.LayoutParams lp = img.getLayoutParams();
        if (lp != null) { lp.width = w2; lp.height = h2; img.setLayoutParams(lp); }
    }

    private void openVideo(JSONObject m) {
        String local = m.optString("local", "");
        if (!local.isEmpty() && !new File(local).exists()) local = "";
        /* 视频地址可能落在 video / extra.video / content / url 任一处，逐个兜底 */
        String url = m.optString("video", "");
        if (url.isEmpty()) {
            JSONObject extra = m.optJSONObject("extra");
            if (extra != null) {
                url = extra.optString("video", "");
                if (url.isEmpty()) url = extra.optString("url", "");
            }
        }
        if (url.isEmpty()) url = m.optString("content", "");
        if (url.isEmpty()) url = m.optString("url", "");
        if (local.isEmpty() && url.isEmpty()) {
            ToastCompat.show(this, "这条视频没有可播放的地址");
            return;
        }
        Intent i = new Intent(this, VideoPlayerActivity.class);
        i.putExtra("url", local.isEmpty() ? url : local);
        if (!local.isEmpty() && !url.isEmpty()) i.putExtra("fallback", url);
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

    /** 多选删除：勾选多条，一次删掉（只删本机） */
    private void multiSelectDelete() {
        final Dialog d = new Dialog(this);
        LinearLayout box = Ui.column(this);
        box.setBackgroundColor(Ui.WHITE);
        box.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 10));
        TextView title = Ui.title(this, "多选删除", 15);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 0, 0, Ui.dp(this, 6));
        box.addView(title);

        final android.widget.ScrollView sv = new android.widget.ScrollView(this);
        LinearLayout list = Ui.column(this);
        sv.addView(list);
        box.addView(sv, Ui.lp(-1, Ui.dp(this, 320)));

        JSONArray all = MessageStore.load(peer, gid);
        final java.util.Set<String> picked = new java.util.HashSet<>();
        for (int i = 0; i < all.length(); i++) {
            JSONObject m = all.optJSONObject(i);
            if (m == null) continue;
            final String id = m.optString("id", "");
            String text = m.optString("content", "");
            if (text.isEmpty()) text = "[" + m.optString("type", "消息") + "]";
            final android.widget.CheckBox cb = new android.widget.CheckBox(this);
            cb.setText(text.length() > 24 ? text.substring(0, 24) + "…" : text);
            cb.setTextSize(13);
            cb.setPadding(Ui.dp(this, 14), Ui.dp(this, 6), Ui.dp(this, 14), Ui.dp(this, 6));
            cb.setOnCheckedChangeListener((v, checked) -> {
                if (checked) picked.add(id); else picked.remove(id);
            });
            list.addView(cb);
        }
        if (all.length() == 0) list.addView(Ui.text(this, "这里还没有消息", 13, Ui.MUTED, false));

        TextView del = Ui.text(this, "删除所选", 14, Color.WHITE, true);
        del.setGravity(Gravity.CENTER);
        del.setBackground(Ui.ripple(0xFFD93A3A, Ui.dp(this, 18)));
        LinearLayout.LayoutParams dlp = Ui.lp(-1, Ui.dp(this, 44));
        dlp.leftMargin = Ui.dp(this, 16);
        dlp.rightMargin = Ui.dp(this, 16);
        dlp.topMargin = Ui.dp(this, 10);
        box.addView(del, dlp);
        del.setOnClickListener(v -> {
            if (picked.isEmpty()) { ToastCompat.show(this, "先勾选要删的消息"); return; }
            for (String id : picked) MessageStore.remove(peer, gid, id);
            d.dismiss();
            renderMessages();
            ToastCompat.show(this, "已删除 " + picked.size() + " 条（仅本机）");
        });

        d.setContentView(box);
        d.show();
        android.view.Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout((int) (getResources().getDisplayMetrics().widthPixels * 0.9f),
                    android.view.WindowManager.LayoutParams.WRAP_CONTENT);
            w.setGravity(Gravity.CENTER);
        }
    }

    /** 转发：选一位好友，直接把这条消息的文字发过去 */
    private void forwardMessage(JSONObject m) {
        String text = m.optString("content", "");
        String fwdType = m.optString("type", "text");
        if (text.isEmpty() && "text".equals(fwdType)) { ToastCompat.show(this, "这条消息没有可转发的内容"); return; }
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
                    try {
                        body.put("to", uid);
                        body.put("content", text);
                        body.put("type", fwdType);
                        for (String k : new String[]{"image","video","audio","card","file","sticker_sid","sticker_url","sid","sticker_type"}) {
                            if (m.has(k) && m.opt(k) != null && !JSONObject.NULL.equals(m.opt(k))) body.put(k, m.opt(k));
                        }
                    } catch (Exception ignored) {}
                    Api.post("/send", body, (j2, e2) -> {
                        boolean ok = e2 == null && Api.ok(j2);
                        ToastCompat.show(this, ok ? "已转发" : "转发失败");
                        if (ok) {
                            JSONObject nm = MessageStore.make(text, fwdType, true);
                            try {
                                for (String k : new String[]{"image","video","audio","card","file","sticker_sid","sticker_url","sid","sticker_type"}) {
                                    if (m.has(k) && m.opt(k) != null) nm.put(k, m.opt(k));
                                }
                            } catch (Exception ignored) {}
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

    /** 长按消息：贴着气泡弹出的浮层菜单，不用底部系统列表 */
    private void messageMenu(JSONObject m, View anchor) {
        LinearLayout card = Ui.column(this);
        card.setBackground(Ui.shape(Ui.WHITE, Ui.dp(this, 16)));
        card.setPadding(Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 6));

        final android.widget.PopupWindow[] holder = new android.widget.PopupWindow[1];
        java.util.List<String> labels = new java.util.ArrayList<>();
        java.util.List<Runnable> actions = new java.util.ArrayList<>();

        if (m.optBoolean("recalled", false)) {
            labels.add("删除本条"); actions.add(() -> new AlertDialog.Builder(this)
                    .setTitle("删除这条消息")
                    .setMessage("只从本机删除。")
                    .setNegativeButton("取消", null)
                    .setPositiveButton("删除", (dl, w2) -> {
                        MessageStore.remove(peer, gid, m.optString("id"));
                        renderMessages();
                    })
                    .show());
        } else {
        labels.add("引用"); actions.add(() -> setQuote(m));
        labels.add("复制"); actions.add(() -> {
            android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            cm.setPrimaryClip(android.content.ClipData.newPlainText("OVO", m.optString("content", "")));
            ToastCompat.show(this, "已复制");
        });
        if ("audio".equals(m.optString("type", ""))) {
            labels.add("播放语速"); actions.add(this::pickVoiceRate);
        }
        final String trType = m.optString("type", "text");
        final String trContent = m.optString("content", "");
        final String idRawTr = m.optString("id", "");
        final String trKey = idRawTr.isEmpty() ? ("h" + trContent.hashCode()) : idRawTr;
        boolean plainText = trType.isEmpty() || trType.equals("text");
        if (plainText && !trContent.trim().isEmpty()
                && (Translator.cached(trKey) != null || Translator.isForeign(trContent))) {
            if (Translator.cached(trKey) == null) {
                labels.add("翻译成中文");
                actions.add(() -> {
                    Translator.setTranslating(trKey, true);
                    renderMessages();
                    Translator.translate(trContent, r -> {
                        Translator.setTranslating(trKey, false);
                        if (r == null || r.trim().isEmpty()) {
                            renderMessages();
                            ToastCompat.show(this, "翻译失败，请稍后再试");
                            return;
                        }
                        Translator.put(trKey, r);
                        renderMessages();
                        ToastCompat.show(this, "已翻译");
                    });
                });
            } else if (Translator.showingOrg(trKey)) {
                labels.add("显示译文");
                actions.add(() -> { Translator.setShowOrg(trKey, false); renderMessages(); });
            } else {
                labels.add("显示原文");
                actions.add(() -> { Translator.setShowOrg(trKey, true); renderMessages(); });
            }
        }
        labels.add("加表情"); actions.add(() -> toggleReaction(m));
        labels.add("转发"); actions.add(() -> forwardMessage(m));
        labels.add("多选删除"); actions.add(this::multiSelectDelete);
        labels.add("删除本条"); actions.add(() -> new AlertDialog.Builder(this)
                .setTitle("删除这条消息")
                .setMessage("只从本机删除，对方那边不受影响。")
                .setNegativeButton("取消", null)
                .setPositiveButton("删除", (dl, w2) -> {
                    MessageStore.remove(peer, gid, m.optString("id"));
                    renderMessages();
                    ToastCompat.show(this, "已删除");
                })
                .show());
        if (isMine(m)) {
            labels.add("编辑"); actions.add(() -> editMessage(m));
            labels.add("撤回"); actions.add(() -> recallMessage(m));
        }
        }

        for (int i = 0; i < labels.size(); i++) {
            final int index = i;
            String label = labels.get(i);
            boolean danger = label.equals("撤回") || label.equals("删除本条");
            LinearLayout row = Ui.row(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(Ui.dp(this, 10), 0, Ui.dp(this, 12), 0);
            row.setBackground(Ui.ripple(Ui.SOFT, Ui.dp(this, 10)));

            View dot = new View(this);
            dot.setBackground(Ui.shape(danger ? Ui.DANGER : Ui.GREEN, Ui.dp(this, 2)));
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(Ui.dp(this, 4), Ui.dp(this, 4));
            dlp.rightMargin = Ui.dp(this, 10);
            row.addView(dot, dlp);

            TextView t = Ui.text(this, label, 14, danger ? Ui.DANGER : Ui.INK, true);
            row.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
            row.setOnClickListener(v -> {
                if (holder[0] != null) holder[0].dismiss();
                actions.get(index).run();
            });
            card.addView(row, new LinearLayout.LayoutParams(-1, Ui.dp(this, 42)));
        }

        int cardW = Ui.dp(this, 168);
        android.widget.PopupWindow pw = new android.widget.PopupWindow(card, cardW,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT, true);
        holder[0] = pw;
        pw.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        pw.setOutsideTouchable(true);
        pw.setElevation(Ui.dp(this, 12));

        card.measure(View.MeasureSpec.makeMeasureSpec(cardW, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        int cardH = card.getMeasuredHeight();

        int[] anchorPos = new int[2];
        anchor.getLocationOnScreen(anchorPos);
        View decor = getWindow().getDecorView();
        int[] rootPos = new int[2];
        decor.getLocationOnScreen(rootPos);
        int screenW = getResources().getDisplayMetrics().widthPixels;
        int ax = anchorPos[0] - rootPos[0];
        int ay = anchorPos[1] - rootPos[1];
        int x = isMine(m) ? ax + anchor.getWidth() - cardW : ax;
        x = Math.max(Ui.dp(this, 8), Math.min(x, screenW - cardW - Ui.dp(this, 8)));
        int y = ay + anchor.getHeight() / 2 - cardH / 2;
        y = Math.max(Ui.dp(this, 16), y);
        pw.showAtLocation(decor, Gravity.NO_GRAVITY, x, y);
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
        quoteId = m.optString("id", "");
        quoteName = isMine(m) ? App.myName() : m.optString("from_name", "");
        if (quoteName.isEmpty()) quoteName = "对方";
        quoteLabel = c;
        JSONObject q = new JSONObject();
        try {
            q.put("id", quoteId);
            q.put("name", quoteName);
            q.put("text", Ui.ellipsize(c, 60));
        } catch (Exception ignored) {}
        quoteValue = q.toString();
        quoteText.setText("引用 " + quoteName + "：" + Ui.ellipsize(c, 40));
        quoteBar.setVisibility(View.VISIBLE);
        input.requestFocus();
        showKeyboard();
    }

    private void clearQuote() { quoteValue = ""; quoteLabel = ""; quoteId = ""; quoteName = ""; quoteBar.setVisibility(View.GONE); }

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
        /* 自己撤回：先停播、清缓存，再换成"内容已撤回" */
        stopVoiceOfMessage(m.optString("id", ""));
        dropVoiceCache(m.optString("id", ""));
        JSONObject patch = new JSONObject();
        try { patch.put("recalled", true); patch.put("type", "text"); } catch (Exception ignored) {}
        MessageStore.update(peer, gid, m.optString("id"), patch);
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
        stickBottom = true;
        draftClear();
        String qv = quoteValue;
        clearQuote();
        JSONObject m = MessageStore.make(text, "text", true);
        try { m.put("from", App.myId()); m.put("from_name", App.myName()); } catch (Exception ignored) {}
        if (!qv.isEmpty()) try { m.put("quote", qv); } catch (Exception ignored) {}
        MessageStore.append(peer, gid, m);
        renderMessages();
        sendToServer(m, "text", text, null);
    }

    private void sendToServer(JSONObject m, String type, String content, JSONObject extra) {
        if (gid > 0 && selfMuted) {
            MessageStore.remove(peer, gid, m.optString("id"));
            renderMessages();
            ToastCompat.show(this, "群已开启全员禁言，暂时不能发言");
            return;
        }
        if (App.guest) {
            JSONObject patch = new JSONObject();
            try { patch.put("status", "sent"); } catch (Exception ignored) {}
            MessageStore.update(peer, gid, m.optString("id"), patch);
            renderMessages(); return;
        }
        JSONObject quoteObj = null;
        String qraw = m.optString("quote", "");
        if (!qraw.isEmpty()) {
            try { quoteObj = new JSONObject(qraw); } catch (Exception ignored) {}
        }
        String quoteText = quoteObj == null ? "" : quoteObj.optString("text", "");
        String quoteName = quoteObj == null ? "" : quoteObj.optString("name", "");
        final JSONObject fq = quoteObj;
        java.util.List<Integer> targets = e2eTargets();
        E2E.ensure(targets, () -> {
            String sealed = targets.isEmpty() ? null
                    : E2E.seal(content, quoteName, quoteText, targets);
            JSONObject body = new JSONObject();
            try {
                body.put("type", type);
                body.put("content", sealed != null ? sealed : content);
                if (gid > 0) body.put("gid", gid); else body.put("to", peer);
                if (gid > 0 && !mentionIds.isEmpty()) {
                    JSONArray ms = new JSONArray();
                    for (Integer id : mentionIds) {
                        if (id != null && content.contains("@" + memberName(id))) ms.put(id);
                    }
                    if (ms.length() > 0) body.put("mentions", ms);
                }
                /* 引用正文保留，剥掉会导致重进会话引用变空白 */
                if (fq != null) {
                    body.put("quote", fq.toString());
                }
                if (extra != null) {
                    java.util.Iterator<String> it = extra.keys();
                    while (it.hasNext()) { String k = it.next(); body.put(k, extra.opt(k)); }
                }
            } catch (Exception ignored) {}
            Api.post("/send", body, (json, error) -> {
                String denial = Api.error(json, "");
                if (denial.contains("剔除")) {
                    ToastCompat.show(this, "你已被剔除出该群");
                    MessageStore.save(peer, gid, new JSONArray());
                    GroupCache.clear(gid);
                    finish();
                    return;
                }
                if (denial.contains("禁言")) {
                    selfMuted = true;
                    applyMuteState();
                    ToastCompat.show(this, "你已被禁言");
                }
                JSONObject patch = new JSONObject();
                try {
                    if (error != null) patch.put("status", "failed");
                    else if (!Api.ok(json)) patch.put("status", "failed");
                    else {
                        patch.put("status", "sent");
                        Kawaii.sound(ChatActivity.this, "kw_send");
                        String id = Api.str(json, "id", "");
                        if (!id.isEmpty()) patch.put("id", id);
                        JSONObject msg = Api.obj(json, "message");
                        if (msg != null && msg.optInt("dice", 0) > 0) patch.put("dice", msg.optInt("dice"));
                    }
                } catch (Exception ignored) {}
                MessageStore.update(peer, gid, m.optString("id"), patch);
                renderMessages();
            });
        });
    }

    /** 这次要发给谁：群聊全体成员，私聊对方，外加自己（换机可解自己的历史） */
    private java.util.List<Integer> e2eTargets() {
        java.util.List<Integer> out = new java.util.ArrayList<>();
        if (gid > 0) {
            JSONObject g = GroupCache.get(gid);
            JSONArray mems = g == null ? null : g.optJSONArray("members");
            if (mems != null) {
                for (int i = 0; i < mems.length(); i++) {
                    JSONObject one = mems.optJSONObject(i);
                    if (one == null) continue;
                    int id = one.optInt("id", 0);
                    if (id > 0 && !out.contains(id)) out.add(id);
                }
            }
        } else if (peer > 0) {
            out.add(peer);
        }
        int me = App.myId();
        if (me > 0 && !out.contains(me)) out.add(me);
        return out;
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

    /** 三个小蓝点依次亮：错开相位 */
    /** 参考 TypingDots：3 个点上下跳，0.48s 自动往返，逐个延迟 */
    private void animateDot(final View dot, int delay) {
        android.animation.ObjectAnimator up = android.animation.ObjectAnimator
                .ofFloat(dot, "translationY", -Ui.dp(this, 2.5f), Ui.dp(this, 1));
        up.setDuration(480);
        up.setStartDelay(delay);
        up.setRepeatMode(android.animation.ValueAnimator.REVERSE);
        up.setRepeatCount(android.animation.ValueAnimator.INFINITE);
        up.setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator());
        up.start();
        android.animation.ObjectAnimator fade = android.animation.ObjectAnimator
                .ofFloat(dot, "alpha", 1f, 0.4f);
        fade.setDuration(480);
        fade.setStartDelay(delay);
        fade.setRepeatMode(android.animation.ValueAnimator.REVERSE);
        fade.setRepeatCount(android.animation.ValueAnimator.INFINITE);
        fade.setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator());
        fade.start();
    }

    private void pollTyping() {
        if (gid <= 0 || App.guest) return;
        Api.get("/typing?gid=" + gid, (json, error) -> {
            if (json == null) return;
            org.json.JSONArray list = Api.arr(json, "typing");
            if (list.length() == 0) {
                typingBar.setVisibility(View.GONE);
                return;
            }
            org.json.JSONObject first = list.optJSONObject(0);
            if (first == null) { typingBar.setVisibility(View.GONE); return; }
            String who = first.optString("name", "有人");
            if (list.length() > 1) who = who + " 等 " + list.length() + " 人";
            typingName.setText(who + " ");
            String av = first.optString("avatar", "");
            typingAvatar.setTag(av);
            if (!av.isEmpty()) ImageLoader.load(av, typingAvatar);
            typingBar.setVisibility(View.VISIBLE);
        });
    }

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
        java.util.ArrayList<String> fresh = new java.util.ArrayList<>();
        for (int i = 0; i < list.length(); i++) {
            JSONObject m = list.optJSONObject(i);
            if (m == null || isMine(m)) continue;
            if (m.optBoolean("recalled", false)) continue;
            if (m.optBoolean("read", false)) continue;
            String id = m.optString("id", "");
            if (!id.isEmpty() && !id.startsWith("local_")) fresh.add(id);
            try { m.put("read", true); } catch (Exception ignored) {}
        }
        MessageStore.save(peer, gid, list);
        if (App.guest || fresh.isEmpty()) return;
        /* 服务端 /read 只认 ids：必须把这些消息 id 报上去，
           服务端才知道"我读了谁的消息"，进而给发送方推 read 事件。
           以前只传 gid/peer，不带 ids，所以对方永远收不到已读。 */
        final int chunk = 50;
        for (int from = 0; from < fresh.size(); from += chunk) {
            JSONArray ids = new JSONArray();
            int to = Math.min(fresh.size(), from + chunk);
            for (int k = from; k < to; k++) ids.put(fresh.get(k));
            JSONObject body = new JSONObject();
            try {
                body.put("ids", ids);
                if (gid > 0) body.put("gid", gid); else body.put("peer", peer);
            } catch (Exception ignored) {}
            Api.post("/read", body, (j, e) -> {});
        }
    }

    // ---------- Attach ----------
    /** 加号菜单：贴着输入栏上方浮出的小卡片，跟 iOS 的 buildAttachMenu 一模一样 */
    private void attachMenu() {
        if (attachPopup != null && attachPopup.isShowing()) { attachPopup.dismiss(); return; }
        if (emojiOpen) hideEmoji();
        hideKeyboard();

        final LinearLayout menu = Ui.column(this);
        menu.setBackground(Ui.shape(Kawaii.ON ? Kawaii.HIGH : 0xFFFFF3EC, Ui.dp(this, 15)));
        menu.setElevation(Ui.dp(this, 8));
        String[] labels = {"表情", "相册", "语音", "名片", "文件"};
        String[] icons = {"face.smiling", "photo", "mic.fill", "person.crop.circle", "doc"};
        for (int i = 0; i < labels.length; i++) {
            final int which = i;
            LinearLayout row = Ui.row(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(Ui.dp(this, 14), 0, Ui.dp(this, 14), 0);
            row.setBackground(Ui.ripple(0x12F58BA8, 0));
            TextView ic = MIcon.make(this, icons[i], 15, Ui.GREEN_DARK);
            row.addView(ic, Ui.lp(Ui.dp(this, 18), Ui.dp(this, 18)));
            TextView l = Ui.text(this, labels[i], 14, Ui.INK, true);
            LinearLayout.LayoutParams llp = Ui.lp(-2, -2);
            llp.leftMargin = Ui.dp(this, 12);
            row.addView(l, llp);
            row.setOnClickListener(v -> {
                if (attachPopup != null) attachPopup.dismiss();
                handler.postDelayed(() -> attachPick(which), 80);
            });
            menu.addView(row, Ui.lp(Ui.dp(this, 178), Ui.dp(this, 44)));
            if (i < labels.length - 1) {
                View line = new View(this);
                line.setBackgroundColor(Kawaii.ON ? Kawaii.LINE : 0x2E6B5A78);
                LinearLayout.LayoutParams lnp = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Ui.dp(this, 0.5f)));
                lnp.leftMargin = Ui.dp(this, 45);
                menu.addView(line, lnp);
            }
        }

        int menuW = Ui.dp(this, 178);
        menu.measure(View.MeasureSpec.makeMeasureSpec(menuW, View.MeasureSpec.EXACTLY), View.MeasureSpec.UNSPECIFIED);
        int menuH = menu.getMeasuredHeight();

        attachPopup = new android.widget.PopupWindow(menu, menuW, menuH, false);
        attachPopup.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        attachPopup.setOutsideTouchable(true);
        attachPopup.setAnimationStyle(0);

        menu.setPivotX(0);
        menu.setPivotY(menuH);
        menu.setAlpha(0f);
        menu.setScaleX(0.94f);
        menu.setScaleY(0.94f);
        menu.setTranslationY(Ui.dp(this, 14));
        /* 用 showAsDropDown 贴着输入栏算位置：底边落在输入栏上方 6dp，不再按屏幕坐标换算，
           之前减了根容器的位置，窗口坐标系和屏幕坐标系差一个状态栏，菜单就飘到半空了 */
        int barH = inputBar.getHeight() > 0 ? inputBar.getHeight() : Ui.dp(this, 48);
        attachPopup.showAsDropDown(inputBar, 0, -(menuH + barH + Ui.dp(this, 6)));
        menu.animate().alpha(1f).translationY(0f).scaleX(1f).scaleY(1f)
                .setDuration(340)
                .setInterpolator(new android.view.animation.OvershootInterpolator(0.9f))
                .start();
    }

    private void attachPick(int which) {
        if (which == 0) toggleEmoji();
        else if (which == 1) pickAlbum();
        else if (which == 2) voiceHint();
        else if (which == 3) pickCard();
        else pickMedia("*/*", REQ_FILE);
    }

    /** 相册：图片和视频一起选，跟 iOS 的相册一致 */
    private void pickAlbum() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        i.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"image/*", "video/*"});
        try { startActivityForResult(i, REQ_ALBUM); }
        catch (Exception e) { ToastCompat.show(this, "无法打开相册"); }
    }

    private void voiceHint() {
        TextView mic = inputBar == null ? null : (TextView) inputBar.findViewWithTag("micBtn");
        if (mic != null) {
            mic.animate().scaleX(1.18f).scaleY(1.18f).setDuration(140)
                    .withEndAction(() -> mic.animate().scaleX(1f).scaleY(1f).setDuration(160).start())
                    .start();
        }
        ToastCompat.show(this, "按住右侧话筒说话，松开发送，上滑取消");
    }

    /** 发送名片：整页选择器，群聊和好友分组，带搜索，点一行发到当前会话 */
    private JSONArray cardFriends = new JSONArray();
    private JSONArray cardGroups = new JSONArray();
    private LinearLayout cardListBox;
    private String cardFilter = "";
    private Dialog cardDialog;

    private void pickCard() {
        Dialog d = new Dialog(this);
        cardDialog = d;
        LinearLayout root = Ui.column(this);
        root.setBackgroundColor(Ui.CREAM);
        d.setContentView(root);

        LinearLayout bar = Ui.row(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(Ui.dp(this, 8), Ui.dp(this, 42), Ui.dp(this, 8), Ui.dp(this, 6));
        TextView cancel = Ui.text(this, "取消", 15, Ui.GREEN, false);
        cancel.setPadding(Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 8));
        cancel.setOnClickListener(v -> d.dismiss());
        bar.addView(cancel, Ui.lp(-2, -2));
        TextView title = Ui.text(this, "发送名片", 16.5f, Ui.INK, true);
        title.setGravity(Gravity.CENTER);
        bar.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));
        View spacer = new View(this);
        bar.addView(spacer, Ui.lp(Ui.dp(this, 58), 1));
        root.addView(bar);

        android.widget.EditText search = Ui.field(this, "搜索好友或群聊");
        search.setSingleLine(true);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 42));
        slp.leftMargin = Ui.dp(this, 16); slp.rightMargin = Ui.dp(this, 16); slp.topMargin = Ui.dp(this, 4);
        root.addView(search, slp);

        android.widget.ScrollView sv = new android.widget.ScrollView(this);
        sv.setClipToPadding(false);
        cardListBox = Ui.column(this);
        cardListBox.setPadding(Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 40));
        sv.addView(cardListBox);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));

        search.addTextChangedListener(new android.text.TextWatcher() {
            public void afterTextChanged(android.text.Editable e) {
                cardFilter = e.toString().trim();
                renderCardList();
            }
            public void beforeTextChanged(CharSequence s2, int a, int b, int c) {}
            public void onTextChanged(CharSequence s2, int a, int b, int c) {}
        });

        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Ui.CREAM));
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        }
        d.show();
        if (w != null) {
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        }

        cardFriends = new JSONArray();
        cardGroups = new JSONArray();
        renderCardList();
        Api.get("/friends", (json, error) -> {
            if (json == null) return;
            cardFriends = Api.arr(json, "friends");
            renderCardList();
        });
        Api.get("/group_list", (json, error) -> {
            if (json == null) return;
            cardGroups = Api.arr(json, "groups");
            renderCardList();
        });
    }

    private void renderCardList() {
        if (cardListBox == null) return;
        cardListBox.removeAllViews();
        String key = cardFilter == null ? "" : cardFilter.toLowerCase();
        int shownGroups = 0, shownFriends = 0;
        java.util.List<JSONObject> gl = new java.util.ArrayList<>();
        java.util.List<JSONObject> ul = new java.util.ArrayList<>();
        for (int i = 0; i < cardGroups.length(); i++) {
            JSONObject g = cardGroups.optJSONObject(i);
            if (g == null) continue;
            if (g.optInt("id", g.optInt("gid", 0)) == 114514) continue;
            if (!key.isEmpty() && !g.optString("name", "").toLowerCase().contains(key)) continue;
            gl.add(g);
        }
        for (int i = 0; i < cardFriends.length(); i++) {
            JSONObject u = cardFriends.optJSONObject(i);
            if (u == null) continue;
            if (u.optInt("id", 0) == App.myId()) continue;
            String nm = Remarks.get(this, u.optInt("id", 0), u.optString("name", ""));
            if (!key.isEmpty() && !nm.toLowerCase().contains(key)
                    && !String.valueOf(u.optInt("id", 0)).contains(key)) continue;
            ul.add(u);
        }
        shownGroups = gl.size();
        shownFriends = ul.size();

        if (shownGroups > 0) {
            cardListBox.addView(cardSectionLabel("群聊  " + shownGroups));
            LinearLayout box = cardGroupBox();
            for (JSONObject g : gl) box.addView(cardRow(g, true));
            cardListBox.addView(box);
        }
        if (shownFriends > 0) {
            TextView t = cardSectionLabel("好友  " + shownFriends);
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-2, -2);
            tlp.topMargin = Ui.dp(this, 14);
            cardListBox.addView(t, tlp);
            LinearLayout box = cardGroupBox();
            for (JSONObject u : ul) box.addView(cardRow(u, false));
            cardListBox.addView(box);
        }
        if (shownGroups == 0 && shownFriends == 0) {
            TextView empty = Ui.text(this, cardFriends.length() == 0 ? "正在加载…" : "没找到", 13, Ui.MUTED, false);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, Ui.dp(this, 40), 0, 0);
            cardListBox.addView(empty, new LinearLayout.LayoutParams(-1, -2));
        }
    }

    private TextView cardSectionLabel(String text) {
        TextView t = Ui.text(this, text, 12.5f, Ui.MUTED, true);
        t.setPadding(Ui.dp(this, 6), Ui.dp(this, 2), Ui.dp(this, 6), Ui.dp(this, 6));
        return t;
    }

    private LinearLayout cardGroupBox() {
        LinearLayout box = Ui.column(this);
        box.setBackground(Ui.shape(Ui.WHITE, Ui.dp(this, 16)));
        box.setClipToOutline(true);
        return box;
    }

    private View cardRow(JSONObject item, boolean group) {
        LinearLayout row = Ui.row(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12));
        row.setBackground(Ui.ripple(Ui.WHITE, Ui.dp(this, 14)));

        FrameLayout av = new FrameLayout(this);
        av.setBackground(Ui.shape(palette(item.optInt("id", 0)), Ui.dp(this, group ? 11 : 20)));
        String name = item.optString("name", "");
        if (!group) name = Remarks.get(this, item.optInt("id", 0), name);
        if (name.isEmpty()) name = group ? "群聊" : "未命名";
        TextView initial = Ui.text(this, name.substring(0, 1), 15, Color.WHITE, true);
        initial.setGravity(Gravity.CENTER);
        av.addView(initial, new FrameLayout.LayoutParams(-1, -1));
        String curl = item.optString("avatar", "");
        if (!curl.isEmpty()) {
            ImageView img = new ImageView(this);
            img.setScaleType(ImageView.ScaleType.CENTER_CROP);
            img.setClipToOutline(true);
            av.addView(img, new FrameLayout.LayoutParams(-1, -1));
            ImageLoader.load(curl, img);
        }
        row.addView(av, Ui.lp(Ui.dp(this, 40), Ui.dp(this, 40)));

        LinearLayout mid = Ui.column(this);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, -2, 1f);
        mlp.leftMargin = Ui.dp(this, 12);
        TextView nm = Ui.text(this, name, 15, Ui.INK, true);
        nm.setSingleLine(true);
        nm.setEllipsize(android.text.TextUtils.TruncateAt.END);
        mid.addView(nm);
        String sub = group
                ? item.optInt("members", item.optInt("member_count", 0)) + " 名成员"
                : "@" + (item.optString("username", "").isEmpty() ? String.valueOf(item.optInt("id", 0)) : item.optString("username", ""));
        TextView sb = Ui.text(this, sub, 12, Ui.MUTED, false);
        sb.setSingleLine(true);
        LinearLayout.LayoutParams sbp = new LinearLayout.LayoutParams(-2, -2);
        sbp.topMargin = Ui.dp(this, 2);
        mid.addView(sb, sbp);
        row.addView(mid, mlp);

        TextView sendIcon = MIcon.make(this, "send", 18, Ui.GREEN);
        sendIcon.setGravity(Gravity.CENTER);
        row.addView(sendIcon, Ui.lp(Ui.dp(this, 30), Ui.dp(this, 30)));

        final String rowName = name;
        final boolean rowGroup = group;
        final JSONObject rowItem = item;
        row.setOnClickListener(v -> {
            JSONObject card = new JSONObject();
            try {
                card.put("kind", rowGroup ? "group" : "user");
                card.put("id", rowItem.optInt("id", 0));
                card.put("name", rowName);
                card.put("avatar", rowItem.optString("avatar", ""));
                card.put("desc", rowGroup ? "" : rowItem.optString("signature", ""));
            } catch (Exception ignored) {}
            sendCard(card);
            if (cardDialog != null) cardDialog.dismiss();
        });
        return row;
    }

    private void sendCard(JSONObject card) {
        JSONObject body = new JSONObject();
        try {
            body.put("type", "card");
            body.put("card", card);
            body.put("content", "[名片] " + card.optString("name", ""));
            if (gid > 0) body.put("gid", gid); else body.put("to", peer);
        } catch (Exception ignored) {}
        Api.post("/send", body, (json, error) -> {
            if (error != null || json == null || !Api.ok(json)) {
                ToastCompat.show(this, Api.error(json, error != null ? error : "名片发送失败"));
                return;
            }
            ToastCompat.show(this, "名片已发送");
            renderMessages();
        });
    }

    private void showCardDetail(final JSONObject card) {
        Dialog d = new Dialog(this);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0x66000000);
        LinearLayout box = Ui.column(this);
        box.setBackground(Ui.shape(Ui.WHITE, Ui.dp(this, 24)));
        box.setPadding(Ui.dp(this, 20), Ui.dp(this, 20), Ui.dp(this, 20), Ui.dp(this, 16));
        box.setGravity(Gravity.CENTER_HORIZONTAL);

        boolean group = "group".equals(card.optString("kind"));
        FrameLayout av = new FrameLayout(this);
        av.setBackground(Ui.shape(palette(card.optInt("id", 0)), Ui.dp(this, group ? 18 : 30)));
        String name = card.optString("name", "?");
        TextView l = Ui.text(this, name.isEmpty() ? "?" : name.substring(0, 1), 22, Color.WHITE, true);
        l.setGravity(Gravity.CENTER);
        av.addView(l, new FrameLayout.LayoutParams(-1, -1));
        String url = card.optString("avatar", "");
        if (!url.isEmpty()) {
            ImageView img = new ImageView(this);
            img.setScaleType(ImageView.ScaleType.CENTER_CROP);
            img.setClipToOutline(true);
            av.addView(img, new FrameLayout.LayoutParams(-1, -1));
            ImageLoader.load(url, img);
        }
        box.addView(av, Ui.lp(Ui.dp(this, 64), Ui.dp(this, 64)));

        TextView nm = Ui.title(this, name, 17);
        nm.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams nlp = Ui.lp(-1, -2); nlp.topMargin = Ui.dp(this, 10);
        box.addView(nm, nlp);

        TextView desc = Ui.text(this, card.optString("desc", "").isEmpty()
                ? (group ? "群聊" : "这个人还没有简介") : card.optString("desc", ""), 12, Ui.MUTED, false);
        desc.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams dlp = Ui.lp(-1, -2); dlp.topMargin = Ui.dp(this, 4);
        box.addView(desc, dlp);

        TextView uidLine = Ui.text(this, (group ? "群号 " : "UID ") + card.optInt("id", 0), 11, Ui.MUTED, false);
        uidLine.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams ulp = Ui.lp(-1, -2); ulp.topMargin = Ui.dp(this, 2);
        box.addView(uidLine, ulp);

        TextView action = Ui.pill(this, group ? "加入群聊" : "加好友", Ui.GREEN, Color.WHITE);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 46));
        alp.topMargin = Ui.dp(this, 14);
        box.addView(action, alp);
        action.setOnClickListener(v -> {
            if (group) {
                JSONObject b = new JSONObject();
                try { b.put("gid", card.optInt("id", 0)); b.put("uid", App.myId()); } catch (Exception ignored) {}
                Api.post("/group_add", b, (json, error) -> {
                    if (error != null || json == null || !Api.ok(json)) {
                        ToastCompat.show(this, Api.error(json, error != null ? error : "加入失败"));
                        return;
                    }
                    ToastCompat.show(this, "已加入群聊");
                    GroupCache.clear(card.optInt("id", 0));
                    d.dismiss();
                });
            } else {
                JSONObject b = new JSONObject();
                try { b.put("to", card.optInt("id", 0)); b.put("msg", "通过名片加你"); } catch (Exception ignored) {}
                Api.post("/friend_req", b, (json, error) -> {
                    if (error != null || json == null || !Api.ok(json)) {
                        ToastCompat.show(this, Api.error(json, error != null ? error : "请求失败"));
                        return;
                    }
                    ToastCompat.show(this, "好友请求已发出");
                    d.dismiss();
                });
            }
        });

        TextView close = Ui.text(this, "关闭", 13, Ui.MUTED, false);
        close.setGravity(Gravity.CENTER);
        close.setOnClickListener(v -> d.dismiss());
        box.addView(close, Ui.lp(-1, Ui.dp(this, 40)));

        FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        blp.leftMargin = Ui.dp(this, 34); blp.rightMargin = Ui.dp(this, 34);
        root.addView(box, blp);
        root.setOnClickListener(v -> d.dismiss());
        box.setOnClickListener(v -> { });
        d.setContentView(root);
        Window w = d.getWindow();
        if (w != null) { w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT)); w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT); }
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
        if (requestCode == REQ_SAVE_FILE && resultCode == RESULT_OK && data != null && pendingSavedFile != null) {
            try (java.io.InputStream in = new java.io.FileInputStream(pendingSavedFile);
                 java.io.OutputStream os = getContentResolver().openOutputStream(data.getData())) {
                byte[] buf = new byte[8192]; int n;
                while ((n = in.read(buf)) > 0) os.write(buf, 0, n);
                ToastCompat.show(this, "已保存");
            } catch (Exception e) {
                ToastCompat.show(this, "保存失败");
            }
        }
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        if (requestCode == REQ_CHATBG) {
            String key = ChatBackground.keyFor(gid, peer);
            if (ChatBackground.save(this, key, uri)) {
                applyChatBg();
                ToastCompat.show(this, "磨砂背景已应用");
            } else {
                ToastCompat.show(this, "这张图读不出来，换一张");
            }
            return;
        }
        if (requestCode == REQ_IMAGE) uploadMedia(uri, "image");
        else if (requestCode == REQ_VIDEO) uploadMedia(uri, "video");
        else if (requestCode == REQ_FILE) uploadFile(uri);
        else if (requestCode == REQ_ALBUM) {
            String mime = null;
            try { mime = getContentResolver().getType(uri); } catch (Exception ignored) {}
            uploadMedia(uri, mime != null && mime.startsWith("video") ? "video" : "image");
        }
    }

    private void uploadMedia(Uri uri, String type) {
        File f = copyUri(uri, type);
        if (f == null) { Toast.makeText(this, "读取文件失败", Toast.LENGTH_SHORT).show(); return; }
        JSONObject m = MessageStore.make(type.equals("image") ? "[图片]" : "[视频]", type, true);
        final String posterPath = "video".equals(type) ? makePosterFile(f) : "";
        try {
            m.put("local", f.getAbsolutePath());
            m.put("from", App.myId());
            m.put("from_name", App.myName());
            if (!posterPath.isEmpty()) m.put("poster_path", posterPath);
        } catch (Exception ignored) {}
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
            final String posterForUpload = posterPath;
            final JSONObject extraFinal = extra;
            if ("video".equals(type) && !posterForUpload.isEmpty()) {
                /* 封面也传上去，别人那边看到的就不是黑块 */
                File pf = new File(posterForUpload);
                final String mid = m.optString("id");
                Api.upload(pf, (pj, perr) -> {
                    String purl = Api.str(pj, "url", "");
                    JSONObject pdata = Api.obj(pj, "data");
                    if (purl.isEmpty() && pdata != null) purl = Api.str(pdata, "url", Api.str(pdata, "path", ""));
                    if (!purl.isEmpty()) {
                        JSONObject p2 = new JSONObject();
                        try { p2.put("poster", purl); extraFinal.put("poster", purl); } catch (Exception ignored) {}
                        MessageStore.update(peer, gid, mid, p2);
                        renderMessages();
                    }
                    sendToServer(m, type, "", extraFinal);
                });
                return;
            }
            sendToServer(m, type, "", extra);
        });
    }

    /** 从 content:// 读原始文件名与体积，不碰文件内容 */
    private String[] queryNameSize(Uri uri) {
        String[] out = new String[]{"", "0"};
        try (android.database.Cursor c = getContentResolver().query(uri, null, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                int ni = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME);
                int si = c.getColumnIndex(android.provider.OpenableColumns.SIZE);
                if (ni >= 0) out[0] = c.getString(ni) == null ? "" : c.getString(ni);
                if (si >= 0) out[1] = String.valueOf(c.getLong(si));
            }
        } catch (Exception ignored) {}
        if (out[0].isEmpty()) out[0] = "file_" + System.currentTimeMillis();
        return out;
    }

    private void uploadFile(Uri uri) {
        /* 先看体积再动手，GB 级文件拷到缓存目录会把进程撑爆 */
        String[] meta = queryNameSize(uri);
        String name = meta[0];
        long size = 0;
        try { size = Long.parseLong(meta[1]); } catch (Exception ignored) {}
        if (size <= 0) {
            try (android.content.res.AssetFileDescriptor afd = getContentResolver().openAssetFileDescriptor(uri, "r")) {
                if (afd != null) size = afd.getLength();
            } catch (Exception ignored) {}
        }
        if (size > 100L * 1024 * 1024) { ToastCompat.show(this, "文件不能超过 100MB"); return; }
        File f = copyUri(uri, "file");
        if (f == null) { ToastCompat.show(this, "读取文件失败"); return; }
        if (f.length() > 100L * 1024 * 1024) { ToastCompat.show(this, "文件不能超过 100MB"); return; }
        if (size <= 0) size = f.length();
        final long fsize = size;
        String mime = getContentResolver().getType(uri);
        if (mime == null || mime.isEmpty()) mime = "application/octet-stream";
        JSONObject file = new JSONObject();
        try { file.put("name", name); file.put("size", fsize); file.put("mime", mime); } catch (Exception ignored) {}
        JSONObject m = MessageStore.make("[文件] " + name, "file", true);
        try { m.put("from", App.myId()); m.put("from_name", App.myName()); m.put("file", file); } catch (Exception ignored) {}
        MessageStore.append(peer, gid, m);
        renderMessages();
        final String fname = name, fmime = mime;
        Api.upload(f, (json, error) -> {
            String url = Api.str(json, "url", "");
            JSONObject data = Api.obj(json, "data");
            if (url.isEmpty() && data != null) url = Api.str(data, "url", Api.str(data, "path", ""));
            if (error != null || url.isEmpty()) {
                JSONObject patch = new JSONObject();
                try { patch.put("status", "failed"); } catch (Exception ignored) {}
                MessageStore.update(peer, gid, m.optString("id"), patch);
                renderMessages(); return;
            }
            JSONObject fd = new JSONObject();
            try { fd.put("url", url); fd.put("name", fname); fd.put("size", fsize); fd.put("mime", fmime); } catch (Exception ignored) {}
            JSONObject patch = new JSONObject();
            try { patch.put("file", fd); patch.put("status", "sending"); } catch (Exception ignored) {}
            MessageStore.update(peer, gid, m.optString("id"), patch);
            JSONObject extra = new JSONObject();
            try { extra.put("file", fd); } catch (Exception ignored) {}
            sendToServer(m, "file", "", extra);
        });
    }

    /** 应用内下载：进度圈 → 过期识别 → 保存到文件 / 用其他程序打开 */
    private void downloadFile(String url, String name, JSONObject m) {
        File out = new File(getCacheDir(), name == null || name.isEmpty() ? "file" : name);
        ToastCompat.show(this, "开始下载");
        Api.download(url, out, (ok, file) -> {
            if (!ok || file == null) {
                ToastCompat.show(this, Api.lastDownloadError.isEmpty() ? "下载失败" : Api.lastDownloadError);
                return;
            }
            /* 服务端过期会回一段 JSON，不是真文件 */
            boolean gone = false;
            try (java.io.FileInputStream in = new java.io.FileInputStream(file)) {
                byte[] head = new byte[512];
                int n = in.read(head);
                if (n > 0) {
                    String txt = new String(head, 0, n, "UTF-8");
                    if (txt.contains("\"gone\":true")) gone = true;
                }
            } catch (Exception ignored) {}
            if (gone) {
                file.delete();
                JSONObject patch = new JSONObject();
                try { patch.put("expired", true); } catch (Exception ignored) {}
                MessageStore.update(peer, gid, m.optString("id"), patch);
                renderMessages();
                new AlertDialog.Builder(this)
                        .setTitle("文件已过期")
                        .setMessage("这个文件在服务器上的保留期已过，无法再次下载")
                        .setPositiveButton("知道了", null)
                        .show();
                return;
            }
            new AlertDialog.Builder(this)
                    .setTitle(file.getName())
                    .setMessage("文件已下载")
                    .setPositiveButton("保存到文件", (d, w) -> {
                        android.content.Intent it = new android.content.Intent(android.content.Intent.ACTION_CREATE_DOCUMENT);
                        it.addCategory(android.content.Intent.CATEGORY_OPENABLE);
                        it.setType("*/*");
                        it.putExtra(android.content.Intent.EXTRA_TITLE, file.getName());
                        pendingSavedFile = file;
                        startActivityForResult(it, REQ_SAVE_FILE);
                    })
                    .setNeutralButton("用其他程序打开", (d, w) -> {
                        ApkProvider.pending = file.getAbsolutePath();
                        android.net.Uri uri = android.net.Uri.parse("content://" + ApkProvider.AUTHORITY + "/" + android.net.Uri.encode(file.getName()));
                        android.content.Intent share = new android.content.Intent(android.content.Intent.ACTION_VIEW);
                        share.setDataAndType(uri, getContentResolver().getType(uri) == null ? "*/*" : getContentResolver().getType(uri));
                        share.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        try { startActivity(share); }
                        catch (Exception e) { ToastCompat.show(this, "没有能打开这个文件的应用"); }
                    })
                    .setNegativeButton("取消", null)
                    .show();
        });
    }

    private File pendingSavedFile;
    private static final int REQ_SAVE_FILE = 21;

    private File copyUri(Uri uri, String type) {
        try {
            String name = "media_" + System.currentTimeMillis() + (type.equals("image") ? ".jpg" : ".mp4");
            File out = new File(getCacheDir(), name);
            if (type.equals("image")) {
                BitmapFactory.Options opts = new BitmapFactory.Options();
                opts.inJustDecodeBounds = true;
                InputStream probe = getContentResolver().openInputStream(uri);
                BitmapFactory.decodeStream(probe, null, opts);
                if (probe != null) probe.close();
                int sample = 1;
                int maxSide = Math.max(opts.outWidth, opts.outHeight);
                while (maxSide / sample > 1600) sample *= 2;
                BitmapFactory.Options dec = new BitmapFactory.Options();
                dec.inSampleSize = sample;
                InputStream src = getContentResolver().openInputStream(uri);
                Bitmap bmp = BitmapFactory.decodeStream(src, null, dec);
                if (src != null) src.close();
                if (bmp != null) {
                    FileOutputStream pic = new FileOutputStream(out);
                    bmp.compress(Bitmap.CompressFormat.JPEG, 88, pic);
                    pic.flush(); pic.close();
                    bmp.recycle();
                    return out;
                }
            }
            InputStream in = getContentResolver().openInputStream(uri);
            FileOutputStream fos = new FileOutputStream(out);
            byte[] buf = new byte[8192]; int n;
            while ((n = in.read(buf)) > 0) fos.write(buf, 0, n);
            in.close(); fos.close();
            return out;
        } catch (Exception e) { return null; }
    }

    /* ---------------- 语音消息 ---------------- */
    private android.media.MediaPlayer voicePlayer;
    private TextView voicePlaying;
    private VoiceWaveView playingWave;
    private String playingVoiceId = "";

    /** 撤回/被撤回的那条语音如果正在播，立刻停掉，不留声音 */
    private void stopVoiceOfMessage(String mid) {
        if (mid == null || mid.isEmpty() || !mid.equals(playingVoiceId)) return;
        if (voicePlayer != null) {
            try { voicePlayer.stop(); } catch (Exception ignored) {}
            try { voicePlayer.release(); } catch (Exception ignored) {}
            voicePlayer = null;
        }
        if (voicePlaying != null) voicePlaying.setText("▶");
        voicePlaying = null;
        if (playingWave != null) { playingWave.setPlaying(false); playingWave = null; }
        playingVoiceId = "";
    }

    /** 撤回后把本地缓存的语音文件删掉，避免从缓存里还能听 */
    private void dropVoiceCache(String mid) {
        JSONArray all = MessageStore.load(peer, gid);
        for (int i = 0; i < all.length(); i++) {
            JSONObject one = all.optJSONObject(i);
            if (one == null || !mid.equals(one.optString("id", ""))) continue;
            String local = one.optString("local", "");
            if (local.isEmpty()) {
                JSONObject a = one.optJSONObject("audio");
                if (a != null) local = a.optString("local_path", "");
            }
            if (!local.isEmpty()) {
                try { new File(local).delete(); } catch (Exception ignored) {}
            }
            try { one.put("local", ""); } catch (Exception ignored) {}
            JSONObject a = one.optJSONObject("audio");
            if (a != null) { try { a.put("local_path", ""); } catch (Exception ignored) {} }
            MessageStore.update(peer, gid, mid, one);
            return;
        }
    }

    private float voiceRate() {
        return getSharedPreferences("ovo_voice", MODE_PRIVATE).getFloat("rate", 1f);
    }

    private void pickVoiceRate() {
        float cur = voiceRate();
        String[] items = {"1.0x（原速）", "1.5x", "2.0x"};
        int checked = cur >= 2f ? 2 : (cur >= 1.5f ? 1 : 0);
        new AlertDialog.Builder(this)
                .setTitle("语音播放语速")
                .setSingleChoiceItems(items, checked, (dl, which) -> {
                    float r = which == 2 ? 2f : (which == 1 ? 1.5f : 1f);
                    getSharedPreferences("ovo_voice", MODE_PRIVATE).edit().putFloat("rate", r).apply();
                    if (voicePlayer != null) {
                        try {
                            voicePlayer.setPlaybackParams(new android.media.PlaybackParams().setSpeed(r));
                        } catch (Exception ignored) {}
                    }
                    ToastCompat.show(this, "语音语速 " + items[which]);
                    dl.dismiss();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    /** 返回 true 表示这条开始播了，false 表示停了或失败 */
    private boolean playAudio(JSONObject m, TextView icon) {
        String url = "";
        JSONObject a = m.optJSONObject("audio");
        if (a != null) url = a.optString("url", "");
        if (url.isEmpty()) url = m.optString("url", m.optString("content", ""));
        String local = m.optString("local", "");
        if (local.isEmpty() && a != null) local = a.optString("local_path", "");
        if (voicePlayer != null) {
            try { voicePlayer.stop(); voicePlayer.release(); } catch (Exception ignored) {}
            voicePlayer = null;
            playingVoiceId = "";
            if (voicePlaying != null) voicePlaying.setText("▶");
            if (voicePlaying == icon) { voicePlaying = null; return false; }
            voicePlaying = null;
        }
        try {
            voicePlayer = new android.media.MediaPlayer();
            java.util.Map<String, String> headers = VideoCache.headers();
            if (headers == null) headers = new java.util.HashMap<>();
            if (!local.isEmpty() && new File(local).exists()) {
                voicePlayer.setDataSource(local);
            } else if (!url.isEmpty()) {
                String playUrl = Config.mediaUrl(url);
                if (playUrl == null || !(playUrl.startsWith("http://") || playUrl.startsWith("https://"))) {
                    ToastCompat.show(this, "语音地址无效");
                    return false;
                }
                voicePlayer.setDataSource(this, android.net.Uri.parse(playUrl), headers);
            } else {
                ToastCompat.show(this, "这条语音没有地址");
                return false;
            }
            final String mid = m.optString("id", "");
            voicePlaying = icon;
            playingVoiceId = mid;
            voicePlayer.setOnPreparedListener(mp -> {
                try {
                    mp.setPlaybackParams(new android.media.PlaybackParams().setSpeed(voiceRate()));
                    mp.start();
                    icon.setText("❚❚");
                } catch (Exception ignored) {}
            });
            voicePlayer.setOnCompletionListener(mp -> {
                icon.setText("▶");
                if (voicePlaying == icon) voicePlaying = null;
                if (mid.equals(playingVoiceId)) playingVoiceId = "";
                if (playingWave != null) {
                    playingWave.setPlaying(false);
                    playingWave = null;
                }
            });
            /* 解码/网络出错时只提示，不让异常冒到主线程把进程带崩 */
            voicePlayer.setOnErrorListener((mp, what, extra) -> {
                ToastCompat.show(this, "这条语音播放不了");
                icon.setText("▶");
                if (voicePlaying == icon) voicePlaying = null;
                if (mid.equals(playingVoiceId)) playingVoiceId = "";
                try { mp.reset(); } catch (Exception ignored) {}
                try { mp.release(); } catch (Exception ignored) {}
                if (voicePlayer == mp) voicePlayer = null;
                return true;
            });
            voicePlayer.prepareAsync();
            return true;
        } catch (Exception e) {
            playingVoiceId = "";
            if (voicePlayer != null) {
                try { voicePlayer.release(); } catch (Exception ignored) {}
                voicePlayer = null;
            }
            ToastCompat.show(this, "语音播放失败");
        }
        return false;
    }

    private void sendVoice() { pickVoiceRate(); }

    private boolean recCancel = false;
    private android.media.MediaRecorder recorder;
    private File recordFile;
    private long recordStartAt;

    private void bindMic(TextView mic) {
        mic.setOnTouchListener((v, e) -> {
            if (e.getAction() == MotionEvent.ACTION_DOWN) {
                if (androidxHasPermission()) { startRecord(mic); }
                else { requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO}, 991); }
                return true;
            }
            if (e.getAction() == MotionEvent.ACTION_MOVE) {
                if (recorder != null) {
                    boolean up = e.getY() < -Ui.dp(this, 40);
                    if (up != recCancel) {
                        recCancel = up;
                        mic.setText(up ? "取消" : "松开");
                        ToastCompat.show(this, up ? "松开取消" : "松开发送");
                    }
                }
                return true;
            }
            if (e.getAction() == MotionEvent.ACTION_UP || e.getAction() == MotionEvent.ACTION_CANCEL) {
                stopRecord(mic);
                return true;
            }
            return false;
        });
    }

    private boolean androidxHasPermission() {
        return checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED;
    }

    private void startRecord(TextView mic) {
        recCancel = false;
        try {
            File dir = new File(getCacheDir(), "voice");
            if (!dir.exists()) dir.mkdirs();
            recordFile = new File(dir, "v" + System.currentTimeMillis() + ".m4a");
            recorder = new android.media.MediaRecorder();
            recorder.setAudioSource(android.media.MediaRecorder.AudioSource.MIC);
            recorder.setOutputFormat(android.media.MediaRecorder.OutputFormat.MPEG_4);
            recorder.setAudioEncoder(android.media.MediaRecorder.AudioEncoder.AAC);
            recorder.setAudioSamplingRate(44100);
            recorder.setAudioEncodingBitRate(64000);
            recorder.setOutputFile(recordFile.getAbsolutePath());
            recorder.prepare();
            recorder.start();
            recordStartAt = System.currentTimeMillis();
            mic.setText("松开");
            mic.setScaleX(1.25f); mic.setScaleY(1.25f);
            ToastCompat.show(this, "松开发送，上滑取消");
        } catch (Exception e) {
            recorder = null;
            mic.setText("");
            ToastCompat.show(this, "无法录音，检查麦克风权限");
        }
    }

    private void stopRecord(TextView mic) {
        mic.setText("");
        mic.setScaleX(1f); mic.setScaleY(1f);
        if (recorder == null) return;
        int seconds = (int) Math.round((System.currentTimeMillis() - recordStartAt) / 1000.0);
        try { recorder.stop(); } catch (Exception ignored) {}
        try { recorder.release(); } catch (Exception ignored) {}
        recorder = null;
        if (recCancel && recordFile != null) {
            recordFile.delete();
            ToastCompat.show(this, "已取消");
            return;
        }
        if (seconds < 1 || recordFile == null || !recordFile.exists()) {
            if (recordFile != null) recordFile.delete();
            ToastCompat.show(this, "太短了，再说一句");
            return;
        }
        sendVoiceFile(recordFile, Math.min(60, seconds));
    }

    private void sendVoiceFile(File file, int seconds) {
        JSONObject m = MessageStore.make("[" + seconds + "″语音]", "audio", true);
        JSONObject audioJson = new JSONObject();
        try {
            audioJson.put("duration", seconds);
            audioJson.put("local_path", file.getAbsolutePath());
            m.put("audio", audioJson);
            m.put("local", file.getAbsolutePath());
            m.put("from", App.myId());
            m.put("from_name", App.myName());
        } catch (Exception ignored) {}
        MessageStore.append(peer, gid, m);
        renderMessages();
        if (App.guest) {
            JSONObject patch = new JSONObject(); try { patch.put("status", "sent"); } catch (Exception ignored) {}
            MessageStore.update(peer, gid, m.optString("id"), patch); renderMessages(); return;
        }
        Api.upload(file, (json, error) -> {
            if (error != null || !Api.ok(json)) {
                JSONObject patch = new JSONObject(); try { patch.put("status", "failed"); } catch (Exception ignored) {}
                MessageStore.update(peer, gid, m.optString("id"), patch); renderMessages(); return;
            }
            String url = Api.str(json, "url", "");
            JSONObject data = Api.obj(json, "data");
            if (url.isEmpty() && data != null) url = Api.str(data, "url", Api.str(data, "path", ""));
            if (url.isEmpty()) {
                JSONObject patch = new JSONObject(); try { patch.put("status", "failed"); } catch (Exception ignored) {}
                MessageStore.update(peer, gid, m.optString("id"), patch); renderMessages(); return;
            }
            JSONObject audioOut = new JSONObject();
            try { audioOut.put("url", url); audioOut.put("duration", seconds); } catch (Exception ignored) {}
            JSONObject patch = new JSONObject();
            try { patch.put("audio", audioOut); patch.put("status", "sending"); } catch (Exception ignored) {}
            MessageStore.update(peer, gid, m.optString("id"), patch);
            JSONObject extra = new JSONObject(); try { extra.put("audio", audioOut); } catch (Exception ignored) {}
            sendToServer(m, "audio", "", extra);
            renderMessages();
        });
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

        TextView bgItem = Ui.text(this, "聊天背景", 15, Ui.INK, false);
        bgItem.setPadding(Ui.dp(this, 20), Ui.dp(this, 14), Ui.dp(this, 20), Ui.dp(this, 14));
        bgItem.setBackground(Ui.ripple(Ui.SOFT, 0));
        box.addView(bgItem);
        bgItem.setOnClickListener(v -> { d.dismiss(); chatBgMenu(); });

        TextView clearItem = Ui.text(this, "清除聊天记录", 15, Ui.INK, false);
        clearItem.setPadding(Ui.dp(this, 20), Ui.dp(this, 14), Ui.dp(this, 20), Ui.dp(this, 14));
        clearItem.setBackground(Ui.ripple(Ui.SOFT, 0));
        box.addView(clearItem);
        clearItem.setOnClickListener(v -> { d.dismiss(); confirmClearThis(); });

        TextView block = Ui.text(this, "拉入黑名单", 15, 0xFFD93A3A, false);
        block.setPadding(Ui.dp(this, 20), Ui.dp(this, 14), Ui.dp(this, 20), Ui.dp(this, 14));
        block.setBackground(Ui.ripple(Ui.SOFT, 0));
        box.addView(block);
        block.setOnClickListener(v -> {
            d.dismiss();
            new AlertDialog.Builder(this)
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
        new AlertDialog.Builder(this)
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

    /** 群成员：头像 + 名字 + 身份，点一下看能做什么 */
    private void showMembers() {
        Dialog d = new Dialog(this);
        LinearLayout box = Ui.column(this);
        box.setBackgroundColor(Ui.WHITE);
        box.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 10));
        TextView title = Ui.title(this, "群成员", 15);
        title.setGravity(Gravity.CENTER); title.setPadding(0, 0, 0, Ui.dp(this, 8));
        box.addView(title);
        android.widget.ScrollView sv = new android.widget.ScrollView(this);
        LinearLayout list = Ui.column(this);
        list.setPadding(Ui.dp(this, 12), 0, Ui.dp(this, 12), Ui.dp(this, 8));
        sv.addView(list);
        box.addView(sv, Ui.lp(-1, Ui.dp(this, 380)));
        d.setContentView(box);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setGravity(Gravity.BOTTOM);
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        d.show();

        GroupCache.prefetch(gid);
        JSONObject g = GroupCache.getAny(gid);
        fillMembers(list, g);
        GroupCache.onLoaded = () -> {
            list.removeAllViews();
            fillMembers(list, GroupCache.getAny(gid));
        };
    }

    private void fillMembers(LinearLayout list, JSONObject group) {
        if (group == null) {
            TextView t = Ui.text(this, "群资料加载中…", 13, Ui.MUTED, false);
            t.setGravity(Gravity.CENTER); t.setPadding(0, Ui.dp(this, 20), 0, Ui.dp(this, 20));
            list.addView(t);
            return;
        }
        org.json.JSONArray arr = Api.arr(group, "members");
        for (int i = 0; i < arr.length(); i++) {
            JSONObject mem = arr.optJSONObject(i);
            if (mem == null) continue;
            int uid = mem.optInt("id", 0);
            String role = mem.optString("role", "member");
            LinearLayout row = Ui.row(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 8));
            row.setBackground(Ui.ripple(Ui.WHITE, Ui.dp(this, 12)));
            FrameLayout av = new FrameLayout(this);
            av.setBackground(Ui.shape(palette(uid), Ui.dp(this, 20)));
            TextView letter = Ui.text(this, mem.optString("name", "?").isEmpty() ? "?" : mem.optString("name", "?").substring(0, 1), 14, Color.WHITE, true);
            letter.setGravity(Gravity.CENTER);
            av.addView(letter, new FrameLayout.LayoutParams(-1, -1));
            String url = mem.optString("avatar", "");
            if (!url.isEmpty()) {
                ImageView img = new ImageView(this);
                img.setScaleType(ImageView.ScaleType.CENTER_CROP);
                img.setClipToOutline(true);
                img.setOutlineProvider(new android.view.ViewOutlineProvider() {
                    @Override public void getOutline(View v, android.graphics.Outline o) { o.setOval(0, 0, v.getWidth(), v.getHeight()); }
                });
                av.addView(img, new FrameLayout.LayoutParams(-1, -1));
                ImageLoader.load(url, img);
            }
            row.addView(av, Ui.lp(Ui.dp(this, 40), Ui.dp(this, 40)));
            LinearLayout mid = Ui.column(this);
            LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, -2, 1f);
            mlp.leftMargin = Ui.dp(this, 12);
            mid.addView(Ui.text(this, Remarks.get(this, uid, mem.optString("name", "用户")), 14, Ui.INK, true));
            mid.addView(Ui.text(this, "UID " + uid, 11, Ui.MUTED, false));
            row.addView(mid, mlp);
            if (!"member".equals(role)) {
                TextView badge = Ui.text(this, "owner".equals(role) ? "群主" : "管理员", 10, Color.WHITE, true);
                badge.setBackground(Ui.shape("owner".equals(role) ? Ui.GREEN : 0xFF7A8AA8, Ui.dp(this, 7)));
                badge.setPadding(Ui.dp(this, 6), Ui.dp(this, 2), Ui.dp(this, 6), Ui.dp(this, 2));
                row.addView(badge);
            }
            list.addView(row, Ui.lp(-1, -2));
            list.addView(Ui.divider(this));
        }
    }

    private void renameGroup() {
        final android.widget.EditText input = Ui.field(this, "新的群名称");
        JSONObject g = GroupCache.getAny(gid);
        if (g != null) input.setText(g.optString("name", ""));
        int pad = Ui.dp(this, 20);
        FrameLayout wrap = new FrameLayout(this);
        wrap.setPadding(pad, Ui.dp(this, 8), pad, 0);
        wrap.addView(input, new FrameLayout.LayoutParams(-1, Ui.dp(this, 48)));
        new AlertDialog.Builder(this)
                .setTitle("修改群名称")
                .setView(wrap)
                .setNegativeButton("取消", null)
                .setPositiveButton("保存", (d, w) -> {
                    String name = input.getText().toString().trim();
                    if (name.isEmpty()) return;
                    JSONObject body = new JSONObject();
                    try { body.put("gid", gid); body.put("name", name); } catch (Exception ignored) {}
                    Api.post("/group_rename", body, (json, error) -> {
                        if (error != null || json == null || !Api.ok(json)) {
                            ToastCompat.show(ChatActivity.this, Api.error(json, error != null ? error : "改名失败"));
                            return;
                        }
                        ToastCompat.show(ChatActivity.this, "群名称已更新");
                        GroupCache.clear(gid);
                        GroupCache.prefetch(gid);
                    });
                })
                .show();
    }

    /** 邀请好友进群：点了立刻给反馈，别让人干等 */

    /** @名字 上主色；@我 加粗 */
    private void applyMentionStyle(TextView view, String text) {
        if (text == null || !text.contains("@")) return;
        android.text.SpannableString span = new android.text.SpannableString(text);
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("@[^\\s@]+").matcher(text);
        String me = App.myName();
        while (matcher.find()) {
            boolean atMe = me != null && !me.isEmpty() && matcher.group().equals("@" + me);
            span.setSpan(new android.text.style.ForegroundColorSpan(Ui.GREEN), matcher.start(), matcher.end(),
                    android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            span.setSpan(new android.text.style.StyleSpan(atMe ? android.graphics.Typeface.BOLD : android.graphics.Typeface.BOLD),
                    matcher.start(), matcher.end(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        view.setText(span);
    }

    private String memberName(int uid) {
        JSONObject g = GroupCache.get(gid);
        if (g == null) return "";
        JSONArray arr = Api.arr(g, "members");
        for (int i = 0; i < arr.length(); i++) {
            JSONObject u = arr.optJSONObject(i);
            if (u != null && u.optInt("id", 0) == uid) return u.optString("name", "");
        }
        return "";
    }

    private void showMentionPicker() {
        mentionPicking = true;
        JSONObject g = GroupCache.get(gid);
        if (g == null) { GroupCache.prefetch(gid); mentionPicking = false; return; }
        JSONArray arr = Api.arr(g, "members");
        final java.util.ArrayList<JSONObject> all = new java.util.ArrayList<>();
        for (int i = 0; i < arr.length(); i++) {
            JSONObject u = arr.optJSONObject(i);
            if (u == null || u.optInt("id", 0) <= 0) continue;
            all.add(u);
        }
        if (all.isEmpty()) { mentionPicking = false; return; }

        final android.app.Dialog dlg = new android.app.Dialog(this);
        dlg.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackground(Ui.topShape(Ui.WHITE, Ui.dp(this, 20)));
        root.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 8));

        View handle = new View(this);
        handle.setBackground(Ui.shape(0x59A9A2B8, Ui.dp(this, 2)));
        LinearLayout.LayoutParams hp = Ui.lp(Ui.dp(this, 36), Ui.dp(this, 4));
        hp.gravity = Gravity.CENTER_HORIZONTAL;
        root.addView(handle, hp);

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(Ui.dp(this, 20), Ui.dp(this, 16), Ui.dp(this, 20), Ui.dp(this, 10));
        head.addView(Ui.text(this, "提醒谁看", 16, Ui.INK, true), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        final TextView count = Ui.text(this, String.valueOf(all.size()), 11.5f, Ui.MUTED, false);
        head.addView(count);
        root.addView(head);

        LinearLayout searchBox = new LinearLayout(this);
        searchBox.setOrientation(LinearLayout.HORIZONTAL);
        searchBox.setGravity(Gravity.CENTER_VERTICAL);
        searchBox.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 19)));
        searchBox.setPadding(Ui.dp(this, 14), 0, Ui.dp(this, 14), 0);
        TextView glass = Ui.text(this, "🔍", 12, Ui.MUTED, false);
        searchBox.addView(glass);
        final EditText search = new EditText(this);
        search.setHint("搜索成员");
        search.setHintTextColor(Ui.MUTED);
        search.setTextSize(14);
        search.setTextColor(Ui.INK);
        search.setSingleLine(true);
        search.setBackground(null);
        search.setPadding(Ui.dp(this, 8), 0, 0, 0);
        searchBox.addView(search, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        LinearLayout.LayoutParams sp2 = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 38));
        sp2.leftMargin = Ui.dp(this, 16);
        sp2.rightMargin = Ui.dp(this, 16);
        sp2.bottomMargin = Ui.dp(this, 8);
        root.addView(searchBox, sp2);

        final LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        final Runnable[] rebuild = new Runnable[1];
        rebuild[0] = () -> {
            list.removeAllViews();
            String kw = search.getText().toString().trim().toLowerCase();
            int hit = 0;
            for (JSONObject u : all) {
                String name = u.optString("name", "");
                if (!kw.isEmpty() && !name.toLowerCase().contains(kw)) continue;
                if (hit > 0) {
                    View line = new View(this);
                    line.setBackgroundColor(0x33A9A2B8);
                    LinearLayout.LayoutParams lp = Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Ui.dp(this, 0.5f)));
                    lp.leftMargin = Ui.dp(this, 62);
                    list.addView(line, lp);
                }
                list.addView(mentionRow(u, dlg), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                hit++;
            }
            if (hit == 0) {
                TextView empty = Ui.text(this, "没有匹配的成员", 12.5f, Ui.MUTED, false);
                empty.setGravity(Gravity.CENTER);
                empty.setPadding(0, Ui.dp(this, 36), 0, Ui.dp(this, 36));
                list.addView(empty);
            }
            count.setText(String.valueOf(hit));
        };
        search.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {}
            public void afterTextChanged(android.text.Editable e) { rebuild[0].run(); }
        });
        rebuild[0].run();

        android.widget.ScrollView scroll = new android.widget.ScrollView(this);
        scroll.setFillViewport(true);
        scroll.addView(list);
        root.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (getResources().getDisplayMetrics().heightPixels * 0.5f)));

        dlg.setContentView(root);
        dlg.setOnDismissListener(d -> mentionPicking = false);
        android.view.Window w = dlg.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            w.setGravity(Gravity.BOTTOM);
            w.setDimAmount(0.35f);
            w.addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        }
        dlg.show();
    }

    private View mentionRow(JSONObject u, android.app.Dialog dlg) {
        final int uid = u.optInt("id", 0);
        final String name = u.optString("name", "");
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.dp(this, 16), Ui.dp(this, 9), Ui.dp(this, 16), Ui.dp(this, 9));

        FrameLayout av = new FrameLayout(this);
        av.setBackground(Ui.shape(palette(uid), Ui.dp(this, 19)));
        TextView initial = Ui.text(this, name.isEmpty() ? "?" : name.substring(0, 1), 15, Color.WHITE, true);
        initial.setGravity(Gravity.CENTER);
        av.addView(initial, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        String avatarUrl = u.optString("avatar", "");
        if (!avatarUrl.isEmpty()) {
            ImageView iv = new ImageView(this);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            av.addView(iv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            iv.setVisibility(View.GONE);
            ImageLoader.load(avatarUrl, iv);
            iv.setVisibility(View.VISIBLE);
            initial.setVisibility(View.GONE);
        }
        LinearLayout.LayoutParams alp = Ui.lp(Ui.dp(this, 38), Ui.dp(this, 38));
        alp.rightMargin = Ui.dp(this, 11);
        row.addView(av, alp);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout nameRow = new LinearLayout(this);
        nameRow.setOrientation(LinearLayout.HORIZONTAL);
        nameRow.setGravity(Gravity.CENTER_VERTICAL);
        nameRow.addView(Ui.text(this, name, 14.5f, Ui.INK, false));
        String role = u.optString("role", "member");
        String roleText = "owner".equals(role) ? "群主" : ("admin".equals(role) ? "管理员" : "");
        String badge = uid == Config.WEBMASTER ? (roleText.isEmpty() ? "站长" : "站长 · " + roleText) : roleText;
        if (!badge.isEmpty()) {
            TextView tag = Ui.text(this, badge, 9, Ui.GREEN, true);
            tag.setPadding(Ui.dp(this, 5), Ui.dp(this, 1.5f), Ui.dp(this, 5), Ui.dp(this, 1.5f));
            tag.setBackground(Ui.shape(Ui.BUBBLE_ME, Ui.dp(this, 8)));
            LinearLayout.LayoutParams tlp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            tlp.leftMargin = Ui.dp(this, 5);
            nameRow.addView(tag, tlp);
        }
        if (uid == App.myId()) {
            TextView me = Ui.text(this, "我", 9, Ui.MUTED, true);
            me.setPadding(Ui.dp(this, 5), Ui.dp(this, 1.5f), Ui.dp(this, 5), Ui.dp(this, 1.5f));
            me.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 8)));
            LinearLayout.LayoutParams tlp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            tlp.leftMargin = Ui.dp(this, 5);
            nameRow.addView(me, tlp);
        }
        col.addView(nameRow);
        row.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView at = Ui.text(this, "@", 13, Ui.GREEN, true);
        row.addView(at);

        row.setOnClickListener(v -> {
            if (dlg.isShowing()) dlg.dismiss();
            insertMention(name, uid);
        });
        return row;
    }

    private void insertMention(String name, int uid) {
        mentionPicking = false;
        String text = input.getText().toString();
        if (text.endsWith("@")) text = text.substring(0, text.length() - 1);
        if (!text.isEmpty() && !text.endsWith(" ")) text = text + " ";
        input.setText(text + "@" + name + " ");
        input.setSelection(input.getText().length());
        if (!mentionIds.contains(uid)) mentionIds.add(uid);
        input.requestFocus();
    }

    private String groupName() {
        JSONObject g = GroupCache.get(gid);
        if (g != null) return Api.str(g, "name", "群聊");
        return "群聊";
    }

    /** 群分享：把群名片发给某个好友 */
    private void shareGroup() {
        Api.get("/friends", (json, error) -> {
            if (json == null) { ToastCompat.show(this, "好友列表加载失败"); return; }
            JSONArray arr = Api.arr(json, "friends");
            if (arr.length() == 0) { ToastCompat.show(this, "还没有好友"); return; }
            final java.util.ArrayList<String> names = new java.util.ArrayList<>();
            final java.util.ArrayList<Integer> ids = new java.util.ArrayList<>();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject u = arr.optJSONObject(i);
                if (u == null) continue;
                ids.add(u.optInt("id", 0));
                names.add(u.optString("name", "好友"));
            }
            new AlertDialog.Builder(this)
                    .setTitle("选择好友分享")
                    .setItems(names.toArray(new String[0]), (d, which) -> {
                        JSONObject card = new JSONObject();
                        JSONObject body = new JSONObject();
                        try {
                            card.put("kind", "group");
                            card.put("id", gid);
                            card.put("name", groupName());
                            card.put("avatar", "");
                            card.put("desc", "");
                            body.put("type", "card");
                            body.put("to", ids.get(which));
                            body.put("content", "[名片] " + groupName());
                            body.put("card", card);
                        } catch (Exception ignored) {}
                        Api.post("/send", body, (j2, e2) -> {
                            if (e2 != null || j2 == null || !Api.ok(j2)) {
                                ToastCompat.show(this, "分享失败");
                                return;
                            }
                            ToastCompat.show(this, "已分享给 " + names.get(which));
                        });
                    })
                    .setNegativeButton("取消", null)
                    .show();
        });
    }

    /** 单聊：先说明范围，再确认一次 */
    private void confirmClearThis() {
        new AlertDialog.Builder(this)
                .setTitle("清除聊天记录")
                .setMessage("只清空本机和这个好友的记录，对方那边不受影响，服务器也不删。")
                .setNegativeButton("取消", null)
                .setPositiveButton("继续", (d, w) -> new AlertDialog.Builder(this)
                        .setTitle("再确认一次")
                        .setMessage("清除后本机看不到历史消息；再进会话会从服务器重新拉一份。")
                        .setNegativeButton("取消", null)
                        .setPositiveButton("清除", (d2, w2) -> {
                            ConversationCleaner.clear(peer, gid);
                            renderMessages();
                            ToastCompat.show(this, "聊天记录已清除");
                        })
                        .show())
                .show();
    }

    private void clearHistory() {
        new AlertDialog.Builder(this)
                .setTitle("清除全部聊天记录")
                .setMessage("只清空本机记录，对方那边不受影响")
                .setNegativeButton("取消", null)
                .setPositiveButton("清除", (d, w) -> {
                    MessageStore.save(peer, gid, new JSONArray());
                    renderMessages();
                    ToastCompat.show(this, "聊天记录已清除");
                })
                .show();
    }

    private void inviteFriend() {
        InvitePicker.show(this, gid, null);
    }

    private void openSearch() {
        Intent it = new Intent(this, MsgSearchActivity.class);
        it.putExtra("gid", gid);
        startActivity(it);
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
        String[] items = {"群资料", "修改群名称", "邀请好友进群", "群公告置顶", "清空聊天记录"};
        for (String it : items) {
            TextView t = Ui.text(this, it, 14, Ui.INK, false);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, Ui.dp(this, 13), 0, Ui.dp(this, 13));
            t.setBackground(Ui.ripple(Ui.WHITE, 0));
            t.setOnClickListener(v -> {
                d.dismiss();
                if (it.equals("群成员") || it.equals("群资料")) {
                    android.content.Intent gi = new android.content.Intent(this, GroupInfoActivity.class);
                    gi.putExtra("gid", gid);
                    startActivity(gi);
                }
                else if (it.equals("修改群名称")) renameGroup();
                else if (it.equals("邀请好友进群")) inviteFriend();
                else if (it.equals("群公告置顶")) editNotice();
                else if (it.equals("清空聊天记录")) clearHistory();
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

    /** 私信回执：vector 对号。未读画一勾，读过在勾后面再叠一勾，成一个双勾符号。 */
    private static class TickView extends View {
        private final boolean read;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        TickView(android.content.Context c, boolean read) {
            super(c);
            this.read = read;
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setStrokeWidth(1.5f * c.getResources().getDisplayMetrics().density);
            paint.setColor(read ? Ui.GREEN : Ui.MUTED);
        }

        private static Path check(float ux, float uy, float dx) {
            Path p = new Path();
            p.moveTo(dx * ux + 0.6f * ux, 6.6f * uy);
            p.lineTo(dx * ux + 3.4f * ux, 9.8f * uy);
            p.lineTo(dx * ux + 9.6f * ux, 2.0f * uy);
            return p;
        }

        @Override
        protected void onMeasure(int wSpec, int hSpec) {
            int w = (int) (15f * getResources().getDisplayMetrics().density);
            int h = (int) (12f * getResources().getDisplayMetrics().density);
            setMeasuredDimension(w, h);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float ux = getWidth() / 15f, uy = getHeight() / 12f;
            if (read) canvas.drawPath(check(ux, uy, 3.4f), paint);
            canvas.drawPath(check(ux, uy, 0f), paint);
        }
    }
}
