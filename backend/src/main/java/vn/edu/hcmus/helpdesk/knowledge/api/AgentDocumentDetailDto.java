package vn.edu.hcmus.helpdesk.knowledge.api;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import vn.edu.hcmus.helpdesk.common.api.PageResponse.PageMetadata;
import vn.edu.hcmus.helpdesk.knowledge.domain.DocumentStatus;
import vn.edu.hcmus.helpdesk.knowledge.domain.KnowledgeDocument;
import vn.edu.hcmus.helpdesk.knowledge.api.KnowledgeDocumentDetailDto.ChunkDto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Agent-facing detail projection; omits Admin-only fields (uploadedBy, attempts, maxAttempts, failureCode, archivedAt). */
public record AgentDocumentDetailDto(
        UUID id,
        String title,
        String originalFilename,
        String mimeType,
        long sizeBytes,
        DocumentStatus status,
        boolean published,
        Instant publishedAt,
        Instant createdAt,
        Instant updatedAt,
        String category,
        List<String> tags,
        long viewCount,
        int currentVersion,
        List<ChunkDto> chunks,
        long chunkCount,
        PageMetadata chunkPage,
        String content,
        @JsonUnwrapped KnowledgeVotesDto votes) implements KnowledgeDocumentDetailView {

    public static AgentDocumentDetailDto from(
            KnowledgeDocument document,
            long viewCount,
            List<ChunkDto> chunks,
            long chunkCount,
            PageMetadata chunkPage,
            KnowledgeVotesDto votes) {
        return new AgentDocumentDetailDto(
                document.getId(),
                document.getTitle(),
                document.getOriginalFilename(),
                document.getMimeType(),
                document.getSizeBytes(),
                document.getStatus(),
                document.isPublished(),
                document.getPublishedAt(),
                document.getCreatedAt(),
                document.getUpdatedAt(),
                document.getCategory(),
                List.of(document.getTags()),
                viewCount,
                document.getCurrentVersion(),
                chunks,
                chunkCount,
                chunkPage,
                document.getMarkdownContent(),
                votes);
    }
}
