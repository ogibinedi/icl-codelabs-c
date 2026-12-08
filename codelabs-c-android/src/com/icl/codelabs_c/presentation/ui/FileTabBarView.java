package com.icl.codelabs_c.presentation.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.icl.codelabs_c.presentation.theme.ThemePalette;

import java.util.ArrayList;
import java.util.List;

public final class FileTabBarView extends LinearLayout {

    public interface Listener {
        void onTabSelected(String fileName);
        void onTabLongPressed(String fileName);
        void onNewTabClicked();
    }

    private final HorizontalScrollView scrollView;
    private final LinearLayout tabRow;
    private final TextView addBtn;
    private final Listener listener;

    private final List<String> fileNames = new ArrayList<>();
    private String activeFileName = "";
    private boolean isDirty = false;
    private ThemePalette palette = ThemePalette.CLASSIC_BLUE;

    public FileTabBarView(Context context, Listener listener) {
        super(context);
        this.listener = listener;
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        int pad = UiFactory.dp(context, 4);
        setPadding(pad, UiFactory.dp(context, 3), pad, UiFactory.dp(context, 3));

        scrollView = new HorizontalScrollView(context);
        scrollView.setHorizontalScrollBarEnabled(false);

        tabRow = new LinearLayout(context);
        tabRow.setOrientation(HORIZONTAL);
        tabRow.setGravity(Gravity.CENTER_VERTICAL);
        scrollView.addView(tabRow);

        addView(scrollView, UiFactory.weightedHorizontal(1.0f));

        addBtn = UiFactory.createMonoButton(context, "+", 14f, 10, 4);
        addBtn.setGravity(Gravity.CENTER);
        addBtn.setContentDescription("Buat File Baru");
        addBtn.setOnClickListener(v -> listener.onNewTabClicked());
        LinearLayout.LayoutParams addLp = new LinearLayout.LayoutParams(
                LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        addLp.leftMargin = UiFactory.dp(context, 4);
        addView(addBtn, addLp);
    }

    public void setFiles(List<String> files, String activeFile, boolean dirty) {
        this.fileNames.clear();
        if (files != null) {
            this.fileNames.addAll(files);
        }
        this.activeFileName = activeFile == null ? "" : activeFile;
        this.isDirty = dirty;
        rebuildTabs();
    }

    public void setDirty(boolean dirty) {
        if (this.isDirty == dirty) return;
        this.isDirty = dirty;
        updateTabLabels();
    }

    public void applyTheme(ThemePalette p) {
        this.palette = p;
        setBackgroundColor(p.tabBarBg);
        addBtn.setBackgroundColor(p.topBarBtnBg);
        addBtn.setTextColor(p.topBarBtnText);
        refreshTabStyles();
    }

    private void rebuildTabs() {
        tabRow.removeAllViews();
        Context ctx = getContext();
        for (int i = 0; i < fileNames.size(); i++) {
            final String name = fileNames.get(i);
            TextView tab = new TextView(ctx);
            tab.setTag(name);
            tab.setText(formatTabLabel(name));
            tab.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            tab.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
            tab.setSingleLine(true);
            tab.setPadding(
                    UiFactory.dp(ctx, 10), UiFactory.dp(ctx, 4),
                    UiFactory.dp(ctx, 10), UiFactory.dp(ctx, 4));
            tab.setOnClickListener(v -> listener.onTabSelected(name));
            tab.setOnLongClickListener(v -> {
                listener.onTabLongPressed(name);
                return true;
            });
            tabRow.addView(tab, UiFactory.wrapWithRightMargin(ctx, 4));
        }
        refreshTabStyles();
        scrollToActiveTab();
    }

    private void updateTabLabels() {
        for (int i = 0; i < tabRow.getChildCount(); i++) {
            View child = tabRow.getChildAt(i);
            if (child instanceof TextView && child.getTag() instanceof String) {
                String name = (String) child.getTag();
                ((TextView) child).setText(formatTabLabel(name));
            }
        }
    }

    private String formatTabLabel(String name) {
        if (name.equals(activeFileName) && isDirty) {
            return name + " *";
        }
        return name;
    }

    private void refreshTabStyles() {
        for (int i = 0; i < tabRow.getChildCount(); i++) {
            View child = tabRow.getChildAt(i);
            if (!(child instanceof TextView) || !(child.getTag() instanceof String)) continue;
            TextView tab = (TextView) child;
            String name = (String) tab.getTag();
            boolean active = name.equals(activeFileName);
            tab.setBackgroundColor(active ? palette.tabActiveBg : palette.tabInactiveBg);
            tab.setTextColor(active ? palette.tabActiveText : palette.tabInactiveText);
        }
    }

    private void scrollToActiveTab() {
        for (int i = 0; i < tabRow.getChildCount(); i++) {
            View child = tabRow.getChildAt(i);
            if (activeFileName.equals(child.getTag())) {
                final View target = child;
                scrollView.post(() -> {
                    int left = target.getLeft();
                    int right = target.getRight();
                    int sx = scrollView.getScrollX();
                    int width = scrollView.getWidth();
                    if (left < sx) {
                        scrollView.smoothScrollTo(left, 0);
                    } else if (right > sx + width) {
                        scrollView.smoothScrollTo(right - width, 0);
                    }
                });
                break;
            }
        }
    }
}
