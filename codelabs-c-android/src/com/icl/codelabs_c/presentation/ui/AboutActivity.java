package com.icl.codelabs_c.presentation.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.icl.codelabs_c.data.ApkUpdateFileProvider;
import com.icl.codelabs_c.data.GitHubAppUpdater;
import com.icl.codelabs_c.data.SharedPrefsRepository;
import com.icl.codelabs_c.domain.model.AppUpdateInfo;
import com.icl.codelabs_c.domain.port.AppUpdater;
import com.icl.codelabs_c.presentation.theme.ThemePalette;

import java.io.File;
import java.util.Locale;

public final class AboutActivity extends Activity {

    public static final String EXTRA_LATEST_VERSION = "extra_latest_version";
    public static final String EXTRA_TAG_NAME = "extra_tag_name";
    public static final String EXTRA_DOWNLOAD_URL = "extra_download_url";
    public static final String EXTRA_CHANGELOG = "extra_changelog";

    private static final int REQ_UNKNOWN_SOURCES = 2001;

    private enum UpdateState {
        CHECKING,
        UP_TO_DATE,
        UPDATE_AVAILABLE,
        DOWNLOADING,
        READY_TO_INSTALL,
        ERROR
    }

    private AppUpdater updater;
    private ThemePalette palette;
    private String installedVersionName = "0.0.1";
    private long installedVersionCode = 1L;

    private AppUpdateInfo latestUpdateInfo;
    private File downloadedApkFile;
    private File pendingInstallAfterPermission;
    private UpdateState currentState = UpdateState.CHECKING;

    private LinearLayout rootLayout;
    private LinearLayout topBar;
    private TextView backBtn;
    private TextView topTitleText;

    private ScrollView bodyScroll;
    private LinearLayout infoCard;
    private TextView appTitleText;
    private TextView installedVersionText;
    private TextView descriptionText;
    private TextView detailsText;
    private View infoCardDivider;

    private LinearLayout updateCard;
    private TextView updateHeaderText;
    private TextView updateBadgeText;
    private TextView updateStatusText;
    private TextView changelogText;
    private ProgressBar downloadProgressBar;
    private TextView updateActionBtn;
    private TextView cancelBtn;
    private TextView checkBtn;

