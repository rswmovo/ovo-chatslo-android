package com.ovo.chats;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;

/** 判断当前是不是在移动数据上（没连 Wi-Fi） */
public final class NetSpeed {

    private NetSpeed() {}

    public static boolean isCellular(Context ctx) {
        if (ctx == null) return false;
        try {
            ConnectivityManager cm = (ConnectivityManager) ctx.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return false;
            Network net = cm.getActiveNetwork();
            if (net == null) return false;
            NetworkCapabilities cap = cm.getNetworkCapabilities(net);
            if (cap == null) return false;
            boolean cell = cap.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR);
            boolean wifi = cap.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
                    || cap.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET);
            return cell && !wifi;
        } catch (Throwable t) {
            return false;
        }
    }
}
