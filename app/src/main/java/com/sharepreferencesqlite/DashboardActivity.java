package com.sharepreferencesqlite;

import android.os.Bundle;
import android.content.Intent;
import android.widget.TextView;
import android.app.AlertDialog;
import android.util.Log;

public class DashboardActivity extends BaseActivity {

    private boolean asked = false;
    private boolean picking = false;

    private String exporting = null;
    private String exported = null;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);

        // Menampilkan halaman dashboard
        layout(R.layout.activity_dashboard);

        // Mengembalikan status sebelumnya
        if (b != null) {
            asked = b.getBoolean("asked");
            picking = b.getBoolean("picking");
            exporting = b.getString("exporting");
            exported = b.getString("exported");
        }

        // Tombol edit profil
        findViewById(R.id.submit).setOnClickListener(v -> {
            go(EditProfileActivity.class, false);
        });

        // Tombol logout
        findViewById(R.id.link).setOnClickListener(v -> {
            session.logout();
            go(LoginActivity.class, true);
        });
    }

    // Menyimpan status ketika Activity dibuat ulang
    @Override
    protected void onSaveInstanceState(Bundle b) {
        b.putBoolean("asked", asked);
        b.putBoolean("picking", picking);
        b.putString("exporting", exporting);
        b.putString("exported", exported);

        super.onSaveInstanceState(b);
    }

    // Memperbarui informasi profil ketika dashboard dibuka
    @Override
    protected void onResume() {
        super.onResume();

        String[] p = db.profile(session.id());

        // Memeriksa data profil
        if (p == null) {
            session.logout();
            go(LoginActivity.class, true);
            return;
        }

        // Menampilkan foto profil
        PhotoActivity.preview(this, p[3]);

        // Menampilkan informasi pengguna
        TextView profile = findViewById(R.id.profile);

        profile.setText(
                "Halo, " + p[0] + "!\n\n" +
                        "Nama: " + p[0] + "\n" +
                        "Email: " + p[1] + "\n" +
                        "Username: " + p[2] + "\n\n" +
                        "Status: Sesi aktif"
        );

        // Memeriksa ketersediaan foto
        if (p[3] == null || p[3].isEmpty() || picking) {
            return;
        }

        // Memeriksa apakah folder penyimpanan sudah dipilih
        if (PublicPhoto.configured(this)) {

            exportPhoto(p[3]);

        } else if (!asked) {

            asked = true;

            new AlertDialog.Builder(this)
                    .setTitle("Izin penyimpanan foto")
                    .setMessage(
                            "Pilih folder Prak Image Android " +
                                    "(atau folder praktikum pilihan Anda), " +
                                    "tekan Gunakan folder ini, lalu Izinkan. " +
                                    "Subfolder project dibuat otomatis."
                    )
                    .setPositiveButton("Lanjut", (d, w) -> {
                        picking = true;
                        PublicPhoto.choose(this);
                    })
                    .setNegativeButton("Nanti", null)
                    .show();
        }
    }

    // Proses ekspor foto
    private void exportPhoto(String photo) {

        if (photo == null ||
                photo.isEmpty() ||
                photo.equals(exporting) ||
                photo.equals(exported)) {
            return;
        }

        exporting = photo;

        worker.execute(() -> {

            try {

                // Menyimpan foto ke folder pilihan
                PublicPhoto.export(this, photo);

                runOnUiThread(() -> {

                    exporting = null;
                    exported = photo;

                    if (!isFinishing() && !isDestroyed()) {
                        toast("Foto tersimpan di folder project");
                    }
                });

            } catch (Exception e) {

                Log.e("PublicPhoto", "Export failed", e);

                runOnUiThread(() -> {

                    exporting = null;

                    if (!isFinishing() && !isDestroyed()) {

                        new AlertDialog.Builder(this)
                                .setTitle("Ekspor foto gagal")
                                .setMessage(String.valueOf(e.getMessage()))
                                .setPositiveButton(
                                        "Pilih ulang folder",
                                        (d, w) -> {
                                            picking = true;
                                            PublicPhoto.choose(this);
                                        }
                                )
                                .setNegativeButton("Nanti", null)
                                .show();
                    }
                });
            }
        });
    }

    // Menerima hasil pemilihan folder
    @Override
    protected void onActivityResult(
            int request,
            int result,
            Intent data) {

        super.onActivityResult(request, result, data);

        if (request == PublicPhoto.PICK_FOLDER) {

            picking = false;

            if (result == RESULT_OK && data != null) {

                try {

                    // Menyimpan izin akses folder
                    PublicPhoto.remember(this, data);

                    exported = null;

                    // Mengambil kembali data profil
                    String[] profile = db.profile(session.id());

                    if (profile != null && profile[3] != null) {
                        exportPhoto(profile[3]);
                    }

                } catch (Exception e) {

                    Log.e("PublicPhoto", "Permission failed", e);

                    toast("Izin folder gagal: " + e.getMessage());
                }
            }
        }
    }
}
