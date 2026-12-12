package com.ovo.chats;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;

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
        TextView back = MIcon.make(this, "back", 26, Ui.INK);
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
            final ArrayList<String> bodies = new ArrayList<>();
            final ArrayList<String> timeList = new ArrayList<>();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject n = arr.optJSONObject(i);
                if (n == null) continue;
                String text = body(n);
                String when = LGTime.string(n.optLong("ts", 0));
                bodies.add(text);
                timeList.add(when);
                final int at = bodies.size() - 1;

                LinearLayout row = Ui.column(this);
                row.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 16)));
                row.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
                rlp.bottomMargin = Ui.dp(this, 10);
                list.addView(row, rlp);

                TextView bodyView = Ui.text(this, text, 14, Ui.INK, !n.optBoolean("read", false));
                bodyView.setMaxLines(3);
                bodyView.setEllipsize(android.text.TextUtils.TruncateAt.END);
                bodyView.setLineSpacing(Ui.dp(this, 3), 1f);
                row.addView(bodyView);

                LinearLayout foot = Ui.row(this);
                foot.setPadding(0, Ui.dp(this, 8), 0, 0);
                row.addView(foot);
                foot.addView(Ui.text(this, when, 11, Ui.MUTED, false), new LinearLayout.LayoutParams(0, -2, 1f));
                TextView more = Ui.text(this, "查看全文 ›", 11, Ui.GREEN, true);
                more.setGravity(android.view.Gravity.END);
                foot.addView(more);

                row.setOnClickListener(v -> {
                    Intent it = new Intent(this, NotifReaderActivity.class);
                    it.putStringArrayListExtra("texts", bodies);
                    it.putStringArrayListExtra("times", timeList);
                    it.putExtra("index", at);
                    startActivity(it);
                });
            }
        });
    }

    /** 只取消息正文，不再拼「谁评论了你」这类前缀 */
    private String body(JSONObject n) {
        for (String key : new String[]{"text", "summary", "content", "body", "title", "message"}) {
            String v = n.optString(key, "");
            if (!v.isEmpty()) return v;
        }
        return "新消息";
    }

    private void markAll() {
        try {
            JSONObject body = new JSONObject();
            body.put("all", true);
            Api.post("/vnotif", body, (json, error) -> { load(); ToastCompat.show(this, "已全部标为已读"); });
        } catch (Exception ignored) {}
    }
}
