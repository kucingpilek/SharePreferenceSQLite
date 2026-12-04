package com.sharepreferencesqlite;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.widget.ImageView;
import android.view.View;

import java.io.File;

public abstract class PhotoActivity extends BaseActivity {

    protected String photoPath;

    // Mengekspor foto yang sudah tersimpan
    protected void exportSaved(String photo) {

        if (photo == null || photo.isEmpty()) {
            return;
        }

        if (!PublicPhoto.configured(this)) {
            return;
        }

        try {

            PublicPhoto.export(this, photo);

        } catch (Exception e) {

            toast("Foto privat tersimpan; ekspor publik akan dicoba kembali.");
        }
    }

    // Mengatur foto profil
    protected void setupPhoto(Bundle b, String existing) {

        if (b == null) {
            photoPath = existing;
        } else {
            photoPath = b.getString("photoPath", existing);
        }

        preview(this, photoPath);

        View photoView = findViewById(R.id.photo);

        if (photoView != null) {

            photoView.setOnClickListener(v -> {

                Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);

                i.setType("image/*");

                i.addCategory(Intent.CATEGORY_OPENABLE);

                startActivityForResult(i, 101);
            });
        }
    }

    // Menampilkan preview foto
    public static void preview(Activity activity, String path) {

        ImageView image = activity.findViewById(R.id.avatar);

        if (image == null) {
            return;
        }

        image.setClipToOutline(true);

        if (path != null && !path.isEmpty()) {

            File file = new File(activity.getFilesDir(), path);

            if (file.exists()) {

                Bitmap bitmap = BitmapFactory.decodeFile(
                        file.getAbsolutePath()
                );

                if (bitmap != null) {
                    image.setImageBitmap(bitmap);
                }
            }
        }
    }

    // Menyimpan status foto ketika Activity dihentikan sementara
    @Override
    protected void onSaveInstanceState(Bundle b) {

        b.putString("photoPath", photoPath);

        super.onSaveInstanceState(b);
    }

    // Menerima hasil pemilihan foto dan proses crop
    @Override
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data
    ) {

        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode != RESULT_OK || data == null) {
            return;
        }

        // Hasil pemilihan foto
        if (requestCode == 101 && data.getData() != null) {

            Intent i = new Intent(this, CropActivity.class);

            i.setData(data.getData());

            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

            startActivityForResult(i, 102);
        }

        // Hasil pemotongan foto
        else if (requestCode == 102) {

            photoPath = data.getStringExtra("photo");

            preview(this, photoPath);
        }
    }
}
