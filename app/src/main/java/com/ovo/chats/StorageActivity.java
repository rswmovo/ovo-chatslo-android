package com.ovo.chats;

import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;

public class StorageActivity extends PageBase {
    private TextView totalSize, cacheSize, fileSize;

    @Override protected void onBuild() {
        setTitle2("相册与存储空间");

        /* 顶部总量：一眼看到占了多少 */
        LinearLayout hero = Ui.row(this);
        hero.setGravity(Gravity.CENTER_VERTICAL);
        hero.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 24)));
        hero.setPadding(Ui.dp(this, 18), Ui.dp(this, 18), Ui.dp(this, 18), Ui.dp(this, 18));
        LinearLayout heroCol = Ui.column(this);
        heroCol.addView(Ui.text(this, "本机占用", 11, Ui.MUTED, false));
        totalSize = Ui.title(this, "计算中", 28);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-2, -2);
        tlp.topMargin = Ui.dp(this, 2);
        heroCol.addView(totalSize, tlp);
        heroCol.addView(Ui.text(this, "缓存 + 应用数据", 11, Ui.MUTED, false));
        hero.addView(heroCol, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView drive = MIcon.make(this, "internaldrive", 26, Ui.GREEN);
        drive.setGravity(Gravity.CENTER);
        hero.addView(drive, Ui.lp(Ui.dp(this, 44), Ui.dp(this, 44)));
        body.addView(hero);

        LinearLayout card = Ui.column(this);
        card.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 20)));
        card.setPadding(Ui.dp(this, 18), Ui.dp(this, 6), Ui.dp(this, 18), Ui.dp(this, 6));
        LinearLayout.LayoutParams clp = Ui.lp(-1, -2);
        clp.topMargin = Ui.dp(this, 14);
        body.addView(card, clp);

        card.addView(row("缓存（图片与临时文件）", v -> cacheSize = v));
        card.addView(Ui.divider(this));
        card.addView(row("应用数据（字体等）", v -> fileSize = v));

        TextView clear = Ui.text(this, "清理缓存", 15, 0xFFFFFFFF, true);
        clear.setGravity(Gravity.CENTER);
        clear.setBackground(Ui.ripple(Ui.GREEN, Ui.dp(this, 24)));
        LinearLayout.LayoutParams lp = Ui.lp(-1, Ui.dp(this, 48));
        lp.topMargin = Ui.dp(this, 18);
        body.addView(clear, lp);
        final TextView clearBtn = clear;
        clear.setOnClickListener(v -> {
            /* 只删我们自己写的媒体缓存：整个 cacheDir 一起删会连 WebView 等目录带走，回来就崩 */
            clearBtn.setEnabled(false);
            clearBtn.setText("清理中…");
            new Thread(() -> {
                clearMediaCache();
                ImageLoader.clearMemory();
                runOnUiThread(() -> {
                    clearBtn.setText("清理缓存");
                    clearBtn.setEnabled(true);
                    ToastCompat.show(this, "缓存已清理");
                    refresh();
                });
            }).start();
        });

        TextView foot = Ui.text(this, "清理缓存只删图片、视频、表情的临时文件，聊天文字不会丢。", 11, Ui.MUTED, false);
        foot.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams flp = Ui.lp(-1, -2);
        flp.topMargin = Ui.dp(this, 16);
        body.addView(foot, flp);

        refresh();
    }

    private LinearLayout row(String label, java.util.function.Consumer<TextView> keep) {
        LinearLayout r = Ui.row(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 12));
        TextView name = Ui.text(this, label, 13.5f, Ui.INK, false);
        r.addView(name, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView value = Ui.text(this, "计算中", 14, Ui.GREEN_DARK, true);
        r.addView(value);
        keep.accept(value);
        return r;
    }

    private void refresh() {
        long cache = length(getCacheDir());
        long data = length(getFilesDir());
        if (cacheSize != null) cacheSize.setText(size(cache));
        if (fileSize != null) fileSize.setText(size(data));
        if (totalSize != null) totalSize.setText(size(cache + data));
    }

    private String size(long total) {
        if (total < 1024) return total + " B";
        if (total < 1024 * 1024) return String.format("%.1f KB", total / 1024.0);
        if (total < 1024L * 1024 * 1024) return String.format("%.1f MB", total / 1024.0 / 1024.0);
        return String.format("%.2f GB", total / 1024.0 / 1024.0 / 1024.0);
    }

    /** 媒体缓存白名单：只清这些，其他目录（WebView、离线包）一律不碰 */
    private void clearMediaCache() {
        File cache = getCacheDir();
        if (cache == null) return;
        File img = new File(cache, "img");
        File voice = new File(cache, "voice");
        delete(img);
        delete(voice);
        File[] kids = cache.listFiles();
        if (kids == null) return;
        for (File f : kids) {
            if (f == null) continue;
            String name = f.getName();
            if (name.startsWith("post-") || name.startsWith("avatar_") || name.startsWith("forum_")
                    || name.equals("file") || name.endsWith(".mp4") || name.endsWith(".jpg")
                    || name.endsWith(".png") || name.endsWith(".m4a")) {
                delete(f);
            }
        }
    }

    private void delete(File f) {
        if (f == null || !f.exists()) return;
        try {
            if (f.isDirectory()) {
                File[] kids = f.listFiles();
                if (kids != null) for (File k : kids) delete(k);
            } else {
                f.delete();
            }
        } catch (Throwable ignored) {
            /* 正在被读写的文件删不掉就跳过，别把清理变成崩溃 */
        }
    }

    private long length(File f) {
        if (f == null || !f.exists()) return 0;
        if (f.isFile()) return f.length();
        long sum = 0;
        File[] kids = f.listFiles();
        if (kids != null) for (File k : kids) sum += length(k);
        return sum;
    }
}