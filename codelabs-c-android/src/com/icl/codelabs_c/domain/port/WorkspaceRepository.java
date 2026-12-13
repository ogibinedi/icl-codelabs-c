package com.icl.codelabs_c.domain.port;

import com.icl.codelabs_c.domain.model.SourceFile;

import java.io.File;
import java.util.List;

public interface WorkspaceRepository {
    List<String> listFileNames();
    boolean exists(String fileName);
    SourceFile load(String fileName);
    void save(SourceFile sourceFile);
    boolean rename(String oldName, String newName);
    boolean delete(String fileName);
    String sanitizeName(String rawName);
    File resolvePhysicalFile(String fileName);
    File writeScratch(String fileName, String content);
}
