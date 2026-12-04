package com.ram.pipeline.model;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class DataRecordTest {

    @Test
    void ofBuildsRecordFromPairs() {
        DataRecord r = DataRecord.of("a", "1", "b", "2");
        assertEquals("1", r.get("a"));
        assertEquals("2", r.get("b"));
        assertTrue(r.has("a"));
        assertFalse(r.has("c"));
        assertNull(r.get("c"));
    }

    @Test
    void ofRejectsOddNumberOfArguments() {
        assertThrows(IllegalArgumentException.class, () -> DataRecord.of("a", "1", "b"));
    }

    @Test
    void withReturnsCopyAndLeavesOriginalUnchanged() {
        DataRecord original = DataRecord.of("a", "1");
        DataRecord changed = original.with("a", "2");
        assertEquals("1", original.get("a"));
        assertEquals("2", changed.get("a"));
    }

    @Test
    void numberParsesValidAndRejectsInvalid() {
        DataRecord r = DataRecord.of("n", " 12.5 ", "text", "abc");
        assertEquals(12.5, r.number("n"));
        assertThrows(IllegalArgumentException.class, () -> r.number("text"));
        assertThrows(IllegalArgumentException.class, () -> r.number("missing"));
    }

    @Test
    void recordsWithSameFieldsAreEqual() {
        assertEquals(DataRecord.of("a", "1"), DataRecord.of("a", "1"));
        assertEquals(DataRecord.of("a", "1").hashCode(), DataRecord.of("a", "1").hashCode());
        assertNotEquals(DataRecord.of("a", "1"), DataRecord.of("a", "2"));
    }

    @Test
    void numbersFormatDropsUselessDecimals() {
        assertEquals("12", Numbers.format(12.0));
        assertEquals("12.3457", Numbers.format(12.3456789));
        assertEquals("0.5", Numbers.format(0.5));
    }
}
