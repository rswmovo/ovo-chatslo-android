package com.ovo.chats;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import java.io.File;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 超音速下载：把安装包切成多段并行拉，移动数据下把速度拉到极限。
 * 每段独立重试并从断点续传，全部完成后校验长度与 zip 头。
 */
public final class TurboDownload {

    private static final int SEGMENTS = 6;
    private static final int BUF = 256 * 1024;
    private static final String UA = "ovo-chatslo-android/" + Config.VERSION;
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private TurboDownload() {}

    public static void run(final Context app, final String url, final Update.Progress progress,
                           final Update.Downloader done) {
        new Thread(() -> {
            File target = null;
            String error = null;
            try {
                File dir = new File(app.getExternalFilesDir(null), "update");
                if (!dir.exists()) dir.mkdirs();
                target = new File(dir, "ovo-chatslo.apk");
                if (target.exists()) target.delete();

                long total = probeTotal(url);
                if (total <= 0) throw new RuntimeException("服务器不支持分段下载");
                writeParallel(url, target, total, progress);
                long got = target.length();
                if (got != total) throw new RuntimeException("下载不完整 " + got + "/" + total);
                try (RandomAccessFile raf = new RandomAccessFile(target, "r")) {
                    int b1 = raf.read(), b2 = raf.read();
                    if (b1 != 'P' || b2 != 'K') throw new RuntimeException("文件不是有效的安装包");
                }
            } catch (Exception e) {
                error = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            }
            final File f = target;
            final String er = error;
            MAIN.post(() -> done.done(er == null ? f : null, er));
        }, "ovo-turbo").start();
    }

    /** 先问一句文件多大、支不支持 Range */
    private static long probeTotal(String url) {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setInstanceFollowRedirects(true);
            c.setConnectTimeout(15000);
            c.setReadTimeout(15000);
            c.setRequestProperty("User-Agent", UA);
            c.setRequestProperty("Range", "bytes=0-0");
            int code = c.getResponseCode();
            if (code != 206) return -1;
            String cr = c.getHeaderField("Content-Range");
            if (cr == null) return -1;
            int slash = cr.lastIndexOf('/');
            if (slash < 0) return -1;
            return Long.parseLong(cr.substring(slash + 1).trim());
        } catch (Exception e) {
            return -1;
        } finally {
            if (c != null) c.disconnect();
        }
    }

    private static void writeParallel(final String url, File out, final long total,
                                      final Update.Progress progress) throws Exception {
        try (RandomAccessFile stub = new RandomAccessFile(out, "rw")) {
            stub.setLength(total);
        }

        final int segCount = SEGMENTS;
        final long each = (total + segCount - 1) / segCount;
        final AtomicLong[] seg = new AtomicLong[segCount];
        for (int i = 0; i < segCount; i++) seg[i] = new AtomicLong(0);

        final AtomicBoolean failed = new AtomicBoolean(false);
        final String[] failMsg = new String[1];
        final long[] lastPost = new long[1];

        Thread[] pool = new Thread[segCount];
        for (int i = 0; i < segCount; i++) {
            final int idx = i;
            final long start = i * each;
            final long end = Math.min(total - 1, start + each - 1);
            if (start > end) { pool[i] = null; continue; }
            pool[i] = new Thread(() -> {
                int attempt = 0;
                while (attempt < 4 && !failed.get()) {
                    attempt++;
                    HttpURLConnection c = null;
                    InputStream in = null;
                    RandomAccessFile raf = null;
                    try {
                        long from = start + seg[idx].get();
                        if (from > end) return;
                        c = (HttpURLConnection) new URL(url).openConnection();
                        c.setInstanceFollowRedirects(true);
                        c.setConnectTimeout(15000);
                        c.setReadTimeout(30000);
                        c.setRequestProperty("User-Agent", UA);
                        c.setRequestProperty("Range", "bytes=" + from + "-" + end);
                        if (c.getResponseCode() != 206) throw new RuntimeException("HTTP " + c.getResponseCode());
                        in = c.getInputStream();
                        raf = new RandomAccessFile(out, "rw");
                        raf.seek(from);
                        byte[] buf = new byte[BUF];
                        long pos = from;
                        int n;
                        while ((n = in.read(buf)) > 0) {
                            if (failed.get()) return;
                            raf.write(buf, 0, n);
                            pos += n;
                            seg[idx].addAndGet(n);
                            if (pos > end) break;
                            if (progress != null) {
                                long now = System.currentTimeMillis();
                                if (now - lastPost[0] > 120) {
                                    lastPost[0] = now;
                                    long sum = 0;
                                    for (AtomicLong a : seg) sum += a.get();
                                    final long d = Math.min(sum, total);
                                    MAIN.post(() -> progress.on(d, total));
                                }
                            }
                        }
                        if (pos > end) return;
                    } catch (Exception e) {
                        if (attempt >= 4) {
                            failed.set(true);
                            failMsg[0] = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
                        }
                    } finally {
                        try { if (raf != null) raf.close(); } catch (Exception ignored) {}
                        try { if (in != null) in.close(); } catch (Exception ignored) {}
                        if (c != null) c.disconnect();
                    }
                }
            }, "ovo-turbo-" + i);
            pool[i].start();
        }
        for (Thread t : pool) { if (t != null) t.join(); }
        if (failed.get()) throw new RuntimeException(failMsg[0] == null ? "分段下载失败" : failMsg[0]);
        if (progress != null) MAIN.post(() -> progress.on(total, total));
    }
}
