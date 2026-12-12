package vn.edu.hcmus.helpdesk.ai.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record AISuggestionFeedbackRequest(@NotBlank @Pattern(regexp = "HELPFUL|NOT_HELPFUL") String rating) {
}
