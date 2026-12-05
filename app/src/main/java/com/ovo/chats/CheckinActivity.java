package com.ovo.chats;

import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONObject;

public class CheckinActivity extends PageBase {
    private LinearLayout listBox;
    private TextView streak, total, best, coinBalance;
    private TextView checkBtn;

    @Override protected void onBuild() {
        setTitle2("每日签到");
        LinearLayout hero = Ui.column(this);
        hero.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 20)));
        hero.setPadding(Ui.dp(this, 18), Ui.dp(this, 20), Ui.dp(this, 18), Ui.dp(this, 20));
        LinearLayout heroHead = Ui.row(this);
        heroHead.setGravity(Gravity.CENTER_VERTICAL);
        TextView cal = MIcon.make(this, "calendar", 20, Ui.GREEN_DARK);
        heroHead.addView(cal, Ui.lp(Ui.dp(this, 24), Ui.dp(this, 24)));
        TextView calLabel = Ui.text(this, "签到日历", 12, Ui.MUTED, false);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        clp.leftMargin = Ui.dp(this, 4);
        heroHead.addView(calLabel, clp);
        coinBalance = Ui.text(this, "硬币 0", 12, 0xFFB08020, true);
        heroHead.addView(coinBalance);
        hero.addView(heroHead);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.topMargin = Ui.dp(this, 10);
        streak = Ui.title(this, "0", 34);
        hero.addView(streak, hlp);
        hero.addView(Ui.text(this, "连续签到天数", 12, Ui.MUTED, false));
        LinearLayout stats = Ui.row(this);
        stats.setPadding(0, Ui.dp(this, 16), 0, 0);
        total = Ui.title(this, "0", 16);
        best = Ui.title(this, "0", 16);
        stats.addView(statCol("累计签到", total), Ui.lp(0, -2, 1f));
        stats.addView(statCol("最长连续", best), Ui.lp(0, -2, 1f));
        hero.addView(stats);
        body.addView(hero, Ui.lp(-1, -2));

        checkBtn = Ui.text(this, "立即签到", 15, 0xFFFFFFFF, true);
        checkBtn.setGravity(Gravity.CENTER);
        checkBtn.setBackground(Ui.ripple(Ui.GREEN, Ui.dp(this, 16)));
        LinearLayout.LayoutParams blp = Ui.lp(-1, Ui.dp(this, 46));
        blp.topMargin = Ui.dp(this, 14);
        body.addView(checkBtn, blp);
        checkBtn.setOnClickListener(v -> doCheckin());

        body.addView(section("签到排行榜 · 前三"));
        listBox = Ui.column(this);
        body.addView(listBox);
        load();
    }

    private View statCol(String name, TextView value) {
        LinearLayout c = Ui.column(this);
        c.addView(value);
        c.addView(Ui.text(this, name, 11, Ui.MUTED, false));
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
            checkBtn.setText(c.optBoolean("today", false) ? "今天已签到" : "立即签到");
            int coins = c.has("coins") ? c.optInt("coins", 0) : json.optInt("coins", 0);
            boolean inf = json.optBoolean("infinite", false) || App.myId() == 1;
            coinBalance.setText(inf ? "硬币 ∞" : ("硬币 " + coins));
            checkBtn.setText(c.optBoolean("today", false) ? "今天已签到 · 硬币 +1 已到账" : "立即签到 · 硬币 +1");
        });
        Api.get("/checkin_rank", (json, error) -> {
            if (json == null) return;
            JSONArray arr = Api.arr(json, "rank");
            listBox.removeAllViews();
            if (arr.length() == 0) { listBox.addView(hint("还没有人签到")); return; }
            for (int i = 0; i < arr.length(); i++) {
                JSONObject u = arr.optJSONObject(i);
                if (u == null) continue;
                LinearLayout r = Ui.row(this);
                r.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
                r.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 14)));
                LinearLayout.LayoutParams lp = Ui.lp(-1, -2);
                lp.bottomMargin = Ui.dp(this, 8);
                r.setLayoutParams(lp);
                r.addView(Ui.text(this, String.valueOf(i + 1), 14, Ui.GREEN_DARK, true), Ui.lp(Ui.dp(this, 26), -2));
                r.addView(Ui.text(this, u.optString("name", "用户"), 14, Ui.INK, true), Ui.lp(0, -2, 1f));
                r.addView(Ui.text(this, u.optInt("streak", 0) + " 天", 12, Ui.MUTED, false));
                listBox.addView(r);
            }
        });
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
