package com.ovo.chats;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;
import android.media.AudioAttributes;
import android.media.SoundPool;
import android.util.Log;

/** 吉伊卡哇皮肤：开关 + 配色 + 贴纸资源。资源被删掉即自动关闭，回到常规外观。 */
public final class Kawaii {

    public static boolean ON = false;

    public static final int BG = 0xFFFFFDF7;
    public static final int CARD = 0xFFFFF7F2;
    public static final int HIGH = 0xFFFFEFE6;
    public static final int PINK = 0xFFF58BA8;
    public static final int PINK_DEEP = 0xFFD96A8B;
    public static final int PINK_SOFT = 0xFFFFD9E4;
    public static final int INK = 0xFF4A3B36;
    public static final int MUTED = 0xFFA08D86;
    public static final int BUBBLE_ME = 0xFFFFC9D8;
    public static final int BUBBLE_OTHER = 0xFFF4F0EA;
    public static final int HACHI = 0xFFA8C8E8;
    public static final int USAGI = 0xFFFFE9B0;
    public static final int LINE = 0xFFE3D6CE;

    private static Bitmap[] icons = new Bitmap[3];
    private static Bitmap hero, wall;
    private static Typeface round;

    private Kawaii() {}

    /** 启动时探一次资源，有图就开皮肤 */
    public static void detect(Context c) {
        ON = c.getResources().getIdentifier("kw_bg", "drawable", c.getPackageName()) != 0
                && c.getResources().getIdentifier("k_chii", "drawable", c.getPackageName()) != 0;
    }

    public static Typeface typeface(Context c) {
        if (round == null) {
            try {
                round = Typeface.createFromAsset(c.getAssets(), "zk.ttf");
            } catch (Exception e) {
                Log.w("Kawaii", "font missing", e);
            }
            if (round == null) round = Typeface.create("sans-serif-rounded", Typeface.NORMAL);
        }
        return round;
    }

    public static boolean soundConfigured(Context c) {
        return c.getSharedPreferences("ovo", Context.MODE_PRIVATE).contains("kawaii.sound");
    }

    public static boolean soundEnabled(Context c) {
        return c.getSharedPreferences("ovo", Context.MODE_PRIVATE).getBoolean("kawaii.sound", true);
    }

    public static void setSound(Context c, boolean on) {
        c.getSharedPreferences("ovo", Context.MODE_PRIVATE).edit().putBoolean("kawaii.sound", on).apply();
    }

    /** 第一次进主界面问一次要不要音效 */
    public static void askSoundIfNeeded(android.app.Activity act) {
        if (!ON || act == null || act.isFinishing()) return;
        if (soundConfigured(act)) return;
        new android.app.AlertDialog.Builder(act)
                .setTitle("吉伊卡哇音效")
                .setMessage("点按钮、发消息的时候要不要出声音？")
                .setPositiveButton("开启音效", (d, w) -> {
                    setSound(act, true);
                    sound(act, "kw_success");
                })
                .setNegativeButton("关闭音效", (d, w) -> setSound(act, false))
                .setCancelable(false)
                .show();
    }

    /** 三个小贴纸里按 seed 稳定取一个 */
    public static Bitmap badge(Context c, String seed) {
        int pick = 0;
        if (seed != null && !seed.isEmpty()) {
            int hash = 0;
            for (int i = 0; i < seed.length(); i++) hash = hash * 31 + seed.charAt(i);
            pick = Math.abs(hash) % 3;
        }
        return icon(c, pick);
    }

    private static SoundPool pool;
    private static final java.util.HashMap<String, Integer> soundIds = new java.util.HashMap<>();

    /** 界面音效：kw_click / kw_send / kw_coin / kw_success */
    public static void sound(Context c, String name) {
        if (!ON || c == null) return;
        if (!soundEnabled(c)) return;
        try {
            if (pool == null) {
                AudioAttributes attrs = new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
                pool = new SoundPool.Builder().setMaxStreams(4).setAudioAttributes(attrs).build();
            }
            Integer id = soundIds.get(name);
            if (id == null) {
                int res = c.getResources().getIdentifier(name, "raw", c.getPackageName());
                if (res == 0) return;
                id = pool.load(c, res, 1);
                soundIds.put(name, id);
            }
            pool.play(id, 0.85f, 0.85f, 1, 0, 1f);
        } catch (Exception e) {
            Log.w("Kawaii", "sound failed " + name, e);
        }
    }

    /** 新贴纸大图（空状态、启动用） */
    public static Bitmap sticker(Context c, String name) { return load(c, name); }

    public static Bitmap icon(Context c, int index) {
        if (index < 0 || index > 2) index = 0;
        if (icons[index] == null) {
            int res = c.getResources().getIdentifier(
                    index == 0 ? "kw_act_hachi" : index == 1 ? "kw_act_chii" : "kw_act_usagi",
                    "drawable", c.getPackageName());
            if (res != 0) icons[index] = BitmapFactory.decodeResource(c.getResources(), res);
        }
        return icons[index];
    }

    public static Bitmap hero(Context c) {
        if (hero == null) hero = load(c, "k_chii");
        return hero;
    }

    public static Bitmap usagi(Context c) {
        return load(c, "k_usagi");
    }

    public static Bitmap wallpaper(Context c) {
        if (wall == null) wall = load(c, "kw_bg");
        return wall;
    }

    private static Bitmap load(Context c, String name) {
        int res = c.getResources().getIdentifier(name, "drawable", c.getPackageName());
        return res == 0 ? null : BitmapFactory.decodeResource(c.getResources(), res);
    }
}
