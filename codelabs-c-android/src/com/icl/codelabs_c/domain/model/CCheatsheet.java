package com.icl.codelabs_c.domain.model;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class CCheatsheet {

    public static final class Section {
        private final String title;
        private final String content;
        private final String sampleSnippet;

        public Section(String title, String content, String sampleSnippet) {
            this.title = title;
            this.content = content;
            this.sampleSnippet = sampleSnippet;
        }

        public String getTitle() {
            return title;
        }

        public String getContent() {
            return content;
        }

        public String getSampleSnippet() {
            return sampleSnippet;
        }
    }

    private static final List<Section> SECTIONS = Collections.unmodifiableList(Arrays.asList(
            new Section(
                    "Format I/O",
                    "SPECIFIER PRINTF / SCANF:\n" +
                    "  %d / %i   int (desimal bertanda)\n" +
                    "  %u        unsigned int\n" +
                    "  %ld / %lu long / unsigned long\n" +
                    "  %lld      long long\n" +
                    "  %f        float (printf) / float* (scanf)\n" +
                    "  %.2f      float/double 2 angka desimal\n" +
                    "  %lf       double (WAJIB untuk scanf!)\n" +
                    "  %c        char tunggal (pakai \" %c\" di scanf untuk skip spasi)\n" +
                    "  %s        string (char[]), baca kata hingga spasi\n" +
                    "  %p        alamat pointer (hex)\n" +
                    "  %x / %X   heksadesimal kecil / kapital\n" +
                    "  %%        karakter '%'\n\n" +
                    "LEBAR & PADDING:\n" +
                    "  %5d       rata kanan lebar 5\n" +
                    "  %-5d      rata kiri lebar 5\n" +
                    "  %05d      padding nol (contoh: 00042)\n\n" +
                    "ESCAPE SEQUENCES:\n" +
                    "  \\n  baris baru     \\t  tab\n" +
                    "  \\\\  backslash      \\\"  tanda kutip\n" +
                    "  \\0  null terminator string",
                    "printf(\"Nilai: %05d | Rata: %.2f\\n\", 42, 3.14159);\n"
            ),
            new Section(
                    "Tipe Data",
                    "UKURAN TIPE DATA (ARM64 Android):\n" +
                    "  char         1 byte   (-128 .. 127)\n" +
                    "  unsigned char 1 byte  (0 .. 255)\n" +
                    "  short        2 byte   (-32768 .. 32767)\n" +
                    "  int          4 byte   (-2.14e9 .. 2.14e9)\n" +
                    "  long         8 byte   (64-bit di ARM64)\n" +
                    "  long long    8 byte   (min 64-bit)\n" +
                    "  float        4 byte   (~6-7 digit presisi)\n" +
                    "  double       8 byte   (~15 digit presisi)\n" +
                    "  size_t       8 byte   (hasil sizeof, cetak pakai %zu)\n" +
                    "  bool         1 byte   (perlu #include <stdbool.h>)\n\n" +
                    "TIPS:\n" +
                    "  - Pakai sizeof(x) untuk cek ukuran byte.\n" +
                    "  - Untuk string aman (dengan spasi), pakai fgets(buf, sizeof(buf), stdin).",
                    "printf(\"sizeof(int)=%zu, sizeof(void*)=%zu\\n\", sizeof(int), sizeof(void*));\n"
            ),
            new Section(
                    "Operator",
                    "URUTAN PRIORITAS OPERATOR (tinggi -> rendah):\n" +
                    "  1. () [] -> . ++ --     (postfix, akses struct/array)\n" +
                    "  2. ! ~ ++ -- + - * & sizeof (unary, dereference, alamat)\n" +
                    "  3. *  /  %              (kali, bagi, modulo)\n" +
                    "  4. +  -                 (tambah, kurang)\n" +
                    "  5. <<  >>               (geser bit)\n" +
                    "  6. <  <=  >  >=         (perbandingan)\n" +
                    "  7. ==  !=               (kesamaan)\n" +
                    "  8. &  ^  |              (bitwise AND, XOR, OR)\n" +
                    "  9. &&  ||               (logika AND, OR)\n" +
                    " 10. ?:                   (ternary: kond ? ya : tidak)\n" +
                    " 11. = += -= *= /= %=     (assignment)\n\n" +
                    "CATATAN:\n" +
                    "  - Jangan tertukar '=' (assign) dan '==' (bandingkan)!\n" +
                    "  - Gunakan tanda kurung () jika ragu prioritas.",
                    "int max = (a > b) ? a : b;\n"
            ),
            new Section(
                    "Stdlib C",
                    "<stdio.h>\n" +
                    "  printf, scanf, fgets, puts, fopen, fclose, fprintf, fscanf\n\n" +
                    "<stdlib.h>\n" +
                    "  malloc(n), calloc(cnt, sz), realloc(p, sz), free(p)\n" +
                    "  atoi(s), strtol(s, &end, 10), rand(), srand(time(NULL))\n\n" +
                    "<string.h>\n" +
                    "  strlen(s), strcpy(dst, src), strncpy(dst, src, n)\n" +
                    "  strcmp(a, b) == 0 (sama), strcat(dst, src), strchr(s, c)\n\n" +
                    "<math.h> (sudah ter-link -lm otomatis)\n" +
                    "  sqrt(x), pow(x, y), fabs(x), ceil(x), floor(x), sin(x), cos(x)\n\n" +
                    "<ctype.h>\n" +
                    "  isalpha(c), isdigit(c), isspace(c), toupper(c), tolower(c)",
                    "char *p = (char *)malloc(64);\nif (p != NULL) {\n  strcpy(p, \"Codelabs C\");\n  free(p);\n}\n"
            ),
            new Section(
                    "Tabel ASCII",
                    "KARAKTER KONTROL & SPASI:\n" +
                    "    0  '\\0' (Null)     9  '\\t' (Tab)\n" +
                    "   10  '\\n' (Newline) 32  ' '  (Spasi)\n\n" +
                    "ANGKA & HURUF:\n" +
                    "   48 ..  57   '0' .. '9'\n" +
                    "   65 ..  90   'A' .. 'Z'  (huruf besar)\n" +
                    "   97 .. 122   'a' .. 'z'  (huruf kecil, selisih +32)\n\n" +
                    "SIMBOL UMUM:\n" +
                    "   33 '!'   34 '\"'   35 '#'   37 '%'   38 '&'\n" +
                    "   40 '('   41 ')'   42 '*'   43 '+'   45 '-'\n" +
                    "   47 '/'   58 ':'   59 ';'   61 '='   92 '\\\\'\n" +
                    "  123 '{'  125 '}'\n\n" +
                    "TRIK: char ke angka -> int digit = c - '0';",
                    "for (char c = 'A'; c <= 'F'; c++) {\n  printf(\"%c = %d\\n\", c, c);\n}\n"
            )
    ));

    private CCheatsheet() {
    }

    public static List<Section> getSections() {
        return SECTIONS;
    }
}
