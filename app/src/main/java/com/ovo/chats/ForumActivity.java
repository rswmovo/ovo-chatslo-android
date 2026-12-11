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

        /* 返回键交给页面标题行，避免和「论坛」两个字重叠 */
        page.enableBack(this::finish);

        setContentView(root);
        page.onShow();
    }
}
