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

    /** 先走系统生物识别（指纹/面容），失败再退回锁屏密码 */
    public static void request(Activity act, int code) {
        if (android.os.Build.VERSION.SDK_INT >= 28) {
            try {
                java.util.concurrent.Executor ex = act.getMainExecutor();
                android.hardware.biometrics.BiometricPrompt prompt =
                        new android.hardware.biometrics.BiometricPrompt.Builder(act)
                                .setTitle("解锁 OVO")
                                .setSubtitle("用指纹或面容进入")
                                .setNegativeButton("用密码", ex, (dialog, which) -> requestPassword(act, code))
                                .build();
                prompt.authenticate(new android.os.CancellationSignal(), ex,
                        new android.hardware.biometrics.BiometricPrompt.AuthenticationCallback() {
                            @Override public void onAuthenticationSucceeded(android.hardware.biometrics.BiometricPrompt.AuthenticationResult result) {
                                markUnlocked();
                                try { act.recreate(); } catch (Exception ignored) {}
                            }
                            @Override public void onAuthenticationError(int errorCode, CharSequence errString) {
                                /* 用户点了“用密码”或识别不可用，退回密码 */
                                /* 13 取消/负按钮，11 无生物特征，1 硬件不可用，7 多次失败锁定，9 永久锁定 */
                                if (errorCode == 13 || errorCode == 11 || errorCode == 1
                                        || errorCode == 7 || errorCode == 9) {
                                    requestPassword(act, code);
                                }
                            }
                        });
                return;
            } catch (Throwable ignored) { }
        }
        requestPassword(act, code);
    }

    private static void requestPassword(Activity act, int code) {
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
