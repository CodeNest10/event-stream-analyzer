package com.codenest.eventstream.input;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Parses space-separated {@code key=value} pairs. A value may be quoted when it contains
 * spaces, e.g. {@code msg="Heartbeat OK"}.
 *
 * <p>Junk tokens are dropped rather than rejected - whether what remains is a usable
 * record is for classification to decide. Never throws on bad input.
 */
public final class KeyValueLineParser implements LineParser {

    @Override
    public String formatName() {
        return "key=value";
    }

    @Override
    public Optional<ParsedRecord> parse(String line) {
        if (line == null || line.isBlank()) {
            return Optional.empty();
        }
        Map<String, String> fields = new LinkedHashMap<>();
        int i = 0;
        int n = line.length();
        while (i < n) {
            while (i < n && Character.isWhitespace(line.charAt(i))) {
                i++;
            }
            if (i >= n) {
                break;
            }
            int eq = -1;
            int tokenStart = i;
            // Find the '=' that ends the key; keys contain no spaces.
            int j = i;
            while (j < n && !Character.isWhitespace(line.charAt(j))) {
                if (line.charAt(j) == '=') {
                    eq = j;
                    break;
                }
                j++;
            }
            if (eq < 0) {
                // No '=' in this token: skip the whole token.
                i = j;
                continue;
            }
            String key = line.substring(tokenStart, eq);
            int valueStart = eq + 1;
            String value;
            if (valueStart < n && line.charAt(valueStart) == '"') {
                int closing = line.indexOf('"', valueStart + 1);
                if (closing < 0) {
                    // Unterminated quote: take the rest of the line and stop.
                    value = line.substring(valueStart + 1);
                    i = n;
                } else {
                    value = line.substring(valueStart + 1, closing);
                    i = closing + 1;
                }
            } else {
                int end = valueStart;
                while (end < n && !Character.isWhitespace(line.charAt(end))) {
                    end++;
                }
                value = line.substring(valueStart, end);
                i = end;
            }
            if (!key.isEmpty()) {
                fields.put(key, value);
            }
        }
        if (fields.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new ParsedRecord(fields));
    }
}
