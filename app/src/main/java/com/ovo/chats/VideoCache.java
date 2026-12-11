package com.ovo.chats;

import android.content.Context;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

/**
 * 与 iOS 的 LGMedia videoFor 同逻辑：先把视频落到缓存目录，再用本地文件播放。
 * 站点有防盗链和 Cookie 挑战，直连 VideoView 经常直接失败。
 */
public final class VideoCache {
    private static final Map<String, File> MEMORY = new HashMap<>();
    private static final Map<String, Boolean> LOADING = new HashMap<>();
    private static final android.os.Handler MAIN = new android.os.Handler(android.os.Looper.getMainLooper());

    private VideoCache() {}

    public interface Done { void onDone(File file, String error); }

    public static File cached(Context c, String url) {
        String key = Config.mediaUrl(url);
        if (key.isEmpty()) return null;
        File mem = MEMORY.get(key);
        if (mem != null && mem.exists() && mem.length() > 0) return mem;
        File f = new File(c.getCacheDir(), "videos/" + Math.abs(key.hashCode()) + ".mp4");
        if (f.exists() && f.length() > 0) {
            MEMORY.put(key, f);
            return f;
        }
        return null;
    }

    /** 直连播放用的请求头：宿主有防盗链，带 UA 和 Referer 才放行 */
    public static java.util.Map<String, String> headers() {
        java.util.HashMap<String, String> h = new java.util.HashMap<>();
        h.put("User-Agent", "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120 Mobile Safari/537.36");
        h.put("Referer", Config.ORIGIN + "/");
        String ck = WebGate.cookie();
        if (!ck.isEmpty()) h.put("Cookie", ck);
        return h;
    }

    /**
     * 先直连播，失败再退回“下载到本地再播”。
     * iOS 的 AVPlayer 就是直连，安卓这边也用同样思路，失败了才走缓存。
     */
    /**
     * 一律先完整下载到缓存，再用本地文件播放。
     * 站点有防盗链和 Cookie 挑战，直连经常失败，下载后播最稳。
     */
    public static void play(final android.widget.VideoView video, final String url, final Runnable onFail) {
        final Context c = video.getContext();
        /* 本地文件直接播，别再走下载 */
        if (url != null && url.startsWith("file://")) {
            File lf = new File(url.substring(7));
            if (lf.exists() && lf.length() > 0) { video.setVideoPath(lf.getAbsolutePath()); return; }
        }
        if (url != null && url.startsWith("/")) {
            File lf = new File(url);
            if (lf.exists() && lf.length() > 0) { video.setVideoPath(lf.getAbsolutePath()); return; }
        }
        File hit = cached(c, url);
        if (hit != null) { video.setVideoPath(hit.getAbsolutePath()); return; }
        if (url != null && (url.startsWith("http") || url.startsWith("/"))) {
            ensure(c, url, (file, err) -> {
                if (file != null) { video.setVideoPath(file.getAbsolutePath()); }
                else if (onFail != null) { onFail.run(); }
            });
            return;
        }
        video.setVideoPath(url);
    }

    public static void ensure(Context c, String url, Done done) {
        final String key = Config.mediaUrl(url);
        if (key.isEmpty()) { done.onDone(null, "没有视频地址"); return; }
        File hit = cached(c, key);
        if (hit != null) { done.onDone(hit, null); return; }
        if (LOADING.containsKey(key)) {
            /* 同一个视频正在下载，等它下完再回调，别重复开任务 */
            MAIN.postDelayed(() -> {
                File f = cached(c, key);
                if (f != null) { done.onDone(f, null); }
                else if (LOADING.containsKey(key)) { ensure(c, url, done); }
                else { done.onDone(null, "视频下载失败"); }
            }, 400);
            return;
        }
        LOADING.put(key, true);
        final File out = new File(c.getCacheDir(), "videos/" + Math.abs(key.hashCode()) + ".mp4");
        Api.download(key, out, (ok, file) -> {
            LOADING.remove(key);
            if (ok && file != null && file.length() > 0) {
                MEMORY.put(key, file);
                done.onDone(file, null);
            } else {
                String why = Api.lastDownloadError;
                done.onDone(null, why.isEmpty() ? "视频下载失败，链接可能已失效" : "视频下载失败：" + why);
            }
        });
    }
}