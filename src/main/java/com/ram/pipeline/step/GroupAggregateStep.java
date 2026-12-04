package com.ram.pipeline.step;

import com.ram.pipeline.model.DataRecord;
import com.ram.pipeline.model.Numbers;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Groups records by one field and computes an aggregate of a numeric field for each group.
 * Uses a LinkedHashMap, so every record is visited once: O(n) time, O(g) extra space
 * for g distinct groups, and groups appear in first-seen order.
 */
public final class GroupAggregateStep implements Step {

    public enum Aggregation { COUNT, SUM, AVG, MIN, MAX }

    private final String groupField;
    private final Aggregation aggregation;
    private final String valueField;

    /** valueField may be null when the aggregation is COUNT. */
    public GroupAggregateStep(String groupField, Aggregation aggregation, String valueField) {
        if (aggregation != Aggregation.COUNT && valueField == null) {
            throw new IllegalArgumentException(aggregation + " needs a value field");
        }
        this.groupField = groupField;
        this.aggregation = aggregation;
        this.valueField = valueField;
    }

    /** The name of the column this step adds, e.g. "sum_amount" or "count". */
    public String outputField() {
        return aggregation == Aggregation.COUNT
                ? "count"
                : aggregation.name().toLowerCase() + "_" + valueField;
    }

    @Override
    public String name() {
        return "group by " + groupField + " " + outputField();
    }

    @Override
    public List<DataRecord> apply(List<DataRecord> input) {
        // Each accumulator holds: [count, sum, min, max]
        Map<String, double[]> groups = new LinkedHashMap<>();
        for (DataRecord record : input) {
            String key = record.get(groupField) == null ? "(missing)" : record.get(groupField);
            double[] acc = groups.computeIfAbsent(key,
                    k -> new double[] {0, 0, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY});
            acc[0]++;
            if (aggregation != Aggregation.COUNT) {
                double value = record.number(valueField);
                acc[1] += value;
                acc[2] = Math.min(acc[2], value);
                acc[3] = Math.max(acc[3], value);
            }
        }
        List<DataRecord> result = new ArrayList<>();
        for (Map.Entry<String, double[]> entry : groups.entrySet()) {
            double[] acc = entry.getValue();
            double value = switch (aggregation) {
                case COUNT -> acc[0];
                case SUM -> acc[1];
                case AVG -> acc[1] / acc[0];
                case MIN -> acc[2];
                case MAX -> acc[3];
            };
            result.add(DataRecord.of(groupField, entry.getKey(), outputField(), Numbers.format(value)));
        }
        return result;
    }
}
