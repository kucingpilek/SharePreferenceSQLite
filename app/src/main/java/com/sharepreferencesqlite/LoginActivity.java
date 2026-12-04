package com.sharepreferencesqlite;

import android.os.Bundle;
import android.view.View;

public class LoginActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);

        // Menampilkan layout halaman login
        layout(R.layout.activity_login);

        // Tombol untuk menuju halaman register
        findViewById(R.id.link).setOnClickListener(v -> {
            go(RegisterActivity.class, false);
        });

        // Tombol login
        findViewById(R.id.submit).setOnClickListener(v -> {

            String u = value(R.id.username);
            String p = password(R.id.password);

            // Validasi input
            if (u.isEmpty() || p.isEmpty()) {
                toast("Isi username atau email dan password");
                return;
            }

            // Proses login ke database
            task(v, () -> {

                long id = db.login(u, p);

                runOnUiThread(() -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    if (id > 0) {

                        // Menyimpan sesi pengguna
                        session.login(id);

                        toast("Login berhasil");

                        // Menuju dashboard
                        go(DashboardActivity.class, true);

                    } else {

                        toast("Username/email atau password salah");

                    }
                });
            });
        });
    }
}
