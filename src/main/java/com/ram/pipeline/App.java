package com.ram.pipeline;

import com.ram.pipeline.core.ConsoleLogListener;
import com.ram.pipeline.core.Pipeline;
import com.ram.pipeline.io.CsvRecordWriter;
import com.ram.pipeline.io.ReaderFactory;
import com.ram.pipeline.model.DataRecord;
import com.ram.pipeline.step.GroupAggregateStep;
import com.ram.pipeline.step.GroupAggregateStep.Aggregation;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/**
 * Command-line demo: group a file by one field, aggregate another, and show the top N groups.
 *
 * Usage: java -cp target/classes com.ram.pipeline.App FILE GROUP_FIELD VALUE_FIELD AGGREGATION TOP_N [OUTPUT.csv]
 * Example: java -cp target/classes com.ram.pipeline.App data/sales.csv region amount SUM 3
 */
public class App {

    public static void main(String[] args) throws IOException {
        if (args.length < 5) {
            System.err.println("Usage: App FILE GROUP_FIELD VALUE_FIELD AGGREGATION(COUNT|SUM|AVG|MIN|MAX) TOP_N [OUTPUT.csv]");
            System.exit(1);
        }
        Path file = Path.of(args[0]);
        String groupField = args[1];
        String valueField = args[2];
        Aggregation aggregation = Aggregation.valueOf(args[3].toUpperCase());
        int topN = Integer.parseInt(args[4]);

        List<DataRecord> records = ReaderFactory.forPath(file).read(file);

        GroupAggregateStep groupStep = new GroupAggregateStep(groupField, aggregation, valueField);
        Pipeline pipeline = Pipeline.builder()
                .step(groupStep)
                .top(groupStep.outputField(), topN)
                .listener(new ConsoleLogListener())
                .build();

        List<DataRecord> result = pipeline.run(records);
        result.forEach(System.out::println);

        if (args.length > 5) {
            new CsvRecordWriter().write(result, Path.of(args[5]));
            System.err.println("Wrote " + result.size() + " rows to " + args[5]);
        }
    }
}
