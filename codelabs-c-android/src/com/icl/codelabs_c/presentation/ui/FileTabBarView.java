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
        void onTabClosed(String fileName);
        void onTabLongPressed(String fileName);
        void onNewTabClicked();
    }

    private static final class TabViews {
        final String fileName;
        final LinearLayout container;
        final TextView labelView;
        final TextView closeBtn;

        TabViews(String fileName, LinearLayout container, TextView labelView, TextView closeBtn) {
            this.fileName = fileName;
            this.container = container;
            this.labelView = labelView;
            this.closeBtn = closeBtn;
        }
    }

    private final HorizontalScrollView scrollView;
    private final LinearLayout tabRow;
    private final TextView addBtn;
    private final Listener listener;

    private final List<String> fileNames = new ArrayList<>();
    private final List<TabViews> tabViews = new ArrayList<>();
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
        tabViews.clear();
        Context ctx = getContext();
        for (int i = 0; i < fileNames.size(); i++) {
            final String name = fileNames.get(i);

            LinearLayout container = new LinearLayout(ctx);
            container.setOrientation(HORIZONTAL);
            container.setGravity(Gravity.CENTER_VERTICAL);
            container.setTag(name);
            container.setOnClickListener(v -> listener.onTabSelected(name));
            container.setOnLongClickListener(v -> {
                listener.onTabLongPressed(name);
                return true;
            });

            TextView labelView = new TextView(ctx);
            labelView.setText(formatTabLabel(name));
            labelView.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            labelView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
            labelView.setSingleLine(true);
            labelView.setPadding(
                    UiFactory.dp(ctx, 10), UiFactory.dp(ctx, 5),
                    UiFactory.dp(ctx, 4), UiFactory.dp(ctx, 5));
            labelView.setOnClickListener(v -> listener.onTabSelected(name));
            labelView.setOnLongClickListener(v -> {
                listener.onTabLongPressed(name);
                return true;
            });
            container.addView(labelView);

            TextView closeBtn = new TextView(ctx);
            closeBtn.setText("✕");
            closeBtn.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            closeBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
            closeBtn.setGravity(Gravity.CENTER);
            closeBtn.setSingleLine(true);
            closeBtn.setPadding(
                    UiFactory.dp(ctx, 6), UiFactory.dp(ctx, 5),
                    UiFactory.dp(ctx, 8), UiFactory.dp(ctx, 5));
            closeBtn.setContentDescription("Tutup " + name);
            closeBtn.setOnClickListener(v -> listener.onTabClosed(name));
            container.addView(closeBtn);

            tabRow.addView(container, UiFactory.wrapWithRightMargin(ctx, 4));
            tabViews.add(new TabViews(name, container, labelView, closeBtn));
        }
        refreshTabStyles();
        scrollToActiveTab();
    }

    private void updateTabLabels() {
        for (int i = 0; i < tabViews.size(); i++) {
            TabViews tv = tabViews.get(i);
            tv.labelView.setText(formatTabLabel(tv.fileName));
        }
    }

    private String formatTabLabel(String name) {
        if (name.equals(activeFileName) && isDirty) {
            return name + " *";
        }
        return name;
    }

    private void refreshTabStyles() {
        for (int i = 0; i < tabViews.size(); i++) {
            TabViews tv = tabViews.get(i);
            boolean active = tv.fileName.equals(activeFileName);
            int textColor = active ? palette.tabActiveText : palette.tabInactiveText;
            tv.container.setBackgroundColor(active ? palette.tabActiveBg : palette.tabInactiveBg);
            tv.labelView.setTextColor(textColor);
            tv.closeBtn.setTextColor(textColor);
            tv.closeBtn.setAlpha(active ? 0.85f : 0.75f);
        }
    }

    private void scrollToActiveTab() {
        for (int i = 0; i < tabViews.size(); i++) {
            TabViews tv = tabViews.get(i);
            if (activeFileName.equals(tv.fileName)) {
                final View target = tv.container;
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
