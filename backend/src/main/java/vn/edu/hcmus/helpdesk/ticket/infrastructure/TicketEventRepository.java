package vn.edu.hcmus.helpdesk.ticket.infrastructure;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.edu.hcmus.helpdesk.ticket.domain.TicketEvent;

public interface TicketEventRepository extends JpaRepository<TicketEvent, UUID> {
    List<TicketEvent> findByTicketIdOrderByCreatedAtAscIdAsc(UUID ticketId);

    interface StatusChange {
        UUID getId();
        String getStatus();
        Instant getCreatedAt();
    }

    @Query(value = """
            SELECT id, new_value ->> 'status' AS status, created_at AS "createdAt"
            FROM ticket_events
            WHERE ticket_id = :id AND event_type IN ('CLAIMED', 'ASSIGNED', 'STATUS_CHANGED')
              AND new_value ->> 'status' IS NOT NULL
              AND (old_value ->> 'status') IS DISTINCT FROM (new_value ->> 'status')
            ORDER BY created_at, id
            """, nativeQuery = true)
    List<StatusChange> statusChanges(@Param("id") UUID ticketId);

    @Query(value = "SELECT id, full_name FROM users WHERE id IN (:ids)", nativeQuery = true)
    List<Object[]> findUserNamesByIds(@Param("ids") Collection<UUID> ids);
}
