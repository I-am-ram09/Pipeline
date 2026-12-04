package com.ram.pipeline.step;

import com.ram.pipeline.model.DataRecord;

import java.util.List;

/**
 * Strategy interface: one processing step in a pipeline.
 * New behaviour is added by writing a new Step, without changing existing code.
 */
public interface Step {

    /** A short name used in logs and error messages. */
    String name();

    /** Takes a list of records and returns the processed list. Must not modify the input. */
    List<DataRecord> apply(List<DataRecord> input);

    /**
     * True if each record can be processed independently of all others (filter, map).
     * Such steps can safely run on separate chunks in parallel. Steps that need to see
     * all records at once (sort, group, top N) must return false.
     */
    default boolean isStateless() {
        return false;
    }
}
