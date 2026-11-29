package com.codenest.eventstream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.codenest.eventstream.core.Aggregator;
import com.codenest.eventstream.input.KeyValueLineParser;
import com.codenest.eventstream.input.LineParser;
import com.codenest.eventstream.types.sensor.SensorReadingAggregator;
import java.math.BigDecimal;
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

    private static BigDecimal decimal(String value) {
        return new BigDecimal(value);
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
        assertEquals(decimal("18.5"), temp.get("minimum"));
        assertEquals(decimal("21.0"), temp.get("median"));
        assertEquals(decimal("21.4"), temp.get("average"));
        assertEquals(decimal("25.0"), temp.get("maximum"));
        assertEquals(decimal("2.4"), temp.get("std_dev"));

        Map<String, Object> humidity = statsFor("humidity_percent");
        assertEquals(2L, humidity.get("count"));
        assertEquals(40L, humidity.get("minimum"));
        assertEquals(45L, humidity.get("median"));
        assertEquals(45L, humidity.get("average"));
        assertEquals(50L, humidity.get("maximum"));
        assertEquals(decimal("5.0"), humidity.get("std_dev"));
    }

    @Test
    @DisplayName("the assignment's example: whole readings stay whole, std_dev keeps its decimal")
    void matchesTheSpecExample() {
        feed("ts=1 sensor=humidity_percent reading=40");
        feed("ts=2 sensor=humidity_percent reading=50");
        Map<String, Object> stats = statsFor("humidity_percent");
        assertEquals(Map.of(
                        "count", 2L,
                        "minimum", 40L,
                        "median", 45L,
                        "average", 45L,
                        "maximum", 50L,
                        "std_dev", decimal("5.0")),
                stats);
    }

    @Test
    @DisplayName("readings written as whole numbers print without a decimal point")
    void allIntegerReadings() {
        feed("ts=1 sensor=co2_ppm reading=400");
        feed("ts=2 sensor=co2_ppm reading=410");
        feed("ts=3 sensor=co2_ppm reading=-30");
        Map<String, Object> stats = statsFor("co2_ppm");
        assertEquals(-30L, stats.get("minimum"));
        assertEquals(400L, stats.get("median"));
        assertEquals(410L, stats.get("maximum"));
        assertEquals(260L, stats.get("average"));
    }

    @Test
    @DisplayName("one decimal reading makes the whole sensor print decimals")
    void mixedIntegerAndDecimalReadings() {
        feed("ts=1 sensor=mixed reading=10");
        feed("ts=2 sensor=mixed reading=20.0");
        Map<String, Object> stats = statsFor("mixed");
        assertEquals(decimal("10.0"), stats.get("minimum"));
        assertEquals(decimal("15.0"), stats.get("median"));
        assertEquals(decimal("15.0"), stats.get("average"));
        assertEquals(decimal("20.0"), stats.get("maximum"));
    }

    @Test
    @DisplayName("an integer average that is not whole still shows its decimal")
    void integerReadingsWithFractionalAverage() {
        feed("ts=1 sensor=s reading=10");
        feed("ts=2 sensor=s reading=15");
        Map<String, Object> stats = statsFor("s");
        assertEquals(10L, stats.get("minimum"));
        assertEquals(decimal("12.5"), stats.get("average"));
        assertEquals(decimal("2.5"), stats.get("std_dev"));
    }

    @Test
    @DisplayName("std_dev of identical readings is 0.0, not 0")
    void zeroStandardDeviationKeepsItsDecimal() {
        feed("ts=1 sensor=flat reading=7");
        feed("ts=2 sensor=flat reading=7");
        assertEquals(decimal("0.0"), statsFor("flat").get("std_dev"));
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
    @DisplayName("a single reading has std_dev 0.0 and min = median = max")
    void singleReading() {
        feed("ts=1 sensor=s reading=7.25");
        Map<String, Object> stats = statsFor("s");
        assertEquals(1L, stats.get("count"));
        assertEquals(decimal("7.3"), stats.get("minimum"), "7.25 rounds half-up to 7.3");
        assertEquals(decimal("7.3"), stats.get("median"));
        assertEquals(decimal("7.3"), stats.get("maximum"));
        assertEquals(decimal("0.0"), stats.get("std_dev"));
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

    @Test
    @DisplayName("rejects readings Java would parse but the log format does not allow")
    void rejectsJavaNumericLiterals() {
        for (String reading : new String[] {"5f", "5d", "0x10", "1e5", "+5", ".5", "5."}) {
            assertFalse(aggregator.accept(
                            parser.parse("ts=1 sensor=s reading=" + reading).orElseThrow()),
                    "reading=" + reading + " should not be treated as a sensor reading");
        }
        assertTrue(aggregator.result().isEmpty());
    }
}
