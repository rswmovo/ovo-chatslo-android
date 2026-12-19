package com.ovo.chats;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.drawable.BitmapDrawable;
import android.net.Uri;
import android.view.View;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.HashMap;

/**
 * 聊天背景：自定义图片 + 磨砂（模糊 + 薄雾 + 细噪点）。
 * 只落在本机：图片存 files/chatbg，路径记在 SharedPreferences，不上传服务器。
 */
public final class ChatBackground {

    private static final String PREFS = "ovo_chat_bg";
    private static final String ALL = "all";
    private static final HashMap<String, Bitmap> CACHE = new HashMap<>();

    private ChatBackground() {}

    /** 会话 key：群用 g+群号，单聊用 u+对方 uid */
    public static String keyFor(int gid, int peer) {
        return gid > 0 ? ("g" + gid) : ("u" + peer);
    }

    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    /** 这个会话当前生效的图片路径：会话单独设置优先，其次全局，再没有就 null */
    public static String pathFor(Context c, String key) {
        SharedPreferences p = sp(c);
        String own = p.getString(key, null);
        if (own != null && new File(own).exists()) return own;
        String all = p.getString(ALL, null);
        return (all != null && new File(all).exists()) ? all : null;
    }

    /** 从相册选中：原图压到 1440 宽存本地，返回是否成功 */
    public static boolean save(Context c, String key, Uri uri) {
        Bitmap bmp = decode(c, uri, 1440);
        if (bmp == null) return false;
        try {
            File dir = new File(c.getFilesDir(), "chatbg");
            if (!dir.exists() && !dir.mkdirs()) return false;
            File out = new File(dir, key + ".jpg");
            FileOutputStream fos = new FileOutputStream(out);
            bmp.compress(Bitmap.CompressFormat.JPEG, 90, fos);
            fos.flush();
            fos.close();
            sp(c).edit().putString(key, out.getAbsolutePath()).apply();
            CACHE.clear();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /** 把当前会话已经设好的背景复制成"所有聊天通用" */
    public static boolean saveAsAll(Context c, String key) {
        String own = sp(c).getString(key, null);
        if (own == null || !new File(own).exists()) return false;
        try {
            File dir = new File(c.getFilesDir(), "chatbg");
            if (!dir.exists() && !dir.mkdirs()) return false;
            File src = new File(own);
            File out = new File(dir, ALL + ".jpg");
            copy(src, out);
            sp(c).edit().putString(ALL, out.getAbsolutePath()).apply();
            CACHE.clear();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static void clear(Context c, String key) {
        SharedPreferences p = sp(c);
        String own = p.getString(key, null);
        p.edit().remove(key).apply();
        if (own != null) {
            File f = new File(own);
            if (f.exists()) f.delete();
        }
        CACHE.clear();
    }

    public static void clearAll(Context c) {
        SharedPreferences p = sp(c);
        String all = p.getString(ALL, null);
        p.edit().remove(ALL).apply();
        if (all != null) {
            File f = new File(all);
            if (f.exists()) f.delete();
        }
        CACHE.clear();
    }

    /** 直接抠掉所有背景（含各会话记录），用于"恢复默认" */
    public static void clearEverything(Context c) {
        sp(c).edit().clear().apply();
        File dir = new File(c.getFilesDir(), "chatbg");
        if (dir.isDirectory()) {
            File[] fs = dir.listFiles();
            if (fs != null) for (File f : fs) f.delete();
        }
        CACHE.clear();
    }

    /** 拿这个会话要画的磨砂背景；没有背景返回 null */
    public static Bitmap frosted(Context c, String key, boolean dark) {
        String path = pathFor(c, key);
        if (path == null) return null;
        String ck = path + "|" + (dark ? "d" : "l");
        Bitmap hit = CACHE.get(ck);
        if (hit != null && !hit.isRecycled()) return hit;
        Bitmap bg = build(path, dark);
        if (bg != null) CACHE.put(ck, bg);
        return bg;
    }

    public static boolean has(Context c, String key) {
        return pathFor(c, key) != null;
    }

    public static boolean isDark(Context c) {
        try {
            return App.prefs().getInt("lg.theme", 0) == 2;
        } catch (Exception e) {
            return false;
        }
    }

    // ---------------- 内部实现 ----------------

    /** 解码并限制宽度，避免大图 OOM */
    private static Bitmap decode(Context c, Uri uri, int maxW) {
        try {
            BitmapFactory.Options probe = new BitmapFactory.Options();
            probe.inJustDecodeBounds = true;
            InputStream in = c.getContentResolver().openInputStream(uri);
            BitmapFactory.decodeStream(in, null, probe);
            if (in != null) in.close();
            if (probe.outWidth <= 0) return null;
            int sample = 1;
            while (probe.outWidth / (sample * 2) >= maxW) sample *= 2;
            BitmapFactory.Options opt = new BitmapFactory.Options();
            opt.inSampleSize = sample;
            InputStream in2 = c.getContentResolver().openInputStream(uri);
            Bitmap bmp = BitmapFactory.decodeStream(in2, null, opt);
            if (in2 != null) in2.close();
            return bmp;
        } catch (Exception e) {
            return null;
        }
    }

    /** 先缩到 96 宽做模糊（快且糊得均匀），再放大到 720 宽，压一层薄雾与噪点 */
    private static Bitmap build(String path, boolean dark) {
        Bitmap src = null;
        try {
            BitmapFactory.Options probe = new BitmapFactory.Options();
            probe.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(path, probe);
            int sample = 1;
            if (probe.outWidth > 0) {
                while (probe.outWidth / (sample * 2) >= 1440) sample *= 2;
            }
            BitmapFactory.Options opt = new BitmapFactory.Options();
            opt.inSampleSize = sample;
            src = BitmapFactory.decodeFile(path, opt);
            if (src == null) return null;

            int sw = 160;
            int sh = Math.max(80, Math.round(160f * src.getHeight() / Math.max(1, src.getWidth())));
            Bitmap small = Bitmap.createScaledBitmap(src, sw, sh, true);
            int[] pix = new int[sw * sh];
            small.getPixels(pix, 0, sw, 0, 0, sw, sh);
            /* 三次方框模糊 ≈ 高斯，半径按小图算，放大后就是很重的磨砂 */
            for (int t = 0; t < 3; t++) {
                blurPass(pix, sw, sh, 6);
            }
            small.setPixels(pix, 0, sw, 0, 0, sw, sh);

            int outW = 720;
            int outH = Math.max(320, Math.round(720f * sh / Math.max(1, sw)));
            Bitmap out = Bitmap.createScaledBitmap(small, outW, outH, true);
            if (out != small) small.recycle();

            Canvas cv = new Canvas(out);
            Paint p = new Paint(Paint.FILTER_BITMAP_FLAG);
            /* 薄雾：浅色提亮、深色压暗，气泡上文字依旧清楚 */
            p.setColor(dark ? 0x40000000 : 0x33FFFFFF);
            cv.drawRect(0, 0, outW, outH, p);
            /* 细噪点：一层极淡的颗粒，做出磨砂纸的质感 */
            Bitmap noise = noiseTile();
            Paint np = new Paint();
            np.setShader(new BitmapShader(noise, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT));
            np.setAlpha(dark ? 10 : 14);
            cv.drawRect(0, 0, outW, outH, np);
            return out;
        } catch (Throwable e) {
            return null;
        } finally {
            if (src != null && !src.isRecycled()) src.recycle();
        }
    }

    /** 行、列各扫一次，滑动窗口累加，两次算一遍 */
    private static void blurPass(int[] pix, int w, int h, int r) {
        int[] tmp = new int[pix.length];
        int win = r * 2 + 1;
        for (int y = 0; y < h; y++) {
            int row = y * w;
            int sa = 0, sr = 0, sg = 0, sb = 0;
            for (int k = -r; k <= r; k++) {
                int xx = Math.min(w - 1, Math.max(0, k));
                int v = pix[row + xx];
                sa += (v >>> 24); sr += (v >> 16) & 0xff; sg += (v >> 8) & 0xff; sb += v & 0xff;
            }
            for (int x = 0; x < w; x++) {
                tmp[row + x] = ((sa / win) << 24) | ((sr / win) << 16) | ((sg / win) << 8) | (sb / win);
                int add = pix[row + Math.min(w - 1, x + r + 1)];
                int sub = pix[row + Math.max(0, x - r)];
                sa += (add >>> 24) - (sub >>> 24);
                sr += ((add >> 16) & 0xff) - ((sub >> 16) & 0xff);
                sg += ((add >> 8) & 0xff) - ((sub >> 8) & 0xff);
                sb += (add & 0xff) - (sub & 0xff);
            }
        }
        for (int x = 0; x < w; x++) {
            int sa = 0, sr = 0, sg = 0, sb = 0;
            for (int k = -r; k <= r; k++) {
                int yy = Math.min(h - 1, Math.max(0, k));
                int v = tmp[yy * w + x];
                sa += (v >>> 24); sr += (v >> 16) & 0xff; sg += (v >> 8) & 0xff; sb += v & 0xff;
            }
            for (int y = 0; y < h; y++) {
                pix[y * w + x] = ((sa / win) << 24) | ((sr / win) << 16) | ((sg / win) << 8) | (sb / win);
                int add = tmp[Math.min(h - 1, y + r + 1) * w + x];
                int sub = tmp[Math.max(0, y - r) * w + x];
                sa += (add >>> 24) - (sub >>> 24);
                sr += ((add >> 16) & 0xff) - ((sub >> 16) & 0xff);
                sg += ((add >> 8) & 0xff) - ((sub >> 8) & 0xff);
                sb += (add & 0xff) - (sub & 0xff);
            }
        }
    }

    private static Bitmap noiseTile() {
        int n = 32;
        Bitmap b = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888);
        java.util.Random rnd = new java.util.Random(20261219L);
        int[] px = new int[n * n];
        for (int i = 0; i < px.length; i++) {
            int g = 128 + rnd.nextInt(80) - 40;
            int a = 40 + rnd.nextInt(60);
            px[i] = (a << 24) | (g << 16) | (g << 8) | g;
        }
        b.setPixels(px, 0, n, 0, 0, n, n);
        return b;
    }

    private static void copy(File src, File dst) throws Exception {
        InputStream in = new java.io.FileInputStream(src);
        FileOutputStream out = new FileOutputStream(dst);
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        in.close();
        out.close();
    }

    /** 把背景铺到页面根视图上，并把顶栏/输入栏换成半透明磨砂 */
    /** 聊天背景菜单：会话页与群资料页共用，恢复默认只清当前会话 */
    public static void showMenu(final Activity a, final int gid, final int peer, final int reqCode, final Runnable after) {
        final String key = keyFor(gid, peer);
        final boolean has = has(a, key);
        final java.util.ArrayList<String> labels = new java.util.ArrayList<>();
        labels.add(has ? "从相册换一张" : "从相册选一张");
        if (has) {
            labels.add("应用到所有聊天");
            labels.add("恢复默认背景");
        }
        new AlertDialog.Builder(a)
                .setTitle("聊天背景 · 磨砂")
                .setItems(labels.toArray(new String[0]), (d, which) -> {
                    String pick = labels.get(which);
                    if (pick.startsWith("从相册")) {
                        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
                        i.setType("image/*");
                        i.addCategory(Intent.CATEGORY_OPENABLE);
                        try { a.startActivityForResult(i, reqCode); }
                        catch (Exception e) { ToastCompat.show(a, "打不开相册"); }
                    } else if (pick.equals("应用到所有聊天")) {
                        boolean ok = saveAsAll(a, key);
                        ToastCompat.show(a, ok ? "所有聊天都用这张了" : "先给这个聊天设一张");
                        if (after != null) after.run();
                    } else {
                        clear(a, key);
                        if (after != null) after.run();
                        ToastCompat.show(a, "已恢复默认背景");
                    }
                })
                .show();
    }

    public static void apply(View root, View topChrome, View bottomChrome, Bitmap bg, boolean dark) {
        if (root == null) return;
        if (bg == null) return;
        root.setBackground(new BitmapDrawable(root.getResources(), bg));
        int chrome = dark ? 0xCC1A1922 : 0xD9FFFFFF;
        if (topChrome != null) topChrome.setBackgroundColor(chrome);
        if (bottomChrome != null) bottomChrome.setBackgroundColor(chrome);
    }
}
