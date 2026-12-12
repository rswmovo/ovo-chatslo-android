package com.ovo.chats;

import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * 自绘弹窗。替代系统 AlertDialog，外观与 App 内其它卡片一致。
 */
public class AlertDialog extends Dialog {

    public static final int BUTTON_POSITIVE = -1;
    public static final int BUTTON_NEGATIVE = -2;
    public static final int BUTTON_NEUTRAL = -3;

    private TextView posView, negView, neuView;
    private final LinearLayout contentBox;

    AlertDialog(Context ctx, LinearLayout contentBox) {
        super(ctx);
        this.contentBox = contentBox;
    }

    private static EditText firstEditText(View v) {
        if (v instanceof EditText) return (EditText) v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                EditText found = firstEditText(g.getChildAt(i));
                if (found != null) return found;
            }
        }
        return null;
    }

    public TextView getButton(int which) {
        if (which == BUTTON_POSITIVE) return posView;
        if (which == BUTTON_NEGATIVE) return negView;
        if (which == BUTTON_NEUTRAL) return neuView;
        return null;
    }

    @Override
    public void show() {
        super.show();
        Window w = getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT);
            w.setGravity(Gravity.CENTER);
            w.setDimAmount(0.35f);
            w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                    | WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
            setCanceledOnTouchOutside(true);
            EditText field = firstEditText(contentBox);
            if (field != null) {
                field.setFocusableInTouchMode(true);
                field.requestFocus();
                final EditText target = field;
                contentBox.postDelayed(() -> {
                    InputMethodManager imm = (InputMethodManager) getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
                    if (imm != null) imm.showSoftInput(target, InputMethodManager.SHOW_IMPLICIT);
                }, 180);
            }
        }
    }

    public static class Builder {

        private final Context ctx;
        private String title, message;
        private View customView;
        private CharSequence[] items;
        private int checkedIndex = -1;
        private DialogInterface.OnClickListener itemsListener;
        private String posText, negText, neuText;
        private DialogInterface.OnClickListener posL, negL, neuL;
        private boolean cancelable = true;

        public Builder(Context ctx) { this.ctx = ctx; }

        public Builder setTitle(CharSequence t) { title = t == null ? null : t.toString(); return this; }
        public Builder setMessage(CharSequence m) { message = m == null ? null : m.toString(); return this; }
        public Builder setView(View v) { customView = v; return this; }
        public Builder setItems(CharSequence[] list, DialogInterface.OnClickListener l) { items = list; itemsListener = l; return this; }
        public Builder setSingleChoiceItems(CharSequence[] list, int checked, DialogInterface.OnClickListener l) {
            items = list; checkedIndex = checked; itemsListener = l; return this;
        }
        public Builder setPositiveButton(CharSequence t, DialogInterface.OnClickListener l) { posText = String.valueOf(t); posL = l; return this; }
        public Builder setNegativeButton(CharSequence t, DialogInterface.OnClickListener l) { negText = String.valueOf(t); negL = l; return this; }
        public Builder setNeutralButton(CharSequence t, DialogInterface.OnClickListener l) { neuText = String.valueOf(t); neuL = l; return this; }
        public Builder setCancelable(boolean c) { cancelable = c; return this; }
        public Builder setCanceledOnTouchOutside(boolean c) { cancelable = c; return this; }

        public AlertDialog create() {
            final LinearLayout card = new LinearLayout(ctx);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackground(Ui.shape(Ui.WHITE, Ui.dp(ctx, 22)));
            card.setPadding(0, Ui.dp(ctx, 18), 0, 0);

            int pad = Ui.dp(ctx, 20);

            if (title != null && title.length() > 0) {
                TextView t = new TextView(ctx);
                t.setText(title);
                t.setTextSize(17);
                t.setTypeface(null, android.graphics.Typeface.BOLD);
                t.setTextColor(Ui.INK);
                t.setGravity(Gravity.CENTER);
                t.setPadding(pad, 0, pad, Ui.dp(ctx, 6));
                card.addView(t);
            }
            if (message != null && message.length() > 0) {
                TextView m = new TextView(ctx);
                m.setText(message);
                m.setTextSize(13.5f);
                m.setTextColor(Ui.MUTED);
                m.setLineSpacing(Ui.dp(ctx, 3), 1f);
                m.setPadding(pad, 0, pad, Ui.dp(ctx, 6));
                card.addView(m);
            }

            final AlertDialog dlg = new AlertDialog(ctx, card);

            if (customView != null) {
                LinearLayout wrap = new LinearLayout(ctx);
                wrap.setOrientation(LinearLayout.VERTICAL);
                wrap.setPadding(pad, Ui.dp(ctx, 8), pad, 0);
                wrap.addView(customView, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                card.addView(wrap);
            }

            if (items != null) {
                ScrollView sc = new ScrollView(ctx);
                LinearLayout list = new LinearLayout(ctx);
                list.setOrientation(LinearLayout.VERTICAL);
                list.setPadding(Ui.dp(ctx, 8), Ui.dp(ctx, 6), Ui.dp(ctx, 8), 0);
                for (int i = 0; i < items.length; i++) {
                    final int index = i;
                    TextView row = new TextView(ctx);
                    row.setText(items[i]);
                    row.setTextSize(15);
                    row.setTextColor(Ui.INK);
                    row.setPadding(Ui.dp(ctx, 12), Ui.dp(ctx, 13), Ui.dp(ctx, 12), Ui.dp(ctx, 13));
                    row.setBackground(Ui.ripple(Ui.WHITE, Ui.dp(ctx, 12)));
                    row.setOnClickListener(v -> {
                        dlg.dismiss();
                        if (itemsListener != null) itemsListener.onClick(dlg, index);
                    });
                    if (i == checkedIndex) {
                        row.setTextColor(Ui.GREEN);
                        row.setTypeface(null, android.graphics.Typeface.BOLD);
                    }
                    list.addView(row);
                }
                sc.addView(list);
                card.addView(sc, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            }

            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.END);
            row.setPadding(Ui.dp(ctx, 8), Ui.dp(ctx, 8), Ui.dp(ctx, 10), Ui.dp(ctx, 8));

            View divider = new View(ctx);
            divider.setBackgroundColor(Ui.LINE);
            LinearLayout outer = new LinearLayout(ctx);
            outer.setOrientation(LinearLayout.VERTICAL);
            outer.addView(divider, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1));
            outer.addView(row);
            card.addView(outer);

            TextView neu = button(dlg, neuText, neuL, Ui.MUTED, false);
            TextView neg = button(dlg, negText, negL, Ui.GREEN, false);
            TextView pos = button(dlg, posText, posL, Ui.GREEN, true);
            if (neu != null) row.addView(neu);
            if (neg != null) row.addView(neg);
            if (pos != null) row.addView(pos);
            dlg.posView = pos;
            dlg.negView = neg;
            dlg.neuView = neu;

            if (!cancelable) card.setFocusable(false);
            dlg.setCancelable(cancelable);
            dlg.setContentView(card, new ViewGroup.LayoutParams(
                    (int) (ctx.getResources().getDisplayMetrics().widthPixels * 0.84f),
                    ViewGroup.LayoutParams.WRAP_CONTENT));
            return dlg;
        }

        private TextView button(final AlertDialog dlg, String text, final DialogInterface.OnClickListener l,
                                int color, boolean primary) {
            if (text == null) return null;
            TextView b = new TextView(ctx);
            b.setText(text);
            b.setTextSize(15);
            b.setTextColor(color);
            b.setPadding(Ui.dp(ctx, 14), Ui.dp(ctx, 9), Ui.dp(ctx, 14), Ui.dp(ctx, 9));
            if (primary) b.setTypeface(null, android.graphics.Typeface.BOLD);
            b.setBackground(Ui.ripple(Ui.WHITE, Ui.dp(ctx, 12)));
            b.setOnClickListener(v -> {
                dlg.dismiss();
                if (l != null) l.onClick(dlg, primary ? BUTTON_POSITIVE : BUTTON_NEGATIVE);
            });
            return b;
        }

        public AlertDialog show() {
            AlertDialog d = create();
            d.show();
            return d;
        }
    }
}