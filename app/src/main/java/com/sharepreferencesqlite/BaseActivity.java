package com.sharepreferencesqlite;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.widget.EditText;
import android.widget.CheckBox;
import android.widget.ScrollView;
import android.widget.Toast;
import android.view.View;
import android.view.WindowInsets;
import android.graphics.Rect;
import android.os.Build;
import android.text.method.PasswordTransformationMethod;

import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;

public abstract class BaseActivity extends Activity {

    protected DatabaseHelper db;
    protected SessionManager session;

    protected final ExecutorService worker =
            Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);

        db = new DatabaseHelper(this);
        session = new SessionManager(this);
    }

    // Mengatur layout
    protected void layout(int resource) {

        setContentView(resource);

        View root = findViewById(R.id.root);

        if (root != null) {

            root.setOnApplyWindowInsetsListener((v, insets) -> {

                if (Build.VERSION.SDK_INT >= 30) {

                    android.graphics.Insets bars =
                            insets.getInsets(
                                    WindowInsets.Type.systemBars()
                                            | WindowInsets.Type.ime()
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

            root.requestApplyInsets();

            // Membantu ScrollView mengikuti keyboard
            if (root instanceof ScrollView) {

                root.getViewTreeObserver()
                        .addOnGlobalLayoutListener(() -> {

                            View focused = getCurrentFocus();

                            if (focused instanceof EditText) {

                                Rect rect = new Rect();

                                focused.getDrawingRect(rect);

                                focused.requestRectangleOnScreen(
                                        rect,
                                        false
                                );
                            }
                        });
            }
        }

        // Mengatur tampilan password
        toggle(R.id.password, R.id.show_password);
        toggle(R.id.confirm, R.id.show_confirm);
    }

    // Fitur tampil dan sembunyikan password
    private void toggle(int field, int check) {

        EditText e = findViewById(field);
        CheckBox c = findViewById(check);

        if (e != null && c != null) {

            c.setOnCheckedChangeListener((buttonView, isChecked) -> {

                if (isChecked) {

                    e.setTransformationMethod(null);

                } else {

                    e.setTransformationMethod(
                            PasswordTransformationMethod.getInstance()
                    );
                }

                e.setSelection(e.length());
            });
        }
    }

    // Mengambil nilai EditText
    protected String value(int id) {

        EditText editText = findViewById(id);

        if (editText == null) {
            return "";
        }

        return editText.getText().toString().trim();
    }

    // Mengambil password
    protected String password(int id) {

        EditText editText = findViewById(id);

        if (editText == null) {
            return "";
        }

        return editText.getText().toString();
    }

    // Menampilkan pesan
    protected void toast(String s) {

        Toast.makeText(
                this,
                s,
                Toast.LENGTH_SHORT
        ).show();
    }

    // Berpindah halaman
    protected void go(Class<?> target, boolean clear) {

        Intent i = new Intent(this, target);

        if (clear) {

            i.setFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK
                            | Intent.FLAG_ACTIVITY_CLEAR_TASK
            );
        }

        startActivity(i);
    }

    // Validasi data registrasi
    protected boolean valid(String n, String e, String u) {

        if (u.contains("@")) {

            toast("Username tidak boleh mengandung @");
            return false;
        }

        if (n.isEmpty()
                || u.isEmpty()
                || !android.util.Patterns.EMAIL_ADDRESS
                .matcher(e)
                .matches()) {

            toast("Lengkapi nama, email valid dan username");
            return false;
        }

        return true;
    }

    // Menjalankan pekerjaan di background
    protected void task(View button, Runnable job) {

        if (button != null) {
            button.setEnabled(false);
        }

        worker.execute(() -> {

            try {

                job.run();

            } catch (Exception e) {

                runOnUiThread(() -> {

                    if (!isFinishing()) {
                        toast("Operasi gagal: " + e.getMessage());
                    }
                });

            } finally {

                runOnUiThread(() -> {

                    if (button != null && !isFinishing()) {
                        button.setEnabled(true);
                    }
                });
            }
        });
    }

    // Menutup database ketika Activity dihancurkan
    @Override
    protected void onDestroy() {

        worker.execute(() -> {

            if (db != null) {
                db.close();
            }
        });

        worker.shutdown();

        super.onDestroy();
    }
}
