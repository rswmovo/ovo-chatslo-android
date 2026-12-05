package com.ovo.chats;

import android.content.Context;
import android.content.SharedPreferences;

/** 好友备注：本地保存，key 为对方 uid */
public final class Remarks {
    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences("ovo_remarks", Context.MODE_PRIVATE);
    }

    public static String get(Context c, int uid, String fallback) {
        if (uid <= 0) return fallback;
        String value = prefs(c).getString("u" + uid, "");
        return value == null || value.trim().isEmpty() ? fallback : value;
    }

    public static String raw(Context c, int uid) {
        if (uid <= 0) return "";
        String value = prefs(c).getString("u" + uid, "");
        return value == null ? "" : value;
    }

    public static void set(Context c, int uid, String remark) {
        if (uid <= 0) return;
        SharedPreferences.Editor e = prefs(c).edit();
        String value = remark == null ? "" : remark.trim();
        if (value.isEmpty()) e.remove("u" + uid); else e.putString("u" + uid, value);
        e.apply();
    }
}