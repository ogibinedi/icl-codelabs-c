package com.icl.codelabs_c.domain.util;

public final class CCodeFormatter {

    public static final class ToggleResult {
        public final String text;
        public final int newSelStart;
        public final int newSelEnd;

        public ToggleResult(String text, int newSelStart, int newSelEnd) {
            this.text = text;
            this.newSelStart = newSelStart;
            this.newSelEnd = newSelEnd;
        }
    }

    private CCodeFormatter() {
    }

    public static String format(String source) {
        if (source == null || source.isEmpty()) return "";
        String normalized = source.replace("\r\n", "\n").replace('\r', '\n');
        String[] lines = normalized.split("\n", -1);
        int lineCount = lines.length;
        if (lineCount > 0 && lines[lineCount - 1].isEmpty()) {
            lineCount--;
        }
        if (lineCount == 0) return "";

        StringBuilder out = new StringBuilder(normalized.length() + 32);
        int depth = 0;
        boolean inBlockComment = false;

        for (int i = 0; i < lineCount; i++) {
            String raw = lines[i];
            String trimmed = trimSpaces(raw);
            if (trimmed.isEmpty()) {
                out.append('\n');
                continue;
            }

            int leadingClosings = countLeadingClosings(trimmed, inBlockComment);
            int lineIndent = Math.max(0, depth - leadingClosings);

            if (!inBlockComment && trimmed.startsWith("#")) {
                lineIndent = 0;
            } else if (!inBlockComment && isSwitchLabel(trimmed) && lineIndent > 0) {
                lineIndent--;
            }

            appendIndent(out, lineIndent);
            out.append(trimmed).append('\n');

            boolean[] blockState = {inBlockComment};
            int delta = countBraceDelta(trimmed, blockState);
            inBlockComment = blockState[0];
            depth = Math.max(0, depth + delta);
        }
        return out.toString();
    }

    public static ToggleResult toggleLineComment(String source, int selStart, int selEnd) {
        if (source == null) {
            return new ToggleResult("", 0, 0);
        }
        int len = source.length();
        int safeStart = Math.max(0, Math.min(selStart, len));
        int safeEnd = Math.max(0, Math.min(selEnd, len));
        int minSel = Math.min(safeStart, safeEnd);
        int maxSel = Math.max(safeStart, safeEnd);

        int blockStart = minSel;
        while (blockStart > 0 && source.charAt(blockStart - 1) != '\n') {
            blockStart--;
        }
        int adjustedMax = maxSel;
        if (maxSel > minSel && maxSel > 0 && source.charAt(maxSel - 1) == '\n') {
            adjustedMax--;
        }
        int blockEnd = adjustedMax;
        while (blockEnd < len && source.charAt(blockEnd) != '\n') {
            blockEnd++;
        }

        String slice = source.substring(blockStart, blockEnd);
        String[] lines = slice.split("\n", -1);

        boolean hasNonEmpty = false;
        boolean allCommented = true;
        int minIndent = Integer.MAX_VALUE;

        for (String line : lines) {
            int indent = leadingWhitespaceLength(line);
            if (indent >= line.length()) continue;
            hasNonEmpty = true;
            if (indent < minIndent) minIndent = indent;
            if (!line.startsWith("//", indent)) {
                allCommented = false;
            }
        }

        if (!hasNonEmpty) {
            String inserted = "// ";
            String newText = source.substring(0, minSel) + inserted + source.substring(maxSel);
            int pos = minSel + inserted.length();
            return new ToggleResult(newText, pos, pos);
        }

        boolean uncomment = allCommented;
        StringBuilder replaced = new StringBuilder(slice.length() + lines.length * 3);
        int deltaStart = 0;
        int deltaEnd = 0;
        int runningOffset = blockStart;

        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            int lineStartInSource = runningOffset;
            int indent = leadingWhitespaceLength(line);
            String updatedLine;
            int lineDelta = 0;

            if (indent >= line.length()) {
                updatedLine = line;
            } else if (uncomment) {
                int removeLen = line.startsWith("// ", indent) ? 3 : 2;
                updatedLine = line.substring(0, indent) + line.substring(indent + removeLen);
                lineDelta = -removeLen;
                if (lineStartInSource + indent < minSel) {
                    deltaStart += lineDelta;
                }
                if (lineStartInSource + indent < maxSel) {
                    deltaEnd += lineDelta;
                }
            } else {
                int insertCol = Math.min(minIndent, line.length());
                updatedLine = line.substring(0, insertCol) + "// " + line.substring(insertCol);
                lineDelta = 3;
                if (lineStartInSource + insertCol <= minSel) {
                    deltaStart += lineDelta;
                }
                if (lineStartInSource + insertCol <= maxSel) {
                    deltaEnd += lineDelta;
                }
            }
            if (i > 0) replaced.append('\n');
            replaced.append(updatedLine);
            runningOffset += line.length() + 1;
        }

