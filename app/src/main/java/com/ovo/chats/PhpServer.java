package com.ovo.chats;

import android.content.Context;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** 内网 HTTP 服务：静态文件 + 真 PHP 执行（走 libovophp.so） */
final class PhpServer {

    private static ServerSocket socket;
    private static Thread accept;
    private static volatile boolean running = false;
    private static int port = 8080;
    private static File root;
    private static final ExecutorService pool = Executors.newFixedThreadPool(12);
    private static int hits = 0;
    private static final List<String> recent = new ArrayList<String>();

    static boolean running() { return running; }
    static int port() { return port; }
    static File root(Context c) { return root != null ? root : PhpBridge.siteRoot(c); }

    static String lanIP() {
        try {
            Enumeration<NetworkInterface> nis = NetworkInterface.getNetworkInterfaces();
            while (nis != null && nis.hasMoreElements()) {
                NetworkInterface ni = nis.nextElement();
                if (!ni.isUp() || ni.isLoopback()) continue;
                Enumeration<InetAddress> as = ni.getInetAddresses();
                while (as.hasMoreElements()) {
                    InetAddress a = as.nextElement();
                    if (a.isLoopbackAddress()) continue;
                    String ip = a.getHostAddress();
                    if (ip != null && ip.indexOf(':') < 0 && ip.startsWith("192.")) return ip;
                }
                Enumeration<InetAddress> as2 = ni.getInetAddresses();
                while (as2.hasMoreElements()) {
                    InetAddress a = as2.nextElement();
                    if (a.isLoopbackAddress()) continue;
                    String ip = a.getHostAddress();
                    if (ip != null && ip.indexOf(':') < 0) return ip;
                }
            }
        } catch (Throwable ignored) { }
        return "127.0.0.1";
    }

    static synchronized String start(Context c, int p) {
        if (running) return "服务本来就在跑：http://" + lanIP() + ":" + port + "/";
        port = p <= 0 ? 8080 : p;
        root = PhpBridge.siteRoot(c);
        try {
            socket = new ServerSocket();
            socket.setReuseAddress(true);
            socket.bind(new InetSocketAddress("0.0.0.0", port));
        } catch (Throwable t) {
            try { if (socket != null) socket.close(); } catch (Throwable ignored) { }
            socket = null;
            return "端口 " + port + " 起不来（可能被占用）：" + t.getMessage();
        }
        running = true;
        accept = new Thread(() -> {
            while (running) {
                try {
                    final Socket s = socket.accept();
                    pool.execute(() -> handle(s));
                } catch (Throwable t) {
                    if (running) { running = false; }
                    break;
                }
            }
        });
        accept.setDaemon(true);
        accept.start();
        return "站点已起：http://" + lanIP() + ":" + port + "/  （本机 http://127.0.0.1:" + port + "/）\n目录：" + root.getAbsolutePath();
    }

    static synchronized String stop() {
        if (!running) return "服务没开";
        running = false;
        try { if (socket != null) socket.close(); } catch (Throwable ignored) { }
        socket = null;
        return "站点已停";
    }

    static String status(Context c) {
        if (!running) return "站点没开。要开就说「起站点」，默认 8080 端口。目录：" + root(c).getAbsolutePath();
        StringBuilder sb = new StringBuilder();
        sb.append("站点在跑\n地址：http://").append(lanIP()).append(':').append(port).append("/\n");
        sb.append("本机：http://127.0.0.1:").append(port).append("/\n");
        sb.append("目录：").append(root(c).getAbsolutePath()).append('\n');
        sb.append("已处理 ").append(hits).append(" 个请求\n");
        synchronized (recent) {
            if (!recent.isEmpty()) {
                sb.append("最近：\n");
                for (int i = recent.size() - 1; i >= 0 && i > recent.size() - 12; i--)
                    sb.append("· ").append(recent.get(i)).append('\n');
            }
        }
        return sb.toString();
    }

    private static void note(String s) {
        synchronized (recent) {
            recent.add(s);
            if (recent.size() > 40) recent.remove(0);
        }
        hits++;
    }

