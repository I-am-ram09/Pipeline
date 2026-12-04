package com.ram.pipeline;

import com.ram.pipeline.core.Pipeline;
import com.ram.pipeline.model.DataRecord;

import java.util.ArrayList;
import java.util.List;

/**
 * Compares sequential and parallel runs on synthetic data with a deliberately CPU-heavy map step.
 * Usage: java -cp target/classes com.ram.pipeline.Benchmark [RECORD_COUNT] [THREADS]
 * Your numbers depend on your machine, so run it yourself and quote your own results.
 */
public class Benchmark {

    public static void main(String[] args) {
        int count = args.length > 0 ? Integer.parseInt(args[0]) : 200_000;
        int threads = args.length > 1 ? Integer.parseInt(args[1]) : Runtime.getRuntime().availableProcessors();

        List<DataRecord> data = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            data.add(DataRecord.of("id", String.valueOf(i), "value", String.valueOf(i % 1000)));
        }

        Pipeline pipeline = Pipeline.builder()
                .map("heavy transform", "value", Benchmark::heavy)
                .filterGreaterThan("value", 10)
                .build();

        // Warm up the JVM so the timings are fair.
        pipeline.run(data);
        pipeline.runParallel(data, threads, 10_000);

        long t0 = System.nanoTime();
        List<DataRecord> sequential = pipeline.run(data);
        long sequentialMs = (System.nanoTime() - t0) / 1_000_000;

        long t1 = System.nanoTime();
        List<DataRecord> parallel = pipeline.runParallel(data, threads, 10_000);
        long parallelMs = (System.nanoTime() - t1) / 1_000_000;

        System.out.printf("records=%d threads=%d%n", count, threads);
        System.out.printf("sequential: %d ms%n", sequentialMs);
        System.out.printf("parallel:   %d ms%n", parallelMs);
        System.out.printf("same result: %b%n", sequential.equals(parallel));
    }

    /** Burns some CPU so that parallelism has something to speed up. */
    private static String heavy(String value) {
        long x = Long.parseLong(value);
        for (int i = 0; i < 2_000; i++) {
            x = (x * 31 + i) % 1_000_003;
        }
        return String.valueOf(x % 1000);
    }
}
