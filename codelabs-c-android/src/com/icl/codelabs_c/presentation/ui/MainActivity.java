package com.icl.codelabs_c.presentation.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.icl.codelabs_c.data.CAutoCompleteEngine;
import com.icl.codelabs_c.data.DocumentIoHelper;
import com.icl.codelabs_c.data.FileWorkspaceRepository;
import com.icl.codelabs_c.data.GitHubAppUpdater;
import com.icl.codelabs_c.data.SharedPrefsRepository;
import com.icl.codelabs_c.data.TccCompilerRunner;
import com.icl.codelabs_c.domain.model.AppUpdateInfo;
import com.icl.codelabs_c.domain.model.CodeTemplate;
import com.icl.codelabs_c.domain.model.CompletionItem;
import com.icl.codelabs_c.domain.model.SourceFile;
import com.icl.codelabs_c.domain.port.AppUpdater;
import com.icl.codelabs_c.domain.port.AutoCompleteEngine;
import com.icl.codelabs_c.presentation.IdeContract;
import com.icl.codelabs_c.presentation.IdePresenter;
import com.icl.codelabs_c.presentation.theme.ThemePalette;

import java.io.File;
import java.util.List;

public final class MainActivity extends Activity implements IdeContract.View {

    private static final int TERM_NORMAL = 0;
    private static final int TERM_EXPANDED = 1;
    private static final int TERM_COLLAPSED = 2;
    private static final int REQ_EXPORT_FILE = 1001;
    private static final int REQ_IMPORT_FILE = 1002;
    private static final float[] FONT_SIZES = {11f, 13f, 14f, 16f, 18f, 20f};
    private static final String[] FONT_LABELS = {
            "11 sp (Kecil)", "13 sp", "14 sp (Normal)",
            "16 sp (Besar)", "18 sp", "20 sp (Extra Besar)"
    };

    private IdeContract.Presenter presenter;
    private AutoCompleteEngine autoCompleteEngine;
    private AppUpdater appUpdater;
    private AppUpdateInfo availableUpdate;
    private ThemePalette activePalette = ThemePalette.CLASSIC_BLUE;

    private LinearLayout rootLayout;
    private LinearLayout topBar;
    private TextView fileBtn;
    private TextView aboutBtn;
    private TextView themeBtn;
    private TextView runBtn;
    private TextView stopBtn;
    private LinearLayout updateBanner;
    private TextView updateBannerText;
    private TextView updateBannerActionBtn;
    private TextView updateBannerDismissBtn;

    private ScrollView editorScroll;
    private CodeEditorView editorView;
    private SuggestionBarView suggestionBar;
    private SymbolBarView symbolBar;
    private TerminalPanelView terminalPanel;

    private int terminalState = TERM_NORMAL;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        autoCompleteEngine = new CAutoCompleteEngine();
        appUpdater = new GitHubAppUpdater();
        presenter = new IdePresenter(
                this,
                new FileWorkspaceRepository(new File(getFilesDir(), "workspace")),
                new SharedPrefsRepository(this),
                new TccCompilerRunner(this)
        );

