package com.ovo.chats;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.JSONObject;

/** 投币：点金币投一枚，金币飞进箱子，最多 10 枚 */
public class CoinTip {
    public interface Done { void run(int total, int left); }

    public static void show(final Context context, final JSONObject moment, final Done done) {
        final String mid = moment == null ? "" : moment.optString("id", "");
        if (mid.isEmpty()) { ToastCompat.show(context, "这条视频信息缺失"); return; }
        /* 面板先出，余额随后补：避免点完要等网络才弹 */
        final int[] balance = {App.coinsCache};
        final boolean[] infinite = {App.coinsInfinite || App.myId() == 1};
        final TextView[] balanceView = {null};
        final int[] limitArr = {infinite[0] ? 10 : Math.min(10, Math.max(0, Math.max(balance[0], 0)))};
        build(context, moment, mid, balance, infinite, balanceView, limitArr, done);
        /* 主页已经拿过余额就直接用，不再走网络 */
        if (App.coinsCache >= 0) return;
        Api.get("/coin_my", (json, error) -> {
            if (json == null) return;
            App.setCoins(json.optInt("coins", 0), json.optBoolean("infinite", false) || App.myId() == 1);
            balance[0] = App.coinsCache;
            infinite[0] = App.coinsInfinite;
            limitArr[0] = infinite[0] ? 10 : Math.min(10, Math.max(0, balance[0]));
            if (balanceView[0] != null) {
                balanceView[0].setText(infinite[0] ? "硬币 ∞" : ("硬币 " + balance[0]));
            }
        });
    }

    private static void buzz(Context c) {
        try {
            Vibrator v = (Vibrator) c.getSystemService(Context.VIBRATOR_SERVICE);
            if (v == null || !v.hasVibrator()) return;
            if (Build.VERSION.SDK_INT >= 26) v.vibrate(VibrationEffect.createOneShot(14, VibrationEffect.DEFAULT_AMPLITUDE));
            else v.vibrate(14);
        } catch (Exception ignored) {}
    }

    private static void build(final Context context, final JSONObject moment, final String mid,
                              final int[] balance, final boolean[] infinite, final TextView[] balanceView,
                              final int[] limitArr, final Done done) {
        final Dialog dialog = new Dialog(context);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        final FrameLayout root = new FrameLayout(context);
        root.setBackgroundColor(0x66000000);

        final LinearLayout card = Ui.column(context);
        card.setBackground(Ui.shape(Ui.WHITE, Ui.dp(context, 26)));
        card.setPadding(Ui.dp(context, 20), Ui.dp(context, 18), Ui.dp(context, 20), Ui.dp(context, 16));
        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        clp.leftMargin = Ui.dp(context, 24); clp.rightMargin = Ui.dp(context, 24);
        root.addView(card, clp);

        // 顶部：标题 + 余额
        LinearLayout head = Ui.row(context);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(coinIcon(context, 22), Ui.lp(Ui.dp(context, 22), Ui.dp(context, 22)));
        TextView title = Ui.title(context, "投币支持", 17);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        tlp.leftMargin = Ui.dp(context, 8);
        head.addView(title, tlp);
        TextView balLabel = Ui.text(context, "硬币 …", 12, Ui.MUTED, false);
        balanceView[0] = balLabel;
        head.addView(balLabel);
        card.addView(head);

        // 舞台：左金币，右箱子
        final FrameLayout stage = new FrameLayout(context);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(context, 172));
        slp.topMargin = Ui.dp(context, 8);
        card.addView(stage, slp);

        final TextView box = Ui.text(context, "📦", 54, Ui.INK, false);
        box.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(Ui.dp(context, 92), Ui.dp(context, 92));
        blp.gravity = Gravity.END | Gravity.CENTER_VERTICAL;
        blp.rightMargin = Ui.dp(context, 6);
        stage.addView(box, blp);

        final FrameLayout coinStage = new FrameLayout(context);
        coinStage.setBackground(Ui.shape(0xFFFFF4DC, Ui.dp(context, 44)));
        FrameLayout.LayoutParams cslp = new FrameLayout.LayoutParams(Ui.dp(context, 88), Ui.dp(context, 88));
        cslp.gravity = Gravity.START | Gravity.CENTER_VERTICAL;
        cslp.leftMargin = Ui.dp(context, 10);
        stage.addView(coinStage, cslp);

        final View coin = coinIcon(context, 76);
        coin.setClickable(false);
        coinStage.addView(coin, new FrameLayout.LayoutParams(-1, -1));

