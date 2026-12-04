package com.ram.pipeline.step;

import static org.junit.jupiter.api.Assertions.*;

import com.ram.pipeline.model.DataRecord;
import com.ram.pipeline.step.GroupAggregateStep.Aggregation;
import java.util.List;
import org.junit.jupiter.api.Test;

class StepsTest {

    private static List<DataRecord> sales() {
        return List.of(
                DataRecord.of("region", "North", "amount", "100"),
                DataRecord.of("region", "South", "amount", "50"),
                DataRecord.of("region", "North", "amount", "200"),
                DataRecord.of("region", "East", "amount", "75"),
                DataRecord.of("region", "South", "amount", "25"));
    }

    // ---------- FilterStep ----------
    @Test
    void filterEqualsKeepsMatchingRecords() {
        List<DataRecord> out = FilterStep.equalTo("region", "North").apply(sales());
        assertEquals(2, out.size());
        assertTrue(out.stream().allMatch(r -> r.get("region").equals("North")));
    }

    @Test
    void filterGreaterThanIsStrict() {
        List<DataRecord> out = FilterStep.greaterThan("amount", 75).apply(sales());
        assertEquals(2, out.size());
    }

    @Test
    void filterOnNonNumericFieldFails() {
        assertThrows(IllegalArgumentException.class,
                () -> FilterStep.greaterThan("region", 1).apply(sales()));
    }

    @Test
    void filterDoesNotModifyInput() {
        List<DataRecord> input = sales();
        FilterStep.equalTo("region", "North").apply(input);
        assertEquals(5, input.size());
    }

    // ---------- MapStep ----------
    @Test
    void mapTransformsOnlyTheNamedField() {
        MapStep upper = new MapStep("upper", "region", String::toUpperCase);
        List<DataRecord> out = upper.apply(List.of(DataRecord.of("region", "north", "amount", "1")));
        assertEquals("NORTH", out.get(0).get("region"));
        assertEquals("1", out.get(0).get("amount"));
    }

    @Test
    void mapLeavesRecordsWithoutTheFieldUnchanged() {
        MapStep upper = new MapStep("upper", "region", String::toUpperCase);
        DataRecord noRegion = DataRecord.of("amount", "1");
        assertEquals(List.of(noRegion), upper.apply(List.of(noRegion)));
    }

    // ---------- SortStep ----------
    @Test
    void sortNumericAscendingAndDescending() {
        List<DataRecord> asc = new SortStep("amount", true, true).apply(sales());
        assertEquals("25", asc.get(0).get("amount"));
        assertEquals("200", asc.get(4).get("amount"));
        List<DataRecord> desc = new SortStep("amount", true, false).apply(sales());
        assertEquals("200", desc.get(0).get("amount"));
    }

    @Test
    void numericSortIsNotTextSort() {
        List<DataRecord> in = List.of(DataRecord.of("n", "9"), DataRecord.of("n", "10"));
        List<DataRecord> out = new SortStep("n", true, true).apply(in);
        assertEquals("9", out.get(0).get("n"));
    }

    @Test
    void sortByTextIsAlphabetical() {
        List<DataRecord> out = new SortStep("region", false, true).apply(sales());
        assertEquals("East", out.get(0).get("region"));
    }

    @Test
    void sortIsStable() {
        List<DataRecord> in = List.of(
                DataRecord.of("k", "1", "id", "a"),
                DataRecord.of("k", "1", "id", "b"),
                DataRecord.of("k", "0", "id", "c"));
        List<DataRecord> out = new SortStep("k", true, true).apply(in);
        assertEquals("c", out.get(0).get("id"));
        assertEquals("a", out.get(1).get("id"));
        assertEquals("b", out.get(2).get("id"));
    }

    @Test
    void sortDoesNotModifyInput() {
        List<DataRecord> input = sales();
        new SortStep("amount", true, true).apply(input);
        assertEquals("100", input.get(0).get("amount"));
    }

    // ---------- GroupAggregateStep ----------
    private static String valueFor(List<DataRecord> out, String region, String column) {
        return out.stream().filter(r -> r.get("region").equals(region)).findFirst().orElseThrow().get(column);
    }

