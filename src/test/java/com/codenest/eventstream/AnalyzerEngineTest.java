package com.codenest.eventstream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.codenest.eventstream.core.AnalysisResult;
import com.codenest.eventstream.core.AnalyzerEngine;
import com.codenest.eventstream.core.RecordTypeRegistry;
import com.codenest.eventstream.input.KeyValueLineParser;
import java.io.IOException;
import java.io.StringReader;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AnalyzerEngineTest {

    private static final String SAMPLE = """
            ts=2024-05-10T08:00:00Z sensor=temperature_celsius device=thermostat-01 reading=21.5
            ts=2024-05-10T08:00:05Z severity=INFO device=thermostat-01 msg="Heartbeat OK"
            ts=2024-05-10T08:00:10Z user=user-42 door=door-A result=DENIED duration_ms=30
            ts=2024-05-10T08:00:15Z sensor=humidity_percent device=hygro-02 reading=45
            ts=2024-05-10T08:00:20Z severity=ERROR device=door-lock-07 msg="Latch jammed" code=E41
            ts=2024-05-10T08:00:25Z user=user-42 door=door-A result=DENIED duration_ms=28
            ts=2024-05-10T08:00:30Z sensor=temperature_celsius device=thermostat-02 reading=25.0
            ts=2024-05-10T08:00:35Z severity=WARN device=thermostat-01 msg="Temp drifting"
            ts=2024-05-10T08:00:40Z user=user-17 door=door-B result=GRANTED duration_ms=12
            ts=2024-05-10T08:00:45Z user=user-42 door=door-A result=DENIED duration_ms=35
            ts=2024-05-10T08:00:50Z ###CORRUPTED LINE### !!!
            ts=2024-05-10T08:00:55Z sensor=temperature_celsius device=thermostat-01 reading=abc
            ts=2024-05-10T08:01:00Z severity=CRITICAL device=door-lock-07 msg="Tamper detected"
            ts=2024-05-10T08:01:05Z user=user-08 door=door-A result=GRANTED duration_ms=18
            """;

    private AnalysisResult analyze(String input) throws IOException {
        return new AnalyzerEngine(RecordTypeRegistry.withDefaults(), new KeyValueLineParser())
                .analyze(new StringReader(input));
    }

    @Test
    @DisplayName("classifies the sample stream and silently skips the two bad lines")
    void classifiesSampleStream() throws IOException {
        AnalysisResult result = analyze(SAMPLE);
        assertEquals(14, result.linesRead());
        assertEquals(12, result.recordsClassified());
        assertEquals(2, result.linesSkipped(), "corrupted line and reading=abc are skipped");

        assertEquals(2, result.resultFor("sensors").size());
        assertEquals(2, result.resultFor("devices").size());
        assertEquals(2, result.resultFor("access").size());
    }

    @Test
    @DisplayName("a sensor line that also carries a device key stays a sensor reading")
    void classificationOrderIsDeterministic() throws IOException {
        AnalysisResult result = analyze(
                "ts=1 sensor=temperature_celsius device=thermostat-01 reading=21.5\n");
        assertEquals(1, result.resultFor("sensors").size());
        assertTrue(result.resultFor("devices").isEmpty(),
                "no severity key, so this is not a device event");
    }

    @Test
    @DisplayName("an input with no recognisable record yields empty results for every type")
    void allEmptyResults() throws IOException {
        AnalysisResult result = analyze("garbage\n\nts=1 foo=bar\n");
        assertEquals(0, result.recordsClassified());
        assertEquals(3, result.linesSkipped());
        for (Map<String, Object> data : result.resultsByOutputName().values()) {
            assertTrue(data.isEmpty());
        }
    }

    @Test
    @DisplayName("values Java would parse but the format forbids are skipped")
    void skipsJavaNumericLiterals() throws IOException {
        AnalysisResult result = analyze("""
                ts=1 sensor=temp reading=5f
                ts=2 sensor=temp reading=0x10
                ts=3 sensor=temp reading=1e5
                ts=4 user=u door=d result=GRANTED duration_ms=+5
                ts=5 user=u door=d result=GRANTED duration_ms=0x10
                """);
        assertEquals(0, result.recordsClassified());
        assertEquals(5, result.linesSkipped());
        assertTrue(result.resultFor("sensors").isEmpty());
        assertTrue(result.resultFor("access").isEmpty());
    }

    @Test
    @DisplayName("results are keyed by the output name each module declares")
    void outputNamesComeFromModules() throws IOException {
        AnalysisResult result = analyze(SAMPLE);
        assertEquals(java.util.List.of("sensors", "devices", "access"),
                java.util.List.copyOf(result.resultsByOutputName().keySet()));
    }
}
