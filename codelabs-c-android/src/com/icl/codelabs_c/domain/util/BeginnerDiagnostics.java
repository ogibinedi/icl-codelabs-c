package com.icl.codelabs_c.domain.util;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pemeriksaan tambahan untuk kesalahan pemula yang tidak ditangkap TinyCC.
 * Semua aturan sengaja konservatif: lebih baik tidak memperingatkan daripada
 * memberi peringatan yang salah.
 */
public final class BeginnerDiagnostics {

    private static final Pattern GETS_CALL = Pattern.compile(
            "(?<![A-Za-z0-9_])gets\\s*\\(");

    private static final Pattern CONDITION_ASSIGN = Pattern.compile(
            "\\b(?:if|while)\\s*\\(\\s*([A-Za-z_]\\w*)\\s*=(?!=)");

    private static final Pattern SCANF_CALL = Pattern.compile(
            "(?<![A-Za-z0-9_])scanf\\s*\\(");

    private static final Pattern PRINTF_OR_SCANF = Pattern.compile(
            "(?<![A-Za-z0-9_])(printf|scanf)\\s*\\(");

    private static final Pattern STRING_LITERAL = Pattern.compile(
            "\"((?:\\\\.|[^\"\\\\])*)\"");

    private static final Pattern SIMPLE_LVALUE = Pattern.compile(
            "[A-Za-z_]\\w*(?:\\s*(?:\\[[^\\]]*\\]|->\\s*[A-Za-z_]\\w*|\\.\\s*[A-Za-z_]\\w*))*");

    private static final String TYPE_WORDS =
            "int|char|float|double|long|short|unsigned|signed|size_t|ssize_t|bool"
            + "|FILE|struct\\s+[A-Za-z_]\\w*|enum\\s+[A-Za-z_]\\w*|union\\s+[A-Za-z_]\\w*";

    private static final class FormatSpec {
        final char conversion;
        final boolean suppressed;

        FormatSpec(char conversion, boolean suppressed) {
            this.conversion = conversion;
            this.suppressed = suppressed;
        }
    }

    private BeginnerDiagnostics() {
    }

    public static List<String> analyze(String fileName, String source) {
        List<String> out = new ArrayList<>();
        if (source == null || source.isEmpty()) {
            return out;
        }
        String code = SimpleLinter.mask(source);
        checkGets(fileName, code, out);
        checkAssignmentInCondition(fileName, code, out);
        checkScanfAddress(fileName, source, code, out);
        checkFormatArgCount(fileName, source, code, out);
        return out;
    }

    private static void checkGets(String fileName, String code, List<String> out) {
        Matcher matcher = GETS_CALL.matcher(code);
        while (matcher.find()) {
            out.add(warning(fileName, lineOf(code, matcher.start()),
                    "gets() tidak aman dan bisa buffer overflow; pakai fgets(buf, sizeof(buf), stdin)"));
        }
    }

    private static void checkAssignmentInCondition(String fileName, String code, List<String> out) {
        Matcher matcher = CONDITION_ASSIGN.matcher(code);
        while (matcher.find()) {
            String variable = matcher.group(1);
            out.add(warning(fileName, lineOf(code, matcher.start()),
                    "'" + variable + " = ...' di dalam kondisi adalah assignment; "
                    + "pakai '==' untuk membandingkan"));
        }
    }

    private static void checkScanfAddress(
            String fileName, String source, String code, List<String> out) {
        Matcher matcher = SCANF_CALL.matcher(code);
        while (matcher.find()) {
            int open = code.indexOf('(', matcher.start());
            int close = matchingParen(code, open);
            if (close < 0) continue;

            List<int[]> args = splitArgs(code, open + 1, close);
            if (args.size() < 2) continue;

            String fmt = parseFormatString(source.substring(args.get(0)[0], args.get(0)[1]).trim());
            if (fmt == null) continue;

            List<FormatSpec> specs = parseScanfSpecs(fmt);
            int argIndex = 1;
            for (FormatSpec spec : specs) {
                if (spec.suppressed) continue;
                if (argIndex >= args.size()) break;

                String arg = source.substring(args.get(argIndex)[0], args.get(argIndex)[1]).trim();
                if (needsAddress(spec.conversion) && !isAddressArgument(arg, code)) {
                    String variable = arg.trim();
                    out.add(warning(fileName, lineOf(code, matcher.start()),
                            "scanf(\"%" + spec.conversion + "\", " + variable + ") butuh alamat; "
                            + "tulis '&" + variable + "'"));
                }
                argIndex++;
            }
        }
    }

    private static void checkFormatArgCount(
            String fileName, String source, String code, List<String> out) {
        Matcher matcher = PRINTF_OR_SCANF.matcher(code);
        while (matcher.find()) {
            boolean isScanf = "scanf".equals(matcher.group(1));
            int open = code.indexOf('(', matcher.start());
            int close = matchingParen(code, open);
            if (close < 0) continue;

            List<int[]> args = splitArgs(code, open + 1, close);
            if (args.isEmpty()) continue;

            String fmt = parseFormatString(source.substring(args.get(0)[0], args.get(0)[1]).trim());
            if (fmt == null) continue;

            int expected = countFormatArgs(fmt, isScanf);
            int actual = args.size() - 1;
            if (expected != actual) {
                String fn = isScanf ? "scanf" : "printf";
                out.add(warning(fileName, lineOf(code, matcher.start()),
                        fn + ": format meminta " + expected + " argumen, tetapi diberi " + actual));
            }
        }
    }

