package com.icl.codelabs_c.domain.model;

/** Satu soal latihan Codelabs beserta input dan output yang diharapkan. */
public final class Challenge {

    private final String id;
    private final String title;
    private final String description;
    private final String starterCode;
    private final String stdin;
    private final String expectedOutput;
    private final String hint;

    public Challenge(
            String id,
            String title,
            String description,
            String starterCode,
            String stdin,
            String expectedOutput,
            String hint) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.starterCode = starterCode;
        this.stdin = stdin;
        this.expectedOutput = expectedOutput;
        this.hint = hint;
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getStarterCode() {
        return starterCode;
    }

    public String getStdin() {
        return stdin;
    }

    public String getExpectedOutput() {
        return expectedOutput;
    }

    public String getHint() {
        return hint;
    }

    public String getFileName() {
        return "latihan_" + id + ".c";
    }
}
