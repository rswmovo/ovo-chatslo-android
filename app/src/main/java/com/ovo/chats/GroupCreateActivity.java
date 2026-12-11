package com.ovo.chats;

import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class GroupCreateActivity extends PageBase {
    private EditText nameField;
    private LinearLayout friendBox;
    private final List<Integer> picked = new ArrayList<>();
    private TextView actionView;

    @Override protected void onBuild() {
        setTitle2("选择群成员");
        actionView = setHeaderAction("创建", this::submit);

        nameField = new EditText(this);
        nameField.setHint("给群取个名字");
        nameField.setSingleLine(true);
        nameField.setTextSize(15);
        nameField.setBackground(Ui.shape(Ui.SOFT, Ui.dp(this, 22)));
        nameField.setPadding(Ui.dp(this, 18), Ui.dp(this, 10), Ui.dp(this, 18), Ui.dp(this, 10));
        LinearLayout.LayoutParams nlp = Ui.lp(-1, Ui.dp(this, 46));
        nlp.bottomMargin = Ui.dp(this, 12);
        body.addView(nameField, nlp);

        friendBox = Ui.column(this);
        body.addView(friendBox);

        nameField.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {}
            public void afterTextChanged(Editable s) { refreshAction(); }
        });

        Api.get("/friends", (json, error) -> {
            if (json == null) return;
            JSONArray arr = Api.arr(json, "friends");
            if (arr.length() == 0) { friendBox.addView(hint("还没有好友，先去加好友")); return; }
            for (int i = 0; i < arr.length(); i++) {
                final JSONObject u = arr.optJSONObject(i);
                if (u == null) continue;
                friendBox.addView(memberRow(u));
            }
        });
        refreshAction();
    }

    private View memberRow(final JSONObject u) {
        final int uid = u.optInt("id", 0);
        String name = Remarks.get(this, uid, u.optString("name", "用户"));
        if (name.isEmpty()) name = "用户";

        LinearLayout row = Ui.row(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.dp(this, 6), Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10));
        row.setBackground(Ui.ripple(0x00000000, Ui.dp(this, 16)));

        FrameLayout avatarBox = new FrameLayout(this);
        avatarBox.setBackground(Ui.shape(Ui.BUBBLE_ME, Ui.dp(this, 20)));
        TextView initial = Ui.text(this, name.substring(0, 1), 16, Ui.GREEN_DARK, true);
        initial.setGravity(Gravity.CENTER);
        avatarBox.addView(initial, new FrameLayout.LayoutParams(-1, -1));
        CircleImageView avatar = new CircleImageView(this);
        avatarBox.addView(avatar, new FrameLayout.LayoutParams(-1, -1));
        String avatarUrl = u.optString("avatar", "");
        if (!avatarUrl.isEmpty()) {
            avatar.setTag(avatarUrl);
            ImageLoader.load(avatarUrl, avatar);
            initial.setVisibility(View.GONE);
        }
        row.addView(avatarBox, Ui.lp(Ui.dp(this, 40), Ui.dp(this, 40)));

        LinearLayout col = Ui.column(this);
        LinearLayout.LayoutParams clp = Ui.lp(0, -2, 1f);
        clp.leftMargin = Ui.dp(this, 12);
        col.addView(Ui.text(this, name, 15, Ui.INK, true));
        TextView uidText = Ui.text(this, "UID " + uid, 11, Ui.MUTED, false);
        uidText.setPadding(0, Ui.dp(this, 2), 0, 0);
        col.addView(uidText);
        row.addView(col, clp);

        final TextView circle = new TextView(this);
        circle.setGravity(Gravity.CENTER);
        circle.setTextSize(13);
        circle.setTextColor(0xFFFFFFFF);
        row.addView(circle, Ui.lp(Ui.dp(this, 26), Ui.dp(this, 26)));
        paintCircle(circle, picked.contains(uid));

        row.setOnClickListener(v -> {
            if (picked.contains(uid)) picked.remove(Integer.valueOf(uid));
            else picked.add(uid);
            paintCircle(circle, picked.contains(uid));
            refreshAction();
        });
        return row;
    }

    private void paintCircle(TextView v, boolean on) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        if (on) {
            d.setColor(Ui.GREEN);
            v.setText("✓");
        } else {
            d.setColor(0x00000000);
            d.setStroke(Math.max(1, Ui.dp(this, 1.5f)), 0x8C9A93AE);
            v.setText("");
        }
        v.setBackground(d);
    }

    private void refreshAction() {
        if (actionView == null) return;
        String name = nameField.getText().toString().trim();
        boolean can = !name.isEmpty() && !picked.isEmpty();
        actionView.setAlpha(can ? 1f : 0.45f);
        actionView.setText(picked.isEmpty() ? "创建" : "创建 " + picked.size());
        actionView.setEnabled(can);
    }

    private void submit() {
        String name = nameField.getText().toString().trim();
        if (name.isEmpty()) { ToastCompat.show(this, "写个群名"); return; }
        if (picked.isEmpty()) { ToastCompat.show(this, "至少选一个成员"); return; }
        try {
            JSONObject b = new JSONObject();
            b.put("name", name);
            JSONArray members = new JSONArray();
            for (int id : picked) members.put(id);
            b.put("members", members);
            Api.post("/group_create", b, (json, error) -> {
                if (error != null || !Api.ok(json)) { ToastCompat.show(this, Api.error(json, "创建失败")); return; }
                JSONObject g = Api.obj(json, "group");
                ToastCompat.show(this, "群已创建");
                if (g != null) {
                    startActivity(new Intent(this, ChatActivity.class)
                            .putExtra("gid", g.optInt("id", 0))
                            .putExtra("name", g.optString("name", name)));
                }
                finish();
            });
        } catch (Exception ignored) {}
    }
}