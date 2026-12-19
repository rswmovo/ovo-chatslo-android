package com.ovo.chats;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import java.io.File;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 超音速下载：
 * 1. 按文件大小决定分段数（4~12 段），每段一条连接并行拉；
 * 2. 直连 + 两个 GitHub 加速镜像轮转，失败自动换镜像重试；
 * 3. 512KB 缓冲，断点续传，完成后校验字节数与 zip 头。
 */
public final class TurboDownload {

    private static final int MIN_SEGMENTS = 4;
    private static final int MAX_SEGMENTS = 12;
    private static final long SEG_TARGET = 256 * 1024;
    private static final int BUF = 512 * 1024;
    private static final int MAX_TRIES = 3;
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

                final List<String> mirrors = mirrorsFor(url);
                long total = probeTotal(mirrors);
                if (total <= 0) throw new RuntimeException("服务器不支持分段下载");
                writeParallel(mirrors, target, total, progress);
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

    /** 直连在前，镜像在后；非 GitHub 地址就只用直连 */
    private static List<String> mirrorsFor(String url) {
        List<String> list = new ArrayList<>();
        list.add(url);
        if (url.contains("github.com") || url.contains("githubusercontent.com")) {
            list.add("https://ghfast.top/" + url);
            list.add("https://gh-proxy.com/" + url);
        }
        return list;
    }

    /** 先问一句文件多大、支不支持 Range */
    private static long probeTotal(List<String> mirrors) {
        for (String url : mirrors) {
            HttpURLConnection c = null;
            try {
                c = open(url);
                c.setRequestProperty("Range", "bytes=0-0");
                int code = c.getResponseCode();
                if (code != 206) continue;
                String cr = c.getHeaderField("Content-Range");
                if (cr == null) continue;
                int slash = cr.lastIndexOf('/');
                if (slash < 0) continue;
                return Long.parseLong(cr.substring(slash + 1).trim());
            } catch (Exception ignored) {
            } finally {
                if (c != null) c.disconnect();
            }
        }
        return -1;
    }

    private static HttpURLConnection open(String url) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setInstanceFollowRedirects(true);
        c.setConnectTimeout(12000);
        c.setReadTimeout(20000);
        c.setUseCaches(false);
        c.setRequestProperty("User-Agent", UA);
        c.setRequestProperty("Accept-Encoding", "identity");
        c.setRequestProperty("Connection", "keep-alive");
        return c;
    }

    private static void writeParallel(List<String> mirrors, File out, final long total,
                                      final Update.Progress progress) throws Exception {
        try (RandomAccessFile stub = new RandomAccessFile(out, "rw")) {
            stub.setLength(total);
        }

        int segCount = (int) (total / SEG_TARGET);
        segCount = Math.max(MIN_SEGMENTS, Math.min(MAX_SEGMENTS, segCount));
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
                while (attempt < MAX_TRIES && !failed.get()) {
                    /* 每次尝试换一个镜像，直连优先 */
                    String url = mirrors.get((idx + attempt) % mirrors.size());
                    attempt++;
                    HttpURLConnection c = null;
                    InputStream in = null;
                    RandomAccessFile raf = null;
                    try {
                        long from = start + seg[idx].get();
                        if (from > end) return;
                        c = open(url);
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
                            if (pos + n > end + 1) n = (int) (end + 1 - pos);
                            raf.write(buf, 0, n);
                            pos += n;
                            seg[idx].addAndGet(n);
                            if (pos > end) break;
                            if (progress != null) {
                                long now = System.currentTimeMillis();
                                if (now - lastPost[0] > 100) {
                                    lastPost[0] = now;
                                    long sum = 0;
                                    for (AtomicLong a : seg) sum += a.get();
                                    final long d = Math.min(sum, total);
                                    MAIN.post(() -> progress.on(d, total));
                                }
                            }
                        }
                        if (pos > end) return;
                        throw new RuntimeException("连接中断");
                    } catch (Exception e) {
                        if (attempt >= MAX_TRIES) {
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
