package com.icl.codelabs_c.domain.util;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Linter ringan berbasis teks. TinyCC tidak punya peringatan "variabel tidak
 * dipakai" atau "dibaca sebelum diisi", jadi kelas ini menutup dua kasus
 * paling umum untuk variabel lokal skalar. Sengaja konservatif: lebih baik
 * tidak memperingatkan daripada memperingatkan secara keliru.
 */
public final class SimpleLinter {

    private static final Pattern DECL = Pattern.compile(
            "(?m)^[ \\t]*(?:(?:static|const|volatile|register|unsigned|signed"
            + "|long|short)[ \\t]+)*"
            + "(?:int|char|float|double|long|short|unsigned|signed|size_t"
            + "|bool|_Bool)\\b(?:[ \\t]+(?:int|long|double))?"
            + "([ \\t*]+)([A-Za-z_]\\w*)[ \\t]*(=(?!=)|;|\\[|,)");

    private SimpleLinter() {
    }

    public static List<String> lint(String fileName, String source) {
        java.util.TreeMap<Integer, String> found = new java.util.TreeMap<>();
        List<String> out = new ArrayList<>();
        if (source == null || source.isEmpty()) {
            return out;
        }
        String code = mask(source);
        Matcher m = DECL.matcher(code);
        java.util.ArrayDeque<Boolean> stack = new java.util.ArrayDeque<>();
        int scanned = 0;
        while (m.find()) {
            for (int i = scanned; i < m.start(); i++) {
                char c = code.charAt(i);
                if (c == '{') {
                    stack.push(isCodeBlock(code, i));
                } else if (c == '}' && !stack.isEmpty()) {
                    stack.pop();
                }
            }
            scanned = m.start();
            if (stack.isEmpty() || !stack.peek()) {
                continue;
            }
            int depth = stack.size();
            String name = m.group(2);
            boolean pointer = m.group(1).indexOf('*') >= 0;
            String terminator = m.group(3);
            int declEnd = m.end(2);
            int scopeEnd = scopeEnd(code, declEnd, depth);
            int firstUse = findWord(code, name, declEnd, scopeEnd);
            int line = lineOf(code, m.start(2));
            if (firstUse < 0) {
                found.put(line * 1000 + found.size(), fileName + ":" + line
                        + ": warning: [lint] variabel '" + name
                        + "' dideklarasikan tetapi tidak pernah dipakai");
            } else if (!pointer && terminator.equals(";")
                    && depthAt(code, declEnd, firstUse, depth) == depth
                    && isPlainRead(code, firstUse, name.length())) {
                int useLine = lineOf(code, firstUse);
                found.put(useLine * 1000 + found.size(), fileName + ":"
                        + useLine + ": warning: [lint] variabel '" + name
                        + "' dibaca sebelum diberi nilai");
            }
        }
        out.addAll(found.values());
        out.addAll(BeginnerDiagnostics.analyze(fileName, source));
        return out;
    }

    /** Ganti isi komentar, string, dan char literal dengan spasi. */
    static String mask(String s) {
        char[] c = s.toCharArray();
        int n = c.length;
        int i = 0;
        while (i < n) {
            char ch = c[i];
            if (ch == '/' && i + 1 < n && c[i + 1] == '/') {
                while (i < n && c[i] != '\n') {
                    c[i++] = ' ';
                }
            } else if (ch == '/' && i + 1 < n && c[i + 1] == '*') {
                c[i++] = ' ';
                c[i++] = ' ';
                while (i < n && !(c[i] == '*' && i + 1 < n && c[i + 1] == '/')) {
                    if (c[i] != '\n') {
                        c[i] = ' ';
                    }
                    i++;
                }
                if (i < n) {
                    c[i++] = ' ';
                }
                if (i < n) {
                    c[i++] = ' ';
                }
            } else if (ch == '"' || ch == '\'') {
                char q = ch;
                i++;
                while (i < n && c[i] != q && c[i] != '\n') {
                    if (c[i] == '\\' && i + 1 < n && c[i + 1] != '\n') {
                        c[i++] = ' ';
                    }
                    c[i++] = ' ';
                }
                if (i < n && c[i] == q) {
                    i++;
                }
            } else {
                i++;
            }
        }
        return new String(c);
    }

