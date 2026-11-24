package com.codenest.eventstream.types.device;

import com.codenest.eventstream.core.AbstractAggregator;
import com.codenest.eventstream.input.ParsedRecord;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

/**
 * Device events: a valid {@code severity} on a {@code device}.
 *
 * <p>Counts per severity, and per device the total plus its most frequent severity, with
 * ties going to the higher severity.
 */
public final class DeviceEventAggregator extends AbstractAggregator {

    static final String KEY_SEVERITY = "severity";
    static final String KEY_DEVICE = "device";

    private final Map<Severity, Long> countBySeverity = new EnumMap<>(Severity.class);
    private final Map<String, Map<Severity, Long>> perDeviceCounts = new TreeMap<>();

    @Override
    protected boolean matches(ParsedRecord record) {
        return record.has(KEY_DEVICE) && Severity.parse(record.get(KEY_SEVERITY)).isPresent();
    }

    @Override
    protected void consume(ParsedRecord record) {
        Severity severity = Severity.parse(record.get(KEY_SEVERITY)).orElseThrow();
        String device = record.get(KEY_DEVICE);
        countBySeverity.merge(severity, 1L, Long::sum);
        perDeviceCounts
                .computeIfAbsent(device, key -> new EnumMap<>(Severity.class))
                .merge(severity, 1L, Long::sum);
    }

    @Override
    public Map<String, Object> result() {
        if (perDeviceCounts.isEmpty()) {
            return new LinkedHashMap<>();
        }
        Map<String, Object> bySeverity = new LinkedHashMap<>();
        for (Severity severity : Severity.values()) {
            Long count = countBySeverity.get(severity);
            if (count != null) {
                bySeverity.put(severity.name(), count);
            }
        }

        Map<String, Object> byDevice = new LinkedHashMap<>();
        for (Map.Entry<String, Map<Severity, Long>> entry : perDeviceCounts.entrySet()) {
            Map<Severity, Long> counts = entry.getValue();
            long total = 0L;
            Severity winner = null;
            long best = 0L;
            for (Severity severity : Severity.values()) {
                Long count = counts.get(severity);
                if (count == null) {
                    continue;
                }
                total += count;
                // Severity.values() runs highest-first, so a strict '>' keeps the higher
                // severity on a tie.
                if (count > best) {
                    best = count;
                    winner = severity;
                }
            }
            Map<String, Object> deviceStats = new LinkedHashMap<>();
            deviceStats.put("total", total);
            deviceStats.put("most_frequent_severity", winner == null ? null : winner.name());
            byDevice.put(entry.getKey(), deviceStats);
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("by_severity", bySeverity);
        out.put("by_device", byDevice);
        return out;
    }
}
