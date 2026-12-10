package vn.edu.hcmus.helpdesk.knowledge.domain;

import jakarta.persistence.*;
import lombok.Getter;
import java.time.Instant;
import java.time.Duration;
import java.util.UUID;
import vn.edu.hcmus.helpdesk.common.error.AppException;
import vn.edu.hcmus.helpdesk.common.error.ErrorCode;

/** Persistent ingestion job with retry and lease metadata. */
@Entity
@Table(name = "knowledge_ingestion_jobs")
@Getter
public class KnowledgeIngestionJob {
    @Id private UUID id;
    private UUID documentId;
    @Enumerated(EnumType.STRING) @Column(length = 20) private KnowledgeIngestionJobStatus status;
    private int attempts;
    private int maxAttempts;
    private Instant nextRunAt;
    private Instant lockedUntil;
    private UUID leaseToken;
    @Column(length = 100) private String lastErrorCode;
    private Instant createdAt;
    private Instant updatedAt;

    protected KnowledgeIngestionJob() {}

    /** Creates a fresh ingestion job for an upload or a new article version. */
    public static KnowledgeIngestionJob pending(UUID documentId, Instant now) {
        KnowledgeIngestionJob job = new KnowledgeIngestionJob();
        job.id = UUID.randomUUID();
        job.documentId = documentId;
        job.status = KnowledgeIngestionJobStatus.PENDING;
        job.maxAttempts = 3;
        job.nextRunAt = job.createdAt = job.updatedAt = now;
        return job;
    }

    /** Claims a locked job, counting each execution including crash recovery. */
    public void claimWithLease(UUID newToken, Instant now, Duration leaseTtl) {
        if (attempts >= Math.min(maxAttempts, 3)) throw new IllegalStateException("Ingestion attempts exhausted");
        attempts++;
        status = KnowledgeIngestionJobStatus.RUNNING;
        leaseToken = newToken;
        lockedUntil = now.plus(leaseTtl);
        lastErrorCode = null;
        updatedAt = now;
    }

    /** Checks ownership immediately before applying completion or failure. */
    public boolean ownsLease(UUID token, Instant now) {
        return status == KnowledgeIngestionJobStatus.RUNNING && token.equals(leaseToken)
                && lockedUntil != null && lockedUntil.isAfter(now);
    }

    /** Ends the current attempt after chunks and document state have been saved. */
    public void markCompleted(Instant now) {
        status = KnowledgeIngestionJobStatus.COMPLETED;
        lockedUntil = null;
        leaseToken = null;
        lastErrorCode = null;
        updatedAt = now;
    }

    /** Schedules bounded retries or ends permanently failed and exhausted jobs. */
    public void handleFailure(String code, boolean permanent, Instant now) {
        lastErrorCode = code;
        status = permanent || attempts >= Math.min(maxAttempts, 3)
                ? KnowledgeIngestionJobStatus.FAILED : KnowledgeIngestionJobStatus.PENDING;
        nextRunAt = now.plusSeconds(5L * Math.max(attempts, 1));
        lockedUntil = null;
        leaseToken = null;
        updatedAt = now;
    }

    /** Requeues the same failed job, preserving the lifetime attempt counter. */
    public void retry(Instant now) {
        if (attempts >= Math.min(maxAttempts, 3)) {
            throw AppException.conflict(ErrorCode.INGESTION_ATTEMPTS_EXHAUSTED, "Đã hết số lần thử xử lý tài liệu");
        }
        if (status != KnowledgeIngestionJobStatus.FAILED) {
            throw AppException.conflict(ErrorCode.DOCUMENT_NOT_READY, "Tác vụ không ở trạng thái thất bại");
        }
        status = KnowledgeIngestionJobStatus.PENDING;
        lockedUntil = null;
        leaseToken = null;
        lastErrorCode = null;
        nextRunAt = updatedAt = now;
    }
}
