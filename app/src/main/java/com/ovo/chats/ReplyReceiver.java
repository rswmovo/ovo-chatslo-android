package com.ovo.chats;

import android.app.RemoteInput;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import org.json.JSONObject;

/** 通知栏直接回复：拿到输入的文字直接发出去，不打开 App 界面 */
public class ReplyReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        if (intent == null) return;
        Bundle results = RemoteInput.getResultsFromIntent(intent);
        CharSequence text = results == null ? null : results.getCharSequence(Notify.KEY_REPLY);
        final String body = text == null ? "" : text.toString().trim();
        final int peer = intent.getIntExtra(Notify.EXTRA_PEER, 0);
        final int gid = intent.getIntExtra(Notify.EXTRA_GID, 0);
        if (body.isEmpty() || (peer <= 0 && gid <= 0)) return;
        if (App.guest) { ToastCompat.show(context, "游客模式下不能发送"); return; }

        JSONObject msg = MessageStore.make(body, "text", true);
        try {
            msg.put("from", App.myId());
            msg.put("from_name", App.myName());
            msg.put("status", "sending");
        } catch (Exception ignored) {}
        MessageStore.append(peer, gid, msg);

        JSONObject payload = new JSONObject();
        try {
            if (gid > 0) payload.put("gid", gid); else payload.put("to", peer);
            payload.put("content", body);
            payload.put("type", "text");
        } catch (Exception ignored) {}
        Api.post("/send", payload, (json, error) -> {
            JSONObject patch = new JSONObject();
            try { patch.put("status", error == null && Api.ok(json) ? "sent" : "failed"); } catch (Exception ignored) {}
            MessageStore.update(peer, gid, msg.optString("id"), patch);
            if (error != null || !Api.ok(json)) {
                ToastCompat.show(context, "通知回复发送失败");
            } else {
                Notify.clear(context, peer, gid);
            }
        });
    }
}
