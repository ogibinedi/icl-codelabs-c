package com.icl.codelabs_c.domain.port;

import com.icl.codelabs_c.domain.model.AppUpdateInfo;

import java.io.File;

public interface AppUpdater {

    interface CheckCallback {
        void onSuccess(AppUpdateInfo info);
        void onError(String message);
    }

    interface DownloadCallback {
        void onProgress(long downloadedBytes, long totalBytes);
        void onCompleted(File apkFile);
        void onError(String message);
        void onCancelled();
    }

    void checkForUpdateAsync(String currentVersion, CheckCallback callback);

    void downloadApkAsync(AppUpdateInfo updateInfo, File destDir, DownloadCallback callback);

    void cancelDownload();

    void shutdown();
}
