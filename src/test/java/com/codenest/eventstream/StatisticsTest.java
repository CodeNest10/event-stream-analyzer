package com.codenest.eventstream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.codenest.eventstream.stats.Numbers;
import com.codenest.eventstream.stats.Statistics;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class StatisticsTest {

    @Test
    @DisplayName("median averages the two middle values for even N")
    void medianEven() {
        assertEquals(15.0, Statistics.median(List.of(10.0, 20.0)), 1e-9);
        assertEquals(3.5, Statistics.median(List.of(1.0, 2.0, 5.0, 9.0)), 1e-9);
    }

    @Test
    @DisplayName("median takes the middle value for odd N")
    void medianOdd() {
        assertEquals(2.0, Statistics.median(List.of(1.0, 2.0, 5.0)), 1e-9);
    }

    @Test
    @DisplayName("population standard deviation divides by N")
    void populationStdDev() {
        // values 2,4,4,4,5,5,7,9 -> population sd = 2.0 (sample sd would be ~2.14)
        assertEquals(2.0,
                Statistics.populationStdDev(List.of(2.0, 4.0, 4.0, 4.0, 5.0, 5.0, 7.0, 9.0)),
                1e-9);
        assertEquals(0.0, Statistics.populationStdDev(List.of(3.0)), 1e-9);
    }

    @Test
    @DisplayName("nearest-rank percentile uses index ceil(p/100*N)-1")
    void nearestRankPercentile() {
        List<Long> values = List.of(10L, 20L, 30L, 40L, 50L, 60L, 70L, 80L, 90L, 100L);
        assertEquals(50L, Statistics.nearestRankPercentile(values, 50));
        assertEquals(90L, Statistics.nearestRankPercentile(values, 90));
        assertEquals(100L, Statistics.nearestRankPercentile(values, 99));
        assertEquals(10L, Statistics.nearestRankPercentile(values, 1));
        assertEquals(7L, Statistics.nearestRankPercentile(List.of(7L, 9L), 0));
        assertEquals(7L, Statistics.nearestRankPercentile(List.of(7L, 9L), 1));
    }

    @Test
    @DisplayName("percentiles and median on a single value collapse to that value")
    void singleValue() {
        assertEquals(42L, Statistics.nearestRankPercentile(List.of(42L), 99));
        assertEquals(42.0, Statistics.median(List.of(42.0)), 1e-9);
    }

    @Test
    @DisplayName("empty input is rejected rather than returning a bogus number")
    void emptyInputRejected() {
        assertThrows(IllegalArgumentException.class, () -> Statistics.mean(List.of()));
        assertThrows(IllegalArgumentException.class, () -> Statistics.median(List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> Statistics.nearestRankPercentile(List.of(), 50));
    }

    @Test
    @DisplayName("rounded() drops the decimal point on whole values only when allowed")
    void roundingShape() {
        assertEquals(40L, Numbers.rounded(40.0, true));
        assertEquals(-5L, Numbers.rounded(-5.0, true));
        assertEquals(0L, Numbers.rounded(0.04, true));
        assertEquals(new BigDecimal("21.3"), Numbers.rounded(21.25, true));
        assertEquals(new BigDecimal("2.7"), Numbers.rounded(2.6533, true));
    }

    @Test
    @DisplayName("rounded() keeps the decimal point when integers are not allowed")
    void roundingKeepsDecimalWhenAsked() {
        assertEquals(new BigDecimal("40.0"), Numbers.rounded(40.0, false));
        assertEquals(new BigDecimal("21.0"), Numbers.rounded(21.0, false));
        assertEquals(new BigDecimal("21.3"), Numbers.rounded(21.25, false));
    }

    @Test
    @DisplayName("oneDecimal() always keeps a decimal place, half-up")
    void alwaysOneDecimal() {
        assertEquals(new BigDecimal("5.0"), Numbers.oneDecimal(5.0));
        assertEquals(new BigDecimal("0.0"), Numbers.oneDecimal(0.0));
        assertEquals(new BigDecimal("2.7"), Numbers.oneDecimal(2.6533));
        assertEquals(new BigDecimal("-5.0"), Numbers.oneDecimal(-5.0));
    }
}
