package vn.edu.hcmus.helpdesk.ticket.port;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import vn.edu.hcmus.helpdesk.common.security.UserRole;
import vn.edu.hcmus.helpdesk.ticket.domain.TicketStatus;

/**
 * Immutable public conversation context extracted for Module AI (excludes all INTERNAL notes).
 */
public record TicketContext(
        UUID ticketId,
        String ticketNumber,
        String subject,
        TicketStatus status,
        UUID requesterId,
        UUID assignedAgentId,
        long version,
        List<PublicMessageItem> publicMessages
) {
    public record PublicMessageItem(
            UUID messageId,
            UUID authorId,
            UserRole authorRole,
            String body,
            Instant createdAt
    ) {
    }
}
