package com.icl.codelabs_c.domain.model;

import java.util.Locale;

public enum CodeTemplate {
    INTERACTIVE(
            "Input Interaktif (scanf)",
            "#include <stdio.h>\n\n" +
            "int main(void) {\n" +
            "  char nama[64];\n" +
            "  int umur;\n\n" +
            "  printf(\"=== Codelabs C + TinyCC ===\\n\");\n" +
            "  printf(\"Masukkan nama: \");\n" +
            "  scanf(\"%63s\", nama);\n" +
            "  printf(\"Masukkan umur: \");\n" +
            "  scanf(\"%d\", &umur);\n\n" +
            "  printf(\"\\nHalo %s! Umur kamu %d tahun.\\n\", nama, umur);\n" +
            "  return 0;\n" +
            "}\n"
    ),
    HELLO_WORLD(
            "Hello World & Loop",
            "#include <stdio.h>\n\n" +
            "int main(void) {\n" +
            "  printf(\"Hello from Codelabs C!\\n\");\n" +
            "  for (int i = 1; i <= 5; i++) {\n" +
            "    printf(\"Baris ke-%d\\n\", i);\n" +
            "  }\n" +
            "  return 0;\n" +
            "}\n"
    ),
    CALCULATOR(
            "Kalkulator Sederhana",
            "#include <stdio.h>\n" +
            "#include <math.h>\n\n" +
            "int main(void) {\n" +
            "  double a, b;\n" +
            "  char op;\n\n" +
            "  printf(\"Kalkulator Sederhana (contoh: 12 + 5)\\n\");\n" +
            "  printf(\"Masukkan ekspresi: \");\n" +
            "  if (scanf(\"%lf %c %lf\", &a, &op, &b) != 3) {\n" +
            "    printf(\"Format input tidak valid!\\n\");\n" +
            "    return 1;\n" +
            "  }\n\n" +
            "  switch (op) {\n" +
            "    case '+': printf(\"Hasil = %.2f\\n\", a + b); break;\n" +
            "    case '-': printf(\"Hasil = %.2f\\n\", a - b); break;\n" +
            "    case '*': printf(\"Hasil = %.2f\\n\", a * b); break;\n" +
            "    case '/':\n" +
            "      if (b == 0) printf(\"Error: bagi nol!\\n\");\n" +
            "      else printf(\"Hasil = %.2f\\n\", a / b);\n" +
            "      break;\n" +
            "    case '^': printf(\"Hasil = %.2f\\n\", pow(a, b)); break;\n" +
            "    default: printf(\"Operator '%c' tidak dikenal.\\n\", op);\n" +
            "  }\n" +
            "  return 0;\n" +
            "}\n"
    ),
    POINTER_SWAP(
            "Pointer & Fungsi (Swap)",
            "#include <stdio.h>\n\n" +
            "void swap(int *a, int *b) {\n" +
            "  int temp = *a;\n" +
            "  *a = *b;\n" +
            "  *b = temp;\n" +
            "}\n\n" +
            "int main(void) {\n" +
            "  int x = 10, y = 25;\n" +
            "  printf(\"Sebelum swap: x=%d, y=%d\\n\", x, y);\n" +
            "  swap(&x, &y);\n" +
            "  printf(\"Sesudah swap: x=%d, y=%d\\n\", x, y);\n" +
            "  return 0;\n" +
            "}\n"
    ),
    STRUCT_DATA(
            "Struct & Array Data",
            "#include <stdio.h>\n\n" +
            "typedef struct {\n" +
            "  char nama[32];\n" +
            "  int nilai;\n" +
            "} Mahasiswa;\n\n" +
            "int main(void) {\n" +
            "  Mahasiswa daftar[] = {\n" +
            "    {\"Budi\", 88},\n" +
            "    {\"Siti\", 94},\n" +
            "    {\"Andi\", 79}\n" +
            "  };\n" +
            "  int n = (int)(sizeof(daftar) / sizeof(daftar[0]));\n" +
            "  for (int i = 0; i < n; i++) {\n" +
            "    printf(\"%d. %-8s -> %d\\n\", i + 1, daftar[i].nama, daftar[i].nilai);\n" +
            "  }\n" +
            "  return 0;\n" +
            "}\n"
    ),
    ARRAY_SORT(
            "Array & Bubble Sort",
            "#include <stdio.h>\n\n" +
            "int main(void) {\n" +
            "  int arr[] = {42, 15, 8, 23, 4, 16};\n" +
            "  int n = (int)(sizeof(arr) / sizeof(arr[0]));\n\n" +
            "  for (int i = 0; i < n - 1; i++) {\n" +
            "    for (int j = 0; j < n - 1 - i; j++) {\n" +
            "      if (arr[j] > arr[j + 1]) {\n" +
            "        int tmp = arr[j];\n" +
            "        arr[j] = arr[j + 1];\n" +
            "        arr[j + 1] = tmp;\n" +
            "      }\n" +
            "    }\n" +
            "  }\n\n" +
            "  printf(\"Hasil sort: \");\n" +
            "  for (int i = 0; i < n; i++) printf(\"%d \", arr[i]);\n" +
            "  printf(\"\\n\");\n" +
            "  return 0;\n" +
            "}\n"
    ),
    RECURSION(
            "Rekursi (Faktorial & Fibonacci)",
            "#include <stdio.h>\n\n" +
            "long long faktorial(int n) {\n" +
            "  return (n <= 1) ? 1 : n * faktorial(n - 1);\n" +
            "}\n\n" +
            "int fibonacci(int n) {\n" +
            "  return (n <= 1) ? n : fibonacci(n - 1) + fibonacci(n - 2);\n" +
            "}\n\n" +
            "int main(void) {\n" +
            "  printf(\"5! = %lld\\n\", faktorial(5));\n" +
            "  printf(\"Fibonacci(0..8): \");\n" +
            "  for (int i = 0; i <= 8; i++) {\n" +
            "    printf(\"%d \", fibonacci(i));\n" +
            "  }\n" +
            "  printf(\"\\n\");\n" +
            "  return 0;\n" +
            "}\n"
    ),
    CLI_ARGS(
            "Argumen CLI (argc / argv)",
            "#include <stdio.h>\n\n" +
            "int main(int argc, char *argv[]) {\n" +
            "  printf(\"Jumlah argumen (argc): %d\\n\", argc);\n" +
            "  for (int i = 0; i < argc; i++) {\n" +
            "    printf(\"argv[%d] = \\\"%s\\\"\\n\", i, argv[i]);\n" +
            "  }\n" +
            "  printf(\"\\nTips: tahan tombol RUN atau buka Menu -> Argumen Program.\\n\");\n" +
            "  return 0;\n" +
            "}\n"
    ),
    FILE_IO(
            "Baca & Tulis File (fopen)",
            "#include <stdio.h>\n\n" +
            "int main(void) {\n" +
            "  FILE *fw = fopen(\"catatan.txt\", \"w\");\n" +
            "  if (!fw) {\n" +
            "    printf(\"Gagal membuka file untuk ditulis.\\n\");\n" +
            "    return 1;\n" +
            "  }\n" +
            "  fprintf(fw, \"Baris 1: Belajar File I/O di C\\n\");\n" +
            "  fprintf(fw, \"Baris 2: Berjalan di Android!\\n\");\n" +
            "  fclose(fw);\n\n" +
            "  FILE *fr = fopen(\"catatan.txt\", \"r\");\n" +
            "  char buf[128];\n" +
            "  while (fr && fgets(buf, sizeof(buf), fr)) {\n" +
            "    printf(\"%s\", buf);\n" +
            "  }\n" +
            "  if (fr) fclose(fr);\n" +
            "  return 0;\n" +
            "}\n"
    );

    private final String title;
    private final String code;

    CodeTemplate(String title, String code) {
        this.title = title;
        this.code = code;
    }

    public String getTitle() {
        return title;
    }

    public String getCode() {
        return code;
    }

    public static String createHeaderTemplate(String headerFileName) {
        String raw = (headerFileName == null || headerFileName.trim().isEmpty())
                ? "HEADER_H"
                : headerFileName.trim().toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]", "_");
        if (!raw.isEmpty() && Character.isDigit(raw.charAt(0))) {
            raw = "_" + raw;
        }
        return "#ifndef " + raw + "\n" +
               "#define " + raw + "\n\n" +
               "// Deklarasi fungsi atau struct di sini\n" +
               "int tambah(int a, int b) {\n" +
               "  return a + b;\n" +
               "}\n\n" +
               "#endif\n";
    }
}
