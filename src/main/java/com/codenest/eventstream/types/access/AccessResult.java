package com.codenest.eventstream.types.access;

import java.util.Optional;

/** Outcome of an access attempt. */
public enum AccessResult {
    GRANTED,
    DENIED;

    public static Optional<AccessResult> parse(String raw) {
        if (raw == null) {
            return Optional.empty();
        }
        for (AccessResult result : values()) {
            if (result.name().equals(raw)) {
                return Optional.of(result);
            }
        }
        return Optional.empty();
    }
}
