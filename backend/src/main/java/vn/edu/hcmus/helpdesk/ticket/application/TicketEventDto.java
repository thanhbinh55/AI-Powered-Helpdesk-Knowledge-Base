package vn.edu.hcmus.helpdesk.ticket.application;

import vn.edu.hcmus.helpdesk.ticket.domain.TicketEvent;
import vn.edu.hcmus.helpdesk.ticket.domain.TicketEventType;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public record TicketEventDto(
        UUID id,
        UUID ticketId,
        UUID actorId,
        String actorName,
        TicketEventType eventType,
        Map<String, String> oldValue,
        Map<String, String> newValue,
        Instant createdAt
) {
    public static TicketEventDto from(TicketEvent event, Map<UUID, String> userNames) {
        String actorName = event.getActorId() != null ? userNames.get(event.getActorId()) : null;
        return new TicketEventDto(
                event.getId(),
                event.getTicketId(),
                event.getActorId(),
                actorName,
                event.getEventType(),
                enrichAssignmentName(event.getOldValue(), userNames),
                enrichAssignmentName(event.getNewValue(), userNames),
                event.getCreatedAt()
        );
    }

    private static Map<String, String> enrichAssignmentName(Map<String, String> source, Map<UUID, String> userNames) {
        if (source == null) {
            return null;
        }
        String agentIdStr = source.get("assignedAgentId");
        if (agentIdStr == null || agentIdStr.isBlank()) {
            return source;
        }
        try {
            String name = userNames.get(UUID.fromString(agentIdStr));
            if (name != null) {
                Map<String, String> copy = new LinkedHashMap<>(source);
                copy.put("assignedAgentName", name);
                return copy;
            }
        } catch (IllegalArgumentException ignored) {
            // Keep original map if assignedAgentId is not a UUID
        }
        return source;
    }
}
