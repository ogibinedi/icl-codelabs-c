package com.icl.codelabs_c.presentation.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.text.Layout;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.text.style.UnderlineSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.icl.codelabs_c.domain.model.CompilerDiagnostic;
import com.icl.codelabs_c.domain.util.TccDiagnosticParser;
import com.icl.codelabs_c.presentation.IdeContract.OutputType;
import com.icl.codelabs_c.presentation.theme.ThemePalette;

import java.util.ArrayList;
import java.util.List;

public final class TerminalPanelView extends LinearLayout {

    public interface Listener {
        void onSendInput(String line);
        void onToggleSizeRequested();
        void onDiagnosticClicked(CompilerDiagnostic diagnostic);
    }

    private static final class DiagnosticSpan extends UnderlineSpan {
        final CompilerDiagnostic diagnostic;

        DiagnosticSpan(CompilerDiagnostic diagnostic) {
            this.diagnostic = diagnostic;
        }
    }

    private final LinearLayout headerBar;
    private final TextView titleView;
    private final TextView statusView;
    private final TextView clearBtn;
    private final TextView toggleBtn;

    private final LinearLayout diagnosticBar;
    private final TextView diagnosticSummaryView;
    private final TextView diagPrevBtn;
    private final TextView diagNextBtn;
    private final TextView diagJumpBtn;

    private final ScrollView outputScroll;
    private final TextView outputView;
    private final LinearLayout inputRow;
    private final TextView promptView;
    private final EditText inputField;
    private final TextView sendBtn;
    private boolean inputEnabled = true;

    private static final int MAX_BUFFER_CHARS = 100_000;
    private static final int TRIM_TO_CHARS = 80_000;
    private static final long RENDER_INTERVAL_MS = 50L;

    private final SpannableStringBuilder buffer = new SpannableStringBuilder();
    private final Runnable renderTask = this::renderBuffer;
    private boolean renderScheduled = false;
    private ForegroundColorSpan lastSpan;
    private OutputType lastType;
    private ThemePalette palette = ThemePalette.CLASSIC_BLUE;

    private final List<CompilerDiagnostic> diagnostics = new ArrayList<>();
    private int currentDiagIndex = 0;

