package com.icl.codelabs_c.data;

import android.content.res.AssetManager;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

final class SysrootExtractor {

    private static final String SYSROOT_VERSION = "v1";
    private static final String ASSET_ARCHIVE = "tcc_sysroot.zip";
    private static final String AUTO_FLUSH_HEADER =
            "#ifndef __CODELABS_C_AUTO_FLUSH__\n" +
            "#define __CODELABS_C_AUTO_FLUSH__\n" +
            "#include <stdio.h>\n" +
            "__attribute__((constructor))\n" +
            "static void __codelabs_c_unbuffer_io(void) {\n" +
            "    setvbuf(stdout, NULL, _IONBF, 0);\n" +
            "    setvbuf(stderr, NULL, _IONBF, 0);\n" +
            "}\n" +
            "#endif\n";

    private final AssetManager assets;
    private final File sysrootDir;

    SysrootExtractor(AssetManager assets, File sysrootDir) {
        this.assets = assets;
        this.sysrootDir = sysrootDir;
    }

    boolean isReady() {
        return getMarkerFile().exists();
    }

    void extractIfNeeded() throws IOException {
        if (isReady()) return;

        deleteRecursive(sysrootDir);
        if (!sysrootDir.exists() && !sysrootDir.mkdirs()) {
            throw new IOException("Gagal membuat direktori sysroot");
        }

        String canonicalBase = sysrootDir.getCanonicalPath() + File.separator;
        byte[] buffer = new byte[16384];

        try (InputStream is = assets.open(ASSET_ARCHIVE);
             ZipInputStream zis = new ZipInputStream(new BufferedInputStream(is))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                File outFile = new File(sysrootDir, entry.getName());
                if (!outFile.getCanonicalPath().startsWith(canonicalBase)) {
                    zis.closeEntry();
                    continue;
                }
                if (entry.isDirectory()) {
                    outFile.mkdirs();
                } else {
                    File parent = outFile.getParentFile();
                    if (parent != null && !parent.exists()) {
                        parent.mkdirs();
                    }
                    try (FileOutputStream fos = new FileOutputStream(outFile)) {
                        int read;
                        while ((read = zis.read(buffer)) > 0) {
                            fos.write(buffer, 0, read);
                        }
                    }
                }
                zis.closeEntry();
            }
        }

        writeAutoFlushHeader();
        getMarkerFile().createNewFile();
    }

    private void writeAutoFlushHeader() throws IOException {
        File headerFile = new File(sysrootDir, "auto_flush.h");
        try (FileOutputStream fos = new FileOutputStream(headerFile)) {
            fos.write(AUTO_FLUSH_HEADER.getBytes(StandardCharsets.UTF_8));
        }
    }

    private File getMarkerFile() {
        return new File(sysrootDir, ".ready_" + SYSROOT_VERSION);
    }

    private static void deleteRecursive(File target) {
        if (target == null || !target.exists()) return;
        if (target.isDirectory()) {
            File[] children = target.listFiles();
            if (children != null) {
                for (File child : children) {
                    deleteRecursive(child);
                }
            }
        }
        target.delete();
    }
}
