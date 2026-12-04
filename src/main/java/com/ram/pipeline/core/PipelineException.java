package com.ram.pipeline.core;

/** Thrown when a step fails while a pipeline is running. */
public class PipelineException extends RuntimeException {
    public PipelineException(String message, Throwable cause) {
        super(message, cause);
    }
}
