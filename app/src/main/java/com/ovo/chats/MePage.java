package com.ovo.chats;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONObject;

/** 我的页：渐变个人卡 + 数据三宫格 + 分组菜单 */
public class MePage extends FrameLayout {

    private LinearLayout menuBox;
    private TextView nameLabel, signLabel, uidLabel, heroTag;
    private TextView statCoins, statStreak, statTotal;
    private TextView checkinBtn;
    private CoinBarView coinBar;
    private CircleImageView avatar;
    private boolean checkedIn;

    public MePage(Context c) {
        super(c);
        setBackgroundColor(Ui.CREAM);
        final Context ctx = c;

        LinearLayout col = Ui.column(c);
        addView(col, new LayoutParams(-1, -1));
        col.setOnApplyWindowInsetsListener((v, insets) -> {
            v.setPadding(0, insets.getSystemWindowInsetTop(), 0, 0);
            return insets;
        });

        LinearLayout head = Ui.row(c);
        head.setPadding(Ui.dp(c, 20), Ui.dp(c, 8), Ui.dp(c, 16), Ui.dp(c, 6));
        head.setGravity(Gravity.CENTER_VERTICAL);
        col.addView(head);
        head.addView(Ui.title(c, "我的", 26), new LinearLayout.LayoutParams(0, -2, 1f));
        if (Kawaii.ON) {
            ImageView usagi = new ImageView(c);
            usagi.setImageBitmap(Kawaii.sticker(c, "kw_peek_usagi"));
            usagi.setScaleType(ImageView.ScaleType.FIT_CENTER);
            LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(Ui.dp(c, 34), Ui.dp(c, 34));
            ulp.rightMargin = Ui.dp(c, 6);
            head.addView(usagi, ulp);
        }

        checkinBtn = Ui.text(c, "签到", 12, Ui.GREEN_DARK, true);
        checkinBtn.setGravity(Gravity.CENTER);
        checkinBtn.setBackground(Ui.ripple(Ui.SOFT, Ui.dp(c, 15)));
        LinearLayout.LayoutParams cblp = new LinearLayout.LayoutParams(Ui.dp(c, 66), Ui.dp(c, 30));
        cblp.rightMargin = Ui.dp(c, 8);
        head.addView(checkinBtn, cblp);
        checkinBtn.setOnClickListener(v -> doCheckin());

        TextView gear = MIcon.make(c, "settings", 20, Ui.MUTED);
        head.addView(gear, new LinearLayout.LayoutParams(Ui.dp(c, 36), Ui.dp(c, 36)));
        gear.setOnClickListener(v -> c.startActivity(new Intent(c, SettingsActivity.class)));

        LinearLayout coinRow = Ui.row(c);
        coinRow.setPadding(Ui.dp(c, 20), Ui.dp(c, 2), Ui.dp(c, 20), Ui.dp(c, 10));
        col.addView(coinRow);
        coinBar = new CoinBarView(c);
        coinBar.setOnClickListener(v -> c.startActivity(new Intent(c, CheckinActivity.class)));
        if (App.coinsCache >= 0) {
            coinBar.setInfinite(App.coinsInfinite || App.myId() == 1);
            coinBar.setCoins(App.coinsCache);
        }
        App.coinListener = () -> {
            if (coinBar == null) return;
            coinBar.setInfinite(App.coinsInfinite || App.myId() == 1);
            coinBar.setCoins(App.coinsCache);
        };
        LinearLayout.LayoutParams coinLp = new LinearLayout.LayoutParams(Ui.dp(c, 196), Ui.dp(c, 30));
        coinLp.gravity = Gravity.CENTER_HORIZONTAL;
        coinRow.addView(coinBar, coinLp);

        ScrollView scroll = new ScrollView(c);
        scroll.setClipToPadding(false);
        col.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
        LinearLayout body = Ui.column(c);
        body.setPadding(Ui.dp(c, 16), Ui.dp(c, 4), Ui.dp(c, 16), Ui.dp(c, 110));
        scroll.addView(body);

        /* ── 渐变个人卡 ── */
        LinearLayout hero = Ui.column(c);
        hero.setBackground(grad(Ui.GREEN, Ui.GREEN_DARK, Ui.dp(c, 24)));
        hero.setPadding(Ui.dp(c, 18), Ui.dp(c, 18), Ui.dp(c, 16), Ui.dp(c, 16));
        body.addView(hero);
        hero.setOnClickListener(v -> start(ProfileEditActivity.class));

        LinearLayout heroTop = Ui.row(c);
        heroTop.setGravity(Gravity.CENTER_VERTICAL);
        hero.addView(heroTop);

        avatar = new CircleImageView(c);
        Ui.circle(avatar);
        avatar.setBackground(Ui.stroke(0x55FFFFFF, Ui.dp(c, 34), 0xFFFFFFFF, Ui.dp(c, 2)));
        heroTop.addView(avatar, Ui.lp(Ui.dp(c, 68), Ui.dp(c, 68)));
        if (Kawaii.ON) {
            avatar.setBackground(Ui.stroke(Kawaii.PINK, Ui.dp(c, 34), 0xFFFFFFFF, Ui.dp(c, 2)));
        }

        LinearLayout heroMid = Ui.column(c);
        LinearLayout.LayoutParams hmlp = new LinearLayout.LayoutParams(0, -2, 1f);
        hmlp.leftMargin = Ui.dp(c, 14);
        heroTop.addView(heroMid, hmlp);

        nameLabel = Ui.text(c, App.myName(), 21, 0xFFFFFFFF, true);
        nameLabel.setMaxLines(1);
        nameLabel.setEllipsize(android.text.TextUtils.TruncateAt.END);
        heroMid.addView(nameLabel);

        signLabel = Ui.text(c, "这个人很安静", 11.5f, 0xCCFFFFFF, false);
        signLabel.setMaxLines(1);
        signLabel.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        slp.topMargin = Ui.dp(c, 4);
        heroMid.addView(signLabel, slp);

        TextView arrow = MIcon.make(c, "next", 20, 0x99FFFFFF);
        heroTop.addView(arrow, Ui.lp(Ui.dp(c, 24), Ui.dp(c, 24)));

        LinearLayout chips = Ui.row(c);
        chips.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams chlp = new LinearLayout.LayoutParams(-1, -2);
        chlp.topMargin = Ui.dp(c, 14);
        hero.addView(chips, chlp);

        uidLabel = Ui.text(c, "UID " + App.myId(), 10.5f, 0xFFFFFFFF, true);
        uidLabel.setBackground(Ui.shape(0x33FFFFFF, Ui.dp(c, 999)));
        uidLabel.setPadding(Ui.dp(c, 10), Ui.dp(c, 3), Ui.dp(c, 10), Ui.dp(c, 3));
        chips.addView(uidLabel);

        heroTag = Ui.text(c, "站长", 10.5f, 0xFFFFFFFF, true);
        heroTag.setBackground(Ui.shape(0xFFE0A32E, Ui.dp(c, 999)));
        heroTag.setPadding(Ui.dp(c, 10), Ui.dp(c, 3), Ui.dp(c, 10), Ui.dp(c, 3));
        LinearLayout.LayoutParams htlp = new LinearLayout.LayoutParams(-2, -2);
        htlp.leftMargin = Ui.dp(c, 6);
        chips.addView(heroTag, htlp);
        heroTag.setVisibility(App.myId() == 1 ? VISIBLE : GONE);

        /* ── 数据三宫格 ── */
        LinearLayout statsCard = Ui.column(c);
        statsCard.setBackground(Ui.shape(Ui.SOFT, Ui.dp(c, 20)));
        statsCard.setPadding(Ui.dp(c, 6), Ui.dp(c, 14), Ui.dp(c, 6), Ui.dp(c, 14));
        LinearLayout.LayoutParams sclp = new LinearLayout.LayoutParams(-1, -2);
        sclp.topMargin = Ui.dp(c, 12);
        body.addView(statsCard, sclp);

        LinearLayout statsRow = Ui.row(c);
        statsRow.setGravity(Gravity.CENTER_VERTICAL);
        statsCard.addView(statsRow);

        statCoins = Ui.text(c, "——", 18, Ui.INK, true);
        statsRow.addView(statCell("积分", statCoins), Ui.lp(0, -2, 1f));
        statsRow.addView(vline(c), Ui.lp(Ui.dp(c, 1), Ui.dp(c, 26)));
        statStreak = Ui.text(c, "0", 18, Ui.INK, true);
        statsRow.addView(statCell("连续签到", statStreak), Ui.lp(0, -2, 1f));
        statsRow.addView(vline(c), Ui.lp(Ui.dp(c, 1), Ui.dp(c, 26)));
        statTotal = Ui.text(c, "0", 18, Ui.INK, true);
        statsRow.addView(statCell("累计签到", statTotal), Ui.lp(0, -2, 1f));
        statsCard.setOnClickListener(v -> start(CheckinActivity.class));

        /* ── 菜单 ── */
        menuBox = Ui.column(c);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(-1, -2);
        mlp.topMargin = Ui.dp(c, 14);
        body.addView(menuBox, mlp);

        menuBox.addView(cardGroup("账号",
                row("account", "我的资料", "昵称、头像、签名", ProfileEditActivity.class),
                row("person", "好友", "好友与新的好友请求", FriendsActivity.class)));

        menuBox.addView(cardGroup("互动",
                row("bell", "消息", "点赞与评论提醒", NotifActivity.class),
                row("check", "每日签到", "签到与排行榜", CheckinActivity.class),
                row("megaphone", "公告", "查看系统公告", AnnouncementActivity.class),
                row("block", "黑名单", "屏蔽与解除", BlockListActivity.class)));

        menuBox.addView(cardGroup("外观与数据",
                row("font", "更换字体", "选择并应用字体", FontSettingsActivity.class),
                row("storage", "相册与存储空间", "查看占用、清理缓存", StorageActivity.class)));

        menuBox.addView(cardGroup("安全与关于",
                row("lock", "修改密码", "账号安全", ChangePasswordActivity.class)));
        menuBox.addView(emailRow(c));
        menuBox.addView(cardGroup("更多",
                row("search", "搜索", "找人、找帖子", SearchActivity.class),
                row("info", "关于", "版本信息与官方群", AboutActivity.class)));

        TextView logout = Ui.text(c, "退出登录", 15, Ui.DANGER, true);
        logout.setGravity(Gravity.CENTER);
        logout.setBackground(Ui.ripple(Ui.WHITE, Ui.dp(c, 18)));
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(-1, Ui.dp(c, 46));
        llp.topMargin = Ui.dp(c, 8);
        menuBox.addView(logout, llp);
        logout.setOnClickListener(v -> {
            if (c instanceof MainActivity) ((MainActivity) c).logout();
        });

        loadProfile();
        loadStats();
        loadCheckin();
    }