    private static boolean needsAddress(char conversion) {
        return "diuoxXfFeEgGaAcnp".indexOf(conversion) >= 0;
    }

    private static boolean isAddressArgument(String arg, String code) {
        if (arg.startsWith("&")) {
            return true;
        }
        if (arg.isEmpty() || arg.startsWith("\"") || arg.startsWith("'")) {
            return true;
        }
        if (SIMPLE_LVALUE.matcher(arg).matches()) {
            int bracket = arg.indexOf('[');
            int dot = arg.indexOf('.');
            int arrow = arg.indexOf("->");
            if (dot >= 0 || arrow >= 0) {
                // Member struct bisa berupa array/pointer (mis. nama[20]),
                // jadi lebih aman tidak memperingatkan.
                return true;
            }
            if (bracket >= 0) {
                return false;
            }
            return isPointerOrArray(code, arg);
        }
        // Ekspresi kompleks (p+1, fungsi(), dan sejenisnya) dilewati agar
        // tidak menghasilkan peringatan palsu.
        return true;
    }

    private static boolean isPointerOrArray(String code, String name) {
        String quoted = Pattern.quote(name);
        if (Pattern.compile("\\b" + quoted + "\\s*\\[").matcher(code).find()) {
            return true;
        }
        Pattern pointerDecl = Pattern.compile(
                "(?m)\\b(?:" + TYPE_WORDS + ")\\b[^;=\\n]*?\\*\\s*" + quoted + "\\b");
        return pointerDecl.matcher(code).find();
    }

    private static List<FormatSpec> parseScanfSpecs(String format) {
        List<FormatSpec> specs = new ArrayList<>();
        int i = 0;
        int n = format.length();
        while (i < n) {
            if (format.charAt(i++) != '%') continue;
            if (i < n && format.charAt(i) == '%') {
                i++;
                continue;
            }
            boolean suppressed = false;
            if (i < n && format.charAt(i) == '*') {
                suppressed = true;
                i++;
            }
            while (i < n && Character.isDigit(format.charAt(i))) i++;
            while (i < n && "hljztL".indexOf(format.charAt(i)) >= 0) i++;
            if (i >= n) break;

            char conversion = format.charAt(i++);
            if (conversion == '[') {
                if (i < n && format.charAt(i) == '^') i++;
                if (i < n && format.charAt(i) == ']') i++;
                while (i < n && format.charAt(i) != ']') i++;
                if (i < n) i++;
            }
            specs.add(new FormatSpec(conversion, suppressed));
        }
        return specs;
    }

    private static int countFormatArgs(String format, boolean isScanf) {
        int count = 0;
        int i = 0;
        int n = format.length();
        while (i < n) {
            if (format.charAt(i++) != '%') continue;
            if (i < n && format.charAt(i) == '%') {
                i++;
                continue;
            }

            boolean suppressed = false;
            if (i < n && format.charAt(i) == '*') {
                if (isScanf) {
                    suppressed = true;
                } else {
                    count++;
                }
                i++;
            }
            while (i < n && Character.isDigit(format.charAt(i))) i++;
            if (i < n && format.charAt(i) == '.') {
                i++;
                if (i < n && format.charAt(i) == '*') {
                    if (!isScanf) count++;
                    i++;
                } else {
                    while (i < n && Character.isDigit(format.charAt(i))) i++;
                }
            }
            while (i < n && "hljztL".indexOf(format.charAt(i)) >= 0) i++;
            if (i >= n) break;

            char conversion = format.charAt(i++);
            if (isScanf && conversion == '[') {
                if (i < n && format.charAt(i) == '^') i++;
                if (i < n && format.charAt(i) == ']') i++;
                while (i < n && format.charAt(i) != ']') i++;
                if (i < n) i++;
            }
            if (!(isScanf && suppressed)) {
                count++;
            }
        }
        return count;
    }

    private static String parseFormatString(String raw) {
        if (!raw.startsWith("\"")) {
            return null;
        }
        Matcher matcher = STRING_LITERAL.matcher(raw);
        StringBuilder result = new StringBuilder();
        int end = 0;
        boolean found = false;
        while (matcher.find()) {
            if (!raw.substring(end, matcher.start()).trim().isEmpty()) {
                return null;
            }
            result.append(matcher.group(1));
            end = matcher.end();
            found = true;
        }
        if (!found || !raw.substring(end).trim().isEmpty()) {
            return null;
        }
        return result.toString();
    }

    private static List<int[]> splitArgs(String code, int start, int end) {
        List<int[]> spans = new ArrayList<>();
        int depth = 0;
        int argStart = start;
        for (int i = start; i < end; i++) {
            char c = code.charAt(i);
            if (c == '(' || c == '[' || c == '{') {
                depth++;
            } else if (c == ')' || c == ']' || c == '}') {
                depth--;
            } else if (c == ',' && depth == 0) {
                spans.add(new int[]{argStart, i});
                argStart = i + 1;
            }
        }
        if (argStart < end || !spans.isEmpty()) {
            spans.add(new int[]{argStart, end});
        }
        return spans;
    }

    private static int matchingParen(String code, int open) {
        if (open < 0) return -1;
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

    private static String warning(String fileName, int line, String message) {
        return fileName + ":" + line + ": warning: [lint] " + message;
    }

    private static int lineOf(String text, int position) {
        int line = 1;
        for (int i = 0; i < position && i < text.length(); i++) {
            if (text.charAt(i) == '\n') line++;
        }
        return line;
    }
}
