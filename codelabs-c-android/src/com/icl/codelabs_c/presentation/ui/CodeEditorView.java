package com.icl.codelabs_c.presentation.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputType;
import android.text.Layout;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.view.ViewParent;
import android.widget.EditText;
import android.widget.ScrollView;

import com.icl.codelabs_c.domain.model.CompilerDiagnostic;
import com.icl.codelabs_c.domain.model.UndoHistory;
import com.icl.codelabs_c.domain.util.CBracketMatcher;
import com.icl.codelabs_c.domain.util.CCodeFormatter;
import com.icl.codelabs_c.presentation.theme.ThemePalette;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class CodeEditorView extends EditText {

    public interface EditorListener {
        void onTypingTextChanged(String text, int cursorPos);
        void onCursorMoved(int selStart, int selEnd);
        void onEditorScrollChanged();
        void onEditorTouched();
        void onTextModified(String currentText);
        void onGutterTapped();
        void onGutterLongPressed(int line);
        boolean shouldInterceptEnter();
        void onEnterIntercepted();
    }

    private final Paint gutterBgPaint = new Paint();
    private final Paint gutterTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gutterActiveTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gutterLinePaint = new Paint();
    private final Paint activeLinePaint = new Paint();
    private final Paint bracketFillPaint = new Paint();
    private final Paint bracketStrokePaint = new Paint();
    private final Paint errorLinePaint = new Paint();
    private final Paint warningLinePaint = new Paint();
    private final Paint diagStripPaint = new Paint();
    private final Paint searchMatchPaint = new Paint();
    private final Paint searchActivePaint = new Paint();
    private final Paint breakpointPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint debugLinePaint = new Paint();

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable highlightRunnable = this::applySyntaxHighlight;
    private final UndoHistory undoHistory = new UndoHistory();
    private final Runnable snapshotRunnable = this::recordSnapshotNow;

    private ThemePalette palette = ThemePalette.CLASSIC_BLUE;
    private EditorListener editorListener;
    private int gutterWidthPx;
    private int diagBarWidthPx;
    private boolean wordWrap = false;
    private boolean internalEdit = false;
    private boolean handlingTextChange = false;
    private boolean autoIndentPending = false;
    private int indentInsertPos = -1;
    private String indentToInsert = "";
    private int autoIndentCursorOffset = 0;
    private int interceptedEnterPos = -1;
    private int autoClosePos = -1;
    private String autoClosePair = "";

    private int matchBracketA = -1;
    private int matchBracketB = -1;
    private final Map<Integer, CompilerDiagnostic.Severity> lineDiagnostics = new HashMap<>();
    private final Set<Integer> breakpoints = new HashSet<>();
    private int debugLine = -1;
    private final List<int[]> searchMatches = new ArrayList<>();
    private int activeSearchMatch = -1;

    private boolean potentialGutterTap = false;
    private boolean gutterGesture = false;
    private float touchDownX;
    private float touchDownY;
    private long touchDownTime;
    private int touchSlop;

    public CodeEditorView(Context context) {
        super(context);
        init(context);
    }

    public void setEditorListener(EditorListener listener) {
        this.editorListener = listener;
    }

    private void init(Context context) {
        touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
        diagBarWidthPx = Math.max(2, UiFactory.dp(context, 3));

        setTypeface(Typeface.MONOSPACE);
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        setGravity(Gravity.TOP | Gravity.START);
        setHorizontallyScrolling(true);
        setSingleLine(false);
        setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        setIncludeFontPadding(false);
        setLineSpacing(UiFactory.dp(context, 3), 1.0f);

        gutterWidthPx = UiFactory.dp(context, 42);
        setPadding(
                gutterWidthPx + UiFactory.dp(context, 8),
                UiFactory.dp(context, 8),
                UiFactory.dp(context, 16),
                UiFactory.dp(context, 24));

        gutterTextPaint.setTypeface(Typeface.MONOSPACE);
        gutterTextPaint.setTextSize(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP, 12f, getResources().getDisplayMetrics()));
        gutterTextPaint.setTextAlign(Paint.Align.RIGHT);

        gutterActiveTextPaint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        gutterActiveTextPaint.setTextSize(gutterTextPaint.getTextSize());
        gutterActiveTextPaint.setTextAlign(Paint.Align.RIGHT);

        gutterLinePaint.setStrokeWidth(UiFactory.dp(context, 1));
        bracketStrokePaint.setStyle(Paint.Style.STROKE);
        bracketStrokePaint.setStrokeWidth(Math.max(1f, UiFactory.dp(context, 1)));

        applyTheme(palette);
        attachWatcher();
    }

    private void attachWatcher() {
        addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                if (!internalEdit) {
                    handlingTextChange = true;
                }
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (internalEdit) return;
                if (count == 1 && start < s.length()) {
                    char ch = s.charAt(start);
                    if (ch == '\n') {
                        if (editorListener != null && editorListener.shouldInterceptEnter()) {
                            interceptedEnterPos = start;
                            return;
                        }
                        String baseIndent = getLineIndent(s, start);
                        boolean betweenBraces = isBetweenBraces(s, start);
                        if (betweenBraces) {
                            autoIndentPending = true;
                            indentInsertPos = start + 1;
                            indentToInsert = baseIndent + "  \n" + baseIndent;
                            autoIndentCursorOffset = baseIndent.length() + 2;
                        } else {
                            String indent = computeNextLineIndent(s, start);
                            if (!indent.isEmpty()) {
                                autoIndentPending = true;
                                indentInsertPos = start + 1;
                                indentToInsert = indent;
                                autoIndentCursorOffset = indent.length();
                            }
                        }
                    } else if (before == 0) {
                        String closing = findAutoCloseChar(s, start, ch);
                        if (closing != null) {
                            autoClosePos = start + 1;
                            autoClosePair = closing;
                        }
                    }
                }
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (internalEdit) return;
                try {
                    if (interceptedEnterPos >= 0) {
                        int pos = interceptedEnterPos;
                        interceptedEnterPos = -1;
                        if (pos < s.length() && s.charAt(pos) == '\n') {
                            internalEdit = true;
                            s.delete(pos, pos + 1);
                            setSelection(Math.min(pos, s.length()));
                            internalEdit = false;
                        }
                        if (editorListener != null) {
                            editorListener.onEnterIntercepted();
                        }
                        return;
                    }
                    if (autoClosePos >= 0) {
                        int pos = autoClosePos;
                        String closing = autoClosePair;
                        autoClosePos = -1;
                        autoClosePair = "";
                        if (pos <= s.length()) {
                            internalEdit = true;
                            s.insert(pos, closing);
                            setSelection(pos);
                            internalEdit = false;
                        }
                    }
                    if (autoIndentPending) {
                        autoIndentPending = false;
                        if (indentInsertPos >= 0 && indentInsertPos <= s.length()) {
                            internalEdit = true;
                            s.insert(indentInsertPos, indentToInsert);
                            setSelection(Math.min(indentInsertPos + autoIndentCursorOffset, s.length()));
                            internalEdit = false;
                        }
                    }
                    if (!lineDiagnostics.isEmpty()) {
                        lineDiagnostics.clear();
                    }
                    updateBracketMatch();
                    scheduleHighlight();
                    scheduleSnapshot();
                    if (getSelectionStart() == getSelectionEnd()) {
                        notifyTypingTextChanged();
                    } else {
                        notifyCursorMoved();
                    }
                    notifyTextModified();
                } finally {
                    handlingTextChange = false;
                }
            }
        });
    }

    @Override
    protected void onSelectionChanged(int selStart, int selEnd) {
        super.onSelectionChanged(selStart, selEnd);
        if (!internalEdit) {
            updateBracketMatch();
            invalidate();
            if (!handlingTextChange) {
                notifyCursorMoved();
            }
        }
    }

    private void notifyTypingTextChanged() {
        if (editorListener == null || getText() == null) return;
        int pos = Math.max(0, getSelectionStart());
        editorListener.onTypingTextChanged(getText().toString(), pos);
    }

    private void notifyCursorMoved() {
        if (editorListener == null) return;
        editorListener.onCursorMoved(Math.max(0, getSelectionStart()), Math.max(0, getSelectionEnd()));
    }

    private void notifyTextModified() {
        if (editorListener == null || getText() == null) return;
        editorListener.onTextModified(getText().toString());
    }

    private void updateBracketMatch() {
        Editable text = getText();
        if (text == null) {
            matchBracketA = -1;
            matchBracketB = -1;
            return;
        }
        int cursor = Math.max(0, getSelectionStart());
        int[] pair = CBracketMatcher.findMatchingBracket(text, cursor);
        if (pair == null) {
            matchBracketA = -1;
            matchBracketB = -1;
        } else {
            matchBracketA = pair[0];
            matchBracketB = pair[1];
        }
    }

    public void setWordWrap(boolean enabled) {
        if (this.wordWrap == enabled) return;
        this.wordWrap = enabled;
        setHorizontallyScrolling(!enabled);
        requestLayout();
        invalidate();
    }

    public boolean isWordWrap() {
        return wordWrap;
    }

    public void setDiagnostics(List<CompilerDiagnostic> diagnostics) {
        lineDiagnostics.clear();
        if (diagnostics != null) {
            for (CompilerDiagnostic d : diagnostics) {
                int zeroLine = Math.max(0, d.getLine() - 1);
                CompilerDiagnostic.Severity existing = lineDiagnostics.get(zeroLine);
                if (existing == null || d.getSeverity() == CompilerDiagnostic.Severity.ERROR) {
                    lineDiagnostics.put(zeroLine, d.getSeverity());
                }
            }
        }
        invalidate();
    }

    public void clearDiagnostics() {
        if (!lineDiagnostics.isEmpty()) {
            lineDiagnostics.clear();
            invalidate();
        }
    }

    public void setBreakpoints(Set<Integer> lines) {
        breakpoints.clear();
        if (lines != null) {
            breakpoints.addAll(lines);
        }
        invalidate();
    }

    public Set<Integer> getBreakpoints() {
        return new HashSet<>(breakpoints);
    }

    public void showDebugLine(int oneBasedLine) {
        if (oneBasedLine < 1) {
            clearDebugLine();
            return;
        }
        debugLine = oneBasedLine;
        invalidate();
        final int offset = offsetForLine(oneBasedLine);
        post(() -> {
            Layout layout = getLayout();
            Editable text = getText();
            if (layout != null && text != null) {
                int visual = layout.getLineForOffset(Math.min(offset, text.length()));
                int targetY = Math.max(0, layout.getLineTop(visual) - getHeight() / 3);
                scrollTo(getScrollX(), targetY);
            }
            scrollParentToOffset(offset);
        });
    }

    public void clearDebugLine() {
        if (debugLine != -1) {
            debugLine = -1;
            invalidate();
        }
    }

    private int offsetForLine(int oneBasedLine) {
        Editable text = getText();
        if (text == null) return 0;
        int targetLine = Math.max(1, oneBasedLine);
        int currentLine = 1;
        int offset = 0;
        int len = text.length();
        while (currentLine < targetLine && offset < len) {
            if (text.charAt(offset) == '\n') {
                currentLine++;
            }
            offset++;
        }
        return offset;
    }

    public void setSearchMatches(List<int[]> matches, int activeIndex) {
        searchMatches.clear();
        if (matches != null) {
            searchMatches.addAll(matches);
        }
        this.activeSearchMatch = activeIndex;
        invalidate();
    }

    public void clearSearchMatches() {
        if (!searchMatches.isEmpty() || activeSearchMatch != -1) {
            searchMatches.clear();
            activeSearchMatch = -1;
            invalidate();
        }
    }

    public int getLogicalLineCount() {
        Editable text = getText();
        if (text == null || text.length() == 0) return 1;
        int lines = 1;
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) == '\n') lines++;
        }
        return lines;
    }

    public void jumpToLine(int oneBasedLogicalLine) {
        Editable text = getText();
        if (text == null) return;
        int targetLine = Math.max(1, oneBasedLogicalLine);
        int currentLine = 1;
        int offset = 0;
        int len = text.length();
        while (currentLine < targetLine && offset < len) {
            if (text.charAt(offset) == '\n') {
                currentLine++;
            }
            offset++;
        }
        while (offset < len && (text.charAt(offset) == ' ' || text.charAt(offset) == '\t')) {
            offset++;
        }
        jumpToRange(offset, offset);
    }

    public void jumpToRange(int start, int end) {
        Editable text = getText();
        if (text == null) return;
        int len = text.length();
        int s = Math.max(0, Math.min(start, len));
        int e = Math.max(s, Math.min(end, len));
        requestFocus();
        setSelection(s, e);
        updateBracketMatch();
        invalidate();

        final int targetOffset = s;
        post(() -> scrollParentToOffset(targetOffset));
    }

    private void scrollParentToOffset(int offset) {
        Layout layout = getLayout();
        if (layout == null) return;
        int safeOffset = Math.max(0, Math.min(offset, getText() != null ? getText().length() : 0));
        int visualLine = layout.getLineForOffset(safeOffset);
        int lineTop = layout.getLineTop(visualLine) + getTotalPaddingTop();

        ViewParent parent = getParent();
        if (parent instanceof ScrollView) {
            ScrollView sv = (ScrollView) parent;
            int targetY = Math.max(0, lineTop - UiFactory.dp(getContext(), 48));
            sv.smoothScrollTo(0, targetY);
        }
        if (!wordWrap) {
            float x = layout.getPrimaryHorizontal(safeOffset);
            int targetX = Math.max(0, Math.round(x) - UiFactory.dp(getContext(), 24));
            scrollTo(targetX, getScrollY());
        }
    }

    public void toggleCommentOnSelection() {
        Editable editable = getText();
        if (editable == null) return;
        String current = editable.toString();
        int selStart = Math.max(0, getSelectionStart());
        int selEnd = Math.max(0, getSelectionEnd());
        CCodeFormatter.ToggleResult res = CCodeFormatter.toggleLineComment(current, selStart, selEnd);
        replaceTextPreservingUndo(res.text, res.newSelStart, res.newSelEnd);
    }

    public boolean formatCode() {
        Editable editable = getText();
        if (editable == null) return false;
        String current = editable.toString();
        String formatted = CCodeFormatter.format(current);
        if (formatted.equals(current)) {
            return false;
        }
        int cursor = Math.max(0, Math.min(getSelectionStart(), formatted.length()));
        replaceTextPreservingUndo(formatted, cursor, cursor);
        return true;
    }

    public void replaceTextPreservingUndo(String newText, int newSelStart, int newSelEnd) {
        Editable editable = getText();
        if (editable == null) return;
        handler.removeCallbacks(snapshotRunnable);
        recordSnapshotNow();
        internalEdit = true;
        editable.replace(0, editable.length(), newText);
        int len = editable.length();
        int s = Math.max(0, Math.min(newSelStart, len));
        int e = Math.max(s, Math.min(newSelEnd, len));
        setSelection(s, e);
        internalEdit = false;
        lineDiagnostics.clear();
        updateBracketMatch();
        applySyntaxHighlight();
        recordSnapshotNow();
        notifyCursorMoved();
        notifyTextModified();
        requestFocus();
    }

    @Override
    protected void onScrollChanged(int horiz, int vert, int oldHoriz, int oldVert) {
        super.onScrollChanged(horiz, vert, oldHoriz, oldVert);
        if (editorListener != null) {
            editorListener.onEditorScrollChanged();
        }
    }

    public int getGutterWidthPx() {
        return gutterWidthPx;
    }

    public boolean getOffsetBoundsInEditor(int offset, int[] outBounds) {
        if (outBounds == null || outBounds.length < 3) return false;
        Layout layout = getLayout();
        Editable text = getText();
        if (layout == null || text == null) return false;
        int safeOffset = Math.max(0, Math.min(offset, text.length()));
        int line = layout.getLineForOffset(safeOffset);
        outBounds[0] = Math.round(layout.getPrimaryHorizontal(safeOffset)) + getTotalPaddingLeft() - getScrollX();
        outBounds[1] = layout.getLineTop(line) + getTotalPaddingTop() - getScrollY();
        outBounds[2] = layout.getLineBottom(line) + getTotalPaddingTop() - getScrollY();
        return true;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            if (editorListener != null) {
                editorListener.onEditorTouched();
            }
            if (event.getX() < gutterWidthPx) {
                gutterGesture = true;
                potentialGutterTap = true;
                touchDownX = event.getX();
                touchDownY = event.getY();
                touchDownTime = System.currentTimeMillis();
                // Jangan teruskan ke EditText supaya long-press gutter tidak
                // memicu seleksi teks di belakangnya.
                return true;
            }
            gutterGesture = false;
            potentialGutterTap = false;
        } else if (action == MotionEvent.ACTION_MOVE && gutterGesture) {
            if (Math.abs(event.getX() - touchDownX) > touchSlop
                    || Math.abs(event.getY() - touchDownY) > touchSlop) {
                potentialGutterTap = false;
            }
            return true;
        } else if (action == MotionEvent.ACTION_UP && gutterGesture) {
            gutterGesture = false;
            if (potentialGutterTap) {
                potentialGutterTap = false;
                long pressMs = System.currentTimeMillis() - touchDownTime;
                if (editorListener != null) {
                    if (pressMs < 350L) {
                        editorListener.onGutterTapped();
                    } else {
                        editorListener.onGutterLongPressed(logicalLineAtY(touchDownY));
                    }
                }
            }
            return true;
        } else if (action == MotionEvent.ACTION_CANCEL) {
            boolean wasGutter = gutterGesture;
            gutterGesture = false;
            potentialGutterTap = false;
            if (wasGutter) return true;
        }
        return super.onTouchEvent(event);
    }

    private int logicalLineAtY(float y) {
        Layout layout = getLayout();
        CharSequence text = getText();
        if (layout == null || text == null || layout.getLineCount() == 0) return 1;
        int line = layout.getLineForVertical(
                Math.max(0, (int) (y - getTotalPaddingTop() + getScrollY())));
        int offset = layout.getLineStart(line);
        return countNewlinesBefore(text, offset) + 1;
    }

    public void setEditorFontSize(float sp) {
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        float gutterSp = Math.max(9f, sp - 2f);
        float gutterPx = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP, gutterSp, getResources().getDisplayMetrics());
        gutterTextPaint.setTextSize(gutterPx);
        gutterActiveTextPaint.setTextSize(gutterPx);
        gutterWidthPx = Math.round(gutterTextPaint.measureText("9999") + UiFactory.dp(getContext(), 12));
        setPadding(
                gutterWidthPx + UiFactory.dp(getContext(), 8),
                UiFactory.dp(getContext(), 8),
                UiFactory.dp(getContext(), 16),
                UiFactory.dp(getContext(), 24));
        invalidate();
    }

    public void loadContentWithFreshHistory(String content) {
        handler.removeCallbacks(snapshotRunnable);
        internalEdit = true;
        setText(content);
        setSelection(0);
        internalEdit = false;
        lineDiagnostics.clear();
        searchMatches.clear();
        activeSearchMatch = -1;
        updateBracketMatch();
        undoHistory.reset(content, 0);
        applySyntaxHighlight();
        invalidate();
    }

    public boolean undo() {
        handler.removeCallbacks(snapshotRunnable);
        recordSnapshotNow();
        UndoHistory.Snapshot snap = undoHistory.undo();
        if (snap == null) return false;
        applySnapshot(snap);
        return true;
    }

    public boolean redo() {
        handler.removeCallbacks(snapshotRunnable);
        UndoHistory.Snapshot snap = undoHistory.redo();
        if (snap == null) return false;
        applySnapshot(snap);
        return true;
    }

    private void applySnapshot(UndoHistory.Snapshot snap) {
        internalEdit = true;
        setText(snap.text);
        setSelection(Math.min(snap.cursorPos, snap.text.length()));
        internalEdit = false;
        lineDiagnostics.clear();
        updateBracketMatch();
        applySyntaxHighlight();
        notifyCursorMoved();
        notifyTextModified();
        requestFocus();
    }

    private void scheduleSnapshot() {
        handler.removeCallbacks(snapshotRunnable);
        handler.postDelayed(snapshotRunnable, 350);
    }

    private void recordSnapshotNow() {
        Editable ed = getText();
        if (ed == null) return;
        undoHistory.push(ed.toString(), Math.max(0, getSelectionStart()));
    }

    public void applyTheme(ThemePalette p) {
        this.palette = p;
        setBackgroundColor(p.editorBg);
        setTextColor(p.editorText);
        setHintTextColor(p.synComment);
        gutterBgPaint.setColor(p.gutterBg);
        gutterTextPaint.setColor(p.gutterText);
        gutterActiveTextPaint.setColor(p.activeGutterText);
        gutterLinePaint.setColor(p.gutterDivider);
        activeLinePaint.setColor(p.activeLineBg);
        bracketFillPaint.setColor(p.bracketMatchBg);
        bracketStrokePaint.setColor(p.bracketMatchBorder);
        errorLinePaint.setColor(p.errorLineBg);
        warningLinePaint.setColor(p.warningLineBg);
        searchMatchPaint.setColor(p.searchMatchBg);
        searchActivePaint.setColor(p.searchActiveMatchBg);
        breakpointPaint.setColor(p.termStderr);
        debugLinePaint.setColor(p.warningLineBg);
        applySyntaxHighlight();
        invalidate();
    }

    public void insertSymbol(String text) {
        Editable editable = getText();
        if (editable == null) return;
        int start = Math.max(0, getSelectionStart());
        int end = Math.max(0, getSelectionEnd());
        int min = Math.min(start, end);
        int max = Math.max(start, end);
        editable.replace(min, max, text);
        setSelection(min + text.length());
        requestFocus();
    }

    public void replaceRange(int start, int end, String replacement, int cursorBackOffset) {
        Editable editable = getText();
        if (editable == null) return;
        int safeStart = Math.max(0, Math.min(start, editable.length()));
        int safeEnd = Math.max(safeStart, Math.min(end, editable.length()));
        internalEdit = true;
        editable.replace(safeStart, safeEnd, replacement);
        int newCursor = Math.max(safeStart, safeStart + replacement.length() - cursorBackOffset);
        setSelection(Math.min(newCursor, editable.length()));
        internalEdit = false;
        updateBracketMatch();
        scheduleHighlight();
        scheduleSnapshot();
        notifyTextModified();
        requestFocus();
    }

    public void moveCursorHorizontal(int delta) {
        Editable editable = getText();
        if (editable == null) return;
        int pos = Math.max(0, getSelectionStart());
        int next = Math.max(0, Math.min(editable.length(), pos + delta));
        setSelection(next);
        requestFocus();
    }

    public void moveCursorVertical(int lineDelta) {
        Editable editable = getText();
        Layout layout = getLayout();
        if (editable == null || layout == null) return;

        int pos = Math.max(0, Math.min(getSelectionStart(), editable.length()));
        int currentLine = layout.getLineForOffset(pos);
        int targetLine = Math.max(0, Math.min(layout.getLineCount() - 1, currentLine + lineDelta));
        if (targetLine == currentLine) return;

        int col = pos - layout.getLineStart(currentLine);
        int targetStart = layout.getLineStart(targetLine);
        int targetEnd = layout.getLineEnd(targetLine);
        if (targetEnd > targetStart && editable.charAt(targetEnd - 1) == '\n') {
            targetEnd--;
        }
        int nextPos = Math.min(targetStart + col, targetEnd);
        setSelection(nextPos);
        requestFocus();
    }

    public void selectAllText() {
        Editable editable = getText();
        if (editable == null) return;
        requestFocus();
        if (editable.length() == 0) {
            setSelection(0);
            return;
        }
        setSelection(0, editable.length());
        onTextContextMenuItem(android.R.id.selectAll);
    }

    public void deleteForwardOrSelection() {
        Editable editable = getText();
        if (editable == null) return;
        int rawStart = getSelectionStart();
        int rawEnd = getSelectionEnd();
        if (rawStart < 0 || rawEnd < 0) {
            requestFocus();
            return;
        }
        int min = Math.max(0, Math.min(rawStart, rawEnd));
        int max = Math.max(0, Math.max(rawStart, rawEnd));
        if (min != max) {
            handler.removeCallbacks(snapshotRunnable);
            recordSnapshotNow();
            editable.delete(min, max);
            setSelection(Math.min(min, editable.length()));
            requestFocus();
            return;
        }
        if (min < editable.length()) {
            int deleteEnd = min + 1;
            if (deleteEnd < editable.length()
                    && Character.isHighSurrogate(editable.charAt(min))
                    && Character.isLowSurrogate(editable.charAt(deleteEnd))) {
                deleteEnd++;
            }
            editable.delete(min, deleteEnd);
            setSelection(Math.min(min, editable.length()));
        }
        requestFocus();
    }

    public void moveCursorToLineStart() {
        Editable editable = getText();
        if (editable == null) return;
        int start = Math.max(0, getSelectionStart());
        int end = Math.max(0, getSelectionEnd());
        int pos = Math.min(Math.min(start, end), editable.length());
        int lineStart = pos;
        while (lineStart > 0 && editable.charAt(lineStart - 1) != '\n') {
            lineStart--;
        }
        int firstNonWs = lineStart;
        while (firstNonWs < editable.length()
                && (editable.charAt(firstNonWs) == ' ' || editable.charAt(firstNonWs) == '\t')) {
            firstNonWs++;
        }
        boolean hasContentAfterIndent = firstNonWs < editable.length() && editable.charAt(firstNonWs) != '\n';
        int target = (start != end || !hasContentAfterIndent || pos == firstNonWs) ? lineStart : firstNonWs;
        setSelection(target);
        requestFocus();
    }

    public void moveCursorToLineEnd() {
        Editable editable = getText();
        if (editable == null) return;
        int start = Math.max(0, getSelectionStart());
        int end = Math.max(0, getSelectionEnd());
        int pos = Math.min(Math.max(start, end), editable.length());
        int lineEnd = pos;
        while (lineEnd < editable.length() && editable.charAt(lineEnd) != '\n') {
            lineEnd++;
        }
        setSelection(lineEnd);
        requestFocus();
    }

    private void scheduleHighlight() {
        handler.removeCallbacks(highlightRunnable);
        handler.postDelayed(highlightRunnable, 90);
    }

    private void applySyntaxHighlight() {
        Editable editable = getText();
        if (editable == null) return;
        internalEdit = true;
        try {
            CSyntaxHighlighter.highlight(editable, palette);
        } finally {
            internalEdit = false;
        }
    }

    private static String getLineIndent(CharSequence s, int pos) {
        int lineStart = pos;
        while (lineStart > 0 && s.charAt(lineStart - 1) != '\n') {
            lineStart--;
        }
        StringBuilder sb = new StringBuilder();
        int i = lineStart;
        while (i < pos && (s.charAt(i) == ' ' || s.charAt(i) == '\t')) {
            sb.append(s.charAt(i++));
        }
        return sb.toString();
    }

    private static boolean isBetweenBraces(CharSequence s, int newlinePos) {
        int left = newlinePos - 1;
        while (left >= 0 && (s.charAt(left) == ' ' || s.charAt(left) == '\t')) {
            left--;
        }
        int right = newlinePos + 1;
        return left >= 0 && right < s.length()
                && s.charAt(left) == '{' && s.charAt(right) == '}';
    }

    private static String findAutoCloseChar(CharSequence s, int insertedPos, char ch) {
        char next = (insertedPos + 1 < s.length()) ? s.charAt(insertedPos + 1) : '\0';
        switch (ch) {
            case '{':
                return "}";
            case '(':
                return ")";
            case '[':
                return "]";
            case '"':
                return (next != '"' && !Character.isLetterOrDigit(next)) ? "\"" : null;
            case '\'':
                return (next != '\'' && !Character.isLetterOrDigit(next)) ? "'" : null;
            default:
                return null;
        }
    }

    private static String computeNextLineIndent(CharSequence s, int newlinePos) {
        String base = getLineIndent(s, newlinePos);
        int end = newlinePos - 1;
        while (end >= 0 && (s.charAt(end) == ' ' || s.charAt(end) == '\t')) {
            end--;
        }
        if (end >= 0 && s.charAt(end) == '{') {
            return base + "  ";
        }
        return base;
    }

    private int countNewlinesBefore(CharSequence text, int endOffset) {
        int count = 0;
        int limit = Math.min(endOffset, text.length());
        for (int i = 0; i < limit; i++) {
            if (text.charAt(i) == '\n') count++;
        }
        return count;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int scrollX = getScrollX();
        int scrollY = getScrollY();
        int width = getWidth();
        int height = getHeight();
        Layout layout = getLayout();
        CharSequence text = getText();

        int activeLogicalLine = -1;
        if (layout != null && text != null) {
            int selStart = Math.max(0, Math.min(getSelectionStart(), text.length()));
            activeLogicalLine = countNewlinesBefore(text, selStart);

            int padTop = getTotalPaddingTop();
            int padLeft = getTotalPaddingLeft();
            int codeLeft = scrollX + gutterWidthPx;
            int codeRight = Math.max(scrollX + width, padLeft + layout.getWidth() + getTotalPaddingRight());
            int lineCount = layout.getLineCount();

            int firstVisible = layout.getLineForVertical(Math.max(0, scrollY - padTop));
            firstVisible = Math.max(0, firstVisible - 1);
            int firstLineStart = layout.getLineStart(firstVisible);
            int logicalLine = countNewlinesBefore(text, firstLineStart);
            boolean isFirstVisualOfLogical = (firstLineStart == 0 || text.charAt(firstLineStart - 1) == '\n');

            // 1. Background highlights: active line + diagnostic lines
            for (int i = firstVisible; i < lineCount; i++) {
                int lineTop = layout.getLineTop(i) + padTop;
                int lineBottom = layout.getLineBottom(i) + padTop;
                if (lineTop > scrollY + height) break;

                if (lineBottom >= scrollY) {
                    if (logicalLine == activeLogicalLine) {
                        canvas.drawRect(codeLeft, lineTop, codeRight, lineBottom, activeLinePaint);
                    }
                    CompilerDiagnostic.Severity sev = lineDiagnostics.get(logicalLine);
                    if (sev != null) {
                        Paint diagPaint = (sev == CompilerDiagnostic.Severity.ERROR)
                                ? errorLinePaint : warningLinePaint;
                        canvas.drawRect(codeLeft, lineTop, codeRight, lineBottom, diagPaint);
                    }
                    if (debugLine > 0 && logicalLine == debugLine - 1) {
                        canvas.drawRect(codeLeft, lineTop, codeRight, lineBottom, debugLinePaint);
                    }
                }

                int lineEnd = layout.getLineEnd(i);
                if (lineEnd > 0 && lineEnd <= text.length() && text.charAt(lineEnd - 1) == '\n') {
                    logicalLine++;
                    isFirstVisualOfLogical = true;
                } else {
                    isFirstVisualOfLogical = false;
                }
            }

            // 2. Search match highlights
            if (!searchMatches.isEmpty()) {
                int minVisOffset = layout.getLineStart(firstVisible);
                int lastVis = layout.getLineForVertical(Math.max(0, scrollY + height - padTop));
                int maxVisOffset = layout.getLineEnd(Math.min(lineCount - 1, lastVis + 1));

                for (int m = 0; m < searchMatches.size(); m++) {
                    int[] range = searchMatches.get(m);
                    int mStart = range[0];
                    int mEnd = range[1];
                    if (mEnd <= minVisOffset) continue;
                    if (mStart >= maxVisOffset) break;

                    Paint paint = (m == activeSearchMatch) ? searchActivePaint : searchMatchPaint;
                    int startLine = layout.getLineForOffset(Math.min(mStart, text.length()));
                    int endLine = layout.getLineForOffset(Math.min(Math.max(mStart, mEnd - 1), text.length()));
                    for (int ln = startLine; ln <= endLine; ln++) {
                        int segStart = Math.max(mStart, layout.getLineStart(ln));
                        int segEnd = Math.min(mEnd, layout.getLineEnd(ln));
                        if (segEnd <= segStart) continue;
                        float x1 = padLeft + layout.getPrimaryHorizontal(segStart);
                        float x2 = (segEnd == layout.getLineEnd(ln) && ln < endLine)
                                ? padLeft + layout.getLineRight(ln)
                                : padLeft + layout.getPrimaryHorizontal(segEnd);
                        if (x2 <= x1) {
                            x2 = x1 + getPaint().measureText(text, segStart, segEnd);
                        }
                        canvas.drawRect(
                                Math.min(x1, x2),
                                layout.getLineTop(ln) + padTop,
                                Math.max(x1, x2),
                                layout.getLineBottom(ln) + padTop,
                                paint);
                    }
                }
            }

            // 3. Matching bracket highlights
            drawBracketHighlight(canvas, layout, text, padLeft, padTop, matchBracketA);
            drawBracketHighlight(canvas, layout, text, padLeft, padTop, matchBracketB);
        }

        // 4. Draw text, syntax spans, and caret
        super.onDraw(canvas);

        // 5. Draw sticky gutter over scrolled code area so text never bleeds into gutter
        canvas.drawRect(scrollX, scrollY, scrollX + gutterWidthPx, scrollY + height, gutterBgPaint);
        canvas.drawLine(scrollX + gutterWidthPx, scrollY, scrollX + gutterWidthPx, scrollY + height, gutterLinePaint);

        if (layout != null && text != null) {
            int padTop = getTotalPaddingTop();
            int rightX = scrollX + gutterWidthPx - UiFactory.dp(getContext(), 6);
            int lineCount = layout.getLineCount();
            int firstVisible = layout.getLineForVertical(Math.max(0, scrollY - padTop));
            firstVisible = Math.max(0, firstVisible - 1);
            int firstLineStart = layout.getLineStart(firstVisible);
            int logicalLine = countNewlinesBefore(text, firstLineStart);
            boolean isFirstVisualOfLogical = (firstLineStart == 0 || text.charAt(firstLineStart - 1) == '\n');

            for (int i = firstVisible; i < lineCount; i++) {
                int lineTop = layout.getLineTop(i) + padTop;
                int lineBottom = layout.getLineBottom(i) + padTop;
                if (lineTop > scrollY + height) break;

                if (lineBottom >= scrollY) {
                    CompilerDiagnostic.Severity sev = lineDiagnostics.get(logicalLine);
                    if (sev != null) {
                        diagStripPaint.setColor(sev == CompilerDiagnostic.Severity.ERROR
                                ? palette.termStderr : palette.warningAccent);
                        canvas.drawRect(scrollX, lineTop, scrollX + diagBarWidthPx, lineBottom, diagStripPaint);
                    }
                    if (isFirstVisualOfLogical) {
                        Paint numPaint;
                        if (sev != null) {
                            gutterActiveTextPaint.setColor(sev == CompilerDiagnostic.Severity.ERROR
                                    ? palette.termStderr : palette.warningAccent);
                            numPaint = gutterActiveTextPaint;
                        } else if (logicalLine == activeLogicalLine) {
                            gutterActiveTextPaint.setColor(palette.activeGutterText);
                            numPaint = gutterActiveTextPaint;
                        } else {
                            numPaint = gutterTextPaint;
                        }
                        canvas.drawText(String.valueOf(logicalLine + 1), rightX, getLineBounds(i, null), numPaint);
                        if (breakpoints.contains(logicalLine + 1)) {
                            float cx = scrollX + UiFactory.dp(getContext(), 8);
                            float cy = (lineTop + lineBottom) / 2f;
                            canvas.drawCircle(cx, cy, UiFactory.dp(getContext(), 4), breakpointPaint);
                        }
                    }
                }

                int lineEnd = layout.getLineEnd(i);
                if (lineEnd > 0 && lineEnd <= text.length() && text.charAt(lineEnd - 1) == '\n') {
                    logicalLine++;
                    isFirstVisualOfLogical = true;
                } else {
                    isFirstVisualOfLogical = false;
                }
            }
        }
    }

    private void drawBracketHighlight(
            Canvas canvas, Layout layout, CharSequence text, int padLeft, int padTop, int idx) {
        if (idx < 0 || idx >= text.length()) return;
        int line = layout.getLineForOffset(idx);
        float left = padLeft + layout.getPrimaryHorizontal(idx);
        float charWidth = getPaint().measureText(text, idx, idx + 1);
        float right = left + Math.max(charWidth, 4f);
        float top = layout.getLineTop(line) + padTop;
        float bottom = layout.getLineBottom(line) + padTop;
        canvas.drawRect(left, top, right, bottom, bracketFillPaint);
        canvas.drawRect(left, top, right, bottom, bracketStrokePaint);
    }
}
