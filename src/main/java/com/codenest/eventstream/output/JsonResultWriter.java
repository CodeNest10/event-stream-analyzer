package com.codenest.eventstream.output;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/** Writes one pretty-printed JSON file per record type, creating the directory if needed. */
public final class JsonResultWriter implements ResultWriter {

    @Override
    public String extension() {
        return "json";
    }

    @Override
    public void write(Path outputDirectory, String outputName, Map<String, Object> data)
            throws IOException {
        Files.createDirectories(outputDirectory);
        Path target = outputDirectory.resolve(outputName + "." + extension());
        // An empty result still produces a file containing "{}".
        String json = JsonWriter.toPrettyJson(data == null ? Map.of() : data);
        Files.writeString(target, json, StandardCharsets.UTF_8);
    }
}
