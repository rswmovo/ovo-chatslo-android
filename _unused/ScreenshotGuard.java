package com.ovo.chats;

/* loaded from: classes.dex */
public final class ScreenshotGuard {
    private static android.app.Activity resumed = null;
    private static android.view.View shield = null;
    private static long lastShotAt = 0;
    private static android.database.ContentObserver observer = null;

    public static boolean enabled(android.content.Context context) {
        return com.ovo.chats.App.prefs().getBoolean("lg.screenshotGuard", true);
    }

    public static void setEnabled(android.content.Context context, boolean z) {
        com.ovo.chats.App.prefs().edit().putBoolean("lg.screenshotGuard", z).apply();
    }

    public static void init(final android.app.Application application) {
        android.net.Uri uri;
        application.registerActivityLifecycleCallbacks(new android.app.Application.ActivityLifecycleCallbacks() { // from class: com.ovo.chats.ScreenshotGuard.1
            @Override // android.app.Application.ActivityLifecycleCallbacks
            public void onActivityCreated(android.app.Activity activity, android.os.Bundle bundle) {
            }

            @Override // android.app.Application.ActivityLifecycleCallbacks
            public void onActivityStarted(android.app.Activity activity) {
            }

            @Override // android.app.Application.ActivityLifecycleCallbacks
            public void onActivityResumed(android.app.Activity activity) {
                android.app.Activity unused = com.ovo.chats.ScreenshotGuard.resumed = activity;
            }

            @Override // android.app.Application.ActivityLifecycleCallbacks
            public void onActivityPaused(android.app.Activity activity) {
                if (com.ovo.chats.ScreenshotGuard.resumed == activity) {
                    android.app.Activity unused = com.ovo.chats.ScreenshotGuard.resumed = null;
                }
            }

            @Override // android.app.Application.ActivityLifecycleCallbacks
            public void onActivityStopped(android.app.Activity activity) {
            }

            @Override // android.app.Application.ActivityLifecycleCallbacks
            public void onActivitySaveInstanceState(android.app.Activity activity, android.os.Bundle bundle) {
            }

            @Override // android.app.Application.ActivityLifecycleCallbacks
            public void onActivityDestroyed(android.app.Activity activity) {
                if (com.ovo.chats.ScreenshotGuard.resumed == activity) {
                    android.app.Activity unused = com.ovo.chats.ScreenshotGuard.resumed = null;
                }
            }
        });
        try {
            android.content.ContentResolver contentResolver = application.getContentResolver();
            if (android.os.Build.VERSION.SDK_INT >= 29) {
                uri = android.provider.MediaStore.Images.Media.getContentUri("external");
            } else {
                uri = android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
            }
            android.database.ContentObserver contentObserver = new android.database.ContentObserver(new android.os.Handler(android.os.Looper.getMainLooper())) { // from class: com.ovo.chats.ScreenshotGuard.2
                @Override // android.database.ContentObserver
                public void onChange(boolean z) {
                    super.onChange(z);
                    com.ovo.chats.ScreenshotGuard.checkLatest(application);
                }
            };
            observer = contentObserver;
            contentResolver.registerContentObserver(uri, true, contentObserver);
        } catch (java.lang.Throwable th) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Removed duplicated region for block: B:19:0x0098 A[ADDED_TO_REGION] */
    /* JADX WARN: Removed duplicated region for block: B:23:0x00a4  */
    /* JADX WARN: Removed duplicated region for block: B:26:0x00b2  */
    /* JADX WARN: Removed duplicated region for block: B:29:0x00c7  */
    /* JADX WARN: Removed duplicated region for block: B:42:0x00f7 A[ADDED_TO_REGION, RETURN] */
    /* JADX WARN: Removed duplicated region for block: B:43:0x00f8  */
    /* JADX WARN: Removed duplicated region for block: B:48:0x0084 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Type inference failed for: r0v17, types: [java.lang.Throwable] */
    /* JADX WARN: Type inference failed for: r0v19, types: [java.lang.Throwable] */
    /* JADX WARN: Type inference failed for: r0v2, types: [java.lang.Throwable] */
    /* JADX WARN: Type inference failed for: r0v21, types: [java.lang.Throwable] */
    /* JADX WARN: Type inference failed for: r0v3, types: [java.lang.Throwable] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public static void checkLatest(android.content.Context r20) {
        /*
            Method dump skipped, instructions count: 263
            To view this dump add '--comments-level debug' option
        */
        throw new UnsupportedOperationException("Method not decompiled: com.ovo.chats.ScreenshotGuard.checkLatest(android.content.Context):void");
    }

