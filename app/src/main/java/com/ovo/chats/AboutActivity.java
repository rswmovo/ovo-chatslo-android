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
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(-1, -2);
        nlp.topMargin = Ui.dp(this, 16);
        body.addView(name, nlp);

        /* 版本做成一个胶囊，不再是一行灰字 */
        TextView ver = Ui.pill(this, "版本 " + Config.VERSION + " · Android", 0xFFEFE9FF, Ui.GREEN_DARK);
        LinearLayout verWrap = Ui.row(this);
        verWrap.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(-1, -2);
        vlp.topMargin = Ui.dp(this, 8);
        vlp.bottomMargin = Ui.dp(this, 20);
        body.addView(verWrap, vlp);
        verWrap.addView(ver);

        body.addView(sectionLabel("社区"));
        body.addView(card(row("开放平台", "分享码入口 · 用内置浏览器打开", () -> startActivity(new Intent(this, OpenPlatformActivity.class)))));

        body.addView(sectionLabel("说明"));
        body.addView(card(row("用户守则", "社区规范", () -> startActivity(new Intent(this, LegalActivity.class)))));
        body.addView(card(row("隐私政策", "我们如何处理你的数据", () -> startActivity(new Intent(this, LegalActivity.class)))));
        body.addView(card(row("检查更新", "从 GitHub 检查新版本", () -> startActivity(new Intent(this, CheckUpdateActivity.class)))));

        TextView foot = Ui.text(this, "纯原生客户端 · 不含网页套壳\n© 2026 ovo-chatslo", 11, Ui.MUTED, false);
        foot.setGravity(Gravity.CENTER);
        foot.setPadding(0, Ui.dp(this, 24), 0, Ui.dp(this, 16));
        body.addView(foot);
    }

    private TextView sectionLabel(String s) {
        TextView t = Ui.text(this, s, 11, Ui.MUTED, true);
        t.setPadding(Ui.dp(this, 4), Ui.dp(this, 4), 0, Ui.dp(this, 8));
        return t;
    }
}
