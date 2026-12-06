package com.icl.codelabs_c.presentation;

import com.icl.codelabs_c.domain.model.CodeTemplate;
import com.icl.codelabs_c.domain.model.SourceFile;
import com.icl.codelabs_c.domain.port.CompilerRunner;
import com.icl.codelabs_c.domain.port.PreferencesRepository;
import com.icl.codelabs_c.domain.port.WorkspaceRepository;
import com.icl.codelabs_c.presentation.IdeContract.OutputType;
import com.icl.codelabs_c.presentation.theme.ThemePalette;

import java.util.List;

public final class IdePresenter implements IdeContract.Presenter, CompilerRunner.Listener {

    private final IdeContract.View view;
    private final WorkspaceRepository workspace;
    private final PreferencesRepository prefs;
    private final CompilerRunner compiler;

    private ThemePalette currentTheme;
    private SourceFile activeFile;
    private boolean compilerReady = false;

    public IdePresenter(
            IdeContract.View view,
            WorkspaceRepository workspace,
            PreferencesRepository prefs,
            CompilerRunner compiler) {
        this.view = view;
        this.workspace = workspace;
        this.prefs = prefs;
        this.compiler = compiler;
    }

    @Override
    public void start() {
        currentTheme = ThemePalette.byName(prefs.getThemeName());
        view.applyTheme(currentTheme);
        view.applyFontSize(prefs.getFontSizeSp());

        String lastFile = prefs.getLastOpenedFile();
        if (!workspace.exists(lastFile)) {
            workspace.save(new SourceFile(lastFile, CodeTemplate.INTERACTIVE.getCode()));
        }
        loadAndShowFile(lastFile);

        view.setTerminalStatus("SETUP...");
        view.appendTerminal("[Menyiapkan TinyCC & header standar C...]\n", OutputType.SYSTEM);
        compiler.prepareAsync(this);
    }

    @Override
    public void onPause() {
        persistActiveFile(false);
    }

    @Override
    public void stop() {
        compiler.stop();
    }

    @Override
    public void onToggleTheme() {
        currentTheme = currentTheme.next();
        prefs.setThemeName(currentTheme.name);
        view.applyTheme(currentTheme);
    }

    @Override
    public void onFontSizeSelected(float fontSizeSp) {
        prefs.setFontSizeSp(fontSizeSp);
        view.applyFontSize(prefs.getFontSizeSp());
    }

    @Override
    public float getCurrentFontSizeSp() {
        return prefs.getFontSizeSp();
    }

    @Override
    public void onSaveClicked() {
        persistActiveFile(true);
    }

    @Override
    public void onRunClicked() {
        if (!compilerReady) {
            view.showToast("TinyCC masih disiapkan, tunggu sebentar...");
            return;
        }
        persistActiveFile(false);
        view.ensureTerminalVisible();
        view.clearTerminal();
        view.appendTerminal("$ tcc -run " + activeFile.getName() + "\n", OutputType.SYSTEM);
        compiler.run(workspace.resolvePhysicalFile(activeFile.getName()), this);
    }

    @Override
    public void onStopClicked() {
        compiler.stop();
        view.setRunningState(false);
        view.setTerminalStatus("STOPPED");
        view.appendTerminal("\n[Dihentikan oleh pengguna]\n", OutputType.STDERR);
    }

    @Override
    public void onSendInput(String line) {
        if (!compiler.isRunning()) {
            view.showToast("Tidak ada program yang sedang berjalan");
            return;
        }
        view.appendTerminal(line + "\n", OutputType.INPUT_ECHO);
        compiler.sendInput(line);
    }

    @Override
    public void onCreateFile(String rawName) {
        persistActiveFile(false);
        String name = workspace.sanitizeName(rawName);
        if (name.isEmpty()) return;
        if (!workspace.exists(name)) {
            workspace.save(new SourceFile(name, CodeTemplate.HELLO_WORLD.getCode()));
        }
        loadAndShowFile(name);
    }

    @Override
    public void onOpenFile(String fileName) {
        persistActiveFile(false);
        loadAndShowFile(fileName);
    }

    @Override
    public void onFileImported(SourceFile importedFile) {
        persistActiveFile(false);
        String name = workspace.sanitizeName(importedFile.getName());
        if (name.isEmpty()) {
            name = "imported.c";
        }
        SourceFile toSave = new SourceFile(name, importedFile.getContent());
        workspace.save(toSave);
        loadAndShowFile(name);
        view.showToast("Berhasil import: " + name);
    }

    @Override
    public void onApplyTemplate(CodeTemplate template) {
        view.setEditorContent(template.getCode());
    }

    @Override
    public void onDeleteCurrentFile() {
        if (activeFile == null) return;
        List<String> files = workspace.listFileNames();
        if (files.size() <= 1) {
            view.showToast("Minimal harus ada 1 file di workspace");
            return;
        }
        workspace.delete(activeFile.getName());
        List<String> remaining = workspace.listFileNames();
        if (!remaining.isEmpty()) {
            loadAndShowFile(remaining.get(0));
        }
    }

    @Override
    public String getCurrentFileName() {
        return activeFile != null ? activeFile.getName() : "";
    }

    @Override
    public List<String> getWorkspaceFileNames() {
        return workspace.listFileNames();
    }

    @Override
    public void onEnvironmentReady() {
        compilerReady = true;
        view.setTerminalStatus("READY");
        view.appendTerminal("[TinyCC siap digunakan. Tekan RUN untuk eksekusi]\n", OutputType.SYSTEM);
    }

    @Override
    public void onExecutionStarted() {
        view.setTerminalStatus("RUNNING");
        view.setRunningState(true);
    }

    @Override
    public void onOutputReceived(String text, boolean isError) {
        view.appendTerminal(text, isError ? OutputType.STDERR : OutputType.STDOUT);
    }

    @Override
    public void onExecutionFinished(int exitCode) {
        view.setRunningState(false);
        view.setTerminalStatus("EXIT " + exitCode);
        if (exitCode == 0) {
            view.appendTerminal("\n[Program selesai (exit 0)]\n", OutputType.SYSTEM);
        } else {
            view.appendTerminal("\n[Program berhenti dengan kode " + exitCode + "]\n", OutputType.STDERR);
        }
    }

    private void loadAndShowFile(String fileName) {
        activeFile = workspace.load(fileName);
        prefs.setLastOpenedFile(fileName);
        view.displaySourceFile(activeFile);
    }

    private void persistActiveFile(boolean notify) {
        if (activeFile == null) return;
        activeFile = activeFile.withContent(view.readEditorContent());
        workspace.save(activeFile);
        if (notify) {
            view.showToast("Tersimpan: " + activeFile.getName());
        }
    }
}
