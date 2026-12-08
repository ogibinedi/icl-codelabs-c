package com.icl.codelabs_c.domain.util;

import com.icl.codelabs_c.domain.model.CompilerDiagnostic;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class TccDiagnosticParser {

    private static final Pattern DIAG_PATTERN =
            Pattern.compile("^(.+?):(\\d+):\\s*(error|warning):\\s*(.+)$", Pattern.CASE_INSENSITIVE);

    private TccDiagnosticParser() {
    }

    public static CompilerDiagnostic parseLine(String line) {
        if (line == null) return null;
        String cleaned = line.replace("\r", "").trim();
        if (cleaned.isEmpty() || cleaned.startsWith("In file included from")) {
            return null;
        }
        Matcher matcher = DIAG_PATTERN.matcher(cleaned);
        if (!matcher.matches()) {
            return null;
        }
        String rawPath = matcher.group(1).trim();
        if (rawPath.contains("/sysroot/") || rawPath.contains("/usr/include/")) {
            return null;
        }
        int lineNum;
        try {
            lineNum = Integer.parseInt(matcher.group(2));
        } catch (NumberFormatException e) {
            return null;
        }
        String sevStr = matcher.group(3).toLowerCase(Locale.ROOT);
        CompilerDiagnostic.Severity severity = "warning".equals(sevStr)
                ? CompilerDiagnostic.Severity.WARNING
                : CompilerDiagnostic.Severity.ERROR;
        String message = matcher.group(4).trim();
        String fileName = extractBaseName(rawPath);
        return new CompilerDiagnostic(fileName, lineNum, severity, message);
    }

    private static String extractBaseName(String path) {
        int slash = Math.max(path.lastIndexOf('/'), path.lastIndexOf('\\'));
        return slash >= 0 ? path.substring(slash + 1) : path;
    }
}
