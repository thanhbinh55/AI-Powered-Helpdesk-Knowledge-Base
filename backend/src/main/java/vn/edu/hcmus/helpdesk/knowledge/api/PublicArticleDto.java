package vn.edu.hcmus.helpdesk.knowledge.api;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Customer-facing article projection; internal document and chunk metadata stay private. */
public record PublicArticleDto(UUID documentId, String title, String excerpt, String category, List<String> tags,
        long viewCount, Instant updatedAt, long helpfulCount, long notHelpfulCount, Boolean myVote) {}
