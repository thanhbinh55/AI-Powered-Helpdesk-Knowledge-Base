package vn.edu.hcmus.helpdesk.knowledge.api;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import vn.edu.hcmus.helpdesk.common.api.PageResponse.PageMetadata;
import java.util.List;
import java.util.UUID;

/** Document metadata with a bounded page of source sections for K03/K06 (Admin full view). */
public record KnowledgeDocumentDetailDto(@JsonUnwrapped KnowledgeDocumentDto document,
        List<ChunkDto> chunks, long chunkCount, PageMetadata chunkPage, int attempts, int maxAttempts,
        String content, @JsonUnwrapped KnowledgeVotesDto votes) implements KnowledgeDocumentDetailView {
    public record ChunkDto(UUID id, int chunkIndex, Integer pageNumber, String content) {}
}
