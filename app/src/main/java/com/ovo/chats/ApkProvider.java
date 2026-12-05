package com.ovo.chats;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileNotFoundException;

/** 把下载好的 apk 通过 content:// 交给系统安装器，规避 file:// 被拦截 */
public class ApkProvider extends ContentProvider {
    public static final String AUTHORITY = "com.ovo.chats.apk";
    public static volatile String pending = "";

    public static File current() {
        if (pending == null || pending.isEmpty()) return null;
        File f = new File(pending);
        return f.exists() ? f : null;
    }

    @Override public boolean onCreate() { return true; }

    @Override public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        File f = current();
        if (f == null) throw new FileNotFoundException("no apk");
        return ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override public Cursor query(Uri uri, String[] projection, String selection, String[] args, String sort) {
        File f = current();
        MatrixCursor cursor = new MatrixCursor(new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE});
        if (f != null) cursor.addRow(new Object[]{"ovo-chatslo.apk", f.length()});
        return cursor;
    }

    @Override public String getType(Uri uri) { return "application/vnd.android.package-archive"; }

    @Override public Uri insert(Uri uri, ContentValues values) { return null; }

    @Override public int delete(Uri uri, String selection, String[] args) { return 0; }

    @Override public int update(Uri uri, ContentValues values, String selection, String[] args) { return 0; }
}