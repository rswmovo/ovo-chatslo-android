package com.ovo.chats;

import android.content.Context;

import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** 崩溃日志：捕获写入本地，下次启动交给 CrashDialog 自绘展示 */
public final class CrashStore {
    private static final String FILE = "ovo_crash.log";

    public static void install(final App app) {
        final Thread.UncaughtExceptionHandler prev = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> {
            try {
                java.io.StringWriter sw = new java.io.StringWriter();
                java.io.PrintWriter pw = new java.io.PrintWriter(sw);
                e.printStackTrace(pw);
                pw.flush();
                String head = "时间：" + new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.CHINA).format(new Date())
                        + "\n线程：" + t.getName()
                        + "\n版本：" + Config.VERSION + " (" + Config.VERSION_CODE + ")"
                        + "\n系统：Android " + android.os.Build.VERSION.RELEASE + " / " + android.os.Build.MODEL
                        + "\n\n";
                File f = new File(app.getFilesDir(), FILE);
                FileOutputStream out = new FileOutputStream(f);
                out.write((head + sw).getBytes("UTF-8"));
                out.close();
            } catch (Throwable ignored) {
            }
            if (prev != null) prev.uncaughtException(t, e);
        });
    }

    public static String read(Context c) {
        try {
            File f = new File(c.getFilesDir(), FILE);
            if (!f.exists() || f.length() == 0) return "";
            java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
            java.io.FileInputStream in = new java.io.FileInputStream(f);
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
            in.close();
            return new String(bo.toByteArray(), "UTF-8");
        } catch (Throwable t) {
            return "";
        }
    }

    public static void clear(Context c) {
        try {
            new File(c.getFilesDir(), FILE).delete();
        } catch (Throwable ignored) {
        }
    }
}