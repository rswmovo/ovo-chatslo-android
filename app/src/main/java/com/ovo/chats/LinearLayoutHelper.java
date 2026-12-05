package com.ovo.chats;

import android.view.View;
import android.widget.LinearLayout;

public final class LinearLayoutHelper {
    public static void add(LinearLayout parent, View v) {
        LinearLayout.LayoutParams lp = Ui.lp(-1, Ui.dp(parent.getContext(), 46));
        lp.topMargin = Ui.dp(parent.getContext(), 8);
        parent.addView(v, lp);
    }
}
