package com.ovo.chats;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

/** 加号菜单：贴在按钮下方，自绘圆角卡片，不带系统对话框那层厚阴影 */
public final class PlusMenu {

    public interface OnPick { void pick(int index); }

    private PlusMenu() {}

    public static void show(final Activity act, View anchor, String[] items, final OnPick onPick) {
        if (act == null || act.isFinishing()) return;

        LinearLayout box = Ui.column(act);
        int r = Ui.dp(act, 14);
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setColor(Ui.WHITE);
        bg.setCornerRadius(r);
        bg.setStroke(Math.max(1, Ui.dp(act, 0.6f)), 0x14000000);
        box.setBackground(bg);
        box.setClipToOutline(true);
        box.setElevation(0f);
        box.setPadding(Ui.dp(act, 4), Ui.dp(act, 4), Ui.dp(act, 4), Ui.dp(act, 4));

        final Dialog dialog = new Dialog(act, android.R.style.Theme_Translucent_NoTitleBar);
        for (int i = 0; i < items.length; i++) {
            final int index = i;
            TextView row = Ui.text(act, items[i], 14, Ui.INK, false);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(Ui.dp(act, 14), Ui.dp(act, 11), Ui.dp(act, 14), Ui.dp(act, 11));
            row.setBackground(Ui.ripple(0x146D4CC8, Ui.dp(act, 10)));
            row.setOnClickListener(v -> {
                dialog.dismiss();
                if (onPick != null) onPick.pick(index);
            });
            box.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT));
        }

        dialog.setContentView(box);
        Window w = dialog.getWindow();
        int width = Ui.dp(act, 168);
        int[] loc = new int[2];
        anchor.getLocationOnScreen(loc);
        int x = loc[0] + anchor.getWidth() - width;
        int y = loc[1] + anchor.getHeight() + Ui.dp(act, 6);
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            w.setGravity(Gravity.TOP | Gravity.START);
            w.setLayout(width, WindowGroupWrap());
            WindowManager.LayoutParams lp = w.getAttributes();
            lp.x = Math.max(Ui.dp(act, 8), x);
            lp.y = y;
            lp.dimAmount = 0f;
            w.setAttributes(lp);
        }
        dialog.show();
    }

    private static int WindowGroupWrap() {
        return ViewGroup.LayoutParams.WRAP_CONTENT;
    }
}
