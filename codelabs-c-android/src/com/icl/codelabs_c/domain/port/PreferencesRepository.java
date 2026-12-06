package com.icl.codelabs_c.domain.port;

public interface PreferencesRepository {
    String getThemeName();
    void setThemeName(String themeName);
    String getLastOpenedFile();
    void setLastOpenedFile(String fileName);
    float getFontSizeSp();
    void setFontSizeSp(float fontSizeSp);
}
