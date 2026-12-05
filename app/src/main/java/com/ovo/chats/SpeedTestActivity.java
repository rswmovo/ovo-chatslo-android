package com.ovo.chats;

import android.os.Handler;
import android.os.Looper;
import android.widget.LinearLayout;
import android.widget.TextView;

/** 网络诊断：延迟 + 下载测速 */
public class SpeedTestActivity extends PageBase {
    private TextView latency, speed, status;
    private LinearLayout log;

    @Override protected void onBuild() {
        setTitle2("网络诊断");
        LinearLayout card = Ui.column(this);
        card.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 18)));
        card.setPadding(Ui.dp(this, 18), Ui.dp(this, 18), Ui.dp(this, 18), Ui.dp(this, 18));
        latency = Ui.title(this, "—", 26);
        speed = Ui.title(this, "—", 26);
        LinearLayout row = Ui.row(this);
        row.addView(latency, Ui.lp(0, -2, 1f));
        row.addView(speed, Ui.lp(0, -2, 1f));
        card.addView(row);
        LinearLayout names = Ui.row(this);
        names.addView(Ui.text(this, "延迟 (ms)", 11, Ui.MUTED, false), Ui.lp(0, -2, 1f));
        names.addView(Ui.text(this, "下载 (KB/s)", 11, Ui.MUTED, false), Ui.lp(0, -2, 1f));
        card.addView(names);
        body.addView(card);

        status = Ui.text(this, "点下面开始诊断", 12, Ui.MUTED, false);
        status.setPadding(0, Ui.dp(this, 14), 0, Ui.dp(this, 8));
        body.addView(status);

        TextView start = Ui.text(this, "开始诊断", 15, 0xFFFFFFFF, true);
        start.setGravity(android.view.Gravity.CENTER);
        start.setBackground(Ui.ripple(Ui.GREEN, Ui.dp(this, 16)));
        body.addView(start, Ui.lp(-1, Ui.dp(this, 46)));
        start.setOnClickListener(v -> run());

        log = Ui.column(this);
        body.addView(log);
    }

    private void run() {
        log.removeAllViews();
        status.setText("正在连接服务器…");
        final Handler main = new Handler(Looper.getMainLooper());
        long t0 = System.currentTimeMillis();
        Api.get("/health", (json, error) -> {
            long ms = System.currentTimeMillis() - t0;
            main.post(() -> {
                if (error != null) {
                    latency.setText("—");
                    status.setText("连接失败：" + error);
                    log.addView(hint("服务器不可达，请检查网络或换网络再试。"));
                    return;
                }
                latency.setText(String.valueOf(ms));
                status.setText("服务器可达");
                log.addView(hint("接口延迟 " + ms + " ms"));
                testDownload(main);
            });
        });
    }

    private void testDownload(Handler main) {
        long t0 = System.currentTimeMillis();
        final long[] bytes = {0};
        new Thread(() -> {
            try {
                java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL(
                        "https://chatluo.rf.gd/0.php/api/health").openConnection();
                c.setConnectTimeout(8000);
                java.io.InputStream in = c.getInputStream();
                byte[] buf = new byte[4096];
                int n;
                while ((n = in.read(buf)) > 0) bytes[0] += n;
                in.close();
            } catch (Exception ignored) {}
            long ms = Math.max(1, System.currentTimeMillis() - t0);
            main.post(() -> {
                double kbps = bytes[0] / 1024.0 / (ms / 1000.0);
                speed.setText(String.format("%.1f", kbps));
                log.addView(hint("下载 " + bytes[0] + " 字节 / " + ms + " ms"));
            });
        }).start();
    }
}
