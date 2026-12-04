package com.ram.pipeline.model;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * One row of data: an immutable, ordered mapping from field name to text value.
 * Every processing step receives and returns DataRecords and never modifies them in place.
 */
public final class DataRecord {
    private final Map<String, String> fields;

    public DataRecord(Map<String, String> fields) {
        this.fields = Collections.unmodifiableMap(new LinkedHashMap<>(fields));
    }

    /** Convenience factory: DataRecord.of("region", "North", "amount", "120"). */
    public static DataRecord of(String... keysAndValues) {
        if (keysAndValues.length % 2 != 0) {
            throw new IllegalArgumentException("Expected an even number of arguments (key, value pairs)");
        }
        Map<String, String> map = new LinkedHashMap<>();
        for (int i = 0; i < keysAndValues.length; i += 2) {
            map.put(keysAndValues[i], keysAndValues[i + 1]);
        }
        return new DataRecord(map);
    }

    /** Returns the value of a field, or null if the field does not exist. */
    public String get(String field) {
        return fields.get(field);
    }

    public boolean has(String field) {
        return fields.containsKey(field);
    }

    /** Parses a field as a number. Throws IllegalArgumentException if it is missing or not numeric. */
    public double number(String field) {
        String value = fields.get(field);
        if (value == null) {
            throw new IllegalArgumentException("Missing field: " + field);
        }
        try {
            return Double.parseDouble(value.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Field '" + field + "' is not numeric: " + value);
        }
    }

    /** Returns a copy of this record with one field added or replaced. */
    public DataRecord with(String field, String value) {
        Map<String, String> copy = new LinkedHashMap<>(fields);
        copy.put(field, value);
        return new DataRecord(copy);
    }

    public Set<String> fieldNames() {
        return fields.keySet();
    }

    public Map<String, String> asMap() {
        return fields;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof DataRecord other && fields.equals(other.fields);
    }

    @Override
    public int hashCode() {
        return fields.hashCode();
    }

    @Override
    public String toString() {
        return fields.toString();
    }
}
