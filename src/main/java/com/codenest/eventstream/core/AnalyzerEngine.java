package com.codenest.eventstream.core;

import com.codenest.eventstream.input.LineParser;
import com.codenest.eventstream.input.ParsedRecord;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Drives the pipeline: read a line, parse it, offer it to the chain.
 *
 * <p>Lines are streamed, so memory depends on what the aggregators keep rather than on the
 * size of the file.
 */
public final class AnalyzerEngine {

    private final RecordTypeRegistry registry;
    private final LineParser lineParser;

    public AnalyzerEngine(RecordTypeRegistry registry, LineParser lineParser) {
        this.registry = registry;
        this.lineParser = lineParser;
    }

    public AnalysisResult analyze(Path file) throws IOException {
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            return analyze(reader);
        }
    }

    public AnalysisResult analyze(Reader source) throws IOException {
        List<RecordTypeModule> modules = registry.modules();
        List<Aggregator> chain = new ArrayList<>(modules.size());
        for (RecordTypeModule module : modules) {
            chain.add(module.newAggregator());
        }

        long linesRead = 0;
        long classified = 0;
        long skipped = 0;

        BufferedReader reader = source instanceof BufferedReader buffered
                ? buffered
                : new BufferedReader(source);
        String line;
        while ((line = reader.readLine()) != null) {
            linesRead++;
            if (line.isBlank()) {
                skipped++;
                continue;
            }
            Optional<ParsedRecord> parsed = lineParser.parse(line);
            if (parsed.isEmpty()) {
                skipped++;
                continue;
            }
            ParsedRecord record = parsed.get();
            boolean consumed = false;
            for (Aggregator aggregator : chain) {
                if (aggregator.accept(record)) {
                    consumed = true;
                    break;
                }
            }
            if (consumed) {
                classified++;
            } else {
                skipped++;
            }
        }

        Map<String, Map<String, Object>> results = new LinkedHashMap<>();
        for (int i = 0; i < modules.size(); i++) {
            results.put(modules.get(i).outputName(), chain.get(i).result());
        }
        return new AnalysisResult(results, linesRead, classified, skipped);
    }
}
