package com.codenest.eventstream;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.codenest.eventstream.output.JsonWriter;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class JsonWriterTest {

    @Test
    @DisplayName("an empty map is written as {}")
    void emptyObject() {
        assertEquals("{}\n", JsonWriter.toPrettyJson(Map.of()));
    }

    @Test
    @DisplayName("nested maps and lists are pretty-printed with 2-space indentation")
    void prettyPrintsWithTwoSpaces() {
        Map<String, Object> inner = new LinkedHashMap<>();
        inner.put("count", 2L);
        inner.put("average", 45L);
        inner.put("std_dev", 5.5);
        inner.put("flagged_users", List.of("user-42"));
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("humidity_percent", inner);

        String expected = """
                {
                  "humidity_percent": {
                    "count": 2,
                    "average": 45,
                    "std_dev": 5.5,
                    "flagged_users": [
                      "user-42"
                    ]
                  }
                }
                """;
        assertEquals(expected, JsonWriter.toPrettyJson(root));
    }

    @Test
    @DisplayName("a BigDecimal keeps its decimal place instead of collapsing to an integer")
    void keepsDecimalScale() {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("std_dev", new BigDecimal("5.0"));
        root.put("median", new BigDecimal("21.0"));
        root.put("average", new BigDecimal("21.3"));
        root.put("zero", new BigDecimal("0.0"));
        root.put("count", 2L);
        String expected = """
                {
                  "std_dev": 5.0,
                  "median": 21.0,
                  "average": 21.3,
                  "zero": 0.0,
                  "count": 2
                }
                """;
        assertEquals(expected, JsonWriter.toPrettyJson(root));
    }

    @Test
    @DisplayName("empty lists, quotes and nulls are escaped and rendered correctly")
    void escapesAndEdgeValues() {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("flagged_users", List.of());
        root.put("msg", "say \"hi\"\n");
        root.put("most_frequent_severity", null);
        String expected = """
                {
                  "flagged_users": [],
                  "msg": "say \\"hi\\"\\n",
                  "most_frequent_severity": null
                }
                """;
        assertEquals(expected, JsonWriter.toPrettyJson(root));
    }
}
