package com.icl.codelabs_c.domain.util;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Mencari definisi fungsi C untuk fitur Outline / quick jump.
 * Hanya mengenali fungsi yang body-nya diawali '{' dan mengabaikan komentar,
 * string, serta prototype (yang diakhiri ';').
 */
public final class CFunctionOutline {

    public static final class Entry {
        private final String name;
        private final int line;

        Entry(String name, int line) {
            this.name = name;
            this.line = line;
        }

        public String getName() {
            return name;
        }

        public int getLine() {
            return line;
        }
    }

    private static final Pattern FUNCTION = Pattern.compile(
            "(?m)^[ \\t]*(?:(?:static|inline|extern|const|volatile|unsigned|signed"
            + "|struct\\s+[A-Za-z_]\\w*|enum\\s+[A-Za-z_]\\w*|union\\s+[A-Za-z_]\\w*"
            + "|[A-Za-z_]\\w*)[ \\t*]+)+[ \\t*]*"
            + "([A-Za-z_]\\w*)[ \\t]*\\(([^;{}]*)\\)[ \\t\\r\\n]*\\{");

    private static final Pattern IMPLICIT_MAIN = Pattern.compile(
            "(?m)^[ \\t]*(main)[ \\t]*\\(([^;{}]*)\\)[ \\t\\r\\n]*\\{");

    private static final Pattern CONTROL_WORDS = Pattern.compile(
            "\\b(?:if|else|for|while|switch|case|do|return|sizeof|break|continue|goto)\\b");

    private static final Set<String> KEYWORDS = new HashSet<>(java.util.Arrays.asList(
            "if", "else", "for", "while", "switch", "case", "do", "return", "sizeof",
            "break", "continue", "goto"));

    private CFunctionOutline() {
    }

    public static List<Entry> find(String source) {
        List<Entry> entries = new ArrayList<>();
        if (source == null || source.isEmpty()) {
            return entries;
        }
        String code = SimpleLinter.mask(source);
        Set<String> seen = new HashSet<>();

        Matcher matcher = FUNCTION.matcher(code);
        while (matcher.find()) {
            String name = matcher.group(1);
            if (KEYWORDS.contains(name)) continue;
            int lineStart = code.lastIndexOf('\n', matcher.start(1)) + 1;
            String prefix = code.substring(lineStart, matcher.start(1));
            if (CONTROL_WORDS.matcher(prefix).find()) continue;
            add(entries, seen, name, lineOf(code, matcher.start(1)));
        }

        Matcher mainMatcher = IMPLICIT_MAIN.matcher(code);
        while (mainMatcher.find()) {
            add(entries, seen, "main", lineOf(code, mainMatcher.start(1)));
        }

        entries.sort((a, b) -> Integer.compare(a.line, b.line));
        return entries;
    }

    private static void add(List<Entry> entries, Set<String> seen, String name, int line) {
        String key = name + "@" + line;
        if (seen.add(key)) {
            entries.add(new Entry(name, line));
        }
    }

    private static int lineOf(String text, int position) {
        int line = 1;
        for (int i = 0; i < position && i < text.length(); i++) {
            if (text.charAt(i) == '\n') line++;
        }
        return line;
    }
}
