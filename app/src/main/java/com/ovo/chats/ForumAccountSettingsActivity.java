package com.ovo.chats;

import android.content.Intent;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** 帖子设置：编辑资料、注销账号都收在这里，主页上不再堆按钮 */
public class ForumAccountSettingsActivity extends PageBase {

    @Override protected void onBuild() {
        setTitle2("帖子设置");
        body.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 16), Ui.dp(this, 30));

        body.addView(settingRow("编辑帖子资料", "改名字、头像、背景和简介",
                () -> startActivity(new Intent(this, ForumAccountEditActivity.class))));
        body.addView(settingRow("注销帖子账号", "清空这个账号的全部数据，不能撤销",
                () -> startActivity(new Intent(this, AccountDeleteActivity.class))));

        TextView tip = Ui.text(this, "帖子和评论都用这里的名字和头像显示，跟聊天昵称互不影响。", 11.5f, Ui.MUTED, false);
        tip.setLineSpacing(Ui.dp(this, 3), 1f);
        LinearLayout.LayoutParams tlp = Ui.lp(-1, -2);
        tlp.topMargin = Ui.dp(this, 14);
        body.addView(tip, tlp);
    }

    private View settingRow(String title, String desc, Runnable tap) {
        LinearLayout card = Ui.row(this);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14));
        card.setBackground(Ui.ripple(Ui.SOFT, Ui.dp(this, 16)));
        LinearLayout.LayoutParams lp = Ui.lp(-1, -2);
        lp.topMargin = Ui.dp(this, 10);
        card.setLayoutParams(lp);

        LinearLayout col = Ui.column(this);
        card.addView(col, Ui.lp(0, -2, 1f));
        col.addView(Ui.text(this, title, 15, Ui.INK, true));
        col.addView(Ui.text(this, desc, 11.5f, Ui.MUTED, false));

        TextView arrow = Ui.text(this, "›", 18, Ui.MUTED, false);
        card.addView(arrow);
        card.setOnClickListener(v -> tap.run());
        return card;
    }
}
