package com.icl.codelabs_c.presentation.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.icl.codelabs_c.domain.model.CompletionItem;
import com.icl.codelabs_c.presentation.theme.ThemePalette;

import java.util.ArrayList;
import java.util.List;

public final class SuggestionBarView extends LinearLayout {

    public interface OnAcceptListener {
        void onAccept(CompletionItem item);
    }

    private final HorizontalScrollView scrollView;
    private final LinearLayout chipRow;
    private final TextView acceptBtn;
    private final OnAcceptListener listener;

    private final List<CompletionItem> items = new ArrayList<>();
    private int selectedIndex = 0;
    private ThemePalette palette = ThemePalette.CLASSIC_BLUE;

    public SuggestionBarView(Context context, OnAcceptListener listener) {
        super(context);
        this.listener = listener;
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        setVisibility(GONE);

        int pad = UiFactory.dp(context, 4);
        setPadding(pad, pad, pad, pad);

        scrollView = new HorizontalScrollView(context);
        scrollView.setHorizontalScrollBarEnabled(false);

        chipRow = new LinearLayout(context);
        chipRow.setOrientation(HORIZONTAL);
        chipRow.setGravity(Gravity.CENTER_VERTICAL);
        scrollView.addView(chipRow);

        addView(scrollView, UiFactory.weightedHorizontal(1.0f));

        acceptBtn = UiFactory.createMonoButton(context, "↵", 13f, 10, 5);
        acceptBtn.setOnClickListener(v -> {
            CompletionItem selected = getSelectedItem();
            if (selected != null) {
                listener.onAccept(selected);
            }
        });
        LinearLayout.LayoutParams accLp = new LinearLayout.LayoutParams(
                LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        accLp.leftMargin = UiFactory.dp(context, 4);
        addView(acceptBtn, accLp);
    }

    public void setSuggestions(List<CompletionItem> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        selectedIndex = 0;
        if (items.isEmpty()) {
            chipRow.removeAllViews();
            setVisibility(GONE);
            return;
        }
        setVisibility(VISIBLE);
        renderChips();
    }

    public void clear() {
        items.clear();
        selectedIndex = 0;
        chipRow.removeAllViews();
        setVisibility(GONE);
    }

    public boolean hasSuggestions() {
        return !items.isEmpty() && getVisibility() == VISIBLE;
    }

    public CompletionItem getSelectedItem() {
        if (!hasSuggestions() || selectedIndex < 0 || selectedIndex >= items.size()) {
            return null;
        }
        return items.get(selectedIndex);
    }

    public void moveSelection(int delta) {
        if (!hasSuggestions()) return;
        int size = items.size();
        selectedIndex = ((selectedIndex + delta) % size + size) % size;
        refreshChipStyles();
        scrollToSelectedChip();
    }

    public void applyTheme(ThemePalette p) {
        this.palette = p;
        setBackgroundColor(p.gutterBg);
        acceptBtn.setBackgroundColor(p.runBtnBg);
        acceptBtn.setTextColor(p.runBtnText);
        refreshChipStyles();
    }

    private void renderChips() {
        chipRow.removeAllViews();
        Context ctx = getContext();
        for (int i = 0; i < items.size(); i++) {
            final int index = i;
            CompletionItem item = items.get(i);
            TextView chip = new TextView(ctx);
            chip.setText(item.getKind() + " " + item.getLabel());
            chip.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
            chip.setPadding(
                    UiFactory.dp(ctx, 8), UiFactory.dp(ctx, 5),
                    UiFactory.dp(ctx, 8), UiFactory.dp(ctx, 5));
            chip.setSingleLine(true);
            chip.setOnClickListener(v -> {
                selectedIndex = index;
                listener.onAccept(item);
            });
            chipRow.addView(chip, UiFactory.wrapWithRightMargin(ctx, 4));
        }
        refreshChipStyles();
        scrollView.scrollTo(0, 0);
    }

    private void refreshChipStyles() {
        for (int i = 0; i < chipRow.getChildCount(); i++) {
            View child = chipRow.getChildAt(i);
            if (!(child instanceof TextView)) continue;
            TextView chip = (TextView) child;
            if (i == selectedIndex) {
                chip.setBackgroundColor(palette.runBtnBg);
                chip.setTextColor(palette.runBtnText);
            } else {
                chip.setBackgroundColor(palette.topBarBtnBg);
                chip.setTextColor(palette.topBarBtnText);
            }
        }
    }

    private void scrollToSelectedChip() {
        if (selectedIndex < 0 || selectedIndex >= chipRow.getChildCount()) return;
        View target = chipRow.getChildAt(selectedIndex);
        scrollView.post(() -> {
            int targetLeft = target.getLeft();
            int targetRight = target.getRight();
            int scrollX = scrollView.getScrollX();
            int width = scrollView.getWidth();
            if (targetLeft < scrollX) {
                scrollView.smoothScrollTo(targetLeft, 0);
            } else if (targetRight > scrollX + width) {
                scrollView.smoothScrollTo(targetRight - width, 0);
            }
        });
    }
}
