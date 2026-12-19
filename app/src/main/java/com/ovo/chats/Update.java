package com.ovo.chats;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/** 从 GitHub Release 获取最新版本，下载并安装更新包 */
public final class Update {
    public static final String REPO = "rswmovo/ovo-chatslo-android";
    public static final String API = "https://api.github.com/repos/" + REPO + "/releases/latest";
    private static final String UA = "ovo-chatslo-android/" + Config.VERSION;
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    public interface Checker { void done(JSONObject release, String error); }
    public interface Progress { void on(long done, long total); }
    public interface Downloader { void done(File apk, String error); }

    private Update() {}

    public static void check(final Checker cb) {
        new Thread(() -> {
            JSONObject release = null;
            String error = null;
            HttpURLConnection c = null;
            try {
                c = (HttpURLConnection) new URL(API).openConnection();
                c.setConnectTimeout(12000);
                c.setReadTimeout(12000);
                c.setRequestProperty("User-Agent", UA);
                c.setRequestProperty("Accept", "application/vnd.github+json");
                int code = c.getResponseCode();
                if (code != 200) { error = "服务器返回 " + code; }
                else {
                    String body = read(c.getInputStream());
                    release = new JSONObject(body);
                }
            } catch (Exception e) {
                error = e.getClass().getSimpleName();
            } finally {
                if (c != null) c.disconnect();
            }
            final JSONObject r = release;
            final String e2 = error;
            MAIN.post(() -> cb.done(r, e2));
        }).start();
    }

    public static String tag(JSONObject release) {
        if (release == null) return "";
        String t = release.optString("tag_name", "").trim();
        if (t.startsWith("v") || t.startsWith("V")) t = t.substring(1);
        return t;
    }

    public static String apkUrl(JSONObject release) {
        if (release == null) return "";
        JSONArray assets = release.optJSONArray("assets");
        if (assets == null) return "";
        for (int i = 0; i < assets.length(); i++) {
            JSONObject a = assets.optJSONObject(i);
            if (a == null) continue;
            String name = a.optString("name", "").toLowerCase();
            if (name.endsWith(".apk")) return a.optString("browser_download_url", "");
        }
        return "";
    }

    public static boolean isNewer(String remote, String local) {
        if (remote == null || remote.isEmpty()) return false;
        String[] a = remote.split("\\.");
        String[] b = (local == null || local.isEmpty() ? "0" : local).split("\\.");
        for (int i = 0; i < Math.max(a.length, b.length); i++) {
            int x = i < a.length ? num(a[i]) : 0;
            int y = i < b.length ? num(b[i]) : 0;
            if (x != y) return x > y;
        }
        return false;
    }

    private static int num(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch >= '0' && ch <= '9') sb.append(ch); else break;
        }
        try { return sb.length() == 0 ? 0 : Integer.parseInt(sb.toString()); }
        catch (Exception e) { return 0; }
    }

    public static void download(Context ctx, String url, Progress p, Downloader cb) {
        /* 没连 Wi-Fi 走移动数据时，切到多段并行，把速度拉满 */
        if (NetSpeed.isCellular(ctx)) {
            TurboDownload.run(ctx.getApplicationContext(), url, p, cb);
            return;
        }
        downloadSingle(ctx, url, p, cb);
    }

    public static void downloadSingle(Context ctx, String url, Progress p, Downloader cb) {
        final Context app = ctx.getApplicationContext();
        new Thread(() -> {
            File out = null;
            String error = null;
            HttpURLConnection c = null;
            InputStream in = null;
            FileOutputStream fos = null;
            try {
                File dir = new File(app.getExternalFilesDir(null), "update");
                if (!dir.exists()) dir.mkdirs();
                out = new File(dir, "ovo-chatslo.apk");
                if (out.exists()) out.delete();
                c = (HttpURLConnection) new URL(url).openConnection();
                c.setInstanceFollowRedirects(true);
                c.setConnectTimeout(15000);
                c.setReadTimeout(30000);
                c.setRequestProperty("User-Agent", UA);
                int code = c.getResponseCode();
                if (code != 200) throw new RuntimeException("HTTP " + code);
                long total = c.getContentLength();
                in = c.getInputStream();
                fos = new FileOutputStream(out);
                byte[] buf = new byte[16384];
                long done = 0;
                int n;
                while ((n = in.read(buf)) > 0) {
                    fos.write(buf, 0, n);
                    done += n;
                    final long d = done, t = total;
                    if (p != null) MAIN.post(() -> p.on(d, t));
                }
                fos.flush();
                fos.close();
                fos = null;
                /* 半截包装不上，先在这里拦住 */
                long got = out.length();
                if (total > 0 && got != total) {
                    throw new RuntimeException("下载不完整 " + (got / 1024) + "KB / " + (total / 1024) + "KB");
                }
                try (java.io.RandomAccessFile raf = new java.io.RandomAccessFile(out, "r")) {
                    int b1 = raf.read(), b2 = raf.read();
                    if (b1 != 'P' || b2 != 'K') throw new RuntimeException("文件不是有效的安装包");
                }
            } catch (Exception e) {
                error = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            } finally {
                try { if (fos != null) fos.close(); } catch (Exception ignored) {}
                try { if (in != null) in.close(); } catch (Exception ignored) {}
                if (c != null) c.disconnect();
            }
            final File f = out;
            final String er = error;
            MAIN.post(() -> cb.done(er == null ? f : null, er));
        }).start();
    }

    public static void install(Activity act, File apk) {
        if (apk == null || !apk.exists()) {
            ToastCompat.show(act, "安装包不存在");
            return;
        }
        if (Build.VERSION.SDK_INT >= 26 && !act.getPackageManager().canRequestPackageInstalls()) {
            ToastCompat.show(act, "请允许 ovo-chatslo 安装未知应用，然后返回重试");
            try {
                Intent i = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:" + act.getPackageName()));
                act.startActivity(i);
            } catch (Exception e) {
                ToastCompat.show(act, "请手动在系统设置里开启");
            }
            return;
        }
        ApkProvider.pending = apk.getAbsolutePath();
        Intent i = new Intent(Intent.ACTION_VIEW);
        i.setDataAndType(Uri.parse("content://" + ApkProvider.AUTHORITY + "/apk"), "application/vnd.android.package-archive");
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            act.startActivity(i);
        } catch (Exception e) {
            ToastCompat.show(act, "没有找到系统安装器");
        }
    }

    /** 每次启动都检查，发现新版本用应用内弹窗提示 */
    public static void checkQuiet(final Activity act) {
        check((release, error) -> {
            if (error != null || release == null || act.isFinishing()) return;
            final String tag = tag(release);
            if (!isNewer(tag, Config.VERSION)) return;
            final String url = apkUrl(release);
            if (url.isEmpty()) return;
            if (act.isFinishing()) return;
            UpdateDialog.show(act, tag, url, true, release.optString("body", ""));
        });
    }

    static String read(InputStream in) throws Exception {
        java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
        return new String(bos.toByteArray(), "UTF-8");
    }
}