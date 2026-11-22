package com.codenest.eventstream.input;

import java.util.Optional;

/**
 * Turns a raw input line into a {@link ParsedRecord}.
 *
 * <p>Strategy: a new input format is a new implementation, not a change here.
 */
public interface LineParser {

    /** Parses a line, or returns empty when the line carries no usable key/value pairs. */
    Optional<ParsedRecord> parse(String line);

    /** Name used in error messages and logs. */
    String formatName();
}
