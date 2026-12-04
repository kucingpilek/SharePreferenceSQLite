package com.sharepreferencesqlite;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.database.Cursor;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.IOException;

public final class PublicPhoto {

    public static final int PICK_FOLDER = 301;

    private static final String PROJECT = "SharePreferenceSQLite";
    private static final String PREF_NAME = "PhotoStorage";
    private static final String PREF_TREE = "tree";

    private PublicPhoto() {
        // Mencegah pembuatan objek
    }

    // Membuka pemilihan folder
    public static void choose(Activity activity) {

        Intent intent = new Intent(
                Intent.ACTION_OPEN_DOCUMENT_TREE
        );

        intent.addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION
                        | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                        | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
                        | Intent.FLAG_GRANT_PREFIX_URI_PERMISSION
        );

        activity.startActivityForResult(intent, PICK_FOLDER);
    }

    // Menyimpan izin akses folder yang dipilih
    public static void remember(Activity activity, Intent data)
            throws Exception {

        if (data == null || data.getData() == null) {
            throw new IOException("Folder tidak dipilih");
        }

        Uri uri = data.getData();

        int grantedFlags = data.getFlags()
                & (Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);

        if ((grantedFlags & Intent.FLAG_GRANT_WRITE_URI_PERMISSION) == 0
                || (grantedFlags & Intent.FLAG_GRANT_READ_URI_PERMISSION) == 0) {

            throw new IOException("Izin baca/tulis tidak diberikan");
        }

        activity.getContentResolver()
                .takePersistableUriPermission(uri, grantedFlags);

        String documentId =
                DocumentsContract.getTreeDocumentId(uri);

        if (documentId == null || documentId.isEmpty()) {
            throw new IOException("Folder tidak valid");
        }

        activity.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(PREF_TREE, uri.toString())
                .apply();

        if (!configured(activity)) {
            throw new IOException("Izin folder tidak tersimpan");
        }
    }

    // Memeriksa apakah folder sudah dipilih
    public static boolean configured(Context context) {

        String saved = context.getSharedPreferences(
                PREF_NAME,
                Context.MODE_PRIVATE
        ).getString(PREF_TREE, null);

        if (saved == null) {
            return false;
        }

        for (android.content.UriPermission permission :
                context.getContentResolver()
                        .getPersistedUriPermissions()) {

            if (permission.getUri().toString().equals(saved)
                    && permission.isReadPermission()
                    && permission.isWritePermission()) {

                return true;
            }
        }

        return false;
    }

    // Mengambil dokumen di dalam folder
    private static Uri child(
            Context context,
            Uri tree,
            Uri parent,
            String name
    ) throws IOException {

        Uri children =
                DocumentsContract.buildChildDocumentsUriUsingTree(
                        tree,
                        DocumentsContract.getDocumentId(parent)
                );

        String[] projection = {
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME
        };

        try (Cursor cursor = context.getContentResolver().query(
                children,
                projection,
                null,
                null,
                null
        )) {

            if (cursor == null) {
                throw new IOException("Folder tidak dapat dibaca");
            }

            while (cursor.moveToNext()) {

                String displayName = cursor.getString(1);

                if (name.equals(displayName)) {

                    String documentId = cursor.getString(0);

                    return DocumentsContract.buildDocumentUriUsingTree(
                            tree,
                            documentId
                    );
                }
            }
        }

        return null;
    }

    // Mengekspor foto ke folder publik
    public static void export(Context context, String name)
            throws Exception {

        if (name == null || name.trim().isEmpty()) {
            throw new IOException("Nama foto tidak valid");
        }

        // Pastikan nama file tidak mengandung path
        if (!new File(name).getName().equals(name)) {
            throw new IOException("Nama file tidak valid");
        }

        if (!configured(context)) {
            throw new IOException("Folder belum dipilih");
        }

        String saved = context.getSharedPreferences(
                PREF_NAME,
                Context.MODE_PRIVATE
        ).getString(PREF_TREE, null);

        if (saved == null) {
            throw new IOException("Folder belum dipilih");
        }

        Uri tree = Uri.parse(saved);

        String treeId =
                DocumentsContract.getTreeDocumentId(tree);

        Uri root = DocumentsContract.buildDocumentUriUsingTree(
                tree,
                treeId
        );

        // Mencari folder proyek
        Uri dir;

        if (PROJECT.equals(getLastSegment(treeId))) {

            dir = root;

        } else {

            dir = child(context, tree, root, PROJECT);

            // Membuat folder proyek jika belum ada
            if (dir == null) {

                dir = DocumentsContract.createDocument(
                        context.getContentResolver(),
                        root,
                        DocumentsContract.Document.MIME_TYPE_DIR,
                        PROJECT
                );
            }
        }

        if (dir == null) {
            throw new IOException("Gagal membuat folder project");
        }

        // Memeriksa file tujuan
        Uri destination = child(
                context,
                tree,
                dir,
                name
        );

        boolean created = destination == null;

        if (created) {

            destination = DocumentsContract.createDocument(
                    context.getContentResolver(),
                    dir,
                    "image/jpeg",
                    name
            );
        }

        if (destination == null) {
            throw new IOException("Gagal membuat file foto");
        }

        File source = new File(
                context.getFilesDir(),
                name
        );

        if (!source.exists()) {
            throw new IOException("Foto sumber tidak ditemukan");
        }

        try (
                InputStream input = new FileInputStream(source);
                OutputStream output =
                        context.getContentResolver()
                                .openOutputStream(destination, "w")
        ) {

            if (output == null) {
                throw new IOException("Gagal membuka file tujuan");
            }

            byte[] buffer = new byte[8192];

            int length;

            while ((length = input.read(buffer)) != -1) {
                output.write(buffer, 0, length);
            }

            output.flush();

        } catch (Exception e) {

            // Hapus file tujuan yang baru dibuat jika ekspor gagal
            if (created) {

                try {
                    DocumentsContract.deleteDocument(
                            context.getContentResolver(),
                            destination
                    );

                } catch (Exception ignored) {
                }
            }

            throw e;
        }
    }

    // Mengambil nama bagian terakhir dari document ID
    private static String getLastSegment(String documentId) {

        int index = documentId.lastIndexOf('/');

        if (index >= 0) {
            return documentId.substring(index + 1);
        }

        index = documentId.lastIndexOf(':');

        if (index >= 0) {
            return documentId.substring(index + 1);
        }

        return documentId;
    }
}
