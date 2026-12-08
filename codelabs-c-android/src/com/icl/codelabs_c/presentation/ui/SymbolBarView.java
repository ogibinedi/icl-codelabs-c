package com.icl.codelabs_c.presentation.ui;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.icl.codelabs_c.presentation.theme.ThemePalette;

public final class SymbolBarView extends HorizontalScrollView {

    public enum Direction {
        LEFT, RIGHT, UP, DOWN
    }

    public interface Listener {
        void onUndoTapped();
        void onRedoTapped();
        void onArrowTapped(Direction direction);
        void onSelectAllTapped();
        void onDeleteTapped();
        void onToggleCommentTapped();
        void onFormatCodeTapped();
        void onHomeTapped();
        void onEndTapped();
        void onSymbolTapped(String symbol);
    }

    private static final String[][] ARROWS = {
            {"←", "LEFT"}, {"→", "RIGHT"}, {"↑", "UP"}, {"↓", "DOWN"}
    };

    private static final String[][] SYMBOLS = {
            {"TAB", "  "}, {"{", "{"}, {"}", "}"}, {"(", "("}, {")", ")"},
            {";", ";"}, {"#", "#"}, {"\"", "\""}, {"'", "'"}, {"<", "<"},
            {">", ">"}, {"&", "&"}, {"*", "*"}, {"=", "="}, {"/", "/"},
            {"%", "%"}, {"\\n", "\\n"}
    };

    private final LinearLayout row;

    public SymbolBarView(Context context, Listener listener) {
        super(context);
        setHorizontalScrollBarEnabled(false);

        row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        int pad = UiFactory.dp(context, 4);
        row.setPadding(pad, pad, pad, pad);

        TextView undoBtn = UiFactory.createMonoButton(context, "↶", 15f, 11, 6);
        undoBtn.setGravity(Gravity.CENTER);
        undoBtn.setOnClickListener(v -> listener.onUndoTapped());
        row.addView(undoBtn, UiFactory.wrapWithRightMargin(context, 4));

        TextView redoBtn = UiFactory.createMonoButton(context, "↷", 15f, 11, 6);
        redoBtn.setGravity(Gravity.CENTER);
        redoBtn.setOnClickListener(v -> listener.onRedoTapped());
        row.addView(redoBtn, UiFactory.wrapWithRightMargin(context, 4));

        for (String[] pair : ARROWS) {
            final Direction dir = Direction.valueOf(pair[1]);
            TextView btn = UiFactory.createMonoButton(context, pair[0], 14f, 11, 6);
            btn.setGravity(Gravity.CENTER);
            btn.setOnClickListener(v -> listener.onArrowTapped(dir));
            row.addView(btn, UiFactory.wrapWithRightMargin(context, 4));
        }

        addActionButton(context, "HOME", "Home", listener::onHomeTapped);
        addActionButton(context, "END", "End", listener::onEndTapped);
        addActionButton(context, "ALL", "Select all", listener::onSelectAllTapped);
        addActionButton(context, "DEL", "Delete", listener::onDeleteTapped);
        addActionButton(context, "//", "Toggle comment", listener::onToggleCommentTapped);
        addActionButton(context, "FMT", "Format kode", listener::onFormatCodeTapped);

        for (String[] pair : SYMBOLS) {
            TextView btn = UiFactory.createMonoButton(context, pair[0], 13f, 11, 6);
            btn.setGravity(Gravity.CENTER);
            btn.setOnClickListener(v -> listener.onSymbolTapped(pair[1]));
            row.addView(btn, UiFactory.wrapWithRightMargin(context, 4));
        }
        addView(row);
    }

    private void addActionButton(Context context, String label, String contentDesc, Runnable action) {
        TextView btn = UiFactory.createMonoButton(context, label, 13f, 10, 6);
        btn.setGravity(Gravity.CENTER);
        btn.setContentDescription(contentDesc);
        btn.setOnClickListener(v -> action.run());
        row.addView(btn, UiFactory.wrapWithRightMargin(context, 4));
    }

    public void applyTheme(ThemePalette palette) {
        setBackgroundColor(palette.symbolBarBg);
        for (int i = 0; i < row.getChildCount(); i++) {
            View child = row.getChildAt(i);
            if (child instanceof TextView) {
                child.setBackgroundColor(palette.symbolBtnBg);
                ((TextView) child).setTextColor(palette.symbolBtnText);
            }
        }
    }
}
