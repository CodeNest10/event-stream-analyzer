package com.codenest.eventstream.types.device;

import java.util.Optional;

/**
 * Severity levels, declared highest first - that order is what breaks ties when two
 * levels occur equally often on a device.
 */
public enum Severity {
    CRITICAL,
    ERROR,
    WARN,
    INFO;

    /** Parses a severity name exactly (case-sensitive), or empty when unknown. */
    public static Optional<Severity> parse(String raw) {
        if (raw == null) {
            return Optional.empty();
        }
        for (Severity severity : values()) {
            if (severity.name().equals(raw)) {
                return Optional.of(severity);
            }
        }
        return Optional.empty();
    }

    /** {@code true} when this severity outranks {@code other}. */
    public boolean isHigherThan(Severity other) {
        return this.ordinal() < other.ordinal();
    }
}
