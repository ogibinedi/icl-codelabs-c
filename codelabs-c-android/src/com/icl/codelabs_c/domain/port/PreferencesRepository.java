package com.icl.codelabs_c.domain.port;

import java.util.List;

public interface PreferencesRepository {
    String getThemeName();
    void setThemeName(String themeName);
    String getLastOpenedFile();
    void setLastOpenedFile(String fileName);
    List<String> getOpenTabs();
    void setOpenTabs(List<String> fileNames);
    float getFontSizeSp();
    void setFontSizeSp(float fontSizeSp);
    boolean isWordWrapEnabled();
    void setWordWrapEnabled(boolean enabled);
    boolean isWarningsEnabled();
    void setWarningsEnabled(boolean enabled);
    String getRunArgs();
    void setRunArgs(String args);
    String getActiveChallengeId();
    void setActiveChallengeId(String challengeId);
    List<String> getCompletedChallengeIds();
    boolean isChallengeCompleted(String challengeId);
    void setChallengeCompleted(String challengeId, boolean completed);
}
