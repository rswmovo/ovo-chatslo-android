package com.ovo.chats;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

/** 帖子与评论预取缓存：列表点击时就开始拉评论，详情页直接命中 */
public final class ForumCache {
    /** 发帖成功后置位，论坛页下次显示时重新拉列表 */
    public static boolean needReload = false;
    private static final Map<String, JSONObject> POSTS = new HashMap<>();
    private static final Map<String, JSONArray> REPLIES = new HashMap<>();
    private static final Map<String, Long> AT = new HashMap<>();
    private static final Map<String, Boolean> LOADING = new HashMap<>();
    private static final long TTL = 3 * 60 * 1000L;

    private ForumCache() {}

    public static JSONObject post(int id) {
        if (fresh(id)) return POSTS.get(key(id));
        return null;
    }

    public static JSONArray replies(int id) {
        if (fresh(id)) return REPLIES.get(key(id));
        return null;
    }

    public static JSONArray repliesAny(int id) { return REPLIES.get(key(id)); }

    public static void putReplies(int id, JSONArray arr) {
        if (arr == null) return;
        REPLIES.put(key(id), arr);
        AT.put(key(id), System.currentTimeMillis());
    }

    public static void putPost(int id, JSONObject post) {
        if (post == null) return;
        POSTS.put(key(id), post);
    }

    public static void prefetch(final JSONObject post) {
        final int id = post == null ? 0 : post.optInt("id", 0);
        if (id <= 0 || LOADING.containsKey(key(id))) return;
        LOADING.put(key(id), true);
        putPost(id, post);
        try {
            JSONObject body = new JSONObject();
            body.put("id", id);
            body.put("page", 1);
            body.put("size", 50);
            Api.post("/forum_replies", body, (json, error) -> {
                LOADING.remove(key(id));
                if (error != null || json == null) return;
                putReplies(id, json.optJSONArray("replies"));
            });
        } catch (Exception e) {
            LOADING.remove(key(id));
        }
    }

    private static boolean fresh(int id) {
        Long at = AT.get(key(id));
        return at != null && System.currentTimeMillis() - at < TTL;
    }

    private static String key(int id) { return "p" + id; }
}