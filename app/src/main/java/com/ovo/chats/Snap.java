package com.ovo.chats;

import android.content.Context;
import android.content.SharedPreferences;

/** 列表快照缓存：进软件先读它，再去服务器核对，有变化再重画 */
public final class Snap {

    private static SharedPreferences sp() {
        return App.get().getSharedPreferences("snap", Context.MODE_PRIVATE);
    }

    private Snap() {}

    public static String get(String key) {
        try { return sp().getString(key, null); } catch (Exception e) { return null; }
    }

    public static void put(String key, String json) {
        try { sp().edit().putString(key, json).apply(); } catch (Exception ignored) {}
    }

    /** 内容一样就不写、不重画；不一样才写并返回 true */
    public static boolean changed(String key, String json) {
        if (json == null) return false;
        String old = get(key);
        if (json.equals(old)) return false;
        put(key, json);
        return true;
    }
}