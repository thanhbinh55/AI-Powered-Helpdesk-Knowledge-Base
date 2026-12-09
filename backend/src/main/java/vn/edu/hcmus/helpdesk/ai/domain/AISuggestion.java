package vn.edu.hcmus.helpdesk.ai.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import vn.edu.hcmus.helpdesk.ai.port.AISuggestionDto;
import vn.edu.hcmus.helpdesk.common.error.AppException;
import vn.edu.hcmus.helpdesk.common.error.ErrorCode;
import vn.edu.hcmus.helpdesk.knowledge.port.RetrievedChunk;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Table ai_suggestions (Template 2 Table 4.9). Only GENERATED suggestions can be applied or discarded. */
@Entity
@Table(name = "ai_suggestions")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AISuggestion {
    private static final String TICKET_VERSION_SEPARATOR = "@";

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "ticket_id", nullable = false, updatable = false)
    private UUID ticketId;

    @Column(name = "requested_by", nullable = false, updatable = false)
    private UUID requestedBy;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AISuggestionStatus status;

    @Column(name = "suggested_text", columnDefinition = "text")
    private String suggestedText;

    @Column(name = "model_name", length = 120)
    private String modelName;

    @Column(name = "prompt_version", nullable = false, length = 50)
    private String promptContext;

    @Column(name = "latency_ms")
    private Integer latencyMs;

    @Column(name = "error_code", length = 100)
    private String errorCode;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "applied_at")
    private Instant appliedAt;

    @OneToMany(mappedBy = "suggestion", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("citationOrder ASC")
    private List<AISuggestionSource> sources = new ArrayList<>();

    private AISuggestion(UUID ticketId, UUID requestedBy, AISuggestionStatus status, String promptVersion,
                         int latencyMs, Instant now) {
        this.ticketId = ticketId;
        this.requestedBy = requestedBy;
        this.status = status;
        this.promptContext = promptVersion;
        this.latencyMs = latencyMs;
        this.createdAt = now;
    }

    /** Cited chunks are copied as immutable snapshots, in citation order [1], [2], ... */
    public static AISuggestion generated(UUID ticketId, UUID requestedBy, String suggestedText, String modelName,
                                         String promptVersion, long ticketVersion, int latencyMs, Instant now,
                                         List<RetrievedChunk> citedChunks) {
        if (suggestedText == null || suggestedText.isBlank() || citedChunks.isEmpty()) {
            throw new IllegalArgumentException("A generated suggestion needs text and at least one citation");
        }
        // shortcut: keep both versions in prompt_version until a dedicated ticket version column is available.
        var suggestion = new AISuggestion(ticketId, requestedBy, AISuggestionStatus.GENERATED,
                promptVersion + TICKET_VERSION_SEPARATOR + ticketVersion, latencyMs, now);
        suggestion.suggestedText = suggestedText;
        suggestion.modelName = modelName;
        for (int i = 0; i < citedChunks.size(); i++) {
            suggestion.sources.add(AISuggestionSource.snapshot(suggestion, citedChunks.get(i), i + 1));
        }
        return suggestion;
    }

    /** Abstention: no chunk passed the similarity threshold, so the LLM was never called. */
    public static AISuggestion insufficientEvidence(UUID ticketId, UUID requestedBy, String promptVersion,
                                                    int latencyMs, Instant now) {
        return new AISuggestion(ticketId, requestedBy, AISuggestionStatus.INSUFFICIENT_EVIDENCE, promptVersion,
                latencyMs, now);
    }

    /** errorCode is the internal failure reason (e.g. AI_INVALID_CITATION), kept for audit and evaluation. */
    public static AISuggestion failed(UUID ticketId, UUID requestedBy, String promptVersion, int latencyMs,
                                      String errorCode, Instant now) {
        var suggestion = new AISuggestion(ticketId, requestedBy, AISuggestionStatus.FAILED, promptVersion,
                latencyMs, now);
        suggestion.errorCode = errorCode;
        return suggestion;
    }

    public void markApplied(Instant now) {
        requireGenerated();
        status = AISuggestionStatus.APPLIED;
        appliedAt = now;
    }

    public void markDiscarded() {
        requireGenerated();
        status = AISuggestionStatus.DISCARDED;
    }

    public void requireGenerated() {
        if (status != AISuggestionStatus.GENERATED) {
            throw AppException.conflict(ErrorCode.SUGGESTION_NOT_APPLICABLE,
                    "Gợi ý này đã được dùng hoặc đã bỏ, không thể dùng lại.");
        }
    }

    public void requireTicketVersion(long ticketVersion) {
        if (!promptContext.equals(getPromptVersion() + TICKET_VERSION_SEPARATOR + ticketVersion)) {
            throw AppException.conflict(ErrorCode.TICKET_VERSION_CONFLICT,
                    "Phiếu vừa thay đổi. Vui lòng tải lại hội thoại và kiểm tra bản nháp.");
        }
    }

    public String getPromptVersion() {
        int separator = promptContext.lastIndexOf(TICKET_VERSION_SEPARATOR);
        return separator < 0 ? promptContext : promptContext.substring(0, separator);
    }

    public AISuggestionDto toDto() {
        var citations = sources.stream().map(source -> new AISuggestionDto.CitationDto(
                source.getId(), source.getChunkId(), source.getCitationOrder(), source.getScore(),
                source.getDocumentTitleSnapshot(), source.getExcerptSnapshot(), source.getPageNumberSnapshot()))
                .toList();
        return new AISuggestionDto(id, ticketId, requestedBy, status, suggestedText, modelName, getPromptVersion(),
                latencyMs, errorCode, createdAt, appliedAt, citations);
    }
}
