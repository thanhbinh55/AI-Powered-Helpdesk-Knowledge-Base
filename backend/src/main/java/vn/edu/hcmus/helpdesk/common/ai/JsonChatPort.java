package vn.edu.hcmus.helpdesk.common.ai;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Duration;
import java.util.Map;

/** Structured chat completion using the configured live provider and a caller-supplied deadline. */
public interface JsonChatPort {
    JsonNode complete(String prompt, Object input, Map<String, Object> responseFormat, Duration remaining);
}
