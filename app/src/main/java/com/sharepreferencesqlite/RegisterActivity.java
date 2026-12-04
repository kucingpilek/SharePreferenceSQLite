package com.sharepreferencesqlite;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Patterns;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

public class RegisterActivity extends PhotoActivity {

    private boolean busy = false;

    private boolean validateField(int id, int errorId, boolean email) {
        EditText field = findViewById(id);
        TextView error = findViewById(errorId);

        String v = value(id);
        String msg = "";

        if (v.isEmpty()) {
            msg = email ? "Email wajib diisi" : "Username wajib diisi";
        } else if (email && !Patterns.EMAIL_ADDRESS.matcher(v).matches()) {
            msg = "Format email tidak valid";
        } else if (!email && v.contains("@")) {
            msg = "Username tidak boleh mengandung @";
        } else {
            boolean exists = email
                    ? db.emailExists(v)
                    : db.usernameExists(v);

            if (exists) {
                msg = email
                        ? "Email sudah digunakan"
                        : "Username sudah digunakan";
            }
        }

        int left = field.getPaddingLeft();
        int top = field.getPaddingTop();
        int right = field.getPaddingRight();
        int bottom = field.getPaddingBottom();

        field.setBackgroundResource(
                msg.isEmpty()
                        ? R.drawable.bg_input
                        : R.drawable.bg_input_error
        );

        field.setPadding(left, top, right, bottom);

        error.setText(msg);
        error.setVisibility(msg.isEmpty() ? View.GONE : View.VISIBLE);

        return msg.isEmpty();
    }

    private boolean validateInputs() {
        boolean e = validateField(
                R.id.email,
                R.id.email_error,
                true
        );

        boolean u = validateField(
                R.id.username,
                R.id.username_error,
                false
        );

        boolean valid = e && u && !busy;

        findViewById(R.id.submit).setEnabled(valid);
        findViewById(R.id.submit).setAlpha(valid ? 1f : 0.5f);

        return e && u;
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);

        layout(R.layout.activity_register);
        setupPhoto(b, null);

        TextWatcher watcher = new TextWatcher() {

            @Override
            public void beforeTextChanged(
                    CharSequence s,
                    int start,
                    int count,
                    int after
            ) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s,
                    int start,
                    int before,
                    int count
            ) {
                validateInputs();
            }

            @Override
            public void afterTextChanged(Editable e) {
            }
        };

        ((EditText) findViewById(R.id.email))
                .addTextChangedListener(watcher);

        ((EditText) findViewById(R.id.username))
                .addTextChangedListener(watcher);

        validateInputs();

        findViewById(R.id.link).setOnClickListener(v ->
                go(LoginActivity.class, true)
        );

        findViewById(R.id.submit).setOnClickListener(v -> {

            if (busy || !validateInputs()) {
                return;
            }

            String n = value(R.id.nama);
            String e = value(R.id.email);
            String u = value(R.id.username);
            String p = password(R.id.password);
            String c = password(R.id.confirm);

            if (!valid(n, e, u)) {
                return;
            }

            if (p.length() < 8) {
                ((EditText) findViewById(R.id.password))
                        .setError("Password minimal 8 karakter");
                return;
            }

            if (!p.equals(c)) {
                ((EditText) findViewById(R.id.confirm))
                        .setError("Konfirmasi password tidak cocok");
                return;
            }

            final String photo = photoPath;

            busy = true;
            validateInputs();

            worker.execute(() -> {

                long result = -1;

                try {
                    result = db.register(n, e, u, p, photo);
                } catch (Exception ex) {
                    ex.printStackTrace();
                }

                final long id = result;

                runOnUiThread(() -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    busy = false;
                    validateInputs();

                    if (id > 0) {
                        session.login(id);
                        toast("Registrasi berhasil");
                        go(DashboardActivity.class, true);
                    } else {
                        toast("Registrasi gagal. Email atau username mungkin sudah digunakan.");
                    }
                });
            });
        });
    }
}
