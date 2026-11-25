package com.codenest.eventstream.stats;

import java.util.List;

/** Stateless statistics helpers, kept apart from the aggregators so they can be tested alone. */
public final class Statistics {

    private Statistics() {
    }

    /** Arithmetic mean. */
    public static double mean(List<Double> values) {
        requireNotEmpty(values);
        double sum = 0.0;
        for (double v : values) {
            sum += v;
        }
        return sum / values.size();
    }

    /**
     * Median of an <em>already sorted</em> list: the middle value for odd N, the average
     * of the two middle values for even N.
     */
    public static double median(List<Double> sortedValues) {
        requireNotEmpty(sortedValues);
        int n = sortedValues.size();
        int mid = n / 2;
        if (n % 2 == 1) {
            return sortedValues.get(mid);
        }
        return (sortedValues.get(mid - 1) + sortedValues.get(mid)) / 2.0;
    }

    /** Population standard deviation (divide by N). */
    public static double populationStdDev(List<Double> values) {
        requireNotEmpty(values);
        double mean = mean(values);
        double sumSquares = 0.0;
        for (double v : values) {
            double delta = v - mean;
            sumSquares += delta * delta;
        }
        return Math.sqrt(sumSquares / values.size());
    }

    /**
     * Nearest-rank percentile of an <em>already sorted</em> list: the value at index
     * {@code ceil(p/100 * N) - 1}, clamped into range.
     *
     * <p>This deliberately differs from {@link #median(List)} for even-sized lists.
     */
    public static long nearestRankPercentile(List<Long> sortedValues, int percentile) {
        requireNotEmpty(sortedValues);
        if (percentile <= 0) {
            return sortedValues.get(0);
        }
        int n = sortedValues.size();
        int index = (int) Math.ceil(percentile / 100.0 * n) - 1;
        if (index < 0) {
            index = 0;
        }
        if (index > n - 1) {
            index = n - 1;
        }
        return sortedValues.get(index);
    }

    private static void requireNotEmpty(List<?> values) {
        if (values == null || values.isEmpty()) {
            throw new IllegalArgumentException("at least one value is required");
        }
    }
}
