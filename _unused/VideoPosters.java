package com.ovo.chats;

/* loaded from: classes.dex */
public final class VideoPosters {
    private static final java.util.Map<java.lang.String, android.graphics.Bitmap> MEMORY = new java.util.HashMap();
    private static final java.util.Map<java.lang.String, java.lang.Boolean> LOADING = new java.util.HashMap();
    private static final android.os.Handler MAIN = new android.os.Handler(android.os.Looper.getMainLooper());

    /* loaded from: classes.dex */
    public interface Done {
        void onPoster(android.graphics.Bitmap bitmap);
    }

    private VideoPosters() {
    }

    private static java.lang.String keyOf(java.lang.String str) {
        java.lang.String mediaUrl = com.ovo.chats.Config.mediaUrl(str);
        return mediaUrl.isEmpty() ? str : mediaUrl;
    }

    private static java.io.File fileFor(android.content.Context context, java.lang.String str) {
        return new java.io.File(context.getCacheDir(), "posters/" + java.lang.Math.abs(keyOf(str).hashCode()) + ".jpg");
    }

    public static java.lang.String cachedPath(android.content.Context context, java.lang.String str) {
        if (str == null || str.isEmpty()) {
            return "";
        }
        java.io.File fileFor = fileFor(context, str);
        return (!fileFor.exists() || fileFor.length() <= 0) ? "" : fileFor.getAbsolutePath();
    }

    public static void load(final android.content.Context context, java.lang.String str, final com.ovo.chats.VideoPosters.Done done) {
        java.lang.String str2;
        final android.graphics.Bitmap decodeFile;
        if (context == null || str == null || str.isEmpty()) {
            return;
        }
        final java.lang.String keyOf = keyOf(str);
        java.util.Map<java.lang.String, android.graphics.Bitmap> map = MEMORY;
        final android.graphics.Bitmap bitmap = map.get(keyOf);
        if (bitmap != null) {
            MAIN.post(new java.lang.Runnable() { // from class: com.ovo.chats.VideoPosters$$ExternalSyntheticLambda2
                @Override // java.lang.Runnable
                public final void run() {
                    com.ovo.chats.VideoPosters.Done.this.onPoster(bitmap);
                }
            });
            return;
        }
        final java.io.File fileFor = fileFor(context, str);
        if (fileFor.exists() && fileFor.length() > 0 && (decodeFile = android.graphics.BitmapFactory.decodeFile(fileFor.getAbsolutePath())) != null) {
            map.put(keyOf, decodeFile);
            MAIN.post(new java.lang.Runnable() { // from class: com.ovo.chats.VideoPosters$$ExternalSyntheticLambda3
                @Override // java.lang.Runnable
                public final void run() {
                    com.ovo.chats.VideoPosters.Done.this.onPoster(decodeFile);
                }
            });
            return;
        }
        java.util.Map<java.lang.String, java.lang.Boolean> map2 = LOADING;
        synchronized (map2) {
            if (map2.containsKey(keyOf)) {
                return;
            }
            map2.put(keyOf, true);
            if (str.startsWith("file://")) {
                str2 = str.substring(7);
            } else {
                str2 = str.startsWith("/") ? str : null;
            }
            if (str2 != null && new java.io.File(str2).exists()) {
                finish(context, keyOf, fileFor, str2, done);
            } else {
                com.ovo.chats.VideoCache.ensure(context, str, new com.ovo.chats.VideoCache.Done() { // from class: com.ovo.chats.VideoPosters$$ExternalSyntheticLambda4
                    @Override // com.ovo.chats.VideoCache.Done
                    public final void onDone(java.io.File file, java.lang.String str3) {
                        com.ovo.chats.VideoPosters.lambda$load$3(keyOf, done, context, fileFor, file, str3);
                    }
                });
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static /* synthetic */ void lambda$load$3(java.lang.String str, final com.ovo.chats.VideoPosters.Done done, android.content.Context context, java.io.File file, java.io.File file2, java.lang.String str2) {
        if (file2 == null || !file2.exists()) {
            java.util.Map<java.lang.String, java.lang.Boolean> map = LOADING;
            synchronized (map) {
                map.remove(str);
            }
            MAIN.post(new java.lang.Runnable() { // from class: com.ovo.chats.VideoPosters$$ExternalSyntheticLambda0
                @Override // java.lang.Runnable
                public final void run() {
                    com.ovo.chats.VideoPosters.Done.this.onPoster(null);
                }
            });
            return;
        }
        finish(context, str, file, file2.getAbsolutePath(), done);
    }

    private static void finish(android.content.Context context, java.lang.String str, java.io.File file, java.lang.String str2, final com.ovo.chats.VideoPosters.Done done) {
        long j;
        android.media.MediaMetadataRetriever mediaMetadataRetriever = new android.media.MediaMetadataRetriever();
        final android.graphics.Bitmap bitmap = null;
        try {
            try {
                try {
                    mediaMetadataRetriever.setDataSource(str2);
                    try {
                        java.lang.String extractMetadata = mediaMetadataRetriever.extractMetadata(9);
                        j = extractMetadata != null ? java.lang.Long.parseLong(extractMetadata) : 0L;
                    } catch (java.lang.Exception e) {
                        j = 0;
                    }
                    bitmap = mediaMetadataRetriever.getFrameAtTime((j > 0 ? java.lang.Math.min(1000L, java.lang.Math.max(100L, j / 4)) : 100L) * 1000, 2);
                    if (bitmap == null) {
                        bitmap = mediaMetadataRetriever.getFrameAtTime(0L);
                    }
                    mediaMetadataRetriever.release();
                } catch (java.lang.Throwable th) {
                    try {
                        mediaMetadataRetriever.release();
                    } catch (java.lang.Exception e2) {
                    }
                    throw th;
                }
            } catch (java.lang.Exception e3) {
                mediaMetadataRetriever.release();
            }
        } catch (java.lang.Exception e4) {
        }
        if (bitmap != null) {
            MEMORY.put(str, bitmap);
            try {
                file.getParentFile().mkdirs();
                java.io.FileOutputStream fileOutputStream = new java.io.FileOutputStream(file);
                bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 82, fileOutputStream);
                fileOutputStream.close();
            } catch (java.lang.Exception e5) {
            }
        }
        java.util.Map<java.lang.String, java.lang.Boolean> map = LOADING;
        synchronized (map) {
            map.remove(str);
        }
        MAIN.post(new java.lang.Runnable() { // from class: com.ovo.chats.VideoPosters$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                com.ovo.chats.VideoPosters.Done.this.onPoster(bitmap);
            }
        });
    }
}
