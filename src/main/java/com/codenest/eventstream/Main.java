package com.codenest.eventstream;

import com.codenest.eventstream.cli.CliException;
import com.codenest.eventstream.cli.CliOptions;
import com.codenest.eventstream.core.AnalysisResult;
import com.codenest.eventstream.core.AnalyzerEngine;
import com.codenest.eventstream.core.RecordTypeModule;
import com.codenest.eventstream.core.RecordTypeRegistry;
import com.codenest.eventstream.input.KeyValueLineParser;
import com.codenest.eventstream.output.JsonResultWriter;
import com.codenest.eventstream.output.ResultWriter;
import java.io.IOException;
import java.util.Map;

/** Entry point. Wires up the registry, parser, engine and writer, then reports what it did. */
public final class Main {

    static final int EXIT_OK = 0;
    static final int EXIT_USAGE = 2;
    static final int EXIT_IO = 3;

    private Main() {
    }

    public static void main(String[] args) {
        System.exit(run(args));
    }

    /** Runs the application and returns the process exit code. Kept testable: never exits. */
    public static int run(String[] args) {
        final CliOptions options;
        try {
            options = CliOptions.parse(args);
        } catch (CliException e) {
            System.err.println("error: " + e.getMessage());
            return EXIT_USAGE;
        }

        RecordTypeRegistry registry = RecordTypeRegistry.withDefaults();
        AnalyzerEngine engine = new AnalyzerEngine(registry, new KeyValueLineParser());
        ResultWriter writer = new JsonResultWriter();

        try {
            AnalysisResult result = engine.analyze(options.file());
            for (RecordTypeModule module : registry.modules()) {
                Map<String, Object> data = result.resultFor(module.outputName());
                writer.write(options.outputDirectory(), module.outputName(), data);
            }
            // Summary goes to stderr so stdout stays empty: skipped lines are never
            // reported individually, as the spec requires.
            System.err.printf(
                    "Read %d line(s): %d classified, %d skipped. Wrote %d %s file(s) to %s%n",
                    result.linesRead(),
                    result.recordsClassified(),
                    result.linesSkipped(),
                    registry.modules().size(),
                    writer.extension(),
                    options.outputDirectory());
            return EXIT_OK;
        } catch (IOException e) {
            System.err.println("error: I/O failure: " + e.getMessage());
            return EXIT_IO;
        }
    }
}
