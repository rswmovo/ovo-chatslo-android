package com.ovo.chats;

import android.app.AlertDialog;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.JSONObject;

public class AnnouncementActivity extends PageBase {
    private LinearLayout box;
    private boolean admin = false;
    private String current = "";

    @Override protected void onBuild() {
        setTitle2("公告");
        box = Ui.column(this);
        body.addView(box);
        load();
    }

    private void load() {
        Api.get("/announcement", (json, error) -> {
            box.removeAllViews();
            if (json == null) { box.addView(emptyHint(error == null ? "加载失败" : error)); return; }
            admin = json.optInt("is_admin", 0) == 1;
            JSONObject n = Api.obj(json, "notice");
            String text = n == null ? "" : n.optString("text", "");
            current = text;
            if (admin) box.addView(editButton());
            if (text.isEmpty()) { box.addView(emptyHint("暂无公告")); return; }
            LinearLayout c = Ui.column(this);
            c.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 18)));
            c.setPadding(Ui.dp(this, 18), Ui.dp(this, 18), Ui.dp(this, 18), Ui.dp(this, 18));
            TextView t = Ui.text(this, text, 14, Ui.INK, false);
            t.setLineSpacing(Ui.dp(this, 5), 1f);
            c.addView(t);
            String by = n.optString("author", "");
            if (!by.isEmpty()) {
                TextView meta = Ui.text(this, by + " · " + LGTime.string(n.optLong("ts", 0)), 11, Ui.MUTED, false);
                meta.setPadding(0, Ui.dp(this, 10), 0, 0);
                c.addView(meta);
            }
            box.addView(c);
        });
    }

    private android.view.View editButton() {
        TextView edit = Ui.text(this, "编辑公告", 13, android.graphics.Color.WHITE, true);
        edit.setGravity(android.view.Gravity.CENTER);
        edit.setBackground(Ui.shape(Ui.GREEN, Ui.dp(this, 12)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(android.view.ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 44));
        lp.bottomMargin = Ui.dp(this, 14);
        edit.setLayoutParams(lp);
        edit.setOnClickListener(v -> showEditor());
        return edit;
    }

    private void showEditor() {
        EditText input = new EditText(this);
        input.setText(current);
        input.setMinLines(5);
        input.setTextSize(14);
        input.setBackground(Ui.shape(0xFFFFFFFF, Ui.dp(this, 14)));
        input.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        LinearLayout wrap = Ui.column(this);
        wrap.setPadding(Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 16), 0);
        wrap.addView(input);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("编辑公告")
                .setView(wrap)
                .setPositiveButton("发布", null)
                .setNegativeButton("取消", null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String text = input.getText().toString().trim();
            if (text.isEmpty()) { android.widget.Toast.makeText(this, "公告不能为空", android.widget.Toast.LENGTH_SHORT).show(); return; }
            JSONObject body = new JSONObject();
            try { body.put("text", text); } catch (Exception ignored) {}
            Api.post("/announcement_set", body, (json, error) -> {
                if (json == null) {
                    android.widget.Toast.makeText(this, error == null ? "发布失败" : error, android.widget.Toast.LENGTH_SHORT).show();
                    return;
                }
                dialog.dismiss();
                load();
            });
        }));
        dialog.show();
    }

    private TextView emptyHint(String s) {
        TextView t = Ui.text(this, s, 12, Ui.MUTED, false);
        t.setGravity(android.view.Gravity.CENTER);
        t.setPadding(0, Ui.dp(this, 40), 0, Ui.dp(this, 40));
        return t;
    }
}