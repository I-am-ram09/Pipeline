package com.ram.pipeline.io;

import static org.junit.jupiter.api.Assertions.*;

import com.ram.pipeline.model.DataRecord;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CsvRecordReaderTest {

    @TempDir
    Path tempDir;

    private Path write(String name, String content) throws IOException {
        Path file = tempDir.resolve(name);
        Files.writeString(file, content);
        return file;
    }

    @Test
    void readsHeaderAndRows() throws IOException {
        Path file = write("a.csv", "name,score\nAsha,90\nRavi,75\n");
        List<DataRecord> records = new CsvRecordReader().read(file);
        assertEquals(2, records.size());
        assertEquals(DataRecord.of("name", "Asha", "score", "90"), records.get(0));
        assertEquals("75", records.get(1).get("score"));
    }

    @Test
    void handlesQuotedCommasAndDoubledQuotes() {
        List<String> values = CsvRecordReader.parseLine("a,\"b,c\",\"say \"\"hi\"\"\"");
        assertEquals(List.of("a", "b,c", "say \"hi\""), values);
    }

    @Test
    void skipsBlankLinesAndFillsShortRows() throws IOException {
        Path file = write("b.csv", "x,y,z\n\n1,2\n");
        List<DataRecord> records = new CsvRecordReader().read(file);
        assertEquals(1, records.size());
        assertEquals("", records.get(0).get("z"));
    }

    @Test
    void rejectsRowWithMoreValuesThanHeader() throws IOException {
        Path file = write("c.csv", "x,y\n1,2,3\n");
        IOException e = assertThrows(IOException.class, () -> new CsvRecordReader().read(file));
        assertTrue(e.getMessage().contains("Line 2"));
    }

    @Test
    void emptyFileGivesNoRecords() throws IOException {
        Path file = write("d.csv", "");
        assertTrue(new CsvRecordReader().read(file).isEmpty());
    }
}