    @Test
    void groupSumCountAvgMinMax() {
        List<DataRecord> sum = new GroupAggregateStep("region", Aggregation.SUM, "amount").apply(sales());
        assertEquals("300", valueFor(sum, "North", "sum_amount"));
        assertEquals("75", valueFor(sum, "South", "sum_amount"));

        List<DataRecord> count = new GroupAggregateStep("region", Aggregation.COUNT, null).apply(sales());
        assertEquals("2", valueFor(count, "North", "count"));
        assertEquals("1", valueFor(count, "East", "count"));

        List<DataRecord> avg = new GroupAggregateStep("region", Aggregation.AVG, "amount").apply(sales());
        assertEquals("150", valueFor(avg, "North", "avg_amount"));
        assertEquals("37.5", valueFor(avg, "South", "avg_amount"));

        List<DataRecord> min = new GroupAggregateStep("region", Aggregation.MIN, "amount").apply(sales());
        assertEquals("25", valueFor(min, "South", "min_amount"));

        List<DataRecord> max = new GroupAggregateStep("region", Aggregation.MAX, "amount").apply(sales());
        assertEquals("200", valueFor(max, "North", "max_amount"));
    }

    @Test
    void groupsAppearInFirstSeenOrder() {
        List<DataRecord> out = new GroupAggregateStep("region", Aggregation.COUNT, null).apply(sales());
        assertEquals(List.of("North", "South", "East"),
                out.stream().map(r -> r.get("region")).toList());
    }

    @Test
    void groupOfEmptyInputIsEmpty() {
        assertTrue(new GroupAggregateStep("region", Aggregation.COUNT, null).apply(List.of()).isEmpty());
    }

    @Test
    void recordsMissingTheGroupFieldGoToMissingGroup() {
        List<DataRecord> out = new GroupAggregateStep("region", Aggregation.COUNT, null)
                .apply(List.of(DataRecord.of("amount", "1")));
        assertEquals("(missing)", out.get(0).get("region"));
    }

    @Test
    void aggregationOtherThanCountNeedsValueField() {
        assertThrows(IllegalArgumentException.class,
                () -> new GroupAggregateStep("region", Aggregation.SUM, null));
    }

    @Test
    void outputFieldNamesAreDescriptive() {
        assertEquals("sum_amount", new GroupAggregateStep("r", Aggregation.SUM, "amount").outputField());
        assertEquals("count", new GroupAggregateStep("r", Aggregation.COUNT, null).outputField());
    }

    // ---------- TopNStep ----------
    @Test
    void topNReturnsLargestFirst() {
        List<DataRecord> out = new TopNStep("amount", 2).apply(sales());
        assertEquals(List.of("200", "100"), out.stream().map(r -> r.get("amount")).toList());
    }

    @Test
    void topNLargerThanInputReturnsEverythingSorted() {
        List<DataRecord> out = new TopNStep("amount", 10).apply(sales());
        assertEquals(5, out.size());
        assertEquals("200", out.get(0).get("amount"));
        assertEquals("25", out.get(4).get("amount"));
    }

    @Test
    void topNTiesKeepEarlierRecords() {
        List<DataRecord> in = List.of(
                DataRecord.of("v", "5", "id", "first"),
                DataRecord.of("v", "5", "id", "second"),
                DataRecord.of("v", "5", "id", "third"));
        List<DataRecord> out = new TopNStep("v", 2).apply(in);
        assertEquals(List.of("first", "second"), out.stream().map(r -> r.get("id")).toList());
    }

    @Test
    void topNRejectsNonPositiveN() {
        assertThrows(IllegalArgumentException.class, () -> new TopNStep("amount", 0));
        assertThrows(IllegalArgumentException.class, () -> new TopNStep("amount", -1));
    }

    @Test
    void topNOfEmptyInputIsEmpty() {
        assertTrue(new TopNStep("amount", 3).apply(List.of()).isEmpty());
    }

    @Test
    void topNMatchesSortThenLimitOnLargeInput() {
        java.util.Random random = new java.util.Random(42);
        java.util.List<DataRecord> data = new java.util.ArrayList<>();
        for (int i = 0; i < 5_000; i++) {
            data.add(DataRecord.of("v", String.valueOf(random.nextInt(1000)), "id", String.valueOf(i)));
        }
        List<DataRecord> expected = new SortStep("v", true, false).apply(data).subList(0, 10);
        List<DataRecord> actual = new TopNStep("v", 10).apply(data);
        assertEquals(expected, actual);
    }

    @Test
    void statelessFlagsAreCorrect() {
        assertTrue(FilterStep.equalTo("a", "b").isStateless());
        assertTrue(new MapStep("m", "a", s -> s).isStateless());
        assertFalse(new SortStep("a", true, true).isStateless());
        assertFalse(new TopNStep("a", 1).isStateless());
        assertFalse(new GroupAggregateStep("a", Aggregation.COUNT, null).isStateless());
    }
}
