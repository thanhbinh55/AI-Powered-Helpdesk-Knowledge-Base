package vn.edu.hcmus.helpdesk.knowledge.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import vn.edu.hcmus.helpdesk.knowledge.domain.KnowledgeDocument;
import java.util.UUID;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

public interface KnowledgeDocumentRepository extends JpaRepository<KnowledgeDocument, UUID> {
    /** Literal title/filename matching; all supplied ledger filters apply before pagination/count. */
    @Query(value = """
            SELECT d.* FROM knowledge_documents d
            WHERE (CAST(:category AS text) IS NULL OR d.category = :category)
              AND (CAST(:tag AS text) IS NULL OR CAST(:tag AS text) = ANY(d.tags))
              AND (CAST(:status AS text) IS NULL OR d.status = :status)
              AND (CAST(:query AS text) IS NULL OR d.title ILIKE :query ESCAPE '!' OR d.original_filename ILIKE :query ESCAPE '!')
            ORDER BY d.created_at DESC, d.id
            """, countQuery = """
            SELECT count(*) FROM knowledge_documents d
            WHERE (CAST(:category AS text) IS NULL OR d.category = :category)
              AND (CAST(:tag AS text) IS NULL OR CAST(:tag AS text) = ANY(d.tags))
              AND (CAST(:status AS text) IS NULL OR d.status = :status)
              AND (CAST(:query AS text) IS NULL OR d.title ILIKE :query ESCAPE '!' OR d.original_filename ILIKE :query ESCAPE '!')
            """, nativeQuery = true)
    Page<KnowledgeDocument> findLedger(@Param("category") String category, @Param("tag") String tag,
            @Param("status") String status, @Param("query") String query, Pageable pageable);

    /** Serializes lifecycle writers before they read a job list that another edit may extend. */
    @Query(value = "SELECT 1 FROM pg_advisory_xact_lock(hashtextextended('knowledge-document:' || CAST(:id AS text), 0))", nativeQuery = true)
    int lockLifecycle(@Param("id") UUID id);

    @Query(value = "SELECT storage_key FROM knowledge_documents WHERE source_type = 'UPLOAD' AND storage_key IS NOT NULL", nativeQuery = true)
    List<String> findStorageKeys();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from KnowledgeDocument d where d.id = :id")
    Optional<KnowledgeDocument> lockById(@Param("id") UUID id);

    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("select d from KnowledgeDocument d where d.id = :id")
    Optional<KnowledgeDocument> lockForRead(@Param("id") UUID id);

    @Query(value = "SELECT * FROM knowledge_documents WHERE id IN (:ids) ORDER BY id FOR SHARE", nativeQuery = true)
    List<KnowledgeDocument> lockForSources(@Param("ids") List<UUID> ids);
}