        String newText = source.substring(0, blockStart) + replaced + source.substring(blockEnd);
        int newStart = Math.max(0, Math.min(newText.length(), minSel + deltaStart));
        int newEnd = Math.max(newStart, Math.min(newText.length(), maxSel + deltaEnd));
        return new ToggleResult(newText, newStart, newEnd);
    }

    private static int leadingWhitespaceLength(String line) {
        int i = 0;
        while (i < line.length() && (line.charAt(i) == ' ' || line.charAt(i) == '\t')) {
            i++;
        }
        return i;
    }

    private static String trimSpaces(String line) {
        int start = 0;
        int end = line.length();
        while (start < end && (line.charAt(start) == ' ' || line.charAt(start) == '\t')) {
            start++;
        }
        while (end > start && (line.charAt(end - 1) == ' ' || line.charAt(end - 1) == '\t')) {
            end--;
        }
        return line.substring(start, end);
    }

    private static void appendIndent(StringBuilder sb, int level) {
        for (int i = 0; i < level; i++) {
            sb.append("  ");
        }
    }

    private static int countLeadingClosings(String trimmed, boolean inBlockComment) {
        if (inBlockComment) return 0;
        int count = 0;
        for (int i = 0; i < trimmed.length(); i++) {
            char c = trimmed.charAt(i);
            if (c == '}') {
                count++;
            } else if (c != ' ' && c != '\t') {
                break;
            }
        }
        return count;
    }

    private static boolean isSwitchLabel(String trimmed) {
        if (trimmed.startsWith("case ") || trimmed.startsWith("case\t") || trimmed.startsWith("case(")) {
            return trimmed.contains(":");
        }
        return trimmed.startsWith("default:") || trimmed.startsWith("default ") && trimmed.contains(":");
    }

    private static int countBraceDelta(String line, boolean[] blockState) {
        boolean inBlockComment = blockState[0];
        boolean inString = false;
        boolean inChar = false;
        int delta = 0;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            char next = (i + 1 < line.length()) ? line.charAt(i + 1) : '\0';

            if (inBlockComment) {
                if (c == '*' && next == '/') {
                    inBlockComment = false;
                    i++;
                }
                continue;
            }
            if (inString) {
                if (c == '\\' && i + 1 < line.length()) {
                    i++;
                } else if (c == '"') {
                    inString = false;
                }
                continue;
            }
            if (inChar) {
                if (c == '\\' && i + 1 < line.length()) {
                    i++;
                } else if (c == '\'') {
                    inChar = false;
                }
                continue;
            }

            if (c == '/' && next == '/') {
                break;
            } else if (c == '/' && next == '*') {
                inBlockComment = true;
                i++;
            } else if (c == '"') {
                inString = true;
            } else if (c == '\'') {
                inChar = true;
            } else if (c == '{') {
                delta++;
            } else if (c == '}') {
                delta--;
            }
        }
        blockState[0] = inBlockComment;
        return delta;
    }
}
