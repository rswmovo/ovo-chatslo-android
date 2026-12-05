package com.ovo.chats;

import android.content.Context;
import android.widget.Toast;

public final class ToastCompat {
    private ToastCompat() {}
    public static void show(Context c, String msg) {
        if (c == null || msg == null) return;
        Toast.makeText(c, msg, Toast.LENGTH_SHORT).show();
    }
}
