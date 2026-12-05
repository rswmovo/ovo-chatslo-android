package com.ovo.chats;

import android.app.Activity;
import android.app.KeyguardManager;
import android.content.Context;
import android.content.Intent;

/** 应用锁：用系统锁屏密码/指纹解锁，只在本机生效 */
public final class AppLock {
    private static boolean unlocked = false;

    private static android.content.SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences("ovo_security", Context.MODE_PRIVATE);
    }

    public static boolean enabled(Context c) { return prefs(c).getBoolean("appLock", false); }

    public static void setEnabled(Context c, boolean on) {
        prefs(c).edit().putBoolean("appLock", on).apply();
        if (!on) unlocked = true;
    }

    /** 需要弹解锁框 */
    public static boolean needsUnlock(Context c) {
        if (!enabled(c)) { unlocked = true; return false; }
        return !unlocked;
    }

    public static void request(Activity act, int code) {
        KeyguardManager km = (KeyguardManager) act.getSystemService(Context.KEYGUARD_SERVICE);
        if (km == null || !km.isKeyguardSecure()) {
            ToastCompat.show(act, "手机还没设置锁屏密码，无法启用应用锁");
            unlocked = true;
            act.recreate();
            return;
        }
        Intent i = km.createConfirmDeviceCredentialIntent("解锁 OVO", "用锁屏密码或指纹进入");
        if (i == null) { unlocked = true; act.recreate(); return; }
        act.startActivityForResult(i, code);
    }

    public static void markUnlocked() { unlocked = true; }
    public static void relock() { unlocked = false; }
}
