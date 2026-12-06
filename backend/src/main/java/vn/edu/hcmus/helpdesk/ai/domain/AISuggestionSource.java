package vn.edu.hcmus.helpdesk.ai.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import vn.edu.hcmus.helpdesk.knowledge.port.RetrievedChunk;

import java.util.UUID;

/**
 * Table ai_suggestion_sources (Template 2 Table 4.10). Title, excerpt and page are copied at generation time,
 * so history still shows what the agent saw after the document is archived or edited.
 */
@Entity
@Table(name = "ai_suggestion_sources")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AISuggestionSource {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "suggestion_id", nullable = false, updatable = false)
    private AISuggestion suggestion;

    @Column(name = "chunk_id", nullable = false, updatable = false)
    private UUID chunkId;

    @Column(name = "citation_order", nullable = false, updatable = false)
    private int citationOrder;

    @Column(updatable = false)
    private Double score;

    @Column(name = "document_title_snapshot", nullable = false, length = 200, updatable = false)
    private String documentTitleSnapshot;

    @Column(name = "excerpt_snapshot", nullable = false, columnDefinition = "text", updatable = false)
    private String excerptSnapshot;

    @Column(name = "page_number_snapshot", updatable = false)
    private Integer pageNumberSnapshot;

    static AISuggestionSource snapshot(AISuggestion suggestion, RetrievedChunk chunk, int citationOrder) {
        var source = new AISuggestionSource();
        source.suggestion = suggestion;
        source.chunkId = chunk.chunkId();
        source.citationOrder = citationOrder;
        source.score = chunk.similarityScore();
        source.documentTitleSnapshot = chunk.documentTitle();
        source.excerptSnapshot = chunk.content();
        source.pageNumberSnapshot = chunk.pageNumber();
        return source;
    }
}
