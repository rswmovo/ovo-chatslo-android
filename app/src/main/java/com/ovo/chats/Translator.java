package com.ovo.chats;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.HashMap;
import java.util.HashSet;

/**
 * 消息翻译。
 * 系统翻译只开放 View 级接口、取不回纯文本，这里直接用在线引擎。
 * 结果按消息 id 缓存在内存里，界面只负责按缓存决定显示原文还是译文。
 */
public final class Translator {

    public interface Callback { void onResult(String text); }

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final HashMap<String, String> CACHE = new HashMap<>();
    private static final HashSet<String> SHOW_ORG = new HashSet<>();
    private static final HashSet<String> BUSY = new HashSet<>();

    private Translator() {}

    public static String cached(String key) { return key == null ? null : CACHE.get(key); }

    public static void put(String key, String text) {
        if (key == null || text == null) return;
        CACHE.put(key, text);
        SHOW_ORG.remove(key);
    }

    /** 正在翻译的消息，气泡里显示转圈 */
    public static boolean isTranslating(String key) { return key != null && BUSY.contains(key); }

    public static void setTranslating(String key, boolean busy) {
        if (key == null) return;
        if (busy) BUSY.add(key); else BUSY.remove(key);
    }

    public static boolean showingOrg(String key) { return key != null && SHOW_ORG.contains(key); }

    public static void setShowOrg(String key, boolean org) {
        if (key == null) return;
        if (org) SHOW_ORG.add(key); else SHOW_ORG.remove(key);
    }

    /** 是否属于英文 / 日文这类需要翻成中文的内容 */
    public static boolean isForeign(String s) {
        if (s == null) return false;
        s = s.trim();
        if (s.length() < 2) return false;
        int han = 0, kana = 0, latin = 0, total = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (!Character.isLetterOrDigit(c)) continue;
            total++;
            if (c >= 0x3040 && c <= 0x30FF) kana++;
            else if (c >= 0x4E00 && c <= 0x9FFF) han++;
            else if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')) latin++;
        }
        if (total == 0) return false;
        if (kana > 0) return true;                       // 有假名就是日文
        if (han > 0 && latin == 0) return false;         // 纯中文
        return latin * 10 >= total * 6;                  // 拉丁字母占大头就是英文
    }

    public static void translate(final String text, final Callback cb) {
        if (text == null || text.trim().isEmpty()) { cb.onResult(null); return; }
        final String src = text.length() > 4000 ? text.substring(0, 4000) : text;
        new Thread(() -> {
            String out = viaGoogle(src);
            if (out == null || out.isEmpty()) out = viaMyMemory(src);
            final String r = out;
            MAIN.post(() -> cb.onResult(r));
        }, "ovo-translate").start();
    }

    /* ---------------- 在线接口 ---------------- */

    private static String viaGoogle(String text) {
        try {
            String q = URLEncoder.encode(text, "UTF-8");
            String url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=zh-CN&dt=t&q=" + q;
            String body = fetch(url);
            if (body == null) return null;
            JSONArray arr = new JSONArray(body);
            JSONArray seg = arr.optJSONArray(0);
            if (seg == null) return null;
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < seg.length(); i++) {
                JSONArray one = seg.optJSONArray(i);
                if (one != null) sb.append(one.optString(0, ""));
            }
            String out = sb.toString().trim();
            return out.isEmpty() ? null : out;
        } catch (Throwable t) {
            return null;
        }
    }

    /** 有假名就是日文 */
    private static boolean looksJapanese(String s) {
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= 0x3040 && c <= 0x30FF) return true;
        }
        return false;
    }

    private static String viaMyMemory(String text) {
        try {
            String q = URLEncoder.encode(text.length() > 500 ? text.substring(0, 500) : text, "UTF-8");
            /* 这个接口不认 auto，必须给明确的源语言 */
            String pair = looksJapanese(text) ? "ja|zh-CN" : "en|zh-CN";
            String url = "https://api.mymemory.translated.net/get?q=" + q + "&langpair=" + pair;
            String body = fetch(url);
            if (body == null) return null;
            JSONObject o = new JSONObject(body);
            JSONObject rd = o.optJSONObject("responseData");
            if (rd == null) return null;
            String out = rd.optString("translatedText", "").trim();
            if (out.isEmpty() || out.startsWith("MYMEMORY WARNING")) return null;
            return out;
        } catch (Throwable t) {
            return null;
        }
    }

    private static String fetch(String url) {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(10000);
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) OVO");
            conn.setRequestProperty("Accept", "application/json,text/plain,*/*");
            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) return null;
            BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
            br.close();
            return sb.toString();
        } catch (Throwable t) {
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }
}
