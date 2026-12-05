package com.ram.pipeline.core;

import com.ram.pipeline.model.DataRecord;
import com.ram.pipeline.step.DistinctStep;
import com.ram.pipeline.step.FilterStep;
import com.ram.pipeline.step.GroupAggregateStep;
import com.ram.pipeline.step.GroupAggregateStep.Aggregation;
import com.ram.pipeline.step.MapStep;
import com.ram.pipeline.step.SortStep;
import com.ram.pipeline.step.Step;
import com.ram.pipeline.step.TopNStep;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.UnaryOperator;

/**
 * An ordered chain of Steps. Build one with {@link #builder()}, then call
 * {@link #run} or {@link #runParallel}. Registered listeners are notified about every step.
 */
public final class Pipeline {
    private final List<Step> steps;
    private final List<PipelineListener> listeners;

    private Pipeline(List<Step> steps, List<PipelineListener> listeners) {
        this.steps = List.copyOf(steps);
        this.listeners = List.copyOf(listeners);
    }

    public static Builder builder() {
        return new Builder();
    }

    public List<String> stepNames() {
        return steps.stream().map(Step::name).toList();
    }

    /** Runs every step one after another on the calling thread. */
    public List<DataRecord> run(List<DataRecord> input) {
        List<DataRecord> current = List.copyOf(input);
        for (Step step : steps) {
            current = execute(step, current, step::apply);
        }
        return current;
    }

    /**
     * Like {@link #run}, but stateless steps (filter, map) are applied to chunks of the data on
     * several threads. The result is identical to {@link #run}: chunks are joined back in order.
     * Stateful steps (sort, group, top N) still run on one thread because they need all records.
     */
    public List<DataRecord> runParallel(List<DataRecord> input, int threads, int chunkSize) {
        if (threads <= 0 || chunkSize <= 0) {
            throw new IllegalArgumentException("threads and chunkSize must be positive");
        }
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            List<DataRecord> current = List.copyOf(input);
            for (Step step : steps) {
                if (step.isStateless()) {
                    current = execute(step, current, in -> applyInChunks(step, in, pool, chunkSize));
                } else {
                    current = execute(step, current, step::apply);
                }
            }
            return current;
        } finally {
            pool.shutdown();
        }
    }

    private List<DataRecord> execute(Step step, List<DataRecord> input,
                                     UnaryOperator<List<DataRecord>> work) {
        String name = step.name();
        listeners.forEach(l -> l.onStepStarted(name, input.size()));
        long start = System.nanoTime();
        try {
            List<DataRecord> output = work.apply(input);
            long elapsed = System.nanoTime() - start;
            listeners.forEach(l -> l.onStepFinished(name, output.size(), elapsed));
            return output;
        } catch (RuntimeException e) {
            listeners.forEach(l -> l.onStepFailed(name, e));
            throw new PipelineException("Step '" + name + "' failed: " + e.getMessage(), e);
        }
    }

    private List<DataRecord> applyInChunks(Step step, List<DataRecord> input,
                                           ExecutorService pool, int chunkSize) {
        if (input.size() <= chunkSize) {
            return step.apply(input);
        }
        List<Future<List<DataRecord>>> futures = new ArrayList<>();
        for (int from = 0; from < input.size(); from += chunkSize) {
            List<DataRecord> chunk = input.subList(from, Math.min(from + chunkSize, input.size()));
            Callable<List<DataRecord>> task = () -> step.apply(chunk);
            futures.add(pool.submit(task));
        }
        List<DataRecord> merged = new ArrayList<>(input.size());
        try {
            for (Future<List<DataRecord>> future : futures) {
                merged.addAll(future.get());
            }
        } catch (ExecutionException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException runtime) {
                throw runtime;
            }
            throw new PipelineException("Chunk processing failed", cause);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new PipelineException("Pipeline was interrupted", e);
        }
        return merged;
    }

    /** Builder pattern: assemble a pipeline with readable, chained calls. */
    public static final class Builder {
        private final List<Step> steps = new ArrayList<>();
        private final List<PipelineListener> listeners = new ArrayList<>();

        public Builder step(Step step) {
            steps.add(step);
            return this;
        }

        public Builder filterEquals(String field, String value) {
            return step(FilterStep.equalTo(field, value));
        }

        public Builder filterGreaterThan(String field, double min) {
            return step(FilterStep.greaterThan(field, min));
        }

        public Builder map(String name, String field, UnaryOperator<String> transform) {
            return step(new MapStep(name, field, transform));
        }

        public Builder sortBy(String field, boolean numeric, boolean ascending) {
            return step(new SortStep(field, numeric, ascending));
        }

        public Builder groupBy(String groupField, Aggregation aggregation, String valueField) {
            return step(new GroupAggregateStep(groupField, aggregation, valueField));
        }

        /** Removes duplicate records, keeping the first of each. No fields means whole-record comparison. */
        public Builder distinct(String... keyFields) {
            return step(new DistinctStep(keyFields));
        }

        public Builder top(String field, int n) {
            return step(new TopNStep(field, n));
        }

        public Builder listener(PipelineListener listener) {
            listeners.add(listener);
            return this;
        }

        public Pipeline build() {
            if (steps.isEmpty()) {
                throw new IllegalStateException("A pipeline needs at least one step");
            }
            return new Pipeline(steps, listeners);
        }
    }
}