package com.ovo.chats;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

/** 检查更新：从 GitHub Release 拉最新版本，支持下载安装 */
public class CheckUpdateActivity extends Activity {
    private TextView status;
    private TextView check;
    private ProgressBar bar;
    private String latestTag = "";

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Window w = getWindow();
        w.setStatusBarColor(Color.TRANSPARENT);
        w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);

        LinearLayout col = Ui.column(this);
        col.setBackgroundColor(Ui.CREAM);
        setContentView(col);

        LinearLayout head = Ui.row(this);
        head.setPadding(Ui.dp(this, 16), Ui.dp(this, 40), Ui.dp(this, 16), Ui.dp(this, 8));
        col.addView(head);
        TextView back = Ui.text(this, "‹", 28, Ui.INK, false);
        back.setGravity(Gravity.CENTER);
        head.addView(back, new LinearLayout.LayoutParams(Ui.dp(this, 36), Ui.dp(this, 36)));
        back.setOnClickListener(v -> finish());
        head.addView(Ui.title(this, "检查更新", 18), new LinearLayout.LayoutParams(0, -2, 1f));

        ScrollView scroll = new ScrollView(this);
        col.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
        LinearLayout body = Ui.column(this);
        body.setPadding(Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 20));
        scroll.addView(body);

        LinearLayout card = Ui.column(this);
        card.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 18)));
        card.setPadding(Ui.dp(this, 18), Ui.dp(this, 18), Ui.dp(this, 18), Ui.dp(this, 18));
        body.addView(card);

        card.addView(Ui.text(this, "当前版本", 12, Ui.MUTED, false));
        card.addView(Ui.title(this, Config.VERSION + "（" + Config.VERSION_CODE + "）", 20));
        status = Ui.text(this, "尚未检查", 13, Ui.MUTED, false);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        slp.topMargin = Ui.dp(this, 10);
        card.addView(status, slp);

        bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100);
        bar.setVisibility(View.GONE);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 6));
        blp.topMargin = Ui.dp(this, 12);
        card.addView(bar, blp);

        check = Ui.pill(this, "检查更新", Ui.GREEN, Color.WHITE);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 46));
        clp.topMargin = Ui.dp(this, 14);
        check.setOnClickListener(v -> doCheck());
        card.addView(check, clp);

        TextView repo = Ui.text(this, "更新源：github.com/" + Update.REPO, 11, Ui.MUTED, false);
        repo.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
        rlp.topMargin = Ui.dp(this, 14);
        body.addView(repo, rlp);

        doCheck();
    }

    private void doCheck() {
        check.setEnabled(false);
        check.setText("检查中…");
        status.setText("正在连接 GitHub…");
        bar.setVisibility(View.GONE);
        Update.check((release, error) -> {
            if (isFinishing()) return;
            check.setEnabled(true);
            check.setText("检查更新");
            if (error != null) {
                status.setText("检查失败：" + error);
                return;
            }
            latestTag = Update.tag(release);
            if (!Update.isNewer(latestTag, Config.VERSION)) {
                status.setText("已是最新版本");
                return;
            }
            status.setText("发现新版本 " + latestTag);
            check.setText("下载并安装 " + latestTag);
            check.setOnClickListener(v -> download(Update.apkUrl(release)));
        });
    }

    private void download(String url) {
        if (url == null || url.isEmpty()) {
            ToastCompat.show(this, "该版本没有提供安装包");
            return;
        }
        check.setEnabled(false);
        check.setText("下载中…");
        bar.setVisibility(View.VISIBLE);
        bar.setProgress(0);
        Update.download(this, url, (done, total) -> {
            if (total > 0) {
                int p = (int) (done * 100 / total);
                bar.setProgress(p);
                status.setText("下载中 " + p + "%（" + done / 1024 / 1024 + " MB / " + total / 1024 / 1024 + " MB）");
            } else {
                status.setText("下载中 " + done / 1024 + " KB");
            }
        }, (apk, error) -> {
            if (isFinishing()) return;
            check.setEnabled(true);
            check.setText("下载并安装 " + latestTag);
            if (error != null || apk == null) {
                status.setText("下载失败：" + error);
                bar.setVisibility(View.GONE);
                return;
            }
            bar.setProgress(100);
            status.setText("下载完成");
            new AlertDialog.Builder(this)
                    .setTitle("ovo-chatslo " + latestTag)
                    .setMessage("安装包已下载完成，是否立即安装？")
                    .setPositiveButton("立即安装", (d, w) -> Update.install(this, apk))
                    .setNegativeButton("稍后", null)
                    .show();
        });
    }
}