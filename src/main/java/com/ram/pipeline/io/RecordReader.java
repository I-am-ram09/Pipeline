package com.ram.pipeline.io;

import com.ram.pipeline.model.DataRecord;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/** Strategy interface: one implementation per input file format. */
public interface RecordReader {
    List<DataRecord> read(Path path) throws IOException;
}
