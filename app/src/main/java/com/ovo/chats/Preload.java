package com.ovo.chats;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** 启动预热：先吃本地缓存，再后台核对，避免每次进来都等一轮网络 */
public final class Preload {
    private static boolean started = false;

    private Preload() {}

    public static void start() {
        if (started || App.token.isEmpty()) return;
        started = true;
        /* 1. 自己的头像、名字、积分：缓存里已经有了，先把头像拉出来 */
        String ownAvatar = App.user.optString("avatar", "");
        if (!ownAvatar.isEmpty()) ImageLoader.prefetch(ownAvatar);
        /* 2. 缓存里的所有头像先过一遍（磁盘命中直接返回，不会发请求） */
        List<String> cached = Avatars.cachedUrls();
        ImageLoader.prefetch(cached, 80);
        /* 3. 好友列表：先用落盘缓存渲染，再拉新的核对 */
        Avatars.ensure();
        new Thread(() -> {
            String raw = App.prefs().getString("friends_cache", "");
            if (!raw.isEmpty()) {
                try {
                    JSONArray arr = new JSONArray(raw);
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject u = arr.optJSONObject(i);
                        if (u == null) continue;
                        Avatars.put(u.optInt("id", 0), u.optString("avatar", ""));
                        String av = u.optString("avatar", "");
                        if (!av.isEmpty()) ImageLoader.prefetch(av);
                    }
                } catch (Exception ignored) {}
            }
            Api.get("/friends", (json, error) -> {
                if (json == null) return;
                JSONArray arr = Api.arr(json, "friends");
                App.prefs().edit().putString("friends_cache", arr.toString()).apply();
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject u = arr.optJSONObject(i);
                    if (u == null) continue;
                    Avatars.put(u.optInt("id", 0), u.optString("avatar", ""));
                    String av = u.optString("avatar", "");
                    if (!av.isEmpty()) ImageLoader.prefetch(av);
                }
                Avatars.saveCache();
            });
        }).start();
        /* 4. 自己的资料：后台核对名字/头像/积分，变了写回本地 */
        int uid = App.myId();
        if (uid > 0) {
            Api.get("/profile?id=" + uid, (json, error) -> {
                if (json == null) return;
                JSONObject u = json.optJSONObject("user");
                if (u == null) return;
                try {
                    if (u.has("name")) App.user.put("name", u.optString("name", App.user.optString("name", "")));
                    if (u.has("avatar")) {
                        String av = u.optString("avatar", "");
                        App.user.put("avatar", av);
                        if (!av.isEmpty()) ImageLoader.prefetch(av);
                    }
                    App.prefs().edit().putString("user", App.user.toString()).apply();
                    if (u.has("coins")) App.setCoins(u.optInt("coins", 0), u.optBoolean("coin_infinite", false));
                } catch (Exception ignored) {}
            });
        }
    }
}
