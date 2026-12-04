package vn.edu.hcmus.helpdesk.ticket.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import lombok.Getter;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Immutable
@Table(name = "ticket_events")
@Getter
public class TicketEvent {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    private UUID ticketId;
    private UUID actorId;
    @Enumerated(EnumType.STRING)
    private TicketEventType eventType;
    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, String> oldValue;
    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, String> newValue;
    private Instant createdAt;

    protected TicketEvent() {}

    public static TicketEvent record(UUID ticketId, UUID actorId, TicketEventType type,
                                     Map<String, String> before, Map<String, String> after, Instant now) {
        TicketEvent event = new TicketEvent();
        event.ticketId = ticketId;
        event.actorId = actorId;
        event.eventType = type;
        event.oldValue = before;
        event.newValue = after;
        event.createdAt = now;
        return event;
    }
}
