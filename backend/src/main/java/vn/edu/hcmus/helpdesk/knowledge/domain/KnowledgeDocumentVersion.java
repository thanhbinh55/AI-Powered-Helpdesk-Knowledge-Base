package vn.edu.hcmus.helpdesk.knowledge.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/** Immutable title and Markdown snapshot of a web article at a saved version. */
@Entity
@Table(name = "knowledge_document_versions")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class KnowledgeDocumentVersion {
    @Id private UUID id;
    @Column(nullable = false, updatable = false) private UUID documentId;
    @Column(nullable = false, updatable = false) private int versionNo;
    @Column(nullable = false, updatable = false, length = 200) private String title;
    @Column(nullable = false, updatable = false, columnDefinition = "text") private String markdownContent;
    @Column(nullable = false, updatable = false) private UUID editedBy;
    @Column private Instant publishedAt;
    @Column(nullable = false, updatable = false) private Instant createdAt;

    /** Records the first timestamp this immutable snapshot became visible after publishing. */
    public void markPublished(Instant now) {
        if (publishedAt == null) {
            publishedAt = now;
        }
    }

    /** Copies the current article content without retaining a mutable entity reference. */
    public static KnowledgeDocumentVersion snapshot(KnowledgeDocument document, UUID editorId, Instant now) {
        if (document.getSourceType() != KnowledgeSourceType.WEB_EDITOR) {
            throw new IllegalArgumentException("Only web articles have editable content versions");
        }
        KnowledgeDocumentVersion version = new KnowledgeDocumentVersion();
        version.id = UUID.randomUUID();
        version.documentId = document.getId();
        version.versionNo = document.getCurrentVersion();
        version.title = document.getTitle();
        version.markdownContent = document.getMarkdownContent();
        version.editedBy = editorId;
        version.createdAt = now;
        return version;
    }
}
