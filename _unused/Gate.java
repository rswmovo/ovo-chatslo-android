package com.ovo.chats;

/* loaded from: classes.dex */
public final class Gate {
    private static final java.lang.String CRYPTO_SECRET = "ovo-chatslo-e2e-v1-2026-1204-9f3a7c";
    private static final java.lang.String CRYPTO_TAG = "ENC1:";
    public static final int LOCKED = 2;
    public static final int NORMAL = 1;
    public static final int OFFLINE = 3;
    public static final int UNAVAILABLE = 4;
    public static final int UNKNOWN = 0;
    public static volatile int state = 0;
    public static volatile java.lang.String text = "";
    public static volatile java.lang.String diag = "";
    private static boolean started = false;
    private static final java.util.List<com.ovo.chats.Gate.Callback> waiters = new java.util.ArrayList();
    private static final java.lang.String[] PATHS = {"/api/gate"};

    /* loaded from: classes.dex */
    public interface Callback {
        void onResult(int i, java.lang.String str);
    }

    private Gate() {
    }

    public static void start(android.content.Context context) {
        if (started) {
            return;
        }
        started = true;
        new java.lang.Thread(new java.lang.Runnable() { // from class: com.ovo.chats.Gate$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                com.ovo.chats.Gate.check(null);
            }
        }).start();
    }

    public static void recheck(final com.ovo.chats.Gate.Callback callback) {
        started = true;
        state = 0;
        new java.lang.Thread(new java.lang.Runnable() { // from class: com.ovo.chats.Gate$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                com.ovo.chats.Gate.check(com.ovo.chats.Gate.Callback.this);
            }
        }).start();
    }

    public static void await(com.ovo.chats.Gate.Callback callback) {
        if (callback == null) {
            return;
        }
        if (state != 0) {
            callback.onResult(state, text);
            return;
        }
        java.util.List<com.ovo.chats.Gate.Callback> list = waiters;
        synchronized (list) {
            list.add(callback);
        }
    }

    private static void flushWaiters() {
        java.util.ArrayList arrayList;
        java.util.List<com.ovo.chats.Gate.Callback> list = waiters;
        synchronized (list) {
            arrayList = new java.util.ArrayList(list);
            list.clear();
        }
        java.util.Iterator it = arrayList.iterator();
        while (it.hasNext()) {
            try {
                ((com.ovo.chats.Gate.Callback) it.next()).onResult(state, text);
            } catch (java.lang.Exception e) {
            }
        }
    }

    public static boolean allowed(android.app.Activity activity) {
        if (state == 1) {
            return true;
        }
        activity.startActivity(new android.content.Intent(activity, (java.lang.Class<?>) com.ovo.chats.LockActivity.class));
        activity.finish();
        return false;
    }

    public static boolean hasNetwork() {
        try {
            android.net.ConnectivityManager connectivityManager = (android.net.ConnectivityManager) com.ovo.chats.App.get().getSystemService("connectivity");
            if (connectivityManager == null) {
                return true;
            }
            android.net.Network activeNetwork = connectivityManager.getActiveNetwork();
            if (activeNetwork == null) {
                return false;
            }
            android.net.NetworkCapabilities networkCapabilities = connectivityManager.getNetworkCapabilities(activeNetwork);
            if (networkCapabilities != null) {
                if (networkCapabilities.hasCapability(12)) {
                    return true;
                }
            }
            return false;
        } catch (java.lang.Exception e) {
            return true;
        }
    }

    public static void check(com.ovo.chats.Gate.Callback callback) {
        int i;
        java.lang.String str;
        java.lang.String str2;
        java.lang.String str3 = "";
        if (!hasNetwork()) {
            i = 3;
            str2 = "";
            str = str2;
        } else {
            i = 1;
            int i2 = 1;
            str = "";
            loop0: while (true) {
                if (i2 > 2) {
                    i = 4;
                    str2 = "";
                    break;
                }
                for (java.lang.String str4 : PATHS) {
                    com.ovo.chats.Gate.Probe fetch = fetch(str4);
                    int evaluate = evaluate(fetch);
                    if (evaluate == 2) {
                        str2 = fetch.tip;
                        str = "";
                        i = 2;
                        break loop0;
                    } else {
                        if (evaluate == 1) {
                            str2 = "";
                            str = str2;
                            break loop0;
                        }
                        str = fetch.why;
                    }
                }
                if (i2 < 2) {
                    try {
                        java.lang.Thread.sleep(400L);
                    } catch (java.lang.InterruptedException e) {
                    }
                }
                i2++;
            }
        }
        state = i;
        if (str2 == null) {
            str2 = "";
        }
        text = str2;
        if (i == 4 && str != null) {
            str3 = str;
        }
        diag = str3;
        if (callback != null) {
            callback.onResult(state, text);
        }
        flushWaiters();
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* loaded from: classes.dex */
    public static final class Probe {
        java.lang.String body;
        int code;
        java.lang.String error;
        java.lang.String tip;
        java.lang.String why;

        private Probe() {
            this.code = 0;
            this.body = "";
            this.error = "";
            this.tip = "";
            this.why = "";
        }
    }

    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Type inference failed for: r2v0, types: [com.ovo.chats.Gate$1] */
    /* JADX WARN: Type inference failed for: r2v1, types: [java.net.HttpURLConnection] */
    /* JADX WARN: Type inference failed for: r2v4 */
    private static com.ovo.chats.Gate.Probe fetch(java.lang.String str) {
        java.net.HttpURLConnection httpURLConnection;
        ?? r2 = 0;
        java.net.HttpURLConnection httpURLConnection2 = null;
        com.ovo.chats.Gate.Probe probe = new com.ovo.chats.Gate.Probe();
        try {
            try {
                try {
                    httpURLConnection = (java.net.HttpURLConnection) new java.net.URL(com.ovo.chats.Config.ORIGIN + str + "?sharecode=" + com.ovo.chats.Config.SHARE_CODE + "&t=" + java.lang.System.currentTimeMillis()).openConnection();
                } catch (java.lang.Exception e) {
                }
            } catch (java.lang.Exception e2) {
                e = e2;
            }
            try {
                try {
                    httpURLConnection.setRequestMethod("GET");
                    httpURLConnection.setConnectTimeout(4000);
                    httpURLConnection.setReadTimeout(5000);
                    httpURLConnection.setRequestProperty("Accept", "application/json");
                    httpURLConnection.setRequestProperty("Cache-Control", "no-cache, no-store");
                    httpURLConnection.setRequestProperty("Pragma", "no-cache");
                    httpURLConnection.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120 Mobile Safari/537.36");
                    httpURLConnection.setRequestProperty("Referer", "https://a9dff57310a1c009a.app.workbuddy.host/");
                    httpURLConnection.setRequestProperty("Origin", com.ovo.chats.Config.ORIGIN);
                    httpURLConnection.setRequestProperty("X-OVO-Client", "OVO-CLIENT-9f3a7c1e5b284d06a7c3e1f0b95d4821");
                    if (!com.ovo.chats.App.token.isEmpty()) {
                        httpURLConnection.setRequestProperty("X-Token", com.ovo.chats.App.token);
                    }
                    try {
                        java.lang.String cookie = com.ovo.chats.WebGate.cookie();
                        if (cookie != null && !cookie.isEmpty()) {
                            httpURLConnection.setRequestProperty("Cookie", cookie);
                        }
                    } catch (java.lang.Exception e3) {
                    }
                    probe.code = httpURLConnection.getResponseCode();
                    java.io.InputStream errorStream = probe.code >= 400 ? httpURLConnection.getErrorStream() : httpURLConnection.getInputStream();
                    if (errorStream != null) {
                        java.io.ByteArrayOutputStream byteArrayOutputStream = new java.io.ByteArrayOutputStream();
                        byte[] bArr = new byte[4096];
                        while (true) {
                            int read = errorStream.read(bArr);
                            if (read <= 0) {
                                break;
                            }
                            byteArrayOutputStream.write(bArr, 0, read);
                        }
                        errorStream.close();
                        probe.body = decode(byteArrayOutputStream.toByteArray());
                    }
                } catch (java.lang.Throwable th) {
                    th = th;
                    r2 = httpURLConnection;
                    if (r2 != 0) {
                        try {
                            r2.disconnect();
                        } catch (java.lang.Exception e4) {
                        }
                    }
                    throw th;
                }
            } catch (java.lang.Exception e5) {
                e = e5;
                httpURLConnection2 = httpURLConnection;
                probe.error = e.getClass().getSimpleName() + (e.getMessage() == null ? "" : " " + e.getMessage());
                if (httpURLConnection2 != null) {
                    httpURLConnection2.disconnect();
                }
                return probe;
            }
            if (httpURLConnection != null) {
                httpURLConnection.disconnect();
            }
            return probe;
        } catch (java.lang.Throwable th2) {
            th = th2;
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:17:0x0056  */
    /* JADX WARN: Removed duplicated region for block: B:42:0x00da  */
    /* JADX WARN: Removed duplicated region for block: B:47:0x00ec  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    private static int evaluate(com.ovo.chats.Gate.Probe r9) {
        /*
            Method dump skipped, instructions count: 324
            To view this dump add '--comments-level debug' option
        */
        throw new UnsupportedOperationException("Method not decompiled: com.ovo.chats.Gate.evaluate(com.ovo.chats.Gate$Probe):int");
    }

    private static java.lang.Integer lockedInText(java.lang.String str) {
        if (str == null || str.isEmpty()) {
            return null;
        }
        java.lang.String replace = str.replace(" ", "");
        if (replace.contains("\"locked\":1") || replace.contains("\"locked\":true") || replace.contains("\"lock\":1")) {
            return 1;
        }
        if (!replace.contains("\"locked\":0") && !replace.contains("\"locked\":false") && !replace.contains("\"lock\":0")) {
            return null;
        }
        return 0;
    }

    private static java.lang.String textInText(java.lang.String str) {
        try {
            java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("\"text\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"").matcher(str);
            return matcher.find() ? matcher.group(1) : "";
        } catch (java.lang.Exception e) {
            return "";
        }
    }

    private static java.lang.String decode(byte[] bArr) {
        if (bArr == null || bArr.length == 0) {
            return "";
        }
        java.lang.String[] strArr = {"UTF-8", "GB18030", "GBK", "UTF-16LE", "UTF-16BE"};
        for (int i = 0; i < 5; i++) {
            try {
                java.lang.String charBuffer = java.nio.charset.Charset.forName(strArr[i]).newDecoder().onMalformedInput(java.nio.charset.CodingErrorAction.REPORT).onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT).decode(java.nio.ByteBuffer.wrap(bArr)).toString();
                if (!charBuffer.isEmpty() && charBuffer.indexOf(65533) < 0) {
                    return charBuffer;
                }
            } catch (java.lang.Exception e) {
            }
        }
        return new java.lang.String(bArr, java.nio.charset.StandardCharsets.UTF_8);
    }

    private static java.lang.String decryptText(java.lang.String str) {
        if (str == null || !str.startsWith(CRYPTO_TAG)) {
            return str;
        }
        try {
            byte[] decode = android.util.Base64.decode(str.substring(CRYPTO_TAG.length()), 0);
            if (decode != null && decode.length > 16) {
                byte[] digest = java.security.MessageDigest.getInstance("SHA-256").digest(CRYPTO_SECRET.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                javax.crypto.Cipher cipher = javax.crypto.Cipher.getInstance("AES/CBC/PKCS5Padding");
                cipher.init(2, new javax.crypto.spec.SecretKeySpec(digest, "AES"), new javax.crypto.spec.IvParameterSpec(decode, 0, 16));
                return new java.lang.String(cipher.doFinal(decode, 16, decode.length - 16), java.nio.charset.StandardCharsets.UTF_8);
            }
            return str;
        } catch (java.lang.Exception e) {
            return str;
        }
    }

    private static java.lang.String fixText(java.lang.String str) {
        byte[] bytes;
        java.lang.String decode;
        if (str == null || str.isEmpty()) {
            return "";
        }
        if (str.startsWith(CRYPTO_TAG)) {
            str = decryptText(str);
        }
        if (hasCJK(str)) {
            return str;
        }
        try {
            bytes = str.getBytes(java.nio.charset.StandardCharsets.ISO_8859_1);
            decode = decode(bytes);
        } catch (java.lang.Exception e) {
        }
        if (hasCJK(decode)) {
            return decode;
        }
        java.lang.String str2 = new java.lang.String(bytes, java.nio.charset.Charset.forName("GB18030"));
        if (hasCJK(str2)) {
            return str2;
        }
        if (str.contains("%")) {
            try {
                java.lang.String decode2 = java.net.URLDecoder.decode(str, "UTF-8");
                if (hasCJK(decode2)) {
                    return decode2;
                }
            } catch (java.lang.Exception e2) {
            }
        }
        java.lang.String replaceAll = str.replaceAll("\\s", "");
        if (replaceAll.matches("^[A-Za-z0-9+/=]{16,}$")) {
            try {
                byte[] decode3 = android.util.Base64.decode(replaceAll, 0);
                if (decode3.length > 2 && (decode3[0] & 255) == 31 && (decode3[1] & 255) == 139) {
                    java.util.zip.GZIPInputStream gZIPInputStream = new java.util.zip.GZIPInputStream(new java.io.ByteArrayInputStream(decode3));
                    java.io.ByteArrayOutputStream byteArrayOutputStream = new java.io.ByteArrayOutputStream();
                    byte[] bArr = new byte[2048];
                    while (true) {
                        int read = gZIPInputStream.read(bArr);
                        if (read <= 0) {
                            break;
                        }
                        byteArrayOutputStream.write(bArr, 0, read);
                    }
                    java.lang.String decode4 = decode(byteArrayOutputStream.toByteArray());
                    if (hasCJK(decode4)) {
                        return decode4;
                    }
                } else {
                    java.lang.String decode5 = decode(decode3);
                    if (hasCJK(decode5)) {
                        return decode5;
                    }
                }
            } catch (java.lang.Exception e3) {
            }
        }
        return str;
    }

    private static boolean hasCJK(java.lang.String str) {
        for (int i = 0; i < str.length(); i++) {
            char charAt = str.charAt(i);
            if (charAt >= 19968 && charAt <= 40959) {
                return true;
            }
        }
        return false;
    }

    private static java.lang.Integer lockedOf(org.json.JSONObject jSONObject) {
        org.json.JSONObject optJSONObject;
        java.lang.Object opt = jSONObject.opt("locked");
        if (opt == null) {
            opt = jSONObject.opt("lock");
        }
        if (opt == null && (optJSONObject = jSONObject.optJSONObject("data")) != null && (opt = optJSONObject.opt("locked")) == null) {
            opt = optJSONObject.opt("lock");
        }
        if (opt == null || opt == org.json.JSONObject.NULL) {
            return null;
        }
        if (opt instanceof java.lang.Boolean) {
            return java.lang.Integer.valueOf(((java.lang.Boolean) opt).booleanValue() ? 1 : 0);
        }
        if (opt instanceof java.lang.Number) {
            return java.lang.Integer.valueOf(((java.lang.Number) opt).intValue() == 1 ? 1 : 0);
        }
        java.lang.String lowerCase = java.lang.String.valueOf(opt).trim().toLowerCase();
        if (lowerCase.isEmpty()) {
            return null;
        }
        if (lowerCase.equals("true") || lowerCase.equals("yes") || lowerCase.equals("1")) {
            return 1;
        }
        if (!lowerCase.equals("false") && !lowerCase.equals("no") && !lowerCase.equals("0")) {
            try {
                return java.lang.Integer.valueOf(java.lang.Integer.parseInt(lowerCase) == 1 ? 1 : 0);
            } catch (java.lang.Exception e) {
                return null;
            }
        }
        return 0;
    }

    private static java.lang.String trim(java.lang.String str) {
        java.lang.String trim = str.replace("\n", " ").replace("\r", " ").trim();
        return trim.length() > 90 ? trim.substring(0, 90) + "…" : trim;
    }
}
