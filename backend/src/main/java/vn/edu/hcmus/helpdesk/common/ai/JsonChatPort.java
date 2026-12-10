package vn.edu.hcmus.helpdesk.common.ai;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Duration;
import java.util.Map;

/** Structured chat completion using the configured live provider and a caller-supplied deadline. */
public interface JsonChatPort {
    static Map<String, Object> schema(String name, Map<String, Object> properties) {
        return Map.of("type", "json_schema", "json_schema", Map.of("name", name, "strict", true, "schema",
                Map.of("type", "object", "properties", properties, "required", properties.keySet(), "additionalProperties", false)));
    }

    JsonNode complete(String prompt, Object input, Map<String, Object> responseFormat, int maxCompletionTokens, Duration remaining);
}
