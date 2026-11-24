package com.codenest.eventstream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.codenest.eventstream.core.Aggregator;
import com.codenest.eventstream.input.KeyValueLineParser;
import com.codenest.eventstream.input.LineParser;
import com.codenest.eventstream.types.device.DeviceEventAggregator;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DeviceEventAggregatorTest {

    private final LineParser parser = new KeyValueLineParser();
    private final Aggregator aggregator = new DeviceEventAggregator();

    private void feed(String line) {
        parser.parse(line).ifPresent(aggregator::accept);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> section(String name) {
        return (Map<String, Object>) aggregator.result().get(name);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> device(String name) {
        return (Map<String, Object>) section("by_device").get(name);
    }

    @Test
    @DisplayName("counts events per severity and per device")
    void countsBySeverityAndDevice() {
        feed("ts=1 severity=INFO device=thermostat-01 msg=\"Heartbeat OK\"");
        feed("ts=2 severity=INFO device=thermostat-01");
        feed("ts=3 severity=WARN device=thermostat-01");
        feed("ts=4 severity=ERROR device=door-lock-07 msg=\"Latch jammed\" code=E41");
        feed("ts=5 severity=CRITICAL device=door-lock-07");

        Map<String, Object> bySeverity = section("by_severity");
        assertEquals(1L, bySeverity.get("CRITICAL"));
        assertEquals(1L, bySeverity.get("ERROR"));
        assertEquals(1L, bySeverity.get("WARN"));
        assertEquals(2L, bySeverity.get("INFO"));

        assertEquals(3L, device("thermostat-01").get("total"));
        assertEquals("INFO", device("thermostat-01").get("most_frequent_severity"));
        assertEquals(2L, device("door-lock-07").get("total"));
    }

    @Test
    @DisplayName("a tie on most_frequent_severity resolves to the higher severity")
    void tieBreaksTowardsHigherSeverity() {
        feed("ts=1 severity=INFO device=d1");
        feed("ts=2 severity=ERROR device=d1");
        assertEquals("ERROR", device("d1").get("most_frequent_severity"));

        feed("ts=3 severity=WARN device=d2");
        feed("ts=4 severity=CRITICAL device=d2");
        assertEquals("CRITICAL", device("d2").get("most_frequent_severity"));
    }

    @Test
    @DisplayName("a clear winner beats severity rank")
    void clearWinnerBeatsRank() {
        feed("ts=1 severity=CRITICAL device=d");
        feed("ts=2 severity=INFO device=d");
        feed("ts=3 severity=INFO device=d");
        assertEquals("INFO", device("d").get("most_frequent_severity"));
        assertEquals(3L, device("d").get("total"));
    }

    @Test
    @DisplayName("rejects unknown, lower-case or missing severities and missing devices")
    void rejectsInvalidSeverityOrDevice() {
        assertFalse(aggregator.accept(parser.parse("ts=1 severity=DEBUG device=d").orElseThrow()));
        assertFalse(aggregator.accept(parser.parse("ts=1 severity=info device=d").orElseThrow()));
        assertFalse(aggregator.accept(parser.parse("ts=1 severity=INFO").orElseThrow()));
        assertFalse(aggregator.accept(parser.parse("ts=1 device=d").orElseThrow()));
        assertTrue(aggregator.result().isEmpty());
    }

    @Test
    @DisplayName("with no device events the result is an empty object")
    void emptyResultWhenNothingMatched() {
        assertTrue(aggregator.result().isEmpty());
    }
}
