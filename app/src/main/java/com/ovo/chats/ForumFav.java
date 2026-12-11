package com.ovo.chats;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

/** 帖子收藏：本地保存，服务器不参与 */
public class ForumFav {

    private static final String KEY = "forum_fav";

    private static JSONArray raw(Context c) {
        try { return new JSONArray(App.prefs().getString(KEY, "[]")); } catch (Exception e) { return new JSONArray(); }
    }

    public static boolean has(Context c, int pid) {
        JSONArray arr = raw(c);
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o != null && o.optInt("id", 0) == pid) return true;
        }
        return false;
    }

    /** 返回收藏后的状态 */
    public static boolean toggle(Context c, JSONObject post) {
        int pid = post.optInt("id", 0);
        if (pid <= 0) return false;
        JSONArray arr = raw(c);
        JSONArray next = new JSONArray();
        boolean removed = false;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            if (o.optInt("id", 0) == pid) { removed = true; continue; }
            next.put(o);
        }
        if (!removed) next.put(post);
        App.prefs().edit().putString(KEY, next.toString()).apply();
        return !removed;
    }

    public static JSONArray list(Context c) { return raw(c); }

    public static int count(Context c) { return raw(c).length(); }
}