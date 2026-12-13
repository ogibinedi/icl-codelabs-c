package com.icl.codelabs_c.presentation;

import com.icl.codelabs_c.domain.model.CodeTemplate;
import com.icl.codelabs_c.domain.model.Challenge;
import com.icl.codelabs_c.domain.model.ChallengeCatalog;
import com.icl.codelabs_c.domain.model.CompilerDiagnostic;
import com.icl.codelabs_c.domain.model.CompilerOptions;
import com.icl.codelabs_c.domain.model.SourceFile;
import com.icl.codelabs_c.domain.port.CompilerRunner;
import com.icl.codelabs_c.domain.port.PreferencesRepository;
import com.icl.codelabs_c.domain.port.WorkspaceRepository;
import com.icl.codelabs_c.domain.util.DebugInstrumenter;
import com.icl.codelabs_c.domain.util.SimpleLinter;
import com.icl.codelabs_c.domain.util.StdinDetector;
import com.icl.codelabs_c.domain.util.TccDiagnosticParser;
import com.icl.codelabs_c.domain.util.OutputNormalizer;
import com.icl.codelabs_c.domain.util.TccErrorHints;
import com.icl.codelabs_c.presentation.IdeContract.OutputType;
import com.icl.codelabs_c.presentation.theme.ThemePalette;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class IdePresenter implements IdeContract.Presenter, CompilerRunner.Listener {

    private final IdeContract.View view;
    private final WorkspaceRepository workspace;
    private final PreferencesRepository prefs;
    private final CompilerRunner compiler;

    private ThemePalette currentTheme;
    private SourceFile activeFile;
    private Challenge activeChallenge;
    private String savedContent = "";
    private boolean isDirty = false;
    private boolean compilerReady = false;

    private final StringBuilder stderrLineBuffer = new StringBuilder();
    private final List<CompilerDiagnostic> runDiagnostics = new ArrayList<>();
    private final List<String> openTabs = new ArrayList<>();
    private final Map<String, Set<Integer>> breakpointsByFile = new HashMap<>();

    private static final Pattern DEBUG_BREAK_LINE = Pattern.compile("\\[DBG\\] baris (\\d+)");

    private boolean debugSession = false;
    private File debugScratchFile;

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
        view.applyWordWrap(prefs.isWordWrapEnabled());

        String lastFile = prefs.getLastOpenedFile();
        if (!workspace.exists(lastFile)) {
            workspace.save(new SourceFile(lastFile, CodeTemplate.INTERACTIVE.getCode()));
        }
        initOpenTabs(lastFile);
        loadAndShowFile(lastFile);
        restoreActiveChallenge();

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
        if (debugScratchFile != null) {
            debugScratchFile.delete();
            debugScratchFile = null;
        }
        debugSession = false;
    }

    @Override
    public void onToggleTheme() {
        currentTheme = currentTheme.next();
        prefs.setThemeName(currentTheme.name);
        view.applyTheme(currentTheme);
    }

    @Override
    public void onThemeSelected(String themeName) {
        ThemePalette selected = ThemePalette.byName(themeName);
        if (selected.name.equals(currentTheme.name)) {
            return;
        }
        currentTheme = selected;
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
    public void onToggleWordWrap() {
        boolean next = !prefs.isWordWrapEnabled();
        prefs.setWordWrapEnabled(next);
        view.applyWordWrap(next);
        view.showToast("Word Wrap: " + (next ? "ON" : "OFF"));
    }

    @Override
    public boolean isWordWrapEnabled() {
        return prefs.isWordWrapEnabled();
    }

    @Override
    public void onToggleWarnings() {
        boolean next = !prefs.isWarningsEnabled();
        prefs.setWarningsEnabled(next);
        view.showToast("Compiler Warnings (-W): " + (next ? "ON" : "OFF"));
    }

    @Override
    public boolean isWarningsEnabled() {
        return prefs.isWarningsEnabled();
    }

    @Override
    public String getRunArgs() {
        return prefs.getRunArgs();
    }

    @Override
    public void onRunArgsChanged(String rawArgs) {
        prefs.setRunArgs(rawArgs);
    }

    @Override
    public void onRunWithArgs(String rawArgs) {
        prefs.setRunArgs(rawArgs);
        onRunClicked();
    }

    @Override
    public void onEditorTextChanged(String currentText) {
        if (activeFile == null) return;
        boolean nowDirty = !savedContent.equals(currentText);
        if (nowDirty != isDirty) {
            isDirty = nowDirty;
            view.updateFileHeader(activeFile.getName(), isDirty);
        }
        view.setTerminalInputEnabled(StdinDetector.usesStdin(currentText));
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
        if (activeFile == null) return;
        if (activeFile.getName().endsWith(".h")) {
            view.showToast("File .h adalah header. Buka file .c untuk menjalankan program.");
            return;
        }
        persistActiveFile(false);
        view.setTerminalInputEnabled(StdinDetector.usesStdin(activeFile.getContent()));
        stderrLineBuffer.setLength(0);
        runDiagnostics.clear();
        view.updateDiagnostics(Collections.emptyList());

        boolean warnings = prefs.isWarningsEnabled();
        List<String> args = CompilerOptions.parseArgs(prefs.getRunArgs());
        CompilerOptions options = new CompilerOptions(warnings, args);

        view.ensureTerminalVisible();
        view.clearTerminal();
        StringBuilder cmdEcho = new StringBuilder("$ tcc");
        if (warnings) {
            cmdEcho.append(" -W...");
        }
        cmdEcho.append(" -run ").append(activeFile.getName());
        String formattedArgs = CompilerOptions.formatArgsForDisplay(args);
        if (!formattedArgs.isEmpty()) {
            cmdEcho.append(' ').append(formattedArgs);
        }
        cmdEcho.append('\n');
        view.appendTerminal(cmdEcho.toString(), OutputType.SYSTEM);

        if (warnings) {
            // TinyCC tidak mendeteksi variabel tak terpakai / belum diisi.
            for (String w : SimpleLinter.lint(activeFile.getName(), view.readEditorContent())) {
                onOutputReceived(w + "\n", true);
            }
        }

        compiler.run(workspace.resolvePhysicalFile(activeFile.getName()), options, this);
    }

    @Override
    public void onStopClicked() {
        compiler.stop();
        if (debugSession) {
            finishDebugSession();
        }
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
            String initialCode = name.endsWith(".h")
                    ? CodeTemplate.createHeaderTemplate(name)
                    : CodeTemplate.HELLO_WORLD.getCode();
            workspace.save(new SourceFile(name, initialCode));
        }
        loadAndShowFile(name);
    }

    @Override
    public void onOpenFile(String fileName) {
        if (activeFile != null && activeFile.getName().equals(fileName)) return;
        persistActiveFile(false);
        loadAndShowFile(fileName);
    }

    @Override
    public void onCloseTab(String fileName) {
        if (fileName == null || fileName.isEmpty()) return;
        int idx = openTabs.indexOf(fileName);
        if (idx < 0) return;
        if (openTabs.size() <= 1) {
            view.showToast("Minimal 1 tab harus tetap terbuka");
            return;
        }
        boolean closingActive = activeFile != null && activeFile.getName().equals(fileName);
        if (closingActive) {
            persistActiveFile(false);
        }
        openTabs.remove(idx);
        prefs.setOpenTabs(openTabs);
        if (closingActive) {
            int nextIdx = Math.min(idx, openTabs.size() - 1);
            loadAndShowFile(openTabs.get(nextIdx));
        } else {
            refreshTabs();
        }
    }

    @Override
    public void onRenameFile(String oldName, String rawNewName) {
        if (oldName == null || oldName.isEmpty()) return;
        persistActiveFile(false);
        String newName = workspace.sanitizeName(rawNewName);
        if (newName.isEmpty()) {
            view.showToast("Nama file tidak valid");
            return;
        }
        if (oldName.equals(newName)) return;
        if (workspace.exists(newName)) {
            view.showToast("File " + newName + " sudah ada");
            return;
        }
        if (!workspace.rename(oldName, newName)) {
            view.showToast("Gagal mengganti nama file");
            return;
        }
        int oldIdx = openTabs.indexOf(oldName);
        if (oldIdx >= 0) {
            if (openTabs.contains(newName)) {
                openTabs.remove(oldIdx);
            } else {
                openTabs.set(oldIdx, newName);
            }
            prefs.setOpenTabs(openTabs);
        }
        Set<Integer> movedBreakpoints = breakpointsByFile.remove(oldName);
        if (movedBreakpoints != null) {
            breakpointsByFile.put(newName, movedBreakpoints);
        }
        view.showToast("Nama diubah: " + newName);
        if (activeFile != null && activeFile.getName().equals(oldName)) {
            loadAndShowFile(newName);
        } else {
            refreshTabs();
        }
    }

    @Override
    public void onDeleteFile(String fileName) {
        if (fileName == null || fileName.isEmpty()) return;
        List<String> files = workspace.listFileNames();
        if (files.size() <= 1) {
            view.showToast("Minimal harus ada 1 file di workspace");
            return;
        }
        boolean deletingActive = activeFile != null && activeFile.getName().equals(fileName);
        if (!deletingActive) {
            persistActiveFile(false);
        }
        workspace.delete(fileName);
        breakpointsByFile.remove(fileName);
        int removedIdx = openTabs.indexOf(fileName);
        if (removedIdx >= 0) {
            openTabs.remove(removedIdx);
        }
        if (deletingActive) {
            if (!openTabs.isEmpty()) {
                int nextIdx = removedIdx >= 0 ? Math.min(removedIdx, openTabs.size() - 1) : 0;
                prefs.setOpenTabs(openTabs);
                loadAndShowFile(openTabs.get(nextIdx));
            } else {
                List<String> remaining = workspace.listFileNames();
                if (!remaining.isEmpty()) {
                    prefs.setOpenTabs(openTabs);
                    loadAndShowFile(remaining.get(0));
                }
            }
        } else {
            prefs.setOpenTabs(openTabs);
            refreshTabs();
        }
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
        breakpointsByFile.remove(name);
        loadAndShowFile(name);
        view.showToast("Berhasil import: " + name);
    }

    @Override
    public void onApplyTemplate(CodeTemplate template) {
        view.setEditorContent(template.getCode());
        if (activeFile != null) {
            breakpointsByFile.remove(activeFile.getName());
            view.setBreakpoints(Collections.emptySet());
        }
    }

    @Override
    public void onDeleteCurrentFile() {
        if (activeFile == null) return;
        onDeleteFile(activeFile.getName());
    }

    @Override
    public void onToggleBreakpoint(int line) {
        if (activeFile == null) return;
        if (activeFile.getName().endsWith(".h")) {
            view.showToast("Breakpoint hanya untuk file .c");
            return;
        }
        if (!DebugInstrumenter.isSafeBreakpointLine(view.readEditorContent(), line)) {
            view.showToast("Breakpoint hanya di baris pernyataan yang diakhiri ';'");
            return;
        }
        Set<Integer> lines = breakpointsByFile.computeIfAbsent(
                activeFile.getName(), key -> new TreeSet<>());
        if (!lines.remove(line)) {
            lines.add(line);
        }
        view.setBreakpoints(lines);
        view.showToast(lines.contains(line)
                ? "Breakpoint dipasang di baris " + line
                : "Breakpoint baris " + line + " dihapus");
    }

    @Override
    public void onClearBreakpoints() {
        if (activeFile == null) return;
        Set<Integer> removed = breakpointsByFile.remove(activeFile.getName());
        view.setBreakpoints(Collections.emptySet());
        view.showToast(removed == null || removed.isEmpty()
                ? "Tidak ada breakpoint di file ini"
                : "Semua breakpoint dihapus");
    }

    @Override
    public void onDebugRun() {
        if (!compilerReady) {
            view.showToast("TinyCC masih disiapkan, tunggu sebentar...");
            return;
        }
        if (activeFile == null) return;
        if (activeFile.getName().endsWith(".h")) {
            view.showToast("File .h adalah header. Buka file .c untuk debug.");
            return;
        }
        if (compiler.isRunning()) {
            view.showToast("Hentikan program yang sedang berjalan dulu");
            return;
        }
        Set<Integer> lines = breakpointsByFile.get(activeFile.getName());
        if (lines == null || lines.isEmpty()) {
            view.showToast("Tekan lama gutter untuk memasang breakpoint dulu");
            return;
        }

        persistActiveFile(false);
        String instrumented = DebugInstrumenter.instrument(
                activeFile.getName(), activeFile.getContent(), lines);
        debugScratchFile = workspace.writeScratch(".codelabs_debug.c", instrumented);
        if (debugScratchFile == null) {
            view.showToast("Gagal menyiapkan file debug");
            return;
        }

        debugSession = true;
        view.ensureTerminalVisible();
        view.clearTerminal();
        view.showDebugBar();
        view.setTerminalInputEnabled(true);
        view.setTerminalStatus("DEBUG");
        view.appendTerminal("$ tcc -run " + activeFile.getName()
                + "  [debug: " + lines.size() + " breakpoint]\n", OutputType.SYSTEM);
        view.appendTerminal("[Debug] Program akan berhenti di breakpoint. "
                + "Tekan Lanjut untuk melanjutkan.\n", OutputType.SYSTEM);

        stderrLineBuffer.setLength(0);
        runDiagnostics.clear();
        view.updateDiagnostics(Collections.emptyList());
        compiler.run(debugScratchFile,
                new CompilerOptions(prefs.isWarningsEnabled(), Collections.emptyList()), this);
    }

    @Override
    public void onDebugContinue() {
        if (!debugSession) {
            view.showToast("Tidak ada sesi debug aktif");
            return;
        }
        if (!compiler.isRunning()) {
            view.showToast("Program sudah selesai");
            return;
        }
        view.appendTerminal("▶ Lanjut\n", OutputType.INPUT_ECHO);
        compiler.sendInput("");
    }

    @Override
    public void onDebugStop() {
        if (!debugSession) return;
        compiler.stop();
        finishDebugSession();
        view.setRunningState(false);
        view.setTerminalStatus("DEBUG STOPPED");
        view.appendTerminal("\n[Debug dihentikan]\n", OutputType.STDERR);
    }

    @Override
    public void onDiagnosticSelected(CompilerDiagnostic diagnostic) {
        if (diagnostic == null) return;
        String hint = TccErrorHints.hintFor(diagnostic.getMessage());
        if (!hint.isEmpty()) {
            view.showToast("Hint: " + hint);
        }
        String targetFile = diagnostic.getFileName();
        if (!targetFile.isEmpty()
                && (activeFile == null || !activeFile.getName().equals(targetFile))
                && workspace.exists(targetFile)) {
            persistActiveFile(false);
            loadAndShowFile(targetFile);
            view.updateDiagnostics(filterDiagnosticsForActiveFile());
        }
        view.jumpEditorToLine(diagnostic.getLine());
    }

    @Override
    public void onStartChallenge(Challenge challenge) {
        if (challenge == null) return;
        persistActiveFile(false);
        String fileName = challenge.getFileName();
        if (!workspace.exists(fileName)) {
            workspace.save(new SourceFile(fileName, challenge.getStarterCode()));
        }
        activeChallenge = null;
        loadAndShowFile(fileName);
        activeChallenge = challenge;
        prefs.setActiveChallengeId(challenge.getId());
        view.showChallengeBar(challenge.getTitle(), prefs.isChallengeCompleted(challenge.getId()));
        view.showToast("Latihan dimuat: " + challenge.getTitle());
    }

    @Override
    public void onCheckChallenge() {
        if (activeChallenge == null) {
            view.showToast("Pilih latihan dulu dari menu File > Latihan Soal");
            return;
        }
        if (!compilerReady) {
            view.showToast("TinyCC masih disiapkan, tunggu sebentar...");
            return;
        }
        if (compiler.isRunning()) {
            view.showToast("Hentikan program yang sedang berjalan dulu");
            return;
        }
        if (activeFile == null || activeFile.getName().endsWith(".h")) {
            view.showToast("Buka file .c latihan untuk mengecek jawaban");
            return;
        }

        persistActiveFile(false);
        final Challenge challenge = activeChallenge;
        final StringBuilder stdout = new StringBuilder();
        final StringBuilder stderr = new StringBuilder();
        view.showChallengeProgress();

        CompilerOptions options = new CompilerOptions(
                prefs.isWarningsEnabled(), Collections.emptyList());
        compiler.run(workspace.resolvePhysicalFile(activeFile.getName()), options,
                new CompilerRunner.Listener() {
                    @Override
                    public void onEnvironmentReady() {
                    }

                    @Override
                    public void onExecutionStarted() {
                        compiler.sendInputAndClose(challenge.getStdin());
                    }

                    @Override
                    public void onOutputReceived(String text, boolean isError) {
                        if (isError) {
                            stderr.append(text);
                        } else {
                            stdout.append(text);
                        }
                    }

                    @Override
                    public void onExecutionFinished(int exitCode, long durationMs) {
                        view.hideChallengeProgress();
                        String expected = OutputNormalizer.normalize(challenge.getExpectedOutput());
                        String actual = OutputNormalizer.normalize(stdout.toString());
                        boolean passed = exitCode == 0 && actual.equals(expected);
                        if (passed) {
                            prefs.setChallengeCompleted(challenge.getId(), true);
                            view.showChallengeBar(challenge.getTitle(), true);
                        }
                        String errors = OutputNormalizer.normalize(stderr.toString());
                        if (exitCode != 0 && errors.isEmpty()) {
                            errors = "Program berhenti dengan kode " + exitCode;
                        }
                        view.showChallengeResult(passed, expected, actual, errors);
                    }
                });
    }

    @Override
    public void onCancelChallengeCheck() {
        compiler.stop();
        view.hideChallengeProgress();
        view.showToast("Pengecekan dibatalkan");
    }

    @Override
    public void onExitChallenge() {
        if (activeChallenge == null) return;
        activeChallenge = null;
        prefs.setActiveChallengeId("");
        view.hideChallengeBar();
        view.showToast("Mode latihan ditutup");
    }

    @Override
    public Challenge getActiveChallenge() {
        return activeChallenge;
    }

    @Override
    public boolean isChallengeCompleted(String challengeId) {
        return prefs.isChallengeCompleted(challengeId);
    }

    @Override
    public List<String> getCompletedChallengeIds() {
        return prefs.getCompletedChallengeIds();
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
        if (isError && text != null) {
            processStderrForDiagnostics(text);
            if (debugSession) {
                Matcher matcher = DEBUG_BREAK_LINE.matcher(text);
                if (matcher.find()) {
                    try {
                        view.showDebugLine(Integer.parseInt(matcher.group(1)));
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        }
    }

    @Override
    public void onExecutionFinished(int exitCode, long durationMs) {
        flushStderrDiagnostics();
        if (debugSession) {
            finishDebugSession();
        }
        view.setRunningState(false);
        String durationText = formatDuration(durationMs);
        view.setTerminalStatus("EXIT " + exitCode + " • " + durationText);
        if (exitCode == 0) {
            view.appendTerminal("\n[Program selesai (exit 0) • " + durationText + "]\n", OutputType.SYSTEM);
        } else {
            view.appendTerminal("\n[Program berhenti dengan kode " + exitCode + " • " + durationText + "]\n",
                    OutputType.STDERR);
        }
    }

    private void processStderrForDiagnostics(String chunk) {
        stderrLineBuffer.append(chunk);
        boolean added = false;
        int nlIndex;
        while ((nlIndex = stderrLineBuffer.indexOf("\n")) >= 0) {
            String line = stderrLineBuffer.substring(0, nlIndex);
            stderrLineBuffer.delete(0, nlIndex + 1);
            CompilerDiagnostic diag = TccDiagnosticParser.parseLine(line);
            if (diag != null) {
                runDiagnostics.add(diag);
                added = true;
            }
        }
        if (added) {
            view.updateDiagnostics(new ArrayList<>(runDiagnostics));
        }
    }

    private void flushStderrDiagnostics() {
        if (stderrLineBuffer.length() == 0) return;
        String tail = stderrLineBuffer.toString();
        stderrLineBuffer.setLength(0);
        CompilerDiagnostic diag = TccDiagnosticParser.parseLine(tail);
        if (diag != null) {
            runDiagnostics.add(diag);
            view.updateDiagnostics(new ArrayList<>(runDiagnostics));
        }
    }

    private List<CompilerDiagnostic> filterDiagnosticsForActiveFile() {
        if (activeFile == null || runDiagnostics.isEmpty()) {
            return Collections.emptyList();
        }
        List<CompilerDiagnostic> filtered = new ArrayList<>();
        String name = activeFile.getName();
        for (CompilerDiagnostic d : runDiagnostics) {
            if (d.getFileName().isEmpty() || d.getFileName().equals(name)) {
                filtered.add(d);
            }
        }
        return filtered;
    }

    private static String formatDuration(long durationMs) {
        if (durationMs < 1000L) {
            return durationMs + " ms";
        }
        return String.format(java.util.Locale.US, "%.2f s", durationMs / 1000.0);
    }

    private void initOpenTabs(String lastFile) {
        openTabs.clear();
        List<String> saved = prefs.getOpenTabs();
        List<String> source = (saved == null) ? workspace.listFileNames() : saved;
        if (source != null) {
            for (String name : source) {
                if (name != null && !name.isEmpty() && workspace.exists(name) && !openTabs.contains(name)) {
                    openTabs.add(name);
                }
            }
        }
        if (!openTabs.contains(lastFile)) {
            openTabs.add(lastFile);
        }
        prefs.setOpenTabs(openTabs);
    }

    private void loadAndShowFile(String fileName) {
        if (debugSession) {
            compiler.stop();
            finishDebugSession();
        }
        if (!openTabs.contains(fileName)) {
            openTabs.add(fileName);
            prefs.setOpenTabs(openTabs);
        }
        activeFile = workspace.load(fileName);
        savedContent = activeFile.getContent();
        isDirty = false;
        prefs.setLastOpenedFile(fileName);
        view.displaySourceFile(activeFile);
        view.setTerminalInputEnabled(StdinDetector.usesStdin(savedContent));
        view.setBreakpoints(breakpointsFor(fileName));
        if (activeChallenge != null && !activeChallenge.getFileName().equals(fileName)) {
            activeChallenge = null;
            prefs.setActiveChallengeId("");
            view.hideChallengeBar();
        }
        refreshTabs();
    }

    private void refreshTabs() {
        String activeName = activeFile != null ? activeFile.getName() : "";
        view.updateWorkspaceTabs(new ArrayList<>(openTabs), activeName, isDirty);
    }

    private void finishDebugSession() {
        debugSession = false;
        if (debugScratchFile != null) {
            debugScratchFile.delete();
            debugScratchFile = null;
        }
        view.hideDebugBar();
        view.clearDebugLine();
        if (activeFile != null) {
            view.setTerminalInputEnabled(StdinDetector.usesStdin(view.readEditorContent()));
        }
    }

    private Set<Integer> breakpointsFor(String fileName) {
        Set<Integer> lines = breakpointsByFile.get(fileName);
        return lines == null ? Collections.emptySet() : new TreeSet<>(lines);
    }

    private void restoreActiveChallenge() {
        String id = prefs.getActiveChallengeId();
        if (id == null || id.isEmpty()) return;
        Challenge challenge = ChallengeCatalog.byId(id);
        if (challenge == null || activeFile == null
                || !challenge.getFileName().equals(activeFile.getName())) {
            prefs.setActiveChallengeId("");
            return;
        }
        activeChallenge = challenge;
        view.showChallengeBar(challenge.getTitle(), prefs.isChallengeCompleted(challenge.getId()));
    }


    private void persistActiveFile(boolean notify) {
        if (activeFile == null) return;
        String currentContent = view.readEditorContent();
        activeFile = activeFile.withContent(currentContent);
        workspace.save(activeFile);
        savedContent = currentContent;
        if (isDirty) {
            isDirty = false;
            view.updateFileHeader(activeFile.getName(), false);
        }
        if (notify) {
            view.showToast("Tersimpan: " + activeFile.getName());
        }
    }
}
