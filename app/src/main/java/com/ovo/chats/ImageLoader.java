package com.ovo.chats;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.widget.ImageView;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ImageLoader {
    private static final LruCache<String, Bitmap> CACHE = new LruCache<>(48);
    private static final ExecutorService POOL = Executors.newFixedThreadPool(4);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    public static void load(String url, ImageView view) {
        if (url == null || url.trim().isEmpty()) return;
        final String key = url.startsWith("http") ? url : (url.startsWith("/") ? "https://chatluo.rf.gd" + url : url);
        Bitmap hit = CACHE.get(key);
        if (hit != null) { view.setImageBitmap(hit); return; }
        view.setTag(key);
        POOL.execute(() -> {
            Bitmap bitmap = null;
            try {
                HttpURLConnection conn = (HttpURLConnection) new URL(key).openConnection();
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(12000);
                conn.setRequestProperty("User-Agent", "OVO-Android/1.0");
                InputStream in = conn.getInputStream();
                bitmap = BitmapFactory.decodeStream(in);
                in.close();
                if (bitmap != null) CACHE.put(key, bitmap);
            } catch (Exception ignored) {}
            final Bitmap b = bitmap;
            MAIN.post(() -> {
                if (b != null && key.equals(view.getTag())) view.setImageBitmap(b);
            });
        });
    }
}
