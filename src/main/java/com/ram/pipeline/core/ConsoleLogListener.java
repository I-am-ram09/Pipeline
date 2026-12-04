package com.ram.pipeline.core;

import java.io.PrintStream;

/** A listener that prints one line per event to a stream (standard error by default). */
public class ConsoleLogListener implements PipelineListener {
    private final PrintStream out;

    public ConsoleLogListener() {
        this(System.err);
    }

    public ConsoleLogListener(PrintStream out) {
        this.out = out;
    }

    @Override
    public void onStepStarted(String stepName, int inputSize) {
        out.printf("[start]  %s (%d records in)%n", stepName, inputSize);
    }

    @Override
    public void onStepFinished(String stepName, int outputSize, long elapsedNanos) {
        out.printf("[done]   %s (%d records out, %.2f ms)%n", stepName, outputSize, elapsedNanos / 1_000_000.0);
    }

    @Override
    public void onStepFailed(String stepName, Exception error) {
        out.printf("[failed] %s: %s%n", stepName, error.getMessage());
    }
}
