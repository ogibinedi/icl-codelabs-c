package com.icl.codelabs_c.data;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.icl.codelabs_c.domain.model.CompilerOptions;
import com.icl.codelabs_c.domain.port.CompilerRunner;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

public final class TccCompilerRunner implements CompilerRunner {

    private final Context appContext;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final File sysrootDir;
    private final SysrootExtractor extractor;

    private volatile Process activeProcess;
    private volatile OutputStream processStdin;
    private final AtomicInteger runGeneration = new AtomicInteger();

    public TccCompilerRunner(Context context) {
        this.appContext = context.getApplicationContext();
        this.sysrootDir = new File(this.appContext.getFilesDir(), "sysroot");
        this.extractor = new SysrootExtractor(this.appContext.getAssets(), this.sysrootDir);
    }

    @Override
    public void prepareAsync(Listener listener) {
        if (extractor.isReady()) {
            mainHandler.post(listener::onEnvironmentReady);
            return;
        }
        new Thread(() -> {
            try {
                extractor.extractIfNeeded();
                mainHandler.post(listener::onEnvironmentReady);
            } catch (Exception e) {
                mainHandler.post(() -> listener.onOutputReceived(
                        "Gagal menyiapkan header C: " + e.getMessage() + "\n", true));
            }
        }).start();
    }

    @Override
    public void run(File sourceFile, CompilerOptions options, Listener listener) {
        stop();
        final int generation = runGeneration.get();
        new Thread(() -> executeProcess(sourceFile, options, listener, generation)).start();
    }

    @Override
    public boolean sendInput(String line) {
        OutputStream stdin = processStdin;
        if (stdin == null || !isRunning()) return false;
        new Thread(() -> {
            try {
                stdin.write((line + "\n").getBytes(StandardCharsets.UTF_8));
                stdin.flush();
            } catch (IOException ignored) {
            }
        }).start();
        return true;
    }

    @Override
    public void sendInputAndClose(String text) {
        OutputStream stdin = processStdin;
        if (stdin == null || !isRunning()) return;
        final byte[] data = (text == null ? "" : text).getBytes(StandardCharsets.UTF_8);
        new Thread(() -> {
            try {
                if (data.length > 0) {
                    stdin.write(data);
                }
                stdin.flush();
            } catch (IOException ignored) {
            } finally {
                try {
                    stdin.close();
                } catch (IOException ignored) {
                }
            }
        }).start();
    }

    @Override
    public void stop() {
        Process proc;
        synchronized (this) {
            runGeneration.incrementAndGet();
            proc = activeProcess;
            activeProcess = null;
            processStdin = null;
        }
        if (proc != null) {
            try {
                proc.destroyForcibly();
            } catch (Exception ignored) {
            }
        }
    }

    @Override
    public boolean isRunning() {
        Process proc = activeProcess;
        if (proc == null) return false;
        try {
            proc.exitValue();
            return false;
        } catch (IllegalThreadStateException running) {
            return true;
        }
    }

