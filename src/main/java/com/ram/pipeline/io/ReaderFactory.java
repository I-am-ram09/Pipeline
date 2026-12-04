package com.ram.pipeline.io;

import java.nio.file.Path;
import java.util.Locale;

/** Factory: picks the right RecordReader from the file extension. */
public final class ReaderFactory {
    private ReaderFactory() {}

    public static RecordReader forPath(Path path) {
        String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
        if (name.endsWith(".csv")) {
            return new CsvRecordReader();
        }
        if (name.endsWith(".jsonl") || name.endsWith(".ndjson")) {
            return new JsonLinesRecordReader();
        }
        throw new IllegalArgumentException("Unsupported file type (use .csv, .jsonl or .ndjson): " + name);
    }
}
