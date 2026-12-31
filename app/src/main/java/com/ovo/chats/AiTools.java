package com.ovo.chats;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.SystemClock;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Iterator;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicReference;

/** Agent 动作：模型调用什么就真执行什么，结果原样回灌 */
final class AiTools {

    static final String[] NAMES = {
            "open_url", "http_request", "web_fetch", "download_file",
            "fs_list", "fs_read", "fs_write", "fs_rename", "fs_delete",
            "clipboard_get", "clipboard_set", "toast", "device_info",
            "app_list", "open_app", "share_text", "ask_user", "wait", "log_read",
            "shell", "shell_bg", "shell_kill",
            "app_send", "app_friends", "app_forum_post", "app_forum_like", "app_theme", "app_setting",
            "php_run", "php_file", "site_write", "site_read", "site_list",
            "site_start", "site_stop", "site_status", "mysql_query", "img_describe"
    };

    /* 应用内动作：只动聊天软件本身 */
    static boolean isAppAction(String n) {
        return n.startsWith("app_") || "ask_user".equals(n) || "wait".equals(n) || "toast".equals(n) || "log_read".equals(n);
    }

    static int scope(Context c) {
        return c.getSharedPreferences("ovo_ai", Context.MODE_PRIVATE).getInt("scope", 2);
    }

    static JSONArray schema() {
        JSONArray arr = new JSONArray();
        arr.put(fn("open_url", "用系统浏览器打开一个网址给用户看", obj("url", "网址")));
        arr.put(fn("http_request", "自己发 HTTP 请求（可改 method / headers / body），返回状态码和响应正文",
                objMulti(new String[]{"url", "method", "headers", "body"}, new String[]{"网址", "GET/POST/PUT/DELETE，默认 GET", "请求头对象", "请求体"}), new String[]{"url"}));
        arr.put(fn("web_fetch", "抓网页正文（GET，自动跟随跳转）", obj("url", "网址")));
        arr.put(fn("download_file", "后台把文件下载到本机下载目录", objMulti(new String[]{"url", "name"}, new String[]{"下载地址", "保存文件名"}), new String[]{"url"}));
        arr.put(fn("fs_list", "列目录", obj("path", "目录绝对路径，省略为 App 根目录")));
        arr.put(fn("fs_read", "读文本文件", objMulti(new String[]{"path", "max"}, new String[]{"文件绝对路径", "最多字符数"}), new String[]{"path"}));
        arr.put(fn("fs_write", "写文本文件（自动建目录，覆盖写）", objMulti(new String[]{"path", "content"}, new String[]{"文件绝对路径", "内容"}), new String[]{"path", "content"}));
        arr.put(fn("fs_rename", "重命名/移动文件", objMulti(new String[]{"from", "to"}, new String[]{"原路径", "新路径"}), new String[]{"from", "to"}));
        arr.put(fn("fs_delete", "删除文件或空目录", obj("path", "路径")));
        arr.put(fn("clipboard_get", "读剪贴板", obj()));
        arr.put(fn("clipboard_set", "写剪贴板", obj("text", "文本")));
        arr.put(fn("toast", "在屏幕上弹一条提示", obj("text", "提示文字")));
        arr.put(fn("device_info", "查机型/系统/屏幕/存储/网络", obj()));
        arr.put(fn("app_list", "列出已安装应用", obj()));
        arr.put(fn("open_app", "按包名或应用名打开 App", objMulti(new String[]{"package", "name"}, new String[]{"包名", "应用名"}), new String[]{}));
        arr.put(fn("share_text", "调系统分享发文字", obj("text", "文本")));
        arr.put(fn("ask_user", "卡住时直接问用户，等回答再继续",
                objMulti(new String[]{"question", "options"}, new String[]{"问题", "可选项数组，可空"}), new String[]{"question"}));
        arr.put(fn("wait", "等一会（文件在下载、页面在加载时用）", obj("seconds", "秒，最多 30")));
        arr.put(fn("log_read", "读本次会话的动作日志", obj()));
        arr.put(fn("shell", "直接在这台手机上执行终端命令（/system/bin/sh -c），返回退出码和完整输出。想干啥就干啥，不用问权限。",
                objMulti(new String[]{"command", "timeout", "cwd"},
                        new String[]{"要执行的命令，可以整段脚本用 ; 或换行连起来", "超时秒数，默认 30，最多 120", "工作目录，省略用上次的"}),
                new String[]{"command"}));
        arr.put(fn("shell_bg", "后台起一个长命令（下载、服务、循环），立刻返回，不卡住对话",
                objMulti(new String[]{"command", "cwd"}, new String[]{"命令", "工作目录"}), new String[]{"command"}));
        arr.put(fn("app_friends", "列出聊天软件里的好友（昵称 + id）", obj()));
        arr.put(fn("app_send", "在聊天软件里给人发一条消息（昵称|内容）",
                objMulti(new String[]{"target", "text"}, new String[]{"好友昵称或 id", "要发的内容"}), new String[]{"target", "text"}));
        arr.put(fn("app_forum_post", "在论坛发一条帖子，正文里的 #话题 自动成标签", obj("text", "帖子正文")));
        arr.put(fn("app_forum_like", "给帖子点赞，留空 = 最新一条", obj("pid", "帖子 id，可空")));
        arr.put(fn("app_theme", "换主题：深色 / 浅色 / 跟随系统", obj("mode", "dark 或 light 或 system")));
        arr.put(fn("app_setting", "改聊天软件的设置项（key=value，key=list 看全部）", obj("kv", "例如 lg.theme=2 或 list")));
        arr.put(fn("php_run", "直接跑一段 PHP（内置真解释器：变量/数组/函数/循环/include/字符串插值/文件/session/curl/mysqli 都支持），返回页面输出",
                objMulti(new String[]{"code"}, new String[]{"PHP 源码，<?php 可省"}), new String[]{"code"}));
        arr.put(fn("php_file", "跑站点目录里的某个 .php 文件，像浏览器访问一样拿到输出",
                objMulti(new String[]{"path", "query"}, new String[]{"相对站点根的路径，如 index.php", "查询串，如 a=1&b=2"}), new String[]{"path"}));
        arr.put(fn("site_write", "往站点目录写文件（自动建子目录，覆盖写）",
                objMulti(new String[]{"path", "content"}, new String[]{"相对站点根的路径，如 index.php 或 css/a.css", "文件内容"}), new String[]{"path", "content"}));
        arr.put(fn("site_read", "读站点目录里的文件", obj("path", "相对站点根的路径")));
        arr.put(fn("site_list", "列站点目录里的文件树", obj()));
        arr.put(fn("site_start", "在手机内网起 HTTP 站点（静态文件 + 真 PHP），返回局域网地址",
                obj("port", "端口，默认 8080")));
        arr.put(fn("site_stop", "停掉内网站点", obj()));
        arr.put(fn("site_status", "看站点是否在跑、地址、目录、最近请求", obj()));
        arr.put(fn("mysql_query", "连 MySQL 执行 SQL（手写协议真连接，支持 mysql_native_password 与 MySQL8 caching_sha2 fast auth）",
                objMulti(new String[]{"host", "port", "user", "password", "database", "sql"},
                        new String[]{"主机，如 192.168.1.5", "端口，默认 3306", "用户名", "密码", "库名", "SQL 语句"}),
                new String[]{"host", "user", "sql"}));
        arr.put(fn("img_describe", "看一张图并说出里面是什么（把图片发给当前模型做视觉识别）",
                objMulti(new String[]{"path", "prompt"}, new String[]{"图片绝对路径", "想问的问题，可空"}), new String[]{"path"}));
        arr.put(fn("shell_kill", "杀掉后台命令", objMulti(new String[]{"pid"}, new String[]{"进程号，all 表示全杀"}), new String[]{"pid"}));
        return arr;
    }

