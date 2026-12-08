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
import android.widget.EditText;

import com.icl.codelabs_c.domain.model.UndoHistory;
import com.icl.codelabs_c.presentation.theme.ThemePalette;

public final class CodeEditorView extends EditText {

    public interface EditorListener {
        void onCursorOrTextChanged(String text, int cursorPos);
        boolean shouldInterceptEnter();
        void onEnterIntercepted();
    }

    private final Paint gutterBgPaint = new Paint();
    private final Paint gutterTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gutterLinePaint = new Paint();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable highlightRunnable = this::applySyntaxHighlight;
    private final UndoHistory undoHistory = new UndoHistory();
    private final Runnable snapshotRunnable = this::recordSnapshotNow;

    private ThemePalette palette = ThemePalette.CLASSIC_BLUE;
    private EditorListener editorListener;
    private int gutterWidthPx;
    private boolean internalEdit = false;
    private boolean autoIndentPending = false;
    private int indentInsertPos = -1;
    private String indentToInsert = "";
    private int autoIndentCursorOffset = 0;
    private int interceptedEnterPos = -1;
    private int autoClosePos = -1;
    private String autoClosePair = "";

    public CodeEditorView(Context context) {
        super(context);
        init(context);
    }

    public void setEditorListener(EditorListener listener) {
        this.editorListener = listener;
    }

    private void init(Context context) {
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
        gutterLinePaint.setStrokeWidth(UiFactory.dp(context, 1));

        applyTheme(palette);
        attachWatcher();
    }

    private void attachWatcher() {
        addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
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
                scheduleHighlight();
                scheduleSnapshot();
                notifyCursorChanged();
            }
        });
    }

    @Override
    protected void onSelectionChanged(int selStart, int selEnd) {
        super.onSelectionChanged(selStart, selEnd);
        if (!internalEdit) {
            notifyCursorChanged();
        }
    }

    private void notifyCursorChanged() {
        if (editorListener == null || getText() == null) return;
        int pos = Math.max(0, getSelectionStart());
        editorListener.onCursorOrTextChanged(getText().toString(), pos);
    }

    public void setEditorFontSize(float sp) {
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        float gutterSp = Math.max(9f, sp - 2f);
        gutterTextPaint.setTextSize(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP, gutterSp, getResources().getDisplayMetrics()));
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
        undoHistory.reset(content, 0);
        applySyntaxHighlight();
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
        applySyntaxHighlight();
        notifyCursorChanged();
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
        gutterLinePaint.setColor(p.gutterDivider);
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
        scheduleHighlight();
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

    @Override
    protected void onDraw(Canvas canvas) {
        int scrollX = getScrollX();
        int scrollY = getScrollY();
        int height = getHeight();

        canvas.drawRect(scrollX, scrollY, scrollX + gutterWidthPx, scrollY + height, gutterBgPaint);
        canvas.drawLine(scrollX + gutterWidthPx, scrollY, scrollX + gutterWidthPx, scrollY + height, gutterLinePaint);

        if (getLayout() != null) {
            int padTop = getTotalPaddingTop();
            int rightX = scrollX + gutterWidthPx - UiFactory.dp(getContext(), 6);
            int lineCount = getLineCount();
            for (int i = 0; i < lineCount; i++) {
                int lineTop = getLayout().getLineTop(i) + padTop;
                int lineBottom = getLayout().getLineBottom(i) + padTop;
                if (lineBottom < scrollY) continue;
                if (lineTop > scrollY + height) break;
                canvas.drawText(String.valueOf(i + 1), rightX, getLineBounds(i, null), gutterTextPaint);
            }
        }
        super.onDraw(canvas);
    }
}
