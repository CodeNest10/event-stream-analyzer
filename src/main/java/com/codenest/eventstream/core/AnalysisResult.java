package com.codenest.eventstream.core;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Aggregated results per output name, plus line counters for the run summary. */
public final class AnalysisResult {

    private final Map<String, Map<String, Object>> resultsByOutputName;
    private final long linesRead;
    private final long recordsClassified;
    private final long linesSkipped;

    public AnalysisResult(Map<String, Map<String, Object>> resultsByOutputName,
                          long linesRead,
                          long recordsClassified,
                          long linesSkipped) {
        this.resultsByOutputName =
                Collections.unmodifiableMap(new LinkedHashMap<>(resultsByOutputName));
        this.linesRead = linesRead;
        this.recordsClassified = recordsClassified;
        this.linesSkipped = linesSkipped;
    }

    public Map<String, Map<String, Object>> resultsByOutputName() {
        return resultsByOutputName;
    }

    public Map<String, Object> resultFor(String outputName) {
        return resultsByOutputName.getOrDefault(outputName, Map.of());
    }

    public long linesRead() {
        return linesRead;
    }

    public long recordsClassified() {
        return recordsClassified;
    }

    public long linesSkipped() {
        return linesSkipped;
    }
}
