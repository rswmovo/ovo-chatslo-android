package com.ovo.chats;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

/** 评论/消息里只带 user_id，头像得靠 uid → avatar 映射补齐（与 iOS 的 people 表同源） */
public final class Avatars {
    private static final Map<Integer, String> BY_ID = new HashMap<>();
    private static boolean loading = false;
    private static boolean loaded = false;

    private Avatars() {}

    public static String of(int uid) {
        if (uid <= 0) return "";
        ensure();
        String url = BY_ID.get(uid);
        return url == null ? "" : url;
    }

    public static void put(int uid, String avatar) {
        if (uid > 0 && avatar != null && !avatar.trim().isEmpty()) BY_ID.put(uid, avatar.trim());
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
        });
    }
}