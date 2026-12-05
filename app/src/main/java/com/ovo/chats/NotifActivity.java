package com.ovo.chats;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/** 消息通知 */
public class NotifActivity extends Activity {
    private LinearLayout list;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Window w = getWindow();
        w.setStatusBarColor(Color.TRANSPARENT);
        w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);

        LinearLayout col = Ui.column(this);
        col.setBackgroundColor(Ui.CREAM);
        setContentView(col);

        LinearLayout head = Ui.row(this);
        head.setPadding(Ui.dp(this, 16), Ui.dp(this, 40), Ui.dp(this, 16), Ui.dp(this, 8));
        col.addView(head);
        TextView back = Ui.text(this, "‹", 28, Ui.INK, false);
        back.setGravity(Gravity.CENTER);
        head.addView(back, new LinearLayout.LayoutParams(Ui.dp(this, 36), Ui.dp(this, 36)));
        back.setOnClickListener(v -> finish());
        head.addView(Ui.title(this, "消息", 18), new LinearLayout.LayoutParams(0, -2, 1f));
        TextView readAll = Ui.text(this, "全部已读", 12, Ui.GREEN, true);
        head.addView(readAll);
        readAll.setOnClickListener(v -> markAll());

        ScrollView scroll = new ScrollView(this);
        col.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
        list = Ui.column(this);
        list.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 16), Ui.dp(this, 20));
        scroll.addView(list);

        load();
    }

    private void load() {
        Api.get("/vnotif", (json, error) -> {
            list.removeAllViews();
            JSONArray arr = json != null ? json.optJSONArray("notifs") : null;
            if (arr == null || arr.length() == 0) {
                TextView empty = Ui.text(this, "还没有新消息", 13, Ui.MUTED, false);
                empty.setGravity(Gravity.CENTER);
                list.addView(empty, new LinearLayout.LayoutParams(-1, Ui.dp(this, 200)));
                return;
            }
            for (int i = 0; i < arr.length(); i++) {
                JSONObject n = arr.optJSONObject(i);
                if (n == null) continue;
                LinearLayout row = Ui.column(this);
                row.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 16)));
                row.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
                rlp.bottomMargin = Ui.dp(this, 10);
                list.addView(row, rlp);
                String text = n.optString("text", n.optString("title", "新消息"));
                row.addView(Ui.text(this, text, 14, Ui.INK, !n.optBoolean("read", false)));
                row.addView(Ui.text(this, LGTime.string(n.optLong("ts", 0)), 11, Ui.MUTED, false));
            }
        });
    }

    private void markAll() {
        try {
            JSONObject body = new JSONObject();
            body.put("all", true);
            Api.post("/vnotif", body, (json, error) -> { load(); ToastCompat.show(this, "已全部标为已读"); });
        } catch (Exception ignored) {}
    }
}