    private void executeProcess(
            File sourceFile, CompilerOptions options, Listener listener, int generation) {
        long startNanos = System.nanoTime();
        try {
            String nativeDir = appContext.getApplicationInfo().nativeLibraryDir;
            File tccBin = new File(nativeDir, "libtcc_bin.so");
            if (!tccBin.exists()) {
                postIfCurrent(generation, () -> {
                    listener.onOutputReceived(
                            "Error: biner TinyCC tidak ditemukan di " + tccBin.getAbsolutePath() + "\n", true);
                    listener.onExecutionFinished(-1, 0L);
                });
                return;
            }

            ProcessBuilder pb = new ProcessBuilder(buildCommand(tccBin, sourceFile, options));
            pb.directory(sourceFile.getParentFile());
            configureLibraryPath(pb.environment(), nativeDir);

            startNanos = System.nanoTime();
            Process proc = pb.start();
            synchronized (this) {
                if (generation != runGeneration.get()) {
                    proc.destroyForcibly();
                    return;
                }
                activeProcess = proc;
                processStdin = proc.getOutputStream();
            }

            postIfCurrent(generation, listener::onExecutionStarted);

            Thread stdoutThread = new Thread(() -> relayStream(proc.getInputStream(), false, listener, generation));
            Thread stderrThread = new Thread(() -> relayStream(proc.getErrorStream(), true, listener, generation));
            stdoutThread.start();
            stderrThread.start();

            int exitCode = proc.waitFor();
            long durationMs = Math.max(0L, (System.nanoTime() - startNanos) / 1_000_000L);
            stdoutThread.join(1500);
            stderrThread.join(1500);

            if (activeProcess == proc) {
                activeProcess = null;
                processStdin = null;
            }
            postIfCurrent(generation, () -> listener.onExecutionFinished(exitCode, durationMs));
        } catch (Exception e) {
            long durationMs = Math.max(0L, (System.nanoTime() - startNanos) / 1_000_000L);
            synchronized (this) {
                if (generation == runGeneration.get()) {
                    activeProcess = null;
                    processStdin = null;
                }
            }
            postIfCurrent(generation, () -> {
                listener.onOutputReceived("Execution error: " + e.getMessage() + "\n", true);
                listener.onExecutionFinished(-1, durationMs);
            });
        }
    }

    private List<String> buildCommand(File tccBin, File sourceFile, CompilerOptions options) {
        List<String> cmd = new ArrayList<>();
        cmd.add(tccBin.getAbsolutePath());
        cmd.add("-B" + new File(sysrootDir, "tcc").getAbsolutePath());
        cmd.add("-nostdinc");
        if (sourceFile.getParentFile() != null) {
            cmd.add("-I" + sourceFile.getParentFile().getAbsolutePath());
        }
        cmd.add("-I" + new File(sysrootDir, "tcc/include").getAbsolutePath());
        cmd.add("-I" + new File(sysrootDir, "include").getAbsolutePath());
        cmd.add("-I" + new File(sysrootDir, "include/aarch64-linux-android").getAbsolutePath());
        cmd.add("-L/system/lib64");
        cmd.add("-include");
        cmd.add(new File(sysrootDir, "auto_flush.h").getAbsolutePath());
        if (options != null && options.isWarningsEnabled()) {
            cmd.add("-Wimplicit-function-declaration");
            cmd.add("-Wdiscarded-qualifiers");
        }
        cmd.add("-lm");
        cmd.add("-run");
        cmd.add(sourceFile.getAbsolutePath());
        if (options != null && !options.getProgramArgs().isEmpty()) {
            cmd.addAll(options.getProgramArgs());
        }
        return cmd;
    }

    private static void configureLibraryPath(Map<String, String> env, String nativeDir) {
        String existing = env.get("LD_LIBRARY_PATH");
        String value = (existing != null && !existing.isEmpty())
                ? nativeDir + ":" + existing
                : nativeDir + ":/system/lib64";
        env.put("LD_LIBRARY_PATH", value);
    }

    private void postIfCurrent(int generation, Runnable action) {
        mainHandler.post(() -> {
            if (generation == runGeneration.get()) action.run();
        });
    }

    private void relayStream(InputStream stream, boolean isError, Listener listener, int generation) {
        final StringBuilder pending = new StringBuilder();
        final boolean[] flushQueued = {false};
        char[] buffer = new char[1024];
        try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            int read;
            while ((read = reader.read(buffer)) != -1) {
                boolean shouldQueue;
                synchronized (pending) {
                    pending.append(buffer, 0, read);
                    shouldQueue = !flushQueued[0];
                    flushQueued[0] = true;
                }
                if (shouldQueue) {
                    postIfCurrent(generation, () -> {
                        String chunk;
                        synchronized (pending) {
                            chunk = pending.toString();
                            pending.setLength(0);
                            flushQueued[0] = false;
                        }
                        listener.onOutputReceived(chunk, isError);
                    });
                }
            }
        } catch (IOException ignored) {
        }
    }
}