    private static void handle(Socket s) {
        try {
            s.setSoTimeout(20000);
            InputStream in = s.getInputStream();
            OutputStream out = s.getOutputStream();
            ByteArrayOutputStream head = new ByteArrayOutputStream();
            int c;
            int state = 0;
            while ((c = in.read()) >= 0) {
                head.write(c);
                if (c == '\n') {
                    state++;
                    int n = head.size();
                    byte[] b = head.toByteArray();
                    if (n >= 2 && b[n - 2] == '\r' && b[n - 1] == '\n') break;
                    if (n >= 1 && b[n - 1] == '\n' && n >= 2 && b[n - 2] == '\n') break;
                }
                if (head.size() > 65536) break;
            }
            String raw = new String(head.toByteArray(), "ISO-8859-1");
            String[] lines = raw.split("\r?\n");
            if (lines.length == 0) { s.close(); return; }
            String[] rl = lines[0].split(" ");
            if (rl.length < 2) { s.close(); return; }
            String method = rl[0].toUpperCase(Locale.US);
            String target = rl[1];
            Map<String, String> h = new HashMap<String, String>();
            for (int i = 1; i < lines.length; i++) {
                int k = lines[i].indexOf(':');
                if (k > 0) h.put(lines[i].substring(0, k).trim().toLowerCase(Locale.US), lines[i].substring(k + 1).trim());
            }
            int len = 0;
            try { len = Integer.parseInt(h.containsKey("content-length") ? h.get("content-length") : "0"); }
            catch (Throwable ignored) { }
            byte[] body = new byte[0];
            if (len > 0) {
                body = new byte[Math.min(len, 24 * 1024 * 1024)];
                int got = 0;
                while (got < body.length) {
                    int n = in.read(body, got, body.length - got);
                    if (n <= 0) break;
                    got += n;
                }
            }

            String path = target;
            String query = "";
            int q = target.indexOf('?');
            if (q >= 0) { path = target.substring(0, q); query = target.substring(q + 1); }
            path = java.net.URLDecoder.decode(path, "UTF-8");
            if (path.startsWith("/")) path = path.substring(1);
            if (path.isEmpty()) path = "index.php";

            File base = root(App.get()).getCanonicalFile();
            File full = new File(base, path).getCanonicalFile();
            if (!full.getAbsolutePath().startsWith(base.getAbsolutePath())) {
                send(out, 403, "text/plain; charset=utf-8", "403 Forbidden".getBytes("UTF-8"), null);
                s.close();
                return;
            }
            if (!full.exists()) {
                note(method + " /" + path + " → 404");
                send(out, 404, "text/plain; charset=utf-8", "404 Not Found".getBytes("UTF-8"), null);
                s.close();
                return;
            }
            if (full.isDirectory()) {
                File idx = null;
                for (String name : new String[]{"index.php", "index.html", "index.htm"}) {
                    File f = new File(full, name);
                    if (f.exists()) { idx = f; break; }
                }
                if (idx != null) full = idx;
                else {
                    StringBuilder sb = new StringBuilder("<!doctype html><meta charset=utf8><meta name=viewport content='width=device-width'><style>body{background:#141218;color:#e6e0e9;font:16px sans-serif;padding:20px}a{color:#a8c7fa;display:block;padding:8px 0;border-bottom:1px solid #333;text-decoration:none}</style><h3>/");
                    sb.append(path).append("</h3>");
                    String[] names = full.list();
                    if (names != null) {
                        List<String> ls = new ArrayList<String>();
                        Collections.addAll(ls, names);
                        Collections.sort(ls);
                        for (String nm : ls) sb.append("<a href='").append(nm).append("'>").append(nm).append("</a>");
                    }
                    note(method + " /" + path + " → 目录");
                    send(out, 200, "text/html; charset=utf-8", sb.toString().getBytes("UTF-8"), null);
                    s.close();
                    return;
                }
            }

            String name = full.getName().toLowerCase(Locale.US);
            if (name.endsWith(".php")) {
                String[] r = PhpBridge.runFile(full, query, body,
                        h.containsKey("content-type") ? h.get("content-type") : "",
                        h.containsKey("cookie") ? h.get("cookie") : "",
                        base.getAbsolutePath(), method);
                String html = r[0] == null ? "" : r[0];
                String extra = r.length > 1 && r[1] != null ? r[1] : "";
                String mime = "text/html; charset=utf-8";
                if (extra.toLowerCase(Locale.US).contains("content-type:")) mime = "";
                byte[] data = html.getBytes("UTF-8");
                note(method + " /" + path + " → 200 php " + data.length + "B");
                send(out, 200, mime, data, extra);
            } else {
                FileInputStream fin = new FileInputStream(full);
                ByteArrayOutputStream bo = new ByteArrayOutputStream();
                byte[] buf = new byte[16384];
                int n;
                while ((n = fin.read(buf)) > 0) bo.write(buf, 0, n);
                fin.close();
                byte[] data = bo.toByteArray();
                note(method + " /" + path + " → 200 " + data.length + "B");
                send(out, 200, mimeOf(name), data, null);
            }
            s.close();
        } catch (Throwable t) {
            try { s.close(); } catch (Throwable ignored) { }
        }
    }

    private static String mimeOf(String n) {
        if (n.endsWith(".html") || n.endsWith(".htm")) return "text/html; charset=utf-8";
        if (n.endsWith(".css")) return "text/css; charset=utf-8";
        if (n.endsWith(".js")) return "application/javascript; charset=utf-8";
        if (n.endsWith(".json")) return "application/json; charset=utf-8";
        if (n.endsWith(".png")) return "image/png";
        if (n.endsWith(".jpg") || n.endsWith(".jpeg")) return "image/jpeg";
        if (n.endsWith(".gif")) return "image/gif";
        if (n.endsWith(".svg")) return "image/svg+xml";
        if (n.endsWith(".webp")) return "image/webp";
        if (n.endsWith(".mp4")) return "video/mp4";
        if (n.endsWith(".txt") || n.endsWith(".md")) return "text/plain; charset=utf-8";
        return "application/octet-stream";
    }

    private static void send(OutputStream out, int code, String mime, byte[] data, String extra) throws Exception {
        StringBuilder sb = new StringBuilder();
        sb.append("HTTP/1.1 ").append(code).append(code == 200 ? " OK" : (code == 404 ? " Not Found" : " Forbidden")).append("\r\n");
        if (mime != null && !mime.isEmpty()) sb.append("Content-Type: ").append(mime).append("\r\n");
        sb.append("Content-Length: ").append(data == null ? 0 : data.length).append("\r\n");
        sb.append("Cache-Control: no-store\r\nConnection: close\r\n");
        if (extra != null && !extra.trim().isEmpty()) {
            String e = extra.replace("\r\n", "\n").trim();
            for (String line : e.split("\n")) if (!line.trim().isEmpty()) sb.append(line.trim()).append("\r\n");
        }
        sb.append("\r\n");
        out.write(sb.toString().getBytes("ISO-8859-1"));
        if (data != null && data.length > 0) out.write(data);
        out.flush();
    }
}
