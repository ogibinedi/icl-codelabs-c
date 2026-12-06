package com.icl.codelabs_c.data;

import android.content.ContentResolver;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;

import com.icl.codelabs_c.domain.model.SourceFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

public final class DocumentIoHelper {

    private DocumentIoHelper() {
    }

    public static void writeText(ContentResolver resolver, Uri uri, String content) throws IOException {
        try (OutputStream os = resolver.openOutputStream(uri, "wt")) {
            if (os == null) {
                throw new IOException("Tidak dapat membuka file tujuan");
            }
            os.write(content.getBytes(StandardCharsets.UTF_8));
            os.flush();
        }
    }

    public static SourceFile readSourceFile(ContentResolver resolver, Uri uri) throws IOException {
        String name = queryDisplayName(resolver, uri);
        if (name == null || name.trim().isEmpty()) {
            name = "imported.c";
        }
        try (InputStream is = resolver.openInputStream(uri);
             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            if (is == null) {
                throw new IOException("Tidak dapat membaca file");
            }
            byte[] buf = new byte[8192];
            int read;
            while ((read = is.read(buf)) != -1) {
                baos.write(buf, 0, read);
            }
            String content = new String(baos.toByteArray(), StandardCharsets.UTF_8);
            return new SourceFile(name, content);
        }
    }

    private static String queryDisplayName(ContentResolver resolver, Uri uri) {
        try (Cursor cursor = resolver.query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (idx >= 0) {
                    return cursor.getString(idx);
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }
}
