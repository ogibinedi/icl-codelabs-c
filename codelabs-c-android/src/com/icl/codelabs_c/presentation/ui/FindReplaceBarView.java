package com.icl.codelabs_c.presentation.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.icl.codelabs_c.presentation.theme.ThemePalette;

public final class FindReplaceBarView extends LinearLayout {

    public interface Listener {
        void onQueryChanged(String query, boolean caseSensitive);
        void onFindNext();
        void onFindPrev();
        void onReplaceCurrent(String replacement);
        void onReplaceAll(String query, String replacement, boolean caseSensitive);
        void onCloseRequested();
    }

    private final EditText findInput;
    private final TextView matchCountView;
    private final TextView prevBtn;
    private final TextView nextBtn;
    private final TextView caseBtn;
    private final TextView closeBtn;

    private final EditText replaceInput;
    private final TextView replaceBtn;
    private final TextView replaceAllBtn;

    private final Listener listener;
    private ThemePalette palette = ThemePalette.CLASSIC_BLUE;
    private boolean caseSensitive = false;

    public FindReplaceBarView(Context context, Listener listener) {
        super(context);
        this.listener = listener;
        setOrientation(VERTICAL);
        setVisibility(GONE);
        int padH = UiFactory.dp(context, 6);
        int padV = UiFactory.dp(context, 4);
        setPadding(padH, padV, padH, padV);

        LinearLayout findRow = new LinearLayout(context);
        findRow.setOrientation(HORIZONTAL);
        findRow.setGravity(Gravity.CENTER_VERTICAL);

        findInput = createInput(context, "Cari...");
        findInput.setImeOptions(EditorInfo.IME_ACTION_NEXT);
        findInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                listener.onQueryChanged(s.toString(), caseSensitive);
            }
        });
        findInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_NEXT || actionId == EditorInfo.IME_ACTION_SEARCH
                    || (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER
                    && event.getAction() == KeyEvent.ACTION_DOWN)) {
                listener.onFindNext();
                return true;
            }
            return false;
        });
        findRow.addView(findInput, UiFactory.weightedHorizontal(1.0f));

        matchCountView = new TextView(context);
        matchCountView.setText("0/0");
        matchCountView.setTypeface(Typeface.MONOSPACE);
        matchCountView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
        matchCountView.setPadding(UiFactory.dp(context, 6), 0, UiFactory.dp(context, 6), 0);
        findRow.addView(matchCountView);

        prevBtn = UiFactory.createMonoButton(context, "▲", 12f, 8, 4);
        prevBtn.setOnClickListener(v -> listener.onFindPrev());
        findRow.addView(prevBtn, UiFactory.wrapWithRightMargin(context, 4));

        nextBtn = UiFactory.createMonoButton(context, "▼", 12f, 8, 4);
        nextBtn.setOnClickListener(v -> listener.onFindNext());
        findRow.addView(nextBtn, UiFactory.wrapWithRightMargin(context, 4));

        caseBtn = UiFactory.createMonoButton(context, "Aa", 12f, 8, 4);
        caseBtn.setOnClickListener(v -> {
            caseSensitive = !caseSensitive;
            refreshCaseBtnStyle();
            listener.onQueryChanged(getQuery(), caseSensitive);
        });
        findRow.addView(caseBtn, UiFactory.wrapWithRightMargin(context, 4));

        closeBtn = UiFactory.createMonoButton(context, "✕", 12f, 8, 4);
        closeBtn.setOnClickListener(v -> listener.onCloseRequested());
        findRow.addView(closeBtn);

        addView(findRow, UiFactory.matchWrap());

        LinearLayout replaceRow = new LinearLayout(context);
        replaceRow.setOrientation(HORIZONTAL);
        replaceRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams replaceRowLp = UiFactory.matchWrap();
        replaceRowLp.topMargin = UiFactory.dp(context, 4);

        replaceInput = createInput(context, "Ganti dengan...");
        replaceInput.setImeOptions(EditorInfo.IME_ACTION_DONE);
        replaceRow.addView(replaceInput, UiFactory.weightedHorizontal(1.0f));

        replaceBtn = UiFactory.createMonoButton(context, "Ganti", 12f, 8, 4);
        replaceBtn.setOnClickListener(v -> listener.onReplaceCurrent(replaceInput.getText().toString()));
        LinearLayout.LayoutParams rLp = UiFactory.wrapWithRightMargin(context, 4);
        rLp.leftMargin = UiFactory.dp(context, 6);
        replaceRow.addView(replaceBtn, rLp);

        replaceAllBtn = UiFactory.createMonoButton(context, "Semua", 12f, 8, 4);
        replaceAllBtn.setOnClickListener(v -> listener.onReplaceAll(
                getQuery(), replaceInput.getText().toString(), caseSensitive));
        replaceRow.addView(replaceAllBtn);

        addView(replaceRow, replaceRowLp);
    }

    private EditText createInput(Context context, String hint) {
        EditText et = new EditText(context);
        et.setTypeface(Typeface.MONOSPACE);
        et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        et.setSingleLine(true);
        et.setHint(hint);
        et.setPadding(
                UiFactory.dp(context, 6), UiFactory.dp(context, 4),
                UiFactory.dp(context, 6), UiFactory.dp(context, 4));
        return et;
    }

    public void open(String initialQuery) {
        setVisibility(VISIBLE);
        if (initialQuery != null && !initialQuery.isEmpty() && !initialQuery.contains("\n")) {
            findInput.setText(initialQuery);
            findInput.setSelection(initialQuery.length());
        } else {
            listener.onQueryChanged(getQuery(), caseSensitive);
        }
        findInput.requestFocus();
    }

    public void close() {
        setVisibility(GONE);
    }

    public boolean isOpen() {
        return getVisibility() == VISIBLE;
    }

    public String getQuery() {
        return findInput.getText().toString();
    }

    public boolean isCaseSensitive() {
        return caseSensitive;
    }

    public void setMatchStatus(int currentOneBased, int total) {
        if (total <= 0) {
            matchCountView.setText("0/0");
        } else {
            matchCountView.setText(currentOneBased + "/" + total);
        }
    }

    public void applyTheme(ThemePalette p) {
        this.palette = p;
        setBackgroundColor(p.topBarBg);
        findInput.setBackgroundColor(p.termInputBg);
        findInput.setTextColor(p.termInputText);
        findInput.setHintTextColor(p.termInputHint);
        replaceInput.setBackgroundColor(p.termInputBg);
        replaceInput.setTextColor(p.termInputText);
        replaceInput.setHintTextColor(p.termInputHint);
        matchCountView.setTextColor(p.topBarBtnText);

        styleBtn(prevBtn, p);
        styleBtn(nextBtn, p);
        styleBtn(closeBtn, p);
        styleBtn(replaceBtn, p);
        styleBtn(replaceAllBtn, p);
        refreshCaseBtnStyle();
    }

    private void refreshCaseBtnStyle() {
        if (caseSensitive) {
            caseBtn.setBackgroundColor(palette.runBtnBg);
            caseBtn.setTextColor(palette.runBtnText);
        } else {
            styleBtn(caseBtn, palette);
        }
    }

    private static void styleBtn(TextView btn, ThemePalette p) {
        btn.setBackgroundColor(p.topBarBtnBg);
        btn.setTextColor(p.topBarBtnText);
    }
}
