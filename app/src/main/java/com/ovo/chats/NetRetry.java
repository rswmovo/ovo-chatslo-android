package com.ovo.chats;

import org.json.JSONObject;

/** 请求失败静默重试 3 次，中间不弹任何提示，三次都挂才回调失败 */
public final class NetRetry {
    public static final int ATTEMPTS = 3;

    private NetRetry() {}

    public static void post(String path, JSONObject body, Api.Callback cb) {
        attempt(path, body == null ? new JSONObject() : body, cb, 1);
    }

    private static void attempt(final String path, final JSONObject body, final Api.Callback cb, final int round) {
        Api.post(path, body, (json, error) -> {
            boolean failed = error != null || json == null || !Api.ok(json);
            if (!failed) { cb.onResult(json, null); return; }
            if (round < ATTEMPTS) { attempt(path, body, cb, round + 1); return; }
            cb.onResult(json, error == null ? "服务器返回错误" : error);
        });
    }
}