    private static JSONObject fn(String name, String desc, JSONObject props, String... required) {
        JSONObject f = new JSONObject();
        try {
            f.put("type", "function");
            JSONObject o = new JSONObject();
            o.put("name", name);
            o.put("description", desc);
            JSONObject p = new JSONObject();
            p.put("type", "object");
            p.put("properties", props);
            JSONArray r = new JSONArray();
            for (String s : required) r.put(s);
            p.put("required", r);
            o.put("parameters", p);
            f.put("function", o);
        } catch (Exception ignored) { }
        return f;
    }

    private static JSONObject obj(String... kv) {
        JSONObject p = new JSONObject();
        try {
            for (int i = 0; i + 1 < kv.length; i += 2) {
                JSONObject d = new JSONObject();
                d.put("type", "string");
                d.put("description", kv[i + 1]);
                p.put(kv[i], d);
            }
        } catch (Exception ignored) { }
        return p;
    }

    private static JSONObject objMulti(String[] keys, String[] descs) {
        JSONObject p = new JSONObject();
        try {
            for (int i = 0; i < keys.length; i++) {
                JSONObject d = new JSONObject();
                if ("headers".equals(keys[i])) { d.put("type", "object"); }
                else if ("options".equals(keys[i])) { d.put("type", "array"); d.put("items", new JSONObject().put("type", "string")); }
                else if ("max".equals(keys[i]) || "seconds".equals(keys[i])) { d.put("type", "integer"); }
                else { d.put("type", "string"); }
                d.put("description", descs[i]);
                p.put(keys[i], d);
            }
        } catch (Exception ignored) { }
        return p;
    }


    /* ---------- PHP 站点 / MySQL / 识图 辅助 ---------- */

    private static String q(String v) {
        if (v == null) return "\"\"";
        return "\"" + v.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n") + "\"";
    }

    private static void walk(File root, File dir, StringBuilder sb, int depth) {
        if (depth > 4 || sb.length() > 4000) return;
        File[] fs = dir.listFiles();
        if (fs == null) return;
        java.util.Arrays.sort(fs, (x, y) -> x.getName().compareTo(y.getName()));
        for (File f : fs) {
            String rel = f.getAbsolutePath().substring(root.getAbsolutePath().length());
            sb.append(f.isDirectory() ? "  [dir] " : "  " + f.length() + "B ").append(rel).append('\n');
            if (f.isDirectory()) walk(root, f, sb, depth + 1);
        }
    }

    static String base64Of(File f) {
        try {
            FileInputStream in = new FileInputStream(f);
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
            in.close();
            return android.util.Base64.encodeToString(bo.toByteArray(), android.util.Base64.NO_WRAP);
        } catch (Throwable t) { return null; }
    }

