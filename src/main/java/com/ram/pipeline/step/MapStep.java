package com.ram.pipeline.step;

import com.ram.pipeline.model.DataRecord;

import java.util.List;
import java.util.function.UnaryOperator;

/** Transforms one field of every record. Records without that field pass through unchanged. Stateless. */
public final class MapStep implements Step {
    private final String name;
    private final String field;
    private final UnaryOperator<String> transform;

    public MapStep(String name, String field, UnaryOperator<String> transform) {
        this.name = name;
        this.field = field;
        this.transform = transform;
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
        return input.stream()
                .map(r -> r.has(field) ? r.with(field, transform.apply(r.get(field))) : r)
                .toList();
    }
}
