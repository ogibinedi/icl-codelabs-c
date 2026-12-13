package com.icl.codelabs_c.domain.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Bank soal bawaan untuk Mode Latihan. */
public final class ChallengeCatalog {

    private static final List<Challenge> ALL;

    static {
        List<Challenge> list = new ArrayList<>();

        list.add(new Challenge(
                "halo",
                "1. Halo, Codelabs!",
                "Cetak satu baris teks: Halo, Codelabs!\n"
                        + "Jangan lupa tambahkan newline (\\n) di akhir.",
                "#include <stdio.h>\n\n"
                        + "int main(void) {\n"
                        + "  // TODO: cetak \"Halo, Codelabs!\" lalu baris baru\n"
                        + "  return 0;\n"
                        + "}\n",
                "",
                "Halo, Codelabs!\n",
                "printf(\"Halo, Codelabs!\\n\");"
        ));

        list.add(new Challenge(
                "jumlah",
                "2. Jumlah Dua Bilangan",
                "Program menerima dua bilangan bulat dari input, lalu mencetak jumlahnya.\n"
                        + "Format output: Hasil: <jumlah>",
                "#include <stdio.h>\n\n"
                        + "int main(void) {\n"
                        + "  int a, b;\n"
                        + "  // TODO: baca dua bilangan dengan scanf\n"
                        + "  // TODO: cetak \"Hasil: %d\\n\"\n"
                        + "  return 0;\n"
                        + "}\n",
                "12 30\n",
                "Hasil: 42\n",
                "scanf(\"%d %d\", &a, &b); lalu printf(\"Hasil: %d\\n\", a + b);"
        ));

        list.add(new Challenge(
                "ganjil_genap",
                "3. Ganjil atau Genap",
                "Baca satu bilangan bulat n. Jika habis dibagi 2, cetak:\n"
                        + "<n> adalah genap\n"
                        + "Selain itu cetak:\n"
                        + "<n> adalah ganjil",
                "#include <stdio.h>\n\n"
                        + "int main(void) {\n"
                        + "  int n;\n"
                        + "  scanf(\"%d\", &n);\n"
                        + "  // TODO: gunakan if/else untuk mengecek n % 2\n"
                        + "  return 0;\n"
                        + "}\n",
                "17\n",
                "17 adalah ganjil\n",
                "if (n % 2 == 0) printf(\"%d adalah genap\\n\", n);\n"
                        + "else printf(\"%d adalah ganjil\\n\", n);"
        ));

        list.add(new Challenge(
                "luas",
                "4. Luas Persegi Panjang",
                "Baca panjang dan lebar (bilangan bulat), lalu cetak luasnya.\n"
                        + "Format output: Luas: <luas>",
                "#include <stdio.h>\n\n"
                        + "int main(void) {\n"
                        + "  int panjang, lebar;\n"
                        + "  // TODO: baca panjang dan lebar\n"
                        + "  // TODO: cetak luas persegi panjang\n"
                        + "  return 0;\n"
                        + "}\n",
                "7 5\n",
                "Luas: 35\n",
                "scanf(\"%d %d\", &panjang, &lebar); lalu printf(\"Luas: %d\\n\", panjang * lebar);"
        ));

        list.add(new Challenge(
                "faktorial",
                "5. Faktorial",
                "Baca satu bilangan bulat n, lalu hitung n! memakai loop.\n"
                        + "Contoh: input 5 menghasilkan output 120.\n"
                        + "Format output: <n>! = <hasil>",
                "#include <stdio.h>\n\n"
                        + "int main(void) {\n"
                        + "  int n;\n"
                        + "  scanf(\"%d\", &n);\n"
                        + "  long long hasil = 1;\n"
                        + "  // TODO: kalikan hasil dengan 1..n memakai loop\n"
                        + "  // TODO: cetak \"%d! = %lld\\n\"\n"
                        + "  return 0;\n"
                        + "}\n",
                "5\n",
                "5! = 120\n",
                "for (int i = 1; i <= n; i++) hasil *= i;\n"
                        + "printf(\"%d! = %lld\\n\", n, hasil);"
        ));

        list.add(new Challenge(
                "rata_rata",
                "6. Rata-rata Array",
                "Baris pertama berisi n (jumlah data). Baris kedua berisi n bilangan bulat.\n"
                        + "Hitung rata-ratanya dan cetak dengan 2 angka desimal.\n"
                        + "Format output: Rata-rata: <nilai>",
                "#include <stdio.h>\n\n"
                        + "int main(void) {\n"
                        + "  int n;\n"
                        + "  scanf(\"%d\", &n);\n"
                        + "  int jumlah = 0;\n"
                        + "  // TODO: baca n bilangan, tampung totalnya\n"
                        + "  // TODO: cetak rata-rata dengan format %.2f\n"
                        + "  return 0;\n"
                        + "}\n",
                "5\n10 20 30 40 50\n",
                "Rata-rata: 30.00\n",
                "Baca nilai satu per satu, tambahkan ke jumlah,\n"
                        + "lalu printf(\"Rata-rata: %.2f\\n\", (double)jumlah / n);"
        ));

        ALL = Collections.unmodifiableList(list);
    }

    private ChallengeCatalog() {
    }

    public static List<Challenge> all() {
        return ALL;
    }

    public static Challenge byId(String id) {
        if (id == null) return null;
        for (Challenge challenge : ALL) {
            if (challenge.getId().equals(id)) {
                return challenge;
            }
        }
        return null;
    }
}