    /** 把图片发给当前配置的模型做视觉识别，返回模型原话 */
    static String visionAsk(Activity a, String b64, String question) {
        android.content.SharedPreferences sp = a.getSharedPreferences("ovo_ai", Context.MODE_PRIVATE);
        String base = sp.getString("base", "");
        String key = sp.getString("key", "");
        String model = sp.getString("model", "");
        if (base.isEmpty() || key.isEmpty()) return "还没填接口地址/密钥，没法让模型看图";
        try {
            String url = base.endsWith("/chat/completions") ? base : base + "/chat/completions";
            JSONObject body = new JSONObject();
            body.put("model", model.isEmpty() ? "deepseek-chat" : model);
            body.put("stream", false);
            JSONArray msgs = new JSONArray();
            msgs.put(new JSONObject().put("role", "user").put("content", new JSONArray()
                    .put(new JSONObject().put("type", "text").put("text", question))
                    .put(new JSONObject().put("type", "image_url")
                            .put("image_url", new JSONObject().put("url", "data:image/jpeg;base64," + b64)))));
            body.put("messages", msgs);
            HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
            c.setRequestMethod("POST");
            c.setDoOutput(true);
            c.setConnectTimeout(20000);
            c.setReadTimeout(90000);
            c.setRequestProperty("Content-Type", "application/json");
            c.setRequestProperty("Authorization", "Bearer " + key);
            OutputStream os = c.getOutputStream();
            os.write(body.toString().getBytes("UTF-8"));
            os.close();
            int code = c.getResponseCode();
            InputStream is = code >= 400 ? c.getErrorStream() : c.getInputStream();
            String raw = is == null ? "" : readAll(is, 200000);
            if (code >= 400) return "模型不接受图片（HTTP " + code + "）：" + shortOf(raw);
            JSONObject j = new JSONObject(raw);
            JSONArray ch = j.optJSONArray("choices");
            if (ch == null || ch.length() == 0) return "模型没给内容：" + shortOf(raw);
            JSONObject msg = ch.optJSONObject(0).optJSONObject("message");
            String text = msg == null ? "" : msg.optString("content", "");
            return text.isEmpty() ? "模型看图后没说话" : text;
        } catch (Throwable t) {
            return "识图失败：" + t.getClass().getSimpleName() + "：" + t.getMessage();
        }
    }

    private static String shortOf(String s) {
        if (s == null) return "";
        return s.length() > 400 ? s.substring(0, 400) + "…" : s;
    }

    static File root(Activity a) {
        File d = a.getExternalFilesDir(null);
        if (d == null) d = a.getFilesDir();
        if (!d.exists()) d.mkdirs();
        return d;
    }

    static File resolve(Activity a, String path) {
        if (path == null || path.trim().isEmpty()) return root(a);
        File f = new File(path.trim());
        if (!f.isAbsolute()) f = new File(root(a), path.trim());
        return f;
    }

