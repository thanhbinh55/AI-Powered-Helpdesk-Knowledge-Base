package vn.edu.hcmus.helpdesk.ai.infrastructure;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.edu.hcmus.helpdesk.ai.domain.AISuggestion;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AISuggestionRepository extends JpaRepository<AISuggestion, UUID> {

    /** Step 2 of the apply lock order (ticket first, then suggestion): blocks a second apply until the first commits. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from AISuggestion s where s.id = :id and s.ticketId = :ticketId")
    Optional<AISuggestion> findByIdAndTicketIdForUpdate(@Param("id") UUID id, @Param("ticketId") UUID ticketId);

    @Query("select s.ticketId from AISuggestion s where s.id = :id")
    Optional<UUID> findTicketIdById(@Param("id") UUID id);

    @EntityGraph(attributePaths = "sources")
    List<AISuggestion> findByTicketIdOrderByCreatedAtDescIdDesc(UUID ticketId);
}
