package com.ovo.chats;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;

/** 清空单个会话的本地记录：消息 + 它带的语音/视频临时文件 */
public final class ConversationCleaner {

    private ConversationCleaner() {}

    public static void clear(int peer, int gid) {
        JSONArray list = MessageStore.load(peer, gid);
        for (int i = 0; i < list.length(); i++) {
            JSONObject m = list.optJSONObject(i);
            if (m == null) continue;
            String local = m.optString("local", "");
            if (local.isEmpty()) {
                JSONObject audio = m.optJSONObject("audio");
                if (audio != null) local = audio.optString("local_path", "");
            }
            if (!local.isEmpty()) {
                try { new File(local).delete(); } catch (Throwable ignored) {}
            }
        }
        MessageStore.save(peer, gid, new JSONArray());
    }
}
