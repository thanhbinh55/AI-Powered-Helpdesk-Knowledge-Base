package vn.edu.hcmus.helpdesk.knowledge.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.edu.hcmus.helpdesk.knowledge.domain.KnowledgeDocumentVersion;

import java.util.List;
import java.util.UUID;
import java.time.Instant;

public interface KnowledgeDocumentVersionRepository extends JpaRepository<KnowledgeDocumentVersion, UUID> {
    /** Returns immutable snapshots with the newest saved version first. */
    List<KnowledgeDocumentVersion> findByDocumentIdOrderByVersionNoDesc(UUID documentId);

    interface HistoryRow {
        int getVersionNumber();
        String getTitle();
        String getContent();
        String getCreatedByName();
        Instant getCreatedAt();
    }

    /** Reads the editor display name as a scalar projection without importing Identity entities. */
    @Query(value = """
            SELECT v.version_no AS "versionNumber", v.title, v.markdown_content AS "content",
                   u.full_name AS "createdByName", v.created_at AS "createdAt"
            FROM knowledge_document_versions v JOIN users u ON u.id = v.edited_by
            WHERE v.document_id = :documentId ORDER BY v.version_no DESC
            """, nativeQuery = true)
    List<HistoryRow> findHistory(@Param("documentId") UUID documentId);
}
