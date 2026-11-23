package com.codenest.eventstream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.codenest.eventstream.stats.Numbers;
import com.codenest.eventstream.stats.Statistics;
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
    @DisplayName("a single value is its own median")
    void singleValue() {
        assertEquals(42.0, Statistics.median(List.of(42.0)), 1e-9);
    }

    @Test
    @DisplayName("empty input is rejected rather than returning a bogus number")
    void emptyInputRejected() {
        assertThrows(IllegalArgumentException.class, () -> Statistics.mean(List.of()));
        assertThrows(IllegalArgumentException.class, () -> Statistics.median(List.of()));
    }

    @Test
    @DisplayName("round1 keeps whole numbers integral and rounds half-up otherwise")
    void roundingShape() {
        assertEquals(40L, Numbers.round1(40.0));
        assertEquals(21.3, Numbers.round1(21.25));
        assertEquals(2.7, Numbers.round1(2.6533));
        assertEquals(-5L, Numbers.round1(-5.0));
        assertEquals(0L, Numbers.round1(0.04));
    }
}
