package com.codenest.eventstream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MainEndToEndTest {

    @TempDir
    Path tempDir;

    private Path writeInput(String content) throws IOException {
        Path file = tempDir.resolve("events.txt");
        Files.writeString(file, content);
        return file;
    }

    @Test
    @DisplayName("a full run writes all three JSON files with the expected aggregates")
    void writesAllThreeFiles() throws IOException {
        Path input = writeInput("""
                ts=1 sensor=temperature_celsius device=thermostat-01 reading=21.5
                ts=2 sensor=temperature_celsius device=thermostat-02 reading=25.0
                ts=3 severity=INFO device=thermostat-01 msg="Heartbeat OK"
                ts=4 user=user-42 door=door-A result=DENIED duration_ms=30
                ts=5 ###CORRUPTED LINE### !!!
                """);
        Path outdir = tempDir.resolve("results");

        int exit = Main.run(new String[] {"--file", input.toString(), "--outdir", outdir.toString()});
        assertEquals(0, exit);

        String sensors = Files.readString(outdir.resolve("sensors.json"));
        assertTrue(sensors.contains("\"temperature_celsius\""));
        assertTrue(sensors.contains("\"count\": 2"));
        assertTrue(sensors.contains("\"average\": 23.3"), sensors);

        String devices = Files.readString(outdir.resolve("devices.json"));
        assertTrue(devices.contains("\"by_severity\""));
        assertTrue(devices.contains("\"most_frequent_severity\": \"INFO\""));

        String access = Files.readString(outdir.resolve("access.json"));
        assertTrue(access.contains("\"door-A\""));
        assertTrue(access.contains("\"DENIED\": 1"));
        assertTrue(access.contains("\"flagged_users\": []"));
    }

    @Test
    @DisplayName("files are created even when a record type has no records")
    void createsEmptyFilesForMissingTypes() throws IOException {
        Path input = writeInput("ts=1 sensor=co2_ppm reading=410\n");
        Path outdir = tempDir.resolve("empty-case");

        assertEquals(0, Main.run(
                new String[] {"--file", input.toString(), "--outdir", outdir.toString()}));

        assertTrue(Files.exists(outdir.resolve("devices.json")));
        assertEquals("{}\n", Files.readString(outdir.resolve("devices.json")));
        assertEquals("{}\n", Files.readString(outdir.resolve("access.json")));
        assertTrue(Files.readString(outdir.resolve("sensors.json")).contains("co2_ppm"));
    }

    @Test
    @DisplayName("a wholly empty input still produces three empty JSON files")
    void emptyInputFile() throws IOException {
        Path input = writeInput("");
        Path outdir = tempDir.resolve("blank");
        assertEquals(0, Main.run(
                new String[] {"--file", input.toString(), "--outdir", outdir.toString()}));
        for (String name : new String[] {"sensors.json", "devices.json", "access.json"}) {
            assertEquals("{}\n", Files.readString(outdir.resolve(name)));
        }
    }

    @Test
    @DisplayName("a missing file or missing --file exits non-zero without writing output")
    void cliErrorsExitNonZero() {
        assertNotEquals(0, Main.run(new String[] {}));
        assertNotEquals(0, Main.run(new String[] {"--file", tempDir.resolve("nope.txt").toString()}));
        assertNotEquals(0, Main.run(new String[] {"--outdir", tempDir.toString()}));
    }

    @Test
    @DisplayName("malformed lines never crash the run")
    void malformedInputDoesNotCrash() throws IOException {
        Path input = writeInput("""
                not a record at all
                ts=1 sensor= reading=
                ts=2 severity=NOPE device=d
                ts=3 user=u door=d result=GRANTED duration_ms=
                =noKey
                ts=4 msg="unterminated
                """);
        Path outdir = tempDir.resolve("junk");
        assertEquals(0, Main.run(
                new String[] {"--file", input.toString(), "--outdir", outdir.toString()}));
        assertEquals("{}\n", Files.readString(outdir.resolve("sensors.json")));
    }
}
