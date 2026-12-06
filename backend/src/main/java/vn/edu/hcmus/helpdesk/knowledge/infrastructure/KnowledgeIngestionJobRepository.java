package vn.edu.hcmus.helpdesk.knowledge.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.edu.hcmus.helpdesk.knowledge.domain.KnowledgeIngestionJob;
import java.util.UUID;
import java.util.Optional;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

public interface KnowledgeIngestionJobRepository extends JpaRepository<KnowledgeIngestionJob, UUID> {
    @Query(value = """
            SELECT * FROM knowledge_ingestion_jobs
            WHERE (status = 'PENDING' AND next_run_at <= CURRENT_TIMESTAMP)
               OR (status = 'RUNNING' AND (locked_until <= CURRENT_TIMESTAMP OR locked_until IS NULL))
            ORDER BY next_run_at, id
            LIMIT 1 FOR UPDATE SKIP LOCKED
            """, nativeQuery = true)
    Optional<KnowledgeIngestionJob> lockNextDue();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select j from KnowledgeIngestionJob j where j.id = :id")
    Optional<KnowledgeIngestionJob> lockById(@Param("id") UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select j from KnowledgeIngestionJob j where j.documentId = :documentId order by j.id")
    List<KnowledgeIngestionJob> lockByDocumentId(@Param("documentId") UUID documentId);

    Optional<KnowledgeIngestionJob> findFirstByDocumentIdOrderByCreatedAtDesc(UUID documentId);
}
