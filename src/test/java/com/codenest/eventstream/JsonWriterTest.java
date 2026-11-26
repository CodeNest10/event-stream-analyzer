package com.codenest.eventstream;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.codenest.eventstream.output.JsonWriter;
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