    public TerminalPanelView(Context context, Listener listener) {
        super(context);
        setOrientation(VERTICAL);

        headerBar = new LinearLayout(context);
        headerBar.setOrientation(HORIZONTAL);
        headerBar.setGravity(Gravity.CENTER_VERTICAL);
        headerBar.setPadding(
                UiFactory.dp(context, 8), UiFactory.dp(context, 5),
                UiFactory.dp(context, 8), UiFactory.dp(context, 5));

        titleView = new TextView(context);
        titleView.setText("TERMINAL");
        titleView.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        headerBar.addView(titleView);

        statusView = new TextView(context);
        statusView.setText("READY");
        statusView.setTypeface(Typeface.MONOSPACE);
        statusView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
        statusView.setPadding(UiFactory.dp(context, 10), 0, 0, 0);
        headerBar.addView(statusView, UiFactory.weightedHorizontal(1.0f));

        clearBtn = UiFactory.createMonoButton(context, "Clear", 12f, 8, 4);
        clearBtn.setOnClickListener(v -> clear());
        headerBar.addView(clearBtn, UiFactory.wrapWithRightMargin(context, 6));

        toggleBtn = UiFactory.createMonoButton(context, "▲", 12f, 8, 4);
        toggleBtn.setOnClickListener(v -> listener.onToggleSizeRequested());
        headerBar.addView(toggleBtn);

        addView(headerBar, UiFactory.matchWrap());

        diagnosticBar = new LinearLayout(context);
        diagnosticBar.setOrientation(HORIZONTAL);
        diagnosticBar.setGravity(Gravity.CENTER_VERTICAL);
        diagnosticBar.setVisibility(GONE);
        diagnosticBar.setPadding(
                UiFactory.dp(context, 8), UiFactory.dp(context, 3),
                UiFactory.dp(context, 8), UiFactory.dp(context, 3));

        diagnosticSummaryView = new TextView(context);
        diagnosticSummaryView.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        diagnosticSummaryView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
        diagnosticSummaryView.setSingleLine(true);
        diagnosticSummaryView.setEllipsize(TextUtils.TruncateAt.END);
        diagnosticSummaryView.setOnClickListener(v -> emitCurrentDiagnostic(listener));
        diagnosticBar.addView(diagnosticSummaryView, UiFactory.weightedHorizontal(1.0f));

        diagPrevBtn = UiFactory.createMonoButton(context, "◀", 11f, 7, 3);
        diagPrevBtn.setOnClickListener(v -> cycleDiagnostic(-1, listener));
        diagnosticBar.addView(diagPrevBtn, UiFactory.wrapWithRightMargin(context, 4));

        diagNextBtn = UiFactory.createMonoButton(context, "▶", 11f, 7, 3);
        diagNextBtn.setOnClickListener(v -> cycleDiagnostic(1, listener));
        diagnosticBar.addView(diagNextBtn, UiFactory.wrapWithRightMargin(context, 4));

        diagJumpBtn = UiFactory.createMonoButton(context, "Lompat", 11f, 8, 3);
        diagJumpBtn.setOnClickListener(v -> emitCurrentDiagnostic(listener));
        diagnosticBar.addView(diagJumpBtn);

        addView(diagnosticBar, UiFactory.matchWrap());

        outputScroll = new ScrollView(context);
        outputScroll.setFillViewport(true);
        outputView = new TextView(context);
        outputView.setTypeface(Typeface.MONOSPACE);
        outputView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        outputView.setPadding(
                UiFactory.dp(context, 8), UiFactory.dp(context, 6),
                UiFactory.dp(context, 8), UiFactory.dp(context, 8));
        outputView.setTextIsSelectable(true);
        attachDiagnosticTapListener(context, listener);
        outputScroll.addView(outputView, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        addView(outputScroll, UiFactory.weightedVertical(1.0f));

        inputRow = new LinearLayout(context);
        inputRow.setOrientation(HORIZONTAL);
        inputRow.setGravity(Gravity.CENTER_VERTICAL);
        inputRow.setPadding(
                UiFactory.dp(context, 8), UiFactory.dp(context, 4),
                UiFactory.dp(context, 8), UiFactory.dp(context, 4));

        promptView = new TextView(context);
        promptView.setText("> ");
        promptView.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        promptView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        inputRow.addView(promptView);

        inputField = new EditText(context);
        inputField.setTypeface(Typeface.MONOSPACE);
        inputField.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        inputField.setSingleLine(true);
        inputField.setHint("Ketik input (scanf)...");
        inputField.setBackground(null);
        inputField.setPadding(
                UiFactory.dp(context, 4), UiFactory.dp(context, 6),
                UiFactory.dp(context, 4), UiFactory.dp(context, 6));
        inputField.setImeOptions(EditorInfo.IME_ACTION_SEND);
        inputField.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEND
                    || (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER
                    && event.getAction() == KeyEvent.ACTION_DOWN)) {
                submitInput(listener);
                return true;
            }
            return false;
        });
        inputRow.addView(inputField, UiFactory.weightedHorizontal(1.0f));

        sendBtn = UiFactory.createMonoButton(context, "Send ↵", 12f, 8, 4);
        sendBtn.setOnClickListener(v -> submitInput(listener));
        inputRow.addView(sendBtn);

        addView(inputRow, UiFactory.matchWrap());

        setInputEnabled(false);
    }

    private void attachDiagnosticTapListener(Context context, Listener listener) {
        final int touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
        final float[] downPos = new float[2];
        final long[] downTime = new long[1];
        outputView.setOnTouchListener((v, event) -> {
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                downPos[0] = event.getX();
                downPos[1] = event.getY();
                downTime[0] = System.currentTimeMillis();
            } else if (action == MotionEvent.ACTION_UP) {
                float dx = Math.abs(event.getX() - downPos[0]);
                float dy = Math.abs(event.getY() - downPos[1]);
                long elapsed = System.currentTimeMillis() - downTime[0];
                if (dx < touchSlop && dy < touchSlop && elapsed < 350L && !outputView.hasSelection()) {
                    DiagnosticSpan span = findDiagnosticSpanAt(event.getX(), event.getY());
                    if (span != null) {
                        listener.onDiagnosticClicked(span.diagnostic);
                        return true;
                    }
                }
            }
            return false;
        });
    }

    private DiagnosticSpan findDiagnosticSpanAt(float x, float y) {
        Layout layout = outputView.getLayout();
        CharSequence text = outputView.getText();
        if (layout == null || !(text instanceof Spanned)) return null;

        int localX = Math.round(x) - outputView.getTotalPaddingLeft() + outputView.getScrollX();
        int localY = Math.round(y) - outputView.getTotalPaddingTop() + outputView.getScrollY();
        if (localY < 0 || localY > layout.getHeight()) return null;

        int line = layout.getLineForVertical(localY);
        if (localX < 0 || localX > layout.getLineRight(line) + 16) return null;

        int offset = layout.getOffsetForHorizontal(line, localX);
        DiagnosticSpan[] spans = ((Spanned) text).getSpans(offset, offset, DiagnosticSpan.class);
        return (spans != null && spans.length > 0) ? spans[0] : null;
    }

    private void cycleDiagnostic(int delta, Listener listener) {
        if (diagnostics.isEmpty()) return;
        int size = diagnostics.size();
        currentDiagIndex = ((currentDiagIndex + delta) % size + size) % size;
        refreshDiagnosticBanner();
        emitCurrentDiagnostic(listener);
    }

    private void emitCurrentDiagnostic(Listener listener) {
        if (diagnostics.isEmpty() || currentDiagIndex < 0 || currentDiagIndex >= diagnostics.size()) {
            return;
        }
        listener.onDiagnosticClicked(diagnostics.get(currentDiagIndex));
    }

    private void submitInput(Listener listener) {
        if (!inputEnabled) return;
        String text = inputField.getText().toString();
        inputField.setText("");
        listener.onSendInput(text);
    }

    /**
     * Kolom input hanya aktif saat kode C memakai scanf/fgets/getchar dan
     * sejenisnya. Saat tidak dipakai, kolom tetap terlihat tetapi dinonaktifkan
     * agar tidak mengundang pengguna mengetik ke program yang tidak membaca
     * stdin.
     */
    public void setInputEnabled(boolean enabled) {
        if (inputEnabled == enabled) return;
        inputEnabled = enabled;
        inputField.setEnabled(enabled);
        sendBtn.setEnabled(enabled);
        inputField.setHint(enabled
                ? "Ketik input (scanf)..."
                : "Kode ini tidak memakai input");
        inputRow.setAlpha(enabled ? 1f : 0.5f);
        if (!enabled) {
            inputField.setText("");
            inputField.clearFocus();
            InputMethodManager imm = (InputMethodManager) getContext()
                    .getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null && inputField.getWindowToken() != null) {
                imm.hideSoftInputFromWindow(inputField.getWindowToken(), 0);
            }
        }
    }

    public void setDiagnostics(List<CompilerDiagnostic> newDiagnostics) {
        diagnostics.clear();
        if (newDiagnostics != null) {
            diagnostics.addAll(newDiagnostics);
        }
        currentDiagIndex = 0;
        refreshDiagnosticBanner();
    }

    private void refreshDiagnosticBanner() {
        if (diagnostics.isEmpty() || outputScroll.getVisibility() != VISIBLE) {
            diagnosticBar.setVisibility(GONE);
            return;
        }
        CompilerDiagnostic diag = diagnostics.get(currentDiagIndex);
        boolean isErr = diag.getSeverity() == CompilerDiagnostic.Severity.ERROR;
        String prefix = isErr ? "✖ " : "⚠ ";
        diagnosticSummaryView.setText(prefix + (currentDiagIndex + 1) + "/" + diagnostics.size()
                + " " + diag.getFileName() + ":" + diag.getLine() + " " + diag.getMessage());
        diagnosticSummaryView.setTextColor(isErr ? palette.termStderr : palette.warningAccent);
        diagnosticBar.setVisibility(VISIBLE);
    }

    public void applyTheme(ThemePalette p) {
        this.palette = p;
        setBackgroundColor(p.termBg);
        headerBar.setBackgroundColor(p.termHeaderBg);
        titleView.setTextColor(p.termHeaderText);
        statusView.setTextColor(p.termHeaderText);
        clearBtn.setBackgroundColor(p.topBarBtnBg);
        clearBtn.setTextColor(p.topBarBtnText);
        toggleBtn.setBackgroundColor(p.topBarBtnBg);
        toggleBtn.setTextColor(p.topBarBtnText);

        diagnosticBar.setBackgroundColor(p.topBarBg);
        diagPrevBtn.setBackgroundColor(p.topBarBtnBg);
        diagPrevBtn.setTextColor(p.topBarBtnText);
        diagNextBtn.setBackgroundColor(p.topBarBtnBg);
        diagNextBtn.setTextColor(p.topBarBtnText);
        diagJumpBtn.setBackgroundColor(p.runBtnBg);
        diagJumpBtn.setTextColor(p.runBtnText);
        refreshDiagnosticBanner();

        outputScroll.setBackgroundColor(p.termBg);
        outputView.setTextColor(p.termStdout);
        inputRow.setBackgroundColor(p.termInputBg);
        promptView.setTextColor(p.termInputText);
        inputField.setTextColor(p.termInputText);
        inputField.setHintTextColor(p.termInputHint);
        sendBtn.setBackgroundColor(p.runBtnBg);
        sendBtn.setTextColor(p.runBtnText);
    }

    public void setStatus(String status) {
        statusView.setText(status);
    }

    public void setTerminalFontSize(float sp) {
        float termSp = Math.max(10f, sp - 1f);
        outputView.setTextSize(TypedValue.COMPLEX_UNIT_SP, termSp);
        inputField.setTextSize(TypedValue.COMPLEX_UNIT_SP, termSp);
    }

    public void setBodyVisible(boolean visible, String toggleLabel) {
        int vis = visible ? View.VISIBLE : View.GONE;
        outputScroll.setVisibility(vis);
        inputRow.setVisibility(vis);
        toggleBtn.setText(toggleLabel);
        refreshDiagnosticBanner();
    }

    public void append(String text, OutputType type) {
        if (text == null || text.isEmpty()) return;

        if (type == OutputType.STDERR) {
            appendStderrWithDiagnostics(text);
        } else {
            appendPlain(text, type, colorForType(type));
        }

        if (buffer.length() > MAX_BUFFER_CHARS) {
            buffer.delete(0, buffer.length() - TRIM_TO_CHARS);
        }
        scheduleRender();
    }

    private void appendStderrWithDiagnostics(String text) {
        int start = 0;
        int len = text.length();
        while (start < len) {
            int nl = text.indexOf('\n', start);
            int end = (nl >= 0) ? nl + 1 : len;
            String line = text.substring(start, end);
            CompilerDiagnostic diag = TccDiagnosticParser.parseLine(line);
            if (diag != null) {
                int spanStart = buffer.length();
                int color = (diag.getSeverity() == CompilerDiagnostic.Severity.WARNING)
                        ? palette.warningAccent
                        : palette.termStderr;
                buffer.append(line);
                buffer.setSpan(new ForegroundColorSpan(color), spanStart, buffer.length(),
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                buffer.setSpan(new DiagnosticSpan(diag), spanStart, buffer.length(),
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                lastSpan = null;
                lastType = null;
            } else {
                appendPlain(line, OutputType.STDERR, palette.termStderr);
            }
            start = end;
        }
    }

    private void appendPlain(String text, OutputType type, int color) {
        int start = buffer.length();
        buffer.append(text);
        int lastStart = lastSpan != null ? buffer.getSpanStart(lastSpan) : -1;
        if (lastSpan != null && lastType == type && lastStart >= 0) {
            buffer.setSpan(lastSpan, lastStart, buffer.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        } else {
            lastSpan = new ForegroundColorSpan(color);
            lastType = type;
            buffer.setSpan(lastSpan, start, buffer.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
    }

    private int colorForType(OutputType type) {
        switch (type) {
            case STDERR:
                return palette.termStderr;
            case INPUT_ECHO:
                return palette.termInputEcho;
            case SYSTEM:
                return palette.termSystem;
            default:
                return palette.termStdout;
        }
    }

    private void scheduleRender() {
        if (renderScheduled) return;
        renderScheduled = true;
        postDelayed(renderTask, RENDER_INTERVAL_MS);
    }

    private void renderBuffer() {
        renderScheduled = false;
        outputView.setText(buffer);
        outputScroll.post(() -> outputScroll.fullScroll(View.FOCUS_DOWN));
    }

    public void clear() {
        removeCallbacks(renderTask);
        renderScheduled = false;
        lastSpan = null;
        lastType = null;
        buffer.clear();
        outputView.setText("");
        diagnostics.clear();
        currentDiagIndex = 0;
        diagnosticBar.setVisibility(GONE);
    }
}
