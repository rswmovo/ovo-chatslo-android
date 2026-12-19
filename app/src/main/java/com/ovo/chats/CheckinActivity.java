package com.ovo.chats;

import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONObject;

/** 每日签到：渐变签到卡 + 金银铜领奖台 + 头像排行 */
public class CheckinActivity extends PageBase {
    private LinearLayout listBox;
    private TextView streak, total, best, coinBalance;
    private TextView checkBtn;

    private static final int GOLD = 0xFFE9B949;
    private static final int GOLD_DEEP = 0xFFC9922A;
    private static final int SILVER = 0xFFB7C0CE;
    private static final int SILVER_DEEP = 0xFF8E99A9;
    private static final int BRONZE = 0xFFC68A5B;
    private static final int BRONZE_DEEP = 0xFFA26B3F;

    @Override protected void onBuild() {
        setTitle2("每日签到");

        /* ── 签到卡 ── */
        LinearLayout hero = Ui.column(this);
        hero.setBackground(Ui.shape(Ui.WHITE, Ui.dp(this, 22)));
        hero.setPadding(Ui.dp(this, 18), Ui.dp(this, 18), Ui.dp(this, 18), Ui.dp(this, 16));
        body.addView(hero, Ui.lp(-1, -2));

        LinearLayout heroHead = Ui.row(this);
        heroHead.setGravity(Gravity.CENTER_VERTICAL);
        heroHead.addView(MIcon.make(this, "calendar", 18, Ui.GREEN), Ui.lp(Ui.dp(this, 22), Ui.dp(this, 22)));
        TextView calLabel = Ui.text(this, "签到日历", 12, Ui.MUTED, false);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        clp.leftMargin = Ui.dp(this, 6);
        heroHead.addView(calLabel, clp);
        coinBalance = Ui.text(this, "硬币 0", 12, Ui.MUTED, true);
        coinBalance.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 999)));
        coinBalance.setPadding(Ui.dp(this, 10), Ui.dp(this, 3), Ui.dp(this, 10), Ui.dp(this, 3));
        heroHead.addView(coinBalance);
        hero.addView(heroHead);

        LinearLayout streakRow = Ui.row(this);
        streakRow.setGravity(Gravity.BOTTOM);
        LinearLayout.LayoutParams srlp = new LinearLayout.LayoutParams(-1, -2);
        srlp.topMargin = Ui.dp(this, 12);
        hero.addView(streakRow, srlp);
        streak = Ui.text(this, "0", 40, Ui.INK, true);
        streakRow.addView(streak);
        TextView unit = Ui.text(this, "天连续签到", 12, Ui.MUTED, false);
        LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(-2, -2);
        ulp.leftMargin = Ui.dp(this, 6);
        ulp.bottomMargin = Ui.dp(this, 7);
        streakRow.addView(unit, ulp);

        LinearLayout stats = Ui.row(this);
        LinearLayout.LayoutParams stlp = new LinearLayout.LayoutParams(-1, -2);
        stlp.topMargin = Ui.dp(this, 12);
        hero.addView(stats, stlp);
        total = Ui.text(this, "0", 17, Ui.INK, true);
        best = Ui.text(this, "0", 17, Ui.INK, true);
        stats.addView(statCol("累计签到", total), Ui.lp(0, -2, 1f));
        stats.addView(statCol("最长连续", best), Ui.lp(0, -2, 1f));

        checkBtn = Ui.text(this, "立即签到 · 硬币 +1", 15, 0xFFFFFFFF, true);
        checkBtn.setGravity(Gravity.CENTER);
        checkBtn.setBackground(Ui.ripple(Ui.GREEN, Ui.dp(this, 16)));
        LinearLayout.LayoutParams blp = Ui.lp(-1, Ui.dp(this, 46));
        blp.topMargin = Ui.dp(this, 14);
        body.addView(checkBtn, blp);
        checkBtn.setOnClickListener(v -> doCheckin());

        /* ── 排行榜 ── */
        LinearLayout rankTitleRow = Ui.row(this);
        rankTitleRow.setGravity(Gravity.CENTER_VERTICAL);
        rankTitleRow.setPadding(Ui.dp(this, 6), Ui.dp(this, 20), Ui.dp(this, 6), Ui.dp(this, 8));
        body.addView(rankTitleRow);
        rankTitleRow.addView(Ui.title(this, "签到排行榜", 17), Ui.lp(0, -2, 1f));
        rankTitleRow.addView(Ui.text(this, "按连续天数", 11, Ui.MUTED, false));

        listBox = Ui.column(this);
        body.addView(listBox);
        load();
    }

    private GradientDrawable grad(int from, int to, int radius) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{from, to});
        d.setCornerRadius(radius);
        return d;
    }

    private View statCol(String name, TextView value) {
        LinearLayout c = Ui.column(this);
        c.addView(value);
        TextView t = Ui.text(this, name, 11, Ui.MUTED, false);
        t.setPadding(0, Ui.dp(this, 2), 0, 0);
        c.addView(t);
        return c;
    }

    private void load() {
        Api.get("/checkin_my", (json, error) -> {
            if (json == null) return;
            JSONObject c = Api.obj(json, "checkin");
            if (c == null) return;
            streak.setText(String.valueOf(c.optInt("streak", 0)));
            total.setText(String.valueOf(c.optInt("total", 0)));
            best.setText(String.valueOf(c.optInt("best", 0)));
            int coins = c.has("coins") ? c.optInt("coins", 0) : json.optInt("coins", 0);
            boolean inf = json.optBoolean("infinite", false) || App.myId() == 1;
            coinBalance.setText(inf ? "硬币 ∞" : ("硬币 " + coins));
            checkBtn.setText(c.optBoolean("today", false) ? "今天已签到 · 硬币 +1 已到账" : "立即签到 · 硬币 +1");
            boolean done = c.optBoolean("today", false);
            checkBtn.setTextColor(0xFFFFFFFF);
            checkBtn.setBackground(Ui.ripple(done ? 0x80 + (Ui.GREEN & 0xFFFFFF) : Ui.GREEN, Ui.dp(this, 16)));
            checkBtn.setAlpha(done ? 0.55f : 1f);
        });
        Api.get("/checkin_rank", (json, error) -> {
            if (json == null) return;
            renderRank(Api.arr(json, "rank"));
        });
    }

    private void renderRank(JSONArray arr) {
        listBox.removeAllViews();
        if (arr.length() == 0) {
            listBox.addView(hint("还没有人签到，第一名就是你"));
            return;
        }

        /* 领奖台：第二 / 第一 / 第三 */
        LinearLayout podium = Ui.row(this);
        podium.setGravity(Gravity.BOTTOM);
        podium.setBackground(Ui.shape(Ui.WHITE, Ui.dp(this, 22)));
        podium.setPadding(Ui.dp(this, 10), Ui.dp(this, 16), Ui.dp(this, 10), 0);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(-1, -2);
        plp.bottomMargin = Ui.dp(this, 12);
        listBox.addView(podium, plp);

        if (arr.length() > 1) podium.addView(podiumCol(arr.optJSONObject(1), 2, 56), Ui.lp(0, -2, 1f));
        podium.addView(podiumCol(arr.optJSONObject(0), 1, 70), Ui.lp(0, -2, 1f));
        if (arr.length() > 2) podium.addView(podiumCol(arr.optJSONObject(2), 3, 56), Ui.lp(0, -2, 1f));

        /* 第四名往后 */
        for (int i = 3; i < arr.length(); i++) {
            JSONObject u = arr.optJSONObject(i);
            if (u == null) continue;
            listBox.addView(rankRow(u, i + 1));
        }
    }

    /** 领奖台一列：头像 + 名字 + 天数 + 台阶 */
    private View podiumCol(JSONObject u, int place, int avDp) {
        LinearLayout col = Ui.column(this);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        if (u == null) return col;

        int ring = place == 1 ? GOLD : (place == 2 ? SILVER : BRONZE);
        int stepTop = place == 1 ? GOLD : (place == 2 ? SILVER : BRONZE);
        int stepBottom = place == 1 ? GOLD_DEEP : (place == 2 ? SILVER_DEEP : BRONZE_DEEP);

        FrameLayout wrap = new FrameLayout(this);
        int size = Ui.dp(this, avDp);
        col.addView(wrap, Ui.lp(size + Ui.dp(this, 8), size + Ui.dp(this, 8)));

        CircleImageView iv = new CircleImageView(this);
        Ui.circle(iv);
        iv.setBackground(Ui.stroke(Ui.WHITE, Ui.dp(this, avDp), ring, Ui.dp(this, 3)));
        FrameLayout.LayoutParams ivlp = new FrameLayout.LayoutParams(size, size);
        ivlp.gravity = Gravity.CENTER;
        wrap.addView(iv, ivlp);

        TextView initial = Ui.text(this, initialOf(u), (int) (avDp * 0.36f), Ui.MUTED, true);
        initial.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams ilp = new FrameLayout.LayoutParams(size, size);
        ilp.gravity = Gravity.CENTER;
        wrap.addView(initial, ilp);

        String avatarUrl = u.optString("avatar", "");
        if (!avatarUrl.isEmpty()) {
            ImageLoader.load(avatarUrl, iv, () -> initial.setVisibility(View.GONE));
        }

        TextView name = Ui.text(this, u.optString("name", "用户"), 12, Ui.INK, true);
        name.setGravity(Gravity.CENTER);
        name.setMaxLines(1);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(-1, -2);
        nlp.topMargin = Ui.dp(this, 8);
        nlp.leftMargin = Ui.dp(this, 6);
        nlp.rightMargin = Ui.dp(this, 6);
        col.addView(name, nlp);

        TextView days = Ui.text(this, "连续 " + u.optInt("streak", 0) + " 天", 10, Ui.MUTED, false);
        days.setGravity(Gravity.CENTER);
        col.addView(days);

        TextView step = Ui.text(this, String.valueOf(place), 15, place == 1 ? 0xFF6B4A00 : 0xFFFFFFFF, true);
        step.setGravity(Gravity.CENTER);
        step.setBackground(grad(stepTop, stepBottom, Ui.dp(this, 9)));
        int stepH = place == 1 ? 38 : 26;
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, Ui.dp(this, stepH));
        slp.topMargin = Ui.dp(this, 8);
        slp.leftMargin = Ui.dp(this, 6);
        slp.rightMargin = Ui.dp(this, 6);
        col.addView(step, slp);
        return col;
    }

    private View rankRow(JSONObject u, int place) {
        boolean me = u.optInt("id", 0) == App.myId() && App.myId() > 0;
        LinearLayout r = Ui.row(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));
        r.setBackground(Ui.shape(me ? 0x1A6D4CC8 : Ui.WHITE, Ui.dp(this, 16)));
        LinearLayout.LayoutParams lp = Ui.lp(-1, -2);
        lp.bottomMargin = Ui.dp(this, 6);
        r.setLayoutParams(lp);

        TextView num = Ui.text(this, String.valueOf(place), 13, Ui.MUTED, true);
        num.setGravity(Gravity.CENTER);
        r.addView(num, Ui.lp(Ui.dp(this, 26), -2));

        FrameLayout avWrap = new FrameLayout(this);
        r.addView(avWrap, Ui.lp(Ui.dp(this, 38), Ui.dp(this, 38)));
        CircleImageView iv = new CircleImageView(this);
        Ui.circle(iv);
        iv.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 19)));
        avWrap.addView(iv, new FrameLayout.LayoutParams(-1, -1));
        TextView initial = Ui.text(this, initialOf(u), 14, Ui.MUTED, true);
        initial.setGravity(Gravity.CENTER);
        avWrap.addView(initial, new FrameLayout.LayoutParams(-1, -1));
        String avatarUrl = u.optString("avatar", "");
        if (!avatarUrl.isEmpty()) {
            ImageLoader.load(avatarUrl, iv, () -> initial.setVisibility(View.GONE));
        }

        LinearLayout mid = Ui.column(this);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, -2, 1f);
        mlp.leftMargin = Ui.dp(this, 10);
        r.addView(mid, mlp);
        TextView name = Ui.text(this, u.optString("name", "用户"), 14, Ui.INK, true);
        name.setMaxLines(1);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        mid.addView(name);
        int totalTimes = u.optInt("total", 0);
        if (totalTimes > 0) {
            mid.addView(Ui.text(this, "累计 " + totalTimes + " 次", 10.5f, Ui.MUTED, false));
        }

        TextView days = Ui.text(this, u.optInt("streak", 0) + " 天", 13, Ui.GREEN_DARK, true);
        r.addView(days);
        return r;
    }

    private String initialOf(JSONObject u) {
        String n = u.optString("name", "?");
        return n.isEmpty() ? "?" : n.substring(0, 1);
    }

    private void doCheckin() {
        Api.post("/checkin", new JSONObject(), (json, error) -> {
            if (error != null || !Api.ok(json)) { ToastCompat.show(this, "签到失败"); return; }
            if ("already".equals(json.optString("checkin", ""))) ToastCompat.show(this, "今天已经签过了");
            else ToastCompat.show(this, "签到成功");
            load();
        });
    }
}
