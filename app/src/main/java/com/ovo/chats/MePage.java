package com.ovo.chats;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/** 我的页：与 iOS MeViewController 对齐 */
public class MePage extends FrameLayout {

    private LinearLayout menuBox;
    private TextView nameLabel, signLabel, uidLabel, videoStat, vaccStat, checkinBtn;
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
        col.addView(head);
        head.addView(Ui.title(c, "我的", 26), new LinearLayout.LayoutParams(0, -2, 1f));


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
        coinRow.addView(coinBar, new LinearLayout.LayoutParams(-1, Ui.dp(c, 34)));

        ScrollView scroll = new ScrollView(c);
        scroll.setClipToPadding(false);
        col.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
        LinearLayout body = Ui.column(c);
        body.setPadding(Ui.dp(c, 16), Ui.dp(c, 4), Ui.dp(c, 16), Ui.dp(c, 110));
        scroll.addView(body);

        LinearLayout card = Ui.row(c);
        card.setBackground(Ui.shape(Ui.SOFT, Ui.dp(c, 22)));
        card.setPadding(Ui.dp(c, 16), Ui.dp(c, 18), Ui.dp(c, 16), Ui.dp(c, 18));
        body.addView(card);
        card.setOnClickListener(v -> start(ProfileEditActivity.class));

        avatar = new CircleImageView(c);
        avatar.setBackground(Ui.shape(0xFFE7DEFF, Ui.dp(c, 32)));
        card.addView(avatar, new LinearLayout.LayoutParams(Ui.dp(c, 64), Ui.dp(c, 64)));

        LinearLayout who = Ui.column(c);
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(0, -2, 1f);
        wlp.leftMargin = Ui.dp(c, 14);
        card.addView(who, wlp);
        nameLabel = Ui.text(c, App.myName(), 20, Ui.INK, true);
        who.addView(nameLabel);
        uidLabel = Ui.text(c, "UID " + App.myId(), 12, Ui.MUTED, false);
        who.addView(uidLabel);
        signLabel = Ui.text(c, "这个人很安静", 12, Ui.MUTED, false);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        slp.topMargin = Ui.dp(c, 4);
        who.addView(signLabel, slp);

        LinearLayout statCard = Ui.column(c);
        statCard.setBackground(Ui.shape(Ui.SOFT, Ui.dp(c, 16)));
        statCard.setPadding(Ui.dp(c, 14), Ui.dp(c, 13), Ui.dp(c, 14), Ui.dp(c, 13));
        LinearLayout.LayoutParams sclp = new LinearLayout.LayoutParams(-1, -2);
        sclp.topMargin = Ui.dp(c, 10);
        body.addView(statCard, sclp);

        videoStat = Ui.text(c, "我的视频 · 加载中", 14, Ui.INK, true);
        statCard.addView(videoStat);
        vaccStat = Ui.text(c, "视频号 · 加载中", 12, Ui.MUTED, false);
        LinearLayout.LayoutParams vclp = new LinearLayout.LayoutParams(-1, -2);
        vclp.topMargin = Ui.dp(c, 3);
        statCard.addView(vaccStat, vclp);
        statCard.setOnClickListener(v -> start(VaccHomeActivity.class));

        menuBox = Ui.column(c);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(-1, -2);
        mlp.topMargin = Ui.dp(c, 10);
        body.addView(menuBox, mlp);

        menuBox.addView(section("账号"));
        menuBox.addView(row("account", "我的资料", "昵称、头像、签名", ProfileEditActivity.class));
        menuBox.addView(row("play", "我的视频号", "主页、作品、关注", VaccHomeActivity.class));
        menuBox.addView(row("share", "发布动态 / 视频", "发一条动态或视频", PostActivity.class));
        menuBox.addView(row("person", "好友", "好友与新的好友请求", FriendsActivity.class));

        menuBox.addView(section("互动"));
        menuBox.addView(row("bell", "消息", "点赞与评论提醒", NotifActivity.class));
        menuBox.addView(row("check", "每日签到", "签到与排行榜", CheckinActivity.class));
        menuBox.addView(row("megaphone", "公告", "查看系统公告", AnnouncementActivity.class));
        menuBox.addView(row("block", "黑名单", "屏蔽与解除", BlockListActivity.class));
        menuBox.addView(row("heart", "收藏的视频", "我收藏的作品", VaccFavActivity.class));

