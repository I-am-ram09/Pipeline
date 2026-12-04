package com.ram.pipeline.io;

import static org.junit.jupiter.api.Assertions.*;

import com.ram.pipeline.model.DataRecord;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class JsonLinesRecordReaderTest {

    @TempDir
    Path tempDir;

    @Test
    void readsOneObjectPerLine() throws IOException {
        Path file = tempDir.resolve("a.jsonl");
        Files.writeString(file, "{\"name\":\"Asha\",\"score\":90}\n{\"name\":\"Ravi\",\"ok\":true,\"note\":null}\n");
        List<DataRecord> records = new JsonLinesRecordReader().read(file);
        assertEquals(2, records.size());
        assertEquals(DataRecord.of("name", "Asha", "score", "90"), records.get(0));
        assertEquals("true", records.get(1).get("ok"));
        assertEquals("", records.get(1).get("note"));
    }

    @Test
    void parsesEscapesAndWhitespace() {
        Map<String, String> m = FlatJsonParser.parse("  { \"q\" : \"a\\\"b\\n\\u0041\" , \"n\" : -3.5 }  ");
        assertEquals("a\"b\nA", m.get("q"));
        assertEquals("-3.5", m.get("n"));
    }

    @Test
    void emptyObjectIsAllowed() {
        assertTrue(FlatJsonParser.parse("{}").isEmpty());
    }

    @Test
    void rejectsNestedValuesAndBadSyntax() {
        assertThrows(IllegalArgumentException.class, () -> FlatJsonParser.parse("{\"a\":{\"b\":1}}"));
        assertThrows(IllegalArgumentException.class, () -> FlatJsonParser.parse("{\"a\":[1,2]}"));
        assertThrows(IllegalArgumentException.class, () -> FlatJsonParser.parse("{\"a\":1"));
        assertThrows(IllegalArgumentException.class, () -> FlatJsonParser.parse("{\"a\":abc}"));
        assertThrows(IllegalArgumentException.class, () -> FlatJsonParser.parse("{\"a\":1} extra"));
        assertThrows(IllegalArgumentException.class, () -> FlatJsonParser.parse("{\"a\":\"unterminated}"));
    }

    @Test
    void errorMessageIncludesLineNumber() throws IOException {
        Path file = tempDir.resolve("bad.jsonl");
        Files.writeString(file, "{\"a\":1}\n{oops}\n");
        IOException e = assertThrows(IOException.class, () -> new JsonLinesRecordReader().read(file));
        assertTrue(e.getMessage().startsWith("Line 2"));
    }
}
