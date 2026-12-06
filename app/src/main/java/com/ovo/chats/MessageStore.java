package com.ovo.chats;

import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public final class MessageStore {
    private static final SharedPreferences P = App.prefs();

    private MessageStore() {}

    public static String key(int peer, int gid) { return gid > 0 ? "g" + gid : "u" + peer; }

    public static JSONArray load(int peer, int gid) {
        try { return new JSONArray(P.getString("msgs_" + key(peer, gid), "[]")); }
        catch (Exception e) { return new JSONArray(); }
    }

    public static void save(int peer, int gid, JSONArray list) {
        P.edit().putString("msgs_" + key(peer, gid), list.toString()).apply();
    }

    public static JSONObject append(int peer, int gid, JSONObject msg) {
        JSONArray list = load(peer, gid);
        list.put(msg);
        save(peer, gid, list);
        return msg;
    }

    public static void update(int peer, int gid, String id, JSONObject patch) {
        JSONArray list = load(peer, gid);
        for (int i = 0; i < list.length(); i++) {
            JSONObject m = list.optJSONObject(i);
            if (m != null && id.equals(m.optString("id"))) {
                try {
                    java.util.Iterator<String> it = patch.keys();
                    while (it.hasNext()) { String k = it.next(); m.put(k, patch.opt(k)); }
                } catch (Exception ignored) {}
            }
        }
        save(peer, gid, list);
    }

    public static void remove(int peer, int gid, String id) {
        JSONArray list = load(peer, gid);
        JSONArray out = new JSONArray();
        for (int i = 0; i < list.length(); i++) {
            JSONObject m = list.optJSONObject(i);
            if (m == null || !id.equals(m.optString("id"))) out.put(m);
        }
        save(peer, gid, out);
    }

    public static JSONObject make(String content, String type, boolean mine) {
        JSONObject m = new JSONObject();
        try {
            m.put("id", "local_" + System.currentTimeMillis() + "_" + (int)(Math.random() * 999));
            m.put("content", content == null ? "" : content);
            m.put("type", type == null ? "text" : type);
            m.put("mine", mine);
            m.put("ts", System.currentTimeMillis() / 1000);
            m.put("status", "sending");
            m.put("read", false);
            m.put("edited", false);
            m.put("reactions", new JSONArray());
        } catch (Exception ignored) {}
        return m;
    }

    public static String timeLabel(long ts) {
        if (ts <= 0) return "";
        return new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date(ts * 1000));
    }

    public static String dayLabel(long ts) {
        if (ts <= 0) return "";
        Calendar now = Calendar.getInstance();
        Calendar t = Calendar.getInstance();
        t.setTimeInMillis(ts * 1000);
        String hm = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(t.getTime());
        int a = now.get(Calendar.YEAR) * 1000 + now.get(Calendar.DAY_OF_YEAR);
        int b = t.get(Calendar.YEAR) * 1000 + t.get(Calendar.DAY_OF_YEAR);
        if (a == b) return hm;
        if (a - b == 1) return "昨天 " + hm;
        if (a - b > 1 && a - b < 7) {
            String[] w = {"周日", "周一", "周二", "周三", "周四", "周五", "周六"};
            return w[t.get(Calendar.DAY_OF_WEEK) - 1] + " " + hm;
        }
        return new SimpleDateFormat("M月d日 HH:mm", Locale.getDefault()).format(t.getTime());
    }

    public static void seedIfNeeded() {
        if (P.getBoolean("seeded", false)) return;
        P.edit().putBoolean("seeded", true).apply();
        long now = System.currentTimeMillis() / 1000;
        seed(0, 101, new String[][]{
                {"嗨，我是小风。这个安卓版是原生写的，没有套网页。", "other", "text"},
                {"刚试了下，滑动跟 iOS 一样顺。", "other", "text"},
                {"收到，晚点把群投票和待办也补上。", "me", "text"}
        }, now - 3600);
        seed(0, 102, new String[][]{
                {"新图标做好了，两版绿色。", "other", "text"},
                {"我看看，简约一点那版更稳。", "me", "text"},
                {"好，那就定它。", "other", "text"}
        }, now - 7200);
        seed(9, 0, new String[][]{
                {"@所有人 明天 10:30 产品评审，别迟到。", "other", "text"},
                {"收到", "me", "text"},
                {"投票：下周版本先做聊天还是视频号？", "system", "text"}
        }, now - 10800);
        seed(0, 100, new String[][]{
                {"OVO 安卓原生版已就绪。", "other", "text"}
        }, now - 300);
    }

    private static void seed(int gid, int peer, String[][] rows, long base) {
        JSONArray list = new JSONArray();
        for (int i = 0; i < rows.length; i++) {
            JSONObject m = make(rows[i][0], rows[i][2], "me".equals(rows[i][1]));
            try {
                m.put("id", (gid > 0 ? "gs" : "us") + i + "_" + peer);
                m.put("ts", base + i * 40);
                m.put("status", "sent");
                m.put("read", true);
            } catch (Exception ignored) {}
            list.put(m);
        }
        save(peer, gid, list);
    }

    public static JSONArray demoTimeline(int gid, int peer) { return load(peer, gid); }
}
