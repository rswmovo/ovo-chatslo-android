package com.ovo.chats;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** 统一页面骨架：返回 + 标题 + 可滚动内容 */
public abstract class PageBase extends Activity {
    protected LinearLayout body;
    protected LinearLayout rootCol;
    protected LinearLayout headRow;
    protected TextView headerTitle;
    protected TextView headerAction;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        LinearLayout root = Ui.column(this);
        root.setBackgroundColor(Ui.CREAM);
        rootCol = root;
        setContentView(root);

        LinearLayout head = Ui.row(this);
        head.setPadding(Ui.dp(this, 16), Ui.dp(this, 40), Ui.dp(this, 16), Ui.dp(this, 8));
        head.setGravity(Gravity.CENTER_VERTICAL);
        headRow = head;
        root.addView(head);
        TextView back = MIcon.make(this, "back", 26, Ui.INK);
        back.setGravity(Gravity.CENTER);
        head.addView(back, Ui.lp(Ui.dp(this, 36), Ui.dp(this, 36)));
        back.setOnClickListener(v -> finish());
        headerTitle = Ui.title(this, "", 18);
        head.addView(headerTitle, Ui.lp(0, -2, 1f));

        ScrollView sv = new ScrollView(this);
        root.addView(sv, Ui.lp(-1, 0, 1f));
        body = Ui.column(this);
        body.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 16), Ui.dp(this, 24));
        sv.addView(body);
        onBuild();
    }

    protected abstract void onBuild();

    protected void setTitle2(String s) { headerTitle.setText(s); }

    /** 头部右上角胶囊按钮 */
    protected TextView setHeaderAction(String label, Runnable tap) {
        headerAction = Ui.text(this, label, 13, 0xFFFFFFFF, true);
        headerAction.setGravity(Gravity.CENTER);
        headerAction.setBackground(Ui.ripple(Ui.GREEN, Ui.dp(this, 17)));
        headerAction.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 16), 0);
        headerAction.setAlpha(0.45f);
        LinearLayout.LayoutParams lp = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT, Ui.dp(this, 34));
        lp.leftMargin = Ui.dp(this, 8);
        headRow.addView(headerAction, lp);
        if (tap != null) headerAction.setOnClickListener(v -> tap.run());
        return headerAction;
    }

    protected TextView hint(String s) {
        TextView t = Ui.text(this, s, 12, Ui.MUTED, false);
        t.setPadding(Ui.dp(this, 4), Ui.dp(this, 12), Ui.dp(this, 4), Ui.dp(this, 6));
        return t;
    }

    protected TextView section(String s) {
        return hint(s);
    }

    protected View card(View child) {
        LinearLayout box = Ui.column(this);
        box.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 18)));
        box.addView(child);
        LinearLayout.LayoutParams lp = Ui.lp(-1, -2);
        lp.bottomMargin = Ui.dp(this, 10);
        box.setLayoutParams(lp);
        return box;
    }

    protected LinearLayout row(String title, String desc, Runnable tap) {
        LinearLayout r = Ui.row(this);
        r.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14));
        r.setBackground(Ui.ripple(0x00000000, Ui.dp(this, 18)));
        LinearLayout col = Ui.column(this);
        col.addView(Ui.text(this, title, 15, Ui.INK, true));
        if (desc != null && !desc.isEmpty()) {
            TextView d = Ui.text(this, desc, 11, Ui.MUTED, false);
            d.setPadding(0, Ui.dp(this, 3), 0, 0);
            col.addView(d);
        }
        r.addView(col, Ui.lp(0, -2, 1f));
        r.addView(MIcon.make(this, "next", 20, Ui.MUTED));
        if (tap != null) r.setOnClickListener(v -> tap.run());
        return r;
    }
}
