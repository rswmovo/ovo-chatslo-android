package com.ovo.chats;

import android.content.Intent;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/** 帖子主页：论坛里独立的名字 / 头像 / 背景图 / 简介 + 此人发过的帖子 */
public class ForumAccountActivity extends PageBase {
    private String uid = "";
    private JSONObject account = null;
    private boolean exists = false;
    private TextView nameView, bioView, statView, actionBtn, ipView, dmBtn;
    private CircleImageView avatar;
    private ImageView bgView;
    private LinearLayout postsBox;
    private FrameLayout hero;
    private int page = 0;
    private boolean hasMore = false;
    private boolean loading = false;

    @Override protected void onBuild() {
        uid = getIntent() == null ? "" : getIntent().getStringExtra("uid");
        if (uid == null) uid = "";
        // 传成自己的 uid 也当本人主页，自己不能关注自己
        if (!uid.isEmpty() && uid.equals(String.valueOf(App.myId()))) uid = "";
        setTitle2(uid.isEmpty() ? "我的帖子主页" : "帖子主页");
        body.setPadding(0, 0, 0, Ui.dp(this, 34));

        buildHero();

        postsBox = Ui.column(this);
        postsBox.setPadding(Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 16), 0);
        body.addView(postsBox, Ui.lp(-1, -2));
        attachForumTabs(2);