        buildLayout();
        presenter.start();
        checkForUpdateSilently();
    }

    @Override
    protected void onPause() {
        super.onPause();
        presenter.onPause();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        presenter.stop();
        if (appUpdater != null) {
            appUpdater.shutdown();
        }
    }

    private void buildLayout() {
        rootLayout = new LinearLayout(this);
        rootLayout.setOrientation(LinearLayout.VERTICAL);

        topBar = buildTopBar();
        rootLayout.addView(topBar, UiFactory.matchWrap());

        updateBanner = buildUpdateBanner();
        rootLayout.addView(updateBanner, UiFactory.matchWrap());

        editorScroll = new ScrollView(this);
        editorScroll.setFillViewport(true);
        editorView = new CodeEditorView(this);
        editorView.setHint("// Tulis kode C di sini...");
        editorView.setEditorListener(new CodeEditorView.EditorListener() {
            @Override
            public void onCursorOrTextChanged(String text, int cursorPos) {
                suggestionBar.setSuggestions(autoCompleteEngine.suggest(text, cursorPos));
            }

            @Override
            public boolean shouldInterceptEnter() {
                return suggestionBar.hasSuggestions();
            }

            @Override
            public void onEnterIntercepted() {
                CompletionItem selected = suggestionBar.getSelectedItem();
                if (selected != null) {
                    acceptSuggestion(selected);
                }
            }
        });
        editorScroll.addView(editorView, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        rootLayout.addView(editorScroll, UiFactory.weightedVertical(1.0f));

        suggestionBar = new SuggestionBarView(this, this::acceptSuggestion);
        rootLayout.addView(suggestionBar, UiFactory.matchWrap());

        symbolBar = new SymbolBarView(this, new SymbolBarView.Listener() {
            @Override
            public void onUndoTapped() {
                if (!editorView.undo()) {
                    showToast("Tidak ada yang bisa di-undo");
                }
            }

            @Override
            public void onRedoTapped() {
                if (!editorView.redo()) {
                    showToast("Tidak ada yang bisa di-redo");
                }
            }

            @Override
            public void onArrowTapped(SymbolBarView.Direction direction) {
                handleArrowNavigation(direction);
            }

            @Override
            public void onSelectAllTapped() {
                editorView.selectAllText();
            }

            @Override
            public void onDeleteTapped() {
                editorView.deleteForwardOrSelection();
            }

            @Override
            public void onHomeTapped() {
                editorView.moveCursorToLineStart();
            }

            @Override
            public void onEndTapped() {
                editorView.moveCursorToLineEnd();
            }

            @Override
            public void onSymbolTapped(String symbol) {
                editorView.insertSymbol(symbol);
            }
        });
        rootLayout.addView(symbolBar, UiFactory.matchWrap());

        terminalPanel = new TerminalPanelView(this, new TerminalPanelView.Listener() {
            @Override
            public void onSendInput(String line) {
                presenter.onSendInput(line);
            }

            @Override
            public void onToggleSizeRequested() {
                terminalState = (terminalState + 1) % 3;
                applyTerminalSize();
            }
        });
        rootLayout.addView(terminalPanel, UiFactory.weightedVertical(0.58f));

        setContentView(rootLayout);
        applyTerminalSize();
    }

    private void handleArrowNavigation(SymbolBarView.Direction direction) {
        switch (direction) {
            case LEFT:
                editorView.moveCursorHorizontal(-1);
                break;
            case RIGHT:
                editorView.moveCursorHorizontal(1);
                break;
            case UP:
                if (suggestionBar.hasSuggestions()) {
                    suggestionBar.moveSelection(-1);
                } else {
                    editorView.moveCursorVertical(-1);
                }
                break;
            case DOWN:
                if (suggestionBar.hasSuggestions()) {
                    suggestionBar.moveSelection(1);
                } else {
                    editorView.moveCursorVertical(1);
                }
                break;
        }
    }

    private void acceptSuggestion(CompletionItem item) {
        String source = editorView.getText().toString();
        int cursor = Math.max(0, editorView.getSelectionStart());
        int tokenStart = autoCompleteEngine.findTokenStart(source, cursor);
        editorView.replaceRange(tokenStart, cursor, item.getInsertText(), item.getCursorBackOffset());
        suggestionBar.clear();
    }

    private LinearLayout buildTopBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(
                UiFactory.dp(this, 8), UiFactory.dp(this, 6),
                UiFactory.dp(this, 8), UiFactory.dp(this, 6));

        fileBtn = UiFactory.createMonoButton(this, "main.c ▾", 13f, 10, 7);
        fileBtn.setEllipsize(TextUtils.TruncateAt.END);
        fileBtn.setOnClickListener(v -> showFileMenu());
        LinearLayout.LayoutParams fileLp = UiFactory.weightedHorizontal(1.0f);
        fileLp.rightMargin = UiFactory.dp(this, 6);
        bar.addView(fileBtn, fileLp);

        aboutBtn = UiFactory.createMonoButton(this, "i", 13f, 10, 7);
        aboutBtn.setContentDescription("Tentang & Update");
        aboutBtn.setOnClickListener(v -> openAboutScreen());
        bar.addView(aboutBtn, UiFactory.wrapWithRightMargin(this, 6));

        themeBtn = UiFactory.createMonoButton(this, "Theme", 13f, 10, 7);
        themeBtn.setOnClickListener(v -> presenter.onToggleTheme());
        bar.addView(themeBtn, UiFactory.wrapWithRightMargin(this, 6));

        runBtn = UiFactory.createMonoButton(this, "▶ RUN", 13f, 10, 7);
        runBtn.setOnClickListener(v -> presenter.onRunClicked());
        bar.addView(runBtn);

        stopBtn = UiFactory.createMonoButton(this, "■ STOP", 13f, 10, 7);
        stopBtn.setVisibility(View.GONE);
        stopBtn.setOnClickListener(v -> presenter.onStopClicked());
        bar.addView(stopBtn);

        return bar;
    }

    private LinearLayout buildUpdateBanner() {
        LinearLayout banner = new LinearLayout(this);
        banner.setOrientation(LinearLayout.HORIZONTAL);
        banner.setGravity(Gravity.CENTER_VERTICAL);
        banner.setPadding(
                UiFactory.dp(this, 8), UiFactory.dp(this, 5),
                UiFactory.dp(this, 8), UiFactory.dp(this, 5));
        banner.setVisibility(View.GONE);

        updateBannerText = new TextView(this);
        updateBannerText.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        updateBannerText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        updateBannerText.setSingleLine(true);
        updateBannerText.setEllipsize(TextUtils.TruncateAt.END);
        updateBannerText.setOnClickListener(v -> openAboutScreen());
        LinearLayout.LayoutParams textLp = UiFactory.weightedHorizontal(1.0f);
        textLp.rightMargin = UiFactory.dp(this, 8);
        banner.addView(updateBannerText, textLp);

        updateBannerActionBtn = UiFactory.createMonoButton(this, "Update", 12f, 8, 4);
        updateBannerActionBtn.setOnClickListener(v -> openAboutScreen());
        banner.addView(updateBannerActionBtn, UiFactory.wrapWithRightMargin(this, 6));

        updateBannerDismissBtn = UiFactory.createMonoButton(this, "✕", 12f, 8, 4);
        updateBannerDismissBtn.setContentDescription("Tutup notifikasi update");
        updateBannerDismissBtn.setOnClickListener(v -> updateBanner.setVisibility(View.GONE));
        banner.addView(updateBannerDismissBtn);

        return banner;
    }

    private void applyTerminalSize() {
        LinearLayout.LayoutParams editorLp = (LinearLayout.LayoutParams) editorScroll.getLayoutParams();
        LinearLayout.LayoutParams termLp = (LinearLayout.LayoutParams) terminalPanel.getLayoutParams();

        if (terminalState == TERM_NORMAL) {
            editorLp.weight = 1.0f;
            termLp.height = 0;
            termLp.weight = 0.58f;
            terminalPanel.setBodyVisible(true, "▲");
        } else if (terminalState == TERM_EXPANDED) {
            editorLp.weight = 0.45f;
            termLp.height = 0;
            termLp.weight = 1.25f;
            terminalPanel.setBodyVisible(true, "▼");
        } else {
            editorLp.weight = 1.0f;
            termLp.height = ViewGroup.LayoutParams.WRAP_CONTENT;
            termLp.weight = 0f;
            terminalPanel.setBodyVisible(false, "▲");
        }
        editorScroll.setLayoutParams(editorLp);
        terminalPanel.setLayoutParams(termLp);
    }

    @Override
    public void applyTheme(ThemePalette p) {
        activePalette = p;
        Window win = getWindow();
        if (win != null) {
            win.setStatusBarColor(p.statusBarBg);
            win.setNavigationBarColor(p.termBg);
            win.setBackgroundDrawable(new ColorDrawable(p.termBg));
        }
        rootLayout.setBackgroundColor(p.editorBg);
        topBar.setBackgroundColor(p.topBarBg);
        fileBtn.setBackgroundColor(p.topBarBtnBg);
        fileBtn.setTextColor(p.topBarBtnText);
        boolean hasUpdate = availableUpdate != null && availableUpdate.isUpdateAvailable();
        aboutBtn.setText(hasUpdate ? "i●" : "i");
        aboutBtn.setBackgroundColor(hasUpdate ? p.runBtnBg : p.topBarBtnBg);
        aboutBtn.setTextColor(hasUpdate ? p.runBtnText : p.topBarBtnText);
        themeBtn.setBackgroundColor(p.topBarBtnBg);
        themeBtn.setTextColor(p.topBarBtnText);
        runBtn.setBackgroundColor(p.runBtnBg);
        runBtn.setTextColor(p.runBtnText);
        stopBtn.setBackgroundColor(p.stopBtnBg);
        stopBtn.setTextColor(p.stopBtnText);

        updateBanner.setBackgroundColor(p.symbolBarBg);
        updateBannerText.setTextColor(p.symbolBtnText);
        updateBannerActionBtn.setBackgroundColor(p.runBtnBg);
        updateBannerActionBtn.setTextColor(p.runBtnText);
        updateBannerDismissBtn.setBackgroundColor(p.symbolBtnBg);
        updateBannerDismissBtn.setTextColor(p.symbolBtnText);

        editorScroll.setBackgroundColor(p.editorBg);
        editorView.applyTheme(p);
        suggestionBar.applyTheme(p);
        symbolBar.applyTheme(p);
        terminalPanel.applyTheme(p);
    }

    @Override
    public void applyFontSize(float fontSizeSp) {
        editorView.setEditorFontSize(fontSizeSp);
        terminalPanel.setTerminalFontSize(fontSizeSp);
    }

    @Override
    public void displaySourceFile(SourceFile file) {
        fileBtn.setText(file.getName() + " ▾");
        editorView.loadContentWithFreshHistory(file.getContent());
        suggestionBar.clear();
    }

    @Override
    public String readEditorContent() {
        return editorView.getText().toString();
    }

    @Override
    public void setEditorContent(String content) {
        editorView.setText(content);
        suggestionBar.clear();
    }

    @Override
    public void setRunningState(boolean running) {
        runBtn.setVisibility(running ? View.GONE : View.VISIBLE);
        stopBtn.setVisibility(running ? View.VISIBLE : View.GONE);
    }

    @Override
    public void setTerminalStatus(String status) {
        terminalPanel.setStatus(status);
    }

    @Override
    public void clearTerminal() {
        terminalPanel.clear();
    }

    @Override
    public void ensureTerminalVisible() {
        if (terminalState == TERM_COLLAPSED) {
            terminalState = TERM_NORMAL;
            applyTerminalSize();
        }
    }

    @Override
    public void appendTerminal(String text, IdeContract.OutputType type) {
        terminalPanel.append(text, type);
    }

    @Override
    public void showToast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private void showFileMenu() {
        CodeTemplate[] templates = CodeTemplate.values();
        int fontIdx = 5;
        int templateStart = 6;
        int deleteIdx = templateStart + templates.length;
        int aboutIdx = deleteIdx + 1;

        String[] options = new String[aboutIdx + 1];
        options[0] = "Simpan File";
        options[1] = "Buat File Baru (.c)";
        options[2] = "Buka File...";
        options[3] = "Export File (.c)...";
        options[4] = "Import File (.c)...";
        options[fontIdx] = "Ukuran Font (" + Math.round(presenter.getCurrentFontSizeSp()) + " sp)...";
        for (int i = 0; i < templates.length; i++) {
            options[templateStart + i] = "Template: " + templates[i].getTitle();
        }
        options[deleteIdx] = "Hapus File Ini";
        options[aboutIdx] = (availableUpdate != null && availableUpdate.isUpdateAvailable())
                ? "Tentang & Update (v" + availableUpdate.getLatestVersion() + " tersedia!)"
                : "Tentang & Update";

        new AlertDialog.Builder(this)
                .setTitle("File: " + presenter.getCurrentFileName())
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        presenter.onSaveClicked();
                    } else if (which == 1) {
                        promptNewFile();
                    } else if (which == 2) {
                        promptOpenFile();
                    } else if (which == 3) {
                        launchExportFilePicker();
                    } else if (which == 4) {
                        launchImportFilePicker();
                    } else if (which == fontIdx) {
                        showFontSizeDialog();
                    } else if (which == deleteIdx) {
                        confirmDeleteCurrentFile();
                    } else if (which == aboutIdx) {
                        openAboutScreen();
                    } else {
                        presenter.onApplyTemplate(templates[which - templateStart]);
                    }
                })
                .show();
    }

    private void showFontSizeDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Pilih Ukuran Font")
                .setItems(FONT_LABELS, (dialog, which) -> presenter.onFontSizeSelected(FONT_SIZES[which]))
                .show();
    }

    private void launchExportFilePicker() {
        presenter.onPause();
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_TITLE, presenter.getCurrentFileName());
        startActivityForResult(intent, REQ_EXPORT_FILE);
    }

    private void launchImportFilePicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        startActivityForResult(intent, REQ_IMPORT_FILE);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null) return;
        Uri uri = data.getData();
        if (uri == null) return;

        if (requestCode == REQ_EXPORT_FILE) {
            try {
                DocumentIoHelper.writeText(getContentResolver(), uri, readEditorContent());
                showToast("File berhasil di-export");
            } catch (Exception e) {
                showToast("Gagal export: " + e.getMessage());
            }
        } else if (requestCode == REQ_IMPORT_FILE) {
            try {
                SourceFile imported = DocumentIoHelper.readSourceFile(getContentResolver(), uri);
                presenter.onFileImported(imported);
            } catch (Exception e) {
                showToast("Gagal import: " + e.getMessage());
            }
        }
    }

    private void promptNewFile() {
        EditText input = new EditText(this);
        input.setHint("contoh: latihan.c");
        input.setSingleLine(true);
        new AlertDialog.Builder(this)
                .setTitle("Buat File Baru")
                .setView(input)
                .setPositiveButton("Buat", (d, w) -> presenter.onCreateFile(input.getText().toString()))
                .setNegativeButton("Batal", null)
                .show();
    }

    private void promptOpenFile() {
        List<String> files = presenter.getWorkspaceFileNames();
        if (files.isEmpty()) {
            showToast("Belum ada file di workspace");
            return;
        }
        String[] names = files.toArray(new String[0]);
        new AlertDialog.Builder(this)
                .setTitle("Buka File")
                .setItems(names, (d, which) -> presenter.onOpenFile(names[which]))
                .show();
    }

    private void confirmDeleteCurrentFile() {
        new AlertDialog.Builder(this)
                .setTitle("Hapus " + presenter.getCurrentFileName() + "?")
                .setPositiveButton("Hapus", (d, w) -> presenter.onDeleteCurrentFile())
                .setNegativeButton("Batal", null)
                .show();
    }

    private String getInstalledVersionName() {
        try {
            PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
            if (pi.versionName != null && !pi.versionName.isEmpty()) {
                return AppUpdateInfo.normalizeVersion(pi.versionName);
            }
        } catch (Exception ignored) {
        }
        return "0.0.1";
    }

    private void checkForUpdateSilently() {
        appUpdater.checkForUpdateAsync(getInstalledVersionName(), new AppUpdater.CheckCallback() {
            @Override
            public void onSuccess(AppUpdateInfo info) {
                if (isFinishing() || isDestroyed() || !info.isUpdateAvailable()) return;
                availableUpdate = info;
                updateBannerText.setText("Update v" + info.getLatestVersion() + " tersedia");
                updateBanner.setVisibility(View.VISIBLE);
                applyTheme(activePalette);
            }

            @Override
            public void onError(String message) {
            }
        });
    }

    private void openAboutScreen() {
        startActivity(AboutActivity.createIntent(this, availableUpdate));
    }
}
