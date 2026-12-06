package com.ovo.chats;

/** 本地“标记未读”，只作用于本机会话列表的小红点 */
public final class Unread {
    public static boolean has(String convKey) {
        return App.prefs().getBoolean("unread_" + convKey, false);
    }
    public static void mark(String convKey, boolean on) {
        App.prefs().edit().putBoolean("unread_" + convKey, on).apply();
    }
}
