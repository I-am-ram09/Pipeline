package com.ram.pipeline.step;

import com.ram.pipeline.model.DataRecord;

import java.util.List;
import java.util.function.Predicate;

/** Keeps only the records that match a condition. Stateless. */
public final class FilterStep implements Step {
    private final String name;
    private final Predicate<DataRecord> condition;

    public FilterStep(String name, Predicate<DataRecord> condition) {
        this.name = name;
        this.condition = condition;
    }

    /** Keeps records whose field equals the given text. */
    public static FilterStep equalTo(String field, String value) {
        return new FilterStep("filter " + field + " = " + value, r -> value.equals(r.get(field)));
    }

    /** Keeps records whose numeric field is strictly greater than min. */
    public static FilterStep greaterThan(String field, double min) {
        return new FilterStep("filter " + field + " > " + min, r -> r.number(field) > min);
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public boolean isStateless() {
        return true;
    }

    @Override
    public List<DataRecord> apply(List<DataRecord> input) {
        return input.stream().filter(condition).toList();
    }
}
