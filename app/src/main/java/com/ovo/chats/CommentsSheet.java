package com.ovo.chats;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.text.InputType;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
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
import android.widget.ScrollView;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 视频评论弹层：楼层 + 回复折叠，行为对齐 iOS 的 CommentViewController */
public class CommentsSheet {
    public interface Listener { void onComment(String text); }
    private final Context context;
    private final JSONObject moment;
    private final Listener listener;
    private Dialog dialog;
    private LinearLayout sheet, listBox, emojiPanel, replyChip;
    private TextView replyChipName;
    private EditText input;
    private boolean emojiOpen = false;
    private String replyToCid = "";
    private String replyToName = "";
    private final Set<String> expanded = new HashSet<>();
    private JSONArray comments = new JSONArray();
    private static final String[] EMOJIS = {
        "😀","😂","🥰","😎","🤔","😭","👍","🎉","❤️","🔥","👏","🙏","😅","😳","🥺","🤩",
        "😴","😇","🤯","😤","😋","🤗","🫶","💯","✨","🌿","☀️","🌙","🍀","🎵","📷","🎬"
    };

    public CommentsSheet(Context c, JSONObject m, Listener l) {
        context = c; moment = m; listener = l;
    }

    private static String cid(JSONObject c) {
        if (c == null) return "";
        String v = c.optString("cid", "");
        if (v.isEmpty()) v = c.optString("id", "");
        return v;
    }

    private static String parentCid(JSONObject c) {
        if (c == null) return "";
        String v = c.optString("reply_to", "");
        if (v.isEmpty()) v = c.optString("comment_id", "");
        return v;
    }

    public void show() {
        dialog = new Dialog(context);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        FrameLayout root = new FrameLayout(context);
        root.setBackgroundColor(0x66000000);
        root.setOnClickListener(v -> dismiss());

        sheet = Ui.column(context);
        sheet.setBackground(Ui.topShape(Ui.WHITE, Ui.dp(context, 24)));
        sheet.setPadding(0, 0, 0, 0);
        FrameLayout.LayoutParams slp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
        root.addView(sheet, slp);

        LinearLayout head = Ui.row(context);
        head.setPadding(Ui.dp(context, 18), Ui.dp(context, 14), Ui.dp(context, 10), Ui.dp(context, 6));
        TextView title = Ui.title(context, "评论", 17);
        head.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        TextView close = Ui.text(context, "关闭", 12, Ui.MUTED, false);
        close.setPadding(Ui.dp(context, 10), Ui.dp(context, 6), Ui.dp(context, 4), Ui.dp(context, 6));
        close.setOnClickListener(v -> dismiss());
        head.addView(close);
        sheet.addView(head);
        sheet.addView(Ui.divider(context));

        listBox = Ui.column(context);
        listBox.setPadding(Ui.dp(context, 16), Ui.dp(context, 6), Ui.dp(context, 16), Ui.dp(context, 8));
        ScrollView sc = new ScrollView(context);
        sc.setVerticalScrollBarEnabled(false);
        sc.addView(listBox);
        sheet.addView(sc, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(context, 280)));
        loadComments();

