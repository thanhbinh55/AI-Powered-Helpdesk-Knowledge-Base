package vn.edu.hcmus.helpdesk.knowledge.domain;

import jakarta.persistence.*;
import lombok.Getter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import vn.edu.hcmus.helpdesk.common.error.AppException;
import vn.edu.hcmus.helpdesk.common.error.ErrorCode;
import java.time.Instant;
import java.util.UUID;

/** Metadata for a privately stored document with separate processing and publication states. */
@Entity
@Table(name = "knowledge_documents")
@org.hibernate.annotations.DynamicUpdate
@Getter
public class KnowledgeDocument {
    @Id private UUID id;
    @Column(length = 200) private String title;
    private String originalFilename;
    @Column(length = 500) private String storageKey;
    @Column(length = 100) private String mimeType;
    private long sizeBytes;
    @Column(length = 64) private String contentHash;
    @Column(length = 100) private String category;
    @JdbcTypeCode(SqlTypes.ARRAY) @Column(columnDefinition = "text[]", nullable = false)
    private String[] tags = new String[0];
    @Enumerated(EnumType.STRING) @Column(length = 20, nullable = false)
    private KnowledgeSourceType sourceType = KnowledgeSourceType.UPLOAD;
    @Column(columnDefinition = "text") private String markdownContent;
    @Column(nullable = false) private int currentVersion = 1;
    @Column(nullable = false) private long viewCount;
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

    /** Records DB-backed Markdown while retaining the existing non-null source metadata contract. */
    public static KnowledgeDocument authored(String title, String content, String category, String[] tags,
                                              long size, String hash, UUID actorId, Instant now) {
        KnowledgeDocument document = uploaded(title, "article.md", UUID.randomUUID().toString(),
                "text/markdown", size, hash, actorId, now);
        document.sourceType = KnowledgeSourceType.WEB_EDITOR;
        document.markdownContent = content;
        document.category = category;
        document.tags = tags.clone();
        return document;
    }

    /** Starts a new unpublished version without overwriting historical chunks or reader metrics. */
    public void reviseArticle(String title, String content, String category, String[] tags,
                               long size, String hash, Instant now) {
        if (sourceType != KnowledgeSourceType.WEB_EDITOR) throw AppException.notFound("Không tìm thấy bài viết");
        if (status == DocumentStatus.ARCHIVED) {
            throw AppException.conflict(ErrorCode.DOCUMENT_NOT_READY, "Không thể sửa bài viết đã lưu trữ");
        }
        this.title = title;
        this.markdownContent = content;
        this.category = category;
        this.tags = tags.clone();
        sizeBytes = size;
        contentHash = hash;
        currentVersion = Math.incrementExact(currentVersion);
        status = DocumentStatus.UPLOADED;
        published = false;
        publishedAt = null;
        failureCode = null;
        updatedAt = now;
    }

    /** Indicates whether an agent may read this document. */
    public boolean isQueryableByAgent() {
        return status == DocumentStatus.READY && published;
    }

    /** Only published web articles belong to the customer-facing knowledge base. */
    public boolean isQueryableByCustomer() {
        return sourceType == KnowledgeSourceType.WEB_EDITOR && isQueryableByAgent();
    }

    /** Called under the document write lock; reading does not change the content's updatedAt. */
    public void recordView() {
        viewCount = Math.incrementExact(viewCount);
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
