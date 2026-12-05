# Pipeline

![CI](https://github.com/I-am-ram09/Pipeline/actions/workflows/ci.yml/badge.svg)

A small, dependency-free Java library for processing tabular data. You read records from a CSV or JSON Lines file, pass them through a chain of steps (filter, transform, sort, group and aggregate, remove duplicates, top N), and write the result out. New steps can be added without changing existing code.

Built with Java 17, JUnit 5 and Mockito. No runtime dependencies.

## Requirements

- Java 17 or newer
- Maven 3.9 or newer

## Quick start

```bash
mvn -B verify                      # compile and run all tests

# Total sales per region, top 3:
java -cp target/classes com.ram.pipeline.App data/sales.csv region amount SUM 3

# Same, but also write the result to a CSV file:
java -cp target/classes com.ram.pipeline.App data/sales.csv region amount SUM 3 result.csv

# Compare sequential and parallel runs on synthetic data:
java -cp target/classes com.ram.pipeline.Benchmark 200000 4
```

Example output:

```
{region=North, sum_amount=3530}
{region=South, sum_amount=3050}
{region=East, sum_amount=2610}
```

## Using it as a library

```java
Pipeline pipeline = Pipeline.builder()
        .distinct("order_id")                         // drop duplicate orders
        .filterGreaterThan("amount", 500)
        .groupBy("region", Aggregation.SUM, "amount")
        .top("sum_amount", 3)
        .listener(new ConsoleLogListener())
        .build();

List<DataRecord> result = pipeline.run(records);
// or, for large inputs: pipeline.runParallel(records, 4, 10_000);
```

## Design

| Pattern | Where | Why |
|---|---|---|
| Strategy | `Step` interface and its implementations | Every processing step is interchangeable. Adding a new step means adding a class, not editing the pipeline. |
| Factory | `ReaderFactory` | Chooses `CsvRecordReader` or `JsonLinesRecordReader` from the file extension, so callers never name a concrete reader. |
| Builder | `Pipeline.Builder` | A pipeline is assembled in readable steps and is immutable once built. |
| Observer | `PipelineListener` | Logging and monitoring are separate from processing logic. Listeners only override the events they need. |

I deliberately did not use Singleton. Nothing in this project needs exactly one shared instance, and adding it would only make testing harder.

`DataRecord` is immutable: every step returns new records, so steps cannot interfere with each other and parallel execution is safe.

## Complexity

n is the number of records, g the number of distinct groups, d the number of distinct keys, and k the value of N in top N.

| Step | Time | Extra space | Notes |
|---|---|---|---|
| Filter, Map | O(n) | O(n) | Stateless, so they can run in parallel chunks |
| Sort | O(n log n) | O(n) | Stable sort on a copy |
| Group and aggregate | O(n) | O(g) | One pass using a `LinkedHashMap` |
| Distinct | O(n) | O(d) | One pass using a `HashSet` of keys, keeps the first occurrence and the original order |
| Top N | O(n log k) | O(k) | Min-heap of size k, faster than a full sort when k is much smaller than n |

## Parallel execution

`runParallel(input, threads, chunkSize)` splits the data into chunks, applies consecutive stateless steps (filter, map) to the chunks on a thread pool, and joins the results back in the original order. Steps that need all records at once (sort, group, distinct, top N) run on one thread. The result is always identical to `run`, and a test checks this.

How much faster it is depends on how many CPU cores your machine has and how heavy the step is. Run `Benchmark` on your own machine to see your own numbers.

## Tests

68 tests cover the following:
- record behaviour and number formatting
- the CSV reader and writer, including quotes, blank lines and malformed rows
- the hand-written JSON parser, including escapes and invalid input
- every step, including empty input, ties, stability and duplicate removal
- pipeline ordering, the builder, and error handling
- the Observer notifications, using Mockito mocks
- parallel results matching sequential results, order preservation and error propagation

GitHub Actions runs the tests on every push (`.github/workflows/ci.yml`).

## Limitations and next steps

- CSV fields cannot contain line breaks, and JSON Lines objects must be flat (no nested values).
- Everything is held in memory. Streaming very large files would need a different `Step` contract.
- Parallelism applies only to stateless steps (filter and map). A parallel group-by (partial aggregates merged at the end) would be a natural extension.
- A REST endpoint wrapping the pipeline would be a good next feature.