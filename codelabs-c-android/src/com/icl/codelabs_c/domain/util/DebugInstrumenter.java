package com.icl.codelabs_c.domain.util;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Menyisipkan kode "pause" ke source C untuk debugger sederhana.
 *
 * TinyCC tidak punya debug info, jadi tiap baris breakpoint diberi prefix:
 * cetak penanda ke stderr, flush stdout, lalu tunggu satu byte dari stdin.
 * Prefix ditulis pada baris yang sama supaya nomor baris source tidak bergeser,
 * dan header tambahan dikompensasi dengan direktif #line.
 */
public final class DebugInstrumenter {

    private static final int KIND_INIT = 0;
    private static final int KIND_FUNCTION = 1;
    private static final int KIND_EXEC = 2;
    private static final int KIND_STRUCT = 3;
    private static final Pattern AGGREGATE = Pattern.compile("\\b(?:struct|union|enum)\\b");

    private DebugInstrumenter() {
    }

    public static String instrument(String fileName, String source, Set<Integer> breakpoints) {
        String rawSource = source == null ? "" : source;
        String[] lines = rawSource.split("\n", -1);
        String masked = SimpleLinter.mask(rawSource);
        String[] maskedLines = masked.split("\n", -1);
        boolean[] executable = executableAtLineStart(masked);
        StringBuilder out = new StringBuilder(rawSource.length() + 256);
        out.append("#include <stdio.h>\n");
        out.append("#line 1 \"").append(safeFileName(fileName)).append("\"\n");
        for (int i = 0; i < lines.length; i++) {
            int lineNo = i + 1;
            String line = lines[i];
            String safeLine = i < maskedLines.length ? maskedLines[i] : "";
            boolean inFunction = i < executable.length && executable[i];
            if (breakpoints != null && breakpoints.contains(lineNo)
                    && inFunction && isSafeBreakpoint(safeLine)) {
                out.append("{ fprintf(stderr, \"[DBG] baris ")
                        .append(lineNo)
                        .append(" | tekan Lanjut...\\n\"); fflush(stdout); getchar(); } ");
            }
            out.append(line).append('\n');
        }
        return out.toString();
    }

    public static boolean isSafeBreakpointLine(String source, int oneBasedLine) {
        if (source == null || oneBasedLine < 1) return false;
        String masked = SimpleLinter.mask(source);
        String[] maskedLines = masked.split("\n", -1);
        if (oneBasedLine > maskedLines.length) return false;
        boolean[] executable = executableAtLineStart(masked);
        if (oneBasedLine > executable.length || !executable[oneBasedLine - 1]) {
            return false;
        }
        return isSafeBreakpoint(maskedLines[oneBasedLine - 1]);
    }

    /**
     * Breakpoint hanya aman di baris pernyataan yang diakhiri ';' dan tidak
     * diawali lanjutan kontrol seperti else/case/while.
     */
    public static boolean isSafeBreakpoint(String line) {
        if (line == null) return false;
        String trimmed = line.trim();
        if (trimmed.isEmpty() || trimmed.startsWith("#")) return false;
        if (!trimmed.endsWith(";")) return false;
        if (trimmed.startsWith("else") || trimmed.startsWith("case ")
                || trimmed.startsWith("default") || trimmed.startsWith("while")
                || trimmed.startsWith("}")) {
            return false;
        }
        return true;
    }

    /**
     * Menandai baris yang berada di dalam badan fungsi (bukan file scope,
     * struct/union/enum, atau initializer global). Dipakai agar prefix pause
     * tidak disisipkan di tempat yang bukan statement.
     */
    private static boolean[] executableAtLineStart(String masked) {
        String scan = stripPreprocessor(masked);
        int lineCount = 1;
        for (int i = 0; i < scan.length(); i++) {
            if (scan.charAt(i) == '\n') lineCount++;
        }
        boolean[] result = new boolean[lineCount];
        Deque<Integer> stack = new ArrayDeque<>();
        StringBuilder segment = new StringBuilder();
        int line = 0;
        result[0] = isExecutable(stack);

        for (int i = 0; i < scan.length(); i++) {
            char c = scan.charAt(i);
            if (c == '\n') {
                line++;
                if (line < result.length) {
                    result[line] = isExecutable(stack);
                }
            } else if (c == '{') {
                stack.push(classify(segment, stack.isEmpty()));
                segment.setLength(0);
            } else if (c == '}') {
                if (!stack.isEmpty()) stack.pop();
                segment.setLength(0);
            } else if (c == ';') {
                segment.setLength(0);
            } else {
                segment.append(c);
            }
        }
        return result;
    }

    private static String stripPreprocessor(String masked) {
        char[] chars = masked.toCharArray();
        int i = 0;
        int n = chars.length;
        while (i < n) {
            int lineStart = i;
            int lineEnd = masked.indexOf('\n', i);
            if (lineEnd < 0) lineEnd = n;
            int first = lineStart;
            while (first < lineEnd && Character.isWhitespace(chars[first])) first++;
            if (first < lineEnd && chars[first] == '#') {
                for (int k = lineStart; k < lineEnd; k++) {
                    chars[k] = ' ';
                }
            }
            i = lineEnd + 1;
        }
        return new String(chars);
    }

    private static int classify(CharSequence segment, boolean atTopLevel) {
        String text = segment.toString().trim();
        if (text.endsWith(")")) {
            return atTopLevel ? KIND_FUNCTION : KIND_EXEC;
        }
        if (AGGREGATE.matcher(text).find()) {
            return KIND_STRUCT;
        }
        if (atTopLevel) {
            return KIND_INIT;
        }
        return KIND_EXEC;
    }

    private static boolean isExecutable(Deque<Integer> stack) {
        boolean executable = false;
        for (int kind : stack) {
            if (kind == KIND_STRUCT) return false;
            if (kind == KIND_FUNCTION || kind == KIND_EXEC) executable = true;
        }
        return executable;
    }

    private static String safeFileName(String fileName) {
        if (fileName == null || fileName.isEmpty()) return "main.c";
        return fileName.replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}
