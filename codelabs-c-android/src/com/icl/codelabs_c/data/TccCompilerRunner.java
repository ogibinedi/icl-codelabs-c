package com.icl.codelabs_c.data;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.icl.codelabs_c.domain.port.CompilerRunner;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

public final class TccCompilerRunner implements CompilerRunner {

    private final Context appContext;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final File sysrootDir;
    private final SysrootExtractor extractor;

    private volatile Process activeProcess;
    private volatile OutputStream processStdin;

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
    public void run(File sourceFile, Listener listener) {
        stop();
        new Thread(() -> executeProcess(sourceFile, listener)).start();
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
    public void stop() {
        Process proc = activeProcess;
        activeProcess = null;
        processStdin = null;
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

    private void executeProcess(File sourceFile, Listener listener) {
        try {
            String nativeDir = appContext.getApplicationInfo().nativeLibraryDir;
            File tccBin = new File(nativeDir, "libtcc_bin.so");
            if (!tccBin.exists()) {
                mainHandler.post(() -> {
                    listener.onOutputReceived(
                            "Error: biner TinyCC tidak ditemukan di " + tccBin.getAbsolutePath() + "\n", true);
                    listener.onExecutionFinished(-1);
                });
                return;
            }

            ProcessBuilder pb = new ProcessBuilder(buildCommand(tccBin, sourceFile));
            pb.directory(sourceFile.getParentFile());
            configureLibraryPath(pb.environment(), nativeDir);

            Process proc = pb.start();
            activeProcess = proc;
            processStdin = proc.getOutputStream();

            mainHandler.post(listener::onExecutionStarted);

            Thread stdoutThread = new Thread(() -> relayStream(proc.getInputStream(), false, listener));
            Thread stderrThread = new Thread(() -> relayStream(proc.getErrorStream(), true, listener));
            stdoutThread.start();
            stderrThread.start();

            int exitCode = proc.waitFor();
            stdoutThread.join(1500);
            stderrThread.join(1500);

            if (activeProcess == proc) {
                activeProcess = null;
                processStdin = null;
            }
            mainHandler.post(() -> listener.onExecutionFinished(exitCode));
        } catch (Exception e) {
            activeProcess = null;
            processStdin = null;
            mainHandler.post(() -> {
                listener.onOutputReceived("Execution error: " + e.getMessage() + "\n", true);
                listener.onExecutionFinished(-1);
            });
        }
    }

    private List<String> buildCommand(File tccBin, File sourceFile) {
        return Arrays.asList(
                tccBin.getAbsolutePath(),
                "-B" + new File(sysrootDir, "tcc").getAbsolutePath(),
                "-nostdinc",
                "-I" + new File(sysrootDir, "tcc/include").getAbsolutePath(),
                "-I" + new File(sysrootDir, "include").getAbsolutePath(),
                "-I" + new File(sysrootDir, "include/aarch64-linux-android").getAbsolutePath(),
                "-L/system/lib64",
                "-include", new File(sysrootDir, "auto_flush.h").getAbsolutePath(),
                "-lm",
                "-run", sourceFile.getAbsolutePath()
        );
    }

    private static void configureLibraryPath(Map<String, String> env, String nativeDir) {
        String existing = env.get("LD_LIBRARY_PATH");
        String value = (existing != null && !existing.isEmpty())
                ? nativeDir + ":" + existing
                : nativeDir + ":/system/lib64";
        env.put("LD_LIBRARY_PATH", value);
    }

    private void relayStream(InputStream stream, boolean isError, Listener listener) {
        byte[] buffer = new byte[1024];
        try {
            int read;
            while ((read = stream.read(buffer)) != -1) {
                String chunk = new String(buffer, 0, read, StandardCharsets.UTF_8);
                mainHandler.post(() -> listener.onOutputReceived(chunk, isError));
            }
        } catch (IOException ignored) {
        }
    }
}