    public static Intent createIntent(Context context, AppUpdateInfo preloadedUpdate) {
        Intent intent = new Intent(context, AboutActivity.class);
        if (preloadedUpdate != null && preloadedUpdate.isUpdateAvailable()) {
            intent.putExtra(EXTRA_LATEST_VERSION, preloadedUpdate.getLatestVersion());
            intent.putExtra(EXTRA_TAG_NAME, preloadedUpdate.getTagName());
            intent.putExtra(EXTRA_DOWNLOAD_URL, preloadedUpdate.getDownloadUrl());
            intent.putExtra(EXTRA_CHANGELOG, preloadedUpdate.getChangelog());
        }
        return intent;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        updater = new GitHubAppUpdater();
        palette = ThemePalette.byName(new SharedPrefsRepository(this).getThemeName());
        readInstalledPackageVersion();

        buildLayout();
        applyTheme(palette);

        AppUpdateInfo preloaded = readPreloadedUpdateFromIntent();
        if (preloaded != null) {
            showUpdateAvailable(preloaded);
        } else {
            startUpdateCheck();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        updater.shutdown();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_UNKNOWN_SOURCES && pendingInstallAfterPermission != null) {
            File apk = pendingInstallAfterPermission;
            pendingInstallAfterPermission = null;
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O
                    || getPackageManager().canRequestPackageInstalls()) {
                tryInstallApk(apk);
            } else {
                Toast.makeText(
                        this,
                        "Izin install belum aktif. Aktifkan izin lalu tekan Install APK Sekarang.",
                        Toast.LENGTH_LONG).show();
            }
        }
    }

    private void readInstalledPackageVersion() {
        try {
            PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
            if (pi.versionName != null && !pi.versionName.isEmpty()) {
                installedVersionName = AppUpdateInfo.normalizeVersion(pi.versionName);
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                installedVersionCode = pi.getLongVersionCode();
            } else {
                installedVersionCode = pi.versionCode;
            }
        } catch (Exception ignored) {
        }
    }

    private AppUpdateInfo readPreloadedUpdateFromIntent() {
        Intent intent = getIntent();
        if (intent == null) return null;
        String latest = intent.getStringExtra(EXTRA_LATEST_VERSION);
        String downloadUrl = intent.getStringExtra(EXTRA_DOWNLOAD_URL);
        if (latest == null || latest.isEmpty() || downloadUrl == null || downloadUrl.isEmpty()) {
            return null;
        }
        if (AppUpdateInfo.compareVersions(latest, installedVersionName) <= 0) {
            return null;
        }
        return new AppUpdateInfo(
                installedVersionName,
                latest,
                intent.getStringExtra(EXTRA_TAG_NAME),
                downloadUrl,
                intent.getStringExtra(EXTRA_CHANGELOG),
                true);
    }

    private void buildLayout() {
        rootLayout = new LinearLayout(this);
        rootLayout.setOrientation(LinearLayout.VERTICAL);

        topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(
                UiFactory.dp(this, 8), UiFactory.dp(this, 6),
                UiFactory.dp(this, 8), UiFactory.dp(this, 6));

        backBtn = UiFactory.createMonoButton(this, "← Kembali", 13f, 10, 7);
        backBtn.setOnClickListener(v -> finish());
        topBar.addView(backBtn, UiFactory.wrapWithRightMargin(this, 10));

        topTitleText = new TextView(this);
        topTitleText.setText("Tentang Codelabs C");
        topTitleText.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        topTitleText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        topTitleText.setSingleLine(true);
        topBar.addView(topTitleText, UiFactory.weightedHorizontal(1.0f));

        rootLayout.addView(topBar, UiFactory.matchWrap());

        bodyScroll = new ScrollView(this);
        bodyScroll.setFillViewport(true);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        int pad = UiFactory.dp(this, 14);
        content.setPadding(pad, pad, pad, pad);

        infoCard = createCardContainer(content);
        appTitleText = new TextView(this);
        appTitleText.setText("Codelabs C");
        appTitleText.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        appTitleText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f);
        infoCard.addView(appTitleText, UiFactory.matchWrap());

        installedVersionText = new TextView(this);
        installedVersionText.setText(
                "Versi terpasang: v" + installedVersionName + " (build " + installedVersionCode + ")");
        installedVersionText.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        installedVersionText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        LinearLayout.LayoutParams verLp = UiFactory.matchWrap();
        verLp.topMargin = UiFactory.dp(this, 4);
        infoCard.addView(installedVersionText, verLp);

        infoCardDivider = new View(this);
        LinearLayout.LayoutParams divLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, UiFactory.dp(this, 1));
        divLp.topMargin = UiFactory.dp(this, 10);
        divLp.bottomMargin = UiFactory.dp(this, 10);
        infoCard.addView(infoCardDivider, divLp);

        descriptionText = new TextView(this);
        descriptionText.setText(
                "IDE C offline untuk Android dengan TinyCC (tcc -run), syntax highlighting, auto-suggestion, dan terminal interaktif.");
        descriptionText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        descriptionText.setLineSpacing(UiFactory.dp(this, 2), 1.0f);
        infoCard.addView(descriptionText, UiFactory.matchWrap());

        detailsText = new TextView(this);
        detailsText.setText(
                "Developer : Igoy Creative Lab\n"
                        + "Lisensi   : MIT License\n"
                        + "Repo      : github.com/ogibinedi/icl-codelabs-c");
        detailsText.setTypeface(Typeface.MONOSPACE);
        detailsText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        detailsText.setLineSpacing(UiFactory.dp(this, 2), 1.0f);
        LinearLayout.LayoutParams detLp = UiFactory.matchWrap();
        detLp.topMargin = UiFactory.dp(this, 10);
        infoCard.addView(detailsText, detLp);

        LinearLayout.LayoutParams infoLp = UiFactory.matchWrap();
        infoLp.bottomMargin = UiFactory.dp(this, 14);
        content.addView(infoCard, infoLp);

        updateCard = createCardContainer(content);
        updateHeaderText = new TextView(this);
        updateHeaderText.setText("PEMBARUAN APLIKASI");
        updateHeaderText.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        updateHeaderText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        updateCard.addView(updateHeaderText, UiFactory.matchWrap());

        updateBadgeText = new TextView(this);
        updateBadgeText.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        updateBadgeText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        updateBadgeText.setPadding(
                UiFactory.dp(this, 10), UiFactory.dp(this, 6),
                UiFactory.dp(this, 10), UiFactory.dp(this, 6));
        updateBadgeText.setVisibility(View.GONE);
        LinearLayout.LayoutParams badgeLp = UiFactory.matchWrap();
        badgeLp.topMargin = UiFactory.dp(this, 8);
        updateCard.addView(updateBadgeText, badgeLp);

        updateStatusText = new TextView(this);
        updateStatusText.setTypeface(Typeface.MONOSPACE);
        updateStatusText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        updateStatusText.setLineSpacing(UiFactory.dp(this, 2), 1.0f);
        LinearLayout.LayoutParams statusLp = UiFactory.matchWrap();
        statusLp.topMargin = UiFactory.dp(this, 8);
        updateCard.addView(updateStatusText, statusLp);

        changelogText = new TextView(this);
        changelogText.setTypeface(Typeface.MONOSPACE);
        changelogText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        changelogText.setLineSpacing(UiFactory.dp(this, 2), 1.0f);
        int clPad = UiFactory.dp(this, 10);
        changelogText.setPadding(clPad, clPad, clPad, clPad);
        changelogText.setVisibility(View.GONE);
        LinearLayout.LayoutParams clLp = UiFactory.matchWrap();
        clLp.topMargin = UiFactory.dp(this, 8);
        updateCard.addView(changelogText, clLp);

        downloadProgressBar = new ProgressBar(
                this, null, android.R.attr.progressBarStyleHorizontal);
        downloadProgressBar.setMax(100);
        downloadProgressBar.setVisibility(View.GONE);
        LinearLayout.LayoutParams progLp = UiFactory.matchWrap();
        progLp.topMargin = UiFactory.dp(this, 10);
        updateCard.addView(downloadProgressBar, progLp);

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        btnRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams rowLp = UiFactory.matchWrap();
        rowLp.topMargin = UiFactory.dp(this, 12);

        updateActionBtn = UiFactory.createMonoButton(this, "⬇ Update & Install Sekarang", 12.5f, 12, 8);
        updateActionBtn.setVisibility(View.GONE);
        updateActionBtn.setOnClickListener(v -> handleUpdateActionClick());
        btnRow.addView(updateActionBtn, UiFactory.wrapWithRightMargin(this, 8));

        cancelBtn = UiFactory.createMonoButton(this, "Batal", 12.5f, 12, 8);
        cancelBtn.setVisibility(View.GONE);
        cancelBtn.setOnClickListener(v -> updater.cancelDownload());
        btnRow.addView(cancelBtn, UiFactory.wrapWithRightMargin(this, 8));

        checkBtn = UiFactory.createMonoButton(this, "Cek Update", 12.5f, 12, 8);
        checkBtn.setOnClickListener(v -> startUpdateCheck());
        btnRow.addView(checkBtn);

        updateCard.addView(btnRow, rowLp);
        content.addView(updateCard, UiFactory.matchWrap());

        bodyScroll.addView(content, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        rootLayout.addView(bodyScroll, UiFactory.weightedVertical(1.0f));

        setContentView(rootLayout);
    }

    private LinearLayout createCardContainer(LinearLayout parent) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        int pad = UiFactory.dp(this, 14);
        card.setPadding(pad, pad, pad, pad);
        return card;
    }

    private void applyTheme(ThemePalette p) {
        Window win = getWindow();
        if (win != null) {
            win.setStatusBarColor(p.statusBarBg);
            win.setNavigationBarColor(p.editorBg);
            win.setBackgroundDrawable(new ColorDrawable(p.editorBg));
        }

        rootLayout.setBackgroundColor(p.editorBg);
        topBar.setBackgroundColor(p.topBarBg);
        backBtn.setBackgroundColor(p.topBarBtnBg);
        backBtn.setTextColor(p.topBarBtnText);
        topTitleText.setTextColor(p.topBarBtnText);

        bodyScroll.setBackgroundColor(p.editorBg);
        infoCard.setBackgroundColor(p.gutterBg);
        appTitleText.setTextColor(p.editorText);
        installedVersionText.setTextColor(p.synType);
        infoCardDivider.setBackgroundColor(p.gutterDivider);
        descriptionText.setTextColor(p.editorText);
        detailsText.setTextColor(p.synComment);

        updateCard.setBackgroundColor(p.gutterBg);
        updateHeaderText.setTextColor(p.synType);
        updateBadgeText.setBackgroundColor(p.runBtnBg);
        updateBadgeText.setTextColor(p.runBtnText);
        updateStatusText.setTextColor(p.editorText);
        changelogText.setBackgroundColor(p.editorBg);
        changelogText.setTextColor(p.editorText);

        updateActionBtn.setBackgroundColor(p.runBtnBg);
        updateActionBtn.setTextColor(p.runBtnText);
        cancelBtn.setBackgroundColor(p.stopBtnBg);
        cancelBtn.setTextColor(p.stopBtnText);
        checkBtn.setBackgroundColor(p.topBarBtnBg);
        checkBtn.setTextColor(p.topBarBtnText);
    }

    private void startUpdateCheck() {
        currentState = UpdateState.CHECKING;
        updateBadgeText.setVisibility(View.GONE);
        changelogText.setVisibility(View.GONE);
        updateActionBtn.setVisibility(View.GONE);
        cancelBtn.setVisibility(View.GONE);
        checkBtn.setEnabled(false);
        checkBtn.setAlpha(0.5f);
        downloadProgressBar.setVisibility(View.VISIBLE);
        downloadProgressBar.setIndeterminate(true);
        updateStatusText.setText("Memeriksa pembaruan dari GitHub...");

        updater.checkForUpdateAsync(installedVersionName, new AppUpdater.CheckCallback() {
            @Override
            public void onSuccess(AppUpdateInfo info) {
                if (isFinishing() || isDestroyed()) return;
                checkBtn.setEnabled(true);
                checkBtn.setAlpha(1.0f);
                downloadProgressBar.setVisibility(View.GONE);
                downloadProgressBar.setIndeterminate(false);

                if (info.isUpdateAvailable()) {
                    showUpdateAvailable(info);
                } else {
                    ApkUpdateFileProvider.clearOldApks(AboutActivity.this, null);
                    currentState = UpdateState.UP_TO_DATE;
                    latestUpdateInfo = info;
                    updateBadgeText.setVisibility(View.GONE);
                    changelogText.setVisibility(View.GONE);
                    updateActionBtn.setVisibility(View.GONE);
                    checkBtn.setText("Cek Ulang");
                    updateStatusText.setText(
                            "Aplikasi sudah menggunakan versi terbaru (v" + installedVersionName + ").");
                }
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) return;
                currentState = UpdateState.ERROR;
                checkBtn.setEnabled(true);
                checkBtn.setAlpha(1.0f);
                downloadProgressBar.setVisibility(View.GONE);
                downloadProgressBar.setIndeterminate(false);
                updateActionBtn.setVisibility(View.GONE);
                checkBtn.setText("Coba Lagi");
                updateStatusText.setText(message);
            }
        });
    }

    private void showUpdateAvailable(AppUpdateInfo info) {
        latestUpdateInfo = info;
        currentState = UpdateState.UPDATE_AVAILABLE;
        downloadProgressBar.setVisibility(View.GONE);
        downloadProgressBar.setIndeterminate(false);
        cancelBtn.setVisibility(View.GONE);
        checkBtn.setVisibility(View.VISIBLE);
        checkBtn.setEnabled(true);
        checkBtn.setAlpha(1.0f);
        checkBtn.setText("Cek Ulang");

        updateBadgeText.setText("● Versi baru tersedia: v" + info.getLatestVersion());
        updateBadgeText.setVisibility(View.VISIBLE);
        updateStatusText.setText(
                "Versi saat ini : v" + installedVersionName
                        + "\nVersi terbaru  : v" + info.getLatestVersion());

        String cl = info.getChangelog();
        if (cl != null && !cl.trim().isEmpty()) {
            changelogText.setText("Catatan rilis v" + info.getLatestVersion() + ":\n" + cl);
            changelogText.setVisibility(View.VISIBLE);
        } else {
            changelogText.setVisibility(View.GONE);
        }

        updateActionBtn.setText("⬇ Update & Install Sekarang");
        updateActionBtn.setVisibility(View.VISIBLE);
    }

    private void handleUpdateActionClick() {
        if (currentState == UpdateState.READY_TO_INSTALL && downloadedApkFile != null) {
            tryInstallApk(downloadedApkFile);
        } else if (latestUpdateInfo != null && latestUpdateInfo.isUpdateAvailable()) {
            startDownload();
        }
    }

    private void startDownload() {
        currentState = UpdateState.DOWNLOADING;
        updateActionBtn.setVisibility(View.GONE);
        checkBtn.setVisibility(View.GONE);
        cancelBtn.setVisibility(View.VISIBLE);
        downloadProgressBar.setVisibility(View.VISIBLE);
        downloadProgressBar.setIndeterminate(true);
        updateStatusText.setText("Menghubungkan ke server unduhan...");

        updater.downloadApkAsync(
                latestUpdateInfo,
                ApkUpdateFileProvider.getUpdatesDir(this),
                new AppUpdater.DownloadCallback() {
                    @Override
                    public void onProgress(long downloadedBytes, long totalBytes) {
                        if (isFinishing() || isDestroyed()) return;
                        if (totalBytes > 0) {
                            int pct = (int) Math.min(100L, (downloadedBytes * 100L) / totalBytes);
                            downloadProgressBar.setIndeterminate(false);
                            downloadProgressBar.setProgress(pct);
                            updateStatusText.setText(String.format(
                                    Locale.US,
                                    "Mengunduh v%s... %d%% (%.2f MB / %.2f MB)",
                                    latestUpdateInfo.getLatestVersion(),
                                    pct,
                                    downloadedBytes / (1024f * 1024f),
                                    totalBytes / (1024f * 1024f)));
                        } else {
                            downloadProgressBar.setIndeterminate(true);
                            updateStatusText.setText(String.format(
                                    Locale.US,
                                    "Mengunduh v%s... %.2f MB",
                                    latestUpdateInfo.getLatestVersion(),
                                    downloadedBytes / (1024f * 1024f)));
                        }
                    }

                    @Override
                    public void onCompleted(File apkFile) {
                        if (isFinishing() || isDestroyed()) return;
                        ApkUpdateFileProvider.clearOldApks(AboutActivity.this, apkFile);
                        downloadedApkFile = apkFile;
                        currentState = UpdateState.READY_TO_INSTALL;

                        cancelBtn.setVisibility(View.GONE);
                        downloadProgressBar.setVisibility(View.GONE);
                        checkBtn.setVisibility(View.VISIBLE);
                        checkBtn.setText("Cek Ulang");

                        updateActionBtn.setText("Install APK Sekarang");
                        updateActionBtn.setVisibility(View.VISIBLE);
                        updateStatusText.setText(
                                "Unduhan selesai (" + apkFile.getName() + "). Membuka installer Android...");

                        tryInstallApk(apkFile);
                    }

                    @Override
                    public void onError(String message) {
                        if (isFinishing() || isDestroyed()) return;
                        cancelBtn.setVisibility(View.GONE);
                        downloadProgressBar.setVisibility(View.GONE);
                        checkBtn.setVisibility(View.VISIBLE);
                        checkBtn.setText("Coba Lagi");
                        if (latestUpdateInfo != null && latestUpdateInfo.isUpdateAvailable()) {
                            currentState = UpdateState.UPDATE_AVAILABLE;
                            updateActionBtn.setText("⬇ Coba Update Lagi");
                            updateActionBtn.setVisibility(View.VISIBLE);
                        } else {
                            currentState = UpdateState.ERROR;
                        }
                        updateStatusText.setText(message);
                    }

                    @Override
                    public void onCancelled() {
                        if (isFinishing() || isDestroyed()) return;
                        if (latestUpdateInfo != null && latestUpdateInfo.isUpdateAvailable()) {
                            showUpdateAvailable(latestUpdateInfo);
                            updateStatusText.setText("Unduhan dibatalkan.");
                        } else {
                            startUpdateCheck();
                        }
                    }
                });
    }

    private void tryInstallApk(File apkFile) {
        if (apkFile == null || !apkFile.isFile()) {
            Toast.makeText(this, "File APK tidak ditemukan. Silakan unduh ulang.", Toast.LENGTH_SHORT)
                    .show();
            return;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                && !getPackageManager().canRequestPackageInstalls()) {
            pendingInstallAfterPermission = apkFile;
            new AlertDialog.Builder(this)
                    .setTitle("Izin Install Aplikasi")
                    .setMessage(
                            "Aktifkan izin 'Izinkan dari sumber ini' untuk Codelabs C agar APK update bisa langsung dipasang.")
                    .setPositiveButton("Buka Pengaturan", (d, w) -> {
                        Intent permIntent = new Intent(
                                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                Uri.parse("package:" + getPackageName()));
                        startActivityForResult(permIntent, REQ_UNKNOWN_SOURCES);
                    })
                    .setNegativeButton("Nanti", null)
                    .show();
            return;
        }

        try {
            Uri uri = ApkUpdateFileProvider.getUriForFile(apkFile);
            Intent installIntent = new Intent(Intent.ACTION_VIEW);
            installIntent.setDataAndType(uri, ApkUpdateFileProvider.APK_MIME_TYPE);
            installIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            installIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(installIntent);
        } catch (Exception e) {
            updateStatusText.setText("Gagal membuka installer: " + e.getMessage());
            Toast.makeText(this, "Gagal membuka installer APK", Toast.LENGTH_SHORT).show();
        }
    }
}
