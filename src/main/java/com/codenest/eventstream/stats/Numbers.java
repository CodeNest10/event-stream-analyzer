package com.codenest.eventstream.stats;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Number shaping for output. Everything is rounded half-up to one decimal place; what
 * differs is whether a whole result is allowed to drop its decimal point.
 *
 * <p>A {@link BigDecimal} of scale 1 is returned when the decimal point has to stay, since
 * it carries that intent through to the writer. A {@code double} could not: {@code 21.0}
 * and {@code 21} are the same double.
 */
public final class Numbers {

    private Numbers() {
    }

    /**
     * Rounds to one decimal place, returning a {@code Long} when the result is whole and
     * {@code integerWhenWhole} allows it, and a one-decimal {@link BigDecimal} otherwise.
     *
     * <p>So a sensor read only in whole numbers prints {@code 40}, while one read in
     * decimals prints {@code 21.0} for the same kind of value.
     */
    public static Number rounded(double value, boolean integerWhenWhole) {
        BigDecimal rounded = roundHalfUp(value);
        if (integerWhenWhole && rounded.stripTrailingZeros().scale() <= 0) {
            return rounded.longValueExact();
        }
        return rounded;
    }

    /**
     * Rounds to one decimal place and always keeps it, so a whole result prints as
     * {@code 5.0} rather than {@code 5}.
     */
    public static BigDecimal oneDecimal(double value) {
        return roundHalfUp(value);
    }

    private static BigDecimal roundHalfUp(double value) {
        return BigDecimal.valueOf(value).setScale(1, RoundingMode.HALF_UP);
    }
}
