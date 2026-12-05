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

    public static void ensure(Context c, String url, Done done) {
        final String key = Config.mediaUrl(url);
        if (key.isEmpty()) { done.onDone(null, "没有视频地址"); return; }
        File hit = cached(c, key);
        if (hit != null) { done.onDone(hit, null); return; }
        if (LOADING.containsKey(key)) { done.onDone(null, "正在加载中"); return; }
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