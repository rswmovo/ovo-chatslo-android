package com.ovo.chats;

import android.content.Intent;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONObject;

/** 多账号管理：切换、移除、添加 */
public class AccountsActivity extends PageBase {

    @Override protected void onBuild() {
        setTitle2("多账号管理");
        render();
    }

    private void render() {
        body.removeAllViews();
        JSONArray arr = AccountStore.list();
        LinearLayout card = Ui.column(this);
        card.setBackground(Ui.shape(Ui.WHITE, Ui.dp(this, 18)));
        card.setPadding(Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4));
        body.addView(card, Ui.lp(-1, -2));

        for (int i = 0; i < arr.length(); i++) {
            JSONObject one = arr.optJSONObject(i);
            if (one == null) continue;
            final String token = one.optString("token");
            boolean active = token.equals(App.token);
            LinearLayout row = Ui.row(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
            row.setBackground(Ui.ripple(active ? 0xFFF3EFFF : Ui.WHITE, Ui.dp(this, 14)));

            LinearLayout col = Ui.column(this);
            col.addView(Ui.text(this, one.optString("name", "未命名"), 15, Ui.INK, true));
            String sub = "UID " + one.optInt("uid", 0) + (active ? " · 当前账号" : "");
            col.addView(Ui.text(this, sub, 11, Ui.MUTED, false));
            row.addView(col, Ui.lp(0, -2, 1f));

            if (active) {
                row.addView(Ui.text(this, "✓", 16, Ui.GREEN_DARK, true));
            } else {
                TextView del = Ui.text(this, "移除", 12, Ui.DANGER, true);
                del.setPadding(Ui.dp(this, 8), Ui.dp(this, 6), 0, Ui.dp(this, 6));
                del.setOnClickListener(v -> confirmRemove(token));
                row.addView(del);
            }
            card.addView(row, Ui.lp(-1, Ui.dp(this, 58)));
            if (i < arr.length() - 1) {
                ViewGroup.MarginLayoutParams dlp = (ViewGroup.MarginLayoutParams) Ui.divider(this).getLayoutParams();
                card.addView(Ui.divider(this), dlp);
            }
            row.setOnClickListener(v -> {
                if (token.equals(App.token)) return;
                new AlertDialog.Builder(this)
                        .setTitle("切换账号")
                        .setMessage("切换后会重新加载该账号的会话")
                        .setPositiveButton("切换", (d, w) -> {
                            AccountStore.activate(token);
                            restartApp();
                        })
                        .setNegativeButton("取消", null)
                        .show();
            });
        }
        if (arr.length() == 0) {
            card.addView(Ui.text(this, "还没有其他账号", 13, Ui.MUTED, false));
        }

        TextView add = Ui.text(this, "添加账号", 15, 0xFFFFFFFF, true);
        add.setGravity(Gravity.CENTER);
        add.setBackground(Ui.shape(Ui.GREEN, Ui.dp(this, 24)));
        LinearLayout.LayoutParams alp = Ui.lp(-1, Ui.dp(this, 48));
        alp.topMargin = Ui.dp(this, 20);
        body.addView(add, alp);
        add.setOnClickListener(v -> startActivity(new Intent(this, LoginActivity.class)));
    }

    private void confirmRemove(String token) {
        new AlertDialog.Builder(this)
                .setTitle("移除账号")
                .setMessage("只从本机移除登录态，不影响账号数据")
                .setPositiveButton("移除", (d, w) -> { AccountStore.remove(token); render(); })
                .setNegativeButton("取消", null)
                .show();
    }

    private void restartApp() {
        Intent i = getPackageManager().getLaunchIntentForPackage(getPackageName());
        if (i == null) { recreate(); return; }
        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(i);
        finishAffinity();
    }
}
