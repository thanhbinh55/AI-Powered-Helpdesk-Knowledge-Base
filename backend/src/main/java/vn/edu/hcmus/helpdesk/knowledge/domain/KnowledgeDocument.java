package vn.edu.hcmus.helpdesk.knowledge.domain;

import jakarta.persistence.*;
import lombok.Getter;
import vn.edu.hcmus.helpdesk.common.error.AppException;
import vn.edu.hcmus.helpdesk.common.error.ErrorCode;
import java.time.Instant;
import java.util.UUID;

/** Metadata for a privately stored document with separate processing and publication states. */
@Entity
@Table(name = "knowledge_documents")
@Getter
public class KnowledgeDocument {
    @Id private UUID id;
    @Column(length = 200) private String title;
    private String originalFilename;
    @Column(length = 500) private String storageKey;
    @Column(length = 100) private String mimeType;
    private long sizeBytes;
    @Column(length = 64) private String contentHash;
    @Enumerated(EnumType.STRING) @Column(length = 20) private DocumentStatus status;
    private boolean published;
    private UUID uploadedBy;
    private Instant publishedAt;
    private Instant archivedAt;
    @Column(length = 100) private String failureCode;
    private Instant createdAt;
    private Instant updatedAt;

    protected KnowledgeDocument() {}

    /** Records an upload awaiting background ingestion and administrator publication. */
    public static KnowledgeDocument uploaded(String title, String filename, String key, String mime,
                                              long size, String hash, UUID actorId, Instant now) {
        KnowledgeDocument document = new KnowledgeDocument();
        document.id = UUID.randomUUID();
        document.title = title;
        document.originalFilename = filename;
        document.storageKey = key;
        document.mimeType = mime;
        document.sizeBytes = size;
        document.contentHash = hash;
        document.status = DocumentStatus.UPLOADED;
        document.uploadedBy = actorId;
        document.createdAt = document.updatedAt = now;
        return document;
    }

    /** Indicates whether an agent may read this document. */
    public boolean isQueryableByAgent() {
        return status == DocumentStatus.READY && published;
    }

    /** Starts or resumes ingestion while retaining the unpublished state. */
    public void markProcessing() {
        status = DocumentStatus.PROCESSING;
        published = false;
        failureCode = null;
        updatedAt = Instant.now();
    }

    /** Records successful extraction awaiting administrator publication. */
    public void markReady(Instant now) {
        status = DocumentStatus.READY;
        published = false;
        failureCode = null;
        updatedAt = now;
    }

    /** Records a safe terminal ingestion failure. */
    public void markFailed(String code, Instant now) {
        status = DocumentStatus.FAILED;
        published = false;
        failureCode = code;
        updatedAt = now;
    }

    /** Publishes a fully processed document, retaining the first publication timestamp on repeat. */
    public void publish(Instant now) {
        if (status != DocumentStatus.READY) {
            throw AppException.conflict(ErrorCode.DOCUMENT_NOT_READY, "Tài liệu chưa sẵn sàng để công bố");
        }
        if (!published) {
            published = true;
            publishedAt = updatedAt = now;
        }
    }

    /** Archives without deleting source data or citation history. */
    public void archive(Instant now) {
        if (status != DocumentStatus.ARCHIVED) {
            status = DocumentStatus.ARCHIVED;
            published = false;
            archivedAt = updatedAt = now;
        }
    }
}
