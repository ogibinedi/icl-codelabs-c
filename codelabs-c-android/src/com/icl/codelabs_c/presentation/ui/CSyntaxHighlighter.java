package com.icl.codelabs_c.presentation.ui;

import android.text.Editable;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;

import com.icl.codelabs_c.presentation.theme.ThemePalette;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class CSyntaxHighlighter {

    private static final int MAX_HIGHLIGHT_LENGTH = 40000;

    private static final Pattern PATTERN_NUMBERS = Pattern.compile(
            "\\b(0[xX][0-9a-fA-F]+|\\d+(\\.\\d+)?([eE][+-]?\\d+)?[fFuUlL]*)\\b");
    private static final Pattern PATTERN_FUNCTIONS = Pattern.compile(
            "\\b([a-zA-Z_][a-zA-Z0-9_]*)(?=\\s*\\()");
    private static final Pattern PATTERN_TYPES = Pattern.compile(
            "\\b(void|char|short|int|long|float|double|signed|unsigned|bool|_Bool|size_t|" +
            "ssize_t|int8_t|int16_t|int32_t|int64_t|uint8_t|uint16_t|uint32_t|uint64_t|FILE|NULL)\\b");
    private static final Pattern PATTERN_KEYWORDS = Pattern.compile(
            "\\b(auto|break|case|const|continue|default|do|else|enum|extern|for|goto|if|" +
            "inline|register|restrict|return|sizeof|static|struct|switch|typedef|union|" +
            "volatile|while)\\b");
    private static final Pattern PATTERN_PREPROC = Pattern.compile(
            "(?m)^[ \\t]*#[ \\t]*[a-zA-Z_]+[^\\n]*");
    private static final Pattern PATTERN_STRINGS = Pattern.compile(
            "\"([^\"\\\\]|\\\\.)*\"|'([^'\\\\]|\\\\.)*'");
    private static final Pattern PATTERN_COMMENTS = Pattern.compile(
            "//[^\\n]*|/\\*(.|\\R)*?\\*/");

    private CSyntaxHighlighter() {
    }

    public static void highlight(Editable editable, ThemePalette palette) {
        if (editable == null) return;
        for (ForegroundColorSpan span : editable.getSpans(0, editable.length(), ForegroundColorSpan.class)) {
            editable.removeSpan(span);
        }
        String text = editable.toString();
        if (text.isEmpty() || text.length() > MAX_HIGHLIGHT_LENGTH) return;

        applyPattern(editable, text, PATTERN_FUNCTIONS, palette.synFunction);
        applyPattern(editable, text, PATTERN_NUMBERS, palette.synNumber);
        applyPattern(editable, text, PATTERN_TYPES, palette.synType);
        applyPattern(editable, text, PATTERN_KEYWORDS, palette.synKeyword);
        applyPattern(editable, text, PATTERN_PREPROC, palette.synPreproc);
        applyPattern(editable, text, PATTERN_STRINGS, palette.synString);
        applyPattern(editable, text, PATTERN_COMMENTS, palette.synComment);
    }

    private static void applyPattern(Editable editable, String text, Pattern pattern, int color) {
        Matcher matcher = pattern.matcher(text);
        while (matcher.find()) {
            editable.setSpan(
                    new ForegroundColorSpan(color),
                    matcher.start(),
                    matcher.end(),
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
    }
}
