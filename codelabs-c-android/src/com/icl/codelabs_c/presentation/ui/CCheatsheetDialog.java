package com.icl.codelabs_c.presentation.ui;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.icl.codelabs_c.domain.model.CCheatsheet;
import com.icl.codelabs_c.presentation.theme.ThemePalette;

import java.util.List;

public final class CCheatsheetDialog {

    public interface OnInsertSnippetListener {
        void onInsertSnippet(String snippet);
    }

    private CCheatsheetDialog() {
    }

    public static void show(
            Context context, ThemePalette palette, OnInsertSnippetListener listener) {
        List<CCheatsheet.Section> sections = CCheatsheet.getSections();
        if (sections.isEmpty()) return;

        final int[] activeIndex = {0};

        LinearLayout container = new LinearLayout(context);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setBackgroundColor(palette.editorBg);
        int pad = UiFactory.dp(context, 10);
        container.setPadding(pad, pad, pad, pad);

        HorizontalScrollView tabScroll = new HorizontalScrollView(context);
        tabScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout tabRow = new LinearLayout(context);
        tabRow.setOrientation(LinearLayout.HORIZONTAL);
        tabScroll.addView(tabRow);
        container.addView(tabScroll, UiFactory.matchWrap());

        ScrollView contentScroll = new ScrollView(context);
        LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, UiFactory.dp(context, 280));
        scrollLp.topMargin = UiFactory.dp(context, 8);

        TextView bodyView = new TextView(context);
        bodyView.setTypeface(Typeface.MONOSPACE);
        bodyView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        bodyView.setTextColor(palette.editorText);
        bodyView.setTextIsSelectable(true);
        bodyView.setLineSpacing(UiFactory.dp(context, 2), 1.0f);
        contentScroll.addView(bodyView, UiFactory.matchWrap());
        container.addView(contentScroll, scrollLp);

        Runnable render = () -> {
            CCheatsheet.Section sec = sections.get(activeIndex[0]);
            bodyView.setText(sec.getContent() + "\n\nCONTOH:\n" + sec.getSampleSnippet());
            contentScroll.scrollTo(0, 0);
            for (int i = 0; i < tabRow.getChildCount(); i++) {
                View child = tabRow.getChildAt(i);
                if (child instanceof TextView) {
                    boolean active = (i == activeIndex[0]);
                    child.setBackgroundColor(active ? palette.runBtnBg : palette.topBarBtnBg);
                    ((TextView) child).setTextColor(active ? palette.runBtnText : palette.topBarBtnText);
                }
            }
        };

        for (int i = 0; i < sections.size(); i++) {
            final int idx = i;
            TextView tab = UiFactory.createMonoButton(context, sections.get(i).getTitle(), 12f, 10, 6);
            tab.setGravity(Gravity.CENTER);
            tab.setOnClickListener(v -> {
                activeIndex[0] = idx;
                render.run();
            });
            tabRow.addView(tab, UiFactory.wrapWithRightMargin(context, 6));
        }

        render.run();

        AlertDialog.Builder builder = new AlertDialog.Builder(context)
                .setTitle("Referensi Cepat C (Offline)")
                .setView(container)
                .setNegativeButton("Tutup", null);

        if (listener != null) {
            builder.setPositiveButton("Sisipkan Contoh", (d, w) -> {
                String snippet = sections.get(activeIndex[0]).getSampleSnippet();
                listener.onInsertSnippet(snippet);
            });
        }
        builder.show();
    }
}