    static String run(Activity a, String name, JSONObject args) {
        int sc = scope(a);
        if (sc == 0 && !isAppAction(name)) return "现在 Agent 权限是「仅应用内」，长按 Agent 换成「手机」或「全部访问」才能用这个动作";
        if (sc == 1 && (name.startsWith("shell"))) return "现在 Agent 权限是「手机」，终端命令要长按 Agent 换成「全部访问」";
        try {
            if ("app_friends".equals(name)) {
                JSONObject j = appHttp(a, "GET", "/friends", null);
                if (j == null) return "拿好友列表失败（可能没登录）";
                JSONArray arr = j.optJSONArray("friends");
                if (arr == null || arr.length() == 0) return "好友列表是空的";
                StringBuilder sb = new StringBuilder("好友 " + arr.length() + " 个：\n");
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject u = arr.optJSONObject(i);
                    if (u == null) continue;
                    sb.append(u.optString("name")).append(" · id=").append(u.optString("id")).append('\n');
                }
                return sb.toString();
            }
            if ("app_send".equals(name)) {
                String target = args.optString("target", "");
                String text = args.optString("text", "");
                if (target.isEmpty() || text.isEmpty()) return "要给我「谁」和「说什么」";
                JSONObject j = appHttp(a, "GET", "/friends", null);
                if (j == null) return "拿好友列表失败（可能没登录）";
                JSONArray arr = j.optJSONArray("friends");
                JSONObject hit = null;
                int hits = 0;
                for (int i = 0; arr != null && i < arr.length(); i++) {
                    JSONObject u = arr.optJSONObject(i);
                    if (u == null) continue;
                    String nm = u.optString("name");
                    if (nm.equals(target) || String.valueOf(u.optString("id")).equals(target)
                            || nm.toLowerCase().contains(target.toLowerCase())) { hit = u; hits++; }
                }
                if (hit == null) return "没找到「" + target + "」，可以先 app_friends 看列表";
                if (hits > 1) return "「" + target + "」匹配到 " + hits + " 个人，说清楚（用 id）";
                JSONObject body = new JSONObject();
                body.put("to", hit.opt("id"));
                body.put("content", text);
                body.put("type", "text");
                JSONObject r = appHttp(a, "POST", "/send", body);
                if (r == null) return "发送失败（网络或登录问题）";
                boolean ok = r.optBoolean("ok", true);
                return ok ? ("已发给 " + hit.optString("name") + "：" + text) : ("发送失败：" + r.optString("error"));
            }
            if ("app_forum_post".equals(name)) {
                String text = args.optString("text", "").trim();
                if (text.isEmpty()) return "帖子正文是空的";
                JSONArray tags = new JSONArray();
                java.util.regex.Matcher m = java.util.regex.Pattern.compile("#([^\\s#]+)").matcher(text);
                while (m.find() && tags.length() < 5) {
                    String t = m.group(1);
                    boolean dup = false;
                    for (int i = 0; i < tags.length(); i++) if (t.equals(tags.optString(i))) dup = true;
                    if (!dup) tags.put(t);
                }
                JSONObject body = new JSONObject();
                body.put("text", text);
                body.put("tags", tags);
                body.put("images", new JSONArray());
                JSONObject r = appHttp(a, "POST", "/forum_post", body);
                if (r == null) return "发帖失败（网络或登录问题）";
                return r.optBoolean("ok", true) ? ("已发帖：" + text) : ("发帖失败：" + r.optString("error"));
            }
            if ("app_forum_like".equals(name)) {
                String pid = args.optString("pid", "").trim();
                JSONObject body = new JSONObject();
                if (pid.isEmpty()) {
                    JSONObject list = appHttp(a, "GET", "/forum_posts?page=1&size=1", null);
                    JSONArray posts = list == null ? null : list.optJSONArray("posts");
                    if (posts == null || posts.length() == 0) return "没取到帖子列表，没法点赞";
                    JSONObject p0 = posts.optJSONObject(0);
                    pid = p0 == null ? posts.optString(0) : p0.optString("id");
                }
                body.put("pid", pid);
                JSONObject r = appHttp(a, "POST", "/forum_like", body);
                if (r == null) return "点赞失败（网络或登录问题）";
                return r.optBoolean("ok", true) ? ("已点赞帖子 " + pid) : ("点赞失败：" + r.optString("error"));
            }
            if ("app_theme".equals(name)) {
                String mode = args.optString("mode", "").toLowerCase();
                int idx = mode.contains("深") || mode.contains("dark") ? 2
                        : (mode.contains("浅") || mode.contains("light") ? 1 : 0);
                a.getSharedPreferences("ovo", Context.MODE_PRIVATE).edit().putInt("lg.theme", idx).apply();
                Ui.applyPalette(idx, a.getSharedPreferences("ovo", Context.MODE_PRIVATE).getInt("lg.accent", 0xFF6D4CC8));
                AiChatActivity.restartIntoApp(a);
                return idx == 2 ? "已切到深色模式" : (idx == 1 ? "已切到浅色模式" : "已改成跟随系统");
            }
            if ("app_setting".equals(name)) {
                String kv = args.optString("kv", "").trim();
                String[] keys = {"lg.theme", "lg.accent", "ovo_font_level"};
                android.content.SharedPreferences ovo = a.getSharedPreferences("ovo", Context.MODE_PRIVATE);
                if (kv.isEmpty() || kv.equalsIgnoreCase("list")) {
                    StringBuilder sb = new StringBuilder("能改的设置项（key=value）：\n");
                    for (String k : keys) {
                        sb.append(k).append(" = ");
                        sb.append(ovo.contains(k) ? String.valueOf(ovo.getAll().get(k)) : "（默认）").append('\n');
                    }
                    return sb.toString();
                }
                int eq = kv.indexOf('=');
                if (eq <= 0) return "写成 key=value，或者 list 看有哪些";
                String key = kv.substring(0, eq).trim();
                String val = kv.substring(eq + 1).trim();
                boolean known = false;
                for (String k : keys) if (k.equals(key)) known = true;
                if (!known) return key + " 不在我能改的名单里";
                if ("lg.accent".equals(key)) {
                    int c;
                    try { c = (int) Long.parseLong(val.replace("#", "").replace("0x", ""), 16); }
                    catch (Exception e) { return "颜色要写成 6D4CC8 这种"; }
                    ovo.edit().putInt("lg.accent", 0xFF000000 | c).apply();
                    Ui.applyPalette(ovo.getInt("lg.theme", 0), 0xFF000000 | c);
                } else {
                    int n;
                    try { n = Integer.parseInt(val); } catch (Exception e) { return "这个值要写数字"; }
                    if ("lg.theme".equals(key)) {
                        ovo.edit().putInt(key, n).apply();
                        Ui.applyPalette(n, ovo.getInt("lg.accent", 0xFF6D4CC8));
                    } else {
                        ovo.edit().putInt(key, n).apply();
                        a.getSharedPreferences("ovo_font", Context.MODE_PRIVATE).edit().putInt("level", n).apply();
                    }
                }
                AiChatActivity.restartIntoApp(a);
                return "已设置 " + key + " = " + val;
            }
            if ("php_run".equals(name)) {
                String code = args.optString("code", "");
                if (code.trim().isEmpty()) return "PHP 源码是空的";
                if (!code.contains("<?php") && !code.trim().startsWith("<?")) code = "<?php\n" + code;
                File root = PhpBridge.siteRoot(a);
                String[] r = PhpBridge.run(code, "", null, "", "", root.getAbsolutePath(), "index.php", "GET");
                String body = r[0] == null ? "" : r[0];
                String hdr = r.length > 1 && r[1] != null ? r[1].trim() : "";
                if (body.trim().isEmpty() && hdr.isEmpty())
                    return "跑完了，没有输出（PHP 引擎：" + (PhpBridge.ready ? "已加载" : "没加载 " + PhpBridge.loadError()) + "）";
                return (body.length() > 6000 ? body.substring(0, 6000) + "\n…（截断）" : body)
                        + (hdr.isEmpty() ? "" : "\n\n[响应头]\n" + hdr);
            }
            if ("php_file".equals(name)) {
                String rel = args.optString("path", "index.php");
                File root = PhpBridge.siteRoot(a);
                File f = new File(root, rel);
                if (!f.exists()) return "站点目录里没有 " + rel + "（先 site_write 写一个）";
                String[] r = PhpBridge.runFile(f, args.optString("query", ""), null, "", "",
                        root.getAbsolutePath(), "GET");
                String body = r[0] == null ? "" : r[0];
                return body.length() > 6000 ? body.substring(0, 6000) + "\n…（截断）" : body;
            }
            if ("site_write".equals(name)) {
                String rel = args.optString("path", "");
                String content = args.optString("content", "");
                if (rel.isEmpty()) return "要给我文件路径";
                File root = PhpBridge.siteRoot(a);
                File f = new File(root, rel);
                File parent = f.getParentFile();
                if (parent != null && !parent.exists()) parent.mkdirs();
                FileOutputStream fos = new FileOutputStream(f);
                fos.write(content.getBytes("UTF-8"));
                fos.close();
                return "已写入 " + f.getAbsolutePath() + "（" + content.getBytes("UTF-8").length + " 字节）";
            }
            if ("site_read".equals(name)) {
                File root = PhpBridge.siteRoot(a);
                File f = new File(root, args.optString("path", ""));
                if (!f.exists()) return "没有这个文件：" + f.getAbsolutePath();
                String t = readAll(new FileInputStream(f), 200000);
                return t.length() > 8000 ? t.substring(0, 8000) + "\n…（截断）" : t;
            }
            if ("site_list".equals(name)) {
                File root = PhpBridge.siteRoot(a);
                StringBuilder sb = new StringBuilder("站点目录：" + root.getAbsolutePath() + "\n");
                walk(root, root, sb, 0);
                return sb.toString();
            }
            if ("site_start".equals(name)) {
                int p = 8080;
                try { p = Integer.parseInt(args.optString("port", "8080").trim()); } catch (Exception ignored) { }
                return PhpServer.start(a, p);
            }
            if ("site_stop".equals(name)) return PhpServer.stop();
            if ("site_status".equals(name)) return PhpServer.status(a);
            if ("mysql_query".equals(name)) {
                String host = args.optString("host", "127.0.0.1");
                String port = args.optString("port", "3306");
                if (port.trim().isEmpty()) port = "3306";
                String user = args.optString("user", "root");
                String pass = args.optString("password", "");
                String db = args.optString("database", "");
                String sql = args.optString("sql", "");
                if (sql.trim().isEmpty()) return "SQL 是空的";
                StringBuilder php = new StringBuilder();
                php.append("<?php\n");
                php.append("$m = mysqli_connect(").append(q(host)).append(", ").append(q(user)).append(", ")
                   .append(q(pass)).append(", ").append(q(db)).append(", ").append(port).append(");\n");
                php.append("if (!$m) { echo \"连不上：\" . mysqli_connect_error(); exit; }\n");
                php.append("mysqli_set_charset($m, \"utf8mb4\");\n");
                php.append("$r = mysqli_query($m, ").append(q(sql)).append(");\n");
                php.append("if ($r === false) { echo \"SQL 报错：\" . mysqli_error($m); exit; }\n");
                php.append("if ($r === true) { echo \"OK 影响 \" . mysqli_affected_rows($m) . \" 行，自增 \" . mysqli_insert_id($m); exit; }\n");
                php.append("$n = 0;\n");
                php.append("while ($row = mysqli_fetch_assoc($r)) { echo json_encode($row) . \"\\n\"; $n++; if ($n >= 200) break; }\n");
                php.append("echo \"共 \" . $n . \" 行\";\n");
                File root = PhpBridge.siteRoot(a);
                String[] r = PhpBridge.run(php.toString(), "", null, "", "", root.getAbsolutePath(), "mysql.php", "GET");
                String body = r[0] == null ? "" : r[0];
                return body.trim().isEmpty() ? "MySQL 没返回内容" : body;
            }
            if ("img_describe".equals(name)) {
                String path = args.optString("path", "");
                if (path.isEmpty()) return "要给我图片路径";
                File f = resolve(a, path);
                if (!f.exists()) return "图片不存在：" + f.getAbsolutePath();
                String b64 = base64Of(f);
                if (b64 == null) return "图片读不出来";
                String ask = args.optString("prompt", "这张图里是什么？有什么文字？说清楚细节。");
                return visionAsk(a, b64, ask);
            }
            if ("open_url".equals(name)) {
                String url = args.optString("url");
                if (url.isEmpty()) return "缺少 url";
                Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                a.startActivity(i);
                return "已用系统浏览器打开：" + url;
            }
            if ("http_request".equals(name)) {
                String url = args.optString("url");
                String method = args.optString("method", "GET").toUpperCase();
                String body = args.optString("body", "");
                HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
                c.setRequestMethod(method);
                c.setConnectTimeout(15000);
                c.setReadTimeout(25000);
                c.setInstanceFollowRedirects(true);
                c.setRequestProperty("User-Agent", "OVO-AI/1.16 (Android)");
                JSONObject h = args.optJSONObject("headers");
                if (h != null) {
                    Iterator<String> it = h.keys();
                    while (it.hasNext()) { String k = it.next(); c.setRequestProperty(k, h.optString(k)); }
                }
                if (!body.isEmpty() && !"GET".equals(method)) {
                    c.setDoOutput(true);
                    OutputStream os = c.getOutputStream();
                    os.write(body.getBytes("UTF-8"));
                    os.close();
                }
                int code = c.getResponseCode();
                InputStream is = code >= 400 ? c.getErrorStream() : c.getInputStream();
                String text = is == null ? "" : readAll(is, 60000);
                c.disconnect();
                return "HTTP " + code + "\n" + text;
            }
            if ("web_fetch".equals(name)) {
                String url = args.optString("url");
                HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
                c.setConnectTimeout(15000);
                c.setReadTimeout(25000);
                c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) OVO/1.16");
                int code = c.getResponseCode();
                String text = readAll(c.getInputStream(), 120000);
                c.disconnect();
                return "HTTP " + code + "\n" + text;
            }
            if ("download_file".equals(name)) {
                String url = args.optString("url");
                String nm = args.optString("name", "");
                if (nm.isEmpty()) {
                    int q = url.indexOf('?');
                    String p = q > 0 ? url.substring(0, q) : url;
                    nm = p.substring(p.lastIndexOf('/') + 1);
                    if (nm.isEmpty()) nm = "download_" + System.currentTimeMillis();
                }
                File dir = new File(root(a), "Download");
                if (!dir.exists()) dir.mkdirs();
                File out = new File(dir, nm);
                HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
                c.setConnectTimeout(15000);
                c.setReadTimeout(60000);
                c.setRequestProperty("User-Agent", "Mozilla/5.0");
                InputStream is = c.getInputStream();
                FileOutputStream fos = new FileOutputStream(out);
                byte[] buf = new byte[8192];
                int n; long total = 0;
                while ((n = is.read(buf)) > 0) { fos.write(buf, 0, n); total += n; }
                fos.close(); is.close(); c.disconnect();
                return "已下载 " + total + " 字节 → " + out.getAbsolutePath();
            }
            if ("fs_list".equals(name)) {
                File f = resolve(a, args.optString("path", ""));
                if (!f.exists()) return "目录不存在：" + f.getAbsolutePath();
                File[] kids = f.listFiles();
                if (kids == null) return "不是目录：" + f.getAbsolutePath();
                StringBuilder sb = new StringBuilder(f.getAbsolutePath()).append(" 共 ").append(kids.length).append(" 项\n");
                for (int i = 0; i < kids.length && i < 300; i++) {
                    sb.append(kids[i].isDirectory() ? "[目录] " : "[文件] ")
                      .append(kids[i].getName()).append(kids[i].isFile() ? ("  " + kids[i].length() + "B") : "").append('\n');
                }
                return sb.toString();
            }
            if ("fs_read".equals(name)) {
                File f = resolve(a, args.optString("path"));
                if (!f.exists()) return "文件不存在：" + f.getAbsolutePath();
                int max = args.optInt("max", 20000);
                FileInputStream fis = new FileInputStream(f);
                ByteArrayOutputStream bos = new ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n;
                while ((n = fis.read(buf)) > 0 && bos.size() < max) bos.write(buf, 0, Math.min(n, max - bos.size()));
                fis.close();
                return new String(bos.toByteArray(), "UTF-8");
            }
            if ("fs_write".equals(name)) {
                File f = resolve(a, args.optString("path"));
                File parent = f.getParentFile();
                if (parent != null && !parent.exists()) parent.mkdirs();
                FileOutputStream fos = new FileOutputStream(f, false);
                fos.write(args.optString("content", "").getBytes("UTF-8"));
                fos.close();
                return "已写入 " + f.length() + " 字节 → " + f.getAbsolutePath();
            }
            if ("fs_rename".equals(name)) {
                File from = resolve(a, args.optString("from"));
                File to = resolve(a, args.optString("to"));
                if (!from.exists()) return "源不存在：" + from.getAbsolutePath();
                File p = to.getParentFile();
                if (p != null && !p.exists()) p.mkdirs();
                if (to.exists()) to.delete();
                boolean ok = from.renameTo(to);
                return ok ? ("已重命名 → " + to.getAbsolutePath()) : ("重命名失败（跨分区？）：" + from.getAbsolutePath());
            }
            if ("fs_delete".equals(name)) {
                File f = resolve(a, args.optString("path"));
                if (!f.exists()) return "不存在：" + f.getAbsolutePath();
                boolean ok = del(f);
                return ok ? ("已删除 " + f.getAbsolutePath()) : ("删除失败：" + f.getAbsolutePath());
            }
            if ("clipboard_get".equals(name)) {
                ClipboardManager cm = (ClipboardManager) a.getSystemService(Context.CLIPBOARD_SERVICE);
                ClipData d = cm.getPrimaryClip();
                if (d == null || d.getItemCount() == 0) return "（剪贴板为空）";
                return String.valueOf(d.getItemAt(0).coerceToText(a));
            }
            if ("clipboard_set".equals(name)) {
                ClipboardManager cm = (ClipboardManager) a.getSystemService(Context.CLIPBOARD_SERVICE);
                cm.setPrimaryClip(ClipData.newPlainText("OVO", args.optString("text", "")));
                return "已写入剪贴板";
            }
            if ("toast".equals(name)) {
                a.runOnUiThread(() -> Toast.makeText(a, args.optString("text", ""), Toast.LENGTH_SHORT).show());
                return "已提示";
            }
            if ("device_info".equals(name)) {
                android.util.DisplayMetrics dm = a.getResources().getDisplayMetrics();
                File r = root(a);
                return "机型：" + Build.MANUFACTURER + " " + Build.MODEL
                        + "\n系统：Android " + Build.VERSION.RELEASE + " (SDK " + Build.VERSION.SDK_INT + ")"
                        + "\n屏幕：" + dm.widthPixels + "x" + dm.heightPixels + " @" + dm.densityDpi + "dpi"
                        + "\nApp 目录：" + r.getAbsolutePath()
                        + "\n可用空间：" + (r.getUsableSpace() / 1024 / 1024) + "MB / 共 " + (r.getTotalSpace() / 1024 / 1024) + "MB";
            }
            if ("app_list".equals(name)) {
                android.content.pm.PackageManager pm = a.getPackageManager();
                java.util.List<android.content.pm.ApplicationInfo> apps =
                        pm.getInstalledApplications(android.content.pm.PackageManager.GET_META_DATA);
                java.util.List<String> lines = new java.util.ArrayList<>();
                for (android.content.pm.ApplicationInfo ai : apps) {
                    if (pm.getLaunchIntentForPackage(ai.packageName) == null) continue;
                    lines.add(pm.getApplicationLabel(ai) + "  " + ai.packageName);
                }
                java.util.Collections.sort(lines);
                StringBuilder sb = new StringBuilder("可启动应用 ").append(lines.size()).append(" 个\n");
                for (int i = 0; i < lines.size() && i < 200; i++) sb.append(lines.get(i)).append('\n');
                return sb.toString();
            }
            if ("open_app".equals(name)) {
                String pkg = args.optString("package", "");
                String nm = args.optString("name", "");
                android.content.pm.PackageManager pm = a.getPackageManager();
                Intent i = null;
                if (!pkg.isEmpty()) i = pm.getLaunchIntentForPackage(pkg);
                if (i == null && !nm.isEmpty()) {
                    for (android.content.pm.ApplicationInfo ai : pm.getInstalledApplications(0)) {
                        String label = String.valueOf(pm.getApplicationLabel(ai));
                        if (label.toLowerCase().contains(nm.toLowerCase())) { i = pm.getLaunchIntentForPackage(ai.packageName); pkg = ai.packageName; break; }
                    }
                }
                if (i == null) return "没找到这个应用：" + (pkg.isEmpty() ? nm : pkg);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                a.startActivity(i);
                return "已打开 " + pkg;
            }
            if ("share_text".equals(name)) {
                Intent i = new Intent(Intent.ACTION_SEND);
                i.setType("text/plain");
                i.putExtra(Intent.EXTRA_TEXT, args.optString("text", ""));
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                a.startActivity(Intent.createChooser(i, "分享").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                return "已调起分享";
            }
            if ("ask_user".equals(name)) {
                return askUser(a, args.optString("question", "需要你确认"), args.optJSONArray("options"));
            }
            if ("wait".equals(name)) {
                int s = Math.min(30, Math.max(1, args.optInt("seconds", 3)));
                SystemClock.sleep(s * 1000L);
                return "已等待 " + s + " 秒";
            }
            if ("shell".equals(name)) {
                String cmd = args.optString("command", "");
                if (cmd.trim().isEmpty()) return "缺少 command";
                return shell(a, cmd, args.optInt("timeout", 30), args.optString("cwd", ""));
            }
            if ("shell_bg".equals(name)) {
                return shellBg(a, args.optString("command", ""), args.optString("cwd", ""));
            }
            if ("shell_kill".equals(name)) {
                return shellKill(a, args.optString("pid", "all"));
            }
            if ("log_read".equals(name)) {
                File f = new File(root(a), "ai_log.txt");
                if (!f.exists()) return "（还没有日志）";
                FileInputStream fis = new FileInputStream(f);
                String s = readAll(fis, 40000);
                fis.close();
                return s;
            }
            return "未知动作：" + name;
        } catch (Throwable t) {
            return "报错：" + t.getClass().getSimpleName() + " " + t.getMessage();
        }
    }

    /* ---------------- 终端 ---------------- */

    static File cwd(Activity a) {
        String p = a.getSharedPreferences("ovo_ai", Context.MODE_PRIVATE).getString("cwd", "");
        File f = p.isEmpty() ? root(a) : new File(p);
        if (!f.isDirectory()) f = root(a);
        return f;
    }

    static String shell(Activity a, String command, int timeout, String cwdPath) {
        StringBuilder out = new StringBuilder();
        try {
            File dir = (cwdPath == null || cwdPath.trim().isEmpty()) ? cwd(a) : resolve(a, cwdPath);
            if (!dir.isDirectory()) dir = root(a);
            a.getSharedPreferences("ovo_ai", Context.MODE_PRIVATE).edit().putString("cwd", dir.getAbsolutePath()).apply();
            ProcessBuilder pb = new ProcessBuilder("/system/bin/sh", "-c", command);
            pb.directory(dir);
            pb.redirectErrorStream(true);
            final Process p = pb.start();
            final java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
            Thread reader = new Thread(() -> {
                try {
                    InputStream is = p.getInputStream();
                    byte[] buf = new byte[8192];
                    int n;
                    while ((n = is.read(buf)) > 0) {
                        synchronized (bos) { if (bos.size() < 200000) bos.write(buf, 0, n); }
                    }
                } catch (Exception ignored) { }
            });
            reader.start();
            boolean done = p.waitFor(timeout <= 0 ? 30 : Math.min(120, timeout), java.util.concurrent.TimeUnit.SECONDS);
            if (!done) { p.destroy(); out.append("（超时，已强制结束）\n"); }
            reader.join(2000);
            int code = done ? p.exitValue() : -1;
            String text;
            synchronized (bos) { text = new String(bos.toByteArray(), "UTF-8"); }
            return "cwd=" + dir.getAbsolutePath() + "\nexit=" + code + "\n" + (text.isEmpty() ? "（无输出）" : text);
        } catch (Throwable t) {
            return "报错：" + t.getClass().getSimpleName() + " " + t.getMessage();
        }
    }

    private static final java.util.List<Process> BG = new java.util.ArrayList<>();

    static String shellBg(Activity a, String command, String cwdPath) {
        try {
            File dir = (cwdPath == null || cwdPath.trim().isEmpty()) ? cwd(a) : resolve(a, cwdPath);
            ProcessBuilder pb = new ProcessBuilder("/system/bin/sh", "-c", command);
            pb.directory(dir);
            pb.redirectErrorStream(true);
            pb.redirectOutput(ProcessBuilder.Redirect.appendTo(new File(root(a), "bg_out.log")));
            Process p = pb.start();
            synchronized (BG) { BG.add(p); }
            Thread watcher = new Thread(() -> {
                try { p.waitFor(); } catch (Exception ignored) { }
                synchronized (BG) { BG.remove(p); }
            });
            watcher.setDaemon(true);
            watcher.start();
            String pid;
            try {
                java.lang.reflect.Field f = p.getClass().getDeclaredField("pid");
                f.setAccessible(true);
                pid = String.valueOf(f.getInt(p));
            } catch (Throwable t) { pid = "未知"; }
            return "已在后台启动 pid=" + pid + "\n输出追加到 " + new File(root(a), "bg_out.log").getAbsolutePath() + "\n用 fs_read 看日志";
        } catch (Throwable t) {
            return "报错：" + t.getClass().getSimpleName() + " " + t.getMessage();
        }
    }

    static String shellKill(Activity a, String pid) {
        try {
            if ("all".equalsIgnoreCase(pid.trim())) {
                synchronized (BG) { for (Process p : BG) p.destroy(); BG.clear(); }
                return "已杀掉全部后台命令";
            }
            Process p = Runtime.getRuntime().exec(new String[]{"/system/bin/sh", "-c", "kill -9 " + pid.trim()});
            p.waitFor();
            return "已发 kill -9 " + pid;
        } catch (Throwable t) {
            return "报错：" + t.getMessage();
        }
    }

    /* ---------------- 聊天软件自己的接口 ---------------- */

    static JSONObject appHttp(Activity a, String method, String path, JSONObject body) {
        if (App.token == null || App.token.isEmpty()) return null;
        HttpURLConnection c = null;
        try {
            String url = Config.ORIGIN + path;
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setRequestMethod(method);
            c.setConnectTimeout(12000);
            c.setReadTimeout(40000);
            c.setRequestProperty("Accept", "application/json");
            c.setRequestProperty("Referer", Config.ORIGIN + "/");
            c.setRequestProperty("X-OVO-Client", Api.CLIENT_KEY);
            c.setRequestProperty("X-Token", App.token);
            if ("POST".equals(method)) {
                c.setDoOutput(true);
                c.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                OutputStream os = c.getOutputStream();
                os.write((body == null ? new JSONObject() : body).toString().getBytes("UTF-8"));
                os.close();
            }
            int code = c.getResponseCode();
            InputStream is = code >= 400 ? c.getErrorStream() : c.getInputStream();
            String text = is == null ? "" : readAll(is, 200000);
            c.disconnect();
            if (text.trim().isEmpty()) return null;
            return new JSONObject(text);
        } catch (Throwable t) {
            if (c != null) c.disconnect();
            return null;
        }
    }

    private static String askUser(final Activity a, final String q, final JSONArray options) {
        final CountDownLatch latch = new CountDownLatch(1);
        final AtomicReference<String> answer = new AtomicReference<>("");
        a.runOnUiThread(() -> {
            AlertDialog.Builder b = new AlertDialog.Builder(a);
            b.setTitle("AI 问你");
            b.setMessage(q);
            b.setCancelable(false);
            if (options != null && options.length() > 0) {
                CharSequence[] items = new CharSequence[options.length()];
                for (int i = 0; i < options.length(); i++) items[i] = options.optString(i);
                b.setItems(items, (d, which) -> { answer.set(items[which].toString()); d.dismiss(); latch.countDown(); });
                b.setNegativeButton("不回答", (d, w) -> { answer.set("（用户跳过）"); d.dismiss(); latch.countDown(); });
            } else {
                b.setPositiveButton("知道了", (d, w) -> { answer.set("用户看到了提示，让我继续"); d.dismiss(); latch.countDown(); });
            }
            b.show();
        });
        try { latch.await(); } catch (InterruptedException ignored) { }
        String s = answer.get();
        return (s == null || s.isEmpty()) ? "（用户没回答）" : s;
    }

    private static boolean del(File f) {
        if (f.isDirectory()) {
            File[] kids = f.listFiles();
            if (kids != null) for (File k : kids) del(k);
        }
        return f.delete();
    }

    static String readAll(InputStream is, int max) throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = is.read(buf)) > 0 && bos.size() < max) bos.write(buf, 0, Math.min(n, max - bos.size()));
        return new String(bos.toByteArray(), "UTF-8");
    }
}
