package vn.edu.hcmus.helpdesk.knowledge.port;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import vn.edu.hcmus.helpdesk.common.security.ActorPrincipal;

/**
 * Public Port of Module Knowledge (Template 2 Section 3.3.3, Figures 3.3a & 3.3d).
 * Filters READY & published = true before LIMIT and re-verifies publishability before saving AI suggestions.
 */
public interface KnowledgeRetriever {

    /** Embeds the query outside a database transaction and returns eligible sources ranked by similarity. */
    List<RetrievedChunk> search(String queryText, ActorPrincipal actor, int limit, double minSimilarity);

    /** Requires the caller's save transaction so source locks remain held until the suggestion commits. */
    boolean areChunksStillPublishable(Collection<UUID> chunkIds);

    /** Caller must first authorize access to the citation that references this chunk. */
    Optional<String> findCitationOrigin(UUID chunkId);
}
