package com.ovo.chats;

/* loaded from: classes.dex */
public class LockActivity extends android.app.Activity {
    private int retryCount = 0;
    private final android.os.Handler retryHandler = new android.os.Handler(android.os.Looper.getMainLooper());

    @Override // android.app.Activity
    protected void onCreate(android.os.Bundle bundle) {
        java.lang.String str;
        super.onCreate(bundle);
        if (com.ovo.chats.Gate.state == 4 || com.ovo.chats.Gate.state == 3) {
            startSilentRetry();
        }
        getWindow().setStatusBarColor(-1);
        getWindow().setNavigationBarColor(-1);
        getWindow().getDecorView().setSystemUiVisibility(8208);
        android.widget.FrameLayout frameLayout = new android.widget.FrameLayout(this);
        frameLayout.setBackgroundColor(-1);
        android.widget.LinearLayout linearLayout = new android.widget.LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setPadding(com.ovo.chats.Ui.dp(this, 22.0f), com.ovo.chats.Ui.dp(this, 52.0f), com.ovo.chats.Ui.dp(this, 22.0f), 0);
        android.widget.ImageView imageView = new android.widget.ImageView(this);
        try {
            imageView.setImageDrawable(getPackageManager().getApplicationIcon(getPackageName()));
        } catch (java.lang.Exception e) {
        }
        linearLayout.addView(imageView, com.ovo.chats.Ui.lp(com.ovo.chats.Ui.dp(this, 34.0f), com.ovo.chats.Ui.dp(this, 34.0f)));
        try {
            str = getResources().getString(com.ovo.chats.R.string.app_name);
        } catch (java.lang.Exception e2) {
            str = "ovo-chatslo";
        }
        android.widget.TextView textView = new android.widget.TextView(this);
        textView.setText(str);
        textView.setTextSize(17.0f);
        textView.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        textView.setTextColor(-15461356);
        android.widget.LinearLayout.LayoutParams lp = com.ovo.chats.Ui.lp(-2, -2);
        lp.leftMargin = com.ovo.chats.Ui.dp(this, 10.0f);
        linearLayout.addView(textView, lp);
        frameLayout.addView(linearLayout, new android.widget.FrameLayout.LayoutParams(-1, -2));
        android.widget.TextView textView2 = new android.widget.TextView(this);
        textView2.setTextSize(15.0f);
        textView2.setTextColor(-12303292);
        textView2.setGravity(17);
        textView2.setLineSpacing(com.ovo.chats.Ui.dp(this, 6.0f), 1.0f);
        textView2.setPadding(com.ovo.chats.Ui.dp(this, 34.0f), 0, com.ovo.chats.Ui.dp(this, 34.0f), 0);
        if (com.ovo.chats.Gate.state == 3) {
            textView2.setText("无互联网连接，请联网后重新打开。");
        } else if (com.ovo.chats.Gate.state == 4) {
            textView2.setText("服务暂时不可用，请稍后再试。");
        } else if (com.ovo.chats.Gate.text != null && !com.ovo.chats.Gate.text.isEmpty()) {
            textView2.setText(com.ovo.chats.Gate.text);
        } else {
            textView2.setText("当前版本已被管理员停用。");
        }
        android.widget.LinearLayout linearLayout2 = new android.widget.LinearLayout(this);
        linearLayout2.setOrientation(1);
        linearLayout2.setGravity(1);
        linearLayout2.addView(textView2, new android.widget.LinearLayout.LayoutParams(-1, -2));
        if (com.ovo.chats.Gate.state == 4 && com.ovo.chats.Gate.diag != null && !com.ovo.chats.Gate.diag.isEmpty()) {
            android.widget.TextView textView3 = new android.widget.TextView(this);
            textView3.setText(com.ovo.chats.Gate.diag);
            textView3.setTextSize(11.0f);
            textView3.setTextColor(-6645094);
            textView3.setGravity(17);
            textView3.setPadding(com.ovo.chats.Ui.dp(this, 34.0f), com.ovo.chats.Ui.dp(this, 10.0f), com.ovo.chats.Ui.dp(this, 34.0f), 0);
            linearLayout2.addView(textView3, new android.widget.LinearLayout.LayoutParams(-1, -2));
        }
        android.widget.FrameLayout.LayoutParams layoutParams = new android.widget.FrameLayout.LayoutParams(-1, -2);
        layoutParams.gravity = 17;
        frameLayout.addView(linearLayout2, layoutParams);
        android.widget.TextView textView4 = new android.widget.TextView(this);
        textView4.setText("退出应用");
        textView4.setTextSize(16.0f);
        textView4.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        textView4.setTextColor(-1);
        textView4.setGravity(17);
        android.graphics.drawable.GradientDrawable gradientDrawable = new android.graphics.drawable.GradientDrawable();
        gradientDrawable.setColor(-13664933);
        gradientDrawable.setCornerRadius(com.ovo.chats.Ui.dp(this, 15.0f));
        textView4.setBackground(gradientDrawable);
        textView4.setOnClickListener(new android.view.View.OnClickListener() { // from class: com.ovo.chats.LockActivity$$ExternalSyntheticLambda0
            @Override // android.view.View.OnClickListener
            public final void onClick(android.view.View view) {
                com.ovo.chats.LockActivity.this.m360lambda$onCreate$0$comovochatsLockActivity(view);
            }
        });
        android.widget.FrameLayout.LayoutParams layoutParams2 = new android.widget.FrameLayout.LayoutParams(-1, com.ovo.chats.Ui.dp(this, 50.0f));
        layoutParams2.gravity = 80;
        layoutParams2.leftMargin = com.ovo.chats.Ui.dp(this, 22.0f);
        layoutParams2.rightMargin = com.ovo.chats.Ui.dp(this, 22.0f);
        layoutParams2.bottomMargin = com.ovo.chats.Ui.dp(this, 34.0f);
        frameLayout.addView(textView4, layoutParams2);
        setContentView(frameLayout);
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* renamed from: lambda$onCreate$0$com-ovo-chats-LockActivity, reason: not valid java name */
    public /* synthetic */ void m360lambda$onCreate$0$comovochatsLockActivity(android.view.View view) {
        quitApp();
    }

    private void startSilentRetry() {
        int i = this.retryCount;
        if (i >= 20) {
            return;
        }
        this.retryCount = i + 1;
        this.retryHandler.postDelayed(new java.lang.Runnable() { // from class: com.ovo.chats.LockActivity$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                com.ovo.chats.LockActivity.this.m363lambda$startSilentRetry$3$comovochatsLockActivity();
            }
        }, 3000L);
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* renamed from: lambda$startSilentRetry$3$com-ovo-chats-LockActivity, reason: not valid java name */
    public /* synthetic */ void m363lambda$startSilentRetry$3$comovochatsLockActivity() {
        if (isFinishing()) {
            return;
        }
        com.ovo.chats.Gate.recheck(new com.ovo.chats.Gate.Callback() { // from class: com.ovo.chats.LockActivity$$ExternalSyntheticLambda2
            @Override // com.ovo.chats.Gate.Callback
            public final void onResult(int i, java.lang.String str) {
                com.ovo.chats.LockActivity.this.m362lambda$startSilentRetry$2$comovochatsLockActivity(i, str);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* renamed from: lambda$startSilentRetry$2$com-ovo-chats-LockActivity, reason: not valid java name */
    public /* synthetic */ void m362lambda$startSilentRetry$2$comovochatsLockActivity(final int i, java.lang.String str) {
        this.retryHandler.post(new java.lang.Runnable() { // from class: com.ovo.chats.LockActivity$$ExternalSyntheticLambda3
            @Override // java.lang.Runnable
            public final void run() {
                com.ovo.chats.LockActivity.this.m361lambda$startSilentRetry$1$comovochatsLockActivity(i);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* renamed from: lambda$startSilentRetry$1$com-ovo-chats-LockActivity, reason: not valid java name */
    public /* synthetic */ void m361lambda$startSilentRetry$1$comovochatsLockActivity(int i) {
        if (isFinishing()) {
            return;
        }
        if (i == 1) {
            openMain();
        } else if (i == 4 || i == 3) {
            startSilentRetry();
        }
    }

    private void openMain() {
        android.content.Intent intent = new android.content.Intent(this, (java.lang.Class<?>) com.ovo.chats.MainActivity.class);
        intent.addFlags(268468224);
        startActivity(intent);
        finish();
    }

    private void quitApp() {
        finishAffinity();
        android.os.Process.killProcess(android.os.Process.myPid());
    }

    @Override // android.app.Activity
    public void onBackPressed() {
        quitApp();
    }
}
