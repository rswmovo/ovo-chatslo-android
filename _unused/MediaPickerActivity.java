package com.ovo.chats;

/* loaded from: classes.dex */
public class MediaPickerActivity extends android.app.Activity {
    public static final java.lang.String EXTRA_KIND = "kind";
    public static final java.lang.String EXTRA_MAX = "max";
    public static final java.lang.String EXTRA_SELECTED = "selected";
    private static final int REQ_PERM = 7711;
    private com.ovo.chats.MediaPickerActivity.PhotoAdapter adapter;
    private android.widget.TextView doneBtn;
    private android.widget.GridView grid;
    private android.widget.TextView status;
    private final java.util.List<android.net.Uri> items = new java.util.ArrayList();
    private final java.util.List<java.lang.String> picked = new java.util.ArrayList();
    private final java.util.concurrent.ExecutorService pool = java.util.concurrent.Executors.newFixedThreadPool(4);
    private boolean videoMode = false;
    private boolean allMode = false;
    private int maxCount = 1;
    private int itemSize = 0;

    public static void openForResult(android.app.Activity activity, int i, java.lang.String str) {
        openForResult(activity, i, str, 1);
    }

    public static void openForResult(android.app.Activity activity, int i, java.lang.String str, int i2) {
        android.content.Intent intent = new android.content.Intent(activity, (java.lang.Class<?>) com.ovo.chats.MediaPickerActivity.class);
        intent.putExtra(EXTRA_KIND, str);
        intent.putExtra(EXTRA_MAX, i2);
        activity.startActivityForResult(intent, i);
    }

