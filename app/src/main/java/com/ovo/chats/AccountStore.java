package com.ovo.chats;

import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;

/** 多账号：本地保留多份登录态，切换时写回 token / user */
public class AccountStore {
    private static final String KEY = "accounts";

    public static JSONArray list() {
        try {
            String raw = App.prefs().getString(KEY, "[]");
            return new JSONArray(raw == null || raw.isEmpty() ? "[]" : raw);
        } catch (Exception e) { return new JSONArray(); }
    }

    private static void write(JSONArray arr) {
        App.prefs().edit().putString(KEY, arr.toString()).apply();
    }

    /** 登录成功后登记当前账号 */
    public static void remember() {
        if (App.token == null || App.token.isEmpty()) return;
        JSONArray arr = list();
        JSONObject entry = new JSONObject();
        try {
            entry.put("token", App.token);
            entry.put("uid", App.myId());
            entry.put("name", App.myName());
        } catch (Exception ignored) {}
        JSONArray out = new JSONArray();
        boolean hit = false;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject one = arr.optJSONObject(i);
            if (one == null) continue;
            if (!hit && App.token.equals(one.optString("token"))) { out.put(entry); hit = true; }
            else out.put(one);
        }
        if (!hit) {
            JSONArray withNew = new JSONArray();
            withNew.put(entry);
            for (int i = 0; i < out.length(); i++) withNew.put(out.opt(i));
            out = withNew;
        }
        write(out);
    }

    public static void activate(String token) {
        JSONArray arr = list();
        for (int i = 0; i < arr.length(); i++) {
            JSONObject one = arr.optJSONObject(i);
            if (one == null || !token.equals(one.optString("token"))) continue;
            JSONObject user = new JSONObject();
            try {
                user.put("id", one.optInt("uid", 0));
                user.put("name", one.optString("name", ""));
            } catch (Exception ignored) {}
            App.saveSession(token, user);
            return;
        }
    }

    public static void remove(String token) {
        JSONArray arr = list();
        JSONArray out = new JSONArray();
        for (int i = 0; i < arr.length(); i++) {
            JSONObject one = arr.optJSONObject(i);
            if (one == null) continue;
            if (token.equals(one.optString("token"))) continue;
            out.put(one);
        }
        write(out);
    }
}
