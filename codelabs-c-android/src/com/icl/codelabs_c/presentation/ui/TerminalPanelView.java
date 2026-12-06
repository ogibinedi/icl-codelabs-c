package com.icl.codelabs_c.presentation.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.icl.codelabs_c.presentation.IdeContract.OutputType;
import com.icl.codelabs_c.presentation.theme.ThemePalette;

public final class TerminalPanelView extends LinearLayout {

    public interface Listener {
        void onSendInput(String line);
        void onToggleSizeRequested();
    }

    private final LinearLayout headerBar;
    private final TextView titleView;
    private final TextView statusView;
    private final TextView clearBtn;
    private final TextView toggleBtn;
    private final ScrollView outputScroll;
    private final TextView outputView;
    private final LinearLayout inputRow;
    private final TextView promptView;
    private final EditText inputField;
    private final TextView sendBtn;

    private static final int MAX_BUFFER_CHARS = 100_000;
    private static final int TRIM_TO_CHARS = 80_000;
    private static final long RENDER_INTERVAL_MS = 50L;

    private final SpannableStringBuilder buffer = new SpannableStringBuilder();
    private final Runnable renderTask = this::renderBuffer;
    private boolean renderScheduled = false;
    private ForegroundColorSpan lastSpan;
    private OutputType lastType;
    private ThemePalette palette = ThemePalette.CLASSIC_BLUE;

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

        outputScroll = new ScrollView(context);
        outputScroll.setFillViewport(true);
        outputView = new TextView(context);
        outputView.setTypeface(Typeface.MONOSPACE);
        outputView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        outputView.setPadding(
                UiFactory.dp(context, 8), UiFactory.dp(context, 6),
                UiFactory.dp(context, 8), UiFactory.dp(context, 8));
        outputView.setTextIsSelectable(true);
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
    }

    private void submitInput(Listener listener) {
        String text = inputField.getText().toString();
        inputField.setText("");
        listener.onSendInput(text);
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
    }

    public void append(String text, OutputType type) {
        int color;
        switch (type) {
            case STDERR:
                color = palette.termStderr;
                break;
            case INPUT_ECHO:
                color = palette.termInputEcho;
                break;
            case SYSTEM:
                color = palette.termSystem;
                break;
            default:
                color = palette.termStdout;
                break;
        }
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
        if (buffer.length() > MAX_BUFFER_CHARS) {
            buffer.delete(0, buffer.length() - TRIM_TO_CHARS);
        }
        scheduleRender();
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
    }
}
