package com.ovo.chats;

import android.content.Context;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/** 内置 PHP 解释器（纯 C，编成 libovophp.so）的 Java 门面 */
final class PhpBridge {

    static boolean ready = false;
    private static String loadError = "";

    static {
        try {
            System.loadLibrary("ovophp");
            ready = true;
        } catch (Throwable t) {
            ready = false;
            loadError = t.getClass().getSimpleName() + "：" + t.getMessage();
        }
    }

    static String loadError() { return loadError; }

    /* 由 C 侧回调，curl / file_get_contents(http) 走这里 */
    static String httpFetch(String url, String post, String ctype, String extra) {
        try {
            HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(15000);
            c.setReadTimeout(25000);
            c.setInstanceFollowRedirects(true);
            c.setRequestProperty("User-Agent", "OVO-AI-PHP/1.0 (Android)");
            if (ctype != null && !ctype.isEmpty()) c.setRequestProperty("Content-Type", ctype);
            if (extra != null && !extra.isEmpty()) {
                for (String line : extra.split("\n")) {
                    int i = line.indexOf(':');
                    if (i > 0) c.setRequestProperty(line.substring(0, i).trim(), line.substring(i + 1).trim());
                }
            }
            if (post != null && !post.isEmpty()) {
                c.setRequestMethod("POST");
                c.setDoOutput(true);
                OutputStream os = c.getOutputStream();
                os.write(post.getBytes("UTF-8"));
                os.close();
            }
            InputStream is = c.getResponseCode() >= 400 ? c.getErrorStream() : c.getInputStream();
            if (is == null) return "";
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = is.read(buf)) > 0) bo.write(buf, 0, n);
            is.close();
            c.disconnect();
            return new String(bo.toByteArray(), "UTF-8");
        } catch (Throwable t) {
            return null;
        }
    }

    static native String[] nativeRun(byte[] src, String query, byte[] post, String ctype,
                                     String cookie, String root, String path, String method);

    /** 跑一段 PHP 源码，返回 {正文, 额外响应头} */
    static String[] run(String code, String query, byte[] post, String ctype,
                        String cookie, String root, String path, String method) {
        if (!ready) return new String[]{"<h3>PHP 引擎没加载起来</h3><p>" + loadError + "</p>", ""};
        try {
            byte[] src = (code == null ? "" : code).getBytes("UTF-8");
            String[] r = nativeRun(src, query == null ? "" : query, post, ctype == null ? "" : ctype,
                    cookie == null ? "" : cookie, root == null ? "" : root,
                    path == null ? "" : path, method == null ? "GET" : method);
            if (r == null) return new String[]{"", ""};
            return r;
        } catch (Throwable t) {
            return new String[]{"<h3>PHP 跑了但出错了</h3><p>" + t + "</p>", ""};
        }
    }

    /** 直接跑一个 .php 文件 */
    static String[] runFile(File f, String query, byte[] post, String ctype,
                            String cookie, String root, String method) {
        try {
            if (f == null || !f.exists()) return new String[]{"", ""};
            FileInputStream in = new FileInputStream(f);
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
            in.close();
            String src = new String(bo.toByteArray(), "UTF-8");
            String rel = f.getAbsolutePath();
            if (root != null && rel.startsWith(root)) {
                rel = rel.substring(root.length());
                if (rel.startsWith("/")) rel = rel.substring(1);
            }
            return run(src, query, post, ctype, cookie, root, rel, method);
        } catch (Throwable t) {
            return new String[]{"<h3>读脚本失败</h3><p>" + t + "</p>", ""};
        }
    }

    static File siteRoot(Context c) {
        File d = c == null ? null : c.getExternalFilesDir(null);
        if (d == null && c != null) d = c.getFilesDir();
        if (d == null) d = new File("/data/local/tmp");
        File s = new File(d, "site");
        if (!s.exists()) s.mkdirs();
        File up = new File(s, "uploads");
        if (!up.exists()) up.mkdirs();
        return s;
    }
}
