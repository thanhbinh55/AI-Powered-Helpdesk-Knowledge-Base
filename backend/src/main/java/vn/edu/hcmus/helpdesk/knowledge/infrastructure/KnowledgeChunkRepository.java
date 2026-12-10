package vn.edu.hcmus.helpdesk.knowledge.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.edu.hcmus.helpdesk.knowledge.domain.KnowledgeChunk;
import java.util.UUID;
import java.util.List;
import java.util.Optional;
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
            WITH current_chunks AS (
                SELECT c.*, d.title AS document_title,
                       CAST(row_number() OVER (PARTITION BY c.document_id ORDER BY c.chunk_index) - 1 AS integer) AS local_index
                FROM knowledge_chunks c JOIN knowledge_documents d ON d.id = c.document_id
                WHERE d.status = 'READY' AND d.published = true
                  AND :role IN ('AGENT', 'ADMIN') AND c.document_version = d.current_version
            )
            SELECT c.id AS "chunkId", c.document_id AS "documentId", c.document_title AS "documentTitle",
                   c.local_index AS "chunkIndex", c.page_number AS "pageNumber", c.content,
                   1 - (c.embedding <=> CAST(:vector AS vector)) AS "similarityScore"
            FROM current_chunks c
            WHERE 1 - (c.embedding <=> CAST(:vector AS vector)) >= :minSimilarity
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
              AND c.document_version = d.current_version
            """, nativeQuery = true)
    long countPublishable(@Param("ids") List<UUID> ids);

    /** Resolves the cited version, including archived content and uploaded documents without version rows. */
    @Query(value = """
            SELECT COALESCE(v.markdown_content, (
                SELECT string_agg(s.content, chr(10) ORDER BY s.chunk_index)
                FROM knowledge_chunks s
                WHERE s.document_id = c.document_id AND s.document_version = c.document_version
                  AND (s.content ILIKE '%nguồn%' OR s.content ILIKE '%source%')
            ))
            FROM knowledge_chunks c
            LEFT JOIN knowledge_document_versions v
              ON v.document_id = c.document_id AND v.version_no = c.document_version
            WHERE c.id = :id
            """, nativeQuery = true)
    Optional<String> findCitationSourceText(@Param("id") UUID id);

    Page<KnowledgeChunk> findByDocumentIdAndDocumentVersion(UUID documentId, int documentVersion, Pageable pageable);

    /** Called under the document write lock so all versions share one monotonic index sequence. */
    @Query("select coalesce(max(c.chunkIndex), -1) from KnowledgeChunk c where c.documentId = :id")
    int findLastIndex(@Param("id") UUID id);
}
