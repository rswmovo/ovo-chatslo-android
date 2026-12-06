package com.ovo.chats;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.HashMap;

/** 聊天记录本地搜索：只搜本机存过的消息 */
public class MsgSearchActivity extends Activity {
    private LinearLayout results;
    private EditText input;
    private final HashMap<Integer, String> names = new HashMap<>();
    private int onlyGid = 0;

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
        onlyGid = getIntent().getIntExtra("gid", 0);
        head.addView(Ui.title(this, onlyGid > 0 ? "搜索群聊天记录" : "搜索聊天记录", 18),
                new LinearLayout.LayoutParams(0, -2, 1f));

        input = Ui.field(this, "输入关键词");
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 44));
        ilp.leftMargin = Ui.dp(this, 16);
        ilp.rightMargin = Ui.dp(this, 16);
        col.addView(input, ilp);

        ScrollView sv = new ScrollView(this);
        col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        results = Ui.column(this);
        results.setPadding(Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 24));
        sv.addView(results);

        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int c, int d) {}
            @Override public void onTextChanged(CharSequence s, int a, int c, int d) {}
            @Override public void afterTextChanged(Editable e) { run(e.toString().trim()); }
        });

        Api.get("/friends", (json, error) -> {
            if (json == null) return;
            JSONArray arr = Api.arr(json, "friends");
            for (int i = 0; i < arr.length(); i++) {
                JSONObject u = arr.optJSONObject(i);
                if (u == null) continue;
                int uid = u.optInt("id", 0);
                names.put(uid, Remarks.get(this, uid, u.optString("name", "用户")));
            }
        });
    }

    private void run(String q) {
        results.removeAllViews();
        if (q.isEmpty()) {
            results.addView(Ui.text(this, "输入关键词，搜索本机聊天记录", 13, Ui.MUTED, false));
            return;
        }
        String lower = q.toLowerCase();
        int shown = 0;
        for (String key : App.prefs().getAll().keySet()) {
            if (!key.startsWith("msgs_")) continue;
            String conv = key.substring(5);
            if (onlyGid > 0 && !conv.equals("g" + onlyGid)) continue;
            JSONArray list;
            try { list = new JSONArray(App.prefs().getString(key, "[]")); } catch (Exception e) { continue; }
            for (int i = list.length() - 1; i >= 0 && shown < 200; i--) {
                JSONObject m = list.optJSONObject(i);
                if (m == null) continue;
                String text = m.optString("content", "");
                if (!text.toLowerCase().contains(lower)) continue;
                shown++;
                int peer = conv.startsWith("u") ? parse(conv.substring(1)) : 0;
                int gid = conv.startsWith("g") ? parse(conv.substring(1)) : 0;
                String who = conv.startsWith("g") ? ("群聊 " + gid) : names.containsKey(peer) ? names.get(peer) : ("UID " + peer);
                LinearLayout card = Ui.column(this);
                card.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 14)));
                card.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-1, -2);
                clp.bottomMargin = Ui.dp(this, 8);
                card.setLayoutParams(clp);
                card.addView(Ui.text(this, who, 12, Ui.GREEN_DARK, true));
                TextView body = Ui.text(this, text, 14, Ui.INK, false);
                body.setMaxLines(3);
                body.setPadding(0, Ui.dp(this, 4), 0, 0);
                card.addView(body);
                card.addView(Ui.text(this, LGTime.string(m.optLong("ts", 0)), 10, Ui.MUTED, false));
                card.setOnClickListener(v -> {
                    Intent it = new Intent(this, ChatActivity.class);
                    it.putExtra("peer", peer);
                    it.putExtra("gid", gid);
                    it.putExtra("name", who);
                    startActivity(it);
                });
                results.addView(card);
            }
        }
        if (shown == 0) results.addView(Ui.text(this, "没有找到相关记录", 13, Ui.MUTED, false));
    }

    private int parse(String s) {
        try { return Integer.parseInt(s); } catch (Exception e) { return 0; }
    }
}
