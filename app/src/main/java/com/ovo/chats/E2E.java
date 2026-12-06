package com.ovo.chats;

import android.content.SharedPreferences;
import android.util.Base64;

import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.spec.ECGenParameterSpec;
import java.security.spec.ECParameterSpec;
import java.security.spec.ECPoint;
import java.security.spec.ECPublicKeySpec;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import javax.crypto.Cipher;
import javax.crypto.KeyAgreement;
import javax.crypto.Mac;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * 端到端加密：P-256 ECDH 协商 KEK，每条消息随机 DEK，AES-256-CTR + HMAC-SHA256。
 * 私钥只在本机，服务端拿到的只有 E1: 密文。
 */
public final class E2E {

    private static final String SP = "ovo_e2e";
    private static final String TAG = "ovo-e2e-v1";

    private static PrivateKey priv;
    private static String pubB64 = "";
    private static final Map<String, String> pubCache = new HashMap<>();
    private static final Map<String, String> openCache = new HashMap<>();
    private static boolean uploaded = false;
    private static boolean uploadRun = false;

    private E2E() {}

    private static SharedPreferences sp() { return App.prefs(); }

    private static byte[] sha256(byte[] a, byte[] b) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            if (a != null) md.update(a);
            if (b != null) md.update(b);
            return md.digest();
        } catch (Exception e) { return null; }
    }

    private static byte[] hmac(byte[] key, byte[] data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            byte[] all = mac.doFinal(data);
            byte[] out = new byte[16];
            System.arraycopy(all, 0, out, 0, 16);
            return out;
        } catch (Exception e) { return null; }
    }

    private static byte[] ctr(byte[] key, byte[] iv, byte[] in) {
        try {
            Cipher c = Cipher.getInstance("AES/CTR/NoPadding");
            c.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"), new IvParameterSpec(iv));
            return c.doFinal(in);
        } catch (Exception e) { return null; }
    }

    private static ECParameterSpec p256() {
        try {
            java.security.AlgorithmParameters ap = java.security.AlgorithmParameters.getInstance("EC");
            ap.init(new ECGenParameterSpec("secp256r1"));
            return ap.getParameterSpec(ECParameterSpec.class);
        } catch (Exception e) { return null; }
    }

    private static byte[] random(int n) {
        byte[] out = new byte[n];
        new SecureRandom().nextBytes(out);
        return out;
    }

    /** 首次生成并落盘；私钥走 PKCS8，公钥走 65 字节未压缩点 */
    private static synchronized void load() {
        if (priv != null) return;
        try {
            String pri = sp().getString("priv", "");
            if (!pri.isEmpty()) {
                KeyFactory kf = KeyFactory.getInstance("EC");
                priv = kf.generatePrivate(new PKCS8EncodedKeySpec(Base64.decode(pri, Base64.NO_WRAP)));
                byte[] full = kf.generatePublic(new java.security.spec.X509EncodedKeySpec(
                        Base64.decode(sp().getString("pub", ""), Base64.NO_WRAP))).getEncoded();
                pubB64 = Base64.encodeToString(pointOf(full), Base64.NO_WRAP);
                return;
            }
            KeyPairGenerator gen = KeyPairGenerator.getInstance("EC");
            gen.initialize(new ECGenParameterSpec("secp256r1"));
            KeyPair kp = gen.generateKeyPair();
            priv = kp.getPrivate();
            byte[] x509 = kp.getPublic().getEncoded();
            byte[] point = pointOf(x509);
            pubB64 = Base64.encodeToString(point, Base64.NO_WRAP);
            sp().edit()
                    .putString("priv", Base64.encodeToString(priv.getEncoded(), Base64.NO_WRAP))
                    .putString("pub", Base64.encodeToString(x509, Base64.NO_WRAP))
                    .apply();
        } catch (Exception ignored) { }
    }

    /** X.509 里末尾 65 字节就是 0x04||X||Y */
    private static byte[] pointOf(byte[] x509) {
        byte[] out = new byte[65];
        System.arraycopy(x509, x509.length - 65, out, 0, 65);
        return out;
    }

    public static String myPub() {
        load();
        return pubB64;
    }

    private static PublicKey peerKey(String b64) {
        try {
            byte[] raw = Base64.decode(b64, Base64.NO_WRAP);
            if (raw.length != 65 || raw[0] != 4) return null;
            byte[] x = new byte[32], y = new byte[32];
            System.arraycopy(raw, 1, x, 0, 32);
            System.arraycopy(raw, 33, y, 0, 32);
            java.math.BigInteger bx = new java.math.BigInteger(1, x);
            java.math.BigInteger by = new java.math.BigInteger(1, y);
            return KeyFactory.getInstance("EC").generatePublic(new ECPublicKeySpec(new ECPoint(bx, by), p256()));
        } catch (Exception e) { return null; }
    }

    private static byte[] kek(String pub) {
        load();
        if (priv == null || pub == null || pub.isEmpty()) return null;
        PublicKey peer = peerKey(pub);
        if (peer == null) return null;
        try {
            KeyAgreement ka = KeyAgreement.getInstance("ECDH");
            ka.init(priv);
            ka.doPhase(peer, true);
            byte[] shared = ka.generateSecret();
            return sha256(shared, TAG.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) { return null; }
    }

    private static String wrap(byte[] dek, String pub) {
        byte[] k = kek(pub);
        if (k == null) return null;
        byte[] iv = random(16);
        byte[] w = ctr(k, iv, dek);
        if (w == null) return null;
        byte[] macIn = new byte[iv.length + w.length];
        System.arraycopy(iv, 0, macIn, 0, iv.length);
        System.arraycopy(w, 0, macIn, iv.length, w.length);
        byte[] mac = hmac(k, macIn);
        byte[] all = new byte[iv.length + w.length + mac.length];
        System.arraycopy(macIn, 0, all, 0, macIn.length);
        System.arraycopy(mac, 0, all, macIn.length, mac.length);
        return Base64.encodeToString(all, Base64.NO_WRAP);
    }

    private static byte[] unwrap(String b64, int from) {
        if (b64 == null || b64.isEmpty()) return null;
        byte[] all = Base64.decode(b64, Base64.NO_WRAP);
        if (all.length != 64) return null;
        byte[] k = kek(pubOf(from));
        if (k == null) return null;
        byte[] iv = new byte[16], w = new byte[32], mac = new byte[16];
        System.arraycopy(all, 0, iv, 0, 16);
        System.arraycopy(all, 16, w, 0, 32);
        System.arraycopy(all, 48, mac, 0, 16);
        byte[] macIn = new byte[48];
        System.arraycopy(all, 0, macIn, 0, 48);
        if (!java.util.Arrays.equals(hmac(k, macIn), mac)) return null;
        return ctr(k, iv, w);
    }

    public static String pubOf(int uid) {
        String v = pubCache.get(String.valueOf(uid));
        return v == null ? "" : v;
    }

    /** 缺公钥就补一次，回调在主线程 */
    public static void ensure(List<Integer> uids, final Runnable done) {
        if (true) { if (done != null) done.run(); return; }   // 加密停用后不再拉公钥
        load();
        upload();
        if (uids == null || uids.isEmpty()) { if (done != null) done.run(); return; }
        StringBuilder ids = new StringBuilder();
        for (Integer one : uids) {
            if (one == null || one <= 0) continue;
            if (!pubOf(one).isEmpty()) continue;
            if (ids.length() > 0) ids.append(',');
            ids.append(one);
        }
        if (ids.length() == 0) { if (done != null) done.run(); return; }
        Api.get("/e2e_keys?ids=" + ids, (json, error) -> {
            JSONObject keys = Api.obj(json, "keys");
            if (keys != null) {
                Iterator<String> it = keys.keys();
                while (it.hasNext()) {
                    String k = it.next();
                    String v = keys.optString(k, "");
                    if (!v.isEmpty()) pubCache.put(k, v);
                }
            }
            if (done != null) done.run();
        });
    }

    private static void upload() {
        if (uploaded || uploadRun) return;
        String pub = myPub();
        if (pub.isEmpty()) return;
        uploadRun = true;
        JSONObject body = new JSONObject();
        try { body.put("pubkey", pub); } catch (Exception ignored) { }
        Api.post("/e2e_pub", body, (json, error) -> {
            uploadRun = false;
            uploaded = error == null && Api.ok(json);
        });
    }

    /** 明文打包成 E1:；没人能解时返回 null，调用方退回明文 */
    public static String seal(String text, String quoteName, String quoteText, List<Integer> uids) {
        if (true) return null;   // 加密已停用：一律明文发送
        load();
        try {
            JSONObject payload = new JSONObject();
            payload.put("t", text == null ? "" : text);
            if (quoteText != null && !quoteText.isEmpty()) payload.put("qt", quoteText);
            if (quoteName != null && !quoteName.isEmpty()) payload.put("qn", quoteName);
            byte[] plain = payload.toString().getBytes(StandardCharsets.UTF_8);
            byte[] dek = random(32);
            byte[] iv = random(16);
            byte[] ct = ctr(dek, iv, plain);
            if (ct == null) return null;
            byte[] macIn = new byte[iv.length + ct.length];
            System.arraycopy(iv, 0, macIn, 0, iv.length);
            System.arraycopy(ct, 0, macIn, iv.length, ct.length);
            byte[] mac = hmac(dek, macIn);

            JSONObject keys = new JSONObject();
            for (Integer one : uids) {
                if (one == null) continue;
                String pub = pubOf(one);
                if (pub.isEmpty()) continue;
                String w = wrap(dek, pub);
                if (w != null) keys.put(String.valueOf(one), w);
            }
            if (keys.length() == 0) return null;
            JSONObject box = new JSONObject();
            box.put("iv", Base64.encodeToString(iv, Base64.NO_WRAP));
            box.put("ct", Base64.encodeToString(ct, Base64.NO_WRAP));
            box.put("tag", Base64.encodeToString(mac, Base64.NO_WRAP));
            box.put("k", keys);
            return "E1:" + box;
        } catch (Exception e) { return null; }
    }

    /** 解 E1:，返回 {t, qt, qn}；失败返回 null */
    public static JSONObject open(String content, int from) {
        if (content == null || !content.startsWith("E1:")) return null;
        String cacheKey = from + "#" + content.hashCode();
        String hit = openCache.get(cacheKey);
        if (hit != null) {
            if (hit.isEmpty()) return null;
            try { return new JSONObject(hit); } catch (Exception e) { return null; }
        }
        JSONObject out = null;
        try {
            JSONObject box = new JSONObject(content.substring(3));
            JSONObject keys = box.optJSONObject("k");
            String w = keys == null ? "" : keys.optString(String.valueOf(from), "");
            byte[] dek = unwrap(w, from);
            if (dek != null) {
                byte[] iv = Base64.decode(box.optString("iv", ""), Base64.NO_WRAP);
                byte[] ct = Base64.decode(box.optString("ct", ""), Base64.NO_WRAP);
                byte[] mac = Base64.decode(box.optString("tag", ""), Base64.NO_WRAP);
                byte[] macIn = new byte[iv.length + ct.length];
                System.arraycopy(iv, 0, macIn, 0, iv.length);
                System.arraycopy(ct, 0, macIn, iv.length, ct.length);
                if (java.util.Arrays.equals(hmac(dek, macIn), mac)) {
                    byte[] plain = ctr(dek, iv, ct);
                    if (plain != null) out = new JSONObject(new String(plain, StandardCharsets.UTF_8));
                }
            }
        } catch (Exception ignored) { }
        if (openCache.size() > 400) openCache.clear();
        openCache.put(cacheKey, out == null ? "" : out.toString());
        return out;
    }
}
