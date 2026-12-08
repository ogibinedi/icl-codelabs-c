package com.icl.codelabs_c.domain.util;

public final class CBracketMatcher {

    private static final int MAX_SCAN_LENGTH = 40000;

    private CBracketMatcher() {
    }

    public static int[] findMatchingBracket(CharSequence text, int cursorPos) {
        if (text == null || text.length() == 0 || text.length() > MAX_SCAN_LENGTH) {
            return null;
        }
        int len = text.length();
        boolean[] ignored = buildIgnoredMask(text);

        int candidate = -1;
        if (cursorPos > 0 && cursorPos <= len && isBracket(text.charAt(cursorPos - 1)) && !ignored[cursorPos - 1]) {
            candidate = cursorPos - 1;
        } else if (cursorPos >= 0 && cursorPos < len && isBracket(text.charAt(cursorPos)) && !ignored[cursorPos]) {
            candidate = cursorPos;
        }
        if (candidate < 0) return null;

        char ch = text.charAt(candidate);
        char match = counterpart(ch);
        boolean forward = isOpenBracket(ch);
        int depth = 0;

        if (forward) {
            for (int i = candidate; i < len; i++) {
                if (ignored[i]) continue;
                char cur = text.charAt(i);
                if (cur == ch) {
                    depth++;
                } else if (cur == match) {
                    depth--;
                    if (depth == 0) {
                        return new int[]{candidate, i};
                    }
                }
            }
        } else {
            for (int i = candidate; i >= 0; i--) {
                if (ignored[i]) continue;
                char cur = text.charAt(i);
                if (cur == ch) {
                    depth++;
                } else if (cur == match) {
                    depth--;
                    if (depth == 0) {
                        return new int[]{i, candidate};
                    }
                }
            }
        }
        return null;
    }

    private static boolean[] buildIgnoredMask(CharSequence text) {
        int len = text.length();
        boolean[] mask = new boolean[len];
        int state = 0; // 0=code, 1=lineComment, 2=blockComment, 3=string, 4=charLiteral
        for (int i = 0; i < len; i++) {
            char c = text.charAt(i);
            char next = (i + 1 < len) ? text.charAt(i + 1) : '\0';
            if (state == 0) {
                if (c == '/' && next == '/') {
                    mask[i] = true;
                    mask[i + 1] = true;
                    state = 1;
                    i++;
                } else if (c == '/' && next == '*') {
                    mask[i] = true;
                    mask[i + 1] = true;
                    state = 2;
                    i++;
                } else if (c == '"') {
                    mask[i] = true;
                    state = 3;
                } else if (c == '\'') {
                    mask[i] = true;
                    state = 4;
                }
            } else if (state == 1) {
                mask[i] = true;
                if (c == '\n') {
                    state = 0;
                }
            } else if (state == 2) {
                mask[i] = true;
                if (c == '*' && next == '/') {
                    mask[i + 1] = true;
                    state = 0;
                    i++;
                }
            } else if (state == 3) {
                mask[i] = true;
                if (c == '\\' && i + 1 < len) {
                    mask[i + 1] = true;
                    i++;
                } else if (c == '"' || c == '\n') {
                    state = 0;
                }
            } else if (state == 4) {
                mask[i] = true;
                if (c == '\\' && i + 1 < len) {
                    mask[i + 1] = true;
                    i++;
                } else if (c == '\'' || c == '\n') {
                    state = 0;
                }
            }
        }
        return mask;
    }

    private static boolean isBracket(char c) {
        return c == '{' || c == '}' || c == '(' || c == ')' || c == '[' || c == ']';
    }

    private static boolean isOpenBracket(char c) {
        return c == '{' || c == '(' || c == '[';
    }

    private static char counterpart(char c) {
        switch (c) {
            case '{': return '}';
            case '}': return '{';
            case '(': return ')';
            case ')': return '(';
            case '[': return ']';
            case ']': return '[';
            default: return '\0';
        }
    }
}
