package com.ovo.chats;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.MediaMetadataRetriever;
import android.os.Handler;
import android.os.Looper;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.LinkedHashMap;
import java.util.Map;

/** 视频取一帧当封面：本地和网络视频都行，内存 + 磁盘双缓存 */
final class VideoPosters {

    private static final LinkedHashMap<String, Bitmap> MEM = new LinkedHashMap<String, Bitmap>(16, 0.75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String, Bitmap> eldest) {
            return size() > 40;
        }
    };
    private static final Handler UI = new Handler(Looper.getMainLooper());

    interface Callback { void onFrame(Bitmap bmp); }

    private static File dir(Context c) {
        File d = new File(c.getCacheDir(), "vposter");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    private static String key(String src) {
        long h = 5381;
        for (int i = 0; i < src.length(); i++) h = h * 33 + src.charAt(i);
        return Long.toHexString(h) + "_" + src.length();
    }

    static Bitmap cached(Context c, String src) {
        if (src == null || src.isEmpty()) return null;
        synchronized (MEM) {
            Bitmap b = MEM.get(src);
            if (b != null) return b;
        }
        File f = new File(dir(c), key(src) + ".jpg");
        if (f.exists()) {
            Bitmap b = BitmapFactory.decodeFile(f.getAbsolutePath());
            if (b != null) { synchronized (MEM) { MEM.put(src, b); } return b; }
        }
        return null;
    }

    /** 同步抽帧，别在主线程调 */
    static Bitmap frame(Context c, String src) {
        if (src == null || src.isEmpty()) return null;
        Bitmap hit = cached(c, src);
        if (hit != null) return hit;
        String path = src;
        File tmp = null;
        try {
            if (src.startsWith("http://") || src.startsWith("https://")) {
                tmp = new File(dir(c), key(src) + ".src");
                if (!tmp.exists() || tmp.length() == 0) {
                    HttpURLConnection conn = (HttpURLConnection) new URL(src).openConnection();
                    conn.setConnectTimeout(12000);
                    conn.setReadTimeout(20000);
                    conn.setRequestProperty("User-Agent", "Mozilla/5.0");
                    InputStream is = conn.getInputStream();
                    FileOutputStream fos = new FileOutputStream(tmp);
                    byte[] buf = new byte[16384];
                    int n;
                    long total = 0;
                    while ((n = is.read(buf)) > 0) {
                        fos.write(buf, 0, n);
                        total += n;
                        if (total > 120L * 1024 * 1024) break;
                    }
                    fos.close();
                    is.close();
                    conn.disconnect();
                }
                path = tmp.getAbsolutePath();
            }
            MediaMetadataRetriever r = new MediaMetadataRetriever();
            r.setDataSource(path);
            long durMs = 0;
            try {
                String d = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
                if (d != null) durMs = Long.parseLong(d);
            } catch (Exception ignored) { }
            /* 取 1/4 处的一帧，别老是黑开头 */
            long at = durMs > 800 ? durMs / 4 * 1000 : 0;
            Bitmap b = r.getFrameAtTime(at, MediaMetadataRetriever.OPTION_CLOSEST_SYNC);
            if (b == null) b = r.getFrameAtTime(0);
            r.release();
            if (b != null) {
                synchronized (MEM) { MEM.put(src, b); }
                try {
                    File out = new File(dir(c), key(src) + ".jpg");
                    FileOutputStream fos = new FileOutputStream(out);
                    b.compress(Bitmap.CompressFormat.JPEG, 88, fos);
                    fos.close();
                } catch (Exception ignored) { }
            }
            return b;
        } catch (Throwable t) {
            return null;
        } finally {
            if (tmp != null && tmp.exists()) tmp.delete();
        }
    }

    /** 异步版本：先给缓存，没有就后台抽，抽到再回主线程 */
    static void frameAsync(final Context c, final String src, final Callback cb) {
        Bitmap hit = cached(c, src);
        if (hit != null) { cb.onFrame(hit); return; }
        final Context app = c.getApplicationContext();
        new Thread(() -> {
            Bitmap b = frame(app, src);
            if (b != null) {
                UI.post(() -> cb.onFrame(b));
            }
        }).start();
    }
}
