package com.ram.pipeline.step;

import static org.junit.jupiter.api.Assertions.*;

import com.ram.pipeline.core.Pipeline;
import com.ram.pipeline.model.DataRecord;
import com.ram.pipeline.step.GroupAggregateStep.Aggregation;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class DistinctStepTest {

    private static List<DataRecord> orders() {
        return List.of(
                DataRecord.of("customer", "asha", "product", "laptop", "amount", "100"),
                DataRecord.of("customer", "ravi", "product", "phone", "amount", "50"),
                DataRecord.of("customer", "asha", "product", "laptop", "amount", "100"),
                DataRecord.of("customer", "asha", "product", "phone", "amount", "70"),
                DataRecord.of("customer", "ravi", "product", "phone", "amount", "55"));
    }

    @Test
    void wholeRecordModeRemovesOnlyExactDuplicates() {
        List<DataRecord> out = new DistinctStep().apply(orders());
        assertEquals(4, out.size());
    }

    @Test
    void keepsTheFirstOccurrenceAndOriginalOrder() {
        List<DataRecord> out = new DistinctStep("customer").apply(orders());
        assertEquals(2, out.size());
        assertEquals("100", out.get(0).get("amount")); // first asha record
        assertEquals("50", out.get(1).get("amount"));  // first ravi record
    }

    @Test
    void multipleKeyFieldsMustAllMatch() {
        List<DataRecord> out = new DistinctStep("customer", "product").apply(orders());
        assertEquals(3, out.size());
        assertEquals(List.of("100", "50", "70"), out.stream().map(r -> r.get("amount")).toList());
    }

    @Test
    void emptyInputGivesEmptyOutput() {
        assertTrue(new DistinctStep("customer").apply(List.of()).isEmpty());
    }

    @Test
    void recordsMissingTheKeyFieldAreDuplicatesOfEachOther() {
        List<DataRecord> in = List.of(
                DataRecord.of("a", "1"), DataRecord.of("a", "2"), DataRecord.of("b", "9"));
        List<DataRecord> out = new DistinctStep("missing").apply(in);
        assertEquals(1, out.size());
        assertEquals("1", out.get(0).get("a"));
    }

    @Test
    void missingFieldIsDifferentFromEmptyString() {
        List<DataRecord> in = List.of(DataRecord.of("a", ""), DataRecord.of("b", "x"));
        assertEquals(2, new DistinctStep("a").apply(in).size());
    }

    @Test
    void doesNotModifyTheInput() {
        List<DataRecord> input = new ArrayList<>(orders());
        new DistinctStep("customer").apply(input);
        assertEquals(5, input.size());
    }

    @Test
    void nameDescribesTheKey() {
        assertEquals("distinct (whole record)", new DistinctStep().name());
        assertEquals("distinct by customer, product", new DistinctStep("customer", "product").name());
    }

    @Test
    void isNotStateless() {
        assertFalse(new DistinctStep("customer").isStateless());
    }

    @Test
    void worksInsideAPipelineBeforeGrouping() {
        Pipeline pipeline = Pipeline.builder()
                .distinct("customer", "product")
                .groupBy("customer", Aggregation.SUM, "amount")
                .build();
        List<DataRecord> out = pipeline.run(orders());
        // asha: 100 + 70 (duplicate laptop order counted once); ravi: 50 (second phone order dropped)
        assertEquals("170", out.stream().filter(r -> r.get("customer").equals("asha")).findFirst().orElseThrow().get("sum_amount"));
        assertEquals("50", out.stream().filter(r -> r.get("customer").equals("ravi")).findFirst().orElseThrow().get("sum_amount"));
    }

    @Test
    void parallelRunMatchesSequentialRunWithDistinctInThePipeline() {
        List<DataRecord> data = new ArrayList<>();
        for (int i = 0; i < 6_000; i++) {
            data.add(DataRecord.of("id", String.valueOf(i % 500), "value", String.valueOf(i % 7)));
        }
        Pipeline pipeline = Pipeline.builder()
                .filterGreaterThan("value", 1)
                .distinct("id")
                .sortBy("id", true, true)
                .build();
        assertEquals(pipeline.run(data), pipeline.runParallel(data, 4, 500));
    }
}