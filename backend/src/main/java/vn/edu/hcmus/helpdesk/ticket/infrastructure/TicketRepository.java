package vn.edu.hcmus.helpdesk.ticket.infrastructure;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.*;
import vn.edu.hcmus.helpdesk.ticket.domain.Ticket;

public interface TicketRepository extends JpaRepository<Ticket, UUID>, JpaSpecificationExecutor<Ticket> {
    interface AnalyticsCount {
        String getStatus();
        UUID getAgentId();
        String getAgentName();
        Boolean getEnabled();
        long getTicketCount();
    }

    // Both breakdowns use one PostgreSQL snapshot. Only assignee rows have a null status.
    @Query(value = """
            SELECT t.status, t.assigned_agent_id AS "agentId", u.full_name AS "agentName",
                   u.enabled, count(*) AS "ticketCount"
            FROM tickets t LEFT JOIN users u ON u.id = t.assigned_agent_id
            GROUP BY GROUPING SETS ((t.status), (t.assigned_agent_id, u.full_name, u.enabled))
            ORDER BY u.full_name, t.assigned_agent_id
            """, nativeQuery = true)
    List<AnalyticsCount> countByStatusAndAssignee();

    interface AttachmentView {
        String getFilename();
        byte[] getContent();
    }

    @Modifying(flushAutomatically = true)
    @Query(value = "insert into ticket_attachments(ticket_id, filename, content) values (:id, :filename, :content)", nativeQuery = true)
    void addAttachment(UUID id, String filename, byte[] content);

    @Query(value = "select filename from ticket_attachments where ticket_id = :id", nativeQuery = true)
    Optional<String> attachmentName(UUID id);

    @Query(value = "select filename, content from ticket_attachments where ticket_id = :id", nativeQuery = true)
    Optional<AttachmentView> attachment(UUID id);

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
