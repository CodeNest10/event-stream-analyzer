package com.codenest.eventstream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.codenest.eventstream.cli.CliException;
import com.codenest.eventstream.cli.CliOptions;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CliOptionsTest {

    @TempDir
    Path tempDir;

    private Path existingFile() throws IOException {
        Path file = tempDir.resolve("events.txt");
        Files.writeString(file, "ts=1 sensor=s reading=1\n");
        return file;
    }

    @Test
    @DisplayName("--outdir defaults to the current directory")
    void outdirDefaultsToCurrentDirectory() throws Exception {
        CliOptions options = CliOptions.parse(new String[] {"--file", existingFile().toString()});
        assertEquals(Paths.get("").toAbsolutePath().normalize(), options.outputDirectory());
    }

    @Test
    @DisplayName("--file and --outdir are both honoured")
    void parsesBothArguments() throws Exception {
        Path file = existingFile();
        CliOptions options = CliOptions.parse(
                new String[] {"--file", file.toString(), "--outdir", tempDir.resolve("out").toString()});
        assertEquals(file, options.file());
        assertEquals(tempDir.resolve("out").toAbsolutePath().normalize(), options.outputDirectory());
    }

    @Test
    @DisplayName("a missing --file is a usage error")
    void missingFileArgument() {
        CliException e = assertThrows(CliException.class,
                () -> CliOptions.parse(new String[] {"--outdir", tempDir.toString()}));
        assertTrue(e.getMessage().contains("--file"));
    }

    @Test
    @DisplayName("a non-existent input file is reported clearly")
    void nonExistentFile() {
        CliException e = assertThrows(CliException.class,
                () -> CliOptions.parse(new String[] {"--file", tempDir.resolve("nope.txt").toString()}));
        assertTrue(e.getMessage().contains("does not exist"));
    }

    @Test
    @DisplayName("unknown flags and missing values are rejected")
    void rejectsBadUsage() throws Exception {
        Path file = existingFile();
        assertThrows(CliException.class,
                () -> CliOptions.parse(new String[] {"--file", file.toString(), "--verbose"}));
        assertThrows(CliException.class, () -> CliOptions.parse(new String[] {"--file"}));
        assertThrows(CliException.class, () -> CliOptions.parse(new String[] {}));
    }
}
