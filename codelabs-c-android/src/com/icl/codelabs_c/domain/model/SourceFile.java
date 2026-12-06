package com.icl.codelabs_c.domain.model;

public final class SourceFile {
    private final String name;
    private final String content;

    public SourceFile(String name, String content) {
        this.name = name;
        this.content = content != null ? content : "";
    }

    public String getName() {
        return name;
    }

    public String getContent() {
        return content;
    }

    public SourceFile withContent(String newContent) {
        return new SourceFile(name, newContent);
    }
}
