package com.ovo.chats;

import android.app.Activity;
import android.app.Application;
import android.content.SharedPreferences;
import org.json.JSONObject;

public class App extends Application {
    private static App instance;
    private SharedPreferences prefs;
    public static String token = "";
    public static JSONObject user = new JSONObject();
    public static boolean guest = false;
    /** 硬币余额缓存：-1 表示还没拿到，避免每次开投币面板都等网络 */
    public static int coinsCache = -1;
    public static boolean coinsInfinite = false;
    public static Runnable coinListener = null;

    @Override public void onCreate() {
        super.onCreate();
        instance = this;
        prefs = getSharedPreferences("ovo", MODE_PRIVATE);
        Kawaii.detect(this);
        Ui.applyPalette(prefs.getInt("lg.theme", 0), prefs.getInt("lg.accent", 0xFF6D4CC8));
        token = prefs.getString("token", "");
        guest = prefs.getBoolean("guest", false);
        try { user = new JSONObject(prefs.getString("user", "{}")); } catch (Exception ignored) { user = new JSONObject(); }
        coinsCache = prefs.getInt("coins", -1);
        coinsInfinite = prefs.getBoolean("coins_infinite", false);
        Avatars.preload();          // 上次落盘的 uid→头像先灌进来，冷启动第一帧就有头像
        CrashStore.install(this);
        if (!token.isEmpty() && user.optInt("id", 0) <= 0 && user.optString("name", "").trim().isEmpty()) {
            token = ""; user = new JSONObject();
            prefs.edit().remove("token").remove("user").apply();
        }
    }

    /** 启动后静默检查更新，由 MainActivity 调用 */
    public static void maybeAutoUpdate(Activity act) {
        try { Update.checkQuiet(act); } catch (Exception ignored) {}
    }

    public static void setCoins(int coins, boolean infinite) {
        coinsCache = coins;
        coinsInfinite = infinite;
        prefs().edit().putInt("coins", coins).putBoolean("coins_infinite", infinite).apply();
        Runnable r = coinListener;
        if (r != null) r.run();
    }

    public static App get() { return instance; }
    public static SharedPreferences prefs() { return instance.prefs; }

    public static void saveSession(String t, JSONObject u) {
        token = t == null ? "" : t;
        user = u == null ? new JSONObject() : u;
        guest = false;
        prefs().edit().putString("token", token).putString("user", user.toString()).putBoolean("guest", false).apply();
        Preload.start();
    }

    public static void enterGuest() {
        guest = true;
        token = "";
        prefs().edit().putBoolean("guest", true).apply();
    }

    public static void logout() {
        token = "";
        user = new JSONObject();
        guest = false;
        prefs().edit().remove("token").remove("user").putBoolean("guest", false).apply();
    }

    public static String myName() { return Api.str(user, "name", "我"); }
    public static String myAvatar() { return Api.str(user, "avatar", ""); }
    public static int myId() { return Api.integer(user, "id", 0); }
}
