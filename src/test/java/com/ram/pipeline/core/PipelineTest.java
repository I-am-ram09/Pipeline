package com.ram.pipeline.core;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.ram.pipeline.model.DataRecord;
import com.ram.pipeline.step.GroupAggregateStep;
import com.ram.pipeline.step.GroupAggregateStep.Aggregation;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class PipelineTest {

    private static List<DataRecord> sales() {
        return List.of(
                DataRecord.of("region", "North", "amount", "100"),
                DataRecord.of("region", "South", "amount", "50"),
                DataRecord.of("region", "North", "amount", "200"),
                DataRecord.of("region", "East", "amount", "75"),
                DataRecord.of("region", "South", "amount", "25"));
    }

    @Test
    void stepsRunInOrder() {
        Pipeline pipeline = Pipeline.builder()
                .filterGreaterThan("amount", 30)
                .groupBy("region", Aggregation.SUM, "amount")
                .top("sum_amount", 2)
                .build();
        List<DataRecord> out = pipeline.run(sales());
        assertEquals(2, out.size());
        assertEquals("North", out.get(0).get("region"));
        assertEquals("300", out.get(0).get("sum_amount"));
        // The 25 sale is filtered out first, so South totals 50 and East (75) takes second place.
        assertEquals("East", out.get(1).get("region"));
        assertEquals("75", out.get(1).get("sum_amount"));
    }

    @Test
    void builderRejectsEmptyPipeline() {
        assertThrows(IllegalStateException.class, () -> Pipeline.builder().build());
    }

    @Test
    void stepNamesDescribeThePipeline() {
        Pipeline pipeline = Pipeline.builder()
                .filterEquals("region", "North")
                .sortBy("amount", true, false)
                .build();
        assertEquals(List.of("filter region = North", "sort by amount desc"), pipeline.stepNames());
    }

    @Test
    void runDoesNotModifyTheInputList() {
        List<DataRecord> input = sales();
        Pipeline.builder().filterEquals("region", "North").build().run(input);
        assertEquals(5, input.size());
    }

    // ---------- Observer pattern, tested with a Mockito mock ----------
    @Test
    void listenerIsNotifiedForEveryStep() {
        PipelineListener listener = mock(PipelineListener.class);
        Pipeline pipeline = Pipeline.builder()
                .filterEquals("region", "North")
                .sortBy("amount", true, true)
                .listener(listener)
                .build();

        pipeline.run(sales());

        verify(listener).onStepStarted("filter region = North", 5);
        verify(listener).onStepFinished(eq("filter region = North"), eq(2), anyLong());
        verify(listener).onStepStarted("sort by amount asc", 2);
        verify(listener).onStepFinished(eq("sort by amount asc"), eq(2), anyLong());
        verify(listener, never()).onStepFailed(anyString(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void allListenersAreNotified() {
        PipelineListener first = mock(PipelineListener.class);
        PipelineListener second = mock(PipelineListener.class);
        Pipeline pipeline = Pipeline.builder()
                .filterEquals("region", "North")
                .listener(first)
                .listener(second)
                .build();
        pipeline.run(sales());
        verify(first, times(1)).onStepStarted(anyString(), anyInt());
        verify(second, times(1)).onStepStarted(anyString(), anyInt());
    }

    @Test
    void failingStepNotifiesListenersAndThrowsPipelineException() {
        PipelineListener listener = mock(PipelineListener.class);
        Pipeline pipeline = Pipeline.builder()
                .step(new GroupAggregateStep("region", Aggregation.SUM, "region")) // "region" is not numeric
                .listener(listener)
                .build();

        PipelineException e = assertThrows(PipelineException.class, () -> pipeline.run(sales()));

        assertTrue(e.getMessage().contains("failed"));
        assertInstanceOf(IllegalArgumentException.class, e.getCause());
        verify(listener).onStepFailed(anyString(), org.mockito.ArgumentMatchers.any(Exception.class));
        verify(listener, never()).onStepFinished(anyString(), anyInt(), anyLong());
    }

    @Test
    void consoleLogListenerPrintsOneLinePerEvent() {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        PipelineListener listener = new ConsoleLogListener(new PrintStream(buffer));
        Pipeline.builder().filterEquals("region", "North").listener(listener).build().run(sales());
        String text = buffer.toString();
        assertTrue(text.contains("[start]"));
        assertTrue(text.contains("[done]"));
    }

    // ---------- Parallel execution ----------
    private static List<DataRecord> bigData(int count) {
        List<DataRecord> data = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            data.add(DataRecord.of("id", String.valueOf(i), "value", String.valueOf(i % 100)));
        }
        return data;
    }

    @Test
    void parallelResultEqualsSequentialResult() {
        Pipeline pipeline = Pipeline.builder()
                .map("double", "value", v -> String.valueOf(Integer.parseInt(v) * 2))
                .filterGreaterThan("value", 50)
                .groupBy("value", Aggregation.COUNT, null)
                .sortBy("count", true, false)
                .build();
        List<DataRecord> data = bigData(20_000);
        assertEquals(pipeline.run(data), pipeline.runParallel(data, 4, 1_000));
    }

    @Test
    void parallelKeepsOriginalRecordOrder() {
        Pipeline pipeline = Pipeline.builder().filterGreaterThan("value", -1).build();
        List<DataRecord> data = bigData(5_000);
        assertEquals(data, pipeline.runParallel(data, 4, 100));
    }

    @Test
    void parallelWorksWhenInputIsSmallerThanOneChunk() {
        Pipeline pipeline = Pipeline.builder().filterEquals("region", "North").build();
        assertEquals(2, pipeline.runParallel(sales(), 4, 1_000).size());
    }

    @Test
    void parallelPropagatesErrorsFromChunks() {
        Pipeline pipeline = Pipeline.builder().filterGreaterThan("id", 10).build();
        List<DataRecord> data = bigData(3_000);
        data.set(2_500, DataRecord.of("id", "not-a-number", "value", "1"));
        assertThrows(PipelineException.class, () -> pipeline.runParallel(data, 4, 500));
    }

    @Test
    void parallelRejectsBadSettings() {
        Pipeline pipeline = Pipeline.builder().filterEquals("a", "b").build();
        assertThrows(IllegalArgumentException.class, () -> pipeline.runParallel(sales(), 0, 10));
        assertThrows(IllegalArgumentException.class, () -> pipeline.runParallel(sales(), 2, 0));
    }
}
