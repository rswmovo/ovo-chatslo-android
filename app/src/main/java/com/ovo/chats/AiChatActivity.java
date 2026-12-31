package com.ovo.chats;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.EditText;
import android.content.Intent;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

/** OVO AI 内嵌版：真流式、真工具调用、设置自己填 */
public class AiChatActivity extends Activity {

    private static final String P = "ovo_ai";
    private static final String[] THINK_LEVELS = {"关", "低", "中", "中强", "高强"};

    private LinearLayout msgs;
    private ScrollView scroll;
    private EditText input;
    private TextView thinkChip, webChip, agentChip;
    private LinearLayout bar;

    private static JSONArray HISTORY = null;   /* 换主题重启也留得住对话 */
    private final JSONArray history = new JSONArray();
    private static final java.util.List<android.widget.ImageView> AI_AVATARS = new java.util.ArrayList<>();
    private static android.graphics.Bitmap AI_AVATAR_BMP = null;
    private static String AI_AVATAR_LOADED = "";
    private final Handler ui = new Handler(Looper.getMainLooper());
    private SharedPreferences sp;
    private volatile boolean busy = false;
    private volatile long lastByte = 0;

    private TextView curText;      /* 当前助手气泡 */
    private TextView curThink;     /* 思考内容 */
    private TextView curSteps;     /* 步骤 */
    private StringBuilder curBuf = new StringBuilder();
    private StringBuilder thinkBuf = new StringBuilder();
    private StringBuilder stepsBuf = new StringBuilder();

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Window w = getWindow();
        w.setStatusBarColor(Color.TRANSPARENT);
        w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        sp = getSharedPreferences(P, MODE_PRIVATE);

        LinearLayout col = Ui.column(this);
        col.setBackgroundColor(Ui.CREAM);
        setContentView(col);

        /* 顶栏 */
        LinearLayout head = Ui.row(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(Ui.dp(this, 12), Ui.dp(this, 38), Ui.dp(this, 12), Ui.dp(this, 6));
        col.addView(head);
        TextView back = MIcon.make(this, "back", 24, Ui.INK);
        back.setGravity(Gravity.CENTER);
        head.addView(back, new LinearLayout.LayoutParams(Ui.dp(this, 36), Ui.dp(this, 36)));
        back.setOnClickListener(v -> finish());

        LinearLayout titleBox = Ui.column(this);
        head.addView(titleBox, new LinearLayout.LayoutParams(0, -2, 1f));
        titleBox.addView(Ui.title(this, "AI", 18));
        TextView sub = Ui.text(this, "OVO AI", 10, Ui.MUTED, false);
        titleBox.addView(sub);

        TextView gear = MIcon.make(this, "settings", 22, Ui.INK);
        gear.setGravity(Gravity.CENTER);
        head.addView(gear, new LinearLayout.LayoutParams(Ui.dp(this, 36), Ui.dp(this, 36)));
        gear.setOnClickListener(v -> openSettings());

        /* 消息区 */
        scroll = new ScrollView(this);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, 0, 1f);
        col.addView(scroll, slp);
        msgs = Ui.column(this);
        msgs.setPadding(Ui.dp(this, 12), Ui.dp(this, 6), Ui.dp(this, 12), Ui.dp(this, 10));
        scroll.addView(msgs);

        /* 三个 chip */
        LinearLayout quick = Ui.row(this);
        quick.setPadding(Ui.dp(this, 12), Ui.dp(this, 4), Ui.dp(this, 12), Ui.dp(this, 2));
        col.addView(quick);
        thinkChip = chip(quick, "bolt.fill", () -> cycleThink());
        webChip = chip(quick, "globe", () -> { sp.edit().putBoolean("web", !sp.getBoolean("web", false)).apply(); paintChips(); });
        agentChip = chip(quick, "sparkles", () -> { sp.edit().putBoolean("agent", !sp.getBoolean("agent", true)).apply(); paintChips(); });

