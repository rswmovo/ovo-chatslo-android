package com.ovo.chats;

import java.util.Calendar;

public final class LGTime {
    private LGTime() {}

    public static String string(long ts) {
        if (ts <= 0) return "";
        if (ts < 100000000000L) ts *= 1000L;
        long now = System.currentTimeMillis();
        long diff = Math.max(0, now - ts);
        if (diff < 60_000L) return "刚刚";
        if (diff < 3600_000L) return (diff / 60_000L) + " 分钟前";
        if (diff < 86400_000L) return (diff / 3600_000L) + " 小时前";
        if (diff < 7 * 86400_000L) return (diff / 86400_000L) + " 天前";
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(ts);
        int m = c.get(Calendar.MONTH) + 1, d = c.get(Calendar.DAY_OF_MONTH);
        return m + "月" + d + "日";
    }
}
