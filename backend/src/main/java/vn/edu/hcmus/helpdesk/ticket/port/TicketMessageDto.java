package vn.edu.hcmus.helpdesk.ticket.port;

import java.time.Instant;
import java.util.UUID;
import vn.edu.hcmus.helpdesk.ticket.domain.MessageVisibility;

/**
 * Immutable DTO returned when appending a message or applying an AI suggestion.
 */
public record TicketMessageDto(
        UUID id,
        UUID ticketId,
        UUID authorId,
        String body,
        MessageVisibility visibility,
        UUID sourceSuggestionId,
        Instant createdAt
) {
}
