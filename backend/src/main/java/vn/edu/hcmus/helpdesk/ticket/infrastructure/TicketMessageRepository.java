package vn.edu.hcmus.helpdesk.ticket.infrastructure;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import vn.edu.hcmus.helpdesk.common.security.UserRole;
import vn.edu.hcmus.helpdesk.ticket.domain.MessageVisibility;
import vn.edu.hcmus.helpdesk.ticket.domain.TicketMessage;

public interface TicketMessageRepository extends JpaRepository<TicketMessage, UUID> {
    interface MessageView {
        UUID getId();
        UUID getTicketId();
        UUID getAuthorId();
        String getAuthorName();
        UserRole getAuthorRole();
        String getBody();
        MessageVisibility getVisibility();
        UUID getSourceSuggestionId();
        Instant getCreatedAt();
    }

    String THREAD = """
            select m.id, m.ticket_id as "ticketId", m.author_id as "authorId",
                   u.full_name as "authorName", u.role as "authorRole", m.body, m.visibility,
                   m.source_suggestion_id as "sourceSuggestionId", m.created_at as "createdAt"
            from ticket_messages m join users u on u.id = m.author_id where m.ticket_id = :ticketId
            """;
    String CHRONOLOGICAL = " order by m.created_at, m.id";

    @Query(value = THREAD + " and m.visibility = 'PUBLIC'" + CHRONOLOGICAL, nativeQuery = true)
    List<MessageView> publicThread(UUID ticketId);

    // Keep the original report and recent public exchanges, in conversation order.
    @Query(value = "select * from ((" + THREAD + " and m.visibility = 'PUBLIC'" + CHRONOLOGICAL + " limit 1) union ("
            + THREAD + " and m.visibility = 'PUBLIC' order by m.created_at desc, m.id desc limit 8)) selected"
            + " order by \"createdAt\", id", nativeQuery = true)
    List<MessageView> summaryThread(UUID ticketId);

    @Query(value = THREAD + CHRONOLOGICAL, nativeQuery = true)
    List<MessageView> staffThread(UUID ticketId);
}
