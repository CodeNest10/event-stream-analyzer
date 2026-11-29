package com.codenest.eventstream.input;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * One input line, parsed into key/value pairs.
 *
 * <p>Deliberately format-neutral: nothing downstream of the parser knows whether the line
 * arrived as key=value or something else.
 */
public final class ParsedRecord {

    /** A plain decimal number: no exponent, no type suffix, no hex, no leading plus. */
    private static final Pattern DECIMAL = Pattern.compile("-?\\d+(\\.\\d+)?");

    /** A plain integer, same restrictions. */
    private static final Pattern INTEGER = Pattern.compile("-?\\d+");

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

    /**
     * The value as a double, or empty when the key is absent or is not a plain decimal
     * number.
     *
     * <p>The pattern check matters: {@code Double.parseDouble} would happily accept
     * {@code 5f}, {@code 0x1p3}, {@code 1e5} and {@code +5}, none of which belong in this
     * log format. Those lines are treated as malformed and skipped.
     */
    public Optional<Double> getDouble(String key) {
        String raw = fields.get(key);
        if (raw == null || raw.isEmpty() || !DECIMAL.matcher(raw).matches()) {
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

    /** The value as a long, or empty when the key is absent or is not a plain integer. */
    public Optional<Long> getLong(String key) {
        String raw = fields.get(key);
        if (raw == null || raw.isEmpty() || !INTEGER.matcher(raw).matches()) {
            return Optional.empty();
        }
        try {
            return Optional.of(Long.parseLong(raw));
        } catch (NumberFormatException e) {
            // Well-formed but out of range for a long.
            return Optional.empty();
        }
    }

    /**
     * Was this value written as a whole number in the input, with no decimal point?
     *
     * <p>Used to decide how a sensor's figures are printed: a sensor whose readings were
     * all integers keeps integer output, one with any decimal reading does not.
     */
    public boolean isIntegerLiteral(String key) {
        String raw = fields.get(key);
        return raw != null && INTEGER.matcher(raw).matches();
    }

    @Override
    public String toString() {
        return "ParsedRecord" + fields;
    }
}