        /* 回复对象提示条 */
        replyChip = Ui.row(context);
        replyChip.setPadding(Ui.dp(context, 18), Ui.dp(context, 4), Ui.dp(context, 18), 0);
        replyChipName = Ui.text(context, "", 11, Ui.GREEN_DARK, false);
        replyChip.addView(replyChipName, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        TextView cancelReply = Ui.text(context, "取消", 11, Ui.MUTED, false);
        cancelReply.setPadding(Ui.dp(context, 8), 0, 0, 0);
        cancelReply.setOnClickListener(v -> clearReply());
        replyChip.addView(cancelReply);
        replyChip.setVisibility(View.GONE);
        sheet.addView(replyChip);

        sheet.addView(Ui.divider(context));
        LinearLayout bar = Ui.row(context);
        bar.setPadding(Ui.dp(context, 8), Ui.dp(context, 7), Ui.dp(context, 8), Ui.dp(context, 7));
        FrameLayout emoji = icon(LineIcon.EMOJI, v -> toggleEmoji());
        bar.addView(emoji, Ui.lp(Ui.dp(context, 38), Ui.dp(context, 40)));
        input = Ui.field(context, "说点什么…");
        input.setBackground(Ui.shape(Ui.SOFT, Ui.dp(context, 18)));
        input.setPadding(Ui.dp(context, 14), 0, Ui.dp(context, 14), 0);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        LinearLayout.LayoutParams ilp = Ui.lp(0, Ui.dp(context, 40), 1);
        ilp.leftMargin = Ui.dp(context, 4); ilp.rightMargin = Ui.dp(context, 6);
        bar.addView(input, ilp);
        TextView send = Ui.text(context, "发送", 12.5f, Color.WHITE, true);
        send.setGravity(Gravity.CENTER);
        send.setBackground(Ui.ripple(Ui.GREEN, Ui.dp(context, 20)));
        send.setPadding(Ui.dp(context, 12), 0, Ui.dp(context, 12), 0);
        bar.addView(send, Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT, Ui.dp(context, 40)));
        send.setOnClickListener(v -> send());
        final TextView sendRef = send;
        send.setEnabled(false);
        send.setAlpha(0.45f);
        input.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {
                boolean on = s != null && s.toString().trim().length() > 0;
                sendRef.setEnabled(on);
                sendRef.setAlpha(on ? 1f : 0.45f);
            }
            @Override public void afterTextChanged(android.text.Editable s) {}
        });
        input.setOnFocusChangeListener((v, hasFocus) -> { if (hasFocus) hideEmoji(); });
        sheet.addView(bar);

        emojiPanel = buildEmoji();
        emojiPanel.setVisibility(View.GONE);
        sheet.addView(emojiPanel, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(context, 178)));

        dialog.setContentView(root);
        Window w = dialog.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            w.setGravity(Gravity.BOTTOM);
            w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE | WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN);
            w.setDimAmount(0f);
        }
        dialog.show();
        root.setAlpha(0f);
        sheet.setTranslationY(Ui.dp(context, 260));
        root.animate().alpha(1f).setDuration(240).start();
        sheet.animate().translationY(0f).setDuration(320)
            .setInterpolator(new android.view.animation.DecelerateInterpolator(1.6f)).start();
    }

    private FrameLayout icon(int mode, View.OnClickListener click) {
        FrameLayout f = new FrameLayout(context);
        f.setBackground(Ui.ripple(Ui.SOFT, Ui.dp(context, 12)));
        LineIcon ic = new LineIcon(context); ic.setMode(mode); ic.setIconColor(Ui.INK);
        f.addView(ic, new FrameLayout.LayoutParams(Ui.dp(context, 20), Ui.dp(context, 20), Gravity.CENTER));
        f.setOnClickListener(click);
        return f;
    }

    /* ---------- 数据 ---------- */

    private void loadComments() {
        JSONArray raw = moment.optJSONArray("comments");
        comments = new JSONArray();
        if (raw != null) for (int i = 0; i < raw.length(); i++) {
            JSONObject c = raw.optJSONObject(i);
            if (c != null) comments.put(c);
        }
        render();
    }

    private void render() {
        listBox.removeAllViews();
        if (comments.length() == 0) {
            TextView empty = Ui.text(context, "还没有评论，来坐第一排", 12, Ui.MUTED, false);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, Ui.dp(context, 72), 0, Ui.dp(context, 72));
            listBox.addView(empty);
            return;
        }
        Map<String, JSONObject> byId = new HashMap<>();
        for (int i = 0; i < comments.length(); i++) {
            JSONObject c = comments.optJSONObject(i);
            String id = cid(c);
            if (!id.isEmpty()) byId.put(id, c);
        }
        Map<String, List<JSONObject>> children = new LinkedHashMap<>();
        List<JSONObject> roots = new ArrayList<>();
        for (int i = 0; i < comments.length(); i++) {
            JSONObject c = comments.optJSONObject(i);
            String parent = parentCid(c);
            if (!parent.isEmpty() && byId.containsKey(parent) && !parent.equals(cid(c))) {
                List<JSONObject> list = children.get(parent);
                if (list == null) { list = new ArrayList<>(); children.put(parent, list); }
                list.add(c);
            } else {
                roots.add(c);
            }
        }
        /* 置顶楼层排最前，其余保持服务端顺序 */
        List<JSONObject> ordered = new ArrayList<>();
        for (JSONObject r : roots) if (r.optBoolean("pinned", false)) ordered.add(r);
        for (JSONObject r : roots) if (!r.optBoolean("pinned", false)) ordered.add(r);

        for (JSONObject root : ordered) {
            listBox.addView(commentRow(root, false));
            String rid = cid(root);
            List<JSONObject> kids = children.get(rid);
            int declared = root.optInt("reply_count", 0);
            if (declared == 0) {
                JSONArray arr = root.optJSONArray("replies");
                if (arr != null) declared = arr.length();
            }
            int count = Math.max(kids == null ? 0 : kids.size(), declared);
            if (count == 0) continue;
            boolean open = expanded.contains(rid);
            TextView toggle = Ui.text(context, open ? "收起回复  ⌃" : "共 " + count + " 条回复  ⌄",
                    11.5f, Ui.GREEN_DARK, true);
            toggle.setPadding(Ui.dp(context, 40), Ui.dp(context, 2), 0, Ui.dp(context, 4));
            final String rootId = rid;
            toggle.setOnClickListener(v -> {
                if (expanded.contains(rootId)) expanded.remove(rootId); else expanded.add(rootId);
                render();
            });
            listBox.addView(toggle);
            if (open && kids != null) {
                for (JSONObject kid : kids) listBox.addView(commentRow(kid, true));
            }
        }
    }

    private View avatarFor(JSONObject c, int size) {
        FrameLayout av = new FrameLayout(context);
        String seed = c.optString("user_id", c.optString("user_name", ""));
        int color = 0xFFE7DEFF;
        int[] palette = {0xFF6B4CC7, 0xFF3D8CDB, 0xFFE66B8C, 0xFF33AD8C, 0xFFED8F47};
        if (!seed.isEmpty()) color = palette[Math.abs(seed.hashCode()) % palette.length];
        av.setBackground(Ui.shape(color, Ui.dp(context, 999)));
        String name = c.optString("user_name", "O");
        TextView a = Ui.text(context, name.isEmpty() ? "O" : name.substring(0, 1), 12, Color.WHITE, true);
        a.setGravity(Gravity.CENTER);
        av.addView(a, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        String avUrl = c.optString("user_avatar", "");
        if (avUrl.isEmpty()) {
            JSONObject au = c.optJSONObject("author");
            if (au != null) avUrl = au.optString("avatar", "");
        }
        if (avUrl.isEmpty()) avUrl = Avatars.of(c.optInt("user_id", 0));
        if (!avUrl.isEmpty()) {
            ImageView portrait = new ImageView(context);
            portrait.setScaleType(ImageView.ScaleType.CENTER_CROP);
            av.addView(portrait, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            ImageLoader.load(avUrl, portrait);
        }
        return av;
    }

    private View commentRow(JSONObject c, boolean isReply) {
        final String id = cid(c);
        final String name = c.optString("user_name", "OVO 用户");
        LinearLayout row = Ui.row(context);
        row.setPadding(0, Ui.dp(context, isReply ? 4 : 7), 0, Ui.dp(context, isReply ? 4 : 7));
        row.setBackground(Ui.ripple(Color.TRANSPARENT, Ui.dp(context, 10)));
        if (isReply) row.addView(new View(context), Ui.lp(Ui.dp(context, 34), 1));
        int size = isReply ? 24 : 30;
        if (Kawaii.ON) {
            /* 每条评论挂一个随机小贴纸，同一条评论每次都一样 */
            android.widget.FrameLayout av = new android.widget.FrameLayout(context);
            av.addView(avatarFor(c, size), new android.widget.FrameLayout.LayoutParams(Ui.dp(context, size), Ui.dp(context, size)));
            ImageView badge = new ImageView(context);
            badge.setImageBitmap(Kawaii.badge(context, id));
            android.widget.FrameLayout.LayoutParams blp = new android.widget.FrameLayout.LayoutParams(
                    Ui.dp(context, isReply ? 12 : 15), Ui.dp(context, isReply ? 12 : 15));
            blp.gravity = Gravity.END | Gravity.TOP;
            av.addView(badge, blp);
            row.addView(av, Ui.lp(Ui.dp(context, size), Ui.dp(context, size)));
        } else {
            row.addView(avatarFor(c, size), Ui.lp(Ui.dp(context, size), Ui.dp(context, size)));
        }

        LinearLayout col = Ui.column(context);
        col.setPadding(Ui.dp(context, 10), 0, Ui.dp(context, 8), 0);

        SpannableStringBuilder head = new SpannableStringBuilder();
        if (c.optBoolean("pinned", false) && !isReply) head.append("置顶  ");
        head.append(name);
        head.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), 0, head.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        head.setSpan(new ForegroundColorSpan(Ui.GREEN_DARK), 0, head.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        String replyName = c.optString("reply_name", "");
        if (!replyName.isEmpty() && isReply) {
            int st = head.length();
            head.append("  回复 ").append(replyName);
            head.setSpan(new ForegroundColorSpan(Ui.MUTED), st, head.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        TextView nameView = Ui.text(context, "", 11.5f, Ui.GREEN_DARK, true);
        nameView.setText(head);
        col.addView(nameView);

        String text = c.optString("content", "");
        if (!text.isEmpty()) {
            TextView body = Ui.text(context, text, 13, Ui.INK, false);
            body.setPadding(0, Ui.dp(context, 2), 0, 0);
            col.addView(body);
        }
        String sticker = c.optString("sticker_url", "");
        if (!sticker.isEmpty()) {
            ImageView st = new ImageView(context);
            st.setScaleType(ImageView.ScaleType.FIT_CENTER);
            LinearLayout.LayoutParams slp = Ui.lp(Ui.dp(context, 64), Ui.dp(context, 64));
            slp.topMargin = Ui.dp(context, 4);
            col.addView(st, slp);
            ImageLoader.load(sticker, st);
        }

        LinearLayout acts = Ui.row(context);
        acts.setPadding(0, Ui.dp(context, 3), 0, 0);
        JSONArray likes = c.optJSONArray("likes");
        int likeCount = c.optInt("like_count", likes == null ? 0 : likes.length());
        boolean liked = false;
        String me = String.valueOf(App.myId());
        if (likes != null && !me.isEmpty()) {
            for (int i = 0; i < likes.length(); i++) {
                if (me.equals(String.valueOf(likes.opt(i)))) { liked = true; break; }
            }
        }
        final TextView likeBtn = MIcon.labeled(context, liked ? "fillheart" : "heart",
                likeCount > 0 ? String.valueOf(likeCount) : "赞", 11.5f, liked ? 0xFFF03D6B : Ui.MUTED);
        final boolean likedNow = liked;
        likeBtn.setOnClickListener(v -> toggleLike(c, likedNow));
        acts.addView(likeBtn);
        TextView replyBtn = Ui.text(context, "回复", 11.5f, Ui.MUTED, false);
        replyBtn.setPadding(Ui.dp(context, 18), 0, 0, 0);
        replyBtn.setOnClickListener(v -> beginReply(id, name));
        acts.addView(replyBtn);

        String ts = c.optString("ago", "");
        if (ts.isEmpty() && c.optLong("ts", 0) > 0) ts = LGTime.string(c.optLong("ts", 0));
        if (!ts.isEmpty()) {
            TextView time = Ui.text(context, ts, 10.5f, Ui.MUTED, false);
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
            tlp.leftMargin = Ui.dp(context, 12);
            time.setGravity(Gravity.END);
            acts.addView(time, tlp);
        }
        col.addView(acts);
        row.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        row.setOnClickListener(v -> beginReply(id, name));
        return row;
    }

    private void toggleLike(JSONObject c, boolean likedNow) {
        String mid = moment.optString("id", "");
        String id = cid(c);
        if (mid.isEmpty() || id.isEmpty() || App.guest) return;
        JSONArray likes = c.optJSONArray("likes");
        JSONArray next = new JSONArray();
        String me = String.valueOf(App.myId());
        if (likes != null) for (int i = 0; i < likes.length(); i++) {
            String who = String.valueOf(likes.opt(i));
            if (likedNow && me.equals(who)) continue;
            next.put(who);
        }
        if (!likedNow && !me.isEmpty()) next.put(me);
        try {
            c.put("likes", next);
            c.put("like_count", next.length());
        } catch (Exception ignored) {}
        render();
        JSONObject body = new JSONObject();
        try { body.put("moment_id", mid); body.put("comment_id", id); } catch (Exception ignored) {}
        Api.post("/comment_like", body, (j, e) -> {});
    }

    private void beginReply(String id, String name) {
        if (id.isEmpty()) return;
        replyToCid = id;
        replyToName = name;
        input.setHint("回复 " + name + "…");
        replyChipName.setText("正在回复 " + name);
        replyChip.setVisibility(View.VISIBLE);
        input.requestFocus();
        showKeyboard();
    }

    private void clearReply() {
        replyToCid = "";
        replyToName = "";
        input.setHint("说点什么…");
        replyChip.setVisibility(View.GONE);
    }

    private void toggleEmoji() {
        if (emojiOpen) { hideEmoji(); input.requestFocus(); showKeyboard(); }
        else {
            hideKeyboard();
            emojiPanel.setVisibility(View.VISIBLE);
            emojiOpen = true;
        }
    }

    private void hideEmoji() {
        if (emojiPanel != null) emojiPanel.setVisibility(View.GONE);
        emojiOpen = false;
    }

    private LinearLayout buildEmoji() {
        LinearLayout panel = Ui.column(context);
        panel.setBackgroundColor(Ui.SOFT);
        GridLayout grid = new GridLayout(context);
        grid.setColumnCount(8);
        grid.setPadding(Ui.dp(context, 6), Ui.dp(context, 6), Ui.dp(context, 6), Ui.dp(context, 6));
        for (String e : EMOJIS) {
            TextView t = Ui.text(context, e, 21, Ui.INK, false);
            t.setGravity(Gravity.CENTER);
            t.setBackground(Ui.ripple(Color.TRANSPARENT, Ui.dp(context, 8)));
            t.setOnClickListener(v -> {
                int s = input.getSelectionStart();
                input.getText().insert(s, e);
            });
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = Ui.dp(context, 42); lp.height = Ui.dp(context, 38);
            grid.addView(t, lp);
        }
        ScrollView sc = new ScrollView(context);
        sc.addView(grid);
        panel.addView(sc, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        TextView del = Ui.text(context, "⌫  删除", 11, Ui.MUTED, false);
        del.setGravity(Gravity.CENTER);
        del.setPadding(0, Ui.dp(context, 6), 0, Ui.dp(context, 6));
        del.setOnClickListener(v -> {
            int s = input.getSelectionStart();
            if (s > 0) input.getText().delete(s - 1, s);
        });
        panel.addView(del, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(context, 30)));
        return panel;
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) context.getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(input.getWindowToken(), 0);
        input.clearFocus();
    }

    private void showKeyboard() {
        InputMethodManager imm = (InputMethodManager) context.getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) imm.showSoftInput(input, InputMethodManager.SHOW_IMPLICIT);
    }

    private String rootOf(String id) {
        if (id.isEmpty()) return "";
        for (int i = 0; i < comments.length(); i++) {
            JSONObject c = comments.optJSONObject(i);
            if (id.equals(cid(c))) {
                String p = parentCid(c);
                return p.isEmpty() ? id : p;
            }
        }
        return id;
    }

    private void send() {
        final String text = input.getText().toString().trim();
        if (text.isEmpty()) return;
        final String targetCid = replyToCid;
        final String targetName = replyToName;
        final String root = rootOf(targetCid);

        /* 先本地插入，交互不等网络 */
        JSONObject c = new JSONObject();
        try {
            c.put("cid", "tmp" + System.currentTimeMillis());
            c.put("id", "tmp" + System.currentTimeMillis());
            c.put("user_name", App.myName());
            c.put("user_id", App.myId());
            c.put("content", text);
            c.put("ts", System.currentTimeMillis() / 1000);
            c.put("reply_to", targetCid.isEmpty() ? "" : root);
            c.put("reply_name", targetName);
            c.put("likes", new JSONArray());
            comments.put(c);
        } catch (Exception ignored) {}
        if (!targetCid.isEmpty()) expanded.add(root);
        input.setText("");
        clearReply();
        render();
        if (listener != null) listener.onComment(text);

        String mid = moment.optString("id", "");
        if (mid.isEmpty() || App.guest) return;
        JSONObject body = new JSONObject();
        try {
            body.put("moment_id", mid);
            body.put("content", text);
            if (!targetCid.isEmpty()) body.put("comment_id", targetCid);
        } catch (Exception ignored) {}
        Api.post("/comment", body, (j, e) -> {
            if (e != null || !Api.ok(j)) {
                ToastCompat.show(context, e != null ? e : Api.error(j, "评论发送失败"));
                loadComments();
                return;
            }
            syncFromServer(mid);
        });
    }

    private void syncFromServer(String mid) {
        Api.get("/moments", (json, e) -> {
            if (json == null) return;
            JSONArray arr = json.optJSONArray("moments");
            if (arr == null) return;
            for (int i = 0; i < arr.length(); i++) {
                JSONObject m = arr.optJSONObject(i);
                if (m != null && mid.equals(m.optString("id", ""))) {
                    JSONArray next = m.optJSONArray("comments");
                    try {
                        if (next != null) moment.put("comments", next);
                    } catch (Exception ignored) {}
                    loadComments();
                    return;
                }
            }
        });
    }

    private void dismiss() {
        if (dialog == null) return;
        sheet.animate().translationY(Ui.dp(context, 260)).setDuration(220)
            .setInterpolator(new android.view.animation.AccelerateInterpolator()).start();
        sheet.postDelayed(() -> { if (dialog != null) dialog.dismiss(); }, 210);
    }
}