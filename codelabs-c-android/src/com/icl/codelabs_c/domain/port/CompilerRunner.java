package com.icl.codelabs_c.domain.port;

import java.io.File;

public interface CompilerRunner {

    interface Listener {
        void onEnvironmentReady();
        void onExecutionStarted();
        void onOutputReceived(String text, boolean isError);
        void onExecutionFinished(int exitCode);
    }

    void prepareAsync(Listener listener);
    void run(File sourceFile, Listener listener);
    boolean sendInput(String line);
    void stop();
    boolean isRunning();
}
