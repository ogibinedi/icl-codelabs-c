package com.icl.codelabs_c.data;

import com.icl.codelabs_c.domain.model.SourceFile;
import com.icl.codelabs_c.domain.port.WorkspaceRepository;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class FileWorkspaceRepository implements WorkspaceRepository {

    private final File workspaceDir;

    public FileWorkspaceRepository(File workspaceDir) {
        this.workspaceDir = workspaceDir;
        if (!this.workspaceDir.exists()) {
            this.workspaceDir.mkdirs();
        }
    }

    @Override
    public List<String> listFileNames() {
        File[] files = workspaceDir.listFiles((dir, name) ->
                !name.startsWith(".") && (name.endsWith(".c") || name.endsWith(".h")));
        List<String> names = new ArrayList<>();
        if (files != null) {
            for (File f : files) {
                names.add(f.getName());
            }
            Collections.sort(names, String::compareToIgnoreCase);
        }
        return names;
    }

    @Override
    public boolean exists(String fileName) {
        return resolvePhysicalFile(fileName).exists();
    }

    @Override
    public SourceFile load(String fileName) {
        File file = resolvePhysicalFile(fileName);
        if (!file.exists()) {
            return new SourceFile(fileName, "");
        }
        try (FileInputStream fis = new FileInputStream(file)) {
            byte[] data = new byte[(int) file.length()];
            int offset = 0;
            while (offset < data.length) {
                int read = fis.read(data, offset, data.length - offset);
                if (read < 0) break;
                offset += read;
            }
            return new SourceFile(fileName, new String(data, 0, offset, StandardCharsets.UTF_8));
        } catch (Exception e) {
            return new SourceFile(fileName, "");
        }
    }

    @Override
    public void save(SourceFile sourceFile) {
        File file = resolvePhysicalFile(sourceFile.getName());
        try (FileOutputStream fos = new FileOutputStream(file)) {
            fos.write(sourceFile.getContent().getBytes(StandardCharsets.UTF_8));
        } catch (Exception ignored) {
        }
    }

    @Override
    public boolean rename(String oldName, String newName) {
        if (oldName == null || !exists(oldName)) return false;
        String sanitized = sanitizeName(newName);
        if (sanitized.isEmpty() || oldName.equals(sanitized) || exists(sanitized)) {
            return false;
        }
        return resolvePhysicalFile(oldName).renameTo(resolvePhysicalFile(sanitized));
    }

    @Override
    public boolean delete(String fileName) {
        return resolvePhysicalFile(fileName).delete();
    }

    @Override
    public String sanitizeName(String rawName) {
        String trimmed = rawName == null ? "" : rawName.trim();
        if (trimmed.isEmpty()) return "";
        if (!trimmed.endsWith(".c") && !trimmed.endsWith(".h")) {
            trimmed += ".c";
        }
        return trimmed.replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    @Override
    public File resolvePhysicalFile(String fileName) {
        return new File(workspaceDir, fileName);
    }

    @Override
    public File writeScratch(String fileName, String content) {
        File file = new File(workspaceDir, fileName);
        try (FileOutputStream fos = new FileOutputStream(file)) {
            fos.write((content == null ? "" : content).getBytes(StandardCharsets.UTF_8));
            return file;
        } catch (Exception e) {
            return null;
        }
    }
}