    @Override // android.app.Activity
    protected void onCreate(android.os.Bundle bundle) {
        super.onCreate(bundle);
        this.videoMode = "video".equals(getIntent().getStringExtra(EXTRA_KIND));
        this.allMode = "all".equals(getIntent().getStringExtra(EXTRA_KIND));
        this.maxCount = java.lang.Math.max(1, getIntent().getIntExtra(EXTRA_MAX, 1));
        java.util.ArrayList<java.lang.String> stringArrayListExtra = getIntent().getStringArrayListExtra(EXTRA_SELECTED);
        if (stringArrayListExtra != null) {
            this.picked.addAll(stringArrayListExtra);
        }
        android.widget.LinearLayout column = com.ovo.chats.Ui.column(this);
        column.setBackgroundColor(com.ovo.chats.Ui.CREAM);
        android.widget.LinearLayout row = com.ovo.chats.Ui.row(this);
        row.setGravity(16);
        row.setPadding(com.ovo.chats.Ui.dp(this, 14.0f), com.ovo.chats.Ui.dp(this, 44.0f), com.ovo.chats.Ui.dp(this, 14.0f), com.ovo.chats.Ui.dp(this, 10.0f));
        column.addView(row);
        android.widget.TextView text = com.ovo.chats.Ui.text(this, "取消", 14.5f, com.ovo.chats.Ui.INK, false);
        text.setPadding(com.ovo.chats.Ui.dp(this, 8.0f), com.ovo.chats.Ui.dp(this, 8.0f), com.ovo.chats.Ui.dp(this, 8.0f), com.ovo.chats.Ui.dp(this, 8.0f));
        row.addView(text);
        text.setOnClickListener(new android.view.View.OnClickListener() { // from class: com.ovo.chats.MediaPickerActivity$$ExternalSyntheticLambda3
            @Override // android.view.View.OnClickListener
            public final void onClick(android.view.View view) {
                com.ovo.chats.MediaPickerActivity.this.m396lambda$onCreate$0$comovochatsMediaPickerActivity(view);
            }
        });
        android.widget.TextView text2 = com.ovo.chats.Ui.text(this, this.videoMode ? "选择视频" : "选择照片", 16.0f, com.ovo.chats.Ui.INK, true);
        text2.setGravity(17);
        row.addView(text2, new android.widget.LinearLayout.LayoutParams(0, -2, 1.0f));
        android.widget.TextView text3 = com.ovo.chats.Ui.text(this, "完成", 14.5f, com.ovo.chats.Ui.GREEN, true);
        this.doneBtn = text3;
        text3.setPadding(com.ovo.chats.Ui.dp(this, 8.0f), com.ovo.chats.Ui.dp(this, 8.0f), com.ovo.chats.Ui.dp(this, 8.0f), com.ovo.chats.Ui.dp(this, 8.0f));
        row.addView(this.doneBtn);
        this.doneBtn.setOnClickListener(new android.view.View.OnClickListener() { // from class: com.ovo.chats.MediaPickerActivity$$ExternalSyntheticLambda4
            @Override // android.view.View.OnClickListener
            public final void onClick(android.view.View view) {
                com.ovo.chats.MediaPickerActivity.this.m397lambda$onCreate$1$comovochatsMediaPickerActivity(view);
            }
        });
        android.widget.LinearLayout linearLayout = new android.widget.LinearLayout(this);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        linearLayout.setBackground(com.ovo.chats.Ui.shape(-1510164, com.ovo.chats.Ui.dp(this, 12.0f)));
        android.widget.LinearLayout.LayoutParams layoutParams = new android.widget.LinearLayout.LayoutParams(-1, -2);
        layoutParams.setMargins(com.ovo.chats.Ui.dp(this, 16.0f), 0, com.ovo.chats.Ui.dp(this, 16.0f), com.ovo.chats.Ui.dp(this, 8.0f));
        column.addView(linearLayout, layoutParams);
        android.widget.TextView text4 = com.ovo.chats.Ui.text(this, "正在读取相册…", 12.0f, com.ovo.chats.Ui.INK, false);
        this.status = text4;
        text4.setPadding(com.ovo.chats.Ui.dp(this, 12.0f), com.ovo.chats.Ui.dp(this, 10.0f), com.ovo.chats.Ui.dp(this, 12.0f), com.ovo.chats.Ui.dp(this, 10.0f));
        linearLayout.addView(this.status, new android.widget.LinearLayout.LayoutParams(-1, -2));
        android.widget.GridView gridView = new android.widget.GridView(this);
        this.grid = gridView;
        gridView.setNumColumns(3);
        int dp = com.ovo.chats.Ui.dp(this, 6.0f);
        int dp2 = com.ovo.chats.Ui.dp(this, 16.0f);
        this.itemSize = ((getResources().getDisplayMetrics().widthPixels - (dp2 * 2)) - (dp * 2)) / 3;
        this.grid.setHorizontalSpacing(dp);
        this.grid.setVerticalSpacing(dp);
        this.grid.setPadding(dp2, com.ovo.chats.Ui.dp(this, 4.0f), dp2, com.ovo.chats.Ui.dp(this, 28.0f));
        this.grid.setClipToPadding(false);
        this.grid.setBackgroundColor(com.ovo.chats.Ui.CREAM);
        column.addView(this.grid, new android.widget.LinearLayout.LayoutParams(-1, 0, 1.0f));
        com.ovo.chats.MediaPickerActivity.PhotoAdapter photoAdapter = new com.ovo.chats.MediaPickerActivity.PhotoAdapter();
        this.adapter = photoAdapter;
        this.grid.setAdapter((android.widget.ListAdapter) photoAdapter);
        this.grid.setOnItemClickListener(new android.widget.AdapterView.OnItemClickListener() { // from class: com.ovo.chats.MediaPickerActivity$$ExternalSyntheticLambda5
            @Override // android.widget.AdapterView.OnItemClickListener
            public final void onItemClick(android.widget.AdapterView adapterView, android.view.View view, int i, long j) {
                com.ovo.chats.MediaPickerActivity.this.m398lambda$onCreate$2$comovochatsMediaPickerActivity(adapterView, view, i, j);
            }
        });
        setContentView(column);
        refreshDone();
        ensurePermission();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* renamed from: lambda$onCreate$0$com-ovo-chats-MediaPickerActivity, reason: not valid java name */
    public /* synthetic */ void m396lambda$onCreate$0$comovochatsMediaPickerActivity(android.view.View view) {
        setResult(0);
        finish();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* renamed from: lambda$onCreate$1$com-ovo-chats-MediaPickerActivity, reason: not valid java name */
    public /* synthetic */ void m397lambda$onCreate$1$comovochatsMediaPickerActivity(android.view.View view) {
        finishPick();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* renamed from: lambda$onCreate$2$com-ovo-chats-MediaPickerActivity, reason: not valid java name */
    public /* synthetic */ void m398lambda$onCreate$2$comovochatsMediaPickerActivity(android.widget.AdapterView adapterView, android.view.View view, int i, long j) {
        toggle(i);
    }

    private java.lang.String[] permissions() {
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            return this.videoMode ? new java.lang.String[]{"android.permission.READ_MEDIA_VIDEO"} : this.allMode ? new java.lang.String[]{"android.permission.READ_MEDIA_IMAGES", "android.permission.READ_MEDIA_VIDEO"} : new java.lang.String[]{"android.permission.READ_MEDIA_IMAGES"};
        }
        return new java.lang.String[]{"android.permission.READ_EXTERNAL_STORAGE"};
    }

    private boolean hasPermission() {
        for (java.lang.String str : permissions()) {
            if (checkSelfPermission(str) != 0) {
                return false;
            }
        }
        return true;
    }

    private void ensurePermission() {
        if (hasPermission()) {
            load();
        } else {
            requestPermissions(permissions(), REQ_PERM);
        }
    }

    @Override // android.app.Activity
    public void onRequestPermissionsResult(int i, java.lang.String[] strArr, int[] iArr) {
        super.onRequestPermissionsResult(i, strArr, iArr);
        if (i != REQ_PERM) {
            return;
        }
        boolean z = false;
        if (iArr.length > 0 && iArr[0] == 0) {
            z = true;
        }
        if (z) {
            load();
            return;
        }
        this.status.setText("没有相册权限，读不到照片");
        this.grid.setVisibility(8);
        android.widget.TextView text = com.ovo.chats.Ui.text(this, "去设置里允许", 14.0f, -1, true);
        text.setGravity(17);
        text.setBackground(com.ovo.chats.Ui.ripple(com.ovo.chats.Ui.GREEN, com.ovo.chats.Ui.dp(this, 12.0f)));
        android.widget.LinearLayout.LayoutParams layoutParams = new android.widget.LinearLayout.LayoutParams(-1, com.ovo.chats.Ui.dp(this, 48.0f));
        layoutParams.leftMargin = com.ovo.chats.Ui.dp(this, 20.0f);
        layoutParams.rightMargin = com.ovo.chats.Ui.dp(this, 20.0f);
        layoutParams.topMargin = com.ovo.chats.Ui.dp(this, 16.0f);
        ((android.widget.LinearLayout) this.status.getParent()).addView(text, layoutParams);
        text.setOnClickListener(new android.view.View.OnClickListener() { // from class: com.ovo.chats.MediaPickerActivity$$ExternalSyntheticLambda7
            @Override // android.view.View.OnClickListener
            public final void onClick(android.view.View view) {
                com.ovo.chats.MediaPickerActivity.this.m399xba158197(view);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* renamed from: lambda$onRequestPermissionsResult$3$com-ovo-chats-MediaPickerActivity, reason: not valid java name */
    public /* synthetic */ void m399xba158197(android.view.View view) {
        try {
            startActivity(new android.content.Intent("android.settings.APPLICATION_DETAILS_SETTINGS", android.net.Uri.parse("package:" + getPackageName())));
        } catch (java.lang.Exception e) {
        }
    }

    private void load() {
        this.pool.execute(new java.lang.Runnable() { // from class: com.ovo.chats.MediaPickerActivity$$ExternalSyntheticLambda6
            @Override // java.lang.Runnable
            public final void run() {
                com.ovo.chats.MediaPickerActivity.this.m394lambda$load$5$comovochatsMediaPickerActivity();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* JADX WARN: Code restructure failed: missing block: B:17:0x0071, code lost:
    
        if (r10 != null) goto L33;
     */
    /* JADX WARN: Code restructure failed: missing block: B:18:0x0077, code lost:
    
        r10.close();
     */
    /* JADX WARN: Code restructure failed: missing block: B:22:0x0075, code lost:
    
        if (r10 == null) goto L34;
     */
    /* JADX WARN: Code restructure failed: missing block: B:31:0x003e, code lost:
    
        if (r2 != null) goto L20;
     */
    /* JADX WARN: Code restructure failed: missing block: B:32:0x0045, code lost:
    
        r2.close();
     */
    /* JADX WARN: Code restructure failed: missing block: B:35:0x0043, code lost:
    
        if (r2 == null) goto L21;
     */
    /* renamed from: lambda$load$5$com-ovo-chats-MediaPickerActivity, reason: not valid java name */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public /* synthetic */ void m394lambda$load$5$comovochatsMediaPickerActivity() {
        /*
            r11 = this;
            java.util.ArrayList r0 = new java.util.ArrayList
            r0.<init>()
            java.lang.String r1 = "_id"
            java.lang.String[] r1 = new java.lang.String[]{r1}
            java.lang.String r8 = "date_added DESC"
            boolean r2 = r11.videoMode
            r9 = 0
            r10 = 0
            if (r2 != 0) goto L17
            boolean r2 = r11.allMode
            if (r2 == 0) goto L48
        L17:
        L18:
            android.content.ContentResolver r2 = r11.getContentResolver()     // Catch: java.lang.Throwable -> L41
            android.net.Uri r3 = android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI     // Catch: java.lang.Throwable -> L41
            r5 = 0
            r6 = 0
            r4 = r1
            r7 = r8
            android.database.Cursor r2 = r2.query(r3, r4, r5, r6, r7)     // Catch: java.lang.Throwable -> L41
        L26:
            if (r2 == 0) goto L3e
            boolean r3 = r2.moveToNext()     // Catch: java.lang.Throwable -> L3c
            if (r3 == 0) goto L3e
            long r3 = r2.getLong(r9)     // Catch: java.lang.Throwable -> L3c
            android.net.Uri r5 = android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI     // Catch: java.lang.Throwable -> L3c
            android.net.Uri r3 = android.content.ContentUris.withAppendedId(r5, r3)     // Catch: java.lang.Throwable -> L3c
            r0.add(r3)     // Catch: java.lang.Throwable -> L3c
            goto L26
        L3c:
            r3 = move-exception
            goto L43
        L3e:
            if (r2 == 0) goto L48
            goto L45
        L41:
            r2 = move-exception
            r2 = r10
        L43:
            if (r2 == 0) goto L48
        L45:
            r2.close()
        L48:
            boolean r2 = r11.videoMode
            if (r2 != 0) goto L7a
        L4d:
            android.content.ContentResolver r2 = r11.getContentResolver()     // Catch: java.lang.Throwable -> L74
            android.net.Uri r3 = android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI     // Catch: java.lang.Throwable -> L74
            r5 = 0
            r6 = 0
            r4 = r1
            r7 = r8
            android.database.Cursor r10 = r2.query(r3, r4, r5, r6, r7)     // Catch: java.lang.Throwable -> L74
        L5b:
            if (r10 == 0) goto L71
            boolean r1 = r10.moveToNext()     // Catch: java.lang.Throwable -> L74
            if (r1 == 0) goto L71
            long r1 = r10.getLong(r9)     // Catch: java.lang.Throwable -> L74
            android.net.Uri r3 = android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI     // Catch: java.lang.Throwable -> L74
            android.net.Uri r1 = android.content.ContentUris.withAppendedId(r3, r1)     // Catch: java.lang.Throwable -> L74
            r0.add(r1)     // Catch: java.lang.Throwable -> L74
            goto L5b
        L71:
            if (r10 == 0) goto L7a
            goto L77
        L74:
            r1 = move-exception
            if (r10 == 0) goto L7a
        L77:
            r10.close()
        L7a:
            com.ovo.chats.MediaPickerActivity$$ExternalSyntheticLambda2 r1 = new com.ovo.chats.MediaPickerActivity$$ExternalSyntheticLambda2
            r1.<init>()
            r11.runOnUiThread(r1)
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: com.ovo.chats.MediaPickerActivity.m394lambda$load$5$comovochatsMediaPickerActivity():void");
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* renamed from: lambda$load$4$com-ovo-chats-MediaPickerActivity, reason: not valid java name */
    public /* synthetic */ void m393lambda$load$4$comovochatsMediaPickerActivity(java.util.List list) {
        java.lang.String str;
        this.items.clear();
        this.items.addAll(list);
        this.adapter.notifyDataSetChanged();
        android.widget.TextView textView = this.status;
        if (list.isEmpty()) {
            str = this.videoMode ? "相册里还没有视频" : this.allMode ? "相册里还没有照片或视频" : "相册里还没有照片";
        } else {
            str = "共 " + list.size() + " 项 · 点一下选中";
        }
        textView.setText(str);
    }

    private void toggle(int i) {
        if (i < 0 || i >= this.items.size()) {
            return;
        }
        java.lang.String uri = this.items.get(i).toString();
        if (this.maxCount <= 1) {
            this.picked.clear();
            this.picked.add(uri);
            this.adapter.notifyDataSetChanged();
            finishPick();
            return;
        }
        if (this.picked.contains(uri)) {
            this.picked.remove(uri);
        } else if (this.picked.size() < this.maxCount) {
            this.picked.add(uri);
        } else {
            com.ovo.chats.ToastCompat.show(this, "最多选 " + this.maxCount + " 张");
        }
        this.adapter.notifyDataSetChanged();
        refreshDone();
    }

    private void refreshDone() {
        this.doneBtn.setText((this.maxCount <= 1 || this.picked.isEmpty()) ? "完成" : "完成 " + this.picked.size());
        this.doneBtn.setAlpha(this.picked.isEmpty() ? 0.4f : 1.0f);
    }

    private void finishPick() {
        if (this.picked.isEmpty()) {
            com.ovo.chats.ToastCompat.show(this, "先选一张");
            return;
        }
        android.content.Intent intent = new android.content.Intent();
        if (this.picked.size() == 1) {
            intent.setData(android.net.Uri.parse(this.picked.get(0)));
        }
        intent.putStringArrayListExtra("uris", new java.util.ArrayList<>(this.picked));
        setResult(-1, intent);
        finish();
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* loaded from: classes.dex */
    public class PhotoAdapter extends android.widget.BaseAdapter {
        private PhotoAdapter() {
        }

        @Override // android.widget.Adapter
        public int getCount() {
            return com.ovo.chats.MediaPickerActivity.this.items.size();
        }

        @Override // android.widget.Adapter
        public java.lang.Object getItem(int i) {
            return com.ovo.chats.MediaPickerActivity.this.items.get(i);
        }

        @Override // android.widget.Adapter
        public long getItemId(int i) {
            return i;
        }

        @Override // android.widget.Adapter
        public android.view.View getView(int i, android.view.View view, android.view.ViewGroup viewGroup) {
            android.widget.FrameLayout frameLayout = view instanceof android.widget.FrameLayout ? (android.widget.FrameLayout) view : null;
            if (frameLayout == null) {
                frameLayout = new android.widget.FrameLayout(com.ovo.chats.MediaPickerActivity.this);
                int dp = com.ovo.chats.MediaPickerActivity.this.itemSize > 0 ? com.ovo.chats.MediaPickerActivity.this.itemSize : com.ovo.chats.Ui.dp(com.ovo.chats.MediaPickerActivity.this, 92.0f);
                frameLayout.setLayoutParams(new android.widget.AbsListView.LayoutParams(dp, dp));
                final int dp2 = com.ovo.chats.Ui.dp(com.ovo.chats.MediaPickerActivity.this, 12.0f);
                frameLayout.setClipToOutline(true);
                frameLayout.setBackground(com.ovo.chats.Ui.shape(-1185037, dp2));
                frameLayout.setOutlineProvider(new android.view.ViewOutlineProvider() { // from class: com.ovo.chats.MediaPickerActivity.PhotoAdapter.1
                    @Override // android.view.ViewOutlineProvider
                    public void getOutline(android.view.View view2, android.graphics.Outline outline) {
                        outline.setRoundRect(0, 0, view2.getWidth(), view2.getHeight(), dp2);
                    }
                });
                android.widget.ImageView imageView = new android.widget.ImageView(com.ovo.chats.MediaPickerActivity.this);
                imageView.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
                imageView.setBackgroundColor(-1185037);
                imageView.setTag(9101);
                frameLayout.addView(imageView, new android.widget.FrameLayout.LayoutParams(-1, -1));
                android.view.View view2 = new android.view.View(com.ovo.chats.MediaPickerActivity.this);
                view2.setBackgroundColor(861380206);
                view2.setTag(9103);
                view2.setVisibility(8);
                frameLayout.addView(view2, new android.widget.FrameLayout.LayoutParams(-1, -1));
                android.widget.TextView text = com.ovo.chats.Ui.text(com.ovo.chats.MediaPickerActivity.this, "✓", 12.0f, -1, true);
                text.setGravity(17);
                text.setTag(9102);
                android.widget.FrameLayout.LayoutParams layoutParams = new android.widget.FrameLayout.LayoutParams(com.ovo.chats.Ui.dp(com.ovo.chats.MediaPickerActivity.this, 22.0f), com.ovo.chats.Ui.dp(com.ovo.chats.MediaPickerActivity.this, 22.0f));
                layoutParams.gravity = 8388661;
                layoutParams.topMargin = com.ovo.chats.Ui.dp(com.ovo.chats.MediaPickerActivity.this, 6.0f);
                layoutParams.rightMargin = com.ovo.chats.Ui.dp(com.ovo.chats.MediaPickerActivity.this, 6.0f);
                frameLayout.addView(text, layoutParams);
            }
            android.widget.ImageView imageView2 = (android.widget.ImageView) frameLayout.findViewWithTag(9101);
            android.widget.TextView textView = (android.widget.TextView) frameLayout.findViewWithTag(9102);
            android.net.Uri uri = (android.net.Uri) com.ovo.chats.MediaPickerActivity.this.items.get(i);
            imageView2.setImageBitmap(null);
            imageView2.setTag(java.lang.Integer.valueOf(i + 8200));
            boolean contains = com.ovo.chats.MediaPickerActivity.this.picked.contains(uri.toString());
            int indexOf = com.ovo.chats.MediaPickerActivity.this.picked.indexOf(uri.toString());
            textView.setBackground(com.ovo.chats.Ui.shape(contains ? com.ovo.chats.Ui.GREEN : 1711276032, com.ovo.chats.Ui.dp(com.ovo.chats.MediaPickerActivity.this, 11.0f)));
            textView.setAlpha(contains ? 1.0f : 0.92f);
            textView.setText(contains ? java.lang.String.valueOf(indexOf + 1) : "");
            textView.setVisibility((com.ovo.chats.MediaPickerActivity.this.maxCount > 1 || contains) ? 0 : 4);
            if (com.ovo.chats.MediaPickerActivity.this.maxCount <= 1) {
                textView.setVisibility(8);
            }
            android.view.View findViewWithTag = frameLayout.findViewWithTag(9103);
            if (findViewWithTag != null) {
                findViewWithTag.setVisibility(contains ? 0 : 8);
            }
            com.ovo.chats.MediaPickerActivity.this.loadThumb(uri, imageView2, i);
            return frameLayout;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void loadThumb(final android.net.Uri uri, final android.widget.ImageView imageView, int i) {
        final java.lang.Object tag = imageView.getTag();
        this.pool.execute(new java.lang.Runnable() { // from class: com.ovo.chats.MediaPickerActivity$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                com.ovo.chats.MediaPickerActivity.this.m395lambda$loadThumb$7$comovochatsMediaPickerActivity(uri, tag, imageView);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* JADX WARN: Removed duplicated region for block: B:19:0x0038 A[Catch: all -> 0x004b, TryCatch #0 {all -> 0x004b, blocks: (B:3:0x0002, B:5:0x0008, B:11:0x0019, B:13:0x001e, B:17:0x002e, B:19:0x0038, B:21:0x0041), top: B:2:0x0002 }] */
    /* JADX WARN: Removed duplicated region for block: B:21:0x0041 A[Catch: all -> 0x004b, TRY_LEAVE, TryCatch #0 {all -> 0x004b, blocks: (B:3:0x0002, B:5:0x0008, B:11:0x0019, B:13:0x001e, B:17:0x002e, B:19:0x0038, B:21:0x0041), top: B:2:0x0002 }] */
    /* renamed from: lambda$loadThumb$7$com-ovo-chats-MediaPickerActivity, reason: not valid java name */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public /* synthetic */ void m395lambda$loadThumb$7$comovochatsMediaPickerActivity(android.net.Uri r6, final java.lang.Object r7, final android.widget.ImageView r8) {
        /*
            r5 = this;
            r0 = 0
            int r1 = android.os.Build.VERSION.SDK_INT     // Catch: java.lang.Throwable -> L4b
            r2 = 29
            if (r1 < r2) goto L19
            android.content.ContentResolver r1 = r5.getContentResolver()     // Catch: java.lang.Throwable -> L4b
            android.util.Size r2 = new android.util.Size     // Catch: java.lang.Throwable -> L4b
            r3 = 300(0x12c, float:4.2E-43)
            r2.<init>(r3, r3)     // Catch: java.lang.Throwable -> L4b
            android.graphics.Bitmap r6 = r1.loadThumbnail(r6, r2, r0)     // Catch: java.lang.Throwable -> L4b
            r0 = r6
            goto L4c
        L19:
            boolean r1 = r5.videoMode     // Catch: java.lang.Throwable -> L4b
            r2 = 1
            if (r1 != 0) goto L2d
            java.lang.String r1 = r6.toString()     // Catch: java.lang.Throwable -> L4b
            java.lang.String r3 = "/video/"
            boolean r1 = r1.contains(r3)     // Catch: java.lang.Throwable -> L4b
            if (r1 == 0) goto L2b
            goto L2d
        L2b:
            r1 = 0
            goto L2e
        L2d:
            r1 = r2
        L2e:
            java.lang.String r6 = r6.getLastPathSegment()     // Catch: java.lang.Throwable -> L4b
            long r3 = java.lang.Long.parseLong(r6)     // Catch: java.lang.Throwable -> L4b
            if (r1 == 0) goto L41
            android.content.ContentResolver r6 = r5.getContentResolver()     // Catch: java.lang.Throwable -> L4b
            android.graphics.Bitmap r6 = android.provider.MediaStore.Video.Thumbnails.getThumbnail(r6, r3, r2, r0)     // Catch: java.lang.Throwable -> L4b
            goto L49
        L41:
            android.content.ContentResolver r6 = r5.getContentResolver()     // Catch: java.lang.Throwable -> L4b
            android.graphics.Bitmap r6 = android.provider.MediaStore.Images.Thumbnails.getThumbnail(r6, r3, r2, r0)     // Catch: java.lang.Throwable -> L4b
        L49:
            r0 = r6
            goto L4c
        L4b:
            r6 = move-exception
        L4c:
            if (r0 != 0) goto L51
            return
        L51:
            com.ovo.chats.MediaPickerActivity$$ExternalSyntheticLambda1 r6 = new com.ovo.chats.MediaPickerActivity$$ExternalSyntheticLambda1
            r6.<init>()
            r5.runOnUiThread(r6)
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: com.ovo.chats.MediaPickerActivity.m395lambda$loadThumb$7$comovochatsMediaPickerActivity(android.net.Uri, java.lang.Object, android.widget.ImageView):void");
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static /* synthetic */ void lambda$loadThumb$6(java.lang.Object obj, android.widget.ImageView imageView, android.graphics.Bitmap bitmap) {
        if (obj == null || !obj.equals(imageView.getTag())) {
            return;
        }
        imageView.setImageBitmap(bitmap);
    }
}
