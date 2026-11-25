package com.codenest.eventstream.types.access;

import com.codenest.eventstream.core.AbstractAggregator;
import com.codenest.eventstream.input.ParsedRecord;
import com.codenest.eventstream.stats.Statistics;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Access records: {@code user}, {@code door}, a valid {@code result} and an integer
 * {@code duration_ms}.
 *
 * <p>Per door: decision-time spread, GRANTED/DENIED counts, and anyone denied three or
 * more times at that door.
 */
public final class AccessRecordAggregator extends AbstractAggregator {

    static final String KEY_USER = "user";
    static final String KEY_DOOR = "door";
    static final String KEY_RESULT = "result";
    static final String KEY_DURATION = "duration_ms";

    private static final int DENIED_FLAG_THRESHOLD = 3;

    private final Map<String, DoorStats> statsByDoor = new TreeMap<>();

    private static final class DoorStats {
        final List<Long> durations = new ArrayList<>();
        final Map<AccessResult, Long> resultCounts = new EnumMap<>(AccessResult.class);
        final Map<String, Long> deniedByUser = new TreeMap<>();
    }

    @Override
    protected boolean matches(ParsedRecord record) {
        return record.hasAll(KEY_USER, KEY_DOOR)
                && AccessResult.parse(record.get(KEY_RESULT)).isPresent()
                && record.getLong(KEY_DURATION).isPresent();
    }

    @Override
    protected void consume(ParsedRecord record) {
        String door = record.get(KEY_DOOR);
        String user = record.get(KEY_USER);
        AccessResult result = AccessResult.parse(record.get(KEY_RESULT)).orElseThrow();
        long duration = record.getLong(KEY_DURATION).orElseThrow();

        DoorStats stats = statsByDoor.computeIfAbsent(door, key -> new DoorStats());
        stats.durations.add(duration);
        stats.resultCounts.merge(result, 1L, Long::sum);
        if (result == AccessResult.DENIED) {
            stats.deniedByUser.merge(user, 1L, Long::sum);
        }
    }

    @Override
    public Map<String, Object> result() {
        Map<String, Object> out = new LinkedHashMap<>();
        for (Map.Entry<String, DoorStats> entry : statsByDoor.entrySet()) {
            DoorStats stats = entry.getValue();
            List<Long> sorted = new ArrayList<>(stats.durations);
            Collections.sort(sorted);

            Map<String, Object> decisionTimes = new LinkedHashMap<>();
            decisionTimes.put("min", sorted.get(0));
            decisionTimes.put("50_percentile", Statistics.nearestRankPercentile(sorted, 50));
            decisionTimes.put("90_percentile", Statistics.nearestRankPercentile(sorted, 90));
            decisionTimes.put("99_percentile", Statistics.nearestRankPercentile(sorted, 99));
            decisionTimes.put("max", sorted.get(sorted.size() - 1));

            Map<String, Object> results = new LinkedHashMap<>();
            for (AccessResult result : AccessResult.values()) {
                results.put(result.name(), stats.resultCounts.getOrDefault(result, 0L));
            }

            List<String> flagged = new ArrayList<>();
            for (Map.Entry<String, Long> denied : stats.deniedByUser.entrySet()) {
                if (denied.getValue() >= DENIED_FLAG_THRESHOLD) {
                    flagged.add(denied.getKey());
                }
            }

            Map<String, Object> doorOut = new LinkedHashMap<>();
            doorOut.put("decision_times", decisionTimes);
            doorOut.put("results", results);
            doorOut.put("flagged_users", flagged);
            out.put(entry.getKey(), doorOut);
        }
        return out;
    }
}
