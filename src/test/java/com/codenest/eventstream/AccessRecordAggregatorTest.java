package com.codenest.eventstream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.codenest.eventstream.core.Aggregator;
import com.codenest.eventstream.input.KeyValueLineParser;
import com.codenest.eventstream.input.LineParser;
import com.codenest.eventstream.types.access.AccessRecordAggregator;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AccessRecordAggregatorTest {

    private final LineParser parser = new KeyValueLineParser();
    private final Aggregator aggregator = new AccessRecordAggregator();

    private void feed(String line) {
        parser.parse(line).ifPresent(aggregator::accept);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> door(String name) {
        return (Map<String, Object>) aggregator.result().get(name);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> sub(String doorName, String section) {
        return (Map<String, Object>) door(doorName).get(section);
    }

    @Test
    @DisplayName("nearest-rank percentiles, min/max and GRANTED/DENIED counts per door")
    void aggregatesPerDoor() {
        int[] durations = {12, 15, 18, 20, 25, 30, 45, 60};
        for (int i = 0; i < durations.length; i++) {
            String result = i % 2 == 0 ? "GRANTED" : "DENIED";
            feed("ts=" + i + " user=user-" + i + " door=door-A result=" + result
                    + " duration_ms=" + durations[i]);
        }

        Map<String, Object> times = sub("door-A", "decision_times");
        assertEquals(12L, times.get("min"));
        assertEquals(20L, times.get("50_percentile"), "ceil(0.5*8)-1 = index 3");
        assertEquals(60L, times.get("90_percentile"), "ceil(0.9*8)-1 = index 7");
        assertEquals(60L, times.get("99_percentile"));
        assertEquals(60L, times.get("max"));

        Map<String, Object> results = sub("door-A", "results");
        assertEquals(4L, results.get("GRANTED"));
        assertEquals(4L, results.get("DENIED"));
    }

    @Test
    @DisplayName("flags users with 3 or more denials on the same door only")
    void flagsRepeatedDenials() {
        feed("ts=1 user=user-42 door=door-A result=DENIED duration_ms=30");
        feed("ts=2 user=user-42 door=door-A result=DENIED duration_ms=28");
        feed("ts=3 user=user-42 door=door-A result=DENIED duration_ms=35");
        feed("ts=4 user=user-08 door=door-A result=DENIED duration_ms=18");
        feed("ts=5 user=user-08 door=door-A result=DENIED duration_ms=19");
        feed("ts=6 user=user-08 door=door-A result=GRANTED duration_ms=20");
        feed("ts=7 user=user-42 door=door-B result=DENIED duration_ms=11");

        assertEquals(List.of("user-42"), door("door-A").get("flagged_users"));
        assertEquals(List.of(), door("door-B").get("flagged_users"),
                "denials do not carry across doors");
    }

    @Test
    @DisplayName("a door with only one result still reports a zero for the other")
    void zeroFilledResultCounts() {
        feed("ts=1 user=u door=door-C result=GRANTED duration_ms=5");
        Map<String, Object> results = sub("door-C", "results");
        assertEquals(1L, results.get("GRANTED"));
        assertEquals(0L, results.get("DENIED"));
    }

    @Test
    @DisplayName("nearest-rank 50th percentile may differ from the median for even N")
    void nearestRankDiffersFromMedian() {
        feed("ts=1 user=u door=door-D result=GRANTED duration_ms=10");
        feed("ts=2 user=u door=door-D result=GRANTED duration_ms=20");
        // median would be 15; nearest-rank 50th is index ceil(0.5*2)-1 = 0 -> 10
        assertEquals(10L, sub("door-D", "decision_times").get("50_percentile"));
    }

    @Test
    @DisplayName("rejects records missing any required key or with invalid values")
    void rejectsIncompleteRecords() {
        assertFalse(aggregator.accept(
                parser.parse("ts=1 user=u door=d result=MAYBE duration_ms=10").orElseThrow()));
        assertFalse(aggregator.accept(
                parser.parse("ts=1 user=u door=d result=GRANTED duration_ms=fast").orElseThrow()));
        assertFalse(aggregator.accept(
                parser.parse("ts=1 user=u result=GRANTED duration_ms=10").orElseThrow()));
        assertFalse(aggregator.accept(
                parser.parse("ts=1 door=d result=GRANTED duration_ms=10").orElseThrow()));
        assertTrue(aggregator.result().isEmpty());
    }
}
