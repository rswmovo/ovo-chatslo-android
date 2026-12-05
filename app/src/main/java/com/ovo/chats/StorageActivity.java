package com.ovo.chats;

import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;

public class StorageActivity extends PageBase {
    private TextView cacheSize, fileSize;

    @Override protected void onBuild() {
        setTitle2("相册与存储空间");
        LinearLayout card = Ui.column(this);
        card.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 18)));
        card.setPadding(Ui.dp(this, 18), Ui.dp(this, 18), Ui.dp(this, 18), Ui.dp(this, 18));
        cacheSize = Ui.title(this, "计算中", 20);
        card.addView(Ui.text(this, "缓存（图片与临时文件）", 11, Ui.MUTED, false));
        card.addView(cacheSize);
        fileSize = Ui.title(this, "计算中", 20);
        TextView t2 = Ui.text(this, "应用数据（字体等）", 11, Ui.MUTED, false);
        t2.setPadding(0, Ui.dp(this, 14), 0, 0);
        card.addView(t2);
        card.addView(fileSize);
        body.addView(card);

        TextView clear = Ui.text(this, "清理缓存", 15, 0xFFFFFFFF, true);
        clear.setGravity(Gravity.CENTER);
        clear.setBackground(Ui.ripple(Ui.GREEN, Ui.dp(this, 16)));
        LinearLayout.LayoutParams lp = Ui.lp(-1, Ui.dp(this, 46));
        lp.topMargin = Ui.dp(this, 14);
        body.addView(clear, lp);
        clear.setOnClickListener(v -> {
            delete(getCacheDir());
            ImageLoaderClear();
            ToastCompat.show(this, "缓存已清理");
            refresh();
        });
        refresh();
    }

    private void ImageLoaderClear() {
        // 图片缓存内部有 LruCache，重启后释放
    }

    private void refresh() {
        cacheSize.setText(size(getCacheDir()));
        fileSize.setText(size(getFilesDir()));
    }

    private String size(File f) {
        long total = length(f);
        if (total < 1024) return total + " B";
        if (total < 1024 * 1024) return String.format("%.1f KB", total / 1024.0);
        return String.format("%.1f MB", total / 1024.0 / 1024.0);
    }

    private long length(File f) {
        if (f == null || !f.exists()) return 0;
        if (f.isFile()) return f.length();
        long sum = 0;
        File[] kids = f.listFiles();
        if (kids != null) for (File k : kids) sum += length(k);
        return sum;
    }

    private void delete(File f) {
        if (f == null || !f.exists()) return;
        if (f.isFile()) { f.delete(); return; }
        File[] kids = f.listFiles();
        if (kids != null) for (File k : kids) delete(k);
    }
}
