package com.codenest.eventstream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.codenest.eventstream.input.KeyValueLineParser;
import com.codenest.eventstream.input.LineParser;
import com.codenest.eventstream.input.ParsedRecord;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class KeyValueLineParserTest {

    private final LineParser parser = new KeyValueLineParser();

    @Test
    @DisplayName("parses plain key=value pairs")
    void parsesPlainPairs() {
        ParsedRecord record = parser.parse(
                "ts=2024-05-10T08:00:00Z sensor=temperature_celsius reading=21.5").orElseThrow();
        assertEquals("2024-05-10T08:00:00Z", record.get("ts"));
        assertEquals("temperature_celsius", record.get("sensor"));
        assertEquals(21.5, record.getDouble("reading").orElseThrow(), 1e-9);
    }

    @Test
    @DisplayName("keeps spaces inside a quoted value")
    void parsesQuotedValueWithSpaces() {
        ParsedRecord record = parser.parse(
                "ts=1 severity=INFO device=thermostat-01 msg=\"Heartbeat OK\"").orElseThrow();
        assertEquals("Heartbeat OK", record.get("msg"));
        assertEquals("thermostat-01", record.get("device"));
    }

    @Test
    @DisplayName("keeps reading pairs after a quoted value")
    void parsesPairsAfterQuotedValue() {
        ParsedRecord record = parser.parse(
                "ts=1 severity=ERROR msg=\"Latch jammed badly\" device=door-lock-07 code=E41")
                .orElseThrow();
        assertEquals("Latch jammed badly", record.get("msg"));
        assertEquals("door-lock-07", record.get("device"));
        assertEquals("E41", record.get("code"));
    }

    @Test
    @DisplayName("tolerates extra whitespace between pairs")
    void toleratesExtraWhitespace() {
        ParsedRecord record = parser.parse("  ts=1    sensor=co2_ppm \t reading=410  ").orElseThrow();
        assertEquals("co2_ppm", record.get("sensor"));
        assertEquals(410L, record.getLong("reading").orElseThrow());
    }

    @Test
    @DisplayName("drops tokens that are not key=value and keeps the rest")
    void dropsNonPairTokens() {
        ParsedRecord record = parser.parse("ts=1 ###CORRUPTED### !!! sensor=x reading=1").orElseThrow();
        assertFalse(record.has("###CORRUPTED###"));
        assertEquals("x", record.get("sensor"));
        assertEquals(3, record.fields().size());
    }

    @Test
    @DisplayName("returns empty for blank, null and pair-free lines")
    void returnsEmptyForUnusableLines() {
        assertTrue(parser.parse("").isEmpty());
        assertTrue(parser.parse("   ").isEmpty());
        assertTrue(parser.parse(null).isEmpty());
        assertTrue(parser.parse("###CORRUPTED LINE### !!!").isEmpty());
    }

    @Test
    @DisplayName("an unterminated quote swallows the rest of the line without throwing")
    void handlesUnterminatedQuote() {
        Optional<ParsedRecord> parsed = parser.parse("ts=1 msg=\"never closed sensor=x");
        assertTrue(parsed.isPresent());
        assertEquals("never closed sensor=x", parsed.get().get("msg"));
    }

    @Test
    @DisplayName("non-numeric and absent values report as absent numbers")
    void numericAccessorsRejectJunk() {
        ParsedRecord record = parser.parse("ts=1 sensor=t reading=abc duration_ms=1.5").orElseThrow();
        assertTrue(record.getDouble("reading").isEmpty());
        assertTrue(record.getLong("duration_ms").isEmpty(), "1.5 is not a valid integer");
        assertTrue(record.getDouble("missing").isEmpty());
    }

    @Test
    @DisplayName("Java number literals are not valid values in this log format")
    void rejectsJavaNumericLiterals() {
        for (String value : new String[] {"5f", "5d", "0x10", "1e5", "+5", "Infinity", "NaN"}) {
            ParsedRecord record = parser.parse("ts=1 reading=" + value).orElseThrow();
            assertTrue(record.getDouble("reading").isEmpty(), value + " must not parse");
        }
        for (String value : new String[] {"+5", "5L", "0x10", "1e5", " 5"}) {
            ParsedRecord record = parser.parse("ts=1 duration_ms=" + value).orElseThrow();
            assertTrue(record.getLong("duration_ms").isEmpty(), value + " must not parse");
        }
    }

    @Test
    @DisplayName("isIntegerLiteral tells whole readings from decimal ones")
    void recognisesIntegerLiterals() {
        ParsedRecord record = parser.parse("ts=1 whole=40 negative=-7 decimal=25.0 text=abc")
                .orElseThrow();
        assertTrue(record.isIntegerLiteral("whole"));
        assertTrue(record.isIntegerLiteral("negative"));
        assertFalse(record.isIntegerLiteral("decimal"));
        assertFalse(record.isIntegerLiteral("text"));
        assertFalse(record.isIntegerLiteral("missing"));
    }

    @Test
    @DisplayName("an empty value counts as absent")
    void emptyValueCountsAsAbsent() {
        ParsedRecord record = parser.parse("ts=1 sensor= reading=5").orElseThrow();
        assertFalse(record.has("sensor"));
    }
}
