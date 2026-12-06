package vn.edu.hcmus.helpdesk.ticket.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;

@Entity
@Table(name = "ticket_messages")
@Getter
public class TicketMessage {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    private UUID ticketId;
    private UUID authorId;
    private String body;
    @Enumerated(EnumType.STRING)
    private MessageVisibility visibility;
    private UUID sourceSuggestionId;
    private Instant createdAt;

    protected TicketMessage() {}

    private TicketMessage(UUID ticketId, UUID authorId, String body, MessageVisibility visibility,
                          UUID suggestionId, Instant now) {
        this.ticketId = ticketId;
        this.authorId = authorId;
        this.body = body;
        this.visibility = visibility;
        this.sourceSuggestionId = suggestionId;
        this.createdAt = now;
    }

    public static TicketMessage createPublic(UUID ticketId, UUID authorId, String body, UUID suggestionId, Instant now) {
        return new TicketMessage(ticketId, authorId, body, MessageVisibility.PUBLIC, suggestionId, now);
    }

    public static TicketMessage createInternalNote(UUID ticketId, UUID authorId, String body, Instant now) {
        return new TicketMessage(ticketId, authorId, body, MessageVisibility.INTERNAL, null, now);
    }
}
