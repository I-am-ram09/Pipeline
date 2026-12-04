package com.ram.pipeline.io;

import com.ram.pipeline.model.DataRecord;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads a CSV file whose first line is a header.
 * Supports quoted fields with commas and doubled quotes ("") inside quotes.
 * Limitation: a quoted field cannot span multiple lines.
 */
public class CsvRecordReader implements RecordReader {

    @Override
    public List<DataRecord> read(Path path) throws IOException {
        List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
        List<DataRecord> records = new ArrayList<>();
        List<String> header = null;
        int lineNumber = 0;
        for (String line : lines) {
            lineNumber++;
            if (line.isBlank()) {
                continue;
            }
            List<String> values = parseLine(line);
            if (header == null) {
                header = values;
                continue;
            }
            if (values.size() > header.size()) {
                throw new IOException("Line " + lineNumber + " has more values than the header");
            }
            Map<String, String> row = new LinkedHashMap<>();
            for (int i = 0; i < header.size(); i++) {
                row.put(header.get(i), i < values.size() ? values.get(i) : "");
            }
            records.add(new DataRecord(row));
        }
        return records;
    }

    /** Splits one CSV line into values, handling quotes. Visible for testing. */
    static List<String> parseLine(String line) {
        List<String> values = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        current.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    current.append(c);
                }
            } else if (c == '"') {
                inQuotes = true;
            } else if (c == ',') {
                values.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        values.add(current.toString());
        return values;
    }
}
