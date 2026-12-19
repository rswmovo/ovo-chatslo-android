package com.ovo.chats;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;

/** 应用内的更新弹窗，不走系统 AlertDialog */
public final class UpdateDialog {
    private UpdateDialog() {}

    public static void show(final Activity act, final String tag, final String url, final boolean canDownload) {
        show(act, tag, url, canDownload, "");
    }

    public static void show(final Activity act, final String tag, final String url, final boolean canDownload, final String notes) {
        final Dialog d = new Dialog(act);
        LinearLayout card = Ui.column(act);
        card.setBackground(Ui.shape(Ui.WHITE, act.getResources().getDisplayMetrics().density >= 3 ? 28 : 24));
        card.setPadding(Ui.dp(act, 22), Ui.dp(act, 20), Ui.dp(act, 22), Ui.dp(act, 14));

        TextView title = Ui.title(act, "发现新版本 " + tag, 18);
        card.addView(title);

        final TextView body = Ui.text(act, "当前版本 " + Config.VERSION + "，新版本已发布。", 13, Ui.MUTED, false);
        body.setLineSpacing(Ui.dp(act, 4), 1f);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-1, -2);
        blp.topMargin = Ui.dp(act, 10);
        card.addView(body, blp);

        if (notes != null && !notes.trim().isEmpty()) {
            ScrollView noteScroll = new ScrollView(act);
            TextView noteText = Ui.text(act, notes.trim(), 13, Ui.INK, false);
            noteText.setLineSpacing(Ui.dp(act, 4), 1f);
            int pad = Ui.dp(act, 12);
            noteText.setPadding(pad, pad, pad, pad);
            noteScroll.setBackground(Ui.shape(Ui.SOFT, Ui.dp(act, 14)));
            noteScroll.addView(noteText);
            LinearLayout.LayoutParams nlp2 = new LinearLayout.LayoutParams(-1, Ui.dp(act, 190));
            nlp2.topMargin = Ui.dp(act, 12);
            card.addView(noteScroll, nlp2);
        }

        final ProgressBar bar = new ProgressBar(act, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100);
        bar.setVisibility(View.GONE);
        LinearLayout.LayoutParams prlp = new LinearLayout.LayoutParams(-1, Ui.dp(act, 6));
        prlp.topMargin = Ui.dp(act, 14);
        card.addView(bar, prlp);

        final RainbowBar rainbow = new RainbowBar(act);
        rainbow.setVisibility(View.GONE);
        LinearLayout.LayoutParams rlp2 = new LinearLayout.LayoutParams(-1, Ui.dp(act, 10));
        rlp2.topMargin = Ui.dp(act, 14);
        card.addView(rainbow, rlp2);

        LinearLayout btns = Ui.row(act);
        btns.setGravity(Gravity.END);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(-1, -2);
        rowLp.topMargin = Ui.dp(act, 18);
        card.addView(btns, rowLp);

        TextView later = Ui.text(act, "稍后", 14, Ui.MUTED, true);
        later.setGravity(Gravity.CENTER);
        later.setBackground(Ui.ripple(Ui.SOFT, Ui.dp(act, 20)));
        btns.addView(later, Ui.lp(Ui.dp(act, 68), Ui.dp(act, 42)));
        later.setOnClickListener(v -> d.dismiss());

        /* 浏览器下载：交给浏览器下载，再走系统安装器 */
        TextView browser = Ui.text(act, "浏览器下载", 13, Ui.GREEN_DARK, true);
        browser.setGravity(Gravity.CENTER);
        browser.setBackground(Ui.stroke(0x00000000, Ui.dp(act, 20), Ui.LINE, Ui.dp(act, 1)));
        LinearLayout.LayoutParams brlp = Ui.lp(Ui.dp(act, 104), Ui.dp(act, 42));
        brlp.leftMargin = Ui.dp(act, 8);
        btns.addView(browser, brlp);
        browser.setOnClickListener(v -> {
            d.dismiss();
            try {
                act.startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)));
            } catch (Exception e) {
                ToastCompat.show(act, "没有可用的浏览器");
            }
        });

        final TextView go = Ui.text(act, canDownload ? "应用内下载" : "去下载", 13, Color.WHITE, true);
        go.setGravity(Gravity.CENTER);
        go.setBackground(Ui.ripple(Ui.GREEN, Ui.dp(act, 20)));
        LinearLayout.LayoutParams glp = Ui.lp(Ui.dp(act, 104), Ui.dp(act, 42));
        glp.leftMargin = Ui.dp(act, 8);
        btns.addView(go, glp);

        go.setOnClickListener(v -> {
            if (!canDownload) {
                d.dismiss();
                try {
                    act.startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW,
                            android.net.Uri.parse(url)));
                } catch (Exception ignored) {}
                return;
            }
            go.setEnabled(false);
            go.setText("下载中…");
            go.setAlpha(0.6f);
            final boolean turbo = NetSpeed.isCellular(act);
            if (turbo) {
                bar.setVisibility(View.GONE);
                rainbow.setVisibility(View.VISIBLE);
                rainbow.setProgress(0f);
                body.setText("超音速模式 · 移动数据加速中…");
            } else {
                bar.setVisibility(View.VISIBLE);
                body.setText("正在下载安装包…");
            }
            Update.download(act, url, (done, total) -> {
                if (total > 0) {
                    bar.setProgress((int) (done * 100 / total));
                    if (turbo) rainbow.setProgress(done / (float) total);
                }
            }, (apk, err) -> {
                if (err != null || apk == null) {
                    bar.setVisibility(View.GONE);
                    rainbow.setVisibility(View.GONE);
                    body.setText("下载失败：" + (err == null ? "未知错误" : err));
                    go.setEnabled(true);
                    go.setAlpha(1f);
                    go.setText("重试");
                    return;
                }
                d.dismiss();
                Update.install(act, apk);
            });
        });

        d.setContentView(card);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            w.setDimAmount(0.35f);
            w.setLayout((int) (act.getResources().getDisplayMetrics().widthPixels * 0.86f),
                    WindowManager.LayoutParams.WRAP_CONTENT);
            w.setGravity(Gravity.CENTER);
        }
        d.setCanceledOnTouchOutside(true);
        d.show();
    }
}