package com.ovo.chats;

import org.json.JSONArray;
import org.json.JSONObject;

import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 评论/消息里只带 user_id，头像得靠 uid → avatar 映射补齐（与 iOS 的 people 表同源） */
public final class Avatars {
    private static final Map<Integer, String> BY_ID = new HashMap<>();
    private static boolean loading = false;
    private static boolean loaded = false;
    /** 头像表每变一次 +1，聊天页把它塞进渲染签名，头像补齐后自动重画 */
    private static int version = 0;
    private static final java.util.List<Runnable> WAITERS = new java.util.ArrayList<>();

    public static int version() { return version; }
    public static boolean loaded() { return loaded; }

    /** 等 /users 回来一次：就绪了立刻跑，否则排队，加载完统一在主线程回调 */
    public static void whenReady(Runnable r) {
        if (loaded) { r.run(); return; }
        WAITERS.add(r);
        ensure();
    }

    private Avatars() {}

    public static String of(int uid) {
        if (uid <= 0) return "";
        ensure();
        String url = BY_ID.get(uid);
        return url == null ? "" : url;
    }

    public static void put(int uid, String avatar) {
        if (uid > 0 && avatar != null && !avatar.trim().isEmpty()) {
            String old = BY_ID.put(uid, avatar.trim());
            if (old == null || !old.equals(avatar.trim())) version++;
        }
    }

    /** 冷启动先把上次落盘的 uid→头像 灌进来，头像立刻有，再后台补 */
    public static void preload() {
        try {
            SharedPreferences p = App.prefs();
            String raw = p.getString("avatars_cache", "");
            if (!raw.isEmpty()) {
                JSONObject json = new JSONObject(raw);
                java.util.Iterator<String> keys = json.keys();
                while (keys.hasNext()) {
                    String k = keys.next();
                    try { put(Integer.parseInt(k), json.optString(k, "")); } catch (Exception ignored) {}
                }
            }
        } catch (Exception ignored) {}
    }

    public static void saveCache() {
        try {
            JSONObject json = new JSONObject();
            for (Map.Entry<Integer, String> e : BY_ID.entrySet()) json.put(String.valueOf(e.getKey()), e.getValue());
            App.prefs().edit().putString("avatars_cache", json.toString()).apply();
        } catch (Exception ignored) {}
    }

    /** 启动预热：缓存里的头像先全部预取，再拉 /users 补新的 */
    public static List<String> cachedUrls() {
        return new ArrayList<>(BY_ID.values());
    }

    public static void ensure() {
        if (loaded || loading) return;
        loading = true;
        Api.get("/users", (json, error) -> {
            loading = false;
            if (json == null) return;
            JSONArray arr = json.optJSONArray("users");
            if (arr != null) {
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject u = arr.optJSONObject(i);
                    if (u != null) put(u.optInt("id", 0), u.optString("avatar", ""));
                }
            }
            loaded = true;
            version++;
            saveCache();
            final java.util.List<Runnable> waiters = new java.util.ArrayList<>(WAITERS);
            WAITERS.clear();
            if (!waiters.isEmpty()) {
                new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
                    for (Runnable r : waiters) {
                        try { r.run(); } catch (Exception ignored) {}
                    }
                });
            }
        });
    }
}