        final TextView hint = Ui.text(context, "点金币，投一枚", 11, Ui.MUTED, false);
        hint.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams hlp = new FrameLayout.LayoutParams(-1, -2);
        hlp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        stage.addView(hint, hlp);

        // 已投数量
        final TextView counted = Ui.text(context, "已投 0 个硬币", 13.5f, Ui.INK, true);
        counted.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(-1, -2);
        nlp.topMargin = Ui.dp(context, 2);
        card.addView(counted, nlp);

        final int[] picked = {0};

        // 按钮
        LinearLayout btns = Ui.row(context);
        btns.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams brp = new LinearLayout.LayoutParams(-1, -2);
        brp.topMargin = Ui.dp(context, 14);
        card.addView(btns, brp);

        TextView cancel = Ui.text(context, "取消", 14, Ui.MUTED, true);
        cancel.setGravity(Gravity.CENTER);
        cancel.setBackground(Ui.ripple(Ui.SOFT, Ui.dp(context, 18)));
        btns.addView(cancel, Ui.lp(Ui.dp(context, 88), Ui.dp(context, 44)));
        cancel.setOnClickListener(v -> dialog.dismiss());

        final TextView submit = Ui.text(context, "确认投币", 14, Color.WHITE, true);
        submit.setGravity(Gravity.CENTER);
        submit.setBackground(Ui.ripple(Ui.GREEN, Ui.dp(context, 18)));
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(0, Ui.dp(context, 44), 1f);
        subLp.leftMargin = Ui.dp(context, 10);
        btns.addView(submit, subLp);
        submit.setAlpha(0.45f);

        final Runnable refresh = () -> {
            counted.setText("已投 " + picked[0] + " 个硬币");
            submit.setText(picked[0] > 0 ? ("确认投币 " + picked[0] + " 枚") : "确认投币");
            submit.setAlpha(picked[0] > 0 ? 1f : 0.45f);
        };

        View.OnClickListener drop = v -> {
            int limit = limitArr[0];
            if (balance[0] == 0 && !infinite[0]) { ToastCompat.show(context, "还没有硬币，每天签到可以领 1 枚"); return; }
            if (picked[0] >= 10) { ToastCompat.show(context, "一次最多投 10 枚"); return; }
            if (!infinite[0] && balance[0] > 0 && picked[0] >= limit) { ToastCompat.show(context, "硬币不够，明天签到再来"); return; }
            picked[0]++;
            buzz(context);
            hint.setText(picked[0] >= 10 ? "已投满 10 枚" : "再来一枚");
            refresh.run();
            fly(root, coin, box, context);
        };
        coin.setOnClickListener(drop);
        coinStage.setOnClickListener(drop);

        final String upAvatar = avatarOf(moment);
        submit.setOnClickListener(v -> {
            final int n = picked[0];
            if (n <= 0) { ToastCompat.show(context, "先点金币投一枚"); return; }
            submit.setEnabled(false);
            submit.setText("投币中…");
            hint.setText("正在提交…");
            hint.setTextColor(Ui.MUTED);

            final boolean[] animDone = {false};
            final boolean[] resultDone = {false};
            final boolean[] success = {false};
            final boolean[] settled = {false};
            final int[] totalV = {0};
            final int[] leftV = {0};
            final String[] failMsg = {""};

            final Runnable finish = new Runnable() {
                @Override public void run() {
                    if (settled[0] || !animDone[0] || !resultDone[0]) return;
                    settled[0] = true;
                    if (success[0]) {
                        hint.setText("投币成功");
                        hint.setTextColor(Ui.GREEN_DARK);
                        ToastCompat.show(context, "投币成功，已投 " + n + " 枚");
                        if (done != null) done.run(totalV[0], leftV[0]);
                    } else {
                        ToastCompat.show(context, failMsg[0].isEmpty() ? "投币失败，硬币没扣" : failMsg[0]);
                    }
                    if (dialog.isShowing()) dialog.dismiss();
                }
            };

            playSuccess(dialog, card, coinStage, coin, box, context, upAvatar, () -> {
                animDone[0] = true;
                finish.run();
            });

            /* 4 秒拿不到结果也要给个说法，不能一直“投币中” */
            hint.postDelayed(() -> {
                if (resultDone[0]) return;
                resultDone[0] = true;
                failMsg[0] = "网络慢，结果未知，稍后看视频上的硬币数";
                finish.run();
            }, 4000);

            JSONObject body = new JSONObject();
            try { body.put("moment_id", mid); body.put("count", n); } catch (Exception ignored) {}
            Api.post("/coin_tip", body, (json, error) -> {
                if (resultDone[0]) return;
                resultDone[0] = true;
                if (error != null) {
                    failMsg[0] = error;
                } else if (json == null || !Api.ok(json)) {
                    failMsg[0] = Api.error(json, "投币失败");
                } else {
                    success[0] = true;
                    totalV[0] = json.optInt("total", 0);
                    leftV[0] = json.optInt("coins", 0);
                    try { moment.put("coins", totalV[0]); } catch (Exception ignored) {}
                    App.setCoins(leftV[0], infinite[0]);
                }
                finish.run();
            });
        });

