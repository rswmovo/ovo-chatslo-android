package com.ovo.chats;

import android.os.Handler;
import android.os.Looper;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class Api {
    public interface Callback { void onResult(JSONObject json, String error); }
    private static final String[] BASES = {Config.API_BASE, Config.ORIGIN + "/0.php"};
    /* 发送要抢线程：池子放大，长轮询单独一组，别把发消息堵在排队里 */
    private static final ExecutorService POOL = Executors.newFixedThreadPool(8);
    private static final ExecutorService STREAM_POOL = Executors.newFixedThreadPool(2);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    public static final String CLIENT_KEY = Config.CLIENT_KEY;

    private Api() {}

    /** 平台分享码：首次请求靠它换 cookie，之后一并带上最稳 */
    public static String withShare(String url) {
        if (url == null || url.isEmpty() || url.contains("sharecode=")) return url;
        if (!url.startsWith(Config.ORIGIN)) return url;
        return url + (url.contains("?") ? "&" : "?") + "sharecode=" + Config.SHARE_CODE;
    }

    public static void get(String path, Callback cb) { request("GET", path, null, cb); }
    public static void post(String path, JSONObject body, Callback cb) { request("POST", path, body == null ? new JSONObject() : body, cb); }

    private static void request(String method, String path, JSONObject body, Callback cb) {
        if (App.guest) {
            MAIN.post(() -> cb.onResult(null, "游客模式下不能使用网络功能"));
            return;
        }
        POOL.execute(() -> {
            String lastError = "网络连接失败";
            for (String base : BASES) {
                HttpURLConnection conn = null;
                try {
                    URL url = new URL(withShare(base + path));
                    conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod(method);
                    conn.setConnectTimeout(12000);
                    conn.setReadTimeout(40000);
                    conn.setRequestProperty("Accept", "application/json");
                    conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120 Mobile Safari/537.36");
                    conn.setRequestProperty("Referer", Config.ORIGIN + "/");
                    String ck = WebGate.cookie();
                    if (!ck.isEmpty()) conn.setRequestProperty("Cookie", ck);
                    conn.setRequestProperty("X-OVO-Client", CLIENT_KEY);
                    if (!App.token.isEmpty()) conn.setRequestProperty("X-Token", App.token);
                    if ("POST".equals(method)) {
                        conn.setDoOutput(true);
                        conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                        byte[] data = body.toString().getBytes(StandardCharsets.UTF_8);
                        try (DataOutputStream out = new DataOutputStream(conn.getOutputStream())) { out.write(data); }
                    }
                    int code = conn.getResponseCode();
                    InputStream stream = code >= 400 ? conn.getErrorStream() : conn.getInputStream();
                    StringBuilder sb = new StringBuilder();
                    if (stream != null) {
                        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                            String line;
                            while ((line = reader.readLine()) != null) sb.append(line);
                        }
                    }
                    String text = sb.toString();
                    JSONObject json = null;
                    if (!text.isEmpty()) {
                        try { json = new JSONObject(text); } catch (Exception ignored) {}
                    }
                    if (json != null) {
                        JSONObject normalized = normalize(json);
                        MAIN.post(() -> cb.onResult(normalized, null));
                        return;
                    }
                    if (text.startsWith("<") || text.contains("requires Javascript")) {
                        lastError = "服务器需要浏览器验证，请稍后重试";
                    } else {
                        lastError = "服务器返回异常 (HTTP " + code + ")";
                    }
                } catch (Exception e) {
                    lastError = e.getMessage() == null ? "网络连接失败" : e.getMessage();
                } finally {
                    if (conn != null) conn.disconnect();
                }
            }
            final String msg = lastError;
            MAIN.post(() -> cb.onResult(null, msg));
        });
    }

    private static JSONObject normalize(JSONObject in) {
        try {
            if (!in.has("ok")) {
                if (in.has("code")) in.put("ok", in.optInt("code") == 0);
                else if (in.has("success")) in.put("ok", in.optBoolean("success"));
                else if (in.optJSONObject("data") != null) in.put("ok", true);
            }
            JSONObject data = in.optJSONObject("data");
            if (data != null) {
                if (!in.has("token") && data.has("token")) in.put("token", data.opt("token"));
                if (!in.has("user") && data.optJSONObject("user") != null) in.put("user", data.optJSONObject("user"));
            }
        } catch (Exception ignored) {}
        return in;
    }

    public static boolean ok(JSONObject json) {
        return json != null && json.optBoolean("ok", !json.has("error"));
    }

    public static String error(JSONObject json, String fallback) {
        if (json == null) return fallback;
        String e = json.optString("error", "");
        if (e.isEmpty()) e = json.optString("message", "");
        return e.isEmpty() ? fallback : e;
    }

    /** 服务端按 Content-Type 判定类型，octet-stream 会被直接拒绝 */
    private static String mimeOf(String fileName) {
        String n = fileName == null ? "" : fileName.toLowerCase();
        if (n.endsWith(".png")) return "image/png";
        if (n.endsWith(".gif")) return "image/gif";
        if (n.endsWith(".webp")) return "image/webp";
        if (n.endsWith(".heic")) return "image/heic";
        if (n.endsWith(".jpg") || n.endsWith(".jpeg")) return "image/jpeg";
        if (n.endsWith(".mov")) return "video/quicktime";
        if (n.endsWith(".m4v")) return "video/x-m4v";
        if (n.endsWith(".mp4")) return "video/mp4";
        if (n.endsWith(".webm")) return "video/webm";
        if (n.endsWith(".mp3")) return "audio/mpeg";
        if (n.endsWith(".m4a")) return "audio/mp4";
        if (n.endsWith(".wav")) return "audio/wav";
        if (n.endsWith(".gif")) return "image/gif";
        return "application/octet-stream";
    }

    public static void upload(File file, Callback cb) {
        if (App.guest) { cb.onResult(null, "游客模式下不能上传"); return; }
        POOL.execute(() -> {
            String boundary = "OVO" + System.currentTimeMillis();
            HttpURLConnection conn = null;
            try {
                URL url = new URL(withShare(BASES[0] + "/upload"));
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setDoOutput(true);
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(60000);
                conn.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);
                conn.setRequestProperty("X-OVO-Client", CLIENT_KEY);
                conn.setRequestProperty("Referer", Config.ORIGIN + "/");
                    String ck = WebGate.cookie();
                    if (!ck.isEmpty()) conn.setRequestProperty("Cookie", ck);
                if (!App.token.isEmpty()) conn.setRequestProperty("X-Token", App.token);
                DataOutputStream out = new DataOutputStream(conn.getOutputStream());
                String name = file.getName();
                out.writeBytes("--" + boundary + "\r\n");
                out.writeBytes("Content-Disposition: form-data; name=\"file\"; filename=\"" + name + "\"\r\n");
                out.writeBytes("Content-Type: " + mimeOf(name) + "\r\n\r\n");
                try (FileInputStream in = new FileInputStream(file)) {
                    byte[] buf = new byte[8192]; int n;
                    while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                }
                out.writeBytes("\r\n--" + boundary + "--\r\n");
                out.flush(); out.close();
                int code = conn.getResponseCode();
                InputStream stream = code >= 400 ? conn.getErrorStream() : conn.getInputStream();
                StringBuilder sb = new StringBuilder();
                try (BufferedReader r = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                    String line; while ((line = r.readLine()) != null) sb.append(line);
                }
                JSONObject json = new JSONObject(sb.toString());
                JSONObject normalized = normalize(json);
                MAIN.post(() -> cb.onResult(normalized, null));
            } catch (Exception e) {
                final String msg = e.getMessage() == null ? "上传失败" : e.getMessage();
                MAIN.post(() -> cb.onResult(null, msg));
            } finally { if (conn != null) conn.disconnect(); }
        });
    }

    /** 消息长轮询：/stream?mode=poll&fast=1&cursor=N，读超时压到 12 秒 */
    public static void stream(final String cursor, final Callback cb) {
        if (App.guest) { MAIN.post(() -> cb.onResult(null, "guest")); return; }
        STREAM_POOL.execute(() -> {
            String lastError = "网络连接失败";
            for (String base : BASES) {
                HttpURLConnection conn = null;
                try {
                    URL url = new URL(withShare(base + "/stream?mode=poll&fast=1&cursor=" + cursor));
                    conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("GET");
                    conn.setConnectTimeout(8000);
                    conn.setReadTimeout(12000);
                    conn.setRequestProperty("Accept", "application/json");
                    conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120 Mobile Safari/537.36");
                    conn.setRequestProperty("Referer", Config.ORIGIN + "/");
                    String ck = WebGate.cookie();
                    if (!ck.isEmpty()) conn.setRequestProperty("Cookie", ck);
                    conn.setRequestProperty("X-OVO-Client", CLIENT_KEY);
                    if (!App.token.isEmpty()) conn.setRequestProperty("X-Token", App.token);
                    int code = conn.getResponseCode();
                    InputStream stream = code >= 400 ? conn.getErrorStream() : conn.getInputStream();
                    StringBuilder sb = new StringBuilder();
                    if (stream != null) {
                        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                            String line;
                            while ((line = reader.readLine()) != null) sb.append(line);
                        }
                    }
                    String text = sb.toString();
                    if (text.startsWith("{")) {
                        JSONObject json = new JSONObject(text);
                        JSONObject normalized = normalize(json);
                        MAIN.post(() -> cb.onResult(normalized, null));
                        return;
                    }
                    lastError = "服务器返回异常 (HTTP " + code + ")";
                } catch (Exception e) {
                    lastError = e.getMessage() == null ? "网络连接失败" : e.getMessage();
                } finally {
                    if (conn != null) conn.disconnect();
                }
            }
            final String msg = lastError;
            MAIN.post(() -> cb.onResult(null, msg));
        });
    }

    /** 需要带 Cookie/Referer 才能取到的媒体，先落到缓存再本地播放 */
    public static String lastDownloadError = "";

    public static void download(final String absoluteUrl, final java.io.File out, final DownloadCallback cb) {
        lastDownloadError = "";
        POOL.execute(() -> {
            boolean ok = false;
            HttpURLConnection conn = null;
            try {
                conn = (HttpURLConnection) new URL(withShare(absoluteUrl)).openConnection();
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(60000);
                conn.setRequestProperty("User-Agent", "Mozilla/5.0 (iPhone; CPU iPhone OS 16_0 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/16.0 Mobile/15E148 Safari/604.1");
                String ck = WebGate.cookie();
                if (!ck.isEmpty()) conn.setRequestProperty("Cookie", ck);
                if (!App.token.isEmpty()) conn.setRequestProperty("X-Token", App.token);
                int code = conn.getResponseCode();
                if (code != 200) {
                    lastDownloadError = "服务器返回 HTTP " + code;
                    java.io.InputStream err = conn.getErrorStream();
                    if (err != null) try { err.close(); } catch (Exception ignored) {}
                    MAIN.post(() -> cb.onDone(false, out));
                    return;
                }
                java.io.InputStream in = conn.getInputStream();
                java.io.File parent = out.getParentFile();
                if (parent != null && !parent.exists()) parent.mkdirs();
                java.io.FileOutputStream fos = new java.io.FileOutputStream(out);
                byte[] buf = new byte[65536];
                int n;
                while ((n = in.read(buf)) > 0) fos.write(buf, 0, n);
                fos.flush(); fos.close(); in.close();
                ok = out.length() > 0;
            } catch (Exception e) {
                ok = false;
                if (lastDownloadError.isEmpty()) lastDownloadError = e.getMessage() == null ? "网络错误" : e.getMessage();
            } finally {
                if (conn != null) conn.disconnect();
            }
            final boolean done = ok;
            MAIN.post(() -> cb.onDone(done, out));
        });
    }

    public interface DownloadCallback { void onDone(boolean ok, java.io.File file); }

    public static String str(JSONObject o, String key, String def) {
        if (o == null) return def;
        String s = o.optString(key, def);
        return s == null ? def : s;
    }
    public static int integer(JSONObject o, String key, int def) { return o == null ? def : o.optInt(key, def); }
    public static JSONObject obj(JSONObject o, String key) { return o == null ? null : o.optJSONObject(key); }
    public static JSONArray arr(JSONObject o, String key) { return o == null ? new JSONArray() : o.optJSONArray(key); }
    public static JSONArray arrOr(JSONArray a) { return a == null ? new JSONArray() : a; }
}
