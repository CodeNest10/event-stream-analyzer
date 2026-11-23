package com.codenest.eventstream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.codenest.eventstream.core.Aggregator;
import com.codenest.eventstream.input.KeyValueLineParser;
import com.codenest.eventstream.input.LineParser;
import com.codenest.eventstream.types.sensor.SensorReadingAggregator;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SensorReadingAggregatorTest {

    private final LineParser parser = new KeyValueLineParser();
    private final Aggregator aggregator = new SensorReadingAggregator();

    private void feed(String line) {
        parser.parse(line).ifPresent(aggregator::accept);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> statsFor(String sensor) {
        return (Map<String, Object>) aggregator.result().get(sensor);
    }

    @Test
    @DisplayName("groups by sensor name and computes count/min/median/avg/max/std_dev")
    void aggregatesPerSensor() {
        feed("ts=1 sensor=temperature_celsius reading=18.5");
        feed("ts=2 sensor=temperature_celsius reading=21.5");
        feed("ts=3 sensor=temperature_celsius reading=20.5");
        feed("ts=4 sensor=temperature_celsius reading=25.0");
        feed("ts=5 sensor=humidity_percent reading=40");
        feed("ts=6 sensor=humidity_percent reading=50");

        Map<String, Object> temp = statsFor("temperature_celsius");
        assertEquals(4L, temp.get("count"));
        assertEquals(18.5, temp.get("minimum"));
        assertEquals(21L, temp.get("median"), "median of 18.5,20.5,21.5,25.0 is 21.0 -> 21");
        assertEquals(21.4, temp.get("average"));
        assertEquals(25L, temp.get("maximum"));
        assertEquals(2.4, temp.get("std_dev"));

        Map<String, Object> humidity = statsFor("humidity_percent");
        assertEquals(2L, humidity.get("count"));
        assertEquals(40L, humidity.get("minimum"), "whole numbers carry no decimal point");
        assertEquals(45L, humidity.get("median"));
        assertEquals(45L, humidity.get("average"));
        assertEquals(50L, humidity.get("maximum"));
        assertEquals(5L, humidity.get("std_dev"));
    }

    @Test
    @DisplayName("median of an odd-sized list is the middle value")
    void medianOfOddCount() {
        feed("ts=1 sensor=s reading=1");
        feed("ts=2 sensor=s reading=100");
        feed("ts=3 sensor=s reading=4");
        assertEquals(4L, statsFor("s").get("median"));
    }

    @Test
    @DisplayName("a single reading has std_dev 0 and min = median = max")
    void singleReading() {
        feed("ts=1 sensor=s reading=7.25");
        Map<String, Object> stats = statsFor("s");
        assertEquals(1L, stats.get("count"));
        assertEquals(7.3, stats.get("minimum"), "7.25 rounds half-up to 7.3");
        assertEquals(0L, stats.get("std_dev"));
    }

    @Test
    @DisplayName("negative readings are supported")
    void negativeReadings() {
        feed("ts=1 sensor=s reading=-10");
        feed("ts=2 sensor=s reading=-20");
        Map<String, Object> stats = statsFor("s");
        assertEquals(-20L, stats.get("minimum"));
        assertEquals(-10L, stats.get("maximum"));
        assertEquals(-15L, stats.get("average"));
    }

    @Test
    @DisplayName("rejects lines without a sensor key or with a non-numeric reading")
    void rejectsNonSensorLines() {
        assertFalse(aggregator.accept(parser.parse("ts=1 sensor=s reading=abc").orElseThrow()));
        assertFalse(aggregator.accept(parser.parse("ts=1 reading=5").orElseThrow()));
        assertFalse(aggregator.accept(
                parser.parse("ts=1 severity=INFO device=d").orElseThrow()));
        assertTrue(aggregator.result().isEmpty());
    }
}