        menuBox.addView(section("外观与数据"));
        menuBox.addView(row("bottom", "界面美化", "底栏样式、主题、强调色", AppearanceActivity.class));
        menuBox.addView(row("font", "更换字体", "选择并应用字体", FontSettingsActivity.class));
        menuBox.addView(row("storage", "相册与存储空间", "查看占用、清理缓存", StorageActivity.class));
        menuBox.addView(row("wifi", "网络诊断", "服务器连通性与网速", SpeedTestActivity.class));

        menuBox.addView(section("安全与关于"));
        menuBox.addView(row("lock", "修改密码", "账号安全", ChangePasswordActivity.class));
        menuBox.addView(emailRow(c));
        menuBox.addView(row("search", "搜索", "找人、找帖子", SearchActivity.class));
        menuBox.addView(row("info", "关于", "版本信息与官方群", AboutActivity.class));
        menuBox.addView(row("heart", "贡献者", "项目贡献名单", ContributorsActivity.class));
        menuBox.addView(row("shield", "管理员", "封禁、下架、备份", AdminActivity.class));

        TextView logout = Ui.text(c, "退出登录", 15, Ui.DANGER, true);
        logout.setGravity(Gravity.CENTER);
        logout.setBackground(Ui.ripple(Ui.SOFT, Ui.dp(c, 16)));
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
        r.setBackground(Ui.shape(Ui.SOFT, Ui.dp(c, 16)));
        r.setPadding(Ui.dp(c, 14), Ui.dp(c, 12), Ui.dp(c, 14), Ui.dp(c, 12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(c, 8);
        r.setLayoutParams(lp);
        LinearLayout iconBox = Ui.row(c);
        iconBox.setGravity(Gravity.CENTER);
        iconBox.setBackground(Ui.shape(0xFFFFFFFF, Ui.dp(c, 10)));
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(Ui.dp(c, 30), Ui.dp(c, 30));
        LinearLayout.LayoutParams mlp0 = new LinearLayout.LayoutParams(Ui.dp(c, 11), Ui.dp(c, 4));
        iconBox.addView(MIcon.make(c, "info.circle", 18, Ui.GREEN_DARK), ilp);
        r.addView(iconBox);
        LinearLayout mid = Ui.column(c);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, -2, 1f);
        mlp.leftMargin = Ui.dp(c, 11);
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

    private View row(String icon, String title, String sub, Class<?> cls) {
        Context c = getContext();
        LinearLayout r = Ui.row(c);
        r.setBackground(Ui.shape(Ui.SOFT, Ui.dp(c, 16)));
        r.setPadding(Ui.dp(c, 14), Ui.dp(c, 12), Ui.dp(c, 14), Ui.dp(c, 12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(c, 8);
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
            ImageLoader.load(user.optString("avatar", ""), avatar);
        });
    }

    private void loadStats() {
        if (App.myId() <= 0) return;
        Api.get("/coin_my", (json, error) -> {
            if (json == null) return;
            App.setCoins(json.optInt("coins", 0), json.optBoolean("infinite", false) || App.myId() == 1);
        });
        Api.get("/videos_of?id=" + App.myId(), (json, error) -> {
            if (json == null) return;
            JSONArray arr = Api.arr(json, "moments");
            videoStat.setText("我的视频 · " + arr.length() + " 条");
        });
        Api.get("/vacc", (json, error) -> {
            if (json == null) return;
            JSONObject acc = Api.obj(json, "account");
            if (acc == null) { vaccStat.setText("视频号：未开通"); return; }
            String n = acc.optString("name", "");
            vaccStat.setText("视频号 · " + (n.isEmpty() ? "未命名" : n));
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
        });
    }

    private void doCheckin() {
        if (checkedIn) { ToastCompat.show(getContext(), "今天已经签过了"); return; }
        Api.post("/checkin", new JSONObject(), (json, error) -> {
            if (error != null || !Api.ok(json)) { ToastCompat.show(getContext(), "签到失败"); return; }
            boolean already = "already".equals(json.optString("checkin", ""));
            ToastCompat.show(getContext(), already ? "今天已经签过了" : "签到成功");
            loadCheckin();
        });
    }
}
