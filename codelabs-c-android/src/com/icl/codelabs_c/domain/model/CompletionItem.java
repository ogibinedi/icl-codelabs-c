package com.icl.codelabs_c.domain.model;

public final class CompletionItem {
    private final String label;
    private final String insertText;
    private final String kind;
    private final int cursorBackOffset;

    public CompletionItem(String label, String insertText, String kind, int cursorBackOffset) {
        this.label = label;
        this.insertText = insertText;
        this.kind = kind;
        this.cursorBackOffset = cursorBackOffset;
    }

    public String getLabel() {
        return label;
    }

    public String getInsertText() {
        return insertText;
    }

    public String getKind() {
        return kind;
    }

    public int getCursorBackOffset() {
        return cursorBackOffset;
    }
}
