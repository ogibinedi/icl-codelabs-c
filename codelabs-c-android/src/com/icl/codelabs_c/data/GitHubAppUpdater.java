package com.icl.codelabs_c.data;

import android.os.Handler;
import android.os.Looper;

import com.icl.codelabs_c.domain.model.AppUpdateInfo;
import com.icl.codelabs_c.domain.port.AppUpdater;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class GitHubAppUpdater implements AppUpdater {

    private static final String REPO_OWNER = "ogibinedi";
    private static final String REPO_NAME = "icl-codelabs-c";
    private static final String TAGS_API_URL =
            "https://api.github.com/repos/" + REPO_OWNER + "/" + REPO_NAME + "/tags";
    private static final String RELEASE_BY_TAG_API_URL =
            "https://api.github.com/repos/" + REPO_OWNER + "/" + REPO_NAME + "/releases/tags/";
    private static final String RAW_BASE_URL =
            "https://raw.githubusercontent.com/" + REPO_OWNER + "/" + REPO_NAME + "/";
    private static final String APK_REPO_PATH = "/codelabs-c-android/CodelabsC-arm64.apk";
    private static final String MANIFEST_MAIN_URL =
            RAW_BASE_URL + "main/codelabs-c-android/AndroidManifest.xml";

    private static final Pattern VERSION_NAME_PATTERN =
            Pattern.compile("android:versionName\\s*=\\s*\"([^\"]+)\"");
    private static final int MAX_REDIRECTS = 5;
    private static final long MIN_VALID_APK_BYTES = 100L * 1024L;

    private final ExecutorService executor = Executors.newFixedThreadPool(2);
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private volatile boolean downloadCancelled = false;

    @Override
    public void checkForUpdateAsync(String currentVersion, CheckCallback callback) {
        executor.execute(() -> {
            try {
                AppUpdateInfo info = fetchLatestUpdateInfo(currentVersion);
                mainHandler.post(() -> callback.onSuccess(info));
            } catch (Exception e) {
                String msg = e.getMessage();
                String friendly = (msg != null && !msg.trim().isEmpty())
                        ? "Gagal cek update: " + msg
                        : "Gagal cek update. Periksa koneksi internet.";
                mainHandler.post(() -> callback.onError(friendly));
            }
        });
    }

    @Override
    public void downloadApkAsync(AppUpdateInfo updateInfo, File destDir, DownloadCallback callback) {
        downloadCancelled = false;
        executor.execute(() -> performDownload(updateInfo, destDir, callback));
    }

    @Override
    public void cancelDownload() {
        downloadCancelled = true;
    }

    @Override
    public void shutdown() {
        downloadCancelled = true;
        executor.shutdownNow();
    }

    private AppUpdateInfo fetchLatestUpdateInfo(String currentVersion) throws Exception {
        String bestTag = findLatestTagFromApi();
        String latestVersion;
        String tagName;
        String downloadUrl;

        if (bestTag != null) {
            latestVersion = AppUpdateInfo.normalizeVersion(bestTag);
            tagName = bestTag;
            downloadUrl = RAW_BASE_URL + bestTag + APK_REPO_PATH;
        } else {
            String manifestXml = fetchText(MANIFEST_MAIN_URL, 10_000, 12_000, null);
            Matcher m = VERSION_NAME_PATTERN.matcher(manifestXml);
            if (!m.find()) {
                throw new IOException("Versi terbaru tidak ditemukan di repositori");
            }
            latestVersion = AppUpdateInfo.normalizeVersion(m.group(1));
            tagName = "v" + latestVersion;
            downloadUrl = RAW_BASE_URL + "main" + APK_REPO_PATH;
        }

        boolean updateAvailable = AppUpdateInfo.compareVersions(latestVersion, currentVersion) > 0;
        String changelog = "";
        if (updateAvailable) {
            changelog = fetchChangelogBestEffort(tagName, latestVersion);
        }

        return new AppUpdateInfo(
                currentVersion,
                latestVersion,
                tagName,
                downloadUrl,
                changelog,
                updateAvailable);
    }

    private String findLatestTagFromApi() {
        HttpURLConnection conn = null;
        try {
            conn = openConnectionFollowingRedirects(
                    TAGS_API_URL, 10_000, 12_000, "application/vnd.github+json");
            if (conn.getResponseCode() != HttpURLConnection.HTTP_OK) {
                return null;
            }
            String json = readStreamAsString(conn.getInputStream());
            JSONArray array = new JSONArray(json);
            String bestTag = null;
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.optJSONObject(i);
                if (obj == null) continue;
                String name = obj.optString("name", "").trim();
                String norm = AppUpdateInfo.normalizeVersion(name);
                if (norm.isEmpty() || !Character.isDigit(norm.charAt(0))) continue;
                if (bestTag == null || AppUpdateInfo.compareVersions(name, bestTag) > 0) {
                    bestTag = name;
                }
            }
            return bestTag;
        } catch (Exception ignored) {
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private String fetchChangelogBestEffort(String tagName, String latestVersion) {
        String ref = (tagName != null && !tagName.isEmpty()) ? tagName : "main";
        try {
            String md = fetchText(RAW_BASE_URL + ref + "/CHANGELOG.md", 6_000, 6_000, null);
            String section = AppUpdateInfo.extractChangelogSection(md, latestVersion);
            if (!section.isEmpty()) return section;
        } catch (Exception ignored) {
        }
        try {
            String mdMain = fetchText(RAW_BASE_URL + "main/CHANGELOG.md", 6_000, 6_000, null);
            return AppUpdateInfo.extractChangelogSection(mdMain, latestVersion);
        } catch (Exception ignored) {
            return "";
        }
    }

    private void performDownload(AppUpdateInfo updateInfo, File destDir, DownloadCallback callback) {
        if (!destDir.exists() && !destDir.mkdirs()) {
            mainHandler.post(() -> callback.onError("Gagal membuat direktori cache update"));
            return;
        }

        File tmpFile = new File(destDir, "CodelabsC-update.apk.tmp");
        if (tmpFile.exists()) {
            tmpFile.delete();
        }

        HttpURLConnection conn = null;
        try {
            conn = openApkDownloadConnection(updateInfo);
            long totalBytes = conn.getContentLengthLong();
            if (totalBytes <= 0) {
                String lenHeader = conn.getHeaderField("Content-Length");
                if (lenHeader != null) {
                    try {
                        totalBytes = Long.parseLong(lenHeader.trim());
                    } catch (NumberFormatException ignored) {
                    }
                }
            }

            final long finalTotal = totalBytes;
            mainHandler.post(() -> callback.onProgress(0L, finalTotal));

            try (InputStream in = new BufferedInputStream(conn.getInputStream());
                 FileOutputStream out = new FileOutputStream(tmpFile)) {
                byte[] buffer = new byte[16 * 1024];
                long downloaded = 0L;
                long lastReportedBytes = 0L;
                int lastReportedPct = -1;
                int read;
                while ((read = in.read(buffer)) != -1) {
                    if (downloadCancelled) {
                        tmpFile.delete();
                        mainHandler.post(callback::onCancelled);
                        return;
                    }
                    out.write(buffer, 0, read);
                    downloaded += read;

                    int pct = finalTotal > 0 ? (int) ((downloaded * 100L) / finalTotal) : -1;
                    if (downloaded - lastReportedBytes >= 64 * 1024
                            || (pct >= 0 && pct != lastReportedPct)) {
                        lastReportedBytes = downloaded;
                        lastReportedPct = pct;
                        final long snapDownloaded = downloaded;
                        mainHandler.post(() -> callback.onProgress(snapDownloaded, finalTotal));
                    }
                }
                out.flush();
                final long snapEnd = downloaded;
                mainHandler.post(() -> callback.onProgress(snapEnd, finalTotal));
            }

            if (downloadCancelled) {
                tmpFile.delete();
                mainHandler.post(callback::onCancelled);
                return;
            }

            if (!isValidApkZip(tmpFile)) {
                tmpFile.delete();
                mainHandler.post(() -> callback.onError("File APK tidak valid atau corrupt"));
                return;
            }

            String normVer = AppUpdateInfo.normalizeVersion(updateInfo.getLatestVersion());
            if (normVer.isEmpty()) normVer = "latest";
            File finalApk = new File(destDir, "CodelabsC-" + normVer + ".apk");
            if (finalApk.exists()) {
                finalApk.delete();
            }
            if (!tmpFile.renameTo(finalApk)) {
                tmpFile.delete();
                mainHandler.post(() -> callback.onError("Gagal menyimpan file APK update"));
                return;
            }

            mainHandler.post(() -> callback.onCompleted(finalApk));
        } catch (Exception e) {
            tmpFile.delete();
            if (downloadCancelled) {
                mainHandler.post(callback::onCancelled);
            } else {
                String msg = e.getMessage();
                String friendly = (msg != null && !msg.trim().isEmpty())
                        ? "Gagal mengunduh update: " + msg
                        : "Gagal mengunduh APK update.";
                mainHandler.post(() -> callback.onError(friendly));
            }
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private HttpURLConnection openApkDownloadConnection(AppUpdateInfo updateInfo) throws Exception {
        String primaryUrl = updateInfo.getDownloadUrl();
        HttpURLConnection conn = openConnectionFollowingRedirects(primaryUrl, 12_000, 25_000, null);
        int code = conn.getResponseCode();
        if (code == HttpURLConnection.HTTP_OK) {
            return conn;
        }
        conn.disconnect();

        String tagName = updateInfo.getTagName();
        if (code == HttpURLConnection.HTTP_NOT_FOUND && tagName != null && !tagName.isEmpty()) {
            String assetUrl = findReleaseAssetUrl(tagName);
            if (assetUrl != null) {
                HttpURLConnection fallbackConn =
                        openConnectionFollowingRedirects(assetUrl, 12_000, 25_000, null);
                int fallbackCode = fallbackConn.getResponseCode();
                if (fallbackCode == HttpURLConnection.HTTP_OK) {
                    return fallbackConn;
                }
                fallbackConn.disconnect();
                throw new IOException("HTTP " + fallbackCode);
            }
        }
        throw new IOException("HTTP " + code);
    }

    private String findReleaseAssetUrl(String tagName) {
        HttpURLConnection conn = null;
        try {
            conn = openConnectionFollowingRedirects(
                    RELEASE_BY_TAG_API_URL + tagName,
                    10_000,
                    12_000,
                    "application/vnd.github+json");
            if (conn.getResponseCode() != HttpURLConnection.HTTP_OK) {
                return null;
            }
            JSONObject release = new JSONObject(readStreamAsString(conn.getInputStream()));
            JSONArray assets = release.optJSONArray("assets");
            if (assets == null) return null;
            for (int i = 0; i < assets.length(); i++) {
                JSONObject asset = assets.optJSONObject(i);
                if (asset == null) continue;
                String name = asset.optString("name", "");
                if (name.endsWith(".apk")) {
                    String url = asset.optString("browser_download_url", "");
                    if (!url.isEmpty()) return url;
                }
            }
            return null;
        } catch (Exception ignored) {
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static boolean isValidApkZip(File file) {
        if (!file.isFile() || file.length() < MIN_VALID_APK_BYTES) {
            return false;
        }
        byte[] header = new byte[4];
        try (FileInputStream fis = new FileInputStream(file)) {
            int read = fis.read(header);
            return read == 4
                    && header[0] == 0x50
                    && header[1] == 0x4B
                    && header[2] == 0x03
                    && header[3] == 0x04;
        } catch (IOException e) {
            return false;
        }
    }

    private static String fetchText(
            String urlStr, int connectMs, int readMs, String acceptHeader) throws IOException {
        HttpURLConnection conn = null;
        try {
            conn = openConnectionFollowingRedirects(urlStr, connectMs, readMs, acceptHeader);
            int code = conn.getResponseCode();
            if (code != HttpURLConnection.HTTP_OK) {
                throw new IOException("HTTP " + code);
            }
            return readStreamAsString(conn.getInputStream());
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static HttpURLConnection openConnectionFollowingRedirects(
            String urlStr, int connectMs, int readMs, String acceptHeader) throws IOException {
        String current = urlStr;
        for (int hop = 0; hop <= MAX_REDIRECTS; hop++) {
            URL url = new URL(current);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setInstanceFollowRedirects(false);
            conn.setConnectTimeout(connectMs);
            conn.setReadTimeout(readMs);
            conn.setRequestProperty("User-Agent", "CodelabsC-Android");
            if (acceptHeader != null) {
                conn.setRequestProperty("Accept", acceptHeader);
            }
            int code = conn.getResponseCode();
            if (code == HttpURLConnection.HTTP_MOVED_PERM
                    || code == HttpURLConnection.HTTP_MOVED_TEMP
                    || code == HttpURLConnection.HTTP_SEE_OTHER
                    || code == 307
                    || code == 308) {
                String location = conn.getHeaderField("Location");
                conn.disconnect();
                if (location == null || location.isEmpty()) {
                    throw new IOException("Redirect tanpa Location header");
                }
                current = new URL(url, location).toString();
                continue;
            }
            return conn;
        }
        throw new IOException("Terlalu banyak redirect");
    }

    private static String readStreamAsString(InputStream in) throws IOException {
        try (InputStream stream = in; ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buf = new byte[4096];
            int n;
            while ((n = stream.read(buf)) != -1) {
                out.write(buf, 0, n);
            }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        }
    }
}
