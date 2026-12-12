package com.ovo.chats;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** 论坛投币面板：底部弹出，选 1 颗或 2 颗，确认后回调。和 iOS 的 LGForumCoinSheet 对齐 */
public final class ForumCoinSheet {

    public interface Pick { void onPick(int count); }

    private static final int GOLD = 0xFFF5B83F;
    private static final int GOLD_DEEP = 0xFFD99515;

    private ForumCoinSheet() { }

    public static void show(final Context c, int total, int mine, final Pick pick) {
        if (c == null || pick == null) { return; }
        final boolean dark = Ui.DARK;
        final int cardColor = dark ? 0xFF1E1B26 : 0xFFFFFFFF;
        final int chipColor = dark ? 0xFF272330 : Ui.SOFT;

        final Dialog dialog = new Dialog(c);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        Window win = dialog.getWindow();
        if (win != null) {
            win.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            win.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            win.setDimAmount(0.45f);
            win.setGravity(Gravity.BOTTOM);
        }
        dialog.setCanceledOnTouchOutside(true);

        FrameLayout root = new FrameLayout(c);
        root.setOnClickListener(v -> dialog.dismiss());

        LinearLayout card = new LinearLayout(c);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(Ui.topShape(cardColor, Ui.dp(c, 28)));
        card.setPadding(Ui.dp(c, 20), Ui.dp(c, 10), Ui.dp(c, 20), Ui.dp(c, 18));
        card.setOnClickListener(v -> { });
        FrameLayout.LayoutParams cardLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardLp.gravity = Gravity.BOTTOM;
        root.addView(card, cardLp);

        View grabber = new View(c);
        grabber.setBackground(Ui.shape(0x59605A72, Ui.dp(c, 2)));
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(Ui.dp(c, 36), Ui.dp(c, 4));
        glp.gravity = Gravity.CENTER_HORIZONTAL;
        glp.bottomMargin = Ui.dp(c, 16);
        card.addView(grabber, glp);

        LinearLayout header = Ui.row(c);
        header.setGravity(Gravity.CENTER_VERTICAL);
        card.addView(header);

        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(Ui.dp(c, 44), Ui.dp(c, 44));
        blp.rightMargin = Ui.dp(c, 12);
        android.graphics.Bitmap face = Kawaii.ON ? Kawaii.sticker(c, "kw_btn_usagi") : null;
        if (face != null) {
            ImageView iv = new ImageView(c);
            iv.setImageBitmap(face);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setBackground(Ui.shape(0xFFFFFFFF, Ui.dp(c, 22)));
            iv.setClipToOutline(true);
            header.addView(iv, blp);
        } else {
            TextView badge = Ui.text(c, "₿", 22, Color.WHITE, true);
            badge.setGravity(Gravity.CENTER);
            GradientDrawable badgeBg = Ui.shape(GOLD, Ui.dp(c, 22));
            badge.setBackground(badgeBg);
            header.addView(badge, blp);
        }

        LinearLayout titles = new LinearLayout(c);
        titles.setOrientation(LinearLayout.VERTICAL);
        header.addView(titles, new LinearLayout.LayoutParams(0, -2, 1f));
        titles.addView(Ui.text(c, "给这个帖子投币", 17, dark ? 0xFFF2EEF8 : Ui.INK, true));
        TextView sub = Ui.text(c, "单次最多 2 颗 · 本帖已收 " + total + " 颗", 12, Ui.MUTED, false);
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(-2, -2);
        subLp.topMargin = Ui.dp(c, 3);
        titles.addView(sub, subLp);

        final int accent = Kawaii.ON ? Kawaii.PINK : Ui.GREEN;
        final TextView confirm = Ui.text(c, "投 1 颗", 15, Color.WHITE, true);
        confirm.setGravity(Gravity.CENTER);
        confirm.setBackground(Ui.m3Fab(accent, Ui.dp(c, 26)));

        final TextView[] chips = new TextView[2];
        final int[] picked = {1};

        LinearLayout chipRow = Ui.row(c);
        LinearLayout.LayoutParams crlp = new LinearLayout.LayoutParams(-1, -2);
        crlp.topMargin = Ui.dp(c, 18);
        card.addView(chipRow, crlp);

        for (int i = 0; i < 2; i++) {
            final int count = i + 1;
            final TextView chip = Ui.text(c, "₿  " + count + " 颗", 16, dark ? 0xFFF2EEF8 : Ui.INK, true);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(0, Ui.dp(c, 14), 0, Ui.dp(c, 14));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, -2, 1f);
            if (i == 0) { clp.rightMargin = Ui.dp(c, 12); }
            chipRow.addView(chip, clp);
            chip.setOnClickListener(v -> {
                Kawaii.sound(c, "kw_click");
                select(chip, chips, picked, count, confirm, c, chipColor);
                chip.animate().scaleX(0.96f).scaleY(0.96f).setDuration(90).withEndAction(() ->
                        chip.animate().scaleX(1f).scaleY(1f).setDuration(160).start()).start();
            });
            chips[i] = chip;
        }

        LinearLayout.LayoutParams conlp = new LinearLayout.LayoutParams(-1, Ui.dp(c, 52));
        conlp.topMargin = Ui.dp(c, 18);
        card.addView(confirm, conlp);

        TextView cancel = Ui.text(c, "再想想", 14, Ui.MUTED, false);
        cancel.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams canlp = new LinearLayout.LayoutParams(-1, Ui.dp(c, 42));
        canlp.topMargin = Ui.dp(c, 6);
        card.addView(cancel, canlp);
        cancel.setOnClickListener(v -> dialog.dismiss());

        confirm.setOnClickListener(v -> {
            Kawaii.sound(c, "kw_coin");
            confirm.animate().scaleX(0.94f).scaleY(0.94f).setDuration(100).withEndAction(() -> {
                confirm.animate().scaleX(1f).scaleY(1f).setDuration(200).start();
                pick.onPick(picked[0]);
                dialog.dismiss();
            }).start();
        });

        select(chips[0], chips, picked, 1, confirm, c, chipColor);

        dialog.setContentView(root, new WindowManager.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        dialog.show();
        if (win != null) {
            win.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        }

        card.setTranslationY(Ui.dp(c, 240));
        card.animate().translationY(0).setDuration(320).start();
    }

    private static void select(TextView chip, TextView[] chips, int[] picked, int count,
                               TextView confirm, Context c, int chipColor) {
        picked[0] = count;
        for (int i = 0; i < chips.length; i++) {
            TextView t = chips[i];
            if (t == null) { continue; }
            boolean on = (i + 1) == count;
            int accent = Kawaii.ON ? Kawaii.PINK : Ui.GREEN;
            int fill = Kawaii.ON ? (on ? 0x33F58BA8 : Kawaii.HIGH) : (on ? 0x1F6D4CC8 : chipColor);
            int line = Kawaii.ON ? (on ? Kawaii.PINK : 0x55C9B6AE) : (on ? Ui.GREEN : 0x40605A72);
            t.setTextColor(on ? accent : (Kawaii.ON ? Kawaii.INK : (Ui.DARK ? 0xFFF2EEF8 : Ui.INK)));
            t.setBackground(Ui.stroke(fill, Ui.dp(c, 18), line, Ui.dp(c, 1.5f)));
        }
        confirm.setText("投 " + count + " 颗");
    }
}
