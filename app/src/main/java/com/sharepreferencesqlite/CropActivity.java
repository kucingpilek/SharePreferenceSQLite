package com.sharepreferencesqlite;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ImageDecoder;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import android.os.Build;

import java.io.FileOutputStream;
import java.io.IOException;
import java.util.UUID;

public class CropActivity extends Activity {

    private Bitmap bitmap;
    private ImageView image;

    private SeekBar zoom;
    private SeekBar x;
    private SeekBar y;

    private LinearLayout content;

    private static final int OUTPUT_SIZE = 512;

    @Override
    protected void onCreate(Bundle b) {

        super.onCreate(b);

        // Mengambil foto dari galeri
        Uri uri = getIntent().getData();

        if (uri == null) {
            Toast.makeText(
                    this,
                    "Foto tidak ditemukan",
                    Toast.LENGTH_SHORT
            ).show();

            finish();
            return;
        }

        try {

            // Membaca dan membatasi ukuran foto
            if (Build.VERSION.SDK_INT >= 28) {

                ImageDecoder.Source source =
                        ImageDecoder.createSource(
                                getContentResolver(),
                                uri
                        );

                bitmap = ImageDecoder.decodeBitmap(
                        source,
                        (decoder, info, source1) -> {

                            int w = info.getSize().getWidth();
                            int h = info.getSize().getHeight();

                            float scale = Math.min(
                                    1f,
                                    2048f / Math.max(w, h)
                            );

                            decoder.setTargetSize(
                                    Math.max(1, (int) (w * scale)),
                                    Math.max(1, (int) (h * scale))
                            );

                            decoder.setAllocator(
                                    ImageDecoder.ALLOCATOR_SOFTWARE
                            );
                        }
                );

            } else {

                bitmap = BitmapFactory.decodeStream(
                        getContentResolver().openInputStream(uri)
                );
            }

            if (bitmap == null) {
                throw new IOException("Bitmap kosong");
            }

        } catch (Exception e) {

            Toast.makeText(
                    this,
                    "Foto tidak dapat dibuka",
                    Toast.LENGTH_SHORT
            ).show();

            finish();
            return;
        }

        // Membuat tampilan halaman crop
        ScrollView scroll = new ScrollView(this);

        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);

        int pad = (int) (
                20 * getResources()
                        .getDisplayMetrics().density
        );

        content.setPadding(pad, pad, pad, pad);

        scroll.addView(content);

        setContentView(scroll);

        // Judul halaman
        TextView title = new TextView(this);

        title.setText("Crop foto profil (1:1)");
        title.setTextSize(24);
        title.setTextColor(Color.BLACK);

        content.addView(title);

        // Preview foto
        image = new ImageView(this);

        image.setScaleType(ImageView.ScaleType.FIT_CENTER);

