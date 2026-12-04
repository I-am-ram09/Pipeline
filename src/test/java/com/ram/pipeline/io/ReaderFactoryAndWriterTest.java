package com.ram.pipeline.io;

import static org.junit.jupiter.api.Assertions.*;

import com.ram.pipeline.model.DataRecord;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ReaderFactoryAndWriterTest {

    @TempDir
    Path tempDir;

    @Test
    void factoryPicksReaderByExtension() {
        assertInstanceOf(CsvRecordReader.class, ReaderFactory.forPath(Path.of("data.CSV")));
        assertInstanceOf(JsonLinesRecordReader.class, ReaderFactory.forPath(Path.of("data.jsonl")));
        assertInstanceOf(JsonLinesRecordReader.class, ReaderFactory.forPath(Path.of("data.ndjson")));
    }

    @Test
    void factoryRejectsUnknownExtension() {
        assertThrows(IllegalArgumentException.class, () -> ReaderFactory.forPath(Path.of("data.xml")));
    }

    @Test
    void writerOutputCanBeReadBackUnchanged() throws IOException {
        List<DataRecord> original = List.of(
                DataRecord.of("name", "Asha, K", "note", "says \"hi\""),
                DataRecord.of("name", "Ravi", "note", "plain"));
        Path file = tempDir.resolve("out.csv");
        new CsvRecordWriter().write(original, file);
        assertEquals(original, new CsvRecordReader().read(file));
    }

    @Test
    void writerUsesUnionOfFieldsAndLeavesGapsEmpty() throws IOException {
        List<DataRecord> records = List.of(DataRecord.of("a", "1"), DataRecord.of("a", "2", "b", "3"));
        Path file = tempDir.resolve("union.csv");
        new CsvRecordWriter().write(records, file);
        List<DataRecord> back = new CsvRecordReader().read(file);
        assertEquals("", back.get(0).get("b"));
        assertEquals("3", back.get(1).get("b"));
    }
}
