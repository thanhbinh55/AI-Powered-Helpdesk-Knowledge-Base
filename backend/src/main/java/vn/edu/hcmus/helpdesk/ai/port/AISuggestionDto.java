package vn.edu.hcmus.helpdesk.ai.port;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import vn.edu.hcmus.helpdesk.ai.domain.AISuggestionFeedbackRating;
import vn.edu.hcmus.helpdesk.ai.domain.AISuggestionStatus;

/**
 * Immutable DTO representing an AI Suggestion and its citation snapshots across module boundaries.
 */
public record AISuggestionDto(
        UUID id,
        UUID ticketId,
        UUID requestedBy,
        String requesterName,
        AISuggestionStatus status,
        String suggestedText,
        String modelName,
        String promptVersion,
        Integer latencyMs,
        String errorCode,
        Instant createdAt,
        Instant appliedAt,
        List<CitationDto> citations,
        AISuggestionFeedbackRating myFeedback
) {
    public AISuggestionDto(UUID id, UUID ticketId, UUID requestedBy, String requesterName, AISuggestionStatus status,
                           String suggestedText, String modelName, String promptVersion, Integer latencyMs,
                           String errorCode, Instant createdAt, Instant appliedAt, List<CitationDto> citations) {
        this(id, ticketId, requestedBy, requesterName, status, suggestedText, modelName, promptVersion, latencyMs,
                errorCode, createdAt, appliedAt, citations, null);
    }

    public record CitationDto(
            UUID sourceId,
            UUID chunkId,
            int citationOrder,
            Double score,
            String documentTitle,
            String excerpt,
            Integer pageNumber
    ) {
    }
}
