package com.ram.pipeline.step;

import com.ram.pipeline.model.DataRecord;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Removes duplicate records, keeping the first occurrence of each and preserving the original order.
 *
 * Two records are duplicates when they have the same values in the chosen key fields. With no
 * key fields given, whole records are compared. A record that lacks a key field counts as having
 * a missing (null) value there, which is different from an empty string.
 *
 * Runs in O(n) time and O(d) extra space for d distinct keys, using a HashSet. It is not
 * stateless: to remove duplicates it must see every record, so it never runs on separate chunks.
 */
public final class DistinctStep implements Step {
    private final List<String> keyFields;

    /** Pass no fields to compare entire records. */
    public DistinctStep(String... keyFields) {
        this.keyFields = List.of(keyFields);
    }

    @Override
    public String name() {
        return keyFields.isEmpty()
                ? "distinct (whole record)"
                : "distinct by " + String.join(", ", keyFields);
    }

    @Override
    public List<DataRecord> apply(List<DataRecord> input) {
        Set<Object> seen = new HashSet<>();
        List<DataRecord> result = new ArrayList<>();
        for (DataRecord record : input) {
            if (seen.add(keyOf(record))) {
                result.add(record);
            }
        }
        return result;
    }

    private Object keyOf(DataRecord record) {
        if (keyFields.isEmpty()) {
            return record;
        }
        // Arrays.asList allows null elements (a missing field) and has value-based equals/hashCode.
        return Arrays.asList(keyFields.stream().map(record::get).toArray());
    }
}