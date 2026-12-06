package com.ovo.chats;

import android.content.Intent;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** 超长消息单开一页看，避免主界面一次排版几万字卡死 */
public class LongTextActivity extends PageBase {
    public static final String EXTRA_TITLE = "title";
    public static final String EXTRA_TEXT = "text";

    @Override protected void onBuild() {
        Intent it = getIntent();
        setTitle2(it.getStringExtra(EXTRA_TITLE) == null ? "全文" : it.getStringExtra(EXTRA_TITLE));
        String text = it.getStringExtra(EXTRA_TEXT);
        if (text == null) text = "";
        TextView t = Ui.text(this, text, 14, Ui.INK, false);
        t.setLineSpacing(Ui.dp(this, 6), 1f);
        t.setTextIsSelectable(true);
        LinearLayout card = Ui.column(this);
        card.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 16)));
        card.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16));
        card.addView(t);
        body.addView(card);
    }
}