    private GradientDrawable grad(int from, int to, int radius) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{from, to});
        d.setCornerRadius(radius);
        return d;
    }

    private LinearLayout statCell(String title, TextView value) {
        LinearLayout c = Ui.column(getContext());
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        value.setGravity(Gravity.CENTER);
        c.addView(value);
        TextView t = Ui.text(getContext(), title, 10.5f, Ui.MUTED, false);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, Ui.dp(getContext(), 3), 0, 0);
        c.addView(t);
        return c;
    }

    private View vline(Context c) {
        View v = new View(c);
        v.setBackgroundColor(Ui.LINE);
        return v;
    }

    private void start(Class<?> cls) {
        getContext().startActivity(new Intent(getContext(), cls));
    }

    private TextView section(String s) {
        TextView t = Ui.text(getContext(), s, 12, Ui.MUTED, false);
        t.setPadding(Ui.dp(getContext(), 6), Ui.dp(getContext(), 14), 0, Ui.dp(getContext(), 6));
        return t;
    }

    /** 绑定邮箱：老用户补绑，之后能收验证码找回账号 */
    private View emailRow(Context c) {
        LinearLayout r = Ui.row(c);
        r.setBackgroundColor(Color.TRANSPARENT);
        r.setPadding(Ui.dp(c, 14), Ui.dp(c, 12), Ui.dp(c, 14), Ui.dp(c, 12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        r.setLayoutParams(lp);
        LinearLayout iconBox = Ui.row(c);
        iconBox.setGravity(Gravity.CENTER);
        iconBox.setBackground(Ui.shape(0xFFFFFFFF, Ui.dp(c, 10)));
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(Ui.dp(c, 30), Ui.dp(c, 30));
        LinearLayout.LayoutParams ilp2 = new LinearLayout.LayoutParams(Ui.dp(c, 30), Ui.dp(c, 30));
        ilp2.rightMargin = Ui.dp(c, 12);
        r.addView(iconBox, ilp2);
        iconBox.addView(MIcon.make(c, "info.circle", 18, Ui.GREEN_DARK), ilp);
        LinearLayout mid = Ui.column(c);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, -2, 1f);
        mid.addView(Ui.text(c, "绑定邮箱", 14, Ui.INK, true));
        final TextView sub = Ui.text(c, "未绑定 · 用于找回账号", 11.5f, Ui.MUTED, false);
        mid.addView(sub);
        r.addView(mid, mlp);
        r.setOnClickListener(v -> c.startActivity(new android.content.Intent(c, BindEmailActivity.class)));
        Api.get("/email_my", (json, error) -> {
            if (json == null) return;
            String mail = json.optString("email", "");
            sub.setText(mail.isEmpty() ? "未绑定 · 用于找回账号" : "已绑定 " + mail);
        });
        return r;
    }

    /** 分组卡片：标题在外面，行在卡片里，行与行之间一条细线 */
    private LinearLayout cardGroup(String title, View... rows) {
        Context c = getContext();
        LinearLayout wrap = Ui.column(c);
        wrap.addView(section(title));
        LinearLayout card = Ui.column(c);
        card.setBackground(Ui.shape(Ui.WHITE, Ui.dp(c, 20)));
        card.setClipToOutline(true);
        for (int i = 0; i < rows.length; i++) {
            card.addView(rows[i]);
            if (i < rows.length - 1) {
                View line = new View(c);
                line.setBackgroundColor(Ui.LINE);
                LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(-1, 1);
                llp.leftMargin = Ui.dp(c, 56);
                card.addView(line, llp);
            }
        }
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-1, -2);
        clp.bottomMargin = Ui.dp(c, 6);
        wrap.addView(card, clp);
        return wrap;
    }

    private View row(String icon, String title, String sub, Class<?> cls) {
        Context c = getContext();
        LinearLayout r = Ui.row(c);
        r.setBackgroundColor(Color.TRANSPARENT);
        r.setPadding(Ui.dp(c, 14), Ui.dp(c, 12), Ui.dp(c, 14), Ui.dp(c, 12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        r.setLayoutParams(lp);

        LinearLayout iconBox = Ui.row(c);
        iconBox.setGravity(Gravity.CENTER);
        iconBox.setBackground(Ui.shape(0xFFFFFFFF, Ui.dp(c, 10)));
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(Ui.dp(c, 30), Ui.dp(c, 30));
        ilp.rightMargin = Ui.dp(c, 12);
        r.addView(iconBox, ilp);
        iconBox.addView(MIcon.make(c, icon, 18, Ui.GREEN_DARK),
                new LinearLayout.LayoutParams(Ui.dp(c, 18), Ui.dp(c, 18)));

        LinearLayout col = Ui.column(c);
        r.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));
        col.addView(Ui.text(c, title, 15, Ui.INK, true));
        if (sub != null && !sub.isEmpty()) col.addView(Ui.text(c, sub, 11, Ui.MUTED, false));
        r.addView(MIcon.make(c, "next", 20, Ui.MUTED));
        r.setOnClickListener(v -> start(cls));
        return r;
    }

    private void loadProfile() {
        if (App.myId() <= 0) return;
        Api.get("/profile?id=" + App.myId(), (json, error) -> {
            if (json == null) return;
            JSONObject user = Api.obj(json, "user");
            if (user == null) return;
            nameLabel.setText(user.optString("name", App.myName()));
            String sign = user.optString("signature", "");
            signLabel.setText(sign.isEmpty() ? "这个人很安静" : sign);
            String uid = user.optString("id", "");
            if (!uid.isEmpty()) uidLabel.setText("UID " + uid);
            ImageLoader.load(user.optString("avatar", ""), avatar);
        });
    }

    private void loadStats() {
        if (App.myId() <= 0) return;
        Api.get("/coin_my", (json, error) -> {
            if (json == null) return;
            boolean inf = json.optBoolean("infinite", false) || App.myId() == 1;
            App.setCoins(json.optInt("coins", 0), inf);
            int coins = json.optInt("coins", 0);
            statCoins.setText(inf ? "∞" : String.valueOf(coins));
        });
    }

    private void loadCheckin() {
        Api.get("/checkin_my", (json, error) -> {
            if (json == null) return;
            JSONObject c = Api.obj(json, "checkin");
            if (c == null) return;
            checkedIn = c.optBoolean("today", false);
            checkinBtn.setText(checkedIn ? "已签到" : "签到");
            checkinBtn.setTextColor(checkedIn ? Ui.MUTED : Ui.GREEN_DARK);
            statStreak.setText(String.valueOf(c.optInt("streak", 0)));
            statTotal.setText(String.valueOf(c.optInt("total", 0)));
        });
    }

    private void doCheckin() {
        if (checkedIn) { ToastCompat.show(getContext(), "今天已经签过了"); return; }
        Api.post("/checkin", new JSONObject(), (json, error) -> {
            if (error != null || !Api.ok(json)) { ToastCompat.show(getContext(), "签到失败"); return; }
            boolean already = "already".equals(json.optString("checkin", ""));
            if (!already) Kawaii.sound(getContext(), "kw_success");
            ToastCompat.show(getContext(), already ? "今天已经签过了" : "签到成功");
            loadCheckin();
        });
    }
}
