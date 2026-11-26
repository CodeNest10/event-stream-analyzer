package com.codenest.eventstream.output;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;

/**
 * Writes one record type's aggregated result.
 *
 * <p>Strategy: CSV output would be another implementation of this, nothing more.
 */
public interface ResultWriter {

    /** Writes {@code data} for the given output base name into {@code outputDirectory}. */
    void write(Path outputDirectory, String outputName, Map<String, Object> data) throws IOException;

    /** File extension used by this writer, e.g. {@code "json"}. */
    String extension();
}
