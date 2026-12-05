package com.ovo.chats;

import android.app.Activity;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.WebView;

public final class WebGate {

    private static boolean warming = false;

    public interface Callback {
        void onReady(boolean ok);
    }

    private WebGate() {
    }

    public static String cookie() {
        try {
            String c = CookieManager.getInstance().getCookie(Config.ORIGIN);
            return c == null ? "" : c;
        } catch (Exception e) {
            return "";
        }
    }

    public static void ensure(Context ctx, Callback cb) {
        if (!cookie().isEmpty()) {
            cb.onReady(true);
            return;
        }
        if (warming) {
            cb.onReady(false);
            return;
        }
        if (!(ctx instanceof Activity)) {
            cb.onReady(false);
            return;
        }
        final Activity act = (Activity) ctx;
        warming = true;
        final Handler h = new Handler(Looper.getMainLooper());
        final WebView wv = new WebView(act);
        try {
            wv.getSettings().setJavaScriptEnabled(true);
            wv.getSettings().setDomStorageEnabled(true);
            wv.getSettings().setUserAgentString("Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120 Mobile Safari/537.36");
        } catch (Exception ignored) {
        }
        wv.setVisibility(View.GONE);
        try {
            ((ViewGroup) act.getWindow().getDecorView()).addView(wv, 0, 0);
        } catch (Exception ignored) {
        }
        final int[] ticks = {0};
        final Runnable[] poll = new Runnable[1];
        poll[0] = () -> {
            ticks[0]++;
            boolean ok = !cookie().isEmpty();
            if (ok || ticks[0] > 40) {
                warming = false;
                try {
                    ((ViewGroup) act.getWindow().getDecorView()).removeView(wv);
                    wv.destroy();
                } catch (Exception ignored) {
                }
                cb.onReady(ok);
                return;
            }
            h.postDelayed(poll[0], 250);
        };
        try {
            wv.loadUrl(Config.ORIGIN + "/0.php/api/health");
        } catch (Exception ignored) {
        }
        h.postDelayed(poll[0], 600);
    }
}
