package com.codenest.eventstream.stats;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Number shaping for output: one decimal place, and no trailing {@code .0} on whole numbers. */
public final class Numbers {

    private Numbers() {
    }

    /**
     * Rounds to 1 decimal place (half-up) and returns a {@code Long} when the result is a
     * whole number, otherwise a {@code Double}. The JSON writer then prints {@code 40}
     * rather than {@code 40.0}, and {@code 21.3} as {@code 21.3}.
     */
    public static Number round1(double value) {
        BigDecimal rounded = BigDecimal.valueOf(value).setScale(1, RoundingMode.HALF_UP);
        if (rounded.stripTrailingZeros().scale() <= 0) {
            return rounded.longValueExact();
        }
        return rounded.doubleValue();
    }
}
