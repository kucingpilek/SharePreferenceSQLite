package com.sharepreferencesqlite;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteConstraintException;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "db_authentication.db";
    private static final int DATABASE_VERSION = 2;

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    // Membuat tabel users
    @Override
    public void onCreate(SQLiteDatabase db) {

        String query = "CREATE TABLE users (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "nama TEXT NOT NULL, " +
                "email TEXT NOT NULL COLLATE NOCASE UNIQUE, " +
                "username TEXT NOT NULL COLLATE NOCASE UNIQUE, " +
                "password_hash TEXT NOT NULL, " +
                "photo TEXT" +
                ")";

        db.execSQL(query);
    }

    // Memperbarui struktur database
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {

        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE users ADD COLUMN photo TEXT");
        }
    }

    // Menyiapkan data pengguna
    private ContentValues values(String nama, String email, String username) {

        ContentValues v = new ContentValues();

        v.put("nama", nama);
        v.put("email", email);
        v.put("username", username);

        return v;
    }

    // Memeriksa apakah email sudah digunakan
    public boolean emailExists(String email) {
        return exists("email", email);
    }

    // Memeriksa apakah username sudah digunakan
    public boolean usernameExists(String username) {
        return exists("username", username);
    }

    // Fungsi pemeriksaan data
    private boolean exists(String column, String value) {

        try (Cursor c = getReadableDatabase().query(
                "users",
                new String[]{"id"},
                column + "=?",
                new String[]{value},
                null,
                null,
                null,
                "1"
        )) {

            return c.moveToFirst();
        }
    }

    // Registrasi pengguna
    public long register(
            String nama,
            String email,
            String username,
            String password,
            String photo
    ) {

        ContentValues v = values(nama, email, username);

        v.put("password_hash", PasswordHelper.hash(password));
        v.put("photo", photo);

        return getWritableDatabase().insert("users", null, v);
    }

    // Login menggunakan username atau email
    public long login(String username, String password) {

        String column = username.contains("@") ? "email" : "username";

        try (Cursor c = getReadableDatabase().query(
                "users",
                new String[]{"id", "password_hash"},
                column + "=?",
                new String[]{username.trim()},
                null,
                null,
                null
        )) {

            if (c.moveToFirst()) {

                String passwordHash = c.getString(1);

                if (PasswordHelper.verify(password, passwordHash)) {
                    return c.getLong(0);
                }
            }
        }

        return -1;
    }

    // Mengambil profil pengguna
    public String[] profile(long id) {

        try (Cursor c = getReadableDatabase().query(
                "users",
                new String[]{"nama", "email", "username", "photo"},
                "id=?",
                new String[]{String.valueOf(id)},
                null,
                null,
                null
        )) {

            if (c.moveToFirst()) {

                return new String[]{
                        c.getString(0),
                        c.getString(1),
                        c.getString(2),
                        c.getString(3)
                };
            }
        }

        return null;
    }

    // Memperbarui profil pengguna
    public boolean update(
            long id,
            String nama,
            String email,
            String username,
            String photo
    ) {

        ContentValues v = values(nama, email, username);
        v.put("photo", photo);

        try {

            int result = getWritableDatabase().update(
                    "users",
                    v,
                    "id=?",
                    new String[]{String.valueOf(id)}
            );

            return result == 1;

        } catch (SQLiteConstraintException e) {

            return false;
        }
    }
}
