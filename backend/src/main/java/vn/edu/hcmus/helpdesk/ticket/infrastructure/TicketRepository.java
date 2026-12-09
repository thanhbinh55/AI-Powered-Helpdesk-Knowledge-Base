package vn.edu.hcmus.helpdesk.ticket.infrastructure;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.*;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hcmus.helpdesk.ticket.domain.Ticket;

public interface TicketRepository extends JpaRepository<Ticket, UUID>, JpaSpecificationExecutor<Ticket> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Ticket t where t.id = :id")
    Optional<Ticket> lockById(UUID id);

    @Transactional
    @Modifying
    @Query(value = """
            update tickets set ai_summary = :summary, ai_summary_version = :version
            where id = :id and version = :version and (ai_summary is null or ai_summary_version is distinct from :version)
            """, nativeQuery = true)
    int cacheSummary(UUID id, long version, String summary);

    @Query("select t.aiSummary from Ticket t where t.id = :id and t.version = :version and t.aiSummaryVersion = :version")
    Optional<String> cachedSummary(UUID id, long version);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update Ticket t set t.assignedAgentId = :agentId, t.status = IN_PROGRESS,
                t.updatedAt = :now, t.version = t.version + 1
            where t.id = :id and t.version = :version and t.status = OPEN and t.assignedAgentId is null
            """)
    int claim(UUID id, UUID agentId, long version, Instant now);

    @Query(value = "select id from users where id = :id and role = 'AGENT' and enabled for share", nativeQuery = true)
    Optional<UUID> findActiveAgentForAssignment(UUID id);
}
