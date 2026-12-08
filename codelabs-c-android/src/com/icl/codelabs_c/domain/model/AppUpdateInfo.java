package com.icl.codelabs_c.domain.model;

import java.util.Locale;

public final class AppUpdateInfo {

    private final String currentVersion;
    private final String latestVersion;
    private final String tagName;
    private final String downloadUrl;
    private final String changelog;
    private final boolean updateAvailable;

    public AppUpdateInfo(
            String currentVersion,
            String latestVersion,
            String tagName,
            String downloadUrl,
            String changelog,
            boolean updateAvailable) {
        this.currentVersion = normalizeVersion(currentVersion);
        this.latestVersion = normalizeVersion(latestVersion);
        this.tagName = tagName != null ? tagName : "";
        this.downloadUrl = downloadUrl != null ? downloadUrl : "";
        this.changelog = changelog != null ? changelog : "";
        this.updateAvailable = updateAvailable;
    }

    public String getCurrentVersion() {
        return currentVersion;
    }

    public String getLatestVersion() {
        return latestVersion;
    }

    public String getTagName() {
        return tagName;
    }

    public String getDownloadUrl() {
        return downloadUrl;
    }

    public String getChangelog() {
        return changelog;
    }

    public boolean isUpdateAvailable() {
        return updateAvailable;
    }

    public static String normalizeVersion(String raw) {
        if (raw == null) return "";
        String s = raw.trim();
        if (s.startsWith("v") || s.startsWith("V")) {
            s = s.substring(1).trim();
        }
        int dash = s.indexOf('-');
        if (dash >= 0) {
            s = s.substring(0, dash);
        }
        int plus = s.indexOf('+');
        if (plus >= 0) {
            s = s.substring(0, plus);
        }
        return s.trim();
    }

    public static int compareVersions(String v1, String v2) {
        String n1 = normalizeVersion(v1);
        String n2 = normalizeVersion(v2);
        if (n1.isEmpty() && n2.isEmpty()) return 0;
        if (n1.isEmpty()) return -1;
        if (n2.isEmpty()) return 1;

        String[] parts1 = n1.split("\\.");
        String[] parts2 = n2.split("\\.");
        int max = Math.max(parts1.length, parts2.length);
        for (int i = 0; i < max; i++) {
            int p1 = i < parts1.length ? parseIntSafe(parts1[i]) : 0;
            int p2 = i < parts2.length ? parseIntSafe(parts2[i]) : 0;
            if (p1 != p2) {
                return Integer.compare(p1, p2);
            }
        }
        return 0;
    }

    public static String extractChangelogSection(String markdown, String version) {
        if (markdown == null || markdown.isEmpty()) return "";
        String norm = normalizeVersion(version);
        if (norm.isEmpty()) return "";

        String targetWithV = "## [v" + norm.toLowerCase(Locale.ROOT) + "]";
        String targetNoV = "## [" + norm.toLowerCase(Locale.ROOT) + "]";

        String[] lines = markdown.replace("\r\n", "\n").split("\n");
        StringBuilder sb = new StringBuilder();
        boolean capturing = false;
        for (String line : lines) {
            String trimmed = line.trim();
            String lower = trimmed.toLowerCase(Locale.ROOT);
            if (!capturing) {
                if (lower.startsWith(targetWithV) || lower.startsWith(targetNoV)) {
                    capturing = true;
                }
            } else {
                if (trimmed.startsWith("## ")) {
                    break;
                }
                if (sb.length() > 0) {
                    sb.append('\n');
                }
                sb.append(line);
            }
        }
        return sb.toString().trim();
    }

    private static int parseIntSafe(String part) {
        if (part == null || part.isEmpty()) return 0;
        int end = 0;
        while (end < part.length() && Character.isDigit(part.charAt(end))) {
            end++;
        }
        if (end == 0) return 0;
        try {
            return Integer.parseInt(part.substring(0, end));
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