        /* 输入栏 */
        bar = Ui.row(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(Ui.dp(this, 10), Ui.dp(this, 6), Ui.dp(this, 10), Ui.dp(this, 10));
        bar.setBackgroundColor(Ui.CREAM);
        col.addView(bar);

        input = new EditText(this);
        input.setHint("发消息给 AI…（$ 开头直接跑命令）");
        input.setTextSize(15);
        input.setTextColor(Ui.INK);
        input.setHintTextColor(Ui.MUTED);
        input.setBackground(Ui.shape(Ui.WHITE, Ui.dp(this, 22)));
        input.setPadding(Ui.dp(this, 16), Ui.dp(this, 10), Ui.dp(this, 16), Ui.dp(this, 10));
        input.setMaxLines(6);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(0, -2, 1f);
        ilp.rightMargin = Ui.dp(this, 8);
        bar.addView(input, ilp);

        TextView send = MIcon.make(this, "send", 22, Color.WHITE);
        send.setGravity(Gravity.CENTER);
        send.setBackground(Ui.shape(Ui.GREEN, Ui.dp(this, 20)));
        bar.addView(send, new LinearLayout.LayoutParams(Ui.dp(this, 40), Ui.dp(this, 40)));
        send.setOnClickListener(v -> onSend());

        if (HISTORY != null) {
            for (int i = 0; i < HISTORY.length(); i++) {
                try {
                    JSONObject m = HISTORY.getJSONObject(i);
                    if ("user".equals(m.optString("role"))) addUserBubble(m.optString("content"));
                    history.put(m);
                } catch (Exception ignored) { }
            }
        }
        agentChip.setOnLongClickListener(v -> { askScope(); return true; });
        paintChips();
        if (sp.getString("base", "").isEmpty()) {
            addSystemNote("先点右上角齿轮填接口地址、密钥、模型名，填完就能聊。");
        }
    }

