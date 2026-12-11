package com.ovo.chats;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** 连不上服务器：一个 X、一句提示、重试 / 退出 */
public final class NetFailDialog {
    private NetFailDialog() {}

    public static void show(final Context ctx, final Runnable onRetry, final Runnable onExit) {
        if (ctx == null) return;
        final Dialog d = new Dialog(ctx);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        d.setCanceledOnTouchOutside(false);
        d.setCancelable(false);

        LinearLayout card = Ui.column(ctx);
        card.setBackground(Ui.shape(Ui.CREAM, Ui.dp(ctx, 24)));
        card.setPadding(Ui.dp(ctx, 24), Ui.dp(ctx, 26), Ui.dp(ctx, 24), Ui.dp(ctx, 18));
        card.setGravity(Gravity.CENTER_HORIZONTAL);

        FrameLayout ring = new FrameLayout(ctx);
        ring.setBackground(Ui.shape(Ui.SOFT, Ui.dp(ctx, 30)));
        TextView x = MIcon.make(ctx, "xmark", 26, Ui.MUTED);
        x.setGravity(Gravity.CENTER);
        ring.addView(x, new FrameLayout.LayoutParams(-1, -1));
        card.addView(ring, new LinearLayout.LayoutParams(Ui.dp(ctx, 60), Ui.dp(ctx, 60)));

        TextView msg = Ui.text(ctx, "连不上服务器，请确认网络", 15, Ui.INK, true);
        msg.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(-1, -2);
        mlp.topMargin = Ui.dp(ctx, 16);
        card.addView(msg, mlp);

        TextView desc = Ui.text(ctx, "已经自动试了 3 次，都没能连上", 12, Ui.MUTED, false);
        desc.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(-1, -2);
        dlp.topMargin = Ui.dp(ctx, 6);
        card.addView(desc, dlp);

        LinearLayout row = Ui.row(ctx);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
        rlp.topMargin = Ui.dp(ctx, 22);
        card.addView(row, rlp);

        TextView retry = Ui.pill(ctx, "重试", Ui.GREEN, Color.WHITE);
        retry.setGravity(Gravity.CENTER);
        row.addView(retry, new LinearLayout.LayoutParams(0, Ui.dp(ctx, 44), 1f));

        TextView exit = Ui.pill(ctx, "退出", 0xFFEDE7F6, Ui.INK);
        exit.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(0, Ui.dp(ctx, 44), 1f);
        elp.leftMargin = Ui.dp(ctx, 10);
        row.addView(exit, elp);

        retry.setOnClickListener(v -> { d.dismiss(); if (onRetry != null) onRetry.run(); });
        exit.setOnClickListener(v -> { d.dismiss(); if (onExit != null) onExit.run(); });

        d.setContentView(card);
        Window win = d.getWindow();
        if (win != null) {
            win.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            win.setLayout((int) (Ui.dp(ctx, 300)), ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        try { d.show(); } catch (Exception ignored) {}
    }
}
