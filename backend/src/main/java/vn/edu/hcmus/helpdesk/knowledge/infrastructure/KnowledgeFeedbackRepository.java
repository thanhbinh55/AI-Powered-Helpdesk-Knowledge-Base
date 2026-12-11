package vn.edu.hcmus.helpdesk.knowledge.infrastructure;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.UUID;

/** Stores one vote per actor/document; the application service must enforce visibility first. */
@Repository
@RequiredArgsConstructor
public class KnowledgeFeedbackRepository {
    private final JdbcTemplate db;

    public record Votes(long helpfulCount, long notHelpfulCount, Boolean myVote) {}

    /** Replaces the actor's previous choice without accumulating duplicate votes. */
    public void upsert(UUID documentId, UUID userId, boolean helpful) {
        db.update("""
                INSERT INTO knowledge_document_feedback(document_id, user_id, helpful, updated_at)
                VALUES (?, ?, ?, CURRENT_TIMESTAMP)
                ON CONFLICT (document_id, user_id)
                DO UPDATE SET helpful = EXCLUDED.helpful, updated_at = EXCLUDED.updated_at
                """, documentId, userId, helpful);
    }

    public void deleteVote(UUID documentId, UUID userId) {
        db.update("DELETE FROM knowledge_document_feedback WHERE document_id = ? AND user_id = ?", documentId, userId);
    }

    /** Reads totals and the supplied actor's nullable choice from the same statement. */
    public Votes readVotes(UUID documentId, UUID userId) {
        return db.queryForObject("""
                SELECT count(*) FILTER (WHERE helpful) AS helpful_count,
                       count(*) FILTER (WHERE NOT helpful) AS not_helpful_count,
                       bool_or(helpful) FILTER (WHERE user_id = ?) AS my_vote
                FROM knowledge_document_feedback
                WHERE document_id = ?
                """, (row, index) -> new Votes(row.getLong("helpful_count"), row.getLong("not_helpful_count"),
                row.getObject("my_vote", Boolean.class)), userId, documentId);
    }
}
