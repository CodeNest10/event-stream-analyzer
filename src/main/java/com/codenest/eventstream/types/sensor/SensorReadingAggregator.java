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
 * <p>Sensor names are open-ended, so grouping is by whatever value turns up.
 */
public final class SensorReadingAggregator extends AbstractAggregator {

    static final String KEY_SENSOR = "sensor";
    static final String KEY_READING = "reading";

    private final Map<String, List<Double>> readingsBySensor = new TreeMap<>();

    @Override
    protected boolean matches(ParsedRecord record) {
        return record.has(KEY_SENSOR) && record.getDouble(KEY_READING).isPresent();
    }

    @Override
    protected void consume(ParsedRecord record) {
        String sensor = record.get(KEY_SENSOR);
        double reading = record.getDouble(KEY_READING).orElseThrow();
        readingsBySensor.computeIfAbsent(sensor, key -> new ArrayList<>()).add(reading);
    }

    @Override
    public Map<String, Object> result() {
        Map<String, Object> out = new LinkedHashMap<>();
        for (Map.Entry<String, List<Double>> entry : readingsBySensor.entrySet()) {
            List<Double> values = new ArrayList<>(entry.getValue());
            Collections.sort(values);
            Map<String, Object> stats = new LinkedHashMap<>();
            stats.put("count", (long) values.size());
            stats.put("minimum", Numbers.round1(values.get(0)));
            stats.put("median", Numbers.round1(Statistics.median(values)));
            stats.put("average", Numbers.round1(Statistics.mean(values)));
            stats.put("maximum", Numbers.round1(values.get(values.size() - 1)));
            stats.put("std_dev", Numbers.round1(Statistics.populationStdDev(values)));
            out.put(entry.getKey(), stats);
        }
        return out;
    }
}
