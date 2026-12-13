package com.icl.codelabs_c.domain.port;

import com.icl.codelabs_c.domain.model.CompilerOptions;

import java.io.File;

public interface CompilerRunner {

    interface Listener {
        void onEnvironmentReady();
        void onExecutionStarted();
        void onOutputReceived(String text, boolean isError);
        void onExecutionFinished(int exitCode, long durationMs);
    }

    void prepareAsync(Listener listener);
    void run(File sourceFile, CompilerOptions options, Listener listener);
    boolean sendInput(String line);
    void sendInputAndClose(String text);
    void stop();
    boolean isRunning();
}
