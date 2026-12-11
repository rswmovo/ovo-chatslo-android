package com.ovo.chats;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * 前台消息服务：常驻接收消息，退到后台甚至划掉界面也能弹通知。
 * 手工编译链没有 Firebase，所以用常驻长轮询代替 FCM。
 */
public class MessageService extends Service {
    public static final String CHANNEL = "ovo_service";
    public static final int NOTIFY_ID = 9001;
    public static volatile boolean appForeground = false;
    public static volatile String activeConv = "";

    private final Handler handler = new Handler(Looper.getMainLooper());
    private String cursor = "0";
    private boolean running = false;

    @Override public void onCreate() {
        super.onCreate();
        cursor = getSharedPreferences("ovo_stream", MODE_PRIVATE).getString("cursor", "0");
        startForegroundSafe();
        running = true;
        loop();
    }

    private void startForegroundSafe() {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26 && nm != null) {
            NotificationChannel ch = new NotificationChannel(CHANNEL, "消息服务", NotificationManager.IMPORTANCE_MIN);
            ch.setShowBadge(false);
            nm.createNotificationChannel(ch);
        }
        Intent open = new Intent(this, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(this, 9001, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CHANNEL) : new Notification.Builder(this);
        b.setSmallIcon(android.R.drawable.sym_action_chat)
                .setContentTitle("OVO 正在接收消息")
                .setContentText("有新消息会通知你")
                .setOngoing(true)
                .setContentIntent(pi);
        try { startForeground(NOTIFY_ID, b.build()); } catch (Exception ignored) {}
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (!running) { running = true; loop(); }
        return START_STICKY;
    }

    private void loop() {
        if (!running) return;
        if (App.guest || App.token.isEmpty()) { handler.postDelayed(this::loop, 15000); return; }
        Api.stream(cursor, (json, error) -> {
            if (!running) return;
            if (json != null) {
                String next = json.optString("cursor", "");
                if (!next.isEmpty()) {
                    cursor = next;
                    getSharedPreferences("ovo_stream", MODE_PRIVATE).edit().putString("cursor", cursor).apply();
                }
                handle(json);
            }
            handler.postDelayed(this::loop, error == null ? 1200 : 8000);
        });
    }

    private void handle(JSONObject json) {
        JSONArray events = json.optJSONArray("events");
        if (events == null) return;
        for (int i = 0; i < events.length(); i++) {
            JSONObject e = events.optJSONObject(i);
            if (e == null) continue;
            String type = e.optString("type", "");
            if (!(type.equals("message") || type.equals("msg") || type.equals("chat"))) continue;
            JSONObject m = e.optJSONObject("message");
            if (m == null) m = e;
            int from = m.optInt("from", m.optInt("from_uid", 0));
            if (from == App.myId()) continue;
            int gid = m.optInt("gid", 0);
            String key = gid > 0 ? ("g:" + gid) : ("u:" + from);
            if (appForeground && key.equals(activeConv)) continue;
            String name = m.optString("from_name", gid > 0 ? "群消息" : "新消息");
            Notify.show(this, gid > 0 ? 0 : from, gid, name, previewOf(m));
        }
    }

    private String previewOf(JSONObject m) {
        String type = m.optString("type", "text");
        if (type.equals("image")) return "[图片]";
        if (type.equals("video")) return "[视频]";
        if (type.equals("audio")) {
            JSONObject a = m.optJSONObject("audio");
            int dur = a == null ? m.optInt("duration", 0) : a.optInt("duration", 0);
            return dur > 0 ? "[语音] " + dur + "″" : "[语音]";
        }
        if (type.equals("sticker")) return "[表情]";
        String c = m.optString("content", "");
        return c.isEmpty() ? "[新消息]" : c;
    }

    @Override public void onDestroy() {
        running = false;
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }

    public static void start(Context c) {
        try { c.startForegroundService(new Intent(c, MessageService.class)); }
        catch (Exception e) { try { c.startService(new Intent(c, MessageService.class)); } catch (Exception ignored) {} }
    }

    public static void stop(Context c) {
        try { c.stopService(new Intent(c, MessageService.class)); } catch (Exception ignored) {}
    }
}
