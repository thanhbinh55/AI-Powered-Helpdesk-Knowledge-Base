package vn.edu.hcmus.helpdesk.ai.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.edu.hcmus.helpdesk.ai.domain.AISuggestionFeedback;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AISuggestionFeedbackRepository extends JpaRepository<AISuggestionFeedback, UUID> {
    Optional<AISuggestionFeedback> findBySuggestionIdAndAgentId(UUID suggestionId, UUID agentId);

    List<AISuggestionFeedback> findBySuggestionIdInAndAgentId(Collection<UUID> suggestionIds, UUID agentId);

    @Modifying
    @Query(value = """
            INSERT INTO ai_suggestion_feedback (id, suggestion_id, agent_id, rating)
            VALUES (:id, :suggestionId, :agentId, :rating)
            ON CONFLICT (suggestion_id, agent_id) DO UPDATE
            SET rating = EXCLUDED.rating, updated_at = clock_timestamp()
            """, nativeQuery = true)
    void upsert(@Param("id") UUID id, @Param("suggestionId") UUID suggestionId,
                @Param("agentId") UUID agentId, @Param("rating") String rating);
}
