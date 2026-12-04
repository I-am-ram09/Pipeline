package com.ram.pipeline.io;

import com.ram.pipeline.model.DataRecord;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Writes records to a CSV file. The header is the union of all field names, in first-seen order. */
public class CsvRecordWriter {

    public void write(List<DataRecord> records, Path path) throws IOException {
        Set<String> header = new LinkedHashSet<>();
        for (DataRecord record : records) {
            header.addAll(record.fieldNames());
        }
        List<String> lines = new ArrayList<>();
        lines.add(String.join(",", header.stream().map(CsvRecordWriter::escape).toList()));
        for (DataRecord record : records) {
            List<String> cells = new ArrayList<>();
            for (String field : header) {
                String value = record.get(field);
                cells.add(escape(value == null ? "" : value));
            }
            lines.add(String.join(",", cells));
        }
        Files.write(path, lines, StandardCharsets.UTF_8);
    }

    private static String escape(String value) {
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