        loadAccount();
    }

    private void buildHero() {
        hero = new FrameLayout(this);
        hero.setBackgroundColor(Ui.CREAM);
        body.addView(hero, Ui.lp(-1, Ui.dp(this, 396)));

        bgView = new ImageView(this);
        bgView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        bgView.setBackgroundColor(Ui.SOFT);
        bgView.setClipToOutline(true);
        FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(-1, Ui.dp(this, 196));
        hero.addView(bgView, blp);

        avatar = new CircleImageView(this);
        Ui.circle(avatar);
        avatar.setBackground(Ui.stroke(0xFFFFFFFF, Ui.dp(this, 45), 0xFFFFFFFF, Ui.dp(this, 3)));
        FrameLayout.LayoutParams alp = new FrameLayout.LayoutParams(Ui.dp(this, 90), Ui.dp(this, 90));
        alp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        alp.topMargin = Ui.dp(this, 150);
        hero.addView(avatar, alp);

        nameView = Ui.text(this, "", 20, Ui.INK, true);
        nameView.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams nlp = new FrameLayout.LayoutParams(-1, -2);
        nlp.topMargin = Ui.dp(this, 248);
        hero.addView(nameView, nlp);

        bioView = Ui.text(this, "", 12.5f, Ui.MUTED, false);
        bioView.setGravity(Gravity.CENTER);
        bioView.setPadding(Ui.dp(this, 28), 0, Ui.dp(this, 28), 0);
        FrameLayout.LayoutParams bioLp = new FrameLayout.LayoutParams(-1, -2);
        bioLp.topMargin = Ui.dp(this, 278);
        hero.addView(bioView, bioLp);

        statView = Ui.text(this, "", 12, Ui.MUTED, false);
        statView.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams slp = new FrameLayout.LayoutParams(-1, -2);
        slp.topMargin = Ui.dp(this, 306);
        hero.addView(statView, slp);

        ipView = Ui.text(this, "", 11, Ui.MUTED, false);
        ipView.setGravity(Gravity.CENTER);
        ipView.setVisibility(View.GONE);
        FrameLayout.LayoutParams iplp = new FrameLayout.LayoutParams(-1, -2);
        iplp.topMargin = Ui.dp(this, 328);
        hero.addView(ipView, iplp);

        actionBtn = Ui.text(this, "编辑资料", 13.5f, 0xFFFFFFFF, true);
        actionBtn.setGravity(Gravity.CENTER);
        actionBtn.setBackground(Ui.ripple(Ui.GREEN, Ui.dp(this, 20)));
        FrameLayout.LayoutParams alp2 = new FrameLayout.LayoutParams(Ui.dp(this, 168), Ui.dp(this, 40));
        alp2.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        alp2.topMargin = Ui.dp(this, 348);
        hero.addView(actionBtn, alp2);
        actionBtn.setOnClickListener(v -> onAction());
    }

    private boolean mine() { return uid == null || uid.isEmpty(); }

    private String ipText(JSONObject acc) { return ForumDetailActivity.ipText(acc); }

    private void loadAccount() {
        String path = mine() ? "/facc" : "/facc_of?id=" + uid + "&sharecode=2AADU6GCOD";
        Api.get(path, (json, error) -> {
            if (error != null || json == null) {
                ToastCompat.show(this, "加载失败，请检查网络");
                return;
            }
            JSONObject acc = Api.obj(json, "account");
            exists = acc != null && !Api.str(acc, "name", "").isEmpty();
            if (acc == null) acc = new JSONObject();
            account = acc;
            apply(acc, exists);
            if (exists) loadPosts(1);
            else renderEmpty(mine() ? "还没创建帖子主页，点上面的按钮创建" : "TA 还没有创建帖子主页");
        });
    }

    private void apply(JSONObject acc, boolean has) {
        String name = Api.str(acc, "name", "");
        boolean isMine = mine();
        nameView.setText(name.isEmpty() ? (isMine ? "我" : "用户") : name);
        String bio = Api.str(acc, "bio", "");
        if (!bio.isEmpty()) bioView.setText(bio);
        else if (!has) bioView.setText(isMine ? "创建后就会出现在论坛里" : "这个人还没创建帖子主页");
        else bioView.setText(isMine ? "点「编辑资料」写一句简介" : "这个人还没写简介");

        if (has) {
            statView.setText(acc.optInt("postCount", 0) + " 帖子 · "
                    + acc.optInt("followers", 0) + " 粉丝 · "
                    + acc.optInt("following", 0) + " 关注");
        } else {
            statView.setText(isMine ? "论坛里的帖子和评论都会用这里的名字和头像" : "没有帖子主页");
        }

        String ip = ipText(acc);
        ipView.setText(ip);
        ipView.setVisibility(ip.isEmpty() ? View.GONE : View.VISIBLE);
        /* 自己的 /facc 不一定带归属地，用 facc_of 再问一次 */
        if (ip.isEmpty() && mine() && App.myId() > 0) {
            Api.get("/facc_of?id=" + App.myId() + "&sharecode=2AADU6GCOD", (j2, e2) -> {
                JSONObject a2 = j2 == null ? null : Api.obj(j2, "account");
                if (a2 == null) a2 = j2;
                String ip2 = ipText(a2);
                if (!ip2.isEmpty()) {
                    ipView.setText(ip2);
                    ipView.setVisibility(View.VISIBLE);
                }
            });
        }

        String avatarUrl = Api.str(acc, "avatar", "");
        if (!avatarUrl.isEmpty() && !"null".equals(avatarUrl)) ImageLoader.load(avatarUrl, avatar);
        String bg = Api.str(acc, "bg", "");
        if (!bg.isEmpty() && !"null".equals(bg)) ImageLoader.load(bg, bgView);

        refreshAction();
    }

    private void refreshAction() {
        if (mine()) {
            /* 自己的主页不放设置：没建就创建，建好了直接编辑 */
            actionBtn.setVisibility(View.VISIBLE);
            actionBtn.setText(exists ? "编辑资料" : "创建帖子主页");
            actionBtn.setOnClickListener(v -> startActivity(new Intent(this, ForumAccountEditActivity.class)));
            actionBtn.setBackground(Ui.ripple(Ui.GREEN, Ui.dp(this, 20)));
            actionBtn.setTextColor(0xFFFFFFFF);
            if (dmBtn != null) dmBtn.setVisibility(View.GONE);
            return;
        }
        actionBtn.setVisibility(View.VISIBLE);
        boolean following = account != null && account.optBoolean("isFollowing", false);
        actionBtn.setText(following ? "已关注" : "关注");
        actionBtn.setOnClickListener(v -> onAction());
        if (dmBtn == null) {
            dmBtn = Ui.text(this, "私聊", 13, Ui.GREEN, true);
            dmBtn.setGravity(Gravity.CENTER);
            dmBtn.setBackground(Ui.ripple(Ui.SOFT, Ui.dp(this, 20)));
            FrameLayout.LayoutParams dlp = new FrameLayout.LayoutParams(Ui.dp(this, 84), Ui.dp(this, 40));
            dlp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
            dlp.leftMargin = Ui.dp(this, 190);
            dlp.topMargin = Ui.dp(this, 348);
            hero.addView(dmBtn, dlp);
            dmBtn.setOnClickListener(v -> ForumChatActivity.open(this, uid, account == null ? "" : account.optString("name", "")));
        }
        dmBtn.setVisibility(View.VISIBLE);
        actionBtn.setBackground(Ui.ripple(following ? Ui.SOFT : Ui.GREEN, Ui.dp(this, 20)));
        actionBtn.setTextColor(following ? Ui.MUTED : 0xFFFFFFFF);
    }

    private void onAction() {
        if (mine()) {
            Intent it = new Intent(this, ForumAccountEditActivity.class);
            startActivity(it);
            return;
        }
        if (uid.isEmpty()) return;
        try {
            JSONObject b = new JSONObject();
            b.put("to", uid);
            actionBtn.setEnabled(false);
            Api.post("/facc_follow", b, (json, error) -> {
                actionBtn.setEnabled(true);
                if (error != null || json == null) {
                    ToastCompat.show(this, "操作失败");
                    return;
                }
                boolean following = account == null || !account.optBoolean("isFollowing", false);
                if (json.has("following")) following = json.optBoolean("following", following);
                else if (json.has("isFollowing")) following = json.optBoolean("isFollowing", following);
                try {
                    if (account == null) account = new JSONObject();
                    account.put("isFollowing", following);
                    if (json.has("followers")) account.put("followers", json.optInt("followers", 0));
                } catch (Exception ignored) {}
                apply(account, true);
                ToastCompat.show(this, following ? "已关注" : "已取消关注");
            });
        } catch (Exception ignored) {}
    }

    @Override protected void onResume() {
        super.onResume();
        if (mine() && postsBox != null && postsBox.getChildCount() == 0) loadAccount();
    }

    private void renderEmpty(String text) {
        postsBox.removeAllViews();
        TextView t = Ui.text(this, text, 13, Ui.MUTED, false);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, Ui.dp(this, 30), 0, Ui.dp(this, 30));
        postsBox.addView(t, Ui.lp(-1, -2));
        if (mine() && exists) {
            TextView del = Ui.text(this, "注销帖子账号", 12.5f, 0xFFD9333A, false);
            del.setGravity(Gravity.CENTER);
            del.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 8));
            LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(-1, -2);
            dl.topMargin = Ui.dp(this, 6);
            dl.bottomMargin = Ui.dp(this, 10);
            postsBox.addView(del, dl);
            del.setOnClickListener(v -> startActivity(new Intent(this, AccountDeleteActivity.class)));
        }
    }

    private void loadPosts(int target) {
        if (loading) return;
        loading = true;
        page = target;
        String pid = mine() ? String.valueOf(App.myId()) : uid;
        Api.get("/facc_posts?id=" + pid + "&page=" + target + "&size=10", (json, error) -> {
            loading = false;
            if (error != null || json == null) return;
            JSONArray posts = Api.arr(json, "posts");
            hasMore = json.optBoolean("hasMore", false);
            if (target == 1) postsBox.removeAllViews();
            for (int i = 0; i < posts.length(); i++) {
                JSONObject p = posts.optJSONObject(i);
                if (p != null) postsBox.addView(postCard(p), Ui.lp(-1, -2));
            }
            if (postsBox.getChildCount() == 0) renderEmpty("还没有发过帖子");
        });
    }

    private View postCard(JSONObject p) {
        LinearLayout card = Ui.column(this);
        card.setBackground(Ui.shape(Ui.WHITE, Ui.dp(this, 18)));
        card.setPadding(Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 12));
        LinearLayout.LayoutParams lp = Ui.lp(-1, -2);
        lp.bottomMargin = Ui.dp(this, 10);
        card.setLayoutParams(lp);

        String name = Api.str(p, "name", "用户");
        TextView who = Ui.text(this, name + " · " + LGTime.string(p.optLong("ts", 0)), 12.5f, Ui.MUTED, false);
        card.addView(who);
        TextView text = Ui.text(this, p.optString("text", ""), 14.5f, Ui.INK, false);
        text.setLineSpacing(Ui.dp(this, 3), 1f);
        text.setMaxLines(6);
        LinearLayout.LayoutParams tlp = Ui.lp(-1, -2);
        tlp.topMargin = Ui.dp(this, 6);
        card.addView(text, tlp);
        String hint = "赞 " + p.optInt("likeCount", 0) + " · 评论 " + p.optInt("replyCount", 0);
        TextView foot = Ui.text(this, hint, 11.5f, Ui.MUTED, false);
        LinearLayout.LayoutParams flp = Ui.lp(-1, -2);
        flp.topMargin = Ui.dp(this, 8);
        card.addView(foot, flp);

        card.setOnClickListener(v -> {
            ForumCache.prefetch(p);
            Intent it = new Intent(this, ForumDetailActivity.class);
            it.putExtra("post", p.toString());
            startActivity(it);
        });
        return card;
    }

    /* 论坛写入接口 403 时：是不是「请先创建帖子账户」 */
    public static boolean needsAccountError(String error) {
        if (error == null) return false;
        return error.contains("帖子账户") || error.contains("facc");
    }

    public static void promptCreate(final android.app.Activity host, String action) {
        if (host == null || host.isFinishing()) return;
        new AlertDialog.Builder(host)
                .setTitle("先创建帖子账户")
                .setMessage(action + "需要先创建帖子账户。\n\n帖子账户是你在论坛里显示的名字和头像，跟聊天昵称分开，不影响好友和聊天。")
                .setNegativeButton("以后再说", null)
                .setPositiveButton("去创建", (d, w) -> host.startActivity(new Intent(host, ForumAccountEditActivity.class)))
                .show();
    }
}
