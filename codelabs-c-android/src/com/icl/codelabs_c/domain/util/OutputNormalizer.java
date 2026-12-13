package com.icl.codelabs_c.domain.util;

/** Normalisasi output program dan output soal sebelum dibandingkan. */
public final class OutputNormalizer {

    private OutputNormalizer() {
    }

    /**
     * Menyeragamkan akhir baris, membuang spasi/tab di ujung tiap baris, dan
     * mengabaikan baris kosong di akhir output.
     */
    public static String normalize(String raw) {
        if (raw == null || raw.isEmpty()) return "";
        String text = raw.replace("\r\n", "\n").replace('\r', '\n');
        String[] lines = text.split("\n", -1);
        for (int i = 0; i < lines.length; i++) {
            int end = lines[i].length();
            while (end > 0) {
                char c = lines[i].charAt(end - 1);
                if (c != ' ' && c != '\t') break;
                end--;
            }
            lines[i] = lines[i].substring(0, end);
        }
        int end = lines.length;
        while (end > 0 && lines[end - 1].isEmpty()) {
            end--;
        }
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < end; i++) {
            if (i > 0) out.append('\n');
            out.append(lines[i]);
        }
        return out.toString();
    }

    public static boolean matches(String expected, String actual) {
        return normalize(expected).equals(normalize(actual));
    }
}
