package com.ovo.chats;

import android.app.Activity;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

/** 扫码/链接进群：解析群号后调用 /group_qr_join */
public class ScanJoinActivity extends Activity {
    private EditText field;
    private TextView status;
    private boolean joining = false;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout col = Ui.column(this);
        col.setBackgroundColor(Ui.CREAM);
        col.setPadding(Ui.dp(this, 20), Ui.dp(this, 48), Ui.dp(this, 20), Ui.dp(this, 20));
        setContentView(col);

        LinearLayout head = Ui.row(this);
        col.addView(head);
        TextView back = MIcon.make(this, "chevron.left", 20, Ui.INK);
        back.setGravity(Gravity.CENTER);
        head.addView(back, new LinearLayout.LayoutParams(Ui.dp(this, 36), Ui.dp(this, 36)));
        back.setOnClickListener(v -> finish());
        head.addView(Ui.title(this, "扫码加入群聊", 20), new LinearLayout.LayoutParams(0, -2, 1f));

        TextView tip = Ui.text(this, "把群二维码链接或群号填进来，自动进群。\n用系统相机扫到链接后，打开这里会自动识别剪贴板。", 13, Ui.MUTED, false);
        tip.setLineSpacing(Ui.dp(this, 4), 1f);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-1, -2);
        tlp.topMargin = Ui.dp(this, 16);
        col.addView(tip, tlp);

        field = Ui.field(this, "群号，或 https://…/join?g=430");
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 46));
        flp.topMargin = Ui.dp(this, 16);
        col.addView(field, flp);

        TextView join = Ui.pill(this, "加入群聊", Ui.GREEN, android.graphics.Color.WHITE);
        join.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams jlp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 46));
        jlp.topMargin = Ui.dp(this, 14);
        col.addView(join, jlp);
        join.setOnClickListener(v -> joinGroup(field.getText().toString()));

        status = Ui.text(this, "", 12, Ui.MUTED, false);
        status.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        slp.topMargin = Ui.dp(this, 12);
        col.addView(status, slp);

        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null && cm.hasPrimaryClip() && cm.getPrimaryClip().getItemCount() > 0) {
                String clip = String.valueOf(cm.getPrimaryClip().getItemAt(0).getText());
                String gid = parseGid(clip);
                if (!gid.isEmpty()) {
                    field.setText(clip);
                    status.setText("已识别剪贴板里的群号 " + gid);
                }
            }
        } catch (Exception ignored) {}
    }

    private String parseGid(String raw) {
        if (raw == null) return "";
        String text = raw.trim();
        int idx = text.indexOf("g=");
        if (idx < 0) idx = text.indexOf("gid=");
        String gid = "";
        if (idx >= 0) {
            String rest = text.substring(idx + (text.startsWith("gid=", idx) ? 4 : 2));
            int end = rest.length();
            for (int i = 0; i < rest.length(); i++) {
                char ch = rest.charAt(i);
                if (ch < '0' || ch > '9') { end = i; break; }
            }
            gid = rest.substring(0, end);
        } else if (text.matches("[0-9]{1,12}")) {
            gid = text;
        }
        return gid;
    }

    private void joinGroup(String raw) {
        if (joining) return;
        String gid = parseGid(raw);
        if (gid.isEmpty()) { status.setText("没识别出群号，检查一下链接"); return; }
        joining = true;
        status.setText("正在进群…");
        Api.get("/group_qr_join?gid=" + gid, (json, error) -> {
            joining = false;
            if (error != null || json == null || !Api.ok(json)) {
                status.setText(Api.error(json, "进群失败"));
                return;
            }
            JSONObject group = json.optJSONObject("group");
            int id = group == null ? Integer.parseInt(gid) : group.optInt("gid", group.optInt("id", Integer.parseInt(gid)));
            String name = group == null ? "群聊" : group.optString("name", "群聊");
            ToastCompat.show(this, json.optInt("joined", 0) == 1 ? "已加入群聊" : "你已经在群里了");
            startActivity(new Intent(this, ChatActivity.class).putExtra("gid", id).putExtra("name", name));
            finish();
        });
    }
}
