package com.icl.codelabs_c.domain.model;

import java.util.ArrayDeque;
import java.util.Deque;

public final class UndoHistory {

    public static final class Snapshot {
        public final String text;
        public final int cursorPos;

        public Snapshot(String text, int cursorPos) {
            this.text = text != null ? text : "";
            this.cursorPos = Math.max(0, Math.min(cursorPos, this.text.length()));
        }
    }

    private static final int MAX_STACK = 60;

    private final Deque<Snapshot> undoStack = new ArrayDeque<>();
    private final Deque<Snapshot> redoStack = new ArrayDeque<>();
    private Snapshot current = new Snapshot("", 0);

    public void reset(String initialText, int cursorPos) {
        undoStack.clear();
        redoStack.clear();
        current = new Snapshot(initialText, cursorPos);
    }

    public void push(String newText, int cursorPos) {
        if (newText == null || newText.equals(current.text)) return;
        undoStack.push(current);
        while (undoStack.size() > MAX_STACK) {
            undoStack.removeLast();
        }
        redoStack.clear();
        current = new Snapshot(newText, cursorPos);
    }

    public boolean canUndo() {
        return !undoStack.isEmpty();
    }

    public boolean canRedo() {
        return !redoStack.isEmpty();
    }

    public Snapshot undo() {
        if (undoStack.isEmpty()) return null;
        redoStack.push(current);
        current = undoStack.pop();
        return current;
    }

    public Snapshot redo() {
        if (redoStack.isEmpty()) return null;
        undoStack.push(current);
        current = redoStack.pop();
        return current;
    }
}
