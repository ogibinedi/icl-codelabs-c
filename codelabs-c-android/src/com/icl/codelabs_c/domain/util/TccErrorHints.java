package com.icl.codelabs_c.domain.util;

import java.util.Locale;

/**
 * Menerjemahkan pesan error TinyCC yang umum menjadi penjelasan singkat
 * berbahasa Indonesia, supaya pemula tidak harus menebak arti pesan compiler.
 */
public final class TccErrorHints {

    private TccErrorHints() {
    }

    public static String hintFor(String message) {
        if (message == null || message.isEmpty()) {
            return "";
        }
        String m = message.toLowerCase(Locale.ROOT);
        if (m.contains("[lint]")) {
            return "";
        }

        if (m.contains("expected declaration or statement at end of input")) {
            return "Kemungkinan ada kurung kurawal '}' yang belum ditutup.";
        }
        if (m.contains("unterminated comment")) {
            return "Komentar '/*' belum ditutup dengan '*/'.";
        }
        if (m.contains("missing terminating")) {
            return "String atau karakter belum ditutup dengan tanda kutip.";
        }
        if (m.contains("';' expected")) {
            return "Kurang titik koma ';' — periksa akhir baris ini atau baris sebelumnya.";
        }
        if (m.contains("')' expected") || m.contains("']' expected")
                || m.contains("'}' expected")) {
            return "Tanda kurung belum lengkap atau belum ditutup.";
        }
        if (m.contains("implicit declaration of function")) {
            return "Fungsi ini belum dideklarasikan. Tambahkan prototype atau #include header yang sesuai.";
        }
        if (m.contains("too few arguments")) {
            return "Argumen fungsi kurang. Cek jumlah parameter yang diperlukan.";
        }
        if (m.contains("too many arguments")) {
            return "Argumen fungsi kelebihan. Cek lagi parameter yang dipakai.";
        }
        if (m.contains("lvalue required")) {
            return "Sisi kiri tanda '=' harus berupa variabel yang bisa diisi.";
        }
        if (m.contains("undeclared")) {
            return "Variabel atau fungsi ini belum dideklarasikan, atau namanya salah ketik.";
        }
        if (m.contains("unknown type name")) {
            return "Tipe data ini tidak dikenal. Cek ejaan atau tambahkan header yang sesuai.";
        }
        if (m.contains("request for member")) {
            return "Kamu memakai '.' pada nilai yang bukan struct/union.";
        }
        if (m.contains("invalid type argument of '->'")) {
            return "Operator '->' hanya dipakai untuk pointer ke struct/union.";
        }
        if (m.contains("redeclared") || m.contains("conflicting types")) {
            return "Nama ini dideklarasikan ulang dengan tipe yang berbeda.";
        }
        if (m.contains("array size missing")) {
            return "Ukuran array harus ditentukan, misalnya int data[10].";
        }
        if (m.contains("variable-sized object may not be initialized")) {
            return "Array berukuran variabel tidak boleh langsung diberi nilai awal.";
        }
        if (m.contains("invalid use of void expression")) {
            return "Fungsi void tidak menghasilkan nilai, jadi tidak bisa dipakai dalam ekspresi.";
        }
        if (m.contains("called object is not a function")) {
            return "Yang dipanggil bukan fungsi. Cek nama variabel atau fungsi.";
        }
        if (m.contains("incomplete type")) {
            return "Struct/tipe ini belum didefinisikan dengan lengkap.";
        }
        if (m.contains("invalid operands")) {
            return "Tipe operand tidak cocok untuk operator ini.";
        }
        if (m.contains("makes pointer from integer")
                || m.contains("makes integer from pointer")) {
            return "Tipe pointer dan integer tercampur. Cek penggunaan '&' atau '*'.";
        }
        if (m.contains("#include expects")) {
            return "Penulisan #include salah. Gunakan #include <stdio.h> atau #include \"file.h\".";
        }
        if (m.contains("file not found") || m.contains("cannot open include file")) {
            return "File header tidak ditemukan. Cek nama file dan lokasinya.";
        }
        return "";
    }
}
