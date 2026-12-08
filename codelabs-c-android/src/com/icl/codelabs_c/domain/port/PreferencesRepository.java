package com.icl.codelabs_c.domain.port;

public interface PreferencesRepository {
    String getThemeName();
    void setThemeName(String themeName);
    String getLastOpenedFile();
    void setLastOpenedFile(String fileName);
    float getFontSizeSp();
    void setFontSizeSp(float fontSizeSp);
    boolean isWordWrapEnabled();
    void setWordWrapEnabled(boolean enabled);
    boolean isWarningsEnabled();
    void setWarningsEnabled(boolean enabled);
    String getRunArgs();
    void setRunArgs(String args);
}
