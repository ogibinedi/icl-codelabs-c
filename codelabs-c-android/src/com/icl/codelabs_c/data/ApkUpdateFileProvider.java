package com.icl.codelabs_c.data;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;

public final class ApkUpdateFileProvider extends ContentProvider {

    public static final String AUTHORITY = "com.icl.codelabs_c.apkprovider";
    public static final String APK_MIME_TYPE = "application/vnd.android.package-archive";

    public static File getUpdatesDir(Context context) {
        return new File(context.getCacheDir(), "updates");
    }

    public static Uri getUriForFile(File file) {
        return new Uri.Builder()
                .scheme("content")
                .authority(AUTHORITY)
                .appendPath(file.getName())
                .build();
    }

    public static void clearOldApks(Context context, File keepFile) {
        File dir = getUpdatesDir(context);
        if (!dir.isDirectory()) return;
        File[] children = dir.listFiles();
        if (children == null) return;
        for (File f : children) {
            if (keepFile != null && f.equals(keepFile)) continue;
            String name = f.getName();
            if (name.endsWith(".apk") || name.endsWith(".tmp")) {
                f.delete();
            }
        }
    }

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public String getType(Uri uri) {
        return APK_MIME_TYPE;
    }

    @Override
    public Cursor query(
            Uri uri,
            String[] projection,
            String selection,
            String[] selectionArgs,
            String sortOrder) {
        String[] cols = projection != null
                ? projection
                : new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE};

        MatrixCursor cursor = new MatrixCursor(cols, 1);
        File file = resolveApkFile(uri);
        if (file == null) {
            return cursor;
        }

        Object[] row = new Object[cols.length];
        for (int i = 0; i < cols.length; i++) {
            if (OpenableColumns.DISPLAY_NAME.equals(cols[i])) {
                row[i] = file.getName();
            } else if (OpenableColumns.SIZE.equals(cols[i])) {
                row[i] = file.length();
            }
        }
        cursor.addRow(row);
        return cursor;
    }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        if (mode == null || !"r".equals(mode)) {
            throw new SecurityException("Only read-only mode is supported");
        }
        File file = resolveApkFile(uri);
        if (file == null) {
            throw new FileNotFoundException("APK file not found: " + uri);
        }
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        throw new UnsupportedOperationException("Read-only provider");
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        throw new UnsupportedOperationException("Read-only provider");
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        throw new UnsupportedOperationException("Read-only provider");
    }

    private File resolveApkFile(Uri uri) {
        Context context = getContext();
        if (context == null || uri == null) return null;
        String name = uri.getLastPathSegment();
        if (name == null || name.isEmpty() || !name.endsWith(".apk")) return null;
        if (name.contains("/") || name.contains("\\") || name.contains("..")) return null;

        File updatesDir = getUpdatesDir(context);
        File target = new File(updatesDir, name);
        try {
            String canonicalDir = updatesDir.getCanonicalPath();
            String canonicalTarget = target.getCanonicalPath();
            if (!canonicalTarget.startsWith(canonicalDir + File.separator)) {
                return null;
            }
        } catch (IOException e) {
            return null;
        }
        return target.isFile() ? target : null;
    }
}
