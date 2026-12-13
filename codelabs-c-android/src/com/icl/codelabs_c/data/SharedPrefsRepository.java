package com.icl.codelabs_c.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.icl.codelabs_c.domain.port.PreferencesRepository;

import java.util.ArrayList;
import java.util.List;

public final class SharedPrefsRepository implements PreferencesRepository {

    private static final String PREFS_NAME = "codelabs_c_prefs";
    private static final String KEY_THEME = "theme";
    private static final String KEY_LAST_FILE = "last_file";
    private static final String KEY_OPEN_TABS = "open_tabs";
    private static final String KEY_FONT_SIZE = "font_size_sp";
    private static final String KEY_WORD_WRAP = "word_wrap";
    private static final String KEY_WARNINGS = "compiler_warnings";
    private static final String KEY_RUN_ARGS = "run_args";
    private static final String KEY_ACTIVE_CHALLENGE = "active_challenge";
    private static final String KEY_COMPLETED_CHALLENGES = "completed_challenges";
    private static final float DEFAULT_FONT_SIZE_SP = 14f;

    private final SharedPreferences prefs;

    public SharedPrefsRepository(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    @Override
    public String getThemeName() {
        return prefs.getString(KEY_THEME, "Classic Blue");
    }

    @Override
    public void setThemeName(String themeName) {
        prefs.edit().putString(KEY_THEME, themeName).apply();
    }

    @Override
    public String getLastOpenedFile() {
        return prefs.getString(KEY_LAST_FILE, "main.c");
    }

    @Override
    public void setLastOpenedFile(String fileName) {
        prefs.edit().putString(KEY_LAST_FILE, fileName).apply();
    }

    @Override
    public List<String> getOpenTabs() {
        if (!prefs.contains(KEY_OPEN_TABS)) {
            return null;
        }
        String raw = prefs.getString(KEY_OPEN_TABS, "");
        List<String> tabs = new ArrayList<>();
        if (raw != null && !raw.isEmpty()) {
            String[] parts = raw.split("\n");
            for (String part : parts) {
                String trimmed = part.trim();
                if (!trimmed.isEmpty() && !tabs.contains(trimmed)) {
                    tabs.add(trimmed);
                }
            }
        }
        return tabs;
    }

    @Override
    public void setOpenTabs(List<String> fileNames) {
        StringBuilder sb = new StringBuilder();
        if (fileNames != null) {
            for (String name : fileNames) {
                if (name == null) continue;
                String trimmed = name.trim();
                if (trimmed.isEmpty()) continue;
                if (sb.length() > 0) {
                    sb.append('\n');
                }
                sb.append(trimmed);
            }
        }
        prefs.edit().putString(KEY_OPEN_TABS, sb.toString()).apply();
    }

    @Override
    public float getFontSizeSp() {
        return prefs.getFloat(KEY_FONT_SIZE, DEFAULT_FONT_SIZE_SP);
    }

    @Override
    public void setFontSizeSp(float fontSizeSp) {
        float clamped = Math.max(10f, Math.min(24f, fontSizeSp));
        prefs.edit().putFloat(KEY_FONT_SIZE, clamped).apply();
    }

    @Override
    public boolean isWordWrapEnabled() {
        return prefs.getBoolean(KEY_WORD_WRAP, false);
    }

    @Override
    public void setWordWrapEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_WORD_WRAP, enabled).apply();
    }

    @Override
    public boolean isWarningsEnabled() {
        return prefs.getBoolean(KEY_WARNINGS, false);
    }

    @Override
    public void setWarningsEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_WARNINGS, enabled).apply();
    }

    @Override
    public String getRunArgs() {
        return prefs.getString(KEY_RUN_ARGS, "");
    }

    @Override
    public void setRunArgs(String args) {
        prefs.edit().putString(KEY_RUN_ARGS, args == null ? "" : args).apply();
    }

    @Override
    public String getActiveChallengeId() {
        return prefs.getString(KEY_ACTIVE_CHALLENGE, "");
    }

    @Override
    public void setActiveChallengeId(String challengeId) {
        prefs.edit().putString(KEY_ACTIVE_CHALLENGE, challengeId == null ? "" : challengeId).apply();
    }

    @Override
    public List<String> getCompletedChallengeIds() {
        String raw = prefs.getString(KEY_COMPLETED_CHALLENGES, "");
        List<String> ids = new ArrayList<>();
        if (raw != null && !raw.isEmpty()) {
            for (String part : raw.split("\n")) {
                String trimmed = part.trim();
                if (!trimmed.isEmpty() && !ids.contains(trimmed)) {
                    ids.add(trimmed);
                }
            }
        }
        return ids;
    }

    @Override
    public boolean isChallengeCompleted(String challengeId) {
        return challengeId != null && getCompletedChallengeIds().contains(challengeId);
    }

    @Override
    public void setChallengeCompleted(String challengeId, boolean completed) {
        if (challengeId == null || challengeId.isEmpty()) return;
        List<String> ids = getCompletedChallengeIds();
        boolean changed = completed ? ids.add(challengeId) : ids.remove(challengeId);
        if (!changed) return;
        StringBuilder sb = new StringBuilder();
        for (String id : ids) {
            if (sb.length() > 0) sb.append('\n');
            sb.append(id);
        }
        prefs.edit().putString(KEY_COMPLETED_CHALLENGES, sb.toString()).apply();
    }
}
