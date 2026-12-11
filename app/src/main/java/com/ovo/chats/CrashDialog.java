package com.ovo.chats;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.text.method.ScrollingMovementMethod;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** 崩溃后下次启动的自绘提示卡：复制日志 / 知道了 */
public final class CrashDialog {
    private static boolean shown = false;

    public static void showIfNeeded(final Activity act) {
        if (shown || act == null || act.isFinishing()) return;
        final String text = CrashStore.read(act);
        if (text == null || text.isEmpty()) return;
        shown = true;

        final Dialog dialog = new Dialog(act);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        Window win = dialog.getWindow();
        if (win != null) {
            win.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
            win.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        }

        FrameLayout mask = new FrameLayout(act);
        mask.setBackgroundColor(0x8C000000);
        mask.setOnClickListener(v -> { });

        LinearLayout card = Ui.column(act);
        card.setBackground(Ui.shape(Ui.CREAM, Ui.dp(act, 24)));
        card.setPadding(Ui.dp(act, 18), Ui.dp(act, 16), Ui.dp(act, 18), Ui.dp(act, 16));
        int cardH = (int) (act.getResources().getDisplayMetrics().heightPixels * 0.62f);
        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(-1, cardH, Gravity.CENTER);
        clp.leftMargin = Ui.dp(act, 20);
        clp.rightMargin = Ui.dp(act, 20);
        mask.addView(card, clp);

        LinearLayout head = Ui.row(act);
        head.setGravity(Gravity.CENTER_VERTICAL);
        card.addView(head);

        TextView icon = Ui.text(act, MIcon.glyph("exclamationmark.bubble.fill"), 20, Ui.DANGER, false);
        icon.setTypeface(MIcon.typeface(act));
        head.addView(icon);

        LinearLayout titles = Ui.column(act);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, -2, 1f);
        tlp.leftMargin = Ui.dp(act, 10);
        head.addView(titles, tlp);
        titles.addView(Ui.text(act, "上次崩溃了", 18, Ui.INK, true));
        titles.addView(Ui.text(act, "日志留在本机，复制发给我就能定位", 11, Ui.MUTED, false));

        TextView close = Ui.text(act, MIcon.glyph("xmark"), 15, Ui.MUTED, false);
        close.setTypeface(MIcon.typeface(act));
        close.setGravity(Gravity.CENTER);
        close.setBackground(Ui.ripple(Ui.SOFT, Ui.dp(act, 15)));
        head.addView(close, new LinearLayout.LayoutParams(Ui.dp(act, 30), Ui.dp(act, 30)));
        close.setOnClickListener(v -> {
            CrashStore.clear(act);
            dialog.dismiss();
        });

        ScrollView sc = new ScrollView(act);
        sc.setBackground(Ui.shape(Ui.SOFT, Ui.dp(act, 12)));
        sc.setPadding(Ui.dp(act, 10), Ui.dp(act, 8), Ui.dp(act, 10), Ui.dp(act, 8));
        TextView body = Ui.text(act, text, 10.5f, Ui.INK, false);
        body.setTypeface(Typeface.MONOSPACE);
        body.setTextIsSelectable(true);
        body.setLineSpacing(Ui.dp(act, 1), 1f);
        sc.addView(body, new FrameLayout.LayoutParams(-1, -2));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, 0, 1f);
        slp.topMargin = Ui.dp(act, 12);
        card.addView(sc, slp);

        LinearLayout foot = Ui.row(act);
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(-1, -2);
        flp.topMargin = Ui.dp(act, 12);
        card.addView(foot, flp);

        TextView copy = Ui.pill(act, "复制日志", Ui.GREEN, Color.WHITE);
        copy.setTextSize(14);
        foot.addView(copy, new LinearLayout.LayoutParams(0, Ui.dp(act, 46), 1f));
        copy.setOnClickListener(v -> {
            android.content.ClipboardManager cm = (android.content.ClipboardManager) act.getSystemService(Activity.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(android.content.ClipData.newPlainText("OVO", text));
            ToastCompat.show(act, "日志已复制");
        });

        TextView ok = Ui.pill(act, "知道了", Ui.SOFT, Ui.INK);
        ok.setTextSize(14);
        LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(0, Ui.dp(act, 46), 1f);
        olp.leftMargin = Ui.dp(act, 10);
        foot.addView(ok, olp);
        ok.setOnClickListener(v -> {
            CrashStore.clear(act);
            dialog.dismiss();
        });

        dialog.setContentView(mask);
        dialog.setCanceledOnTouchOutside(false);
        dialog.show();
    }
}