package com.icl.codelabs_c.presentation.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.icl.codelabs_c.R;
import com.icl.codelabs_c.data.CAutoCompleteEngine;
import com.icl.codelabs_c.data.DocumentIoHelper;
import com.icl.codelabs_c.data.FileWorkspaceRepository;
import com.icl.codelabs_c.data.GitHubAppUpdater;
import com.icl.codelabs_c.data.SharedPrefsRepository;
import com.icl.codelabs_c.data.TccCompilerRunner;
import com.icl.codelabs_c.domain.model.AppUpdateInfo;
import com.icl.codelabs_c.domain.model.Challenge;
import com.icl.codelabs_c.domain.model.ChallengeCatalog;
import com.icl.codelabs_c.domain.model.CodeTemplate;
import com.icl.codelabs_c.domain.model.CompilerDiagnostic;
import com.icl.codelabs_c.domain.model.CompletionItem;
import com.icl.codelabs_c.domain.model.SourceFile;
import com.icl.codelabs_c.domain.port.AppUpdater;
import com.icl.codelabs_c.domain.util.CFunctionOutline;
import com.icl.codelabs_c.presentation.IdeContract;
import com.icl.codelabs_c.presentation.IdePresenter;
import com.icl.codelabs_c.presentation.theme.ThemePalette;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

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
    private CAutoCompleteEngine autoCompleteEngine;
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

    private LinearLayout challengeBar;
    private TextView challengeTitleView;
    private TextView challengeInfoBtn;
    private TextView challengeCheckBtn;
    private TextView challengeExitBtn;
    private AlertDialog challengeProgressDialog;

    private LinearLayout debugBar;
    private TextView debugTitleView;
    private TextView debugContinueBtn;
    private TextView debugStopBtn;

    private FileTabBarView fileTabBar;
    private FindReplaceBarView findReplaceBar;
    private FrameLayout editorContainer;
    private ScrollView editorScroll;
    private CodeEditorView editorView;
    private SuggestionPopupView suggestionPopup;
    private SymbolBarView symbolBar;
    private TerminalPanelView terminalPanel;

    private int terminalState = TERM_NORMAL;

    private final List<int[]> activeSearchMatches = new ArrayList<>();
    private int currentSearchIndex = -1;
    private int lastSuggestedCursor = -1;
    private int lastSuggestedTokenStart = -1;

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

    @Override
    public void onBackPressed() {
        if (suggestionPopup != null && suggestionPopup.hasItems()) {
            dismissSuggestions();
            return;
        }
        if (findReplaceBar != null && findReplaceBar.isOpen()) {
            closeFindReplaceBar();
            return;
        }
        super.onBackPressed();
    }

    private void buildLayout() {
        rootLayout = new LinearLayout(this);
        rootLayout.setOrientation(LinearLayout.VERTICAL);

        topBar = buildTopBar();
        rootLayout.addView(topBar, UiFactory.matchWrap());

        updateBanner = buildUpdateBanner();
        rootLayout.addView(updateBanner, UiFactory.matchWrap());

        challengeBar = buildChallengeBar();
        rootLayout.addView(challengeBar, UiFactory.matchWrap());

        fileTabBar = new FileTabBarView(this, new FileTabBarView.Listener() {
            @Override
            public void onTabSelected(String fileName) {
                presenter.onOpenFile(fileName);
            }

            @Override
            public void onTabClosed(String fileName) {
                presenter.onCloseTab(fileName);
            }

            @Override
            public void onTabLongPressed(String fileName) {
                showTabActionsDialog(fileName);
            }

            @Override
            public void onNewTabClicked() {
                promptNewFile();
            }
        });
        rootLayout.addView(fileTabBar, UiFactory.matchWrap());

        findReplaceBar = new FindReplaceBarView(this, new FindReplaceBarView.Listener() {
            @Override
            public void onQueryChanged(String query, boolean caseSensitive) {
                performSearch(query, caseSensitive, true);
            }

            @Override
            public void onFindNext() {
                navigateSearch(1);
            }

            @Override
            public void onFindPrev() {
                navigateSearch(-1);
            }

            @Override
            public void onReplaceCurrent(String replacement) {
                replaceCurrentMatch(replacement);
            }

            @Override
            public void onReplaceAll(String query, String replacement, boolean caseSensitive) {
                replaceAllMatches(query, replacement, caseSensitive);
            }

            @Override
            public void onCloseRequested() {
                closeFindReplaceBar();
            }
        });
        rootLayout.addView(findReplaceBar, UiFactory.matchWrap());

        editorContainer = new FrameLayout(this);
        editorScroll = new ScrollView(this);
        editorScroll.setFillViewport(true);
        editorScroll.setOnScrollChangeListener((v, sx, sy, osx, osy) -> repositionSuggestionPopupIfOpen());
        editorView = new CodeEditorView(this);
        editorView.setHint("// Tulis kode C di sini...");
        editorView.setEditorListener(new CodeEditorView.EditorListener() {
            @Override
            public void onTypingTextChanged(String text, int cursorPos) {
                updateInlineSuggestions(text, cursorPos);
            }

            @Override
            public void onCursorMoved(int selStart, int selEnd) {
                if (suggestionPopup.hasItems() && (selStart != selEnd || selStart != lastSuggestedCursor)) {
                    dismissSuggestions();
                }
            }

            @Override
            public void onEditorScrollChanged() {
                repositionSuggestionPopupIfOpen();
            }

            @Override
            public void onEditorTouched() {
                if (suggestionPopup.hasItems()) {
                    dismissSuggestions();
                }
            }

            @Override
            public void onTextModified(String currentText) {
                presenter.onEditorTextChanged(currentText);
                if (findReplaceBar.isOpen()) {
                    performSearch(findReplaceBar.getQuery(), findReplaceBar.isCaseSensitive(), false);
                }
            }

            @Override
            public void onGutterTapped() {
                showGoToLineDialog();
            }

            @Override
            public void onGutterLongPressed(int line) {
                presenter.onToggleBreakpoint(line);
            }

            @Override
            public boolean shouldInterceptEnter() {
                return suggestionPopup.hasSuggestions();
            }

            @Override
            public void onEnterIntercepted() {
                CompletionItem selected = suggestionPopup.getSelectedItem();
                if (selected != null) {
                    acceptSuggestion(selected);
                }
            }
        });
        editorScroll.addView(editorView, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        editorContainer.addView(editorScroll, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        suggestionPopup = new SuggestionPopupView(this, this::acceptSuggestion);
        editorContainer.addView(suggestionPopup, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.START));
        editorContainer.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (r - l != or - ol || b - t != ob - ot) {
                repositionSuggestionPopupIfOpen();
            }
        });

        rootLayout.addView(editorContainer, UiFactory.weightedVertical(1.0f));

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
            public void onToggleCommentTapped() {
                editorView.toggleCommentOnSelection();
            }

            @Override
            public void onFormatCodeTapped() {
                if (editorView.formatCode()) {
                    showToast("Kode dirapikan");
                } else {
                    showToast("Kode sudah rapi");
                }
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

        debugBar = buildDebugBar();
        rootLayout.addView(debugBar, UiFactory.matchWrap());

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

            @Override
            public void onDiagnosticClicked(CompilerDiagnostic diagnostic) {
                presenter.onDiagnosticSelected(diagnostic);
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
                if (suggestionPopup.hasSuggestions()) {
                    suggestionPopup.moveSelection(-1);
                } else {
                    editorView.moveCursorVertical(-1);
                }
                break;
            case DOWN:
                if (suggestionPopup.hasSuggestions()) {
                    suggestionPopup.moveSelection(1);
                } else {
                    editorView.moveCursorVertical(1);
                }
                break;
        }
    }

    private void updateInlineSuggestions(String text, int cursorPos) {
        List<CompletionItem> suggestions = autoCompleteEngine.suggest(text, cursorPos);
        if (suggestions.isEmpty()) {
            dismissSuggestions();
            return;
        }
        int tokenStart = autoCompleteEngine.findTokenStart(text, cursorPos);
        String prefix = (tokenStart >= 0 && tokenStart <= cursorPos && cursorPos <= text.length())
                ? text.substring(tokenStart, cursorPos)
                : "";
        lastSuggestedCursor = cursorPos;
        lastSuggestedTokenStart = tokenStart;
        suggestionPopup.setSuggestions(suggestions, prefix);
        repositionSuggestionPopupIfOpen();
        editorView.post(this::repositionSuggestionPopupIfOpen);
    }

    private void dismissSuggestions() {
        lastSuggestedCursor = -1;
        lastSuggestedTokenStart = -1;
        if (suggestionPopup != null) {
            suggestionPopup.clear();
        }
    }

    private void repositionSuggestionPopupIfOpen() {
        if (suggestionPopup == null || !suggestionPopup.hasItems()) return;
        int viewportW = editorContainer.getWidth();
        int viewportH = editorContainer.getHeight();
        if (viewportW <= 0 || viewportH <= 0) return;

        int[] bounds = new int[3];
        if (!editorView.getOffsetBoundsInEditor(lastSuggestedTokenStart, bounds)) {
            return;
        }

        int anchorX = bounds[0] + editorView.getLeft() - editorScroll.getScrollX();
        int lineTopY = bounds[1] + editorView.getTop() - editorScroll.getScrollY();
        int lineBottomY = bounds[2] + editorView.getTop() - editorScroll.getScrollY();

        int margin = UiFactory.dp(this, 6);
        int preferredW = UiFactory.dp(this, 248);
        int popupW = Math.min(preferredW, Math.max(1, viewportW - margin * 2));
        int contentH = suggestionPopup.measureDesiredHeight(popupW);

        int[] placement = SuggestionPopupView.computePlacement(
                anchorX, lineTopY, lineBottomY,
                viewportW, viewportH,
                editorView.getGutterWidthPx() + UiFactory.dp(this, 4),
                preferredW, contentH,
                UiFactory.dp(this, 176), UiFactory.dp(this, 72),
                margin, UiFactory.dp(this, 2));
        if (placement == null) {
            dismissSuggestions();
            return;
        }

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                placement[2], placement[3], Gravity.TOP | Gravity.START);
        lp.leftMargin = placement[0];
        lp.topMargin = placement[1];
        suggestionPopup.setLayoutParams(lp);
    }

    private void acceptSuggestion(CompletionItem item) {
        String source = editorView.getText().toString();
        int cursor = Math.max(0, editorView.getSelectionStart());
        int tokenStart = autoCompleteEngine.findTokenStart(source, cursor);
        editorView.replaceRange(tokenStart, cursor, item.getInsertText(), item.getCursorBackOffset());
        dismissSuggestions();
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
        themeBtn.setContentDescription("Ganti tema (tekan lama untuk pilih tema)");
        themeBtn.setOnClickListener(v -> presenter.onToggleTheme());
        themeBtn.setOnLongClickListener(v -> {
            showThemePicker();
            return true;
        });
        bar.addView(themeBtn, UiFactory.wrapWithRightMargin(this, 6));

        runBtn = UiFactory.createMonoButton(this, "▶ RUN", 13f, 10, 7);
        runBtn.setOnClickListener(v -> presenter.onRunClicked());
        runBtn.setOnLongClickListener(v -> {
            showRunArgsDialog();
            return true;
        });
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

    private LinearLayout buildChallengeBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(
                UiFactory.dp(this, 8), UiFactory.dp(this, 5),
                UiFactory.dp(this, 8), UiFactory.dp(this, 5));
        bar.setVisibility(View.GONE);

        challengeTitleView = new TextView(this);
        challengeTitleView.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        challengeTitleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        challengeTitleView.setSingleLine(true);
        challengeTitleView.setEllipsize(TextUtils.TruncateAt.END);
        bar.addView(challengeTitleView, UiFactory.weightedHorizontal(1.0f));

        challengeInfoBtn = UiFactory.createMonoButton(this, "Soal", 12f, 8, 4);
        challengeInfoBtn.setOnClickListener(v -> showActiveChallengeDetail());
        bar.addView(challengeInfoBtn, UiFactory.wrapWithRightMargin(this, 6));

        challengeCheckBtn = UiFactory.createMonoButton(this, "Cek", 12f, 8, 4);
        challengeCheckBtn.setOnClickListener(v -> presenter.onCheckChallenge());
        bar.addView(challengeCheckBtn, UiFactory.wrapWithRightMargin(this, 6));

        challengeExitBtn = UiFactory.createMonoButton(this, "✕", 12f, 8, 4);
        challengeExitBtn.setContentDescription("Tutup mode latihan");
        challengeExitBtn.setOnClickListener(v -> presenter.onExitChallenge());
        bar.addView(challengeExitBtn);

        return bar;
    }

    private LinearLayout buildDebugBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(
                UiFactory.dp(this, 8), UiFactory.dp(this, 5),
                UiFactory.dp(this, 8), UiFactory.dp(this, 5));
        bar.setVisibility(View.GONE);

        debugTitleView = new TextView(this);
        debugTitleView.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        debugTitleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        debugTitleView.setText("● DEBUG — berhenti di breakpoint");
        debugTitleView.setSingleLine(true);
        debugTitleView.setEllipsize(TextUtils.TruncateAt.END);
        bar.addView(debugTitleView, UiFactory.weightedHorizontal(1.0f));

        debugContinueBtn = UiFactory.createMonoButton(this, "Lanjut ▶", 12f, 8, 4);
        debugContinueBtn.setContentDescription("Lanjutkan program dari breakpoint");
        debugContinueBtn.setOnClickListener(v -> presenter.onDebugContinue());
        bar.addView(debugContinueBtn, UiFactory.wrapWithRightMargin(this, 6));

        debugStopBtn = UiFactory.createMonoButton(this, "Stop", 12f, 8, 4);
        debugStopBtn.setContentDescription("Hentikan sesi debug");
        debugStopBtn.setOnClickListener(v -> presenter.onDebugStop());
        bar.addView(debugStopBtn);

        return bar;
    }

    private void applyTerminalSize() {
        LinearLayout.LayoutParams editorLp = (LinearLayout.LayoutParams) editorContainer.getLayoutParams();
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
        editorContainer.setLayoutParams(editorLp);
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

        challengeBar.setBackgroundColor(p.symbolBarBg);
        challengeTitleView.setTextColor(p.symbolBtnText);
        challengeInfoBtn.setBackgroundColor(p.symbolBtnBg);
        challengeInfoBtn.setTextColor(p.symbolBtnText);
        challengeCheckBtn.setBackgroundColor(p.runBtnBg);
        challengeCheckBtn.setTextColor(p.runBtnText);
        challengeExitBtn.setBackgroundColor(p.symbolBtnBg);
        challengeExitBtn.setTextColor(p.symbolBtnText);

        debugBar.setBackgroundColor(p.termHeaderBg);
        debugTitleView.setTextColor(p.termStderr);
        debugContinueBtn.setBackgroundColor(p.runBtnBg);
        debugContinueBtn.setTextColor(p.runBtnText);
        debugStopBtn.setBackgroundColor(p.stopBtnBg);
        debugStopBtn.setTextColor(p.stopBtnText);

        fileTabBar.applyTheme(p);
        findReplaceBar.applyTheme(p);
        editorContainer.setBackgroundColor(p.editorBg);
        editorScroll.setBackgroundColor(p.editorBg);
        editorView.applyTheme(p);
        suggestionPopup.applyTheme(p);
        symbolBar.applyTheme(p);
        terminalPanel.applyTheme(p);
    }

    @Override
    public void applyFontSize(float fontSizeSp) {
        editorView.setEditorFontSize(fontSizeSp);
        terminalPanel.setTerminalFontSize(fontSizeSp);
    }

    @Override
    public void applyWordWrap(boolean enabled) {
        editorView.setWordWrap(enabled);
    }

    @Override
    public void displaySourceFile(SourceFile file) {
        updateFileHeader(file.getName(), false);
        editorView.loadContentWithFreshHistory(file.getContent());
        dismissSuggestions();
        if (findReplaceBar.isOpen()) {
            performSearch(findReplaceBar.getQuery(), findReplaceBar.isCaseSensitive(), false);
        }
    }

    @Override
    public void updateFileHeader(String fileName, boolean isDirty) {
        fileBtn.setText(fileName + (isDirty ? " *" : "") + " ▾");
        fileTabBar.setDirty(isDirty);
    }

    @Override
    public void updateWorkspaceTabs(List<String> fileNames, String activeFileName, boolean isDirty) {
        fileTabBar.setFiles(fileNames, activeFileName, isDirty);
        autoCompleteEngine.setWorkspaceHeaders(presenter.getWorkspaceFileNames());
    }

    @Override
    public String readEditorContent() {
        return editorView.getText().toString();
    }

    @Override
    public void setEditorContent(String content) {
        editorView.replaceTextPreservingUndo(content, 0, 0);
        dismissSuggestions();
    }

    @Override
    public void setRunningState(boolean running) {
        runBtn.setVisibility(running ? View.GONE : View.VISIBLE);
        stopBtn.setVisibility(running ? View.VISIBLE : View.GONE);
    }

    @Override
    public void setTerminalInputEnabled(boolean enabled) {
        terminalPanel.setInputEnabled(enabled);
    }

    @Override
    public void setTerminalStatus(String status) {
        terminalPanel.setStatus(status);
    }

    @Override
    public void clearTerminal() {
        terminalPanel.clear();
        editorView.clearDiagnostics();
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
    public void updateDiagnostics(List<CompilerDiagnostic> diagnostics) {
        terminalPanel.setDiagnostics(diagnostics);
        String activeName = presenter.getCurrentFileName();
        List<CompilerDiagnostic> activeFileDiags = new ArrayList<>();
        if (diagnostics != null) {
            for (CompilerDiagnostic d : diagnostics) {
                if (d.getFileName().isEmpty() || d.getFileName().equals(activeName)) {
                    activeFileDiags.add(d);
                }
            }
        }
        editorView.setDiagnostics(activeFileDiags);
    }

    @Override
    public void jumpEditorToLine(int line) {
        editorView.jumpToLine(line);
    }

    @Override
    public void showDebugLine(int line) {
        editorView.showDebugLine(line);
        debugTitleView.setText("● DEBUG — berhenti di baris " + line);
    }

    @Override
    public void clearDebugLine() {
        editorView.clearDebugLine();
    }

    @Override
    public void setBreakpoints(Set<Integer> lines) {
        editorView.setBreakpoints(lines);
    }

    @Override
    public void showDebugBar() {
        debugTitleView.setText("● DEBUG — menunggu breakpoint...");
        debugBar.setVisibility(View.VISIBLE);
    }

    @Override
    public void hideDebugBar() {
        debugBar.setVisibility(View.GONE);
    }

    @Override
    public void showToast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    @Override
    public void showChallengeBar(String title, boolean completed) {
        challengeTitleView.setText("Latihan: " + title + (completed ? "  ✓" : ""));
        challengeBar.setVisibility(View.VISIBLE);
    }

    @Override
    public void hideChallengeBar() {
        challengeBar.setVisibility(View.GONE);
    }

    @Override
    public void showChallengeProgress() {
        if (challengeProgressDialog != null) return;
        challengeProgressDialog = new AlertDialog.Builder(this)
                .setTitle("Mengecek Jawaban")
                .setMessage("Program sedang dijalankan dengan input dari soal...")
                .setNegativeButton("Batalkan", (dialog, which) -> presenter.onCancelChallengeCheck())
                .setCancelable(false)
                .show();
    }

    @Override
    public void hideChallengeProgress() {
        if (challengeProgressDialog != null) {
            challengeProgressDialog.dismiss();
            challengeProgressDialog = null;
        }
    }

    @Override
    public void showChallengeResult(boolean passed, String expected, String actual, String errors) {
        hideChallengeProgress();

        StringBuilder message = new StringBuilder();
        if (passed) {
            message.append("Jawaban benar! Output program sudah sesuai dengan soal.");
        } else {
            message.append("Output belum sesuai.\n\n");
            message.append("Diharapkan:\n");
            message.append(expected.isEmpty() ? "(kosong)" : expected);
            message.append("\n\nOutput program:\n");
            message.append(actual.isEmpty() ? "(kosong)" : actual);
            if (errors != null && !errors.isEmpty()) {
                message.append("\n\nError:\n").append(errors);
            }
        }

        TextView detailView = new TextView(this);
        detailView.setTypeface(Typeface.MONOSPACE);
        detailView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        detailView.setTextIsSelectable(true);
        int pad = UiFactory.dp(this, 16);
        detailView.setPadding(pad, pad, pad, pad);
        detailView.setText(message.toString());

        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setTitle(passed ? "Latihan Selesai" : "Coba Lagi")
                .setView(detailView)
                .setPositiveButton("Tutup", null);
        if (passed) {
            builder.setNeutralButton("Latihan Lain", (dialog, which) -> showChallengesDialog());
        } else {
            builder.setNeutralButton("Lihat Soal", (dialog, which) -> showActiveChallengeDetail());
        }
        builder.show();
    }

    private String buildChallengeDetailText(Challenge challenge) {
        StringBuilder text = new StringBuilder();
        text.append(challenge.getDescription());
        text.append("\n\nInput yang diberikan:\n");
        text.append(challenge.getStdin().isEmpty() ? "(tidak ada)" : challenge.getStdin());
        text.append("\nOutput yang diharapkan:\n");
        text.append(challenge.getExpectedOutput());
        text.append("\nPetunjuk:\n");
        text.append(challenge.getHint());
        if (presenter.isChallengeCompleted(challenge.getId())) {
            text.append("\n\nStatus: ✓ sudah selesai");
        }
        return text.toString();
    }

    private void showChallengesDialog() {
        List<Challenge> challenges = ChallengeCatalog.all();
        String[] labels = new String[challenges.size()];
        for (int i = 0; i < challenges.size(); i++) {
            Challenge challenge = challenges.get(i);
            labels[i] = (presenter.isChallengeCompleted(challenge.getId()) ? "✓ " : "○ ")
                    + challenge.getTitle();
        }
        new AlertDialog.Builder(this)
                .setTitle("Latihan Soal Codelabs")
                .setItems(labels, (dialog, which) -> showChallengeDetail(challenges.get(which)))
                .setNegativeButton("Tutup", null)
                .show();
    }

    private void showChallengeDetail(Challenge challenge) {
        new AlertDialog.Builder(this)
                .setTitle(challenge.getTitle())
                .setMessage(buildChallengeDetailText(challenge))
                .setPositiveButton("Kerjakan", (dialog, which) -> presenter.onStartChallenge(challenge))
                .setNegativeButton("Tutup", null)
                .show();
    }

    private void showActiveChallengeDetail() {
        Challenge challenge = presenter.getActiveChallenge();
        if (challenge == null) {
            showToast("Tidak ada latihan aktif");
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle(challenge.getTitle())
                .setMessage(buildChallengeDetailText(challenge))
                .setPositiveButton("Cek Jawaban", (dialog, which) -> presenter.onCheckChallenge())
                .setNegativeButton("Tutup", null)
                .show();
    }

    private void showThemePicker() {
        ThemePalette[] themes = ThemePalette.values();
        String[] names = new String[themes.length];
        int checked = 0;
        for (int i = 0; i < themes.length; i++) {
            names[i] = themes[i].name;
            if (themes[i].name.equals(activePalette.name)) {
                checked = i;
            }
        }
        new AlertDialog.Builder(this)
                .setTitle("Pilih Tema")
                .setSingleChoiceItems(names, checked, (dialog, which) -> {
                    presenter.onThemeSelected(themes[which].name);
                    dialog.dismiss();
                })
                .setNegativeButton("Tutup", null)
                .show();
    }

    private void showFileMenu() {
        String currentArgs = presenter.getRunArgs().trim();
        String argsLabel = currentArgs.isEmpty()
                ? "Argumen Program (argv)..."
                : "Argumen Program: " + currentArgs;
        boolean hasUpdate = availableUpdate != null && availableUpdate.isUpdateAvailable();
        String aboutLabel = hasUpdate
                ? "Tentang & Update (v" + availableUpdate.getLatestVersion() + " tersedia!)"
                : "Tentang & Update";

        int accentTint = activePalette.synType;
        int dangerTint = activePalette.termStderr;
        int infoTint = hasUpdate ? activePalette.termInputEcho : accentTint;

        IconMenuAdapter.MenuItem[] items = new IconMenuAdapter.MenuItem[]{
                new IconMenuAdapter.MenuItem(R.drawable.ic_menu_save, "Simpan File", accentTint),
                new IconMenuAdapter.MenuItem(R.drawable.ic_menu_file_add, "Buat File Baru (.c / .h)", accentTint),
                new IconMenuAdapter.MenuItem(R.drawable.ic_menu_rename, "Ganti Nama File...", accentTint),
                new IconMenuAdapter.MenuItem(R.drawable.ic_menu_folder_open, "Buka File...", accentTint),
                new IconMenuAdapter.MenuItem(R.drawable.ic_menu_delete, "Hapus File Ini", dangerTint, dangerTint),
                new IconMenuAdapter.MenuItem(R.drawable.ic_menu_export, "Export File (.c/.h)...", accentTint),
                new IconMenuAdapter.MenuItem(R.drawable.ic_menu_import, "Import File (.c/.h)...", accentTint),
                new IconMenuAdapter.MenuItem(R.drawable.ic_menu_search, "Cari & Ganti...", accentTint),
                new IconMenuAdapter.MenuItem(R.drawable.ic_menu_goto_line, "Lompat ke Baris...", accentTint),
                new IconMenuAdapter.MenuItem(R.drawable.ic_menu_outline, "Outline Fungsi...", accentTint),
                new IconMenuAdapter.MenuItem(R.drawable.ic_menu_debug, "Debug: Jalankan (Breakpoint)...", accentTint),
                new IconMenuAdapter.MenuItem(R.drawable.ic_menu_debug, "Debug: Hapus Semua Breakpoint", dangerTint),
                new IconMenuAdapter.MenuItem(R.drawable.ic_menu_format, "Rapikan Kode (Format)", accentTint),
                new IconMenuAdapter.MenuItem(R.drawable.ic_menu_template, "Template Kode C...", accentTint),
                new IconMenuAdapter.MenuItem(R.drawable.ic_menu_book, "Referensi Cepat C (Cheatsheet)", accentTint),
                new IconMenuAdapter.MenuItem(R.drawable.ic_menu_challenge, "Latihan Soal (Codelabs)...", infoTint),
                new IconMenuAdapter.MenuItem(R.drawable.ic_menu_terminal, argsLabel, accentTint),
                new IconMenuAdapter.MenuItem(R.drawable.ic_menu_settings, "Pengaturan Editor...", accentTint),
                new IconMenuAdapter.MenuItem(R.drawable.ic_menu_info, aboutLabel, infoTint)
        };

        new AlertDialog.Builder(this)
                .setTitle("File: " + presenter.getCurrentFileName())
                .setAdapter(new IconMenuAdapter(this, items), (dialog, which) -> {
                    switch (which) {
                        case 0:
                            presenter.onSaveClicked();
                            break;
                        case 1:
                            promptNewFile();
                            break;
                        case 2:
                            promptRenameFile(presenter.getCurrentFileName());
                            break;
                        case 3:
                            promptOpenFile();
                            break;
                        case 4:
                            confirmDeleteFile(presenter.getCurrentFileName());
                            break;
                        case 5:
                            launchExportFilePicker();
                            break;
                        case 6:
                            launchImportFilePicker();
                            break;
                        case 7:
                            openFindReplaceBar();
                            break;
                        case 8:
                            showGoToLineDialog();
                            break;
                        case 9:
                            showOutlineDialog();
                            break;
                        case 10:
                            presenter.onDebugRun();
                            break;
                        case 11:
                            presenter.onClearBreakpoints();
                            break;
                        case 12:
                            if (editorView.formatCode()) {
                                showToast("Kode dirapikan");
                            } else {
                                showToast("Kode sudah rapi");
                            }
                            break;
                        case 13:
                            showTemplatesDialog();
                            break;
                        case 14:
                            CCheatsheetDialog.show(this, activePalette, snippet -> {
                                editorView.insertSymbol(snippet);
                                showToast("Contoh disisipkan");
                            });
                            break;
                        case 15:
                            showChallengesDialog();
                            break;
                        case 16:
                            showRunArgsDialog();
                            break;
                        case 17:
                            showEditorSettingsDialog();
                            break;
                        case 18:
                            openAboutScreen();
                            break;
                    }
                })
                .show();
    }

    private void showTabActionsDialog(String fileName) {
        int accentTint = activePalette.synType;
        int dangerTint = activePalette.termStderr;
        IconMenuAdapter.MenuItem[] items = new IconMenuAdapter.MenuItem[]{
                new IconMenuAdapter.MenuItem(R.drawable.ic_menu_close, "Tutup Tab", accentTint),
                new IconMenuAdapter.MenuItem(R.drawable.ic_menu_rename, "Ganti Nama", accentTint),
                new IconMenuAdapter.MenuItem(R.drawable.ic_menu_delete, "Hapus File", dangerTint, dangerTint)
        };
        new AlertDialog.Builder(this)
                .setTitle(fileName)
                .setAdapter(new IconMenuAdapter(this, items), (d, which) -> {
                    if (which == 0) {
                        presenter.onCloseTab(fileName);
                    } else if (which == 1) {
                        promptRenameFile(fileName);
                    } else if (which == 2) {
                        confirmDeleteFile(fileName);
                    }
                })
                .show();
    }

    private void showTemplatesDialog() {
        CodeTemplate[] templates = CodeTemplate.values();
        String[] titles = new String[templates.length];
        for (int i = 0; i < templates.length; i++) {
            titles[i] = templates[i].getTitle();
        }
        new AlertDialog.Builder(this)
                .setTitle("Pilih Template Kode C")
                .setItems(titles, (d, which) -> presenter.onApplyTemplate(templates[which]))
                .show();
    }

    private void showEditorSettingsDialog() {
        int accentTint = activePalette.synType;
        IconMenuAdapter.MenuItem[] items = new IconMenuAdapter.MenuItem[]{
                new IconMenuAdapter.MenuItem(
                        R.drawable.ic_menu_font,
                        "Ukuran Font (" + Math.round(presenter.getCurrentFontSizeSp()) + " sp)...",
                        accentTint),
                new IconMenuAdapter.MenuItem(
                        R.drawable.ic_menu_wrap,
                        "Word Wrap: " + (presenter.isWordWrapEnabled() ? "ON" : "OFF"),
                        accentTint),
                new IconMenuAdapter.MenuItem(
                        R.drawable.ic_menu_warning,
                        "Compiler Warnings (-W): " + (presenter.isWarningsEnabled() ? "ON" : "OFF"),
                        activePalette.warningAccent)
        };
        new AlertDialog.Builder(this)
                .setTitle("Pengaturan Editor & Compiler")
                .setAdapter(new IconMenuAdapter(this, items), (d, which) -> {
                    if (which == 0) {
                        showFontSizeDialog();
                    } else if (which == 1) {
                        presenter.onToggleWordWrap();
                    } else if (which == 2) {
                        presenter.onToggleWarnings();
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

    private void showRunArgsDialog() {
        EditText input = new EditText(this);
        input.setHint("contoh: halo \"dunia 2\" 42");
        input.setSingleLine(true);
        input.setTypeface(Typeface.MONOSPACE);
        String existing = presenter.getRunArgs();
        input.setText(existing);
        input.setSelection(existing.length());

        new AlertDialog.Builder(this)
                .setTitle("Argumen Program (argv)")
                .setMessage("Argumen dikirim ke main(int argc, char *argv[]) saat RUN.")
                .setView(input)
                .setPositiveButton("Simpan & Jalankan", (d, w) ->
                        presenter.onRunWithArgs(input.getText().toString()))
                .setNeutralButton("Simpan Saja", (d, w) -> {
                    presenter.onRunArgsChanged(input.getText().toString());
                    showToast("Argumen disimpan");
                })
                .setNegativeButton("Batal", null)
                .show();
    }

    private void showOutlineDialog() {
        List<CFunctionOutline.Entry> entries = CFunctionOutline.find(readEditorContent());
        if (entries.isEmpty()) {
            showToast("Tidak ada definisi fungsi yang ditemukan");
            return;
        }
        String[] labels = new String[entries.size()];
        for (int i = 0; i < entries.size(); i++) {
            CFunctionOutline.Entry entry = entries.get(i);
            labels[i] = entry.getName() + "()  —  baris " + entry.getLine();
        }
        new AlertDialog.Builder(this)
                .setTitle("Outline Fungsi")
                .setItems(labels, (dialog, which) ->
                        editorView.jumpToLine(entries.get(which).getLine()))
                .setNegativeButton("Tutup", null)
                .show();
    }

    private void showGoToLineDialog() {
        int totalLines = editorView.getLogicalLineCount();
        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setSingleLine(true);
        input.setHint("1 - " + totalLines);

        new AlertDialog.Builder(this)
                .setTitle("Lompat ke Baris (1 - " + totalLines + ")")
                .setView(input)
                .setPositiveButton("Lompat", (d, w) -> {
                    String raw = input.getText().toString().trim();
                    if (raw.isEmpty()) return;
                    try {
                        int line = Integer.parseInt(raw);
                        int clamped = Math.max(1, Math.min(totalLines, line));
                        editorView.jumpToLine(clamped);
                    } catch (NumberFormatException ignored) {
                        showToast("Nomor baris tidak valid");
                    }
                })
                .setNegativeButton("Batal", null)
                .show();
    }

    private void openFindReplaceBar() {
        dismissSuggestions();
        String initial = "";
        int s = Math.max(0, editorView.getSelectionStart());
        int e = Math.max(0, editorView.getSelectionEnd());
        if (e > s && editorView.getText() != null) {
            initial = editorView.getText().subSequence(s, e).toString();
        }
        findReplaceBar.open(initial);
    }

    private void closeFindReplaceBar() {
        findReplaceBar.close();
        activeSearchMatches.clear();
        currentSearchIndex = -1;
        editorView.clearSearchMatches();
        editorView.requestFocus();
    }

    private void performSearch(String query, boolean caseSensitive, boolean jumpToFirst) {
        activeSearchMatches.clear();
        currentSearchIndex = -1;

        if (query == null || query.isEmpty()) {
            editorView.clearSearchMatches();
            findReplaceBar.setMatchStatus(0, 0);
            return;
        }

        String text = editorView.getText().toString();
        String haystack = caseSensitive ? text : text.toLowerCase(Locale.ROOT);
        String needle = caseSensitive ? query : query.toLowerCase(Locale.ROOT);
        int needleLen = needle.length();

        int idx = 0;
        while ((idx = haystack.indexOf(needle, idx)) >= 0) {
            activeSearchMatches.add(new int[]{idx, idx + needleLen});
            idx += Math.max(1, needleLen);
        }

        if (activeSearchMatches.isEmpty()) {
            editorView.clearSearchMatches();
            findReplaceBar.setMatchStatus(0, 0);
            return;
        }

        int cursor = Math.max(0, editorView.getSelectionStart());
        currentSearchIndex = 0;
        for (int i = 0; i < activeSearchMatches.size(); i++) {
            if (activeSearchMatches.get(i)[0] >= cursor) {
                currentSearchIndex = i;
                break;
            }
        }

        editorView.setSearchMatches(activeSearchMatches, currentSearchIndex);
        findReplaceBar.setMatchStatus(currentSearchIndex + 1, activeSearchMatches.size());
        if (jumpToFirst) {
            int[] range = activeSearchMatches.get(currentSearchIndex);
            editorView.jumpToRange(range[0], range[1]);
        }
    }

    private void navigateSearch(int delta) {
        if (activeSearchMatches.isEmpty()) return;
        int size = activeSearchMatches.size();
        currentSearchIndex = ((currentSearchIndex + delta) % size + size) % size;
        editorView.setSearchMatches(activeSearchMatches, currentSearchIndex);
        findReplaceBar.setMatchStatus(currentSearchIndex + 1, size);
        int[] range = activeSearchMatches.get(currentSearchIndex);
        editorView.jumpToRange(range[0], range[1]);
    }

    private void replaceCurrentMatch(String replacement) {
        if (activeSearchMatches.isEmpty() || currentSearchIndex < 0
                || currentSearchIndex >= activeSearchMatches.size()) {
            return;
        }
        String repl = replacement == null ? "" : replacement;
        int[] range = activeSearchMatches.get(currentSearchIndex);
        String text = editorView.getText().toString();
        if (range[0] < 0 || range[1] > text.length() || range[0] > range[1]) return;
        String updated = text.substring(0, range[0]) + repl + text.substring(range[1]);
        int cursor = range[0] + repl.length();
        editorView.replaceTextPreservingUndo(updated, cursor, cursor);
        performSearch(findReplaceBar.getQuery(), findReplaceBar.isCaseSensitive(), true);
    }

    private void replaceAllMatches(String query, String replacement, boolean caseSensitive) {
        if (query == null || query.isEmpty()) return;
        String repl = replacement == null ? "" : replacement;
        String text = editorView.getText().toString();
        String haystack = caseSensitive ? text : text.toLowerCase(Locale.ROOT);
        String needle = caseSensitive ? query : query.toLowerCase(Locale.ROOT);

        StringBuilder sb = new StringBuilder(text.length());
        int pos = 0;
        int count = 0;
        int idx;
        while ((idx = haystack.indexOf(needle, pos)) >= 0) {
            sb.append(text, pos, idx);
            sb.append(repl);
            pos = idx + needle.length();
            count++;
        }
        if (count == 0) {
            showToast("Tidak ada kecocokan untuk diganti");
            return;
        }
        sb.append(text, pos, text.length());
        editorView.replaceTextPreservingUndo(sb.toString(), 0, 0);
        performSearch(query, caseSensitive, false);
        showToast("Mengganti " + count + " kecocokan");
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
        input.setHint("contoh: latihan.c atau utils.h");
        input.setSingleLine(true);
        new AlertDialog.Builder(this)
                .setTitle("Buat File Baru")
                .setView(input)
                .setPositiveButton("Buat", (d, w) -> presenter.onCreateFile(input.getText().toString()))
                .setNegativeButton("Batal", null)
                .show();
    }

    private void promptRenameFile(String oldName) {
        if (oldName == null || oldName.isEmpty()) return;
        EditText input = new EditText(this);
        input.setText(oldName);
        input.setSelection(oldName.length());
        input.setSingleLine(true);
        new AlertDialog.Builder(this)
                .setTitle("Ganti Nama: " + oldName)
                .setView(input)
                .setPositiveButton("Simpan", (d, w) -> presenter.onRenameFile(oldName, input.getText().toString()))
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

    private void confirmDeleteFile(String fileName) {
        if (fileName == null || fileName.isEmpty()) return;
        new AlertDialog.Builder(this)
                .setTitle("Hapus " + fileName + "?")
                .setPositiveButton("Hapus", (d, w) -> presenter.onDeleteFile(fileName))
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
