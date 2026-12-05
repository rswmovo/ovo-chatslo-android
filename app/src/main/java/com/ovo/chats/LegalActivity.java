package com.ovo.chats;

import android.app.Activity;
import android.os.Bundle;

public class LegalActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Legal.showReader(this);
    }
}