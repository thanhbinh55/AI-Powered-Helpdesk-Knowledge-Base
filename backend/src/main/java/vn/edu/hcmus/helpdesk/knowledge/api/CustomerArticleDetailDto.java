package vn.edu.hcmus.helpdesk.knowledge.api;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import vn.edu.hcmus.helpdesk.knowledge.domain.KnowledgeDocument;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Customer-facing article detail projection; excludes internal chunks, jobs, and Admin metadata. */
public record CustomerArticleDetailDto(
        UUID id,
        String title,
        String content,
        String category,
        List<String> tags,
        long viewCount,
        Instant updatedAt,
        @JsonUnwrapped KnowledgeVotesDto votes) implements KnowledgeDocumentDetailView {

    public static CustomerArticleDetailDto from(
            KnowledgeDocument document,
            long viewCount,
            KnowledgeVotesDto votes) {
        return new CustomerArticleDetailDto(
                document.getId(),
                document.getTitle(),
                document.getMarkdownContent(),
                document.getCategory(),
                List.of(document.getTags()),
                viewCount,
                document.getUpdatedAt(),
                votes);
    }
}
