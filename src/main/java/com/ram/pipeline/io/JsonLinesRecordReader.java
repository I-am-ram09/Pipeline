package com.ram.pipeline.io;

import com.ram.pipeline.model.DataRecord;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Reads a JSON Lines file: one flat JSON object per line. */
public class JsonLinesRecordReader implements RecordReader {

    @Override
    public List<DataRecord> read(Path path) throws IOException {
        List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
        List<DataRecord> records = new ArrayList<>();
        int lineNumber = 0;
        for (String line : lines) {
            lineNumber++;
            if (line.isBlank()) {
                continue;
            }
            try {
                records.add(new DataRecord(FlatJsonParser.parse(line)));
            } catch (IllegalArgumentException e) {
                throw new IOException("Line " + lineNumber + ": " + e.getMessage(), e);
            }
        }
        return records;
    }
}
