package vn.edu.hcmus.helpdesk.knowledge.api;

import vn.edu.hcmus.helpdesk.knowledge.domain.DocumentStatus;
import vn.edu.hcmus.helpdesk.knowledge.domain.KnowledgeDocument;
import java.time.Instant;
import java.util.UUID;
import java.util.List;

/** Public metadata excluding storage keys, hashes and embedding vectors. */
public record KnowledgeDocumentDto(UUID id, String title, String originalFilename, String mimeType,
        long sizeBytes, DocumentStatus status, boolean published, UUID uploadedBy, String failureCode,
        Instant publishedAt, Instant archivedAt, Instant createdAt, Instant updatedAt,
        String category, List<String> tags, long viewCount, int currentVersion) {
    public static KnowledgeDocumentDto from(KnowledgeDocument document) {
        return new KnowledgeDocumentDto(document.getId(), document.getTitle(), document.getOriginalFilename(),
                document.getMimeType(), document.getSizeBytes(), document.getStatus(), document.isPublished(),
                document.getUploadedBy(), document.getFailureCode(), document.getPublishedAt(),
                document.getArchivedAt(), document.getCreatedAt(), document.getUpdatedAt(),
                document.getCategory(), List.of(document.getTags()), document.getViewCount(),
                document.getCurrentVersion());
    }
}
