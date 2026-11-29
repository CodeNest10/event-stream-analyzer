package com.codenest.eventstream.output;

import java.util.Collection;
import java.util.Map;

/**
 * Small pretty-printer for the value tree the aggregators build - nested maps, lists,
 * numbers, strings, booleans and null - at two-space indentation.
 *
 * <p>Hand-written to keep the project dependency-free; the shapes involved are known and
 * narrow, so a full JSON library would be overkill.
 */
public final class JsonWriter {

    private static final String INDENT = "  ";

    private JsonWriter() {
    }

    public static String toPrettyJson(Object value) {
        StringBuilder sb = new StringBuilder();
        write(value, sb, 0);
        sb.append('\n');
        return sb.toString();
    }

    private static void write(Object value, StringBuilder sb, int depth) {
        if (value == null) {
            sb.append("null");
        } else if (value instanceof Map<?, ?> map) {
            writeObject(map, sb, depth);
        } else if (value instanceof Collection<?> collection) {
            writeArray(collection, sb, depth);
        } else if (value instanceof Number number) {
            sb.append(formatNumber(number));
        } else if (value instanceof Boolean bool) {
            sb.append(bool.booleanValue());
        } else {
            writeString(String.valueOf(value), sb);
        }
    }

    private static void writeObject(Map<?, ?> map, StringBuilder sb, int depth) {
        if (map.isEmpty()) {
            sb.append("{}");
            return;
        }
        sb.append("{\n");
        int remaining = map.size();
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            indent(sb, depth + 1);
            writeString(String.valueOf(entry.getKey()), sb);
            sb.append(": ");
            write(entry.getValue(), sb, depth + 1);
            if (--remaining > 0) {
                sb.append(',');
            }
            sb.append('\n');
        }
        indent(sb, depth);
        sb.append('}');
    }

    private static void writeArray(Collection<?> collection, StringBuilder sb, int depth) {
        if (collection.isEmpty()) {
            sb.append("[]");
            return;
        }
        sb.append("[\n");
        int remaining = collection.size();
        for (Object element : collection) {
            indent(sb, depth + 1);
            write(element, sb, depth + 1);
            if (--remaining > 0) {
                sb.append(',');
            }
            sb.append('\n');
        }
        indent(sb, depth);
        sb.append(']');
    }

    private static String formatNumber(Number number) {
        if (number instanceof java.math.BigDecimal decimal) {
            // The scale is deliberate: a value built at scale 1 prints as 21.0, not 21.
            return decimal.toPlainString();
        }
        if (number instanceof Double || number instanceof Float) {
            double d = number.doubleValue();
            if (d == Math.rint(d) && !Double.isInfinite(d)) {
                // Aggregators emit Long for whole values; this is a belt-and-braces guard.
                return String.valueOf((long) d);
            }
            return String.format(java.util.Locale.ROOT, "%.1f", d);
        }
        return number.toString();
    }

    private static void writeString(String raw, StringBuilder sb) {
        sb.append('"');
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        sb.append('"');
    }

    private static void indent(StringBuilder sb, int depth) {
        sb.append(INDENT.repeat(depth));
    }
}
