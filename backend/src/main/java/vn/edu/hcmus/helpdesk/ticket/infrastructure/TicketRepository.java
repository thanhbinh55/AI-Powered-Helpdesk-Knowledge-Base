package vn.edu.hcmus.helpdesk.ticket.infrastructure;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.*;
import vn.edu.hcmus.helpdesk.ticket.domain.Ticket;

public interface TicketRepository extends JpaRepository<Ticket, UUID>, JpaSpecificationExecutor<Ticket> {
    @Query(value = "select id, full_name from users where id in (:ids) and enabled and role = 'AGENT'", nativeQuery = true)
    java.util.List<Object[]> findEnabledAgentNames(java.util.Collection<UUID> ids);

    @Query(value = "select nextval('ticket_number_seq')", nativeQuery = true)
    long nextTicketNumber();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Ticket t where t.id = :id")
    Optional<Ticket> lockById(UUID id);

    // Caller holds the ticket row lock and has checked the actor and the current public conversation.
    @Modifying
    @Query(value = "update tickets set ai_summary = :summary, ai_summary_version = :version where id = :id and version = :version",
            nativeQuery = true)
    void storeSummary(UUID id, long version, String summary);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update Ticket t set t.assignedAgentId = :agentId, t.status = IN_PROGRESS,
                t.updatedAt = :now, t.version = t.version + 1
            where t.id = :id and t.version = :version and t.status = OPEN and t.assignedAgentId is null
            """)
    int claim(UUID id, UUID agentId, long version, Instant now);

    @Query(value = "select id from users where id = :id and role = :role and enabled for share", nativeQuery = true)
    Optional<UUID> lockEnabledStaff(UUID id, String role);

    @Query(value = "select id from users where id = :id and role = 'AGENT' and enabled for share", nativeQuery = true)
    Optional<UUID> findActiveAgentForAssignment(UUID id);
}
