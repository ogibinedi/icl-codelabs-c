package com.icl.codelabs_c.domain.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class CompilerOptions {

    private final boolean warningsEnabled;
    private final List<String> programArgs;

    public CompilerOptions(boolean warningsEnabled, List<String> programArgs) {
        this.warningsEnabled = warningsEnabled;
        if (programArgs == null || programArgs.isEmpty()) {
            this.programArgs = Collections.emptyList();
        } else {
            this.programArgs = Collections.unmodifiableList(new ArrayList<>(programArgs));
        }
    }

    public boolean isWarningsEnabled() {
        return warningsEnabled;
    }

    public List<String> getProgramArgs() {
        return programArgs;
    }

    public static List<String> parseArgs(String raw) {
        if (raw == null) return Collections.emptyList();
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) return Collections.emptyList();

        List<String> result = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inToken = false;
        char quoteChar = 0;

        for (int i = 0; i < trimmed.length(); i++) {
            char c = trimmed.charAt(i);
            if (quoteChar != 0) {
                if (c == '\\' && quoteChar == '"' && i + 1 < trimmed.length()) {
                    char next = trimmed.charAt(i + 1);
                    if (next == '"' || next == '\\') {
                        current.append(next);
                        i++;
                        continue;
                    }
                }
                if (c == quoteChar) {
                    quoteChar = 0;
                } else {
                    current.append(c);
                }
                inToken = true;
            } else if (c == '"' || c == '\'') {
                quoteChar = c;
                inToken = true;
            } else if (Character.isWhitespace(c)) {
                if (inToken) {
                    result.add(current.toString());
                    current.setLength(0);
                    inToken = false;
                }
            } else if (c == '\\' && i + 1 < trimmed.length()) {
                current.append(trimmed.charAt(++i));
                inToken = true;
            } else {
                current.append(c);
                inToken = true;
            }
        }
        if (inToken) {
            result.add(current.toString());
        }
        return result;
    }

    public static String formatArgsForDisplay(List<String> args) {
        if (args == null || args.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < args.size(); i++) {
            if (i > 0) sb.append(' ');
            String arg = args.get(i);
            boolean needsQuote = arg.isEmpty();
            for (int j = 0; j < arg.length(); j++) {
                if (Character.isWhitespace(arg.charAt(j)) || arg.charAt(j) == '"') {
                    needsQuote = true;
                    break;
                }
            }
            if (needsQuote) {
                sb.append('"').append(arg.replace("\"", "\\\"")).append('"');
            } else {
                sb.append(arg);
            }
        }
        return sb.toString();
    }
}