        LinearLayout.LayoutParams imageParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        (int) (
                                280 * getResources()
                                        .getDisplayMetrics().density
                        )
                );

        imageParams.topMargin = pad;

        content.addView(image, imageParams);

        // Pengaturan zoom dan posisi
        zoom = slider(content, "Zoom", 0);
        x = slider(content, "Posisi horizontal", 50);
        y = slider(content, "Posisi vertikal", 50);

        // Listener SeekBar
        SeekBar.OnSeekBarChangeListener listener =
                new SeekBar.OnSeekBarChangeListener() {

                    @Override
                    public void onProgressChanged(
                            SeekBar seekBar,
                            int progress,
                            boolean fromUser
                    ) {
                        refresh();
                    }

                    @Override
                    public void onStartTrackingTouch(SeekBar seekBar) {
                    }

                    @Override
                    public void onStopTrackingTouch(SeekBar seekBar) {
                    }
                };

        zoom.setOnSeekBarChangeListener(listener);
        x.setOnSeekBarChangeListener(listener);
        y.setOnSeekBarChangeListener(listener);

        refresh();

        // Tombol simpan
        Button save = new Button(this);

        save.setText("Simpan Crop");
        save.setTextColor(Color.WHITE);

        GradientDrawable saveBackground =
                new GradientDrawable();

        saveBackground.setColor(Color.rgb(22, 143, 137));
        saveBackground.setCornerRadius(20);

        save.setBackground(saveBackground);

        LinearLayout.LayoutParams buttonParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        buttonParams.topMargin = pad;

        content.addView(save, buttonParams);

        save.setOnClickListener(v -> savePhoto());

        // Tombol batal
        Button cancel = new Button(this);

        cancel.setText("Batal");

        content.addView(cancel);

        cancel.setOnClickListener(v -> finish());

        // Mengatur system insets
        scroll.setOnApplyWindowInsetsListener((v, insets) -> {

            if (Build.VERSION.SDK_INT >= 30) {

                android.graphics.Insets bars =
                        insets.getInsets(
                                WindowInsets.Type.systemBars()
                        );

                v.setPadding(
                        bars.left,
                        bars.top,
                        bars.right,
                        bars.bottom
                );

            } else {

                v.setPadding(
                        insets.getSystemWindowInsetLeft(),
                        insets.getSystemWindowInsetTop(),
                        insets.getSystemWindowInsetRight(),
                        insets.getSystemWindowInsetBottom()
                );
            }

            return insets;
        });

        scroll.requestApplyInsets();
    }

    // Membuat slider pengaturan
    private SeekBar slider(
            LinearLayout container,
            String label,
            int value
    ) {

        TextView text = new TextView(this);

        text.setText(label);
        text.setTextSize(16);
        text.setTextColor(Color.BLACK);

        container.addView(text);

        SeekBar seekBar = new SeekBar(this);

        seekBar.setMax(100);
        seekBar.setProgress(value);

        container.addView(seekBar);

        return seekBar;
    }

    // Menghasilkan foto berbentuk persegi
    private Bitmap crop() {

        int w = bitmap.getWidth();
        int h = bitmap.getHeight();

        int minSize = Math.min(w, h);

        float zoomValue = zoom.getProgress() / 50f;

        int size = Math.max(
                1,
                (int) (minSize / (1f + zoomValue))
        );

        int left = (w - size) * x.getProgress() / 100;

        int top = (h - size) * y.getProgress() / 100;

        Bitmap cropped = Bitmap.createBitmap(
                bitmap,
                left,
                top,
                size,
                size
        );

        Bitmap result = Bitmap.createScaledBitmap(
                cropped,
                OUTPUT_SIZE,
                OUTPUT_SIZE,
                true
        );

        if (cropped != result) {
            cropped.recycle();
        }

        return result;
    }

    // Memperbarui preview
    private void refresh() {

        if (bitmap == null || image == null) {
            return;
        }

        Bitmap previewBitmap = crop();

        image.setImageBitmap(previewBitmap);
    }

    // Menyimpan foto ke penyimpanan internal
    private void savePhoto() {

        String name = "profile_"
                + UUID.randomUUID()
                + ".jpg";

        Bitmap result = null;

        try {

            result = crop();

            try (FileOutputStream out =
                         openFileOutput(name, MODE_PRIVATE)) {

                boolean success = result.compress(
                        Bitmap.CompressFormat.JPEG,
                        90,
                        out
                );

                if (!success) {
                    throw new IOException(
                            "Gagal mengompres foto"
                    );
                }
            }

            Intent resultIntent = new Intent();

            resultIntent.putExtra("photo", name);

            setResult(RESULT_OK, resultIntent);

            finish();

        } catch (Exception e) {

            Toast.makeText(
                    this,
                    "Gagal menyimpan foto",
                    Toast.LENGTH_SHORT
            ).show();

        } finally {

            if (result != null && !result.isRecycled()) {
                result.recycle();
            }
        }
    }

    @Override
    protected void onDestroy() {

        super.onDestroy();

        if (bitmap != null && !bitmap.isRecycled()) {
            bitmap.recycle();
        }
    }
}