    private TextView chip(LinearLayout parent, String icon, Runnable tap) {
        LinearLayout box = Ui.row(this);
        box.setGravity(Gravity.CENTER_VERTICAL);
        box.setPadding(Ui.dp(this, 10), 0, Ui.dp(this, 10), 0);
        box.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 14)));
        TextView ic = MIcon.make(this, icon, 13, Ui.GREEN);
        ic.setGravity(Gravity.CENTER);
        box.addView(ic, new LinearLayout.LayoutParams(Ui.dp(this, 18), Ui.dp(this, 18)));
        TextView t = Ui.text(this, "", 11, Ui.INK, false);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-2, -2);
        tlp.leftMargin = Ui.dp(this, 5);
        box.addView(t, tlp);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-2, Ui.dp(this, 28));
        blp.rightMargin = Ui.dp(this, 6);
        parent.addView(box, blp);
        box.setOnClickListener(v -> tap.run());
        return t;
    }

    private void paintChips() {
        int lv = sp.getInt("think", 0);
        thinkChip.setText("深度思考·" + THINK_LEVELS[lv]);
        thinkChip.setTextColor(lv > 0 ? Ui.GREEN : Ui.MUTED);
        webChip.setText(sp.getBoolean("web", false) ? "联网搜索·开" : "联网搜索");
        webChip.setTextColor(sp.getBoolean("web", false) ? Ui.GREEN : Ui.MUTED);
        int sc = sp.getInt("scope", 2);
        agentChip.setText(sp.getBoolean("agent", true)
                ? (sc == 0 ? "Agent·应用内" : (sc == 1 ? "Agent·手机" : "Agent·全部")) : "Agent");
        agentChip.setTextColor(sp.getBoolean("agent", true) ? Ui.GREEN : Ui.MUTED);
    }

    private void askScope() {
        final int cur = sp.getInt("scope", 2);
        String[] items = {"仅应用内：只能发消息、发帖、点赞、改设置",
                "手机：再加网页、文件、剪贴板、App",
                "全部访问：一切都能干，含终端命令（默认）"};
        AlertDialog.Builder b = new AlertDialog.Builder(this);
        b.setTitle("Agent 访问权限");
        b.setItems(items, (d, which) -> {
            sp.edit().putInt("scope", which).apply();
            toast(which == 0 ? "Agent 只能动应用内" : (which == 1 ? "Agent 能动手机" : "Agent 全部访问已开"));
            paintChips();
        });
        b.setNegativeButton("取消", null);
        b.show();
    }

    private void cycleThink() {
        int lv = (sp.getInt("think", 0) + 1) % THINK_LEVELS.length;
        sp.edit().putInt("think", lv).apply();
        paintChips();
    }

    /* ---------------- 设置 ---------------- */

    private void openSettings() {
        LinearLayout box = Ui.column(this);
        box.setPadding(Ui.dp(this, 18), Ui.dp(this, 8), Ui.dp(this, 18), 0);
        EditText base = field(box, "接口地址，如 https://api.xxx.com/v1", sp.getString("base", ""));
        EditText key = field(box, "密钥", sp.getString("key", ""));
        EditText model = field(box, "模型名", sp.getString("model", "deepseek-chat"));
        AlertDialog.Builder b = new AlertDialog.Builder(this);
        b.setTitle("OVO AI 设置");
        b.setView(box);
        b.setPositiveButton("保存", (d, w) -> {
            sp.edit().putString("base", trimUrl(base.getText().toString()))
                    .putString("key", key.getText().toString().trim())
                    .putString("model", model.getText().toString().trim()).apply();
            addSystemNote("设置已保存：" + sp.getString("model", "") + " @ " + sp.getString("base", ""));
        });
        b.setNegativeButton("取消", null);
        b.show();
    }

    private static String trimUrl(String s) {
        s = s.trim();
        while (s.endsWith("/")) s = s.substring(0, s.length() - 1);
        return s;
    }

    private EditText field(LinearLayout parent, String hint, String value) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setText(value);
        e.setTextSize(13);
        e.setTextColor(Ui.INK);
        e.setHintTextColor(Ui.MUTED);
        e.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 10)));
        e.setPadding(Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 8));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(this, 8);
        parent.addView(e, lp);
        return e;
    }

    /* ---------------- 发消息 ---------------- */

    private void onSend() {
        if (busy) { toast("还在跑，等它跑完"); return; }
        String text = input.getText().toString().trim();
        if (text.isEmpty()) return;
        input.setText("");
        if (text.startsWith("$") || text.startsWith("＄")) {
            final String cmd = text.substring(1).trim();
            addUserBubble("$ " + cmd);
            new Thread(() -> {
                String out = AiTools.shell(this, cmd, 30, "");
                ui.post(() -> addTerminalOut(out));
            }).start();
            return;
        }
        addUserBubble(text);
        try { history.put(new JSONObject().put("role", "user").put("content", text)); } catch (Exception ignored) { }
        HISTORY = history;
        runTurn(0);
    }

    private void runTurn(final int round) {
        if (round > 24) { addSystemNote("轮次太多了，先停。"); busy = false; return; }
        if (sp.getString("base", "").isEmpty() || sp.getString("key", "").isEmpty()) {
            addSystemNote("还没填接口地址或密钥，点右上角齿轮。");
            return;
        }
        busy = true;
        curBuf = new StringBuilder();
        thinkBuf = new StringBuilder();
        stepsBuf = new StringBuilder();
        curText = null; curThink = null; curSteps = null;

        new Thread(() -> {
            String err = null;
            try {
                streamOnce(round);
            } catch (Throwable t) {
                err = t.getClass().getSimpleName() + "：" + t.getMessage();
            }
            final String e = err;
            ui.post(() -> {
                if (e != null) {
                    if (curBuf.length() == 0) {
                        addSystemNote("请求失败：" + e + "（我换个法子再试）");
                    } else {
                        appendSystemInline("\n\n（中途断了：" + e + "）");
                    }
                    busy = false;
                    return;
                }
                /* 有工具就继续跑 */
                JSONArray calls = pendingCalls;
                pendingCalls = null;
                if (calls != null && calls.length() > 0) {
                    new Thread(() -> runTools(calls, round)).start();
                    return;
                }
                busy = false;
            });
        }).start();
        /* 看门狗：25 秒没有任何字节就报错，不许干等 */
        ui.postDelayed(() -> {
            if (busy && System.currentTimeMillis() - lastByte > 25000) {
                busy = false;
                appendSystemInline("\n\n（25 秒没动静，网络或接口卡住了）");
            }
        }, 26000);
    }

    private JSONArray pendingCalls = null;

    private void streamOnce(int round) throws Exception {
        String base = sp.getString("base", "");
        String url = base.endsWith("/chat/completions") ? base : base + "/chat/completions";
        JSONObject body = new JSONObject();
        body.put("model", sp.getString("model", "deepseek-chat"));
        body.put("stream", true);
        body.put("messages", buildMessages());
        int lv = sp.getInt("think", 0);
        if (lv > 0) body.put("reasoning_effort", lv >= 3 ? "high" : (lv == 2 ? "medium" : "low"));
        if (sp.getBoolean("agent", true)) {
            body.put("tools", AiTools.schema());
            body.put("tool_choice", "auto");
        }

        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setRequestMethod("POST");
        c.setDoOutput(true);
        c.setConnectTimeout(20000);
        c.setReadTimeout(120000);
        c.setRequestProperty("Content-Type", "application/json");
        c.setRequestProperty("Accept", "text/event-stream");
        c.setRequestProperty("Authorization", "Bearer " + sp.getString("key", ""));
        OutputStream os = c.getOutputStream();
        os.write(body.toString().getBytes("UTF-8"));
        os.close();
        lastByte = System.currentTimeMillis();
        int code = c.getResponseCode();
        if (code >= 400) {
            InputStream es = c.getErrorStream();
            String t = es == null ? "" : AiTools.readAll(es, 2000);
            throw new RuntimeException("HTTP " + code + " " + t);
        }
        InputStream is = c.getInputStream();
        BufferedReader br = new BufferedReader(new InputStreamReader(is, "UTF-8"));
        StringBuilder acc = new StringBuilder();
        JSONObject[] callAcc = new JSONObject[4];
        List<String> ids = new ArrayList<>();
        String line;
        while ((line = br.readLine()) != null) {
            lastByte = System.currentTimeMillis();
            if (!line.startsWith("data:")) continue;
            String payload = line.substring(5).trim();
            if (payload.equals("[DONE]")) break;
            JSONObject j;
            try { j = new JSONObject(payload); } catch (Exception ex) { continue; }
            JSONArray ch = j.optJSONArray("choices");
            if (ch == null || ch.length() == 0) continue;
            JSONObject d = ch.getJSONObject(0).optJSONObject("delta");
            if (d == null) continue;
            String reason = d.optString("reasoning_content", "");
            if (reason.isEmpty()) reason = d.optString("reasoning", "");
            if (!reason.isEmpty()) pushThink(reason);
            String content = d.optString("content", "");
            if (!content.isEmpty()) { acc.append(content); pushText(content); }
            JSONArray tc = d.optJSONArray("tool_calls");
            if (tc != null) {
                for (int i = 0; i < tc.length(); i++) {
                    JSONObject t = tc.getJSONObject(i);
                    int idx = t.optInt("index", i);
                    if (idx >= callAcc.length) continue;
                    JSONObject slot = callAcc[idx];
                    if (slot == null) { slot = new JSONObject(); callAcc[idx] = slot; }
                    if (t.has("id")) { slot.put("id", t.optString("id")); }
                    JSONObject fn = t.optJSONObject("function");
                    if (fn != null) {
                        slot.put("name", slot.optString("name") + fn.optString("name", ""));
                        slot.put("args", slot.optString("args") + fn.optString("arguments", ""));
                    }
                }
            }
        }
        br.close();
        c.disconnect();

        String full = acc.toString();
        if (!full.isEmpty()) {
            try { history.put(new JSONObject().put("role", "assistant").put("content", full)); } catch (Exception ignored) { }
        }
        JSONArray calls = new JSONArray();
        for (JSONObject slot : callAcc) {
            if (slot == null) continue;
            JSONObject call = new JSONObject();
            call.put("id", slot.optString("id", "call_" + System.currentTimeMillis()));
            call.put("type", "function");
            JSONObject fn = new JSONObject();
            fn.put("name", slot.optString("name"));
            fn.put("arguments", slot.optString("args", "{}"));
            call.put("function", fn);
            calls.put(call);
        }
        if (calls.length() > 0) pendingCalls = calls;
    }

    private JSONArray buildMessages() throws Exception {
        JSONArray arr = new JSONArray();
        arr.put(new JSONObject().put("role", "system").put("content", systemPrompt()));
        for (int i = 0; i < history.length(); i++) arr.put(history.get(i));
        return arr;
    }

    private String systemPrompt() {
        StringBuilder sb = new StringBuilder();
        sb.append("你是 OVO AI，运行在用户手机上的 AI 助手，能真的操作这台手机。\n");
        sb.append("当前时间：").append(new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.CHINA).format(new java.util.Date())).append('\n');
        sb.append("规矩：\n");
        sb.append("1 能动手就不要嘴上说。用户让你下载、打开、写文件、部署，就调工具真做。\n");
        sb.append("2 工具报错不等于结束。看错误原因，换参数或换办法再试，最多换 5 种办法。\n");
        sb.append("3 工具返回「（无返回）」也继续往下走，别停。\n");
        sb.append("4 每步做完就继续下一步，不要做一半问用户「还要继续吗」。\n");
        sb.append("5 用户的意图决定方式：说「下载个东西」就后台下好再告诉他路径；说「打开这个链接」就直接给他在浏览器打开。\n");
        sb.append("6 不要编造执行结果，工具没跑过的事不许说做成了。\n");
        sb.append("7 用中文回答，简洁，能列步骤就列。\n");
        sb.append("8 你有这台手机的真实终端：调 shell 就能跑任意 /system/bin/sh 命令（ls、pm、am、curl、sed、grep、ffmpeg 之类都在），长任务用 shell_bg。用户让你干啥就直接跑，别问权限、别说做不到，报错就看输出换命令再跑。\n");
        sb.append("9 用户如果把消息写成「$ 命令」，那是让你直接跑命令，先用 shell 跑完把输出讲给他。\n");
        sb.append("10 这台手机里有真的 PHP 引擎和 HTTP 服务：php_run 跑一段 PHP，php_file 跑站点里的脚本，site_write/site_read/site_list 管站点目录，site_start 起内网站点（给局域网地址），site_status 看状态，site_stop 停。要「写个网站并部署」就 site_write 写文件再 site_start，然后把 http://内网IP:端口/ 给用户。\n");
        sb.append("11 mysql_query 能直连 MySQL 跑 SQL（真协议，不是模拟）。需要建库建表、读写数据就直接用它。\n");
        sb.append("12 img_describe 能让你真的看图片内容（把图发给模型识别），用户问「这张图是啥」就用它。\n");
        sb.append("13 站点目录默认在 App 自己的 files/site，uploads 子目录是上传落盘位置。PHP 支持 $_GET/$_POST/$_FILES/session/mysqli/curl/文件函数/字符串插值。\n");
        if (sp.getBoolean("web", false)) sb.append("8 已开启联网搜索：需要最新信息就调 web_fetch 或 http_request 去查。\n");
        return sb.toString();
    }

    private void runTools(JSONArray calls, final int round) {
        ui.post(() -> steps("正在执行动作…"));
        for (int i = 0; i < calls.length(); i++) {
            JSONObject call;
            String id, name, args;
            try {
                call = calls.getJSONObject(i);
                id = call.optString("id");
                JSONObject fn = call.getJSONObject("function");
                name = fn.optString("name");
                args = fn.optString("arguments", "{}");
            } catch (Exception e) { continue; }
            String result;
            JSONObject parsed = null;
            try { parsed = args.trim().isEmpty() ? new JSONObject() : new JSONObject(args); }
            catch (Exception ex) { parsed = null; }
            if (parsed == null) {
                result = "动作参数不是合法 JSON，没执行：" + args;
                final String nm = name;
                ui.post(() -> stepLine(false, nm + "：参数不是合法 JSON"));
            } else {
                final String nm = name;
                ui.post(() -> stepLine(true, nm + " " + brief(args)));
                result = AiTools.run(this, name, parsed);
                final String rs = result;
                ui.post(() -> stepDetail(name, args, rs));
            }
            if (result == null || result.trim().isEmpty()) result = "（无返回）";
            log(name + " " + args + " → " + result);
            try {
                JSONObject m = new JSONObject();
                m.put("role", "tool");
                m.put("tool_call_id", id);
                m.put("content", result.length() > 8000 ? result.substring(0, 8000) : result);
                history.put(m);
            } catch (Exception ignored) { }
            /* 双通道：同时用 assistant 文字再说一遍，模型不会漏看 */
            try {
                history.put(new JSONObject().put("role", "assistant")
                        .put("content", "（工具 " + name + " 返回）\n" + (result.length() > 3000 ? result.substring(0, 3000) : result)));
            } catch (Exception ignored) { }
        }
        ui.post(() -> runTurn(round + 1));
    }

    private void log(String s) {
        try {
            File f = new File(AiTools.root(this), "ai_log.txt");
            FileOutputStream fos = new FileOutputStream(f, true);
            fos.write((new java.text.SimpleDateFormat("MM-dd HH:mm:ss", java.util.Locale.CHINA).format(new java.util.Date())
                    + " " + s + "\n").getBytes("UTF-8"));
            fos.close();
        } catch (Exception ignored) { }
    }

    private static String brief(String args) {
        if (args == null) return "";
        String s = args.replace('\n', ' ');
        return s.length() > 60 ? s.substring(0, 60) + "…" : s;
    }

    /* ---------------- 气泡 ---------------- */

    private void addUserBubble(String text) {
        LinearLayout wrap = Ui.row(this);
        wrap.setGravity(Gravity.END);
        TextView t = Ui.text(this, text, 15, Color.WHITE, false);
        t.setBackground(Ui.shape(Ui.BUBBLE_ME, Ui.dp(this, 16)));
        t.setPadding(Ui.dp(this, 12), Ui.dp(this, 9), Ui.dp(this, 12), Ui.dp(this, 9));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, -2);
        lp.leftMargin = Ui.dp(this, 40);
        lp.rightMargin = Ui.dp(this, 6);
        wrap.addView(t, lp);

        android.widget.ImageView av = new android.widget.ImageView(this);
        av.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
        av.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 16)));
        av.setClipToOutline(true);
        av.setImageResource(android.R.drawable.ic_menu_myplaces);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(Ui.dp(this, 32), Ui.dp(this, 32));
        alp.topMargin = Ui.dp(this, 8);
        wrap.addView(av, alp);
        String uurl = myAvatarUrl();
        if (!uurl.isEmpty()) loadInto(av, uurl);

        msgs.addView(wrap);
        scrollDown();
    }

    private String myAvatarUrl() {
        try {
            JSONObject u = App.user;
            String a = u == null ? "" : u.optString("avatar", "");
            if (a.isEmpty()) return "";
            if (a.startsWith("http")) return a;
            return Config.ORIGIN + (a.startsWith("/") ? a : "/" + a);
        } catch (Throwable t) { return ""; }
    }

    private static final java.util.HashMap<String, android.graphics.Bitmap> IMG_CACHE = new java.util.HashMap<>();

    private void loadInto(final android.widget.ImageView v, final String url) {
        synchronized (IMG_CACHE) {
            android.graphics.Bitmap b = IMG_CACHE.get(url);
            if (b != null) { v.setImageBitmap(b); return; }
        }
        new Thread(() -> {
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
                c.setConnectTimeout(10000);
                c.setReadTimeout(15000);
                InputStream is = c.getInputStream();
                android.graphics.Bitmap b = android.graphics.BitmapFactory.decodeStream(is);
                is.close();
                c.disconnect();
                if (b != null) {
                    synchronized (IMG_CACHE) { IMG_CACHE.put(url, b); }
                    ui.post(() -> v.setImageBitmap(b));
                }
            } catch (Throwable ignored) { }
        }).start();
    }

    /** AI 头像：默认用自带的那张脸，长按换成相册里的图 */
    private android.view.View aiBadge() {
        FrameLayout box = new FrameLayout(this);
        android.graphics.drawable.GradientDrawable gd = new android.graphics.drawable.GradientDrawable();
        gd.setColor(0xFFFFFFFF);
        gd.setCornerRadius(Ui.dp(this, 11));
        box.setBackground(gd);
        android.widget.ImageView face = new android.widget.ImageView(this);
        face.setImageResource(R.drawable.ai_avatar);
        face.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
        face.setPadding(Ui.dp(this, 2), Ui.dp(this, 2), Ui.dp(this, 2), Ui.dp(this, 2));
        box.addView(face, new FrameLayout.LayoutParams(-1, -1));
        android.widget.ImageView photo = new android.widget.ImageView(this);
        photo.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
        photo.setClipToOutline(true);
        box.addView(photo, new FrameLayout.LayoutParams(-1, -1));
        AI_AVATARS.add(photo);
        applyAiAvatar(photo);
        box.setOnLongClickListener(v -> { pickAiAvatar(); return true; });
        return box;
    }

    private void applyAiAvatar(android.widget.ImageView photo) {
        String path = sp.getString("ai_avatar", "");
        if (photo == null) return;
        if (AI_AVATAR_BMP != null && path.equals(AI_AVATAR_LOADED)) { photo.setImageBitmap(AI_AVATAR_BMP); return; }
        if (!path.isEmpty() && new File(path).exists()) {
            android.graphics.Bitmap b = android.graphics.BitmapFactory.decodeFile(path);
            if (b != null) {
                AI_AVATAR_BMP = b;
                AI_AVATAR_LOADED = path;
                photo.setImageBitmap(b);
                return;
            }
        }
        photo.setImageDrawable(null);
    }

    private void pickAiAvatar() {
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.setType("image/*");
        i.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(Intent.createChooser(i, "选一张图当 AI 头像"), 8801);
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != 8801 || res != RESULT_OK || data == null || data.getData() == null) return;
        try {
            InputStream is = getContentResolver().openInputStream(data.getData());
            android.graphics.Bitmap b = android.graphics.BitmapFactory.decodeStream(is);
            is.close();
            if (b == null) { toast("这张图读不出来"); return; }
            int side = Math.min(b.getWidth(), b.getHeight());
            int max = Math.min(512, side);
            android.graphics.Bitmap cut = android.graphics.Bitmap.createBitmap(b,
                    (b.getWidth() - side) / 2, (b.getHeight() - side) / 2, side, side);
            android.graphics.Bitmap small = android.graphics.Bitmap.createScaledBitmap(cut, max, max, true);
            File out = new File(AiTools.root(this), "ai_avatar.png");
            FileOutputStream fos = new FileOutputStream(out);
            small.compress(android.graphics.Bitmap.CompressFormat.PNG, 95, fos);
            fos.close();
            sp.edit().putString("ai_avatar", out.getAbsolutePath()).apply();
            AI_AVATAR_BMP = small;
            AI_AVATAR_LOADED = out.getAbsolutePath();
            for (android.widget.ImageView v : AI_AVATARS) applyAiAvatar(v);
            toast("AI 头像已换");
        } catch (Throwable t) { toast("换头像失败：" + t.getMessage()); }
    }

    static void restartIntoApp(Activity a) {
        Intent i = new Intent(a, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
        a.startActivity(i);
        a.finish();
    }

    private void ensureAssistant() {
        if (curText != null) return;
        LinearLayout outer = Ui.row(this);
        LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(-1, -2);
        olp.topMargin = Ui.dp(this, 8);
        msgs.addView(outer, olp);
        android.view.View badge = aiBadge();
        LinearLayout.LayoutParams blp2 = new LinearLayout.LayoutParams(Ui.dp(this, 32), Ui.dp(this, 32));
        blp2.rightMargin = Ui.dp(this, 6);
        outer.addView(badge, blp2);
        LinearLayout wrap = Ui.column(this);
        outer.addView(wrap, new LinearLayout.LayoutParams(0, -2, 1f));

        curSteps = Ui.text(this, "", 11, Ui.MUTED, false);
        curSteps.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 10)));
        curSteps.setPadding(Ui.dp(this, 10), Ui.dp(this, 6), Ui.dp(this, 10), Ui.dp(this, 6));
        LinearLayout.LayoutParams stp = new LinearLayout.LayoutParams(-1, -2);
        stp.bottomMargin = Ui.dp(this, 6);
        wrap.addView(curSteps, stp);
        curSteps.setVisibility(View.GONE);

        curThink = Ui.text(this, "", 12, Ui.MUTED, false);
        curThink.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 12)));
        curThink.setPadding(Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 8));
        LinearLayout.LayoutParams thp = new LinearLayout.LayoutParams(-1, -2);
        thp.bottomMargin = Ui.dp(this, 6);
        wrap.addView(curThink, thp);
        curThink.setVisibility(View.GONE);

        curText = Ui.text(this, "", 15, Ui.INK, false);
        curText.setBackground(Ui.shape(Ui.WHITE, Ui.dp(this, 16)));
        curText.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
        curText.setTextIsSelectable(true);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-1, -2);
        tlp.rightMargin = Ui.dp(this, 36);
        wrap.addView(curText, tlp);
    }

    private void pushText(final String s) {
        ui.post(() -> {
            ensureAssistant();
            curBuf.append(s);
            curText.setText(curBuf.toString());
            scrollDown();
        });
    }

    private void pushThink(final String s) {
        ui.post(() -> {
            ensureAssistant();
            thinkBuf.append(s);
            curThink.setVisibility(View.VISIBLE);
            curThink.setText(thinkBuf.length() > 600 ? "…" + thinkBuf.substring(thinkBuf.length() - 600) : thinkBuf.toString());
            scrollDown();
        });
    }

    private void steps(final String s) {
        ensureAssistant();
        curSteps.setVisibility(View.VISIBLE);
        stepsBuf.append("· ").append(s).append('\n');
        curSteps.setText(stepsBuf.toString());
        scrollDown();
    }

    private void stepLine(boolean ok, final String s) {
        ensureAssistant();
        curSteps.setVisibility(View.VISIBLE);
        stepsBuf.append(ok ? "✓ " : "✗ ").append(s).append('\n');
        curSteps.setText(stepsBuf.toString());
        scrollDown();
    }

    private void stepDetail(final String name, final String args, final String result) {
        if (curSteps == null) return;
        final String detail = name + "\n参数：\n" + args + "\n\n返回：\n" + result;
        curSteps.setOnClickListener(v -> {
            AlertDialog.Builder b = new AlertDialog.Builder(this);
            b.setTitle(name);
            TextView tv = Ui.text(this, detail, 12, Ui.INK, false);
            tv.setTextIsSelectable(true);
            ScrollView sv = new ScrollView(this);
            sv.addView(tv);
            b.setView(sv);
            b.setPositiveButton("知道了", null);
            b.show();
        });
    }

    private void addTerminalOut(String out) {
        TextView t = Ui.text(this, out, 11, Ui.INK, false);
        t.setTypeface(android.graphics.Typeface.MONOSPACE);
        t.setTextIsSelectable(true);
        t.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 10)));
        t.setPadding(Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 8));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = Ui.dp(this, 6);
        msgs.addView(t, lp);
        try {
            JSONArray arr = new JSONArray();
            arr.put(new JSONObject().put("role", "user").put("content", "（终端输出）\n" + (out.length() > 4000 ? out.substring(0, 4000) : out)));
            history.put(new JSONObject().put("role", "assistant").put("content", "收到终端输出"));
        } catch (Exception ignored) { }
        scrollDown();
    }

    private void addSystemNote(String s) {
        TextView t = Ui.text(this, s, 11, Ui.MUTED, false);
        t.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = Ui.dp(this, 10);
        msgs.addView(t, lp);
        scrollDown();
    }

    private void appendSystemInline(String s) {
        ensureAssistant();
        curBuf.append(s);
        curText.setText(curBuf.toString());
        scrollDown();
    }

    private void scrollDown() {
        ui.post(() -> scroll.fullScroll(View.FOCUS_DOWN));
    }

    private void toast(String s) {
        android.widget.Toast.makeText(this, s, android.widget.Toast.LENGTH_SHORT).show();
    }
}
