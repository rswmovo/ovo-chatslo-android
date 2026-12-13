package com.ovo.chats;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

/** 群资料本地缓存：进群即预取，打开群资料时直接读缓存，后台再刷新 */
public final class GroupCache {
    private static final Map<Integer, JSONObject> DATA = new HashMap<>();
    private static final Map<Integer, Long> AT = new HashMap<>();
    private static final Map<Integer, Boolean> LOADING = new HashMap<>();
    private static final long TTL = 5 * 60 * 1000L;

    private GroupCache() {}

    public static JSONObject get(int gid) {
        if (gid <= 0) return null;
        Long at = AT.get(gid);
        if (at == null) return null;
        if (System.currentTimeMillis() - at > TTL) return null;
        return DATA.get(gid);
    }

    public static JSONObject getAny(int gid) {
        return gid <= 0 ? null : DATA.get(gid);
    }

    public static synchronized void prefetch(final int gid) {
        if (gid <= 0) return;
        if (get(gid) != null) return;
        if (LOADING.containsKey(gid)) return;
        LOADING.put(gid, true);
        Api.get("/group_info?gid=" + gid, (json, error) -> {
            LOADING.remove(gid);
            if (error != null) return;
            JSONObject g = Api.obj(json, "group");
            if (g == null) return;
            put(gid, g);
        });
    }

    /** 群资料拉回来后回调一次，方便界面重画群主标 */
    public static volatile Runnable onLoaded;

    public static void put(int gid, JSONObject group) {
        if (gid <= 0 || group == null) return;
        DATA.put(gid, group);
        AT.put(gid, System.currentTimeMillis());
        Runnable r = onLoaded;
        if (r != null) r.run();
    }

    /** 我在这个群里的角色：持久化，群资料没回来时也能亮群主标 */
    public static void setMyRole(Context c, int gid, String role) {
        if (c == null || gid <= 0 || role == null || role.isEmpty()) return;
        prefs(c).edit().putString("role_" + gid, role).apply();
    }

    public static String myRole(Context c, int gid) {
        if (c == null || gid <= 0) return "";
        return prefs(c).getString("role_" + gid, "");
    }

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences("ovo_group_role", Context.MODE_PRIVATE);
    }

    public static void clear(int gid) {
        DATA.remove(gid);
        AT.remove(gid);
    }
}