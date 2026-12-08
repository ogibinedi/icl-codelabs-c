package com.icl.codelabs_c.data;

import com.icl.codelabs_c.domain.model.CompletionItem;
import com.icl.codelabs_c.domain.port.AutoCompleteEngine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class CAutoCompleteEngine implements AutoCompleteEngine {

    private static final int MAX_RESULTS = 12;
    private static final Pattern IDENTIFIER_PATTERN = Pattern.compile("\\b([a-zA-Z_][a-zA-Z0-9_]{2,})\\b");

    private static final List<CompletionItem> STATIC_ITEMS = buildStaticCatalog();
    private volatile List<String> workspaceHeaders = Collections.emptyList();

    public void setWorkspaceHeaders(List<String> fileNames) {
        if (fileNames == null || fileNames.isEmpty()) {
            this.workspaceHeaders = Collections.emptyList();
            return;
        }
        List<String> headers = new ArrayList<>();
        for (String name : fileNames) {
            if (name != null && name.endsWith(".h")) {
                headers.add(name);
            }
        }
        this.workspaceHeaders = headers;
    }

    @Override
    public int findTokenStart(String source, int cursorPosition) {
        if (source == null || cursorPosition <= 0) return 0;
        int pos = Math.min(cursorPosition, source.length());
        int start = pos;
        while (start > 0 && isTokenChar(source.charAt(start - 1))) {
            start--;
        }
        return start;
    }

    @Override
    public List<CompletionItem> suggest(String source, int cursorPosition) {
        if (source == null || cursorPosition <= 0 || cursorPosition > source.length()) {
            return Collections.emptyList();
        }
        int start = findTokenStart(source, cursorPosition);
        String prefix = source.substring(start, cursorPosition);
        if (prefix.isEmpty() || (prefix.length() == 1 && prefix.charAt(0) != '#')) {
            return Collections.emptyList();
        }

        String lowerPrefix = prefix.toLowerCase(Locale.ROOT);
        List<CompletionItem> exactPrefix = new ArrayList<>();
        List<CompletionItem> caseInsensitive = new ArrayList<>();
        Set<String> seenLabels = new LinkedHashSet<>();

        for (CompletionItem item : STATIC_ITEMS) {
            String label = item.getLabel();
            if (label.equals(prefix)) continue;
            if (label.startsWith(prefix)) {
                exactPrefix.add(item);
                seenLabels.add(label);
            } else if (label.toLowerCase(Locale.ROOT).startsWith(lowerPrefix)) {
                caseInsensitive.add(item);
                seenLabels.add(label);
            }
        }

        if (prefix.charAt(0) != '#') {
            collectDocumentIdentifiers(source, prefix, lowerPrefix, seenLabels, exactPrefix, caseInsensitive);
        } else {
            for (String header : workspaceHeaders) {
                String directive = "#include \"" + header + "\"";
                if (directive.equals(prefix) || seenLabels.contains(directive)) continue;
                if (directive.startsWith(prefix)) {
                    exactPrefix.add(new CompletionItem(directive, directive, "hdr", 0));
                    seenLabels.add(directive);
                } else if (directive.toLowerCase(Locale.ROOT).startsWith(lowerPrefix)) {
                    caseInsensitive.add(new CompletionItem(directive, directive, "hdr", 0));
                    seenLabels.add(directive);
                }
            }
        }

        List<CompletionItem> result = new ArrayList<>(MAX_RESULTS);
        for (CompletionItem item : exactPrefix) {
            if (result.size() >= MAX_RESULTS) break;
            result.add(item);
        }
        for (CompletionItem item : caseInsensitive) {
            if (result.size() >= MAX_RESULTS) break;
            result.add(item);
        }
        return result;
    }

    private static void collectDocumentIdentifiers(
            String source,
            String prefix,
            String lowerPrefix,
            Set<String> seenLabels,
            List<CompletionItem> exactPrefix,
            List<CompletionItem> caseInsensitive) {
        Matcher matcher = IDENTIFIER_PATTERN.matcher(source);
        while (matcher.find()) {
            String id = matcher.group(1);
            if (id.equals(prefix) || seenLabels.contains(id)) continue;
            if (id.startsWith(prefix)) {
                exactPrefix.add(new CompletionItem(id, id, "var", 0));
                seenLabels.add(id);
            } else if (id.toLowerCase(Locale.ROOT).startsWith(lowerPrefix)) {
                caseInsensitive.add(new CompletionItem(id, id, "var", 0));
                seenLabels.add(id);
            }
        }
    }

    private static boolean isTokenChar(char c) {
        return Character.isLetterOrDigit(c) || c == '_' || c == '#';
    }

    private static List<CompletionItem> buildStaticCatalog() {
        List<CompletionItem> items = new ArrayList<>();

        // Preprocessor directives
        add(items, "#include <stdio.h>", "#include <stdio.h>", "pp", 0);
        add(items, "#include <stdlib.h>", "#include <stdlib.h>", "pp", 0);
        add(items, "#include <string.h>", "#include <string.h>", "pp", 0);
        add(items, "#include <math.h>", "#include <math.h>", "pp", 0);
        add(items, "#include <stdbool.h>", "#include <stdbool.h>", "pp", 0);
        add(items, "#include <ctype.h>", "#include <ctype.h>", "pp", 0);
        add(items, "#include <time.h>", "#include <time.h>", "pp", 0);
        add(items, "#define", "#define ", "pp", 0);
        add(items, "#ifdef", "#ifdef ", "pp", 0);
        add(items, "#ifndef", "#ifndef ", "pp", 0);
        add(items, "#endif", "#endif", "pp", 0);

        // Common C functions (cursor placed inside parentheses)
        String[] funcs = {
                "printf", "scanf", "fgets", "puts", "putchar", "getchar",
                "sprintf", "snprintf", "fprintf", "fscanf", "fopen", "fclose",
                "malloc", "calloc", "realloc", "free",
                "strlen", "strcpy", "strncpy", "strcmp", "strcat", "memset", "memcpy",
                "atoi", "atof", "abs", "sqrt", "pow", "fabs", "sin", "cos", "rand", "srand",
                "sizeof"
        };
        for (String fn : funcs) {
            add(items, fn + "()", fn + "()", "fn", 1);
        }

        // Control & storage keywords
        String[] keywords = {
                "return", "if", "else", "for", "while", "do", "switch", "case", "default",
                "break", "continue", "struct", "typedef", "enum", "union", "const", "static",
                "extern", "inline", "volatile", "goto"
        };
        for (String kw : keywords) {
            add(items, kw, kw, "kw", 0);
        }

        // Types & constants
        String[] types = {
                "int", "char", "float", "double", "void", "long", "short",
                "unsigned", "signed", "bool", "size_t", "FILE", "NULL", "true", "false"
        };
        for (String t : types) {
            add(items, t, t, "type", 0);
        }

        return Collections.unmodifiableList(items);
    }

    private static void add(List<CompletionItem> list, String label, String insert, String kind, int backOffset) {
        list.add(new CompletionItem(label, insert, kind, backOffset));
    }
}