        root.setOnClickListener(v -> dialog.dismiss());
        card.setOnClickListener(v -> { });

        dialog.setContentView(root);
        Window w = dialog.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        }
        dialog.show();
    }


    /** 自己画的硬币：金色圆 + 内圈 + ¥，不依赖图标字体 */
    public static View coinIcon(Context c, int sizeDp) {
        int size = Ui.dp(c, sizeDp);
        FrameLayout box = new FrameLayout(c);
        android.graphics.drawable.GradientDrawable outer = new android.graphics.drawable.GradientDrawable();
        outer.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        outer.setColor(0xFFF7C948);
        outer.setStroke(Math.max(2, size / 22), 0xFFD89B1C);
        box.setBackground(outer);
        View ring = new View(c);
        android.graphics.drawable.GradientDrawable inner = new android.graphics.drawable.GradientDrawable();
        inner.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        inner.setColor(0x00000000);
        inner.setStroke(Math.max(1, size / 40), 0x66B57A0A);
        ring.setBackground(inner);
        int inset = Math.max(4, size / 8);
        FrameLayout.LayoutParams rlp = new FrameLayout.LayoutParams(-1, -1);
        rlp.setMargins(inset, inset, inset, inset);
        box.addView(ring, rlp);
        TextView mark = new TextView(c);
        mark.setText("¥");
        mark.setTextColor(0xFF8A5B08);
        mark.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        mark.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, size * 0.46f);
        mark.setGravity(Gravity.CENTER);
        mark.setIncludeFontPadding(false);
        box.addView(mark, new FrameLayout.LayoutParams(-1, -1));
        return box;
    }

    private static String lastInitial = "OVO".substring(0, 1);

    /**
     * UP 主头像：视频号头像（vaccount）→ author 头像（排除官方号 id=1）→ 本地头像表。
     * 都取不到就返回空，由调用方画名字首字，绝不回落到官方号（UID 1）头像。
     */
    private static String avatarOf(JSONObject moment) {
        if (moment == null) return "";
        String name = Api.str(moment, "author_name", "");
        JSONObject vaccount = Api.obj(moment, "vaccount");
        String url = vaccount == null ? "" : Api.str(vaccount, "avatar", "");
        JSONObject author = Api.obj(moment, "author");
        if (author != null) {
            if (name.isEmpty()) name = Api.str(author, "name", "");
            if (url.isEmpty()) {
                String avatar = Api.str(author, "avatar", "");
                int authorId = author.optInt("id", 0);
                if (!avatar.isEmpty() && authorId != 1) url = avatar;
            }
        }
        if (url.isEmpty()) url = Avatars.of(moment.optInt("user_id", moment.optInt("uid", 0)));
        lastInitial = name.isEmpty() ? "OVO".substring(0, 1) : name.substring(0, 1);
        return url;
    }

    /**
     * 投币成功：硬币原地淡出、头像淡入（同一位置替换），
     * 箱子飞进头像，头像左上角冒出 😍，最后整块面板慢慢消散。
     */
    private static void playSuccess(final Dialog dialog, final LinearLayout card, final FrameLayout coinStage,
                                    final View coin, final View box, Context c, String avatarUrl, final Runnable onEnd) {
        final int size = coinStage.getWidth() > 0 ? coinStage.getWidth() : Ui.dp(c, 88);

        final CircleImageView avatar = new CircleImageView(c);
        avatar.setBackground(Ui.shape(0xFFE7DEFF, Ui.dp(c, 44)));
        avatar.setAlpha(0f);
        avatar.setScaleX(0.85f);
        avatar.setScaleY(0.85f);
        coinStage.addView(avatar, new FrameLayout.LayoutParams(-1, -1));
        if (avatarUrl != null && !avatarUrl.isEmpty()) ImageLoader.load(avatarUrl, avatar);
        else {
            TextView initial = Ui.text(c, lastInitial, 20, Color.WHITE, true);
            initial.setGravity(Gravity.CENTER);
            coinStage.addView(initial, new FrameLayout.LayoutParams(-1, -1));
        }

        coin.animate().alpha(0f).scaleX(0.7f).scaleY(0.7f).setDuration(220).start();
        avatar.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(260).setStartDelay(120).start();

        // 箱子从右边飞进头像
        try {
            int[] a = new int[2], b = new int[2], r = new int[2];
            box.getLocationInWindow(a);
            coinStage.getLocationInWindow(b);
            card.getLocationInWindow(r);

            final TextView pack = Ui.text(c, "📦", 24, Ui.INK, false);
            pack.setGravity(Gravity.CENTER);
            int ps = Ui.dp(c, 42);
            pack.setLayoutParams(new FrameLayout.LayoutParams(ps, ps));
            pack.setX(a[0] - r[0] + (box.getWidth() - ps) / 2f);
            pack.setY(a[1] - r[1] + (box.getHeight() - ps) / 2f);
            card.addView(pack);

            float endX = b[0] - r[0] + (size - ps) / 2f;
            float endY = b[1] - r[1] + (size - ps) / 2f;
            pack.animate().x(endX).y(endY).scaleX(0.45f).scaleY(0.45f).alpha(0.25f)
                    .setDuration(460).setStartDelay(200)
                    .setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator())
                    .withEndAction(() -> {
                        card.removeView(pack);
                        popLike(card, coinStage, c);
                        card.animate().alpha(0.45f).setDuration(600).setStartDelay(400)
                                .withEndAction(() -> { if (onEnd != null) onEnd.run(); }).start();
                    }).start();
        } catch (Exception ignored) {}
    }

    /** 头像左上角冒一个 😍 */
    private static void popLike(LinearLayout card, FrameLayout coinStage, Context c) {
        try {
            final TextView like = Ui.text(c, "😍", 14, Ui.INK, false);
            like.setGravity(Gravity.CENTER);
            int ls = Ui.dp(c, 26);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(ls, ls);
            int[] stageLoc = new int[2], cardLoc = new int[2];
            coinStage.getLocationInWindow(stageLoc);
            card.getLocationInWindow(cardLoc);
            lp.leftMargin = stageLoc[0] - cardLoc[0] - Ui.dp(c, 4);
            lp.topMargin = stageLoc[1] - cardLoc[1] - Ui.dp(c, 10);
            like.setLayoutParams(lp);
            like.setAlpha(0f);
            like.setScaleX(0.4f);
            like.setScaleY(0.4f);
            card.addView(like);
            like.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(240)
                    .setInterpolator(new OvershootInterpolator()).start();
        } catch (Exception ignored) {}
    }

    /** 金币从左边飞进右边的箱子 */
    private static void fly(final FrameLayout root, View from, View to, Context c) {
        try {
            int[] a = new int[2], b = new int[2], r = new int[2];
            from.getLocationInWindow(a);
            to.getLocationInWindow(b);
            root.getLocationInWindow(r);

            final TextView flying = MIcon.make(c, "paid", 22, 0xFFE0A32E);
            flying.setGravity(Gravity.CENTER);
            int size = Ui.dp(c, 30);
            flying.setLayoutParams(new FrameLayout.LayoutParams(size, size));
            flying.setX(a[0] - r[0] + (from.getWidth() - size) / 2f);
            flying.setY(a[1] - r[1] + (from.getHeight() - size) / 2f);
            flying.setAlpha(0.95f);
            root.addView(flying);

            float endX = b[0] - r[0] + to.getWidth() / 2f - size / 2f;
            float endY = b[1] - r[1] + to.getHeight() / 2f - size / 2f;

            flying.animate()
                    .x(endX)
                    .y(endY)
                    .scaleX(0.45f)
                    .scaleY(0.45f)
                    .alpha(0.15f)
                    .setDuration(430)
                    .setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator())
                    .withEndAction(() -> {
                        root.removeView(flying);
                        to.animate().scaleX(1.14f).scaleY(1.14f).setDuration(110)
                                .withEndAction(() -> to.animate().scaleX(1f).scaleY(1f)
                                        .setInterpolator(new OvershootInterpolator()).setDuration(180).start())
                                .start();
                    })
                    .start();
        } catch (Exception ignored) {}
    }
}