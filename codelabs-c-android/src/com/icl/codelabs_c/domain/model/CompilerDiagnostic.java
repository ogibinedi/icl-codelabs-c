package com.icl.codelabs_c.domain.model;

import java.util.Objects;

public final class CompilerDiagnostic {

    public enum Severity {
        ERROR,
        WARNING
    }

    private final String fileName;
    private final int line;
    private final Severity severity;
    private final String message;

    public CompilerDiagnostic(String fileName, int line, Severity severity, String message) {
        this.fileName = fileName == null ? "" : fileName;
        this.line = Math.max(1, line);
        this.severity = severity == null ? Severity.ERROR : severity;
        this.message = message == null ? "" : message;
    }

    public String getFileName() {
        return fileName;
    }

    public int getLine() {
        return line;
    }

    public Severity getSeverity() {
        return severity;
    }

    public String getMessage() {
        return message;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CompilerDiagnostic)) return false;
        CompilerDiagnostic that = (CompilerDiagnostic) o;
        return line == that.line
                && fileName.equals(that.fileName)
                && severity == that.severity
                && message.equals(that.message);
    }

    @Override
    public int hashCode() {
        return Objects.hash(fileName, line, severity, message);
    }

    @Override
    public String toString() {
        return fileName + ":" + line + ": " + severity.name().toLowerCase() + ": " + message;
    }
}
