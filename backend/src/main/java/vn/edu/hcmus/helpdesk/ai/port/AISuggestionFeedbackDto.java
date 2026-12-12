package vn.edu.hcmus.helpdesk.ai.port;

import vn.edu.hcmus.helpdesk.ai.domain.AISuggestionFeedbackRating;

import java.time.Instant;
import java.util.UUID;

public record AISuggestionFeedbackDto(UUID suggestionId, AISuggestionFeedbackRating rating,
                                      Instant createdAt, Instant updatedAt) {
}
