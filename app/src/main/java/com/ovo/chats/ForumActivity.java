package com.ovo.chats;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** 论坛：从通讯录进入的全屏页 */
public class ForumActivity extends Activity {

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Ui.CREAM);

        ForumPage page = new ForumPage(this);
        root.addView(page, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout back = Ui.row(this);
        back.setBackground(Ui.ripple(Ui.SOFT, Ui.dp(this, 20)));
        FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(Ui.dp(this, 40), Ui.dp(this, 40));
        blp.leftMargin = Ui.dp(this, 14);
        blp.topMargin = Ui.dp(this, 48);
        root.addView(back, blp);
        TextView arrow = MIcon.make(this, "back", 22, Ui.INK);
        arrow.setGravity(Gravity.CENTER);
        back.addView(arrow, new LinearLayout.LayoutParams(-1, -1));
        back.setOnClickListener(v -> finish());

        setContentView(root);
        page.onShow();
    }
}
