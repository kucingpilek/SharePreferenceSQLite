package com.sharepreferencesqlite;

import android.os.Bundle;
import android.widget.EditText;

public class EditProfileActivity extends PhotoActivity {

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);

        // Menampilkan layout edit profil
        layout(R.layout.activity_edit_profile);

        // Mengambil ID pengguna yang sedang login
        long id = session.id();

        // Mengambil data profil dari database
        String[] p = db.profile(id);

        // Memeriksa data profil
        if (p == null) {
            session.logout();
            go(LoginActivity.class, true);
            return;
        }

        // Menyiapkan foto profil
        setupPhoto(b, p[3]);

        // Mengisi data profil saat pertama kali dibuka
        if (b == null) {

            ((EditText) findViewById(R.id.nama))
                    .setText(p[0]);

            ((EditText) findViewById(R.id.email))
                    .setText(p[1]);

            ((EditText) findViewById(R.id.username))
                    .setText(p[2]);
        }

        // Tombol kembali
        findViewById(R.id.link).setOnClickListener(v -> {
            finish();
        });

        // Tombol simpan perubahan
        findViewById(R.id.submit).setOnClickListener(v -> {

            String n = value(R.id.nama);
            String e = value(R.id.email);
            String u = value(R.id.username);

            // Validasi data
            if (!valid(n, e, u)) {
                return;
            }

            // Mengambil lokasi foto profil
            final String photo = photoPath;

            // Menyimpan perubahan ke database
            task(v, () -> {

                boolean ok = db.update(id, n, e, u, photo);

                runOnUiThread(() -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    if (ok) {

                        // Menghapus foto lama jika diganti
                        if (p[3] != null &&
                                !p[3].equals(photo)) {
                            deleteFile(p[3]);
                        }

                        toast("Profil berhasil diperbarui");

                        // Kembali ke dashboard
                        finish();

                    } else {

                        toast(
                                "Gagal menyimpan: periksa email atau username"
                        );
                    }
                });
            });
        });
    }
}
