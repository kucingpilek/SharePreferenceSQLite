package com.sharepreferencesqlite;

import android.os.Bundle;

public class MainActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);

        if (session.id() > 0 && db.profile(session.id()) != null) {
            go(DashboardActivity.class, true);
        } else {
            go(LoginActivity.class, true);
        }

        finish();
    }
}