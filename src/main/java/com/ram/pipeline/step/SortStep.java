package com.ram.pipeline.step;

import com.ram.pipeline.model.DataRecord;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Sorts records by one field, as numbers or as text. The sort is stable. O(n log n). */
public final class SortStep implements Step {
    private final String field;
    private final boolean numeric;
    private final boolean ascending;

    public SortStep(String field, boolean numeric, boolean ascending) {
        this.field = field;
        this.numeric = numeric;
        this.ascending = ascending;
    }

    @Override
    public String name() {
        return "sort by " + field + (ascending ? " asc" : " desc");
    }

    @Override
    public List<DataRecord> apply(List<DataRecord> input) {
        Comparator<DataRecord> comparator = numeric
                ? Comparator.comparingDouble(r -> r.number(field))
                : Comparator.comparing(r -> r.get(field) == null ? "" : r.get(field));
        if (!ascending) {
            comparator = comparator.reversed();
        }
        List<DataRecord> copy = new ArrayList<>(input);
        copy.sort(comparator);
        return copy;
    }
}
