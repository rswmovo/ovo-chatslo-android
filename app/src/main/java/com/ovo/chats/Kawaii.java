package com.ovo.chats;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;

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
            round = Typeface.create("sans-serif-rounded", Typeface.NORMAL);
            if (round == null || round.equals(Typeface.DEFAULT)) round = Typeface.create("sans-serif", Typeface.NORMAL);
        }
        return round;
    }

    public static Bitmap icon(Context c, int index) {
        if (index < 0 || index > 2) index = 0;
        if (icons[index] == null) {
            int res = c.getResources().getIdentifier(
                    index == 0 ? "kw_icon_hachi" : index == 1 ? "kw_icon_chii" : "kw_icon_usagi",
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