    private static void show() {
        final android.app.Activity activity = resumed;
        if (activity == null || activity.isFinishing()) {
            return;
        }
        activity.runOnUiThread(new java.lang.Runnable() { // from class: com.ovo.chats.ScreenshotGuard$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                com.ovo.chats.ScreenshotGuard.lambda$show$2(activity);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static /* synthetic */ void lambda$show$2(android.app.Activity activity) {
        android.view.View view = shield;
        if (view == null || view.getParent() == null) {
            android.view.ViewGroup viewGroup = (android.view.ViewGroup) activity.getWindow().getDecorView();
            android.widget.FrameLayout frameLayout = new android.widget.FrameLayout(activity);
            frameLayout.setBackgroundColor(-16777216);
            frameLayout.setClickable(true);
            android.widget.LinearLayout linearLayout = new android.widget.LinearLayout(activity);
            linearLayout.setOrientation(1);
            linearLayout.setGravity(17);
            android.widget.FrameLayout.LayoutParams layoutParams = new android.widget.FrameLayout.LayoutParams(-2, -2);
            layoutParams.gravity = 17;
            frameLayout.addView(linearLayout, layoutParams);
            android.widget.TextView textView = new android.widget.TextView(activity);
            textView.setText("🔒");
            textView.setTextSize(34.0f);
            textView.setGravity(17);
            linearLayout.addView(textView);
            android.widget.TextView textView2 = new android.widget.TextView(activity);
            textView2.setText("截图保护");
            textView2.setTextSize(20.0f);
            textView2.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            textView2.setTextColor(-1);
            textView2.setGravity(17);
            android.widget.LinearLayout.LayoutParams layoutParams2 = new android.widget.LinearLayout.LayoutParams(-2, -2);
            layoutParams2.topMargin = com.ovo.chats.Ui.dp(activity, 14.0f);
            linearLayout.addView(textView2, layoutParams2);
            android.widget.TextView textView3 = new android.widget.TextView(activity);
            textView3.setText("当前界面不允许被截图，点一下继续");
            textView3.setTextSize(13.0f);
            textView3.setTextColor(-1593835521);
            textView3.setGravity(17);
            android.widget.LinearLayout.LayoutParams layoutParams3 = new android.widget.LinearLayout.LayoutParams(-2, -2);
            layoutParams3.topMargin = com.ovo.chats.Ui.dp(activity, 8.0f);
            linearLayout.addView(textView3, layoutParams3);
            frameLayout.setOnClickListener(new android.view.View.OnClickListener() { // from class: com.ovo.chats.ScreenshotGuard$$ExternalSyntheticLambda0
                @Override // android.view.View.OnClickListener
                public final void onClick(android.view.View view2) {
                    com.ovo.chats.ScreenshotGuard.hide();
                }
            });
            viewGroup.addView(frameLayout, new android.widget.FrameLayout.LayoutParams(-1, -1));
            shield = frameLayout;
            frameLayout.postDelayed(new java.lang.Runnable() { // from class: com.ovo.chats.ScreenshotGuard$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    com.ovo.chats.ScreenshotGuard.hide();
                }
            }, 2500L);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void hide() {
        android.view.View view = shield;
        shield = null;
        if (view == null) {
            return;
        }
        try {
            android.view.ViewGroup viewGroup = (android.view.ViewGroup) view.getParent();
            if (viewGroup != null) {
                viewGroup.removeView(view);
            }
        } catch (java.lang.Throwable th) {
        }
    }
}
