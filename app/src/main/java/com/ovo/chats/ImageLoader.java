package com.ovo.chats;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.widget.ImageView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ImageLoader {
    private static final LruCache<String, Bitmap> CACHE = new LruCache<>(48);

    /** 清完磁盘缓存后调用：内存里的旧位图一并丢掉，避免显示已删文件的残影 */
    public static void clearMemory() {
        try { CACHE.evictAll(); } catch (Throwable ignored) {}
    }
    private static final ExecutorService POOL = Executors.newFixedThreadPool(4);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    /** 头像落盘缓存：下次冷启动先读本地，不再等网络 */
    private static File diskFile(String key) {
        try {
            Context ctx = App.get();
            if (ctx == null) return null;
            File dir = new File(ctx.getCacheDir(), "img");
            if (!dir.exists()) dir.mkdirs();
            return new File(dir, Integer.toHexString(key.hashCode()));
        } catch (Exception e) { return null; }
    }

    private static Bitmap fromDisk(String key) {
        File f = diskFile(key);
        if (f == null || !f.exists()) return null;
        try { return BitmapFactory.decodeFile(f.getAbsolutePath()); } catch (Exception e) { return null; }
    }

    private static void toDisk(String key, Bitmap bitmap) {
        File f = diskFile(key);
        if (f == null || bitmap == null) return;
        try (FileOutputStream out = new FileOutputStream(f)) {
            bitmap.compress(Bitmap.CompressFormat.WEBP, 82, out);
        } catch (Exception ignored) {}
    }

    /** 只下载进内存 + 磁盘，不绑定任何 View；用于启动预热头像 */
    public static void prefetch(String url) {
        if (url == null || url.trim().isEmpty()) return;
        final String key = Config.mediaUrl(url);
        if (key.isEmpty() || CACHE.get(key) != null) return;
        POOL.execute(() -> {
            if (fromDisk(key) != null) return;
            try {
                HttpURLConnection conn = (HttpURLConnection) new URL(Api.withShare(key)).openConnection();
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(12000);
                conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36");
                conn.setRequestProperty("Referer", Config.ORIGIN + "/");
                if (!App.token.isEmpty()) conn.setRequestProperty("X-Token", App.token);
                Bitmap bmp;
                try (InputStream in = conn.getInputStream()) { bmp = BitmapFactory.decodeStream(in); }
                if (bmp != null) toDisk(key, bmp);
            } catch (Exception ignored) {}
        });
    }

    public static void prefetch(java.util.List<String> urls, int limit) {
        if (urls == null) return;
        int n = 0;
        for (String u : urls) { if (n++ >= limit) break; prefetch(u); }
    }

    public static void load(String url, ImageView view) { load(url, view, null); }

    public static void load(String url, ImageView view, Runnable done) {
        if (url == null || url.trim().isEmpty()) return;
        final String key = Config.mediaUrl(url);
        if (key.isEmpty()) return;
        Bitmap hit = CACHE.get(key);
        if (hit != null) { view.setImageBitmap(hit); if (done != null) MAIN.post(done); return; }
        view.setTag(key);
        POOL.execute(() -> {
            Bitmap cached = fromDisk(key);
            if (cached != null) {
                CACHE.put(key, cached);
                MAIN.post(() -> { if (key.equals(view.getTag())) { view.setImageBitmap(cached); if (done != null) done.run(); } });
                return;
            }
            Bitmap bitmap = null;
            try {
                HttpURLConnection conn = (HttpURLConnection) new URL(Api.withShare(key)).openConnection();
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(12000);
                conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36");
                conn.setRequestProperty("Referer", Config.ORIGIN + "/");
                if (!App.token.isEmpty()) conn.setRequestProperty("X-Token", App.token);
                InputStream in = conn.getInputStream();
                bitmap = BitmapFactory.decodeStream(in);
                in.close();
                if (bitmap != null) { CACHE.put(key, bitmap); toDisk(key, bitmap); }
            } catch (Exception ignored) {}
            final Bitmap b = bitmap;
            MAIN.post(() -> {
                if (b != null && key.equals(view.getTag())) { view.setImageBitmap(b); if (done != null) done.run(); }
            });
        });
    }

    /** 头像做「我的」页封面：取小图再三遍盒模糊，放大后就是一块柔和的底 */
    public static void loadBlurred(String url, final ImageView view) {
        if (url == null || url.trim().isEmpty()) return;
        loadFull(url, bmp -> {
            if (bmp == null) return;
            int w = 56;
            int h = Math.max(1, Math.round(bmp.getHeight() * 56f / Math.max(1, bmp.getWidth())));
            Bitmap small = Bitmap.createScaledBitmap(bmp, w, h, true);
            for (int i = 0; i < 3; i++) boxBlur(small, 3);
            view.setImageBitmap(small);
        });
    }

    private static void boxBlur(Bitmap b, int radius) {
        int w = b.getWidth(), h = b.getHeight();
        int[] px = new int[w * h];
        b.getPixels(px, 0, w, 0, 0, w, h);
        int[] tmp = new int[w * h];
        int div = radius * 2 + 1;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int r = 0, g = 0, bl = 0, n = 0;
                for (int k = -radius; k <= radius; k++) {
                    int xx = Math.min(w - 1, Math.max(0, x + k));
                    int p = px[y * w + xx];
                    r += (p >> 16) & 0xFF; g += (p >> 8) & 0xFF; bl += p & 0xFF; n++;
                }
                tmp[y * w + x] = 0xFF000000 | ((r / n) << 16) | ((g / n) << 8) | (bl / n);
            }
        }
        for (int x = 0; x < w; x++) {
            for (int y = 0; y < h; y++) {
                int r = 0, g = 0, bl = 0, n = 0;
                for (int k = -radius; k <= radius; k++) {
                    int yy = Math.min(h - 1, Math.max(0, y + k));
                    int p = tmp[yy * w + x];
                    r += (p >> 16) & 0xFF; g += (p >> 8) & 0xFF; bl += p & 0xFF; n++;
                }
                px[y * w + x] = 0xFF000000 | ((r / n) << 16) | ((g / n) << 8) | (bl / n);
            }
        }
        b.setPixels(px, 0, w, 0, 0, w, h);
    }

    /** 全屏看图：要原图，不用列表里的小图缓存 */
    public interface BitmapCallback { void done(Bitmap bitmap); }

    public static void loadFull(String url, BitmapCallback callback) {
        if (url == null || url.trim().isEmpty()) { callback.done(null); return; }
        final String key = Config.mediaUrl(url);
        if (key.isEmpty()) { callback.done(null); return; }
        POOL.execute(() -> {
            Bitmap bitmap = null;
            try {
                HttpURLConnection conn = (HttpURLConnection) new URL(Api.withShare(key)).openConnection();
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(20000);
                conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36");
                conn.setRequestProperty("Referer", Config.ORIGIN + "/");
                if (!App.token.isEmpty()) conn.setRequestProperty("X-Token", App.token);
                InputStream in = conn.getInputStream();
                BitmapFactory.Options opt = new BitmapFactory.Options();
                opt.inPreferredConfig = Bitmap.Config.ARGB_8888;
                bitmap = BitmapFactory.decodeStream(in, null, opt);
                in.close();
                if (bitmap != null) { CACHE.put(key, bitmap); toDisk(key, bitmap); }
            } catch (Exception ignored) {}
            final Bitmap b = bitmap;
            MAIN.post(() -> callback.done(b));
        });
    }
}
