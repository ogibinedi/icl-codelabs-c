package com.icl.codelabs_c.domain.util;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Mendeteksi apakah kode C membaca data dari stdin. Hasilnya dipakai untuk
 * mengaktifkan kolom input terminal hanya saat program memang meminta input.
 * Komentar dan literal string diabaikan supaya kata "scanf" di dalam teks
 * biasa tidak dianggap sebagai pemanggilan fungsi.
 */
public final class StdinDetector {

    /** Fungsi yang selalu membaca dari stdin. */
    private static final Pattern ALWAYS_STDIN = Pattern.compile(
            "(?<![A-Za-z0-9_])(?:scanf|getchar|gets)\\s*\\(");

    /** Fungsi yang membaca stdin hanya bila salah satu argumennya stdin. */
    private static final Pattern MAYBE_STDIN = Pattern.compile(
            "(?<![A-Za-z0-9_])(?:fscanf|fgets|getline|fread|fgetc|getc)\\s*\\(");

    private static final Pattern STDIN_WORD = Pattern.compile(
            "(?<![A-Za-z0-9_])stdin(?![A-Za-z0-9_])");

    private StdinDetector() {
    }

    public static boolean usesStdin(String source) {
        if (source == null || source.isEmpty()) {
            return false;
        }
        String code = SimpleLinter.mask(source);
        if (ALWAYS_STDIN.matcher(code).find()) {
            return true;
        }

        Matcher matcher = MAYBE_STDIN.matcher(code);
        while (matcher.find()) {
            int open = code.indexOf('(', matcher.start());
            int close = matchingParen(code, open);
            if (close > open
                    && STDIN_WORD.matcher(code.substring(open + 1, close)).find()) {
                return true;
            }
        }
        return false;
    }

    private static int matchingParen(String code, int open) {
        if (open < 0) {
            return -1;
        }
        int depth = 1;
        for (int i = open + 1; i < code.length(); i++) {
            char c = code.charAt(i);
            if (c == '(') {
                depth++;
            } else if (c == ')' && --depth == 0) {
                return i;
            }
        }
        return -1;
    }
}
