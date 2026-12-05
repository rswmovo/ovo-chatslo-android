package com.ovo.chats;

import android.graphics.Typeface;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONObject;

public class FontSettingsActivity extends PageBase {
    private LinearLayout box;
    private LinearLayout preview;

    @Override protected void onBuild() {
        setTitle2("更换字体");
        preview = Ui.column(this);
        preview.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 16)));
        preview.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16));
        preview.addView(Ui.text(this, "预览：ovo-chatslo 字体效果", 15, Ui.INK, false));
        preview.addView(Ui.text(this, "The quick brown fox 0123456789", 12, Ui.MUTED, false));
        body.addView(preview);
        body.addView(section("字体库"));
        box = Ui.column(this);
        body.addView(box);
        String current = App.prefs().getString("lg.fontPath", "");
        body.addView(card(row("系统默认", current.isEmpty() ? "使用中" : "恢复默认", () -> {
            App.prefs().edit().putString("lg.fontPath", "").apply();
            ToastCompat.show(this, "已恢复默认字体");
            onBuildAgain();
        })));
        load();
    }

    private void onBuildAgain() {
        body.removeAllViews();
        onBuild();
    }

    private void load() {
        Api.get("/font_list", (json, error) -> {
            box.removeAllViews();
            if (json == null) { box.addView(hint(error == null ? "加载失败" : error)); return; }
            JSONArray arr = Api.arr(json, "fonts");
            if (arr.length() == 0) { box.addView(hint("字体库还没有上架字体")); return; }
            String current = App.prefs().getString("lg.fontPath", "");
            for (int i = 0; i < arr.length(); i++) {
                JSONObject f = arr.optJSONObject(i);
                if (f == null) continue;
                String name = f.optString("name", "字体");
                String file = f.optString("file", f.optString("url", ""));
                final String path = file;
                boolean used = !current.isEmpty() && current.contains(file);
                box.addView(card(row(name, used ? "使用中" : f.optInt("downloads", 0) + " 次使用", () -> apply(path))));
            }
        });
    }

    private void apply(String url) {
        if (url == null || url.isEmpty()) { ToastCompat.show(this, "字体文件缺失"); return; }
        new Thread(() -> {
            try {
                java.io.File dir = new java.io.File(getFilesDir(), "fonts");
                if (!dir.exists()) dir.mkdirs();
                String name = url.substring(url.lastIndexOf('/') + 1);
                if (!name.contains(".")) name = name + ".ttf";
                java.io.File out = new java.io.File(dir, name);
                String full = url.startsWith("http") ? url : "https://chatluo.rf.gd" + url;
                java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL(full).openConnection();
                java.io.InputStream in = c.getInputStream();
                java.io.FileOutputStream fo = new java.io.FileOutputStream(out);
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) fo.write(buf, 0, n);
                fo.close(); in.close();
                Typeface tf = Typeface.createFromFile(out);
                runOnUiThread(() -> {
                    if (tf == null) { ToastCompat.show(this, "字体解析失败"); return; }
                    App.prefs().edit().putString("lg.fontPath", out.getAbsolutePath()).apply();
                    preview.getChildAt(0);
                    ((TextView) preview.getChildAt(0)).setTypeface(tf);
                    ToastCompat.show(this, "已应用，重启全局生效");
                });
            } catch (Exception e) {
                runOnUiThread(() -> ToastCompat.show(this, "下载失败"));
            }
        }).start();
    }
}
