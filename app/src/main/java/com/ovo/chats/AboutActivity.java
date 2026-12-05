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
        TextView mark = Ui.text(this, "ovo", 34, 0xFFFFFFFF, true);
        mark.setGravity(Gravity.CENTER);
        mark.setBackground(Ui.shape(Ui.GREEN, Ui.dp(this, 26)));
        logo.addView(mark, Ui.lp(Ui.dp(this, 76), Ui.dp(this, 76)));
        body.addView(logo);
        TextView name = Ui.title(this, "ovo-chatslo", 20);
        name.setGravity(Gravity.CENTER);
        body.addView(name);
        TextView ver = Ui.text(this, "版本 1.5 (Android)", 12, Ui.MUTED, false);
        ver.setGravity(Gravity.CENTER);
        ver.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 18));
        body.addView(ver);

        body.addView(card(row("用户守则", "社区规范", () -> startActivity(new Intent(this, LegalActivity.class)))));
        body.addView(card(row("隐私政策", "我们如何处理你的数据", () -> startActivity(new Intent(this, LegalActivity.class)))));
        body.addView(card(row("贡献者", "项目贡献名单", () -> startActivity(new Intent(this, ContributorsActivity.class)))));
        body.addView(card(row("网络诊断", "服务器连通性与网速", () -> startActivity(new Intent(this, SpeedTestActivity.class)))));
        body.addView(card(row("检查更新", "当前已是最新版本", () -> ToastCompat.show(this, "已是最新版本 1.5"))));

        TextView foot = Ui.text(this, "© 2026 ovo-chatslo\n代码：不吃小风的落白 · 美术：薯条（Chips 276）", 11, Ui.MUTED, false);
        foot.setGravity(Gravity.CENTER);
        foot.setPadding(0, Ui.dp(this, 24), 0, Ui.dp(this, 10));
        body.addView(foot);
    }
}
