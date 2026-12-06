package vn.edu.hcmus.helpdesk.knowledge.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.edu.hcmus.helpdesk.knowledge.domain.KnowledgeChunk;
import java.util.UUID;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface KnowledgeChunkRepository extends JpaRepository<KnowledgeChunk, UUID> {
    interface SearchRow {
        UUID getChunkId();
        UUID getDocumentId();
        String getDocumentTitle();
        int getChunkIndex();
        Integer getPageNumber();
        String getContent();
        double getSimilarityScore();
    }

    @Query(value = """
            SELECT c.id AS "chunkId", c.document_id AS "documentId", d.title AS "documentTitle",
                   c.chunk_index AS "chunkIndex", c.page_number AS "pageNumber", c.content,
                   1 - (c.embedding <=> CAST(:vector AS vector)) AS "similarityScore"
            FROM knowledge_chunks c JOIN knowledge_documents d ON d.id = c.document_id
            WHERE d.status = 'READY' AND d.published = true
              AND :role IN ('AGENT', 'ADMIN')
              AND 1 - (c.embedding <=> CAST(:vector AS vector)) >= :minSimilarity
            ORDER BY c.embedding <=> CAST(:vector AS vector), c.id
            LIMIT :limit
            """, nativeQuery = true)
    List<SearchRow> searchPublished(@Param("vector") String vector, @Param("role") String role,
                                   @Param("limit") int limit, @Param("minSimilarity") double minSimilarity);

    @Query("select distinct c.documentId from KnowledgeChunk c where c.id in :ids")
    List<UUID> findDocumentIds(@Param("ids") List<UUID> ids);

    @Query(value = """
            SELECT count(*) FROM knowledge_chunks c JOIN knowledge_documents d ON d.id = c.document_id
            WHERE c.id IN (:ids) AND d.status = 'READY' AND d.published = true
            """, nativeQuery = true)
    long countPublishable(@Param("ids") List<UUID> ids);

    Page<KnowledgeChunk> findByDocumentId(UUID documentId, Pageable pageable);
}
