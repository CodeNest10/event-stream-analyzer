package com.codenest.eventstream.types.sensor;

import com.codenest.eventstream.core.AbstractAggregator;
import com.codenest.eventstream.input.ParsedRecord;
import com.codenest.eventstream.stats.Numbers;
import com.codenest.eventstream.stats.Statistics;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Sensor readings: a {@code sensor} name plus a numeric {@code reading}.
 *
 * <p>Sensor names are open-ended, so grouping is by whatever value turns up. Each sensor
 * also remembers whether every reading arrived as a whole number, which decides how its
 * figures are printed: a sensor read only in integers keeps integer output, one with any
 * decimal reading prints a decimal place throughout.
 */
public final class SensorReadingAggregator extends AbstractAggregator {

    static final String KEY_SENSOR = "sensor";
    static final String KEY_READING = "reading";

    /** Readings for one sensor, and whether they were all written as whole numbers. */
    private static final class Series {
        final List<Double> readings = new ArrayList<>();
        boolean integersOnly = true;
    }

    private final Map<String, Series> seriesBySensor = new TreeMap<>();

    @Override
    protected boolean matches(ParsedRecord record) {
        return record.has(KEY_SENSOR) && record.getDouble(KEY_READING).isPresent();
    }

    @Override
    protected void consume(ParsedRecord record) {
        String sensor = record.get(KEY_SENSOR);
        double reading = record.getDouble(KEY_READING).orElseThrow();
        Series series = seriesBySensor.computeIfAbsent(sensor, key -> new Series());
        series.readings.add(reading);
        if (!record.isIntegerLiteral(KEY_READING)) {
            series.integersOnly = false;
        }
    }

    @Override
    public Map<String, Object> result() {
        Map<String, Object> out = new LinkedHashMap<>();
        for (Map.Entry<String, Series> entry : seriesBySensor.entrySet()) {
            Series series = entry.getValue();
            List<Double> values = new ArrayList<>(series.readings);
            Collections.sort(values);
            boolean whole = series.integersOnly;

            Map<String, Object> stats = new LinkedHashMap<>();
            stats.put("count", (long) values.size());
            stats.put("minimum", Numbers.rounded(values.get(0), whole));
            stats.put("median", Numbers.rounded(Statistics.median(values), whole));
            stats.put("average", Numbers.rounded(Statistics.mean(values), whole));
            stats.put("maximum", Numbers.rounded(values.get(values.size() - 1), whole));
            // std_dev always carries a decimal place, even when it comes out whole.
            stats.put("std_dev", Numbers.oneDecimal(Statistics.populationStdDev(values)));
            out.put(entry.getKey(), stats);
        }
        return out;
    }
}
