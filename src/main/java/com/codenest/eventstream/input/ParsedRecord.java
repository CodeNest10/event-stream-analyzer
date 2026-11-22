package com.codenest.eventstream.input;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * One input line, parsed into key/value pairs.
 *
 * <p>Deliberately format-neutral: nothing downstream of the parser knows whether the line
 * arrived as key=value or something else.
 */
public final class ParsedRecord {

    private final Map<String, String> fields;

    public ParsedRecord(Map<String, String> fields) {
        this.fields = Collections.unmodifiableMap(new LinkedHashMap<>(fields));
    }

    public Map<String, String> fields() {
        return fields;
    }

    public boolean has(String key) {
        String value = fields.get(key);
        return value != null && !value.isEmpty();
    }

    public boolean hasAll(String... keys) {
        for (String key : keys) {
            if (!has(key)) {
                return false;
            }
        }
        return true;
    }

    public String get(String key) {
        return fields.get(key);
    }

    /** The value as a double, or empty when the key is absent or not numeric. */
    public Optional<Double> getDouble(String key) {
        String raw = fields.get(key);
        if (raw == null || raw.isEmpty()) {
            return Optional.empty();
        }
        try {
            double value = Double.parseDouble(raw);
            if (Double.isNaN(value) || Double.isInfinite(value)) {
                return Optional.empty();
            }
            return Optional.of(value);
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    /** The value as a long, or empty when the key is absent or not an integer. */
    public Optional<Long> getLong(String key) {
        String raw = fields.get(key);
        if (raw == null || raw.isEmpty()) {
            return Optional.empty();
        }
        try {
            return Optional.of(Long.parseLong(raw));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    @Override
    public String toString() {
        return "ParsedRecord" + fields;
    }
}
