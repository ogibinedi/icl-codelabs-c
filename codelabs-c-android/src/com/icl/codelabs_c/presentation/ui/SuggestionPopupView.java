package com.icl.codelabs_c.presentation.ui;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.icl.codelabs_c.domain.model.CompletionItem;
import com.icl.codelabs_c.presentation.theme.ThemePalette;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class SuggestionPopupView extends LinearLayout {

    public interface OnAcceptListener {
        void onAccept(CompletionItem item);
    }

    private static final class RowViews {
        final LinearLayout row;
        final TextView kindView;
        final TextView labelView;
        final CompletionItem item;

        RowViews(LinearLayout row, TextView kindView, TextView labelView, CompletionItem item) {
            this.row = row;
            this.kindView = kindView;
            this.labelView = labelView;
            this.item = item;
        }
    }

    private final ScrollView scrollView;
    private final LinearLayout listContainer;
    private final OnAcceptListener listener;
    private final GradientDrawable backgroundDrawable;

    private final List<CompletionItem> items = new ArrayList<>();
    private final List<RowViews> rows = new ArrayList<>();
    private String currentPrefix = "";
    private int selectedIndex = 0;
    private ThemePalette palette = ThemePalette.CLASSIC_BLUE;

    public SuggestionPopupView(Context context, OnAcceptListener listener) {
        super(context);
        this.listener = listener;
        setOrientation(VERTICAL);
        setVisibility(GONE);
        setClickable(true);
        setElevation(UiFactory.dp(context, 6));
        setClipToOutline(true);

        int pad = UiFactory.dp(context, 1);
        setPadding(pad, pad, pad, pad);

        backgroundDrawable = new GradientDrawable();
        backgroundDrawable.setCornerRadius(UiFactory.dp(context, 4));
        setBackground(backgroundDrawable);

        scrollView = new ScrollView(context);
        scrollView.setVerticalScrollBarEnabled(true);
        scrollView.setOverScrollMode(OVER_SCROLL_NEVER);

        listContainer = new LinearLayout(context);
        listContainer.setOrientation(VERTICAL);
        scrollView.addView(listContainer, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        addView(scrollView, new LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        applyTheme(palette);
    }

    public void setSuggestions(List<CompletionItem> newItems, String prefix) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        currentPrefix = prefix == null ? "" : prefix;
        selectedIndex = 0;
        if (items.isEmpty()) {
            rows.clear();
            listContainer.removeAllViews();
            setVisibility(GONE);
            return;
        }
        renderRows();
        setVisibility(VISIBLE);
    }

    public void clear() {
        items.clear();
        rows.clear();
        currentPrefix = "";
        selectedIndex = 0;
        listContainer.removeAllViews();
        setVisibility(GONE);
    }

    public boolean hasSuggestions() {
        return !items.isEmpty() && getVisibility() == VISIBLE;
    }

    public boolean hasItems() {
        return !items.isEmpty();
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
        refreshRowStyles();
        scrollToSelectedRow();
    }

    public int measureDesiredHeight(int popupWidthPx) {
        int innerWidth = Math.max(1, popupWidthPx - getPaddingLeft() - getPaddingRight());
        int wSpec = MeasureSpec.makeMeasureSpec(innerWidth, MeasureSpec.EXACTLY);
        int hSpec = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED);
        listContainer.measure(wSpec, hSpec);
        return listContainer.getMeasuredHeight() + getPaddingTop() + getPaddingBottom();
    }

    public void applyTheme(ThemePalette p) {
        this.palette = p;
        backgroundDrawable.setColor(p.popupBg);
        backgroundDrawable.setStroke(UiFactory.dp(getContext(), 1), p.popupBorder);
        refreshRowStyles();
    }

    private void renderRows() {
        listContainer.removeAllViews();
        rows.clear();
        Context ctx = getContext();
        int padH = UiFactory.dp(ctx, 8);
        int padV = UiFactory.dp(ctx, 7);
        int badgeWidth = UiFactory.dp(ctx, 28);
        int badgeGap = UiFactory.dp(ctx, 6);

        for (int i = 0; i < items.size(); i++) {
            final int index = i;
            CompletionItem item = items.get(i);

            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(padH, padV, padH, padV);

            TextView kindView = new TextView(ctx);
            kindView.setText(formatKindBadge(item.getKind()));
            kindView.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            kindView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f);
            kindView.setGravity(Gravity.CENTER);
            kindView.setSingleLine(true);
            LayoutParams kindLp = new LayoutParams(badgeWidth, ViewGroup.LayoutParams.WRAP_CONTENT);
            kindLp.rightMargin = badgeGap;
            row.addView(kindView, kindLp);

            TextView labelView = new TextView(ctx);
            labelView.setTypeface(Typeface.MONOSPACE);
            labelView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
            labelView.setSingleLine(true);
            labelView.setEllipsize(TextUtils.TruncateAt.END);
            row.addView(labelView, UiFactory.weightedHorizontal(1.0f));

            row.setOnClickListener(v -> {
                selectedIndex = index;
                listener.onAccept(item);
            });

            listContainer.addView(row, UiFactory.matchWrap());
            rows.add(new RowViews(row, kindView, labelView, item));
        }

        refreshRowStyles();
        scrollView.scrollTo(0, 0);
    }

    private void refreshRowStyles() {
        for (int i = 0; i < rows.size(); i++) {
            RowViews rv = rows.get(i);
            boolean selected = (i == selectedIndex);
            rv.row.setBackgroundColor(selected ? palette.popupSelectedBg : Color.TRANSPARENT);

            if (selected) {
                rv.kindView.setTextColor(palette.popupSelectedText);
                rv.kindView.setAlpha(0.85f);
            } else {
                rv.kindView.setTextColor(resolveKindColor(rv.item.getKind()));
                rv.kindView.setAlpha(1.0f);
            }

            int baseTextColor = selected ? palette.popupSelectedText : palette.editorText;
            int matchColor = selected ? palette.popupSelectedText : palette.bracketMatchBorder;
            rv.labelView.setTextColor(baseTextColor);
            rv.labelView.setText(buildHighlightedLabel(rv.item.getLabel(), currentPrefix, matchColor));
        }
    }

    private static CharSequence buildHighlightedLabel(String label, String prefix, int matchColor) {
        if (label == null || label.isEmpty() || prefix == null || prefix.isEmpty()) {
            return label == null ? "" : label;
        }
        int matchLen = Math.min(prefix.length(), label.length());
        String labelHead = label.substring(0, matchLen).toLowerCase(Locale.ROOT);
        String prefixLower = prefix.toLowerCase(Locale.ROOT);
        if (!labelHead.equals(prefixLower)) {
            return label;
        }
        SpannableString span = new SpannableString(label);
        span.setSpan(new ForegroundColorSpan(matchColor), 0, matchLen, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        span.setSpan(new StyleSpan(Typeface.BOLD), 0, matchLen, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return span;
    }

    private static String formatKindBadge(String kind) {
        if (kind == null) return "id";
        if ("type".equals(kind)) return "ty";
        return kind;
    }

    private int resolveKindColor(String kind) {
        if ("fn".equals(kind)) return palette.synFunction;
        if ("kw".equals(kind)) return palette.synKeyword;
        if ("type".equals(kind)) return palette.synType;
        if ("pp".equals(kind)) return palette.synPreproc;
        if ("hdr".equals(kind)) return palette.synString;
        return palette.synNumber;
    }

    private void scrollToSelectedRow() {
        if (selectedIndex < 0 || selectedIndex >= rows.size()) return;
        View target = rows.get(selectedIndex).row;
        scrollView.post(() -> {
            int top = target.getTop();
            int bottom = target.getBottom();
            int scrollY = scrollView.getScrollY();
            int height = scrollView.getHeight();
            if (top < scrollY) {
                scrollView.smoothScrollTo(0, top);
            } else if (bottom > scrollY + height) {
                scrollView.smoothScrollTo(0, bottom - height);
            }
        });
    }

    public static int[] computePlacement(
            int anchorX, int lineTopY, int lineBottomY,
            int viewportW, int viewportH, int gutterRightX,
            int preferredW, int contentH, int maxPopupH, int minPopupH,
            int margin, int gap) {
        if (viewportW <= 0 || viewportH <= 0 || lineBottomY < 0 || lineTopY > viewportH) {
            return null;
        }

        int popupW = Math.min(preferredW, Math.max(1, viewportW - margin * 2));
        int maxX = Math.max(margin, viewportW - popupW - margin);
        int minX = Math.min(gutterRightX, maxX);
        int x = Math.max(minX, Math.min(anchorX, maxX));

        int desiredH = Math.max(1, Math.min(contentH, maxPopupH));
        int spaceBelow = Math.max(0, viewportH - lineBottomY - gap - margin);
        int spaceAbove = Math.max(0, lineTopY - gap - margin);

        boolean placeBelow = spaceBelow >= desiredH
                || (spaceBelow >= Math.min(desiredH, minPopupH) && spaceBelow >= spaceAbove)
                || spaceBelow >= spaceAbove;

        int available = placeBelow ? spaceBelow : spaceAbove;
        if (available <= 0) {
            return null;
        }

        int h = Math.min(desiredH, available);
        int y = placeBelow ? (lineBottomY + gap) : (lineTopY - gap - h);
        int maxY = Math.max(margin, viewportH - h - margin);
        y = Math.max(margin, Math.min(y, maxY));

        return new int[]{x, y, popupW, h};
    }
}
