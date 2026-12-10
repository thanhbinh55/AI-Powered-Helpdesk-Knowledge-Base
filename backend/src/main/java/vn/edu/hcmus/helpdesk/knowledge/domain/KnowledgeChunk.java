package vn.edu.hcmus.helpdesk.knowledge.domain;

import jakarta.persistence.*;
import lombok.Getter;
import org.hibernate.annotations.Array;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.Instant;
import java.util.UUID;

/** A document section stored with its fixed-dimensional pgvector embedding. */
@Entity
@Table(name = "knowledge_chunks")
@Getter
public class KnowledgeChunk {
    @Id private UUID id;
    private UUID documentId;
    private int chunkIndex;
    @Column(nullable = false) private int documentVersion = 1;
    private Integer pageNumber;
    @Column(columnDefinition = "text") private String content;
    @JdbcTypeCode(SqlTypes.VECTOR) @Array(length = 768)
    private float[] embedding;
    private Instant createdAt;

    protected KnowledgeChunk() {}

    /** Creates a section only after its worker has verified the current lease. */
    public static KnowledgeChunk create(UUID documentId, int index, Integer page, String content,
                                         float[] embedding, Instant now) {
        return create(documentId, index, 1, page, content, embedding, now);
    }

    /** Keeps the physical index unique across versions without replacing historical sections. */
    public static KnowledgeChunk create(UUID documentId, int index, int documentVersion, Integer page, String content,
                                         float[] embedding, Instant now) {
        KnowledgeChunk chunk = new KnowledgeChunk();
        chunk.id = UUID.randomUUID();
        chunk.documentId = documentId;
        chunk.chunkIndex = index;
        chunk.documentVersion = documentVersion;
        chunk.pageNumber = page;
        chunk.content = content;
        chunk.embedding = embedding.clone();
        chunk.createdAt = now;
        return chunk;
    }
}
