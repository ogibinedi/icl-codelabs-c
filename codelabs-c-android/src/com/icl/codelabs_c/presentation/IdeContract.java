package com.icl.codelabs_c.presentation;

import com.icl.codelabs_c.domain.model.CodeTemplate;
import com.icl.codelabs_c.domain.model.SourceFile;
import com.icl.codelabs_c.presentation.theme.ThemePalette;

import java.util.List;

public interface IdeContract {

    enum OutputType {
        STDOUT,
        STDERR,
        INPUT_ECHO,
        SYSTEM
    }

    interface View {
        void applyTheme(ThemePalette palette);
        void applyFontSize(float fontSizeSp);
        void displaySourceFile(SourceFile file);
        String readEditorContent();
        void setEditorContent(String content);
        void setRunningState(boolean running);
        void setTerminalStatus(String status);
        void clearTerminal();
        void ensureTerminalVisible();
        void appendTerminal(String text, OutputType type);
        void showToast(String message);
    }

    interface Presenter {
        void start();
        void stop();
        void onPause();
        void onToggleTheme();
        void onFontSizeSelected(float fontSizeSp);
        float getCurrentFontSizeSp();
        void onSaveClicked();
        void onRunClicked();
        void onStopClicked();
        void onSendInput(String line);
        void onCreateFile(String rawName);
        void onOpenFile(String fileName);
        void onFileImported(SourceFile importedFile);
        void onApplyTemplate(CodeTemplate template);
        void onDeleteCurrentFile();
        String getCurrentFileName();
        List<String> getWorkspaceFileNames();
    }
}
