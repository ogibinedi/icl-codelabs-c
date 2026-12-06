package com.icl.codelabs_c.domain.model;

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
}
