package com.ovo.chats;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.graphics.drawable.Icon;

/** 桌面长按图标的快捷方式 */
public final class Shortcuts {
    public static void setup(Context c) {
        if (android.os.Build.VERSION.SDK_INT < 25) return;
        try {
            ShortcutManager sm = (ShortcutManager) c.getSystemService(Context.SHORTCUT_SERVICE);
            if (sm == null || sm.isRateLimitingActive()) return;
            ShortcutInfo chat = new ShortcutInfo.Builder(c, "ovo_chat")
                    .setShortLabel("聊天")
                    .setLongLabel("打开聊天列表")
                    .setIcon(Icon.createWithResource(c, android.R.drawable.ic_dialog_email))
                    .setIntent(new Intent(c, MainActivity.class).setAction(Intent.ACTION_VIEW).putExtra("tab", 0))
                    .build();
            ShortcutInfo publish = new ShortcutInfo.Builder(c, "ovo_publish")
                    .setShortLabel("发帖")
                    .setLongLabel("发一条新帖子")
                    .setIcon(Icon.createWithResource(c, android.R.drawable.ic_menu_edit))
                    .setIntent(new Intent(c, ForumComposeActivity.class).setAction(Intent.ACTION_VIEW))
                    .build();
            sm.setDynamicShortcuts(java.util.Arrays.asList(chat, publish));
        } catch (Throwable ignored) {}
    }
}
