package com.icl.codelabs_c.presentation;

import com.icl.codelabs_c.domain.model.CodeTemplate;
import com.icl.codelabs_c.domain.model.Challenge;
import com.icl.codelabs_c.domain.model.CompilerDiagnostic;
import com.icl.codelabs_c.domain.model.SourceFile;
import com.icl.codelabs_c.presentation.theme.ThemePalette;

import java.util.List;
import java.util.Set;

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
        void applyWordWrap(boolean enabled);
        void displaySourceFile(SourceFile file);
        void updateFileHeader(String fileName, boolean isDirty);
        void updateWorkspaceTabs(List<String> fileNames, String activeFileName, boolean isDirty);
        String readEditorContent();
        void setEditorContent(String content);
        void setRunningState(boolean running);
        void setTerminalInputEnabled(boolean enabled);
        void setTerminalStatus(String status);
        void clearTerminal();
        void ensureTerminalVisible();
        void appendTerminal(String text, OutputType type);
        void updateDiagnostics(List<CompilerDiagnostic> diagnostics);
        void jumpEditorToLine(int line);
        void showDebugLine(int line);
        void clearDebugLine();
        void setBreakpoints(Set<Integer> lines);
        void showDebugBar();
        void hideDebugBar();
        void showToast(String message);
        void showChallengeBar(String title, boolean completed);
        void hideChallengeBar();
        void showChallengeProgress();
        void hideChallengeProgress();
        void showChallengeResult(boolean passed, String expected, String actual, String errors);
    }

    interface Presenter {
        void start();
        void stop();
        void onPause();
        void onToggleTheme();
        void onThemeSelected(String themeName);
        void onFontSizeSelected(float fontSizeSp);
        float getCurrentFontSizeSp();
        void onToggleWordWrap();
        boolean isWordWrapEnabled();
        void onToggleWarnings();
        boolean isWarningsEnabled();
        String getRunArgs();
        void onRunArgsChanged(String rawArgs);
        void onRunWithArgs(String rawArgs);
        void onEditorTextChanged(String currentText);
        void onSaveClicked();
        void onRunClicked();
        void onStopClicked();
        void onSendInput(String line);
        void onCreateFile(String rawName);
        void onOpenFile(String fileName);
        void onCloseTab(String fileName);
        void onRenameFile(String oldName, String rawNewName);
        void onDeleteFile(String fileName);
        void onFileImported(SourceFile importedFile);
        void onApplyTemplate(CodeTemplate template);
        void onDeleteCurrentFile();
        void onDiagnosticSelected(CompilerDiagnostic diagnostic);
        void onToggleBreakpoint(int line);
        void onClearBreakpoints();
        void onDebugRun();
        void onDebugContinue();
        void onDebugStop();
        String getCurrentFileName();
        List<String> getWorkspaceFileNames();
        void onStartChallenge(Challenge challenge);
        void onCheckChallenge();
        void onCancelChallengeCheck();
        void onExitChallenge();
        Challenge getActiveChallenge();
        boolean isChallengeCompleted(String challengeId);
        List<String> getCompletedChallengeIds();
    }
}
