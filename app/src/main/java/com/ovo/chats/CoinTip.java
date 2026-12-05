package com.ovo.chats;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.JSONObject;

/** 投币：1~10 枚，硬币来自每日签到 */
public class CoinTip {
    public interface Done { void run(int total, int left); }

    public static void show(final Context context, final JSONObject moment, final Done done) {
        final String mid = moment == null ? "" : moment.optString("id", "");
        if (mid.isEmpty()) { ToastCompat.show(context, "这条视频信息缺失"); return; }
        Api.get("/coin_my", (json, error) -> {
            final int balance = json == null ? 0 : json.optInt("coins", 0);
            final boolean infinite = (json != null && json.optBoolean("infinite", false)) || App.myId() == 1;
            build(context, moment, mid, balance, infinite, done);
        });
    }

    private static void build(final Context context, final JSONObject moment, final String mid,
                              final int balance, final boolean infinite, final Done done) {
        final Dialog dialog = new Dialog(context);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        final FrameLayout root = new FrameLayout(context);
        root.setBackgroundColor(0x66000000);
        root.setOnClickListener(v -> dialog.dismiss());

        final LinearLayout card = Ui.column(context);
        card.setBackground(Ui.shape(Ui.WHITE, Ui.dp(context, 24)));
        card.setPadding(Ui.dp(context, 20), Ui.dp(context, 18), Ui.dp(context, 20), Ui.dp(context, 16));
        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        clp.leftMargin = Ui.dp(context, 26); clp.rightMargin = Ui.dp(context, 26);
        root.addView(card, clp);

        LinearLayout head = Ui.row(context);
        TextView coinIcon = MIcon.make(context, "paid", 22, 0xFFE0A32E);
        head.addView(coinIcon);
        TextView title = Ui.title(context, "投币支持", 16);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        tlp.leftMargin = Ui.dp(context, 6);
        head.addView(title, tlp);
        TextView bal = Ui.text(context, infinite ? "硬币 ∞" : ("硬币 " + balance), 12, Ui.MUTED, false);
        head.addView(bal);
        card.addView(head);

        TextView hint = Ui.text(context, balance <= 0 ? "还没有硬币，每天签到可以领 1 枚" : "每个视频最多投 10 枚，签到每天 +1",
                11.5f, Ui.MUTED, false);
        hint.setPadding(0, Ui.dp(context, 6), 0, Ui.dp(context, 12));
        card.addView(hint);

        final int[] picked = {balance > 0 ? 1 : 0};
        GridLayout grid = new GridLayout(context);
        grid.setColumnCount(5);
        final TextView[] tiles = new TextView[10];
        for (int i = 1; i <= 10; i++) {
            final int n = i;
            final TextView tile = Ui.text(context, String.valueOf(n), 14, Ui.INK, true);
            tile.setGravity(Gravity.CENTER);
            tile.setBackground(Ui.shape(Ui.SOFT, Ui.dp(context, 12)));
            tile.setOnClickListener(v -> {
                if (n > balance) { ToastCompat.show(context, "硬币不够，明天签到再来"); return; }
                picked[0] = n;
                for (int k = 0; k < 10; k++) {
                    TextView t = tiles[k];
                    if (t == null) continue;
                    boolean on = (k + 1) == n;
                    t.setBackground(Ui.shape(on ? Ui.GREEN : Ui.SOFT, Ui.dp(context, 12)));
                    t.setTextColor(on ? Color.WHITE : Ui.INK);
                }
                if (tiles[0] != null && picked[0] > 0) { /* 状态已在上面统一刷 */ }
            });
            tiles[i - 1] = tile;
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = Ui.dp(context, 54); lp.height = Ui.dp(context, 44);
            lp.setMargins(Ui.dp(context, 3), Ui.dp(context, 3), Ui.dp(context, 3), Ui.dp(context, 3));
            grid.addView(tile, lp);
        }
        card.addView(grid);

        final TextView submit = Ui.text(context, "投 1 枚", 14, Color.WHITE, true);
        submit.setGravity(Gravity.CENTER);
        submit.setBackground(Ui.ripple(Ui.GREEN, Ui.dp(context, 16)));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(context, 46));
        slp.topMargin = Ui.dp(context, 16);
        card.addView(submit, slp);
        if (balance <= 0) { submit.setAlpha(0.45f); submit.setEnabled(false); }
        if (tiles[0] != null && balance > 0) {
            tiles[0].setBackground(Ui.shape(Ui.GREEN, Ui.dp(context, 12)));
            tiles[0].setTextColor(Color.WHITE);
        }
        submit.setOnClickListener(v -> {
            int n = picked[0];
            if (n <= 0) return;
            submit.setEnabled(false);
            submit.setText("投币中…");
            JSONObject body = new JSONObject();
            try { body.put("moment_id", mid); body.put("count", n); } catch (Exception ignored) {}
            Api.post("/coin_tip", body, (json, error) -> {
                if (error != null) { ToastCompat.show(context, error); submit.setEnabled(true); submit.setText("投 " + n + " 枚"); return; }
                if (!Api.ok(json)) {
                    ToastCompat.show(context, Api.error(json, "投币失败"));
                    submit.setEnabled(true); submit.setText("投 " + n + " 枚");
                    return;
                }
                int given = json.optInt("given", n);
                int total = json.optInt("total", 0);
                int left = json.optInt("coins", 0);
                try { moment.put("coins", total); } catch (Exception ignored) {}
                ToastCompat.show(context, "已投 " + given + " 枚硬币");
                if (done != null) done.run(total, left);
                dialog.dismiss();
            });
        });

        dialog.setContentView(root);
        Window w = dialog.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        dialog.show();
    }
}