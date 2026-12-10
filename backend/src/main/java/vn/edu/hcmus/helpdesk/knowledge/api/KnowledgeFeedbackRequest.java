package vn.edu.hcmus.helpdesk.knowledge.api;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import jakarta.validation.constraints.NotNull;

import java.io.IOException;

/** A required choice; omission must not become an implicit negative vote. */
public record KnowledgeFeedbackRequest(
        @NotNull @JsonDeserialize(using = StrictBooleanDeserializer.class) Boolean helpful) {

    /** Disables string/number coercion only for this request field, leaving other APIs unchanged. */
    public static class StrictBooleanDeserializer extends JsonDeserializer<Boolean> {
        @Override
        public Boolean deserialize(JsonParser parser, DeserializationContext context) throws IOException {
            return parser.getBooleanValue();
        }
    }
}
