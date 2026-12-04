package com.ram.pipeline.core;

/**
 * Observer interface: get notified as a pipeline runs.
 * All methods have empty defaults, so a listener only overrides what it cares about.
 */
public interface PipelineListener {
    default void onStepStarted(String stepName, int inputSize) {}

    default void onStepFinished(String stepName, int outputSize, long elapsedNanos) {}

    default void onStepFailed(String stepName, Exception error) {}
}
