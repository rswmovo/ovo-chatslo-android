package com.ovo.chats;

import android.content.Intent;
import android.net.Uri;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

public class AboutActivity extends PageBase {
    @Override protected void onBuild() {
        setTitle2("关于");
        LinearLayout logo = Ui.column(this);
        logo.setGravity(Gravity.CENTER);
        logo.setPadding(0, Ui.dp(this, 30), 0, Ui.dp(this, 20));
        android.widget.ImageView mark = new android.widget.ImageView(this);
        mark.setImageResource(R.drawable.app_logo);
        mark.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
        mark.setOutlineProvider(new android.view.ViewOutlineProvider() {
            @Override public void getOutline(android.view.View v, android.graphics.Outline o) {
                o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), Ui.dp(AboutActivity.this, 22));
            }
        });
        mark.setClipToOutline(true);
        logo.addView(mark, Ui.lp(Ui.dp(this, 84), Ui.dp(this, 84)));
        body.addView(logo);
        TextView name = Ui.title(this, "ovo-chatslo", 20);
        name.setGravity(Gravity.CENTER);
        body.addView(name);
        TextView ver = Ui.text(this, "版本 " + Config.VERSION + " (Android)", 12, Ui.MUTED, false);
        ver.setGravity(Gravity.CENTER);
        ver.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 18));
        body.addView(ver);

        body.addView(card(row("用户守则", "社区规范", () -> startActivity(new Intent(this, LegalActivity.class)))));
        body.addView(card(row("隐私政策", "我们如何处理你的数据", () -> startActivity(new Intent(this, LegalActivity.class)))));
        body.addView(card(row("网络诊断", "服务器连通性与网速", () -> startActivity(new Intent(this, SpeedTestActivity.class)))));
        body.addView(card(row("检查更新", "当前已是最新版本", () -> ToastCompat.show(this, "已是最新版本 " + Config.VERSION))));

        TextView foot = Ui.text(this, "© 2026 ovo-chatslo", 11, Ui.MUTED, false);
        foot.setGravity(Gravity.CENTER);
        foot.setPadding(0, Ui.dp(this, 24), 0, Ui.dp(this, 10));
        body.addView(foot);
    }
}
