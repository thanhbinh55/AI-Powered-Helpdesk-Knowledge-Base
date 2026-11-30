package vn.edu.hcmus.helpdesk.knowledge.port;

import java.util.UUID;

/**
 * Immutable retrieved knowledge chunk DTO returned by KnowledgeRetriever.
 */
public record RetrievedChunk(
        UUID chunkId,
        UUID documentId,
        String documentTitle,
        int chunkIndex,
        Integer pageNumber,
        String content,
        double similarityScore
) {
}