    /**
     * Apakah kurung kurawal di posisi pos membuka blok kode (fungsi, if,
     * for, dan sebagainya), bukan badan struct/union/enum atau initializer.
     */
    private static boolean isCodeBlock(String s, int pos) {
        int b = pos - 1;
        while (b >= 0 && Character.isWhitespace(s.charAt(b))) {
            b--;
        }
        if (b < 0) {
            return true;
        }
        char p = s.charAt(b);
        if (p == ')') {
            return true;
        }
        if (p == '=' || p == ',' || p == '{') {
            return false;
        }
        int a = b;
        while (a >= 0 && ";{}".indexOf(s.charAt(a)) < 0) {
            a--;
        }
        String seg = s.substring(a + 1, b + 1);
        return !Pattern.compile("\\b(struct|union|enum)\\b").matcher(seg).find();
    }

    private static int braceDelta(String s, int from, int to) {
        int d = 0;
        for (int i = from; i < to; i++) {
            char c = s.charAt(i);
            if (c == '{') {
                d++;
            } else if (c == '}') {
                d--;
            }
        }
        return d;
    }

    /** Indeks akhir blok tempat deklarasi berada (kurung kurawal penutup). */
    private static int scopeEnd(String s, int from, int depth) {
        int d = depth;
        for (int i = from; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '{') {
                d++;
            } else if (c == '}') {
                d--;
                if (d < depth) {
                    return i;
                }
            }
        }
        return s.length();
    }

    private static int depthAt(String s, int from, int to, int base) {
        return base + braceDelta(s, from, to);
    }

    private static int findWord(String s, String w, int from, int to) {
        int i = from;
        while (true) {
            i = s.indexOf(w, i);
            if (i < 0 || i >= to) {
                return -1;
            }
            boolean left = i == 0 || !isIdent(s.charAt(i - 1));
            int e = i + w.length();
            boolean right = e >= s.length() || !isIdent(s.charAt(e));
            if (left && right) {
                return i;
            }
            i++;
        }
    }

    private static boolean isIdent(char c) {
        return Character.isLetterOrDigit(c) || c == '_';
    }

    /**
     * Pemakaian pertama dianggap "baca" bila bukan alamat (&amp;x), bukan
     * anggota struct, bukan operand sizeof, dan bukan penugasan biasa (x = ...).
     */
    private static boolean isPlainRead(String s, int pos, int len) {
        int b = pos - 1;
        while (b >= 0 && (s.charAt(b) == ' ' || s.charAt(b) == '\t')) {
            b--;
        }
        if (b >= 0) {
            char p = s.charAt(b);
            if (p == '&' || p == '.' || p == '*') {
                return false;
            }
            if (p == '>' && b > 0 && s.charAt(b - 1) == '-') {
                return false;
            }
            if (p == '(' || p == ' ') {
                int k = b - 1;
                while (k >= 0 && s.charAt(k) == ' ') {
                    k--;
                }
                if (k >= 5 && s.startsWith("sizeof", k - 5)) {
                    return false;
                }
            }
            if (b >= 5 && s.startsWith("sizeof", b - 5)) {
                return false;
            }
        }
        int a = pos + len;
        while (a < s.length() && (s.charAt(a) == ' ' || s.charAt(a) == '\t')) {
            a++;
        }
        if (a < s.length() && s.charAt(a) == '=') {
            return a + 1 < s.length() && s.charAt(a + 1) == '=';
        }
        return true;
    }

    private static int lineOf(String s, int pos) {
        int line = 1;
        for (int i = 0; i < pos && i < s.length(); i++) {
            if (s.charAt(i) == '\n') {
                line++;
            }
        }
        return line;
    }
}
