package com.ovo.chats;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/** 消息通知：带「直接回复」输入框，回复不用打开 App */
public final class Notify {
    public static final String CHANNEL = "ovo_messages";
    public static final String ACTION_REPLY = "com.ovo.chats.REPLY";
    public static final String EXTRA_PEER = "peer";
    public static final String EXTRA_GID = "gid";
    public static final String EXTRA_KEY = "convKey";
    public static final String KEY_REPLY = "ovo_reply_text";

    private Notify() {}

    public static void ensureChannel(Context c) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        NotificationChannel ch = new NotificationChannel(CHANNEL, "消息", NotificationManager.IMPORTANCE_HIGH);
        ch.setDescription("新消息提醒");
        ch.enableVibration(true);
        ch.setShowBadge(true);
        nm.createNotificationChannel(ch);
    }

    public static void show(Context c, int peer, int gid, String name, String text) {
        if (Build.VERSION.SDK_INT >= 33 && c.checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            return;
        }
        ensureChannel(c);
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;

        Intent open = new Intent(c, ChatActivity.class);
        open.putExtra("peer", peer);
        open.putExtra("gid", gid);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent content = PendingIntent.getActivity(c, peer * 31 + gid, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Intent reply = new Intent(c, ReplyReceiver.class);
        reply.setAction(ACTION_REPLY);
        reply.putExtra(EXTRA_PEER, peer);
        reply.putExtra(EXTRA_GID, gid);
        PendingIntent replyPi = PendingIntent.getBroadcast(c, peer * 31 + gid + 7, reply,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE);

        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(c, CHANNEL) : new Notification.Builder(c);
        b.setSmallIcon(android.R.drawable.sym_action_chat)
                .setContentTitle(name == null || name.isEmpty() ? "新消息" : name)
                .setContentText(text == null ? "" : text)
                .setStyle(new Notification.BigTextStyle().bigText(text == null ? "" : text))
                .setAutoCancel(true)
                .setContentIntent(content)
                .setCategory(Notification.CATEGORY_MESSAGE);

        if (Build.VERSION.SDK_INT >= 24) {
            android.app.RemoteInput remote = new android.app.RemoteInput.Builder(KEY_REPLY)
                    .setLabel("回复…")
                    .build();
            Notification.Action action = new Notification.Action.Builder(
                    android.graphics.drawable.Icon.createWithResource(c, android.R.drawable.sym_action_chat),
                    "回复", replyPi).addRemoteInput(remote).build();
            b.addAction(action);
        }
        nm.notify(peer * 31 + gid, b.build());
    }

    public static void clear(Context c, int peer, int gid) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) nm.cancel(peer * 31 + gid);
    }
}
